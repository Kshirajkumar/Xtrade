package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssetClass
import com.example.data.model.TradeDirection
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsSnapshot
import com.example.domain.InstrumentCatalog
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.XtradeTopBar
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class ToolSuiteTab(val label: String) {
    MONTE_CARLO("Monte Carlo"),
    PIP_CALC("Pips & Lots"),
    UPCOMING("Upcoming")
}

private data class MonteCarloSummary(
    val samplePaths: List<List<Double>>,
    val medianCurve: List<Double>,
    val upper90Curve: List<Double>,
    val lower10Curve: List<Double>,
    val medianFinalEquity: Double,
    val best90Equity: Double,
    val worst10Equity: Double,
    val worstMaxDrawdownPct: Double,
    val ruinProbabilityPct: Double
)

private data class UpcomingToolItem(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val tag: String,
    val tintKind: Int
)

@Composable
fun ToolsScreen(
    snapshot: AnalyticsSnapshot,
    tradingDefaults: TradingDefaults,
    pinEnabled: Boolean,
    onBack: () -> Unit,
    onStartWalkthrough: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit
) {
    val g = GlassTheme.colors
    var activeTab by remember { mutableStateOf(ToolSuiteTab.MONTE_CARLO) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            XtradeTopBar(
                title = "Tools",
                subtitle = "Simulators, pip math & utilities",
                pinEnabled = pinEnabled,
                onBack = onBack,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow
            )
        }

        item {
            LiquidGlassSegmentedControl(
                options = ToolSuiteTab.entries,
                selectedOption = activeTab,
                labelProvider = { it.label },
                onSelect = { activeTab = it },
                modifier = Modifier.testTag("tools_tab_selector")
            )
        }

        item {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                label = "tools_tab_body"
            ) { tab ->
                when (tab) {
                    ToolSuiteTab.MONTE_CARLO -> MonteCarloToolView(
                        snapshot = snapshot,
                        currency = tradingDefaults.baseCurrency,
                        defaultBalance = tradingDefaults.startingBalance
                    )
                    ToolSuiteTab.PIP_CALC -> PipCalculatorToolView(
                        currency = tradingDefaults.baseCurrency,
                        defaultBalance = tradingDefaults.startingBalance
                    )
                    ToolSuiteTab.UPCOMING -> UpcomingToolsListView()
                }
            }
        }
    }
}

