package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BreakdownStat
import com.example.domain.DailyPnlCell
import com.example.domain.EquityPoint
import com.example.domain.HistogramBucket
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun EquityDrawdownCanvas(
    points: List<EquityPoint>,
    showInR: Boolean,
    drawdownMode: Boolean,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    if (points.isEmpty()) return

    val values = points.map {
        when {
            drawdownMode -> -it.drawdownAmount
            showInR -> it.cumulativeR
            else -> it.cumulativePnl
        }
    }
    val lineColor = if (drawdownMode) g.loss else if (values.last() >= 0) g.profit else g.loss

    Canvas(modifier = modifier.fillMaxWidth().height(190.dp)) {
        val padTop = 14.dp.toPx()
        val padBottom = 18.dp.toPx()
        val usableH = size.height - padTop - padBottom

        val minV = minOf(0.0, values.minOrNull() ?: 0.0)
        val maxV = maxOf(0.0, values.maxOrNull() ?: 1.0)
        val range = (maxV - minV).takeIf { it > 1e-6 } ?: 1.0

        fun yFor(v: Double): Float = padTop + usableH * (1f - ((v - minV) / range).toFloat())

        // Zero baseline dashed
        val zeroY = yFor(0.0)
        drawLine(
            color = g.divider.copy(alpha = 0.9f),
            start = Offset(0f, zeroY),
            end = Offset(size.width, zeroY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        // Horizontal subtle guide lines
        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            val gy = padTop + usableH * f
            drawLine(
                color = g.divider.copy(alpha = 0.35f),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 0.75.dp.toPx()
            )
        }

        // Main Line & Area Fill
        val linePath = Path()
        val areaPath = Path()
        points.forEachIndexed { idx, _ ->
            val x = if (points.size == 1) size.width else size.width * idx / (points.size - 1)
            val y = yFor(values[idx])
            if (idx == 0) {
                linePath.moveTo(x, y)
                areaPath.moveTo(x, zeroY)
                areaPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                areaPath.lineTo(x, y)
            }
        }
        areaPath.lineTo(size.width, zeroY)
        areaPath.close()

        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val lastY = yFor(values.last())
        drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = Offset(size.width - 2.dp.toPx(), lastY))
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(size.width - 2.dp.toPx(), lastY))
    }
}

