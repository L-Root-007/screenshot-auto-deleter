package com.example.screenshotautodeleter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var statusCard: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var permissionText: TextView
    private lateinit var toggleButton: MaterialButton
    private lateinit var settingsButton: MaterialButton
    private lateinit var popupButton: MaterialButton

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { updateUi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusCard = findViewById(R.id.statusCard)
        statusText = findViewById(R.id.statusText)
        permissionText = findViewById(R.id.permissionText)
        toggleButton = findViewById(R.id.toggleButton)
        settingsButton = findViewById(R.id.settingsButton)
        popupButton = findViewById(R.id.popupButton)

        toggleButton.setOnClickListener {
            if (hasRequiredPermissions()) {
                toggleService()
            } else {
                requestRequiredPermissions()
            }
        }

        settingsButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }

        popupButton.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateUi()
        if (isServiceEnabled() && hasRequiredPermissions()) {
            ScreenshotMonitorService.start(this)
        }
    }

    private fun toggleService() {
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val enabled = !prefs.getBoolean(Constants.KEY_SERVICE_ENABLED, false)
        prefs.edit().putBoolean(Constants.KEY_SERVICE_ENABLED, enabled).apply()
        if (enabled) {
            ScreenshotMonitorService.start(this)
        } else {
            ScreenshotMonitorService.stop(this)
        }
        updateUi()
    }

    private fun isServiceEnabled(): Boolean =
        getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
            .getBoolean(Constants.KEY_SERVICE_ENABLED, false)

    private fun requiredPermissions(): Array<String> {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
            perms += Manifest.permission.READ_MEDIA_IMAGES
        } else {
            perms += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return perms.toTypedArray()
    }

    private fun hasRequiredPermissions(): Boolean =
        requiredPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    private fun requestRequiredPermissions() {
        permissionLauncher.launch(requiredPermissions())
    }

    private fun updateUi() {
        val enabled = isServiceEnabled()
        val hasPerms = hasRequiredPermissions()

        val statusTitle = when {
            !hasPerms -> getString(R.string.status_missing_permissions)
            enabled -> getString(R.string.status_on)
            else -> getString(R.string.status_off)
        }
        val statusDetail = when {
            !hasPerms -> getString(R.string.status_missing_detail)
            enabled -> getString(R.string.status_on_detail)
            else -> getString(R.string.status_off_detail)
        }
        statusText.text = "$statusTitle\n$statusDetail"
        statusCard.setBackgroundResource(
            if (enabled && hasPerms) R.drawable.bg_status_on else R.drawable.bg_status_off
        )

        toggleButton.text = when {
            !hasPerms -> getString(R.string.grant_permissions)
            enabled -> getString(R.string.stop_monitoring)
            else -> getString(R.string.start_monitoring)
        }

        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        permissionText.text = if (missing.isEmpty()) {
            getString(R.string.permissions_granted)
        } else {
            getString(R.string.permissions_missing, missing.joinToString { it.substringAfterLast('.') })
        }

        popupButton.text = if (Settings.canDrawOverlays(this)) {
            getString(R.string.popups_allowed)
        } else {
            getString(R.string.allow_popups)
        }
    }
}
