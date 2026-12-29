package com.example.core.telemetry

/**
 * Parses real `dumpsys SurfaceFlinger --latency <layer>` output collected via Shizuku.
 * Measures actual presented frame timestamps (column 1), NOT display VSync schedule,
 * so a 60 FPS game on a 90Hz/120Hz screen reports ~60 FPS accurately.
 */
object SurfaceFlingerFpsParser {

    fun parse(rawOutput: String?): ExternalGameFrameStats? {
        if (rawOutput.isNullOrBlank() || rawOutput.startsWith("ERROR:")) return null
        val allLines = rawOutput.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val dataLines = if (allLines.firstOrNull()?.startsWith("LAYER:") == true) {
            allLines.drop(1)
        } else {
            allLines
        }
        if (dataLines.size < 5) return null

        val refreshPeriodNs = dataLines.first().toLongOrNull() ?: 0L
        val refreshMs = if (refreshPeriodNs in 1_000_000L..50_000_000L) {
            refreshPeriodNs / 1_000_000.0
        } else {
            16.67
        }

        val actualPresentNs = mutableListOf<Long>()
        for (row in dataLines.drop(1)) {
            val cols = row.split('\t')
            if (cols.size < 2) continue
            val actual = cols[1].toLongOrNull() ?: continue
            if (actual <= 0L || actual >= Long.MAX_VALUE - 1_000L) continue
            actualPresentNs.add(actual)
        }
        if (actualPresentNs.size < 5) return null

        val sortedUnique = actualPresentNs.distinct().sorted()
        if (sortedUnique.size < 5) return null

        val intervalsMs = mutableListOf<Double>()
        for (i in 1 until sortedUnique.size) {
            val dtMs = (sortedUnique[i] - sortedUnique[i - 1]) / 1_000_000.0
            // Filter idle pauses & duplicate/instant timestamps
            if (dtMs in 3.0..250.0) {
                intervalsMs.add(dtMs)
            }
        }
        if (intervalsMs.size < 4) return null

        // Trim extreme outliers when enough samples exist
        val sortedIntervals = intervalsMs.sorted()
        val trim = if (sortedIntervals.size >= 12) sortedIntervals.size / 10 else 0
        val core = sortedIntervals.subList(trim, sortedIntervals.size - trim)
        val avgIntervalMs = core.average()
        if (avgIntervalMs <= 0.0) return null

        val avgFps = (1000.0 / avgIntervalMs).toFloat().coerceIn(1f, 240f)
        val p99Idx = ((sortedIntervals.size - 1) * 0.99).toInt().coerceIn(0, sortedIntervals.lastIndex)
        val p99Ms = sortedIntervals[p99Idx].coerceAtLeast(avgIntervalMs)
        val onePercentLow = (1000.0 / p99Ms).toFloat().coerceIn(1f, avgFps)
        val medianMs = sortedIntervals[sortedIntervals.size / 2]
        val jankThresholdMs = maxOf(refreshMs * 1.35, medianMs * 1.35)
        val jankyCount = sortedIntervals.count { it > jankThresholdMs }
        val jankPct = (jankyCount * 100f) / sortedIntervals.size

        return ExternalGameFrameStats(
            fps = avgFps,
            onePercentLowFps = onePercentLow,
            avgFrameTimeMs = avgIntervalMs.toFloat(),
            jankPercent = jankPct,
            sampleCount = sortedIntervals.size,
            source = "SF"
        )
    }
}
