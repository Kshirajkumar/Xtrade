package com.example.ui.util

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

object Formatters {

    fun currencySymbol(currencyCode: String = "USD"): String = when (currencyCode.uppercase()) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "INR" -> "₹"
        "AUD" -> "A$"
        else -> try {
            Currency.getInstance(currencyCode).getSymbol(Locale.US)
        } catch (_: Exception) {
            "$currencyCode "
        }
    }

    fun money(
        value: Double,
        currencyCode: String = "USD",
        signed: Boolean = false,
        masked: Boolean = false
    ): String {
        if (masked) return "••••••"
        val sym = currencySymbol(currencyCode)
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val prefix = when {
            value < 0 -> "-$sym"
            signed && value > 0 -> "+$sym"
            else -> sym
        }
        return "$prefix${fmt.format(abs(value))}"
    }

    fun compactMoney(value: Double, currencyCode: String = "USD", masked: Boolean = false): String {
        if (masked) return "•••"
        val sym = when (currencyCode.uppercase()) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "INR" -> "₹"
            "JPY" -> "¥"
            else -> ""
        }
        val sign = if (value < 0) "-" else if (value > 0) "+" else ""
        val a = abs(value)
        return when {
            a >= 100_000 -> "$sign$sym${"%.0f".format(a / 1000)}k"
            a >= 10_000 -> "$sign$sym${"%.1f".format(a / 1000)}k"
            a >= 1_000 -> "$sign$sym${"%.2f".format(a / 1000)}k"
            else -> "$sign$sym${"%.0f".format(a)}"
        }
    }

    fun rMultiple(r: Double?, signed: Boolean = true): String {
        if (r == null) return "—"
        val prefix = if (signed && r > 0) "+" else ""
        return "$prefix${"%.2f".format(r)}R"
    }

    fun percent(p: Double, decimals: Int = 1, signed: Boolean = false): String {
        val prefix = if (signed && p > 0) "+" else ""
        return "$prefix${"%.${decimals}f".format(p)}%"
    }

    fun dateTime(epochMillis: Long, zoneId: String = ZoneId.systemDefault().id): String {
        val z = try { ZoneId.of(zoneId) } catch (_: Exception) { ZoneId.systemDefault() }
        val fmt = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)
        return Instant.ofEpochMilli(epochMillis).atZone(z).format(fmt)
    }

    fun shortDate(epochMillis: Long, zoneId: String = ZoneId.systemDefault().id): String {
        val z = try { ZoneId.of(zoneId) } catch (_: Exception) { ZoneId.systemDefault() }
        val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        return Instant.ofEpochMilli(epochMillis).atZone(z).format(fmt)
    }

    fun timeOnly(hour: Int, minute: Int): String =
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    fun durationMins(minutes: Double): String {
        val m = minutes.toLong().coerceAtLeast(0)
        return when {
            m < 60 -> "${m}m"
            m < 1440 -> "${m / 60}h ${m % 60}m"
            else -> "${m / 1440}d ${(m % 1440) / 60}h"
        }
    }

    fun bytesReadable(bytes: Long): String = when {
        bytes >= 1_048_576 -> "${"%.2f".format(bytes / 1_048_576.0)} MB"
        bytes >= 1024 -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "$bytes B"
    }
}
