package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidGlassBackground(
    showHeroArtwork: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val g = GlassTheme.colors
    val infinite = rememberInfiniteTransition(label = "aurora")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(g.canvasTop, g.canvasBottom))
            )
    ) {
        if (showHeroArtwork) {
            Image(
                painter = painterResource(
                    id = if (g.isDark) R.drawable.img_glass_hero_1797927340181
                    else R.drawable.img_glass_hero_light_1797927357559
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (g.isDark) 0.28f else 0.48f)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && g.blurStrength > 0.05f) {
                            Modifier.blur((g.blurStrength * 12f).dp)
                        } else {
                            Modifier
                        }
                    )
            )
        }

        if (g.ambientAurora) {
            // Radial gradients already soften cleanly to transparent; avoid heavy full-screen
            // RenderEffect blur passes every frame on software/streaming renderers.
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val w = size.width
                val h = size.height
                val orbAlpha = if (g.isDark) 0.55f else 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(g.aurora1.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(
                            x = w * (0.18f + 0.10f * cos(phase)),
                            y = h * (0.14f + 0.05f * sin(phase))
                        ),
                        radius = w * 0.72f
                    ),
                    center = Offset(
                        x = w * (0.18f + 0.10f * cos(phase)),
                        y = h * (0.14f + 0.05f * sin(phase))
                    ),
                    radius = w * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(g.aurora2.copy(alpha = orbAlpha * 0.85f), Color.Transparent),
                        center = Offset(
                            x = w * (0.86f - 0.12f * sin(phase)),
                            y = h * (0.42f + 0.08f * cos(phase))
                        ),
                        radius = w * 0.68f
                    ),
                    center = Offset(
                        x = w * (0.86f - 0.12f * sin(phase)),
                        y = h * (0.42f + 0.08f * cos(phase))
                    ),
                    radius = w * 0.68f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(g.aurora3.copy(alpha = orbAlpha * 0.75f), Color.Transparent),
                        center = Offset(
                            x = w * (0.35f + 0.14f * sin(phase * 0.7f)),
                            y = h * (0.86f - 0.06f * cos(phase))
                        ),
                        radius = w * 0.74f
                    ),
                    center = Offset(
                        x = w * (0.35f + 0.14f * sin(phase * 0.7f)),
                        y = h * (0.86f - 0.06f * cos(phase))
                    ),
                    radius = w * 0.74f
                )
            }
        }

        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
        label = "glass_press"
    )

    val scaledRadius = (cornerRadius.value * g.cornerScale).coerceIn(10f, 34f).dp
    val shape: Shape = RoundedCornerShape(scaledRadius)
    val baseFill = if (elevated) g.glassSurfaceElevated else g.glassSurface
    val finalPadding = contentPadding ?: if (g.compactDensity) {
        PaddingValues(12.dp)
    } else {
        PaddingValues(16.dp)
    }

    val surfaceBrush = if (accentTint != null) {
        Brush.linearGradient(
            colors = listOf(
                accentTint.copy(alpha = if (g.isDark) 0.22f else 0.18f),
                baseFill
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                baseFill.copy(alpha = (baseFill.alpha + if (g.isDark) 0.05f else 0.08f).coerceAtMost(0.95f)),
                baseFill
            ),
            start = Offset.Zero,
            end = Offset(0f, 500f)
        )
    }

    val borderBrush = if (g.specularRims) {
        Brush.linearGradient(
            colors = listOf(
                g.rimTopLeft,
                g.rimTopLeft.copy(alpha = g.rimTopLeft.alpha * 0.22f),
                g.rimBottomRight
            ),
            start = Offset.Zero,
            end = Offset(500f, 500f)
        )
    } else {
        Brush.linearGradient(listOf(g.divider, g.divider))
    }

    val clickableMod = if (onClick != null) {
        Modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = g.accent.copy(alpha = 0.22f)),
                role = Role.Button
            ) {
                if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(
                if (!g.isDark) {
                    Modifier.shadow(
                        elevation = if (elevated) 10.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color(0xFF0F172A).copy(alpha = 0.10f),
                        spotColor = Color(0xFF0F172A).copy(alpha = 0.08f)
                    )
                } else {
                    Modifier
                }
            )
            .then(clickableMod)
            .background(surfaceBrush, shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .drawBehind {
                if (g.specularRims) {
                    // Subtle iOS glass top specular sheen line
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (g.isDark) 0.10f else 0.35f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.28f
                        ),
                        cornerRadius = CornerRadius(scaledRadius.toPx(), scaledRadius.toPx())
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(finalPadding),
            content = content
        )
    }
}

@Composable
fun LiquidGlassPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    tintColor: Color? = null
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val activeColor = tintColor ?: g.accent
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = if (g.isDark) 0.22f else 0.14f) else g.glassSurfaceSubtle,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_bg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = 0.65f) else g.divider,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_border"
    )
    val textCol = if (selected) (if (g.isDark) Color.White else activeColor) else g.textSecondary

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(1.dp, borderCol, CircleShape)
            .clickable(
                role = Role.Tab,
                onClick = {
                    if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textCol,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = textCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> g.divider
            checked -> g.accent
            g.isDark -> Color.White.copy(alpha = 0.16f)
            else -> Color(0xFF0F172A).copy(alpha = 0.15f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "switch_thumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(32.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = 0.75.dp,
                    color = if (checked) Color.White.copy(alpha = 0.40f) else g.rimTopLeft.copy(alpha = 0.25f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    tintColor: Color? = null
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btn_scale"
    )
    val baseAccent = tintColor ?: g.accent
    val shape = RoundedCornerShape(18.dp)

    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(g.divider, g.divider))
        primary -> Brush.linearGradient(
            listOf(baseAccent, g.accentSecondary)
        )
        else -> Brush.linearGradient(listOf(g.glassSurfaceElevated, g.glassSurface))
    }
    val textColor = when {
        !enabled -> g.textTertiary
        primary -> Color.White
        else -> g.textPrimary
    }

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgBrush, shape)
            .border(
                width = 1.dp,
                color = if (primary) Color.White.copy(alpha = 0.35f) else g.rimTopLeft.copy(alpha = 0.4f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                role = Role.Button
            ) {
                if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun <T> LiquidGlassSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(g.glassSurfaceSubtle)
            .border(1.dp, g.divider, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    if (g.isDark) Color.White.copy(alpha = 0.16f) else Color.White
                } else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "seg_bg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (selected && !g.isDark) Modifier.shadow(2.dp, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .background(bg)
                    .clickable(role = Role.Tab) {
                        if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) g.textPrimary else g.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val g = GlassTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = g.textPrimary
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}
