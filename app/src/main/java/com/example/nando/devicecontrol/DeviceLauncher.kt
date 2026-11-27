package com.example.nando.devicecontrol

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

sealed interface DeviceLaunchOutcome {
    data class Launched(val message: String) : DeviceLaunchOutcome
    data class Unavailable(val reason: String) : DeviceLaunchOutcome
}

class DeviceLauncher(private val context: Context) {

    fun launchYouTube(): DeviceLaunchOutcome {
        val packageIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        if (packageIntent != null) {
            return startActivitySafely(packageIntent, "Opened YouTube application.")
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
        return startActivitySafely(webIntent, "Opened YouTube in web browser.")
    }

    fun launchWhatsApp(): DeviceLaunchOutcome {
        val packageIntent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
        return if (packageIntent != null) {
            startActivitySafely(packageIntent, "Opened WhatsApp application.")
        } else {
            DeviceLaunchOutcome.Unavailable("WhatsApp is not installed on this device.")
        }
    }

    fun launchBrowser(url: String = "https://www.google.com"): DeviceLaunchOutcome {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return startActivitySafely(webIntent, "Opened web browser.")
    }

    fun launchAndroidSettings(): DeviceLaunchOutcome {
        val settingsIntent = Intent(Settings.ACTION_SETTINGS)
        return startActivitySafely(settingsIntent, "Opened Android system settings.")
    }

    fun launchMusicApp(): DeviceLaunchOutcome {
        val musicIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
        }
        return startActivitySafely(musicIntent, "Opened default music player.")
    }

    fun launchDisplaySettings(): DeviceLaunchOutcome {
        val displayIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS)
        return startActivitySafely(displayIntent, "Opened system display & brightness settings.")
    }

    private fun startActivitySafely(intent: Intent, successMessage: String): DeviceLaunchOutcome {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            DeviceLaunchOutcome.Launched(successMessage)
        } catch (e: Exception) {
            DeviceLaunchOutcome.Unavailable(
                "No compatible system handler found (${e.localizedMessage ?: "ActivityNotFound"})."
            )
        }
    }
}
