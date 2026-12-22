package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MistakeTagEntity
import com.example.data.local.PlaybookEntity
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.GlassTheme

@Composable
fun SetupPinDialog(
    biometricAvailable: Boolean,
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var len by remember { mutableIntStateOf(4) }
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf(biometricAvailable) }
    var err by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(enabled = false) {}
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Set App PIN Lock", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close", tint = g.textPrimary) }
            }
            Spacer(Modifier.height(10.dp))
            LiquidGlassSegmentedControl(listOf(4, 6), len, { "$it Digits" }, { len = it; p1 = ""; p2 = ""; err = null })
            Spacer(Modifier.height(10.dp))
            GlassField("New PIN", p1, { if (it.length <= len && it.all(Char::isDigit)) p1 = it }, KeyboardType.NumberPassword, isPassword = true)
            Spacer(Modifier.height(8.dp))
            GlassField("Confirm PIN", p2, { if (it.length <= len && it.all(Char::isDigit)) p2 = it }, KeyboardType.NumberPassword, isPassword = true)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Fingerprint / Face Unlock", style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                LiquidGlassSwitch(bio, { bio = it }, enabled = biometricAvailable)
            }
            if (err != null) {
                Spacer(Modifier.height(6.dp))
                Text(err.orEmpty(), style = MaterialTheme.typography.labelLarge, color = g.loss)
            }
            Spacer(Modifier.height(14.dp))
            LiquidGlassButton(
                text = "Save Vault PIN",
                onClick = {
                    when {
                        p1.length != len -> err = "PIN must be $len digits"
                        p1 != p2 -> err = "PINs do not match"
                        else -> onSave(p1, bio)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PassphraseVaultDialog(
    isRestore: Boolean,
    onConfirm: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var pass by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(enabled = false) {}
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isRestore) "Decrypt & Restore Vault" else "Encrypt .tgvault Backup",
                    style = MaterialTheme.typography.titleLarge,
                    color = g.textPrimary
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close", tint = g.textPrimary) }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (isRestore) "Enter the passphrase used when creating this AES-256-GCM backup."
                else "Choose a strong passphrase (min 6 chars). All trades, notes, playbooks, alarms, and chart screenshots will be encrypted.",
                style = MaterialTheme.typography.bodySmall,
                color = g.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            GlassField("Vault Passphrase", pass, { pass = it; err = null }, KeyboardType.Password, isPassword = true)
            if (isRestore) {
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Replace existing local data", style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                    LiquidGlassSwitch(replaceExisting, { replaceExisting = it })
                }
            }
            if (err != null) {
                Spacer(Modifier.height(6.dp))
                Text(err.orEmpty(), style = MaterialTheme.typography.labelLarge, color = g.loss)
            }
            Spacer(Modifier.height(14.dp))
            LiquidGlassButton(
                text = if (isRestore) "Restore Encrypted Backup" else "Create Encrypted Backup",
                onClick = {
                    if (pass.length < 6) err = "Passphrase must be at least 6 characters"
                    else onConfirm(pass, replaceExisting)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PlaybooksAndMistakesDialog(
    playbooks: List<PlaybookEntity>,
    mistakes: List<MistakeTagEntity>,
    onSavePlaybook: (PlaybookEntity) -> Unit,
    onDeletePlaybook: (PlaybookEntity) -> Unit,
    onAddMistake: (String, String) -> Unit,
    onDeleteMistake: (MistakeTagEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var tab by remember { mutableStateOf("Playbooks") }
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onDismiss() }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .height(520.dp)
                .clickable(enabled = false) {}
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Playbooks & Mistake Tags", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close", tint = g.textPrimary) }
            }
            Spacer(Modifier.height(8.dp))
            LiquidGlassSegmentedControl(listOf("Playbooks", "Mistakes"), tab, { it }, { tab = it })
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassField(
                    label = if (tab == "Playbooks") "New Playbook Name" else "New Mistake Tag",
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            if (tab == "Playbooks") {
                                onSavePlaybook(PlaybookEntity(name = newName.trim(), description = newDesc.trim()))
                                newDesc = ""
                            } else {
                                onAddMistake(newName.trim(), "Execution")
                            }
                            newName = ""
                        }
                    }
                ) {
                    Icon(Icons.Filled.Add, "Add item", tint = g.accent)
                }
            }
            if (tab == "Playbooks") {
                Spacer(Modifier.height(6.dp))
                GlassField("Short strategy rule summary", newDesc, { newDesc = it })
            }
            Spacer(Modifier.height(10.dp))

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == "Playbooks") {
                    items(playbooks, key = { it.id }) { pb ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(g.glassSurfaceSubtle)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pb.name, style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                                if (pb.description.isNotBlank()) {
                                    Text(pb.description, style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                                }
                            }
                            IconButton(onClick = { onDeletePlaybook(pb) }) {
                                Icon(Icons.Filled.Delete, "Delete playbook", tint = g.loss)
                            }
                        }
                    }
                } else {
                    items(mistakes, key = { it.id }) { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(g.glassSurfaceSubtle)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(m.label, style = MaterialTheme.typography.bodyMedium, color = g.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteMistake(m) }) {
                                Icon(Icons.Filled.Delete, "Delete mistake tag", tint = g.loss)
                            }
                        }
                    }
                }
            }
        }
    }
}
