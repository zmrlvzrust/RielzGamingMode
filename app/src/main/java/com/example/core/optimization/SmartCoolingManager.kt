package com.example.core.optimization

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ArielGamingApp
import com.example.R
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.CoolingConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CoolingMode(val id: String, val label: String, val summary: String) {
    SMART("SMART", "Smart Cooling", "Auto-detects high temperature after gaming and lowers Ariel background load."),
    RAPID("RAPID", "Rapid Cooling", "Halts heavy polling and recommends stopping unnecessary background apps."),
    BATTERY("BATTERY", "Battery Cooling", "Highlights charging heat and encourages unplugging charger while hot."),
    PASSIVE("PASSIVE", "Passive Cooling", "Stops active optimizations and lets the device cool naturally.")
}

data class CoolingState(
    val isActive: Boolean = false,
    val activeMode: CoolingMode = CoolingMode.SMART,
    val startTempC: Float? = null,
    val currentTempC: Float = 0f,
    val targetTempC: Float = 36f,
    val progress: Float = 0f,
    val estimatedMinutesLeft: Int? = null,
    val tempCurve: List<Float> = emptyList(),
    val statusMessage: String = "Standby — monitoring battery temperature",
    val recommendation: String = "Temperature is within normal limits.",
    val startedAtMs: Long? = null
)

/**
 * Software-based post-gaming load reduction & thermal monitoring system.
 * Honest rule: Never claims to physically cool hardware or disable Android thermal throttling.
 */
class SmartCoolingManager(private val context: Context) {

    private val _state = MutableStateFlow(CoolingState())
    val state: StateFlow<CoolingState> = _state.asStateFlow()

    private var lastNotificationTag: String? = null

    fun activate(mode: CoolingMode, currentTempC: Float, config: CoolingConfig) {
        val target = (config.warmThresholdC - 2f).coerceIn(30f, 38f)
        _state.value = CoolingState(
            isActive = true,
            activeMode = mode,
            startTempC = currentTempC,
            currentTempC = currentTempC,
            targetTempC = target,
            progress = computeProgress(currentTempC, currentTempC, target),
            estimatedMinutesLeft = estimateMinutes(currentTempC, target),
            tempCurve = listOf(currentTempC),
            statusMessage = "${mode.label} active — lowering Ariel system overhead",
            recommendation = buildRecommendation(currentTempC, false, config),
            startedAtMs = System.currentTimeMillis()
        )
        if (config.coolingNotificationsEnabled) {
            postNotification(
                "activated",
                "Ariel Smart Cooling Activated",
                "Temp ${"%.1f".format(currentTempC)}°C • Target < ${"%.0f".format(target)}°C. Resting device recommended."
            )
        }
    }

    fun deactivate(reason: String = "Standby — monitoring battery temperature") {
        _state.update {
            it.copy(
                isActive = false,
                progress = 0f,
                estimatedMinutesLeft = null,
                statusMessage = reason
            )
        }
        lastNotificationTag = null
    }

    fun onTelemetryUpdate(snap: TelemetrySnapshot, config: CoolingConfig) {
        val temp = snap.batteryTempC
        if (temp <= 0f) return
        val rec = buildRecommendation(temp, snap.isCharging, config)
        val cur = _state.value

        if (!cur.isActive) {
            val nextCurve = (cur.tempCurve + temp).takeLast(30)
            _state.update {
                it.copy(currentTempC = temp, tempCurve = nextCurve, recommendation = rec)
            }
            return
        }

        val startT = cur.startTempC ?: temp
        val target = (config.warmThresholdC - 2f).coerceIn(30f, 38f)
        val prog = computeProgress(startT, temp, target)
        val estMin = estimateMinutes(temp, target)
        val curve = (cur.tempCurve + temp).takeLast(40)

        val reachedTarget = temp <= target
        val msg = when {
            reachedTarget -> "Cooling completed — battery returned to ${"%.1f".format(temp)}°C"
            temp < startT - 0.5f -> "Temperature decreasing (${"%.1f".format(temp)}°C)"
            temp >= config.veryHotThresholdC -> "Temperature still high (${"%.1f".format(temp)}°C) — pause gaming"
            else -> "${cur.activeMode.label} monitoring (${"%.1f".format(temp)}°C)"
        }

        _state.update {
            it.copy(
                isActive = !reachedTarget,
                currentTempC = temp,
                targetTempC = target,
                progress = prog,
                estimatedMinutesLeft = if (reachedTarget) 0 else estMin,
                tempCurve = curve,
                statusMessage = msg,
                recommendation = rec
            )
        }

        if (config.coolingNotificationsEnabled) {
            when {
                reachedTarget -> postNotification(
                    "completed",
                    "Cooling Completed",
                    "Device battery reached ${"%.1f".format(temp)}°C. Normal gaming mode ready."
                )
                temp >= config.criticalThresholdC -> postNotification(
                    "still_high",
                    "Critical Temperature Warning",
                    "Battery is ${"%.1f".format(temp)}°C. Stop gaming and remove charger immediately."
                )
                temp < startT - 1.5f -> postNotification(
                    "decreasing",
                    "Temperature Decreasing",
                    "Cooled from ${"%.1f".format(startT)}°C down to ${"%.1f".format(temp)}°C."
                )
            }
        }
    }

    private fun computeProgress(startC: Float, currentC: Float, targetC: Float): Float {
        if (currentC <= targetC) return 1f
        val totalDrop = (startC - targetC).coerceAtLeast(1f)
        val dropped = (startC - currentC).coerceAtLeast(0f)
        return (dropped / totalDrop).coerceIn(0f, 1f)
    }

    private fun estimateMinutes(currentC: Float, targetC: Float): Int {
        val diff = currentC - targetC
        if (diff <= 0f) return 0
        // Rough passive dissipation heuristic (~0.6°C / min when screen/apps rest)
        return (diff / 0.6f).toInt().coerceIn(1, 25)
    }

    private fun buildRecommendation(tempC: Float, charging: Boolean, config: CoolingConfig): String {
        return when {
            tempC >= config.criticalThresholdC -> "Critical heat! Close games, remove case, and unplug charger."
            tempC >= config.veryHotThresholdC && charging -> "Very hot while charging. Unplug charger and pause gaming."
            tempC >= config.veryHotThresholdC -> "Very hot. Stop gaming for 5–10 minutes to cool safely."
            tempC >= config.hotThresholdC && charging -> "Hot while charging. Consider pausing fast charge."
            tempC >= config.hotThresholdC -> "Hot. Lower graphics settings or enable Smart Cooling."
            tempC >= config.warmThresholdC -> "Warm. Keep airflow open around the device."
            else -> "Temperature is normal. Safe for gaming."
        }
    }

    private fun postNotification(tag: String, title: String, text: String) {
        if (lastNotificationTag == tag) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        lastNotificationTag = tag
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val n = NotificationCompat.Builder(context, ArielGamingApp.CHANNEL_COOLING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID_COOLING, n)
    }

    companion object {
        private const val NOTIF_ID_COOLING = 9202
    }
}
