package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TradeWithImages
import com.example.data.model.AssetClass
import com.example.data.model.ForexSession
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsSnapshot
import com.example.domain.GuardrailStatus
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun JournalScreen(
    trades: List<TradeWithImages>,
    analytics: AnalyticsSnapshot,
    guardrails: GuardrailStatus,
    tradingDefaults: TradingDefaults,
    pinEnabled: Boolean,
    selectedCalendarDate: LocalDate?,
    onClearCalendarDate: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit,
    onOpenNewTrade: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenTradeDetail: (Long) -> Unit
) {
    val g = GlassTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var assetFilter by remember { mutableStateOf<AssetClass?>(null) }
    var showWinsOnly by remember { mutableStateOf<Boolean?>(null) }
    val zone = try { ZoneId.of(tradingDefaults.displayTimezone) } catch (_: Exception) { ZoneId.systemDefault() }

    val filtered = remember(trades, searchQuery, assetFilter, showWinsOnly, selectedCalendarDate) {
        trades.filter { twi ->
            val t = twi.trade
            val qOk = searchQuery.isBlank() ||
                t.instrument.contains(searchQuery, ignoreCase = true) ||
                t.playbookName.contains(searchQuery, ignoreCase = true) ||
                t.notes.contains(searchQuery, ignoreCase = true) ||
                t.mistakeTagsCsv.contains(searchQuery, ignoreCase = true)
            val assetOk = assetFilter == null || t.assetClass == assetFilter!!.name
            val wlOk = when (showWinsOnly) {
                true -> t.netPnl > 0
                false -> t.netPnl < 0
                null -> true
            }
            val dateOk = selectedCalendarDate == null ||
                Instant.ofEpochMilli(t.entryTimeMillis).atZone(zone).toLocalDate() == selectedCalendarDate
            qOk && assetOk && wlOk && dateOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Journal",
                        style = MaterialTheme.typography.displayMedium,
                        color = g.textPrimary
                    )
                    Text(
                        text = "${trades.size} trades · Local Vault",
                        style = MaterialTheme.typography.bodySmall,
                        color = g.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("toggle_theme_button")
                    ) {
                        Icon(
                            imageVector = if (g.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Switch light or dark theme",
                            tint = g.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.testTag("toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (g.privacyBlurBalances) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle balance privacy mask",
                            tint = g.textPrimary
                        )
                    }
                    if (pinEnabled) {
                        IconButton(
                            onClick = onLockNow,
                            modifier = Modifier.testTag("lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Lock app vault now",
                                tint = g.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Hero Liquid Glass Equity Card
        item {
            val balance = tradingDefaults.startingBalance + analytics.netPnl
            val pnlColor = if (analytics.netPnl >= 0) g.profit else g.loss

            LiquidGlassCard(
                elevated = true,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(
                            id = if (g.isDark) R.drawable.img_glass_hero_1797927340181
                            else R.drawable.img_glass_hero_light_1797927357559
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (g.isDark) 0.16f else 0.36f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "Account Equity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = g.textSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = Formatters.money(
                                        balance,
                                        tradingDefaults.baseCurrency,
                                        masked = g.privacyBlurBalances
                                    ),
                                    style = numericTextStyle(MaterialTheme.typography.displayMedium, g.tabularMono),
                                    color = g.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = Formatters.money(
                                            analytics.netPnl,
                                            tradingDefaults.baseCurrency,
                                            signed = true,
                                            masked = g.privacyBlurBalances
                                        ),
                                        style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), g.tabularMono),
                                        color = pnlColor
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(pnlColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = Formatters.percent(analytics.returnPercent, 2, signed = true),
                                            style = numericTextStyle(MaterialTheme.typography.labelMedium, g.tabularMono),
                                            color = pnlColor
                                        )
                                    }
                                }
                            }
                            if (analytics.equityCurve.size >= 2) {
                                MiniSparkline(
                                    values = analytics.equityCurve.map { it.cumulativePnl },
                                    lineColor = pnlColor,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(52.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroMiniStat("Win Rate", Formatters.percent(analytics.winRate, 1), g.textPrimary, Modifier.weight(1f))
                            HeroMiniStat("Profit Factor", if (analytics.totalTrades == 0) "—" else "%.2f".format(analytics.profitFactor), g.textPrimary, Modifier.weight(1f))
                            HeroMiniStat("Avg R", if (analytics.totalTrades == 0) "—" else Formatters.rMultiple(analytics.avgR), if (analytics.avgR >= 0) g.profit else g.loss, Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassButton(
                                text = "Log Trade",
                                leadingIcon = Icons.Filled.Add,
                                onClick = onOpenNewTrade,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("log_trade_button")
                            )
                            LiquidGlassButton(
                                text = "Import MT4/MT5",
                                leadingIcon = Icons.Filled.FileUpload,
                                primary = false,
                                onClick = onOpenImport,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_trades_button")
                            )
                        }
                    }
                }
            }
        }

        // Risk Guardrail Alert Banner (if breached today)
        if (guardrails.alerts.isNotEmpty()) {
            item {
                LiquidGlassCard(accentTint = g.loss) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconBadge(Icons.Filled.Warning, g.loss, size = 34)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Risk Guardrail Active",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = g.loss
                            )
                            guardrails.alerts.forEach { alert ->
                                Text(alert, style = MaterialTheme.typography.bodySmall, color = g.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Calendar Date Filter Banner
        if (selectedCalendarDate != null) {
            item {
                LiquidGlassCard(accentTint = g.accent, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Showing trades on $selectedCalendarDate",
                            style = MaterialTheme.typography.labelLarge,
                            color = g.accent
                        )
                        IconButton(onClick = onClearCalendarDate) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear date filter", tint = g.textPrimary)
                        }
                    }
                }
            }
        }

        // Search & Filter Pills
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search symbol, playbook, mistake, notes…", color = g.textTertiary) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = g.textSecondary) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, "Clear search", tint = g.textSecondary)
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = g.accent,
                    unfocusedBorderColor = g.divider,
                    focusedContainerColor = g.glassSurface,
                    unfocusedContainerColor = g.glassSurface,
                    focusedTextColor = g.textPrimary,
                    unfocusedTextColor = g.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill("All", assetFilter == null && showWinsOnly == null, {
                    assetFilter = null; showWinsOnly = null
                })
                LiquidGlassPill("Forex", assetFilter == AssetClass.FOREX, {
                    assetFilter = if (assetFilter == AssetClass.FOREX) null else AssetClass.FOREX
                })
                LiquidGlassPill("Gold & Cmdty", assetFilter == AssetClass.COMMODITY, {
                    assetFilter = if (assetFilter == AssetClass.COMMODITY) null else AssetClass.COMMODITY
                })
                LiquidGlassPill("Indices", assetFilter == AssetClass.INDEX, {
                    assetFilter = if (assetFilter == AssetClass.INDEX) null else AssetClass.INDEX
                })
                LiquidGlassPill("Winners", showWinsOnly == true, {
                    showWinsOnly = if (showWinsOnly == true) null else true
                }, tintColor = g.profit)
                LiquidGlassPill("Losers", showWinsOnly == false, {
                    showWinsOnly = if (showWinsOnly == false) null else false
                }, tintColor = g.loss)
            }
        }

        item {
            GlassSectionHeader(
                title = "Trade Log",
                subtitle = "${filtered.size} matching"
            )
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconBadge(Icons.AutoMirrored.Filled.TrendingUp, g.accent, size = 48)
                        Text(
                            text = if (trades.isEmpty()) "Your vault is clean & ready" else "No matching trades",
                            style = MaterialTheme.typography.titleMedium,
                            color = g.textPrimary
                        )
                        Text(
                            text = if (trades.isEmpty()) {
                                "Log your first Forex, Gold, or Index trade with chart screenshots, or import your MT4/MT5/CSV statement."
                            } else {
                                "Try clearing your search or filter pills."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.trade.id }) { twi ->
                Box(modifier = Modifier.animateItem()) {
                    TradeLogRowCard(
                        twi = twi,
                        currency = tradingDefaults.baseCurrency,
                        timezone = tradingDefaults.displayTimezone,
                        onClick = { onOpenTradeDetail(twi.trade.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(g.glassSurfaceSubtle)
            .border(0.75.dp, g.divider, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = g.textSecondary, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), g.tabularMono),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun TradeLogRowCard(
    twi: TradeWithImages,
    currency: String,
    timezone: String,
    onClick: () -> Unit
) {
    val g = GlassTheme.colors
    val t = twi.trade
    val isLong = t.direction == "LONG"
    val pnlCol = when {
        t.netPnl > 0 -> g.profit
        t.netPnl < 0 -> g.loss
        else -> g.textSecondary
    }
    val sessionBadge = try {
        ForexSession.valueOf(t.session).shortLabel
    } catch (_: Exception) {
        "FX"
    }

    LiquidGlassCard(onClick = onClick, cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                GlassIconBadge(
                    icon = if (isLong) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                    tint = if (isLong) g.profit else g.loss,
                    size = 40
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t.instrument,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = g.textPrimary
                        )
                        SmallGlassChip(if (isLong) "BUY" else "SELL", if (isLong) g.profit else g.loss)
                        SmallGlassChip(sessionBadge, g.accent)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = buildString {
                            append(Formatters.dateTime(t.entryTimeMillis, timezone))
                            append(" · ${t.lotSize}l")
                            if (t.playbookName.isNotBlank()) append(" · ${t.playbookName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = g.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.money(t.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                    style = numericTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                    color = pnlCol
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (twi.images.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "${twi.images.size} screenshots",
                            tint = g.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${twi.images.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = g.textSecondary
                        )
                    }
                    Text(
                        text = Formatters.rMultiple(t.rMultiple),
                        style = numericTextStyle(MaterialTheme.typography.labelMedium, g.tabularMono),
                        color = g.textSecondary
                    )
                }
            }
        }

        // Mistake tags / thumbnail strip
        if (twi.images.isNotEmpty() || t.mistakeTagsCsv.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                twi.images.take(3).forEach { img ->
                    AsyncImage(
                        model = File(img.localPath),
                        contentDescription = img.phaseTag,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.75.dp, g.divider, RoundedCornerShape(10.dp))
                    )
                }
                if (t.mistakeTagsCsv.isNotBlank()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        t.mistakeTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).forEach { tag ->
                            SmallGlassChip(tag, g.warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallGlassChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val range = (max - min).takeIf { it > 1e-6 } ?: 1.0
        val path = Path()
        val fill = Path()
        values.forEachIndexed { idx, v ->
            val x = size.width * (idx.toFloat() / (values.size - 1))
            val y = size.height * (1f - ((v - min) / range).toFloat()) * 0.85f + size.height * 0.08f
            if (idx == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.30f), Color.Transparent))
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastY = size.height * (1f - ((values.last() - min) / range).toFloat()) * 0.85f + size.height * 0.08f
        drawCircle(lineColor, radius = 3.5.dp.toPx(), center = Offset(size.width, lastY))
    }
}
