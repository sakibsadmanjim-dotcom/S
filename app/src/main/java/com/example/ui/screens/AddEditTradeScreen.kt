package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.model.RecordType
import com.example.core.model.TradeDirection
import com.example.core.model.TradeResult
import com.example.core.util.DateUtils
import com.example.core.util.FormatUtils
import com.example.data.local.ScreenshotEntity
import com.example.data.local.TradeEntity
import com.example.ui.TradifyViewModel
import com.example.ui.components.AnimatedNumber
import com.example.ui.components.AppCard
import com.example.ui.components.MarketSelector
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SaveSuccessOverlay
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedPill
import com.example.ui.components.StrategySelector
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.pnlColor
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TradifyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTradeScreen(
    viewModel: TradifyViewModel,
    editingTradeId: Long?,
    presetDateEpochDay: Long?,
    onSaved: (Long) -> Unit,
    onBack: (() -> Unit)?
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val strategies by viewModel.allStrategies.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ext = TradifyTheme.colors

    val isEditing = editingTradeId != null && editingTradeId > 0L

    var recordType by remember { mutableStateOf(RecordType.TRADE) }
    var dateEpochDay by remember { mutableLongStateOf(presetDateEpochDay ?: DateUtils.today().toEpochDay()) }
    var timeMinutes by remember { mutableIntStateOf(DateUtils.currentTimeMinutes()) }
    var marketType by remember { mutableStateOf(prefs.defaultMarket) }
    var assetName by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(TradeDirection.BUY) }
    var entryPriceText by remember { mutableStateOf("") }
    var exitPriceText by remember { mutableStateOf("") }
    var selectedStrategyId by remember { mutableStateOf<Long?>(null) }
    var selectedStrategyName by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(TradeResult.WIN) }
    var profitText by remember { mutableStateOf("") }
    var lossText by remember { mutableStateOf("") }
    var feesText by remember { mutableStateOf("") }
    var marketAnalysis by remember { mutableStateOf("") }
    var entryReason by remember { mutableStateOf("") }
    var mistakes by remember { mutableStateOf("") }
    var lessonsLearned by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf("") }
    var originalCreatedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var existingScreenshots by remember { mutableStateOf<List<ScreenshotEntity>>(emptyList()) }
    var removedScreenshotIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var newImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var initialized by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showSaveSuccess by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var strategyMenuExpanded by remember { mutableStateOf(false) }
    var showNewStrategyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.defaultMarket, initialized) {
        if (!isEditing && !initialized) {
            marketType = prefs.defaultMarket
            initialized = true
        }
    }

    LaunchedEffect(editingTradeId) {
        if (isEditing && editingTradeId != null) {
            val loaded = viewModel.loadTradeForEdit(editingTradeId)
            if (loaded != null) {
                val t = loaded.trade
                recordType = t.recordType
                dateEpochDay = t.dateEpochDay
                timeMinutes = t.timeMinutes
                marketType = t.marketType
                assetName = t.assetName
                direction = t.direction
                entryPriceText = t.entryPrice?.toString() ?: ""
                exitPriceText = t.exitPrice?.toString() ?: ""
                selectedStrategyId = t.strategyId
                selectedStrategyName = t.strategyNameSnapshot
                result = if (t.recordType == RecordType.ANALYSIS_ONLY) TradeResult.WIN else t.result
                profitText = FormatUtils.centsToInputString(t.profitCents)
                lossText = FormatUtils.centsToInputString(t.lossCents)
                feesText = FormatUtils.centsToInputString(t.feesCents)
                marketAnalysis = t.marketAnalysis
                entryReason = t.entryReason
                mistakes = t.mistakes
                lessonsLearned = t.lessonsLearned
                comments = t.comments
                originalCreatedAt = t.createdAt
                existingScreenshots = loaded.screenshots
                initialized = true
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            newImageUris = (newImageUris + uris).distinct()
        }
    }

    val previewProfitCents = if (recordType == RecordType.TRADE && result == TradeResult.WIN) {
        FormatUtils.parseUsdToCents(profitText, allowEmpty = true, allowNegative = false) ?: 0L
    } else 0L
    val previewLossCents = if (recordType == RecordType.TRADE && result == TradeResult.LOSS) {
        FormatUtils.parseUsdToCents(lossText, allowEmpty = true, allowNegative = false) ?: 0L
    } else 0L
    val previewFeesCents = if (recordType == RecordType.TRADE) {
        FormatUtils.parseUsdToCents(feesText, allowEmpty = true, allowNegative = false) ?: 0L
    } else 0L
    val previewNetCents = previewProfitCents - previewLossCents - previewFeesCents

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ext.profit,
        unfocusedBorderColor = ext.cardBorder,
        focusedContainerColor = MaterialTheme.colorScheme.background,
        unfocusedContainerColor = MaterialTheme.colorScheme.background
    )

    fun submitRecord() {
        if (isSaving || showSaveSuccess) return
        formError = null

        val cleanAsset = assetName.trim()
        if (cleanAsset.isEmpty()) {
            formError = "Please enter a trading pair or asset name."
            return
        }

        val parsedEntry = entryPriceText.trim().let {
            if (it.isEmpty()) null else it.replace(",", "").toDoubleOrNull()
        }
        if (entryPriceText.trim().isNotEmpty() && (parsedEntry == null || !parsedEntry.isFinite() || parsedEntry < 0.0)) {
            formError = "Entry price must be a valid positive number."
            return
        }
        val parsedExit = exitPriceText.trim().let {
            if (it.isEmpty()) null else it.replace(",", "").toDoubleOrNull()
        }
        if (exitPriceText.trim().isNotEmpty() && (parsedExit == null || !parsedExit.isFinite() || parsedExit < 0.0)) {
            formError = "Exit price must be a valid positive number."
            return
        }

        var profitCents = 0L
        var lossCents = 0L
        var feesCents = 0L
        val finalResult = if (recordType == RecordType.ANALYSIS_ONLY) TradeResult.PENDING else result

        if (recordType == RecordType.TRADE) {
            val feeParsed = FormatUtils.parseUsdToCents(feesText, allowEmpty = true, allowNegative = false)
            if (feeParsed == null) {
                formError = "Fees must be a non-negative USD amount (max 2 decimals)."
                return
            }
            feesCents = feeParsed

            when (result) {
                TradeResult.WIN -> {
                    val pParsed = FormatUtils.parseUsdToCents(profitText, allowEmpty = false, allowNegative = false)
                    if (pParsed == null || pParsed < 0L) {
                        formError = "Enter a valid non-negative USD profit amount (e.g. 125.50)."
                        return
                    }
                    profitCents = pParsed
                    lossCents = 0L
                }
                TradeResult.LOSS -> {
                    val lParsed = FormatUtils.parseUsdToCents(lossText, allowEmpty = false, allowNegative = false)
                    if (lParsed == null || lParsed < 0L) {
                        formError = "Enter a valid non-negative USD loss amount (e.g. 45.00)."
                        return
                    }
                    profitCents = 0L
                    lossCents = lParsed
                }
                TradeResult.BREAKEVEN, TradeResult.PENDING -> {
                    profitCents = 0L
                    lossCents = 0L
                }
            }
        }

        val syncDate = DateUtils.fromEpochDay(dateEpochDay)
        val entity = TradeEntity(
            id = if (isEditing) editingTradeId!! else 0L,
            recordType = recordType,
            dateEpochDay = dateEpochDay,
            year = syncDate.year,
            month = syncDate.month,
            dayOfMonth = syncDate.day,
            timeMinutes = timeMinutes,
            marketType = marketType,
            assetName = cleanAsset.uppercase(),
            direction = direction,
            entryPrice = parsedEntry,
            exitPrice = parsedExit,
            strategyId = selectedStrategyId,
            strategyNameSnapshot = selectedStrategyName,
            result = finalResult,
            profitCents = profitCents,
            lossCents = lossCents,
            feesCents = feesCents,
            currency = FormatUtils.DEFAULT_CURRENCY,
            marketAnalysis = marketAnalysis.trim(),
            entryReason = entryReason.trim(),
            mistakes = mistakes.trim(),
            lessonsLearned = lessonsLearned.trim(),
            comments = comments.trim(),
            createdAt = originalCreatedAt,
            updatedAt = System.currentTimeMillis()
        )

        isSaving = true
        scope.launch {
            val saveRes = viewModel.saveTrade(
                existingId = if (isEditing) editingTradeId else null,
                trade = entity,
                newImageUris = newImageUris,
                removedScreenshotIds = removedScreenshotIds
            )
            isSaving = false
            saveRes.onSuccess { savedId ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showSaveSuccess = true
                delay(650)
                showSaveSuccess = false
                onSaved(savedId)
            }.onFailure { err ->
                formError = err.message ?: "Failed to save record."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenTopBar(
                title = if (isEditing) "Edit Record" else "New Entry",
                subtitle = "Offline ledger · USD ($)",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (formError != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.lossContainer,
                            border = BorderStroke(1.dp, ext.loss.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formError!!,
                                color = ext.loss,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Record Type
                item {
                    AppCard {
                        Text("Record Type", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecordType.entries.forEach { rt ->
                                SegmentedPill(
                                    label = rt.label,
                                    selected = recordType == rt,
                                    onClick = { recordType = rt },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("record_type_${rt.name.lowercase()}")
                                )
                            }
                        }
                        if (recordType == RecordType.ANALYSIS_ONLY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Analysis-only entries are excluded from win rate and USD P/L totals.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }

                // Date & Time
                item {
                    AppCard {
                        Text("Date & Time", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        val dObj = DateUtils.fromEpochDay(dateEpochDay)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecondaryButton(
                                text = DateUtils.formatDate(dObj, prefs.dateFormat),
                                leadingIcon = Icons.Outlined.CalendarToday,
                                onClick = { showDatePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_date_button")
                            )
                            SecondaryButton(
                                text = DateUtils.formatTime(timeMinutes, prefs.use24HourTime),
                                leadingIcon = Icons.Outlined.Schedule,
                                onClick = { showTimePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_time_button")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Period: ${DateUtils.formatMonthYear(dObj.year, dObj.month)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.dimText
                        )
                    }
                }

                // Market & Asset
                item {
                    AppCard {
                        Text("Market & Instrument", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        MarketSelector(
                            selectedMarket = marketType,
                            onSelect = { if (it != null) marketType = it },
                            includeAll = false,
                            tagPrefix = "market_chip"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = assetName,
                            onValueChange = { assetName = it },
                            label = { Text("Trading Pair / Asset *") },
                            placeholder = { Text("EUR/USD, BTC/USD, AAPL") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("asset_name_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Direction", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            TradeDirection.entries.forEach { d ->
                                SegmentedPill(
                                    label = d.label,
                                    selected = direction == d,
                                    onClick = { direction = d },
                                    accentColor = MaterialTheme.colorScheme.onBackground,
                                    accentBg = ext.cardElevated,
                                    modifier = Modifier.testTag("direction_chip_${d.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = entryPriceText,
                                onValueChange = { entryPriceText = it },
                                label = { Text("Entry (Opt)") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("entry_price_input")
                            )
                            OutlinedTextField(
                                value = exitPriceText,
                                onValueChange = { exitPriceText = it },
                                label = { Text("Exit (Opt)") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("exit_price_input")
                            )
                        }
                    }
                }

                // Strategy Selector
                item {
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Strategy", style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                onClick = { showNewStrategyDialog = true },
                                modifier = Modifier.testTag("inline_add_strategy_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(com.example.ui.components.TradifyIconSize.Button), tint = ext.profit)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("New", color = ext.profit)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        StrategySelector(
                            strategies = strategies,
                            selectedStrategyName = selectedStrategyName,
                            expanded = strategyMenuExpanded,
                            onExpandedChange = { strategyMenuExpanded = it },
                            onSelect = { id, name ->
                                selectedStrategyId = id
                                selectedStrategyName = name
                            }
                        )
                    }
                }

                // Financial Result (USD cents)
                if (recordType == RecordType.TRADE) {
                    item {
                        AppCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Financial Result", style = MaterialTheme.typography.titleSmall)
                                AnimatedNumber(
                                    targetCents = previewNetCents,
                                    style = MoneyMediumStyle,
                                    color = pnlColor(previewNetCents),
                                    showSign = true
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(TradeResult.WIN, TradeResult.LOSS, TradeResult.BREAKEVEN).forEach { resOpt ->
                                    val (fg, bg) = when (resOpt) {
                                        TradeResult.WIN -> ext.profit to ext.profitContainer
                                        TradeResult.LOSS -> ext.loss to ext.lossContainer
                                        else -> ext.warning to ext.warningContainer
                                    }
                                    SegmentedPill(
                                        label = resOpt.label,
                                        selected = result == resOpt,
                                        onClick = {
                                            result = resOpt
                                            when (resOpt) {
                                                TradeResult.WIN -> lossText = ""
                                                TradeResult.LOSS -> profitText = ""
                                                TradeResult.BREAKEVEN, TradeResult.PENDING -> {
                                                    profitText = ""
                                                    lossText = ""
                                                }
                                            }
                                        },
                                        accentColor = fg,
                                        accentBg = bg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("result_chip_${resOpt.name.lowercase()}")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            when (result) {
                                TradeResult.WIN -> {
                                    OutlinedTextField(
                                        value = profitText,
                                        onValueChange = { profitText = it },
                                        label = { Text("Profit Amount ($) *") },
                                        placeholder = { Text("125.50") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = fieldColors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profit_amount_input")
                                    )
                                }
                                TradeResult.LOSS -> {
                                    OutlinedTextField(
                                        value = lossText,
                                        onValueChange = { lossText = it },
                                        label = { Text("Loss Amount ($) *") },
                                        placeholder = { Text("45.00") },
                                        prefix = { Text("$") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = fieldColors,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("loss_amount_input")
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "Breakeven sets profit & loss to $0.00. Fees still apply to Net P/L.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = feesText,
                                onValueChange = { feesText = it },
                                label = { Text("Trading Fees ($) (Optional)") },
                                placeholder = { Text("0.00") },
                                prefix = { Text("$") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fees_amount_input")
                            )
                        }
                    }
                }

                // Screenshots
                item {
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Chart Screenshots", style = MaterialTheme.typography.titleSmall)
                                Text("Saved privately on device", style = MaterialTheme.typography.labelSmall, color = ext.dimText)
                            }
                            SecondaryButton(
                                text = "Add",
                                leadingIcon = Icons.Outlined.AddPhotoAlternate,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("add_screenshots_button")
                            )
                        }

                        val activeExisting = existingScreenshots.filter { it.id !in removedScreenshotIds }
                        if (activeExisting.isNotEmpty() || newImageUris.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeExisting, key = { "existing_${it.id}" }) { shot ->
                                    ScreenshotThumb(
                                        model = viewModel.screenshotFile(shot.fileName),
                                        onRemove = { removedScreenshotIds = removedScreenshotIds + shot.id }
                                    )
                                }
                                items(newImageUris, key = { "new_$it" }) { uri ->
                                    ScreenshotThumb(
                                        model = uri,
                                        onRemove = { newImageUris = newImageUris.filterNot { u -> u == uri } }
                                    )
                                }
                            }
                        }
                    }
                }

                // Notes
                item {
                    AppCard {
                        Text("Notes & Review", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = marketAnalysis, onValueChange = { marketAnalysis = it },
                            label = { Text("Market Analysis") }, minLines = 2,
                            shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = entryReason, onValueChange = { entryReason = it },
                            label = { Text("Entry Reason") }, minLines = 2,
                            shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = mistakes, onValueChange = { mistakes = it },
                            label = { Text("Mistakes") }, minLines = 2,
                            shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = lessonsLearned, onValueChange = { lessonsLearned = it },
                            label = { Text("Lessons Learned") }, minLines = 2,
                            shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = comments, onValueChange = { comments = it },
                            label = { Text("Comments") }, minLines = 2,
                            shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    PrimaryButton(
                        text = if (isEditing) "Update Record" else "Save Record",
                        onClick = { submitRecord() },
                        loading = isSaving,
                        enabled = !isSaving && !showSaveSuccess,
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_trade_button")
                    )
                }
            }
        }

        // Save Success Micro-Interaction Overlay
        SaveSuccessOverlay(
            visible = showSaveSuccess,
            message = if (isEditing) "Record updated" else "Saved to journal",
            modifier = Modifier.align(Alignment.Center)
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toUtcMillis(DateUtils.fromEpochDay(dateEpochDay))
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateEpochDay = DateUtils.fromUtcMillis(it).toEpochDay() }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = timeMinutes / 60,
            initialMinute = timeMinutes % 60,
            is24Hour = prefs.use24HourTime
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    timeMinutes = state.hour * 60 + state.minute
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } }
        )
    }

    if (showNewStrategyDialog) {
        var newName by remember { mutableStateOf("") }
        var newDesc by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showNewStrategyDialog = false },
            title = { Text("New Strategy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it; err = null },
                        label = { Text("Strategy Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("Description (Optional)") },
                        minLines = 2,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err!!, color = ext.loss, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.trim().isEmpty()) {
                        err = "Name is required."
                        return@TextButton
                    }
                    viewModel.addStrategy(newName, newDesc) { res ->
                        res.onSuccess { id ->
                            selectedStrategyId = id
                            selectedStrategyName = newName.trim()
                            showNewStrategyDialog = false
                        }.onFailure { err = it.message }
                    }
                }) { Text("Create", color = ext.profit) }
            },
            dismissButton = { TextButton(onClick = { showNewStrategyDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ScreenshotThumb(
    model: Any,
    onRemove: () -> Unit
) {
    val ext = TradifyTheme.colors
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, ext.cardBorder, RoundedCornerShape(10.dp))
    ) {
        AsyncImage(
            model = model,
            contentDescription = "Selected chart screenshot",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clickable(onClick = onRemove)
                .padding(4.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove screenshot",
                    tint = ext.loss,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(com.example.ui.components.TradifyIconSize.Indicator)
                )
            }
        }
    }
}
