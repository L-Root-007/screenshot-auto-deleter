package com.example.screenshotautodeleter

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object DeleteScheduler {

    /**
     * Schedules deletion of [uri] after [delayMinutes]. A delay <= 0 deletes almost immediately.
     */
    fun schedule(context: Context, uri: String, delayMinutes: Long) {
        val request = OneTimeWorkRequestBuilder<DeleteScreenshotWorker>()
            .setInputData(workDataOf(Constants.EXTRA_URI to uri))
            .setInitialDelay(if (delayMinutes > 0) delayMinutes else 0, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "delete:$uri",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
