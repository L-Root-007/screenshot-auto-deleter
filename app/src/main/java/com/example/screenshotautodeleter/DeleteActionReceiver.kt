package com.example.screenshotautodeleter

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class DeleteActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(Constants.EXTRA_NOTIFICATION_ID, -1)
        val uri = intent.getStringExtra(Constants.EXTRA_URI) ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            Constants.ACTION_SCHEDULE_DELETE -> {
                val minutes = intent.getLongExtra(Constants.EXTRA_DELAY_MINUTES, -1)
                if (minutes > 0) {
                    scheduleDelete(context, uri, minutes)
                }
                if (notificationId != -1) nm.cancel(notificationId)
            }
            Constants.ACTION_KEEP -> {
                if (notificationId != -1) nm.cancel(notificationId)
            }
            Constants.ACTION_DELETE_NOW -> {
                scheduleDelete(context, uri, 0)
                if (notificationId != -1) nm.cancel(notificationId)
            }
        }
    }

    private fun scheduleDelete(context: Context, uri: String, delayMinutes: Long) {
        val data = workDataOf(Constants.EXTRA_URI to uri)
        val reqBuilder = OneTimeWorkRequestBuilder<DeleteScreenshotWorker>()
            .setInputData(data)
        if (delayMinutes > 0) {
            reqBuilder.setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        }
        // Tag by URI so we can avoid duplicates if needed; unique work keeps latest.
        val tag = "delete:$uri"
        WorkManager.getInstance(context).enqueueUniqueWork(
            tag,
            androidx.work.ExistingWorkPolicy.REPLACE,
            reqBuilder.build()
        )
    }
}
