package com.example.domain

import android.content.Context
import com.example.data.local.TradeEntity
import com.example.data.model.NotificationSettings
import com.example.data.model.TradingDefaults
import com.example.notifications.NotificationHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class GuardrailStatus(
    val todayPnl: Double,
    val todayTradeCount: Int,
    val currentLossStreak: Int,
    val dailyLossBreached: Boolean,
    val maxTradesBreached: Boolean,
    val lossStreakBreached: Boolean,
    val alerts: List<String>
)

object RiskGuardrailEngine {

    fun evaluate(
        trades: List<TradeEntity>,
        defaults: TradingDefaults
    ): GuardrailStatus {
        val zone = try { ZoneId.of(defaults.displayTimezone) } catch (_: Exception) { ZoneId.systemDefault() }
        val today = LocalDate.now(zone)

        val todayTrades = trades.filter {
            Instant.ofEpochMilli(it.entryTimeMillis).atZone(zone).toLocalDate() == today
        }.sortedByDescending { it.entryTimeMillis }

        val todayPnl = todayTrades.sumOf { it.netPnl }
        val todayCount = todayTrades.size

        var streak = 0
        for (t in trades.sortedByDescending { it.entryTimeMillis }) {
            if (!t.isClosed) continue
            if (t.netPnl < 0) streak++ else break
        }

        val lossBreached = defaults.maxDailyLossAmount > 0 && todayPnl <= -abs(defaults.maxDailyLossAmount)
        val tradesBreached = defaults.maxTradesPerDay > 0 && todayCount > defaults.maxTradesPerDay
        val streakBreached = defaults.maxConsecutiveLosses > 0 && streak >= defaults.maxConsecutiveLosses

        val alerts = buildList {
            if (lossBreached) add("Daily loss limit reached (${formatUsd(todayPnl, defaults.baseCurrency)} / -${defaults.maxDailyLossAmount.toInt()}). Consider stepping away.")
            if (tradesBreached) add("Overtrading alert: $todayCount trades logged today (cap: ${defaults.maxTradesPerDay}).")
            if (streakBreached) add("Loss streak alert: $streak consecutive losses. Pause and review your rules.")
        }

        return GuardrailStatus(
            todayPnl = todayPnl,
            todayTradeCount = todayCount,
            currentLossStreak = streak,
            dailyLossBreached = lossBreached,
            maxTradesBreached = tradesBreached,
            lossStreakBreached = streakBreached,
            alerts = alerts
        )
    }

    fun checkAndNotify(
        context: Context,
        trades: List<TradeEntity>,
        defaults: TradingDefaults,
        notifSettings: NotificationSettings
    ): GuardrailStatus {
        val status = evaluate(trades, defaults)
        if (!notifSettings.masterEnabled || !notifSettings.riskGuardrailsEnabled) return status
        if (status.alerts.isNotEmpty()) {
            NotificationHelper.postNotification(
                context = context,
                channelId = NotificationHelper.CHANNEL_RISK,
                notificationId = 8001,
                title = "Risk Guardrail Triggered",
                body = status.alerts.joinToString("\n")
            )
        }
        return status
    }

    private fun formatUsd(v: Double, cur: String): String {
        val sign = if (v >= 0) "+" else "-"
        return "$sign$cur ${"%.2f".format(abs(v))}"
    }
}
