package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.XtradeIconButton
import com.example.ui.components.XtradeTopBar
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.viewmodel.CoachUiState
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CoachScreen(
    aiSettings: AiSettings,
    coachState: CoachUiState,
    messages: List<CoachMessageEntity>,
    threads: List<CoachThreadEntity>,
    cachedModels: List<CachedModelEntity>,
    hasActiveKey: Boolean,
    pinEnabled: Boolean = false,
    onStartWalkthrough: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    onLockNow: () -> Unit = {},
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

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    // Track message IDs that should animate via typing reveal (only new assistant replies)
    val seededThreadId = remember { mutableStateOf<Long?>(coachState.activeThreadId) }
    val knownMessageIds = remember { mutableStateListOf<Long>() }
    val animatingIds = remember { mutableStateListOf<Long>() }

    LaunchedEffect(coachState.activeThreadId, messages.size) {
        if (seededThreadId.value != coachState.activeThreadId) {
            seededThreadId.value = coachState.activeThreadId
            knownMessageIds.clear()
            animatingIds.clear()
            knownMessageIds.addAll(messages.map { it.id })
        } else {
            val newAssistant = messages.filter { it.id !in knownMessageIds && it.role != "user" }
            if (knownMessageIds.isEmpty() && messages.size > 1) {
                // Initial load of an existing conversation — don't animate history
                knownMessageIds.addAll(messages.map { it.id })
            } else {
                messages.forEach { msg ->
                    if (msg.id !in knownMessageIds) {
                        knownMessageIds.add(msg.id)
                    }
                }
                if (newAssistant.isNotEmpty() && coachState.isSending.not()) {
                    newAssistant.forEach { m ->
                        if (m.id !in animatingIds) animatingIds.add(m.id)
                    }
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onAttachUri) }

    LaunchedEffect(messages.size, coachState.isSending) {
        if (messages.isNotEmpty()) {
            val target = messages.size + (if (coachState.isSending) 1 else 0) - 1
            if (target >= 0) listState.animateScrollToItem(target)
        }
    }

    val activeModelId = when (aiSettings.activeProvider) {
        AiProvider.GEMINI_BYO -> aiSettings.geminiModel
        AiProvider.OPENROUTER -> aiSettings.openRouterModel
        AiProvider.LOCAL_LAN -> aiSettings.localLanModel.ifBlank { "No model" }
    }

    val shortQuestions = remember {
        listOf(
            "Best pair?" to "Which pair has my highest net P&L and win rate right now? Be brief and exact.",
            "Biggest leak?" to "Identify my biggest dollar leak across mistakes, emotions, and sessions.",
            "Review today" to "Give me a quick, honest review of my most recent trades and execution.",
            "Risk check" to "Audit my rule adherence, loss streaks, and position sizing consistency.",
            "Session edge" to "Compare my Sydney, Tokyo, London, and NY session results concisely.",
            "Weekly plan" to "Give me 3 concrete rules to follow next week based on my data."
        )
    }

    val sendPrompt: (String) -> Unit = { raw ->
        val cleaned = raw.trim()
        if (cleaned.isNotEmpty() && !coachState.isSending) {
            onSendMessage(cleaned)
            prompt = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            // Clear the floating Liquid Glass bottom bar cleanly when keyboard is closed
            .padding(bottom = if (imeVisible) 8.dp else 108.dp)
    ) {
        // Unified Top Navigation Bar
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            XtradeTopBar(
                title = "AI Coach",
                subtitle = "${aiSettings.activeProvider.shortLabel} · $activeModelId",
                pinEnabled = pinEnabled,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow
            )
        }

        // Compact Provider Switcher & Thread Controls
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSegmentedControl(
                    options = AiProvider.entries,
                    selectedOption = aiSettings.activeProvider,
                    labelProvider = { it.shortLabel },
                    onSelect = onSelectProvider,
                    modifier = Modifier.weight(1f)
                )
                XtradeIconButton(
                    icon = Icons.Filled.History,
                    contentDescription = "Saved chats",
                    tint = g.textPrimary,
                    onClick = { showThreads = true }
                )
                XtradeIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "New chat",
                    tint = g.textPrimary,
                    onClick = onNewThread
                )
                XtradeIconButton(
                    icon = Icons.Filled.Key,
                    contentDescription = "Configure AI settings",
                    tint = if (hasActiveKey) g.accent else g.warning,
                    active = !hasActiveKey,
                    onClick = onOpenAiSettings,
                    modifier = Modifier.testTag("coach_keys_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    label = if (cachedModels.isEmpty()) "Models" else "Model (${cachedModels.size})",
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

        // Missing API Key Compact Banner
        if (!hasActiveKey) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                LiquidGlassCard(accentTint = g.warning, contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${aiSettings.activeProvider.shortLabel} key missing",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = g.warning
                            )
                            Text(
                                text = "Configure your provider & model in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        LiquidGlassButton(
                            text = "Open Settings",
                            onClick = onOpenAiSettings,
                            tintColor = g.warning
                        )
                    }
                }
            }
        }

        // Error Banner
        if (coachState.errorMessage != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                LiquidGlassCard(accentTint = g.loss, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = coachState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = g.loss,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Filled.Close, "Dismiss error", tint = g.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Switch cleanly between Centered Empty Workspace & Active Chat Feed
        val isEmpty = messages.isEmpty() && !coachState.isSending
        AnimatedContent(
            targetState = isEmpty,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            modifier = Modifier.weight(1f),
            label = "coach_workspace_state"
        ) { empty ->
            if (empty) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlassIconBadge(Icons.Filled.AutoAwesome, g.accent, size = 48)
                            Text(
                                text = "Xtrade AI Coach",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = g.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${aiSettings.activeProvider.shortLabel} · $activeModelId",
                                style = numericTextStyle(MaterialTheme.typography.labelMedium, g.tabularMono),
                                color = g.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Centered Attachment Preview
                        if (coachState.attachedImagePath != null) {
                            AttachmentPreviewRow(
                                path = coachState.attachedImagePath,
                                onClear = onClearAttachment
                            )
                        }

                        // Centered Composer Box
                        CoachComposerBar(
                            prompt = prompt,
                            onPromptChange = { prompt = it },
                            canSend = !coachState.isSending && prompt.isNotBlank(),
                            onAttach = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onSend = { sendPrompt(prompt) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Short-up Questions Grid
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            shortQuestions.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { (label, fullPrompt) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(g.surfaceSolid)
                                                .border(0.8.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                                                .clickable { sendPrompt(fullPrompt) }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                color = g.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val shouldAnimate = msg.role != "user" && msg.id in animatingIds
                            Box(modifier = Modifier.animateItem()) {
                                CoachMessageBubble(
                                    message = msg,
                                    animateTyping = shouldAnimate,
                                    onTypingDone = { animatingIds.remove(msg.id) }
                                )
                            }
                        }

                        if (coachState.isSending) {
                            item(key = "thinking_indicator") {
                                CoachThinkingBubble(
                                    providerLabel = aiSettings.activeProvider.shortLabel,
                                    modelLabel = activeModelId
                                )
                            }
                        }
                    }

                    // Short-up follow-up chips right above the composer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shortQuestions.forEach { (label, fullPrompt) ->
                            LiquidGlassPill(
                                label = label,
                                selected = false,
                                onClick = { sendPrompt(fullPrompt) }
                            )
                        }
                    }

                    if (coachState.attachedImagePath != null) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            AttachmentPreviewRow(
                                path = coachState.attachedImagePath,
                                onClear = onClearAttachment
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CoachComposerBar(
                            prompt = prompt,
                            onPromptChange = { prompt = it },
                            canSend = !coachState.isSending && prompt.isNotBlank(),
                            onAttach = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onSend = { sendPrompt(prompt) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        )
                    }
                }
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
                .background(g.scrim)
                .clickable { showThreads = false }
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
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
                    Text("Saved Chats", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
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
                                    .background(g.surfaceInset)
                                    .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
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
private fun CoachComposerBar(
    prompt: String,
    onPromptChange: (String) -> Unit,
    canSend: Boolean,
    onAttach: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(g.surfaceSolid)
            .border(0.9.dp, g.borderSubtle, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onAttach,
            modifier = Modifier
                .clip(CircleShape)
                .background(g.surfaceInset)
        ) {
            Icon(
                Icons.Filled.AddPhotoAlternate,
                contentDescription = "Attach chart screenshot",
                tint = g.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            placeholder = { Text("Ask about your trades…", color = g.textTertiary) },
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedTextColor = g.textPrimary,
                unfocusedTextColor = g.textPrimary
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("coach_prompt_input")
        )
        IconButton(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (canSend) g.accent else g.trackBg)
                .testTag("coach_send_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send prompt",
                tint = if (canSend) g.onAccent else g.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AttachmentPreviewRow(
    path: String,
    onClear: () -> Unit
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(g.surfaceSolid)
            .border(0.75.dp, g.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AsyncImage(
            model = File(path),
            contentDescription = "Chart attachment",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        Text("Chart attached", style = MaterialTheme.typography.labelMedium, color = g.accent, modifier = Modifier.weight(1f))
        IconButton(onClick = onClear) {
            Icon(Icons.Filled.Close, "Remove attachment", tint = g.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CoachMessageBubble(
    message: CoachMessageEntity,
    animateTyping: Boolean,
    onTypingDone: () -> Unit
) {
    val g = GlassTheme.colors
    val clipboard = LocalClipboardManager.current
    val isUser = message.role == "user"
    var copied by remember { mutableStateOf(false) }

    // Smooth typing reveal only for freshly arrived assistant messages
    var visibleChars by remember(message.id, animateTyping) {
        mutableIntStateOf(if (animateTyping) 0 else message.content.length)
    }

    LaunchedEffect(message.id, animateTyping) {
        if (animateTyping) {
            val total = message.content.length
            val step = (total / 90).coerceIn(2, 10)
            while (visibleChars < total) {
                delay(18L)
                visibleChars = (visibleChars + step).coerceAtMost(total)
            }
            onTypingDone()
        }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    val isTypingNow = animateTyping && visibleChars < message.content.length
    val displayedText = if (isTypingNow) {
        message.content.take(visibleChars) + " ▍"
    } else {
        message.content
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isUser) 300.dp else 340.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .background(if (isUser) g.accent.copy(alpha = if (g.isDark) 0.22f else 0.12f) else g.surfaceSolid)
                .border(
                    width = 0.85.dp,
                    color = if (isUser) g.accent.copy(alpha = 0.35f) else g.borderSubtle,
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .clickable(enabled = isTypingNow) {
                    visibleChars = message.content.length
                    onTypingDone()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (!message.imagePath.isNullOrBlank()) {
                AsyncImage(
                    model = File(message.imagePath),
                    contentDescription = "Attached chart",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.height(8.dp))
            }

            if (!isUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = g.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = message.modelUsed.ifBlank { "Xtrade Coach" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = g.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                    }
                    Icon(
                        imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = "Copy response",
                        tint = if (copied) g.profit else g.textTertiary,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable {
                                clipboard.setText(AnnotatedString(message.content))
                                copied = true
                            }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            Text(
                text = displayedText,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = g.textPrimary
            )

            Spacer(Modifier.height(6.dp))
            Text(
                text = buildString {
                    append(if (isUser) "You" else "Assistant")
                    if (message.contextSummary.isNotBlank()) append(" · ${message.contextSummary}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = g.textTertiary
            )
        }
    }
}

@Composable
private fun CoachThinkingBubble(
    providerLabel: String,
    modelLabel: String
) {
    val g = GlassTheme.colors
    val steps = remember {
        listOf(
            "Reading trade context…",
            "Analyzing win rate & risk…",
            "Checking session & leaks…",
            "Drafting response…"
        )
    }
    var stepIndex by remember { mutableIntStateOf(0) }
    var elapsedTenths by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(100L)
            elapsedTenths++
            if (elapsedTenths % 16L == 0L) {
                stepIndex = (stepIndex + 1) % steps.size
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "thinking_dots")
    val dotPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    Column(
        modifier = Modifier
            .widthIn(max = 310.dp)
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp))
            .background(g.surfaceSolid)
            .border(0.85.dp, g.accent.copy(alpha = 0.30f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("coach_thinking_indicator"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = g.accent, modifier = Modifier.size(14.dp))
                Text(
                    text = "Thinking",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = g.accent
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { idx ->
                        val dist = kotlin.math.abs(dotPhase - idx)
                        val lift = (1f - dist.coerceIn(0f, 1f))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .graphicsLayer {
                                    translationY = -lift * 5f
                                    alpha = 0.35f + lift * 0.65f
                                }
                                .clip(CircleShape)
                                .background(g.accent)
                        )
                    }
                }
            }
            Text(
                text = "${"%.1f".format(elapsedTenths / 10.0)}s",
                style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                color = g.textTertiary
            )
        }

        AnimatedContent(
            targetState = steps[stepIndex],
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "thinking_step"
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = g.textSecondary
            )
        }

        Text(
            text = "$providerLabel · $modelLabel",
            style = MaterialTheme.typography.labelSmall,
            color = g.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            .background(g.scrim)
            .clickable { onDismiss() }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(560.dp)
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
                                .background(if (active) g.accentContainer else g.surfaceInset)
                                .border(0.9.dp, if (active) g.accent else g.borderSubtle, RoundedCornerShape(14.dp))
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
