package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.filled.Fingerprint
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TradingDefaults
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
    onSaveTradingDefaults: (TradingDefaults) -> Unit,
    onSetupPin: (pin: String, enableBiometric: Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val g = GlassTheme.colors
    var step by remember { mutableIntStateOf(0) }

    var balanceStr by remember { mutableStateOf("10000") }
    var currency by remember { mutableStateOf("USD") }
    var riskPctStr by remember { mutableStateOf("1.0") }
    var maxDailyLossStr by remember { mutableStateOf("300") }
    var maxTradesStr by remember { mutableStateOf("4") }

    var enablePin by remember { mutableStateOf(true) }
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
                        contentDescription = "GlassLedger logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, g.rimTopLeft, RoundedCornerShape(18.dp))
                    )
                    Column {
                        Text(
                            text = "GlassLedger",
                            style = MaterialTheme.typography.displayMedium,
                            color = g.textPrimary
                        )
                        Text(
                            text = "100% Local · Forex, Gold & Indices",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.accent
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

                AnimatedContent(targetState = step, label = "onboard_step") { currentStep ->
                    if (currentStep == 0) {
                        LiquidGlassCard(elevated = true) {
                            Text(
                                text = "Step 1 · Account Baseline",
                                style = MaterialTheme.typography.titleLarge,
                                color = g.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Powers drawdown %, expectancy, and daily risk guardrail alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "Base Currency",
                                style = MaterialTheme.typography.labelLarge,
                                color = g.textSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            LiquidGlassSegmentedControl(
                                options = listOf("USD", "EUR", "GBP", "INR"),
                                selectedOption = currency,
                                labelProvider = { it },
                                onSelect = { currency = it }
                            )

                            Spacer(Modifier.height(14.dp))
                            GlassField("Starting Balance", balanceStr, { balanceStr = it }, KeyboardType.Decimal)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassField("Default Risk %", riskPctStr, { riskPctStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                                GlassField("Max Trades/Day", maxTradesStr, { maxTradesStr = it }, KeyboardType.Number, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassField("Max Daily Loss ($currency)", maxDailyLossStr, { maxDailyLossStr = it }, KeyboardType.Decimal)

                            Spacer(Modifier.height(20.dp))
                            LiquidGlassButton(
                                text = "Continue to Security",
                                leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = {
                                    onSaveTradingDefaults(
                                        TradingDefaults(
                                            startingBalance = balanceStr.toDoubleOrNull()?.coerceAtLeast(100.0) ?: 10000.0,
                                            baseCurrency = currency,
                                            defaultRiskPercent = riskPctStr.toDoubleOrNull()?.coerceIn(0.1, 25.0) ?: 1.0,
                                            maxDailyLossAmount = maxDailyLossStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 300.0,
                                            maxTradesPerDay = maxTradesStr.toIntOrNull()?.coerceIn(1, 100) ?: 4
                                        )
                                    )
                                    step = 1
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_next_button")
                            )
                        }
                    } else {
                        LiquidGlassCard(elevated = true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Security, null, tint = g.accent, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Step 2 · App Vault Lock",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = g.textPrimary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Protect your journal with a separate PIN plus phone fingerprint/face unlock on every launch.",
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
                                    modifier = Modifier.weight(0.4f)
                                )
                                LiquidGlassButton(
                                    text = "Enter GlassLedger",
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
                                        .weight(0.6f)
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
