package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.AnalyticsPeriod
import com.example.core.model.MarketType
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.domain.AnalyticsCalculator
import com.example.ui.TradifyViewModel
import com.example.ui.components.AnimatedNumber
import com.example.ui.components.AppCard
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.ChartContainer
import com.example.ui.components.EmptyState
import com.example.ui.components.FinancialStatCard
import com.example.ui.components.MarketSelector
import com.example.ui.components.OutcomeBreakdownBar
import com.example.ui.components.ProfitLossIndicator
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedPill
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.UsdBarChart
import com.example.ui.components.UsdEquityCurveChart
import com.example.ui.components.pnlColor
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TradifyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: TradifyViewModel
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val strategies by viewModel.allStrategies.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val today = remember { DateUtils.today() }
    val todayEpoch = today.toEpochDay()

    var period by remember { mutableStateOf(AnalyticsPeriod.MONTHLY) }
    var selectedMarket by remember { mutableStateOf<MarketType?>(null) }
    var customStart by remember { mutableLongStateOf(DateUtils.toEpochDay(today.year, today.month, 1)) }
    var customEnd by remember { mutableLongStateOf(todayEpoch) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val (startEpoch, endEpoch) = remember(period, customStart, customEnd, todayEpoch) {
        when (period) {
            AnalyticsPeriod.DAILY -> todayEpoch to todayEpoch
            AnalyticsPeriod.WEEKLY -> {
                DateUtils.startOfWeekMonday(today).toEpochDay() to DateUtils.endOfWeekSunday(today).toEpochDay()
            }
            AnalyticsPeriod.MONTHLY -> {
                DateUtils.toEpochDay(today.year, today.month, 1) to
                    DateUtils.toEpochDay(today.year, today.month, DateUtils.daysInMonth(today.year, today.month))
            }
            AnalyticsPeriod.YEARLY -> {
                DateUtils.toEpochDay(today.year, 1, 1) to DateUtils.toEpochDay(today.year, 12, 31)
            }
            AnalyticsPeriod.CUSTOM -> minOf(customStart, customEnd) to maxOf(customStart, customEnd)
        }
    }

    val filteredTrades = remember(allItems, selectedMarket, startEpoch, endEpoch) {
        allItems.map { it.trade }.filter { t ->
            val marketOk = selectedMarket == null || t.marketType == selectedMarket
            val dateOk = t.dateEpochDay in startEpoch..endEpoch
            marketOk && dateOk
        }
    }

    val summary = remember(filteredTrades, strategies) {
        AnalyticsCalculator.calculateSummary(filteredTrades, strategies)
    }

    val ext = TradifyTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Analytics",
            subtitle = "${DateUtils.formatDate(startEpoch, prefs.dateFormat)} – ${DateUtils.formatDate(endEpoch, prefs.dateFormat)}",
            actions = {
                StatusPill("USD", ext.profit, ext.profitContainer)
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Period selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .tradifyEntrance(0),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AnalyticsPeriod.entries.forEach { p ->
                        SegmentedPill(
                            label = p.label,
                            selected = period == p,
                            onClick = { period = p },
                            modifier = Modifier.testTag("analytics_period_${p.name.lowercase()}")
                        )
                    }
                }
            }

            if (period == AnalyticsPeriod.CUSTOM) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = DateUtils.formatShortDay(customStart),
                            leadingIcon = Icons.Outlined.DateRange,
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = DateUtils.formatShortDay(customEnd),
                            leadingIcon = Icons.Outlined.DateRange,
                            onClick = { pickingEnd = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                MarketSelector(
                    selectedMarket = selectedMarket,
                    onSelect = { selectedMarket = it },
                    tagPrefix = "analytics_market"
                )
            }

            // Net P/L Hero Card
            item {
                AppCard(modifier = Modifier.tradifyEntrance(1)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${period.label} Net P/L",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AnimatedNumber(
                                targetCents = summary.netPnlCents,
                                style = MoneyHeroStyle,
                                color = pnlColor(summary.netPnlCents),
                                showSign = true,
                                modifier = Modifier.testTag("analytics_net_pnl")
                            )
                        }
                        ProfitLossIndicator(cents = summary.netPnlCents)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Gross Profit − Gross Loss − Total Fees",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.dimText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutcomeBreakdownBar(summary.wins, summary.losses, summary.breakeven)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancialStatCard(
                            label = "Win Rate",
                            value = FormatUtils.formatPercent(summary.winRatePercent),
                            valueColor = if (summary.winRatePercent >= 50.0 && (summary.wins + summary.losses) > 0) ext.profit else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        FinancialStatCard("Trades", summary.totalTrades.toString(), modifier = Modifier.weight(1f))
                        FinancialStatCard("Records", summary.totalRecords.toString(), modifier = Modifier.weight(1f))
                    }
                }
            }

            if (summary.totalTrades == 0) {
                item {
                    EmptyState(
                        title = "No Completed Trades",
                        description = if (summary.analysisOnlyCount > 0) {
                            "${summary.analysisOnlyCount} analysis-only record(s) found and excluded from financial totals."
                        } else {
                            "Log completed trades within this range to unlock USD metrics and charts."
                        },
                        icon = Icons.Outlined.Analytics
                    )
                }
            } else {
                item {
                    AppCard(modifier = Modifier.tradifyEntrance(2)) {
                        Text("Detailed Metrics", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Gross Profit", FormatUtils.formatUsd(summary.grossProfitCents), ext.profit, Modifier.weight(1f), summary.grossProfitCents)
                            FinancialStatCard("Gross Loss", FormatUtils.formatUsd(summary.grossLossCents), ext.loss, Modifier.weight(1f), summary.grossLossCents)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Total Fees", FormatUtils.formatUsd(summary.totalFeesCents), ext.warning, Modifier.weight(1f), summary.totalFeesCents)
                            FinancialStatCard("Analysis Only", summary.analysisOnlyCount.toString(), ext.info, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Avg Win", FormatUtils.formatUsd(summary.avgWinCents), ext.profit, Modifier.weight(1f), summary.avgWinCents)
                            FinancialStatCard("Avg Loss", FormatUtils.formatUsd(summary.avgLossCents), ext.loss, Modifier.weight(1f), summary.avgLossCents)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Wins", summary.wins.toString(), ext.profit, Modifier.weight(1f))
                            FinancialStatCard("Losses", summary.losses.toString(), ext.loss, Modifier.weight(1f))
                            FinancialStatCard("Breakeven", summary.breakeven.toString(), ext.warning, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = ext.divider)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val best = summary.bestDay
                            val worst = summary.worstDay
                            FinancialStatCard(
                                label = "Best Day (${best?.let { DateUtils.formatShortDay(it.dateEpochDay) } ?: "—"})",
                                value = best?.let { FormatUtils.formatUsd(it.netPnlCents, showSign = true) } ?: "—",
                                valueColor = best?.let { pnlColor(it.netPnlCents) } ?: ext.mutedText,
                                modifier = Modifier.weight(1f)
                            )
                            FinancialStatCard(
                                label = "Worst Day (${worst?.let { DateUtils.formatShortDay(it.dateEpochDay) } ?: "—"})",
                                value = worst?.let { FormatUtils.formatUsd(it.netPnlCents, showSign = true) } ?: "—",
                                valueColor = worst?.let { pnlColor(it.netPnlCents) } ?: ext.mutedText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    val dailyPoints = summary.dailySeries
                        .filter { it.tradeCount > 0 }
                        .map { DateUtils.formatShortDay(it.dateEpochDay) to it.netPnlCents }
                    ChartContainer(title = "Equity Curve", subtitle = "Cumulative USD P/L after fees") {
                        UsdEquityCurveChart(dailyNetCents = dailyPoints)
                    }
                }

                item {
                    ChartContainer(title = "Daily P/L Distribution", subtitle = "Tap any bar for exact USD") {
                        UsdBarChart(
                            points = summary.dailySeries.filter { it.tradeCount > 0 }.takeLast(14).map {
                                ChartBarPoint(DateUtils.formatShortDay(it.dateEpochDay), it.netPnlCents)
                            }
                        )
                    }
                }

                item {
                    AppCard {
                        Text("Strategy Net P/L", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        val activeBreakdown = summary.strategyBreakdown.filter { it.totalTrades > 0 }
                        if (activeBreakdown.isEmpty()) {
                            Text("No strategy-linked trades in this period.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        } else {
                            activeBreakdown.forEachIndexed { idx, sp ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sp.strategyName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
                                        Text(
                                            text = "${sp.totalTrades} trades · ${sp.wins}W/${sp.losses}L/${sp.breakeven}BE · ${FormatUtils.formatPercent(sp.winRatePercent)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.dimText
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatUsd(sp.netPnlCents, showSign = true),
                                        style = MoneyMediumStyle,
                                        color = pnlColor(sp.netPnlCents)
                                    )
                                }
                                if (idx < activeBreakdown.lastIndex) HorizontalDivider(color = ext.divider)
                            }
                        }
                    }
                }

                item {
                    AppCard {
                        Text("Market Breakdown", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        val activeMarkets = summary.marketBreakdown.filter { it.totalTrades > 0 }
                        activeMarkets.forEachIndexed { idx, mp ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mp.marketType.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${mp.totalTrades} trades · ${FormatUtils.formatPercent(mp.winRatePercent)} WR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.dimText
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatUsd(mp.netPnlCents, showSign = true),
                                    style = MoneyMediumStyle,
                                    color = pnlColor(mp.netPnlCents)
                                )
                            }
                            if (idx < activeMarkets.lastIndex) HorizontalDivider(color = ext.divider)
                        }
                    }
                }
            }
        }
    }

    if (pickingStart) {
        val st = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcMillis(DateUtils.fromEpochDay(customStart)))
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { customStart = DateUtils.fromUtcMillis(it).toEpochDay() }
                    pickingStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }

    if (pickingEnd) {
        val st = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcMillis(DateUtils.fromEpochDay(customEnd)))
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { customEnd = DateUtils.fromUtcMillis(it).toEpochDay() }
                    pickingEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }
}
