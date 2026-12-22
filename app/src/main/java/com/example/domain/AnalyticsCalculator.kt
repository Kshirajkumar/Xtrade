package com.example.domain

import com.example.data.local.TradeEntity
import com.example.data.model.ForexSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.sqrt

data class EquityPoint(
    val index: Int,
    val tradeId: Long,
    val timestamp: Long,
    val cumulativePnl: Double,
    val cumulativeR: Double,
    val drawdownAmount: Double,
    val drawdownPct: Double
)

data class BreakdownStat(
    val key: String,
    val label: String,
    val trades: Int,
    val wins: Int,
    val losses: Int,
    val netPnl: Double,
    val avgR: Double,
    val profitFactor: Double
) {
    val winRate: Double get() = if (trades > 0) wins.toDouble() / trades * 100.0 else 0.0
}

data class DailyPnlCell(
    val date: LocalDate,
    val netPnl: Double,
    val tradeCount: Int
)

data class HistogramBucket(
    val label: String,
    val count: Int,
    val isPositive: Boolean
)

data class AnalyticsSnapshot(
    val totalTrades: Int = 0,
    val openTrades: Int = 0,
    val winningTrades: Int = 0,
    val losingTrades: Int = 0,
    val breakevenTrades: Int = 0,
    val netPnl: Double = 0.0,
    val returnPercent: Double = 0.0,
    val grossProfit: Double = 0.0,
    val grossLoss: Double = 0.0,
    val totalCommissions: Double = 0.0,
    val totalSwap: Double = 0.0,
    val totalFees: Double = 0.0,
    val avgDailyVolume: Double = 0.0,
    val winRate: Double = 0.0,
    val profitFactor: Double = 0.0,
    val expectancyAmount: Double = 0.0,
    val expectancyR: Double = 0.0,
    val avgWin: Double = 0.0,
    val avgLoss: Double = 0.0,
    val payoffRatio: Double = 0.0,
    val avgR: Double = 0.0,
    val totalR: Double = 0.0,
    val maxDrawdownAmount: Double = 0.0,
    val maxDrawdownPct: Double = 0.0,
    val recoveryFactor: Double = 0.0,
    val riskSharpeRatio: Double = 0.0,
    val bestTrade: Double = 0.0,
    val worstTrade: Double = 0.0,
    val currentStreak: Int = 0, // + win, - loss
    val maxWinStreak: Int = 0,
    val maxLossStreak: Int = 0,
    val longTrades: Int = 0,
    val longWinRate: Double = 0.0,
    val longNetPnl: Double = 0.0,
    val shortTrades: Int = 0,
    val shortWinRate: Double = 0.0,
    val shortNetPnl: Double = 0.0,
    val avgHoldMinutes: Double = 0.0,
    val avgHoldMinutesWinners: Double = 0.0,
    val avgHoldMinutesLosers: Double = 0.0,
    val totalTradingDays: Int = 0,
    val winningDays: Int = 0,
    val losingDays: Int = 0,
    val breakevenDays: Int = 0,
    val maxConsecutiveWinningDays: Int = 0,
    val maxConsecutiveLosingDays: Int = 0,
    val avgDailyPnl: Double = 0.0,
    val avgWinningDayPnl: Double = 0.0,
    val avgLosingDayPnl: Double = 0.0,
    val bestMonthLabel: String = "",
    val bestMonthPnl: Double? = null,
    val worstMonthLabel: String = "",
    val worstMonthPnl: Double? = null,
    val avgMonthlyPnl: Double = 0.0,
    val avgAdherence: Double = 0.0,
    val equityCurve: List<EquityPoint> = emptyList(),
    val dailyMap: Map<LocalDate, DailyPnlCell> = emptyMap(),
    val monthlyBars: List<Pair<String, Double>> = emptyList(),
    val rHistogram: List<HistogramBucket> = emptyList(),
    val bySession: List<BreakdownStat> = emptyList(),
    val byInstrument: List<BreakdownStat> = emptyList(),
    val byPlaybook: List<BreakdownStat> = emptyList(),
    val byDayOfWeek: List<BreakdownStat> = emptyList(),
    val byHourBucket: List<BreakdownStat> = emptyList(),
    val byMistake: List<BreakdownStat> = emptyList(),
    val byEmotion: List<BreakdownStat> = emptyList(),
    val byAdherenceTier: List<BreakdownStat> = emptyList(),
    val byHoldDuration: List<BreakdownStat> = emptyList(),
    val hourDayMatrix: Map<Pair<Int, Int>, Double> = emptyMap() // (day1..7, hourBucket0..5) -> pnl
)

