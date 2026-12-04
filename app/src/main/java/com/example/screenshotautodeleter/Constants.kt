package com.example.screenshotautodeleter

object Constants {
    const val CHANNEL_MONITOR = "screenshot_monitor"
    const val CHANNEL_ALERT = "screenshot_alert"
    const val NOTIF_MONITOR_ID = 1001

    const val ACTION_SCHEDULE_DELETE = "com.example.screenshotautodeleter.SCHEDULE_DELETE"
    const val ACTION_KEEP = "com.example.screenshotautodeleter.KEEP"
    const val ACTION_DELETE_NOW = "com.example.screenshotautodeleter.DELETE_NOW"

    const val EXTRA_URI = "extra_uri"
    const val EXTRA_DISPLAY_NAME = "extra_display_name"
    const val EXTRA_DELAY_MINUTES = "extra_delay_minutes"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    const val PREFS = "screenshot_auto_deleter_prefs"
    const val KEY_SERVICE_ENABLED = "service_enabled"
}
