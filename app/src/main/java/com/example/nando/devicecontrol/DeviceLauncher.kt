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

    fun searchWeb(query: String): DeviceLaunchOutcome {
        val encoded = Uri.encode(query.trim())
        val url = if (encoded.isBlank()) "https://www.google.com" else "https://www.google.com/search?q=$encoded"
        return startActivitySafely(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Opened web search in browser.")
    }

    fun draftWhatsAppMessage(phoneDigitsOrEmpty: String, message: String): DeviceLaunchOutcome {
        val cleanPhone = phoneDigitsOrEmpty.filter { it.isDigit() }
        val encodedMsg = Uri.encode(message.trim())
        if (cleanPhone.isNotBlank()) {
            val waUri = Uri.parse("https://wa.me/$cleanPhone?text=$encodedMsg")
            val intent = Intent(Intent.ACTION_VIEW, waUri)
            return startActivitySafely(intent, "Opened WhatsApp draft (tap Send in WhatsApp when ready).")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message.trim())
            setPackage("com.whatsapp")
        }
        val outcome = startActivitySafely(shareIntent, "Opened WhatsApp draft chooser (tap Send when ready).")
        if (outcome is DeviceLaunchOutcome.Launched) return outcome
        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=$encodedMsg"))
        return startActivitySafely(fallback, "Opened WhatsApp web draft.")
    }

    fun draftEmail(recipient: String, subject: String, body: String): DeviceLaunchOutcome {
        val mailto = Uri.parse("mailto:${Uri.encode(recipient.trim())}")
        val emailIntent = Intent(Intent.ACTION_SENDTO, mailto).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject.trim())
            putExtra(Intent.EXTRA_TEXT, body.trim())
        }
        return startActivitySafely(emailIntent, "Opened email composer draft (tap Send in your email app).")
    }

    fun draftSms(phoneNumber: String, body: String): DeviceLaunchOutcome {
        val cleanNumber = phoneNumber.trim()
        val smsUri = Uri.parse("smsto:${Uri.encode(cleanNumber)}")
        val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", body.trim())
        }
        return startActivitySafely(smsIntent, "Opened SMS draft composer (tap Send in Messages).")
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
