package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.DateFormatOption
import com.example.core.util.FormatUtils
import com.example.ui.TradifyViewModel
import com.example.ui.components.AppCard
import com.example.ui.components.FinancialStatCard
import com.example.ui.components.MarketSelector
import com.example.ui.components.SegmentedPill
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradifyIconSize
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.TradifyTheme

@Composable
fun SettingsScreen(
    viewModel: TradifyViewModel,
    onBack: () -> Unit,
    onOpenStrategies: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val storage by viewModel.storageInfo.collectAsStateWithLifecycle()
    val ext = TradifyTheme.colors

    LaunchedEffect(Unit) { viewModel.refreshStorageInfo() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Settings",
            subtitle = "Offline preferences & device storage",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard(modifier = Modifier.tradifyEntrance(0)) {
                    Text("Appearance & Currency", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.Standard))
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                                Text("Deep charcoal terminal theme", style = MaterialTheme.typography.labelSmall, color = ext.dimText)
                            }
                        }
                        Switch(
                            checked = prefs.darkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ext.profit),
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = ext.divider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Reporting Currency", style = MaterialTheme.typography.bodyLarge)
                            Text("Exact integer-cent USD ledger (en-US)", style = MaterialTheme.typography.labelSmall, color = ext.dimText)
                        }
                        StatusPill("USD $", ext.profit, ext.profitContainer)
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(1)) {
                    Text("Date & Time", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DateFormatOption.entries.forEach { df ->
                            SegmentedPill(
                                label = df.label,
                                selected = prefs.dateFormat == df,
                                onClick = { viewModel.setDateFormat(df) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("24-Hour Time", style = MaterialTheme.typography.bodyLarge)
                            Text("Display 14:30 instead of 2:30 PM", style = MaterialTheme.typography.labelSmall, color = ext.dimText)
                        }
                        Switch(
                            checked = prefs.use24HourTime,
                            onCheckedChange = { viewModel.setUse24HourTime(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ext.profit),
                            modifier = Modifier.testTag("settings_24h_switch")
                        )
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(2)) {
                    Text("Default Market", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    MarketSelector(
                        selectedMarket = prefs.defaultMarket,
                        onSelect = { if (it != null) viewModel.setDefaultMarket(it) },
                        includeAll = false,
                        tagPrefix = "settings_market"
                    )
                }
            }

            item {
                AppCard(
                    modifier = Modifier.tradifyEntrance(3),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    SettingsRow(Icons.Outlined.Tune, "Strategies", "Manage setups & USD win rates", onOpenStrategies)
                    HorizontalDivider(color = ext.divider)
                    SettingsRow(Icons.Outlined.Collections, "Screenshot Gallery", "Browse saved chart images", onOpenGallery)
                    HorizontalDivider(color = ext.divider)
                    SettingsRow(Icons.Outlined.Archive, "Backup & Restore", "ZIP archive, CSV & PDF export", onOpenBackup)
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(4)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.Standard))
                        Text("Local Storage", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancialStatCard("Database", FormatUtils.formatFileSize(storage.dbBytes), modifier = Modifier.weight(1f))
                        FinancialStatCard("Screenshots", FormatUtils.formatFileSize(storage.screenshotsBytes), modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancialStatCard("Records", storage.tradeCount.toString(), modifier = Modifier.weight(1f))
                        FinancialStatCard("Strategies", storage.strategyCount.toString(), modifier = Modifier.weight(1f))
                        FinancialStatCard("Images", storage.screenshotCount.toString(), modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(5)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = ext.profit, modifier = Modifier.size(TradifyIconSize.Standard))
                        Text("About TRADIFY", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "TRADIFY v1.0 · Personal Offline Trading Journal.\nData stays strictly on-device via Room SQLite, DataStore, and private file storage. No internet, accounts, or cloud sync.\n\nJournal only. Does not execute trades, connect to brokers, provide signals, or offer financial advice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = TradifyTheme.colors.mutedText, modifier = Modifier.size(TradifyIconSize.Standard))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TradifyTheme.colors.dimText)
            }
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = TradifyTheme.colors.dimText, modifier = Modifier.size(TradifyIconSize.Standard))
    }
}
