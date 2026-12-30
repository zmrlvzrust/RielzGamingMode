package com.example.core.telemetry

/**
 * Parses real `dumpsys SurfaceFlinger --latency <layer>` output collected via Shizuku.
 * Measures actual presented frame timestamps (column 1), NOT display VSync schedule,
 * so a 60 FPS game on a 90Hz/120Hz screen reports ~60 FPS accurately.
 */
object SurfaceFlingerFpsParser {

    fun parse(rawOutput: String?, targetPackageName: String? = null): ExternalGameFrameStats? {
        if (rawOutput.isNullOrBlank() || rawOutput.startsWith("ERROR:")) return null
        if (rawOutput.startsWith("TIMESTATS:")) {
            return parseTimeStats(rawOutput, targetPackageName)
        }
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
        val frameReadyNs = mutableListOf<Long>()
        val wsRegex = Regex("\\s+")
        for (row in dataLines.drop(1)) {
            val cols = row.split(wsRegex)
            if (cols.size < 2) continue
            val actual = cols[1].toLongOrNull() ?: 0L
            if (actual > 0L && actual < Long.MAX_VALUE - 1_000L) {
                actualPresentNs.add(actual)
            }
            val ready = cols.getOrNull(2)?.toLongOrNull() ?: 0L
            if (ready > 0L && ready < Long.MAX_VALUE - 1_000L) {
                frameReadyNs.add(ready)
            }
        }
        val useActual = actualPresentNs.size >= 5
        val timestamps = if (useActual) actualPresentNs else frameReadyNs
        if (timestamps.size < 5) return null

        val sortedUnique = timestamps.distinct().sorted()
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
            source = if (useActual) "SF" else "SF*"
        )
    }

    private data class TimeStatsLayer(
        val layerName: String,
        val packageName: String,
        val totalFrames: Int,
        val droppedFrames: Int,
        val averageFps: Float?,
        val histogramMs: List<Pair<Int, Int>>
    )

    private val layerSplitRegex = Regex("(?=layerName\\s*=)", RegexOption.IGNORE_CASE)
    private val layerNameRegex = Regex("layerName\\s*=\\s*(.+)", RegexOption.IGNORE_CASE)
    private val pkgNameRegex = Regex("packageName\\s*=\\s*(\\S+)", RegexOption.IGNORE_CASE)
    private val totalFramesRegex = Regex("totalFrames\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)
    private val droppedFramesRegex = Regex("droppedFrames\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)
    private val avgFpsRegex = Regex("averageFPS\\s*=\\s*([0-9]+(?:\\.[0-9]+)?)", RegexOption.IGNORE_CASE)
    private val histHeaderRegex = Regex("present(?:To|2)Present\\s+histogram", RegexOption.IGNORE_CASE)
    private val histBucketRegex = Regex("(\\d+)ms=(\\d+)", RegexOption.IGNORE_CASE)

    private val ignoredLayerKeywords = listOf(
        "com.aistudio.arielgaming.xkvqrm",
        "statusbar",
        "navigationbar",
        "notificationshade",
        "wallpaper",
        "inputmethod",
        "screendecor",
        "edgeback",
        "pointerlocation",
        "toast",
        "splash screen",
        "hilauncher",
        "nexuslauncher",
        "miui.home"
    )

    private fun parseTimeStats(rawOutput: String, targetPackageName: String?): ExternalGameFrameStats? {
        val header = rawOutput.lineSequence().firstOrNull().orEmpty()
        val elapsedMs = header.removePrefix("TIMESTATS:").trim().toLongOrNull() ?: 0L
        val body = rawOutput.substringAfter('\n', "")
        if (body.isBlank()) return null

        val layers = body.split(layerSplitRegex).mapNotNull { block ->
            val name = layerNameRegex.find(block)?.groupValues?.getOrNull(1)?.trim() ?: return@mapNotNull null
            val lower = name.lowercase()
            if (ignoredLayerKeywords.any { lower.contains(it) }) return@mapNotNull null
            val totalFrames = totalFramesRegex.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (totalFrames < 3) return@mapNotNull null
            val pkg = pkgNameRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val dropped = droppedFramesRegex.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val avgFps = avgFpsRegex.find(block)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                ?.takeIf { it in 1f..240f }

            val hist = mutableListOf<Pair<Int, Int>>()
            val histMatch = histHeaderRegex.find(block)
            if (histMatch != null) {
                val histSection = block.substring(histMatch.range.first).lineSequence()
                    .drop(1)
                    .takeWhile { it.trim().isNotEmpty() && !it.contains('=') || histBucketRegex.containsMatchIn(it) }
                    .joinToString(" ")
                histBucketRegex.findAll(histSection).forEach { m ->
                    val ms = m.groupValues[1].toIntOrNull() ?: return@forEach
                    val count = m.groupValues[2].toIntOrNull() ?: return@forEach
                    if (ms in 1..250 && count > 0) hist += ms to count
                }
            }
            TimeStatsLayer(name, pkg, totalFrames, dropped, avgFps, hist)
        }
        if (layers.isEmpty()) return null

        val targetLower = targetPackageName?.lowercase()?.takeIf { it.isNotBlank() }
        val chosen = (if (targetLower != null) {
            layers.filter {
                it.packageName.lowercase() == targetLower || it.layerName.lowercase().contains(targetLower)
            }.maxByOrNull { it.totalFrames }
        } else null)
            ?: layers.filter {
                val n = it.layerName.lowercase()
                n.contains("surfaceview") || n.contains("blast") || n.contains("gameactivity")
            }.maxByOrNull { it.totalFrames }
            ?: layers.maxByOrNull { it.totalFrames }
            ?: return null

        // Derive FPS from averageFPS (SurfaceFlinger), else totalFrames/elapsedMs, else histogram mean
        val totalHistCount = chosen.histogramMs.sumOf { it.second }
        val histAvgMs = if (totalHistCount >= 3) {
            chosen.histogramMs.sumOf { it.first.toLong() * it.second.toLong() }.toDouble() / totalHistCount
        } else null

        val computedFps = when {
            chosen.averageFps != null && chosen.averageFps in 1f..240f -> chosen.averageFps
            elapsedMs in 400L..15_000L -> (chosen.totalFrames * 1000f / elapsedMs).coerceIn(1f, 240f)
            histAvgMs != null && histAvgMs > 0.0 -> (1000.0 / histAvgMs).toFloat().coerceIn(1f, 240f)
            else -> return null
        }

        val avgFrameMs = histAvgMs?.toFloat() ?: (1000f / computedFps)
        val onePctLow = if (totalHistCount >= 5) {
            val sorted = chosen.histogramMs.sortedBy { it.first }
            val targetIdx = ((totalHistCount - 1) * 0.99).toInt()
            var acc = 0
            var p99Ms = sorted.last().first
            for ((ms, cnt) in sorted) {
                acc += cnt
                if (acc > targetIdx) {
                    p99Ms = ms
                    break
                }
            }
            (1000f / p99Ms.coerceAtLeast(1)).coerceIn(1f, computedFps)
        } else {
            computedFps
        }
        val jankPct = if (chosen.totalFrames > 0) {
            (chosen.droppedFrames * 100f / chosen.totalFrames).coerceIn(0f, 100f)
        } else 0f

        return ExternalGameFrameStats(
            fps = computedFps,
            onePercentLowFps = onePctLow,
            avgFrameTimeMs = avgFrameMs,
            jankPercent = jankPct,
            sampleCount = chosen.totalFrames,
            source = "TS"
        )
    }
}
