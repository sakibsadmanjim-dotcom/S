package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeDirection
import com.example.core.model.TradeResult
import com.example.core.util.FormatUtils

@Entity(
    tableName = "strategies",
    indices = [Index(value = ["name"], unique = true)]
)
data class StrategyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trades",
    foreignKeys = [
        ForeignKey(
            entity = StrategyEntity::class,
            parentColumns = ["id"],
            childColumns = ["strategyId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["year", "month"]),
        Index(value = ["marketType"]),
        Index(value = ["strategyId"]),
        Index(value = ["result"])
    ]
)
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordType: RecordType = RecordType.TRADE,
    val dateEpochDay: Long,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val timeMinutes: Int, // 0..1439 minutes since midnight
    val marketType: MarketType = MarketType.FOREX,
    val assetName: String,
    val direction: TradeDirection = TradeDirection.BUY,
    val entryPrice: Double? = null,
    val exitPrice: Double? = null,
    val strategyId: Long? = null,
    val strategyNameSnapshot: String = "",
    val result: TradeResult = TradeResult.WIN,
    /** Integer USD cents (e.g. $125.50 = 12550L). Never negative. */
    val profitCents: Long = 0L,
    /** Integer USD cents (e.g. $45.00 = 4500L). Never negative. */
    val lossCents: Long = 0L,
    /** Integer USD cents for trading fees/commissions. Never negative. */
    val feesCents: Long = 0L,
    val currency: String = FormatUtils.DEFAULT_CURRENCY,
    val marketAnalysis: String = "",
    val entryReason: String = "",
    val mistakes: String = "",
    val lessonsLearned: String = "",
    val comments: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Exact integer-cent net P/L for this single record.
     * Analysis-only records always return 0L and never affect financial totals.
     * Winning trades contribute +profitCents - feesCents.
     * Losing trades contribute -lossCents - feesCents.
     * Breakeven trades contribute -feesCents.
     */
    fun netPnlCents(): Long {
        if (recordType != RecordType.TRADE) return 0L
        return when (result) {
            TradeResult.WIN -> profitCents - feesCents
            TradeResult.LOSS -> -lossCents - feesCents
            TradeResult.BREAKEVEN -> -feesCents
            TradeResult.PENDING -> 0L
        }
    }

    /** True only when this record represents a completed trade (Win, Loss, or Breakeven). */
    fun isCompletedTrade(): Boolean =
        recordType == RecordType.TRADE && result != TradeResult.PENDING
}

@Entity(
    tableName = "screenshots",
    foreignKeys = [
        ForeignKey(
            entity = TradeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tradeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tradeId"])]
)
data class ScreenshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tradeId: Long,
    val fileName: String,
    val originalName: String = "",
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class TradeWithScreenshots(
    @Embedded val trade: TradeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "tradeId"
    )
    val screenshots: List<ScreenshotEntity> = emptyList()
)
