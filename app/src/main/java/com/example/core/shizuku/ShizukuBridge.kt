package com.example.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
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

    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var userService: IArielUserService? = null

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ArielUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("ariel_service")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service != null && service.pingBinder()) {
                userService = IArielUserService.Stub.asInterface(service)
                _status.update {
                    it.copy(
                        isConnected = true,
                        isUserServiceBound = true,
                        lastCheckedAt = System.currentTimeMillis(),
                        lastMessage = "Shizuku UserService connected and ready"
                    )
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
            _status.update {
                it.copy(
                    isConnected = false,
                    isUserServiceBound = false,
                    lastCheckedAt = System.currentTimeMillis(),
                    lastMessage = "Shizuku UserService disconnected"
                )
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus("Shizuku binder received")
        if (hasShizukuPermissionSafe()) {
            bindUserService()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        _status.update {
            it.copy(
                isRunning = false,
                isConnected = false,
                isUserServiceBound = false,
                lastCheckedAt = System.currentTimeMillis(),
                lastMessage = "Shizuku service stopped"
            )
        }
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            refreshStatus(if (granted) "Shizuku permission granted" else "Shizuku permission denied by user")
            if (granted) bindUserService()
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
        val message = reason ?: when {
            !installed -> "Shizuku belum terpasang di perangkat ini"
            !running -> "Shizuku mati. Jalankan via Wireless Debugging di aplikasi Shizuku."
            !granted -> "Shizuku aktif. Beri izin akses untuk mengaktifkan kontrol penuh."
            userService == null -> "Izin diterima. Ketuk Hubungkan untuk bind UserService."
            else -> "Terhubung (UID ${uid ?: "?"}) — Non-root bridge aktif"
        }
        _status.update {
            it.copy(
                isInstalled = installed,
                isRunning = running,
                hasPermission = granted,
                isConnected = running && granted && userService != null,
                isUserServiceBound = userService != null,
                version = version,
                uid = uid,
                lastCheckedAt = System.currentTimeMillis(),
                lastMessage = message
            )
        }
    }

    fun requestPermission() {
        refreshStatus()
        if (!_status.value.isRunning) {
            _status.update { it.copy(lastMessage = "Tidak bisa minta izin: layanan Shizuku mati") }
            return
        }
        try {
            if (Shizuku.isPreV11()) {
                _status.update { it.copy(lastMessage = "Versi Shizuku terlalu lama (< v11). Mohon perbarui.") }
                return
            }
            if (hasShizukuPermissionSafe()) {
                bindUserService()
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                _status.update { it.copy(lastMessage = "Izin ditolak. Aktifkan Ariel dari aplikasi Shizuku.") }
            } else {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            }
        } catch (t: Throwable) {
            _status.update { it.copy(lastMessage = "Gagal meminta izin: ${t.message}") }
        }
    }

    fun connect() {
        refreshStatus()
        val s = _status.value
        if (!s.isRunning) return
        if (!s.hasPermission) {
            requestPermission()
            return
        }
        bindUserService()
    }

    fun reconnect() {
        disconnect()
        connect()
    }

    fun disconnect() {
        try {
            Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
        } catch (t: Throwable) {
            Log.w(TAG, "unbindUserService error: ${t.message}")
        }
        userService = null
        refreshStatus("Terputus dari Shizuku UserService")
    }

    private fun bindUserService() {
        try {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
            _status.update { it.copy(lastMessage = "Menghubungkan ArielUserService...") }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to bind UserService", t)
            _status.update { it.copy(lastMessage = "Bind gagal: ${t.message}") }
        }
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
                if (res.startsWith("ERROR") || res.startsWith("REJECTED") || res.startsWith("EXIT_")) {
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
    }
}
