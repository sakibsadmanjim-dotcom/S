package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.domain.AnalyticsCalculator
import com.example.domain.StrategyPerformance
import com.example.ui.TradifyViewModel
import com.example.ui.components.AnimatedNumber
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FinancialStatCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TradifyIconSize
import com.example.ui.components.pnlColor
import com.example.ui.motion.tradifyEntrance
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TradifyTheme

@Composable
fun StrategyManagerScreen(
    viewModel: TradifyViewModel,
    onBack: () -> Unit
) {
    val allItems by viewModel.allTrades.collectAsStateWithLifecycle()
    val strategies by viewModel.allStrategies.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    val performanceList = remember(allItems, strategies) {
        AnalyticsCalculator.calculateStrategyBreakdown(
            trades = allItems.map { it.trade },
            strategies = strategies
        )
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingStrategy by remember { mutableStateOf<StrategyPerformance?>(null) }
    var deleteTarget by remember { mutableStateOf<StrategyPerformance?>(null) }
    val ext = TradifyTheme.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStrategy = null
                    showEditor = true
                },
                shape = RoundedCornerShape(12.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("strategy_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add strategy", modifier = Modifier.size(TradifyIconSize.TopBar))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SubScreenTopBar(
                title = "Strategies",
                subtitle = "${strategies.size} active · USD performance",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (performanceList.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No Strategies Yet",
                            description = "Create reusable setups to compare win rates and net USD profit.",
                            icon = Icons.Outlined.Tune,
                            ctaLabel = "Create Strategy",
                            onCtaClick = {
                                editingStrategy = null
                                showEditor = true
                            }
                        )
                    }
                } else {
                    itemsIndexed(performanceList, key = { _, it -> "${it.strategyId ?: "arch"}_${it.strategyName}" }) { idx, sp ->
                        AppCard(modifier = Modifier.tradifyEntrance(idx)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = sp.strategyName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        if (sp.isDeleted) {
                                            StatusPill("Archived", ext.warning, ext.warningContainer)
                                        }
                                    }
                                    if (sp.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(sp.description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                }
                                if (!sp.isDeleted && sp.strategyId != null) {
                                    Row {
                                        IconButton(onClick = { editingStrategy = sp; showEditor = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit strategy", tint = ext.mutedText, modifier = Modifier.size(TradifyIconSize.Standard))
                                        }
                                        IconButton(onClick = { deleteTarget = sp }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete strategy", tint = ext.loss, modifier = Modifier.size(TradifyIconSize.Standard))
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FinancialStatCard("Trades", sp.totalTrades.toString(), modifier = Modifier.weight(1f))
                                FinancialStatCard("W / L / BE", "${sp.wins}/${sp.losses}/${sp.breakeven}", modifier = Modifier.weight(1f))
                                FinancialStatCard("Win Rate", FormatUtils.formatPercent(sp.winRatePercent), modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = ext.divider)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Net P/L (USD)", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                AnimatedNumber(
                                    targetCents = sp.netPnlCents,
                                    style = MoneyMediumStyle,
                                    color = pnlColor(sp.netPnlCents),
                                    showSign = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val target = editingStrategy
        var name by remember(target) { mutableStateOf(target?.strategyName ?: "") }
        var desc by remember(target) { mutableStateOf(target?.description ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "Add Strategy" else "Edit Strategy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Strategy Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        minLines = 2,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = ext.loss, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.trim().isEmpty()) {
                        err = "Name is required."
                        return@TextButton
                    }
                    if (target?.strategyId != null) {
                        viewModel.updateStrategy(target.strategyId, name, desc) { res ->
                            res.onSuccess { showEditor = false }.onFailure { err = it.message }
                        }
                    } else {
                        viewModel.addStrategy(name, desc) { res ->
                            res.onSuccess { showEditor = false }.onFailure { err = it.message }
                        }
                    }
                }) { Text("Save", color = ext.profit) }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete \"${target.strategyName}\"?") },
            text = { Text("Historical trades are preserved and retain this strategy name as archived.") },
            confirmButton = {
                TextButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    target.strategyId?.let { viewModel.deleteStrategy(it, target.strategyName) }
                    deleteTarget = null
                }) { Text("Delete", color = ext.loss) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
