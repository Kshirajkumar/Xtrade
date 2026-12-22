package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL = "extra_channel"
    private const val WEEKLY_DIGEST_WORK = "glass_ledger_weekly_ai_digest"

    fun scheduleReminder(context: Context, reminder: ReminderEntity, zoneIdStr: String = ZoneId.systemDefault().id) {
        cancelReminder(context, reminder)
        if (!reminder.enabled) return

        val nextTriggerMillis = computeNextTriggerMillis(reminder, safeZone(zoneIdStr)) ?: return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val channel = when (reminder.type) {
            "SESSION" -> NotificationHelper.CHANNEL_SESSIONS
            "WEEKLY_DIGEST" -> NotificationHelper.CHANNEL_AI_DIGEST
            else -> NotificationHelper.CHANNEL_ALARMS
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(
                EXTRA_BODY,
                reminder.message.ifBlank {
                    when {
                        reminder.instrument != null && reminder.targetPrice != null ->
                            "Check ${reminder.instrument} near ${reminder.targetPrice}."
                        else -> "Scheduled GlassLedger reminder."
                    }
                }
            )
            putExtra(EXTRA_CHANNEL, channel)
        }
        val reqCode = if (reminder.requestCode != 0) reminder.requestCode else reminder.id.toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pi)
            }
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, nextTriggerMillis, pi)
        }
    }

    fun cancelReminder(context: Context, reminder: ReminderEntity) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val reqCode = if (reminder.requestCode != 0) reminder.requestCode else reminder.id.toInt()
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        am.cancel(pi)
    }

    fun scheduleWeeklyDigestWorker(
        context: Context,
        enabled: Boolean,
        dayOfWeekIso: Int,
        hour: Int,
        minute: Int
    ) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WEEKLY_DIGEST_WORK)
            return
        }
        val now = ZonedDateTime.now()
        val targetDow = DayOfWeek.of(dayOfWeekIso.coerceIn(1, 7))
        var next = now.withHour(hour.coerceIn(0, 23)).withMinute(minute.coerceIn(0, 59)).withSecond(0).withNano(0)
        while (next.dayOfWeek != targetDow || !next.isAfter(now)) {
            next = next.plusDays(1)
        }
        val delayMinutes = Duration.between(now, next).toMinutes().coerceAtLeast(15)
        val req = PeriodicWorkRequestBuilder<WeeklyDigestWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WEEKLY_DIGEST_WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun computeNextTriggerMillis(reminder: ReminderEntity, zoneId: ZoneId): Long? {
        val allowedDays = reminder.daysOfWeekCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        val daysToCheck = if (allowedDays.isEmpty()) (1..7).toSet() else allowedDays
        val now = ZonedDateTime.now(zoneId)
        for (plus in 0..8) {
            val candidate = now.plusDays(plus.toLong())
                .withHour(reminder.hour.coerceIn(0, 23))
                .withMinute(reminder.minute.coerceIn(0, 59))
                .withSecond(0)
                .withNano(0)
            if (candidate.dayOfWeek.value in daysToCheck && candidate.isAfter(now.plusSeconds(5))) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }

    private fun safeZone(id: String): ZoneId = try {
        ZoneId.of(id)
    } catch (_: Exception) {
        ZoneId.systemDefault()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "GlassLedger Alert"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Scheduled reminder."
        val channel = intent.getStringExtra(ReminderScheduler.EXTRA_CHANNEL) ?: NotificationHelper.CHANNEL_ALARMS

        NotificationHelper.postNotification(
            context = context,
            channelId = channel,
            notificationId = (id.toInt() and 0x7FFF).coerceAtLeast(10),
            title = title,
            body = body
        )

        // Reschedule recurring next occurrence
        if (id > 0L) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val all = db.reminderDao().getAllSnapshot()
                    all.firstOrNull { it.id == id && it.enabled }?.let { rem ->
                        ReminderScheduler.scheduleReminder(context, rem)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                db.reminderDao().getEnabledSnapshot().forEach { rem ->
                    ReminderScheduler.scheduleReminder(context, rem)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class WeeklyDigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val count = db.tradeDao().getAllTradesSnapshot().size
        NotificationHelper.postNotification(
            context = applicationContext,
            channelId = NotificationHelper.CHANNEL_AI_DIGEST,
            notificationId = 9001,
            title = "Weekly AI Performance Digest Ready",
            body = if (count > 0) {
                "Open AI Coach to review your $count logged trades, biggest leaks, and next-week plan."
            } else {
                "Log or import this week's trades in GlassLedger to generate your AI coaching audit."
            }
        )
        return Result.success()
    }
}
