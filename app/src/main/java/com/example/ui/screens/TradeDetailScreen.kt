package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.TradeEntity
import com.example.data.local.TradeImageEntity
import com.example.data.local.TradeWithImages
import com.example.data.model.ImagePhase
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.io.File

@Composable
fun TradeDetailScreen(
    twi: TradeWithImages,
    accountColor: Color? = null,
    currency: String,
    timezone: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSaveWorkspace: (TradeEntity, List<Pair<Uri, String>>, List<TradeImageEntity>) -> Unit,
    onOpenAnalytics: () -> Unit,
    onDelete: () -> Unit,
    onAskAi: (String, String?) -> Unit
) {
    val g = GlassTheme.colors
    val t = twi.trade
    val isLong = t.direction == "LONG"
    val outcomeLabel = when {
        !t.isClosed -> "OPEN"
        t.netPnl > 0 -> "WINNER"
        t.netPnl < 0 -> "LOSER"
        else -> "BREAKEVEN"
    }
    val outcomeColor = when {
        t.netPnl > 0 -> g.profit
        t.netPnl < 0 -> g.loss
        else -> g.textSecondary
    }
    val dirColor = if (isLong) g.profit else g.loss

    // Editable workspace state synced to the trade
    var preAnalysis by remember(t.id, t.preTradeAnalysis) { mutableStateOf(t.preTradeAnalysis) }
    var postReview by remember(t.id, t.postTradeReview, t.notes) {
        mutableStateOf(t.postTradeReview.ifBlank { t.notes })
    }
    var emotionsText by remember(t.id, t.preEmotion) {
        mutableStateOf(
            if (t.preEmotion.isBlank()) ""
            else if (t.postEmotion.isNotBlank() && t.postEmotion != t.preEmotion && t.postEmotion != "Neutral") {
                "${t.preEmotion}, ${t.postEmotion}"
            } else t.preEmotion
        )
    }
    var lessonsText by remember(t.id, t.lessonsLearned) { mutableStateOf(t.lessonsLearned) }
    var rrLeft by remember(t.id, t.plannedRiskLeft) {
        mutableStateOf(formatRatioNumber(t.plannedRiskLeft))
    }
    var rrRight by remember(t.id, t.plannedRiskRight) {
        mutableStateOf(formatRatioNumber(t.plannedRiskRight))
    }
    var tradeRating by remember(t.id, t.tradeRating) { mutableFloatStateOf(t.tradeRating.coerceIn(1f, 10f)) }
    var tagsInput by remember(t.id, t.customTagsCsv, t.mistakeTagsCsv) {
        mutableStateOf(
            listOf(t.customTagsCsv, t.mistakeTagsCsv).filter { it.isNotBlank() }.joinToString(", ")
        )
    }
    var timeframe by remember(t.id, t.timeframe) { mutableStateOf(t.timeframe.ifBlank { "15m" }) }

    val checklistItems = remember(t.id, t.checklistJson) {
        mutableStateListOf<ChecklistEntry>().apply {
            addAll(parseChecklistJson(t.checklistJson))
        }
    }
    val keepImages = remember(t.id, twi.images) {
        mutableStateListOf<TradeImageEntity>().apply { addAll(twi.images) }
    }
    val newImages = remember(t.id) { mutableStateListOf<Pair<Uri, String>>() }
    var selectedPhase by remember { mutableStateOf(ImagePhase.ENTRY) }

    // Section ordering & visibility via Arrange dialog
    var sectionOrder by remember { mutableStateOf(JournalSection.entries.toList()) }
    var hiddenSections by remember { mutableStateOf(emptySet<JournalSection>()) }

    var showArrange by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var lightboxModel by remember { mutableStateOf<Pair<Any, String>?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        uris.forEach { uri -> newImages.add(uri to selectedPhase.name) }
    }

    fun buildUpdatedTrade(): TradeEntity {
        val checkedPct = if (checklistItems.isNotEmpty()) {
            ((checklistItems.count { it.checked }.toFloat() / checklistItems.size) * 100f).toInt()
        } else t.ruleAdherenceScore
        val parsedEmotions = emotionsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return t.copy(
            preTradeAnalysis = preAnalysis.trim(),
            postTradeReview = postReview.trim(),
            notes = postReview.trim(),
            lessonsLearned = lessonsText.trim(),
            preEmotion = parsedEmotions.firstOrNull() ?: t.preEmotion,
            postEmotion = parsedEmotions.getOrNull(1) ?: t.postEmotion,
            plannedRiskLeft = rrLeft.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0,
            plannedRiskRight = rrRight.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 2.0,
            tradeRating = tradeRating.coerceIn(1f, 10f),
            customTagsCsv = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", "),
            checklistJson = encodeChecklistJson(checklistItems.toList()),
            ruleAdherenceScore = checkedPct,
            timeframe = timeframe
        )
    }

    fun resetEdits() {
        preAnalysis = t.preTradeAnalysis
        postReview = t.postTradeReview.ifBlank { t.notes }
        emotionsText = t.preEmotion
        lessonsText = t.lessonsLearned
        rrLeft = formatRatioNumber(t.plannedRiskLeft)
        rrRight = formatRatioNumber(t.plannedRiskRight)
        tradeRating = t.tradeRating.coerceIn(1f, 10f)
        tagsInput = listOf(t.customTagsCsv, t.mistakeTagsCsv).filter { it.isNotBlank() }.joinToString(", ")
        timeframe = t.timeframe.ifBlank { "15m" }
        checklistItems.clear(); checklistItems.addAll(parseChecklistJson(t.checklistJson))
        keepImages.clear(); keepImages.addAll(twi.images)
        newImages.clear()
    }

    val fieldBg = g.surfaceInset
    val assetTint = when (t.assetClass) {
        "COMMODITY" -> Color(0xFFF59E0B)
        "INDEX" -> Color(0xFF38BDF8)
        else -> g.accent
    }

    LiquidGlassBackground(showHeroArtwork = !g.isDark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. HEADER & ACTION TOOLBAR (matching Screenshot!)
            LiquidGlassCard(elevated = true, cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(fieldBg)
                                .border(0.8.dp, g.divider, RoundedCornerShape(10.dp))
                                .clickable(onClick = onBack)
                                .testTag("workspace_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = g.textPrimary, modifier = Modifier.size(18.dp))
                        }

                        // Instrument badge
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(assetTint.copy(alpha = 0.22f))
                                .border(1.dp, assetTint.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.instrument.take(2),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = assetTint
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = t.instrument,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                                    color = g.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(outcomeColor.copy(alpha = 0.18f))
                                        .border(0.75.dp, outcomeColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = outcomeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.4.sp),
                                        color = outcomeColor
                                    )
                                }
                                if (t.accountName.isNotBlank()) {
                                    SmallGlassChip(t.accountName, accountColor ?: g.accentSecondary)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(if (isLong) "Long" else "Short")
                                    append(" · Entry ${formatJournalPrice(t.entryPrice)}")
                                    append(" · Size ${t.lotSize}")
                                    append(" · ${Formatters.dateTime(t.entryTimeMillis, timezone)}")
                                },
                                style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                                color = g.textSecondary,
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_trade_button")) {
                            Icon(Icons.Filled.Edit, "Edit trade prices", tint = g.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("delete_trade_button")) {
                            Icon(Icons.Filled.Delete, "Delete trade", tint = g.loss, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Toolbar row: Arrange | Reset | Report | Analytics | Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkspaceToolbarButton(
                        label = "Arrange",
                        icon = Icons.Filled.Tune,
                        onClick = { showArrange = true },
                        modifier = Modifier.testTag("workspace_arrange_button")
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(fieldBg)
                            .border(0.8.dp, g.divider, RoundedCornerShape(10.dp))
                            .clickable { resetEdits() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Refresh, "Reset unsaved edits", tint = g.textSecondary, modifier = Modifier.size(17.dp))
                    }
                    WorkspaceToolbarButton(
                        label = "Report",
                        icon = Icons.Filled.Description,
                        onClick = { showReport = true },
                        modifier = Modifier.testTag("workspace_report_button")
                    )
                    WorkspaceToolbarButton(
                        label = "Analytics",
                        icon = Icons.Filled.Analytics,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.testTag("workspace_analytics_button")
                    )
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(g.accent)
                            .clickable {
                                onSaveWorkspace(buildUpdatedTrade(), newImages.toList(), keepImages.toList())
                            }
                            .padding(horizontal = 20.dp)
                            .testTag("workspace_save_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            // 2. DYNAMIC ORDERED SECTIONS
            sectionOrder.filter { it !in hiddenSections }.forEach { section ->
                when (section) {
                    JournalSection.ANALYSIS_REVIEW -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 340.dp) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    JournalTextAreaField(
                                        icon = Icons.Filled.Assignment,
                                        label = "Pre-Trade Analysis",
                                        value = preAnalysis,
                                        onValueChange = { preAnalysis = it },
                                        placeholder = "What did you see? Plan, thesis, levels, risk…",
                                        modifier = Modifier.weight(1f),
                                        minHeightDp = 108
                                    )
                                    JournalTextAreaField(
                                        icon = Icons.Filled.CheckCircleOutline,
                                        label = "Post-Trade Review",
                                        value = postReview,
                                        onValueChange = { postReview = it },
                                        placeholder = "What happened? Execution, slippage, improvements…",
                                        modifier = Modifier.weight(1f),
                                        minHeightDp = 108
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    JournalTextAreaField(
                                        icon = Icons.Filled.Assignment,
                                        label = "Pre-Trade Analysis",
                                        value = preAnalysis,
                                        onValueChange = { preAnalysis = it },
                                        placeholder = "What did you see? Plan, thesis, levels, risk…"
                                    )
                                    JournalTextAreaField(
                                        icon = Icons.Filled.CheckCircleOutline,
                                        label = "Post-Trade Review",
                                        value = postReview,
                                        onValueChange = { postReview = it },
                                        placeholder = "What happened? Execution, slippage, improvements…"
                                    )
                                }
                            }
                        }
                    }

                    JournalSection.EMOTIONS_LESSONS -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 340.dp) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    JournalTextAreaField(
                                        icon = Icons.Filled.SentimentSatisfied,
                                        label = "Emotions",
                                        value = emotionsText,
                                        onValueChange = { emotionsText = it },
                                        placeholder = "Calm, anxious, FOMO, confident…",
                                        modifier = Modifier.weight(1f),
                                        minHeightDp = 88
                                    )
                                    JournalTextAreaField(
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        label = "Lessons Learned",
                                        value = lessonsText,
                                        onValueChange = { lessonsText = it },
                                        placeholder = "Key takeaways to repeat or avoid…",
                                        modifier = Modifier.weight(1f),
                                        minHeightDp = 88
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    JournalTextAreaField(
                                        icon = Icons.Filled.Mood,
                                        label = "Emotions",
                                        value = emotionsText,
                                        onValueChange = { emotionsText = it },
                                        placeholder = "Calm, anxious, FOMO, confident…"
                                    )
                                    JournalTextAreaField(
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        label = "Lessons Learned",
                                        value = lessonsText,
                                        onValueChange = { lessonsText = it },
                                        placeholder = "Key takeaways to repeat or avoid…"
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Calm", "Focused", "Confident", "Anxious", "FOMO", "Disciplined", "Frustrated").forEach { mood ->
                                val active = emotionsText.contains(mood, ignoreCase = true)
                                LiquidGlassPill(mood, active, {
                                    val list = emotionsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                                    if (active) list.removeAll { it.equals(mood, true) } else list.add(mood)
                                    emotionsText = list.joinToString(", ")
                                })
                            }
                        }
                    }

                    JournalSection.RR_RATING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RiskRewardCard(
                                leftRatio = rrLeft,
                                rightRatio = rrRight,
                                actualR = t.rMultiple,
                                onLeftChange = { rrLeft = it },
                                onRightChange = { rrRight = it },
                                modifier = Modifier.weight(1f)
                            )
                            RatingSliderCard(
                                rating = tradeRating,
                                onRatingChange = { tradeRating = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    JournalSection.TAGS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            JournalSectionLabel(icon = Icons.Filled.Label, label = "Tags", tint = g.accent)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(fieldBg)
                                    .border(0.8.dp, g.divider, RoundedCornerShape(13.dp))
                                    .padding(horizontal = 13.dp, vertical = 13.dp)
                            ) {
                                if (tagsInput.isEmpty()) {
                                    Text(
                                        text = "breakout, trend, news (comma separated)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = g.textTertiary
                                    )
                                }
                                BasicTextField(
                                    value = tagsInput,
                                    onValueChange = { tagsInput = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = g.textPrimary),
                                    cursorBrush = SolidColor(g.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            val parsedTags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            if (parsedTags.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    parsedTags.forEach { tag ->
                                        SmallGlassChip("#$tag", g.accent)
                                    }
                                }
                            }
                        }
                    }

                    JournalSection.CHECKLIST -> {
                        ExecutionChecklistSection(
                            items = checklistItems,
                            onToggleItem = { idx ->
                                val cur = checklistItems[idx]
                                checklistItems[idx] = cur.copy(checked = !cur.checked)
                            },
                            onAddCustomItem = { label ->
                                checklistItems.add(ChecklistEntry(label, checked = false))
                            }
                        )
                    }

                    JournalSection.SCREENSHOTS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            JournalSectionLabel(
                                icon = Icons.Filled.Image,
                                label = "Screenshots",
                                tint = g.accent,
                                trailing = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ImagePhase.entries.forEach { ph ->
                                            val sel = selectedPhase == ph
                                            Text(
                                                text = ph.name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (sel) g.accent else g.textTertiary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (sel) g.accent.copy(alpha = 0.14f) else Color.Transparent)
                                                    .clickable { selectedPhase = ph }
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Add Image tile
                                Column(
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 88.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(fieldBg)
                                        .border(1.dp, g.divider, RoundedCornerShape(14.dp))
                                        .clickable {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("workspace_add_image_button"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.Add, "Add chart screenshot", tint = g.textSecondary, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text("Add Image", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                                }

                                keepImages.forEach { img ->
                                    WorkspaceImageThumb(
                                        model = File(img.localPath),
                                        phase = img.phaseTag,
                                        onClick = { lightboxModel = File(img.localPath) to img.phaseTag },
                                        onRemove = { keepImages.remove(img) }
                                    )
                                }
                                newImages.forEach { pair ->
                                    WorkspaceImageThumb(
                                        model = pair.first,
                                        phase = pair.second,
                                        onClick = { lightboxModel = pair.first to pair.second },
                                        onRemove = { newImages.remove(pair) }
                                    )
                                }
                            }
                        }
                    }

                    JournalSection.CHART_LEVELS -> {
                        LiquidGlassCard(elevated = true, cornerRadius = 18.dp) {
                            // Summary row matching screenshot bottom section
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(assetTint.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(t.instrument.take(2), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = assetTint)
                                    }
                                    Text(t.instrument, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = g.textPrimary)
                                    SmallGlassChip(if (isLong) "• LONG" else "• SHORT", dirColor)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CompactChartStat("ENTRY", formatJournalPrice(t.entryPrice), g.textPrimary)
                                    CompactChartStat("EXIT", t.exitPrice?.let(::formatJournalPrice) ?: "—", g.textPrimary)
                                    CompactChartStat(
                                        "P&L",
                                        Formatters.money(t.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                                        outcomeColor
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Analyze / Replay / Timeframes toolbar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SmallActionPill("Analyze", Icons.AutoMirrored.Filled.ShowChart, g.accent) {
                                    val prompt = "Review my ${t.instrument} ${t.direction} trade ($outcomeLabel, Net PnL ${Formatters.money(t.netPnl, currency, signed = true)}, " +
                                        "Entry ${t.entryPrice}, SL ${t.stopLoss ?: "none"}, TP ${t.takeProfit ?: "none"}, Exit ${t.exitPrice ?: "none"}, " +
                                        "Rating ${"%.1f".format(tradeRating)}/10, Checklist ${checklistItems.count { it.checked }}/${checklistItems.size}). " +
                                        "Pre-trade: ${preAnalysis.ifBlank { "none" }}. Post-trade: ${postReview.ifBlank { "none" }}. " +
                                        "Emotions: ${emotionsText.ifBlank { "none" }}. Lessons: ${lessonsText.ifBlank { "none" }}. " +
                                        "Give 3 sharp critiques and 1 exact improvement rule."
                                    onAskAi(prompt, keepImages.firstOrNull()?.localPath)
                                }
                                SmallActionPill("Edit Prices", Icons.Filled.PlayArrow, g.accent) {
                                    onEdit()
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(fieldBg)
                                        .border(0.6.dp, g.divider, RoundedCornerShape(10.dp))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf("1m", "5m", "15m", "1H", "4H", "1D").forEach { tf ->
                                        val sel = timeframe.equals(tf, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (sel) g.accent else Color.Transparent)
                                                .clickable { timeframe = tf }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = tf,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                                                color = if (sel) Color.White else g.textSecondary
                                            )
                                        }
                                    }
                                }
                                if (keepImages.isNotEmpty() || newImages.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(fieldBg)
                                            .border(0.6.dp, g.divider, RoundedCornerShape(8.dp))
                                            .clickable {
                                                val first = keepImages.firstOrNull()?.let { File(it.localPath) to it.phaseTag }
                                                    ?: newImages.firstOrNull()?.let { it.first to it.second }
                                                if (first != null) lightboxModel = first
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.OpenInFull, "Expand chart", tint = g.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Chart visual area: Screenshot if attached, otherwise honest vector price-level map!
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(g.surfaceInset)
                                    .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val firstSaved = keepImages.firstOrNull()
                                val firstNew = newImages.firstOrNull()
                                when {
                                    firstSaved != null -> {
                                        AsyncImage(
                                            model = File(firstSaved.localPath),
                                            contentDescription = "Primary trade chart",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { lightboxModel = File(firstSaved.localPath) to firstSaved.phaseTag }
                                        )
                                    }
                                    firstNew != null -> {
                                        AsyncImage(
                                            model = firstNew.first,
                                            contentDescription = "New trade chart",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { lightboxModel = firstNew.first to firstNew.second }
                                        )
                                    }
                                    t.entryPrice > 0.0 -> {
                                        TradePriceLevelsCanvas(
                                            trade = t,
                                            modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)
                                        )
                                    }
                                    else -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(20.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ShowChart, null, tint = g.textTertiary, modifier = Modifier.size(30.dp))
                                            Text(
                                                "No chart screenshot attached",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = g.textPrimary
                                            )
                                            Text(
                                                "Attach your TradingView or MT5 screenshot to visualize this trade directly inside your journal.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = g.textTertiary,
                                                textAlign = TextAlign.Center
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(g.accent.copy(alpha = 0.16f))
                                                    .border(0.75.dp, g.accent.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                                                    .clickable {
                                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                            ) {
                                                Text("Attach Chart", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = g.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom AI Coach CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(g.accent.copy(alpha = 0.14f))
                    .border(0.85.dp, g.accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .clickable {
                        val prompt = "Coach me on my ${t.instrument} ${t.direction} ($outcomeLabel, Net PnL ${Formatters.money(t.netPnl, currency, signed = true)}). " +
                            "Pre: ${preAnalysis.ifBlank { "none" }}. Post: ${postReview.ifBlank { "none" }}. " +
                            "Lessons: ${lessonsText.ifBlank { "none" }}. Rating ${"%.1f".format(tradeRating)}/10."
                        onAskAi(prompt, keepImages.firstOrNull()?.localPath)
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = g.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Deep-Review This Journal with AI Coach",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = g.accent
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
        }

        // Fullscreen Pinch-Zoom Lightbox
        lightboxModel?.let { (model, phase) ->
            var scale by remember { mutableFloatStateOf(1f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                        }
                    }
            ) {
                AsyncImage(
                    model = model,
                    contentDescription = phase,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                )
                IconButton(
                    onClick = { lightboxModel = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Filled.Close, "Close fullscreen image", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("$phase · Pinch to zoom", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        if (showArrange) {
            ArrangeSectionsDialog(
                order = sectionOrder,
                hidden = hiddenSections,
                onToggleVisibility = { s ->
                    hiddenSections = if (s in hiddenSections) hiddenSections - s else hiddenSections + s
                },
                onMove = { from, to ->
                    if (to in sectionOrder.indices) {
                        val mutable = sectionOrder.toMutableList()
                        val item = mutable.removeAt(from)
                        mutable.add(to, item)
                        sectionOrder = mutable
                    }
                },
                onResetOrder = {
                    sectionOrder = JournalSection.entries.toList()
                    hiddenSections = emptySet()
                },
                onDismiss = { showArrange = false }
            )
        }

        if (showReport) {
            TradeReportDialog(
                trade = buildUpdatedTrade(),
                preAnalysis = preAnalysis,
                postReview = postReview,
                emotions = emotionsText,
                lessons = lessonsText,
                plannedRatio = "${rrLeft}:${rrRight}",
                rating = tradeRating,
                tags = tagsInput,
                checklist = checklistItems.toList(),
                currency = currency,
                timezone = timezone,
                onDismiss = { showReport = false }
            )
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete ${t.instrument} Trade?") },
                text = { Text("This permanently removes the trade record and all attached chart screenshots from your local vault.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete() }) {
                        Text("Delete", color = g.loss)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                }
            )
        }
    }
}

private fun formatRatioNumber(v: Double): String {
    return if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(java.util.Locale.US, v)
}

@Composable
private fun WorkspaceToolbarButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val fieldBg = g.surfaceInset
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fieldBg)
            .border(0.8.dp, g.borderSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = g.textSecondary, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = g.textPrimary, maxLines = 1)
    }
}

@Composable
private fun SmallActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(0.7.dp, tint.copy(alpha = 0.40f), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tint, maxLines = 1)
    }
}

@Composable
private fun CompactChartStat(label: String, value: String, color: Color) {
    val g = GlassTheme.colors
    Column(horizontalAlignment = Alignment.End) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.5.sp), color = g.textTertiary)
        Text(value, style = numericTextStyle(MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono), color = color)
    }
}

@Composable
private fun WorkspaceImageThumb(
    model: Any,
    phase: String,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val g = GlassTheme.colors
    Box(
        modifier = Modifier
            .size(width = 122.dp, height = 88.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(0.8.dp, g.divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = model,
            contentDescription = phase,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(phase, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Close, "Remove image", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}
