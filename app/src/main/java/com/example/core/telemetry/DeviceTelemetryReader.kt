package com.example.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.util.Locale

data class TelemetrySnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float?,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val storageFreeGb: Float,
    val storageTotalGb: Float,
    val networkLabel: String
) {
    val ramUsedFraction: Float
        get() = if (ramTotalGb > 0f) (ramUsedGb / ramTotalGb).coerceIn(0f, 1f) else 0f

    val storageUsedFraction: Float
        get() = if (storageTotalGb > 0f) {
            ((storageTotalGb - storageFreeGb) / storageTotalGb).coerceIn(0f, 1f)
        } else 0f
}

object DeviceTelemetryReader {

    fun readSnapshot(context: Context): TelemetrySnapshot {
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val rawScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (rawLevel >= 0 && rawScale > 0) {
            ((rawLevel * 100f) / rawScale).toInt().coerceIn(0, 100)
        } else {
            (batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100).coerceIn(0, 100)
        }

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            (batteryManager?.isCharging == true)

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val tempC = if (tempTenths > 0) tempTenths / 10f else null

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        var ramTotalGb = 0f
        var ramUsedGb = 0f
        if (activityManager != null) {
            activityManager.getMemoryInfo(memInfo)
            val gbDiv = 1024f * 1024f * 1024f
            ramTotalGb = (memInfo.totalMem / gbDiv).coerceAtLeast(0f)
            val availGb = (memInfo.availMem / gbDiv).coerceAtLeast(0f)
            ramUsedGb = (ramTotalGb - availGb).coerceAtLeast(0f)
        }

        val (storageFreeGb, storageTotalGb) = try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val gbDiv = 1024f * 1024f * 1024f
            val total = (stat.totalBytes / gbDiv).coerceAtLeast(0f)
            val free = (stat.availableBytes / gbDiv).coerceAtLeast(0f)
            free to total
        } catch (_: Exception) {
            0f to 0f
        }

        val networkLabel = readNetworkLabel(context)

        return TelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            storageFreeGb = storageFreeGb,
            storageTotalGb = storageTotalGb,
            networkLabel = networkLabel
        )
    }

    private fun readNetworkLabel(context: Context): String {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "OFFLINE"
            val active = cm.activeNetwork ?: return "OFFLINE"
            val caps = cm.getNetworkCapabilities(active) ?: return "OFFLINE"
            val hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            val base = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> "ONLINE"
                else -> "OFFLINE"
            }
            if (hasVpn && base != "OFFLINE") "$base+VPN" else base
        } catch (_: SecurityException) {
            "ONLINE"
        } catch (_: Exception) {
            "OFFLINE"
        }
    }

    fun formatGb(value: Float): String = String.format(Locale.US, "%.1f", value)
}
