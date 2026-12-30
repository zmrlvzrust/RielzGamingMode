package com.example.core.shizuku

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlin.system.exitProcess

/**
 * Runs inside the Shizuku privileged shell process (UID 2000 / ADB shell, NON-ROOT).
 * Handles CMD Downscale, Dex2OAT, App Freezer, trim-caches + sync, INI file access,
 * log reading, App Manager actions, and interactive QuickShell terminal commands.
 */
@Keep
class ArielUserService : IArielUserService.Stub {

    @Keep
    constructor()

    @Keep
    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context)

    private val pkgRegex = Regex("^[a-zA-Z0-9._]+$")
    private val pkgCsvRegex = Regex("^[a-zA-Z0-9._,]*$")
    private val safeModes = setOf("standard", "performance", "battery", "1", "2", "3")

    override fun destroy() {
        Log.i(TAG, "ArielUserService destroyed cleanly")
        exitProcess(0)
    }

    override fun getDisplaySize(): String = exec(arrayOf("wm", "size"))
    override fun setDisplaySize(width: Int, height: Int): String = "DEPRECATED: Use CMD Downscale per-game"
    override fun resetDisplaySize(): String = exec(arrayOf("wm", "size", "reset"))
    override fun getDisplayDensity(): String = exec(arrayOf("wm", "density"))
    override fun setDisplayDensity(density: Int): String = "DEPRECATED: Use CMD Downscale per-game"
    override fun resetDisplayDensity(): String = exec(arrayOf("wm", "density", "reset"))

    override fun getScreenTimeoutMs(): String =
        exec(arrayOf("settings", "get", "system", "screen_off_timeout"))

    override fun setScreenTimeoutMs(timeoutMs: Long): String {
        if (timeoutMs !in 15_000L..1_800_000L) {
            return "ERROR: Timeout out of safe bounds ($timeoutMs)"
        }
        return exec(arrayOf("settings", "put", "system", "screen_off_timeout", timeoutMs.toString()))
    }

    override fun getPeakRefreshRate(): String =
        exec(arrayOf("settings", "get", "system", "peak_refresh_rate"))

    override fun setPeakRefreshRate(hz: Float): String {
        if (hz !in 30f..240f) {
            return "ERROR: Refresh rate out of bounds ($hz)"
        }
        return exec(arrayOf("settings", "put", "system", "peak_refresh_rate", hz.toString()))
    }

    override fun resetPeakRefreshRate(): String =
        exec(arrayOf("settings", "delete", "system", "peak_refresh_rate"))

    override fun forceStopBackgroundApp(packageName: String): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Protected or invalid package ($packageName)"
        }
        val fgSet = detectAllForegroundViaDumpsys()
        if (fgSet.isEmpty()) {
            return "REJECTED: Cannot verify foreground app safely"
        }
        if (fgSet.any { it.equals(packageName, ignoreCase = true) }) {
            return "REJECTED: Active foreground app ($packageName)"
        }
        val protectedProcs = detectActiveProtectedProcessPackages()
        if (protectedProcs.any { it.equals(packageName, ignoreCase = true) }) {
            return "REJECTED: Active TOP/PERS/FGS process ($packageName)"
        }
        return exec(arrayOf("am", "force-stop", packageName))
    }

    override fun setGameMode(packageName: String, mode: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        if (mode !in safeModes) return "ERROR: Invalid game mode"
        val res = exec(arrayOf("cmd", "game", "mode", mode, packageName))
        val lower = res.lowercase(Locale.ROOT)
        return when {
            res.startsWith("ERROR:") || res.startsWith("EXIT_") -> res
            lower.contains("unsupported") || lower.contains("not supported") ||
                lower.contains("failed") || lower.contains("unable") ||
                lower.contains("not found") || lower.contains("no such") ||
                lower.contains("unknown") -> "UNSUPPORTED: ${res.ifBlank { "Diabaikan oleh sistem/game" }}"
            else -> res.ifBlank { "OK: mode=$mode ($packageName)" }
        }
    }

    override fun readMemInfoSummary(): String = exec(arrayOf("cat", "/proc/meminfo"))
    override fun readTopCpuStat(): String = exec(arrayOf("cat", "/proc/stat"))

    override fun setGameIntervention(
        packageName: String,
        mode: Int,
        downscale: Float,
        targetFps: Int
    ): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Invalid or protected package"
        }
        if (mode !in 1..3) return "ERROR: Mode must be 1..3"
        val clampedScale = downscale.coerceIn(0.3f, 1.0f)
        val args = mutableListOf("cmd", "game", "set", "--mode", mode.toString())
        if (clampedScale < 0.99f) {
            args += "--downscale"
            args += String.format(Locale.US, "%.2f", clampedScale)
        }
        if (targetFps in listOf(30, 40, 45, 50, 60, 90, 120)) {
            args += "--fps"
            args += targetFps.toString()
        }
        args += packageName
        val res = exec(args.toTypedArray())
        val lower = res.lowercase(Locale.ROOT)
        return when {
            res.startsWith("ERROR:") || res.startsWith("EXIT_") -> res
            lower.contains("unsupported") || lower.contains("not supported") ||
                lower.contains("failed") || lower.contains("unable") ||
                lower.contains("unknown") -> "UNSUPPORTED: ${res.ifBlank { "Diabaikan oleh sistem/game" }}"
            else -> res.ifBlank { "OK: mode=$mode scale=$clampedScale fps=$targetFps" }
        }
    }

    override fun resetGameIntervention(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        return exec(arrayOf("cmd", "game", "reset", packageName))
    }

    override fun setGameDownscale(packageName: String, downscale: Float): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Invalid or protected package ($packageName)"
        }
        val clamped = downscale.coerceIn(0.3f, 1.0f)
        val ratioStr = String.format(Locale.US, "%.2f", clamped)
        val out = StringBuilder()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val res = if (clamped >= 0.99f) {
                exec(arrayOf("cmd", "game", "set", "--downscale", "disable", packageName))
            } else {
                exec(arrayOf("cmd", "game", "set", "--downscale", ratioStr, packageName))
            }
            out.appendLine("[Android 13+ cmd game set] $res")
            // If game set fails (some OEM ROMs prefer downscale), fallback cleanly
            if (res.startsWith("EXIT_") || res.startsWith("ERROR")) {
                val fb = if (clamped >= 0.99f) {
                    exec(arrayOf("cmd", "game", "downscale", "reset", packageName))
                } else {
                    exec(arrayOf("cmd", "game", "downscale", ratioStr, packageName))
                }
                out.appendLine("[Fallback cmd game downscale] $fb")
            }
        } else {
            val res = if (clamped >= 0.99f) {
                exec(arrayOf("cmd", "game", "downscale", "reset", packageName))
            } else {
                exec(arrayOf("cmd", "game", "downscale", ratioStr, packageName))
            }
            out.appendLine("[Android 12 cmd game downscale] $res")
        }
        return out.toString().trim()
    }

    override fun resetGameDownscale(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        val r1 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            exec(arrayOf("cmd", "game", "set", "--downscale", "disable", packageName))
        } else {
            exec(arrayOf("cmd", "game", "downscale", "reset", packageName))
        }
        return r1
    }

    override fun readGfxFrameStats(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        return exec(arrayOf("dumpsys", "gfxinfo", packageName, "framestats"))
    }

    override fun setDndEnabled(enabled: Boolean): String {
        val state = if (enabled) "priority" else "off"
        return exec(arrayOf("cmd", "notification", "set_dnd", state))
    }

    override fun getScreenBrightnessMode(): String =
        exec(arrayOf("settings", "get", "system", "screen_brightness_mode"))

    override fun setScreenBrightnessMode(mode: Int): String {
        if (mode !in 0..1) return "ERROR: Brightness mode must be 0 or 1"
        return exec(arrayOf("settings", "put", "system", "screen_brightness_mode", mode.toString()))
    }

    override fun getScreenBrightness(): String =
        exec(arrayOf("settings", "get", "system", "screen_brightness"))

    override fun setScreenBrightness(value: Int): String {
        val clamped = value.coerceIn(10, 255)
        return exec(arrayOf("settings", "put", "system", "screen_brightness", clamped.toString()))
    }

    override fun getGameDriverOptIn(): String =
        exec(arrayOf("settings", "get", "global", "updatable_driver_production_opt_in_apps"))

    override fun setGameDriverOptIn(csvPackages: String): String {
        if (!pkgCsvRegex.matches(csvPackages)) return "ERROR: Invalid package list"
        return if (csvPackages.isBlank()) {
            exec(arrayOf("settings", "delete", "global", "updatable_driver_production_opt_in_apps"))
        } else {
            exec(arrayOf("settings", "put", "global", "updatable_driver_production_opt_in_apps", csvPackages))
        }
    }

    override fun compilePackage(packageName: String, mode: String, force: Boolean): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        val allowedModes = setOf("speed", "speed-profile", "everything", "space", "space-profile", "verify")
        if (mode !in allowedModes) return "ERROR: Unsupported dex2oat mode ($mode)"
        val args = mutableListOf("cmd", "package", "compile", "-m", mode)
        if (force) args += "-f"
        args += packageName
        return exec(args.toTypedArray(), timeoutSec = 120)
    }

    override fun runBgDexoptJob(): String =
        exec(arrayOf("cmd", "package", "bg-dexopt-job"), timeoutSec = 180)

    override fun resetDexopt(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        return exec(arrayOf("cmd", "package", "compile", "--reset", packageName))
    }

    override fun setPackageSuspended(packageName: String, suspended: Boolean): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Protected or invalid package ($packageName)"
        }
        val cmd = if (suspended) "suspend" else "unsuspend"
        return exec(arrayOf("cmd", "package", cmd, "--user", "0", packageName))
    }

    override fun setPackageDisabled(packageName: String, disabled: Boolean): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Protected or invalid package ($packageName)"
        }
        return if (disabled) {
            exec(arrayOf("pm", "disable-user", "--user", "0", packageName))
        } else {
            exec(arrayOf("pm", "enable", packageName))
        }
    }

    override fun trimAppCaches(): String {
        val trimOut = exec(arrayOf("pm", "trim-caches", "999G"))
        val syncOut = exec(arrayOf("sync"))
        return buildString {
            appendLine("[pm trim-caches 999G] ${trimOut.ifBlank { "OK" }}")
            appendLine("[sync] ${syncOut.ifBlank { "OK (I/O buffer flushed)" }}")
            append("Catatan: echo 3 > /proc/sys/vm/drop_caches tetap membutuhkan akses ROOT.")
        }
    }

    override fun killAllBackground(): String =
        exec(arrayOf("am", "kill-all"))

    override fun clearAppData(packageName: String): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Protected or invalid package ($packageName)"
        }
        return exec(arrayOf("pm", "clear", packageName))
    }

    override fun uninstallApp(packageName: String, keepData: Boolean): String {
        if (!pkgRegex.matches(packageName) || isCriticalPackage(packageName)) {
            return "REJECTED: Protected or invalid package ($packageName)"
        }
        val args = if (keepData) {
            arrayOf("pm", "uninstall", "-k", "--user", "0", packageName)
        } else {
            arrayOf("pm", "uninstall", "--user", "0", packageName)
        }
        return exec(args)
    }

    override fun readGameConfigFile(absolutePath: String): String {
        if (!isSafeAndroidDataPath(absolutePath)) {
            return "ERROR: Path ditolak ($absolutePath)"
        }
        return try {
            val file = File(absolutePath)
            if (file.exists() && file.canRead()) {
                file.readText(Charsets.UTF_8).take(262_144)
            } else {
                exec(arrayOf("cat", absolutePath))
            }
        } catch (e: Exception) {
            exec(arrayOf("cat", absolutePath))
        }
    }

    override fun writeGameConfigFile(absolutePath: String, content: String): String {
        if (!isSafeAndroidDataPath(absolutePath)) {
            return "ERROR: Path ditolak ($absolutePath)"
        }
        val safePath = absolutePath.replace("'", "'\\''")
        val parent = File(absolutePath).parentFile?.absolutePath ?: return "ERROR: Invalid parent directory"
        val safeParent = parent.replace("'", "'\\''")
        return try {
            val proc = ProcessBuilder("sh", "-c", "mkdir -p '$safeParent' && cat > '$safePath'")
                .redirectErrorStream(true)
                .start()
            proc.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(content) }
            val output = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            val code = proc.waitFor()
            if (code == 0) "OK: Tersimpan ke $absolutePath (${content.lines().size} baris)"
            else "EXIT_$code: ${output.trim()}"
        } catch (e: Exception) {
            "ERROR: ${e.message}"
        }
    }

    override fun deleteGameConfigFile(absolutePath: String): String {
        if (!isSafeAndroidDataPath(absolutePath)) {
            return "ERROR: Path ditolak ($absolutePath)"
        }
        return exec(arrayOf("rm", "-f", absolutePath))
    }

    override fun readGameLogTail(absolutePath: String, lineCount: Int): String {
        if (!isSafeAndroidDataPath(absolutePath)) {
            return "ERROR: Path ditolak ($absolutePath)"
        }
        val clamped = lineCount.coerceIn(10, 500)
        return exec(arrayOf("tail", "-n", clamped.toString(), absolutePath))
    }

    override fun runQuickShell(command: String): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return ""
        return exec(arrayOf("sh", "-c", trimmed), timeoutSec = 15, maxChars = 64_000)
    }

    override fun tryRenicePackage(packageName: String, priority: Int): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        val prio = priority.coerceIn(-20, 19)
        val pidOut = exec(arrayOf("pidof", packageName)).trim()
        if (pidOut.isBlank() || pidOut.startsWith("EXIT_") || pidOut.startsWith("ERROR")) {
            return "ERROR: Proses $packageName belum berjalan (buka game dulu lalu coba lagi)."
        }
        val pids = pidOut.split(Regex("\\s+")).filter { it.all(Char::isDigit) }
        val results = pids.map { pid ->
            val r = exec(arrayOf("renice", "-n", prio.toString(), "-p", pid))
            "PID $pid -> ${r.ifBlank { "OK (renice $prio)" }}"
        }
        return results.joinToString("\n")
    }

    override fun readThermalZones(): String =
        exec(arrayOf("sh", "-c", "for z in /sys/class/thermal/thermal_zone*; do t=\$(cat \$z/type 2>/dev/null); v=\$(cat \$z/temp 2>/dev/null); if [ -n \"\$v\" ]; then echo \"\$t:\$v\"; fi; done | head -n 25"))

    override fun listGameDataDir(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        val path = "/storage/emulated/0/Android/data/$packageName/files"
        return exec(arrayOf("sh", "-c", "ls -la '$path' 2>&1"))
    }

    override fun scanGameConfigDirs(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"
        val root = "/storage/emulated/0/Android/data/$packageName"
        val cmd = """
            if [ ! -d '$root' ]; then echo "MISSING"; exit 0; fi
            find '$root' -maxdepth 9 -type d \( -iname 'Android' -o -iname 'Config' \) 2>/dev/null | head -n 12 | sed 's/^/CONFIG:/'
            find '$root' -maxdepth 9 -type f \( -iname 'Engine.ini' -o -iname '*.log' \) 2>/dev/null | head -n 20 | while read f; do
              case "${'$'}f" in
                *.ini|*.INI) echo "INI:${'$'}f" ;;
                *.log|*.LOG) echo "LOG:${'$'}f" ;;
              esac
            done
        """.trimIndent()
        return exec(arrayOf("sh", "-c", cmd), timeoutSec = 15, maxChars = 32_000)
    }

    override fun extractZipToGameData(zipSourcePath: String, targetDir: String): String {
        if (!isSafeAndroidDataPath(targetDir)) {
            return "ERROR: Target dir tidak aman ($targetDir)"
        }
        return try {
            val zipFile = File(zipSourcePath)
            if (!zipFile.exists()) return "ERROR: File zip tidak ditemukan ($zipSourcePath)"
            val destRoot = File(targetDir).canonicalFile
            var extracted = 0
            ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(destRoot, entry.name).canonicalFile
                    if (!outFile.path.startsWith(destRoot.path)) {
                        return "ERROR: Zip slip path terdeteksi (${entry.name})"
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        outFile.outputStream().use { zis.copyTo(it) }
                        extracted++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            "OK: $extracted file diekstrak ke $targetDir"
        } catch (e: Exception) {
            "ERROR: ${e.message}"
        }
    }

    private var cachedSfLayerPkg: String? = null
    private var cachedSfLayerName: String? = null
    private var timestatsEnabled = false
    private var timestatsSupported = true
    private var lastTimestatsDumpMs = 0L

    override fun readSurfaceFlingerLatency(packageName: String): String {
        if (!pkgRegex.matches(packageName)) return "ERROR: Invalid package"

        // PRIMARY (Android 12-16): SurfaceFlinger --timestats gives exact per-layer averageFPS & histogram
        if (timestatsSupported) {
            val nowMs = System.currentTimeMillis()
            if (!timestatsEnabled) {
                val enOut = exec(
                    arrayOf("dumpsys", "SurfaceFlinger", "--timestats", "-clear", "-enable"),
                    timeoutSec = 4,
                    maxChars = 4_000
                )
                val lower = enOut.lowercase(Locale.ROOT)
                if (lower.contains("unknown") || lower.contains("invalid") || lower.contains("permission denied") || enOut.startsWith("ERROR:")) {
                    timestatsSupported = false
                } else {
                    timestatsEnabled = true
                    lastTimestatsDumpMs = nowMs
                }
            } else {
                val elapsedMs = (nowMs - lastTimestatsDumpMs).coerceAtLeast(1L)
                if (elapsedMs >= 450L) {
                    val dumpOut = exec(
                        arrayOf("dumpsys", "SurfaceFlinger", "--timestats", "-dump"),
                        timeoutSec = 5,
                        maxChars = 256_000
                    )
                    val lower = dumpOut.lowercase(Locale.ROOT)
                    if (lower.contains("unknown") || lower.contains("permission denied")) {
                        timestatsSupported = false
                    } else if (lower.contains("disabled") || lower.contains("not enabled")) {
                        timestatsEnabled = false
                    } else if (dumpOut.contains("layerName", ignoreCase = true) && dumpOut.contains("totalFrames", ignoreCase = true)) {
                        lastTimestatsDumpMs = nowMs
                        // Clear right after reading so the next poll measures fresh live FPS!
                        exec(arrayOf("dumpsys", "SurfaceFlinger", "--timestats", "-clear"), timeoutSec = 3, maxChars = 2_000)
                        return "TIMESTATS:$elapsedMs\n$dumpOut"
                    }
                }
            }
        }

        // FALLBACK: SurfaceFlinger --latency <layer>
        if (cachedSfLayerPkg == packageName && !cachedSfLayerName.isNullOrBlank()) {
            val cachedLayer = cachedSfLayerName!!
            val fastOut = exec(arrayOf("dumpsys", "SurfaceFlinger", "--latency", cachedLayer), timeoutSec = 4, maxChars = 32_000)
            if (hasValidLatencyFrames(fastOut)) {
                return "LAYER:$cachedLayer\n$fastOut"
            }
            cachedSfLayerName = null
        }

        // Stream & filter on the shell side so Android 16's massive --list never gets truncated!
        val safePkg = packageName.replace("'", "")
        val listOut = exec(
            arrayOf("sh", "-c", "dumpsys SurfaceFlinger --list 2>/dev/null | grep -iF '$safePkg'"),
            timeoutSec = 8,
            maxChars = 128_000
        )
        if (listOut.isBlank() || listOut.startsWith("ERROR:")) {
            return "ERROR: No active SurfaceFlinger layer for $packageName"
        }
        val requestedRegex = Regex("^RequestedLayerState\\{(.+?)\\s+(?:parentId=|relativeParentId=|z=|layerStack=|transformHint=)")
        val expandedLines = listOut
            .replace("RequestedLayerState{", "\nRequestedLayerState{")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("EXIT_") && !it.startsWith("Failed to write") }
            .toList()
        val rawNames = expandedLines
            .flatMap { line ->
                val extracted = requestedRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                    ?: if (line.startsWith("RequestedLayerState{") && line.contains("}")) {
                        line.removePrefix("RequestedLayerState{").substringBefore("}").trim()
                    } else {
                        line
                    }
                val variants = mutableListOf(extracted)
                if (extracted.contains('#')) {
                    val noId = extracted.substringBeforeLast('#').trim()
                    if (noId.isNotEmpty() && noId.contains(packageName, ignoreCase = true)) {
                        variants += noId
                    }
                }
                variants.asSequence()
            }
            .distinct()
            .toList()

        val matchingLayers = rawNames
            .filter { it.contains(packageName, ignoreCase = true) }
            .filter {
                !it.contains("Wallpaper", ignoreCase = true) &&
                    !it.contains("Splash Screen", ignoreCase = true) &&
                    !it.contains("SnapshotStartingWindow", ignoreCase = true)
            }
        if (matchingLayers.isEmpty()) return "ERROR: No active SurfaceFlinger layer for $packageName"

        // Prioritize actual game rendering SurfaceView / BLAST layers over container wrappers
        val ranked = matchingLayers.sortedByDescending { layer ->
            var score = 0
            if (layer.contains("SurfaceView", ignoreCase = true)) score += 14
            if (layer.contains("BLAST", ignoreCase = true)) score += 10
            if (layer.contains("GameActivity", ignoreCase = true)) score += 7
            if (layer.contains("NativeActivity", ignoreCase = true)) score += 6
            if (layer.contains("Unreal", ignoreCase = true) || layer.contains("Unity", ignoreCase = true)) score += 5
            if (layer.contains("#", ignoreCase = true)) score += 2
            if (layer.contains("Background", ignoreCase = true)) score -= 6
            if (layer.contains("Dim", ignoreCase = true)) score -= 8
            if (layer.contains("Bounds", ignoreCase = true)) score -= 6
            if (layer.startsWith("Task=", ignoreCase = true)) score -= 10
            if (layer.startsWith("ActivityRecord", ignoreCase = true)) score -= 10
            score
        }

        for (layer in ranked.take(20)) {
            val out = exec(arrayOf("dumpsys", "SurfaceFlinger", "--latency", layer), timeoutSec = 4, maxChars = 32_000)
            if (hasValidLatencyFrames(out)) {
                cachedSfLayerPkg = packageName
                cachedSfLayerName = layer
                return "LAYER:$layer\n$out"
            }
        }
        return "ERROR: No valid frame timestamps for $packageName"
    }

    private val whitespaceRegex = Regex("\\s+")

    private fun hasValidLatencyFrames(out: String): Boolean {
        val lines = out.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 5) return false
        var validActual = 0
        var validReady = 0
        for (row in lines.drop(1)) {
            val parts = row.split(whitespaceRegex)
            val actual = parts.getOrNull(1)?.toLongOrNull() ?: 0L
            if (actual > 0L && actual < Long.MAX_VALUE - 1_000L) validActual++
            val ready = parts.getOrNull(2)?.toLongOrNull() ?: 0L
            if (ready > 0L && ready < Long.MAX_VALUE - 1_000L) validReady++
            if (validActual >= 5 || validReady >= 5) return true
        }
        return false
    }

    override fun getForegroundPackage(): String = detectForegroundViaDumpsys().orEmpty()

    private fun detectForegroundViaDumpsys(): String? {
        val all = detectAllForegroundViaDumpsys()
        if (all.isEmpty()) return null
        return all.firstOrNull { pkg ->
            pkg != "com.aistudio.arielgaming.xkvqrm" && !isCriticalPackage(pkg)
        } ?: all.firstOrNull { pkg -> pkg != "com.aistudio.arielgaming.xkvqrm" }
            ?: all.firstOrNull()
    }

    private fun detectAllForegroundViaDumpsys(): Set<String> {
        val found = linkedSetOf<String>()
        // Filter on the shell side so massive Android 16 dumpsys outputs never truncate mCurrentFocus/topResumedActivity!
        val cmd = """
            dumpsys activity activities 2>/dev/null | grep -iE 'topResumedActivity|mResumedActivity|ResumedActivity|mFocusedApp|mCurrentFocus'
            dumpsys window displays 2>/dev/null | grep -iE 'mCurrentFocus|mFocusedApp'
            dumpsys window windows 2>/dev/null | grep -iE 'mCurrentFocus|mFocusedApp'
        """.trimIndent()
        val out = exec(arrayOf("sh", "-c", cmd), timeoutSec = 5, maxChars = 64_000)
        val pkgActivityRegex = Regex("([a-zA-Z0-9._]+)/[a-zA-Z0-9._\$]+")
        for (line in out.lineSequence()) {
            pkgActivityRegex.findAll(line).forEach { m ->
                val pkg = m.groupValues[1]
                if (pkgRegex.matches(pkg) && pkg != "android" && !pkg.startsWith("com.android.systemui")) {
                    found += pkg
                }
            }
        }
        // Extra safety: also detect any process marked TOP / top-activity in ActivityManager
        val topOut = exec(
            arrayOf("sh", "-c", "dumpsys activity processes 2>/dev/null | grep -E 'Proc #.*(TOP|top-activity)'"),
            timeoutSec = 5,
            maxChars = 32_000
        )
        val procEntryRegex = Regex("\\d+:([a-zA-Z0-9._]+)(?::[a-zA-Z0-9._-]+)?/u\\d+")
        for (line in topOut.lineSequence()) {
            procEntryRegex.find(line)?.groupValues?.getOrNull(1)?.let { pkg ->
                if (pkgRegex.matches(pkg) && pkg != "android" && !pkg.startsWith("com.android.systemui")) {
                    found += pkg
                }
            }
        }
        return found
    }

    private fun detectActiveProtectedProcessPackages(): Set<String> {
        val found = linkedSetOf<String>()
        val out = exec(
            arrayOf("sh", "-c", "dumpsys activity processes 2>/dev/null | grep -E 'Proc #'"),
            timeoutSec = 6,
            maxChars = 64_000
        )
        val procEntryRegex = Regex("\\d+:([a-zA-Z0-9._]+)(?::[a-zA-Z0-9._-]+)?/u\\d+")
        val protectedStateRegex = Regex("(?:\\bTOP\\b|\\bPER\\b|\\bPERU\\b|\\bFGS\\b|\\bBTOP\\b|\\bBFGS\\b|\\bIMPF\\b|\\(top-activity\\)|\\(pers|\\(fg-service|\\(bound-top|\\(bound-fg)")
        for (line in out.lineSequence()) {
            if (protectedStateRegex.containsMatchIn(line)) {
                procEntryRegex.find(line)?.groupValues?.getOrNull(1)?.let { pkg ->
                    if (pkgRegex.matches(pkg)) found += pkg
                }
            }
        }
        return found
    }

    private val allowedGlobalSettings = setOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale",
        "heads_up_notifications_enabled"
    )

    override fun getGlobalSetting(key: String): String {
        if (key !in allowedGlobalSettings) return "ERROR: Disallowed key"
        return exec(arrayOf("settings", "get", "global", key))
    }

    override fun putGlobalSetting(key: String, value: String): String {
        if (key !in allowedGlobalSettings) return "ERROR: Disallowed key"
        return if (key == "heads_up_notifications_enabled") {
            val intVal = when (value.trim()) {
                "0", "0.0", "false" -> "0"
                "1", "1.0", "true" -> "1"
                else -> return "ERROR: Invalid toggle value"
            }
            exec(arrayOf("settings", "put", "global", key, intVal))
        } else {
            val clean = value.toFloatOrNull() ?: return "ERROR: Invalid scale value"
            val clamped = clean.coerceIn(0f, 2f)
            exec(arrayOf("settings", "put", "global", key, clamped.toString()))
        }
    }

    private var gpuProbeDone = false
    private var cachedGpuUtilPath: String? = null
    private var cachedGpuClkPath: String? = null
    private var gpuDumpsysSupported = true

    override fun readGpuProbe(): String {
        val utilPaths = if (gpuProbeDone) {
            listOfNotNull(cachedGpuUtilPath)
        } else {
            listOf(
                "/sys/module/ged/parameters/gpu_loading",
                "/sys/class/misc/mali0/device/utilization",
                "/proc/mali/utilization",
                "/sys/kernel/gpu/gpu_busy",
                "/sys/devices/platform/13000000.mali/utilization",
                "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage"
            )
        }
        val clkPaths = if (gpuProbeDone) {
            listOfNotNull(cachedGpuClkPath)
        } else {
            listOf(
                "/sys/class/misc/mali0/device/clock",
                "/proc/gpufreqv2/gpufreq_status",
                "/proc/gpufreq/gpufreq_var_dump",
                "/sys/kernel/gpu/gpu_clock",
                "/sys/class/kgsl/kgsl-3d0/clock_mhz",
                "/sys/class/kgsl/kgsl-3d0/gpuclk"
            )
        }
        val sb = StringBuilder()
        for (path in utilPaths) {
            val raw = tryReadSmallFile(path) ?: continue
            val pct = parseGpuUtil(raw)
            if (pct != null) {
                cachedGpuUtilPath = path
                sb.appendLine("UTIL_PATH=$path")
                sb.appendLine("UTIL=$pct")
                break
            }
        }
        for (path in clkPaths) {
            val raw = tryReadSmallFile(path) ?: continue
            val mhz = parseGpuClockMhz(path, raw)
            if (mhz != null && mhz > 0) {
                cachedGpuClkPath = path
                sb.appendLine("CLK_PATH=$path")
                sb.appendLine("CLK=$mhz")
                break
            }
        }
        // Fallback: Android `dumpsys gpu` reports live Global GPU Memory bytes (works on Infinix Android 16)
        if (cachedGpuUtilPath == null && cachedGpuClkPath == null && gpuDumpsysSupported) {
            val gpuDump = exec(arrayOf("dumpsys", "gpu"), timeoutSec = 5, maxChars = 16_000)
            val bytes = Regex("Global total:\\s*(\\d+)", RegexOption.IGNORE_CASE)
                .find(gpuDump)
                ?.groupValues?.getOrNull(1)
                ?.toLongOrNull()
            if (bytes != null && bytes > 0L) {
                val mb = (bytes / (1024L * 1024L)).toInt()
                if (mb > 0) sb.appendLine("MEM_MB=$mb")
            } else {
                gpuDumpsysSupported = false
            }
        }
        gpuProbeDone = true
        return sb.toString().trim()
    }

    override fun listRunningProcessPackages(): String {
        val fgSet = detectAllForegroundViaDumpsys()
        val protectedProcs = detectActiveProtectedProcessPackages()
        val excluded = fgSet + protectedProcs

        // Prefer concise `Proc #` summary lines so we only pick safe background/cached apps
        val procOut = exec(
            arrayOf("sh", "-c", "dumpsys activity processes 2>/dev/null | grep -E 'Proc #'"),
            timeoutSec = 8,
            maxChars = 64_000
        )
        val found = linkedSetOf<String>()
        val procEntryRegex = Regex("\\d+:([a-zA-Z0-9._]+)(?::[a-zA-Z0-9._-]+)?/u\\d+")
        val protectedStateRegex = Regex("(?:\\bTOP\\b|\\bPER\\b|\\bPERU\\b|\\bFGS\\b|\\bBTOP\\b|\\bBFGS\\b|\\bIMPF\\b|\\(top-activity\\)|\\(pers|\\(fg-service|\\(bound-top|\\(bound-fg)")

        if (procOut.isNotBlank() && !procOut.startsWith("ERROR:")) {
            for (line in procOut.lineSequence()) {
                if (protectedStateRegex.containsMatchIn(line)) continue
                val pkg = procEntryRegex.find(line)?.groupValues?.getOrNull(1) ?: continue
                if (pkgRegex.matches(pkg) && pkg !in excluded && !isCriticalPackage(pkg)) {
                    found += pkg
                }
            }
        }
        return found.joinToString("\n")
    }

    private fun tryReadSmallFile(path: String): String? = try {
        val f = File(path)
        if (f.exists() && f.canRead()) {
            f.readText().take(2048).trim().takeIf { it.isNotEmpty() }
        } else {
            val res = exec(arrayOf("cat", path), timeoutSec = 3, maxChars = 2048)
            if (res.startsWith("ERROR:") || res.startsWith("EXIT_") || res.contains("Permission denied", ignoreCase = true) || res.contains("No such file", ignoreCase = true)) {
                null
            } else {
                res.trim().takeIf { it.isNotEmpty() }
            }
        }
    } catch (_: Throwable) {
        null
    }

    private fun parseGpuUtil(raw: String): Int? {
        // Supports "65", "65 %", "gpu_loading: 65", "utilization=65"
        val direct = raw.replace("%", "").trim().toIntOrNull()
        if (direct != null && direct in 0..100) return direct
        val m = Regex("(?:loading|util|busy|load)[^0-9]{0,12}(\\d{1,3})", RegexOption.IGNORE_CASE).find(raw)
        val fromRegex = m?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (fromRegex != null && fromRegex in 0..100) return fromRegex
        return null
    }

    private fun parseGpuClockMhz(path: String, raw: String): Int? {
        val freqMatch = Regex("(?:cur_freq|freq)\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)
        val rawNum = freqMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: Regex("(\\d{2,10})").find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: return null
        return when {
            path.endsWith("clock_mhz") -> rawNum.toInt()
            rawNum > 10_000_000L -> (rawNum / 1_000_000L).toInt() // Hz -> MHz
            rawNum > 10_000L -> (rawNum / 1_000L).toInt() // kHz -> MHz
            else -> rawNum.toInt()
        }.takeIf { it in 50..3500 }
    }

    private fun isSafeAndroidDataPath(path: String): Boolean {
        val norm = path.replace('\\', '/')
        if (norm.contains("..")) return false
        return norm.startsWith("/storage/emulated/0/Android/data/") ||
            norm.startsWith("/sdcard/Android/data/")
    }

    private fun isCriticalPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower == "android" ||
            lower.startsWith("com.android.systemui") ||
            lower.startsWith("com.android.settings") ||
            lower.startsWith("com.android.phone") ||
            lower.startsWith("com.android.server.telecom") ||
            lower.startsWith("com.android.providers") ||
            lower.startsWith("com.android.wifi") ||
            lower.startsWith("com.android.networkstack") ||
            lower.startsWith("com.android.bluetooth") ||
            lower.startsWith("com.android.launcher") ||
            lower == "com.google.android.apps.nexuslauncher" ||
            lower == "com.sec.android.app.launcher" ||
            lower == "com.miui.home" ||
            lower == "com.oppo.launcher" ||
            lower == "com.vivo.launcher" ||
            lower.startsWith("com.transsion.launcher") ||
            lower.startsWith("com.transsion.hilauncher") ||
            lower.startsWith("com.transsion.itel.launcher") ||
            lower.startsWith("com.transsion.gamespace") ||
            lower.startsWith("com.transsion.xarena") ||
            lower.startsWith("com.transsion.gamemode") ||
            lower.startsWith("com.transsion.gameassistant") ||
            lower.startsWith("com.transsion.gameboost") ||
            lower.startsWith("com.transsion.gaming") ||
            lower == "com.google.android.gms" ||
            lower == "com.google.android.gsf" ||
            lower == "com.google.android.webview" ||
            lower.startsWith("com.google.android.trichromelibrary") ||
            lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("honeyboard") ||
            lower.contains("swiftkey") ||
            lower.startsWith("moe.shizuku") ||
            lower == "com.aistudio.arielgaming.xkvqrm"
    }

    private fun exec(command: Array<String>, timeoutSec: Long = 20, maxChars: Int = 128_000): String {
        return try {
            val process = ProcessBuilder(*command)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use {
                it.readText().take(maxChars)
            }
            val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "ERROR: Timeout after ${timeoutSec}s"
            }
            val code = process.exitValue()
            if (code == 0) output.trim() else "EXIT_$code: ${output.trim()}"
        } catch (e: Exception) {
            "ERROR: ${e.message ?: "Command failed"}"
        }
    }

    companion object {
        private const val TAG = "ArielUserService"
    }
}
