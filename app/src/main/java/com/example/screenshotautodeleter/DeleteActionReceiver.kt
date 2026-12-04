package com.example.screenshotautodeleter

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DeleteActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(Constants.EXTRA_NOTIFICATION_ID, -1)
        val uri = intent.getStringExtra(Constants.EXTRA_URI) ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            Constants.ACTION_SCHEDULE_DELETE -> {
                val minutes = intent.getLongExtra(Constants.EXTRA_DELAY_MINUTES, -1)
                if (minutes > 0) {
                    DeleteScheduler.schedule(context, uri, minutes)
                }
                if (notificationId != -1) nm.cancel(notificationId)
            }
            Constants.ACTION_KEEP -> {
                if (notificationId != -1) nm.cancel(notificationId)
            }
            Constants.ACTION_DELETE_NOW -> {
                DeleteScheduler.schedule(context, uri, 0)
                if (notificationId != -1) nm.cancel(notificationId)
            }
        }
    }
}
