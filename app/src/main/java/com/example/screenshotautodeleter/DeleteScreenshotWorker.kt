package com.example.screenshotautodeleter

import android.app.RecoverableSecurityException
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DeleteScreenshotWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uriString = inputData.getString(Constants.EXTRA_URI) ?: return Result.failure()
        val uri = Uri.parse(uriString)
        return try {
            val rows = applicationContext.contentResolver.delete(uri, null, null)
            if (rows > 0) {
                Log.i(TAG, "Deleted screenshot: $uri")
            } else {
                Log.w(TAG, "No rows deleted for: $uri (may already be gone)")
            }
            Result.success()
        } catch (e: SecurityException) {
            // On Android 10+ deleting media not owned by the app may require user consent.
            // We cannot launch the consent UI from background reliably; log and fail gracefully.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                Log.w(TAG, "Delete requires user consent for $uri: ${e.message}")
            } else {
                Log.e(TAG, "Failed to delete $uri", e)
            }
            Result.failure()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete $uri", e)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "DeleteScreenshotWorker"
    }
}
