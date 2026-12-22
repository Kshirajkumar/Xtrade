package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.GlassUiSettings
import com.example.data.model.ThemeMode

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val aurora1: Color,
    val aurora2: Color,
    val aurora3: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassSurfaceSubtle: Color,
    val glassNavBar: Color,
    val surfaceSolid: Color,
    val surfaceInset: Color,
    val borderSubtle: Color,
    val trackBg: Color,
    val scrim: Color,
    val rimTopLeft: Color,
    val rimBottomRight: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val blurStrength: Float,
    val specularRims: Boolean,
    val ambientAurora: Boolean,
    val compactDensity: Boolean,
    val tabularMono: Boolean,
    val privacyBlurBalances: Boolean,
    val hapticFeedback: Boolean,
    val cornerScale: Float
)

val LocalGlassPalette = staticCompositionLocalOf {
    GlassPalette(
        isDark = true,
        canvasTop = DarkCanvasDeep,
        canvasBottom = DarkCanvasMid,
        aurora1 = DarkAuroraPrimary,
        aurora2 = DarkAuroraSecondary,
        aurora3 = DarkAuroraTertiary,
        glassSurface = Color(0xFF101319).copy(alpha = 0.88f),
        glassSurfaceElevated = Color(0xFF151922).copy(alpha = 0.94f),
        glassSurfaceSubtle = Color(0xFF0B0E14).copy(alpha = 0.92f),
        glassNavBar = Color(0xFF0D1016).copy(alpha = 0.94f),
        surfaceSolid = Color(0xFF12161F),
        surfaceInset = Color(0xFF0B0E14),
        borderSubtle = Color.White.copy(alpha = 0.085f),
        trackBg = Color(0xFF1A1F2B),
        scrim = Color.Black.copy(alpha = 0.64f),
        rimTopLeft = Color.White.copy(alpha = 0.14f),
        rimBottomRight = Color.White.copy(alpha = 0.04f),
        divider = Color.White.copy(alpha = 0.08f),
        textPrimary = TextPrimaryDark,
        textSecondary = TextSecondaryDark,
        textTertiary = TextTertiaryDark,
        accent = AccentColors.ELECTRIC_COBALT.darkPrimary,
        accentSecondary = AccentColors.ELECTRIC_COBALT.darkSecondary,
        accentContainer = AccentColors.ELECTRIC_COBALT.darkPrimary.copy(alpha = 0.18f),
        onAccent = Color.White,
        profit = ProfitDark,
        profitContainer = ProfitDark.copy(alpha = 0.16f),
        loss = LossDark,
        lossContainer = LossDark.copy(alpha = 0.16f),
        warning = WarningDark,
        warningContainer = WarningDark.copy(alpha = 0.16f),
        info = InfoDark,
        infoContainer = InfoDark.copy(alpha = 0.16f),
        blurStrength = 0.75f,
        specularRims = true,
        ambientAurora = true,
        compactDensity = false,
        tabularMono = true,
        privacyBlurBalances = false,
        hapticFeedback = true,
        cornerScale = 1.0f
    )
}

object GlassTheme {
    val colors: GlassPalette
        @Composable get() = LocalGlassPalette.current
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
private fun animColor(target: Color, label: String): Color {
    val c by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = label
    )
    return c
}