@Composable
private fun MonteCarloToolView(
    snapshot: AnalyticsSnapshot,
    currency: String,
    defaultBalance: Double
) {
    val g = GlassTheme.colors
    var capital by remember { mutableStateOf(defaultBalance.takeIf { it > 0 }?.toInt()?.toString() ?: "10000") }
    var winRatePct by remember { mutableFloatStateOf(snapshot.winRate.takeIf { snapshot.totalTrades >= 3 }?.toFloat()?.coerceIn(20f, 85f) ?: 52f) }
    var rewardRisk by remember {
        val defaultRr = if (snapshot.payoffRatio > 0.2 && snapshot.totalTrades >= 3) snapshot.payoffRatio.toFloat().coerceIn(0.6f, 4.0f) else 1.8f
        mutableFloatStateOf(defaultRr)
    }
    var riskPct by remember { mutableFloatStateOf(1.0f) }
    var tradeHorizon by remember { mutableIntStateOf(100) }
    var maxDdThreshold by remember { mutableFloatStateOf(10f) }
    var simSeed by remember { mutableIntStateOf(1) }

    val startCap = (capital.toDoubleOrNull() ?: 10000.0).coerceAtLeast(100.0)
    val mc = remember(startCap, winRatePct, rewardRisk, riskPct, tradeHorizon, maxDdThreshold, simSeed) {
        runMonteCarloSimulation(
            startingBalance = startCap,
            winProbability = (winRatePct / 100.0).coerceIn(0.05, 0.95),
            rewardToRisk = rewardRisk.toDouble(),
            riskPercent = riskPct.toDouble(),
            trades = tradeHorizon,
            ruinDrawdownPct = maxDdThreshold.toDouble(),
            seed = simSeed
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Fan Chart & Outcome Card
        LiquidGlassCard(elevated = true, cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIconBadge(Icons.Filled.AutoGraph, g.accent, size = 34)
                    Column {
                        Text(
                            text = "Monte Carlo Fan",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = g.textPrimary
                        )
                        Text(
                            text = "250 paths · $tradeHorizon trades",
                            style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                            color = g.textSecondary
                        )
                    }
                }
                LiquidGlassPill(
                    label = "Re-Run",
                    selected = true,
                    leadingIcon = Icons.Filled.Refresh,
                    onClick = { simSeed++ },
                    modifier = Modifier.testTag("mc_rerun_button")
                )
            }

            Spacer(Modifier.height(12.dp))

            // Multi-path Simulation Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(g.surfaceInset)
                    .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                val pathCol = g.accent.copy(alpha = if (g.isDark) 0.14f else 0.12f)
                val upperCol = g.profit
                val medianCol = g.accent
                val lowerCol = g.loss
                val ruinLineCol = g.warning.copy(alpha = 0.7f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val allVals = mc.upper90Curve + mc.lower10Curve + mc.samplePaths.flatten()
                    val minV = (allVals.minOrNull() ?: 0.0).coerceAtMost(startCap * (1.0 - maxDdThreshold / 100.0))
                    val maxV = (allVals.maxOrNull() ?: startCap * 1.2).coerceAtLeast(startCap * 1.05)
                    val span = (maxV - minV).coerceAtLeast(1.0)

                    fun pointAt(idx: Int, count: Int, v: Double): Offset {
                        val x = if (count <= 1) 0f else (idx.toFloat() / (count - 1)) * size.width
                        val y = size.height - (((v - minV) / span).toFloat() * size.height)
                        return Offset(x, y)
                    }

                    // Ruin threshold dashed line
                    val ruinBal = startCap * (1.0 - maxDdThreshold / 100.0)
                    val ruinY = size.height - (((ruinBal - minV) / span).toFloat() * size.height)
                    if (ruinY in 0f..size.height) {
                        drawLine(
                            color = ruinLineCol,
                            start = Offset(0f, ruinY),
                            end = Offset(size.width, ruinY),
                            strokeWidth = 1.4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    // Sample individual paths
                    mc.samplePaths.forEach { series ->
                        val p = Path()
                        series.forEachIndexed { idx, v ->
                            val pt = pointAt(idx, series.size, v)
                            if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                        }
                        drawPath(p, color = pathCol, style = Stroke(width = 1.4f))
                    }

                    // 90th / 50th / 10th Percentile curves
                    listOf(
                        mc.lower10Curve to lowerCol,
                        mc.upper90Curve to upperCol,
                        mc.medianCurve to medianCol
                    ).forEach { (curve, color) ->
                        val p = Path()
                        curve.forEachIndexed { idx, v ->
                            val pt = pointAt(idx, curve.size, v)
                            if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            p,
                            color = color,
                            style = Stroke(width = if (color == medianCol) 4.5f else 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallGlassChip("90th", g.profit)
                    SmallGlassChip("Median", g.accent)
                    SmallGlassChip("10th", g.loss)
                }
            }

            Spacer(Modifier.height(12.dp))

            // 2x2 Summary Analysis Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolMetricBox(
                    label = "MEDIAN FINAL",
                    value = Formatters.money(mc.medianFinalEquity, currency),
                    sub = Formatters.money(mc.medianFinalEquity - startCap, currency, signed = true),
                    color = if (mc.medianFinalEquity >= startCap) g.profit else g.loss,
                    modifier = Modifier.weight(1f)
                )
                ToolMetricBox(
                    label = "90TH PERCENTILE",
                    value = Formatters.money(mc.best90Equity, currency),
                    sub = "10th: ${Formatters.money(mc.worst10Equity, currency)}",
                    color = g.profit,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolMetricBox(
                    label = "MAX DRAWDOWN (95%)",
                    value = "-${"%.1f".format(mc.worstMaxDrawdownPct)}%",
                    sub = "Worst 5% tail DD",
                    color = if (mc.worstMaxDrawdownPct >= maxDdThreshold) g.loss else g.warning,
                    modifier = Modifier.weight(1f)
                )
                ToolMetricBox(
                    label = "BREACH PROBABILITY",
                    value = "${"%.1f".format(mc.ruinProbabilityPct)}%",
                    sub = "At -${maxDdThreshold.toInt()}% limit",
                    color = if (mc.ruinProbabilityPct <= 5.0) g.profit else if (mc.ruinProbabilityPct <= 20.0) g.warning else g.loss,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Simulation Parameters Card
        LiquidGlassCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Parameters",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = g.textPrimary
                )
                if (snapshot.totalTrades >= 3) {
                    LiquidGlassPill(
                        label = "Sync From Stats",
                        selected = false,
                        onClick = {
                            winRatePct = snapshot.winRate.toFloat().coerceIn(20f, 85f)
                            rewardRisk = snapshot.payoffRatio.toFloat().coerceIn(0.6f, 4.0f)
                        },
                        tintColor = g.accent
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            GlassField(
                label = "Starting Equity ($currency)",
                value = capital,
                onValueChange = { capital = it.filter { ch -> ch.isDigit() || ch == '.' } },
                keyboardType = KeyboardType.Decimal
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("5000", "10000", "25000", "50000", "100000").forEach { preset ->
                    LiquidGlassPill("$$preset", capital == preset, { capital = preset })
                }
            }

            Spacer(Modifier.height(12.dp))
            ParamSliderRow(
                label = "Win Rate",
                valueText = "${winRatePct.roundToInt()}%",
                value = winRatePct,
                range = 20f..85f,
                onValueChange = { winRatePct = it }
            )
            ParamSliderRow(
                label = "Reward : Risk",
                valueText = "1 : ${"%.1f".format(rewardRisk)}",
                value = rewardRisk,
                range = 0.5f..4.0f,
                onValueChange = { rewardRisk = it }
            )
            ParamSliderRow(
                label = "Risk per Trade",
                valueText = "${"%.2f".format(riskPct)}%",
                value = riskPct,
                range = 0.25f..3.0f,
                onValueChange = { riskPct = it }
            )
            ParamSliderRow(
                label = "Drawdown Breach Limit",
                valueText = "${maxDdThreshold.roundToInt()}%",
                value = maxDdThreshold,
                range = 3f..25f,
                onValueChange = { maxDdThreshold = it }
            )

            Spacer(Modifier.height(6.dp))
            Text("Trade Sample Size", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(50, 100, 200, 500).forEach { count ->
                    LiquidGlassPill(
                        label = "$count",
                        selected = tradeHorizon == count,
                        onClick = { tradeHorizon = count }
                    )
                }
            }
        }
    }
}

@Composable
private fun PipCalculatorToolView(
    currency: String,
    defaultBalance: Double
) {
    val g = GlassTheme.colors
    var selectedPair by remember { mutableStateOf("EURUSD") }
    var searchQuery by remember { mutableStateOf("") }
    var dropdownOpen by remember { mutableStateOf(false) }

    var balanceStr by remember { mutableStateOf(defaultBalance.takeIf { it > 0 }?.toInt()?.toString() ?: "10000") }
    var riskPctStr by remember { mutableStateOf("1.0") }
    var slPipsStr by remember { mutableStateOf("20") }
    var rrTargetStr by remember { mutableStateOf("2.0") }

    // Price-to-pips mode inputs
    var calcMode by remember { mutableIntStateOf(0) } // 0 = Sizing, 1 = Price-to-Pips
    var direction by remember { mutableStateOf(TradeDirection.LONG) }
    var entryPriceStr by remember { mutableStateOf("1.0850") }
    var slPriceStr by remember { mutableStateOf("1.0830") }
    var tpPriceStr by remember { mutableStateOf("1.0890") }
    var lotInputStr by remember { mutableStateOf("0.50") }

    val spec = remember(selectedPair) { InstrumentCatalog.findSpec(selectedPair) }
    val matchingPairs = remember(searchQuery) {
        val q = searchQuery.trim().uppercase()
        if (q.isEmpty()) InstrumentCatalog.all.take(8)
        else InstrumentCatalog.all.filter { it.symbol.contains(q, true) || it.displayName.contains(q, true) }.take(8)
    }

    // Standard contract math across FX, Gold & Indices
    val pipValuePerStandardLot = remember(selectedPair) {
        when {
            selectedPair.endsWith("USD") && spec.assetClass == AssetClass.FOREX -> 10.0
            selectedPair.endsWith("JPY") -> 6.80
            selectedPair == "XAUUSD" -> 10.0 // 0.1 pip move on 100oz = $10
            selectedPair == "XAGUSD" -> 50.0
            spec.assetClass == AssetClass.INDEX -> 1.0 // $1 per point at 1.0 contract
            else -> 9.20
        }
    }

    val bal = (balanceStr.toDoubleOrNull() ?: 10000.0).coerceAtLeast(0.0)
    val riskPct = (riskPctStr.toDoubleOrNull() ?: 1.0).coerceIn(0.0, 100.0)
    val riskAmt = bal * (riskPct / 100.0)
    val slPips = (slPipsStr.toDoubleOrNull() ?: 20.0).coerceAtLeast(0.1)
    val rrTarget = (rrTargetStr.toDoubleOrNull() ?: 2.0).coerceAtLeast(0.1)

    val calculatedLots = (riskAmt / (slPips * pipValuePerStandardLot)).coerceAtLeast(0.0)
    val miniLots = calculatedLots * 10.0
    val microLots = calculatedLots * 100.0
    val projectedTarget = riskAmt * rrTarget
    val yourPipValue = calculatedLots * pipValuePerStandardLot

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LiquidGlassCard(elevated = true, cornerRadius = 20.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassIconBadge(Icons.Filled.Calculate, g.profit, size = 34)
                Column {
                    Text(
                        text = "Pair & Pip Calculator",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = g.textPrimary
                    )
                    Text(
                        text = "${spec.symbol} · 1 pip = ${spec.pipSize} (${spec.unitLabel})",
                        style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                        color = g.textSecondary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            // Mode Toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill("Lot Sizer", calcMode == 0, { calcMode = 0 }, tintColor = g.accent)
                LiquidGlassPill("Price → Pips", calcMode == 1, { calcMode = 1 }, tintColor = g.accent)
            }

            Spacer(Modifier.height(10.dp))

            // Searchable Pair Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(g.surfaceInset)
                    .border(0.8.dp, g.accent.copy(alpha = if (dropdownOpen) 0.55f else 0.25f), RoundedCornerShape(12.dp))
                    .clickable { dropdownOpen = !dropdownOpen }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SELECTED INSTRUMENT", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
                    Text(
                        text = "${spec.symbol} · ${spec.displayName}",
                        style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                        color = g.textPrimary
                    )
                }
                Text(
                    text = if (dropdownOpen) "Done" else "Switch",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = g.accent
                )
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it.uppercase()
                    dropdownOpen = true
                },
                placeholder = { Text("Search FX, Gold, Indices…", color = g.textTertiary) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = g.textSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, "Clear search", tint = g.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = g.accent,
                    unfocusedBorderColor = g.borderSubtle,
                    focusedContainerColor = g.surfaceInset,
                    unfocusedContainerColor = g.surfaceInset,
                    focusedTextColor = g.textPrimary,
                    unfocusedTextColor = g.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = dropdownOpen || searchQuery.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(g.surfaceSolid)
                        .border(0.8.dp, g.borderSubtle, RoundedCornerShape(12.dp))
                ) {
                    matchingPairs.forEachIndexed { idx, s ->
                        val active = s.symbol == selectedPair
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) g.accent.copy(alpha = if (g.isDark) 0.14f else 0.08f) else Color.Transparent)
                                .clickable {
                                    selectedPair = s.symbol
                                    searchQuery = ""
                                    dropdownOpen = false
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.symbol} (${s.displayName})",
                                style = numericTextStyle(MaterialTheme.typography.labelLarge, g.tabularMono),
                                color = if (active) g.accent else g.textPrimary
                            )
                            if (active) Icon(Icons.Filled.Check, null, tint = g.accent, modifier = Modifier.size(15.dp))
                        }
                        if (idx < matchingPairs.lastIndex) {
                            HorizontalDivider(color = g.divider.copy(alpha = 0.45f), thickness = 0.5.dp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (calcMode == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField("Balance ($currency)", balanceStr, { balanceStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    GlassField("Risk %", riskPctStr, { riskPctStr = it }, KeyboardType.Decimal, Modifier.weight(0.75f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField("Stop Loss (${spec.unitLabel})", slPipsStr, { slPipsStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    GlassField("Target R:R", rrTargetStr, { rrTargetStr = it }, KeyboardType.Decimal, Modifier.weight(0.75f))
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolMetricBox(
                        label = "RECOMMENDED LOTS",
                        value = "%.2f".format(calculatedLots),
                        sub = "${"%.1f".format(miniLots)} mini · ${"%.0f".format(microLots)} micro",
                        color = g.accent,
                        modifier = Modifier.weight(1f)
                    )
                    ToolMetricBox(
                        label = "RISK AMOUNT",
                        value = Formatters.money(riskAmt, currency),
                        sub = "${"%.2f".format(yourPipValue)} / ${spec.unitLabel.dropLast(1)}",
                        color = g.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolMetricBox(
                        label = "PROJECTED TARGET",
                        value = Formatters.money(projectedTarget, currency, signed = true),
                        sub = "${"%.1f".format(slPips * rrTarget)} ${spec.unitLabel}",
                        color = g.profit,
                        modifier = Modifier.weight(1f)
                    )
                    ToolMetricBox(
                        label = "1.00 LOT VALUE",
                        value = Formatters.money(pipValuePerStandardLot, currency),
                        sub = "Per 1 ${spec.unitLabel.trimEnd('s')} move",
                        color = g.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                LiquidGlassSegmentedControl(
                    options = TradeDirection.entries,
                    selectedOption = direction,
                    labelProvider = { if (it == TradeDirection.LONG) "BUY / LONG" else "SELL / SHORT" },
                    onSelect = { direction = it }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField("Entry", entryPriceStr, { entryPriceStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    GlassField("Lot Size", lotInputStr, { lotInputStr = it }, KeyboardType.Decimal, Modifier.weight(0.75f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField("Stop Loss", slPriceStr, { slPriceStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    GlassField("Take Profit", tpPriceStr, { tpPriceStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                }

                val eVal = entryPriceStr.toDoubleOrNull() ?: 0.0
                val slVal = slPriceStr.toDoubleOrNull()
                val tpVal = tpPriceStr.toDoubleOrNull()
                val lots = (lotInputStr.toDoubleOrNull() ?: 0.1).coerceAtLeast(0.01)
                val slDist = if (slVal != null) abs(eVal - slVal) / spec.pipSize else 0.0
                val tpDist = if (tpVal != null) {
                    val raw = if (direction == TradeDirection.LONG) tpVal - eVal else eVal - tpVal
                    raw / spec.pipSize
                } else 0.0
                val plannedRr = if (slDist > 0.01) tpDist / slDist else 0.0
                val slMoney = slDist * pipValuePerStandardLot * lots
                val tpMoney = tpDist * pipValuePerStandardLot * lots

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolMetricBox(
                        label = "SL DISTANCE",
                        value = "${"%.1f".format(slDist)} ${spec.unitLabel}",
                        sub = Formatters.money(-slMoney, currency),
                        color = g.loss,
                        modifier = Modifier.weight(1f)
                    )
                    ToolMetricBox(
                        label = "TP DISTANCE",
                        value = "${"%.1f".format(tpDist)} ${spec.unitLabel}",
                        sub = Formatters.money(tpMoney, currency, signed = true),
                        color = if (tpDist >= 0) g.profit else g.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                ToolMetricBox(
                    label = "PLANNED R:R RATIO",
                    value = if (slDist > 0.01) "1 : ${"%.2f".format(plannedRr)}" else "—",
                    sub = "${lots} lots on ${spec.symbol}",
                    color = if (plannedRr >= 1.5) g.profit else g.accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun UpcomingToolsListView() {
    val g = GlassTheme.colors
    val upcoming = remember {
        listOf(
            UpcomingToolItem(
                Icons.Filled.Payments,
                "Compounding & Prop Payout Planner",
                "Forecast balance milestones with monthly profit splits and withdrawal targets.",
                "IN DESIGN",
                0
            ),
            UpcomingToolItem(
                Icons.Filled.CompareArrows,
                "FX Pair Correlation Matrix",
                "Check live positive and inverse correlation before stacking USD, JPY, or Gold exposure.",
                "PLANNED",
                1
            ),
            UpcomingToolItem(
                Icons.Filled.CalendarToday,
                "High-Impact News Countdown",
                "Track CPI, NFP, FOMC, and rate decisions synced to your selected session timezone.",
                "PLANNED",
                2
            ),
            UpcomingToolItem(
                Icons.AutoMirrored.Filled.ShowChart,
                "Scale-Out & Partial Close Planner",
                "Model 2-stage and 3-stage take-profits, break-even shifts, and blended R-multiples.",
                "PLANNED",
                0
            ),
            UpcomingToolItem(
                Icons.Filled.AccountBalance,
                "Leverage, Margin & Swap Estimator",
                "Calculate required margin across 1:30–1:500 accounts and triple-Wednesday swap drag.",
                "PLANNED",
                1
            ),
            UpcomingToolItem(
                Icons.Filled.Shield,
                "Daily Drawdown Recovery Calculator",
                "Determine exact win count and risk reduction needed to recover from drawdowns.",
                "PLANNED",
                2
            )
        )
    }

    LiquidGlassCard(cornerRadius = 20.dp) {
        Text(
            text = "Upcoming Utilities",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = g.textPrimary
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            upcoming.forEach { item ->
                val tint = when (item.tintKind) {
                    0 -> g.accent
                    1 -> g.profit
                    else -> g.info
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(g.surfaceInset)
                        .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    GlassIconBadge(item.icon, tint, size = 36)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            SmallGlassChip(item.tag, tint)
                        }
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolMetricBox(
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
            maxLines = 1
        )
        Text(
            text = sub,
            style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), g.tabularMono),
            color = g.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ParamSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val g = GlassTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
            Text(
                text = valueText,
                style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                color = g.accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = g.accent,
                activeTrackColor = g.accent,
                inactiveTrackColor = g.trackBg
            )
        )
    }
}

private fun runMonteCarloSimulation(
    startingBalance: Double,
    winProbability: Double,
    rewardToRisk: Double,
    riskPercent: Double,
    trades: Int,
    ruinDrawdownPct: Double,
    seed: Int
): MonteCarloSummary {
    val pathCount = 250
    val rng = Random(seed * 7919 + (winProbability * 1000).toInt())
    val allPaths = ArrayList<List<Double>>(pathCount)
    val maxDrawdowns = ArrayList<Double>(pathCount)
    var breachedCount = 0

    for (p in 0 until pathCount) {
        var equity = startingBalance
        var peak = startingBalance
        var maxDd = 0.0
        var breached = false
        val path = ArrayList<Double>(trades + 1)
        path.add(equity)
        for (t in 0 until trades) {
            val riskAmt = equity * (riskPercent / 100.0)
            equity = if (rng.nextDouble() < winProbability) {
                equity + riskAmt * rewardToRisk
            } else {
                (equity - riskAmt).coerceAtLeast(0.0)
            }
            if (equity > peak) peak = equity
            val ddPct = if (peak > 0.0) ((peak - equity) / peak) * 100.0 else 0.0
            if (ddPct > maxDd) maxDd = ddPct
            if (ddPct >= ruinDrawdownPct) breached = true
            path.add(equity)
        }
        if (breached) breachedCount++
        maxDrawdowns.add(maxDd)
        allPaths.add(path)
    }

    val steps = trades + 1
    val medianCurve = ArrayList<Double>(steps)
    val upper90Curve = ArrayList<Double>(steps)
    val lower10Curve = ArrayList<Double>(steps)

    for (step in 0 until steps) {
        val valuesAtStep = allPaths.map { it[step] }.sorted()
        lower10Curve.add(valuesAtStep[(pathCount * 0.10).toInt().coerceIn(0, pathCount - 1)])
        medianCurve.add(valuesAtStep[(pathCount * 0.50).toInt().coerceIn(0, pathCount - 1)])
        upper90Curve.add(valuesAtStep[(pathCount * 0.90).toInt().coerceIn(0, pathCount - 1)])
    }

    val sortedDd = maxDrawdowns.sorted()
    val tailDd = sortedDd[(pathCount * 0.95).toInt().coerceIn(0, pathCount - 1)]

    return MonteCarloSummary(
        samplePaths = allPaths.take(24),
        medianCurve = medianCurve,
        upper90Curve = upper90Curve,
        lower10Curve = lower10Curve,
        medianFinalEquity = medianCurve.last(),
        best90Equity = upper90Curve.last(),
        worst10Equity = lower10Curve.last(),
        worstMaxDrawdownPct = tailDd,
        ruinProbabilityPct = (breachedCount.toDouble() / pathCount) * 100.0
    )
}
