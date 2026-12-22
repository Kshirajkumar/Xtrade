package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPreset
import com.example.data.model.AiProvider
import com.example.data.model.AiSettings
import com.example.data.model.AppPreferences
import com.example.data.model.GlassUiSettings
import com.example.data.model.NotificationSettings
import com.example.data.model.SecuritySettings
import com.example.data.model.ThemeMode
import com.example.data.model.TradingDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glassLedgerPrefs: DataStore<Preferences> by preferencesDataStore(
    name = "glass_ledger_settings"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        // Glass UI
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset_v2")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val SPECULAR_RIMS = booleanPreferencesKey("specular_rims")
        val AMBIENT_AURORA = booleanPreferencesKey("ambient_aurora")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val TABULAR_MONO = booleanPreferencesKey("tabular_mono")
        val PRIVACY_BLUR = booleanPreferencesKey("privacy_blur")
        val HAPTICS = booleanPreferencesKey("haptic_feedback")
        val CORNER_SCALE = floatPreferencesKey("corner_scale")
        val HERO_BACKDROP = booleanPreferencesKey("hero_backdrop")

        // Trading Defaults
        val START_BALANCE = doublePreferencesKey("start_balance")
        val BASE_CURRENCY = stringPreferencesKey("base_currency")
        val DEFAULT_RISK_PCT = doublePreferencesKey("default_risk_pct")
        val MAX_DAILY_LOSS = doublePreferencesKey("max_daily_loss")
        val MAX_TRADES_DAY = intPreferencesKey("max_trades_day")
        val MAX_CONSEC_LOSS = intPreferencesKey("max_consec_loss")
        val DISPLAY_TZ = stringPreferencesKey("display_timezone")

        // AI Settings (non-secret preferences only; API keys live in KeystoreVault!)
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val LOCAL_LAN_URL = stringPreferencesKey("local_lan_url")
        val LOCAL_LAN_MODEL = stringPreferencesKey("local_lan_model")
        val INC_KPI = booleanPreferencesKey("ai_inc_kpi")
        val INC_TRADES = booleanPreferencesKey("ai_inc_trades")
        val INC_MISTAKES = booleanPreferencesKey("ai_inc_mistakes")
        val INC_SESSIONS = booleanPreferencesKey("ai_inc_sessions")
        val INC_NOTES = booleanPreferencesKey("ai_inc_notes")
        val INC_IMAGES = booleanPreferencesKey("ai_inc_images")
        val AI_TEMP = floatPreferencesKey("ai_temp")

        // Notifications
        val NOTIF_MASTER = booleanPreferencesKey("notif_master")
        val NOTIF_SESSION = booleanPreferencesKey("notif_session")
        val NOTIF_CUSTOM = booleanPreferencesKey("notif_custom")
        val NOTIF_NUDGES = booleanPreferencesKey("notif_nudges")
        val NOTIF_RISK = booleanPreferencesKey("notif_risk")
        val NOTIF_WEEKLY = booleanPreferencesKey("notif_weekly")
        val WEEKLY_DAY = intPreferencesKey("weekly_day")
        val WEEKLY_HOUR = intPreferencesKey("weekly_hour")
        val WEEKLY_MIN = intPreferencesKey("weekly_min")

        // Security (PIN hash lives in KeystoreVault!)
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_LENGTH = intPreferencesKey("pin_length")
        val BIO_ENABLED = booleanPreferencesKey("bio_enabled")
        val LOCK_ON_BG = booleanPreferencesKey("lock_on_bg")
        val BLOCK_SHOTS = booleanPreferencesKey("block_screenshots_v2")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val WALKTHROUGH_DONE = booleanPreferencesKey("walkthrough_completed")
    }

    val preferencesFlow: Flow<AppPreferences> = context.glassLedgerPrefs.data.map { p ->
        AppPreferences(
            glass = GlassUiSettings(
                themeMode = safeEnum(p[Keys.THEME_MODE], ThemeMode.DARK),
                accentPreset = safeEnum(p[Keys.ACCENT_PRESET], AccentPreset.ELECTRIC_COBALT),
                blurIntensity = p[Keys.BLUR_INTENSITY] ?: 0.78f,
                cardOpacity = p[Keys.CARD_OPACITY] ?: 0.62f,
                specularRims = p[Keys.SPECULAR_RIMS] ?: true,
                ambientAurora = p[Keys.AMBIENT_AURORA] ?: true,
                compactDensity = p[Keys.COMPACT_DENSITY] ?: false,
                tabularMono = p[Keys.TABULAR_MONO] ?: true,
                privacyBlurBalances = p[Keys.PRIVACY_BLUR] ?: false,
                hapticFeedback = p[Keys.HAPTICS] ?: true,
                cornerScale = p[Keys.CORNER_SCALE] ?: 1.0f,
                heroArtworkBackdrop = p[Keys.HERO_BACKDROP] ?: true
            ),
            trading = TradingDefaults(
                startingBalance = p[Keys.START_BALANCE] ?: 10000.0,
                baseCurrency = p[Keys.BASE_CURRENCY] ?: "USD",
                defaultRiskPercent = p[Keys.DEFAULT_RISK_PCT] ?: 1.0,
                maxDailyLossAmount = p[Keys.MAX_DAILY_LOSS] ?: 300.0,
                maxTradesPerDay = p[Keys.MAX_TRADES_DAY] ?: 4,
                maxConsecutiveLosses = p[Keys.MAX_CONSEC_LOSS] ?: 3,
                displayTimezone = p[Keys.DISPLAY_TZ] ?: java.time.ZoneId.systemDefault().id
            ),
            ai = AiSettings(
                activeProvider = safeEnum(p[Keys.AI_PROVIDER], AiProvider.GEMINI_BYO),
                geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-2.5-flash",
                openRouterModel = p[Keys.OPENROUTER_MODEL] ?: "openai/gpt-4o-mini",
                localLanUrl = p[Keys.LOCAL_LAN_URL] ?: "http://192.168.1.100:11434",
                localLanModel = p[Keys.LOCAL_LAN_MODEL] ?: "",
                includeKpiSummary = p[Keys.INC_KPI] ?: true,
                includeRecentTrades = p[Keys.INC_TRADES] ?: true,
                includeMistakes = p[Keys.INC_MISTAKES] ?: true,
                includeSessionStats = p[Keys.INC_SESSIONS] ?: true,
                includeNotes = p[Keys.INC_NOTES] ?: true,
                includeImages = p[Keys.INC_IMAGES] ?: true,
                temperature = p[Keys.AI_TEMP] ?: 0.4f
            ),
            notifications = NotificationSettings(
                masterEnabled = p[Keys.NOTIF_MASTER] ?: true,
                sessionAlertsEnabled = p[Keys.NOTIF_SESSION] ?: true,
                customAlarmsEnabled = p[Keys.NOTIF_CUSTOM] ?: true,
                prepReviewNudgesEnabled = p[Keys.NOTIF_NUDGES] ?: true,
                riskGuardrailsEnabled = p[Keys.NOTIF_RISK] ?: true,
                weeklyDigestEnabled = p[Keys.NOTIF_WEEKLY] ?: true,
                weeklyDigestDayOfWeek = p[Keys.WEEKLY_DAY] ?: 7,
                weeklyDigestHour = p[Keys.WEEKLY_HOUR] ?: 19,
                weeklyDigestMinute = p[Keys.WEEKLY_MIN] ?: 0
            ),
            security = SecuritySettings(
                pinEnabled = p[Keys.PIN_ENABLED] ?: false,
                pinLength = p[Keys.PIN_LENGTH] ?: 4,
                biometricEnabled = p[Keys.BIO_ENABLED] ?: false,
                lockOnBackground = p[Keys.LOCK_ON_BG] ?: true,
                blockScreenshots = p[Keys.BLOCK_SHOTS] ?: false,
                onboardingCompleted = p[Keys.ONBOARDED] ?: false,
                walkthroughCompleted = p[Keys.WALKTHROUGH_DONE] ?: false
            )
        )
    }

    suspend fun updateGlass(transform: (GlassUiSettings) -> GlassUiSettings) {
        context.glassLedgerPrefs.edit { p ->
            val current = GlassUiSettings(
                themeMode = safeEnum(p[Keys.THEME_MODE], ThemeMode.DARK),
                accentPreset = safeEnum(p[Keys.ACCENT_PRESET], AccentPreset.ELECTRIC_COBALT),
                blurIntensity = p[Keys.BLUR_INTENSITY] ?: 0.78f,
                cardOpacity = p[Keys.CARD_OPACITY] ?: 0.62f,
                specularRims = p[Keys.SPECULAR_RIMS] ?: true,
                ambientAurora = p[Keys.AMBIENT_AURORA] ?: true,
                compactDensity = p[Keys.COMPACT_DENSITY] ?: false,
                tabularMono = p[Keys.TABULAR_MONO] ?: true,
                privacyBlurBalances = p[Keys.PRIVACY_BLUR] ?: false,
                hapticFeedback = p[Keys.HAPTICS] ?: true,
                cornerScale = p[Keys.CORNER_SCALE] ?: 1.0f,
                heroArtworkBackdrop = p[Keys.HERO_BACKDROP] ?: true
            )
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.ACCENT_PRESET] = next.accentPreset.name
            p[Keys.BLUR_INTENSITY] = next.blurIntensity
            p[Keys.CARD_OPACITY] = next.cardOpacity
            p[Keys.SPECULAR_RIMS] = next.specularRims
            p[Keys.AMBIENT_AURORA] = next.ambientAurora
            p[Keys.COMPACT_DENSITY] = next.compactDensity
            p[Keys.TABULAR_MONO] = next.tabularMono
            p[Keys.PRIVACY_BLUR] = next.privacyBlurBalances
            p[Keys.HAPTICS] = next.hapticFeedback
            p[Keys.CORNER_SCALE] = next.cornerScale
            p[Keys.HERO_BACKDROP] = next.heroArtworkBackdrop
        }
    }

    suspend fun updateTrading(transform: (TradingDefaults) -> TradingDefaults) {
        context.glassLedgerPrefs.edit { p ->
            val current = TradingDefaults(
                startingBalance = p[Keys.START_BALANCE] ?: 10000.0,
                baseCurrency = p[Keys.BASE_CURRENCY] ?: "USD",
                defaultRiskPercent = p[Keys.DEFAULT_RISK_PCT] ?: 1.0,
                maxDailyLossAmount = p[Keys.MAX_DAILY_LOSS] ?: 300.0,
                maxTradesPerDay = p[Keys.MAX_TRADES_DAY] ?: 4,
                maxConsecutiveLosses = p[Keys.MAX_CONSEC_LOSS] ?: 3,
                displayTimezone = p[Keys.DISPLAY_TZ] ?: java.time.ZoneId.systemDefault().id
            )
            val next = transform(current)
            p[Keys.START_BALANCE] = next.startingBalance
            p[Keys.BASE_CURRENCY] = next.baseCurrency
            p[Keys.DEFAULT_RISK_PCT] = next.defaultRiskPercent
            p[Keys.MAX_DAILY_LOSS] = next.maxDailyLossAmount
            p[Keys.MAX_TRADES_DAY] = next.maxTradesPerDay
            p[Keys.MAX_CONSEC_LOSS] = next.maxConsecutiveLosses
            p[Keys.DISPLAY_TZ] = next.displayTimezone
        }
    }

    suspend fun updateAi(transform: (AiSettings) -> AiSettings) {
        context.glassLedgerPrefs.edit { p ->
            val current = AiSettings(
                activeProvider = safeEnum(p[Keys.AI_PROVIDER], AiProvider.GEMINI_BYO),
                geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-2.5-flash",
                openRouterModel = p[Keys.OPENROUTER_MODEL] ?: "openai/gpt-4o-mini",
                localLanUrl = p[Keys.LOCAL_LAN_URL] ?: "http://192.168.1.100:11434",
                localLanModel = p[Keys.LOCAL_LAN_MODEL] ?: "",
                includeKpiSummary = p[Keys.INC_KPI] ?: true,
                includeRecentTrades = p[Keys.INC_TRADES] ?: true,
                includeMistakes = p[Keys.INC_MISTAKES] ?: true,
                includeSessionStats = p[Keys.INC_SESSIONS] ?: true,
                includeNotes = p[Keys.INC_NOTES] ?: true,
                includeImages = p[Keys.INC_IMAGES] ?: true,
                temperature = p[Keys.AI_TEMP] ?: 0.4f
            )
            val next = transform(current)
            p[Keys.AI_PROVIDER] = next.activeProvider.name
            p[Keys.GEMINI_MODEL] = next.geminiModel
            p[Keys.OPENROUTER_MODEL] = next.openRouterModel
            p[Keys.LOCAL_LAN_URL] = next.localLanUrl
            p[Keys.LOCAL_LAN_MODEL] = next.localLanModel
            p[Keys.INC_KPI] = next.includeKpiSummary
            p[Keys.INC_TRADES] = next.includeRecentTrades
            p[Keys.INC_MISTAKES] = next.includeMistakes
            p[Keys.INC_SESSIONS] = next.includeSessionStats
            p[Keys.INC_NOTES] = next.includeNotes
            p[Keys.INC_IMAGES] = next.includeImages
            p[Keys.AI_TEMP] = next.temperature
        }
    }

    suspend fun updateNotifications(transform: (NotificationSettings) -> NotificationSettings) {
        context.glassLedgerPrefs.edit { p ->
            val current = NotificationSettings(
                masterEnabled = p[Keys.NOTIF_MASTER] ?: true,
                sessionAlertsEnabled = p[Keys.NOTIF_SESSION] ?: true,
                customAlarmsEnabled = p[Keys.NOTIF_CUSTOM] ?: true,
                prepReviewNudgesEnabled = p[Keys.NOTIF_NUDGES] ?: true,
                riskGuardrailsEnabled = p[Keys.NOTIF_RISK] ?: true,
                weeklyDigestEnabled = p[Keys.NOTIF_WEEKLY] ?: true,
                weeklyDigestDayOfWeek = p[Keys.WEEKLY_DAY] ?: 7,
                weeklyDigestHour = p[Keys.WEEKLY_HOUR] ?: 19,
                weeklyDigestMinute = p[Keys.WEEKLY_MIN] ?: 0
            )
            val next = transform(current)
            p[Keys.NOTIF_MASTER] = next.masterEnabled
            p[Keys.NOTIF_SESSION] = next.sessionAlertsEnabled
            p[Keys.NOTIF_CUSTOM] = next.customAlarmsEnabled
            p[Keys.NOTIF_NUDGES] = next.prepReviewNudgesEnabled
            p[Keys.NOTIF_RISK] = next.riskGuardrailsEnabled
            p[Keys.NOTIF_WEEKLY] = next.weeklyDigestEnabled
            p[Keys.WEEKLY_DAY] = next.weeklyDigestDayOfWeek
            p[Keys.WEEKLY_HOUR] = next.weeklyDigestHour
            p[Keys.WEEKLY_MIN] = next.weeklyDigestMinute
        }
    }

    suspend fun updateSecurity(transform: (SecuritySettings) -> SecuritySettings) {
        context.glassLedgerPrefs.edit { p ->
            val current = SecuritySettings(
                pinEnabled = p[Keys.PIN_ENABLED] ?: false,
                pinLength = p[Keys.PIN_LENGTH] ?: 4,
                biometricEnabled = p[Keys.BIO_ENABLED] ?: false,
                lockOnBackground = p[Keys.LOCK_ON_BG] ?: true,
                blockScreenshots = p[Keys.BLOCK_SHOTS] ?: false,
                onboardingCompleted = p[Keys.ONBOARDED] ?: false,
                walkthroughCompleted = p[Keys.WALKTHROUGH_DONE] ?: false
            )
            val next = transform(current)
            p[Keys.PIN_ENABLED] = next.pinEnabled
            p[Keys.PIN_LENGTH] = next.pinLength
            p[Keys.BIO_ENABLED] = next.biometricEnabled
            p[Keys.LOCK_ON_BG] = next.lockOnBackground
            p[Keys.BLOCK_SHOTS] = next.blockScreenshots
            p[Keys.ONBOARDED] = next.onboardingCompleted
            p[Keys.WALKTHROUGH_DONE] = next.walkthroughCompleted
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            fallback
        }
    }
}
