package com.example.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class ShizukuStatus(
    val isInstalled: Boolean = false,
    val isRunning: Boolean = false,
    val hasPermission: Boolean = false,
    val isConnected: Boolean = false,
    val isUserServiceBound: Boolean = false,
    val isBinding: Boolean = false,
    val bindError: String? = null,
    val version: String? = null,
    val uid: Int? = null,
    val lastCheckedAt: Long = 0L,
    val lastMessage: String = "Checking Shizuku status..."
) {
    val isReady: Boolean get() = isRunning && hasPermission && isUserServiceBound
}

/**
 * Official Shizuku API 13.1.5 bridge managing binder listeners, permission requests,
 * automatic connection re-checks, and UserService lifecycle.
 */
class ShizukuBridge(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var userService: IArielUserService? = null

    @Volatile
    private var currentBinder: IBinder? = null

    @Volatile
    private var isBindingInFlight: Boolean = false

    @Volatile
    private var lastBindError: String? = null

    @Volatile
    private var hasHadFailedBind: Boolean = false

    private val isDebuggableApk: Boolean =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ArielUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("ariel_service")
        .tag("ariel_user_service")
        .debuggable(isDebuggableApk)
        .version(BuildConfig.VERSION_CODE)

    private val bindTimeoutRunnable = Runnable {
        if (isBindingInFlight && userService == null) {
            isBindingInFlight = false
            hasHadFailedBind = true
            val peekInfo = peekServiceVersionSafe()
            val detail = if (peekInfo >= 0) {
                "Terdeteksi service lama (v$peekInfo) yang macet. "
            } else {
                ""
            }
            val msg = "Bind UserService timeout (${BIND_TIMEOUT_MS / 1000}s). ${detail}Coba tekan RECONNECT, matikan optimasi baterai Shizuku & Ariel, atau restart Shizuku."
            lastBindError = msg
            Log.w(TAG, msg)
            _status.update {
                it.copy(
                    isConnected = false,
                    isUserServiceBound = false,
                    isBinding = false,
                    bindError = msg,
                    lastCheckedAt = System.currentTimeMillis(),
                    lastMessage = msg
                )
            }
        }
    }

    private var pendingReconnectRunnable: Runnable? = null

    private val serviceDeathRecipient = IBinder.DeathRecipient {
        mainHandler.post {
            Log.w(TAG, "ArielUserService binder died")
            clearBoundService("Proses ArielUserService berhenti tiba-tiba. Ketuk Hubungkan atau Reconnect.")
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            mainHandler.post {
                cancelBindTimeout()
                if (service == null || !service.pingBinder()) {
                    isBindingInFlight = false
                    hasHadFailedBind = true
                    val msg = "Bind gagal: binder ArielUserService kosong atau tidak merespons. Coba tekan RECONNECT."
                    lastBindError = msg
                    _status.update {
                        it.copy(
                            isConnected = false,
                            isUserServiceBound = false,
                            isBinding = false,
                            bindError = msg,
                            lastCheckedAt = System.currentTimeMillis(),
                            lastMessage = msg
                        )
                    }
                    return@post
                }
                try {
                    val iface = IArielUserService.Stub.asInterface(service)
                    if (iface == null) {
                        throw IllegalStateException("Stub.asInterface mengembalikan null")
                    }
                    unlinkCurrentBinder()
                    currentBinder = service
                    try {
                        service.linkToDeath(serviceDeathRecipient, 0)
                    } catch (t: Throwable) {
                        Log.w(TAG, "linkToDeath failed: ${t.message}")
                    }
                    userService = iface
                    isBindingInFlight = false
                    lastBindError = null
                    hasHadFailedBind = false
                    val uid = runCatching { Shizuku.getUid() }.getOrNull()
                    _status.update {
                        it.copy(
                            isRunning = true,
                            hasPermission = true,
                            isConnected = true,
                            isUserServiceBound = true,
                            isBinding = false,
                            bindError = null,
                            uid = uid ?: it.uid,
                            lastCheckedAt = System.currentTimeMillis(),
                            lastMessage = "Terhubung (UID ${uid ?: "?"}) — Non-root bridge aktif"
                        )
                    }
                } catch (t: Throwable) {
                    isBindingInFlight = false
                    hasHadFailedBind = true
                    val msg = "Gagal menghubungkan interface UserService: ${t.message ?: t::class.java.simpleName}"
                    lastBindError = msg
                    Log.e(TAG, msg, t)
                    _status.update {
                        it.copy(
                            isConnected = false,
                            isUserServiceBound = false,
                            isBinding = false,
                            bindError = msg,
                            lastCheckedAt = System.currentTimeMillis(),
                            lastMessage = msg
                        )
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            mainHandler.post {
                clearBoundService("ArielUserService terputus. Ketuk Hubungkan untuk menyambung ulang.")
            }
        }

        override fun onBindingDied(name: ComponentName?) {
            mainHandler.post {
                hasHadFailedBind = true
                clearBoundService("Binding ArielUserService mati (onBindingDied). Coba tekan RECONNECT atau restart Shizuku.")
            }
        }

        override fun onNullBinding(name: ComponentName?) {
            mainHandler.post {
                cancelBindTimeout()
                isBindingInFlight = false
                hasHadFailedBind = true
                val msg = "Shizuku mengembalikan null binding. Pastikan versi Shizuku terbaru lalu tekan RECONNECT."
                lastBindError = msg
                _status.update {
                    it.copy(
                        isConnected = false,
                        isUserServiceBound = false,
                        isBinding = false,
                        bindError = msg,
                        lastCheckedAt = System.currentTimeMillis(),
                        lastMessage = msg
                    )
                }
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        mainHandler.post {
            refreshStatus("Shizuku binder diterima")
            if (hasShizukuPermissionSafe() && userService == null && !isBindingInFlight) {
                bindUserServiceInternal(forceUnbindFirst = false)
            }
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        mainHandler.post {
            cancelPendingReconnect()
            cancelBindTimeout()
            unlinkCurrentBinder()
            userService = null
            isBindingInFlight = false
            lastBindError = null
            _status.update {
                it.copy(
                    isRunning = false,
                    hasPermission = false,
                    isConnected = false,
                    isUserServiceBound = false,
                    isBinding = false,
                    bindError = null,
                    lastCheckedAt = System.currentTimeMillis(),
                    lastMessage = "Layanan Shizuku berhenti. Jalankan kembali dari aplikasi Shizuku."
                )
            }
        }
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            mainHandler.post {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                lastBindError = null
                refreshStatus(if (granted) "Izin diterima, menghubungkan ArielUserService..." else "Izin Shizuku ditolak oleh pengguna")
                if (granted) {
                    bindUserServiceInternal(forceUnbindFirst = false)
                }
            }
        }
    }

    private var listenersRegistered = false

    fun registerListeners() {
        if (listenersRegistered) return
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
            listenersRegistered = true
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to register Shizuku listeners: ${t.message}")
        }
        refreshStatus()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            listenersRegistered = false
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to unregister Shizuku listeners: ${t.message}")
        }
    }

    fun refreshStatus(reason: String? = null) {
        val installed = isPackageInstalled(SHIZUKU_PACKAGE)
        val running = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        val version = if (running) {
            try {
                "v${Shizuku.getVersion()} (${getInstalledVersionName(SHIZUKU_PACKAGE) ?: "API"})"
            } catch (_: Throwable) {
                getInstalledVersionName(SHIZUKU_PACKAGE)
            }
        } else {
            getInstalledVersionName(SHIZUKU_PACKAGE)
        }
        val uid = if (running) {
            try {
                Shizuku.getUid()
            } catch (_: Throwable) {
                null
            }
        } else null
        val granted = if (running) hasShizukuPermissionSafe() else false

        // Detect silently dead UserService binder
        if (userService != null && (currentBinder?.isBinderAlive != true || !running || !granted)) {
            unlinkCurrentBinder()
            userService = null
        }

        if (!running || !granted) {
            cancelBindTimeout()
            isBindingInFlight = false
            lastBindError = null
        }

        val bound = running && granted && userService != null
        val binding = running && granted && !bound && isBindingInFlight
        val activeError = if (running && granted && !bound && !binding) lastBindError else null

        val message = reason ?: when {
            !installed -> "Shizuku belum terpasang di perangkat ini"
            !running -> "Shizuku mati. Jalankan via Wireless Debugging di aplikasi Shizuku."
            !granted -> "Shizuku aktif. Beri izin akses untuk mengaktifkan kontrol penuh."
            bound -> "Terhubung (UID ${uid ?: "?"}) — Non-root bridge aktif"
            binding -> "Menghubungkan ArielUserService..."
            activeError != null -> activeError
            else -> "Izin diterima. Ketuk Hubungkan untuk bind UserService."
        }
        _status.update {
            it.copy(
                isInstalled = installed,
                isRunning = running,
                hasPermission = granted,
                isConnected = bound,
                isUserServiceBound = bound,
                isBinding = binding,
                bindError = activeError,
                version = version,
                uid = uid,
                lastCheckedAt = System.currentTimeMillis(),
                lastMessage = message
            )
        }
    }

    fun requestPermission() {
        mainHandler.post {
            refreshStatus()
            if (!_status.value.isRunning) {
                _status.update { it.copy(lastMessage = "Tidak bisa minta izin: layanan Shizuku mati") }
                return@post
            }
            try {
                if (Shizuku.isPreV11()) {
                    _status.update { it.copy(lastMessage = "Versi Shizuku terlalu lama (< v11). Mohon perbarui.") }
                    return@post
                }
                if (hasShizukuPermissionSafe()) {
                    bindUserServiceInternal(forceUnbindFirst = hasHadFailedBind)
                } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                    _status.update { it.copy(lastMessage = "Izin ditolak. Aktifkan Ariel dari aplikasi Shizuku.") }
                } else {
                    Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
                }
            } catch (t: Throwable) {
                _status.update { it.copy(lastMessage = "Gagal meminta izin: ${t.message}") }
            }
        }
    }

    fun connect() {
        mainHandler.post {
            if (isBindingInFlight) return@post
            refreshStatus()
            val s = _status.value
            if (!s.isRunning) return@post
            if (!s.hasPermission) {
                requestPermission()
                return@post
            }
            if (s.isUserServiceBound && currentBinder?.isBinderAlive == true) {
                return@post
            }
            bindUserServiceInternal(forceUnbindFirst = hasHadFailedBind)
        }
    }

    fun reconnect() {
        mainHandler.post {
            cancelPendingReconnect()
            cancelBindTimeout()
            lastBindError = null
            unbindSafe(remove = true)
            unlinkCurrentBinder()
            userService = null
            isBindingInFlight = true
            _status.update {
                it.copy(
                    isConnected = false,
                    isUserServiceBound = false,
                    isBinding = true,
                    bindError = null,
                    lastCheckedAt = System.currentTimeMillis(),
                    lastMessage = "Membersihkan sesi lama & menghubungkan ulang..."
                )
            }
            val runnable = Runnable {
                pendingReconnectRunnable = null
                refreshStatus()
                val s = _status.value
                if (!s.isRunning || !s.hasPermission) {
                    isBindingInFlight = false
                    refreshStatus()
                    return@Runnable
                }
                performBindCall()
            }
            pendingReconnectRunnable = runnable
            mainHandler.postDelayed(runnable, RECONNECT_DELAY_MS)
        }
    }

    fun disconnect() {
        mainHandler.post {
            cancelPendingReconnect()
            cancelBindTimeout()
            unbindSafe(remove = true)
            unlinkCurrentBinder()
            userService = null
            isBindingInFlight = false
            lastBindError = null
            hasHadFailedBind = false
            refreshStatus("Terputus dari Shizuku UserService")
        }
    }

    private fun bindUserServiceInternal(forceUnbindFirst: Boolean) {
        if (isBindingInFlight) return
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            refreshStatus()
            return
        }
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            val msg = "Versi Shizuku terlalu lama (< v11). Mohon perbarui Shizuku."
            lastBindError = msg
            _status.update { it.copy(bindError = msg, lastMessage = msg, isBinding = false) }
            return
        }
        cancelPendingReconnect()
        cancelBindTimeout()
        lastBindError = null
        isBindingInFlight = true
        _status.update {
            it.copy(
                isBinding = true,
                bindError = null,
                lastCheckedAt = System.currentTimeMillis(),
                lastMessage = if (forceUnbindFirst) {
                    "Membersihkan binding lama & menghubungkan ArielUserService..."
                } else {
                    "Menghubungkan ArielUserService..."
                }
            )
        }
        if (forceUnbindFirst) {
            unbindSafe(remove = true)
            val runnable = Runnable {
                pendingReconnectRunnable = null
                if (!isBindingInFlight) return@Runnable
                performBindCall()
            }
            pendingReconnectRunnable = runnable
            mainHandler.postDelayed(runnable, RECONNECT_DELAY_MS)
        } else {
            performBindCall()
        }
    }

    private fun performBindCall() {
        try {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
            mainHandler.removeCallbacks(bindTimeoutRunnable)
            mainHandler.postDelayed(bindTimeoutRunnable, BIND_TIMEOUT_MS)
        } catch (t: Throwable) {
            cancelBindTimeout()
            isBindingInFlight = false
            hasHadFailedBind = true
            val msg = "Bind gagal: ${t.message ?: t::class.java.simpleName}"
            lastBindError = msg
            Log.e(TAG, "Failed to bind UserService", t)
            _status.update {
                it.copy(
                    isConnected = false,
                    isUserServiceBound = false,
                    isBinding = false,
                    bindError = msg,
                    lastCheckedAt = System.currentTimeMillis(),
                    lastMessage = msg
                )
            }
        }
    }

    private fun clearBoundService(message: String) {
        cancelBindTimeout()
        unlinkCurrentBinder()
        userService = null
        isBindingInFlight = false
        lastBindError = message
        _status.update {
            it.copy(
                isConnected = false,
                isUserServiceBound = false,
                isBinding = false,
                bindError = message,
                lastCheckedAt = System.currentTimeMillis(),
                lastMessage = message
            )
        }
    }

    private fun unbindSafe(remove: Boolean) {
        try {
            Shizuku.unbindUserService(userServiceArgs, serviceConnection, remove)
        } catch (t: Throwable) {
            Log.w(TAG, "unbindUserService error: ${t.message}")
        }
    }

    private fun unlinkCurrentBinder() {
        currentBinder?.let { binder ->
            try {
                binder.unlinkToDeath(serviceDeathRecipient, 0)
            } catch (_: Throwable) {
                // Already dead/unlinked
            }
        }
        currentBinder = null
    }

    private fun peekServiceVersionSafe(): Int = try {
        Shizuku.peekUserService(userServiceArgs, serviceConnection)
    } catch (_: Throwable) {
        -1
    }

    private fun cancelBindTimeout() {
        mainHandler.removeCallbacks(bindTimeoutRunnable)
    }

    private fun cancelPendingReconnect() {
        pendingReconnectRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingReconnectRunnable = null
    }

    suspend fun getDisplaySize(): String? = runService { it.displaySize }
    suspend fun resetDisplaySize(): Result<String> = runServiceResult { it.resetDisplaySize() }
    suspend fun setDisplaySize(w: Int, h: Int): Result<String> = runServiceResult { it.setDisplaySize(w, h) }
    suspend fun getDisplayDensity(): String? = runService { it.displayDensity }
    suspend fun setDisplayDensity(dpi: Int): Result<String> = runServiceResult { it.setDisplayDensity(dpi) }
    suspend fun resetDisplayDensity(): Result<String> = runServiceResult { it.resetDisplayDensity() }
    suspend fun getScreenTimeoutMs(): String? = runService { it.screenTimeoutMs }
    suspend fun setScreenTimeoutMs(ms: Long): Result<String> = runServiceResult { it.setScreenTimeoutMs(ms) }
    suspend fun getPeakRefreshRate(): String? = runService { it.peakRefreshRate }
    suspend fun setPeakRefreshRate(hz: Float): Result<String> = runServiceResult { it.setPeakRefreshRate(hz) }
    suspend fun resetPeakRefreshRate(): Result<String> = runServiceResult { it.resetPeakRefreshRate() }
    suspend fun forceStopBackgroundApp(pkg: String): Result<String> = runServiceResult { it.forceStopBackgroundApp(pkg) }
    suspend fun setGameMode(pkg: String, mode: String): Result<String> = runServiceResult { it.setGameMode(pkg, mode) }
    suspend fun readMemInfoSummary(): String? = runService { it.readMemInfoSummary() }
    suspend fun readTopCpuStat(): String? = runService { it.readTopCpuStat() }

    suspend fun setGameIntervention(
        pkg: String,
        mode: Int,
        downscale: Float,
        targetFps: Int
    ): Result<String> = runServiceResult { it.setGameIntervention(pkg, mode, downscale, targetFps) }

    suspend fun resetGameIntervention(pkg: String): Result<String> =
        runServiceResult { it.resetGameIntervention(pkg) }

    suspend fun setGameDownscale(pkg: String, downscale: Float): Result<String> =
        runServiceResult { it.setGameDownscale(pkg, downscale) }

    suspend fun resetGameDownscale(pkg: String): Result<String> =
        runServiceResult { it.resetGameDownscale(pkg) }

    suspend fun readGfxFrameStats(pkg: String): String? =
        runService { it.readGfxFrameStats(pkg) }

    suspend fun readSurfaceFlingerLatency(pkg: String): String? =
        runService { it.readSurfaceFlingerLatency(pkg) }

    suspend fun readGpuProbe(): String? =
        runService { it.readGpuProbe() }

    suspend fun listRunningProcessPackages(): List<String> {
        val raw = runService { it.listRunningProcessPackages() } ?: return emptyList()
        return raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
    }

    suspend fun getForegroundPackage(): String? =
        runService { it.foregroundPackage }?.trim()?.takeIf { it.isNotBlank() }

    suspend fun getGlobalSetting(key: String): String? =
        runService { it.getGlobalSetting(key) }?.trim()?.takeIf { !it.startsWith("ERROR") }

    suspend fun putGlobalSetting(key: String, value: String): Result<String> =
        runServiceResult { it.putGlobalSetting(key, value) }

    suspend fun setDndEnabled(enabled: Boolean): Result<String> =
        runServiceResult { it.setDndEnabled(enabled) }

    suspend fun getScreenBrightnessMode(): String? = runService { it.screenBrightnessMode }
    suspend fun setScreenBrightnessMode(mode: Int): Result<String> =
        runServiceResult { it.setScreenBrightnessMode(mode) }

    suspend fun getScreenBrightness(): String? = runService { it.screenBrightness }
    suspend fun setScreenBrightness(value: Int): Result<String> =
        runServiceResult { it.setScreenBrightness(value) }

    suspend fun getGameDriverOptIn(): String? = runService { it.gameDriverOptIn }
    suspend fun setGameDriverOptIn(csvPackages: String): Result<String> =
        runServiceResult { it.setGameDriverOptIn(csvPackages) }

    suspend fun compilePackage(pkg: String, mode: String, force: Boolean): Result<String> =
        runServiceResult { it.compilePackage(pkg, mode, force) }

    suspend fun runBgDexoptJob(): Result<String> =
        runServiceResult { it.runBgDexoptJob() }

    suspend fun resetDexopt(pkg: String): Result<String> =
        runServiceResult { it.resetDexopt(pkg) }

    suspend fun setPackageSuspended(pkg: String, suspended: Boolean): Result<String> =
        runServiceResult { it.setPackageSuspended(pkg, suspended) }

    suspend fun setPackageDisabled(pkg: String, disabled: Boolean): Result<String> =
        runServiceResult { it.setPackageDisabled(pkg, disabled) }

    suspend fun trimAppCaches(): Result<String> =
        runServiceResult { it.trimAppCaches() }

    suspend fun killAllBackground(): Result<String> =
        runServiceResult { it.killAllBackground() }

    suspend fun clearAppData(pkg: String): Result<String> =
        runServiceResult { it.clearAppData(pkg) }

    suspend fun uninstallApp(pkg: String, keepData: Boolean = false): Result<String> =
        runServiceResult { it.uninstallApp(pkg, keepData) }

    suspend fun readGameConfigFile(path: String): Result<String> =
        runServiceResult { it.readGameConfigFile(path) }

    suspend fun writeGameConfigFile(path: String, content: String): Result<String> =
        runServiceResult { it.writeGameConfigFile(path, content) }

    suspend fun deleteGameConfigFile(path: String): Result<String> =
        runServiceResult { it.deleteGameConfigFile(path) }

    suspend fun readGameLogTail(path: String, lines: Int = 150): Result<String> =
        runServiceResult { it.readGameLogTail(path, lines) }

    suspend fun tryRenicePackage(pkg: String, priority: Int = -10): Result<String> =
        runServiceResult { it.tryRenicePackage(pkg, priority) }

    suspend fun readThermalZones(): String? =
        runService { it.readThermalZones() }

    suspend fun listGameDataDir(pkg: String): Result<String> =
        runServiceResult { it.listGameDataDir(pkg) }

    suspend fun scanGameConfigDirs(pkg: String): Result<String> =
        runServiceResult { it.scanGameConfigDirs(pkg) }

    suspend fun extractZipToGameData(zipPath: String, targetDir: String): Result<String> =
        runServiceResult { it.extractZipToGameData(zipPath, targetDir) }

    /**
     * Runs an interactive QuickShell command via Shizuku UID 2000 if bound,
     * otherwise falls back to limited local app shell so user always gets honest output.
     */
    suspend fun runQuickShell(command: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val svc = userService
        if (svc != null) {
            try {
                return@withContext true to svc.runQuickShell(command)
            } catch (t: Throwable) {
                return@withContext true to "IPC ERROR: ${t.message}"
            }
        }
        // Fallback limited local shell (matches reference QuickShell behavior)
        try {
            val proc = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText().take(32_000) }
            val finished = proc.waitFor(10, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                false to "ERROR: Timeout (10s) di shell lokal"
            } else {
                false to out.ifBlank { "(Selesai • exit ${proc.exitValue()})" }
            }
        } catch (e: Exception) {
            false to "ERROR (Shell Lokal): ${e.message}"
        }
    }

    private suspend fun <T> runService(block: (IArielUserService) -> T): T? = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext null
        try {
            block(svc)
        } catch (t: Throwable) {
            Log.w(TAG, "Shizuku IPC failed: ${t.message}")
            null
        }
    }

    private suspend fun runServiceResult(block: (IArielUserService) -> String): Result<String> =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext Result.failure(
                IllegalStateException("Shizuku UserService belum terhubung")
            )
            try {
                val res = block(svc)
                if (res.startsWith("ERROR") || res.startsWith("REJECTED") ||
                    res.startsWith("EXIT_") || res.startsWith("UNSUPPORTED") ||
                    res.startsWith("DEPRECATED")
                ) {
                    Result.failure(IllegalStateException(res))
                } else {
                    Result.success(res)
                }
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun hasShizukuPermissionSafe(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    private fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: Exception) {
        false
    }

    private fun getInstalledVersionName(pkg: String): String? = try {
        context.packageManager.getPackageInfo(pkg, 0).versionName
    } catch (_: Exception) {
        null
    }

    companion object {
        private const val TAG = "ShizukuBridge"
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 4109
        private const val BIND_TIMEOUT_MS = 10_000L
        private const val RECONNECT_DELAY_MS = 400L
    }
}
