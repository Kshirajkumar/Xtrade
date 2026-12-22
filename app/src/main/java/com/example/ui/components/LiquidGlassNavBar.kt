package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassTheme
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val pagerIndex: Int?
) {
    JOURNAL("journal", "Journal", Icons.Filled.Book, Icons.Outlined.Book, "nav_journal", 0),
    ANALYTICS("analytics", "Stats", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics", 1),
    COACH("coach", "Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach", 2),
    MORE("more", "More", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more", null),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings", 3);

    companion object {
        val pagerDestinations: List<AppDestination> = listOf(JOURNAL, ANALYTICS, COACH, SETTINGS)
    }
}

enum class MorePageDestination(
    val title: String,
    val subtitle: String,
    val badge: String?,
    val icon: ImageVector,
    val testTag: String
) {
    SESSIONS(
        title = "Sessions",
        subtitle = "Market hours, alarms & guardrails",
        badge = null,
        icon = Icons.Filled.Schedule,
        testTag = "more_item_sessions"
    ),
    TOOLS(
        title = "Tools",
        subtitle = "Monte Carlo & pip calculator",
        badge = "LIVE",
        icon = Icons.Filled.Build,
        testTag = "more_item_tools"
    ),
    BACKTESTING(
        title = "Backtesting",
        subtitle = "Bar-by-bar replay & simulation",
        badge = "SOON",
        icon = Icons.Filled.History,
        testTag = "more_item_backtesting"
    )
}

/**
 * Tactile iOS-grade icon button with spring compression and subtle frosted press wash.
 */
@Composable
fun XtradeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = GlassTheme.colors.textPrimary,
    active: Boolean = false
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "xtrade_icon_scale"
    )
    val bgAlpha = when {
        pressed -> if (g.isDark) 0.14f else 0.09f
        active -> if (g.isDark) 0.12f else 0.08f
        else -> 0f
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (active) g.accent.copy(alpha = bgAlpha) else g.textPrimary.copy(alpha = bgAlpha))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = 20.dp, color = g.accent.copy(alpha = 0.20f)),
                role = Role.Button
            ) {
                if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Unified top navigation bar shared across core pages and More sub-pages.
 */
@Composable
fun XtradeTopBar(
    title: String,
    subtitle: String,
    pinEnabled: Boolean,
    onStartWalkthrough: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val g = GlassTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onBack != null) {
                XtradeIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = g.textPrimary,
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = g.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            XtradeIconButton(
                icon = Icons.Filled.Explore,
                contentDescription = "Start interactive app tour",
                tint = g.accent,
                onClick = onStartWalkthrough,
                modifier = Modifier.testTag("start_walkthrough_button")
            )
            XtradeIconButton(
                icon = if (g.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = "Switch light or dark theme",
                tint = g.textPrimary,
                onClick = onToggleTheme,
                modifier = Modifier.testTag("toggle_theme_button")
            )
            XtradeIconButton(
                icon = if (g.privacyBlurBalances) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = "Toggle balance privacy mask",
                tint = if (g.privacyBlurBalances) g.accent else g.textPrimary,
                active = g.privacyBlurBalances,
                onClick = onTogglePrivacy,
                modifier = Modifier.testTag("toggle_privacy_button")
            )
            if (pinEnabled) {
                XtradeIconButton(
                    icon = Icons.Filled.Lock,
                    contentDescription = "Lock app vault now",
                    tint = g.textPrimary,
                    onClick = onLockNow,
                    modifier = Modifier.testTag("lock_now_button")
                )
            }
        }
    }
}

/**
 * Compact anchored Liquid Glass mini-card opened above the nav bar when tapping "More".
 */
@Composable
fun MoreNavMiniCard(
    visible: Boolean,
    onSelect: (MorePageDestination) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            ) { it / 3 } +
            scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(0.76f, 1f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
            ),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
            slideOutVertically { it / 4 } +
            scaleOut(targetScale = 0.94f, transformOrigin = TransformOrigin(0.76f, 1f)),
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(24.dp)
        val rim = Brush.linearGradient(
            colors = if (g.isDark) {
                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.16f))
            } else {
                listOf(Color.White.copy(alpha = 0.98f), Color(0xFF0F172A).copy(alpha = 0.08f), Color.White.copy(alpha = 0.86f))
            }
        )
        Column(
            modifier = Modifier
                .widthIn(min = 250.dp, max = 304.dp)
                .shadow(
                    elevation = if (g.isDark) 24.dp else 18.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.56f else 0.14f)
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = if (g.isDark) {
                            listOf(Color(0xFF1C2332).copy(alpha = 0.95f), Color(0xFF10141E).copy(alpha = 0.97f))
                        } else {
                            listOf(Color.White.copy(alpha = 0.96f), Color(0xFFF3F7FD).copy(alpha = 0.95f))
                        }
                    )
                )
                .border(1.dp, rim, shape)
                .padding(vertical = 6.dp)
                .testTag("more_nav_mini_card")
        ) {
            MorePageDestination.entries.forEachIndexed { idx, item ->
                val tint = when (item) {
                    MorePageDestination.SESSIONS -> g.accent
                    MorePageDestination.TOOLS -> g.profit
                    MorePageDestination.BACKTESTING -> g.info
                }
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.97f else 1f,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
                    label = "more_row_scale_$idx"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .scale(scale)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = tint.copy(alpha = 0.14f)),
                            role = Role.Button
                        ) {
                            if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onSelect(item)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag(item.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = if (g.isDark) 0.16f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textPrimary,
                                maxLines = 1
                            )
                            item.badge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = if (g.isDark) 0.18f else 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp
                                        ),
                                        color = tint
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = g.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = g.textTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (idx < MorePageDestination.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 59.dp, end = 12.dp),
                        thickness = 0.6.dp,
                        color = g.borderSubtle
                    )
                }
            }
        }
    }
}

