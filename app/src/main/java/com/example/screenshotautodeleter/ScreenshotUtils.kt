package com.example.screenshotautodeleter

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore

object ScreenshotUtils {

    fun isScreenshot(displayName: String?, relativePath: String?): Boolean {
        val name = displayName?.lowercase() ?: ""
        val path = relativePath?.lowercase() ?: ""
        return name.contains("screenshot") ||
            path.contains("screenshot") ||
            path.contains("screen_shot") ||
            path.contains("screenshots")
    }

    fun queryLatestScreenshot(context: Context): ScreenshotInfo? {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.RELATIVE_PATH
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)

            var checked = 0
            while (cursor.moveToNext() && checked < 20) {
                checked++
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol)
                val dateAdded = cursor.getLong(dateCol)
                val relPath = cursor.getString(pathCol)
                if (isScreenshot(name, relPath)) {
                    val uri = ContentUris.withAppendedId(collection, id)
                    return ScreenshotInfo(id, uri, name ?: "Screenshot", dateAdded)
                }
            }
        }
        return null
    }
}

data class ScreenshotInfo(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateAddedSeconds: Long
)

class ScreenshotObserver(
    handler: Handler = Handler(Looper.getMainLooper()),
    private val onScreenshot: () -> Unit
) : ContentObserver(handler) {
    private var lastTriggeredAt = 0L

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        val now = System.currentTimeMillis()
        // MediaStore often fires multiple callbacks for one insert; debounce.
        if (now - lastTriggeredAt < 1500) return
        lastTriggeredAt = now
        onScreenshot()
    }
}
