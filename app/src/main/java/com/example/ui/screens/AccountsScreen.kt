package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AccountEntity
import com.example.data.local.TradeWithImages
import com.example.data.model.AccountType
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters

val AccountColorPalette: List<Color> = listOf(
    Color(0xFF1E88FF), // Cobalt
    Color(0xFF22C55E), // Emerald
    Color(0xFFF59E0B), // Gold
    Color(0xFF38BDF8), // Glacier Cyan
    Color(0xFFA855F7), // Violet
    Color(0xFFF04E56)  // Coral Rose
)

fun accountColorForIndex(index: Int): Color {
    return AccountColorPalette[((index % AccountColorPalette.size) + AccountColorPalette.size) % AccountColorPalette.size]
}

@Composable
fun AccountsScreen(
    accounts: List<AccountEntity>,
    trades: List<TradeWithImages>,
    fallbackCurrency: String,
    onBack: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onSetDefaultAccount: (Long) -> Unit,
    onDeleteAccount: (Long) -> Unit
) {
    val g = GlassTheme.colors
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<AccountEntity?>(null) }

    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    val primaryCurrency = activeAccounts.firstOrNull { it.isDefault }?.currency
        ?: activeAccounts.firstOrNull()?.currency
        ?: fallbackCurrency
    val totalStarting = activeAccounts.sumOf { it.startingBalance }
    val totalNetPnl = remember(trades, activeAccounts) {
        val ids = activeAccounts.map { it.id }.toSet()
        trades.filter { it.trade.accountId in ids }.sumOf { it.trade.netPnl }
    }
    val totalEquity = totalStarting + totalNetPnl

    LiquidGlassBackground(showHeroArtwork = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("accounts_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = g.textPrimary)
                    }
                    Column {
                        Text(
                            text = "Trading Accounts",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = g.textPrimary
                        )
                        Text(
                            text = "${activeAccounts.size} active · Live, Demo & Prop",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    }
                }
                IconButton(
                    onClick = {
                        editingAccount = null
                        showEditor = true
                    },
                    modifier = Modifier.testTag("add_account_top_button")
                ) {
                    Icon(Icons.Filled.Add, "Create trading account", tint = g.accent)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Hero Card
                item {
                    LiquidGlassCard(elevated = true, accentTint = g.accent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Combined Equity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = g.textSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (activeAccounts.isEmpty()) "No accounts yet"
                                    else Formatters.money(totalEquity, primaryCurrency, masked = g.privacyBlurBalances),
                                    style = numericTextStyle(MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                    color = g.textPrimary
                                )
                                if (activeAccounts.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${Formatters.money(totalNetPnl, primaryCurrency, signed = true, masked = g.privacyBlurBalances)} P&L across ${activeAccounts.size} account${if (activeAccounts.size == 1) "" else "s"}",
                                        style = numericTextStyle(MaterialTheme.typography.bodySmall, g.tabularMono),
                                        color = if (totalNetPnl >= 0) g.profit else g.loss
                                    )
                                }
                            }
                            GlassIconBadge(Icons.Filled.AccountBalanceWallet, g.accent, size = 46)
                        }
                        Spacer(Modifier.height(14.dp))
                        LiquidGlassButton(
                            text = "Create New Account",
                            leadingIcon = Icons.Filled.Add,
                            onClick = {
                                editingAccount = null
                                showEditor = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_account_button")
                        )
                    }
                }

                if (accounts.isEmpty()) {
                    item {
                        LiquidGlassCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassIconBadge(Icons.Filled.AccountBalanceWallet, g.accent, size = 50)
                                Text(
                                    text = "Create your own accounts",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = "Set up Live, Demo, Funded, or Prop Evaluation accounts with custom starting balance, currency, and daily risk limits. Every trade you log can be tagged to its exact account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = g.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(accounts, key = { it.id }) { account ->
                        val accTrades = remember(trades, account.id) {
                            trades.filter { it.trade.accountId == account.id }.map { it.trade }
                        }
                        val accPnl = accTrades.sumOf { it.netPnl }
                        val accBalance = account.startingBalance + accPnl
                        val wins = accTrades.count { it.netPnl > 0 }
                        val wr = if (accTrades.isNotEmpty()) (wins.toDouble() / accTrades.size) * 100.0 else 0.0
                        val badgeColor = accountColorForIndex(account.colorIndex)
                        val typeLabel = runCatching { AccountType.valueOf(account.accountType).badge }.getOrDefault(account.accountType)

                        LiquidGlassCard(
                            elevated = account.isDefault,
                            accentTint = if (account.isDefault) badgeColor else null,
                            cornerRadius = 22.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor.copy(alpha = 0.18f))
                                            .border(1.5.dp, badgeColor.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = account.name.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = account.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = g.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            SmallGlassChip(typeLabel, badgeColor)
                                            if (account.isDefault) {
                                                SmallGlassChip("DEFAULT", g.accent)
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                if (account.broker.isNotBlank()) append("${account.broker} · ")
                                                append(account.currency)
                                                append(" · Risk ${account.defaultRiskPercent}%")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = g.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AccountMiniMetric(
                                    label = "EQUITY",
                                    value = Formatters.money(accBalance, account.currency, masked = g.privacyBlurBalances),
                                    color = g.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                AccountMiniMetric(
                                    label = "NET P&L",
                                    value = Formatters.money(accPnl, account.currency, signed = true, masked = g.privacyBlurBalances),
                                    color = if (accPnl >= 0) g.profit else g.loss,
                                    modifier = Modifier.weight(1f)
                                )
                                AccountMiniMetric(
                                    label = "TRADES / WR",
                                    value = "${accTrades.size} · ${if (accTrades.isEmpty()) "—" else Formatters.percent(wr, 0)}",
                                    color = g.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = g.divider.copy(alpha = 0.6f), thickness = 0.6.dp)
                            Spacer(Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Max Loss ${Formatters.money(account.maxDailyLossAmount, account.currency)} · ${account.maxTradesPerDay}/day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = g.textTertiary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onSetDefaultAccount(account.id) },
                                        enabled = !account.isDefault
                                    ) {
                                        Icon(
                                            imageVector = if (account.isDefault) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Set default account",
                                            tint = if (account.isDefault) g.warning else g.textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingAccount = account
                                            showEditor = true
                                        }
                                    ) {
                                        Icon(Icons.Filled.Edit, "Edit account", tint = g.textPrimary, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { confirmDelete = account }) {
                                        Icon(Icons.Filled.Delete, "Delete account", tint = g.loss, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AccountEditorDialog(
            existing = editingAccount,
            defaultIsFirst = accounts.isEmpty(),
            onSave = { entity ->
                onSaveAccount(entity)
                showEditor = false
                editingAccount = null
            },
            onDismiss = {
                showEditor = false
                editingAccount = null
            }
        )
    }

    confirmDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete \"${acc.name}\"?") },
            text = { Text("Your trades linked to this account will NOT be deleted — they will simply become unassigned so you can reassign them later.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAccount(acc.id)
                    confirmDelete = null
                }) {
                    Text("Delete", color = g.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountMiniMetric(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val g = GlassTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(g.glassSurfaceSubtle)
            .border(0.6.dp, g.divider, RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
            color = g.textTertiary,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AccountEditorDialog(
    existing: AccountEntity?,
    defaultIsFirst: Boolean,
    onSave: (AccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val g = GlassTheme.colors
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var broker by remember { mutableStateOf(existing?.broker.orEmpty()) }
    var accountType by remember {
        mutableStateOf(
            existing?.accountType?.let { runCatching { AccountType.valueOf(it) }.getOrNull() } ?: AccountType.LIVE
        )
    }
    var currency by remember { mutableStateOf(existing?.currency ?: "USD") }
    var startBalStr by remember { mutableStateOf(existing?.startingBalance?.toString() ?: "10000") }
    var riskPctStr by remember { mutableStateOf(existing?.defaultRiskPercent?.toString() ?: "1.0") }
    var maxLossStr by remember { mutableStateOf(existing?.maxDailyLossAmount?.toString() ?: "300") }
    var maxTradesStr by remember { mutableStateOf(existing?.maxTradesPerDay?.toString() ?: "4") }
    var colorIndex by remember { mutableIntStateOf(existing?.colorIndex ?: 0) }
    var isDefault by remember { mutableStateOf(existing?.isDefault ?: defaultIsFirst) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
        ) {
            LiquidGlassCard(elevated = true, cornerRadius = 26.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (existing == null) "Create Trading Account" else "Edit Account",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = g.textPrimary
                    )
                    Text(
                        text = "Configure your own balance, currency, and daily risk rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = g.textSecondary
                    )

                    GlassField("Account Name", name, { name = it; errorMsg = null }, placeholder = "e.g., FTMO 100K, IC Markets Live")
                    GlassField("Broker / Prop Firm (Optional)", broker, { broker = it }, placeholder = "e.g., Exness, FTMO, Pepperstone")

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Account Type", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                        LiquidGlassSegmentedControl(
                            options = AccountType.entries,
                            selectedOption = accountType,
                            labelProvider = { it.label },
                            onSelect = { accountType = it }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Base Currency", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("USD", "EUR", "GBP", "INR", "AUD", "JPY", "CAD").forEach { cur ->
                                LiquidGlassPill(cur, currency == cur, { currency = cur })
                            }
                        }
                    }

                    GlassField("Starting Balance ($currency)", startBalStr, { startBalStr = it }, KeyboardType.Decimal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassField("Risk %", riskPctStr, { riskPctStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                        GlassField("Max Trades/Day", maxTradesStr, { maxTradesStr = it }, KeyboardType.Number, Modifier.weight(1f))
                    }
                    GlassField("Max Daily Loss ($currency)", maxLossStr, { maxLossStr = it }, KeyboardType.Decimal)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tag Color", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccountColorPalette.forEachIndexed { idx, col ->
                                val selected = colorIndex == idx
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) g.textPrimary else g.divider,
                                            shape = CircleShape
                                        )
                                        .clickable { colorIndex = idx }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Set as Default Account", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = g.textPrimary)
                            Text("Pre-selected when logging new trades", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                        }
                        LiquidGlassSwitch(checked = isDefault, onCheckedChange = { isDefault = it })
                    }

                    if (errorMsg != null) {
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.labelLarge, color = g.loss)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            text = "Cancel",
                            primary = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(0.4f)
                        )
                        LiquidGlassButton(
                            text = if (existing == null) "Create Account" else "Save Changes",
                            onClick = {
                                val trimmed = name.trim()
                                val bal = startBalStr.toDoubleOrNull()
                                when {
                                    trimmed.isEmpty() -> errorMsg = "Enter an account name."
                                    bal == null || bal <= 0.0 -> errorMsg = "Enter a valid starting balance."
                                    else -> {
                                        onSave(
                                            AccountEntity(
                                                id = existing?.id ?: 0L,
                                                name = trimmed,
                                                broker = broker.trim(),
                                                accountType = accountType.name,
                                                currency = currency,
                                                startingBalance = bal,
                                                defaultRiskPercent = riskPctStr.toDoubleOrNull()?.coerceIn(0.1, 25.0) ?: 1.0,
                                                maxDailyLossAmount = maxLossStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 300.0,
                                                maxTradesPerDay = maxTradesStr.toIntOrNull()?.coerceIn(1, 200) ?: 4,
                                                maxConsecutiveLosses = existing?.maxConsecutiveLosses ?: 3,
                                                colorIndex = colorIndex,
                                                isDefault = isDefault,
                                                isArchived = existing?.isArchived ?: false,
                                                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("save_account_dialog_button")
                        )
                    }
                }
            }
        }
    }
}
