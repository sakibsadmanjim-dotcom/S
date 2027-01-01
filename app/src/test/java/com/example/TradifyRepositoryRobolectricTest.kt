package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.data.local.TradeEntity
import com.example.data.local.TradifyDatabase
import com.example.data.repository.TradifyRepository
import com.example.data.storage.ScreenshotStorage
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TradifyRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: TradifyDatabase
    private lateinit var repo: TradifyRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = TradifyDatabase.createInMemory(context)
        repo = TradifyRepository(db, ScreenshotStorage(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `crud multiple trades and preserve snapshot on strategy delete`() = runTest {
        val stratId = repo.addStrategy("NY Open", "London/NY overlap breakout").getOrThrow()
        val today = DateUtils.toEpochDay(2027, 1, 15)

        val trade1Id = repo.saveTrade(
            existingId = null,
            rawTrade = TradeEntity(
                recordType = RecordType.TRADE,
                dateEpochDay = today,
                year = 2027,
                month = 1,
                dayOfMonth = 15,
                timeMinutes = 570,
                marketType = MarketType.FOREX,
                assetName = "eur/usd",
                strategyId = stratId,
                strategyNameSnapshot = "NY Open",
                result = TradeResult.WIN,
                profitCents = 15000L,
                lossCents = 5000L, // Must be cleared to 0L on WIN!
                feesCents = 400L
            ),
            newImageUris = emptyList(),
            removedScreenshotIds = emptySet()
        ).getOrThrow()

        val trade2Id = repo.saveTrade(
            existingId = null,
            rawTrade = TradeEntity(
                recordType = RecordType.TRADE,
                dateEpochDay = today,
                year = 2027,
                month = 1,
                dayOfMonth = 15,
                timeMinutes = 630,
                marketType = MarketType.CRYPTO,
                assetName = "BTC/USD",
                strategyId = stratId,
                strategyNameSnapshot = "NY Open",
                result = TradeResult.LOSS,
                profitCents = 2000L, // Must be cleared to 0L on LOSS!
                lossCents = 4500L,
                feesCents = 200L
            ),
            newImageUris = emptyList(),
            removedScreenshotIds = emptySet()
        ).getOrThrow()

        val allAfterInsert = repo.getAllTradesOnce()
        assertEquals(2, allAfterInsert.size)
        val t1 = repo.getTradeOnce(trade1Id)!!.trade
        assertEquals("EUR/USD", t1.assetName)
        assertEquals(15000L, t1.profitCents)
        assertEquals(0L, t1.lossCents)
        assertEquals(14600L, t1.netPnlCents())

        val t2 = repo.getTradeOnce(trade2Id)!!.trade
        assertEquals(0L, t2.profitCents)
        assertEquals(4500L, t2.lossCents)
        assertEquals(-4700L, t2.netPnlCents())

        // Rename strategy -> updates linked trades' snapshot
        repo.updateStrategy(stratId, "NY Momentum", "Updated").getOrThrow()
        assertEquals("NY Momentum", repo.getTradeOnce(trade1Id)!!.trade.strategyNameSnapshot)

        // Delete strategy -> preserves historical trades and snapshot name!
        repo.deleteStrategy(stratId).getOrThrow()
        val t1AfterDelete = repo.getTradeOnce(trade1Id)!!.trade
        assertNull(t1AfterDelete.strategyId)
        assertEquals("NY Momentum", t1AfterDelete.strategyNameSnapshot)

        // Delete one trade
        repo.deleteTrade(trade2Id).getOrThrow()
        assertEquals(1, repo.getAllTradesOnce().size)
        assertTrue(context.getString(R.string.app_name) == "TRADIFY")
    }
}