/**
 * Apple iOS 26-inspired floating Liquid Glass dock with a real-time sliding & morphing
 * lens indicator synced to the 4-page HorizontalPager plus the "More" mini-card trigger.
 */
@Composable
fun FloatingLiquidGlassBottomBar(
    current: AppDestination,
    pagerPosition: Float = (current.pagerIndex ?: 0).toFloat(),
    moreHighlight: Boolean = false,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    val count = AppDestination.entries.size

    // Map 4 pager positions [0, 1, 2, 3] -> 5 dock slots [0, 1, 2, 4] skipping slot 3 (More)
    val clampedPager = pagerPosition.coerceIn(0f, 3f)
    val mappedSlot = if (clampedPager <= 2f) {
        clampedPager
    } else {
        2f + (clampedPager - 2f) * 2f
    }

    val targetSlot = if (moreHighlight) AppDestination.MORE.ordinal.toFloat() else mappedSlot
    val animatedMoreSlot by animateFloatAsState(
        targetValue = targetSlot,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "dock_more_slot"
    )
    // Use direct live pager tracking during swipes when More isn't active for zero latency
    val activeSlot = if (moreHighlight) animatedMoreSlot else mappedSlot
    val motionFraction = abs(activeSlot - activeSlot.roundToInt()) * 2f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShape = RoundedCornerShape(32.dp)
        val glassFill = Brush.verticalGradient(
            colors = if (g.isDark) {
                listOf(
                    Color(0xFF1A202D).copy(alpha = 0.72f),
                    Color(0xFF0E121B).copy(alpha = 0.84f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.82f),
                    Color(0xFFF3F7FD).copy(alpha = 0.74f)
                )
            }
        )
        val glassRim = Brush.linearGradient(
            colors = if (g.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.16f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color(0xFF0F172A).copy(alpha = 0.07f),
                    Color.White.copy(alpha = 0.86f)
                )
            },
            start = Offset.Zero,
            end = Offset(900f, 160f)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (g.isDark) 24.dp else 18.dp,
                    shape = barShape,
                    ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.58f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (g.isDark) 0.52f else 0.10f)
                )
                .clip(barShape)
                .background(glassFill, barShape)
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (g.isDark) 0.14f else 0.55f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.42f
                        ),
                        cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx())
                    )
                }
                .border(width = 1.dp, brush = glassRim, shape = barShape)
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidthPx = constraints.maxWidth.toFloat() / count
                val slotWidthDp = maxWidth / count
                val lensWidthDp = slotWidthDp * (1f + 0.08f * motionFraction)
                val lensOffsetXPx = (activeSlot * slotWidthPx) - ((slotWidthPx * 0.08f * motionFraction) / 2f)
                val lensShape = RoundedCornerShape(26.dp)

                // Sliding Liquid Glass Active Lens Pill
                Box(
                    modifier = Modifier
                        .offset { IntOffset(lensOffsetXPx.roundToInt(), 0) }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                        .clip(lensShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (g.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.19f),
                                        g.accent.copy(alpha = 0.18f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.96f),
                                        g.accent.copy(alpha = 0.10f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.85.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (g.isDark) 0.34f else 0.95f),
                                    g.accent.copy(alpha = if (g.isDark) 0.28f else 0.22f)
                                )
                            ),
                            shape = lensShape
                        )
                )

                // Interactive Tab Items
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppDestination.entries.forEachIndexed { idx, dest ->
                        val focus = (1f - abs(activeSlot - idx)).coerceIn(0f, 1f)
                        val selected = if (moreHighlight) dest == AppDestination.MORE else dest == current
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val itemScale by animateFloatAsState(
                            targetValue = when {
                                pressed -> 0.90f
                                selected -> 1.03f
                                else -> 0.96f
                            },
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                            label = "dock_tab_scale_$idx"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (focus > 0.45f) g.accent else g.textSecondary,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "dock_tab_tint_$idx"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .testTag(dest.testTag)
                                .scale(itemScale)
                                .clip(lensShape)
                                .clickable(
                                    role = Role.Tab,
                                    indication = null,
                                    interactionSource = interactionSource
                                ) {
                                    if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(dest)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (focus > 0.45f) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (focus > 0.45f) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 10.5.sp
                                    ),
                                    color = tint,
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
}

@Composable
fun LiquidGlassNavRail(
    current: AppDestination,
    moreHighlight: Boolean = false,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(84.dp)
            .background(g.glassNavBar)
            .border(width = 0.8.dp, color = g.borderSubtle)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppDestination.entries.forEach { dest ->
            val selected = if (moreHighlight) dest == AppDestination.MORE else dest == current
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.92f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "rail_scale_${dest.name}"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(dest.testTag)
                    .scale(scale)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) g.accentContainer else Color.Transparent)
                    .border(
                        width = if (selected) 0.75.dp else 0.dp,
                        color = if (selected) g.accent.copy(alpha = 0.30f) else Color.Transparent,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = ripple(color = g.accent.copy(alpha = 0.16f))
                    ) {
                        if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(dest)
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = if (selected) g.accent else g.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (selected) g.accent else g.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun GlassIconBadge(
    icon: ImageVector,
    tint: Color,
    size: Int = 38,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .border(0.75.dp, tint.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.50f).dp)
        )
    }
}
