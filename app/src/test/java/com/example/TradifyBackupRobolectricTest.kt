package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.data.backup.BackupManager
import com.example.data.local.TradeEntity
import com.example.data.local.TradifyDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.TradifyRepository
import com.example.data.storage.ScreenshotStorage
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TradifyBackupRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: TradifyDatabase
    private lateinit var storage: ScreenshotStorage
    private lateinit var repo: TradifyRepository
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var backupManager: BackupManager
    private lateinit var tempDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = TradifyDatabase.createInMemory(context)
        storage = ScreenshotStorage(context)
        repo = TradifyRepository(db, storage)
        prefsRepo = PreferencesRepository(context)
        backupManager = BackupManager(context, repo, prefsRepo)
        tempDir = File(context.cacheDir, "backup_test_${System.currentTimeMillis()}").apply { mkdirs() }
    }

    @After
    fun teardown() {
        db.close()
        kotlinx.coroutines.runBlocking { storage.clearAll() }
        tempDir.deleteRecursively()
    }

    @Test
    fun `zip backup restore and csv export preserve exact usd cents and screenshots`() = runTest {
        val stratId = repo.addStrategy("ICT Silver Bullet", "AM session setup").getOrThrow()

        // Create a dummy screenshot file URI to mimic Photo Picker output
        val sampleImg = File(tempDir, "chart_sample.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }
        val day = DateUtils.toEpochDay(2027, 1, 20)

        repo.saveTrade(
            existingId = null,
            rawTrade = TradeEntity(
                recordType = RecordType.TRADE,
                dateEpochDay = day,
                year = 2027,
                month = 1,
                dayOfMonth = 20,
                timeMinutes = 615,
                marketType = MarketType.FOREX,
                assetName = "XAU/USD",
                strategyId = stratId,
                strategyNameSnapshot = "ICT Silver Bullet",
                result = TradeResult.WIN,
                profitCents = 125050L, // $1,250.50
                lossCents = 0L,
                feesCents = 1525L,     // $15.25
                marketAnalysis = "Clean liquidity sweep"
            ),
            newImageUris = listOf(Uri.fromFile(sampleImg)),
            removedScreenshotIds = emptySet()
        ).getOrThrow()

        // Export ZIP
        val zipFile = File(tempDir, "tradify_test.zip")
        val exportZipRes = backupManager.exportZipBackup(Uri.fromFile(zipFile))
        assertTrue(exportZipRes.isSuccess)
        assertTrue(zipFile.exists() && zipFile.length() > 0L)

        // Export CSV & confirm USD formatting
        val csvFile = File(tempDir, "tradify_test.csv")
        val exportCsvRes = backupManager.exportCsv(Uri.fromFile(csvFile))
        assertTrue(exportCsvRes.isSuccess)
        val csvText = csvFile.readText(Charsets.UTF_8)
        assertTrue("CSV must include USD profit", csvText.contains("\"$1,250.50\""))
        assertTrue("CSV must include USD fees", csvText.contains("$15.25"))
        assertTrue("CSV must include USD net P/L", csvText.contains("\"+$1,235.25\""))

        // Reject corrupt archive
        val corruptZip = File(tempDir, "bad.zip").apply { writeText("not a valid zip") }
        assertTrue(backupManager.inspectZipBackup(Uri.fromFile(corruptZip)).isFailure)

        // Wipe local DB and screenshots, then validate & restore from ZIP
        repo.replaceAllData(emptyList(), emptyList(), emptyList())
        storage.clearAll()
        assertEquals(0, repo.getAllTradesOnce().size)

        val preview = backupManager.inspectZipBackup(Uri.fromFile(zipFile)).getOrThrow()
        assertEquals(1, preview.strategyCount)
        assertEquals(1, preview.tradeCount)
        assertEquals(1, preview.screenshotCount)
        assertEquals(0, preview.missingScreenshotFiles)

        val restoreRes = backupManager.restoreZipBackup(Uri.fromFile(zipFile), preview)
        assertTrue(restoreRes.isSuccess)

        val restoredTrades = repo.getAllTradesOnce()
        assertEquals(1, restoredTrades.size)
        assertEquals(125050L, restoredTrades[0].profitCents)
        assertEquals(1525L, restoredTrades[0].feesCents)
        assertEquals(123525L, restoredTrades[0].netPnlCents())

        val restoredShots = repo.getAllScreenshotsOnce()
        assertEquals(1, restoredShots.size)
        assertTrue(storage.exists(restoredShots[0].fileName))
    }
}
