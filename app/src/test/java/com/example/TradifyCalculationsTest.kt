package com.example

import com.example.core.model.DateFormatOption
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.core.util.SimpleDate
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.domain.AnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TradifyCalculationsTest {

    @Test
    fun `usd cent parsing and formatting are exact`() {
        assertEquals(12550L, FormatUtils.parseUsdToCents("125.50"))
        assertEquals(125000L, FormatUtils.parseUsdToCents("$1,250.00"))
        assertEquals(0L, FormatUtils.parseUsdToCents(""))
        assertNull(FormatUtils.parseUsdToCents("-10.00"))
        assertNull(FormatUtils.parseUsdToCents("12.345"))
        assertNull(FormatUtils.parseUsdToCents("abc"))

        assertEquals("$125.50", FormatUtils.formatUsd(12550L))
        assertEquals("+$150.00", FormatUtils.formatUsd(15000L, showSign = true))
        assertEquals("-$45.00", FormatUtils.formatUsd(-4500L, showSign = true))
        assertEquals("$1,250.00", FormatUtils.formatUsd(125000L))
    }

    @Test
    fun `date utils round trip epoch days and formats accurately`() {
        val dates = listOf(
            SimpleDate(2024, 2, 29), // leap year
            SimpleDate(2026, 12, 31),
            SimpleDate(2027, 1, 1),
            SimpleDate(2027, 7, 15)
        )
        for (d in dates) {
            assertEquals(d, DateUtils.fromEpochDay(d.toEpochDay()))
        }
        assertEquals("2027-01-25", DateUtils.formatDate(SimpleDate(2027, 1, 25), DateFormatOption.ISO))
        assertEquals("2:30 PM", DateUtils.formatTime(14 * 60 + 30, use24Hour = false))
        assertEquals("14:30", DateUtils.formatTime(14 * 60 + 30, use24Hour = true))
    }

    @Test
    fun `analytics excludes breakeven from win rate and ignores analysis only`() {
        val day1 = DateUtils.toEpochDay(2027, 1, 10)
        val day2 = DateUtils.toEpochDay(2027, 1, 11)
        val s1 = StrategyEntity(id = 1L, name = "Breakout")

        val trades = listOf(
            // Win: $200.00 profit, $5.50 fees -> net +$194.50
            TradeEntity(
                id = 1, recordType = RecordType.TRADE, dateEpochDay = day1, year = 2027, month = 1, dayOfMonth = 10,
                timeMinutes = 600, marketType = MarketType.FOREX, assetName = "EUR/USD",
                strategyId = 1L, strategyNameSnapshot = "Breakout",
                result = TradeResult.WIN, profitCents = 20000L, lossCents = 0L, feesCents = 550L
            ),
            // Loss: $75.00 loss, $2.50 fees -> net -$77.50
            TradeEntity(
                id = 2, recordType = RecordType.TRADE, dateEpochDay = day1, year = 2027, month = 1, dayOfMonth = 10,
                timeMinutes = 700, marketType = MarketType.FOREX, assetName = "GBP/USD",
                strategyId = 1L, strategyNameSnapshot = "Breakout",
                result = TradeResult.LOSS, profitCents = 0L, lossCents = 7500L, feesCents = 250L
            ),
            // Breakeven: $0 profit/loss, $2.00 fees -> net -$2.00 (excluded from win rate denominator!)
            TradeEntity(
                id = 3, recordType = RecordType.TRADE, dateEpochDay = day2, year = 2027, month = 1, dayOfMonth = 11,
                timeMinutes = 800, marketType = MarketType.CRYPTO, assetName = "BTC/USD",
                strategyId = null, strategyNameSnapshot = "Legacy Scalp",
                result = TradeResult.BREAKEVEN, profitCents = 0L, lossCents = 0L, feesCents = 200L
            ),
            // Analysis-only: must NOT affect trade counts or P/L
            TradeEntity(
                id = 4, recordType = RecordType.ANALYSIS_ONLY, dateEpochDay = day2, year = 2027, month = 1, dayOfMonth = 11,
                timeMinutes = 850, marketType = MarketType.CRYPTO, assetName = "ETH/USD",
                result = TradeResult.PENDING, profitCents = 99900L, lossCents = 0L, feesCents = 0L
            )
        )

        val summary = AnalyticsCalculator.calculateSummary(trades, listOf(s1))
        assertEquals(4, summary.totalRecords)
        assertEquals(1, summary.analysisOnlyCount)
        assertEquals(3, summary.totalTrades)
        assertEquals(1, summary.wins)
        assertEquals(1, summary.losses)
        assertEquals(1, summary.breakeven)
        assertEquals(50.0, summary.winRatePercent, 0.001)
        assertEquals(20000L, summary.grossProfitCents)
        assertEquals(7500L, summary.grossLossCents)
        assertEquals(1000L, summary.totalFeesCents)
        // Net = 200.00 - 75.00 - 10.00 = $115.00 (11500 cents)
        assertEquals(11500L, summary.netPnlCents)
        assertEquals(20000L, summary.avgWinCents)
        assertEquals(7500L, summary.avgLossCents)
        assertNotNull(summary.bestDay)
        assertEquals(day1, summary.bestDay?.dateEpochDay)
        assertEquals(day2, summary.worstDay?.dateEpochDay)

        // Both active "Breakout" and archived "Legacy Scalp" must be represented
        assertEquals(2, summary.strategyBreakdown.size)
    }
}