object AnalyticsCalculator {

    fun calculate(
        rawTrades: List<TradeEntity>,
        startingBalance: Double,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AnalyticsSnapshot {
        val openCount = rawTrades.count { !it.isClosed }
        val trades = rawTrades.filter { it.isClosed }.sortedBy { it.entryTimeMillis }
        if (trades.isEmpty()) {
            return AnalyticsSnapshot(
                openTrades = openCount,
                byDayOfWeek = buildAllDaysOfWeek(emptyList(), zoneId)
            )
        }

        val total = trades.size
        val wins = trades.filter { it.netPnl > 0 }
        val losses = trades.filter { it.netPnl < 0 }
        val be = trades.filter { it.netPnl == 0.0 }

        val grossProfit = wins.sumOf { it.netPnl }
        val grossLossAbs = abs(losses.sumOf { it.netPnl })
        val totalComm = trades.sumOf { abs(it.commission) }
        val totalSwap = trades.sumOf { it.swap }
        val totalFees = trades.sumOf { abs(it.commission) + abs(it.swap) }
        val netPnl = trades.sumOf { it.netPnl }
        val baseBal = if (startingBalance > 0) startingBalance else 10000.0
        val returnPct = (netPnl / baseBal) * 100.0

        val winRate = (wins.size.toDouble() / total) * 100.0
        val lossRate = (losses.size.toDouble() / total)
        val winFrac = wins.size.toDouble() / total
        val profitFactor = if (grossLossAbs > 0) grossProfit / grossLossAbs else if (grossProfit > 0) 99.99 else 0.0
        val avgWin = if (wins.isNotEmpty()) grossProfit / wins.size else 0.0
        val avgLoss = if (losses.isNotEmpty()) grossLossAbs / losses.size else 0.0
        val payoffRatio = if (avgLoss > 0) avgWin / avgLoss else if (avgWin > 0) 99.9 else 0.0
        val expectancyAmt = (winFrac * avgWin) - (lossRate * avgLoss)

        val rValues = trades.mapNotNull { it.rMultiple }
        val avgR = if (rValues.isNotEmpty()) rValues.average() else 0.0
        val totalR = rValues.sum()
        val expectancyR = avgR

        // Equity curve & drawdown
        var cumPnl = 0.0
        var cumR = 0.0
        var peakEquity = baseBal
        var maxDdAmt = 0.0
        var maxDdPct = 0.0
        val curve = mutableListOf<EquityPoint>()

        trades.forEachIndexed { idx, t ->
            cumPnl += t.netPnl
            cumR += t.rMultiple ?: 0.0
            val eq = baseBal + cumPnl
            if (eq > peakEquity) peakEquity = eq
            val ddAmt = peakEquity - eq
            val ddPct = if (peakEquity > 0) (ddAmt / peakEquity) * 100.0 else 0.0
            if (ddAmt > maxDdAmt) maxDdAmt = ddAmt
            if (ddPct > maxDdPct) maxDdPct = ddPct
            curve.add(
                EquityPoint(
                    index = idx,
                    tradeId = t.id,
                    timestamp = t.entryTimeMillis,
                    cumulativePnl = cumPnl,
                    cumulativeR = cumR,
                    drawdownAmount = ddAmt,
                    drawdownPct = ddPct
                )
            )
        }

        val recoveryFactor = if (maxDdAmt > 0) netPnl / maxDdAmt else if (netPnl > 0) 99.9 else 0.0

        // Sharpe-like trade risk ratio (mean / stdDev * sqrt(N))
        val meanPnl = netPnl / total
        val variance = trades.map { (it.netPnl - meanPnl) * (it.netPnl - meanPnl) }.average()
        val stdDev = sqrt(variance)
        val riskSharpe = if (stdDev > 1e-6) (meanPnl / stdDev) * sqrt(total.toDouble().coerceAtMost(100.0)) else 0.0

        // Streaks (trades)
        var curWin = 0
        var curLoss = 0
        var maxWin = 0
        var maxLoss = 0
        trades.forEach { t ->
            when {
                t.netPnl > 0 -> {
                    curWin++; curLoss = 0
                    if (curWin > maxWin) maxWin = curWin
                }
                t.netPnl < 0 -> {
                    curLoss++; curWin = 0
                    if (curLoss > maxLoss) maxLoss = curLoss
                }
                else -> { curWin = 0; curLoss = 0 }
            }
        }
        val currentStreak = if (curWin > 0) curWin else -curLoss

        // Long / Short
        val longs = trades.filter { it.direction == "LONG" }
        val shorts = trades.filter { it.direction == "SHORT" }

        // Hold duration (All / Winners / Losers)
        fun holdMinutesFor(list: List<TradeEntity>): Double {
            val mins = list.mapNotNull { t ->
                t.exitTimeMillis?.takeIf { it >= t.entryTimeMillis }?.let { (it - t.entryTimeMillis) / 60_000.0 }
            }
            return if (mins.isNotEmpty()) mins.average() else 0.0
        }
        val avgHold = holdMinutesFor(trades)
        val avgHoldWin = holdMinutesFor(wins)
        val avgHoldLoss = holdMinutesFor(losses)
        val avgAdherence = trades.map { it.ruleAdherenceScore }.average()

        // Daily Calendar Map + Daily Streaks & Averages
        val dailyMap = trades.groupBy {
            Instant.ofEpochMilli(it.entryTimeMillis).atZone(zoneId).toLocalDate()
        }.mapValues { (date, list) ->
            DailyPnlCell(date, list.sumOf { it.netPnl }, list.size)
        }
        val sortedDays = dailyMap.entries.sortedBy { it.key }.map { it.value }
        val totalDays = sortedDays.size
        val winDaysList = sortedDays.filter { it.netPnl > 0 }
        val lossDaysList = sortedDays.filter { it.netPnl < 0 }
        val beDaysCount = sortedDays.count { it.netPnl == 0.0 }
        var curWinDay = 0
        var curLossDay = 0
        var maxWinDay = 0
        var maxLossDay = 0
        sortedDays.forEach { d ->
            when {
                d.netPnl > 0 -> {
                    curWinDay++; curLossDay = 0
                    if (curWinDay > maxWinDay) maxWinDay = curWinDay
                }
                d.netPnl < 0 -> {
                    curLossDay++; curWinDay = 0
                    if (curLossDay > maxLossDay) maxLossDay = curLossDay
                }
                else -> { curWinDay = 0; curLossDay = 0 }
            }
        }
        val avgDailyVol = if (totalDays > 0) trades.sumOf { it.lotSize } / totalDays else 0.0
        val avgDailyPnl = if (totalDays > 0) sortedDays.sumOf { it.netPnl } / totalDays else 0.0
        val avgWinDayPnl = if (winDaysList.isNotEmpty()) winDaysList.sumOf { it.netPnl } / winDaysList.size else 0.0
        val avgLossDayPnl = if (lossDaysList.isNotEmpty()) lossDaysList.sumOf { it.netPnl } / lossDaysList.size else 0.0

        // Monthly Aggregation (all active months for Best/Worst/Average + last 12 for bars)
        val monthFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.US)
        val allMonthsMap = trades.groupBy {
            val zdt = Instant.ofEpochMilli(it.entryTimeMillis).atZone(zoneId)
            java.time.YearMonth.of(zdt.year, zdt.monthValue)
        }.toSortedMap().mapValues { it.value.sumOf { t -> t.netPnl } }

        val bestMonth = allMonthsMap.maxByOrNull { it.value }
        val worstMonth = allMonthsMap.minByOrNull { it.value }
        val avgMonth = if (allMonthsMap.isNotEmpty()) allMonthsMap.values.average() else 0.0

        val monthlyBars = allMonthsMap.entries.toList().takeLast(12).map { (ym, pnl) ->
            val shortLabel = "${ym.monthValue.toString().padStart(2, '0')}/${(ym.year % 100).toString().padStart(2, '0')}"
            shortLabel to pnl
        }

        // R Histogram
        val rHist = buildRHistogram(trades)

        // Breakdowns
        val bySession = buildBreakdown(trades) { t ->
            val s = try { ForexSession.valueOf(t.session) } catch (_: Exception) { ForexSession.OFF_HOURS }
            s.name to s.shortLabel
        }.sortedByDescending { it.netPnl }

        val byInstrument = buildBreakdown(trades) { t -> t.instrument to t.instrument }
            .sortedByDescending { it.netPnl }

        val byPlaybook = buildBreakdown(trades) { t ->
            val p = t.playbookName.ifBlank { "Untagged" }
            p to p
        }.sortedByDescending { it.netPnl }

        val byDay = buildAllDaysOfWeek(trades, zoneId)

        val byHourBucket = buildBreakdown(trades) { t ->
            val h = Instant.ofEpochMilli(t.entryTimeMillis).atZone(zoneId).hour
            val bucket = h / 4
            val label = "${(bucket * 4).toString().padStart(2, '0')}-${((bucket + 1) * 4).toString().padStart(2, '0')}"
            bucket.toString() to label
        }.sortedBy { it.key.toIntOrNull() ?: 9 }

        val mistakeMap = mutableMapOf<String, MutableList<TradeEntity>>()
        trades.forEach { t ->
            t.mistakeTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                mistakeMap.getOrPut(tag) { mutableListOf() }.add(t)
            }
        }
        val byMistake = mistakeMap.map { (tag, list) -> statFor(tag, tag, list) }
            .sortedBy { it.netPnl } // biggest cost first