@Composable
fun GlassLedgerTheme(
    settings: GlassUiSettings = GlassUiSettings(),
    content: @Composable () -> Unit
) {
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val accentPreset = try {
        AccentColors.valueOf(settings.accentPreset.name)
    } catch (_: Exception) {
        AccentColors.ELECTRIC_COBALT
    }

    val opacity = settings.cardOpacity.coerceIn(0.25f, 1.0f)
    val targetAccent = if (isDark) accentPreset.darkPrimary else accentPreset.lightPrimary
    val targetAccentSec = if (isDark) accentPreset.darkSecondary else accentPreset.lightSecondary

    val accent = animColor(targetAccent, "t_accent")
    val accentSec = animColor(targetAccentSec, "t_accent_sec")
    val profit = animColor(if (isDark) ProfitDark else ProfitLight, "t_profit")
    val loss = animColor(if (isDark) LossDark else LossLight, "t_loss")
    val warning = animColor(if (isDark) WarningDark else WarningLight, "t_warning")
    val info = animColor(if (isDark) InfoDark else InfoLight, "t_info")

    val onAccentTarget = if (
        0.2126f * targetAccent.red + 0.7152f * targetAccent.green + 0.0722f * targetAccent.blue > 0.56f
    ) Color(0xFF0B1320) else Color.White
    val onAccent = animColor(onAccentTarget, "t_on_accent")

    val glassPalette = if (isDark) {
        GlassPalette(
            isDark = true,
            canvasTop = animColor(DarkCanvasDeep, "t_ct"),
            canvasBottom = animColor(DarkCanvasMid, "t_cb"),
            aurora1 = animColor(DarkAuroraPrimary, "t_a1"),
            aurora2 = animColor(DarkAuroraSecondary, "t_a2"),
            aurora3 = animColor(DarkAuroraTertiary, "t_a3"),
            glassSurface = animColor(Color(0xFF0F1219).copy(alpha = (0.78f + (0.18f * opacity)).coerceAtMost(0.96f)), "t_gs"),
            glassSurfaceElevated = animColor(Color(0xFF141822).copy(alpha = (0.84f + (0.14f * opacity)).coerceAtMost(0.98f)), "t_gse"),
            glassSurfaceSubtle = animColor(Color(0xFF0A0D13).copy(alpha = (0.76f + (0.18f * opacity)).coerceAtMost(0.94f)), "t_gss"),
            glassNavBar = animColor(Color(0xFF0D1016).copy(alpha = (0.86f + (0.10f * opacity)).coerceAtMost(0.96f)), "t_gnb"),
            surfaceSolid = animColor(Color(0xFF12161F), "t_ss"),
            surfaceInset = animColor(Color(0xFF0B0E14), "t_si"),
            borderSubtle = animColor(Color.White.copy(alpha = 0.085f), "t_bs"),
            trackBg = animColor(Color(0xFF1A1F2B), "t_trk"),
            scrim = animColor(Color.Black.copy(alpha = 0.64f), "t_scrim"),
            rimTopLeft = animColor(Color.White.copy(alpha = 0.14f), "t_rtl"),
            rimBottomRight = animColor(Color.White.copy(alpha = 0.04f), "t_rbr"),
            divider = animColor(Color.White.copy(alpha = 0.08f), "t_div"),
            textPrimary = animColor(TextPrimaryDark, "t_tp"),
            textSecondary = animColor(TextSecondaryDark, "t_ts"),
            textTertiary = animColor(TextTertiaryDark, "t_tt"),
            accent = accent,
            accentSecondary = accentSec,
            accentContainer = accent.copy(alpha = 0.17f),
            onAccent = onAccent,
            profit = profit,
            profitContainer = profit.copy(alpha = 0.15f),
            loss = loss,
            lossContainer = loss.copy(alpha = 0.15f),
            warning = warning,
            warningContainer = warning.copy(alpha = 0.15f),
            info = info,
            infoContainer = info.copy(alpha = 0.15f),
            blurStrength = settings.blurIntensity,
            specularRims = settings.specularRims,
            ambientAurora = settings.ambientAurora,
            compactDensity = settings.compactDensity,
            tabularMono = settings.tabularMono,
            privacyBlurBalances = settings.privacyBlurBalances,
            hapticFeedback = settings.hapticFeedback,
            cornerScale = settings.cornerScale
        )
    } else {
        GlassPalette(
            isDark = false,
            canvasTop = animColor(LightCanvasTop, "t_ct"),
            canvasBottom = animColor(LightCanvasBottom, "t_cb"),
            aurora1 = animColor(LightAuroraPrimary, "t_a1"),
            aurora2 = animColor(LightAuroraSecondary, "t_a2"),
            aurora3 = animColor(LightAuroraTertiary, "t_a3"),
            glassSurface = animColor(Color(0xFFFFFFFF).copy(alpha = (0.72f + (0.24f * opacity)).coerceAtMost(0.96f)), "t_gs"),
            glassSurfaceElevated = animColor(Color(0xFFFFFFFF).copy(alpha = (0.84f + (0.14f * opacity)).coerceAtMost(0.99f)), "t_gse"),
            glassSurfaceSubtle = animColor(Color(0xFFF1F5FA).copy(alpha = (0.76f + (0.20f * opacity)).coerceAtMost(0.96f)), "t_gss"),
            glassNavBar = animColor(Color(0xFFFFFFFF).copy(alpha = (0.82f + (0.14f * opacity)).coerceAtMost(0.97f)), "t_gnb"),
            surfaceSolid = animColor(Color(0xFFFFFFFF), "t_ss"),
            surfaceInset = animColor(Color(0xFFF1F5FA), "t_si"),
            borderSubtle = animColor(Color(0xFF0F172A).copy(alpha = 0.09f), "t_bs"),
            trackBg = animColor(Color(0xFFE3EAF3), "t_trk"),
            scrim = animColor(Color(0xFF0B1320).copy(alpha = 0.36f), "t_scrim"),
            rimTopLeft = animColor(Color.White.copy(alpha = 0.96f), "t_rtl"),
            rimBottomRight = animColor(Color(0xFF0F172A).copy(alpha = 0.09f), "t_rbr"),
            divider = animColor(Color(0xFF0F172A).copy(alpha = 0.08f), "t_div"),
            textPrimary = animColor(TextPrimaryLight, "t_tp"),
            textSecondary = animColor(TextSecondaryLight, "t_ts"),
            textTertiary = animColor(TextTertiaryLight, "t_tt"),
            accent = accent,
            accentSecondary = accentSec,
            accentContainer = accent.copy(alpha = 0.12f),
            onAccent = onAccent,
            profit = profit,
            profitContainer = profit.copy(alpha = 0.12f),
            loss = loss,
            lossContainer = loss.copy(alpha = 0.12f),
            warning = warning,
            warningContainer = warning.copy(alpha = 0.12f),
            info = info,
            infoContainer = info.copy(alpha = 0.12f),
            blurStrength = settings.blurIntensity,
            specularRims = settings.specularRims,
            ambientAurora = settings.ambientAurora,
            compactDensity = settings.compactDensity,
            tabularMono = settings.tabularMono,
            privacyBlurBalances = settings.privacyBlurBalances,
            hapticFeedback = settings.hapticFeedback,
            cornerScale = settings.cornerScale
        )
    }

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.20f),
            onPrimaryContainer = TextPrimaryDark,
            secondary = accentSec,
            onSecondary = onAccent,
            background = DarkCanvasDeep,
            onBackground = TextPrimaryDark,
            surface = Color(0xFF12161F),
            onSurface = TextPrimaryDark,
            surfaceVariant = Color(0xFF1A1F2B),
            onSurfaceVariant = TextSecondaryDark,
            error = LossDark,
            outline = Color.White.copy(alpha = 0.10f)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = TextPrimaryLight,
            secondary = accentSec,
            onSecondary = onAccent,
            background = LightCanvasTop,
            onBackground = TextPrimaryLight,
            surface = Color.White,
            onSurface = TextPrimaryLight,
            surfaceVariant = Color(0xFFE3EAF3),
            onSurfaceVariant = TextSecondaryLight,
            error = LossLight,
            outline = Color(0xFF0F172A).copy(alpha = 0.12f)
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
