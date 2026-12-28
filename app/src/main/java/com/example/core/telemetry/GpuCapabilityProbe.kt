package com.example.core.telemetry

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import javax.microedition.khronos.opengles.GL10

data class GpuHardwareInfo(
    val vendor: String = "Probing...",
    val renderer: String = "Probing...",
    val glVersion: String = "Unknown",
    val glesMajorMinor: String = "Unknown",
    val vulkanSupported: Boolean = false,
    val vulkanVersionString: String = "Unsupported",
    val vulkanLevel: Int = -1,
    val maxRefreshRateHz: Float = 60f,
    val supportedRefreshRates: List<Float> = listOf(60f),
    val supportsComputeShaders: Boolean = false,
    val glExtensionsCount: Int = 0
)

/**
 * Probes real GPU renderer, vendor, OpenGL ES version, Vulkan hardware level/version,
 * and display refresh rates using official EGL10/GLES & PackageManager APIs.
 */
object GpuCapabilityProbe {

    @Volatile
    private var cached: GpuHardwareInfo? = null

    suspend fun probe(context: Context): GpuHardwareInfo = withContext(Dispatchers.Default) {
        cached?.let { return@withContext it }

        var vendor = "Unknown"
        var renderer = "Unknown"
        var glVersion = "Unknown"
        var glesVersion = "Unknown"
        var extensionsCount = 0
        var supportsCompute = false

        try {
            val egl = EGLContext.getEGL() as EGL10
            val display: EGLDisplay = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
            if (display != EGL10.EGL_NO_DISPLAY) {
                val version = IntArray(2)
                if (egl.eglInitialize(display, version)) {
                    val configSpec = intArrayOf(
                        EGL10.EGL_RENDERABLE_TYPE, 4, // EGL_OPENGL_ES2_BIT
                        EGL10.EGL_RED_SIZE, 8,
                        EGL10.EGL_GREEN_SIZE, 8,
                        EGL10.EGL_BLUE_SIZE, 8,
                        EGL10.EGL_NONE
                    )
                    val configs = arrayOfNulls<EGLConfig>(1)
                    val numConfigs = IntArray(1)
                    egl.eglChooseConfig(display, configSpec, configs, 1, numConfigs)
                    val config = configs.firstOrNull()
                    if (config != null) {
                        val ctxAttribs = intArrayOf(0x3098, 2, EGL10.EGL_NONE) // EGL_CONTEXT_CLIENT_VERSION
                        val eglCtx: EGLContext = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, ctxAttribs)
                        val surfAttribs = intArrayOf(EGL10.EGL_WIDTH, 1, EGL10.EGL_HEIGHT, 1, EGL10.EGL_NONE)
                        val surface: EGLSurface = egl.eglCreatePbufferSurface(display, config, surfAttribs)
                        if (egl.eglMakeCurrent(display, surface, surface, eglCtx)) {
                            val gl = eglCtx.gl as GL10
                            vendor = gl.glGetString(GL10.GL_VENDOR) ?: "Unknown"
                            renderer = gl.glGetString(GL10.GL_RENDERER) ?: "Unknown"
                            glVersion = gl.glGetString(GL10.GL_VERSION) ?: "Unknown"
                            val exts = gl.glGetString(GL10.GL_EXTENSIONS) ?: ""
                            extensionsCount = exts.split(" ").count { it.isNotBlank() }
                            glesVersion = extractGlesVersion(glVersion)
                            supportsCompute = glesVersion.startsWith("3.1") ||
                                glesVersion.startsWith("3.2") ||
                                exts.contains("compute_shader")
                            egl.eglMakeCurrent(
                                display,
                                EGL10.EGL_NO_SURFACE,
                                EGL10.EGL_NO_SURFACE,
                                EGL10.EGL_NO_CONTEXT
                            )
                        }
                        egl.eglDestroySurface(display, surface)
                        egl.eglDestroyContext(display, eglCtx)
                    }
                    egl.eglTerminate(display)
                }
            }
        } catch (_: Throwable) {
            // Leave values as Unknown if headless or EGL unavailable
        }

        val pm = context.packageManager
        val vulkanSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        var vulkanVersionInt = 0
        var vulkanLevel = -1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && vulkanSupported) {
            val sysFeatures = pm.systemAvailableFeatures
            val verFeat = sysFeatures.firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
            val lvlFeat = sysFeatures.firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL }
            vulkanVersionInt = verFeat?.version ?: 0
            vulkanLevel = lvlFeat?.version ?: 0
        }
        val vulkanVersionString = if (vulkanSupported && vulkanVersionInt > 0) {
            val major = (vulkanVersionInt ushr 22) and 0x3FF
            val minor = (vulkanVersionInt ushr 12) and 0x3FF
            val patch = vulkanVersionInt and 0xFFF
            "Vulkan $major.$minor.$patch (Level $vulkanLevel)"
        } else if (vulkanSupported) {
            "Vulkan Supported (Level $vulkanLevel)"
        } else {
            "Not Supported"
        }

        val displayRates = readSupportedRefreshRates(context)
        val info = GpuHardwareInfo(
            vendor = vendor,
            renderer = renderer,
            glVersion = glVersion,
            glesMajorMinor = glesVersion,
            vulkanSupported = vulkanSupported,
            vulkanVersionString = vulkanVersionString,
            vulkanLevel = vulkanLevel,
            maxRefreshRateHz = displayRates.maxOrNull() ?: 60f,
            supportedRefreshRates = displayRates,
            supportsComputeShaders = supportsCompute || vulkanSupported,
            glExtensionsCount = extensionsCount
        )
        cached = info
        info
    }

    private fun extractGlesVersion(raw: String): String {
        val regex = Regex("OpenGL ES[- ]?([0-9]+\\.[0-9]+)")
        return regex.find(raw)?.groupValues?.getOrNull(1) ?: "2.0"
    }

    @Suppress("DEPRECATION")
    private fun readSupportedRefreshRates(context: Context): List<Float> {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display ?: wm.defaultDisplay
            } else {
                wm.defaultDisplay
            }
            val rates = display?.supportedModes
                ?.map { it.refreshRate }
                ?.distinctBy { (it + 0.5f).toInt() }
                ?.sorted()
            if (!rates.isNullOrEmpty()) rates else listOf(display?.refreshRate ?: 60f)
        } catch (_: Throwable) {
            listOf(60f)
        }
    }
}
