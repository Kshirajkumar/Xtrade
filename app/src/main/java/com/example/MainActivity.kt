package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TradeWithImages
import com.example.data.model.AiProvider
import com.example.data.model.ThemeMode
import com.example.ui.components.AppDestination
import com.example.ui.components.AppWalkthroughOverlay
import com.example.ui.components.FloatingLiquidGlassBottomBar
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.MoreNavMiniCard
import com.example.ui.components.MorePageDestination
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BacktestingScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.LockGateScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TradeDetailScreen
import com.example.ui.screens.TradeEditorScreen
import com.example.ui.screens.TradeImportScreen
import com.example.ui.screens.accountColorForIndex
import com.example.ui.theme.GlassLedgerTheme
import com.example.ui.theme.GlassTheme
import com.example.viewmodel.AppBanner
import com.example.viewmodel.BannerKind
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()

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
                    XtradeRootApp(viewModel)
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
    data object AccountsManager : ModalOverlay
    data object Sessions : ModalOverlay
    data object Tools : ModalOverlay
    data object Backtesting : ModalOverlay
}

@Composable
private fun XtradeRootApp(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val failedAttempts by viewModel.failedPinAttempts.collectAsStateWithLifecycle()
    val lockoutUntil by viewModel.lockoutUntilMillis.collectAsStateWithLifecycle()
    val trades by viewModel.allTradesWithImages.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val selectedJournalAccountId by viewModel.selectedJournalAccountId.collectAsStateWithLifecycle()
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
    val appBanner by viewModel.appBanner.collectAsStateWithLifecycle()
    val selectedCalDate by viewModel.selectedCalendarDate.collectAsStateWithLifecycle()

    val pagerDestinations = AppDestination.pagerDestinations
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pagerDestinations.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val currentTab = pagerDestinations[pagerState.settledPage.coerceIn(0, pagerDestinations.lastIndex)]
    var activeModal by remember { mutableStateOf<ModalOverlay>(ModalOverlay.None) }
    var showWalkthrough by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val toggleTheme: () -> Unit = {
        val isDarkNow = prefs.glass.themeMode != ThemeMode.LIGHT
        viewModel.updateGlass {
            it.copy(themeMode = if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }
    val togglePrivacy: () -> Unit = {
        viewModel.updateGlass { it.copy(privacyBlurBalances = !it.privacyBlurBalances) }
    }
    val lockNow: () -> Unit = { viewModel.lockNow() }

    val navigateToTab: (AppDestination) -> Unit = { dest ->
        if (dest == AppDestination.MORE) {
            showMoreMenu = !showMoreMenu
        } else {
            showMoreMenu = false
            val target = dest.pagerIndex ?: 0
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = target,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val openMorePage: (MorePageDestination) -> Unit = { page ->
        showMoreMenu = false
        activeModal = when (page) {
            MorePageDestination.SESSIONS -> ModalOverlay.Sessions
            MorePageDestination.TOOLS -> ModalOverlay.Tools
            MorePageDestination.BACKTESTING -> ModalOverlay.Backtesting
        }
    }

    // Auto-show interactive walkthrough once right after onboarding finishes
    LaunchedEffect(prefs.security.onboardingCompleted, prefs.security.walkthroughCompleted, isLocked) {
        if (prefs.security.onboardingCompleted && !prefs.security.walkthroughCompleted && !isLocked) {
            showWalkthrough = true
        }
    }

    // Auto-dismiss feedback banner with longer duration for warnings/errors
    LaunchedEffect(appBanner) {
        val current = appBanner ?: return@LaunchedEffect
        val timeout = if (current.kind == BannerKind.ERROR || current.kind == BannerKind.WARNING) {
            4200L
        } else {
            2800L
        }
        delay(timeout)
        viewModel.clearBanner()
    }

    // Gate 1: Onboarding on very first launch
    if (!prefs.security.onboardingCompleted) {
        OnboardingScreen(
            biometricStatus = viewModel.biometricStatus,
            onSetupPin = { pin, bio -> viewModel.setupPin(pin, bio) },
            onFinish = {
                viewModel.completeOnboarding()
                showWalkthrough = true
            }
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

    // Back button handling for walkthrough, more mini-card, overlays, and secondary tabs
    BackHandler(enabled = showWalkthrough || showMoreMenu || activeModal != ModalOverlay.None || currentTab != AppDestination.JOURNAL) {
        when {
            showWalkthrough -> {
                showWalkthrough = false
                viewModel.completeWalkthrough()
            }
            showMoreMenu -> showMoreMenu = false
            activeModal != ModalOverlay.None -> activeModal = ModalOverlay.None
            else -> navigateToTab(AppDestination.JOURNAL)
        }
    }

    val hasActiveKey = remember(keyRevision, prefs.ai.activeProvider, prefs.ai.localLanUrl) {
        viewModel.hasKeyFor(prefs.ai.activeProvider)
    }

    val pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, pagerDestinations.lastIndex.toFloat())

    Box(modifier = Modifier.fillMaxSize()) {
        when (val modal = activeModal) {
            is ModalOverlay.TradeEditor -> {
                TradeEditorScreen(
                    existing = modal.existing,
                    accounts = accounts,
                    recentTrades = trades,
                    defaultAccountId = selectedJournalAccountId,
                    playbooks = playbooks,
                    mistakeTags = mistakeTags,
                    currency = accounts.firstOrNull {
                        it.id == (modal.existing?.trade?.accountId ?: selectedJournalAccountId)
                    }?.currency
                        ?: accounts.firstOrNull { it.isDefault }?.currency
                        ?: prefs.trading.baseCurrency,
                    onCreateAccount = { acc, onCreated -> viewModel.saveAccount(acc, onCreated) },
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
                    val accMatch = accounts.firstOrNull { it.id == twi.trade.accountId }
                    TradeDetailScreen(
                        twi = twi,
                        accountColor = accMatch?.let { accountColorForIndex(it.colorIndex) },
                        currency = accMatch?.currency ?: prefs.trading.baseCurrency,
                        timezone = prefs.trading.displayTimezone,
                        onBack = { activeModal = ModalOverlay.None },
                        onEdit = { activeModal = ModalOverlay.TradeEditor(twi) },
                        onSaveWorkspace = { updatedTrade, newImgs, keepImgs ->
                            viewModel.saveTrade(updatedTrade, newImgs, keepImgs)
                        },
                        onOpenAnalytics = {
                            activeModal = ModalOverlay.None
                            navigateToTab(AppDestination.ANALYTICS)
                        },
                        onDelete = {
                            viewModel.deleteTrade(twi.trade.id)
                            activeModal = ModalOverlay.None
                        },
                        onAskAi = { prompt, imgPath ->
                            activeModal = ModalOverlay.None
                            navigateToTab(AppDestination.COACH)
                            viewModel.sendCoachMessage(prompt, imgPath)
                        }
                    )
                } else {
                    activeModal = ModalOverlay.None
                }
            }
            is ModalOverlay.TradeImport -> {
                TradeImportScreen(
                    accounts = accounts,
                    currency = accounts.firstOrNull { it.isDefault }?.currency ?: prefs.trading.baseCurrency,
                    timezone = prefs.trading.displayTimezone,
                    onParseFile = { uri -> viewModel.parseImportFile(uri) },
                    onCommitImport = { list, done -> viewModel.commitImportedTrades(list, done) },
                    onDismiss = { activeModal = ModalOverlay.None }
                )
            }
            is ModalOverlay.AccountsManager -> {
                AccountsScreen(
                    accounts = accounts,
                    trades = trades,
                    fallbackCurrency = prefs.trading.baseCurrency,
                    onBack = { activeModal = ModalOverlay.None },
                    onSaveAccount = { viewModel.saveAccount(it) },
                    onSetDefaultAccount = { viewModel.setDefaultAccount(it) },
                    onDeleteAccount = { viewModel.deleteAccount(it) }
                )
            }
            is ModalOverlay.Sessions -> {
                LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {
                    SessionsScreen(
                        reminders = reminders,
                        guardrails = guardrails,
                        tradingDefaults = prefs.trading,
                        notifSettings = prefs.notifications,
                        pinEnabled = prefs.security.pinEnabled,
                        onBack = { activeModal = ModalOverlay.None },
                        onStartWalkthrough = { showWalkthrough = true },
                        onToggleTheme = toggleTheme,
                        onTogglePrivacy = togglePrivacy,
                        onLockNow = lockNow,
                        onToggleReminder = { rem, en -> viewModel.toggleReminder(rem, en) },
                        onSaveReminder = { rem -> viewModel.saveReminder(rem) },
                        onDeleteReminder = { rem -> viewModel.deleteReminder(rem) },
                        onUpdateNotifSettings = { viewModel.updateNotifications(it) },
                        onSendTestNotification = { viewModel.sendTestNotification() }
                    )
                }
            }
            is ModalOverlay.Tools -> {
                LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {
                    ToolsScreen(
                        snapshot = allTimeAnalytics,
                        tradingDefaults = prefs.trading,
                        pinEnabled = prefs.security.pinEnabled,
                        onBack = { activeModal = ModalOverlay.None },
                        onStartWalkthrough = { showWalkthrough = true },
                        onToggleTheme = toggleTheme,
                        onTogglePrivacy = togglePrivacy,
                        onLockNow = lockNow
                    )
                }
            }
            is ModalOverlay.Backtesting -> {
                LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {
                    BacktestingScreen(
                        pinEnabled = prefs.security.pinEnabled,
                        onBack = { activeModal = ModalOverlay.None },
                        onStartWalkthrough = { showWalkthrough = true },
                        onToggleTheme = toggleTheme,
                        onTogglePrivacy = togglePrivacy,
                        onLockNow = lockNow
                    )
                }
            }
            ModalOverlay.None -> {
                LiquidGlassBackground(showHeroArtwork = prefs.glass.heroArtworkBackdrop) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 720.dp
                        if (useRail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                LiquidGlassNavRail(
                                    current = currentTab,
                                    moreHighlight = showMoreMenu,
                                    onSelect = navigateToTab
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    MainTabPager(
                                        pagerState = pagerState,
                                        prefs = prefs,
                                        trades = trades,
                                        accounts = accounts,
                                        selectedJournalAccountId = selectedJournalAccountId,
                                        allTimeAnalytics = allTimeAnalytics,
                                        analyticsSnapshot = analyticsSnapshot,
                                        analyticsFilter = analyticsFilter,
                                        guardrails = guardrails,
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
                                        onToggleTheme = toggleTheme,
                                        onTogglePrivacy = togglePrivacy,
                                        onLockNow = lockNow,
                                        onNavigateTab = navigateToTab,
                                        onOpenModal = { activeModal = it },
                                        onStartWalkthrough = { showWalkthrough = true }
                                    )

                                    if (showMoreMenu) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) { showMoreMenu = false }
                                        )
                                    }

                                    MoreNavMiniCard(
                                        visible = showMoreMenu,
                                        onSelect = openMorePage,
                                        onDismiss = { showMoreMenu = false },
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                            .padding(start = 16.dp, bottom = 24.dp)
                                    )
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MainTabPager(
                                    pagerState = pagerState,
                                    prefs = prefs,
                                    trades = trades,
                                    accounts = accounts,
                                    selectedJournalAccountId = selectedJournalAccountId,
                                    allTimeAnalytics = allTimeAnalytics,
                                    analyticsSnapshot = analyticsSnapshot,
                                    analyticsFilter = analyticsFilter,
                                    guardrails = guardrails,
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
                                    onToggleTheme = toggleTheme,
                                    onTogglePrivacy = togglePrivacy,
                                    onLockNow = lockNow,
                                    onNavigateTab = navigateToTab,
                                    onOpenModal = { activeModal = it },
                                    onStartWalkthrough = { showWalkthrough = true }
                                )

                                // Tap outside More mini card to dismiss smoothly
                                if (showMoreMenu) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { showMoreMenu = false }
                                    )
                                }

                                MoreNavMiniCard(
                                    visible = showMoreMenu,
                                    onSelect = openMorePage,
                                    onDismiss = { showMoreMenu = false },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(end = 16.dp, bottom = 86.dp)
                                )

                                FloatingLiquidGlassBottomBar(
                                    current = currentTab,
                                    pagerPosition = pagerPosition,
                                    moreHighlight = showMoreMenu,
                                    onSelect = navigateToTab,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Whole-App Guided Walkthrough Overlay
        AnimatedVisibility(
            visible = showWalkthrough && activeModal == ModalOverlay.None,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            AppWalkthroughOverlay(
                onNavigateTab = { dest ->
                    if (dest == AppDestination.MORE) {
                        showMoreMenu = true
                    } else {
                        showMoreMenu = false
                        val target = dest.pagerIndex ?: 0
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                page = target,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                },
                onFinish = { openAccounts ->
                    showMoreMenu = false
                    showWalkthrough = false
                    viewModel.completeWalkthrough()
                    if (openAccounts) {
                        activeModal = ModalOverlay.AccountsManager
                    }
                }
            )
        }

        // Semantic Status & Error Feedback Banner (tap to dismiss)
        AnimatedVisibility(
            visible = appBanner != null,
            enter = slideInVertically { -it } + fadeIn(tween(200)),
            exit = slideOutVertically { -it } + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            appBanner?.let { banner ->
                XtradeBannerToast(
                    banner = banner,
                    onDismiss = { viewModel.clearBanner() }
                )
            }
        }
    }
}

@Composable
private fun XtradeBannerToast(
    banner: AppBanner,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    val tint = when (banner.kind) {
        BannerKind.SUCCESS -> g.profit
        BannerKind.ERROR -> g.loss
        BannerKind.WARNING -> g.warning
        BannerKind.INFO -> g.accent
    }
    val icon = when (banner.kind) {
        BannerKind.SUCCESS -> Icons.Rounded.CheckCircle
        BannerKind.ERROR -> Icons.Rounded.ErrorOutline
        BannerKind.WARNING -> Icons.Rounded.WarningAmber
        BannerKind.INFO -> Icons.Rounded.Info
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.50f else 0.14f),
                spotColor = tint.copy(alpha = 0.22f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(g.surfaceSolid)
            .border(1.dp, tint.copy(alpha = if (g.isDark) 0.42f else 0.30f), RoundedCornerShape(16.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("app_status_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (g.isDark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = banner.kind.name,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = banner.message,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = g.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Dismiss notification",
            tint = g.textTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MainTabPager(
    pagerState: PagerState,
    prefs: com.example.data.model.AppPreferences,
    trades: List<TradeWithImages>,
    accounts: List<com.example.data.local.AccountEntity>,
    selectedJournalAccountId: Long?,
    allTimeAnalytics: com.example.domain.AnalyticsSnapshot,
    analyticsSnapshot: com.example.domain.AnalyticsSnapshot,
    analyticsFilter: com.example.viewmodel.AnalyticsFilterState,
    guardrails: com.example.domain.GuardrailStatus,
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
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit,
    onNavigateTab: (AppDestination) -> Unit,
    onOpenModal: (ModalOverlay) -> Unit,
    onStartWalkthrough: () -> Unit
) {
    val destinations = AppDestination.pagerDestinations

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_tab_pager")
    ) { page ->
        when (destinations[page]) {
            AppDestination.JOURNAL -> JournalScreen(
                trades = trades,
                accounts = accounts,
                selectedAccountId = selectedJournalAccountId,
                analytics = allTimeAnalytics,
                guardrails = guardrails,
                tradingDefaults = prefs.trading,
                pinEnabled = prefs.security.pinEnabled,
                selectedCalendarDate = selectedCalDate,
                onSelectAccount = { viewModel.selectJournalAccount(it) },
                onOpenAccounts = { onOpenModal(ModalOverlay.AccountsManager) },
                onStartWalkthrough = onStartWalkthrough,
                onClearCalendarDate = { viewModel.selectCalendarDate(null) },
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow,
                onOpenNewTrade = { onOpenModal(ModalOverlay.TradeEditor(null)) },
                onOpenImport = { onOpenModal(ModalOverlay.TradeImport) },
                onOpenTradeDetail = { id -> onOpenModal(ModalOverlay.TradeDetail(id)) }
            )
            AppDestination.ANALYTICS -> AnalyticsScreen(
                snapshot = analyticsSnapshot,
                trades = trades,
                accounts = accounts,
                filter = analyticsFilter,
                tradingDefaults = prefs.trading,
                pinEnabled = prefs.security.pinEnabled,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow,
                onUpdateFilter = { viewModel.updateAnalyticsFilter(it) },
                onOpenAccounts = { onOpenModal(ModalOverlay.AccountsManager) },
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
                pinEnabled = prefs.security.pinEnabled,
                onStartWalkthrough = onStartWalkthrough,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow,
                onSelectProvider = { prov -> viewModel.updateAi { it.copy(activeProvider = prov) } },
                onSelectModel = { modelId ->
                    viewModel.updateAi { s ->
                        when (s.activeProvider) {
                            AiProvider.GEMINI_BYO -> s.copy(geminiModel = modelId)
                            AiProvider.OPENROUTER -> s.copy(openRouterModel = modelId)
                            AiProvider.LOCAL_LAN -> s.copy(localLanModel = modelId)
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
            AppDestination.SETTINGS -> SettingsScreen(
                prefs = prefs,
                accounts = accounts,
                biometricStatus = viewModel.biometricStatus,
                storageUsage = storageUsage,
                keyRevision = keyRevision,
                playbooks = playbooks,
                mistakeTags = mistakeTags,
                pinEnabled = prefs.security.pinEnabled,
                onToggleTheme = onToggleTheme,
                onTogglePrivacy = onTogglePrivacy,
                onLockNow = onLockNow,
                onOpenAccounts = { onOpenModal(ModalOverlay.AccountsManager) },
                onReplayWalkthrough = onStartWalkthrough,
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
            AppDestination.MORE -> Unit
        }
    }
}
