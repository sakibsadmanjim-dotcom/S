package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StrategyDao {
    @Query("SELECT * FROM strategies ORDER BY name COLLATE NOCASE ASC")
    fun getAllStrategies(): Flow<List<StrategyEntity>>

    @Query("SELECT * FROM strategies ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllStrategiesOnce(): List<StrategyEntity>

    @Query("SELECT * FROM strategies WHERE id = :id LIMIT 1")
    suspend fun getStrategyById(id: Long): StrategyEntity?

    @Query("SELECT * FROM strategies WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getStrategyByName(name: String): StrategyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStrategy(strategy: StrategyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrategies(strategies: List<StrategyEntity>)

    @Update
    suspend fun updateStrategy(strategy: StrategyEntity)

    @Query("DELETE FROM strategies WHERE id = :id")
    suspend fun deleteStrategyById(id: Long)

    @Query("DELETE FROM strategies")
    suspend fun deleteAll()
}

@Dao
interface TradeDao {
    @Transaction
    @Query("SELECT * FROM trades ORDER BY dateEpochDay DESC, timeMinutes DESC, createdAt DESC")
    fun getAllTradesWithScreenshots(): Flow<List<TradeWithScreenshots>>

    @Query("SELECT * FROM trades ORDER BY dateEpochDay DESC, timeMinutes DESC, createdAt DESC")
    suspend fun getAllTradesOnce(): List<TradeEntity>

    @Transaction
    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    fun observeTradeWithScreenshots(id: Long): Flow<TradeWithScreenshots?>

    @Transaction
    @Query("SELECT * FROM trades WHERE id = :id LIMIT 1")
    suspend fun getTradeWithScreenshotsOnce(id: Long): TradeWithScreenshots?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrades(trades: List<TradeEntity>)

    @Update
    suspend fun updateTrade(trade: TradeEntity)

    @Delete
    suspend fun deleteTrade(trade: TradeEntity)

    @Query("DELETE FROM trades WHERE id = :id")
    suspend fun deleteTradeById(id: Long)

    @Query("UPDATE trades SET strategyNameSnapshot = :newName WHERE strategyId = :strategyId")
    suspend fun updateStrategySnapshotName(strategyId: Long, newName: String)

    @Query("DELETE FROM trades")
    suspend fun deleteAll()
}

@Dao
interface ScreenshotDao {
    @Query("SELECT * FROM screenshots ORDER BY createdAt DESC")
    fun getAllScreenshots(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots ORDER BY createdAt DESC")
    suspend fun getAllScreenshotsOnce(): List<ScreenshotEntity>

    @Query("SELECT * FROM screenshots WHERE tradeId = :tradeId ORDER BY createdAt ASC")
    suspend fun getScreenshotsForTrade(tradeId: Long): List<ScreenshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreenshots(screenshots: List<ScreenshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreenshot(screenshot: ScreenshotEntity): Long

    @Query("DELETE FROM screenshots WHERE id = :id")
    suspend fun deleteScreenshotById(id: Long)

    @Query("DELETE FROM screenshots WHERE tradeId = :tradeId")
    suspend fun deleteScreenshotsForTrade(tradeId: Long)

    @Query("DELETE FROM screenshots")
    suspend fun deleteAll()
}
