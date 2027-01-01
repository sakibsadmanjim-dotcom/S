package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.domain.AnalyticsCalculator
import com.example.ui.TradifyViewModel
import com.example.ui.components.AnimatedNumber
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FinancialStatCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradeRecordCard
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.pnlColor
import com.example.ui.motion.TradifyMotion
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.TradifyTheme

@Composable
fun CalendarScreen(
    viewModel: TradifyViewModel,
    onOpenTradeDetails: (Long) -> Unit,
    onAddTradeForDate: (Long) -> Unit
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val reduced = TradifyTheme.reducedMotion

    val today = remember { DateUtils.today() }
    var currentYear by remember { mutableIntStateOf(today.year) }
    var currentMonth by remember { mutableIntStateOf(today.month) }
    var selectedEpochDay by remember { mutableLongStateOf(today.toEpochDay()) }
    var showMonthYearPicker by remember { mutableStateOf(false) }

    val dailyMap = remember(allItems) {
        AnalyticsCalculator.buildDailySummaries(allItems.map { it.trade })
    }

    val monthTrades = remember(allItems, currentYear, currentMonth) {
        allItems.filter { it.trade.year == currentYear && it.trade.month == currentMonth }.map { it.trade }
    }
    val monthSummary = remember(monthTrades) { AnalyticsCalculator.calculateSummary(monthTrades) }

    val selectedDayRecords = remember(allItems, selectedEpochDay) {
        allItems.filter { it.trade.dateEpochDay == selectedEpochDay }
    }
    val selectedDaySummary = dailyMap[selectedEpochDay]

    val ext = TradifyTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Calendar",
            subtitle = "Monthly USD P/L & activity",
            actions = {
                TextButton(
                    onClick = {
                        currentYear = today.year
                        currentMonth = today.month
                        selectedEpochDay = today.toEpochDay()
                    }
                ) { Text("Today", color = ext.profit) }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard(
                    modifier = Modifier.tradifyEntrance(0),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                val (ny, nm) = DateUtils.shiftMonth(currentYear, currentMonth, -1)
                                currentYear = ny
                                currentMonth = nm
                            },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.TopBar))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showMonthYearPicker = true }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("calendar_month_year_picker_trigger")
                        ) {
                            Text(
                                text = DateUtils.formatMonthYear(currentYear, currentMonth),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            AnimatedNumber(
                                targetCents = monthSummary.netPnlCents,
                                style = MoneySmallStyle,
                                color = pnlColor(monthSummary.netPnlCents),
                                showSign = true
                            )
                        }
                        IconButton(
                            onClick = {
                                val (ny, nm) = DateUtils.shiftMonth(currentYear, currentMonth, 1)
                                currentYear = ny
                                currentMonth = nm
                            },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.TopBar))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.dimText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    // Smooth AnimatedContent month grid transition
                    AnimatedContent(
                        targetState = currentYear to currentMonth,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val forward = (targetState.first * 12 + targetState.second) >=
                                    (initialState.first * 12 + initialState.second)
                                (fadeIn(tween(220, easing = TradifyMotion.EaseOutExpo)) +
                                    slideInHorizontally(tween(220, easing = TradifyMotion.EaseOutExpo)) {
                                        if (forward) it / 8 else -it / 8
                                    }) togetherWith
                                    (fadeOut(tween(140)) +
                                        slideOutHorizontally(tween(140)) {
                                            if (forward) -it / 10 else it / 10
                                        })
                            }
                        },
                        label = "calendarMonthGrid"
                    ) { (yr, mo) ->
                        val daysInMonth = DateUtils.daysInMonth(yr, mo)
                        val firstDayOffset = DateUtils.dayOfWeekSundayZero(DateUtils.toEpochDay(yr, mo, 1))
                        val totalCells = firstDayOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (row in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIdx = row * 7 + col
                                        val dayNum = cellIdx - firstDayOffset + 1
                                        if (dayNum < 1 || dayNum > daysInMonth) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        } else {
                                            val epoch = DateUtils.toEpochDay(yr, mo, dayNum)
                                            val summary = dailyMap[epoch]
                                            val isSelected = epoch == selectedEpochDay
                                            val isToday = epoch == today.toEpochDay()
                                            val bgColor = when {
                                                summary == null -> MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                                summary.tradeCount > 0 && summary.netPnlCents > 0L -> ext.profitContainer
                                                summary.tradeCount > 0 && summary.netPnlCents < 0L -> ext.lossContainer
                                                else -> ext.cardElevated
                                            }
                                            val dotColor = when {
                                                summary == null -> Color.Transparent
                                                summary.tradeCount > 0 && summary.netPnlCents > 0L -> ext.profit
                                                summary.tradeCount > 0 && summary.netPnlCents < 0L -> ext.loss
                                                else -> ext.mutedText
                                            }
                                            val borderStroke = when {
                                                isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground)
                                                isToday -> BorderStroke(1.dp, ext.profit.copy(alpha = 0.55f))
                                                else -> BorderStroke(0.5.dp, ext.divider)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.95f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedEpochDay = epoch
                                                    },
                                                shape = RoundedCornerShape(8.dp),
                                                color = bgColor,
                                                border = borderStroke
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(2.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = JetBrainsMono,
                                                            fontFeatureSettings = "tnum",
                                                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                                        ),
                                                        color = if (summary != null || isSelected || isToday) {
                                                            MaterialTheme.colorScheme.onBackground
                                                        } else ext.mutedText
                                                    )
                                                    if (summary != null) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(4.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dotColor)
                                                            )
                                                            Text(
                                                                text = summary.analysisCount.toString(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = dotColor
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem(ext.profit, "Profit")
                        LegendItem(ext.loss, "Loss")
                        LegendItem(ext.mutedText, "Neutral / Analysis")
                    }
                }
            }

            // Selected Day Summary
            item {
                val dateLabel = DateUtils.formatDate(selectedEpochDay, prefs.dateFormat)
                AppCard(modifier = Modifier.tradifyEntrance(1)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(dateLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${selectedDaySummary?.analysisCount ?: 0} records · ${selectedDaySummary?.tradeCount ?: 0} trades",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                        PrimaryButton(
                            text = "Add",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = { onAddTradeForDate(selectedEpochDay) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("calendar_add_for_date_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinancialStatCard(
                            label = "Net P/L",
                            value = FormatUtils.formatUsd(selectedDaySummary?.netPnlCents ?: 0L, showSign = true),
                            animatedCents = selectedDaySummary?.netPnlCents ?: 0L,
                            showSign = true,
                            valueColor = pnlColor(selectedDaySummary?.netPnlCents ?: 0L),
                            modifier = Modifier.weight(1f)
                        )
                        FinancialStatCard(
                            label = "Profit",
                            value = FormatUtils.formatUsd(selectedDaySummary?.grossProfitCents ?: 0L),
                            animatedCents = selectedDaySummary?.grossProfitCents ?: 0L,
                            valueColor = ext.profit,
                            modifier = Modifier.weight(1f)
                        )
                        FinancialStatCard(
                            label = "Loss",
                            value = FormatUtils.formatUsd(selectedDaySummary?.grossLossCents ?: 0L),
                            animatedCents = selectedDaySummary?.grossLossCents ?: 0L,
                            valueColor = ext.loss,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Entries on ${DateUtils.formatShortDay(selectedEpochDay)}")
            }

            if (selectedDayRecords.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Records on This Day",
                        description = "Tap Add above to log a trade or analysis for ${DateUtils.formatDate(selectedEpochDay, prefs.dateFormat)}.",
                        icon = Icons.Outlined.CalendarMonth
                    )
                }
            } else {
                items(selectedDayRecords, key = { it.trade.id }) { item ->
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

    if (showMonthYearPicker) {
        var draftYear by remember(currentYear) { mutableIntStateOf(currentYear) }
        var draftMonth by remember(currentMonth) { mutableIntStateOf(currentMonth) }

        AlertDialog(
            onDismissRequest = { showMonthYearPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Jump to Month & Year") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { draftYear -= 1 }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous year", modifier = Modifier.size(TradifyIconSize.TopBar))
                        }
                        Text(
                            text = draftYear.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono)
                        )
                        IconButton(onClick = { draftYear += 1 }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next year", modifier = Modifier.size(TradifyIconSize.TopBar))
                        }
                    }
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col + 1
                                SegmentedPill(
                                    label = DateUtils.monthName(m, short = true),
                                    selected = draftMonth == m,
                                    onClick = { draftMonth = m },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    currentYear = draftYear
                    currentMonth = draftMonth
                    val maxDay = DateUtils.daysInMonth(draftYear, draftMonth)
                    selectedEpochDay = DateUtils.toEpochDay(draftYear, draftMonth, minOf(DateUtils.fromEpochDay(selectedEpochDay).day, maxDay))
                    showMonthYearPicker = false
                }) { Text("Go", color = ext.profit) }
            },
            dismissButton = { TextButton(onClick = { showMonthYearPicker = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TradifyTheme.colors.dimText)
    }
}
