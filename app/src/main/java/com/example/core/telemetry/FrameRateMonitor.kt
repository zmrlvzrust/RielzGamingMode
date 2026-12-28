package com.example.core.telemetry

import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveFrameStats(
    val fps: Float? = null,
    val avgFrameTimeMs: Float? = null,
    val jankPercent: Float = 0f,
    val sampleCount: Int = 0
)

/**
 * Uses the official Android Window.OnFrameMetricsAvailableListener API to measure real
 * frame timing & FPS of our active window (and internal FrameGen benchmark).
 * Honest scope: Does NOT hook external games.
 */
class FrameRateMonitor {

    private val _stats = MutableStateFlow(LiveFrameStats())
    val stats: StateFlow<LiveFrameStats> = _stats.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private val frameDurationsMs = ArrayDeque<Double>()
    private var attachedWindow: Window? = null
    private var lastFrameTimestampNs: Long = 0L
    private val frameIntervalsMs = ArrayDeque<Double>()

    private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
        val tsNs = metrics.getMetric(FrameMetrics.VSYNC_TIMESTAMP)
        if (totalNs > 0L) {
            val durMs = totalNs / 1_000_000.0
            synchronized(frameDurationsMs) {
                frameDurationsMs.addLast(durMs)
                if (frameDurationsMs.size > 60) frameDurationsMs.removeFirst()
            }
        }
        if (lastFrameTimestampNs > 0L && tsNs > lastFrameTimestampNs) {
            val intervalMs = (tsNs - lastFrameTimestampNs) / 1_000_000.0
            if (intervalMs in 2.0..500.0) {
                synchronized(frameIntervalsMs) {
                    frameIntervalsMs.addLast(intervalMs)
                    if (frameIntervalsMs.size > 60) frameIntervalsMs.removeFirst()
                }
            }
        }
        lastFrameTimestampNs = tsNs

        val avgInterval: Double
        val avgDur: Double
        val jankPct: Float
        val count: Int
        synchronized(frameDurationsMs) {
            count = frameDurationsMs.size
            avgDur = if (count > 0) frameDurationsMs.average() else 0.0
            val janky = frameDurationsMs.count { it > 16.67 }
            jankPct = if (count > 0) (janky * 100f / count) else 0f
        }
        synchronized(frameIntervalsMs) {
            avgInterval = if (frameIntervalsMs.isNotEmpty()) frameIntervalsMs.average() else 0.0
        }
        if (avgInterval > 0.0) {
            val fps = (1000.0 / avgInterval).toFloat().coerceIn(1f, 240f)
            _stats.value = LiveFrameStats(
                fps = fps,
                avgFrameTimeMs = avgDur.toFloat(),
                jankPercent = jankPct,
                sampleCount = count
            )
        }
    }

    fun attach(window: Window) {
        if (attachedWindow === window) return
        detach()
        attachedWindow = window
        try {
            window.addOnFrameMetricsAvailableListener(listener, handler)
        } catch (_: Throwable) {
            attachedWindow = null
        }
    }

    fun detach() {
        attachedWindow?.let {
            try {
                it.removeOnFrameMetricsAvailableListener(listener)
            } catch (_: Throwable) {
            }
        }
        attachedWindow = null
    }
}
