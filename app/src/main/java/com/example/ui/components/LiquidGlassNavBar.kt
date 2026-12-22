package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassTheme

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    JOURNAL("journal", "Journal", Icons.Filled.Book, Icons.Outlined.Book, "nav_journal"),
    ANALYTICS("analytics", "Stats", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
    COACH("coach", "Coach", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_coach"),
    SESSIONS("sessions", "Sessions", Icons.Filled.Schedule, Icons.Outlined.Schedule, "nav_sessions"),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun FloatingLiquidGlassBottomBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShape = RoundedCornerShape(30.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (g.isDark) 18.dp else 16.dp,
                    shape = barShape,
                    ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.50f else 0.10f),
                    spotColor = Color.Black.copy(alpha = if (g.isDark) 0.45f else 0.10f)
                )
                .clip(barShape)
                .background(g.glassNavBar, barShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(g.rimTopLeft, g.divider, g.rimBottomRight),
                        start = Offset.Zero,
                        end = Offset(800f, 120f)
                    ),
                    shape = barShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestination.entries.forEach { dest ->
                val selected = dest == current
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                    label = "tab_scale"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        g.accent.copy(alpha = if (g.isDark) 0.20f else 0.12f)
                    } else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_pill"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) g.accent else g.textSecondary,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_tint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(dest.testTag)
                        .scale(scale)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillBg)
                        .border(
                            width = if (selected) 0.75.dp else 0.dp,
                            color = if (selected) g.accent.copy(alpha = 0.35f) else Color.Transparent,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable(
                            role = Role.Tab,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(dest)
                        }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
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

@Composable
fun LiquidGlassNavRail(
    current: AppDestination,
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
            .border(width = 1.dp, color = g.divider)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppDestination.entries.forEach { dest ->
            val selected = dest == current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(dest.testTag)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) g.accent.copy(alpha = 0.20f) else Color.Transparent)
                    .clickable(role = Role.Tab) {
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
                        style = MaterialTheme.typography.labelSmall,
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
            .background(tint.copy(alpha = 0.16f))
            .border(0.75.dp, tint.copy(alpha = 0.32f), CircleShape),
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
