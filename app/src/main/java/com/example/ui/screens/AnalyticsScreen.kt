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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AccountEntity
import com.example.data.local.TradeWithImages
import com.example.data.model.DateRangePreset
import com.example.data.model.OutcomeFilter
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsSnapshot
import com.example.domain.BreakdownStat
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.XtradeTopBar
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
    accounts: List<AccountEntity>,
    filter: AnalyticsFilterState,
    tradingDefaults: TradingDefaults,
    pinEnabled: Boolean = false,
    onStartWalkthrough: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onUpdateFilter: ((AnalyticsFilterState) -> AnalyticsFilterState) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenTradeDetail: (Long) -> Unit,
    onDrillDownDate: (LocalDate) -> Unit
) {
    val g = GlassTheme.colors
    var showInR by remember { mutableStateOf(false) }
    var drawdownMode by remember { mutableStateOf(false) }
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedCalendarDay by remember { mutableStateOf<LocalDate?>(null) }
    var breakdownTab by remember { mutableStateOf("Session") }
    val selectedAccount = remember(accounts, filter.accountId) {
        accounts.firstOrNull { it.id == filter.accountId }
    }
    val accountColorMap = remember(accounts) {
        accounts.associate { it.id to accountColorForIndex(it.colorIndex) }
    }
    val cur = selectedAccount?.currency
        ?: accounts.firstOrNull { it.isDefault }?.currency
        ?: tradingDefaults.baseCurrency
    val zone = remember(tradingDefaults.displayTimezone) {
        try {
            ZoneId.of(tradingDefaults.displayTimezone)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }
    }

    val dayTrades = remember(trades, selectedCalendarDay, filter.accountId, zone) {
        val d = selectedCalendarDay ?: return@remember emptyList()
        trades.filter { twi ->
            (filter.accountId == null || twi.trade.accountId == filter.accountId) &&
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
        // 1. Unified Top Navigation Bar
        item {
            XtradeTopBar(
                title = "Analytics",
                subtitle = "${snapshot.totalTrades} closed trades · ${filter.dateRange.label} window",
                pinEnabled = pinEnabled,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow
            )
        }

        // 2. Four Structured Dropdown Filter Selectors (2x2 Grid)
        item {
            var periodMenu by remember { mutableStateOf(false) }
            var outcomeMenu by remember { mutableStateOf(false) }
            var accountMenu by remember { mutableStateOf(false) }
            var directionMenu by remember { mutableStateOf(false) }

            val hasActiveFilters = filter.dateRange != DateRangePreset.D30 ||
                filter.outcome != OutcomeFilter.ALL ||
                filter.accountId != null ||
                filter.direction != null

            val accountLabel = selectedAccount?.name ?: "All Accounts"
            val directionLabel = when (filter.direction) {
                "LONG" -> "Long Only"
                "SHORT" -> "Short Only"
                else -> "All Sides"
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dropdown 1: Period
                    Box(modifier = Modifier.weight(1f)) {
                        AnalyticsDropdownTrigger(
                            label = "PERIOD",
                            value = filter.dateRange.label,
                            isActive = filter.dateRange != DateRangePreset.D30,
                            activeColor = g.accent,
                            onClick = { periodMenu = true },
                            modifier = Modifier.testTag("filter_period_dropdown")
                        )
                        DropdownMenu(
                            expanded = periodMenu,
                            onDismissRequest = { periodMenu = false },
                            modifier = Modifier.background(g.surfaceSolid)
                        ) {
                            DateRangePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = preset.label,
                                            color = if (filter.dateRange == preset) g.accent else g.textPrimary,
                                            fontWeight = if (filter.dateRange == preset) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (filter.dateRange == preset) {
                                        { Icon(Icons.Filled.Check, null, tint = g.accent, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateFilter { it.copy(dateRange = preset) }
                                        periodMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Dropdown 2: Outcome
                    Box(modifier = Modifier.weight(1f)) {
                        val outcomeTint = when (filter.outcome) {
                            OutcomeFilter.WINNERS -> g.profit
                            OutcomeFilter.LOSERS -> g.loss
                            OutcomeFilter.ALL -> g.accent
                        }
                        AnalyticsDropdownTrigger(
                            label = "OUTCOME",
                            value = filter.outcome.label,
                            isActive = filter.outcome != OutcomeFilter.ALL,
                            activeColor = outcomeTint,
                            onClick = { outcomeMenu = true },
                            modifier = Modifier.testTag("filter_outcome_dropdown")
                        )
                        DropdownMenu(
                            expanded = outcomeMenu,
                            onDismissRequest = { outcomeMenu = false },
                            modifier = Modifier.background(g.surfaceSolid)
                        ) {
                            OutcomeFilter.entries.forEach { out ->
                                val col = when (out) {
                                    OutcomeFilter.WINNERS -> g.profit
                                    OutcomeFilter.LOSERS -> g.loss
                                    OutcomeFilter.ALL -> g.accent
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = out.label,
                                            color = if (filter.outcome == out) col else g.textPrimary,
                                            fontWeight = if (filter.outcome == out) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (filter.outcome == out) {
                                        { Icon(Icons.Filled.Check, null, tint = col, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateFilter { it.copy(outcome = out) }
                                        outcomeMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dropdown 3: Account
                    Box(modifier = Modifier.weight(1f)) {
                        val accTint = selectedAccount?.let { accountColorForIndex(it.colorIndex) } ?: g.accent
                        AnalyticsDropdownTrigger(
                            label = "ACCOUNT",
                            value = accountLabel,
                            isActive = filter.accountId != null,
                            activeColor = accTint,
                            dotColor = selectedAccount?.let { accountColorForIndex(it.colorIndex) },
                            onClick = { accountMenu = true },
                            modifier = Modifier.testTag("filter_account_dropdown")
                        )
                        DropdownMenu(
                            expanded = accountMenu,
                            onDismissRequest = { accountMenu = false },
                            modifier = Modifier.background(g.surfaceSolid)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "All Accounts",
                                        color = if (filter.accountId == null) g.accent else g.textPrimary,
                                        fontWeight = if (filter.accountId == null) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (filter.accountId == null) {
                                    { Icon(Icons.Filled.Check, null, tint = g.accent, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onUpdateFilter { it.copy(accountId = null) }
                                    accountMenu = false
                                }
                            )
                            accounts.forEach { acc ->
                                val col = accountColorForIndex(acc.colorIndex)
                                val isSel = filter.accountId == acc.id
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(col)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = acc.name,
                                            color = if (isSel) col else g.textPrimary,
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (isSel) {
                                        { Icon(Icons.Filled.Check, null, tint = col, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateFilter { it.copy(accountId = acc.id) }
                                        accountMenu = false
                                    }
                                )
                            }
                            HorizontalDivider(color = g.divider.copy(alpha = 0.6f))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Manage Accounts…",
                                        color = g.accent,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    accountMenu = false
                                    onOpenAccounts()
                                }
                            )
                        }
                    }

                    // Dropdown 4: Direction
                    Box(modifier = Modifier.weight(1f)) {
                        val dirTint = when (filter.direction) {
                            "LONG" -> g.profit
                            "SHORT" -> g.loss
                            else -> g.accent
                        }
                        AnalyticsDropdownTrigger(
                            label = "DIRECTION",
                            value = directionLabel,
                            isActive = filter.direction != null,
                            activeColor = dirTint,
                            onClick = { directionMenu = true },
                            modifier = Modifier.testTag("filter_direction_dropdown")
                        )
                        DropdownMenu(
                            expanded = directionMenu,
                            onDismissRequest = { directionMenu = false },
                            modifier = Modifier.background(g.surfaceSolid)
                        ) {
                            listOf(null to "All Sides", "LONG" to "Long Only", "SHORT" to "Short Only").forEach { (key, label) ->
                                val col = when (key) {
                                    "LONG" -> g.profit
                                    "SHORT" -> g.loss
                                    else -> g.accent
                                }
                                val isSel = filter.direction == key
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (isSel) col else g.textPrimary,
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (isSel) {
                                        { Icon(Icons.Filled.Check, null, tint = col, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateFilter { it.copy(direction = key) }
                                        directionMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (hasActiveFilters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Reset filters",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = g.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateFilter {
                                        it.copy(
                                            dateRange = DateRangePreset.D30,
                                            outcome = OutcomeFilter.ALL,
                                            accountId = null,
                                            direction = null,
                                            assetClass = null
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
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
                                .background(g.surfaceInset)
                                .border(0.75.dp, g.borderSubtle, RoundedCornerShape(10.dp))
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

        // 5. Risk & Consistency Profile
        item {
            RiskConsistencyCard(snapshot = snapshot, currency = cur)
        }

        // 6. Win / Loss Distribution
        item {
            WinLossDistributionCard(snapshot = snapshot, currency = cur)
        }

        // 7. Long vs Short
        item {
            LongVsShortCard(snapshot = snapshot, currency = cur)
        }

        // 8. Session Edge
        if (snapshot.totalTrades > 0) {
            item {
                SessionEdgeCard(sessions = snapshot.bySession, currency = cur)
            }
        }

        // 9. Day Performance (Mon–Sun diverging horizontal bars)
        item {
            DayPerformanceCard(days = snapshot.byDayOfWeek, currency = cur)
        }

        // 10. Top Symbols
        item {
            TopSymbolsCard(symbols = snapshot.byInstrument, currency = cur)
        }

        // 11. Fee & Cost Drag + Execution Discipline
        if (snapshot.totalTrades > 0) {
            item {
                FeeDragCard(snapshot = snapshot, currency = cur)
            }
            item {
                ExecutionDisciplineCard(snapshot = snapshot, currency = cur)
            }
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
                                "Calendar",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textPrimary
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
                accountColors = accountColorMap,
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
                    Spacer(Modifier.height(12.dp))
                    RHistogramChart(buckets = snapshot.rHistogram)
                }
            }
        }

        if (snapshot.hourDayMatrix.isNotEmpty()) {
            item {
                LiquidGlassCard(cornerRadius = 18.dp) {
                    Text("Day × Hour Matrix", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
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
private fun AnalyticsDropdownTrigger(
    label: String,
    value: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null
) {
    val g = GlassTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) activeColor.copy(alpha = if (g.isDark) 0.14f else 0.08f) else g.surfaceSolid)
            .border(
                width = 0.85.dp,
                color = if (isActive) activeColor.copy(alpha = 0.45f) else g.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.55.sp),
                color = if (isActive) activeColor else g.textTertiary,
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(dotColor)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = g.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = if (isActive) activeColor else g.textSecondary,
            modifier = Modifier.size(18.dp)
        )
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
