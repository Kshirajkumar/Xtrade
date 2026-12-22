package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCoachRepository
import com.example.ai.AiContextBuilder
import com.example.data.local.AccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CachedModelEntity
import com.example.data.local.CoachMessageEntity
import com.example.data.local.CoachThreadEntity
import com.example.data.local.MistakeTagEntity
import com.example.data.local.PlaybookEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ReminderEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeImageEntity
import com.example.data.local.TradeWithImages
import com.example.data.local.TradingRepository
import com.example.data.model.AiProvider
import com.example.data.model.AiSettings
import com.example.data.model.AppPreferences
import com.example.data.model.AssetClass
import com.example.data.model.DateRangePreset
import com.example.data.model.OutcomeFilter
import com.example.data.model.GlassUiSettings
import com.example.data.model.NotificationSettings
import com.example.data.model.SecuritySettings
import com.example.data.model.TradingDefaults
import com.example.domain.AnalyticsCalculator
import com.example.domain.AnalyticsSnapshot
import com.example.domain.GuardrailStatus
import com.example.domain.ImportParseResult
import com.example.domain.RiskGuardrailEngine
import com.example.domain.TradeImporterParser
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.security.BiometricHelper
import com.example.security.BiometricStatus
import com.example.security.EncryptedBackupManager
import com.example.security.KeystoreVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AnalyticsFilterState(
    val dateRange: DateRangePreset = DateRangePreset.D30,
    val outcome: OutcomeFilter = OutcomeFilter.ALL,
    val accountId: Long? = null,
    val assetClass: AssetClass? = null,
    val instrument: String? = null,
    val session: String? = null,
    val playbook: String? = null,
    val direction: String? = null
)

enum class BannerKind { INFO, SUCCESS, WARNING, ERROR }

data class AppBanner(
    val message: String,
    val kind: BannerKind = BannerKind.INFO
)

