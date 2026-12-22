package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.BiometricStatus
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.GlassTheme

@Composable
fun OnboardingScreen(
    biometricStatus: BiometricStatus,
    onSetupPin: (pin: String, enableBiometric: Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val g = GlassTheme.colors
    var step by remember { mutableIntStateOf(0) }

    var enablePin by remember { mutableStateOf(false) }
    var pinLen by remember { mutableIntStateOf(4) }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var enableBio by remember { mutableStateOf(biometricStatus == BiometricStatus.AVAILABLE) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LiquidGlassBackground(showHeroArtwork = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Glass Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.glass_ledger_icon_1797927339822),
                        contentDescription = "Xtrade logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, g.rimTopLeft, RoundedCornerShape(18.dp))
                    )
                    Column {
                        Text(
                            text = "Xtrade",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = g.textPrimary
                        )
                        Text(
                            text = "Private Trading Journal · Forex, Gold & Indices",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    }
                }

                // Step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(2) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (idx <= step) g.accent else g.divider)
                        )
                    }
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) {
                            if (forward) it / 4 else -it / 4
                        }) togetherWith (fadeOut(tween(160)) + slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                            if (forward) -it / 4 else it / 4
                        })
                    },
                    label = "onboard_step"
                ) { currentStep ->
                    if (currentStep == 0) {
                        LiquidGlassCard(elevated = true, cornerRadius = 26.dp) {
                            Text(
                                text = "Private Trading Workspace",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = g.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Everything stays on your device with no pre-filled balances. Create your own Live, Demo, Funded, or Prop accounts anytime inside the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                            Spacer(Modifier.height(16.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                WelcomeFeatureRow(
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    tint = Color(0xFF1E88FF),
                                    title = "Multi-Account Journal",
                                    desc = "Set up multiple accounts and tag every trade & MT4/MT5 import to its exact account."
                                )
                                WelcomeFeatureRow(
                                    icon = Icons.Filled.Analytics,
                                    tint = Color(0xFF22C55E),
                                    title = "Deep Performance Analytics",
                                    desc = "Equity curve, drawdown, daily calendar heatmap, and 30+ pro trading metrics."
                                )
                                WelcomeFeatureRow(
                                    icon = Icons.Filled.AutoAwesome,
                                    tint = Color(0xFFA855F7),
                                    title = "BYO AI Performance Coach",
                                    desc = "Use your own Gemini, OpenRouter, or Local LAN key with chart screenshot audits."
                                )
                                WelcomeFeatureRow(
                                    icon = Icons.Filled.Schedule,
                                    tint = Color(0xFFF59E0B),
                                    title = "Forex Sessions & Risk Alerts",
                                    desc = "DST-aware London, NY, Tokyo & Sydney clocks plus daily loss guardrail nudges."
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(g.accent.copy(alpha = 0.12f))
                                    .border(0.75.dp, g.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Explore, null, tint = g.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "A quick interactive walkthrough will show you every page right after setup.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = g.accent
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))
                            LiquidGlassButton(
                                text = "Continue to Vault Lock",
                                leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = { step = 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_next_button")
                            )
                        }
                    } else {
                        LiquidGlassCard(elevated = true, cornerRadius = 26.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Security, null, tint = g.accent, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Optional App Vault Lock",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = g.textPrimary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Protect your journal with a separate PIN plus phone fingerprint/face unlock on every launch. You can also turn this on later in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Enable App PIN Lock", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                                LiquidGlassSwitch(checked = enablePin, onCheckedChange = { enablePin = it })
                            }

                            if (enablePin) {
                                Spacer(Modifier.height(12.dp))
                                LiquidGlassSegmentedControl(
                                    options = listOf(4, 6),
                                    selectedOption = pinLen,
                                    labelProvider = { "$it-Digit PIN" },
                                    onSelect = {
                                        pinLen = it
                                        pinInput = ""
                                        pinConfirm = ""
                                        pinError = null
                                    }
                                )
                                Spacer(Modifier.height(12.dp))
                                GlassField(
                                    label = "Create $pinLen-Digit PIN",
                                    value = pinInput,
                                    onValueChange = { v -> if (v.length <= pinLen && v.all(Char::isDigit)) pinInput = v },
                                    keyboardType = KeyboardType.NumberPassword,
                                    isPassword = true
                                )
                                Spacer(Modifier.height(10.dp))
                                GlassField(
                                    label = "Confirm PIN",
                                    value = pinConfirm,
                                    onValueChange = { v -> if (v.length <= pinLen && v.all(Char::isDigit)) pinConfirm = v },
                                    keyboardType = KeyboardType.NumberPassword,
                                    isPassword = true
                                )

                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Fingerprint, null, tint = g.accent, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Fingerprint / Face Unlock", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                                            Text(
                                                text = when (biometricStatus) {
                                                    BiometricStatus.AVAILABLE -> "Ready on this device"
                                                    BiometricStatus.NOT_ENROLLED -> "Enroll in phone Settings first"
                                                    BiometricStatus.UNAVAILABLE -> "Biometrics unavailable"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = g.textSecondary
                                            )
                                        }
                                    }
                                    LiquidGlassSwitch(
                                        checked = enableBio,
                                        onCheckedChange = { enableBio = it },
                                        enabled = biometricStatus == BiometricStatus.AVAILABLE
                                    )
                                }

                                if (pinError != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(pinError.orEmpty(), style = MaterialTheme.typography.labelLarge, color = g.loss)
                                }
                            }

                            Spacer(Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidGlassButton(
                                    text = "Back",
                                    primary = false,
                                    onClick = { step = 0 },
                                    modifier = Modifier.weight(0.38f)
                                )
                                LiquidGlassButton(
                                    text = "Start Exploring",
                                    leadingIcon = Icons.Filled.Explore,
                                    onClick = {
                                        if (enablePin) {
                                            when {
                                                pinInput.length != pinLen -> pinError = "Enter a $pinLen-digit PIN"
                                                pinInput != pinConfirm -> pinError = "PINs do not match"
                                                else -> {
                                                    onSetupPin(pinInput, enableBio)
                                                    onFinish()
                                                }
                                            }
                                        } else {
                                            onFinish()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .testTag("onboarding_finish_button")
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
private fun WelcomeFeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    desc: String
) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(g.glassSurfaceSubtle)
            .border(0.7.dp, g.divider, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = g.textPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
        }
    }
}

@Composable
fun GlassField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    placeholder: String? = null
) {
    val g = GlassTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = placeholder?.let { { Text(it, color = g.textTertiary) } },
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = g.accent,
            unfocusedBorderColor = g.divider,
            focusedLabelColor = g.accent,
            unfocusedLabelColor = g.textSecondary,
            focusedTextColor = g.textPrimary,
            unfocusedTextColor = g.textPrimary,
            cursorColor = g.accent,
            focusedContainerColor = g.glassSurfaceSubtle,
            unfocusedContainerColor = g.glassSurfaceSubtle
        ),
        modifier = modifier.fillMaxWidth()
    )
}
