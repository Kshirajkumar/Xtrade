package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.MistakeTagEntity
import com.example.data.local.PlaybookEntity
import com.example.data.model.AccentPreset
import com.example.data.model.AiProvider
import com.example.data.model.AiSettings
import com.example.data.model.AppPreferences
import com.example.data.model.GlassUiSettings
import com.example.data.model.NotificationSettings
import com.example.data.model.SecuritySettings
import com.example.data.model.ThemeMode
import com.example.data.model.TradingDefaults
import com.example.security.BiometricStatus
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.XtradeTopBar
import com.example.ui.theme.AccentColors
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    accounts: List<AccountEntity>,
    biometricStatus: BiometricStatus,
    storageUsage: Pair<Long, Long>,
    keyRevision: Int,
    playbooks: List<PlaybookEntity>,
    mistakeTags: List<MistakeTagEntity>,
    pinEnabled: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onOpenAccounts: () -> Unit,
    onReplayWalkthrough: () -> Unit,
    getMaskedKey: (AiProvider) -> String,
    onSaveApiKey: (AiProvider, String) -> Unit,
    onFetchModels: (AiProvider) -> Unit,
    onUpdateGlass: ((GlassUiSettings) -> GlassUiSettings) -> Unit,
    onUpdateTrading: ((TradingDefaults) -> TradingDefaults) -> Unit,
    onUpdateAi: ((AiSettings) -> AiSettings) -> Unit,
    onUpdateNotif: ((NotificationSettings) -> NotificationSettings) -> Unit,
    onUpdateSecurity: ((SecuritySettings) -> SecuritySettings) -> Unit,
    onSetupPin: (String, Boolean) -> Unit,
    onDisablePin: () -> Unit,
    onSavePlaybook: (PlaybookEntity) -> Unit,
    onDeletePlaybook: (PlaybookEntity) -> Unit,
    onAddMistake: (String, String) -> Unit,
    onDeleteMistake: (MistakeTagEntity) -> Unit,
    onExportEncrypted: (Uri, String) -> Unit,
    onRestoreEncrypted: (Uri, String, Boolean) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onSendTestNotif: () -> Unit,
    onWipeAllData: () -> Unit
) {
    val g = GlassTheme.colors

    var showPinDialog by remember { mutableStateOf(false) }
    var showPlaybookDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportVaultLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) pendingExportUri = uri }

    val restoreVaultLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingRestoreUri = uri }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsv(uri) }

    // Local draft inputs for BYO Keys & Trading Defaults
    var geminiKeyDraft by remember { mutableStateOf("") }
    var openRouterKeyDraft by remember { mutableStateOf("") }
    var geminiModelDraft by remember(prefs.ai.geminiModel) { mutableStateOf(prefs.ai.geminiModel) }
    var openRouterModelDraft by remember(prefs.ai.openRouterModel) { mutableStateOf(prefs.ai.openRouterModel) }
    var lanModelDraft by remember(prefs.ai.localLanModel) { mutableStateOf(prefs.ai.localLanModel) }
    var lanUrlDraft by remember(prefs.ai.localLanUrl) { mutableStateOf(prefs.ai.localLanUrl) }
    var lanTokenDraft by remember { mutableStateOf("") }

    var startBalDraft by remember(prefs.trading.startingBalance) { mutableStateOf(prefs.trading.startingBalance.toString()) }
    var maxLossDraft by remember(prefs.trading.maxDailyLossAmount) { mutableStateOf(prefs.trading.maxDailyLossAmount.toString()) }
    var maxTradesDraft by remember(prefs.trading.maxTradesPerDay) { mutableStateOf(prefs.trading.maxTradesPerDay.toString()) }

    val maskedGemini = remember(keyRevision) { getMaskedKey(AiProvider.GEMINI_BYO) }
    val maskedOr = remember(keyRevision) { getMaskedKey(AiProvider.OPENROUTER) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            XtradeTopBar(
                title = "Settings",
                subtitle = "Accounts, Appearance, BYO AI & Vault",
                pinEnabled = pinEnabled,
                onStartWalkthrough = onReplayWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow
            )
        }

        // 0. TRADING ACCOUNTS & GUIDED APP TOUR
        item {
            LiquidGlassCard(elevated = true, accentTint = g.accent) {
                SectionTitle(Icons.Filled.AccountBalanceWallet, "Accounts & Guide", g.accent)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (accounts.isEmpty()) "No accounts yet."
                    else "${accounts.size} account${if (accounts.size == 1) "" else "s"} configured.",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = if (accounts.isEmpty()) "Create Account" else "Manage (${accounts.size})",
                        leadingIcon = Icons.Filled.AccountBalanceWallet,
                        onClick = onOpenAccounts,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_manage_accounts_button")
                    )
                    LiquidGlassButton(
                        text = "App Tour",
                        leadingIcon = Icons.Filled.Explore,
                        primary = false,
                        onClick = onReplayWalkthrough,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_replay_tour_button")
                    )
                }
            }
        }

        // 1. APPEARANCE & LIQUID GLASS STUDIO
        item {
            LiquidGlassCard(elevated = true) {
                SectionTitle(Icons.Filled.Palette, "Liquid Glass Appearance", g.accent)
                Spacer(Modifier.height(12.dp))
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                Spacer(Modifier.height(6.dp))
                LiquidGlassSegmentedControl(
                    options = ThemeMode.entries,
                    selectedOption = prefs.glass.themeMode,
                    labelProvider = { it.label },
                    onSelect = { mode -> onUpdateGlass { it.copy(themeMode = mode) } },
                    modifier = Modifier.testTag("theme_mode_selector")
                )

                Spacer(Modifier.height(14.dp))
                Text("Accent Palette", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val ac = AccentColors.valueOf(preset.name)
                        val swatch = if (g.isDark) ac.darkPrimary else ac.lightPrimary
                        val selected = prefs.glass.accentPreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                onUpdateGlass { it.copy(accentPreset = preset) }
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) g.textPrimary else g.divider,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                preset.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) g.textPrimary else g.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                GlassSliderRow(
                    label = "Glass Blur Intensity",
                    value = prefs.glass.blurIntensity,
                    valueLabel = "${(prefs.glass.blurIntensity * 100).toInt()}%",
                    onValueChange = { v -> onUpdateGlass { it.copy(blurIntensity = v) } }
                )
                GlassSliderRow(
                    label = "Card Frost Opacity",
                    value = prefs.glass.cardOpacity,
                    valueRange = 0.25f..1.0f,
                    valueLabel = "${(prefs.glass.cardOpacity * 100).toInt()}%",
                    onValueChange = { v -> onUpdateGlass { it.copy(cardOpacity = v) } }
                )
                GlassSliderRow(
                    label = "Corner Curvature",
                    value = prefs.glass.cornerScale,
                    valueRange = 0.55f..1.25f,
                    valueLabel = "${(prefs.glass.cornerScale * 100).toInt()}%",
                    onValueChange = { v -> onUpdateGlass { it.copy(cornerScale = v) } }
                )

                Spacer(Modifier.height(8.dp))
                SwitchRow("Specular Glass Rim Highlights", "Bright iOS-style top-left edge sheen", prefs.glass.specularRims) { v ->
                    onUpdateGlass { it.copy(specularRims = v) }
                }
                SwitchRow("Ambient Aurora Mesh", "Drifting soft light orbs behind glass", prefs.glass.ambientAurora) { v ->
                    onUpdateGlass { it.copy(ambientAurora = v) }
                }
                SwitchRow("Crystal Artwork Backdrop", "Subtle flowing liquid glass wallpaper", prefs.glass.heroArtworkBackdrop) { v ->
                    onUpdateGlass { it.copy(heroArtworkBackdrop = v) }
                }
                SwitchRow("Compact Layout Density", "Tighter card padding for more stats", prefs.glass.compactDensity) { v ->
                    onUpdateGlass { it.copy(compactDensity = v) }
                }
                SwitchRow("Tabular Monospace Numerals", "JetBrains Mono aligned prices & P&L", prefs.glass.tabularMono) { v ->
                    onUpdateGlass { it.copy(tabularMono = v) }
                }
                SwitchRow("Hide P&L Balances (Privacy Mask)", "Obscure dollar figures on public screens", prefs.glass.privacyBlurBalances) { v ->
                    onUpdateGlass { it.copy(privacyBlurBalances = v) }
                }
                SwitchRow("Haptic Tactile Feedback", "Subtle clicks on switches, tabs & PIN pad", prefs.glass.hapticFeedback) { v ->
                    onUpdateGlass { it.copy(hapticFeedback = v) }
                }
            }
        }

        // 2. AI ENGINE, MODELS & ENCRYPTED API KEYS
        item {
            val activeModelNow = when (prefs.ai.activeProvider) {
                AiProvider.GEMINI_BYO -> prefs.ai.geminiModel
                AiProvider.OPENROUTER -> prefs.ai.openRouterModel
                AiProvider.LOCAL_LAN -> prefs.ai.localLanModel.ifBlank { "Unset" }
            }
            LiquidGlassCard(elevated = true) {
                SectionTitle(Icons.Filled.Key, "AI Engine & Models", g.accent)
                Spacer(Modifier.height(8.dp))

                // Active Summary Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(g.surfaceInset)
                        .border(0.75.dp, g.accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE ENGINE", style = MaterialTheme.typography.labelSmall, color = g.textTertiary)
                        Text(
                            text = "${prefs.ai.activeProvider.shortLabel} · $activeModelNow",
                            style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), g.tabularMono),
                            color = g.accent,
                            maxLines = 1
                        )
                    }
                    Text("Encrypted", style = MaterialTheme.typography.labelSmall, color = g.profit)
                }

                Spacer(Modifier.height(12.dp))
                Text("Default Provider", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                Spacer(Modifier.height(6.dp))
                LiquidGlassSegmentedControl(
                    options = AiProvider.entries,
                    selectedOption = prefs.ai.activeProvider,
                    labelProvider = { it.shortLabel },
                    onSelect = { prov -> onUpdateAi { it.copy(activeProvider = prov) } }
                )

                Spacer(Modifier.height(16.dp))
                // Gemini BYO Block
                Text("Google Gemini", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
                Text("Key: $maskedGemini", style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono), color = g.textSecondary)
                Spacer(Modifier.height(6.dp))
                GlassField("Gemini API key (AIza…)", geminiKeyDraft, { geminiKeyDraft = it }, isPassword = true)
                Spacer(Modifier.height(6.dp))
                GlassField("Gemini Model ID", geminiModelDraft, { geminiModelDraft = it }, placeholder = "gemini-2.5-flash")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash").forEach { m ->
                        LiquidGlassPill(m, prefs.ai.geminiModel == m, {
                            geminiModelDraft = m
                            onUpdateAi { it.copy(geminiModel = m, activeProvider = AiProvider.GEMINI_BYO) }
                        })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Save Gemini",
                        onClick = {
                            if (geminiKeyDraft.isNotBlank()) {
                                onSaveApiKey(AiProvider.GEMINI_BYO, geminiKeyDraft)
                                geminiKeyDraft = ""
                            }
                            onUpdateAi { it.copy(geminiModel = geminiModelDraft.trim().ifBlank { "gemini-2.5-flash" }) }
                        },
                        modifier = Modifier.weight(1f).testTag("save_gemini_key_button")
                    )
                    LiquidGlassButton(
                        text = "Scan Models",
                        primary = false,
                        leadingIcon = Icons.Filled.Refresh,
                        onClick = {
                            onUpdateAi { it.copy(activeProvider = AiProvider.GEMINI_BYO) }
                            onFetchModels(AiProvider.GEMINI_BYO)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))
                // OpenRouter BYO Block
                Text("OpenRouter", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
                Text("Key: $maskedOr", style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono), color = g.textSecondary)
                Spacer(Modifier.height(6.dp))
                GlassField("OpenRouter key (sk-or-…)", openRouterKeyDraft, { openRouterKeyDraft = it }, isPassword = true)
                Spacer(Modifier.height(6.dp))
                GlassField("OpenRouter Model ID", openRouterModelDraft, { openRouterModelDraft = it }, placeholder = "openrouter/auto")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("openrouter/auto", "google/gemini-2.5-flash", "anthropic/claude-3.5-sonnet", "openai/gpt-4o-mini").forEach { m ->
                        LiquidGlassPill(m.substringAfter('/'), prefs.ai.openRouterModel == m, {
                            openRouterModelDraft = m
                            onUpdateAi { it.copy(openRouterModel = m, activeProvider = AiProvider.OPENROUTER) }
                        })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Save OpenRouter",
                        onClick = {
                            if (openRouterKeyDraft.isNotBlank()) {
                                onSaveApiKey(AiProvider.OPENROUTER, openRouterKeyDraft)
                                openRouterKeyDraft = ""
                            }
                            onUpdateAi { it.copy(openRouterModel = openRouterModelDraft.trim().ifBlank { "openrouter/auto" }) }
                        },
                        modifier = Modifier.weight(1f).testTag("save_openrouter_key_button")
                    )
                    LiquidGlassButton(
                        text = "Fetch Catalog",
                        primary = false,
                        leadingIcon = Icons.Filled.Refresh,
                        onClick = {
                            onUpdateAi { it.copy(activeProvider = AiProvider.OPENROUTER) }
                            onFetchModels(AiProvider.OPENROUTER)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))
                // Local LAN Endpoint (Ollama / LM Studio)
                Text("Local Server (Ollama / LM Studio)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
                Spacer(Modifier.height(6.dp))
                GlassField("Server URL", lanUrlDraft, { lanUrlDraft = it }, placeholder = "http://192.168.1.100:11434")
                Spacer(Modifier.height(6.dp))
                GlassField("Local Model ID", lanModelDraft, { lanModelDraft = it }, placeholder = "llama3.2")
                Spacer(Modifier.height(6.dp))
                GlassField("Bearer Token (optional)", lanTokenDraft, { lanTokenDraft = it }, isPassword = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Save Local",
                        primary = false,
                        onClick = {
                            onUpdateAi { it.copy(localLanUrl = lanUrlDraft.trim(), localLanModel = lanModelDraft.trim()) }
                            if (lanTokenDraft.isNotBlank()) {
                                onSaveApiKey(AiProvider.LOCAL_LAN, lanTokenDraft)
                                lanTokenDraft = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassButton(
                        text = "Scan LAN",
                        leadingIcon = Icons.Filled.AutoAwesome,
                        onClick = {
                            onUpdateAi { it.copy(activeProvider = AiProvider.LOCAL_LAN, localLanUrl = lanUrlDraft.trim(), localLanModel = lanModelDraft.trim()) }
                            onFetchModels(AiProvider.LOCAL_LAN)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Shared Context", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                Spacer(Modifier.height(4.dp))
                SwitchRow("KPI Summary", "Win rate, PF, expectancy & drawdown", prefs.ai.includeKpiSummary) { v ->
                    onUpdateAi { it.copy(includeKpiSummary = v) }
                }
                SwitchRow("Recent Trades", "Latest logged entries & P&L", prefs.ai.includeRecentTrades) { v ->
                    onUpdateAi { it.copy(includeRecentTrades = v) }
                }
                SwitchRow("Mistake Tags", "Frequency & dollar cost of mistakes", prefs.ai.includeMistakes) { v ->
                    onUpdateAi { it.copy(includeMistakes = v) }
                }
                SwitchRow("Session Breakdown", "Sydney, Tokyo, London & NY stats", prefs.ai.includeSessionStats) { v ->
                    onUpdateAi { it.copy(includeSessionStats = v) }
                }
                SwitchRow("Chart Screenshots", "Send attached images for vision review", prefs.ai.includeImages) { v ->
                    onUpdateAi { it.copy(includeImages = v) }
                }
                SwitchRow("Journal Notes", "Include written trade notes", prefs.ai.includeNotes) { v ->
                    onUpdateAi { it.copy(includeNotes = v) }
                }
            }
        }

        // 3. SECURITY & APP LOCK
        item {
            LiquidGlassCard {
                SectionTitle(Icons.Filled.Security, "Vault Security & App Lock", g.profit)
                Spacer(Modifier.height(10.dp))
                SwitchRow(
                    "App PIN Lock on Launch",
                    if (prefs.security.pinEnabled) "${prefs.security.pinLength}-digit PIN armed" else "Disabled",
                    prefs.security.pinEnabled
                ) { enabled ->
                    if (enabled) showPinDialog = true else onDisablePin()
                }
                if (prefs.security.pinEnabled) {
                    Spacer(Modifier.height(6.dp))
                    LiquidGlassButton(
                        text = "Change App PIN",
                        leadingIcon = Icons.Filled.Lock,
                        primary = false,
                        onClick = { showPinDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    SwitchRow(
                        "Fingerprint / Face Unlock",
                        when (biometricStatus) {
                            BiometricStatus.AVAILABLE -> "Use phone biometric prompt on unlock"
                            BiometricStatus.NOT_ENROLLED -> "Enroll fingerprint/face in Android Settings"
                            BiometricStatus.UNAVAILABLE -> "Biometrics unavailable on device"
                        },
                        prefs.security.biometricEnabled,
                        enabled = biometricStatus == BiometricStatus.AVAILABLE
                    ) { v -> onUpdateSecurity { it.copy(biometricEnabled = v) } }
                    SwitchRow("Re-lock Immediately on Background", "Requires unlock every time you return", prefs.security.lockOnBackground) { v ->
                        onUpdateSecurity { it.copy(lockOnBackground = v) }
                    }
                }
                SwitchRow(
                    "Block Screenshots & Recents Preview",
                    "Enables FLAG_SECURE (blocks screenshots & remote preview)",
                    prefs.security.blockScreenshots
                ) { v ->
                    onUpdateSecurity { it.copy(blockScreenshots = v) }
                }
            }
        }

        // 4. TRADING & RISK GUARDRAILS
        item {
            LiquidGlassCard {
                SectionTitle(Icons.Filled.Tune, "Trading & Risk Defaults", g.warning)
                Spacer(Modifier.height(10.dp))
                Text("Base Currency", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("USD", "EUR", "GBP", "INR", "AUD", "JPY").forEach { c ->
                        LiquidGlassPill(c, prefs.trading.baseCurrency == c, {
                            onUpdateTrading { it.copy(baseCurrency = c) }
                        })
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassField("Starting Account Balance", startBalDraft, { startBalDraft = it }, KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField("Max Daily Loss", maxLossDraft, { maxLossDraft = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    GlassField("Max Trades/Day", maxTradesDraft, { maxTradesDraft = it }, KeyboardType.Number, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Save Defaults",
                        onClick = {
                            onUpdateTrading {
                                it.copy(
                                    startingBalance = startBalDraft.toDoubleOrNull()?.coerceAtLeast(100.0) ?: it.startingBalance,
                                    maxDailyLossAmount = maxLossDraft.toDoubleOrNull()?.coerceAtLeast(0.0) ?: it.maxDailyLossAmount,
                                    maxTradesPerDay = maxTradesDraft.toIntOrNull()?.coerceIn(1, 100) ?: it.maxTradesPerDay
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassButton(
                        text = "Playbooks & Tags",
                        primary = false,
                        onClick = { showPlaybookDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. NOTIFICATIONS
        item {
            LiquidGlassCard {
                SectionTitle(Icons.Filled.Notifications, "Notifications & Pop-Ups", g.info)
                Spacer(Modifier.height(8.dp))
                SwitchRow("Master Notifications", "Allow all Xtrade alerts", prefs.notifications.masterEnabled) { v ->
                    onUpdateNotif { it.copy(masterEnabled = v) }
                }
                SwitchRow("Forex Session Alerts", "London, NY, Tokyo & Sydney opens", prefs.notifications.sessionAlertsEnabled) { v ->
                    onUpdateNotif { it.copy(sessionAlertsEnabled = v) }
                }
                SwitchRow("Custom Alarms & Price Check-Ins", "Scheduled trading checklist nudges", prefs.notifications.customAlarmsEnabled) { v ->
                    onUpdateNotif { it.copy(customAlarmsEnabled = v) }
                }
                SwitchRow("Risk Guardrail Warnings", "Daily loss & overtrading alerts", prefs.notifications.riskGuardrailsEnabled) { v ->
                    onUpdateNotif { it.copy(riskGuardrailsEnabled = v) }
                }
                SwitchRow("Weekly AI Digest Reminder", "Prompt to run your weekend review", prefs.notifications.weeklyDigestEnabled) { v ->
                    onUpdateNotif { it.copy(weeklyDigestEnabled = v) }
                }
                Spacer(Modifier.height(8.dp))
                LiquidGlassButton("Send Test Notification", primary = false, onClick = onSendTestNotif, modifier = Modifier.fillMaxWidth())
            }
        }

        // 6. DATA VAULT & ENCRYPTED BACKUPS
        item {
            LiquidGlassCard {
                SectionTitle(Icons.Filled.Backup, "Local Data Vault & Backup", g.accentSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Database: ${Formatters.bytesReadable(storageUsage.first)} · Screenshots: ${Formatters.bytesReadable(storageUsage.second)}",
                    style = numericTextStyle(MaterialTheme.typography.bodySmall, g.tabularMono),
                    color = g.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Export .tgvault",
                        leadingIcon = Icons.Filled.Backup,
                        onClick = { exportVaultLauncher.launch("glassledger_backup.tgvault") },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassButton(
                        text = "Restore Vault",
                        leadingIcon = Icons.Filled.Restore,
                        primary = false,
                        onClick = { restoreVaultLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = "Export CSV",
                        leadingIcon = Icons.Filled.TableChart,
                        primary = false,
                        onClick = { exportCsvLauncher.launch("glassledger_trades.csv") },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassButton(
                        text = "Wipe Local Data",
                        leadingIcon = Icons.Filled.DeleteForever,
                        primary = false,
                        tintColor = g.loss,
                        onClick = { showWipeDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        SetupPinDialog(
            biometricAvailable = biometricStatus == BiometricStatus.AVAILABLE,
            onSave = { pin, bio ->
                onSetupPin(pin, bio)
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showPlaybookDialog) {
        PlaybooksAndMistakesDialog(
            playbooks = playbooks,
            mistakes = mistakeTags,
            onSavePlaybook = onSavePlaybook,
            onDeletePlaybook = onDeletePlaybook,
            onAddMistake = onAddMistake,
            onDeleteMistake = onDeleteMistake,
            onDismiss = { showPlaybookDialog = false }
        )
    }

    pendingExportUri?.let { uri ->
        PassphraseVaultDialog(
            isRestore = false,
            onConfirm = { pass, _ ->
                onExportEncrypted(uri, pass)
                pendingExportUri = null
            },
            onDismiss = { pendingExportUri = null }
        )
    }

    pendingRestoreUri?.let { uri ->
        PassphraseVaultDialog(
            isRestore = true,
            onConfirm = { pass, replace ->
                onRestoreEncrypted(uri, pass, replace)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Wipe All Local Vault Data?") },
            text = { Text("This deletes all trades, chart screenshots, playbooks, alarms, and AI chat threads from this device. Export a .tgvault backup first if needed.") },
            confirmButton = {
                TextButton(onClick = { showWipeDialog = false; onWipeAllData() }) {
                    Text("Wipe Everything", color = g.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color
) {
    val g = GlassTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassIconBadge(icon, tint, size = 34)
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = if (enabled) g.textPrimary else g.textTertiary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
        }
        LiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
    HorizontalDivider(color = g.divider.copy(alpha = 0.5f), thickness = 0.5.dp)
}

@Composable
private fun GlassSliderRow(
    label: String,
    value: Float,
    valueLabel: String,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    val g = GlassTheme.colors
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
            Text(valueLabel, style = numericTextStyle(MaterialTheme.typography.labelMedium, g.tabularMono), color = g.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = g.accent,
                activeTrackColor = g.accent,
                inactiveTrackColor = g.divider
            )
        )
    }
}
