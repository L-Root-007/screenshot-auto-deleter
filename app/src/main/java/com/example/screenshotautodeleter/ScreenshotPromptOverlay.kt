package com.example.screenshotautodeleter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView

/**
 * Dark "Mark" popup shown over the current screen when a screenshot is detected.
 * Mirrors the design: left preview, shredder art + tagline, and 45m / 2h / 3d / Keep actions.
 */
class ScreenshotPromptOverlay(
    private val context: Context,
    private val info: ScreenshotInfo
) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var root: View? = null
    private val autoDismiss = Runnable { dismiss() }

    fun show() {
        if (root != null) return
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_screenshot_prompt, null)

        view.findViewById<ImageView>(R.id.previewImage)
            .setImageBitmap(loadPreview(info.uri))

        view.findViewById<View>(R.id.button45).setOnClickListener {
            DeleteScheduler.schedule(context, info.uri.toString(), 45)
            dismiss()
        }
        view.findViewById<View>(R.id.button2h).setOnClickListener {
            DeleteScheduler.schedule(context, info.uri.toString(), 120)
            dismiss()
        }
        view.findViewById<View>(R.id.button3d).setOnClickListener {
            DeleteScheduler.schedule(context, info.uri.toString(), 3 * 24 * 60)
            dismiss()
        }
        view.findViewById<View>(R.id.keepButton).setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.chevron).setOnClickListener { dismiss() }

        // Tapping the dimmed area dismisses (same as Keep).
        view.setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.card).setOnClickListener { /* consume tap */ }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            windowManager.addView(view, params)
            root = view
            handler.postDelayed(autoDismiss, 90_000)
        } catch (e: Exception) {
            root = null
        }
    }

    fun dismiss() {
        handler.removeCallbacks(autoDismiss)
        val view = root ?: return
        root = null
        runCatching { windowManager.removeView(view) }
    }

    private fun loadPreview(uri: Uri): Bitmap? = try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.setTargetSampleSize(3) }
    } catch (e: Exception) {
        null
    }
}
