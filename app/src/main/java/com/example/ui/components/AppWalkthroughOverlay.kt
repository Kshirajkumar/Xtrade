package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassTheme

private data class WalkthroughStep(
    val destination: AppDestination,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color?,
    val features: List<Pair<String, String>>,
    val tip: String
)

private val walkthroughSteps = listOf(
    WalkthroughStep(
        destination = AppDestination.JOURNAL,
        badge = "PAGE 1 · JOURNAL",
        title = "Your Multi-Account Trading Journal",
        subtitle = "Log every Forex, Gold & Index trade with rich context, chart screenshots, and account tags.",
        icon = Icons.Filled.Book,
        accentColor = null,
        features = listOf(
            "Hero Equity Card" to "Live combined or per-account equity, P&L sparkline, Win Rate, Profit Factor & Avg R.",
            "Account Switcher" to "Filter your log by All Accounts or a specific Live, Demo, Funded, or Prop Eval account.",
            "Log & MT4/MT5 Import" to "Add trades manually with HTF/Entry/Exit photos or import CSV/HTML statements instantly.",
            "Quick Theme & Privacy" to "Top bar toggles Light/Dark mode, hides dollar balances, and locks your vault."
        ),
        tip = "Tap any trade row to view fullscreen pinch-zoom charts, execution details, and AI review."
    ),
    WalkthroughStep(
        destination = AppDestination.ANALYTICS,
        badge = "PAGE 2 · ANALYTICS",
        title = "Pro Performance & Edge Analytics",
        subtitle = "Deep institutional stats updated in real time across time windows, directions, and accounts.",
        icon = Icons.Filled.Analytics,
        accentColor = Color(0xFF1E88FF),
        features = listOf(
            "Dual Filter Bars" to "Slice by Today, 7D, 30D, 3M, 1Y, All Time, Winners/Losers, Asset Class, and Account.",
            "Equity & Drawdown Curve" to "Switch between cumulative P&L ($) or R-Multiple and peak-to-trough drawdown.",
            "Interactive Calendar" to "Daily P&L heatmap with weekly totals — tap any day to inspect that day's trades.",
            "30-Row Stats Ledger" to "Best/Worst month, streaks, avg hold times (win vs loss), recovery factor & Sharpe ratio."
        ),
        tip = "Scroll down to uncover your Day × Hour Edge Matrix, R-Multiple histogram, and Playbook leaks."
    ),
    WalkthroughStep(
        destination = AppDestination.COACH,
        badge = "PAGE 3 · AI COACH",
        title = "Your Private BYO AI Trading Coach",
        subtitle = "Connect your own Gemini key, OpenRouter catalog, or Local LAN Ollama server — zero middlemen.",
        icon = Icons.Filled.AutoAwesome,
        accentColor = Color(0xFFA855F7),
        features = listOf(
            "Context-Aware Coaching" to "Toggle which stats, recent trades, mistakes, sessions & notes are shared per chat.",
            "Chart Vision Audits" to "Attach trade screenshots so AI critiques your entries, liquidity sweeps & SL placement.",
            "Live Model Discovery" to "Scan available Gemini, OpenRouter, or Local LAN models straight from the coach.",
            "Multi-Thread History" to "Keep separate threads for weekly reviews, playbook refinement, or psychology work."
        ),
        tip = "Keys are encrypted on-device with Android Keystore AES-256-GCM inside Settings."
    ),
    WalkthroughStep(
        destination = AppDestination.MORE,
        badge = "MORE MENU · EXTRA LABS",
        title = "Sessions, Tools & Backtesting",
        subtitle = "Tap More in the bottom dock to open the quick-launch mini card for extra trading workspaces.",
        icon = Icons.Filled.GridView,
        accentColor = Color(0xFFF59E0B),
        features = listOf(
            "Sessions & Guardrails" to "Live London, NY, Tokyo & Sydney session map, alarms & daily loss protection.",
            "Monte Carlo Simulator" to "Run 250 randomized equity paths from your win rate, R:R and risk percent.",
            "Pair & Pip Calculator" to "Calculate exact lot sizes and pip/point risk across FX, Gold & Indices.",
            "Backtesting Lab (Soon)" to "Preview historical candle replay, prop-challenge dry runs & multi-TF sync."
        ),
        tip = "Look for More in the floating dock whenever you need calculators or session timers."
    ),
    WalkthroughStep(
        destination = AppDestination.SETTINGS,
        badge = "PAGE 5 · SETTINGS & ACCOUNTS",
        title = "Accounts, Appearance & Vault",
        subtitle = "Customize every pixel, create multiple trading accounts, and back up everything encrypted.",
        icon = Icons.Filled.Settings,
        accentColor = Color(0xFF22C55E),
        features = listOf(
            "Trading Accounts Manager" to "Create, edit, color-code & delete Live, Demo, Funded or Prop accounts anytime.",
            "Theme Studio" to "Tune Light/Dark mode, 5 accent palettes, blur intensity, frost opacity, rims & density.",
            "PIN + Biometric Vault" to "Lock on launch/background with custom 4/6-digit PIN + fingerprint or face unlock.",
            "AES-256 .tgvault Backups" to "Export or restore trades, accounts, playbooks & chart images with a passphrase."
        ),
        tip = "You can replay this whole-app walkthrough anytime from Settings → Guided App Tour."
    ),
    WalkthroughStep(
        destination = AppDestination.JOURNAL,
        badge = "ALL SET · READY TO TRADE",
        title = "Create Your First Trading Account",
        subtitle = "You're ready to roll! Set up your first account now (takes 15 seconds) or jump straight into the journal.",
        icon = Icons.Filled.AccountBalanceWallet,
        accentColor = Color(0xFF38BDF8),
        features = listOf(
            "100% Local & Private" to "No cloud sign-in, no fake demo trades — your journal belongs strictly to you.",
            "Multi-Account Ready" to "Tag every new or imported trade to its exact broker or prop firm account.",
            "Revisit Anytime" to "Find the tour compass icon on Journal or 'Replay App Tour' inside Settings."
        ),
        tip = "Tap \"Set Up Account\" below to create your first Live, Demo, or Funded account."
    )
)

