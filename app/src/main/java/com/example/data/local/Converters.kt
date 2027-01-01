package com.example.data.local

import androidx.room.TypeConverter
import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeDirection
import com.example.core.model.TradeResult

class Converters {
    @TypeConverter fun fromRecordType(value: RecordType): String = value.name
    @TypeConverter fun toRecordType(value: String): RecordType =
        runCatching { RecordType.valueOf(value) }.getOrDefault(RecordType.TRADE)

    @TypeConverter fun fromMarketType(value: MarketType): String = value.name
    @TypeConverter fun toMarketType(value: String): MarketType =
        runCatching { MarketType.valueOf(value) }.getOrDefault(MarketType.OTHER)

    @TypeConverter fun fromTradeDirection(value: TradeDirection): String = value.name
    @TypeConverter fun toTradeDirection(value: String): TradeDirection =
        runCatching { TradeDirection.valueOf(value) }.getOrDefault(TradeDirection.BUY)

    @TypeConverter fun fromTradeResult(value: TradeResult): String = value.name
    @TypeConverter fun toTradeResult(value: String): TradeResult =
        runCatching { TradeResult.valueOf(value) }.getOrDefault(TradeResult.PENDING)
}
