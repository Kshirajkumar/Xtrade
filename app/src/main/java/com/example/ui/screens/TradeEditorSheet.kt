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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
    playbooks: List<PlaybookEntity>,
    mistakeTags: List<MistakeTagEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (TradeEntity, List<Pair<Uri, String>>, List<TradeImageEntity>) -> Unit
) {
    val g = GlassTheme.colors
    val init = existing?.trade

    var assetClass by remember {
        mutableStateOf(
            init?.assetClass?.let { runCatching { AssetClass.valueOf(it) }.getOrNull() } ?: AssetClass.FOREX
        )
    }
    var instrument by remember { mutableStateOf(init?.instrument ?: "EURUSD") }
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

    val quickSymbols = remember(assetClass) {
        InstrumentCatalog.all.filter { it.assetClass == assetClass }.take(8).map { it.symbol }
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
                            preEmotion = preEmotion,
                            postEmotion = postEmotion,
                            mistakeTagsCsv = selectedMistakes.joinToString(", "),
                            ruleAdherenceScore = adherence.toInt(),
                            notes = notes.trim(),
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

                // Market & Direction Card
                LiquidGlassCard {
                    Text("Market & Execution", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassSegmentedControl(
                        options = AssetClass.entries,
                        selectedOption = assetClass,
                        labelProvider = {
                            when (it) {
                                AssetClass.FOREX -> "Forex"
                                AssetClass.COMMODITY -> "Gold/Cmdty"
                                AssetClass.INDEX -> "Indices"
                            }
                        },
                        onSelect = {
                            assetClass = it
                            if (init == null) instrument = InstrumentCatalog.all.first { s -> s.assetClass == it }.symbol
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSymbols.forEach { sym ->
                            LiquidGlassPill(sym, instrument.equals(sym, true), { instrument = sym })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassField("Symbol", instrument, { instrument = it.uppercase() }, modifier = Modifier.weight(1f))
                        GlassField("Lot Size", lotStr, { lotStr = it }, KeyboardType.Decimal, Modifier.weight(0.7f))
                    }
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

                // Chart Screenshots Card (Zero-Permission Android Photo Picker!)
                LiquidGlassCard {
                    Text("Chart Screenshots", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Attach HTF bias, entry trigger, management, and exit screenshots.", style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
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
