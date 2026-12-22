package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CachedModelEntity
import com.example.data.local.CoachMessageEntity
import com.example.data.local.CoachThreadEntity
import com.example.data.model.AiProvider
import com.example.data.model.AiSettings
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.theme.GlassTheme
import com.example.viewmodel.CoachUiState
import java.io.File

@Composable
fun CoachScreen(
    aiSettings: AiSettings,
    coachState: CoachUiState,
    messages: List<CoachMessageEntity>,
    threads: List<CoachThreadEntity>,
    cachedModels: List<CachedModelEntity>,
    hasActiveKey: Boolean,
    onSelectProvider: (AiProvider) -> Unit,
    onSelectModel: (String) -> Unit,
    onToggleContext: ((AiSettings) -> AiSettings) -> Unit,
    onFetchModels: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachUri: (Uri) -> Unit,
    onClearAttachment: () -> Unit,
    onSelectThread: (Long) -> Unit,
    onNewThread: () -> Unit,
    onDeleteThread: (Long) -> Unit,
    onOpenAiSettings: () -> Unit,
    onClearError: () -> Unit
) {
    val g = GlassTheme.colors
    var prompt by remember { mutableStateOf("") }
    var showModelBrowser by remember { mutableStateOf(false) }
    var showThreads by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onAttachUri) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val activeModelId = when (aiSettings.activeProvider) {
        AiProvider.GEMINI_BYO -> aiSettings.geminiModel
        AiProvider.OPENROUTER -> aiSettings.openRouterModel
        AiProvider.LOCAL_LAN -> aiSettings.localLanModel.ifBlank { "No model selected" }
    }

    val quickPrompts = listOf(
        "Weekly Review" to "Run a sharp weekly performance review on my logged trades. Highlight my best edge, worst leak, and 3 exact rules for next week.",
        "Find Biggest Leak" to "Identify my biggest dollar leak across mistake tags, emotions, sessions, and instruments. Be specific with exact numbers.",
        "Session Audit" to "Compare my Sydney, Tokyo, London, and NY session performance. Which windows should I trade aggressively and which should I stop trading?",
        "Risk & Tilt Check" to "Audit my rule adherence, loss streaks, lot consistency, and emotional triggers. Am I showing signs of revenge trading or overtrading?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(bottom = 86.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Coach", style = MaterialTheme.typography.displayMedium, color = g.textPrimary)
                Text(
                    text = "${aiSettings.activeProvider.shortLabel} · $activeModelId",
                    style = MaterialTheme.typography.labelMedium,
                    color = g.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                IconButton(onClick = { showThreads = true }) {
                    Icon(Icons.Filled.History, "Saved chats", tint = g.textPrimary)
                }
                IconButton(onClick = onNewThread) {
                    Icon(Icons.Filled.Add, "New chat", tint = g.textPrimary)
                }
                IconButton(onClick = onOpenAiSettings, modifier = Modifier.testTag("coach_keys_button")) {
                    Icon(Icons.Filled.Key, "Configure API Keys", tint = if (hasActiveKey) g.accent else g.warning)
                }
            }
        }

        // Provider Switcher & Model Browser Pill
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassSegmentedControl(
                options = AiProvider.entries,
                selectedOption = aiSettings.activeProvider,
                labelProvider = { it.shortLabel },
                onSelect = onSelectProvider
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    label = if (cachedModels.isEmpty()) "Browse Models" else "Model (${cachedModels.size})",
                    selected = true,
                    leadingIcon = Icons.Filled.Tune,
                    onClick = { showModelBrowser = true },
                    modifier = Modifier.testTag("open_model_browser_button")
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassPill("KPIs", aiSettings.includeKpiSummary, {
                        onToggleContext { it.copy(includeKpiSummary = !it.includeKpiSummary) }
                    })
                    LiquidGlassPill("Trades", aiSettings.includeRecentTrades, {
                        onToggleContext { it.copy(includeRecentTrades = !it.includeRecentTrades) }
                    })
                    LiquidGlassPill("Mistakes", aiSettings.includeMistakes, {
                        onToggleContext { it.copy(includeMistakes = !it.includeMistakes) }
                    })
                    LiquidGlassPill("Sessions", aiSettings.includeSessionStats, {
                        onToggleContext { it.copy(includeSessionStats = !it.includeSessionStats) }
                    })
                    LiquidGlassPill("Notes", aiSettings.includeNotes, {
                        onToggleContext { it.copy(includeNotes = !it.includeNotes) }
                    })
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // API Key Setup Callout if missing
        if (!hasActiveKey) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                LiquidGlassCard(accentTint = g.warning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BYO ${aiSettings.activeProvider.shortLabel} Key Needed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = g.warning
                            )
                            Text(
                                text = "Paste your own API key securely inside Settings. It is encrypted with Android Keystore and never leaves your phone except to call your chosen provider.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textPrimary
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        LiquidGlassButton(
                            text = "Set Key",
                            onClick = onOpenAiSettings,
                            tintColor = g.warning
                        )
                    }
                }
            }
        }

        // Error or Status banner
        if (coachState.errorMessage != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                LiquidGlassCard(accentTint = g.loss, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = coachState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = g.loss,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Filled.Close, "Dismiss error", tint = g.textPrimary)
                        }
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    LiquidGlassCard(elevated = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassIconBadge(Icons.Filled.AutoAwesome, g.accent, size = 48)
                            Text("Your Personal Edge Auditor", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                            Text(
                                text = "Ask anything about your win rate, sessions, mistakes, or attach a chart screenshot. Only toggled local data slices are sent.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                quickPrompts.forEach { (title, text) ->
                                    LiquidGlassButton(
                                        text = title,
                                        primary = false,
                                        onClick = { onSendMessage(text) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        LiquidGlassCard(
                            elevated = isUser,
                            accentTint = if (isUser) g.accent else null,
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            if (!msg.imagePath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(msg.imagePath),
                                    contentDescription = "Attached chart",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = g.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = buildString {
                                    append(if (isUser) "You" else msg.modelUsed.ifBlank { "Coach" })
                                    if (msg.contextSummary.isNotBlank()) append(" · ${msg.contextSummary}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textTertiary
                            )
                        }
                    }
                }
            }

            if (coachState.isSending) {
                item {
                    LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = g.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Analyzing your trading vault…", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                        }
                    }
                }
            }
        }

        // Attached image preview
        if (coachState.attachedImagePath != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AsyncImage(
                    model = File(coachState.attachedImagePath),
                    contentDescription = "Chart attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, g.accent, RoundedCornerShape(10.dp))
                )
                Text("Chart attached for vision review", style = MaterialTheme.typography.labelMedium, color = g.accent, modifier = Modifier.weight(1f))
                IconButton(onClick = onClearAttachment) {
                    Icon(Icons.Filled.Close, "Remove attachment", tint = g.textSecondary)
                }
            }
        }

        // Composer Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(g.glassSurface)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, "Attach chart screenshot", tint = g.textPrimary)
            }
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ask your AI coach…", color = g.textTertiary) },
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = g.accent,
                    unfocusedBorderColor = g.divider,
                    focusedContainerColor = g.glassSurface,
                    unfocusedContainerColor = g.glassSurface,
                    focusedTextColor = g.textPrimary,
                    unfocusedTextColor = g.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_prompt_input")
            )
            IconButton(
                onClick = {
                    if (prompt.isNotBlank()) {
                        onSendMessage(prompt)
                        prompt = ""
                    }
                },
                enabled = !coachState.isSending && prompt.isNotBlank(),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (prompt.isNotBlank() && !coachState.isSending) g.accent else g.divider)
                    .testTag("coach_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send prompt",
                    tint = Color.White
                )
            }
        }
    }

    // Model Browser Overlay
    if (showModelBrowser) {
        ModelBrowserOverlay(
            provider = aiSettings.activeProvider,
            selectedModelId = activeModelId,
            models = cachedModels,
            isFetching = coachState.isFetchingModels,
            statusMsg = coachState.statusMessage,
            onFetch = onFetchModels,
            onPick = { id ->
                onSelectModel(id)
                showModelBrowser = false
            },
            onDismiss = { showModelBrowser = false }
        )
    }

    // Saved Threads Overlay
    if (showThreads) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { showThreads = false }
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .clickable(enabled = false) {}
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Coach Threads", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                    IconButton(onClick = { showThreads = false }) {
                        Icon(Icons.Filled.Close, "Close threads", tint = g.textPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (threads.isEmpty()) {
                    Text("No saved conversations yet.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(threads, key = { it.id }) { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(g.glassSurfaceSubtle)
                                    .clickable {
                                        onSelectThread(t.id)
                                        showThreads = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = g.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${t.provider} · ${t.modelId}", style = MaterialTheme.typography.labelSmall, color = g.textSecondary, maxLines = 1)
                                }
                                IconButton(onClick = { onDeleteThread(t.id) }) {
                                    Icon(Icons.Filled.Delete, "Delete thread", tint = g.loss)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelBrowserOverlay(
    provider: AiProvider,
    selectedModelId: String,
    models: List<CachedModelEntity>,
    isFetching: Boolean,
    statusMsg: String?,
    onFetch: () -> Unit,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var search by remember { mutableStateOf("") }
    var freeOnly by remember { mutableStateOf(false) }
    var visionOnly by remember { mutableStateOf(false) }

    val filtered = remember(models, search, freeOnly, visionOnly) {
        models.filter { m ->
            val qOk = search.isBlank() ||
                m.modelId.contains(search, true) ||
                m.displayName.contains(search, true)
            val fOk = !freeOnly || m.isFree
            val vOk = !visionOnly || m.supportsVision
            qOk && fOk && vOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(560.dp)
                .clickable(enabled = false) {}
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("${provider.shortLabel} Models", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                    if (statusMsg != null) {
                        Text(statusMsg, style = MaterialTheme.typography.labelSmall, color = g.accent)
                    }
                }
                Row {
                    IconButton(onClick = onFetch, enabled = !isFetching) {
                        if (isFetching) {
                            CircularProgressIndicator(color = g.accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, "Fetch live models", tint = g.accent)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, "Close browser", tint = g.textPrimary)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GlassField("Search models…", search, { search = it })
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill("Free Only", freeOnly, { freeOnly = !freeOnly }, tintColor = g.profit)
                LiquidGlassPill("Vision", visionOnly, { visionOnly = !visionOnly }, tintColor = g.info)
            }
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("No cached models yet.", style = MaterialTheme.typography.bodyMedium, color = g.textSecondary)
                        LiquidGlassButton("Scan Live Models", leadingIcon = Icons.Filled.Refresh, onClick = onFetch)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { "${it.provider}_${it.modelId}" }) { m ->
                        val active = m.modelId == selectedModelId
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) g.accentContainer else g.glassSurfaceSubtle)
                                .border(1.dp, if (active) g.accent else g.divider, RoundedCornerShape(14.dp))
                                .clickable { onPick(m.modelId) }
                                .padding(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = m.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (m.isFree) SmallGlassChip("FREE", g.profit)
                                if (m.supportsVision) SmallGlassChip("VISION", g.info)
                            }
                            Text(m.modelId, style = MaterialTheme.typography.labelSmall, color = g.accent, maxLines = 1)
                            if (m.contextLength != null) {
                                Text("Context: ${m.contextLength / 1000}k tokens", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}
