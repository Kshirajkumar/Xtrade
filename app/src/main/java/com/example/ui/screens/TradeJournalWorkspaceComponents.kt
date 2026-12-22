package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.TradeEntity
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import org.json.JSONArray
import org.json.JSONObject

data class ChecklistEntry(
    val label: String,
    val checked: Boolean = false
)

enum class JournalSection(val title: String) {
    ANALYSIS_REVIEW("Analysis & Review"),
    EMOTIONS_LESSONS("Emotions & Lessons"),
    RR_RATING("Risk:Reward & Rating"),
    TAGS("Tags"),
    CHECKLIST("Execution Checklist"),
    SCREENSHOTS("Screenshots"),
    CHART_LEVELS("Trade Chart & Levels")
}

val DefaultChecklistItems = listOf(
    "Checked higher timeframe",
    "Fits my trading plan",
    "Risk within limits",
    "Economic calendar checked",
    "Key levels identified"
)

fun parseChecklistJson(raw: String): List<ChecklistEntry> {
    if (raw.isBlank()) {
        return DefaultChecklistItems.map { ChecklistEntry(it, false) }
    }
    return try {
        val arr = JSONArray(raw)
        if (arr.length() == 0) {
            DefaultChecklistItems.map { ChecklistEntry(it, false) }
        } else {
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val label = obj.optString("label").trim()
                    if (label.isNotEmpty()) {
                        add(ChecklistEntry(label = label, checked = obj.optBoolean("checked", false)))
                    }
                }
            }.ifEmpty { DefaultChecklistItems.map { ChecklistEntry(it, false) } }
        }
    } catch (_: Exception) {
        DefaultChecklistItems.map { ChecklistEntry(it, false) }
    }
}

fun encodeChecklistJson(items: List<ChecklistEntry>): String {
    val arr = JSONArray()
    items.forEach { entry ->
        arr.put(JSONObject().apply {
            put("label", entry.label)
            put("checked", entry.checked)
        })
    }
    return arr.toString()
}

fun formatJournalPrice(price: Double): String {
    val absP = kotlin.math.abs(price)
    return when {
        absP >= 1000.0 -> "%,.2f".format(java.util.Locale.US, price)
        absP >= 10.0 -> "%.3f".format(java.util.Locale.US, price)
        else -> "%.5f".format(java.util.Locale.US, price)
    }
}

@Composable
fun JournalSectionLabel(
    icon: ImageVector,
    label: String,
    tint: Color = GlassTheme.colors.accent,
    trailing: (@Composable () -> Unit)? = null
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    fontSize = 11.sp
                ),
                color = g.textSecondary
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun JournalTextAreaField(
    icon: ImageVector,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeightDp: Int = 92
) {
    val g = GlassTheme.colors
    val fieldBg = g.surfaceInset
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        JournalSectionLabel(icon = icon, label = label, tint = g.accent)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeightDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fieldBg)
                .border(0.8.dp, g.divider, RoundedCornerShape(14.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = g.textTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = g.textPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                ),
                cursorBrush = SolidColor(g.accent),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RiskRewardCard(
    leftRatio: String,
    rightRatio: String,
    actualR: Double?,
    onLeftChange: (String) -> Unit,
    onRightChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val boxBg = g.surfaceInset
    LiquidGlassCard(cornerRadius = 16.dp, modifier = modifier) {
        JournalSectionLabel(icon = Icons.Filled.CompareArrows, label = "Risk : Reward", tint = g.accent)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RatioPillInput(leftRatio, onLeftChange, Modifier.weight(1f), boxBg)
            Text(
                text = ":",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = g.textTertiary
            )
            RatioPillInput(rightRatio, onRightChange, Modifier.weight(1f), boxBg)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Planned ratio", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
            if (actualR != null) {
                Text(
                    text = "Actual ${Formatters.rMultiple(actualR)}",
                    style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                    color = if (actualR >= 0) g.profit else g.loss
                )
            }
        }
    }
}

@Composable
private fun RatioPillInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    bg: Color
) {
    val g = GlassTheme.colors
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.8.dp, g.divider, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = { s -> if (s.length <= 5 && s.all { it.isDigit() || it == '.' }) onValueChange(s) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = numericTextStyle(
                MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = g.textPrimary,
                    textAlign = TextAlign.Center
                ),
                g.tabularMono
            ),
            cursorBrush = SolidColor(g.accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
        )
    }
}

