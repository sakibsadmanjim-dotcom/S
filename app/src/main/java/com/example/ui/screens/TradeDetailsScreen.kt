package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.model.RecordType
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.ui.TradifyViewModel
import com.example.ui.components.AnimatedNumber
import com.example.ui.components.AppCard
import com.example.ui.components.FinancialStatCard
import com.example.ui.components.ResultBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.components.pnlColor
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.TradifyTheme

@Composable
fun TradeDetailsScreen(
    tradeId: Long,
    viewModel: TradifyViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val item by viewModel.observeTrade(tradeId).collectAsStateWithLifecycle(initialValue = null)
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val ext = TradifyTheme.colors

    var showDeleteDialog by remember { mutableStateOf(false) }
    var fullscreenImageName by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = item?.trade?.assetName ?: "Trade Ticket",
            subtitle = item?.trade?.let {
                "${DateUtils.formatDate(it.dateEpochDay, prefs.dateFormat)} · ${DateUtils.formatTime(it.timeMinutes, prefs.use24HourTime)}"
            },
            onBack = onBack,
            actions = {
                if (item != null) {
                    IconButton(onClick = { onEdit(tradeId) }, modifier = Modifier.testTag("details_edit_button")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit record", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.TopBar))
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("details_delete_button")) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete record", tint = ext.loss, modifier = Modifier.size(TradifyIconSize.TopBar))
                    }
                }
            }
        )

        val current = item
        if (current == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Record not found.", style = MaterialTheme.typography.bodyLarge, color = ext.mutedText)
            }
        } else {
            val t = current.trade
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AppCard(modifier = Modifier.tradifyEntrance(0)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${t.marketType.label} · ${t.direction.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText
                            )
                            ResultBadge(t.recordType, t.result)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (t.recordType == RecordType.ANALYSIS_ONLY) {
                            Text("Analysis Only", style = MoneyHeroStyle, color = ext.info)
                        } else {
                            val net = t.netPnlCents()
                            AnimatedNumber(
                                targetCents = net,
                                style = MoneyHeroStyle,
                                color = pnlColor(net),
                                showSign = true
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FinancialStatCard("Profit", FormatUtils.formatUsd(t.profitCents), ext.profit, Modifier.weight(1f), t.profitCents)
                                FinancialStatCard("Loss", FormatUtils.formatUsd(t.lossCents), ext.loss, Modifier.weight(1f), t.lossCents)
                                FinancialStatCard("Fees", FormatUtils.formatUsd(t.feesCents), ext.warning, Modifier.weight(1f), t.feesCents)
                            }
                        }
                    }
                }

                item {
                    AppCard(modifier = Modifier.tradifyEntrance(1)) {
                        Text("Execution Details", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Entry Price", FormatUtils.formatPrice(t.entryPrice), modifier = Modifier.weight(1f))
                            FinancialStatCard("Exit Price", FormatUtils.formatPrice(t.exitPrice), modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialStatCard("Strategy", t.strategyNameSnapshot.ifBlank { "None" }, modifier = Modifier.weight(1f))
                            FinancialStatCard("Currency", "USD ($)", modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (current.screenshots.isNotEmpty()) {
                    item {
                        AppCard(modifier = Modifier.tradifyEntrance(2)) {
                            Text("Chart Screenshots (${current.screenshots.size})", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(current.screenshots, key = { it.id }) { shot ->
                                    val exists = viewModel.screenshotExists(shot.fileName)
                                    Box(
                                        modifier = Modifier
                                            .size(124.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, ext.cardBorder, RoundedCornerShape(10.dp))
                                            .clickable(enabled = exists) { fullscreenImageName = shot.fileName },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (exists) {
                                            AsyncImage(
                                                model = viewModel.screenshotFile(shot.fileName),
                                                contentDescription = shot.originalName.ifBlank { "Trade screenshot" },
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(Icons.Outlined.BrokenImage, contentDescription = "Missing file", tint = ext.dimText, modifier = Modifier.size(TradifyIconSize.Standard))
                                                Text("Missing", style = MaterialTheme.typography.labelSmall, color = ext.dimText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    AppCard(modifier = Modifier.tradifyEntrance(3)) {
                        Text("Journal Notes", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        val notes = listOf(
                            "Market Analysis" to t.marketAnalysis,
                            "Entry Reason" to t.entryReason,
                            "Mistakes" to t.mistakes,
                            "Lessons Learned" to t.lessonsLearned,
                            "Comments" to t.comments
                        ).filter { it.second.isNotBlank() }

                        if (notes.isEmpty()) {
                            Text("No notes recorded for this entry.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        } else {
                            notes.forEachIndexed { idx, (title, body) ->
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(title, style = MaterialTheme.typography.labelSmall, color = ext.profit)
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                                }
                                if (idx < notes.lastIndex) HorizontalDivider(color = ext.divider)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete Record?") },
            text = { Text("This permanently removes the record and linked screenshots from local storage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDeleteDialog = false
                        viewModel.deleteTrade(tradeId) { onBack() }
                    },
                    modifier = Modifier.testTag("confirm_delete_trade_button")
                ) { Text("Delete", color = ext.loss) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (fullscreenImageName != null) {
        ZoomableImageDialog(
            model = viewModel.screenshotFile(fullscreenImageName!!),
            contentDescription = "Full screen chart screenshot",
            onDismiss = { fullscreenImageName = null }
        )
    }
}