        val byEmotion = buildBreakdown(trades) { t -> t.preEmotion to t.preEmotion }
            .sortedByDescending { it.netPnl }

        val byAdherence = buildBreakdown(trades) { t ->
            when {
                t.ruleAdherenceScore >= 85 -> "A" to "A+ Rules (85–100%)"
                t.ruleAdherenceScore >= 60 -> "B" to "Partial (60–84%)"
                else -> "C" to "Rule Break (<60%)"
            }
        }.sortedBy { it.key }

        val byHold = buildBreakdown(trades) { t ->
            val mins = t.exitTimeMillis?.let { (it - t.entryTimeMillis) / 60_000.0 } ?: -1.0
            when {
                mins < 0 -> "0" to "Unknown"
                mins < 15 -> "1" to "< 15m"
                mins < 60 -> "2" to "15m – 1h"
                mins < 240 -> "3" to "1h – 4h"
                mins < 1440 -> "4" to "4h – 24h"
                else -> "5" to "> 1 Day"
            }
        }.sortedBy { it.key.toIntOrNull() ?: 9 }

        val matrix = mutableMapOf<Pair<Int, Int>, Double>()
        trades.forEach { t ->
            val zdt = Instant.ofEpochMilli(t.entryTimeMillis).atZone(zoneId)
            val key = zdt.dayOfWeek.value to (zdt.hour / 4)
            matrix[key] = (matrix[key] ?: 0.0) + t.netPnl
        }

