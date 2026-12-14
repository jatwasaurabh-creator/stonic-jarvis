package com.stonic.jarvis

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.webkit.JavascriptInterface
import org.json.JSONObject

class StonicBridge(private val context: Context) {

    @JavascriptInterface
    fun openApp(appName: String): String {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val apps = pm.queryIntentActivities(mainIntent, 0)
            val query = appName.trim().lowercase()

            val match = apps.firstOrNull {
                val label = it.loadLabel(pm).toString().lowercase()
                label == query || label.contains(query)
            }

            if (match != null) {
                val launchIntent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    "Opened ${match.loadLabel(pm)} successfully."
                } else {
                    "Found app but could not launch it."
                }
            } else {
                "App '$appName' is not installed on this phone."
            }
        } catch (e: Exception) {
            "Error opening app: ${e.message}"
        }
    }

    @JavascriptInterface
    fun toggleFlashlight(turnOn: Boolean): String {
        return try {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList[0]
            camManager.setTorchMode(cameraId, turnOn)
            if (turnOn) "Flashlight turned ON." else "Flashlight turned OFF."
        } catch (e: Exception) {
            "Flashlight error: ${e.message}"
        }
    }

    @JavascriptInterface
    fun getDeviceStatus(): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val isCharging = bm.isCharging

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val availRamMb = memInfo.availMem / (1024 * 1024)
        val totalRamMb = memInfo.totalMem / (1024 * 1024)

        return JSONObject().apply {
            put("battery_percent", battery)
            put("is_charging", isCharging)
            put("available_ram_mb", availRamMb)
            put("total_ram_mb", totalRamMb)
            put("device_model", Build.MODEL)
        }.toString()
    }

    @JavascriptInterface
    fun openUrl(url: String): String {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened URL: $url"
        } catch (e: Exception) {
            "Failed to open URL: ${e.message}"
        }
    }

    @JavascriptInterface
    fun vibrate(ms: Long) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(ms)
        }
    }
}
