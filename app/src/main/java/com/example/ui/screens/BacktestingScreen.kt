package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.XtradeTopBar
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import kotlinx.coroutines.delay

private data class PreviewCandle(
    val open: Float,
    val high: Float,
    val low: Float,
    val close: Float
)

private data class BacktestBenefit(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val tintIndex: Int
)

@Composable
fun BacktestingScreen(
    pinEnabled: Boolean,
    onBack: () -> Unit,
    onStartWalkthrough: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit
) {
    val g = GlassTheme.colors
    var isPlaying by remember { mutableStateOf(true) }
    var speedLabel by remember { mutableStateOf("2×") }
    var visibleCandles by remember { mutableIntStateOf(16) }

    val sampleCandles = remember {
        listOf(
            PreviewCandle(100f, 104f, 98f, 103f),
            PreviewCandle(103f, 106f, 101f, 102f),
            PreviewCandle(102f, 105f, 99f, 100f),
            PreviewCandle(100f, 101f, 96f, 97f),
            PreviewCandle(97f, 102f, 96f, 101f),
            PreviewCandle(101f, 107f, 100f, 106f),
            PreviewCandle(106f, 109f, 104f, 108f),
            PreviewCandle(108f, 110f, 103f, 104f),
            PreviewCandle(104f, 108f, 102f, 107f),
            PreviewCandle(107f, 114f, 106f, 113f),
            PreviewCandle(113f, 118f, 111f, 116f),
            PreviewCandle(116f, 117f, 112f, 113f),
            PreviewCandle(113f, 119f, 112f, 118f),
            PreviewCandle(118f, 123f, 117f, 121f),
            PreviewCandle(121f, 125f, 119f, 124f),
            PreviewCandle(124f, 126f, 120f, 121f),
            PreviewCandle(121f, 127f, 120f, 126f),
            PreviewCandle(126f, 131f, 125f, 129f),
            PreviewCandle(129f, 133f, 127f, 132f),
            PreviewCandle(132f, 136f, 130f, 135f),
            PreviewCandle(135f, 137f, 131f, 133f),
            PreviewCandle(133f, 139f, 132f, 138f),
            PreviewCandle(138f, 142f, 136f, 141f),
            PreviewCandle(141f, 144f, 138f, 143f)
        )
    }

    LaunchedEffect(isPlaying, speedLabel) {
        if (!isPlaying) return@LaunchedEffect
        val delayMs = when (speedLabel) {
            "1×" -> 700L
            "5×" -> 220L
            else -> 420L
        }
        while (true) {
            delay(delayMs)
            visibleCandles = if (visibleCandles >= sampleCandles.size) 10 else visibleCandles + 1
        }
    }

    val benefits = remember {
        listOf(
            BacktestBenefit(
                Icons.Filled.History,
                "Candle-by-Candle Market Replay",
                "Step through historical sessions bar-by-bar without future candle bias.",
                0
            ),
            BacktestBenefit(
                Icons.Filled.Layers,
                "Multi-Timeframe Synchronization",
                "Align H4/H1 bias with M5/M15 execution charts inside one split workspace.",
                1
            ),
            BacktestBenefit(
                Icons.AutoMirrored.Filled.ShowChart,
                "Realistic Spread & Commission Engine",
                "Model variable spreads, slippage, and broker fees before risking live equity.",
                2
            ),
            BacktestBenefit(
                Icons.Filled.Shield,
                "Prop Challenge Dry-Run Rules",
                "Validate 5% daily drawdown and 10% total loss limits across 100+ simulated trades.",
                0
            ),
            BacktestBenefit(
                Icons.Filled.Analytics,
                "Compare Backtest vs Live Journal",
                "Sync simulated runs straight into Xtrade Analytics to measure execution gap.",
                1
            ),
            BacktestBenefit(
                Icons.Filled.AccountBalanceWallet,
                "Zero-Capital Edge Validation",
                "Build statistical confidence in new playbooks in hours instead of months.",
                2
            )
        )
    }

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
                title = "Backtesting",
                subtitle = "Historical replay lab · Coming soon",
                pinEnabled = pinEnabled,
                onBack = onBack,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow
            )
        }

        // Interactive Engine Preview Card
        item {
            LiquidGlassCard(elevated = true, accentTint = g.info, cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassIconBadge(Icons.Filled.FastForward, g.info, size = 34)
                        Column {
                            Text(
                                text = "Replay Engine Preview",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = g.textPrimary
                            )
                            Text(
                                text = "Demo candle simulation",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textSecondary
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(g.info.copy(alpha = if (g.isDark) 0.18f else 0.12f))
                            .border(0.75.dp, g.info.copy(alpha = 0.40f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "COMING SOON",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = g.info
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Interactive Candlestick Replay Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(g.surfaceInset)
                        .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    val bull = g.profit
                    val bear = g.loss
                    val grid = g.divider
                    val tpColor = g.profit.copy(alpha = 0.65f)
                    val slColor = g.loss.copy(alpha = 0.65f)
                    val entryColor = g.accent

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val visible = sampleCandles.take(visibleCandles)
                        val minP = 94f
                        val maxP = 146f
                        val span = (maxP - minP).coerceAtLeast(1f)
                        fun yFor(price: Float): Float {
                            return size.height - ((price - minP) / span) * size.height
                        }

                        // Gridlines
                        repeat(3) { i ->
                            val y = size.height * (i + 1) / 4f
                            drawLine(grid.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }

                        // Simulated TP, Entry, SL guide lines
                        val tpY = yFor(138f)
                        val entryY = yFor(106f)
                        val slY = yFor(99f)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        drawLine(tpColor, Offset(0f, tpY), Offset(size.width, tpY), strokeWidth = 1.6f, pathEffect = dash)
                        drawLine(entryColor, Offset(0f, entryY), Offset(size.width, entryY), strokeWidth = 1.6f, pathEffect = dash)
                        drawLine(slColor, Offset(0f, slY), Offset(size.width, slY), strokeWidth = 1.6f, pathEffect = dash)

                        val slotW = size.width / sampleCandles.size
                        val bodyW = (slotW * 0.56f).coerceAtLeast(4f)
                        visible.forEachIndexed { idx, c ->
                            val cx = idx * slotW + slotW / 2f
                            val isBull = c.close >= c.open
                            val col = if (isBull) bull else bear
                            val highY = yFor(c.high)
                            val lowY = yFor(c.low)
                            val topY = yFor(maxOf(c.open, c.close))
                            val botY = yFor(minOf(c.open, c.close))
                            drawLine(col, Offset(cx, highY), Offset(cx, lowY), strokeWidth = 2f)
                            drawRect(
                                color = col,
                                topLeft = Offset(cx - bodyW / 2f, topY),
                                size = Size(bodyW, (botY - topY).coerceAtLeast(3f))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallGlassChip("TP +3.2R", g.profit)
                        SmallGlassChip("BAR $visibleCandles/${sampleCandles.size}", g.accent)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Interactive Demo Playback Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassPill(
                            label = if (isPlaying) "Pause" else "Play",
                            selected = true,
                            leadingIcon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            onClick = { isPlaying = !isPlaying }
                        )
                        LiquidGlassPill(
                            label = "Reset",
                            selected = false,
                            leadingIcon = Icons.Filled.Refresh,
                            onClick = {
                                visibleCandles = 10
                                isPlaying = true
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1×", "2×", "5×").forEach { sp ->
                            LiquidGlassPill(
                                label = sp,
                                selected = speedLabel == sp,
                                onClick = { speedLabel = sp }
                            )
                        }
                    }
                }
            }
        }

        // Why Backtesting Inside Xtrade Matters
        item {
            LiquidGlassCard(cornerRadius = 20.dp) {
                Text(
                    text = "Key Capabilities",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = g.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(g.surfaceInset)
                        .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                ) {
                    benefits.forEachIndexed { idx, item ->
                        val tint = when (item.tintIndex) {
                            0 -> g.accent
                            1 -> g.profit
                            else -> g.info
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            GlassIconBadge(item.icon, tint, size = 34)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = g.textSecondary
                                )
                            }
                        }
                        if (idx < benefits.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 58.dp, end = 12.dp),
                                thickness = 0.6.dp,
                                color = g.borderSubtle
                            )
                        }
                    }
                }
            }
        }

        // Release Milestones
        item {
            LiquidGlassCard(cornerRadius = 20.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Speed, null, tint = g.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Release Roadmap",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = g.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoadmapRow("Phase 1", "Offline CSV & OHLCV Candle Loader", "IN PROGRESS", g.accent)
                    RoadmapRow("Phase 2", "Order Execution & Spread Simulator", "PLANNED", g.info)
                    RoadmapRow("Phase 3", "Backtest-to-Analytics Sync", "PLANNED", g.profit)
                }
            }
        }
    }
}

@Composable
private fun RoadmapRow(
    phase: String,
    title: String,
    status: String,
    tint: Color
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(g.surfaceInset)
            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = phase,
                style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                color = tint
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = g.textPrimary
            )
        }
        SmallGlassChip(status, tint)
    }
}
