package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TradeWithImages
import com.example.domain.AnalyticsSnapshot
import com.example.domain.BreakdownStat
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun CardHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = GlassTheme.colors.accent,
    trailing: (@Composable () -> Unit)? = null
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = g.textPrimary,
                    maxLines = 1
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = g.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun WinLossDistributionCard(
    snapshot: AnalyticsSnapshot,
    currency: String
) {
    val g = GlassTheme.colors
    val totalWL = snapshot.winningTrades + snapshot.losingTrades
    val winFrac = if (totalWL > 0) snapshot.winningTrades.toFloat() / totalWL else 0f

    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.CheckCircleOutline,
            title = "Win / Loss Distribution",
            tint = g.accent,
            trailing = {
                Text(
                    text = "${snapshot.winningTrades} winners · ${snapshot.losingTrades} losers",
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textSecondary
                )
            }
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(g.trackBg),
            contentAlignment = Alignment.Center
        ) {
            if (totalWL == 0) {
                Text(
                    text = "No closed trades",
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textTertiary
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth().height(30.dp)) {
                    if (winFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(winFrac)
                                .height(30.dp)
                                .background(g.profit),
                            contentAlignment = Alignment.Center
                        ) {
                            if (winFrac >= 0.18f) {
                                Text(
                                    "${(winFrac * 100).toInt()}%",
                                    style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    val lossFrac = (1f - winFrac)
                    if (lossFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(lossFrac)
                                .height(30.dp)
                                .background(g.loss),
                            contentAlignment = Alignment.Center
                        ) {
                            if (lossFrac >= 0.18f) {
                                Text(
                                    "${(lossFrac * 100).toInt()}%",
                                    style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DistributionStatTile(
                label = "GROSS PROFIT",
                value = Formatters.money(snapshot.grossProfit, currency, masked = g.privacyBlurBalances),
                valueColor = g.profit,
                modifier = Modifier.weight(1f)
            )
            DistributionStatTile(
                label = "GROSS LOSS",
                value = Formatters.money(-snapshot.grossLoss, currency, masked = g.privacyBlurBalances),
                valueColor = g.loss,
                modifier = Modifier.weight(1f)
            )
            DistributionStatTile(
                label = "NET RESULT",
                value = Formatters.money(snapshot.netPnl, currency, signed = false, masked = g.privacyBlurBalances),
                valueColor = if (snapshot.netPnl >= 0) g.profit else g.loss,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DistributionStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(g.surfaceInset)
            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
            color = g.textTertiary,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LongVsShortCard(
    snapshot: AnalyticsSnapshot,
    currency: String
) {
    val g = GlassTheme.colors
    val totalDir = snapshot.longTrades + snapshot.shortTrades
    val longFrac = if (totalDir > 0) snapshot.longTrades.toFloat() / totalDir else 0.5f

    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.AutoMirrored.Filled.CompareArrows,
            title = "Long vs Short",
            subtitle = "Performance by trade direction",
            tint = g.accent
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            if (longFrac > 0f) {
                Box(modifier = Modifier.weight(longFrac).height(8.dp).background(g.profit))
            }
            val shortFrac = (1f - longFrac)
            if (shortFrac > 0f) {
                Box(modifier = Modifier.weight(shortFrac).height(8.dp).background(g.loss))
            }
        }
        Spacer(Modifier.height(12.dp))
        DirectionSummaryRow(
            dotColor = g.profit,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            label = "Long",
            sub = "${snapshot.longTrades} trades · ${Formatters.percent(snapshot.longWinRate, 1)}",
            pnl = Formatters.money(snapshot.longNetPnl, currency, masked = g.privacyBlurBalances),
            pnlColor = if (snapshot.longNetPnl >= 0) g.profit else g.loss
        )
        Spacer(Modifier.height(8.dp))
        DirectionSummaryRow(
            dotColor = g.loss,
            icon = Icons.AutoMirrored.Filled.TrendingDown,
            label = "Short",
            sub = "${snapshot.shortTrades} trades · ${Formatters.percent(snapshot.shortWinRate, 1)}",
            pnl = Formatters.money(snapshot.shortNetPnl, currency, masked = g.privacyBlurBalances),
            pnlColor = if (snapshot.shortNetPnl >= 0) g.profit else g.loss
        )
    }
}

@Composable
private fun DirectionSummaryRow(
    dotColor: Color,
    icon: ImageVector,
    label: String,
    sub: String,
    pnl: String,
    pnlColor: Color
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(g.surfaceInset)
            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Icon(icon, contentDescription = null, tint = dotColor, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(sub, style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono), color = g.textSecondary)
            Text(
                pnl,
                style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                color = pnlColor
            )
        }
    }
}

@Composable
fun DayPerformanceCard(
    days: List<BreakdownStat>,
    currency: String
) {
    val g = GlassTheme.colors
    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.CalendarToday,
            title = "Day Performance",
            subtitle = "Find your best trading days",
            tint = g.accent
        )
        Spacer(Modifier.height(14.dp))
        DayPerformanceChart(days = days, currency = currency)
    }
}

@Composable
fun TopSymbolsCard(
    symbols: List<BreakdownStat>,
    currency: String
) {
    val g = GlassTheme.colors
    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.EmojiEvents,
            title = "Top Symbols",
            subtitle = "Best performing assets",
            tint = g.accent
        )
        Spacer(Modifier.height(12.dp))
        if (symbols.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No symbol data yet", style = MaterialTheme.typography.bodySmall, color = g.textTertiary)
            }
        } else {
            val maxAbs = symbols.maxOfOrNull { abs(it.netPnl) }?.takeIf { it > 0.01 } ?: 1.0
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                symbols.take(6).forEach { st ->
                    val col = if (st.netPnl >= 0) g.profit else g.loss
                    val frac = (abs(st.netPnl) / maxAbs).toFloat().coerceIn(0.06f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(st.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
                                Text(
                                    "${st.trades}t · WR ${Formatters.percent(st.winRate, 0)}",
                                    style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                                    color = g.textSecondary
                                )
                            }
                            Text(
                                Formatters.money(st.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                                style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                color = col
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(g.divider.copy(alpha = 0.5f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(col)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayTradesCard(
    selectedDate: LocalDate?,
    dayTrades: List<TradeWithImages>,
    accountColors: Map<Long, Color> = emptyMap(),
    currency: String,
    onOpenTradeDetail: (Long) -> Unit,
    onOpenInJournal: (LocalDate) -> Unit
) {
    val g = GlassTheme.colors
    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.Assignment,
            title = "Day Trades",
            subtitle = selectedDate?.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)),
            tint = g.accent,
            trailing = if (selectedDate != null && dayTrades.isNotEmpty()) {
                {
                    Text(
                        text = "Open in Journal",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = g.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenInJournal(selectedDate) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            } else null
        )
        Spacer(Modifier.height(10.dp))
        if (selectedDate == null || dayTrades.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = g.textTertiary, modifier = Modifier.size(30.dp))
                Text(
                    text = if (selectedDate == null) "Tap on a day with trades to view details" else "No trades logged on this day",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textTertiary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayTrades.forEach { twi ->
                    val t = twi.trade
                    val pnlCol = if (t.netPnl >= 0) g.profit else g.loss
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(g.surfaceInset)
                            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(10.dp))
                            .clickable { onOpenTradeDetail(t.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(t.instrument, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
                                Text(
                                    text = if (t.direction == "LONG") "BUY" else "SELL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (t.direction == "LONG") g.profit else g.loss
                                )
                                if (t.accountName.isNotBlank()) {
                                    SmallGlassChip(t.accountName, t.accountId?.let { accountColors[it] } ?: g.accentSecondary)
                                }
                            }
                            Text(
                                text = "${t.lotSize} lots · ${t.session.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.money(t.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                                style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                color = pnlCol
                            )
                            t.rMultiple?.let { r ->
                                Text(
                                    text = Formatters.rMultiple(r),
                                    style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                                    color = g.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YourStatsCard(
    snapshot: AnalyticsSnapshot,
    currency: String,
    rangeBadge: String
) {
    val g = GlassTheme.colors
    val pnlCol: (Double) -> Color = { if (it > 0) g.profit else if (it < 0) g.loss else g.textPrimary }

    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.Assignment,
            title = "Your Stats",
            tint = g.accent,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(g.accent.copy(alpha = 0.16f))
                        .border(0.75.dp, g.accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = rangeBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                        color = g.accent
                    )
                }
            }
        )
        Spacer(Modifier.height(14.dp))

        // Top 3-column Best / Worst / Average Month strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(g.surfaceInset)
                .border(0.75.dp, g.borderSubtle, RoundedCornerShape(12.dp))
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonthHighlightCell(
                label = "BEST MONTH",
                value = snapshot.bestMonthPnl?.let { Formatters.money(it, currency, masked = g.privacyBlurBalances) } ?: "—",
                sub = snapshot.bestMonthLabel.ifBlank { "No data" },
                valueColor = snapshot.bestMonthPnl?.let { if (it >= 0) g.profit else g.loss } ?: g.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(1.dp).height(44.dp).background(g.divider))
            MonthHighlightCell(
                label = "WORST MONTH",
                value = snapshot.worstMonthPnl?.let { Formatters.money(it, currency, masked = g.privacyBlurBalances) } ?: "—",
                sub = snapshot.worstMonthLabel.ifBlank { "No data" },
                valueColor = snapshot.worstMonthPnl?.let { if (it >= 0) g.profit else g.loss } ?: g.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.width(1.dp).height(44.dp).background(g.divider))
            MonthHighlightCell(
                label = "AVERAGE",
                value = Formatters.money(snapshot.avgMonthlyPnl, currency, masked = g.privacyBlurBalances),
                sub = "per Month",
                valueColor = if (snapshot.avgMonthlyPnl > 0) g.profit else if (snapshot.avgMonthlyPnl < 0) g.loss else g.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Full 27+ row hairline-divided stats ledger matching Screenshot 1
        val rows = listOf(
            Triple("Total P&L", Formatters.money(snapshot.netPnl, currency, masked = g.privacyBlurBalances), pnlCol(snapshot.netPnl).takeIf { snapshot.totalTrades > 0 } ?: g.profit),
            Triple("Average daily volume", "%.2f".format(snapshot.avgDailyVolume), g.textPrimary),
            Triple("Average winning trade", Formatters.money(snapshot.avgWin, currency, masked = g.privacyBlurBalances), g.profit),
            Triple("Average losing trade", Formatters.money(-snapshot.avgLoss, currency, masked = g.privacyBlurBalances), g.loss),
            Triple("Total number of trades", "${snapshot.totalTrades}", g.textPrimary),
            Triple("Number of winning trades", "${snapshot.winningTrades}", g.profit),
            Triple("Number of losing trades", "${snapshot.losingTrades}", g.loss),
            Triple("Number of break even trades", "${snapshot.breakevenTrades}", g.textPrimary),
            Triple("Max consecutive wins", "${snapshot.maxWinStreak}", g.profit),
            Triple("Max consecutive losses", "${snapshot.maxLossStreak}", g.loss),
            Triple("Total commissions", Formatters.money(-snapshot.totalCommissions, currency, masked = g.privacyBlurBalances), g.textPrimary),
            Triple("Total swap", Formatters.money(snapshot.totalSwap, currency, masked = g.privacyBlurBalances), g.textPrimary),
            Triple("Largest profit", Formatters.money(snapshot.bestTrade, currency, masked = g.privacyBlurBalances), g.profit),
            Triple("Largest loss", Formatters.money(snapshot.worstTrade, currency, masked = g.privacyBlurBalances), g.loss),
            Triple("Avg hold time (All)", if (snapshot.avgHoldMinutes > 0) Formatters.durationMins(snapshot.avgHoldMinutes) else "—", g.textPrimary),
            Triple("Avg hold time (Winners)", if (snapshot.avgHoldMinutesWinners > 0) Formatters.durationMins(snapshot.avgHoldMinutesWinners) else "—", g.profit),
            Triple("Avg hold time (Losers)", if (snapshot.avgHoldMinutesLosers > 0) Formatters.durationMins(snapshot.avgHoldMinutesLosers) else "—", g.loss),
            Triple("Open trades", "${snapshot.openTrades}", g.textPrimary),
            Triple("Total trading days", "${snapshot.totalTradingDays}", g.textPrimary),
            Triple("Winning days", "${snapshot.winningDays}", g.profit),
            Triple("Losing days", "${snapshot.losingDays}", g.loss),
            Triple("Breakeven days", "${snapshot.breakevenDays}", g.textPrimary),
            Triple("Max consecutive winning days", "${snapshot.maxConsecutiveWinningDays}", g.profit),
            Triple("Max consecutive losing days", "${snapshot.maxConsecutiveLosingDays}", g.loss),
            Triple("Average daily P&L", Formatters.money(snapshot.avgDailyPnl, currency, masked = g.privacyBlurBalances), if (snapshot.avgDailyPnl < 0) g.loss else g.profit),
            Triple("Average winning day P&L", Formatters.money(snapshot.avgWinningDayPnl, currency, masked = g.privacyBlurBalances), g.profit),
            Triple("Average losing day P&L", Formatters.money(snapshot.avgLosingDayPnl, currency, masked = g.privacyBlurBalances), g.loss),
            Triple("Recovery factor", "%.2f".format(snapshot.recoveryFactor), g.accent),
            Triple("Risk / Sharpe ratio", "%.2f".format(snapshot.riskSharpeRatio), g.accent),
            Triple("Rule adherence avg", if (snapshot.totalTrades > 0) "${"%.0f".format(snapshot.avgAdherence)}%" else "—", g.textPrimary)
        )

        rows.forEachIndexed { idx, (label, value, color) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = g.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = value,
                    style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                    color = color
                )
            }
            if (idx < rows.lastIndex) {
                HorizontalDivider(color = g.divider.copy(alpha = 0.65f), thickness = 0.6.dp)
            }
        }
    }
}

@Composable
private fun MonthHighlightCell(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
            color = g.textTertiary,
            maxLines = 1
        )
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = g.textTertiary,
            maxLines = 1
        )
    }
}

@Composable
fun RiskConsistencyCard(
    snapshot: AnalyticsSnapshot,
    currency: String
) {
    val g = GlassTheme.colors
    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.AutoMirrored.Filled.TrendingDown,
            title = "Risk & Consistency",
            tint = g.accent
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RiskMetricTile(
                label = "MAX DRAWDOWN",
                value = Formatters.money(-snapshot.maxDrawdownAmount, currency, masked = g.privacyBlurBalances),
                sub = "${"%.1f".format(snapshot.maxDrawdownPct)}% peak",
                color = if (snapshot.maxDrawdownAmount > 0) g.loss else g.textPrimary,
                modifier = Modifier.weight(1f)
            )
            RiskMetricTile(
                label = "RECOVERY FACTOR",
                value = if (snapshot.totalTrades == 0) "—" else "%.2f".format(snapshot.recoveryFactor),
                sub = "Net ÷ Max DD",
                color = when {
                    snapshot.recoveryFactor >= 2.0 -> g.profit
                    snapshot.recoveryFactor >= 1.0 -> g.accent
                    snapshot.totalTrades == 0 -> g.textPrimary
                    else -> g.warning
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RiskMetricTile(
                label = "SHARPE RATIO",
                value = if (snapshot.totalTrades < 2) "—" else "%.2f".format(snapshot.riskSharpeRatio),
                sub = "Return consistency",
                color = when {
                    snapshot.totalTrades < 2 -> g.textPrimary
                    snapshot.riskSharpeRatio >= 1.5 -> g.profit
                    snapshot.riskSharpeRatio >= 0.5 -> g.accent
                    else -> g.loss
                },
                modifier = Modifier.weight(1f)
            )
            RiskMetricTile(
                label = "EXPECTANCY (R)",
                value = if (snapshot.totalTrades == 0) "—" else Formatters.rMultiple(snapshot.expectancyR),
                sub = "Total ${Formatters.rMultiple(snapshot.totalR)}",
                color = if (snapshot.expectancyR >= 0) g.profit else g.loss,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RiskMetricTile(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(g.surfaceInset)
            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.45.sp),
            color = g.textTertiary,
            maxLines = 1
        )
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = g.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SessionEdgeCard(
    sessions: List<BreakdownStat>,
    currency: String
) {
    val g = GlassTheme.colors
    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.CalendarToday,
            title = "Session Edge",
            tint = g.accent
        )
        Spacer(Modifier.height(12.dp))
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No session data", style = MaterialTheme.typography.bodySmall, color = g.textTertiary)
            }
        } else {
            val maxAbs = sessions.maxOfOrNull { abs(it.netPnl) }?.takeIf { it > 0.01 } ?: 1.0
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sessions.forEach { st ->
                    val col = if (st.netPnl >= 0) g.profit else g.loss
                    val frac = (abs(st.netPnl) / maxAbs).toFloat().coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = "${st.trades}t · ${Formatters.percent(st.winRate, 0)} WR",
                                    style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                                    color = g.textSecondary
                                )
                            }
                            Text(
                                text = Formatters.money(st.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                                style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                color = col
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(g.trackBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(col)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeeDragCard(
    snapshot: AnalyticsSnapshot,
    currency: String
) {
    val g = GlassTheme.colors
    val grossPos = snapshot.grossProfit.coerceAtLeast(0.0)
    val totalCosts = snapshot.totalCommissions + abs(snapshot.totalSwap.coerceAtMost(0.0))
    val dragPct = if (grossPos > 0.01) (totalCosts / grossPos * 100.0).coerceIn(0.0, 100.0) else 0.0

    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.AutoMirrored.Filled.CompareArrows,
            title = "Cost & Fee Drag",
            tint = if (dragPct >= 20.0) g.warning else g.accent,
            trailing = {
                Text(
                    text = if (grossPos > 0.01) "${"%.1f".format(dragPct)}% of gross" else "—",
                    style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), g.tabularMono),
                    color = if (dragPct >= 20.0) g.warning else g.textSecondary
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(g.trackBg)
        ) {
            if (dragPct > 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((dragPct / 100.0).toFloat().coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (dragPct >= 20.0) g.warning else g.accent)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RiskMetricTile(
                label = "COMMISSIONS",
                value = Formatters.money(-snapshot.totalCommissions, currency, masked = g.privacyBlurBalances),
                sub = "Broker fees",
                color = if (snapshot.totalCommissions > 0) g.loss else g.textPrimary,
                modifier = Modifier.weight(1f)
            )
            RiskMetricTile(
                label = "SWAP",
                value = Formatters.money(snapshot.totalSwap, currency, signed = true, masked = g.privacyBlurBalances),
                sub = "Overnight carry",
                color = if (snapshot.totalSwap < 0) g.loss else if (snapshot.totalSwap > 0) g.profit else g.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ExecutionDisciplineCard(
    snapshot: AnalyticsSnapshot,
    currency: String
) {
    val g = GlassTheme.colors
    val adherence = snapshot.avgAdherence.coerceIn(0.0, 100.0)
    val adherenceCol = when {
        adherence >= 85.0 -> g.profit
        adherence >= 65.0 -> g.accent
        else -> g.warning
    }

    LiquidGlassCard(cornerRadius = 18.dp) {
        CardHeaderRow(
            icon = Icons.Filled.EmojiEvents,
            title = "Execution Discipline",
            tint = adherenceCol,
            trailing = {
                Text(
                    text = "${"%.0f".format(adherence)}% avg",
                    style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                    color = adherenceCol
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(g.trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((adherence / 100.0).toFloat().coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(adherenceCol)
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            snapshot.byAdherenceTier.forEach { st ->
                val col = if (st.netPnl >= 0) g.profit else g.loss
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(g.surfaceInset)
                        .border(0.75.dp, g.borderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = g.textPrimary
                        )
                        Text(
                            text = "${st.trades} trades · ${Formatters.percent(st.winRate, 0)} WR",
                            style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                            color = g.textSecondary
                        )
                    }
                    Text(
                        text = Formatters.money(st.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                        style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                        color = col
                    )
                }
            }
            snapshot.byMistake.firstOrNull()?.let { topLeak ->
                if (topLeak.netPnl < 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(g.loss.copy(alpha = if (g.isDark) 0.14f else 0.08f))
                            .border(0.75.dp, g.loss.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TOP LEAK",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                                color = g.loss
                            )
                            Text(
                                text = "${topLeak.label} (${topLeak.trades}×)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textPrimary
                            )
                        }
                        Text(
                            text = Formatters.money(topLeak.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                            style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                            color = g.loss
                        )
                    }
                }
            }
        }
    }
}

