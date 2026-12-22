package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.security.BiometricHelper
import com.example.security.BiometricStatus
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LockGateScreen(
    pinLength: Int,
    biometricEnabled: Boolean,
    biometricStatus: BiometricStatus,
    failedAttempts: Int,
    lockoutUntilMillis: Long,
    onVerifyPin: (String) -> Boolean,
    onBiometricUnlocked: () -> Unit
) {
    val g = GlassTheme.colors
    val ctx = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val shakeX = remember { Animatable(0f) }

    val secondsLeft = ((lockoutUntilMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    val isLockedOut = secondsLeft > 0L

    LaunchedEffect(lockoutUntilMillis) {
        while (System.currentTimeMillis() < lockoutUntilMillis) {
            nowMillis = System.currentTimeMillis()
            delay(400L)
        }
        nowMillis = System.currentTimeMillis()
    }

    val launchBio: () -> Unit = {
        val act = ctx as? FragmentActivity
        if (act != null && biometricEnabled && biometricStatus == BiometricStatus.AVAILABLE) {
            BiometricHelper.promptUnlock(
                activity = act,
                onSuccess = onBiometricUnlocked,
                onError = { msg -> errorMsg = msg }
            )
        }
    }

    // Automatically trigger Biometric/Face prompt on launch if enabled
    LaunchedEffect(Unit) {
        if (biometricEnabled && biometricStatus == BiometricStatus.AVAILABLE && !isLockedOut) {
            delay(280)
            launchBio()
        }
    }

    fun triggerShake() {
        scope.launch {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeX.animateTo(target, tween(42))
            }
        }
    }

    fun pushDigit(d: String) {
        if (isLockedOut || pin.length >= pinLength) return
        if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = pin + d
        pin = next
        if (next.length == pinLength) {
            val ok = onVerifyPin(next)
            if (!ok) {
                if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                triggerShake()
                errorMsg = if (failedAttempts + 1 >= 5) {
                    "Too many attempts. Wait 30 seconds."
                } else {
                    "Incorrect PIN (${failedAttempts + 1}/5)"
                }
                pin = ""
            }
        }
    }

    LiquidGlassBackground(showHeroArtwork = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, g.rimTopLeft, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.glass_ledger_icon_1797927339822),
                        contentDescription = "Xtrade vault icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = g.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Xtrade Vault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = g.textPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isLockedOut) "Locked for ${secondsLeft}s" else "Enter your $pinLength-digit PIN to unlock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLockedOut) g.loss else g.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(28.dp))

                // Glass PIN Dots
                Row(
                    modifier = Modifier.offset { IntOffset(shakeX.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pinLength) { idx ->
                        val filled = idx < pin.length
                        val dotBg by animateColorAsState(
                            targetValue = if (filled) g.accent else g.surfaceInset,
                            animationSpec = tween(140),
                            label = "pin_dot_bg_$idx"
                        )
                        val dotBorder by animateColorAsState(
                            targetValue = if (filled) g.accent else g.borderSubtle,
                            animationSpec = tween(140),
                            label = "pin_dot_border_$idx"
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (filled) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                            label = "pin_dot_scale_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .scale(dotScale)
                                .clip(CircleShape)
                                .background(dotBg)
                                .border(width = 1.5.dp, color = dotBorder, shape = CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = g.loss
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        if (biometricEnabled && biometricStatus == BiometricStatus.AVAILABLE) {
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .testTag("biometric_unlock_button")
                                                    .clip(CircleShape)
                                                    .background(g.accentContainer)
                                                    .border(1.dp, g.accent.copy(alpha = 0.45f), CircleShape)
                                                    .clickable(
                                                        indication = ripple(),
                                                        interactionSource = remember { MutableInteractionSource() }
                                                    ) {
                                                        launchBio()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Fingerprint,
                                                    contentDescription = "Unlock with biometric or face recognition",
                                                    tint = g.accent,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.size(72.dp))
                                        }
                                    }
                                    "DEL" -> {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_backspace_button")
                                                .clip(CircleShape)
                                                .background(g.surfaceInset)
                                                .border(1.dp, g.borderSubtle, CircleShape)
                                                .clickable(enabled = pin.isNotEmpty()) {
                                                    if (g.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pin = pin.dropLast(1)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete digit",
                                                tint = if (pin.isNotEmpty()) g.textPrimary else g.textTertiary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_key_$key")
                                                .clip(CircleShape)
                                                .background(g.surfaceSolid)
                                                .border(1.dp, g.borderSubtle, CircleShape)
                                                .clickable(enabled = !isLockedOut) {
                                                    pushDigit(key)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = key,
                                                style = numericTextStyle(
                                                    MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium),
                                                    g.tabularMono
                                                ),
                                                color = if (isLockedOut) g.textTertiary else g.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
