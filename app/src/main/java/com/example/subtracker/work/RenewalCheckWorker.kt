package com.example.subtracker.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Runs once a day via WorkManager. See RenewalChecker for the actual logic. */
class RenewalCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        RenewalChecker.checkAndNotify(applicationContext)
        return Result.success()
    }
}
