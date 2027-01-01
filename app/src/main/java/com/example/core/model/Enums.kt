package com.example.core.model

import com.example.core.util.FormatUtils

/**
 * Pure cent-based domain enums. USD is the single default and reporting currency.
 */
enum class RecordType(val label: String) {
    TRADE("Trade"),
    ANALYSIS_ONLY("Analysis Only")
}

enum class MarketType(val label: String, val shortLabel: String) {
    FOREX("Forex", "FX"),
    CRYPTO("Crypto", "CR"),
    STOCKS("Stocks", "EQ"),
    COMMODITIES("Commodities", "CM"),
    OTHER("Other", "OT")
}

enum class TradeDirection(val label: String) {
    BUY("Buy"),
    SELL("Sell"),
    LONG("Long"),
    SHORT("Short"),
    OTHER("Other")
}

enum class TradeResult(val label: String) {
    WIN("Win"),
    LOSS("Loss"),
    BREAKEVEN("Breakeven"),
    PENDING("Analysis")
}

enum class DateFormatOption(val pattern: String, val label: String) {
    ISO("YYYY-MM-DD", "2027-01-25"),
    DD_MM_YYYY("DD/MM/YYYY", "25/01/2027"),
    MM_DD_YYYY("MM/DD/YYYY", "01/25/2027"),
    TEXT("MMM D, YYYY", "Jan 25, 2027")
}

enum class SortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First")
}

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom")
}

val PRIMARY_CURRENCY = FormatUtils.DEFAULT_CURRENCY
