package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.TradeImageEntity
import com.example.data.local.TradeWithImages
import com.example.data.model.ForexSession
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.io.File

@Composable
fun TradeDetailScreen(
    twi: TradeWithImages,
    currency: String,
    timezone: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAskAi: (String, String?) -> Unit
) {
    val g = GlassTheme.colors
    val t = twi.trade
    val isLong = t.direction == "LONG"
    val pnlColor = if (t.netPnl >= 0) g.profit else g.loss

    var confirmDelete by remember { mutableStateOf(false) }
    var lightboxImage by remember { mutableStateOf<TradeImageEntity?>(null) }

    LiquidGlassBackground(showHeroArtwork = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = g.textPrimary)
                }
                Text(
                    text = t.instrument,
                    style = MaterialTheme.typography.titleLarge,
                    color = g.textPrimary
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_trade_button")) {
                        Icon(Icons.Filled.Edit, "Edit trade", tint = g.textPrimary)
                    }
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("delete_trade_button")) {
                        Icon(Icons.Filled.Delete, "Delete trade", tint = g.loss)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Result Card
                LiquidGlassCard(elevated = true, accentTint = pnlColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallGlassChip(if (isLong) "BUY / LONG" else "SELL / SHORT", if (isLong) g.profit else g.loss)
                                SmallGlassChip(
                                    runCatching { ForexSession.valueOf(t.session).shortLabel }.getOrDefault(t.session),
                                    g.accent
                                )
                                SmallGlassChip(t.timeframe, g.textSecondary)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = Formatters.money(t.netPnl, currency, signed = true, masked = g.privacyBlurBalances),
                                style = numericTextStyle(MaterialTheme.typography.displayMedium, g.tabularMono),
                                color = pnlColor
                            )
                            Text(
                                text = Formatters.dateTime(t.entryTimeMillis, timezone),
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("R-Multiple", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                            Text(
                                text = Formatters.rMultiple(t.rMultiple),
                                style = numericTextStyle(MaterialTheme.typography.headlineMedium, g.tabularMono),
                                color = pnlColor
                            )
                            if (t.pipsOrPoints != null) {
                                Text(
                                    text = "${"%.1f".format(t.pipsOrPoints)} pts/pips",
                                    style = numericTextStyle(MaterialTheme.typography.labelMedium, g.tabularMono),
                                    color = g.textSecondary
                                )
                            }
                        }
                    }
                }

                // Multi-Image Gallery
                if (twi.images.isNotEmpty()) {
                    LiquidGlassCard {
                        Text(
                            text = "Chart Screenshots (${twi.images.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = g.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            twi.images.forEach { img ->
                                Box(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .height(145.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, g.divider, RoundedCornerShape(16.dp))
                                        .clickable { lightboxImage = img }
                                ) {
                                    AsyncImage(
                                        model = File(img.localPath),
                                        contentDescription = img.phaseTag,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(img.phaseTag, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                // Execution Grid
                LiquidGlassCard {
                    Text("Execution Details", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    DetailRow("Entry Price", t.entryPrice.toString())
                    DetailRow("Exit Price", t.exitPrice?.toString() ?: "—")
                    DetailRow("Stop Loss", t.stopLoss?.toString() ?: "—")
                    DetailRow("Take Profit", t.takeProfit?.toString() ?: "—")
                    DetailRow("Lot Size", t.lotSize.toString())
                    DetailRow("Gross P&L", Formatters.money(t.grossPnl, currency, signed = true, masked = g.privacyBlurBalances))
                    DetailRow("Commission / Swap", "${Formatters.money(t.commission, currency, masked = g.privacyBlurBalances)} / ${Formatters.money(t.swap, currency, masked = g.privacyBlurBalances)}")
                    if (!t.ticketId.isNullOrBlank()) {
                        DetailRow("Broker Ticket", t.ticketId)
                    }
                }

                // Psychology & Notes
                LiquidGlassCard {
                    Text("Psychology & Review", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    DetailRow("Playbook", t.playbookName.ifBlank { "Untagged" })
                    DetailRow("Pre → Post Emotion", "${t.preEmotion} → ${t.postEmotion}")
                    DetailRow("Rule Adherence", "${t.ruleAdherenceScore}%")
                    if (t.mistakeTagsCsv.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Mistakes Tagged", style = MaterialTheme.typography.labelMedium, color = g.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            t.mistakeTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { m ->
                                SmallGlassChip(m, g.warning)
                            }
                        }
                    }
                    if (t.notes.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Journal Notes", style = MaterialTheme.typography.labelMedium, color = g.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(t.notes, style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                    }
                }

                // AI Coach Shortcut
                LiquidGlassButton(
                    text = if (twi.images.isNotEmpty()) "Analyze Trade & Chart with AI Coach" else "Ask AI Coach to Review This Trade",
                    leadingIcon = Icons.Filled.AutoAwesome,
                    onClick = {
                        val prompt = "Review my ${t.instrument} ${t.direction} trade (${t.session}, lot ${t.lotSize}, " +
                            "entry ${t.entryPrice}, SL ${t.stopLoss ?: "none"}, exit ${t.exitPrice ?: "n/a"}, " +
                            "Net PnL ${t.netPnl}, R=${Formatters.rMultiple(t.rMultiple)}, " +
                            "playbook '${t.playbookName.ifBlank { "Untagged" }}', emotion ${t.preEmotion}->${t.postEmotion}, " +
                            "mistakes: '${t.mistakeTagsCsv.ifBlank { "none" }}', adherence ${t.ruleAdherenceScore}%). " +
                            "Notes: ${t.notes.ifBlank { "none" }}. Give me 3 sharp critiques and 1 exact improvement rule."
                        onAskAi(prompt, twi.images.firstOrNull()?.localPath)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))
            }
        }

        // Pinch-Zoom Fullscreen Lightbox
        lightboxImage?.let { img ->
            var scale by remember { mutableFloatStateOf(1f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                        }
                    }
            ) {
                AsyncImage(
                    model = File(img.localPath),
                    contentDescription = img.phaseTag,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                )
                IconButton(
                    onClick = { lightboxImage = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Filled.Close, "Close fullscreen image", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("${img.phaseTag} · Pinch to zoom", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete ${t.instrument} Trade?") },
                text = { Text("This permanently removes the trade record and all attached chart screenshots from your local vault.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete() }) {
                        Text("Delete", color = g.loss)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val g = GlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), g.tabularMono),
            color = g.textPrimary
        )
    }
}
