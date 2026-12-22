package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.TradeEntity
import com.example.domain.ImportParseResult
import com.example.domain.ParsedImportRow
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun TradeImportScreen(
    accounts: List<AccountEntity>,
    currency: String,
    timezone: String,
    onParseFile: suspend (Uri) -> Result<ImportParseResult>,
    onCommitImport: (List<TradeEntity>, (Int) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var detectedFormat by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var targetAccountId by remember {
        mutableStateOf(accounts.firstOrNull { it.isDefault }?.id ?: accounts.firstOrNull()?.id)
    }
    val rows = remember { mutableStateListOf<ParsedImportRow>() }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isLoading = true
            errorMsg = null
            rows.clear()
            val res = onParseFile(uri)
            res.onSuccess { parsed ->
                detectedFormat = parsed.detectedFormat
                rows.addAll(parsed.rows)
                if (parsed.rows.isEmpty()) {
                    errorMsg = "No valid closed trades detected in that file. Export MT4/MT5 History as HTML or CSV with Symbol, Type, Lots, Entry, and Profit columns."
                }
            }.onFailure { err ->
                errorMsg = err.localizedMessage ?: "Failed to parse file."
            }
            isLoading = false
        }
    }

    val selectedCount = rows.count { it.selected }
    val duplicateCount = rows.count { it.isDuplicate }

    LiquidGlassBackground(showHeroArtwork = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Close importer", tint = g.textPrimary)
                }
                Text("Import MT4 / MT5 / CSV", style = MaterialTheme.typography.titleLarge, color = g.textPrimary)
                Spacer(Modifier.padding(24.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LiquidGlassCard(elevated = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassIconBadge(Icons.Filled.FileUpload, g.accent, size = 44)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Select Statement File", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                                Text(
                                    "Supports MT4/MT5 HTML reports (.htm/.html) and CSV/TSV trade exports with automatic duplicate ticket checks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = g.textSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        LiquidGlassButton(
                            text = if (rows.isEmpty()) "Choose Statement File" else "Pick Different File",
                            leadingIcon = Icons.Filled.FileUpload,
                            onClick = {
                                filePicker.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_import_file_button")
                        )
                        if (accounts.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            Text("Assign Imported Trades to Account", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiquidGlassPill("Unassigned", targetAccountId == null, { targetAccountId = null })
                                accounts.forEach { acc ->
                                    LiquidGlassPill(
                                        label = acc.name,
                                        selected = targetAccountId == acc.id,
                                        onClick = { targetAccountId = acc.id },
                                        tintColor = accountColorForIndex(acc.colorIndex)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        LiquidGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = g.accent)
                                Spacer(Modifier.padding(8.dp))
                                Text("Parsing trade history…", color = g.textPrimary)
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    item {
                        LiquidGlassCard(accentTint = g.loss) {
                            Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = g.loss)
                        }
                    }
                }

                if (rows.isNotEmpty()) {
                    item {
                        LiquidGlassCard(accentTint = g.accent) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = detectedFormat ?: "Parsed Statement",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = g.accent
                                    )
                                    Text(
                                        text = "${rows.size} trades found · $duplicateCount duplicates skipped by default",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = g.textSecondary
                                    )
                                }
                                Text(
                                    text = "$selectedCount selected",
                                    style = numericTextStyle(MaterialTheme.typography.labelLarge, g.tabularMono),
                                    color = g.textPrimary
                                )
                            }
                        }
                    }

                    itemsIndexed(rows, key = { _, r -> r.tempId }) { idx, row ->
                        val t = row.trade
                        val pnlCol = if (t.netPnl >= 0) g.profit else g.loss
                        LiquidGlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = row.selected,
                                    onCheckedChange = { checked ->
                                        rows[idx] = row.copy(selected = checked)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = g.accent)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(t.instrument, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = g.textPrimary)
                                        SmallGlassChip(if (t.direction == "LONG") "BUY" else "SELL", if (t.direction == "LONG") g.profit else g.loss)
                                        if (row.isDuplicate) SmallGlassChip("DUPLICATE", g.warning)
                                    }
                                    Text(
                                        "${Formatters.dateTime(t.entryTimeMillis, timezone)} · ${t.lotSize}l · #${t.ticketId ?: "—"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = g.textSecondary
                                    )
                                }
                                Text(
                                    text = Formatters.money(t.netPnl, currency, signed = true),
                                    style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                    color = pnlCol
                                )
                            }
                        }
                    }
                }
            }

            if (selectedCount > 0) {
                LiquidGlassButton(
                    text = "Import $selectedCount Trades into Vault",
                    leadingIcon = Icons.Filled.CheckCircle,
                    onClick = {
                        val selectedAcc = accounts.firstOrNull { it.id == targetAccountId }
                        val toImport = rows.filter { it.selected }.map { row ->
                            row.trade.copy(
                                accountId = selectedAcc?.id,
                                accountName = selectedAcc?.name.orEmpty()
                            )
                        }
                        onCommitImport(toImport) { onDismiss() }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("commit_import_button")
                )
            }
        }
    }
}
