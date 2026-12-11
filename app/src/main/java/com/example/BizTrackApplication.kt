package com.example

import android.app.Application
import com.example.data.local.BizTrackDatabase
import com.example.data.repository.BackupRepository
import com.example.data.repository.BizTrackRepository
import com.example.security.SessionPreferences
import com.example.worker.DailyInventoryCheckWorker

class AppContainer(application: Application) {
    val database: BizTrackDatabase by lazy { BizTrackDatabase.getInstance(application) }
    val repository: BizTrackRepository by lazy { BizTrackRepository(database) }
    val backupRepository: BackupRepository by lazy { BackupRepository(database) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }
}

class BizTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DailyInventoryCheckWorker.schedule(this)
    }
}
