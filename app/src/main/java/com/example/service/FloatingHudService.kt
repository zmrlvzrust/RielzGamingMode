package com.example.service

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.ArielGamingApp
import com.example.MainActivity
import com.example.R
import com.example.core.optimization.PerformancePreset
import com.example.core.telemetry.GfxInfoFrameParser
import com.example.core.telemetry.SurfaceFlingerFpsParser
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.HudConfig
import com.example.data.prefs.HudPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Flagship Esports Edge Sidebar Cockpit Overlay (ROG / Game Turbo inspired).
 * Features a sleek swipe-out glowing edge tab, full live telemetry grid, thermal guard alerts,
 * live Brightness (Shizuku) & Media Volume sliders, AFK Black Screen touch lock,
 * Popup (Heads-Up) blocker, DND, 60Hz lock, triple-protected RAM cleaner, and TCP ping test.
 */
class FloatingHudService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var afkController: AfkDimOverlayController? = null
    private var audioManager: AudioManager? = null

    private var rootView: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    // Collapsed Sleek Edge Tab
    private var handleContainer: LinearLayout? = null
    private var handleAccentBar: View? = null
    private var handleFpsText: TextView? = null
    private var handleTempText: TextView? = null
    private var handleChevronText: TextView? = null

    // Expanded Glass Gaming Cockpit Sidebar
    private var bodyCard: LinearLayout? = null
    private var panelModePill: TextView? = null
    private var panelBridgeDot: View? = null
    private var panelClockBattText: TextView? = null
    private var thermalBanner: TextView? = null
    private var metricFpsLabel: TextView? = null
    private var metricFpsValue: TextView? = null
    private var metricCpuValue: TextView? = null
    private var metricGpuLabel: TextView? = null
    private var metricGpuValue: TextView? = null
    private var metricRamValue: TextView? = null
    private var metricTempValue: TextView? = null
    private var metricPwrValue: TextView? = null
    private var metricTileFps: LinearLayout? = null
    private var metricTileCpu: LinearLayout? = null
    private var metricTileGpu: LinearLayout? = null
    private var metricTileRam: LinearLayout? = null
    private var metricTileTemp: LinearLayout? = null
    private var metricTilePwr: LinearLayout? = null
    private var metricsGridContainer: LinearLayout? = null
    private var compactStatsLine: TextView? = null
    private var ramBar: ProgressBar? = null
    private var tempBar: ProgressBar? = null
    private var barsContainer: LinearLayout? = null
    private var sparklineView: HudSparklineView? = null
    private var panelActionsContainer: LinearLayout? = null

    // Live sliders inside cockpit
    private var brightnessSlider: SeekBar? = null
    private var brightnessValueText: TextView? = null
    private var volumeSlider: SeekBar? = null
    private var volumeValueText: TextView? = null
    private var isUserDraggingBrightness = false
    private var isUserDraggingVolume = false

    // Mode & toggle action tiles
    private var btnModeSaver: TextView? = null
    private var btnModeBalanced: TextView? = null
    private var btnModePerf: TextView? = null
    private var btnModeExtreme: TextView? = null
    private var btnHeadsUp: TextView? = null
    private var btnStab: TextView? = null
    private var btnDnd: TextView? = null

    private var isDrawerExpanded = false
    private var currentConfig: HudConfig = HudConfig()
    private var currentPreset: String = PerformancePreset.BALANCED.id
    private var currentAccentColor: Int = COLOR_CYAN
    private val clockFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    // Drawable caching to avoid GC churn during high-RAM gameplay
    private var cachedBorderColor: Int = Int.MIN_VALUE
    private var cachedOpacity: Float = -1f
    private var cachedModeId: String = ""
    private var cachedShizukuOk: Boolean? = null
    private var cachedThermalTier: Int = -1
    private var cachedHeadsUp: Boolean? = null
    private var cachedStab: Boolean? = null
    private var cachedDnd: Boolean? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        startForeground(NOTIF_ID, buildNotification())
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        afkController = AfkDimOverlayController(this, wm)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        _isRunning.value = true

        val app = application as ArielGamingApp
        createOverlayView()

        scope.launch {
            combine(
                app.container.telemetryMonitor.snapshot,
                app.container.telemetryMonitor.history,
                app.container.repository.settings
            ) { snap, hist, settings ->
                Triple(snap, hist, settings)
            }.collectLatest { (snap, hist, settings) ->
                val cfgChanged = settings.hudConfig != currentConfig || settings.activePreset != currentPreset
                currentConfig = settings.hudConfig
                currentPreset = settings.activePreset
                currentAccentColor = thermalAccentFor(snap.batteryTempC)

                if (cfgChanged) {
                    applyConfigToView(currentConfig)
                }
                updateContent(snap, hist, currentConfig, currentPreset)
                afkController?.updateStats(snap.batteryPercent, snap.batteryTempC)
            }
        }

        // Backup watchdog: keeps FPS/telemetry alive even if user swipes Ariel away from Recents on XOS!
        scope.launch(Dispatchers.IO) {
            val fpsWindow = ArrayDeque<Float>()
            var lastPkg: String? = null
            var lastFgMs = 0L
            var cachedFgPkg: String? = null
            while (isActive) {
                val curSnap = app.container.telemetryMonitor.snapshot.value
                val loopGap = if (curSnap.ramUsagePercent >= 82f) 2500L else 1500L
                delay(loopGap)
                val lastUpdate = app.container.telemetryMonitor.snapshot.value.timestampMs
                if (System.currentTimeMillis() - lastUpdate < 3500L) continue

                val settings = app.container.repository.settings.firstOrNull() ?: continue
                val shizukuReady = app.container.shizukuBridge.status.value.isReady
                val now = System.currentTimeMillis()
                if (now - lastFgMs >= 3000L) {
                    lastFgMs = now
                    val liveFg = (if (shizukuReady) app.container.shizukuBridge.getForegroundPackage() else null)
                        ?: app.container.gamesManager.detectForegroundPackage()
                    cachedFgPkg = liveFg?.takeIf {
                        it != packageName && it != "android" && !app.container.gamesManager.isCriticalSystemPackage(it)
                    }
                }
                val activePkg = (cachedFgPkg ?: settings.selectedGamePackage)
                    ?.takeIf { it != "general.session" && it != packageName }
                if (activePkg != lastPkg) {
                    fpsWindow.clear()
                    lastPkg = activePkg
                }
                val extStats = if (shizukuReady && activePkg != null) {
                    val sfRaw = app.container.shizukuBridge.readSurfaceFlingerLatency(activePkg)
                    SurfaceFlingerFpsParser.parse(sfRaw, activePkg) ?: run {
                        val gfxRaw = app.container.shizukuBridge.readGfxFrameStats(activePkg)
                        GfxInfoFrameParser.parse(gfxRaw)
                    }
                } else null
                val smoothed = if (extStats != null) {
                    fpsWindow.addLast(extStats.fps)
                    if (fpsWindow.size > 3) fpsWindow.removeFirst()
                    fpsWindow.average().toFloat()
                } else {
                    fpsWindow.clear()
                    null
                }
                val src = when {
                    extStats != null -> "${extStats.source} ($activePkg)"
                    !shizukuReady -> "NO_SHIZUKU"
                    activePkg == null -> "NO_GAME"
                    else -> "N/A"
                }
                val skipHeavy = settings.superLowRamMode && curSnap.ramUsagePercent >= 82f
                app.container.telemetryMonitor.sample(
                    warmThreshold = settings.coolingConfig.warmThresholdC,
                    hotThreshold = settings.coolingConfig.hotThresholdC,
                    veryHotThreshold = settings.coolingConfig.veryHotThresholdC,
                    criticalThreshold = settings.coolingConfig.criticalThresholdC,
                    fpsOverride = smoothed,
                    onePercentLowFps = extStats?.onePercentLowFps,
                    frameJankPercent = extStats?.jankPercent,
                    frameLatencyMs = extStats?.avgFrameTimeMs,
                    fpsSource = src,
                    skipHeavyGpuProbe = skipHeavy
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        scope.cancel()
        afkController?.hide()
        afkController = null
        try {
            rootView?.let { windowManager?.removeView(it) }
        } catch (_: Throwable) {
        }
        rootView = null
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val d = resources.displayMetrics.density

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // --- 1. Sleek Glowing Edge Sidebar Tab (ROG / Game Turbo style) ---
        val handle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((4 * d).toInt(), (8 * d).toInt(), (6 * d).toInt(), (8 * d).toInt())
            background = createGlassBackground(0.95f, 14f, currentAccentColor)
        }
        val accentBar = View(this).apply {
            layoutParams = LinearLayout.LayoutParams((3 * d).toInt(), (42 * d).toInt()).apply {
                marginEnd = (5 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 4f * d
                setColor(currentAccentColor)
            }
        }
        val handleTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val handleBrand = TextView(this).apply {
            text = "AR"
            setTextColor(Color.parseColor("#8FA3BF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.2f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        val handleFps = TextView(this).apply {
            text = "--"
            setTextColor(Color.parseColor("#F5F8FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            includeFontPadding = false
        }
        val handleTemp = TextView(this).apply {
            text = "36°"
            setTextColor(currentAccentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.2f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val handleChevron = TextView(this).apply {
            text = "›"
            setTextColor(Color.argb(180, 220, 236, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding((2 * d).toInt(), 0, 0, 0)
        }
        handleTextCol.addView(handleBrand)
        handleTextCol.addView(handleFps)
        handleTextCol.addView(handleTemp)
        handle.addView(accentBar)
        handle.addView(handleTextCol)
        handle.addView(handleChevron)

        // --- 2. Expanded Luxury Gaming Cockpit Sidebar ---
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((11 * d).toInt(), (10 * d).toInt(), (11 * d).toInt(), (10 * d).toInt())
            background = createGlassBackground(currentConfig.opacity, 18f, currentAccentColor)
            layoutParams = LinearLayout.LayoutParams(
                (260 * d).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (6 * d).toInt()
                rightMargin = (6 * d).toInt()
            }
        }

        // Top Header Bar (Dot + Title + Clock/Batt + Mode Pill)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (5 * d).toInt() }
        }
        val brandDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams((7 * d).toInt(), (7 * d).toInt()).apply {
                marginEnd = (5 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_CYAN)
            }
        }
        val headerTitle = TextView(this).apply {
            text = "ARIEL"
            setTextColor(Color.parseColor("#F2F6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val clockBatt = TextView(this).apply {
            text = "${clockFmt.format(Date())} • --%"
            setTextColor(Color.parseColor("#8FA9C9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.6f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val modePill = TextView(this).apply {
            text = "SEIMBANG"
            setTextColor(COLOR_CYAN)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.8f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding((7 * d).toInt(), (2 * d).toInt(), (7 * d).toInt(), (2 * d).toInt())
        }
        headerRow.addView(brandDot)
        headerRow.addView(headerTitle)
        headerRow.addView(clockBatt)
        headerRow.addView(modePill)

        // Progressive Thermal Warning Strip
        val thermStrip = TextView(this).apply {
            visibility = View.GONE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (5 * d).toInt() }
        }

        // Compact single-line fallback text (shown when compactMode = true)
        val compactLine = TextView(this).apply {
            setTextColor(Color.parseColor("#EEF4FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            visibility = View.GONE
            setPadding(0, (2 * d).toInt(), 0, (4 * d).toInt())
        }

        // Luxury 3x2 Telemetry Grid
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val rowA = horizontalRow()
        val (tileFps, lblFps, valFps) = createMetricChip("FPS", "--", COLOR_CYAN, d)
        val (tileCpu, _, valCpu) = createMetricChip("CPU", "--", COLOR_IRIS, d)
        val (tileGpu, lblGpu, valGpu) = createMetricChip("GPU", "--", COLOR_TEAL, d)
        rowA.addView(tileFps)
        rowA.addView(tileCpu)
        rowA.addView(tileGpu)

        val rowB = horizontalRow()
        val (tileRam, _, valRam) = createMetricChip("RAM", "--", COLOR_EMERALD, d)
        val (tileTemp, _, valTemp) = createMetricChip("TEMP", "--", COLOR_AMBER, d)
        val (tilePwr, _, valPwr) = createMetricChip("PWR", "--", COLOR_CORAL, d)
        rowB.addView(tileRam)
        rowB.addView(tileTemp)
        rowB.addView(tilePwr)

        grid.addView(rowA)
        grid.addView(rowB)

        // Mini Gradient Progress Bars (RAM & TEMP)
        val barsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (2 * d).toInt() }
        }
        val ramProgress = createSleekBar(COLOR_EMERALD, d)
        val tempProgress = createSleekBar(COLOR_AMBER, d)
        barsBox.addView(ramProgress)
        barsBox.addView(tempProgress)

        // Upgraded Gradient Sparkline Graph
        val sparkline = HudSparklineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (30 * d).toInt()
            ).apply {
                topMargin = (4 * d).toInt()
                bottomMargin = (2 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * d
                setColor(Color.argb(120, 4, 8, 14))
                setStroke(1, Color.argb(28, 255, 255, 255))
            }
        }

        // Rich Quick Controls + Live Sliders Drawer
        val actions = buildSidePanelActions(d)

        card.addView(headerRow)
        card.addView(thermStrip)
        card.addView(compactLine)
        card.addView(grid)
        card.addView(barsBox)
        card.addView(sparkline)
        card.addView(actions)

        root.addView(handle)
        root.addView(card)

        // Bind refs
        rootView = root
        handleContainer = handle
        handleAccentBar = accentBar
        handleFpsText = handleFps
        handleTempText = handleTemp
        handleChevronText = handleChevron
        bodyCard = card
        panelModePill = modePill
        panelBridgeDot = brandDot
        panelClockBattText = clockBatt
        thermalBanner = thermStrip
        metricFpsLabel = lblFps
        metricFpsValue = valFps
        metricCpuValue = valCpu
        metricGpuLabel = lblGpu
        metricGpuValue = valGpu
        metricRamValue = valRam
        metricTempValue = valTemp
        metricPwrValue = valPwr
        metricTileFps = tileFps
        metricTileCpu = tileCpu
        metricTileGpu = tileGpu
        metricTileRam = tileRam
        metricTileTemp = tileTemp
        metricTilePwr = tilePwr
        metricsGridContainer = grid
        compactStatsLine = compactLine
        ramBar = ramProgress
        tempBar = tempProgress
        barsContainer = barsBox
        sparklineView = sparkline
        panelActionsContainer = actions

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            buildWindowFlags(currentConfig.touchPassThrough),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = gravityFor(currentConfig.position)
            x = (2 * d).toInt()
            y = (110 * d).toInt()
        }
        params = lp

        // Swipe-out gesture (horizontal inward ≥ 22dp) OR tap to toggle cockpit; vertical drag slides edge tab
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        val swipeThresholdPx = 22f * d
        handle.setOnTouchListener { _, event ->
            if (currentConfig.touchPassThrough) return@setOnTouchListener false
            val isRight = (lp.gravity and Gravity.END) == Gravity.END
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = lp.x
                    initialY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) > 6f || abs(dy) > 6f) moved = true

                    // Detect clean horizontal swipe inward to expand sidebar or outward to collapse
                    val swipedInward = if (isRight) dx < -swipeThresholdPx else dx > swipeThresholdPx
                    val swipedOutward = if (isRight) dx > swipeThresholdPx else dx < -swipeThresholdPx
                    if (currentConfig.sidePanelMode && !isDrawerExpanded && swipedInward && abs(dx) > abs(dy) * 1.25f) {
                        isDrawerExpanded = true
                        syncSlidersFromSystem()
                        applyConfigToView(currentConfig)
                        moved = true
                        touchX = event.rawX
                        return@setOnTouchListener true
                    }
                    if (currentConfig.sidePanelMode && isDrawerExpanded && swipedOutward && abs(dx) > abs(dy) * 1.25f) {
                        isDrawerExpanded = false
                        applyConfigToView(currentConfig)
                        moved = true
                        touchX = event.rawX
                        return@setOnTouchListener true
                    }

                    val isBottom = (lp.gravity and Gravity.BOTTOM) == Gravity.BOTTOM
                    lp.x = (initialX + if (isRight) -dx.toInt() else dx.toInt()).coerceAtLeast(0)
                    lp.y = (initialY + if (isBottom) -dy.toInt() else dy.toInt()).coerceAtLeast(0)
                    try {
                        windowManager?.updateViewLayout(root, lp)
                    } catch (_: Throwable) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isDrawerExpanded = !isDrawerExpanded
                        if (isDrawerExpanded) syncSlidersFromSystem()
                        applyConfigToView(currentConfig)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager?.addView(root, lp)
            applyConfigToView(currentConfig)
        } catch (_: Throwable) {
            stopSelf()
        }
    }

    private fun createMetricChip(
        label: String,
        value: String,
        accent: Int,
        d: Float
    ): Triple<LinearLayout, TextView, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((3 * d).toInt(), (4 * d).toInt(), (3 * d).toInt(), (4 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * d
                setColor(Color.argb(148, 13, 24, 38))
                setStroke(1, Color.argb(28, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (4 * d).toInt()
                bottomMargin = (4 * d).toInt()
            }
        }
        val lbl = TextView(this).apply {
            text = label
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        val valView = TextView(this).apply {
            text = value
            setTextColor(Color.parseColor("#F5F8FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            maxLines = 1
        }
        box.addView(lbl)
        box.addView(valView)
        return Triple(box, lbl, valView)
    }

    private fun createSleekBar(color: Int, d: Float): ProgressBar =
        ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = ColorStateList.valueOf(color)
            progressBackgroundTintList = ColorStateList.valueOf(Color.argb(42, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (3 * d).toInt()
            ).apply { bottomMargin = (3 * d).toInt() }
        }

    private fun buildSidePanelActions(d: Float): LinearLayout {
        val app = application as ArielGamingApp
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (4 * d).toInt() }
        }

        // Hairline divider
        box.addView(View(this).apply {
            setBackgroundColor(Color.argb(24, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            ).apply { bottomMargin = (4 * d).toInt() }
        })

        // 1. Performance Mode Strip (4 presets)
        box.addView(miniSectionTitle("MODE PERFORMA", d))
        val modeRow = horizontalRow()
        fun switchHudMode(preset: PerformancePreset, label: String) {
            scope.launch {
                app.container.repository.setActivePreset(preset.id)
                app.container.repository.setMonitoringIntervalMs(preset.targetMonitorIntervalMs)
                val targetPkg = app.container.repository.settings.firstOrNull()?.selectedGamePackage
                val msg = if (targetPkg != null && app.container.shizukuBridge.status.value.isReady) {
                    val res = app.container.shizukuBridge.setGameMode(targetPkg, preset.gameModeName)
                    if (res.isSuccess) {
                        app.container.repository.saveSnapshot(
                            com.example.data.db.RestoreSnapshotEntity(
                                key = "game_mode:$targetPkg",
                                label = "Game Mode ($targetPkg)",
                                originalValue = "standard",
                                appliedValue = preset.gameModeName
                            )
                        )
                        "Mode: $label (Game Mode aktif)"
                    } else {
                        "Mode: $label (diabaikan ROM/game)"
                    }
                } else {
                    "Mode: $label"
                }
                toast(msg)
            }
        }
        val saver = actionTile("Hemat", COLOR_EMERALD, d) {
            switchHudMode(PerformancePreset.BATTERY_SAVER, "Hemat")
        }
        val balanced = actionTile("Seimbang", COLOR_CYAN, d) {
            switchHudMode(PerformancePreset.BALANCED, "Seimbang")
        }
        val perf = actionTile("Perf", COLOR_AMBER, d) {
            switchHudMode(PerformancePreset.PERFORMANCE, "Performance")
        }
        val extreme = actionTile("Extreme", COLOR_CORAL, d) {
            switchHudMode(PerformancePreset.EXTREME_PERFORMANCE, "Extreme")
        }
        btnModeSaver = saver
        btnModeBalanced = balanced
        btnModePerf = perf
        btnModeExtreme = extreme
        modeRow.addView(saver)
        modeRow.addView(balanced)
        modeRow.addView(perf)
        modeRow.addView(extreme)
        box.addView(modeRow)

        // 2. Live Sliders (Brightness via Shizuku + Media Volume via AudioManager)
        box.addView(miniSectionTitle("LAYAR & AUDIO", d))
        val (brRow, brSeek, brVal) = createSliderRow("☀", 245, COLOR_AMBER, d)
        brightnessSlider = brSeek
        brightnessValueText = brVal
        brSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val lvl = (progress + 10).coerceIn(10, 255)
                    val pct = ((lvl / 255f) * 100f).toInt()
                    brVal.text = "$pct%"
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isUserDraggingBrightness = true
            }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isUserDraggingBrightness = false
                val lvl = ((seekBar?.progress ?: 120) + 10).coerceIn(10, 255)
                scope.launch {
                    val res = app.container.optimizationEngine.lockBrightness(lvl)
                    if (res.isFailure) {
                        toast("Hubungkan Shizuku untuk ubah kecerahan")
                    }
                }
            }
        })
        box.addView(brRow)

        val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val (volRow, volSeek, volVal) = createSliderRow("♪", maxVol, COLOR_CYAN, d)
        volumeSlider = volSeek
        volumeValueText = volVal
        volSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val maxV = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                    runCatching {
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, progress.coerceIn(0, maxV), 0)
                    }
                    volVal.text = "${((progress.toFloat() / maxV) * 100f).toInt()}%"
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isUserDraggingVolume = true
            }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isUserDraggingVolume = false
            }
        })
        box.addView(volRow)

        // 3. Flagship Quick Tools Grid
        box.addView(miniSectionTitle("FITUR CEPAT", d))
        val toolRow1 = horizontalRow()
        toolRow1.addView(actionTile("AFK Gelap", COLOR_IRIS, d) {
            isDrawerExpanded = false
            applyConfigToView(currentConfig)
            val snap = app.container.telemetryMonitor.snapshot.value
            afkController?.show(snap.batteryPercent, snap.batteryTempC)
            toast("AFK Mode aktif • Ketuk 2× layar untuk buka")
        })
        val headsUpBtn = actionTile("Popup OFF", COLOR_CORAL, d) {
            scope.launch {
                val next = !currentConfig.headsUpBlocked
                val res = app.container.optimizationEngine.setHeadsUpBlocked(next)
                if (res.isSuccess) {
                    app.container.repository.updateHudConfig(currentConfig.copy(headsUpBlocked = next))
                    toast(if (next) "Popup notifikasi diblokir" else "Popup notifikasi normal")
                } else {
                    toast("Hubungkan Shizuku untuk blokir popup")
                }
            }
        }
        btnHeadsUp = headsUpBtn
        toolRow1.addView(headsUpBtn)
        box.addView(toolRow1)

        val toolRow2 = horizontalRow()
        val dndBtn = actionTile("DND", COLOR_AMBER, d) {
            scope.launch {
                val next = !currentConfig.dndActive
                val res = app.container.optimizationEngine.setDnd(next)
                if (res.isSuccess) {
                    app.container.repository.updateHudConfig(currentConfig.copy(dndActive = next))
                    toast(if (next) "DND Aktif" else "DND Nonaktif")
                } else {
                    toast("Hubungkan Shizuku untuk DND")
                }
            }
        }
        val stabBtn = actionTile("60Hz", COLOR_TEAL, d) {
            scope.launch {
                if (!app.container.shizukuBridge.status.value.isReady) {
                    toast("Hubungkan Shizuku untuk kunci 60Hz")
                    return@launch
                }
                val next = !currentConfig.imageStabilization
                if (next) {
                    val res = app.container.optimizationEngine.applyPeakRefreshRate(60f)
                    if (res.isSuccess) {
                        app.container.repository.updateHudConfig(currentConfig.copy(imageStabilization = true))
                        toast("Kunci 60Hz aktif")
                    } else {
                        toast("Gagal kunci 60Hz")
                    }
                } else {
                    val snap = app.container.repository.getSnapshot("peak_refresh_rate")
                    val rRes = snap?.let { app.container.optimizationEngine.restoreSnapshot(it) }
                    app.container.repository.updateHudConfig(currentConfig.copy(imageStabilization = false))
                    if (rRes?.isSuccess == true) {
                        toast("Refresh rate kembali (${snap.originalValue})")
                    } else {
                        toast("Kunci 60Hz dimatikan")
                    }
                }
            }
        }
        btnDnd = dndBtn
        btnStab = stabBtn
        toolRow2.addView(dndBtn)
        toolRow2.addView(stabBtn)
        box.addView(toolRow2)

        val toolRow3 = horizontalRow()
        toolRow3.addView(actionTile("Bersih RAM", COLOR_EMERALD, d) {
            scope.launch {
                val selGamePkg = app.container.repository.settings.firstOrNull()?.selectedGamePackage
                val shizukuReady = app.container.shizukuBridge.status.value.isReady
                val liveFgShizuku = if (shizukuReady) app.container.shizukuBridge.getForegroundPackage() else null
                val liveFgStats = app.container.gamesManager.detectForegroundPackage()
                val fgKnown = !liveFgShizuku.isNullOrBlank() || !liveFgStats.isNullOrBlank()
                val mandatoryWhitelist = buildSet {
                    addAll(app.container.gamesManager.getDynamicCriticalPackages(selGamePkg))
                    if (!selGamePkg.isNullOrBlank()) add(selGamePkg)
                    if (!liveFgShizuku.isNullOrBlank()) add(liveFgShizuku)
                    if (!liveFgStats.isNullOrBlank()) add(liveFgStats)
                }
                if (shizukuReady) {
                    app.container.shizukuBridge.trimAppCaches()
                }
                if (!fgKnown) {
                    toast(
                        if (shizukuReady) "Cache dibersihkan • Lewati kill app (game aktif tidak terbaca)"
                        else "Izinkan Usage Access / Shizuku agar game aktif aman"
                    )
                    return@launch
                }
                val cands = if (shizukuReady) {
                    val activeProcs = app.container.shizukuBridge.listRunningProcessPackages()
                    (activeProcs + app.container.gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)).distinct()
                        .filter { it !in mandatoryWhitelist && !app.container.gamesManager.isCriticalSystemPackage(it) }
                } else {
                    app.container.gamesManager.getRecentBackgroundCandidates(mandatoryWhitelist)
                        .filter { it !in mandatoryWhitelist && !app.container.gamesManager.isCriticalSystemPackage(it) }
                }
                if (cands.isEmpty()) {
                    toast(if (shizukuReady) "Cache dibersihkan • RAM sudah lega" else "Hubungkan Shizuku / Usage Access")
                    return@launch
                }
                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                var n = 0
                cands.forEach { pkg ->
                    val ok = if (shizukuReady) {
                        app.container.shizukuBridge.forceStopBackgroundApp(pkg).isSuccess
                    } else {
                        runCatching { am.killBackgroundProcesses(pkg) }.isSuccess
                    }
                    if (ok) n++
                }
                toast("Bersih: $n app + cache (Game aktif & sistem aman)")
            }
        })
        toolRow3.addView(actionTile("Cek Ping", COLOR_CYAN, d) {
            scope.launch {
                val ms = app.container.telemetryMonitor.measureNetworkLatencyMs()
                toast(if (ms != null) "Ping TCP: ${ms} ms (8.8.8.8)" else "Cek ping gagal")
            }
        })
        box.addView(toolRow3)

        val bottomRow = horizontalRow()
        bottomRow.addView(actionTile("Restore", COLOR_CYAN, d) {
            scope.launch {
                if (app.container.shizukuBridge.status.value.isReady) {
                    app.container.optimizationEngine.restoreDisplayDefaults()
                    app.container.optimizationEngine.setDnd(false)
                    app.container.optimizationEngine.setHeadsUpBlocked(false)
                    app.container.repository.getSnapshot("brightness_mode")?.let {
                        app.container.optimizationEngine.restoreSnapshot(it)
                    }
                    app.container.repository.getSnapshot("brightness_val")?.let {
                        app.container.optimizationEngine.restoreSnapshot(it)
                    }
                    app.container.repository.getSnapshot("peak_refresh_rate")?.let {
                        app.container.optimizationEngine.restoreSnapshot(it)
                    }
                }
                app.container.repository.updateHudConfig(
                    currentConfig.copy(dndActive = false, headsUpBlocked = false, imageStabilization = false)
                )
                toast("Semua tweak sidebar dipulihkan")
            }
        })
        bottomRow.addView(actionTile("Tutup ×", Color.parseColor("#9AA9C2"), d) {
            isDrawerExpanded = false
            applyConfigToView(currentConfig)
        })
        box.addView(bottomRow)

        syncSlidersFromSystem()
        return box
    }

    private fun createSliderRow(
        symbol: String,
        max: Int,
        accent: Int,
        d: Float
    ): Triple<LinearLayout, SeekBar, TextView> {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (3 * d).toInt() }
            setPadding((6 * d).toInt(), (2 * d).toInt(), (6 * d).toInt(), (2 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 9f * d
                setColor(Color.argb(145, 13, 24, 38))
                setStroke(1, Color.argb(28, 255, 255, 255))
            }
        }
        val icon = TextView(this).apply {
            text = symbol
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams((18 * d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val seek = SeekBar(this).apply {
            this.max = max
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.argb(50, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(0, (24 * d).toInt(), 1f)
        }
        val pct = TextView(this).apply {
            text = "--%"
            setTextColor(Color.parseColor("#DCE8FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams((30 * d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        row.addView(icon)
        row.addView(seek)
        row.addView(pct)
        return Triple(row, seek, pct)
    }

    private fun syncSlidersFromSystem() {
        // Media volume (instant, zero permissions)
        if (!isUserDraggingVolume) {
            val am = audioManager
            val maxV = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
            val curV = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            volumeSlider?.max = maxV
            volumeSlider?.progress = curV
            volumeValueText?.text = "${((curV.toFloat() / maxV) * 100f).toInt()}%"
        }
        // Brightness (read from Settings.System or Shizuku)
        if (!isUserDraggingBrightness) {
            val curBr = runCatching {
                Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            }.getOrDefault(128).coerceIn(10, 255)
            brightnessSlider?.progress = (curBr - 10).coerceIn(0, 245)
            brightnessValueText?.text = "${((curBr / 255f) * 100f).toInt()}%"
        }
    }

    private fun miniSectionTitle(text: String, d: Float): TextView = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#7D8FA9"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.8f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        letterSpacing = 0.12f
        setPadding(0, (3 * d).toInt(), 0, (2 * d).toInt())
    }

    private fun horizontalRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun actionTile(label: String, accent: Int, d: Float, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.2f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.parseColor("#EBF3FF"))
            isClickable = true
            isFocusable = true
            background = createTileDrawable(accent, active = false, d = d)
            layoutParams = LinearLayout.LayoutParams(0, (28 * d).toInt(), 1f).apply {
                marginEnd = (4 * d).toInt()
                bottomMargin = (4 * d).toInt()
            }
            setOnClickListener { onClick() }
        }

    private fun createTileDrawable(accent: Int, active: Boolean, d: Float): RippleDrawable {
        val fill = if (active) {
            Color.argb(68, Color.red(accent), Color.green(accent), Color.blue(accent))
        } else {
            Color.argb(175, 14, 24, 38)
        }
        val stroke = if (active) {
            Color.argb(225, Color.red(accent), Color.green(accent), Color.blue(accent))
        } else {
            Color.argb(46, 255, 255, 255)
        }
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 9f * d
            setColor(fill)
            setStroke(if (active) 2 else 1, stroke)
        }
        return RippleDrawable(
            ColorStateList.valueOf(Color.argb(72, Color.red(accent), Color.green(accent), Color.blue(accent))),
            base,
            null
        )
    }

    private fun applyConfigToView(cfg: HudConfig) {
        val root = rootView ?: return
        val lp = params ?: return
        val card = bodyCard ?: return
        val handle = handleContainer ?: return

        val isRight = cfg.position == HudPosition.TOP_RIGHT || cfg.position == HudPosition.BOTTOM_RIGHT
        // Keep handle neatly anchored on the outer edge of the screen
        root.removeAllViews()
        if (isRight) {
            root.addView(card)
            root.addView(handle)
            handleChevronText?.text = if (isDrawerExpanded) "›" else "‹"
        } else {
            root.addView(handle)
            root.addView(card)
            handleChevronText?.text = if (isDrawerExpanded) "‹" else "›"
        }

        val showCard = if (cfg.sidePanelMode) isDrawerExpanded else true
        handle.visibility = if (cfg.sidePanelMode) View.VISIBLE else View.GONE
        card.visibility = if (showCard) View.VISIBLE else View.GONE

        cachedBorderColor = Int.MIN_VALUE
        card.background = createGlassBackground(cfg.opacity, 18f, currentAccentColor)
        handle.background = createGlassBackground(0.95f, 14f, currentAccentColor)

        val compact = cfg.compactMode
        metricsGridContainer?.visibility = if (compact) View.GONE else View.VISIBLE
        barsContainer?.visibility = if (compact) View.GONE else View.VISIBLE
        compactStatsLine?.visibility = if (compact) View.VISIBLE else View.GONE

        metricTileFps?.visibility = if (cfg.showFps) View.VISIBLE else View.GONE
        metricTileCpu?.visibility = if (cfg.showCpu) View.VISIBLE else View.GONE
        metricTileGpu?.visibility = if (cfg.showGpu) View.VISIBLE else View.GONE
        metricTileRam?.visibility = if (cfg.showRam) View.VISIBLE else View.GONE
        metricTileTemp?.visibility = if (cfg.showTemp) View.VISIBLE else View.GONE
        metricTilePwr?.visibility = if (cfg.showPower) View.VISIBLE else View.GONE

        panelActionsContainer?.visibility = if (cfg.sidePanelMode && isDrawerExpanded) View.VISIBLE else View.GONE
        sparklineView?.visibility = if (cfg.showGraphs && !cfg.compactMode) View.VISIBLE else View.GONE

        root.scaleX = cfg.scale.coerceIn(0.75f, 1.35f)
        root.scaleY = cfg.scale.coerceIn(0.75f, 1.35f)
        lp.gravity = gravityFor(cfg.position)
        lp.flags = buildWindowFlags(cfg.touchPassThrough)
        try {
            windowManager?.updateViewLayout(root, lp)
        } catch (_: Throwable) {
        }
    }

    private fun updateContent(
        snap: TelemetrySnapshot,
        hist: TelemetryHistory,
        cfg: HudConfig,
        presetId: String
    ) {
        val d = resources.displayMetrics.density
        val tempColor = thermalAccentFor(snap.batteryTempC)
        val app = application as ArielGamingApp
        val shizukuOk = app.container.shizukuBridge.status.value.isReady

        // Collapsed edge tab live values
        val fpsShort = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "--"
        handleFpsText?.text = fpsShort
        handleTempText?.text = "${"%.0f".format(snap.batteryTempC)}°"
        handleTempText?.setTextColor(tempColor)

        // Rebuild glass drawables ONLY when border color or opacity actually changes (saves RAM/GC!)
        if (tempColor != cachedBorderColor || cfg.opacity != cachedOpacity) {
            cachedBorderColor = tempColor
            cachedOpacity = cfg.opacity
            handleAccentBar?.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 4f * d
                setColor(tempColor)
            }
            handleContainer?.background = createGlassBackground(0.95f, 14f, tempColor)
            bodyCard?.background = createGlassBackground(cfg.opacity, 18f, tempColor)
        }

        if (!isDrawerExpanded && cfg.sidePanelMode) return

        // Header clock & battery
        panelClockBattText?.text = "${clockFmt.format(Date())} • ${snap.batteryPercent}%"

        // Mode pill (cached)
        if (presetId != cachedModeId) {
            cachedModeId = presetId
            val (modeLabel, modeColor) = when (presetId) {
                PerformancePreset.BATTERY_SAVER.id -> "HEMAT" to COLOR_EMERALD
                PerformancePreset.PERFORMANCE.id -> "PERF" to COLOR_AMBER
                PerformancePreset.EXTREME_PERFORMANCE.id -> "EXTREME" to COLOR_CORAL
                else -> "SEIMBANG" to COLOR_CYAN
            }
            panelModePill?.text = modeLabel
            panelModePill?.setTextColor(modeColor)
            panelModePill?.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 50f * d
                setColor(Color.argb(38, Color.red(modeColor), Color.green(modeColor), Color.blue(modeColor)))
                setStroke(1, Color.argb(145, Color.red(modeColor), Color.green(modeColor), Color.blue(modeColor)))
            }
            updateTileState(btnModeSaver, presetId == PerformancePreset.BATTERY_SAVER.id, COLOR_EMERALD, d)
            updateTileState(btnModeBalanced, presetId == PerformancePreset.BALANCED.id, COLOR_CYAN, d)
            updateTileState(btnModePerf, presetId == PerformancePreset.PERFORMANCE.id, COLOR_AMBER, d)
            updateTileState(btnModeExtreme, presetId == PerformancePreset.EXTREME_PERFORMANCE.id, COLOR_CORAL, d)
        }

        if (shizukuOk != cachedShizukuOk) {
            cachedShizukuOk = shizukuOk
            panelBridgeDot?.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (shizukuOk) COLOR_EMERALD else COLOR_AMBER)
            }
        }

        // Progressive thermal warning banner (39°C amber / 42°C red + brightness hint)
        val thermTier = when {
            snap.batteryTempC >= 42f -> 2
            snap.batteryTempC >= 39f -> 1
            else -> 0
        }
        if (thermTier != cachedThermalTier) {
            cachedThermalTier = thermTier
            val strip = thermalBanner
            if (strip != null) {
                when (thermTier) {
                    2 -> {
                        strip.visibility = View.VISIBLE
                        strip.text = "⚠ PANAS ${"%.1f".format(snap.batteryTempC)}°C — Turunkan kecerahan layar!"
                        strip.setTextColor(Color.parseColor("#FFE4E6"))
                        strip.background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = 9f * d
                            setColor(Color.argb(66, 251, 113, 133))
                            setStroke(1, Color.argb(175, 251, 113, 133))
                        }
                    }
                    1 -> {
                        strip.visibility = View.VISIBLE
                        strip.text = "Suhu mulai hangat (${"%.1f".format(snap.batteryTempC)}°C) • Pantau throttling"
                        strip.setTextColor(Color.parseColor("#FEF3C7"))
                        strip.background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = 9f * d
                            setColor(Color.argb(52, 245, 196, 81))
                            setStroke(1, Color.argb(150, 245, 196, 81))
                        }
                    }
                    else -> strip.visibility = View.GONE
                }
            }
        } else if (thermTier == 2) {
            thermalBanner?.text = "⚠ PANAS ${"%.1f".format(snap.batteryTempC)}°C — Turunkan kecerahan layar!"
        } else if (thermTier == 1) {
            thermalBanner?.text = "Suhu mulai hangat (${"%.1f".format(snap.batteryTempC)}°C) • Pantau throttling"
        }

        // Update 3x2 telemetry chips
        val fpsTag = when {
            snap.fpsSourceLabel.startsWith("TS") -> "FPS • TS"
            snap.fpsSourceLabel.startsWith("SF*") -> "FPS • SF*"
            snap.fpsSourceLabel.startsWith("SF") -> "FPS • SF"
            snap.fpsSourceLabel.startsWith("GFX") -> "FPS • GFX"
            snap.fpsSourceLabel == "NO_SHIZUKU" -> "FPS • SHZ?"
            snap.fpsSourceLabel == "NO_GAME" -> "FPS • GAME?"
            else -> "FPS"
        }
        metricFpsLabel?.text = fpsTag
        metricFpsValue?.text = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "N/A"
        metricCpuValue?.text = snap.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A"
        when {
            snap.gpuUsagePercent != null -> {
                metricGpuLabel?.text = "GPU"
                metricGpuValue?.text = "${snap.gpuUsagePercent.toInt()}%"
            }
            snap.gpuClockMhz != null -> {
                metricGpuLabel?.text = "GPU MHz"
                metricGpuValue?.text = "${snap.gpuClockMhz}"
            }
            snap.gpuMemoryMb != null -> {
                metricGpuLabel?.text = "GPU MEM"
                metricGpuValue?.text = "${snap.gpuMemoryMb}M"
            }
            else -> {
                metricGpuLabel?.text = "GPU"
                metricGpuValue?.text = "N/A"
            }
        }
        metricRamValue?.text = "${snap.ramUsagePercent.toInt()}%"
        metricTempValue?.text = "${"%.1f".format(snap.batteryTempC)}°"
        metricTempValue?.setTextColor(tempColor)
        metricPwrValue?.text = snap.powerWatts?.let { "${"%.1f".format(it)}W" } ?: "N/A"

        if (cfg.compactMode) {
            val compactParts = buildList {
                if (cfg.showFps) add("${fpsShort}fps")
                if (cfg.showCpu) add("C:${snap.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "-"}")
                if (cfg.showRam) add("R:${snap.ramUsagePercent.toInt()}%")
                if (cfg.showTemp) add("${"%.0f".format(snap.batteryTempC)}°C")
            }
            compactStatsLine?.text = compactParts.joinToString("  •  ")
        }

        // Update progress bars
        ramBar?.progress = snap.ramUsagePercent.toInt().coerceIn(0, 100)
        val tempNorm = (((snap.batteryTempC - 26f) / 24f) * 100f).toInt().coerceIn(0, 100)
        tempBar?.progress = tempNorm
        tempBar?.progressTintList = ColorStateList.valueOf(tempColor)

        // Cached toggle button highlights
        if (cachedHeadsUp != cfg.headsUpBlocked) {
            cachedHeadsUp = cfg.headsUpBlocked
            updateTileState(btnHeadsUp, cfg.headsUpBlocked, COLOR_CORAL, d)
        }
        if (cachedStab != cfg.imageStabilization) {
            cachedStab = cfg.imageStabilization
            updateTileState(btnStab, cfg.imageStabilization, COLOR_TEAL, d)
        }
        if (cachedDnd != cfg.dndActive) {
            cachedDnd = cfg.dndActive
            updateTileState(btnDnd, cfg.dndActive, COLOR_AMBER, d)
        }

        // Dynamic sparkline (FPS if available, else RAM)
        val series = if (hist.fpsSamples.size >= 2) hist.fpsSamples else hist.ramSamples
        val lineColor = if (hist.fpsSamples.size >= 2) COLOR_CYAN else COLOR_EMERALD
        sparklineView?.setSeries(series, lineColor)
    }

    private fun updateTileState(tile: TextView?, active: Boolean, accent: Int, d: Float) {
        tile ?: return
        tile.background = createTileDrawable(accent, active, d)
        tile.setTextColor(if (active) accent else Color.parseColor("#E3ECFA"))
    }

    private fun thermalAccentFor(tempC: Float): Int = when {
        tempC >= 42f -> COLOR_CORAL
        tempC >= 39f -> COLOR_AMBER
        tempC >= 34f -> COLOR_CYAN
        else -> COLOR_EMERALD
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun buildWindowFlags(touchPassThrough: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (touchPassThrough) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun gravityFor(pos: HudPosition): Int = when (pos) {
        HudPosition.TOP_LEFT -> Gravity.TOP or Gravity.START
        HudPosition.TOP_RIGHT -> Gravity.TOP or Gravity.END
        HudPosition.BOTTOM_LEFT -> Gravity.BOTTOM or Gravity.START
        HudPosition.BOTTOM_RIGHT -> Gravity.BOTTOM or Gravity.END
    }

    private fun createGlassBackground(opacity: Float, cornerDp: Float, accent: Int): GradientDrawable {
        val alphaTop = (opacity.coerceIn(0.25f, 1f) * 244).toInt()
        val alphaBot = (opacity.coerceIn(0.25f, 1f) * 250).toInt()
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb(alphaTop, 11, 34, 58),
                Color.argb(alphaBot, 4, 11, 20)
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerDp * resources.displayMetrics.density
            setStroke(
                (1.1f * resources.displayMetrics.density).toInt().coerceAtLeast(1),
                Color.argb(160, Color.red(accent), Color.green(accent), Color.blue(accent))
            )
        }
    }

    private fun buildNotification() = run {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingHudService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationCompat.Builder(this, ArielGamingApp.CHANNEL_HUD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.hud_notification_title))
            .setContentText(getString(R.string.hud_notification_text))
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.hud_stop_action), stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private class HudSparklineView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private var lineColor: Int = COLOR_CYAN
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2f * density
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val dotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 255, 255)
            strokeWidth = 1f
        }
        private var samples: List<Float> = emptyList()

        fun setSeries(data: List<Float>, color: Int) {
            samples = data
            lineColor = color
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val padX = 5f * density
            val padY = 5f * density
            canvas.drawLine(padX, h * 0.33f, w - padX, h * 0.33f, gridPaint)
            canvas.drawLine(padX, h * 0.66f, w - padX, h * 0.66f, gridPaint)
            if (samples.size < 2) return

            val min = samples.minOrNull() ?: 0f
            val max = (samples.maxOrNull() ?: 100f).coerceAtLeast(min + 1f)
            val drawW = (w - padX * 2).coerceAtLeast(1f)
            val drawH = (h - padY * 2).coerceAtLeast(1f)

            val coords = samples.mapIndexed { idx, value ->
                val x = padX + (idx.toFloat() / (samples.size - 1)) * drawW
                val norm = ((value - min) / (max - min)).coerceIn(0f, 1f)
                val y = padY + (1f - norm) * drawH
                x to y
            }

            val linePath = Path()
            val fillPath = Path()
            linePath.moveTo(coords.first().first, coords.first().second)
            fillPath.moveTo(coords.first().first, h - padY)
            fillPath.lineTo(coords.first().first, coords.first().second)

            for (i in 0 until coords.lastIndex) {
                val (x0, y0) = coords[i]
                val (x1, y1) = coords[i + 1]
                val midX = (x0 + x1) / 2f
                val midY = (y0 + y1) / 2f
                linePath.quadTo(x0, y0, midX, midY)
                fillPath.quadTo(x0, y0, midX, midY)
            }
            val (lx, ly) = coords.last()
            linePath.lineTo(lx, ly)
            fillPath.lineTo(lx, ly)
            fillPath.lineTo(lx, h - padY)
            fillPath.close()

            fillPaint.shader = LinearGradient(
                0f, padY, 0f, h - padY,
                Color.argb(85, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
                Color.argb(0, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(fillPath, fillPaint)

            linePaint.color = lineColor
            canvas.drawPath(linePath, linePaint)

            dotGlowPaint.color = Color.argb(95, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor))
            canvas.drawCircle(lx, ly, 4.5f * density, dotGlowPaint)
            dotGlowPaint.color = lineColor
            canvas.drawCircle(lx, ly, 2.5f * density, dotGlowPaint)
            canvas.drawCircle(lx, ly, 1.1f * density, dotCorePaint)
        }
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_HUD"
        private const val NOTIF_ID = 9201

        private val COLOR_CYAN = Color.parseColor("#1EC8FF")
        private val COLOR_EMERALD = Color.parseColor("#2DD4BF")
        private val COLOR_IRIS = Color.parseColor("#818CF8")
        private val COLOR_AMBER = Color.parseColor("#F5C451")
        private val COLOR_TEAL = Color.parseColor("#22D3EE")
        private val COLOR_CORAL = Color.parseColor("#FB7185")

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingHudService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingHudService::class.java))
        }
    }
}
