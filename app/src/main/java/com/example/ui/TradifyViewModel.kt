package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.model.DateFormatOption
import com.example.core.model.MarketType
import com.example.core.util.DateUtils
import com.example.data.backup.BackupPreview
import com.example.data.local.ScreenshotEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeWithScreenshots
import com.example.data.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StorageInfo(
    val dbBytes: Long = 0L,
    val screenshotsBytes: Long = 0L,
    val screenshotCount: Int = 0,
    val tradeCount: Int = 0,
    val strategyCount: Int = 0
)

class TradifyViewModel(private val container: AppContainer) : ViewModel() {

    val repository = container.repository
    val preferencesRepository = container.preferencesRepository
    val backupManager = container.backupManager

    val allTrades: StateFlow<List<TradeWithScreenshots>> = repository.allTrades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStrategies: StateFlow<List<StrategyEntity>> = repository.allStrategies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScreenshots: StateFlow<List<ScreenshotEntity>> = repository.allScreenshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _storageInfo = MutableStateFlow(StorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<Pair<Boolean, String>?>(null) // (isError, message)
    val statusBanner: StateFlow<Pair<Boolean, String>?> = _statusBanner.asStateFlow()

    private val _pendingRestore = MutableStateFlow<Pair<Uri, BackupPreview>?>(null)
    val pendingRestore: StateFlow<Pair<Uri, BackupPreview>?> = _pendingRestore.asStateFlow()

    fun observeTrade(tradeId: Long): Flow<TradeWithScreenshots?> = repository.observeTrade(tradeId)

    fun screenshotFile(fileName: String) = repository.screenshotStorage.fileFor(fileName)

    fun screenshotExists(fileName: String): Boolean = repository.screenshotStorage.exists(fileName)

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showMessage(message: String, isError: Boolean = false) {
        _statusBanner.value = isError to message
    }

    fun refreshStorageInfo() {
        viewModelScope.launch {
            runCatching {
                val dbBytes = repository.getDatabaseSizeBytes()
                val shotBytes = repository.getScreenshotsSizeBytes()
                val shots = repository.getAllScreenshotsOnce().size
                val trades = repository.getAllTradesOnce().size
                val strategies = repository.getAllStrategiesOnce().size
                StorageInfo(
                    dbBytes = dbBytes,
                    screenshotsBytes = shotBytes,
                    screenshotCount = shots,
                    tradeCount = trades,
                    strategyCount = strategies
                )
            }.onSuccess { _storageInfo.value = it }
        }
    }

    suspend fun loadTradeForEdit(tradeId: Long): TradeWithScreenshots? =
        repository.getTradeOnce(tradeId)

    suspend fun saveTrade(
        existingId: Long?,
        trade: TradeEntity,
        newImageUris: List<Uri>,
        removedScreenshotIds: Set<Long>
    ): Result<Long> {
        return repository.saveTrade(existingId, trade, newImageUris, removedScreenshotIds).also {
            refreshStorageInfo()
        }
    }

    fun deleteTrade(tradeId: Long, onDone: (() -> Unit)? = null) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTrade(tradeId)
                .onSuccess {
                    refreshStorageInfo()
                    showMessage("Record deleted.")
                    onDone?.invoke()
                }
                .onFailure { showMessage(it.message ?: "Failed to delete record.", isError = true) }
            _isBusy.value = false
        }
    }

    fun addStrategy(name: String, description: String, onResult: ((Result<Long>) -> Unit)? = null) {
        viewModelScope.launch {
            val res = repository.addStrategy(name, description)
            res.onSuccess {
                refreshStorageInfo()
                showMessage("Strategy \"$name\" added.")
            }.onFailure {
                showMessage(it.message ?: "Could not add strategy.", isError = true)
            }
            onResult?.invoke(res)
        }
    }

    fun updateStrategy(id: Long, name: String, description: String, onResult: ((Result<Unit>) -> Unit)? = null) {
        viewModelScope.launch {
            val res = repository.updateStrategy(id, name, description)
            res.onSuccess {
                showMessage("Strategy updated.")
            }.onFailure {
                showMessage(it.message ?: "Could not update strategy.", isError = true)
            }
            onResult?.invoke(res)
        }
    }

    fun deleteStrategy(id: Long, name: String) {
        viewModelScope.launch {
            repository.deleteStrategy(id)
                .onSuccess {
                    refreshStorageInfo()
                    showMessage("Strategy \"$name\" deleted. Historical trades preserved.")
                }
                .onFailure {
                    showMessage(it.message ?: "Could not delete strategy.", isError = true)
                }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkMode(enabled) }
    }

    fun setDateFormat(format: DateFormatOption) {
        viewModelScope.launch { preferencesRepository.setDateFormat(format) }
    }

    fun setUse24HourTime(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUse24HourTime(enabled) }
    }

    fun setDefaultMarket(market: MarketType) {
        viewModelScope.launch { preferencesRepository.setDefaultMarket(market) }
    }

    fun exportZipBackup(targetUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            backupManager.exportZipBackup(targetUri)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage("Backup failed: ${it.message}", isError = true) }
            _isBusy.value = false
        }
    }

    fun inspectZipBackup(sourceUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            backupManager.inspectZipBackup(sourceUri)
                .onSuccess { preview -> _pendingRestore.value = sourceUri to preview }
                .onFailure { showMessage("Invalid backup: ${it.message}", isError = true) }
            _isBusy.value = false
        }
    }

    fun cancelPendingRestore() {
        _pendingRestore.value = null
    }

    fun confirmRestore() {
        val pending = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            _isBusy.value = true
            backupManager.restoreZipBackup(pending.first, pending.second)
                .onSuccess {
                    refreshStorageInfo()
                    showMessage(it)
                }
                .onFailure { showMessage("Restore failed: ${it.message}", isError = true) }
            _isBusy.value = false
        }
    }

    fun exportCsv(targetUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            backupManager.exportCsv(targetUri)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage("CSV export failed: ${it.message}", isError = true) }
            _isBusy.value = false
        }
    }

    fun exportPdf(targetUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            backupManager.exportPdf(targetUri)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage("PDF export failed: ${it.message}", isError = true) }
            _isBusy.value = false
        }
    }

    fun defaultBackupFilename(extension: String): String {
        val today = DateUtils.today()
        val stamp = "%04d%02d%02d".format(today.year, today.month, today.day)
        return "tradify_${stamp}.$extension"
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TradifyViewModel(container) as T
        }
    }
}