@Composable
fun DayPerformanceChart(
    days: List<BreakdownStat>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val maxAbs = days.maxOfOrNull { abs(it.netPnl) }?.takeIf { it > 0.01 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        days.forEach { stat ->
            val hasTrades = stat.trades > 0
            val pnlCol = if (stat.netPnl >= 0) g.profit else g.loss
            val barFrac = if (hasTrades) (abs(stat.netPnl) / maxAbs).toFloat().coerceIn(0.05f, 1f) else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stat.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = g.textSecondary,
                    modifier = Modifier.width(34.dp)
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                ) {
                    val midX = size.width / 2f
                    // Subtle center zero divider matching reference screenshot
                    drawLine(
                        color = g.divider.copy(alpha = 0.9f),
                        start = Offset(midX, 0f),
                        end = Offset(midX, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    if (hasTrades && barFrac > 0f) {
                        val barW = (midX - 4.dp.toPx()) * barFrac
                        val left = if (stat.netPnl >= 0) midX + 2.dp.toPx() else midX - 2.dp.toPx() - barW
                        drawRoundRect(
                            color = pnlCol,
                            topLeft = Offset(left, 2.dp.toPx()),
                            size = Size(barW, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
                Text(
                    text = if (hasTrades) {
                        Formatters.compactMoney(stat.netPnl, currency, g.privacyBlurBalances)
                    } else "–",
                    style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), g.tabularMono),
                    color = if (hasTrades) pnlCol else g.textTertiary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.width(62.dp)
                )
            }
        }
    }
}

@Composable
fun PeriodBarChart(
    bars: List<Pair<String, Double>>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    if (bars.isEmpty()) return
    val maxAbs = bars.maxOfOrNull { abs(it.second) }?.takeIf { it > 1e-6 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val midY = size.height / 2f
            drawLine(
                color = g.divider,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            val slotW = size.width / bars.size
            val barW = (slotW * 0.62f).coerceAtMost(36.dp.toPx())
            bars.forEachIndexed { i, (_, value) ->
                val x = i * slotW + (slotW - barW) / 2f
                val h = ((abs(value) / maxAbs).toFloat() * (midY - 12.dp.toPx())).coerceAtLeast(4.dp.toPx())
                val topY = if (value >= 0) midY - h else midY
                drawRoundRect(
                    color = if (value >= 0) g.profit else g.loss,
                    topLeft = Offset(x, topY),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { (label, valAmt) ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = g.textSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = Formatters.compactMoney(valAmt, currency, g.privacyBlurBalances),
                        style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                        color = if (valAmt >= 0) g.profit else g.loss,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RHistogramChart(
    buckets: List<HistogramBucket>,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    if (buckets.isEmpty()) return
    val maxCount = buckets.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { b ->
                val frac = (b.count.toFloat() / maxCount).coerceAtLeast(0.06f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (b.count > 0) {
                        Text(
                            text = "${b.count}",
                            style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                            color = g.textPrimary
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((frac * 92).dp)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(if (b.isPositive) g.profit.copy(alpha = 0.85f) else g.loss.copy(alpha = 0.85f))
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            buckets.forEach { b ->
                Text(
                    text = b.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CalendarHeatmapGrid(
    month: YearMonth,
    dailyMap: Map<LocalDate, DailyPnlCell>,
    selectedDate: LocalDate?,
    currency: String,
    onDayClick: (LocalDate) -> Unit
) {
    val g = GlassTheme.colors
    val firstDay = month.atDay(1)
    val startOffset = firstDay.dayOfWeek.value - 1 // Mon=0..Sun=6
    val totalCells = ((startOffset + month.lengthOfMonth() + 6) / 7) * 7
    val maxDailyAbs = dailyMap.values.maxOfOrNull { abs(it.netPnl) }?.takeIf { it > 1e-6 } ?: 1.0
    val headers = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Header row with WEEKLY column
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            headers.forEach { h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                    color = g.textTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "WEEKLY",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = g.profit,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(56.dp)
            )
        }

        val numWeeks = totalCells / 7
        for (week in 0 until numWeeks) {
            var weekPnl = 0.0
            var weekDays = 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (dow in 0..6) {
                    val dayNum = week * 7 + dow - startOffset + 1
                    if (dayNum in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNum)
                        val cell = dailyMap[date]
                        if (cell != null) {
                            weekPnl += cell.netPnl
                            weekDays++
                        }
                        val isSelected = selectedDate == date
                        val bg = if (cell != null) {
                            val intensity = (abs(cell.netPnl) / maxDailyAbs).toFloat().coerceIn(0.24f, 0.72f)
                            (if (cell.netPnl >= 0) g.profit else g.loss).copy(alpha = intensity)
                        } else {
                            if (g.isDark) Color(0xFF14171F) else g.glassSurfaceSubtle
                        }
                        val borderCol = when {
                            isSelected -> g.accent
                            cell != null -> (if (cell.netPnl >= 0) g.profit else g.loss).copy(alpha = 0.8f)
                            else -> g.divider
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.92f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(if (isSelected) 1.5.dp else 0.7.dp, borderCol, RoundedCornerShape(8.dp))
                                .clickable { onDayClick(date) }
                                .padding(horizontal = 2.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$dayNum",
                                style = numericTextStyle(
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (cell != null || isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    g.tabularMono
                                ),
                                color = if (cell != null) Color.White else g.textSecondary,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            if (cell != null) {
                                Text(
                                    text = Formatters.compactMoney(cell.netPnl, currency, g.privacyBlurBalances),
                                    style = numericTextStyle(
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        g.tabularMono
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }

                // Weekly summary column
                val weekCol = when {
                    weekDays == 0 -> g.textPrimary
                    weekPnl >= 0 -> g.profit
                    else -> g.loss
                }
                val weekBg = when {
                    weekDays == 0 -> if (g.isDark) Color(0xFF14171F) else g.glassSurfaceSubtle
                    weekPnl >= 0 -> g.profit.copy(alpha = 0.14f)
                    else -> g.loss.copy(alpha = 0.14f)
                }
                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(weekBg)
                        .border(0.7.dp, g.divider, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "WEEKLY",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                        color = g.textTertiary,
                        maxLines = 1
                    )
                    Text(
                        text = if (weekDays > 0) Formatters.compactMoney(weekPnl, currency, g.privacyBlurBalances) else "${Formatters.currencySymbol(currency)}0",
                        style = numericTextStyle(
                            MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            g.tabularMono
                        ),
                        color = weekCol,
                        maxLines = 1
                    )
                    Text(
                        text = "$weekDays days",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = g.textTertiary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        // Legend matching reference screenshot
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendDot(g.profit, "Profitable Day")
            CalendarLegendDot(g.loss, "Losing Day")
            CalendarLegendDot(if (g.isDark) Color(0xFF282D3A) else g.divider, "No Trades")
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    val g = GlassTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
    }
}

@Composable
fun DayHourMatrixGrid(
    matrix: Map<Pair<Int, Int>, Double>
) {
    val g = GlassTheme.colors
    val maxAbs = matrix.values.maxOfOrNull { abs(it) }?.takeIf { it > 1e-6 } ?: 1.0
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    val hourLabels = listOf("00", "04", "08", "12", "16", "20")

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(0.9f))
            hourLabels.forEach { hl ->
                Text(
                    text = "${hl}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        days.forEachIndexed { dIdx, dName ->
            val dow = dIdx + 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dName,
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textSecondary,
                    modifier = Modifier.weight(0.9f)
                )
                for (bucket in 0..5) {
                    val v = matrix[dow to bucket]
                    val col = if (v != null && abs(v) > 0.01) {
                        val alpha = (abs(v) / maxAbs).toFloat().coerceIn(0.22f, 0.88f)
                        (if (v >= 0) g.profit else g.loss).copy(alpha = alpha)
                    } else {
                        g.glassSurfaceSubtle
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(col)
                            .border(0.5.dp, g.divider, RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
}