data class CoachUiState(
    val activeThreadId: Long? = null,
    val isSending: Boolean = false,
    val isFetchingModels: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val attachedImagePath: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx = application.applicationContext
    val db: AppDatabase = AppDatabase.getInstance(ctx)
    val prefsRepo = PreferencesRepository(ctx)
    val tradingRepo = TradingRepository(ctx, db)
    val vault = KeystoreVault(ctx)
    private val aiRepo = AiCoachRepository()

    val preferences: StateFlow<AppPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val allTradesWithImages: StateFlow<List<TradeWithImages>> = tradingRepo.tradesWithImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = tradingRepo.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbooks: StateFlow<List<PlaybookEntity>> = tradingRepo.playbooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mistakeTags: StateFlow<List<MistakeTagEntity>> = tradingRepo.mistakeTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = tradingRepo.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coachThreads: StateFlow<List<CoachThreadEntity>> = tradingRepo.coachThreads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Lock Gate
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _failedPinAttempts = MutableStateFlow(0)
    val failedPinAttempts: StateFlow<Int> = _failedPinAttempts.asStateFlow()

    private val _lockoutUntilMillis = MutableStateFlow(0L)
    val lockoutUntilMillis: StateFlow<Long> = _lockoutUntilMillis.asStateFlow()

    val biometricStatus: BiometricStatus
        get() = BiometricHelper.checkStatus(ctx)

    // Analytics Filters & Computed Snapshot
    private val _analyticsFilter = MutableStateFlow(AnalyticsFilterState())
    val analyticsFilter: StateFlow<AnalyticsFilterState> = _analyticsFilter.asStateFlow()

    // Selected journal account filter (null = All Accounts)
    private val _selectedJournalAccountId = MutableStateFlow<Long?>(null)
    val selectedJournalAccountId: StateFlow<Long?> = _selectedJournalAccountId.asStateFlow()

    val analyticsSnapshot: StateFlow<AnalyticsSnapshot> = combine(
        allTradesWithImages,
        accounts,
        _analyticsFilter,
        preferences
    ) { list, accList, filter, prefs ->
        val zone = safeZone(prefs.trading.displayTimezone)
        val filtered = filterTrades(list.map { it.trade }, filter, zone)
        val effectiveStart = resolveStartingBalance(accList, filter.accountId, prefs.trading.startingBalance)
        AnalyticsCalculator.calculate(filtered, effectiveStart, zone)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSnapshot())

    val allTimeAnalytics: StateFlow<AnalyticsSnapshot> = combine(
        allTradesWithImages,
        accounts,
        _selectedJournalAccountId,
        preferences
    ) { list, accList, selAccId, prefs ->
        val zone = safeZone(prefs.trading.displayTimezone)
        val filtered = if (selAccId == null) list.map { it.trade }
        else list.map { it.trade }.filter { it.accountId == selAccId }
        val effectiveStart = resolveStartingBalance(accList, selAccId, prefs.trading.startingBalance)
        AnalyticsCalculator.calculate(filtered, effectiveStart, zone)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSnapshot())

    val guardrailStatus: StateFlow<GuardrailStatus> = combine(
        allTradesWithImages,
        accounts,
        _selectedJournalAccountId,
        preferences
    ) { list, accList, selAccId, prefs ->
        val activeTrades = if (selAccId == null) list.map { it.trade }
        else list.map { it.trade }.filter { it.accountId == selAccId }
        val effectiveDefaults = resolveEffectiveDefaults(accList, selAccId, prefs.trading)
        RiskGuardrailEngine.evaluate(activeTrades, effectiveDefaults)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        GuardrailStatus(0.0, 0, 0, false, false, false, emptyList())
    )

    // Toast / Feedback Banner
    private val _appBanner = MutableStateFlow<AppBanner?>(null)
    val appBanner: StateFlow<AppBanner?> = _appBanner.asStateFlow()

    val bannerMessage: StateFlow<String?> = _appBanner
        .map { it?.message }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Coach UI State & Dynamic Messages
    private val _coachState = MutableStateFlow(CoachUiState())
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<CoachMessageEntity>> = _coachState
        .flatMapLatest { state ->
            val id = state.activeThreadId
            if (id == null) flowOf(emptyList()) else tradingRepo.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val cachedModels: StateFlow<List<CachedModelEntity>> = preferences
        .flatMapLatest { p -> tradingRepo.observeCachedModels(p.ai.activeProvider.name) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Key status observable (never exposes raw keys to UI!)
    private val _keyRevision = MutableStateFlow(0)
    val keyRevision: StateFlow<Int> = _keyRevision.asStateFlow()

    // Storage usage
    private val _storageUsage = MutableStateFlow(0L to 0L)
    val storageUsage: StateFlow<Pair<Long, Long>> = _storageUsage.asStateFlow()

    // Journal selected date filter (for Heatmap drilldown)
    private val _selectedCalendarDate = MutableStateFlow<LocalDate?>(null)
    val selectedCalendarDate: StateFlow<LocalDate?> = _selectedCalendarDate.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = try {
                prefsRepo.preferencesFlow.first()
            } catch (_: Exception) {
                AppPreferences()
            }
            _prefsLoaded.value = true
            if (loaded.security.pinEnabled && vault.hasPin()) {
                _isLocked.value = true
            }
            try {
                NotificationHelper.ensureChannels(ctx)
            } catch (_: Exception) {
            }
            refreshStorageUsage()
        }
    }

    fun clearBanner() {
        _appBanner.value = null
    }

    fun showBanner(msg: String, kind: BannerKind = BannerKind.INFO) {
        _appBanner.value = AppBanner(msg, kind)
    }

    fun showError(msg: String) = showBanner(msg, BannerKind.ERROR)
    fun showSuccess(msg: String) = showBanner(msg, BannerKind.SUCCESS)

    // --- Lock Gate ---
    fun onAppBackgrounded() {
        val sec = preferences.value.security
        if (sec.pinEnabled && sec.lockOnBackground && vault.hasPin()) {
            _isLocked.value = true
        }
    }

    fun lockNow() {
        if (preferences.value.security.pinEnabled && vault.hasPin()) {
            _isLocked.value = true
        }
    }

    fun unlockWithBiometricSuccess() {
        _failedPinAttempts.value = 0
        _lockoutUntilMillis.value = 0L
        _isLocked.value = false
    }

    fun verifyPinAttempt(pin: String): Boolean {
        val now = System.currentTimeMillis()
        if (now < _lockoutUntilMillis.value) return false
        return if (vault.verifyPin(pin)) {
            _failedPinAttempts.value = 0
            _lockoutUntilMillis.value = 0L
            _isLocked.value = false
            true
        } else {
            val fails = _failedPinAttempts.value + 1
            _failedPinAttempts.value = fails
            if (fails >= 5) {
                _lockoutUntilMillis.value = now + 30_000L
            }
            false
        }
    }

    fun setupPin(pin: String, enableBiometric: Boolean) {
        viewModelScope.launch {
            vault.setPin(pin)
            prefsRepo.updateSecurity {
                it.copy(
                    pinEnabled = true,
                    pinLength = pin.length,
                    biometricEnabled = enableBiometric && biometricStatus == BiometricStatus.AVAILABLE
                )
            }
            _isLocked.value = false
            showBanner("App PIN lock enabled (${pin.length}-digit)")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            vault.clearPin()
            prefsRepo.updateSecurity { it.copy(pinEnabled = false, biometricEnabled = false) }
            _isLocked.value = false
            showBanner("App lock disabled")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsRepo.updateSecurity { it.copy(onboardingCompleted = true) }
        }
    }

    fun completeWalkthrough() {
        viewModelScope.launch {
            prefsRepo.updateSecurity { it.copy(walkthroughCompleted = true) }
        }
    }

    // --- Trading Accounts ---
    fun selectJournalAccount(accountId: Long?) {
        _selectedJournalAccountId.value = accountId
    }

    fun saveAccount(account: AccountEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = tradingRepo.saveAccount(account)
            onSaved(savedId)
            showBanner(if (account.id == 0L) "Account \"${account.name.trim()}\" created" else "Account updated")
        }
    }

    fun setDefaultAccount(accountId: Long) {
        viewModelScope.launch {
            tradingRepo.setDefaultAccount(accountId)
            showBanner("Default account updated")
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            tradingRepo.deleteAccount(accountId)
            if (_selectedJournalAccountId.value == accountId) {
                _selectedJournalAccountId.value = null
            }
            if (_analyticsFilter.value.accountId == accountId) {
                _analyticsFilter.value = _analyticsFilter.value.copy(accountId = null)
            }
            showBanner("Account removed (trades preserved)")
        }
    }

    // --- Preferences Updates ---
    fun updateGlass(transform: (GlassUiSettings) -> GlassUiSettings) {
        viewModelScope.launch { prefsRepo.updateGlass(transform) }
    }

    fun updateTrading(transform: (TradingDefaults) -> TradingDefaults) {
        viewModelScope.launch { prefsRepo.updateTrading(transform) }
    }

    fun updateAi(transform: (AiSettings) -> AiSettings) {
        viewModelScope.launch { prefsRepo.updateAi(transform) }
    }

    fun updateSecurity(transform: (SecuritySettings) -> SecuritySettings) {
        viewModelScope.launch { prefsRepo.updateSecurity(transform) }
    }

    fun updateNotifications(transform: (NotificationSettings) -> NotificationSettings) {
        viewModelScope.launch {
            prefsRepo.updateNotifications(transform)
            val ns = preferences.value.notifications
            ReminderScheduler.scheduleWeeklyDigestWorker(
                ctx,
                ns.masterEnabled && ns.weeklyDigestEnabled,
                ns.weeklyDigestDayOfWeek,
                ns.weeklyDigestHour,
                ns.weeklyDigestMinute
            )
        }
    }

    // --- BYO API Key Vault ---
    fun saveApiKey(provider: AiProvider, key: String) {
        when (provider) {
            AiProvider.GEMINI_BYO -> vault.setGeminiApiKey(key)
            AiProvider.OPENROUTER -> vault.setOpenRouterApiKey(key)
            AiProvider.LOCAL_LAN -> vault.setLocalLanToken(key)
        }
        _keyRevision.value++
        showBanner("${provider.shortLabel} key encrypted & saved on-device")
    }

    fun getMaskedKey(provider: AiProvider): String {
        val raw = when (provider) {
            AiProvider.GEMINI_BYO -> vault.getGeminiApiKey()
            AiProvider.OPENROUTER -> vault.getOpenRouterApiKey()
            AiProvider.LOCAL_LAN -> vault.getLocalLanToken()
        }
        return vault.maskKey(raw)
    }

    fun hasKeyFor(provider: AiProvider): Boolean = when (provider) {
        AiProvider.GEMINI_BYO -> vault.hasGeminiApiKey()
        AiProvider.OPENROUTER -> vault.hasOpenRouterApiKey()
        AiProvider.LOCAL_LAN -> preferences.value.ai.localLanUrl.isNotBlank()
    }

    private fun getRawKey(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI_BYO -> vault.getGeminiApiKey()
        AiProvider.OPENROUTER -> vault.getOpenRouterApiKey()
        AiProvider.LOCAL_LAN -> vault.getLocalLanToken()
    }

    // --- Trades ---
    fun saveTrade(
        trade: TradeEntity,
        newImageUris: List<Pair<Uri, String>>,
        existingImagesToKeep: List<TradeImageEntity>,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val savedId = tradingRepo.saveTradeWithNewImages(trade, newImageUris, existingImagesToKeep)
            val all = tradingRepo.getAllTradesSnapshot()
            RiskGuardrailEngine.checkAndNotify(
                ctx,
                all,
                preferences.value.trading,
                preferences.value.notifications
            )
            refreshStorageUsage()
            onSaved(savedId)
            showBanner(if (trade.id == 0L) "Trade logged to vault" else "Trade updated")
        }
    }

    fun deleteTrade(tradeId: Long) {
        viewModelScope.launch {
            tradingRepo.deleteTrade(tradeId)
            refreshStorageUsage()
            showBanner("Trade deleted")
        }
    }

    suspend fun parseImportFile(uri: Uri): Result<ImportParseResult> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read selected file.")
            val existingTickets = tradingRepo.getAllTicketIds()
            val zone = safeZone(preferences.value.trading.displayTimezone)
            TradeImporterParser.parse(raw, existingTickets, zone)
        }
    }

    fun commitImportedTrades(trades: List<TradeEntity>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val inserted = tradingRepo.importTrades(trades)
            val all = tradingRepo.getAllTradesSnapshot()
            RiskGuardrailEngine.checkAndNotify(
                ctx,
                all,
                preferences.value.trading,
                preferences.value.notifications
            )
            refreshStorageUsage()
            showBanner("Imported $inserted trades")
            onDone(inserted)
        }
    }

    // --- Playbooks & Mistakes ---
    fun savePlaybook(playbook: PlaybookEntity) {
        viewModelScope.launch {
            tradingRepo.savePlaybook(playbook)
            showBanner("Playbook saved")
        }
    }

    fun deletePlaybook(playbook: PlaybookEntity) {
        viewModelScope.launch { tradingRepo.deletePlaybook(playbook) }
    }

    fun addMistakeTag(label: String, category: String = "Execution") {
        if (label.isBlank()) return
        viewModelScope.launch { tradingRepo.addMistakeTag(label, category) }
    }

    fun deleteMistakeTag(tag: MistakeTagEntity) {
        viewModelScope.launch { tradingRepo.deleteMistakeTag(tag) }
    }

    // --- Reminders ---
    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = tradingRepo.saveReminder(reminder)
            val saved = reminder.copy(id = id)
            ReminderScheduler.scheduleReminder(ctx, saved, preferences.value.trading.displayTimezone)
            showBanner(if (saved.enabled) "Alert scheduled" else "Alert saved")
        }
    }

    fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = reminder.copy(enabled = enabled)
            tradingRepo.updateReminder(updated)
            ReminderScheduler.scheduleReminder(ctx, updated, preferences.value.trading.displayTimezone)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(ctx, reminder)
            tradingRepo.deleteReminder(reminder.id)
        }
    }

    fun sendTestNotification() {
        try {
            NotificationHelper.postNotification(
                ctx,
                NotificationHelper.CHANNEL_SESSIONS,
                7777,
                "Xtrade Test Alert",
                "Notifications are active and ready for Forex sessions, alarms, and risk guardrails."
            )
            showSuccess("Test notification sent")
        } catch (e: Exception) {
            showError("Notification failed: ${e.localizedMessage ?: "Check app permissions"}")
        }
    }

    // --- Analytics Filters ---
    fun updateAnalyticsFilter(transform: (AnalyticsFilterState) -> AnalyticsFilterState) {
        _analyticsFilter.value = transform(_analyticsFilter.value)
    }

    fun selectCalendarDate(date: LocalDate?) {
        _selectedCalendarDate.value = date
    }

    // --- AI Coach ---
    fun selectThread(threadId: Long?) {
        _coachState.value = _coachState.value.copy(activeThreadId = threadId, errorMessage = null)
    }

    fun startNewThread() {
        _coachState.value = _coachState.value.copy(activeThreadId = null, errorMessage = null, attachedImagePath = null)
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch {
            tradingRepo.deleteCoachThread(threadId)
            if (_coachState.value.activeThreadId == threadId) {
                _coachState.value = _coachState.value.copy(activeThreadId = null)
            }
        }
    }

    fun attachImageToCoach(path: String?) {
        _coachState.value = _coachState.value.copy(attachedImagePath = path)
    }

    fun attachUriToCoach(uri: Uri) {
        viewModelScope.launch {
            val saved = tradingRepo.copyAndCompressImage(uri, maxDim = 1024, quality = 78)
            _coachState.value = _coachState.value.copy(attachedImagePath = saved)
        }
    }

    fun clearCoachError() {
        _coachState.value = _coachState.value.copy(errorMessage = null, statusMessage = null)
    }

    fun fetchAvailableModels(provider: AiProvider = preferences.value.ai.activeProvider) {
        viewModelScope.launch {
            _coachState.value = _coachState.value.copy(isFetchingModels = true, errorMessage = null, statusMessage = null)
            val key = getRawKey(provider)
            val res = aiRepo.fetchModels(provider, key, preferences.value.ai.localLanUrl)
            res.onSuccess { list ->
                tradingRepo.cacheModels(provider.name, list)
                if (provider == AiProvider.LOCAL_LAN && list.isNotEmpty() && preferences.value.ai.localLanModel.isBlank()) {
                    prefsRepo.updateAi { it.copy(localLanModel = list.first().modelId) }
                }
                _coachState.value = _coachState.value.copy(
                    isFetchingModels = false,
                    statusMessage = "Loaded ${list.size} models from ${provider.shortLabel}"
                )
            }.onFailure { err ->
                _coachState.value = _coachState.value.copy(
                    isFetchingModels = false,
                    errorMessage = err.localizedMessage ?: "Failed to fetch models"
                )
            }
        }
    }

    fun sendCoachMessage(prompt: String, explicitImagePath: String? = null) {
        if (prompt.isBlank() || _coachState.value.isSending) return
        viewModelScope.launch {
            val aiSettings = preferences.value.ai
            val provider = aiSettings.activeProvider
            val modelId = when (provider) {
                AiProvider.GEMINI_BYO -> aiSettings.geminiModel
                AiProvider.OPENROUTER -> aiSettings.openRouterModel
                AiProvider.LOCAL_LAN -> aiSettings.localLanModel
            }
            val apiKey = getRawKey(provider)
            val imgToUse = explicitImagePath ?: if (aiSettings.includeImages) _coachState.value.attachedImagePath else null

            _coachState.value = _coachState.value.copy(isSending = true, errorMessage = null)

            val threadId = _coachState.value.activeThreadId ?: tradingRepo.createCoachThread(
                title = prompt.take(38),
                provider = provider.name,
                modelId = modelId
            ).also { newId ->
                _coachState.value = _coachState.value.copy(activeThreadId = newId)
            }

            val existingHistory = db.coachDao().getMessagesSnapshot(threadId)
            val allTrades = tradingRepo.getAllTradesSnapshot()
            val stats = AnalyticsCalculator.calculate(
                allTrades,
                preferences.value.trading.startingBalance,
                safeZone(preferences.value.trading.displayTimezone)
            )
            val (sysPrompt, ctxSummary) = AiContextBuilder.buildSystemPrompt(
                stats,
                allTrades,
                aiSettings,
                preferences.value.trading
            )

            tradingRepo.addCoachMessage(
                CoachMessageEntity(
                    threadId = threadId,
                    role = "user",
                    content = prompt.trim(),
                    imagePath = imgToUse,
                    contextSummary = ctxSummary,
                    modelUsed = modelId
                )
            )
            _coachState.value = _coachState.value.copy(attachedImagePath = null)

            val result = aiRepo.sendChat(
                provider = provider,
                apiKey = apiKey,
                modelId = modelId,
                localLanUrl = aiSettings.localLanUrl,
                systemPrompt = sysPrompt,
                contextSummary = ctxSummary,
                history = existingHistory,
                userPrompt = prompt.trim(),
                imagePath = imgToUse,
                temperature = aiSettings.temperature
            )

            result.onSuccess { reply ->
                tradingRepo.addCoachMessage(
                    CoachMessageEntity(
                        threadId = threadId,
                        role = "assistant",
                        content = reply.text,
                        contextSummary = reply.contextSummary,
                        modelUsed = reply.modelUsed
                    )
                )
                tradingRepo.touchCoachThread(threadId, provider.name, modelId)
                _coachState.value = _coachState.value.copy(isSending = false)
            }.onFailure { err ->
                _coachState.value = _coachState.value.copy(
                    isSending = false,
                    errorMessage = err.localizedMessage ?: "AI request failed."
                )
            }
        }
    }

    // --- Backup & Export ---
    fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        if (passphrase.trim().length < 4) {
            showError("Use a passphrase of at least 4 characters")
            return
        }
        viewModelScope.launch {
            val res = EncryptedBackupManager.exportEncryptedVault(ctx, db, uri, passphrase)
            res.onSuccess { count ->
                showSuccess("Encrypted backup saved ($count trades)")
            }.onFailure { err ->
                showError("Backup failed: ${err.localizedMessage ?: "Could not write file"}")
            }
        }
    }

    fun restoreEncryptedBackup(uri: Uri, passphrase: String, replaceExisting: Boolean) {
        if (passphrase.isBlank()) {
            showError("Enter the backup passphrase to restore")
            return
        }
        viewModelScope.launch {
            val res = EncryptedBackupManager.restoreEncryptedVault(ctx, db, uri, passphrase, replaceExisting)
            res.onSuccess { count ->
                refreshStorageUsage()
                showSuccess("Restored $count trades from encrypted vault")
            }.onFailure { err ->
                showError("Restore failed: ${err.localizedMessage ?: "Wrong passphrase or corrupt file"}")
            }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val trades = tradingRepo.getAllTradesSnapshot()
            if (trades.isEmpty()) {
                showBanner("No trades logged yet to export", BannerKind.WARNING)
                return@launch
            }
            val res = EncryptedBackupManager.exportPlainCsv(ctx, trades, uri)
            res.onSuccess { count ->
                showSuccess("Exported $count trades to CSV")
            }.onFailure { err ->
                showError("CSV export failed: ${err.localizedMessage ?: "Could not write file"}")
            }
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            try {
                tradingRepo.getAllRemindersSnapshot().forEach { ReminderScheduler.cancelReminder(ctx, it) }
                tradingRepo.wipeAllLocalData()
                _selectedJournalAccountId.value = null
                _analyticsFilter.value = AnalyticsFilterState()
                _coachState.value = CoachUiState()
                refreshStorageUsage()
                showBanner("All local journal data cleared", BannerKind.WARNING)
            } catch (err: Exception) {
                showError("Could not clear data: ${err.localizedMessage ?: "Please try again"}")
            }
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            _storageUsage.value = tradingRepo.getStorageUsageBytes()
        }
    }

    private fun filterTrades(
        trades: List<TradeEntity>,
        filter: AnalyticsFilterState,
        zone: ZoneId
    ): List<TradeEntity> {
        val today = LocalDate.now(zone)
        return trades.filter { t ->
            val d = Instant.ofEpochMilli(t.entryTimeMillis).atZone(zone).toLocalDate()
            val dateOk = when (filter.dateRange) {
                DateRangePreset.TODAY -> d == today
                DateRangePreset.D7 -> !d.isBefore(today.minusDays(6))
                DateRangePreset.D30 -> !d.isBefore(today.minusDays(29))
                DateRangePreset.M3 -> !d.isBefore(today.minusMonths(3))
                DateRangePreset.Y1 -> !d.isBefore(today.minusYears(1))
                DateRangePreset.ALL -> true
            }
            val outcomeOk = when (filter.outcome) {
                OutcomeFilter.ALL -> true
                OutcomeFilter.WINNERS -> !t.isClosed || t.netPnl > 0.0
                OutcomeFilter.LOSERS -> !t.isClosed || t.netPnl < 0.0
            }
            val accOk = filter.accountId == null || t.accountId == filter.accountId
            val assetOk = filter.assetClass == null || t.assetClass == filter.assetClass.name
            val instOk = filter.instrument == null || t.instrument == filter.instrument
            val sessOk = filter.session == null || t.session == filter.session
            val pbOk = filter.playbook == null || t.playbookName == filter.playbook
            val dirOk = filter.direction == null || t.direction == filter.direction
            dateOk && outcomeOk && accOk && assetOk && instOk && sessOk && pbOk && dirOk
        }
    }

    private fun resolveStartingBalance(
        accounts: List<AccountEntity>,
        selectedAccountId: Long?,
        fallback: Double
    ): Double {
        if (accounts.isEmpty()) return fallback
        if (selectedAccountId != null) {
            return accounts.firstOrNull { it.id == selectedAccountId }?.startingBalance ?: fallback
        }
        val active = accounts.filter { !it.isArchived }
        val sum = (if (active.isNotEmpty()) active else accounts).sumOf { it.startingBalance }
        return if (sum > 0.0) sum else fallback
    }

    private fun resolveEffectiveDefaults(
        accounts: List<AccountEntity>,
        selectedAccountId: Long?,
        fallback: TradingDefaults
    ): TradingDefaults {
        val acc = selectedAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        if (acc != null) {
            return fallback.copy(
                startingBalance = acc.startingBalance,
                baseCurrency = acc.currency,
                defaultRiskPercent = acc.defaultRiskPercent,
                maxDailyLossAmount = acc.maxDailyLossAmount,
                maxTradesPerDay = acc.maxTradesPerDay,
                maxConsecutiveLosses = acc.maxConsecutiveLosses
            )
        }
        val active = accounts.filter { !it.isArchived }
        if (active.isNotEmpty()) {
            val primary = active.firstOrNull { it.isDefault } ?: active.first()
            return fallback.copy(
                startingBalance = active.sumOf { it.startingBalance }.coerceAtLeast(1.0),
                baseCurrency = primary.currency,
                defaultRiskPercent = primary.defaultRiskPercent,
                maxDailyLossAmount = active.sumOf { it.maxDailyLossAmount },
                maxTradesPerDay = active.sumOf { it.maxTradesPerDay },
                maxConsecutiveLosses = primary.maxConsecutiveLosses
            )
        }
        return fallback
    }

    private fun safeZone(id: String): ZoneId = try {
        ZoneId.of(id)
    } catch (_: Exception) {
        ZoneId.systemDefault()
    }
}
