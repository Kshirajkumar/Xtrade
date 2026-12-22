package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TradeWithImages
import com.example.ui.components.AppDestination
import com.example.ui.components.FloatingLiquidGlassBottomBar
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.LockGateScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TradeDetailScreen
import com.example.ui.screens.TradeEditorScreen
import com.example.ui.screens.TradeImportScreen
import com.example.ui.theme.GlassLedgerTheme
import com.example.ui.theme.GlassTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()

            // Dynamically apply FLAG_SECURE only when the user opts in via Vault Security settings
            LaunchedEffect(prefs.security.blockScreenshots) {
                if (prefs.security.blockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            GlassLedgerTheme(settings = prefs.glass) {
                val view = LocalView.current
                val isDark = GlassTheme.colors.isDark
                LaunchedEffect(isDark) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
                if (!prefsLoaded) {
                    LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {}
                } else {
                    GlassLedgerRootApp(viewModel)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }
}

private sealed interface ModalOverlay {
    data object None : ModalOverlay
    data class TradeEditor(val existing: TradeWithImages?) : ModalOverlay
    data class TradeDetail(val tradeId: Long) : ModalOverlay
    data object TradeImport : ModalOverlay
}

@Composable
private fun GlassLedgerRootApp(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val failedAttempts by viewModel.failedPinAttempts.collectAsStateWithLifecycle()
    val lockoutUntil by viewModel.lockoutUntilMillis.collectAsStateWithLifecycle()
    val trades by viewModel.allTradesWithImages.collectAsStateWithLifecycle()
    val playbooks by viewModel.playbooks.collectAsStateWithLifecycle()
    val mistakeTags by viewModel.mistakeTags.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val analyticsFilter by viewModel.analyticsFilter.collectAsStateWithLifecycle()
    val analyticsSnapshot by viewModel.analyticsSnapshot.collectAsStateWithLifecycle()
    val allTimeAnalytics by viewModel.allTimeAnalytics.collectAsStateWithLifecycle()
    val guardrails by viewModel.guardrailStatus.collectAsStateWithLifecycle()
    val coachState by viewModel.coachState.collectAsStateWithLifecycle()
    val coachMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val coachThreads by viewModel.coachThreads.collectAsStateWithLifecycle()
    val cachedModels by viewModel.cachedModels.collectAsStateWithLifecycle()
    val keyRevision by viewModel.keyRevision.collectAsStateWithLifecycle()
    val storageUsage by viewModel.storageUsage.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val selectedCalDate by viewModel.selectedCalendarDate.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppDestination.JOURNAL) }
    var activeModal by remember { mutableStateOf<ModalOverlay>(ModalOverlay.None) }

    // Auto-dismiss banner
    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2800L)
            viewModel.clearBanner()
        }
    }

    // Gate 1: Onboarding on very first launch
    if (!prefs.security.onboardingCompleted) {
        OnboardingScreen(
            biometricStatus = viewModel.biometricStatus,
            onSaveTradingDefaults = { td -> viewModel.updateTrading { td } },
            onSetupPin = { pin, bio -> viewModel.setupPin(pin, bio) },
            onFinish = { viewModel.completeOnboarding() }
        )
        return
    }

    // Gate 2: Strict App PIN + Biometric/Face Lock on every launch & background resume
    if (isLocked) {
        LockGateScreen(
            pinLength = prefs.security.pinLength,
            biometricEnabled = prefs.security.biometricEnabled,
            biometricStatus = viewModel.biometricStatus,
            failedAttempts = failedAttempts,
            lockoutUntilMillis = lockoutUntil,
            onVerifyPin = { viewModel.verifyPinAttempt(it) },
            onBiometricUnlocked = { viewModel.unlockWithBiometricSuccess() }
        )
        return
    }

    // Back button handling for overlays and secondary tabs
    BackHandler(enabled = activeModal != ModalOverlay.None || currentTab != AppDestination.JOURNAL) {
        if (activeModal != ModalOverlay.None) {
            activeModal = ModalOverlay.None
        } else {
            currentTab = AppDestination.JOURNAL
        }
    }

    val hasActiveKey = remember(keyRevision, prefs.ai.activeProvider, prefs.ai.localLanUrl) {
        viewModel.hasKeyFor(prefs.ai.activeProvider)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val modal = activeModal) {
            is ModalOverlay.TradeEditor -> {
                TradeEditorScreen(
                    existing = modal.existing,
                    playbooks = playbooks,
                    mistakeTags = mistakeTags,
                    currency = prefs.trading.baseCurrency,
                    onDismiss = { activeModal = ModalOverlay.None },
                    onSave = { entity, newImgs, keepImgs ->
                        viewModel.saveTrade(entity, newImgs, keepImgs) {
                            activeModal = ModalOverlay.None
                        }
                    }
                )
            }
            is ModalOverlay.TradeDetail -> {
                val twi = trades.firstOrNull { it.trade.id == modal.tradeId }
                if (twi != null) {
                    TradeDetailScreen(
                        twi = twi,
                        currency = prefs.trading.baseCurrency,
                        timezone = prefs.trading.displayTimezone,
                        onBack = { activeModal = ModalOverlay.None },
                        onEdit = { activeModal = ModalOverlay.TradeEditor(twi) },
                        onDelete = {
                            viewModel.deleteTrade(twi.trade.id)
                            activeModal = ModalOverlay.None
                        },
                        onAskAi = { prompt, imgPath ->
                            activeModal = ModalOverlay.None
                            currentTab = AppDestination.COACH
                            viewModel.sendCoachMessage(prompt, imgPath)
                        }
                    )
                } else {
                    activeModal = ModalOverlay.None
                }
            }
            is ModalOverlay.TradeImport -> {
                TradeImportScreen(
                    currency = prefs.trading.baseCurrency,
                    timezone = prefs.trading.displayTimezone,
                    onParseFile = { uri -> viewModel.parseImportFile(uri) },
                    onCommitImport = { list, done -> viewModel.commitImportedTrades(list, done) },
                    onDismiss = { activeModal = ModalOverlay.None }
                )
            }
            ModalOverlay.None -> {
                LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 720.dp
                        if (useRail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                LiquidGlassNavRail(current = currentTab, onSelect = { currentTab = it })
                                Box(modifier = Modifier.weight(1f)) {
                                    MainTabContent(
                                        currentTab = currentTab,
                                        prefs = prefs,
                                        trades = trades,
                                        allTimeAnalytics = allTimeAnalytics,
                                        analyticsSnapshot = analyticsSnapshot,
                                        analyticsFilter = analyticsFilter,
                                        guardrails = guardrails,
                                        reminders = reminders,
                                        playbooks = playbooks,
                                        mistakeTags = mistakeTags,
                                        coachState = coachState,
                                        coachMessages = coachMessages,
                                        coachThreads = coachThreads,
                                        cachedModels = cachedModels,
                                        hasActiveKey = hasActiveKey,
                                        keyRevision = keyRevision,
                                        storageUsage = storageUsage,
                                        selectedCalDate = selectedCalDate,
                                        viewModel = viewModel,
                                        onNavigateTab = { currentTab = it },
                                        onOpenModal = { activeModal = it }
                                    )
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MainTabContent(
                                    currentTab = currentTab,
                                    prefs = prefs,
                                    trades = trades,
                                    allTimeAnalytics = allTimeAnalytics,
                                    analyticsSnapshot = analyticsSnapshot,
                                    analyticsFilter = analyticsFilter,
                                    guardrails = guardrails,
                                    reminders = reminders,
                                    playbooks = playbooks,
                                    mistakeTags = mistakeTags,
                                    coachState = coachState,
                                    coachMessages = coachMessages,
                                    coachThreads = coachThreads,
                                    cachedModels = cachedModels,
                                    hasActiveKey = hasActiveKey,
                                    keyRevision = keyRevision,
                                    storageUsage = storageUsage,
                                    selectedCalDate = selectedCalDate,
                                    viewModel = viewModel,
                                    onNavigateTab = { currentTab = it },
                                    onOpenModal = { activeModal = it }
                                )
                                FloatingLiquidGlassBottomBar(
                                    current = currentTab,
                                    onSelect = { currentTab = it },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Status Toast Banner
        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val g = GlassTheme.colors
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(g.glassNavBar)
                    .border(1.dp, g.accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bannerMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = g.textPrimary
                )
            }
        }
    }
}

@Composable
private fun MainTabContent(
    currentTab: AppDestination,
    prefs: com.example.data.model.AppPreferences,
    trades: List<TradeWithImages>,
    allTimeAnalytics: com.example.domain.AnalyticsSnapshot,
    analyticsSnapshot: com.example.domain.AnalyticsSnapshot,
    analyticsFilter: com.example.viewmodel.AnalyticsFilterState,
    guardrails: com.example.domain.GuardrailStatus,
    reminders: List<com.example.data.local.ReminderEntity>,
    playbooks: List<com.example.data.local.PlaybookEntity>,
    mistakeTags: List<com.example.data.local.MistakeTagEntity>,
    coachState: com.example.viewmodel.CoachUiState,
    coachMessages: List<com.example.data.local.CoachMessageEntity>,
    coachThreads: List<com.example.data.local.CoachThreadEntity>,
    cachedModels: List<com.example.data.local.CachedModelEntity>,
    hasActiveKey: Boolean,
    keyRevision: Int,
    storageUsage: Pair<Long, Long>,
    selectedCalDate: java.time.LocalDate?,
    viewModel: MainViewModel,
    onNavigateTab: (AppDestination) -> Unit,
    onOpenModal: (ModalOverlay) -> Unit
) {
    AnimatedContent(
        targetState = currentTab,
        transitionSpec = {
            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 48 }) togetherWith
                fadeOut(tween(150, easing = FastOutSlowInEasing))
        },
        label = "main_tab"
    ) { dest ->
        when (dest) {
            AppDestination.JOURNAL -> JournalScreen(
                trades = trades,
                analytics = allTimeAnalytics,
                guardrails = guardrails,
                tradingDefaults = prefs.trading,
                pinEnabled = prefs.security.pinEnabled,
                selectedCalendarDate = selectedCalDate,
                onClearCalendarDate = { viewModel.selectCalendarDate(null) },
                onToggleTheme = {
                    val isDarkNow = prefs.glass.themeMode != com.example.data.model.ThemeMode.LIGHT
                    viewModel.updateGlass {
                        it.copy(
                            themeMode = if (isDarkNow) com.example.data.model.ThemeMode.LIGHT
                            else com.example.data.model.ThemeMode.DARK
                        )
                    }
                },
                onTogglePrivacy = {
                    viewModel.updateGlass { it.copy(privacyBlurBalances = !it.privacyBlurBalances) }
                },
                onLockNow = { viewModel.lockNow() },
                onOpenNewTrade = { onOpenModal(ModalOverlay.TradeEditor(null)) },
                onOpenImport = { onOpenModal(ModalOverlay.TradeImport) },
                onOpenTradeDetail = { id -> onOpenModal(ModalOverlay.TradeDetail(id)) }
            )
            AppDestination.ANALYTICS -> AnalyticsScreen(
                snapshot = analyticsSnapshot,
                trades = trades,
                filter = analyticsFilter,
                tradingDefaults = prefs.trading,
                onUpdateFilter = { viewModel.updateAnalyticsFilter(it) },
                onOpenTradeDetail = { id -> onOpenModal(ModalOverlay.TradeDetail(id)) },
                onDrillDownDate = { date ->
                    viewModel.selectCalendarDate(date)
                    onNavigateTab(AppDestination.JOURNAL)
                }
            )
            AppDestination.COACH -> CoachScreen(
                aiSettings = prefs.ai,
                coachState = coachState,
                messages = coachMessages,
                threads = coachThreads,
                cachedModels = cachedModels,
                hasActiveKey = hasActiveKey,
                onSelectProvider = { prov -> viewModel.updateAi { it.copy(activeProvider = prov) } },
                onSelectModel = { modelId ->
                    viewModel.updateAi { s ->
                        when (s.activeProvider) {
                            com.example.data.model.AiProvider.GEMINI_BYO -> s.copy(geminiModel = modelId)
                            com.example.data.model.AiProvider.OPENROUTER -> s.copy(openRouterModel = modelId)
                            com.example.data.model.AiProvider.LOCAL_LAN -> s.copy(localLanModel = modelId)
                        }
                    }
                },
                onToggleContext = { viewModel.updateAi(it) },
                onFetchModels = { viewModel.fetchAvailableModels() },
                onSendMessage = { prompt -> viewModel.sendCoachMessage(prompt) },
                onAttachUri = { uri -> viewModel.attachUriToCoach(uri) },
                onClearAttachment = { viewModel.attachImageToCoach(null) },
                onSelectThread = { id -> viewModel.selectThread(id) },
                onNewThread = { viewModel.startNewThread() },
                onDeleteThread = { id -> viewModel.deleteThread(id) },
                onOpenAiSettings = { onNavigateTab(AppDestination.SETTINGS) },
                onClearError = { viewModel.clearCoachError() }
            )
            AppDestination.SESSIONS -> com.example.ui.screens.SessionsScreen(
                reminders = reminders,
                guardrails = guardrails,
                tradingDefaults = prefs.trading,
                notifSettings = prefs.notifications,
                onToggleReminder = { rem, en -> viewModel.toggleReminder(rem, en) },
                onSaveReminder = { rem -> viewModel.saveReminder(rem) },
                onDeleteReminder = { rem -> viewModel.deleteReminder(rem) },
                onUpdateNotifSettings = { viewModel.updateNotifications(it) },
                onSendTestNotification = { viewModel.sendTestNotification() }
            )
            AppDestination.SETTINGS -> SettingsScreen(
                prefs = prefs,
                biometricStatus = viewModel.biometricStatus,
                storageUsage = storageUsage,
                keyRevision = keyRevision,
                playbooks = playbooks,
                mistakeTags = mistakeTags,
                getMaskedKey = { viewModel.getMaskedKey(it) },
                onSaveApiKey = { p, k -> viewModel.saveApiKey(p, k) },
                onFetchModels = { p -> viewModel.fetchAvailableModels(p) },
                onUpdateGlass = { viewModel.updateGlass(it) },
                onUpdateTrading = { viewModel.updateTrading(it) },
                onUpdateAi = { viewModel.updateAi(it) },
                onUpdateNotif = { viewModel.updateNotifications(it) },
                onUpdateSecurity = { viewModel.updateSecurity(it) },
                onSetupPin = { pin, bio -> viewModel.setupPin(pin, bio) },
                onDisablePin = { viewModel.disablePin() },
                onSavePlaybook = { viewModel.savePlaybook(it) },
                onDeletePlaybook = { viewModel.deletePlaybook(it) },
                onAddMistake = { l, c -> viewModel.addMistakeTag(l, c) },
                onDeleteMistake = { viewModel.deleteMistakeTag(it) },
                onExportEncrypted = { uri, pass -> viewModel.exportEncryptedBackup(uri, pass) },
                onRestoreEncrypted = { uri, pass, rep -> viewModel.restoreEncryptedBackup(uri, pass, rep) },
                onExportCsv = { uri -> viewModel.exportCsv(uri) },
                onSendTestNotif = { viewModel.sendTestNotification() },
                onWipeAllData = { viewModel.wipeAllData() }
            )
        }
    }
}
