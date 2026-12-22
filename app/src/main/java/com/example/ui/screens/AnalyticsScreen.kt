package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TradeWithImages
import com.example.data.model.AssetClass
import com.example.data.model.DateRangePreset
import com.example.data.model.OutcomeFilter
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsSnapshot
import com.example.domain.BreakdownStat
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import com.example.viewmodel.AnalyticsFilterState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    snapshot: AnalyticsSnapshot,
    trades: List<TradeWithImages>,
    filter: AnalyticsFilterState,
    tradingDefaults: TradingDefaults,
    onUpdateFilter: ((AnalyticsFilterState) -> AnalyticsFilterState) -> Unit,
    onOpenTradeDetail: (Long) -> Unit,
    onDrillDownDate: (LocalDate) -> Unit
) {
    val g = GlassTheme.colors
    var showInR by remember { mutableStateOf(false) }
    var drawdownMode by remember { mutableStateOf(false) }
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedCalendarDay by remember { mutableStateOf<LocalDate?>(null) }
    var breakdownTab by remember { mutableStateOf("Session") }
    val cur = tradingDefaults.baseCurrency
    val zone = remember(tradingDefaults.displayTimezone) {
        try {
            ZoneId.of(tradingDefaults.displayTimezone)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }
    }

    val dayTrades = remember(trades, selectedCalendarDay, zone) {
        val d = selectedCalendarDay ?: return@remember emptyList()
        trades.filter { twi ->
            Instant.ofEpochMilli(twi.trade.entryTimeMillis).atZone(zone).toLocalDate() == d
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                    contentDescription = null,
                    tint = g.accent,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Performance Analytics",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = g.textPrimary
                    )
                    Text(
                        text = "${snapshot.totalTrades} closed trades · ${filter.dateRange.label} window",
                        style = MaterialTheme.typography.bodySmall,
                        color = g.textSecondary
                    )
                }
            }
        }

        // 2. Date Range & Outcome Filter Bars (matching Screenshot 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (g.isDark) Color(0xFF0E1016) else g.glassSurfaceSubtle)
                        .border(0.7.dp, g.divider, RoundedCornerShape(14.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DateRangePreset.entries.forEach { preset ->
                        FilterBarTab(
                            label = preset.label,
                            selected = filter.dateRange == preset,
                            activeColor = g.accent,
                            onClick = { onUpdateFilter { it.copy(dateRange = preset) } }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (g.isDark) Color(0xFF0E1016) else g.glassSurfaceSubtle)
                        .border(0.7.dp, g.divider, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutcomeFilter.entries.forEach { out ->
                        val icon = when (out) {
                            OutcomeFilter.ALL -> null
                            OutcomeFilter.WINNERS -> Icons.Filled.Check
                            OutcomeFilter.LOSERS -> Icons.Filled.Close
                        }
                        val tint = when (out) {
                            OutcomeFilter.ALL -> g.accent
                            OutcomeFilter.WINNERS -> g.profit
                            OutcomeFilter.LOSERS -> g.loss
                        }
                        FilterBarTab(
                            label = out.label,
                            selected = filter.outcome == out,
                            activeColor = tint,
                            leadingIcon = icon,
                            onClick = { onUpdateFilter { it.copy(outcome = out) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Compact asset & direction pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassPill("All Assets", filter.assetClass == null, {
                        onUpdateFilter { it.copy(assetClass = null) }
                    })
                    AssetClass.entries.forEach { ac ->
                        LiquidGlassPill(ac.label, filter.assetClass == ac, {
                            onUpdateFilter { it.copy(assetClass = if (it.assetClass == ac) null else ac) }
                        })
                    }
                    LiquidGlassPill("Long", filter.direction == "LONG", {
                        onUpdateFilter { it.copy(direction = if (it.direction == "LONG") null else "LONG") }
                    }, tintColor = g.profit)
                    LiquidGlassPill("Short", filter.direction == "SHORT", {
                        onUpdateFilter { it.copy(direction = if (it.direction == "SHORT") null else "SHORT") }
                    }, tintColor = g.loss)
                }
            }
        }

        // 3. 2x2 Hero KPI Card (always visible, matches Screenshot 3!)
        item {
            LiquidGlassCard(elevated = true, cornerRadius = 18.dp, contentPadding = PaddingValues(0.dp)) {
                val pfStatus = when {
                    snapshot.profitFactor >= 2.0 -> "Elite"
                    snapshot.profitFactor >= 1.5 -> "Strong"
                    snapshot.profitFactor >= 1.0 -> "Break-even"
                    else -> "Needs work"
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    HeroKpiCell(
                        label = "TOTAL P&L",
                        value = Formatters.money(snapshot.netPnl, cur, signed = false, masked = g.privacyBlurBalances),
                        valueColor = if (snapshot.netPnl < 0) g.loss else g.profit,
                        sub = "From ${snapshot.totalTrades} closed trades",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.padding(vertical = 12.dp).size(width = 1.dp, height = 74.dp).background(g.divider))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "WIN RATE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                            color = g.textSecondary
                        )
                        Text(
                            text = Formatters.percent(snapshot.winRate, 1),
                            style = numericTextStyle(MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                            color = if (snapshot.winRate >= 50.0) g.profit else g.loss,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(g.loss.copy(alpha = 0.85f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((snapshot.winRate / 100.0).toFloat().coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(g.profit)
                            )
                        }
                        Text(
                            "${snapshot.winningTrades} wins · ${snapshot.losingTrades} losses",
                            style = MaterialTheme.typography.labelSmall,
                            color = g.textTertiary
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(g.divider))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "PROFIT FACTOR",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                            color = g.textSecondary
                        )
                        Text(
                            text = "%.2f".format(snapshot.profitFactor),
                            style = numericTextStyle(MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                            color = if (snapshot.profitFactor >= 1.5) g.profit else if (snapshot.profitFactor >= 1.0) g.warning else g.loss,
                            maxLines = 1
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (snapshot.profitFactor < 1.0) {
                                Icon(Icons.Filled.WarningAmber, null, tint = g.textTertiary, modifier = Modifier.size(13.dp))
                            }
                            Text(pfStatus, style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
                        }
                    }
                    Box(modifier = Modifier.padding(vertical = 12.dp).size(width = 1.dp, height = 74.dp).background(g.divider))
                    HeroKpiCell(
                        label = "EXPECTANCY",
                        value = Formatters.money(snapshot.expectancyAmount, cur, signed = false, masked = g.privacyBlurBalances),
                        valueColor = if (snapshot.expectancyAmount < 0) g.loss else g.profit,
                        sub = "Expected profit per trade",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Equity Curve Card + 4x2 Mini Stats Grid (matching Screenshot 3!)
        item {
            LiquidGlassCard(elevated = true, cornerRadius = 18.dp) {
                CardHeaderRow(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    title = "Equity Curve",
                    subtitle = if (drawdownMode) "Peak-to-trough drawdown" else if (showInR) "Cumulative ${Formatters.rMultiple(snapshot.totalR)}" else "Cumulative P&L progression",
                    tint = g.accent,
                    trailing = {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (g.isDark) Color(0xFF0A0C10) else g.glassSurfaceSubtle)
                                .border(0.6.dp, g.divider, RoundedCornerShape(10.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            MiniSegPill("Equity", !drawdownMode, g.accent) { drawdownMode = false }
                            MiniSegPill("Drawdown", drawdownMode, g.loss) { drawdownMode = true }
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                if (snapshot.equityCurve.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = g.textTertiary.copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Complete trades to see your equity curve",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textTertiary
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        LiquidGlassPill(if (showInR) "Unit: R" else "Unit: $cur", true, { showInR = !showInR })
                    }
                    Spacer(Modifier.height(4.dp))
                    EquityDrawdownCanvas(
                        points = snapshot.equityCurve,
                        showInR = showInR,
                        drawdownMode = drawdownMode
                    )
                }

                Spacer(Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(g.divider))
                Spacer(Modifier.height(10.dp))

                // 4x2 Mini Stats Grid directly below curve
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniMetricCell("AVG WINNER", Formatters.money(snapshot.avgWin, cur, masked = g.privacyBlurBalances), g.profit, Modifier.weight(1f))
                    MiniMetricCell("AVG LOSER", Formatters.money(-snapshot.avgLoss, cur, masked = g.privacyBlurBalances), g.loss, Modifier.weight(1f))
                    MiniMetricCell("BEST TRADE", Formatters.money(snapshot.bestTrade, cur, masked = g.privacyBlurBalances), g.profit, Modifier.weight(1f))
                    MiniMetricCell("WORST TRADE", Formatters.money(snapshot.worstTrade, cur, masked = g.privacyBlurBalances), g.loss, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(g.divider.copy(alpha = 0.6f)))
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniMetricCell("WIN STREAK", "${snapshot.maxWinStreak}", g.textPrimary, Modifier.weight(1f))
                    MiniMetricCell("LOSS STREAK", "${snapshot.maxLossStreak}", g.textPrimary, Modifier.weight(1f))
                    MiniMetricCell("RISK:REWARD", "1:${"%.2f".format(snapshot.payoffRatio)}", g.loss.takeIf { snapshot.payoffRatio < 1.0 } ?: g.profit, Modifier.weight(1f))
                    MiniMetricCell("OPEN TRADES", "${snapshot.openTrades}", g.textPrimary, Modifier.weight(1f))
                }
            }
        }

        // 5. Win / Loss Distribution
        item {
            WinLossDistributionCard(snapshot = snapshot, currency = cur)
        }

        // 6. Long vs Short
        item {
            LongVsShortCard(snapshot = snapshot, currency = cur)
        }

        // 7. Day Performance (Mon–Sun diverging horizontal bars)
        item {
            DayPerformanceCard(days = snapshot.byDayOfWeek, currency = cur)
        }

        // 8. Top Symbols
        item {
            TopSymbolsCard(symbols = snapshot.byInstrument, currency = cur)
        }

        // 9. Trading Calendar with WEEKLY column & legend (matching Screenshot 2!)
        item {
            LiquidGlassCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, null, tint = g.accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                "Trading Calendar",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textPrimary
                            )
                            Text(
                                "Daily P&L heatmap — tap a day to see its trades",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { activeMonth = activeMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = g.textPrimary, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = activeMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = g.textPrimary
                        )
                        IconButton(onClick = { activeMonth = activeMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = g.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CalendarHeatmapGrid(
                    month = activeMonth,
                    dailyMap = snapshot.dailyMap,
                    selectedDate = selectedCalendarDay,
                    currency = cur,
                    onDayClick = { date ->
                        selectedCalendarDay = if (selectedCalendarDay == date) null else date
                    }
                )
            }
        }

        // 10. Day Trades (inline beneath calendar, matching Screenshot 2!)
        item {
            DayTradesCard(
                selectedDate = selectedCalendarDay,
                dayTrades = dayTrades,
                currency = cur,
                onOpenTradeDetail = onOpenTradeDetail,
                onOpenInJournal = onDrillDownDate
            )
        }

        // 11. Your Stats (full 27+ row stats ledger + Best/Worst/Average Month strip!)
        item {
            YourStatsCard(
                snapshot = snapshot,
                currency = cur,
                rangeBadge = filter.dateRange.badge
            )
        }

        // 12. Preserved Advanced Visual Breakdowns (when trades exist)
        if (snapshot.monthlyBars.isNotEmpty()) {
            item {
                LiquidGlassCard(cornerRadius = 18.dp) {
                    Text("Monthly P&L", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    PeriodBarChart(bars = snapshot.monthlyBars, currency = cur)
                }
            }
        }

        if (snapshot.rHistogram.any { it.count > 0 }) {
            item {
                LiquidGlassCard(cornerRadius = 18.dp) {
                    Text("R-Multiple Distribution", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Text("Spot whether you cut winners early or let losers run past -1R.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    RHistogramChart(buckets = snapshot.rHistogram)
                }
            }
        }

        if (snapshot.hourDayMatrix.isNotEmpty()) {
            item {
                LiquidGlassCard(cornerRadius = 18.dp) {
                    Text("Day × Hour Edge Matrix", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Text("Highlighted cells reveal your strongest execution windows.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    DayHourMatrixGrid(matrix = snapshot.hourDayMatrix)
                }
            }
        }

        if (snapshot.totalTrades > 0) {
            item {
                GlassSectionHeader(title = "Edge & Leak Breakdowns")
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Session", "Instrument", "Playbook", "Mistakes", "Emotion", "Rules", "Hold Time", "Weekday").forEach { tab ->
                        LiquidGlassPill(tab, breakdownTab == tab, { breakdownTab = tab })
                    }
                }
            }
            item {
                val stats: List<BreakdownStat> = when (breakdownTab) {
                    "Session" -> snapshot.bySession
                    "Instrument" -> snapshot.byInstrument
                    "Playbook" -> snapshot.byPlaybook
                    "Mistakes" -> snapshot.byMistake
                    "Emotion" -> snapshot.byEmotion
                    "Rules" -> snapshot.byAdherenceTier
                    "Hold Time" -> snapshot.byHoldDuration
                    else -> snapshot.byDayOfWeek
                }
                LiquidGlassCard(cornerRadius = 18.dp) {
                    if (stats.isEmpty()) {
                        Text("No data tagged for $breakdownTab yet.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                    } else {
                        val maxAbs = stats.maxOfOrNull { abs(it.netPnl) }?.takeIf { it > 0.01 } ?: 1.0
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            stats.forEach { st ->
                                BreakdownBarRow(stat = st, maxAbs = maxAbs, currency = cur)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterBarTab(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val g = GlassTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) Color.White else g.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else g.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniSegPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val g = GlassTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else g.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun HeroKpiCell(
    label: String,
    value: String,
    valueColor: Color,
    sub: String,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
            color = g.textSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = g.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.3.sp),
            color = g.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreakdownBarRow(
    stat: BreakdownStat,
    maxAbs: Double,
    currency: String
) {
    val g = GlassTheme.colors
    val pnlCol = if (stat.netPnl >= 0) g.profit else g.loss
    val frac = (abs(stat.netPnl) / maxAbs).toFloat().coerceIn(0.04f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stat.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary, maxLines = 1)
                Text(
                    text = "${stat.trades}t · WR ${Formatters.percent(stat.winRate, 0)} · PF ${"%.2f".format(stat.profitFactor)} · Avg ${Formatters.rMultiple(stat.avgR)}",
                    style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                    color = g.textSecondary
                )
            }
            Text(
                text = Formatters.money(stat.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                color = pnlCol
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(g.divider.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(pnlCol)
            )
        }
    }
}
