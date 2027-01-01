package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.DateUtils
import com.example.ui.TradifyViewModel
import com.example.ui.components.AppCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradifyIconSize
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.TradifyTheme

@Composable
fun BackupRestoreScreen(
    viewModel: TradifyViewModel,
    onBack: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val ext = TradifyTheme.colors

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) viewModel.exportZipBackup(uri) }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.inspectZipBackup(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsv(uri) }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) viewModel.exportPdf(uri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Backup & Restore",
            subtitle = "Offline Storage Access Framework",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isBusy) {
                item {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.profit)
                            Text("Processing local archive...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(0)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Archive, contentDescription = null, tint = ext.profit, modifier = Modifier.size(TradifyIconSize.Standard))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Full Backup (ZIP)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Bundles strategies, USD-cent trades, settings, and app-private screenshots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryButton(
                        text = "Export Complete ZIP",
                        onClick = { exportZipLauncher.launch(viewModel.defaultBackupFilename("zip")) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_zip_button")
                    )
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(1)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, tint = ext.warning, modifier = Modifier.size(TradifyIconSize.Standard))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Restore from Archive", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Validates archive integrity before prompting to replace existing records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    SecondaryButton(
                        text = "Select ZIP Backup",
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_zip_button")
                    )
                }
            }

            item {
                AppCard(modifier = Modifier.tradifyEntrance(2)) {
                    Text("Export USD Reports", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Exact 2-decimal USD formatting (en-US) for spreadsheets and review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryButton(
                            text = "CSV",
                            leadingIcon = Icons.Outlined.Description,
                            onClick = { exportCsvLauncher.launch(viewModel.defaultBackupFilename("csv")) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        )
                        SecondaryButton(
                            text = "PDF",
                            leadingIcon = Icons.Outlined.PictureAsPdf,
                            onClick = { exportPdfLauncher.launch(viewModel.defaultBackupFilename("pdf")) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_button")
                        )
                    }
                }
            }
        }
    }

    pendingRestore?.let { (_, preview) ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingRestore() },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Confirm Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This will replace all current local records and screenshots:")
                    Text("• Strategies: ${preview.strategyCount}")
                    Text("• Records: ${preview.tradeCount}")
                    Text("• Screenshots: ${preview.screenshotCount}")
                    if (preview.missingScreenshotFiles > 0) {
                        Text(
                            "${preview.missingScreenshotFiles} referenced screenshot file(s) missing from ZIP.",
                            color = ext.warning,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "Schema v${preview.schemaVersion} · ${DateUtils.formatDate(DateUtils.today(), prefs.dateFormat)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.dimText
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.confirmRestore()
                }) { Text("Replace & Restore", color = ext.warning) }
            },
            dismissButton = { TextButton(onClick = { viewModel.cancelPendingRestore() }) { Text("Cancel") } }
        )
    }
}
