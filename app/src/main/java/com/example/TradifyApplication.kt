package com.example

import android.app.Application
import com.example.data.backup.BackupManager
import com.example.data.local.TradifyDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.TradifyRepository
import com.example.data.storage.ScreenshotStorage

class AppContainer(context: Application) {
    val database: TradifyDatabase = TradifyDatabase.getInstance(context)
    val screenshotStorage: ScreenshotStorage = ScreenshotStorage(context)
    val repository: TradifyRepository = TradifyRepository(database, screenshotStorage)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val backupManager: BackupManager = BackupManager(context, repository, preferencesRepository)
}

class TradifyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
