package com.example.nando.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

data class PermissionAuditItem(
    val permissionName: String,
    val displayLabel: String,
    val isGranted: Boolean,
    val phaseRequirement: String,
    val usageNote: String
)

class PermissionGate(private val context: Context) {

    fun inspectPermissions(): List<PermissionAuditItem> {
        return listOf(
            PermissionAuditItem(
                permissionName = Manifest.permission.INTERNET,
                displayLabel = "Internet Access",
                isGranted = hasPermission(Manifest.permission.INTERNET),
                phaseRequirement = "Phase 1 (Install-time)",
                usageNote = "Required for network status and Phase 2+ approved AI providers."
            ),
            PermissionAuditItem(
                permissionName = Manifest.permission.ACCESS_NETWORK_STATE,
                displayLabel = "Network State",
                isGranted = hasPermission(Manifest.permission.ACCESS_NETWORK_STATE),
                phaseRequirement = "Phase 1 (Install-time)",
                usageNote = "Reads live Wi-Fi / Cellular connectivity status for HUD telemetry."
            ),
            PermissionAuditItem(
                permissionName = Manifest.permission.RECORD_AUDIO,
                displayLabel = "Microphone",
                isGranted = hasPermission(Manifest.permission.RECORD_AUDIO),
                phaseRequirement = "Voice Engine (Runtime Permission)",
                usageNote = "Requested only when you tap the Mic button to speak with Nando."
            ),
            PermissionAuditItem(
                permissionName = Manifest.permission.CAMERA,
                displayLabel = "Camera",
                isGranted = hasPermission(Manifest.permission.CAMERA),
                phaseRequirement = "Phase 7 (Not Requested Yet)",
                usageNote = "Only requested when user initiates Camera workflows."
            )
        )
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }
}