@Composable
fun RatingSliderCard(
    rating: Float,
    onRatingChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    var trackWidthPx by remember { mutableStateOf(1f) }
    val normalized = ((rating - 1f) / 9f).coerceIn(0f, 1f)

    LiquidGlassCard(cornerRadius = 16.dp, modifier = modifier) {
        JournalSectionLabel(
            icon = Icons.Filled.StarOutline,
            label = "Rating",
            tint = g.accent,
            trailing = {
                Text(
                    text = "${"%.1f".format(java.util.Locale.US, rating)}/10",
                    style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                    color = g.accent
                )
            }
        )
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        val snapped = kotlin.math.round((1f + frac * 9f) * 2f) / 2f
                        onRatingChange(snapped.coerceIn(1f, 10f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        val snapped = kotlin.math.round((1f + frac * 9f) * 2f) / 2f
                        onRatingChange(snapped.coerceIn(1f, 10f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val trackH = 5.dp.toPx()
                val pad = 9.dp.toPx()
                val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                val thumbX = pad + usableW * normalized

                // Inactive track
                drawRoundRect(
                    color = g.divider.copy(alpha = 0.65f),
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                // Active gradient track (red -> amber -> green -> electric blue)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFF04E56),
                            Color(0xFFF59E0B),
                            Color(0xFF22C55E),
                            Color(0xFF1E88FF)
                        ),
                        startX = pad,
                        endX = pad + usableW
                    ),
                    topLeft = Offset(pad, cy - trackH / 2f),
                    size = Size((thumbX - pad).coerceAtLeast(4f), trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                // Thumb glow + core
                drawCircle(
                    color = g.accent.copy(alpha = 0.30f),
                    radius = 12.dp.toPx(),
                    center = Offset(thumbX, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(thumbX, cy)
                )
                drawCircle(
                    color = g.accent,
                    radius = 3.2.dp.toPx(),
                    center = Offset(thumbX, cy)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
            Text("5", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
            Text("10", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
        }
    }
}

@Composable
fun ExecutionChecklistSection(
    items: List<ChecklistEntry>,
    onToggleItem: (Int) -> Unit,
    onAddCustomItem: (String) -> Unit
) {
    val g = GlassTheme.colors
    var newItemText by remember { mutableStateOf("") }
    val doneCount = items.count { it.checked }
    val tileBg = g.surfaceInset

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        JournalSectionLabel(
            icon = Icons.Filled.CheckCircleOutline,
            label = "Execution Checklist",
            tint = g.accent,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(g.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$doneCount/${items.size}",
                        style = numericTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                        color = g.accent
                    )
                }
            }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cols = if (maxWidth >= 560.dp) 3 else 2
            val chunked = items.withIndex().chunked(cols)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chunked.forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEntries.forEach { indexed ->
                            val entry = indexed.value
                            val borderCol = if (entry.checked) g.accent.copy(alpha = 0.6f) else g.divider
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (entry.checked) g.accent.copy(alpha = 0.12f) else tileBg)
                                    .border(0.85.dp, borderCol, RoundedCornerShape(13.dp))
                                    .clickable { onToggleItem(indexed.index) }
                                    .padding(horizontal = 11.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (entry.checked) g.accent else Color.Transparent)
                                        .border(
                                            1.4.dp,
                                            if (entry.checked) g.accent else g.textTertiary,
                                            RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (entry.checked) {
                                        Icon(Icons.Filled.Check, null, tint = g.onAccent, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (entry.checked) FontWeight.SemiBold else FontWeight.Medium,
                                        textDecoration = if (entry.checked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (entry.checked) g.textPrimary else g.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(cols - rowEntries.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Inline Add Custom Item field with cobalt + button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(tileBg)
                .border(0.8.dp, g.divider, RoundedCornerShape(13.dp))
                .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (newItemText.isEmpty()) {
                    Text(
                        "Add custom checklist item…",
                        style = MaterialTheme.typography.bodySmall,
                        color = g.textTertiary
                    )
                }
                BasicTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = g.textPrimary),
                    cursorBrush = SolidColor(g.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (newItemText.isNotBlank()) {
                                onAddCustomItem(newItemText.trim())
                                newItemText = ""
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(g.accent)
                    .clickable {
                        if (newItemText.isNotBlank()) {
                            onAddCustomItem(newItemText.trim())
                            newItemText = ""
                        }
                    }
                    .testTag("add_checklist_item_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, "Add checklist item", tint = g.onAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun TradePriceLevelsCanvas(
    trade: TradeEntity,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val entry = trade.entryPrice
    val sl = trade.stopLoss
    val tp = trade.takeProfit
    val exit = trade.exitPrice
    val prices = listOfNotNull(entry, sl, tp, exit).filter { it > 0.0 }
    if (prices.isEmpty()) return

    val minRaw = prices.minOrNull() ?: 0.0
    val maxRaw = prices.maxOrNull() ?: 1.0
    val pad = ((maxRaw - minRaw) * 0.25).takeIf { it > 0.0 } ?: (entry * 0.005).coerceAtLeast(1.0)
    val minP = minRaw - pad
    val maxP = maxRaw + pad
    val span = (maxP - minP).coerceAtLeast(1e-6)

    val isLong = trade.direction == "LONG"
    val profitCol = g.profit
    val lossCol = g.loss
    val accentCol = g.accent

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun yFor(p: Double): Float = size.height * (1f - ((p - minP) / span).toFloat())

            // Subtle horizontal grid
            val gridSteps = 4
            for (i in 1 until gridSteps) {
                val y = size.height * (i.toFloat() / gridSteps)
                drawLine(
                    color = g.divider.copy(alpha = 0.25f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            val yEntry = yFor(entry)

            // Risk shaded box (Entry <-> SL)
            if (sl != null && sl > 0.0) {
                val ySl = yFor(sl)
                val top = minOf(yEntry, ySl)
                val h = kotlin.math.abs(ySl - yEntry).coerceAtLeast(2f)
                drawRect(
                    color = lossCol.copy(alpha = 0.14f),
                    topLeft = Offset(12.dp.toPx(), top),
                    size = Size(size.width - 24.dp.toPx(), h)
                )
                drawLine(
                    color = lossCol,
                    start = Offset(12.dp.toPx(), ySl),
                    end = Offset(size.width - 12.dp.toPx(), ySl),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }

            // Reward shaded box (Entry <-> TP)
            if (tp != null && tp > 0.0) {
                val yTp = yFor(tp)
                val top = minOf(yEntry, yTp)
                val h = kotlin.math.abs(yTp - yEntry).coerceAtLeast(2f)
                drawRect(
                    color = profitCol.copy(alpha = 0.14f),
                    topLeft = Offset(12.dp.toPx(), top),
                    size = Size(size.width - 24.dp.toPx(), h)
                )
                drawLine(
                    color = profitCol,
                    start = Offset(12.dp.toPx(), yTp),
                    end = Offset(size.width - 12.dp.toPx(), yTp),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }

            // Entry baseline
            drawLine(
                color = accentCol,
                start = Offset(12.dp.toPx(), yEntry),
                end = Offset(size.width - 12.dp.toPx(), yEntry),
                strokeWidth = 2.5.dp.toPx()
            )
            drawCircle(accentCol, radius = 5.dp.toPx(), center = Offset(size.width * 0.25f, yEntry))

            // Exit diagonal vector
            if (exit != null && exit > 0.0) {
                val yExit = yFor(exit)
                val exitCol = if (trade.netPnl >= 0) profitCol else lossCol
                drawLine(
                    color = exitCol,
                    start = Offset(size.width * 0.25f, yEntry),
                    end = Offset(size.width * 0.78f, yExit),
                    strokeWidth = 3.dp.toPx()
                )
                drawCircle(exitCol, radius = 5.5.dp.toPx(), center = Offset(size.width * 0.78f, yExit))
                drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.78f, yExit))
            }
        }

        // Level pills overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.End
        ) {
            tp?.takeIf { it > 0 }?.let {
                SmallGlassChip("TP ${formatJournalPrice(it)}", profitCol)
            }
            SmallGlassChip("${if (isLong) "BUY" else "SELL"} ${formatJournalPrice(entry)}", accentCol)
            exit?.takeIf { it > 0 }?.let {
                SmallGlassChip("EXIT ${formatJournalPrice(it)}", if (trade.netPnl >= 0) profitCol else lossCol)
            }
            sl?.takeIf { it > 0 }?.let {
                SmallGlassChip("SL ${formatJournalPrice(it)}", lossCol)
            }
        }
    }
}

@Composable
fun ArrangeSectionsDialog(
    order: List<JournalSection>,
    hidden: Set<JournalSection>,
    onToggleVisibility: (JournalSection) -> Unit,
    onMove: (Int, Int) -> Unit,
    onResetOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(g.surfaceSolid)
                    .border(1.dp, g.borderSubtle, RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Text("Arrange Journal Layout", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
                Text("Show, hide, or reorder sections on your journal page.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    order.forEachIndexed { idx, section ->
                        val isVisible = section !in hidden
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(g.surfaceInset)
                                .border(0.75.dp, g.borderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isVisible) g.textPrimary else g.textTertiary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onMove(idx, idx - 1) }, enabled = idx > 0) {
                                    Icon(Icons.Filled.ArrowUpward, "Move up", tint = if (idx > 0) g.textPrimary else g.textTertiary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMove(idx, idx + 1) }, enabled = idx < order.lastIndex) {
                                    Icon(Icons.Filled.ArrowDownward, "Move down", tint = if (idx < order.lastIndex) g.textPrimary else g.textTertiary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onToggleVisibility(section) }) {
                                    Icon(
                                        if (isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        "Toggle section",
                                        tint = if (isVisible) g.accent else g.textTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassButton("Reset", primary = false, onClick = onResetOrder, modifier = Modifier.weight(0.4f))
                    LiquidGlassButton("Done", onClick = onDismiss, modifier = Modifier.weight(0.6f))
                }
            }
        }
    }
}

@Composable
fun TradeReportDialog(
    trade: TradeEntity,
    preAnalysis: String,
    postReview: String,
    emotions: String,
    lessons: String,
    plannedRatio: String,
    rating: Float,
    tags: String,
    checklist: List<ChecklistEntry>,
    currency: String,
    timezone: String,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    val ctx = LocalContext.current
    val outcome = when {
        trade.netPnl > 0 -> "WINNER"
        trade.netPnl < 0 -> "LOSER"
        else -> "BREAKEVEN"
    }
    val reportText = buildString {
        appendLine("Xtrade Trade Report — ${trade.instrument} ($outcome)")
        appendLine("Direction: ${trade.direction} · Size: ${trade.lotSize} · Session: ${trade.session}")
        if (trade.accountName.isNotBlank()) appendLine("Account: ${trade.accountName}")
        appendLine("Entry: ${formatJournalPrice(trade.entryPrice)} · Exit: ${trade.exitPrice?.let(::formatJournalPrice) ?: "—"}")
        appendLine("Net P&L: ${Formatters.money(trade.netPnl, currency, signed = true)} · R: ${Formatters.rMultiple(trade.rMultiple)}")
        appendLine("Planned R:R: $plannedRatio · Rating: ${"%.1f".format(java.util.Locale.US, rating)}/10")
        appendLine("Checklist: ${checklist.count { it.checked }}/${checklist.size} completed")
        if (preAnalysis.isNotBlank()) appendLine("\nPre-Trade Analysis:\n$preAnalysis")
        if (postReview.isNotBlank()) appendLine("\nPost-Trade Review:\n$postReview")
        if (emotions.isNotBlank()) appendLine("\nEmotions: $emotions")
        if (lessons.isNotBlank()) appendLine("\nLessons Learned:\n$lessons")
        if (tags.isNotBlank()) appendLine("\nTags: $tags")
        appendLine("\nLogged: ${Formatters.dateTime(trade.entryTimeMillis, timezone)}")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(g.surfaceSolid)
                    .border(1.dp, g.borderSubtle, RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Trade Report", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
                        SmallGlassChip(outcome, if (trade.netPnl > 0) g.profit else if (trade.netPnl < 0) g.loss else g.textSecondary)
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = g.divider)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = reportText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = g.textPrimary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton("Close", primary = false, onClick = onDismiss, modifier = Modifier.weight(0.4f))
                        LiquidGlassButton(
                            text = "Share Report",
                            leadingIcon = Icons.Filled.Share,
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                    type = "text/plain"
                                }
                                ctx.startActivity(Intent.createChooser(sendIntent, "Share Trade Report"))
                            },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }
        }
    }
}
