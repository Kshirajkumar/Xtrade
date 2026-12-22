package com.example.domain

import com.example.data.model.AssetClass
import com.example.data.model.TradeDirection
import kotlin.math.abs

data class InstrumentSpec(
    val symbol: String,
    val displayName: String,
    val assetClass: AssetClass,
    val pipSize: Double,
    val unitLabel: String, // pips or pts
    val defaultDecimalPlaces: Int
)

object InstrumentCatalog {

    val all: List<InstrumentSpec> = listOf(
        // Forex Majors
        InstrumentSpec("EURUSD", "EUR / USD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("GBPUSD", "GBP / USD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("USDJPY", "USD / JPY", AssetClass.FOREX, 0.01, "pips", 3),
        InstrumentSpec("USDCHF", "USD / CHF", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("AUDUSD", "AUD / USD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("NZDUSD", "NZD / USD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("USDCAD", "USD / CAD", AssetClass.FOREX, 0.0001, "pips", 5),
        // Forex Minors / Crosses
        InstrumentSpec("GBPJPY", "GBP / JPY", AssetClass.FOREX, 0.01, "pips", 3),
        InstrumentSpec("EURJPY", "EUR / JPY", AssetClass.FOREX, 0.01, "pips", 3),
        InstrumentSpec("EURGBP", "EUR / GBP", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("AUDJPY", "AUD / JPY", AssetClass.FOREX, 0.01, "pips", 3),
        InstrumentSpec("EURAUD", "EUR / AUD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("GBPAUD", "GBP / AUD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("EURCAD", "EUR / CAD", AssetClass.FOREX, 0.0001, "pips", 5),
        InstrumentSpec("CADJPY", "CAD / JPY", AssetClass.FOREX, 0.01, "pips", 3),
        // Gold & Commodities
        InstrumentSpec("XAUUSD", "Gold (XAU/USD)", AssetClass.COMMODITY, 0.1, "pips", 2),
        InstrumentSpec("XAGUSD", "Silver (XAG/USD)", AssetClass.COMMODITY, 0.01, "pips", 3),
        InstrumentSpec("USOIL", "WTI Crude Oil", AssetClass.COMMODITY, 0.01, "ticks", 2),
        InstrumentSpec("UKOIL", "Brent Crude Oil", AssetClass.COMMODITY, 0.01, "ticks", 2),
        InstrumentSpec("XNGUSD", "Natural Gas", AssetClass.COMMODITY, 0.001, "ticks", 3),
        // Indices
        InstrumentSpec("NAS100", "Nasdaq 100", AssetClass.INDEX, 1.0, "pts", 1),
        InstrumentSpec("US30", "Dow Jones 30", AssetClass.INDEX, 1.0, "pts", 1),
        InstrumentSpec("SPX500", "S&P 500", AssetClass.INDEX, 1.0, "pts", 1),
        InstrumentSpec("GER40", "DAX 40", AssetClass.INDEX, 1.0, "pts", 1),
        InstrumentSpec("UK100", "FTSE 100", AssetClass.INDEX, 1.0, "pts", 1),
        InstrumentSpec("JP225", "Nikkei 225", AssetClass.INDEX, 1.0, "pts", 0)
    )

    fun normalizeSymbol(raw: String): String {
        val cleaned = raw.uppercase()
            .replace("/", "")
            .replace("-", "")
            .replace(".PRO", "")
            .replace(".RAW", "")
            .replace("M", "")
            .takeIf { it.length in 3..10 } ?: raw.uppercase().trim()
        // Keep exact cleaned alphanumeric for standard tickers
        return raw.uppercase().replace(Regex("[^A-Z0-9]"), "").let { alpha ->
            when {
                alpha.startsWith("NAS") || alpha.startsWith("USTEC") || alpha.startsWith("NDX") -> "NAS100"
                alpha.startsWith("US30") || alpha.startsWith("DJ30") || alpha.startsWith("WS30") -> "US30"
                alpha.startsWith("SPX") || alpha.startsWith("US500") -> "SPX500"
                alpha.startsWith("GER") || alpha.startsWith("DE40") || alpha.startsWith("DAX") -> "GER40"
                alpha.startsWith("GOLD") -> "XAUUSD"
                alpha.startsWith("SILVER") -> "XAGUSD"
                alpha.startsWith("WTI") -> "USOIL"
                else -> alpha.ifBlank { cleaned }
            }
        }
    }

    fun classifyAsset(symbol: String): AssetClass {
        val s = normalizeSymbol(symbol)
        return all.firstOrNull { it.symbol == s }?.assetClass ?: when {
            s.contains("XAU") || s.contains("XAG") || s.contains("OIL") || s.contains("WTI") || s.contains("GOLD") ->
                AssetClass.COMMODITY
            s.contains("NAS") || s.contains("US30") || s.contains("SPX") || s.contains("500") || s.contains("GER") ||
                s.contains("DAX") || s.contains("JP225") || s.contains("UK100") || s.contains("HK50") ->
                AssetClass.INDEX
            else -> AssetClass.FOREX
        }
    }

    fun findSpec(symbol: String): InstrumentSpec {
        val s = normalizeSymbol(symbol)
        all.firstOrNull { it.symbol == s }?.let { return it }
        return when (classifyAsset(s)) {
            AssetClass.INDEX -> InstrumentSpec(s, s, AssetClass.INDEX, 1.0, "pts", 1)
            AssetClass.COMMODITY -> InstrumentSpec(s, s, AssetClass.COMMODITY, 0.1, "pips", 2)
            AssetClass.FOREX -> {
                val isJpy = s.endsWith("JPY")
                InstrumentSpec(s, s, AssetClass.FOREX, if (isJpy) 0.01 else 0.0001, "pips", if (isJpy) 3 else 5)
            }
        }
    }

    fun computePipsOrPoints(
        symbol: String,
        direction: TradeDirection,
        entry: Double,
        exit: Double
    ): Double {
        val spec = findSpec(symbol)
        val diff = if (direction == TradeDirection.LONG) exit - entry else entry - exit
        return diff / spec.pipSize
    }

    fun computeRMultiple(
        direction: TradeDirection,
        entry: Double,
        stopLoss: Double?,
        exit: Double?,
        netPnl: Double? = null,
        riskAmount: Double? = null
    ): Double? {
        if (riskAmount != null && riskAmount > 0.0 && netPnl != null) {
            return netPnl / riskAmount
        }
        if (stopLoss == null || exit == null) return null
        val riskDist = abs(entry - stopLoss)
        if (riskDist <= 1e-9) return null
        val rewardDist = if (direction == TradeDirection.LONG) exit - entry else entry - exit
        return rewardDist / riskDist
    }
}