        return AnalyticsSnapshot(
            totalTrades = total,
            openTrades = openCount,
            winningTrades = wins.size,
            losingTrades = losses.size,
            breakevenTrades = be.size,
            netPnl = netPnl,
            returnPercent = returnPct,
            grossProfit = grossProfit,
            grossLoss = grossLossAbs,
            totalCommissions = totalComm,
            totalSwap = totalSwap,
            totalFees = totalFees,
            avgDailyVolume = avgDailyVol,
            winRate = winRate,
            profitFactor = profitFactor,
            expectancyAmount = expectancyAmt,
            expectancyR = expectancyR,
            avgWin = avgWin,
            avgLoss = avgLoss,
            payoffRatio = payoffRatio,
            avgR = avgR,
            totalR = totalR,
            maxDrawdownAmount = maxDdAmt,
            maxDrawdownPct = maxDdPct,
            recoveryFactor = recoveryFactor,
            riskSharpeRatio = riskSharpe,
            bestTrade = trades.maxOf { it.netPnl },
            worstTrade = trades.minOf { it.netPnl },
            currentStreak = currentStreak,
            maxWinStreak = maxWin,
            maxLossStreak = maxLoss,
            longTrades = longs.size,
            longWinRate = if (longs.isNotEmpty()) longs.count { it.netPnl > 0 }.toDouble() / longs.size * 100.0 else 0.0,
            longNetPnl = longs.sumOf { it.netPnl },
            shortTrades = shorts.size,
            shortWinRate = if (shorts.isNotEmpty()) shorts.count { it.netPnl > 0 }.toDouble() / shorts.size * 100.0 else 0.0,
            shortNetPnl = shorts.sumOf { it.netPnl },
            avgHoldMinutes = avgHold,
            avgHoldMinutesWinners = avgHoldWin,
            avgHoldMinutesLosers = avgHoldLoss,
            totalTradingDays = totalDays,
            winningDays = winDaysList.size,
            losingDays = lossDaysList.size,
            breakevenDays = beDaysCount,
            maxConsecutiveWinningDays = maxWinDay,
            maxConsecutiveLosingDays = maxLossDay,
            avgDailyPnl = avgDailyPnl,
            avgWinningDayPnl = avgWinDayPnl,
            avgLosingDayPnl = avgLossDayPnl,
            bestMonthLabel = bestMonth?.key?.format(monthFormatter).orEmpty(),
            bestMonthPnl = bestMonth?.value,
            worstMonthLabel = worstMonth?.key?.format(monthFormatter).orEmpty(),
            worstMonthPnl = worstMonth?.value,
            avgMonthlyPnl = avgMonth,
            avgAdherence = avgAdherence,
            equityCurve = curve,
            dailyMap = dailyMap,
            monthlyBars = monthlyBars,
            rHistogram = rHist,
            bySession = bySession,
            byInstrument = byInstrument,
            byPlaybook = byPlaybook,
            byDayOfWeek = byDay,
            byHourBucket = byHourBucket,
            byMistake = byMistake,
            byEmotion = byEmotion,
            byAdherenceTier = byAdherence,
            byHoldDuration = byHold,
            hourDayMatrix = matrix
        )
    }

    private fun buildAllDaysOfWeek(trades: List<TradeEntity>, zoneId: ZoneId): List<BreakdownStat> {
        val grouped = trades.groupBy {
            Instant.ofEpochMilli(it.entryTimeMillis).atZone(zoneId).dayOfWeek
        }
        return DayOfWeek.entries.map { dow ->
            val label = dow.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            val list = grouped[dow].orEmpty()
            if (list.isEmpty()) {
                BreakdownStat(dow.value.toString(), label, 0, 0, 0, 0.0, 0.0, 0.0)
            } else {
                statFor(dow.value.toString(), label, list)
            }
        }
    }

    private fun buildRHistogram(trades: List<TradeEntity>): List<HistogramBucket> {
        val rs = trades.mapNotNull { it.rMultiple }
        if (rs.isEmpty()) return emptyList()
        val defs = listOf(
            "<-2R" to { r: Double -> r < -2.0 },
            "-2..-1" to { r: Double -> r >= -2.0 && r < -1.0 },
            "-1..0" to { r: Double -> r >= -1.0 && r < 0.0 },
            "0..1R" to { r: Double -> r >= 0.0 && r < 1.0 },
            "1..2R" to { r: Double -> r >= 1.0 && r < 2.0 },
            "2..3R" to { r: Double -> r >= 2.0 && r < 3.0 },
            ">3R" to { r: Double -> r >= 3.0 }
        )
        return defs.mapIndexed { idx, (label, pred) ->
            HistogramBucket(label, rs.count(pred), isPositive = idx >= 3)
        }
    }

    private fun buildBreakdown(
        trades: List<TradeEntity>,
        grouper: (TradeEntity) -> Pair<String, String>
    ): List<BreakdownStat> {
        val groups = trades.groupBy { grouper(it) }
        return groups.map { (k, list) -> statFor(k.first, k.second, list) }
    }

    private fun statFor(key: String, label: String, list: List<TradeEntity>): BreakdownStat {
        val wins = list.count { it.netPnl > 0 }
        val losses = list.count { it.netPnl < 0 }
        val gp = list.filter { it.netPnl > 0 }.sumOf { it.netPnl }
        val gl = abs(list.filter { it.netPnl < 0 }.sumOf { it.netPnl })
        val pf = if (gl > 0) gp / gl else if (gp > 0) 99.9 else 0.0
        val rs = list.mapNotNull { it.rMultiple }
        return BreakdownStat(
            key = key,
            label = label,
            trades = list.size,
            wins = wins,
            losses = losses,
            netPnl = list.sumOf { it.netPnl },
            avgR = if (rs.isNotEmpty()) rs.average() else 0.0,
            profitFactor = pf
        )
    }
}