@Composable
fun AppWalkthroughOverlay(
    onNavigateTab: (AppDestination) -> Unit,
    onFinish: (openAccountsManager: Boolean) -> Unit
) {
    val g = GlassTheme.colors
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = walkthroughSteps[stepIndex]
    val isLast = stepIndex == walkthroughSteps.lastIndex
    val stepAccent by animateColorAsState(
        targetValue = step.accentColor ?: g.accent,
        animationSpec = tween(260),
        label = "walkthrough_accent"
    )

    val progress by animateFloatAsState(
        targetValue = (stepIndex + 1).toFloat() / walkthroughSteps.size,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "tour_progress"
    )

    // Live-navigate the real app behind the clean matte walkthrough sheet
    LaunchedEffect(stepIndex) {
        onNavigateTab(step.destination)
    }

    val cardShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(g.scrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("walkthrough_overlay")
    ) {
        // Top Step Counter & Skip button — crisp solid matte pills (no liquid glass sheen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = if (g.isDark) 6.dp else 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.25f)
                    )
                    .clip(CircleShape)
                    .background(g.surfaceSolid)
                    .border(1.dp, g.borderSubtle, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "STEP ${stepIndex + 1} OF ${walkthroughSteps.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = g.textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .shadow(
                        elevation = if (g.isDark) 6.dp else 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.25f)
                    )
                    .clip(CircleShape)
                    .background(g.surfaceSolid)
                    .border(1.dp, g.borderSubtle, CircleShape)
                    .clickable(role = Role.Button) { onFinish(false) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("walkthrough_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = g.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Skip Tour",
                        color = g.textPrimary,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        // Bottom Solid Matte Elevated Walkthrough Card (less liquid glass, maximum clarity)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .shadow(
                    elevation = if (g.isDark) 20.dp else 18.dp,
                    shape = cardShape,
                    ambientColor = Color.Black.copy(alpha = if (g.isDark) 0.55f else 0.20f),
                    spotColor = Color.Black.copy(alpha = if (g.isDark) 0.50f else 0.16f)
                )
                .clip(cardShape)
                .background(g.surfaceSolid, cardShape)
                .border(1.dp, g.borderSubtle, cardShape)
        ) {
            // Crisp top accent progress line flush inside card top edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(g.trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.5.dp)
                        .background(stepAccent)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                AnimatedContent(
                    targetState = stepIndex,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(200)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                            if (forward) it / 5 else -it / 5
                        }) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) {
                            if (forward) -it / 6 else it / 6
                        })
                    },
                    label = "tour_card_content"
                ) { idx ->
                    val s = walkthroughSteps[idx]
                    val col = s.accentColor ?: g.accent
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Header row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(col.copy(alpha = if (g.isDark) 0.16f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = s.icon,
                                    contentDescription = null,
                                    tint = col,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.75.sp,
                                        fontSize = 10.sp
                                    ),
                                    color = col
                                )
                                Text(
                                    text = s.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = g.textPrimary
                                )
                            }
                        }

                        Text(
                            text = s.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = g.textSecondary
                        )

                        // Clean solid grouped feature list with subtle hairline dividers (editorial matte feel)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(g.surfaceInset)
                                .border(0.75.dp, g.borderSubtle, RoundedCornerShape(14.dp))
                        ) {
                            s.features.forEachIndexed { fIdx, (heading, desc) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = col,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = heading,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = g.textPrimary
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp
                                            ),
                                            color = g.textSecondary
                                        )
                                    }
                                }
                                if (fIdx < s.features.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 38.dp),
                                        thickness = 0.6.dp,
                                        color = g.borderSubtle
                                    )
                                }
                            }
                        }

                        // Subtle Pro Tip row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(col.copy(alpha = if (g.isDark) 0.11f else 0.08f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = col,
                                modifier = Modifier.size(14.dp).padding(top = 1.dp)
                            )
                            Text(
                                text = s.tip,
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = if (g.isDark) g.textPrimary.copy(alpha = 0.90f) else g.textPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Animated page indicator dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(walkthroughSteps.size) { i ->
                        val active = i == stepIndex
                        val dotW by animateDpAsState(
                            targetValue = if (active) 20.dp else 6.dp,
                            animationSpec = tween(220),
                            label = "tour_dot_w_$i"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = dotW, height = 6.dp)
                                .clip(CircleShape)
                                .background(if (active) stepAccent else g.trackBg)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Clean Matte Action Buttons
                if (!isLast) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (stepIndex > 0) {
                            MatteWalkthroughButton(
                                text = "Back",
                                leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                                accent = stepAccent,
                                primary = false,
                                onClick = { stepIndex-- },
                                modifier = Modifier
                                    .weight(0.42f)
                                    .testTag("walkthrough_back_button")
                            )
                        }
                        MatteWalkthroughButton(
                            text = "Next Page",
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            accent = stepAccent,
                            primary = true,
                            onClick = { stepIndex++ },
                            modifier = Modifier
                                .weight(if (stepIndex > 0) 0.58f else 1f)
                                .testTag("walkthrough_next_button")
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MatteWalkthroughButton(
                            text = "Explore App",
                            accent = stepAccent,
                            primary = false,
                            onClick = { onFinish(false) },
                            modifier = Modifier
                                .weight(0.44f)
                                .testTag("walkthrough_done_button")
                        )
                        MatteWalkthroughButton(
                            text = "Set Up Account",
                            leadingIcon = Icons.Filled.AccountBalanceWallet,
                            accent = stepAccent,
                            primary = true,
                            onClick = { onFinish(true) },
                            modifier = Modifier
                                .weight(0.56f)
                                .testTag("walkthrough_setup_account_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatteWalkthroughButton(
    text: String,
    accent: Color,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val g = GlassTheme.colors
    val shape = RoundedCornerShape(13.dp)
    val bg = if (primary) accent else g.surfaceInset
    val fg = if (primary) contrastOn(accent) else g.textPrimary
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg, shape)
            .border(
                width = if (primary) 0.dp else 1.dp,
                color = if (primary) Color.Transparent else g.borderSubtle,
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
