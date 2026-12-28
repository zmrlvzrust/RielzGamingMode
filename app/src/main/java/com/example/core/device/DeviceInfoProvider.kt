package com.example.core.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.core.telemetry.GpuHardwareInfo
import java.util.Locale

data class DeviceInfoSnapshot(
    val brandModel: String,
    val manufacturer: String,
    val deviceCode: String,
    val androidVersion: String,
    val securityPatch: String,
    val socHardware: String,
    val supportedAbis: String,
    val cpuCores: Int,
    val ramTotalGb: Float,
    val ramAvailGb: Float,
    val storageTotalGb: Float,
    val storageAvailGb: Float,
    val displayResolution: String,
    val maxRefreshRateHz: Float,
    val gpuRenderer: String,
    val gpuVendor: String,
    val vulkanVersion: String,
    val glesVersion: String,
    val batteryHealth: String,
    val batteryTech: String,
    val batteryVoltageV: Float?,
    val batteryTempC: Float
)

object DeviceInfoProvider {

    fun collect(
        context: Context,
        gpuInfo: GpuHardwareInfo,
        ramTotalMb: Long,
        ramAvailMb: Long
    ): DeviceInfoSnapshot {
        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val storageTotalGb = statFs?.let { (it.totalBytes / (1024.0 * 1024.0 * 1024.0)).toFloat() } ?: 0f
        val storageAvailGb = statFs?.let { (it.availableBytes / (1024.0 * 1024.0 * 1024.0)).toFloat() } ?: 0f

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good (Sehat)"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }
        val mv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim().ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }

        val dm = context.resources.displayMetrics
        val resolution = "${dm.widthPixels} × ${dm.heightPixels} (${dm.densityDpi} dpi)"

        return DeviceInfoSnapshot(
            brandModel = "${Build.BRAND.replaceFirstChar { it.titlecase(Locale.getDefault()) }} ${Build.MODEL}",
            manufacturer = Build.MANUFACTURER,
            deviceCode = "${Build.DEVICE} / ${Build.BOARD}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            securityPatch = Build.VERSION.SECURITY_PATCH,
            socHardware = socName,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            ramTotalGb = ramTotalMb / 1024f,
            ramAvailGb = ramAvailMb / 1024f,
            storageTotalGb = storageTotalGb,
            storageAvailGb = storageAvailGb,
            displayResolution = resolution,
            maxRefreshRateHz = gpuInfo.maxRefreshRateHz,
            gpuRenderer = gpuInfo.renderer,
            gpuVendor = gpuInfo.vendor,
            vulkanVersion = gpuInfo.vulkanVersionString,
            glesVersion = "OpenGL ES ${gpuInfo.glesMajorMinor}",
            batteryHealth = healthLabel,
            batteryTech = tech,
            batteryVoltageV = if (mv > 0) mv / 1000f else null,
            batteryTempC = tempTenths / 10f
        )
    }
}
