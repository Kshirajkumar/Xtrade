package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_SESSIONS = "session_alerts"
    const val CHANNEL_ALARMS = "trade_alarms"
    const val CHANNEL_RISK = "risk_guardrails"
    const val CHANNEL_AI_DIGEST = "ai_digest"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_SESSIONS,
                "Forex Session Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sydney, Tokyo, London, and New York session open/close alerts."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_ALARMS,
                "Trade Alarms & Checklists",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Custom trading alarms, price check-ins, and review nudges."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_RISK,
                "Risk Guardrail Warnings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Immediate alerts when daily loss limit or max trades are reached."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_AI_DIGEST,
                "Weekly AI Performance Digest",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Scheduled reminders to run your weekly AI coaching review."
            }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = if (channelId == CHANNEL_AI_DIGEST) {
            NotificationCompat.PRIORITY_DEFAULT
        } else NotificationCompat.PRIORITY_HIGH

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; silently ignored
        }
    }
}
