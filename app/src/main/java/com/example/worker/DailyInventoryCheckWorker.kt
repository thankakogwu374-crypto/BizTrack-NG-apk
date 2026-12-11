package com.example.worker

import android.content.Context
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.BizTrackDatabase
import com.example.security.SessionPreferences
import java.util.concurrent.TimeUnit

class DailyInventoryCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = BizTrackDatabase.getInstance(applicationContext)
            val lowStockCount = db.productDao().getLowStockSnapshot().size
            val debtorCount = db.customerDao().getDebtorsSnapshot().size
            SessionPreferences(applicationContext).recordAuditResult(
                timestampMillis = System.currentTimeMillis(),
                lowStockCount = lowStockCount,
                debtorCount = debtorCount
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "biztrack_daily_inventory_audit"

        fun schedule(context: Context) {
            val appContext = context.applicationContext
            if (!WorkManager.isInitialized()) {
                WorkManager.initialize(appContext, Configuration.Builder().build())
            }
            val request = PeriodicWorkRequestBuilder<DailyInventoryCheckWorker>(
                12, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
