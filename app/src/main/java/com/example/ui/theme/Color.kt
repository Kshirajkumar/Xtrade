package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Obsidian Liquid Glass Canvas Tokens
val DarkCanvasDeep = Color(0xFF050608)
val DarkCanvasMid = Color(0xFF0A0C11)
val DarkAuroraPrimary = Color(0xFF0A244A)
val DarkAuroraSecondary = Color(0xFF0B1830)
val DarkAuroraTertiary = Color(0xFF111521)

val LightCanvasTop = Color(0xFFF6F8FC)
val LightCanvasBottom = Color(0xFFE9EEF6)
val LightAuroraPrimary = Color(0xFFCCE3FF)
val LightAuroraSecondary = Color(0xFFD2F0EA)
val LightAuroraTertiary = Color(0xFFE5DEFF)

// Semantic Market & Status Colors
val ProfitDark = Color(0xFF1E88FF)
val ProfitLight = Color(0xFF0A73E8)
val LossDark = Color(0xFFF04E56)
val LossLight = Color(0xFFDC2636)
val WarningDark = Color(0xFFF59E0B)
val WarningLight = Color(0xFFD97706)
val InfoDark = Color(0xFF3B82F6)
val InfoLight = Color(0xFF2563EB)

// Text Hierarchy Tokens
val TextPrimaryDark = Color(0xFFF3F5F8)
val TextSecondaryDark = Color(0xFF8C94A6)
val TextTertiaryDark = Color(0xFF5D6575)

val TextPrimaryLight = Color(0xFF0B1320)
val TextSecondaryLight = Color(0xFF475569)
val TextTertiaryLight = Color(0xFF7B8B9E)

// Customizable Accent Palette Tokens
enum class AccentColors(
    val displayName: String,
    val darkPrimary: Color,
    val lightPrimary: Color,
    val darkSecondary: Color,
    val lightSecondary: Color
) {
    GLACIER_CYAN(
        displayName = "Glacier",
        darkPrimary = Color(0xFF38BDF8),
        lightPrimary = Color(0xFF0284C7),
        darkSecondary = Color(0xFF2DD4BF),
        lightSecondary = Color(0xFF0D9488)
    ),
    EMERALD_SIGNAL(
        displayName = "Emerald",
        darkPrimary = Color(0xFF22C55E),
        lightPrimary = Color(0xFF059669),
        darkSecondary = Color(0xFF1E88FF),
        lightSecondary = Color(0xFF0284C7)
    ),
    SOVEREIGN_GOLD(
        displayName = "Gold",
        darkPrimary = Color(0xFFFBBF24),
        lightPrimary = Color(0xFFB45309),
        darkSecondary = Color(0xFFF97316),
        lightSecondary = Color(0xFFC2410C)
    ),
    ELECTRIC_COBALT(
        displayName = "Cobalt",
        darkPrimary = Color(0xFF1A7DFF),
        lightPrimary = Color(0xFF2563EB),
        darkSecondary = Color(0xFF3B82F6),
        lightSecondary = Color(0xFF4F46E5)
    ),
    ROSE_QUARTZ(
        displayName = "Rose",
        darkPrimary = Color(0xFFF04E56),
        lightPrimary = Color(0xFFE11D48),
        darkSecondary = Color(0xFFA855F7),
        lightSecondary = Color(0xFF9333EA)
    )
}
