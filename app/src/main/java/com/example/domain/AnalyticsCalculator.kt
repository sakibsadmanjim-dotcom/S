package com.example.domain

import com.example.core.model.MarketType
import com.example.core.model.RecordType
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity

data class DailySummary(
    val dateEpochDay: Long,
    val analysisCount: Int,
    val tradeCount: Int,
    val winCount: Int,
    val lossCount: Int,
    val breakevenCount: Int,
    val grossProfitCents: Long,
    val grossLossCents: Long,
    val totalFeesCents: Long,
    val netPnlCents: Long
)

data class MonthlyPoint(
    val year: Int,
    val month: Int,
    val label: String,
    val tradeCount: Int,
    val netPnlCents: Long
)

data class StrategyPerformance(
    val strategyId: Long?,
    val strategyName: String,
    val description: String,
    val isDeleted: Boolean,
    val totalRecords: Int,
    val totalTrades: Int,
    val wins: Int,
    val losses: Int,
    val breakeven: Int,
    val winRatePercent: Double,
    val grossProfitCents: Long,
    val grossLossCents: Long,
    val totalFeesCents: Long,
    val netPnlCents: Long
)

data class MarketPerformance(
    val marketType: MarketType,
    val totalRecords: Int,
    val totalTrades: Int,
    val wins: Int,
    val losses: Int,
    val breakeven: Int,
    val winRatePercent: Double,
    val netPnlCents: Long
)

data class AnalyticsSummary(
    val totalRecords: Int = 0,
    val analysisOnlyCount: Int = 0,
    val totalTrades: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val breakeven: Int = 0,
    val winRatePercent: Double = 0.0,
    val grossProfitCents: Long = 0L,
    val grossLossCents: Long = 0L,
    val totalFeesCents: Long = 0L,
    val netPnlCents: Long = 0L,
    val avgWinCents: Long = 0L,
    val avgLossCents: Long = 0L,
    val bestDay: DailySummary? = null,
    val worstDay: DailySummary? = null,
    val dailySeries: List<DailySummary> = emptyList(),
    val monthlySeries: List<MonthlyPoint> = emptyList(),
    val strategyBreakdown: List<StrategyPerformance> = emptyList(),
    val marketBreakdown: List<MarketPerformance> = emptyList()
)

data class DashboardMetrics(
    val todayAnalysisCount: Int = 0,
    val todayTradeCount: Int = 0,
    val todayProfitCents: Long = 0L,
    val todayLossCents: Long = 0L,
    val todayFeesCents: Long = 0L,
    val todayNetPnlCents: Long = 0L,
    val monthlyNetPnlCents: Long = 0L,
    val yearlyNetPnlCents: Long = 0L,
    val allTimeNetPnlCents: Long = 0L,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,
    val totalBreakeven: Int = 0,
    val grossProfitCents: Long = 0L,
    val grossLossCents: Long = 0L,
    val totalFeesCents: Long = 0L,
    val winRatePercent: Double = 0.0,
    val bestStrategy: StrategyPerformance? = null,
    val dailyChartSeries: List<DailySummary> = emptyList(),
    val monthlyChartSeries: List<MonthlyPoint> = emptyList(),
    val filteredSummary: AnalyticsSummary = AnalyticsSummary()
)

/**
 * Pure, deterministic integer-cent USD analytics calculator.
 * Zero floating-point accumulation for monetary values.
 *
 * Rules:
 * - Gross Profit = Sum of profitCents of WIN trades.
 * - Gross Loss   = Sum of lossCents of LOSS trades.
 * - Total Fees   = Sum of feesCents of all completed trades.
 * - Net P/L      = Gross Profit - Gross Loss - Total Fees.
 * - Win Rate     = Wins / (Wins + Losses) * 100 (excludes breakeven & analysis-only).
 * - Analysis-only records never affect trade counts, win rate, or financial totals.
 */
object AnalyticsCalculator {

