package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.model.ForexSession
import com.example.data.model.NotificationSettings
import com.example.data.model.ReminderType
import com.example.data.model.TradingDefaults
import com.example.domain.ForexSessionEngine
import com.example.domain.GuardrailStatus
import com.example.domain.SessionWindowStatus
import com.example.notifications.NotificationHelper
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.XtradeTopBar
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

@Composable
fun SessionsScreen(
    reminders: List<ReminderEntity>,
    guardrails: GuardrailStatus,
    tradingDefaults: TradingDefaults,
    notifSettings: NotificationSettings,
    pinEnabled: Boolean = false,
    onBack: (() -> Unit)? = null,
    onStartWalkthrough: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onToggleReminder: (ReminderEntity, Boolean) -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onUpdateNotifSettings: ((NotificationSettings) -> NotificationSettings) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val g = GlassTheme.colors
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(ctx)) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            tick++
        }
    }

    val statuses = remember(tick, tradingDefaults.displayTimezone) {
        ForexSessionEngine.getLiveStatuses(Instant.now(), tradingDefaults.displayTimezone)
    }
    val overlapNow = remember(tick) { ForexSessionEngine.isLondonNyOverlap(Instant.now()) }
    val utcMinuteNow = remember(tick) {
        val z = Instant.now().atZone(ZoneId.of("UTC"))
        z.hour * 60 + z.minute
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                XtradeTopBar(
                    title = "Sessions",
                    subtitle = if (overlapNow) "LDN + NY Overlap Active · High Volatility" else "DST-aware · ${tradingDefaults.displayTimezone}",
                    pinEnabled = pinEnabled,
                    onBack = onBack,
                    onStartWalkthrough = onStartWalkthrough,
                    onToggleTheme = onToggleTheme,
                    onTogglePrivacy = onTogglePrivacy,
                    onLockNow = onLockNow
                )
                LiquidGlassButton(
                    text = "New Alert / Check-In",
                    leadingIcon = Icons.Filled.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_reminder_button")
                )
            }
        }

        // Notification permission banner on Android 13+
        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                LiquidGlassCard(accentTint = g.warning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifications", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.warning)
                            Text("Enable for session opens and loss alerts.", style = MaterialTheme.typography.bodySmall, color = g.textPrimary)
                        }
                        Spacer(Modifier.size(8.dp))
                        LiquidGlassButton("Allow", onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, tintColor = g.warning)
                    }
                }
            }
        }

        // Live 24-Hour Forex Session Timeline Card
        item {
            LiquidGlassCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("24H Global Session Map (UTC)", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    if (overlapNow) SmallGlassChip("OVERLAP", g.profit)
                }
                Spacer(Modifier.height(12.dp))
                ForexTimelineCanvas(statuses = statuses, currentUtcMinute = utcMinuteNow)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statuses.forEach { st ->
                        SessionClockRow(st)
                    }
                }
            }
        }

        // Today's Risk Guardrails Card
        item {
            LiquidGlassCard(
                accentTint = if (guardrails.alerts.isNotEmpty()) g.loss else g.profit
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconBadge(
                        Icons.Filled.Shield,
                        if (guardrails.alerts.isNotEmpty()) g.loss else g.profit,
                        size = 40
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Today's Risk Guardrails", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                        Text(
                            text = "${guardrails.todayTradeCount} / ${tradingDefaults.maxTradesPerDay} trades · Loss ${Formatters.money(guardrails.todayPnl, tradingDefaults.baseCurrency, signed = true, masked = g.privacyBlurBalances)} / -${tradingDefaults.maxDailyLossAmount.toInt()}",
                            style = numericTextStyle(MaterialTheme.typography.bodySmall, g.tabularMono),
                            color = g.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Overtrading & Daily Loss Alerts", style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                    LiquidGlassSwitch(
                        checked = notifSettings.riskGuardrailsEnabled,
                        onCheckedChange = { v -> onUpdateNotifSettings { it.copy(riskGuardrailsEnabled = v) } }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    thickness = 0.7.dp,
                    color = g.borderSubtle
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Weekly AI Digest Reminder", style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                        Text(
                            "Sundays at ${Formatters.timeOnly(notifSettings.weeklyDigestHour, notifSettings.weeklyDigestMinute)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = g.textSecondary
                        )
                    }
                    LiquidGlassSwitch(
                        checked = notifSettings.weeklyDigestEnabled,
                        onCheckedChange = { v -> onUpdateNotifSettings { it.copy(weeklyDigestEnabled = v) } }
                    )
                }
            }
        }

        // Scheduled Alarms, Session Alerts & Price Watchlist Check-ins
        item {
            GlassSectionHeader(
                title = "Active Alarms & Check-Ins",
                subtitle = "${reminders.count { it.enabled }} armed of ${reminders.size}",
                trailing = {
                    LiquidGlassPill("Test Pop", false, onSendTestNotification, leadingIcon = Icons.Filled.NotificationsActive)
                }
            )
        }

        if (reminders.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text("No alarms yet. Tap + New to add a session alert, custom trading alarm, prep checklist, or price level check-in.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                }
            }
        } else {
            items(reminders, key = { it.id }) { rem ->
                val badgeColor = when (rem.type) {
                    "SESSION" -> g.accent
                    "PRICE_WATCHLIST" -> g.warning
                    "REVIEW_NUDGE", "PREP_NUDGE" -> g.info
                    else -> g.profit
                }
                LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.animateItem()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconBadge(
                            if (rem.type == "SESSION") Icons.Filled.Schedule else Icons.Filled.Alarm,
                            badgeColor,
                            size = 38
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = rem.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary
                                )
                                SmallGlassChip(
                                    runCatching { ReminderType.valueOf(rem.type).label }.getOrDefault(rem.type),
                                    badgeColor
                                )
                            }
                            Text(
                                text = buildString {
                                    append(Formatters.timeOnly(rem.hour, rem.minute))
                                    if (!rem.instrument.isNullOrBlank() && rem.targetPrice != null) {
                                        append(" · ${rem.instrument} ${rem.directionHint.orEmpty()} ${rem.targetPrice}")
                                    }
                                    if (rem.message.isNotBlank()) append(" · ${rem.message}")
                                },
                                style = numericTextStyle(MaterialTheme.typography.bodySmall, g.tabularMono),
                                color = g.textSecondary,
                                maxLines = 2
                            )
                        }
                        LiquidGlassSwitch(
                            checked = rem.enabled,
                            onCheckedChange = { onToggleReminder(rem, it) }
                        )
                        IconButton(onClick = { onDeleteReminder(rem) }) {
                            Icon(Icons.Filled.Delete, "Delete alert", tint = g.textTertiary)
                        }
                    }
                    if (rem.checklistCsv.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rem.checklistCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }.forEach { item ->
                                SmallGlassChip("☐ $item", g.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReminderOverlay(
            onSave = { rem ->
                onSaveReminder(rem)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun ForexTimelineCanvas(
    statuses: List<SessionWindowStatus>,
    currentUtcMinute: Int
) {
    val g = GlassTheme.colors
    val colors = mapOf(
        ForexSession.SYDNEY to Color(0xFF818CF8),
        ForexSession.TOKYO to Color(0xFFF59E0B),
        ForexSession.LONDON to g.accent,
        ForexSession.NEW_YORK to g.profit
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
            val rowH = size.height / statuses.size
            val barH = rowH * 0.56f
            statuses.forEachIndexed { idx, st ->
                val y = idx * rowH + (rowH - barH) / 2f
                // Track
                drawRoundRect(
                    color = g.divider.copy(alpha = 0.4f),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                val barCol = (colors[st.session] ?: g.accent).copy(alpha = if (st.isOpen) 0.92f else 0.48f)
                val startX = (st.openMinuteUtc / 1440f) * size.width
                val endX = (st.closeMinuteUtc / 1440f) * size.width
                if (startX < endX) {
                    drawRoundRect(
                        color = barCol,
                        topLeft = Offset(startX, y),
                        size = Size((endX - startX).coerceAtLeast(6.dp.toPx()), barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                } else {
                    // Wraps midnight UTC (Sydney/Tokyo)
                    drawRoundRect(
                        color = barCol,
                        topLeft = Offset(startX, y),
                        size = Size(size.width - startX, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = barCol,
                        topLeft = Offset(0f, y),
                        size = Size(endX.coerceAtLeast(6.dp.toPx()), barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            // Current time cursor line
            val nowX = (currentUtcMinute / 1440f) * size.width
            drawLine(
                color = g.textPrimary,
                start = Offset(nowX, 0f),
                end = Offset(nowX, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { lbl ->
                Text(lbl, style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono), color = g.textTertiary)
            }
        }
    }
}

@Composable
private fun SessionClockRow(st: SessionWindowStatus) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(g.surfaceInset)
            .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (st.isOpen) g.profit else g.textTertiary)
            )
            Column {
                Text(st.session.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
                Text(
                    "${st.openInUserTz} – ${st.closeInUserTz} (Local ${st.localTimeFormatted})",
                    style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                    color = g.textSecondary
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            SmallGlassChip(if (st.isOpen) "OPEN" else "CLOSED", if (st.isOpen) g.profit else g.textSecondary)
            Spacer(Modifier.height(2.dp))
            Text(
                "${st.transitionLabel} ${ForexSessionEngine.formatCountdown(st.minutesUntilTransition)}",
                style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                color = g.textTertiary
            )
        }
    }
}

@Composable
private fun AddReminderOverlay(
    onSave: (ReminderEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var type by remember { mutableStateOf(ReminderType.CUSTOM_ALARM) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var hourStr by remember { mutableStateOf("08") }
    var minStr by remember { mutableStateOf("30") }
    var instrument by remember { mutableStateOf("XAUUSD") }
    var targetPrice by remember { mutableStateOf("") }
    var directionHint by remember { mutableStateOf("ABOVE") }
    var checklist by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(g.scrim)
            .clickable { onDismiss() }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(g.surfaceSolid)
                .border(1.dp, g.borderSubtle, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New Alarm / Check-In", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Close", tint = g.textPrimary)
                }
            }
            Spacer(Modifier.height(8.dp))
            LiquidGlassSegmentedControl(
                options = listOf(ReminderType.CUSTOM_ALARM, ReminderType.SESSION, ReminderType.PRICE_WATCHLIST),
                selectedOption = type,
                labelProvider = {
                    when (it) {
                        ReminderType.CUSTOM_ALARM -> "Alarm"
                        ReminderType.SESSION -> "Session"
                        else -> "Price Check"
                    }
                },
                onSelect = { type = it }
            )
            Spacer(Modifier.height(10.dp))
            GlassField("Title", title, { title = it }, placeholder = "e.g., London Killzone Prep")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassField("Hour (0–23)", hourStr, { hourStr = it.filter(Char::isDigit).take(2) }, KeyboardType.Number, Modifier.weight(1f))
                GlassField("Min (0–59)", minStr, { minStr = it.filter(Char::isDigit).take(2) }, KeyboardType.Number, Modifier.weight(1f))
            }
            if (type == ReminderType.PRICE_WATCHLIST) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassField("Instrument", instrument, { instrument = it.uppercase() }, modifier = Modifier.weight(1f))
                    GlassField("Target Price", targetPrice, { targetPrice = it }, KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                LiquidGlassSegmentedControl(
                    options = listOf("ABOVE", "BELOW"),
                    selectedOption = directionHint,
                    labelProvider = { it },
                    onSelect = { directionHint = it }
                )
            }
            Spacer(Modifier.height(8.dp))
            GlassField("Note / Thesis", message, { message = it }, placeholder = "Check structure, spread & news")
            Spacer(Modifier.height(8.dp))
            GlassField("Checklist (separate with |)", checklist, { checklist = it }, placeholder = "HTF bias|News checked|Risk 1%")
            Spacer(Modifier.height(14.dp))
            LiquidGlassButton(
                text = "Save & Arm Alert",
                onClick = {
                    val h = hourStr.toIntOrNull()?.coerceIn(0, 23) ?: 8
                    val m = minStr.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val rem = ReminderEntity(
                        type = type.name,
                        title = title.ifBlank { type.label },
                        message = message.trim(),
                        instrument = if (type == ReminderType.PRICE_WATCHLIST) instrument else null,
                        targetPrice = if (type == ReminderType.PRICE_WATCHLIST) targetPrice.toDoubleOrNull() else null,
                        directionHint = if (type == ReminderType.PRICE_WATCHLIST) directionHint else null,
                        hour = h,
                        minute = m,
                        checklistCsv = checklist.trim(),
                        enabled = true
                    )
                    onSave(rem)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
