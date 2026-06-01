package com.rotarynairobis.app

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d("SyncWorker", "Starting periodic background sync with livesite...")
        val context = applicationContext
        val database = DatabaseHelper.getDatabase(context)

        return try {
            val syncResult = SyncService.performSync(
                context = context,
                database = database,
                since = null,
                includeStatic = false // Consequent background runs do not need static files re-pulled
            )
            
            if (syncResult.isSuccess) {
                val summary = syncResult.getOrThrow()
                Log.d("SyncWorker", "Sync successful! Synced ${summary.postsSynced} posts and ${summary.mediaSynced} media items.")
                Result.success()
            } else {
                val error = syncResult.exceptionOrNull()
                Log.e("SyncWorker", "Sync failed: ${error?.message}")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e("SyncWorker", "Error executing periodic background sync", e)
            Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "RotaryNairobisPeriodicSync"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                1, TimeUnit.HOURS // Sync every hour to keep facts up-to-date
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // Keep the existing sync if already scheduled
                syncRequest
            )
            Log.d("SyncWorker", "Scheduled periodic sync work every 1 hour.")
        }
    }
}
