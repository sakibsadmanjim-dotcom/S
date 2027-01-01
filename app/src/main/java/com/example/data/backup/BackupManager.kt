package com.example.data.backup

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.core.model.DateFormatOption
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeDirection
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.ScreenshotEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.TradifyRepository
import com.example.domain.AnalyticsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupPreview(
    val exportedAt: Long,
    val schemaVersion: Int,
    val strategyCount: Int,
    val tradeCount: Int,
    val screenshotCount: Int,
    val missingScreenshotFiles: Int,
    val strategies: List<StrategyEntity>,
    val trades: List<TradeEntity>,
    val screenshots: List<ScreenshotEntity>,
    val preferences: AppPreferences?
)

/**
 * Fully offline Backup & Restore manager supporting:
 * - Full ZIP archive (Room JSON + app-private screenshots + preferences)
 * - Validated restore with Zip Slip protection and pre-restore confirmation summary
 * - RFC 4180 CSV export formatted in USD
 * - Multi-page native Android PdfDocument report formatted in USD
 */
class BackupManager(
    private val context: Context,
    private val repository: TradifyRepository,
    private val preferencesRepository: PreferencesRepository
) {
    companion object {
        const val APP_SIGNATURE = "TRADIFY"
        const val BACKUP_SCHEMA_VERSION = 2
        const val ENTRY_MANIFEST = "manifest.json"
        const val ENTRY_DATA = "data.json"
        const val SCREENSHOT_DIR_PREFIX = "screenshots/"
    }

    suspend fun exportZipBackup(targetUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val strategies = repository.getAllStrategiesOnce()
            val trades = repository.getAllTradesOnce()
            val screenshots = repository.getAllScreenshotsOnce()
            val prefs = preferencesRepository.current()

            val manifestJson = JSONObject().apply {
                put("app", APP_SIGNATURE)
                put("schemaVersion", BACKUP_SCHEMA_VERSION)
                put("currency", FormatUtils.DEFAULT_CURRENCY)
                put("exportedAt", System.currentTimeMillis())
                put("strategyCount", strategies.size)
                put("tradeCount", trades.size)
                put("screenshotCount", screenshots.size)
            }

            val dataJson = JSONObject().apply {
                put("strategies", JSONArray().apply {
                    strategies.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("description", s.description)
                            put("createdAt", s.createdAt)
                            put("updatedAt", s.updatedAt)
                        })
                    }
                })
                put("trades", JSONArray().apply {
                    trades.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("recordType", t.recordType.name)
                            put("dateEpochDay", t.dateEpochDay)
                            put("year", t.year)
                            put("month", t.month)
                            put("dayOfMonth", t.dayOfMonth)
                            put("timeMinutes", t.timeMinutes)
                            put("marketType", t.marketType.name)
                            put("assetName", t.assetName)
                            put("direction", t.direction.name)
                            if (t.entryPrice != null) put("entryPrice", t.entryPrice) else put("entryPrice", JSONObject.NULL)
                            if (t.exitPrice != null) put("exitPrice", t.exitPrice) else put("exitPrice", JSONObject.NULL)
                            if (t.strategyId != null) put("strategyId", t.strategyId) else put("strategyId", JSONObject.NULL)
                            put("strategyNameSnapshot", t.strategyNameSnapshot)
                            put("result", t.result.name)
                            put("profitCents", t.profitCents)
                            put("lossCents", t.lossCents)
                            put("feesCents", t.feesCents)
                            put("currency", FormatUtils.DEFAULT_CURRENCY)
                            put("marketAnalysis", t.marketAnalysis)
                            put("entryReason", t.entryReason)
                            put("mistakes", t.mistakes)
                            put("lessonsLearned", t.lessonsLearned)
                            put("comments", t.comments)
                            put("createdAt", t.createdAt)
                            put("updatedAt", t.updatedAt)
                        })
                    }
                })
                put("screenshots", JSONArray().apply {
                    screenshots.forEach { sh ->
                        put(JSONObject().apply {
                            put("id", sh.id)
                            put("tradeId", sh.tradeId)
                            put("fileName", sh.fileName)
                            put("originalName", sh.originalName)
                            put("mimeType", sh.mimeType)
                            put("sizeBytes", sh.sizeBytes)
                            put("createdAt", sh.createdAt)
                        })
                    }
                })
                put("preferences", JSONObject().apply {
                    put("darkMode", prefs.darkMode)
                    put("currency", FormatUtils.DEFAULT_CURRENCY)
                    put("dateFormat", prefs.dateFormat.name)
                    put("use24HourTime", prefs.use24HourTime)
                    put("defaultMarket", prefs.defaultMarket.name)
                })
            }

            val outStream = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Could not open backup destination.")

            var bundledImages = 0
            ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
                zip.putNextEntry(ZipEntry(ENTRY_MANIFEST))
                zip.write(manifestJson.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(ENTRY_DATA))
                zip.write(dataJson.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                for (shot in screenshots) {
                    val file = repository.screenshotStorage.fileFor(shot.fileName)
                    if (file.exists() && file.isFile) {
                        zip.putNextEntry(ZipEntry(SCREENSHOT_DIR_PREFIX + file.name))
                        FileInputStream(file).use { it.copyTo(zip) }
                        zip.closeEntry()
                        bundledImages++
                    }
                }
            }

            "Backed up ${strategies.size} strategies, ${trades.size} records, and $bundledImages screenshots."
        }
    }

    /**
     * Parses and validates a ZIP backup archive without modifying existing data.
     */
    suspend fun inspectZipBackup(sourceUri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Could not open backup file.")

            var manifestText: String? = null
            var dataText: String? = null
            val imageNamesInZip = mutableSetOf<String>()

            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (name.contains("..")) throw SecurityException("Invalid archive path detected.")
                    when {
                        name == ENTRY_MANIFEST -> manifestText = readEntryUtf8(zip)
                        name == ENTRY_DATA -> dataText = readEntryUtf8(zip)
                        name.startsWith(SCREENSHOT_DIR_PREFIX) && !entry.isDirectory -> {
                            imageNamesInZip.add(File(name).name)
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val mText = manifestText ?: throw IllegalArgumentException("Missing manifest.json in backup archive.")
            val dText = dataText ?: throw IllegalArgumentException("Missing data.json in backup archive.")

            val manifest = JSONObject(mText)
            if (manifest.optString("app") != APP_SIGNATURE) {
                throw IllegalArgumentException("This file is not a valid TRADIFY backup archive.")
            }

            val data = JSONObject(dText)
            val strategies = parseStrategies(data.optJSONArray("strategies") ?: JSONArray())
            val trades = parseTrades(data.optJSONArray("trades") ?: JSONArray())
            val screenshots = parseScreenshots(data.optJSONArray("screenshots") ?: JSONArray())
            val prefs = data.optJSONObject("preferences")?.let { p ->
                AppPreferences(
                    darkMode = p.optBoolean("darkMode", true),
                    currency = FormatUtils.DEFAULT_CURRENCY,
                    dateFormat = runCatching { DateFormatOption.valueOf(p.optString("dateFormat")) }
                        .getOrDefault(DateFormatOption.TEXT),
                    use24HourTime = p.optBoolean("use24HourTime", false),
                    defaultMarket = runCatching { MarketType.valueOf(p.optString("defaultMarket")) }
                        .getOrDefault(MarketType.FOREX)
                )
            }

            val missing = screenshots.count { it.fileName !in imageNamesInZip }

            BackupPreview(
                exportedAt = manifest.optLong("exportedAt", 0L),
                schemaVersion = manifest.optInt("schemaVersion", 1),
                strategyCount = strategies.size,
                tradeCount = trades.size,
                screenshotCount = screenshots.size,
                missingScreenshotFiles = missing,
                strategies = strategies,
                trades = trades,
                screenshots = screenshots,
                preferences = prefs
            )
        }
    }

    /**
     * Restores a previously validated ZIP backup, extracting screenshots safely with Zip Slip protection
     * and atomically replacing Room database contents.
     */
    suspend fun restoreZipBackup(sourceUri: Uri, preview: BackupPreview): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            try {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Could not open backup archive for restore.")

                val stagingCanonical = stagingDir.canonicalPath + File.separator
                var restoredImages = 0
                val validShotNames = preview.screenshots.map { it.fileName }.toSet()

                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    var entry: ZipEntry? = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (name.startsWith(SCREENSHOT_DIR_PREFIX) && !entry.isDirectory) {
                            val baseName = File(name).name
                            if (baseName in validShotNames) {
                                val targetFile = File(stagingDir, baseName)
                                if (!targetFile.canonicalPath.startsWith(stagingCanonical)) {
                                    throw SecurityException("Blocked unsafe path in backup archive.")
                                }
                                FileOutputStream(targetFile).use { zip.copyTo(it) }
                                restoredImages++
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }

                // Atomically replace DB records first
                repository.replaceAllData(
                    strategies = preview.strategies,
                    trades = preview.trades,
                    screenshots = preview.screenshots
                )

                // Replace app-private screenshot files
                repository.screenshotStorage.clearAll()
                stagingDir.listFiles()?.forEach { src ->
                    val dest = repository.screenshotStorage.fileFor(src.name)
                    FileInputStream(src).use { inputStream ->
                        FileOutputStream(dest).use { outStream -> inputStream.copyTo(outStream) }
                    }
                }

                preview.preferences?.let { preferencesRepository.restoreFromBackup(it) }

                "Restored ${preview.strategyCount} strategies, ${preview.tradeCount} records, and $restoredImages screenshots."
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    suspend fun exportCsv(targetUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trades = repository.getAllTradesOnce().sortedWith(
                compareByDescending<TradeEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes }
            )
            val prefs = preferencesRepository.current()
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Could not open CSV destination.")

            OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                writer.write("Trade Date,Trade Time,Type,Market,Asset,Direction,Strategy,Result,Entry Price,Exit Price,Profit (USD),Loss (USD),Fees (USD),Net P/L (USD),Market Analysis,Entry Reason,Mistakes,Lessons Learned,Comments\n")
                for (t in trades) {
                    val dateStr = DateUtils.formatDate(t.dateEpochDay, prefs.dateFormat)
                    val timeStr = DateUtils.formatTime(t.timeMinutes, prefs.use24HourTime)
                    val fields = listOf(
                        dateStr,
                        timeStr,
                        t.recordType.label,
                        t.marketType.label,
                        t.assetName,
                        t.direction.label,
                        t.strategyNameSnapshot,
                        t.result.label,
                        t.entryPrice?.toString() ?: "",
                        t.exitPrice?.toString() ?: "",
                        FormatUtils.formatUsd(t.profitCents, showSign = false),
                        FormatUtils.formatUsd(t.lossCents, showSign = false),
                        FormatUtils.formatUsd(t.feesCents, showSign = false),
                        FormatUtils.formatUsd(t.netPnlCents(), showSign = true),
                        t.marketAnalysis,
                        t.entryReason,
                        t.mistakes,
                        t.lessonsLearned,
                        t.comments
                    )
                    writer.write(fields.joinToString(",") { escapeCsv(it) })
                    writer.write("\n")
                }
            }
            "Exported ${trades.size} records to USD CSV report."
        }
    }

    suspend fun exportPdf(targetUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trades = repository.getAllTradesOnce().sortedWith(
                compareByDescending<TradeEntity> { it.dateEpochDay }.thenByDescending { it.timeMinutes }
            )
            val strategies = repository.getAllStrategiesOnce()
            val prefs = preferencesRepository.current()
            val summary = AnalyticsCalculator.calculateSummary(trades, strategies)

            val pdf = PdfDocument()
            val pageWidth = 595 // A4 points
            val pageHeight = 842
            val margin = 36f
            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 44f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A1120")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9.5f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A1120")
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 8.2f
            }
            val headerRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E1525")
            }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 7.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val profitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#059669")
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val lossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E11D48")
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 0.7f
            }

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > pageHeight - 40f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 44f
                }
            }

            // Header
            canvas.drawText("TRADIFY — Trading Performance Report (USD)", margin, y, titlePaint)
            y += 16f
            val todayStr = DateUtils.formatDate(DateUtils.today(), prefs.dateFormat)
            canvas.drawText("Generated: $todayStr  •  Currency: USD ($)  •  Offline Local Journal", margin, y, subPaint)
            y += 18f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            // Summary Grid
            canvas.drawText("Performance Summary", margin, y, sectionPaint)
            y += 14f
            val summaryPairs = listOf(
                "Total Records" to summary.totalRecords.toString(),
                "Completed Trades" to summary.totalTrades.toString(),
                "Wins / Losses / BE" to "${summary.wins} / ${summary.losses} / ${summary.breakeven}",
                "Win Rate" to FormatUtils.formatPercent(summary.winRatePercent),
                "Gross Profit" to FormatUtils.formatUsd(summary.grossProfitCents),
                "Gross Loss" to FormatUtils.formatUsd(summary.grossLossCents),
                "Total Fees" to FormatUtils.formatUsd(summary.totalFeesCents),
                "Net Profit/Loss" to FormatUtils.formatUsd(summary.netPnlCents, showSign = true),
                "Average Win" to FormatUtils.formatUsd(summary.avgWinCents),
                "Average Loss" to FormatUtils.formatUsd(summary.avgLossCents)
            )
            summaryPairs.chunked(2).forEach { row ->
                val left = row[0]
                canvas.drawText("${left.first}: ${left.second}", margin, y, bodyPaint)
                if (row.size > 1) {
                    val right = row[1]
                    val paint = when {
                        right.first == "Net Profit/Loss" && summary.netPnlCents > 0 -> profitPaint
                        right.first == "Net Profit/Loss" && summary.netPnlCents < 0 -> lossPaint
                        else -> bodyPaint
                    }
                    canvas.drawText("${right.first}: ${right.second}", pageWidth / 2f, y, paint)
                }
                y += 13f
            }
            y += 10f

            // Strategy Summary
            if (summary.strategyBreakdown.isNotEmpty()) {
                newPageIfNeeded(40f)
                canvas.drawText("Strategy Breakdown (USD)", margin, y, sectionPaint)
                y += 12f
                summary.strategyBreakdown.take(12).forEach { sp ->
                    newPageIfNeeded(14f)
                    val line = "${sp.strategyName.take(26)}  |  Trades: ${sp.totalTrades}  |  WR: ${FormatUtils.formatPercent(sp.winRatePercent)}  |  Net: ${FormatUtils.formatUsd(sp.netPnlCents, showSign = true)}"
                    canvas.drawText(line, margin, y, if (sp.netPnlCents > 0) profitPaint else if (sp.netPnlCents < 0) lossPaint else bodyPaint)
                    y += 12f
                }
                y += 10f
            }

            // Trade Log Table
            newPageIfNeeded(50f)
            canvas.drawText("Trade & Analysis Log", margin, y, sectionPaint)
            y += 10f

            val cols = floatArrayOf(margin, 88f, 126f, 162f, 214f, 278f, 326f, 384f, 442f, 492f)
            val headers = arrayOf("Date", "Time", "Mkt", "Asset", "Strategy", "Result", "Profit", "Loss", "Fees", "Net P/L")
            val tableBodyPaint = Paint(bodyPaint).apply { textSize = 7.1f }
            val tableProfitPaint = Paint(profitPaint).apply { textSize = 7.1f }
            val tableLossPaint = Paint(lossPaint).apply { textSize = 7.1f }

            fun drawTableHeader() {
                canvas.drawRect(margin, y, pageWidth - margin, y + 18f, headerRowPaint)
                headers.forEachIndexed { i, h ->
                    canvas.drawText(h, cols[i] + 2f, y + 12f, headerTextPaint)
                }
                y += 22f
            }

            drawTableHeader()

            if (trades.isEmpty()) {
                canvas.drawText("No trading records available.", margin, y + 8f, subPaint)
            } else {
                for (t in trades) {
                    if (y + 18f > pageHeight - 36f) {
                        pdf.finishPage(page)
                        pageNum++
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                        canvas = page.canvas
                        y = 40f
                        drawTableHeader()
                    }
                    val dateStr = DateUtils.formatDate(t.dateEpochDay, DateFormatOption.ISO)
                    val timeStr = DateUtils.formatTime(t.timeMinutes, prefs.use24HourTime)
                    val net = t.netPnlCents()
                    val rowValues = arrayOf(
                        dateStr,
                        timeStr.take(8),
                        t.marketType.shortLabel,
                        t.assetName.take(9),
                        t.strategyNameSnapshot.ifBlank { "—" }.take(11),
                        t.result.label.take(9),
                        FormatUtils.formatUsd(t.profitCents),
                        FormatUtils.formatUsd(t.lossCents),
                        FormatUtils.formatUsd(t.feesCents),
                        FormatUtils.formatUsd(net, showSign = true)
                    )
                    rowValues.forEachIndexed { i, v ->
                        val p = if (i == 9) {
                            when {
                                net > 0L -> tableProfitPaint
                                net < 0L -> tableLossPaint
                                else -> tableBodyPaint
                            }
                        } else tableBodyPaint
                        canvas.drawText(v, cols[i] + 2f, y + 8f, p)
                    }
                    y += 12f
                    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                    y += 6f
                }
            }

            pdf.finishPage(page)
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Could not open PDF destination.")
            out.use { pdf.writeTo(it) }
            pdf.close()

            "Exported $pageNum-page PDF report (${trades.size} records, USD)."
        }
    }

    private fun readEntryUtf8(zip: ZipInputStream): String {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var read: Int
        while (zip.read(buffer).also { read = it } != -1) {
            baos.write(buffer, 0, read)
        }
        return baos.toString("UTF-8")
    }

    private fun parseStrategies(arr: JSONArray): List<StrategyEntity> {
        val list = mutableListOf<StrategyEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                StrategyEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun parseTrades(arr: JSONArray): List<TradeEntity> {
        val list = mutableListOf<TradeEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val epoch = o.getLong("dateEpochDay")
            val date = DateUtils.fromEpochDay(epoch)
            // Support both integer-cent fields and legacy double fields safely
            val profitCents = if (o.has("profitCents")) o.optLong("profitCents", 0L)
            else FormatUtils.doubleToCents(o.optDouble("profitAmount", 0.0))
            val lossCents = if (o.has("lossCents")) o.optLong("lossCents", 0L)
            else FormatUtils.doubleToCents(o.optDouble("lossAmount", 0.0))
            val feesCents = if (o.has("feesCents")) o.optLong("feesCents", 0L)
            else FormatUtils.doubleToCents(o.optDouble("fees", 0.0))

            list.add(
                TradeEntity(
                    id = o.optLong("id", 0L),
                    recordType = runCatching { RecordType.valueOf(o.optString("recordType")) }.getOrDefault(RecordType.TRADE),
                    dateEpochDay = epoch,
                    year = date.year,
                    month = date.month,
                    dayOfMonth = date.day,
                    timeMinutes = o.optInt("timeMinutes", 0),
                    marketType = runCatching { MarketType.valueOf(o.optString("marketType")) }.getOrDefault(MarketType.OTHER),
                    assetName = o.optString("assetName", "UNKNOWN"),
                    direction = runCatching { TradeDirection.valueOf(o.optString("direction")) }.getOrDefault(TradeDirection.BUY),
                    entryPrice = if (o.isNull("entryPrice")) null else o.optDouble("entryPrice"),
                    exitPrice = if (o.isNull("exitPrice")) null else o.optDouble("exitPrice"),
                    strategyId = if (o.isNull("strategyId")) null else o.optLong("strategyId"),
                    strategyNameSnapshot = o.optString("strategyNameSnapshot", ""),
                    result = runCatching { TradeResult.valueOf(o.optString("result")) }.getOrDefault(TradeResult.PENDING),
                    profitCents = profitCents.coerceAtLeast(0L),
                    lossCents = lossCents.coerceAtLeast(0L),
                    feesCents = feesCents.coerceAtLeast(0L),
                    currency = FormatUtils.DEFAULT_CURRENCY,
                    marketAnalysis = o.optString("marketAnalysis", ""),
                    entryReason = o.optString("entryReason", ""),
                    mistakes = o.optString("mistakes", ""),
                    lessonsLearned = o.optString("lessonsLearned", ""),
                    comments = o.optString("comments", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun parseScreenshots(arr: JSONArray): List<ScreenshotEntity> {
        val list = mutableListOf<ScreenshotEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ScreenshotEntity(
                    id = o.optLong("id", 0L),
                    tradeId = o.getLong("tradeId"),
                    fileName = File(o.getString("fileName")).name,
                    originalName = o.optString("originalName", ""),
                    mimeType = o.optString("mimeType", "image/jpeg"),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
