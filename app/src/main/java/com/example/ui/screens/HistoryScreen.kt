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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.MarketType
import com.example.core.model.SortOrder
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.TradeWithScreenshots
import com.example.domain.AnalyticsCalculator
import com.example.ui.TradifyViewModel
import com.example.ui.components.EmptyState
import com.example.ui.components.MarketSelector
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradeRecordCard
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.pnlColor
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.TradifyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: TradifyViewModel,
    onOpenTradeDetails: (Long) -> Unit
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var marketFilter by remember { mutableStateOf<MarketType?>(null) }
    var strategyFilter by remember { mutableStateOf<String?>(null) }
    var resultFilter by remember { mutableStateOf<TradeResult?>(null) }
    var startDateEpoch by remember { mutableStateOf<Long?>(null) }
    var endDateEpoch by remember { mutableStateOf<Long?>(null) }
    var sortOrder by remember { mutableStateOf(SortOrder.NEWEST) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    val availableStrategies = remember(allItems) {
        allItems.mapNotNull { it.trade.strategyNameSnapshot.takeIf(String::isNotBlank) }.distinct().sorted()
    }

    val filtered = remember(allItems, query, marketFilter, strategyFilter, resultFilter, startDateEpoch, endDateEpoch, sortOrder) {
        val q = query.trim().lowercase()
        val base = allItems.filter { item ->
            val t = item.trade
            val queryOk = q.isEmpty() ||
                t.assetName.lowercase().contains(q) ||
                t.strategyNameSnapshot.lowercase().contains(q) ||
                t.comments.lowercase().contains(q)
            val marketOk = marketFilter == null || t.marketType == marketFilter
            val stratOk = strategyFilter == null || t.strategyNameSnapshot.equals(strategyFilter, ignoreCase = true)
            val resOk = resultFilter == null || t.result == resultFilter
            val startOk = startDateEpoch == null || t.dateEpochDay >= startDateEpoch!!
            val endOk = endDateEpoch == null || t.dateEpochDay <= endDateEpoch!!
            queryOk && marketOk && stratOk && resOk && startOk && endOk
        }
        if (sortOrder == SortOrder.NEWEST) {
            base.sortedWith(compareByDescending<TradeWithScreenshots> { it.trade.dateEpochDay }
                .thenByDescending { it.trade.timeMinutes }
                .thenByDescending { it.trade.createdAt })
        } else {
            base.sortedWith(compareBy<TradeWithScreenshots> { it.trade.dateEpochDay }
                .thenBy { it.trade.timeMinutes }
                .thenBy { it.trade.createdAt })
        }
    }

    val filteredSummary = remember(filtered) { AnalyticsCalculator.calculateSummary(filtered.map { it.trade }) }
    val hasFilters = query.isNotBlank() || marketFilter != null || strategyFilter != null ||
        resultFilter != null || startDateEpoch != null || endDateEpoch != null
    val ext = TradifyTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "History",
            subtitle = "${filtered.size} record(s) · ${sortOrder.label}",
            actions = {
                IconButton(
                    onClick = {
                        sortOrder = if (sortOrder == SortOrder.NEWEST) SortOrder.OLDEST else SortOrder.NEWEST
                    },
                    modifier = Modifier.testTag("history_sort_button")
                ) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = "Toggle sort order", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.TopBar))
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search asset, strategy, or note", color = ext.dimText) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.Standard)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.Button))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ext.profit,
                    unfocusedBorderColor = ext.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            MarketSelector(
                selectedMarket = marketFilter,
                onSelect = { marketFilter = it },
                tagPrefix = "history_market"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TradeResult.entries.forEach { r ->
                    val (fg, bg) = when (r) {
                        TradeResult.WIN -> ext.profit to ext.profitContainer
                        TradeResult.LOSS -> ext.loss to ext.lossContainer
                        TradeResult.BREAKEVEN -> ext.warning to ext.warningContainer
                        TradeResult.PENDING -> ext.info to ext.infoContainer
                    }
                    SegmentedPill(
                        label = r.label,
                        selected = resultFilter == r,
                        onClick = { resultFilter = if (resultFilter == r) null else r },
                        accentColor = fg,
                        accentBg = bg
                    )
                }
                availableStrategies.forEach { s ->
                    SegmentedPill(
                        label = s,
                        selected = strategyFilter == s,
                        onClick = { strategyFilter = if (strategyFilter == s) null else s },
                        accentColor = MaterialTheme.colorScheme.onBackground,
                        accentBg = ext.cardElevated
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryButton(
                    text = startDateEpoch?.let { DateUtils.formatShortDay(it) } ?: "From",
                    leadingIcon = Icons.Outlined.DateRange,
                    onClick = { pickStart = true },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = endDateEpoch?.let { DateUtils.formatShortDay(it) } ?: "To",
                    leadingIcon = Icons.Outlined.DateRange,
                    onClick = { pickEnd = true },
                    modifier = Modifier.weight(1f)
                )
                if (hasFilters) {
                    TextButton(onClick = {
                        query = ""
                        marketFilter = null
                        strategyFilter = null
                        resultFilter = null
                        startDateEpoch = null
                        endDateEpoch = null
                    }) {
                        Text("Clear", color = ext.profit)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${filteredSummary.totalTrades} completed trade(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.dimText
                )
                Text(
                    text = FormatUtils.formatUsd(filteredSummary.netPnlCents, showSign = true),
                    style = MoneySmallStyle,
                    color = pnlColor(filteredSummary.netPnlCents)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    EmptyState(
                        title = "No Records Found",
                        description = if (hasFilters) {
                            "No records match your search or filters."
                        } else {
                            "Your ledger is empty. Tap Add to record your first trade or analysis."
                        },
                        icon = Icons.Outlined.History
                    )
                }
            } else {
                items(filtered, key = { it.trade.id }) { item ->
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

    if (pickStart) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toUtcMillis(startDateEpoch?.let { DateUtils.fromEpochDay(it) } ?: DateUtils.today())
        )
        DatePickerDialog(
            onDismissRequest = { pickStart = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { startDateEpoch = DateUtils.fromUtcMillis(it).toEpochDay() }
                    pickStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickStart = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }

    if (pickEnd) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toUtcMillis(endDateEpoch?.let { DateUtils.fromEpochDay(it) } ?: DateUtils.today())
        )
        DatePickerDialog(
            onDismissRequest = { pickEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { endDateEpoch = DateUtils.fromUtcMillis(it).toEpochDay() }
                    pickEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickEnd = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }
}