    fun calculateSummary(
        trades: List<TradeEntity>,
        strategies: List<StrategyEntity> = emptyList()
    ): AnalyticsSummary {
        val completedTrades = trades.filter { it.isCompletedTrade() }
        val analysisOnlyCount = trades.count { it.recordType == RecordType.ANALYSIS_ONLY }

        val winTrades = completedTrades.filter { it.result == TradeResult.WIN }
        val lossTrades = completedTrades.filter { it.result == TradeResult.LOSS }
        val beTrades = completedTrades.filter { it.result == TradeResult.BREAKEVEN }

        val grossProfit = winTrades.sumOf { it.profitCents.coerceAtLeast(0L) }
        val grossLoss = lossTrades.sumOf { it.lossCents.coerceAtLeast(0L) }
        val totalFees = completedTrades.sumOf { it.feesCents.coerceAtLeast(0L) }
        val netPnl = grossProfit - grossLoss - totalFees

        val decisiveCount = winTrades.size + lossTrades.size
        val winRate = if (decisiveCount == 0) 0.0 else (winTrades.size.toDouble() / decisiveCount.toDouble()) * 100.0

        val avgWin = if (winTrades.isEmpty()) 0L else grossProfit / winTrades.size.toLong()
        val avgLoss = if (lossTrades.isEmpty()) 0L else grossLoss / lossTrades.size.toLong()

        val dailyMap = buildDailySummaries(trades)
        val dailyList = dailyMap.values.sortedBy { it.dateEpochDay }
        val tradeDays = dailyList.filter { it.tradeCount > 0 }
        val bestDay = tradeDays.maxByOrNull { it.netPnlCents }
        val worstDay = tradeDays.minByOrNull { it.netPnlCents }

        val monthlySeries = buildMonthlySeries(completedTrades)
        val strategyBreakdown = calculateStrategyBreakdown(trades, strategies)
        val marketBreakdown = calculateMarketBreakdown(trades)

        return AnalyticsSummary(
            totalRecords = trades.size,
            analysisOnlyCount = analysisOnlyCount,
            totalTrades = completedTrades.size,
            wins = winTrades.size,
            losses = lossTrades.size,
            breakeven = beTrades.size,
            winRatePercent = winRate,
            grossProfitCents = grossProfit,
            grossLossCents = grossLoss,
            totalFeesCents = totalFees,
            netPnlCents = netPnl,
            avgWinCents = avgWin,
            avgLossCents = avgLoss,
            bestDay = bestDay,
            worstDay = worstDay,
            dailySeries = dailyList,
            monthlySeries = monthlySeries,
            strategyBreakdown = strategyBreakdown,
            marketBreakdown = marketBreakdown
        )
    }

