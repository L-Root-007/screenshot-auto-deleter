package com.example.screenshotautodeleter

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.app.NotificationCompat
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

class ScreenshotMonitorService : Service() {

    private lateinit var observer: ScreenshotObserver
    private val handler = Handler(Looper.getMainLooper())
    private var lastHandledId: Long = -1
    private var overlay: ScreenshotPromptOverlay? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
        observer = ScreenshotObserver { handler.post { handleNewScreenshot() } }
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Constants.NOTIF_MONITOR_ID, buildMonitorNotification())
        return START_STICKY
    }

    override fun onDestroy() {
        overlay?.dismiss()
        overlay = null
        contentResolver.unregisterContentObserver(observer)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun handleNewScreenshot() {
        val info = ScreenshotUtils.queryLatestScreenshot(this) ?: return
        if (info.id == lastHandledId) return
        // Ignore screenshots older than 30 seconds to avoid spamming on service start.
        val ageSec = abs(System.currentTimeMillis() / 1000 - info.dateAddedSeconds)
        if (ageSec > 30) return
        lastHandledId = info.id

        if (Settings.canDrawOverlays(this)) {
            overlay?.dismiss()
            overlay = ScreenshotPromptOverlay(this, info).also { it.show() }
        } else {
            showScreenshotNotification(info)
        }
    }

    private fun showScreenshotNotification(info: ScreenshotInfo) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = (info.id % Int.MAX_VALUE).toInt().let { if (it == 0) 1 else it }

        val preview = loadPreview(info.uri)
        val takenAt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(info.dateAddedSeconds * 1000))

        val openIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(info.uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val contentPi = PendingIntent.getActivity(
            this, notifId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, Constants.CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(getColor(R.color.brand_dark_green))
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_body, info.displayName, takenAt))
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(preview)
                    .setSummaryText(getString(R.string.notif_summary, takenAt))
            )
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)

        for (option in TimeOptions.all) {
            val actionIntent = Intent(this, DeleteActionReceiver::class.java).apply {
                action = if (option.minutes < 0) Constants.ACTION_KEEP else Constants.ACTION_SCHEDULE_DELETE
                putExtra(Constants.EXTRA_URI, info.uri.toString())
                putExtra(Constants.EXTRA_DISPLAY_NAME, info.displayName)
                putExtra(Constants.EXTRA_DELAY_MINUTES, option.minutes)
                putExtra(Constants.EXTRA_NOTIFICATION_ID, notifId)
            }
            val requestCode = (notifId * 31 + option.minutes.toInt()).hashCode()
            val pi = PendingIntent.getBroadcast(
                this, requestCode, actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, option.label, pi)
        }

        nm.notify(notifId, builder.build())
    }

    private fun loadPreview(uri: Uri): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.setTargetSampleSize(2)
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(contentResolver, uri)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun buildMonitorNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, Constants.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(getColor(R.color.brand_dark_green))
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.monitor_notification))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                Constants.CHANNEL_MONITOR,
                "Screenshot monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Persistent service notification while monitoring screenshots" }
        )
        nm.createNotificationChannel(
            NotificationChannel(
                Constants.CHANNEL_ALERT,
                "Screenshot alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Alerts when a new screenshot is detected" }
        )
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, ScreenshotMonitorService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ScreenshotMonitorService::class.java))
        }
    }
}
