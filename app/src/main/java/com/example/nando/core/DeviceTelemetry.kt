package com.example.nando.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.text.DecimalFormat

data class DeviceTelemetrySnapshot(
    val batteryPercent: Int?,
    val isCharging: Boolean,
    val isNetworkOnline: Boolean,
    val networkTransportLabel: String,
    val ramUsedGb: Double,
    val ramTotalGb: Double,
    val ramPercent: Int,
    val storageUsedGb: Double,
    val storageTotalGb: Double,
    val storagePercent: Int,
    val cpuCores: Int,
    val cpuStatusLabel: String
)

class DeviceTelemetryRepository(private val context: Context) {

    fun captureSnapshot(): DeviceTelemetrySnapshot {
        val (batteryPercent, isCharging) = readBattery()
        val (isOnline, transport) = readNetwork()
        val (ramUsed, ramTotal, ramPct) = readRam()
        val (storageUsed, storageTotal, storagePct) = readStorage()
        val cores = Runtime.getRuntime().availableProcessors()
        val cpuLabel = readCpuOrHonestStatus(cores)

        return DeviceTelemetrySnapshot(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            isNetworkOnline = isOnline,
            networkTransportLabel = transport,
            ramUsedGb = ramUsed,
            ramTotalGb = ramTotal,
            ramPercent = ramPct,
            storageUsedGb = storageUsed,
            storageTotalGb = storageTotal,
            storagePercent = storagePct,
            cpuCores = cores,
            cpuStatusLabel = cpuLabel
        )
    }

    private fun readBattery(): Pair<Int?, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val pct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val prop = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (prop in 0..100) prop else null
        }
        return pct to charging
    }

    private fun readNetwork(): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to "Unavailable"
        val network = cm.activeNetwork ?: return false to "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }
        return hasInternet to if (hasInternet) transport else "Offline"
    }

    private fun readRam(): Triple<Double, Double, Int> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Triple(0.0, 0.0, 0)
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalBytes = memInfo.totalMem.coerceAtLeast(1L)
        val usedBytes = (totalBytes - memInfo.availMem).coerceAtLeast(0L)
        val totalGb = bytesToGb(totalBytes)
        val usedGb = bytesToGb(usedBytes)
        val pct = ((usedBytes * 100.0) / totalBytes).toInt().coerceIn(0, 100)
        return Triple(usedGb, totalGb, pct)
    }

    private fun readStorage(): Triple<Double, Double, Int> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.totalBytes.coerceAtLeast(1L)
            val availBytes = stat.availableBytes
            val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
            val totalGb = bytesToGb(totalBytes)
            val usedGb = bytesToGb(usedBytes)
            val pct = ((usedBytes * 100.0) / totalBytes).toInt().coerceIn(0, 100)
            Triple(usedGb, totalGb, pct)
        } catch (_: Exception) {
            Triple(0.0, 0.0, 0)
        }
    }

    private fun readCpuOrHonestStatus(cores: Int): String {
        return try {
            val procStat = File("/proc/stat")
            if (procStat.canRead()) {
                val firstLine = procStat.bufferedReader().use { it.readLine() }
                if (!firstLine.isNullOrBlank()) "$cores Cores • Live Kernel" else "$cores Cores • Restricted"
            } else {
                "$cores Cores • OS Restricted"
            }
        } catch (_: Exception) {
            "$cores Cores • OS Restricted"
        }
    }

    private fun bytesToGb(bytes: Long): Double = bytes / (1024.0 * 1024.0 * 1024.0)

    companion object {
        private val oneDecimal = DecimalFormat("0.0")
        fun formatGb(value: Double): String = "${oneDecimal.format(value)} GB"
    }
}