    fun calculateDashboard(
        allTrades: List<TradeEntity>,
        strategies: List<StrategyEntity>,
        referenceDateEpochDay: Long = DateUtils.today().toEpochDay(),
        marketFilter: MarketType? = null,
        dateFilterStart: Long? = null,
        dateFilterEnd: Long? = null
    ): DashboardMetrics {
        val marketScoped = if (marketFilter == null) allTrades else allTrades.filter { it.marketType == marketFilter }
        val refDate = DateUtils.fromEpochDay(referenceDateEpochDay)

        val todayRecords = marketScoped.filter { it.dateEpochDay == referenceDateEpochDay }
        val todayCompleted = todayRecords.filter { it.isCompletedTrade() }
        val todayProfit = todayCompleted.filter { it.result == TradeResult.WIN }.sumOf { it.profitCents.coerceAtLeast(0L) }
        val todayLoss = todayCompleted.filter { it.result == TradeResult.LOSS }.sumOf { it.lossCents.coerceAtLeast(0L) }
        val todayFees = todayCompleted.sumOf { it.feesCents.coerceAtLeast(0L) }
        val todayNet = todayProfit - todayLoss - todayFees

        val monthCompleted = marketScoped.filter {
            it.isCompletedTrade() && it.year == refDate.year && it.month == refDate.month
        }
        val monthlyNet = netPnlForCompleted(monthCompleted)

        val yearCompleted = marketScoped.filter {
            it.isCompletedTrade() && it.year == refDate.year
        }
        val yearlyNet = netPnlForCompleted(yearCompleted)

        val allTimeCompleted = marketScoped.filter { it.isCompletedTrade() }
        val allTimeNet = netPnlForCompleted(allTimeCompleted)

        val filtered = marketScoped.filter { trade ->
            val afterStart = dateFilterStart == null || trade.dateEpochDay >= dateFilterStart
            val beforeEnd = dateFilterEnd == null || trade.dateEpochDay <= dateFilterEnd
            afterStart && beforeEnd
        }

        val summary = calculateSummary(filtered, strategies)
        val bestStrategy = summary.strategyBreakdown
            .filter { it.totalTrades > 0 }
            .maxByOrNull { it.netPnlCents }

        val recentDaily = summary.dailySeries.filter { it.tradeCount > 0 }.takeLast(14)
        val recentMonthly = buildMonthlySeries(
            filtered.filter { it.isCompletedTrade() },
            maxMonths = 6
        )

        return DashboardMetrics(
            todayAnalysisCount = todayRecords.size,
            todayTradeCount = todayCompleted.size,
            todayProfitCents = todayProfit,
            todayLossCents = todayLoss,
            todayFeesCents = todayFees,
            todayNetPnlCents = todayNet,
            monthlyNetPnlCents = monthlyNet,
            yearlyNetPnlCents = yearlyNet,
            allTimeNetPnlCents = allTimeNet,
            totalWins = summary.wins,
            totalLosses = summary.losses,
            totalBreakeven = summary.breakeven,
            grossProfitCents = summary.grossProfitCents,
            grossLossCents = summary.grossLossCents,
            totalFeesCents = summary.totalFeesCents,
            winRatePercent = summary.winRatePercent,
            bestStrategy = bestStrategy,
            dailyChartSeries = recentDaily,
            monthlyChartSeries = recentMonthly,
            filteredSummary = summary
        )
    }

    fun buildDailySummaries(trades: List<TradeEntity>): Map<Long, DailySummary> {
        return trades.groupBy { it.dateEpochDay }.mapValues { (day, list) ->
            val completed = list.filter { it.isCompletedTrade() }
            val wins = completed.filter { it.result == TradeResult.WIN }
            val losses = completed.filter { it.result == TradeResult.LOSS }
            val bes = completed.filter { it.result == TradeResult.BREAKEVEN }
            val gp = wins.sumOf { it.profitCents.coerceAtLeast(0L) }
            val gl = losses.sumOf { it.lossCents.coerceAtLeast(0L) }
            val fees = completed.sumOf { it.feesCents.coerceAtLeast(0L) }
            DailySummary(
                dateEpochDay = day,
                analysisCount = list.size,
                tradeCount = completed.size,
                winCount = wins.size,
                lossCount = losses.size,
                breakevenCount = bes.size,
                grossProfitCents = gp,
                grossLossCents = gl,
                totalFeesCents = fees,
                netPnlCents = gp - gl - fees
            )
        }
    }

    fun buildMonthlySeries(completedTrades: List<TradeEntity>, maxMonths: Int = 12): List<MonthlyPoint> {
        if (completedTrades.isEmpty()) return emptyList()
        return completedTrades
            .groupBy { it.year to it.month }
            .entries
            .sortedWith(compareBy({ it.key.first }, { it.key.second }))
            .takeLast(maxMonths)
            .map { (ym, list) ->
                MonthlyPoint(
                    year = ym.first,
                    month = ym.second,
                    label = "${DateUtils.monthName(ym.second, short = true)} '${(ym.first % 100).toString().padStart(2, '0')}",
                    tradeCount = list.size,
                    netPnlCents = netPnlForCompleted(list)
                )
            }
    }

