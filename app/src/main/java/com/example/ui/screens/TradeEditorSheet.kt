package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AccountEntity
import com.example.data.local.MistakeTagEntity
import com.example.data.local.PlaybookEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeImageEntity
import com.example.data.local.TradeWithImages
import com.example.data.model.AssetClass
import com.example.data.model.ImagePhase
import com.example.data.model.TradeDirection
import com.example.domain.ForexSessionEngine
import com.example.domain.InstrumentCatalog
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.theme.GlassTheme
import com.example.ui.theme.numericTextStyle
import com.example.ui.util.Formatters
import java.io.File

@Composable
fun TradeEditorScreen(
    existing: TradeWithImages?,
    accounts: List<AccountEntity>,
    recentTrades: List<TradeWithImages> = emptyList(),
    defaultAccountId: Long?,
    playbooks: List<PlaybookEntity>,
    mistakeTags: List<MistakeTagEntity>,
    currency: String,
    onCreateAccount: (AccountEntity, (Long) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TradeEntity, List<Pair<Uri, String>>, List<TradeImageEntity>) -> Unit
) {
    val g = GlassTheme.colors
    val init = existing?.trade
    var showQuickAccountDialog by remember { mutableStateOf(false) }

    var selectedAccountId by remember {
        mutableStateOf(
            init?.accountId
                ?: defaultAccountId
                ?: accounts.firstOrNull { it.isDefault }?.id
                ?: accounts.firstOrNull()?.id
        )
    }
    var instrument by remember { mutableStateOf(init?.instrument ?: "EURUSD") }
    var assetClass by remember {
        mutableStateOf(
            init?.assetClass?.let { runCatching { AssetClass.valueOf(it) }.getOrNull() }
                ?: InstrumentCatalog.classifyAsset(init?.instrument ?: "EURUSD")
        )
    }
    var pairSearchQuery by remember { mutableStateOf("") }
    var isPairDropdownOpen by remember { mutableStateOf(false) }
    var direction by remember {
        mutableStateOf(
            init?.direction?.let { runCatching { TradeDirection.valueOf(it) }.getOrNull() } ?: TradeDirection.LONG
        )
    }
    var entryStr by remember { mutableStateOf(init?.entryPrice?.toString().orEmpty()) }
    var slStr by remember { mutableStateOf(init?.stopLoss?.toString().orEmpty()) }
    var tpStr by remember { mutableStateOf(init?.takeProfit?.toString().orEmpty()) }
    var exitStr by remember { mutableStateOf(init?.exitPrice?.toString().orEmpty()) }
    var lotStr by remember { mutableStateOf(init?.lotSize?.toString() ?: "0.10") }
    var grossStr by remember { mutableStateOf(init?.grossPnl?.toString().orEmpty()) }
    var commStr by remember { mutableStateOf(init?.commission?.toString() ?: "0") }
    var swapStr by remember { mutableStateOf(init?.swap?.toString() ?: "0") }
    var riskAmtStr by remember { mutableStateOf(init?.riskAmount?.toString().orEmpty()) }
    var timeframe by remember { mutableStateOf(init?.timeframe ?: "M15") }
    var playbookName by remember { mutableStateOf(init?.playbookName.orEmpty()) }
    var preEmotion by remember { mutableStateOf(init?.preEmotion ?: "Calm") }
    var postEmotion by remember { mutableStateOf(init?.postEmotion ?: "Disciplined") }
    var adherence by remember { mutableFloatStateOf((init?.ruleAdherenceScore ?: 90).toFloat()) }
    var notes by remember { mutableStateOf(init?.notes.orEmpty()) }
    var selectedPhaseForAdd by remember { mutableStateOf(ImagePhase.ENTRY) }

    val selectedMistakes = remember {
        mutableStateListOf<String>().apply {
            init?.mistakeTagsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.let(::addAll)
        }
    }
    val keepImages = remember {
        mutableStateListOf<TradeImageEntity>().apply {
            existing?.images?.let(::addAll)
        }
    }
    val newImages = remember { mutableStateListOf<Pair<Uri, String>>() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        uris.forEach { uri ->
            newImages.add(uri to selectedPhaseForAdd.name)
        }
    }

    val entry = entryStr.toDoubleOrNull()
    val sl = slStr.toDoubleOrNull()
    val exit = exitStr.toDoubleOrNull()
    val gross = grossStr.toDoubleOrNull() ?: 0.0
    val comm = commStr.toDoubleOrNull() ?: 0.0
    val swap = swapStr.toDoubleOrNull() ?: 0.0
    val net = gross + comm + swap
    val riskAmt = riskAmtStr.toDoubleOrNull()
    val computedR = if (entry != null) {
        InstrumentCatalog.computeRMultiple(direction, entry, sl, exit, net, riskAmt)
    } else null
    val computedPips = if (entry != null && exit != null) {
        InstrumentCatalog.computePipsOrPoints(instrument, direction, entry, exit)
    } else null

    val entryTime = init?.entryTimeMillis ?: System.currentTimeMillis()
    val autoSession = ForexSessionEngine.detectSessionForTimestamp(entryTime)

    val mostTradedCounts = remember(recentTrades) {
        recentTrades.groupingBy { InstrumentCatalog.normalizeSymbol(it.trade.instrument) }
            .eachCount()
    }
    val popularDefaults = remember {
        listOf("EURUSD", "XAUUSD", "GBPUSD", "USDJPY", "NAS100", "US30", "GBPJPY", "USDCAD")
    }
    val topPairs = remember(mostTradedCounts) {
        val rankedUser = mostTradedCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
        (rankedUser + popularDefaults).distinct().take(6)
    }
    val pairSuggestions = remember(pairSearchQuery, topPairs, mostTradedCounts) {
        val q = pairSearchQuery.trim().uppercase()
        if (q.isEmpty()) {
            topPairs
        } else {
            val catalogHits = InstrumentCatalog.all
                .filter { it.symbol.contains(q, true) || it.displayName.contains(q, true) }
                .sortedByDescending { mostTradedCounts[it.symbol] ?: 0 }
                .map { it.symbol }
            val userHits = mostTradedCounts.keys
                .filter { it.contains(q, true) }
                .sortedByDescending { mostTradedCounts[it] ?: 0 }
            (userHits + catalogHits).distinct().take(6)
        }
    }
    val emotions = listOf("Calm", "Focused", "Confident", "Anxious", "FOMO", "Frustrated", "Tired", "Revengeful")
    val timeframes = listOf("M1", "M5", "M15", "M30", "H1", "H4", "D1")

    LiquidGlassBackground(showHeroArtwork = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor", tint = g.textPrimary)
                }
                Text(
                    text = if (init == null) "Log Trade" else "Edit ${init.instrument}",
                    style = MaterialTheme.typography.titleLarge,
                    color = g.textPrimary
                )
                IconButton(
                    onClick = {
                        val symbol = InstrumentCatalog.normalizeSymbol(instrument).ifBlank { "EURUSD" }
                        val saved = TradeEntity(
                            id = init?.id ?: 0L,
                            ticketId = init?.ticketId,
                            instrument = symbol,
                            assetClass = assetClass.name,
                            direction = direction.name,
                            entryTimeMillis = entryTime,
                            exitTimeMillis = init?.exitTimeMillis ?: if (exit != null) System.currentTimeMillis() else null,
                            entryPrice = entry ?: 0.0,
                            stopLoss = sl,
                            takeProfit = tpStr.toDoubleOrNull(),
                            exitPrice = exit,
                            lotSize = lotStr.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 0.01,
                            grossPnl = gross,
                            commission = comm,
                            swap = swap,
                            netPnl = net,
                            riskAmount = riskAmt,
                            rMultiple = computedR,
                            pipsOrPoints = computedPips,
                            session = init?.session ?: autoSession.name,
                            timeframe = timeframe,
                            playbookName = playbookName,
                            accountId = selectedAccountId,
                            accountName = accounts.firstOrNull { it.id == selectedAccountId }?.name.orEmpty(),
                            preEmotion = preEmotion,
                            postEmotion = postEmotion,
                            mistakeTagsCsv = selectedMistakes.joinToString(", "),
                            ruleAdherenceScore = adherence.toInt(),
                            checklistJson = init?.checklistJson.orEmpty(),
                            notes = notes.trim(),
                            preTradeAnalysis = init?.preTradeAnalysis.orEmpty(),
                            postTradeReview = init?.postTradeReview.orEmpty(),
                            lessonsLearned = init?.lessonsLearned.orEmpty(),
                            plannedRiskLeft = init?.plannedRiskLeft ?: 1.0,
                            plannedRiskRight = init?.plannedRiskRight ?: 2.0,
                            tradeRating = init?.tradeRating ?: 5.0f,
                            customTagsCsv = init?.customTagsCsv.orEmpty(),
                            isClosed = true
                        )
                        onSave(saved, newImages.toList(), keepImages.toList())
                    },
                    modifier = Modifier.testTag("save_trade_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = "Save trade", tint = g.accent)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Calculation Strip
                LiquidGlassCard(accentTint = if (net >= 0) g.profit else g.loss) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Net P&L ($autoSession)", style = MaterialTheme.typography.labelMedium, color = g.textSecondary)
                            Text(
                                text = Formatters.money(net, currency, signed = true),
                                style = numericTextStyle(MaterialTheme.typography.headlineMedium, g.tabularMono),
                                color = if (net >= 0) g.profit else g.loss
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "R: ${Formatters.rMultiple(computedR)}",
                                style = numericTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                color = g.textPrimary
                            )
                            Text(
                                text = computedPips?.let { "${"%.1f".format(it)} ${InstrumentCatalog.findSpec(instrument).unitLabel}" } ?: "—",
                                style = numericTextStyle(MaterialTheme.typography.bodySmall, g.tabularMono),
                                color = g.textSecondary
                            )
                        }
                    }
                }

                // Trading Account Assignment Card
                LiquidGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, null, tint = g.accent, modifier = Modifier.size(18.dp))
                            Text("Trading Account", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                        }
                        LiquidGlassPill(
                            label = "+ New Account",
                            selected = false,
                            onClick = { showQuickAccountDialog = true },
                            tintColor = g.accent
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (accounts.isEmpty()) {
                        Text(
                            text = "No accounts yet. Tap + New Account to link this trade.",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPill(
                                label = "Unassigned",
                                selected = selectedAccountId == null,
                                onClick = { selectedAccountId = null }
                            )
                            accounts.forEach { acc ->
                                val col = accountColorForIndex(acc.colorIndex)
                                LiquidGlassPill(
                                    label = acc.name,
                                    selected = selectedAccountId == acc.id,
                                    onClick = { selectedAccountId = acc.id },
                                    tintColor = col
                                )
                            }
                        }
                    }
                }

                // Market & Direction Card
                LiquidGlassCard {
                    Text("Market & Execution", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))

                    // Selected Pair Chip Row
                    val selectedSpec = remember(instrument) { InstrumentCatalog.findSpec(instrument) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(g.surfaceInset)
                            .border(0.8.dp, g.accent.copy(alpha = if (isPairDropdownOpen) 0.55f else 0.25f), RoundedCornerShape(12.dp))
                            .clickable { isPairDropdownOpen = !isPairDropdownOpen }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("selected_pair_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SELECTED PAIR",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textTertiary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = instrument,
                                    style = numericTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                    color = g.textPrimary
                                )
                                if (!selectedSpec.displayName.equals(instrument, ignoreCase = true)) {
                                    Text(
                                        text = selectedSpec.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = g.textSecondary
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(g.accent.copy(alpha = if (g.isDark) 0.18f else 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isPairDropdownOpen) "Done" else "Change",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = g.accent
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Live Pair Search Input
                    OutlinedTextField(
                        value = pairSearchQuery,
                        onValueChange = {
                            pairSearchQuery = it.uppercase()
                            isPairDropdownOpen = true
                        },
                        placeholder = {
                            Text("Search pair (e.g. XAUUSD, EURUSD, NAS100)", color = g.textTertiary)
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = g.textSecondary, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = if (pairSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { pairSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = g.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = g.accent,
                            unfocusedBorderColor = g.borderSubtle,
                            focusedContainerColor = g.surfaceInset,
                            unfocusedContainerColor = g.surfaceInset,
                            focusedTextColor = g.textPrimary,
                            unfocusedTextColor = g.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pair_search_input")
                    )

                    // Compact Dropdown: Most Traded on top when empty, live search matches when typing
                    AnimatedVisibility(
                        visible = isPairDropdownOpen || pairSearchQuery.isNotBlank(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(g.surfaceSolid)
                                .border(0.8.dp, g.borderSubtle, RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = if (pairSearchQuery.isBlank()) "MOST TRADED" else "MATCHES",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = g.textTertiary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                            HorizontalDivider(color = g.divider.copy(alpha = 0.6f), thickness = 0.6.dp)
                            pairSuggestions.forEachIndexed { idx, sym ->
                                val spec = InstrumentCatalog.findSpec(sym)
                                val count = mostTradedCounts[sym] ?: 0
                                val isSelected = instrument.equals(sym, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) g.accent.copy(alpha = if (g.isDark) 0.14f else 0.08f) else Color.Transparent)
                                        .clickable {
                                            instrument = sym
                                            assetClass = InstrumentCatalog.classifyAsset(sym)
                                            pairSearchQuery = ""
                                            isPairDropdownOpen = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = sym,
                                            style = numericTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), g.tabularMono),
                                            color = if (isSelected) g.accent else g.textPrimary
                                        )
                                        if (!spec.displayName.equals(sym, ignoreCase = true)) {
                                            Text(
                                                text = spec.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = g.textTertiary
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (count > 0) {
                                            Text(
                                                text = "${count}×",
                                                style = numericTextStyle(MaterialTheme.typography.labelSmall, g.tabularMono),
                                                color = g.textSecondary
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = g.accent, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                                if (idx < pairSuggestions.lastIndex) {
                                    HorizontalDivider(color = g.divider.copy(alpha = 0.4f), thickness = 0.5.dp)
                                }
                            }
                            val normalizedTyped = InstrumentCatalog.normalizeSymbol(pairSearchQuery)
                            if (pairSearchQuery.isNotBlank() && pairSuggestions.none { it.equals(normalizedTyped, true) }) {
                                HorizontalDivider(color = g.divider.copy(alpha = 0.6f), thickness = 0.6.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            instrument = normalizedTyped
                                            assetClass = InstrumentCatalog.classifyAsset(normalizedTyped)
                                            pairSearchQuery = ""
                                            isPairDropdownOpen = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Use custom pair \"$normalizedTyped\"",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = g.accent
                                    )
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = g.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    GlassField("Lot Size", lotStr, { lotStr = it }, KeyboardType.Decimal, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassSegmentedControl(
                        options = TradeDirection.entries,
                        selectedOption = direction,
                        labelProvider = { if (it == TradeDirection.LONG) "BUY / LONG" else "SELL / SHORT" },
                        onSelect = { direction = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassField("Entry Price", entryStr, { entryStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                        GlassField("Exit Price", exitStr, { exitStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassField("Stop Loss", slStr, { slStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                        GlassField("Take Profit", tpStr, { tpStr = it }, KeyboardType.Decimal, Modifier.weight(1f))
                    }
                }

                // Financial Result Card
                LiquidGlassCard {
                    Text("Result & Costs ($currency)", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassField("Gross P&L", grossStr, { grossStr = it }, KeyboardType.Text, Modifier.weight(1f), placeholder = "-120 or 340")
                        GlassField("Planned Risk", riskAmtStr, { riskAmtStr = it }, KeyboardType.Decimal, Modifier.weight(1f), placeholder = "100")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassField("Commission", commStr, { commStr = it }, KeyboardType.Text, Modifier.weight(1f))
                        GlassField("Swap / Fees", swapStr, { swapStr = it }, KeyboardType.Text, Modifier.weight(1f))
                    }
                }

                // Chart Screenshots Card
                LiquidGlassCard {
                    Text("Screenshots", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ImagePhase.entries.forEach { ph ->
                            LiquidGlassPill(ph.label, selectedPhaseForAdd == ph, { selectedPhaseForAdd = ph })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassButton(
                        text = "Add ${selectedPhaseForAdd.label} Screenshot(s)",
                        leadingIcon = Icons.Filled.AddPhotoAlternate,
                        primary = false,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_chart_image_button")
                    )

                    if (keepImages.isNotEmpty() || newImages.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            keepImages.forEach { img ->
                                ImageThumbRemovable(
                                    model = File(img.localPath),
                                    badge = img.phaseTag,
                                    onRemove = { keepImages.remove(img) }
                                )
                            }
                            newImages.forEach { pair ->
                                ImageThumbRemovable(
                                    model = pair.first,
                                    badge = pair.second,
                                    onRemove = { newImages.remove(pair) }
                                )
                            }
                        }
                    }
                }

                // Setup, Playbook & Timeframe
                LiquidGlassCard {
                    Text("Playbook & Timeframe", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timeframes.forEach { tf ->
                            LiquidGlassPill(tf, timeframe == tf, { timeframe = tf })
                        }
                    }
                    if (playbooks.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            playbooks.forEach { pb ->
                                LiquidGlassPill(pb.name, playbookName == pb.name, {
                                    playbookName = if (playbookName == pb.name) "" else pb.name
                                })
                            }
                        }
                    }
                }

                // Psychology, Mistakes & Rule Adherence
                LiquidGlassCard {
                    Text("Psychology & Discipline", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Text("Pre-Trade Emotion", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        emotions.forEach { em ->
                            LiquidGlassPill(em, preEmotion == em, { preEmotion = em })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Post-Trade Emotion", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        emotions.forEach { em ->
                            LiquidGlassPill(em, postEmotion == em, { postEmotion = em })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Mistake Tags", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        mistakeTags.forEach { m ->
                            val selected = m.label in selectedMistakes
                            LiquidGlassPill(
                                label = m.label,
                                selected = selected,
                                onClick = {
                                    if (selected) selectedMistakes.remove(m.label) else selectedMistakes.add(m.label)
                                },
                                tintColor = g.warning
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rule Adherence Score", style = MaterialTheme.typography.labelLarge, color = g.textSecondary)
                        Text(
                            "${adherence.toInt()}%",
                            style = numericTextStyle(MaterialTheme.typography.labelLarge, g.tabularMono),
                            color = if (adherence >= 85) g.profit else if (adherence >= 60) g.warning else g.loss
                        )
                    }
                    Slider(
                        value = adherence,
                        onValueChange = { adherence = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = g.accent,
                            activeTrackColor = g.accent,
                            inactiveTrackColor = g.divider
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassField(
                        label = "Execution Notes & Key Lessons",
                        value = notes,
                        onValueChange = { notes = it },
                        singleLine = false,
                        maxLines = 5,
                        placeholder = "Why did you take this trade? What would you repeat or fix?"
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showQuickAccountDialog) {
        AccountEditorDialog(
            existing = null,
            defaultIsFirst = accounts.isEmpty(),
            onSave = { newAccount ->
                onCreateAccount(newAccount) { newId ->
                    selectedAccountId = newId
                }
                showQuickAccountDialog = false
            },
            onDismiss = { showQuickAccountDialog = false }
        )
    }
}

@Composable
private fun ImageThumbRemovable(
    model: Any,
    badge: String,
    onRemove: () -> Unit
) {
    val g = GlassTheme.colors
    Box(modifier = Modifier.size(92.dp)) {
        AsyncImage(
            model = model,
            contentDescription = badge,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, g.divider, RoundedCornerShape(14.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text(badge, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, "Remove screenshot", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}
