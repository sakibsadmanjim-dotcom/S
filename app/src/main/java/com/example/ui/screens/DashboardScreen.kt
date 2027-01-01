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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProfitLossIndicator
import com.example.ui.components.SearchInputBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPill
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeRecordCard
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.UsdBarChart
import com.example.ui.components.pnlColor
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.TradifyTheme
import java.util.Calendar

private enum class DashboardDateFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    MONTH("This Month"),
    YEAR("This Year"),
    CUSTOM("Pick Day")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TradifyViewModel,
    onAddTrade: () -> Unit,
    onOpenTradeDetails: (Long) -> Unit,
    onOpenStrategies: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val strategies by viewModel.allStrategies.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedMarket by remember { mutableStateOf<MarketType?>(null) }
    var dateFilter by remember { mutableStateOf(DashboardDateFilter.ALL) }
    var customDayEpoch by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val today = remember { DateUtils.today() }
    val todayEpoch = today.toEpochDay()
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val (filterStart, filterEnd) = remember(dateFilter, customDayEpoch, todayEpoch) {
        when (dateFilter) {
            DashboardDateFilter.ALL -> null to null
            DashboardDateFilter.TODAY -> todayEpoch to todayEpoch
            DashboardDateFilter.MONTH -> {
                val start = DateUtils.toEpochDay(today.year, today.month, 1)
                val end = DateUtils.toEpochDay(today.year, today.month, DateUtils.daysInMonth(today.year, today.month))
                start to end
            }
            DashboardDateFilter.YEAR -> {
                val start = DateUtils.toEpochDay(today.year, 1, 1)
                val end = DateUtils.toEpochDay(today.year, 12, 31)
                start to end
            }
            DashboardDateFilter.CUSTOM -> {
                val day = customDayEpoch ?: todayEpoch
                day to day
            }
        }
    }

    val allTrades = remember(allItems) { allItems.map { it.trade } }
    val metrics = remember(allTrades, strategies, selectedMarket, filterStart, filterEnd, todayEpoch) {
        AnalyticsCalculator.calculateDashboard(
            allTrades = allTrades,
            strategies = strategies,
            referenceDateEpochDay = todayEpoch,
            marketFilter = selectedMarket,
            dateFilterStart = filterStart,
            dateFilterEnd = filterEnd
        )
    }

    val recentItems = remember(allItems, selectedMarket, filterStart, filterEnd) {
        allItems.filter { item ->
            val t = item.trade
            val marketOk = selectedMarket == null || t.marketType == selectedMarket
            val startOk = filterStart == null || t.dateEpochDay >= filterStart
            val endOk = filterEnd == null || t.dateEpochDay <= filterEnd
            marketOk && startOk && endOk
        }.take(6)
    }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }
    val searchResults = remember(allItems, normalizedQuery, prefs.dateFormat) {
        if (normalizedQuery.isEmpty()) emptyList()
        else {
            allItems.filter { item ->
                val t = item.trade
                val dateText = DateUtils.formatDate(t.dateEpochDay, prefs.dateFormat).lowercase()
                val netText = FormatUtils.formatUsd(t.netPnlCents(), showSign = true).lowercase()
                t.assetName.lowercase().contains(normalizedQuery) ||
                    t.strategyNameSnapshot.lowercase().contains(normalizedQuery) ||
                    t.marketType.label.lowercase().contains(normalizedQuery) ||
                    t.direction.label.lowercase().contains(normalizedQuery) ||
                    t.result.label.lowercase().contains(normalizedQuery) ||
                    t.recordType.label.lowercase().contains(normalizedQuery) ||
                    t.comments.lowercase().contains(normalizedQuery) ||
                    t.entryReason.lowercase().contains(normalizedQuery) ||
                    t.marketAnalysis.lowercase().contains(normalizedQuery) ||
                    t.mistakes.lowercase().contains(normalizedQuery) ||
                    t.lessonsLearned.lowercase().contains(normalizedQuery) ||
                    dateText.contains(normalizedQuery) ||
                    netText.contains(normalizedQuery)
            }
        }
    }
    val searchSummary = remember(searchResults) {
        if (searchResults.isEmpty()) null
        else AnalyticsCalculator.calculateSummary(searchResults.map { it.trade })
    }

    val ext = TradifyTheme.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Editorial Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tradifyEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TRADIFY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        StatusPill("USD", ext.profit, ext.profitContainer)
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "$greeting · ${DateUtils.formatDate(today, prefs.dateFormat)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenStrategies,
                        modifier = Modifier.testTag("dashboard_strategies_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Strategies",
                            tint = ext.mutedText,
                            modifier = Modifier.size(TradifyIconSize.TopBar)
                        )
                    }
                    IconButton(
                        onClick = onOpenGallery,
                        modifier = Modifier.testTag("dashboard_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Collections,
                            contentDescription = "Screenshot Gallery",
                            tint = ext.mutedText,
                            modifier = Modifier.size(TradifyIconSize.TopBar)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = ext.mutedText,
                            modifier = Modifier.size(TradifyIconSize.TopBar)
                        )
                    }
                }
            }
        }

        // Prominent Search Bar
        item {
            SearchInputBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search...",
                inputTestTag = "dashboard_search_input",
                clearTestTag = "dashboard_search_clear_button",
                modifier = Modifier.tradifyEntrance(1)
            )
        }

        if (normalizedQuery.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${searchResults.size} result${if (searchResults.size == 1) "" else "s"} for \"${searchQuery.trim()}\"",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchSummary != null && searchSummary.totalTrades > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = FormatUtils.formatUsd(searchSummary.netPnlCents, showSign = true),
                            style = MoneySmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = pnlColor(searchSummary.netPnlCents)
                        )
                    }
                }
            }

            if (searchResults.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Matches Found",
                        description = "Try searching by asset, market, strategy, result, date, or note.",
                        icon = Icons.Outlined.SearchOff,
                        ctaLabel = "Clear Search",
                        onCtaClick = { searchQuery = "" }
                    )
                }
            } else {
                itemsIndexed(searchResults, key = { _, it -> "search_${it.trade.id}" }) { _, item ->
                    TradeRecordCard(
                        item = item,
                        dateFormat = prefs.dateFormat,
                        use24HourTime = prefs.use24HourTime,
                        onClick = { onOpenTradeDetails(item.trade.id) }
                    )
                }
            }
        } else {
        // Prominent Restrained Net P/L Card
        item {
            AppCard(
                modifier = Modifier.tradifyEntrance(1),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Today's Net P/L",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AnimatedNumber(
                            targetCents = metrics.todayNetPnlCents,
                            style = MoneyHeroStyle,
                            color = pnlColor(metrics.todayNetPnlCents),
                            showSign = true,
                            modifier = Modifier.testTag("dashboard_today_net_pnl")
                        )
                    }
                    ProfitLossIndicator(cents = metrics.todayNetPnlCents)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinancialStatCard(
                        label = "Today's Profit",
                        value = FormatUtils.formatUsd(metrics.todayProfitCents),
                        animatedCents = metrics.todayProfitCents,
                        valueColor = if (metrics.todayProfitCents > 0L) ext.profit else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    FinancialStatCard(
                        label = "Today's Loss",
                        value = FormatUtils.formatUsd(metrics.todayLossCents),
                        animatedCents = metrics.todayLossCents,
                        valueColor = if (metrics.todayLossCents > 0L) ext.loss else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = ext.divider)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${metrics.todayAnalysisCount} analysis · ${metrics.todayTradeCount} trades today",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                    PrimaryButton(
                        text = "New Trade",
                        leadingIcon = Icons.Outlined.Add,
                        onClick = onAddTrade,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        modifier = Modifier.testTag("dashboard_quick_add_button")
                    )
                }
            }
        }

        // Aligned Period Ledger Strip (Monthly / Yearly / All-Time)
        item {
            AppCard(
                modifier = Modifier.tradifyEntrance(2),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    LedgerColumn(
                        label = "Monthly Net",
                        cents = metrics.monthlyNetPnlCents,
                        modifier = Modifier.weight(1f)
                    )
                    LedgerColumn(
                        label = "Yearly Net",
                        cents = metrics.yearlyNetPnlCents,
                        modifier = Modifier.weight(1f)
                    )
                    LedgerColumn(
                        label = "All-Time Net",
                        cents = metrics.allTimeNetPnlCents,
                        modifier = Modifier.weight(1f),
                        alignEnd = true
                    )
                }
            }
        }

        // Market Category Filter Row
        item {
            MarketSelector(
                selectedMarket = selectedMarket,
                onSelect = { selectedMarket = it },
                tagPrefix = "dashboard_market",
                modifier = Modifier.tradifyEntrance(3)
            )
        }

        // Empty First-Launch State
        if (allItems.isEmpty()) {
            item {
                EmptyState(
                    title = "Your Journal Awaits",
                    description = "Record your first trade or market analysis to track USD profit/loss, win rate, and strategy consistency offline.",
                    icon = Icons.Outlined.ShowChart,
                    ctaLabel = "Add First Record",
                    onCtaClick = onAddTrade,
                    modifier = Modifier.tradifyEntrance(4)
                )
            }
        } else {
            // Date Filter Pills + Section Header
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.tradifyEntrance(4)
                ) {
                    SectionHeader(
                        title = "Performance",
                        subtitle = if (dateFilter == DashboardDateFilter.CUSTOM && customDayEpoch != null) {
                            DateUtils.formatDate(customDayEpoch!!, prefs.dateFormat)
                        } else {
                            "${dateFilter.label} · ${selectedMarket?.label ?: "All Markets"}"
                        }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardDateFilter.entries.forEach { df ->
                            val label = if (df == DashboardDateFilter.CUSTOM && customDayEpoch != null) {
                                DateUtils.formatShortDay(customDayEpoch!!)
                            } else df.label
                            SegmentedPill(
                                label = label,
                                selected = dateFilter == df,
                                onClick = {
                                    if (df == DashboardDateFilter.CUSTOM) showDatePicker = true else dateFilter = df
                                },
                                accentColor = MaterialTheme.colorScheme.onBackground,
                                accentBg = ext.cardElevated,
                                modifier = Modifier.testTag("dashboard_date_filter_${df.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Win Rate & Gross Statistics
            item {
                AppCard(modifier = Modifier.tradifyEntrance(5)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Win Rate", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = FormatUtils.formatPercent(metrics.winRatePercent),
                                style = MoneyLargeStyle,
                                color = if (metrics.winRatePercent >= 50.0 && (metrics.totalWins + metrics.totalLosses) > 0) {
                                    ext.profit
                                } else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            CompactCount("W", metrics.totalWins, ext.profit)
                            CompactCount("L", metrics.totalLosses, ext.loss)
                            CompactCount("BE", metrics.totalBreakeven, ext.warning)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutcomeBreakdownBar(metrics.totalWins, metrics.totalLosses, metrics.totalBreakeven)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinancialStatCard(
                            label = "Gross Profit",
                            value = FormatUtils.formatUsd(metrics.grossProfitCents),
                            animatedCents = metrics.grossProfitCents,
                            valueColor = ext.profit,
                            modifier = Modifier.weight(1f)
                        )
                        FinancialStatCard(
                            label = "Gross Loss",
                            value = FormatUtils.formatUsd(metrics.grossLossCents),
                            animatedCents = metrics.grossLossCents,
                            valueColor = ext.loss,
                            modifier = Modifier.weight(1f)
                        )
                        FinancialStatCard(
                            label = "Fees",
                            value = FormatUtils.formatUsd(metrics.totalFeesCents),
                            animatedCents = metrics.totalFeesCents,
                            valueColor = ext.warning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Daily Interactive Performance Chart
            item {
                ChartContainer(
                    title = "Daily Net P/L",
                    subtitle = "Tap any bar for exact USD readout",
                    modifier = Modifier.tradifyEntrance(6)
                ) {
                    UsdBarChart(
                        points = metrics.dailyChartSeries.map {
                            ChartBarPoint(DateUtils.formatShortDay(it.dateEpochDay), it.netPnlCents)
                        },
                        emptyMessage = "No completed trades in this period."
                    )
                }
            }

            // Monthly Interactive Performance Chart
            item {
                ChartContainer(
                    title = "Monthly Net P/L",
                    subtitle = "USD after trading fees"
                ) {
                    UsdBarChart(
                        points = metrics.monthlyChartSeries.map {
                            ChartBarPoint(it.label, it.netPnlCents)
                        },
                        emptyMessage = "Monthly performance appears once trades are logged."
                    )
                }
            }

            // Best Performing Strategy Row
            item {
                val best = metrics.bestStrategy
                AppCard(
                    onClick = onOpenStrategies,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Insights,
                            contentDescription = "Best strategy",
                            tint = ext.warning,
                            modifier = Modifier.size(TradifyIconSize.Standard)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Best Strategy",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                            Text(
                                text = best?.strategyName ?: "Assign strategies to trades",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (best != null) {
                                Text(
                                    text = "${best.totalTrades} trades · ${FormatUtils.formatPercent(best.winRatePercent)} WR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.dimText
                                )
                            }
                        }
                        if (best != null) {
                            Text(
                                text = FormatUtils.formatUsd(best.netPnlCents, showSign = true),
                                style = MoneyMediumStyle,
                                color = pnlColor(best.netPnlCents)
                            )
                        }
                    }
                }
            }

            // Recent Activity (History button removed from Dashboard)
            item {
                SectionHeader(title = "Recent Trades")
            }

            if (recentItems.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Records in Filter",
                        description = "Switch the market or date filter above, or log a new record.",
                        icon = Icons.Outlined.CalendarMonth
                    )
                }
            } else {
                itemsIndexed(recentItems, key = { _, it -> it.trade.id }) { _, item ->
                    TradeRecordCard(
                        item = item,
                        dateFormat = prefs.dateFormat,
                        use24HourTime = prefs.use24HourTime,
                        onClick = { onOpenTradeDetails(item.trade.id) }
                    )
                }
            }
        }
        }

        item {
            Text(
                text = "Journal only · Does not execute trades, connect to brokers, or provide financial advice.",
                style = MaterialTheme.typography.labelSmall,
                color = ext.dimText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toUtcMillis(
                customDayEpoch?.let { DateUtils.fromEpochDay(it) } ?: today
            )
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        customDayEpoch = DateUtils.fromUtcMillis(millis).toEpochDay()
                        dateFilter = DashboardDateFilter.CUSTOM
                    }
                    showDatePicker = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun LedgerColumn(
    label: String,
    cents: Long,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TradifyTheme.colors.mutedText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        AnimatedNumber(
            targetCents = cents,
            style = MoneySmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = pnlColor(cents),
            showSign = true
        )
    }
}

@Composable
private fun CompactCount(label: String, count: Int, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), style = MoneyMediumStyle, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TradifyTheme.colors.dimText)
    }
}
