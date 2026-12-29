package com.example.core.telemetry

data class ExternalGameFrameStats(
    val fps: Float,
    val onePercentLowFps: Float,
    val avgFrameTimeMs: Float,
    val jankPercent: Float,
    val sampleCount: Int,
    val source: String = "Shizuku gfxinfo"
)

/**
 * Parses real Android `dumpsys gfxinfo <pkg> framestats` CSV output collected via Shizuku.
 * Returns null if the output is empty/restricted — never fabricates FPS values.
 */
object GfxInfoFrameParser {

    fun parse(rawOutput: String?): ExternalGameFrameStats? {
        if (rawOutput.isNullOrBlank()) return null
        val lines = rawOutput.lineSequence()
        var insideProfileData = false
        val frameTimestampsNs = mutableListOf<Long>()
        val frameDurationsNs = mutableListOf<Long>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed == "---PROFILEDATA---") {
                insideProfileData = !insideProfileData
                continue
            }
            if (!insideProfileData || trimmed.startsWith("Flags,") || trimmed.isEmpty()) continue
            val cols = trimmed.split(',')
            if (cols.size < 14) continue
            val intendedVsync = cols[1].toLongOrNull() ?: continue
            val frameCompleted = cols[13].toLongOrNull() ?: continue
            if (intendedVsync <= 0L || frameCompleted <= intendedVsync) continue
            val dur = frameCompleted - intendedVsync
            if (dur in 1_000_000L..500_000_000L) {
                frameTimestampsNs.add(frameCompleted)
                frameDurationsNs.add(dur)
            }
        }

        if (frameTimestampsNs.size < 5) return null
        val sortedCompleted = frameTimestampsNs.distinct().sorted()
        val intervalsMs = mutableListOf<Double>()
        for (i in 1 until sortedCompleted.size) {
            val dtMs = (sortedCompleted[i] - sortedCompleted[i - 1]) / 1_000_000.0
            if (dtMs in 3.0..250.0) {
                intervalsMs.add(dtMs)
            }
        }
        if (intervalsMs.size < 4) return null

        val sortedIntervals = intervalsMs.sorted()
        val avgIntervalMs = sortedIntervals.average()
        val avgFps = (1000.0 / avgIntervalMs).toFloat().coerceIn(1f, 240f)

        val sortedDurationsMs = frameDurationsNs.map { it / 1_000_000.0 }.sorted()
        val avgFrameMs = sortedDurationsMs.average().toFloat()
        val p99Idx = ((sortedIntervals.size - 1) * 0.99).toInt().coerceIn(0, sortedIntervals.lastIndex)
        val p99Ms = sortedIntervals[p99Idx].coerceAtLeast(avgIntervalMs)
        val onePercentLow = (1000.0 / p99Ms).toFloat().coerceIn(1f, avgFps)
        val janky = sortedDurationsMs.count { it > 16.67 }
        val jankPct = (janky * 100f) / sortedDurationsMs.size

        return ExternalGameFrameStats(
            fps = avgFps,
            onePercentLowFps = onePercentLow,
            avgFrameTimeMs = avgFrameMs,
            jankPercent = jankPct,
            sampleCount = sortedDurationsMs.size,
            source = "GFX"
        )
    }
}
