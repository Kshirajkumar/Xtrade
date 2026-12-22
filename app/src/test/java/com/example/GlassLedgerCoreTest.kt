package com.example

import com.example.data.local.TradeEntity
import com.example.data.model.AssetClass
import com.example.data.model.ForexSession
import com.example.data.model.TradeDirection
import com.example.domain.AnalyticsCalculator
import com.example.domain.ForexSessionEngine
import com.example.domain.InstrumentCatalog
import com.example.domain.TradeImporterParser
import com.example.security.EncryptedBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class GlassLedgerCoreTest {

    @Test
    fun instrumentClassificationAndPips() {
        assertEquals(AssetClass.COMMODITY, InstrumentCatalog.classifyAsset("XAUUSD.pro"))
        assertEquals(AssetClass.INDEX, InstrumentCatalog.classifyAsset("USTEC"))
        assertEquals(AssetClass.INDEX, InstrumentCatalog.classifyAsset("US30"))
        assertEquals(AssetClass.FOREX, InstrumentCatalog.classifyAsset("EUR/USD"))

        val eurusdPips = InstrumentCatalog.computePipsOrPoints("EURUSD", TradeDirection.LONG, 1.0800, 1.0850)
        assertEquals(50.0, eurusdPips, 0.01)

        val nasPts = InstrumentCatalog.computePipsOrPoints("NAS100", TradeDirection.SHORT, 21200.0, 21080.0)
        assertEquals(120.0, nasPts, 0.01)

        val r = InstrumentCatalog.computeRMultiple(TradeDirection.LONG, 1.0800, 1.0780, 1.0860)
        assertNotNull(r)
        assertEquals(3.0, r!!, 0.01)
    }

    @Test
    fun analyticsMetricsAndDrawdown() {
        val base = 1_735_689_600_000L // 2025-01-01 UTC
        val trades = listOf(
            TradeEntity(id = 1, instrument = "EURUSD", assetClass = "FOREX", direction = "LONG", entryTimeMillis = base, entryPrice = 1.08, lotSize = 1.0, netPnl = 200.0, rMultiple = 2.0, session = "LONDON", mistakeTagsCsv = ""),
            TradeEntity(id = 2, instrument = "XAUUSD", assetClass = "COMMODITY", direction = "SHORT", entryTimeMillis = base + 3600_000L, entryPrice = 2650.0, lotSize = 0.5, netPnl = -100.0, rMultiple = -1.0, session = "NEW_YORK", mistakeTagsCsv = "FOMO Entry"),
            TradeEntity(id = 3, instrument = "NAS100", assetClass = "INDEX", direction = "LONG", entryTimeMillis = base + 7200_000L, entryPrice = 21000.0, lotSize = 1.0, netPnl = 300.0, rMultiple = 3.0, session = "LDN_NY_OVERLAP", mistakeTagsCsv = ""),
            TradeEntity(id = 4, instrument = "US30", assetClass = "INDEX", direction = "SHORT", entryTimeMillis = base + 10800_000L, entryPrice = 42000.0, lotSize = 1.0, netPnl = -50.0, rMultiple = -0.5, session = "NEW_YORK", mistakeTagsCsv = "Moved Stop Loss")
        )
        val snap = AnalyticsCalculator.calculate(trades, 10_000.0, ZoneId.of("UTC"))
        assertEquals(4, snap.totalTrades)
        assertEquals(350.0, snap.netPnl, 0.01)
        assertEquals(50.0, snap.winRate, 0.01)
        assertEquals(500.0 / 150.0, snap.profitFactor, 0.01)
        assertEquals(100.0, snap.maxDrawdownAmount, 0.01)
        assertEquals(2, snap.byMistake.size)
        assertEquals("FOMO Entry", snap.byMistake.first().label)
        assertEquals(7, snap.byDayOfWeek.size)
        assertEquals(1, snap.totalTradingDays)
        assertEquals(1, snap.winningDays)
        assertEquals(0, snap.losingDays)
        assertEquals(350.0, snap.avgDailyPnl, 0.01)
        assertEquals(350.0, snap.bestMonthPnl ?: 0.0, 0.01)
        assertEquals(350.0, snap.avgMonthlyPnl, 0.01)
        assertEquals(0, snap.openTrades)
    }

    @Test
    fun csvAndDuplicateDetection() {
        val csv = """
            Ticket,Symbol,Type,Volume,Open Time,Open Price,S/L,T/P,Close Price,Commission,Swap,Profit
            1001,XAUUSD,buy,0.20,2025.02.10 09:00:00,2620.0,2610.0,2640.0,2638.0,-2.0,0.0,360.0
            1002,NAS100,sell,1.0,2025.02.10 14:30:00,21300.0,21350.0,21200.0,21350.0,-3.0,0.0,-50.0
        """.trimIndent()
        val parsed = TradeImporterParser.parse(csv, setOf("1001"), ZoneId.of("UTC"))
        assertEquals(2, parsed.rows.size)
        assertTrue(parsed.rows[0].isDuplicate)
        assertFalse(parsed.rows[0].selected)
        assertFalse(parsed.rows[1].isDuplicate)
        assertTrue(parsed.rows[1].selected)
        assertEquals(358.0, parsed.rows[0].trade.netPnl, 0.01)
    }

    @Test
    fun forexSessionDetection() {
        // Wednesday 2025-02-12 14:00 UTC -> London + NY overlap
        val overlapEpoch = Instant.parse("2025-02-12T14:00:00Z").toEpochMilli()
        assertEquals(ForexSession.LDN_NY_OVERLAP, ForexSessionEngine.detectSessionForTimestamp(overlapEpoch))
        assertTrue(ForexSessionEngine.isLondonNyOverlap(Instant.ofEpochMilli(overlapEpoch)))

        // Wednesday 2025-02-12 03:00 UTC -> Tokyo open
        val tokyoEpoch = Instant.parse("2025-02-12T03:00:00Z").toEpochMilli()
        assertEquals(ForexSession.TOKYO, ForexSessionEngine.detectSessionForTimestamp(tokyoEpoch))
    }

    @Test
    fun encryptedVaultRoundTrip() {
        val secret = "{\"trades\":[{\"instrument\":\"XAUUSD\",\"netPnl\":420.5}]}".toByteArray(Charsets.UTF_8)
        val enc = EncryptedBackupManager.encryptBytes(secret, "strong_pass_99")
        val dec = EncryptedBackupManager.decryptBytes(enc, "strong_pass_99")
        assertEquals(String(secret, Charsets.UTF_8), String(dec, Charsets.UTF_8))

        var failed = false
        try {
            EncryptedBackupManager.decryptBytes(enc, "wrong_pass")
        } catch (_: Exception) {
            failed = true
        }
        assertTrue(failed)
    }
}
