package com.example.domain

import com.example.data.local.TradeEntity
import com.example.data.model.TradeDirection
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

data class ParsedImportRow(
    val tempId: Int,
    val trade: TradeEntity,
    val isDuplicate: Boolean,
    val sourceFormat: String,
    val selected: Boolean = !isDuplicate
)

data class ImportParseResult(
    val rows: List<ParsedImportRow>,
    val detectedFormat: String,
    val skippedLines: Int
)

object TradeImporterParser {

    private val datePatterns = listOf(
        "yyyy.MM.dd HH:mm:ss",
        "yyyy.MM.dd HH:mm",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd'T'HH:mm:ss",
        "MM/dd/yyyy HH:mm:ss",
        "MM/dd/yyyy HH:mm",
        "dd/MM/yyyy HH:mm:ss",
        "dd/MM/yyyy HH:mm",
        "dd.MM.yyyy HH:mm:ss",
        "dd.MM.yyyy HH:mm"
    ).map { DateTimeFormatter.ofPattern(it) }

    fun parse(
        rawContent: String,
        existingTickets: Set<String>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ImportParseResult {
        val trimmed = rawContent.trim()
        return if (trimmed.contains("<tr", ignoreCase = true) && trimmed.contains("<td", ignoreCase = true)) {
            parseHtmlStatement(trimmed, existingTickets, zoneId)
        } else {
            parseDelimited(trimmed, existingTickets, zoneId)
        }
    }

    private fun parseHtmlStatement(
        html: String,
        existingTickets: Set<String>,
        zoneId: ZoneId
    ): ImportParseResult {
        val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val tagStrip = Regex("<[^>]+>")

        val rows = mutableListOf<ParsedImportRow>()
        var skipped = 0
        var counter = 0

        for (match in rowRegex.findAll(html)) {
            val cells = cellRegex.findAll(match.groupValues[1])
                .map { it.groupValues[1].replace(tagStrip, "").replace("&nbsp;", " ").trim() }
                .filter { it.isNotEmpty() || true }
                .toList()
            if (cells.size < 10) continue

            // MT4 Closed Trade row layout: Ticket | OpenTime | Type | Size | Item | OpenPrice | S/L | T/P | CloseTime | ClosePrice | Commission | Taxes | Swap | Profit
            val typeCandidate = cells.getOrNull(2)?.lowercase().orEmpty()
            if (typeCandidate != "buy" && typeCandidate != "sell") {
                // MT5 Deals/Positions layout check
                val mt5Dir = cells.getOrNull(3)?.lowercase().orEmpty()
                if (mt5Dir == "buy" || mt5Dir == "sell") {
                    val parsed = parseMt5HtmlRow(cells, existingTickets, zoneId, ++counter)
                    if (parsed != null) rows.add(parsed) else skipped++
                }
                continue
            }

            val ticket = cells[0].takeIf { it.any(Char::isDigit) }
            val openTime = parseTimestamp(cells[1], zoneId) ?: System.currentTimeMillis()
            val dir = if (typeCandidate == "buy") TradeDirection.LONG else TradeDirection.SHORT
            val lots = parseDouble(cells[3]) ?: continue
            val symbol = InstrumentCatalog.normalizeSymbol(cells[4])
            if (symbol.isBlank()) { skipped++; continue }
            val entryPrice = parseDouble(cells[5]) ?: continue
            val sl = parseDouble(cells.getOrNull(6))?.takeIf { it > 0 }
            val tp = parseDouble(cells.getOrNull(7))?.takeIf { it > 0 }
            val closeTime = parseTimestamp(cells.getOrNull(8), zoneId)
            val exitPrice = parseDouble(cells.getOrNull(9))
            val commission = parseDouble(cells.getOrNull(10)) ?: 0.0
            val swap = if (cells.size >= 14) parseDouble(cells.getOrNull(12)) ?: 0.0 else parseDouble(cells.getOrNull(11)) ?: 0.0
            val profit = parseDouble(cells.lastOrNull()) ?: 0.0
            val netPnl = profit + commission + swap

            val isDup = ticket != null && ticket in existingTickets
            val pips = exitPrice?.let { InstrumentCatalog.computePipsOrPoints(symbol, dir, entryPrice, it) }
            val rMult = InstrumentCatalog.computeRMultiple(dir, entryPrice, sl, exitPrice)
            val session = ForexSessionEngine.detectSessionForTimestamp(openTime)

            rows.add(
                ParsedImportRow(
                    tempId = ++counter,
                    trade = TradeEntity(
                        ticketId = ticket,
                        instrument = symbol,
                        assetClass = InstrumentCatalog.classifyAsset(symbol).name,
                        direction = dir.name,
                        entryTimeMillis = openTime,
                        exitTimeMillis = closeTime,
                        entryPrice = entryPrice,
                        stopLoss = sl,
                        takeProfit = tp,
                        exitPrice = exitPrice,
                        lotSize = lots,
                        grossPnl = profit,
                        commission = commission,
                        swap = swap,
                        netPnl = netPnl,
                        rMultiple = rMult,
                        pipsOrPoints = pips,
                        session = session.name,
                        notes = "Imported from MT4/MT5 statement"
                    ),
                    isDuplicate = isDup,
                    sourceFormat = "MT4/MT5 HTML"
                )
            )
        }

        return ImportParseResult(rows = rows, detectedFormat = "MT4/MT5 HTML Statement", skippedLines = skipped)
    }

    private fun parseMt5HtmlRow(
        cells: List<String>,
        existingTickets: Set<String>,
        zoneId: ZoneId,
        id: Int
    ): ParsedImportRow? {
        // Common MT5 Position history: Time | Position | Symbol | Type | Volume | Price | SL | TP | Time | Price | Commission | Swap | Profit
        val openTime = parseTimestamp(cells.getOrNull(0), zoneId) ?: return null
        val ticket = cells.getOrNull(1)?.takeIf { it.isNotBlank() }
        val symbol = InstrumentCatalog.normalizeSymbol(cells.getOrNull(2).orEmpty())
        val dir = if (cells.getOrNull(3)?.lowercase() == "buy") TradeDirection.LONG else TradeDirection.SHORT
        val lots = parseDouble(cells.getOrNull(4)) ?: return null
        val entryPrice = parseDouble(cells.getOrNull(5)) ?: return null
        val sl = parseDouble(cells.getOrNull(6))?.takeIf { it > 0 }
        val tp = parseDouble(cells.getOrNull(7))?.takeIf { it > 0 }
        val closeTime = parseTimestamp(cells.getOrNull(8), zoneId)
        val exitPrice = parseDouble(cells.getOrNull(9))
        val comm = parseDouble(cells.getOrNull(10)) ?: 0.0
        val swap = parseDouble(cells.getOrNull(11)) ?: 0.0
        val profit = parseDouble(cells.getOrNull(12)) ?: 0.0
        val isDup = ticket != null && ticket in existingTickets

        return ParsedImportRow(
            tempId = id,
            trade = TradeEntity(
                ticketId = ticket,
                instrument = symbol,
                assetClass = InstrumentCatalog.classifyAsset(symbol).name,
                direction = dir.name,
                entryTimeMillis = openTime,
                exitTimeMillis = closeTime,
                entryPrice = entryPrice,
                stopLoss = sl,
                takeProfit = tp,
                exitPrice = exitPrice,
                lotSize = lots,
                grossPnl = profit,
                commission = comm,
                swap = swap,
                netPnl = profit + comm + swap,
                rMultiple = InstrumentCatalog.computeRMultiple(dir, entryPrice, sl, exitPrice),
                pipsOrPoints = exitPrice?.let { InstrumentCatalog.computePipsOrPoints(symbol, dir, entryPrice, it) },
                session = ForexSessionEngine.detectSessionForTimestamp(openTime).name,
                notes = "Imported from MT5 statement"
            ),
            isDuplicate = isDup,
            sourceFormat = "MT5 HTML"
        )
    }

    private fun parseDelimited(
        content: String,
        existingTickets: Set<String>,
        zoneId: ZoneId
    ): ImportParseResult {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return ImportParseResult(emptyList(), "CSV/TSV", 0)

        val header = lines.first()
        val delim = when {
            header.count { it == '\t' } >= 3 -> '\t'
            header.count { it == ';' } >= 3 -> ';'
            else -> ','
        }
        val cols = splitLine(header, delim).map { it.lowercase().trim().replace(" ", "") }

        fun findCol(vararg names: String): Int =
            cols.indexOfFirst { c -> names.any { n -> c == n || c.contains(n) } }

        val idxTicket = findCol("ticket", "position", "order", "deal", "id")
        val idxSymbol = findCol("symbol", "instrument", "item", "pair")
        val idxDir = findCol("type", "direction", "side", "action")
        val idxEntryTime = findCol("entrytime", "opentime", "time", "date")
        val idxExitTime = findCol("exittime", "closetime")
        val idxEntry = findCol("entryprice", "openprice", "price")
        val idxSl = findCol("stoploss", "sl", "s/l")
        val idxTp = findCol("takeprofit", "tp", "t/p")
        val idxExit = findCol("exitprice", "closeprice")
        val idxLots = findCol("lots", "volume", "size", "qty")
        val idxGross = findCol("grosspnl", "profit", "gross")
        val idxComm = findCol("commission", "comm", "fee")
        val idxSwap = findCol("swap", "rollover")
        val idxNet = findCol("netpnl", "net", "pnl")
        val idxNotes = findCol("notes", "comment")
        val idxPlaybook = findCol("playbook", "strategy", "setup")

        val rows = mutableListOf<ParsedImportRow>()
        var skipped = 0
        var counter = 0

        for (line in lines.drop(1)) {
            val cells = splitLine(line, delim)
            val rawSymbol = cells.getOrNull(idxSymbol)?.trim().orEmpty()
            if (rawSymbol.isBlank()) { skipped++; continue }
            val symbol = InstrumentCatalog.normalizeSymbol(rawSymbol)
            val rawDir = cells.getOrNull(idxDir)?.lowercase().orEmpty()
            val dir = when {
                rawDir.contains("sell") || rawDir.contains("short") -> TradeDirection.SHORT
                rawDir.contains("buy") || rawDir.contains("long") -> TradeDirection.LONG
                else -> { skipped++; continue }
            }
            val lots = parseDouble(cells.getOrNull(idxLots)) ?: 0.01
            val entryPrice = parseDouble(cells.getOrNull(idxEntry)) ?: 0.0
            val sl = parseDouble(cells.getOrNull(idxSl))?.takeIf { it > 0 }
            val tp = parseDouble(cells.getOrNull(idxTp))?.takeIf { it > 0 }
            val exitPrice = parseDouble(cells.getOrNull(idxExit))?.takeIf { it > 0 }
            val comm = parseDouble(cells.getOrNull(idxComm)) ?: 0.0
            val swap = parseDouble(cells.getOrNull(idxSwap)) ?: 0.0
            val gross = parseDouble(cells.getOrNull(idxGross)) ?: parseDouble(cells.getOrNull(idxNet)) ?: 0.0
            val net = parseDouble(cells.getOrNull(idxNet)) ?: (gross + comm + swap)
            val openTime = parseTimestamp(cells.getOrNull(idxEntryTime), zoneId) ?: Instant.now().toEpochMilli()
            val closeTime = parseTimestamp(cells.getOrNull(idxExitTime), zoneId)
            val ticket = cells.getOrNull(idxTicket)?.trim()?.takeIf { it.isNotBlank() }
            val isDup = ticket != null && ticket in existingTickets

            rows.add(
                ParsedImportRow(
                    tempId = ++counter,
                    trade = TradeEntity(
                        ticketId = ticket,
                        instrument = symbol,
                        assetClass = InstrumentCatalog.classifyAsset(symbol).name,
                        direction = dir.name,
                        entryTimeMillis = openTime,
                        exitTimeMillis = closeTime,
                        entryPrice = entryPrice,
                        stopLoss = sl,
                        takeProfit = tp,
                        exitPrice = exitPrice,
                        lotSize = abs(lots),
                        grossPnl = gross,
                        commission = comm,
                        swap = swap,
                        netPnl = net,
                        rMultiple = InstrumentCatalog.computeRMultiple(dir, entryPrice, sl, exitPrice),
                        pipsOrPoints = exitPrice?.let {
                            InstrumentCatalog.computePipsOrPoints(symbol, dir, entryPrice, it)
                        },
                        session = ForexSessionEngine.detectSessionForTimestamp(openTime).name,
                        playbookName = cells.getOrNull(idxPlaybook)?.trim().orEmpty(),
                        notes = cells.getOrNull(idxNotes)?.trim().orEmpty()
                    ),
                    isDuplicate = isDup,
                    sourceFormat = if (delim == '\t') "TSV" else "CSV"
                )
            )
        }

        val fmtLabel = if (delim == '\t') "TSV / MT5 Export" else "CSV Spreadsheet"
        return ImportParseResult(rows = rows, detectedFormat = fmtLabel, skippedLines = skipped)
    }

    private fun splitLine(line: String, delim: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delim && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun parseDouble(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace(" ", "").replace("\u00A0", "").replace("$", "").replace(",", "")
        return cleaned.toDoubleOrNull()
    }

    private fun parseTimestamp(raw: String?, zoneId: ZoneId): Long? {
        if (raw.isNullOrBlank()) return null
        val clean = raw.trim()
        for (fmt in datePatterns) {
            try {
                return LocalDateTime.parse(clean, fmt).atZone(zoneId).toInstant().toEpochMilli()
            } catch (_: Exception) {
                // try next
            }
        }
        return null
    }
}
