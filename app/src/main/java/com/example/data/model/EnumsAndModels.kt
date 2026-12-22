package com.example.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AccentPreset(val label: String) {
    GLACIER_CYAN("Glacier"),
    EMERALD_SIGNAL("Emerald"),
    SOVEREIGN_GOLD("Gold"),
    ELECTRIC_COBALT("Cobalt"),
    ROSE_QUARTZ("Rose")
}

enum class AssetClass(val label: String) {
    FOREX("Forex"),
    COMMODITY("Gold & Commodities"),
    INDEX("Indices")
}

enum class TradeDirection(val label: String) {
    LONG("Buy"),
    SHORT("Sell")
}

enum class ForexSession(val label: String, val shortLabel: String) {
    SYDNEY("Sydney", "SYD"),
    TOKYO("Tokyo", "TYO"),
    LONDON("London", "LDN"),
    NEW_YORK("New York", "NY"),
    LDN_NY_OVERLAP("London / NY Overlap", "LDN+NY"),
    OFF_HOURS("Off-Hours", "OFF")
}

enum class ImagePhase(val label: String) {
    HTF("HTF Bias"),
    ENTRY("Entry"),
    MANAGEMENT("In-Trade"),
    EXIT("Exit Review")
}

enum class ReminderType(val label: String) {
    SESSION("Session Alert"),
    CUSTOM_ALARM("Custom Alarm"),
    PREP_NUDGE("Pre-Session Prep"),
    REVIEW_NUDGE("Post-Session Review"),
    PRICE_WATCHLIST("Price Check-In"),
    WEEKLY_DIGEST("Weekly AI Digest")
}

enum class AiProvider(val label: String, val shortLabel: String) {
    GEMINI_BYO("Gemini (BYO Key)", "Gemini"),
    OPENROUTER("OpenRouter (BYO Key)", "OpenRouter"),
    LOCAL_LAN("Local LAN (Ollama)", "Local LAN")
}

enum class DateRangePreset(val label: String, val days: Int?, val badge: String) {
    TODAY("Today", 1, "TODAY"),
    D7("7 Days", 7, "7 DAYS"),
    D30("30 Days", 30, "30 DAYS"),
    M3("3 Months", 90, "3 MONTHS"),
    Y1("1 Year", 365, "1 YEAR"),
    ALL("All Time", null, "ALL TIME")
}

enum class OutcomeFilter(val label: String) {
    ALL("All Trades"),
    WINNERS("Winners"),
    LOSERS("Losers")
}

data class GlassUiSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_COBALT,
    val blurIntensity: Float = 0.78f,
    val cardOpacity: Float = 0.62f,
    val specularRims: Boolean = true,
    val ambientAurora: Boolean = true,
    val compactDensity: Boolean = false,
    val tabularMono: Boolean = true,
    val privacyBlurBalances: Boolean = false,
    val hapticFeedback: Boolean = true,
    val cornerScale: Float = 1.0f,
    val heroArtworkBackdrop: Boolean = true
)

data class TradingDefaults(
    val startingBalance: Double = 10000.0,
    val baseCurrency: String = "USD",
    val defaultRiskPercent: Double = 1.0,
    val maxDailyLossAmount: Double = 300.0,
    val maxTradesPerDay: Int = 4,
    val maxConsecutiveLosses: Int = 3,
    val displayTimezone: String = "UTC"
)

data class AiSettings(
    val activeProvider: AiProvider = AiProvider.GEMINI_BYO,
    val geminiModel: String = "gemini-2.5-flash",
    val openRouterModel: String = "openai/gpt-4o-mini",
    val localLanUrl: String = "http://192.168.1.100:11434",
    val localLanModel: String = "",
    val includeKpiSummary: Boolean = true,
    val includeRecentTrades: Boolean = true,
    val includeMistakes: Boolean = true,
    val includeSessionStats: Boolean = true,
    val includeNotes: Boolean = true,
    val includeImages: Boolean = true,
    val temperature: Float = 0.4f
)

data class NotificationSettings(
    val masterEnabled: Boolean = true,
    val sessionAlertsEnabled: Boolean = true,
    val customAlarmsEnabled: Boolean = true,
    val prepReviewNudgesEnabled: Boolean = true,
    val riskGuardrailsEnabled: Boolean = true,
    val weeklyDigestEnabled: Boolean = true,
    val weeklyDigestDayOfWeek: Int = 7, // Sunday
    val weeklyDigestHour: Int = 19,
    val weeklyDigestMinute: Int = 0
)

enum class AccountType(val label: String, val badge: String) {
    LIVE("Live", "LIVE"),
    DEMO("Demo", "DEMO"),
    FUNDED("Funded", "FUNDED"),
    PROP_EVAL("Prop Eval", "EVAL")
}

data class SecuritySettings(
    val pinEnabled: Boolean = false,
    val pinLength: Int = 4,
    val biometricEnabled: Boolean = false,
    val lockOnBackground: Boolean = true,
    val blockScreenshots: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val walkthroughCompleted: Boolean = false
)

data class AppPreferences(
    val glass: GlassUiSettings = GlassUiSettings(),
    val trading: TradingDefaults = TradingDefaults(),
    val ai: AiSettings = AiSettings(),
    val notifications: NotificationSettings = NotificationSettings(),
    val security: SecuritySettings = SecuritySettings()
)
