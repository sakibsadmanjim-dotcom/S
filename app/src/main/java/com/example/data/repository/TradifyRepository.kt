package com.example.data.repository

import android.net.Uri
import androidx.room.withTransaction
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.ScreenshotEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeWithScreenshots
import com.example.data.local.TradifyDatabase
import com.example.data.storage.ScreenshotStorage
import kotlinx.coroutines.flow.Flow

class TradifyRepository(
    private val database: TradifyDatabase,
    val screenshotStorage: ScreenshotStorage
) {
    private val strategyDao = database.strategyDao()
    private val tradeDao = database.tradeDao()
    private val screenshotDao = database.screenshotDao()

    val allTrades: Flow<List<TradeWithScreenshots>> = tradeDao.getAllTradesWithScreenshots()
    val allStrategies: Flow<List<StrategyEntity>> = strategyDao.getAllStrategies()
    val allScreenshots: Flow<List<ScreenshotEntity>> = screenshotDao.getAllScreenshots()

    fun observeTrade(tradeId: Long): Flow<TradeWithScreenshots?> =
        tradeDao.observeTradeWithScreenshots(tradeId)

    suspend fun getTradeOnce(tradeId: Long): TradeWithScreenshots? =
        tradeDao.getTradeWithScreenshotsOnce(tradeId)

    suspend fun getAllTradesOnce(): List<TradeEntity> = tradeDao.getAllTradesOnce()
    suspend fun getAllStrategiesOnce(): List<StrategyEntity> = strategyDao.getAllStrategiesOnce()
    suspend fun getAllScreenshotsOnce(): List<ScreenshotEntity> = screenshotDao.getAllScreenshotsOnce()

    suspend fun addStrategy(name: String, description: String): Result<Long> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Strategy name cannot be empty." }
        val existing = strategyDao.getStrategyByName(trimmed)
        if (existing != null) {
            throw IllegalStateException("A strategy named \"$trimmed\" already exists.")
        }
        val now = System.currentTimeMillis()
        strategyDao.insertStrategy(
            StrategyEntity(
                name = trimmed,
                description = description.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateStrategy(id: Long, name: String, description: String): Result<Unit> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Strategy name cannot be empty." }
        val conflict = strategyDao.getStrategyByName(trimmed)
        if (conflict != null && conflict.id != id) {
            throw IllegalStateException("Another strategy named \"$trimmed\" already exists.")
        }
        val existing = strategyDao.getStrategyById(id)
            ?: throw IllegalStateException("Strategy not found.")
        database.withTransaction {
            strategyDao.updateStrategy(
                existing.copy(
                    name = trimmed,
                    description = description.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            // Keep linked trades' snapshot aligned with the renamed active strategy
            tradeDao.updateStrategySnapshotName(id, trimmed)
        }
    }

    suspend fun deleteStrategy(id: Long): Result<Unit> = runCatching {
        // ForeignKey onDelete = SET_NULL keeps historical trade records and strategyNameSnapshot intact
        strategyDao.deleteStrategyById(id)
    }

    /**
     * Validates and saves a trade or analysis record along with any newly picked screenshots
     * and removal of deleted existing screenshots.
     */
    suspend fun saveTrade(
        existingId: Long?,
        rawTrade: TradeEntity,
        newImageUris: List<Uri>,
        removedScreenshotIds: Set<Long>
    ): Result<Long> = runCatching {
        // Synchronize year, month, dayOfMonth directly from dateEpochDay
        val date = DateUtils.fromEpochDay(rawTrade.dateEpochDay)
        val normalizedTrade = normalizeFinancials(
            rawTrade.copy(
                id = existingId ?: 0L,
                year = date.year,
                month = date.month,
                dayOfMonth = date.day,
                assetName = rawTrade.assetName.trim().uppercase(),
                currency = FormatUtils.DEFAULT_CURRENCY,
                updatedAt = System.currentTimeMillis(),
                createdAt = if (existingId == null) System.currentTimeMillis() else rawTrade.createdAt
            )
        )

        require(normalizedTrade.assetName.isNotBlank()) { "Asset / trading pair is required." }
        require(normalizedTrade.profitCents >= 0L) { "Profit amount cannot be negative." }
        require(normalizedTrade.lossCents >= 0L) { "Loss amount cannot be negative." }
        require(normalizedTrade.feesCents >= 0L) { "Fees cannot be negative." }

        // Copy picked images into app-private storage before DB transaction
        val copiedFiles = mutableListOf<ScreenshotEntity>()
        val tempFileNames = mutableListOf<String>()

        try {
            for (uri in newImageUris) {
                val stored = screenshotStorage.copyFromUri(uri) ?: continue
                tempFileNames.add(stored.fileName)
                copiedFiles.add(
                    ScreenshotEntity(
                        tradeId = 0L,
                        fileName = stored.fileName,
                        originalName = stored.originalName,
                        mimeType = stored.mimeType,
                        sizeBytes = stored.sizeBytes,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }

            val removedFilesToDelete = mutableListOf<String>()

            val savedTradeId = database.withTransaction {
                val tradeId = if (existingId == null) {
                    tradeDao.insertTrade(normalizedTrade)
                } else {
                    tradeDao.updateTrade(normalizedTrade)
                    existingId
                }

                if (removedScreenshotIds.isNotEmpty()) {
                    val existingShots = screenshotDao.getScreenshotsForTrade(tradeId)
                    for (shot in existingShots) {
                        if (shot.id in removedScreenshotIds) {
                            removedFilesToDelete.add(shot.fileName)
                            screenshotDao.deleteScreenshotById(shot.id)
                        }
                    }
                }

                if (copiedFiles.isNotEmpty()) {
                    screenshotDao.insertScreenshots(copiedFiles.map { it.copy(tradeId = tradeId) })
                }

                tradeId
            }

            for (fn in removedFilesToDelete) {
                screenshotStorage.deleteFile(fn)
            }

            savedTradeId
        } catch (e: Exception) {
            // Rollback orphaned image copies on DB failure
            for (fn in tempFileNames) {
                screenshotStorage.deleteFile(fn)
            }
            throw e
        }
    }

    suspend fun deleteTrade(tradeId: Long): Result<Unit> = runCatching {
        val shots = screenshotDao.getScreenshotsForTrade(tradeId)
        database.withTransaction {
            tradeDao.deleteTradeById(tradeId)
        }
        shots.forEach { screenshotStorage.deleteFile(it.fileName) }
    }

    suspend fun getDatabaseSizeBytes(): Long {
        val dbFile = database.openHelper.readableDatabase.path?.let { java.io.File(it) }
        return if (dbFile != null && dbFile.exists()) dbFile.length() else 0L
    }

    suspend fun getScreenshotsSizeBytes(): Long = screenshotStorage.totalStorageBytes()

    suspend fun replaceAllData(
        strategies: List<StrategyEntity>,
        trades: List<TradeEntity>,
        screenshots: List<ScreenshotEntity>
    ) {
        database.withTransaction {
            screenshotDao.deleteAll()
            tradeDao.deleteAll()
            strategyDao.deleteAll()
            if (strategies.isNotEmpty()) strategyDao.insertStrategies(strategies)
            if (trades.isNotEmpty()) tradeDao.insertTrades(trades.map { normalizeFinancials(it) })
            if (screenshots.isNotEmpty()) screenshotDao.insertScreenshots(screenshots)
        }
    }

    private fun normalizeFinancials(trade: TradeEntity): TradeEntity {
        if (trade.recordType == RecordType.ANALYSIS_ONLY) {
            return trade.copy(
                result = TradeResult.PENDING,
                profitCents = 0L,
                lossCents = 0L,
                feesCents = 0L,
                currency = FormatUtils.DEFAULT_CURRENCY
            )
        }
        return when (trade.result) {
            TradeResult.WIN -> trade.copy(
                profitCents = trade.profitCents.coerceAtLeast(0L),
                lossCents = 0L,
                feesCents = trade.feesCents.coerceAtLeast(0L),
                currency = FormatUtils.DEFAULT_CURRENCY
            )
            TradeResult.LOSS -> trade.copy(
                profitCents = 0L,
                lossCents = trade.lossCents.coerceAtLeast(0L),
                feesCents = trade.feesCents.coerceAtLeast(0L),
                currency = FormatUtils.DEFAULT_CURRENCY
            )
            TradeResult.BREAKEVEN -> trade.copy(
                profitCents = 0L,
                lossCents = 0L,
                feesCents = trade.feesCents.coerceAtLeast(0L),
                currency = FormatUtils.DEFAULT_CURRENCY
            )
            TradeResult.PENDING -> trade.copy(
                result = TradeResult.BREAKEVEN,
                profitCents = 0L,
                lossCents = 0L,
                feesCents = trade.feesCents.coerceAtLeast(0L),
                currency = FormatUtils.DEFAULT_CURRENCY
            )
        }
    }
}
