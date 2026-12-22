package com.mctech.learnit

import android.app.Application
import android.content.Context
import com.mctech.learnit.data.SettingsRepository
import com.mctech.learnit.words.data.AppDatabase
import com.mctech.learnit.words.data.LeitnerRepository
import com.mctech.learnit.words.data.backup.BackupManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class LearnitApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual DI container. */
class AppContainer(context: Context) {
    /** App-wide coroutine scope. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: AppDatabase by lazy { AppDatabase.build(context) }
    val repository: LeitnerRepository by lazy { LeitnerRepository(database) }
    val settings = SettingsRepository(context)
    val backup: BackupManager by lazy { BackupManager(database) }
}
