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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.ScreenshotEntity
import com.example.data.local.TradeWithScreenshots
import com.example.ui.TradifyViewModel
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyState
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ResultBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.components.pnlColor
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.TradifyTheme

@Composable
fun ScreenshotGalleryScreen(
    viewModel: TradifyViewModel,
    onBack: () -> Unit,
    onOpenTradeDetails: (Long) -> Unit
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val ext = TradifyTheme.colors

    val groupedByDate = remember(allItems) {
        allItems
            .filter { it.screenshots.isNotEmpty() }
            .groupBy { it.trade.dateEpochDay }
            .entries
            .sortedByDescending { it.key }
    }
    val totalScreenshots = remember(allItems) { allItems.sumOf { it.screenshots.size } }
    val totalBytes = remember(allItems) { allItems.sumOf { item -> item.screenshots.sumOf { it.sizeBytes } } }

    var previewItem by remember { mutableStateOf<Pair<TradeWithScreenshots, ScreenshotEntity>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Gallery",
            subtitle = if (totalScreenshots == 0) {
                "Grouped by date & trade"
            } else {
                "$totalScreenshots image(s) · ${FormatUtils.formatFileSize(totalBytes)}"
            },
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (groupedByDate.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Screenshots Yet",
                        description = "Attach chart images when logging trades to build your offline visual review archive.",
                        icon = Icons.Outlined.Collections
                    )
                }
            } else {
                groupedByDate.forEach { (epochDay, tradesOnDate) ->
                    item(key = "header_$epochDay") {
                        Text(
                            text = DateUtils.formatDate(epochDay, prefs.dateFormat),
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mutedText,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(tradesOnDate, key = { "group_${it.trade.id}" }) { record ->
                        AppCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTradeDetails(record.trade.id) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(record.trade.assetName, style = MaterialTheme.typography.titleMedium)
                                    ResultBadge(record.trade.recordType, record.trade.result)
                                }
                                Text(
                                    text = FormatUtils.formatUsd(record.trade.netPnlCents(), showSign = true),
                                    style = MoneySmallStyle,
                                    color = pnlColor(record.trade.netPnlCents())
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            record.screenshots.chunked(3).forEach { rowShots ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowShots.forEach { shot ->
                                        val exists = viewModel.screenshotExists(shot.fileName)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, ext.cardBorder, RoundedCornerShape(8.dp))
                                                .clickable { previewItem = record to shot },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (exists) {
                                                AsyncImage(
                                                    model = viewModel.screenshotFile(shot.fileName),
                                                    contentDescription = shot.originalName.ifBlank { "Chart screenshot" },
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
                                    repeat(3 - rowShots.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { (record, shot) ->
        if (viewModel.screenshotExists(shot.fileName)) {
            ZoomableImageDialog(
                model = viewModel.screenshotFile(shot.fileName),
                contentDescription = shot.originalName.ifBlank { "Chart screenshot" },
                onDismiss = { previewItem = null },
                bottomContent = {
                    PrimaryButton(
                        text = "Open ${record.trade.assetName}",
                        leadingIcon = Icons.Outlined.OpenInNew,
                        onClick = {
                            previewItem = null
                            onOpenTradeDetails(record.trade.id)
                        }
                    )
                }
            )
        } else {
            previewItem = null
        }
    }
}