    fun calculateStrategyBreakdown(
        trades: List<TradeEntity>,
        strategies: List<StrategyEntity>
    ): List<StrategyPerformance> {
        val activeById = strategies.associateBy { it.id }
        val result = mutableListOf<StrategyPerformance>()

        // Active strategies (even those with 0 trades so they appear cleanly in Strategy Manager)
        val usedStrategyIds = mutableSetOf<Long>()
        for (strategy in strategies) {
            usedStrategyIds.add(strategy.id)
            val matching = trades.filter { it.strategyId == strategy.id }
            result.add(
                buildStrategyPerf(
                    strategyId = strategy.id,
                    name = strategy.name,
                    description = strategy.description,
                    isDeleted = false,
                    records = matching
                )
            )
        }

        // Historical deleted strategies (strategyId == null) or orphan snapshots
        val deletedGroups = trades
            .filter { it.strategyId == null || it.strategyId !in usedStrategyIds }
            .filter { it.strategyNameSnapshot.isNotBlank() }
            .groupBy { it.strategyNameSnapshot.trim() }

        for ((snapshotName, matching) in deletedGroups) {
            if (activeById.values.any { it.name.equals(snapshotName, ignoreCase = true) }) continue
            result.add(
                buildStrategyPerf(
                    strategyId = null,
                    name = snapshotName,
                    description = "Archived strategy (preserved from historical trades)",
                    isDeleted = true,
                    records = matching
                )
            )
        }

        return result.sortedWith(
            compareByDescending<StrategyPerformance> { it.totalTrades > 0 }
                .thenByDescending { it.netPnlCents }
                .thenBy { it.strategyName.lowercase() }
        )
    }

    fun calculateMarketBreakdown(trades: List<TradeEntity>): List<MarketPerformance> {
        return MarketType.entries.map { market ->
            val matching = trades.filter { it.marketType == market }
            val completed = matching.filter { it.isCompletedTrade() }
            val wins = completed.count { it.result == TradeResult.WIN }
            val losses = completed.count { it.result == TradeResult.LOSS }
            val bes = completed.count { it.result == TradeResult.BREAKEVEN }
            val decisive = wins + losses
            MarketPerformance(
                marketType = market,
                totalRecords = matching.size,
                totalTrades = completed.size,
                wins = wins,
                losses = losses,
                breakeven = bes,
                winRatePercent = if (decisive == 0) 0.0 else (wins.toDouble() / decisive.toDouble()) * 100.0,
                netPnlCents = netPnlForCompleted(completed)
            )
        }
    }

    private fun buildStrategyPerf(
        strategyId: Long?,
        name: String,
        description: String,
        isDeleted: Boolean,
        records: List<TradeEntity>
    ): StrategyPerformance {
        val completed = records.filter { it.isCompletedTrade() }
        val wins = completed.filter { it.result == TradeResult.WIN }
        val losses = completed.filter { it.result == TradeResult.LOSS }
        val bes = completed.filter { it.result == TradeResult.BREAKEVEN }
        val gp = wins.sumOf { it.profitCents.coerceAtLeast(0L) }
        val gl = losses.sumOf { it.lossCents.coerceAtLeast(0L) }
        val fees = completed.sumOf { it.feesCents.coerceAtLeast(0L) }
        val decisive = wins.size + losses.size
        return StrategyPerformance(
            strategyId = strategyId,
            strategyName = name,
            description = description,
            isDeleted = isDeleted,
            totalRecords = records.size,
            totalTrades = completed.size,
            wins = wins.size,
            losses = losses.size,
            breakeven = bes.size,
            winRatePercent = if (decisive == 0) 0.0 else (wins.size.toDouble() / decisive.toDouble()) * 100.0,
            grossProfitCents = gp,
            grossLossCents = gl,
            totalFeesCents = fees,
            netPnlCents = gp - gl - fees
        )
    }

    private fun netPnlForCompleted(completed: List<TradeEntity>): Long {
        val gp = completed.filter { it.result == TradeResult.WIN }.sumOf { it.profitCents.coerceAtLeast(0L) }
        val gl = completed.filter { it.result == TradeResult.LOSS }.sumOf { it.lossCents.coerceAtLeast(0L) }
        val fees = completed.sumOf { it.feesCents.coerceAtLeast(0L) }
        return gp - gl - fees
    }
}
