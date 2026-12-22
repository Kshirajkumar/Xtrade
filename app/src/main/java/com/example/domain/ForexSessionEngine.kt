package com.example.domain

import com.example.data.model.ForexSession
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class SessionWindowStatus(
    val session: ForexSession,
    val city: String,
    val localTimeFormatted: String,
    val openInUserTz: String,
    val closeInUserTz: String,
    val openMinuteUtc: Int,
    val closeMinuteUtc: Int,
    val isOpen: Boolean,
    val isWeekday: Boolean,
    val minutesUntilTransition: Long,
    val transitionLabel: String
)

object ForexSessionEngine {

    private data class SessionDef(
        val session: ForexSession,
        val city: String,
        val zoneId: String,
        val openLocal: LocalTime,
        val closeLocal: LocalTime
    )

    // Standard DST-aware local banking/session hours
    private val defs = listOf(
        SessionDef(ForexSession.SYDNEY, "Australia / Sydney", "Australia/Sydney", LocalTime.of(7, 0), LocalTime.of(16, 0)),
        SessionDef(ForexSession.TOKYO, "Japan / Tokyo", "Asia/Tokyo", LocalTime.of(9, 0), LocalTime.of(18, 0)),
        SessionDef(ForexSession.LONDON, "UK / London", "Europe/London", LocalTime.of(8, 0), LocalTime.of(17, 0)),
        SessionDef(ForexSession.NEW_YORK, "US / New York", "America/New_York", LocalTime.of(8, 0), LocalTime.of(17, 0))
    )

    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun getLiveStatuses(
        instant: Instant = Instant.now(),
        userZoneId: String = ZoneId.systemDefault().id
    ): List<SessionWindowStatus> {
        val userZone = safeZone(userZoneId)
        val utcNow = instant.atZone(ZoneId.of("UTC"))
        val isWeekend = utcNow.dayOfWeek.value in 6..7

        return defs.map { def ->
            val tz = ZoneId.of(def.zoneId)
            val localNow = instant.atZone(tz)
            val localTime = localNow.toLocalTime()
            val localDayOk = localNow.dayOfWeek.value in 1..5
            val openNow = !isWeekend && localDayOk && !localTime.isBefore(def.openLocal) && localTime.isBefore(def.closeLocal)

            val todayOpen = localNow.with(def.openLocal)
            val todayClose = localNow.with(def.closeLocal)

            val (minsLeft, label) = if (openNow) {
                Duration.between(localNow, todayClose).toMinutes().coerceAtLeast(0) to "Closes in"
            } else {
                var nextOpen = if (localTime.isBefore(def.openLocal) && localDayOk) todayOpen else todayOpen.plusDays(1)
                while (nextOpen.dayOfWeek.value !in 1..5) {
                    nextOpen = nextOpen.plusDays(1)
                }
                Duration.between(localNow, nextOpen).toMinutes().coerceAtLeast(0) to "Opens in"
            }

            val openUtc = todayOpen.withZoneSameInstant(ZoneId.of("UTC"))
            val closeUtc = todayClose.withZoneSameInstant(ZoneId.of("UTC"))
            val openUser = todayOpen.withZoneSameInstant(userZone).format(timeFmt)
            val closeUser = todayClose.withZoneSameInstant(userZone).format(timeFmt)

            SessionWindowStatus(
                session = def.session,
                city = def.city,
                localTimeFormatted = localNow.format(timeFmt),
                openInUserTz = openUser,
                closeInUserTz = closeUser,
                openMinuteUtc = openUtc.hour * 60 + openUtc.minute,
                closeMinuteUtc = closeUtc.hour * 60 + closeUtc.minute,
                isOpen = openNow,
                isWeekday = localDayOk,
                minutesUntilTransition = minsLeft,
                transitionLabel = label
            )
        }
    }

    fun isLondonNyOverlap(instant: Instant = Instant.now()): Boolean {
        val statuses = getLiveStatuses(instant)
        val ldn = statuses.firstOrNull { it.session == ForexSession.LONDON }?.isOpen == true
        val ny = statuses.firstOrNull { it.session == ForexSession.NEW_YORK }?.isOpen == true
        return ldn && ny
    }

    fun detectSessionForTimestamp(epochMillis: Long): ForexSession {
        val instant = Instant.ofEpochMilli(epochMillis)
        val ldn = isSessionOpenAt(instant, "Europe/London", LocalTime.of(8, 0), LocalTime.of(17, 0))
        val ny = isSessionOpenAt(instant, "America/New_York", LocalTime.of(8, 0), LocalTime.of(17, 0))
        if (ldn && ny) return ForexSession.LDN_NY_OVERLAP
        if (ldn) return ForexSession.LONDON
        if (ny) return ForexSession.NEW_YORK
        val tyo = isSessionOpenAt(instant, "Asia/Tokyo", LocalTime.of(9, 0), LocalTime.of(18, 0))
        if (tyo) return ForexSession.TOKYO
        val syd = isSessionOpenAt(instant, "Australia/Sydney", LocalTime.of(7, 0), LocalTime.of(16, 0))
        if (syd) return ForexSession.SYDNEY
        return ForexSession.OFF_HOURS
    }

    private fun isSessionOpenAt(instant: Instant, zone: String, open: LocalTime, close: LocalTime): Boolean {
        val zdt: ZonedDateTime = instant.atZone(ZoneId.of(zone))
        if (zdt.dayOfWeek.value !in 1..5) return false
        val t = zdt.toLocalTime()
        return !t.isBefore(open) && t.isBefore(close)
    }

    fun formatCountdown(totalMinutes: Long): String {
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }

    private fun safeZone(id: String): ZoneId = try {
        ZoneId.of(id)
    } catch (_: Exception) {
        ZoneId.systemDefault()
    }
}
