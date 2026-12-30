package com.example.service

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.content.res.ColorStateList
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
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.ArielGamingApp
import com.example.MainActivity
import com.example.R
import com.example.core.optimization.PerformancePreset
import com.example.core.telemetry.TelemetryHistory
import com.example.core.telemetry.TelemetrySnapshot
import com.example.data.prefs.HudConfig
import com.example.data.prefs.HudPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Flagship Esports Floating Performance HUD & Side-Panel Cockpit Overlay.
 * Lightweight native Android Views with dynamic thermal accents, smooth gradient sparkline,
 * live RAM/Temp progress bars, and luxury obsidian-glass quick controls.
 */
class FloatingHudService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null

    private var rootView: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    // Collapsed Floating Capsule
    private var handleContainer: LinearLayout? = null
    private var handleAccentBar: View? = null
    private var handleFpsText: TextView? = null
    private var handleTempText: TextView? = null

    // Expanded Glass Side-Panel Card
    private var bodyCard: LinearLayout? = null
    private var panelModePill: TextView? = null
    private var panelBridgeDot: View? = null
    private var metricFpsValue: TextView? = null
    private var metricCpuValue: TextView? = null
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

    // Mode & toggle action tiles for live active highlighting
    private var btnModeSaver: TextView? = null
    private var btnModeBalanced: TextView? = null
    private var btnModePerf: TextView? = null
    private var btnModeExtreme: TextView? = null
    private var btnNetBoost: TextView? = null
    private var btnStab: TextView? = null
    private var btnDnd: TextView? = null

    private var isDrawerExpanded = false
    private var currentConfig: HudConfig = HudConfig()
    private var currentPreset: String = PerformancePreset.BALANCED.id
    private var currentAccentColor: Int = COLOR_CYAN

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        startForeground(NOTIF_ID, buildNotification())
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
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

        // --- 1. Luxury Collapsed Capsule Handle ---
        val handle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
            background = createGlassBackground(0.94f, 16f, currentAccentColor)
        }
        val accentBar = View(this).apply {
            layoutParams = LinearLayout.LayoutParams((3 * d).toInt(), (34 * d).toInt()).apply {
                marginEnd = (7 * d).toInt()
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
            text = "ARIEL"
            setTextColor(Color.parseColor("#8FA3BF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        val handleFps = TextView(this).apply {
            text = "--"
            setTextColor(Color.parseColor("#F5F8FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            includeFontPadding = false
        }
        val handleTemp = TextView(this).apply {
            text = "36°C"
            setTextColor(currentAccentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        handleTextCol.addView(handleBrand)
        handleTextCol.addView(handleFps)
        handleTextCol.addView(handleTemp)
        handle.addView(accentBar)
        handle.addView(handleTextCol)

        // --- 2. Expanded Esports Glass Cockpit Card ---
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((11 * d).toInt(), (10 * d).toInt(), (11 * d).toInt(), (10 * d).toInt())
            background = createGlassBackground(currentConfig.opacity, 18f, currentAccentColor)
            layoutParams = LinearLayout.LayoutParams(
                (238 * d).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (7 * d).toInt()
            }
        }

        // Top Header Bar
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (7 * d).toInt() }
        }
        val brandDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams((7 * d).toInt(), (7 * d).toInt()).apply {
                marginEnd = (6 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_CYAN)
            }
        }
        val headerTitle = TextView(this).apply {
            text = "ARIEL COCKPIT"
            setTextColor(Color.parseColor("#F2F6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.08f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val modePill = TextView(this).apply {
            text = "SEIMBANG"
            setTextColor(COLOR_CYAN)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 7f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding((7 * d).toInt(), (2 * d).toInt(), (7 * d).toInt(), (2 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 50f * d
                setColor(Color.argb(38, 88, 180, 255))
                setStroke(1, Color.argb(120, 88, 180, 255))
            }
        }
        headerRow.addView(brandDot)
        headerRow.addView(headerTitle)
        headerRow.addView(modePill)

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
        val (tileFps, valFps) = createMetricChip("FPS", "--", COLOR_CYAN, d)
        val (tileCpu, valCpu) = createMetricChip("CPU", "--", COLOR_IRIS, d)
        val (tileGpu, valGpu) = createMetricChip("GPU", "--", COLOR_TEAL, d)
        rowA.addView(tileFps)
        rowA.addView(tileCpu)
        rowA.addView(tileGpu)

        val rowB = horizontalRow()
        val (tileRam, valRam) = createMetricChip("RAM", "--", COLOR_EMERALD, d)
        val (tileTemp, valTemp) = createMetricChip("TEMP", "--", COLOR_AMBER, d)
        val (tilePwr, valPwr) = createMetricChip("PWR", "--", COLOR_CORAL, d)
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
            ).apply { topMargin = (3 * d).toInt() }
        }
        val ramProgress = createSleekBar(COLOR_EMERALD, d)
        val tempProgress = createSleekBar(COLOR_AMBER, d)
        barsBox.addView(ramProgress)
        barsBox.addView(tempProgress)

        // Upgraded Gradient Sparkline Graph
        val sparkline = HudSparklineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (34 * d).toInt()
            ).apply {
                topMargin = (5 * d).toInt()
                bottomMargin = (2 * d).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * d
                setColor(Color.argb(120, 4, 8, 14))
                setStroke(1, Color.argb(28, 255, 255, 255))
            }
        }

        // Modern Quick Controls Drawer
        val actions = buildSidePanelActions(d)

        card.addView(headerRow)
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
        bodyCard = card
        panelModePill = modePill
        panelBridgeDot = brandDot
        metricFpsValue = valFps
        metricCpuValue = valCpu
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
            x = (8 * d).toInt()
            y = (84 * d).toInt()
        }
        params = lp

        // Smooth drag + tap toggle on the capsule handle
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        handle.setOnTouchListener { _, event ->
            if (currentConfig.touchPassThrough) return@setOnTouchListener false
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
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    val isRight = (lp.gravity and Gravity.END) == Gravity.END
                    val isBottom = (lp.gravity and Gravity.BOTTOM) == Gravity.BOTTOM
                    lp.x = initialX + if (isRight) -dx else dx
                    lp.y = initialY + if (isBottom) -dy else dy
                    try {
                        windowManager?.updateViewLayout(root, lp)
                    } catch (_: Throwable) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isDrawerExpanded = !isDrawerExpanded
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

    private fun createMetricChip(label: String, value: String, accent: Int, d: Float): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((4 * d).toInt(), (5 * d).toInt(), (4 * d).toInt(), (5 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * d
                setColor(Color.argb(145, 16, 24, 38))
                setStroke(1, Color.argb(26, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (4 * d).toInt()
                bottomMargin = (4 * d).toInt()
            }
        }
        val lbl = TextView(this).apply {
            text = label
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 6.8f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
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
        return box to valView
    }

    private fun createSleekBar(color: Int, d: Float): ProgressBar =
        ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = ColorStateList.valueOf(color)
            progressBackgroundTintList = ColorStateList.valueOf(Color.argb(45, 255, 255, 255))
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
            ).apply { topMargin = (5 * d).toInt() }
        }

        // Hairline divider
        box.addView(View(this).apply {
            setBackgroundColor(Color.argb(24, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            ).apply { bottomMargin = (5 * d).toInt() }
        })

        // Performance Mode Segmented Strip (all 4 presets synced to PerformancePreset)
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

        // Quick Actions Grid
        box.addView(miniSectionTitle("AKSI CEPAT", d))
        val toolRow1 = horizontalRow()
        toolRow1.addView(actionTile("Bersih RAM", COLOR_EMERALD, d) {
            scope.launch {
                val selGamePkg = app.container.repository.settings.firstOrNull()?.selectedGamePackage
                val shizukuReady = app.container.shizukuBridge.status.value.isReady
                val liveFgShizuku = if (shizukuReady) app.container.shizukuBridge.getForegroundPackage() else null
                val liveFgStats = app.container.gamesManager.detectForegroundPackage()
                val mandatoryWhitelist = buildSet {
                    addAll(app.container.gamesManager.getDynamicCriticalPackages(selGamePkg))
                    if (!selGamePkg.isNullOrBlank()) add(selGamePkg)
                    if (!liveFgShizuku.isNullOrBlank()) add(liveFgShizuku)
                    if (!liveFgStats.isNullOrBlank()) add(liveFgStats)
                }
                val cands = if (shizukuReady) {
                    app.container.shizukuBridge.trimAppCaches()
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
        val netBtn = actionTile("Cek Ping", COLOR_TEAL, d) {
            scope.launch {
                val ms = app.container.telemetryMonitor.measureNetworkLatencyMs()
                toast(
                    if (ms != null) "Ping TCP: ${ms} ms (8.8.8.8)"
                    else "Cek ping gagal"
                )
            }
        }
        btnNetBoost = netBtn
        toolRow1.addView(netBtn)
        box.addView(toolRow1)

        val toolRow2 = horizontalRow()
        val stabBtn = actionTile("60Hz", COLOR_IRIS, d) {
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
        btnStab = stabBtn
        btnDnd = dndBtn
        toolRow2.addView(stabBtn)
        toolRow2.addView(dndBtn)
        box.addView(toolRow2)

        val bottomRow = horizontalRow()
        bottomRow.addView(actionTile("Restore", COLOR_CYAN, d) {
            scope.launch {
                if (app.container.shizukuBridge.status.value.isReady) {
                    app.container.optimizationEngine.restoreDisplayDefaults()
                    app.container.optimizationEngine.setDnd(false)
                }
                toast("Restore default dipanggil")
            }
        })
        bottomRow.addView(actionTile("Tutup ×", Color.parseColor("#9AA9C2"), d) {
            isDrawerExpanded = false
            applyConfigToView(currentConfig)
        })
        box.addView(bottomRow)

        return box
    }

    private fun miniSectionTitle(text: String, d: Float): TextView = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#7D8FA9"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 7f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        letterSpacing = 0.12f
        setPadding(0, (3 * d).toInt(), 0, (3 * d).toInt())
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
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.parseColor("#EBF3FF"))
            isClickable = true
            isFocusable = true
            background = createTileDrawable(accent, active = false, d = d)
            layoutParams = LinearLayout.LayoutParams(0, (29 * d).toInt(), 1f).apply {
                marginEnd = (4 * d).toInt()
                bottomMargin = (4 * d).toInt()
            }
            setOnClickListener { onClick() }
        }

    private fun createTileDrawable(accent: Int, active: Boolean, d: Float): RippleDrawable {
        val fill = if (active) {
            Color.argb(66, Color.red(accent), Color.green(accent), Color.blue(accent))
        } else {
            Color.argb(175, 18, 26, 40)
        }
        val stroke = if (active) {
            Color.argb(220, Color.red(accent), Color.green(accent), Color.blue(accent))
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
            ColorStateList.valueOf(Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent))),
            base,
            null
        )
    }

    private fun applyConfigToView(cfg: HudConfig) {
        val root = rootView ?: return
        val lp = params ?: return
        val card = bodyCard ?: return
        val showCard = if (cfg.sidePanelMode) isDrawerExpanded else true
        handleContainer?.visibility = if (cfg.sidePanelMode) View.VISIBLE else View.GONE
        card.visibility = if (showCard) View.VISIBLE else View.GONE
        card.background = createGlassBackground(cfg.opacity, 18f, currentAccentColor)
        handleContainer?.background = createGlassBackground(0.94f, 16f, currentAccentColor)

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

        // Collapsed capsule live values + thermal rim
        val fpsShort = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "--"
        handleFpsText?.text = fpsShort
        handleTempText?.text = "${"%.0f".format(snap.batteryTempC)}°C"
        handleTempText?.setTextColor(tempColor)
        handleAccentBar?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 4f * d
            setColor(tempColor)
        }
        handleContainer?.background = createGlassBackground(0.94f, 16f, tempColor)
        bodyCard?.background = createGlassBackground(cfg.opacity, 18f, tempColor)

        // Header mode & bridge dot
        val modeLabel = when (presetId) {
            PerformancePreset.BATTERY_SAVER.id -> "HEMAT"
            PerformancePreset.PERFORMANCE.id -> "PERF"
            PerformancePreset.EXTREME_PERFORMANCE.id -> "EXTREME"
            else -> "SEIMBANG"
        }
        val modeColor = when (presetId) {
            PerformancePreset.BATTERY_SAVER.id -> COLOR_EMERALD
            PerformancePreset.PERFORMANCE.id -> COLOR_AMBER
            PerformancePreset.EXTREME_PERFORMANCE.id -> COLOR_CORAL
            else -> COLOR_CYAN
        }
        panelModePill?.text = modeLabel
        panelModePill?.setTextColor(modeColor)
        panelModePill?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 50f * d
            setColor(Color.argb(38, Color.red(modeColor), Color.green(modeColor), Color.blue(modeColor)))
            setStroke(1, Color.argb(145, Color.red(modeColor), Color.green(modeColor), Color.blue(modeColor)))
        }
        panelBridgeDot?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (shizukuOk) COLOR_EMERALD else COLOR_AMBER)
        }

        // Update 3x2 luxury telemetry chips
        val fpsTag = when {
            snap.fpsSourceLabel.startsWith("SF") -> "FPS • SF"
            snap.fpsSourceLabel.startsWith("GFX") -> "FPS • GFX"
            else -> "FPS"
        }
        (metricTileFps?.getChildAt(0) as? TextView)?.text = fpsTag
        metricFpsValue?.text = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "N/A"
        metricCpuValue?.text = snap.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A"
        val gpuLabelView = metricTileGpu?.getChildAt(0) as? TextView
        when {
            snap.gpuUsagePercent != null -> {
                gpuLabelView?.text = "GPU"
                metricGpuValue?.text = "${snap.gpuUsagePercent.toInt()}%"
            }
            snap.gpuClockMhz != null -> {
                gpuLabelView?.text = "GPU MHz"
                metricGpuValue?.text = "${snap.gpuClockMhz}"
            }
            snap.gpuMemoryMb != null -> {
                gpuLabelView?.text = "GPU MEM"
                metricGpuValue?.text = "${snap.gpuMemoryMb}M"
            }
            else -> {
                gpuLabelView?.text = "GPU"
                metricGpuValue?.text = "N/A"
            }
        }
        metricRamValue?.text = "${snap.ramUsagePercent.toInt()}%"
        metricTempValue?.text = "${"%.1f".format(snap.batteryTempC)}°"
        metricTempValue?.setTextColor(tempColor)
        metricPwrValue?.text = snap.powerWatts?.let { "${"%.1f".format(it)}W" } ?: "N/A"

        // Update compact line
        if (cfg.compactMode) {
            val compactParts = buildList {
                if (cfg.showFps) add("${fpsShort}fps")
                if (cfg.showCpu) add("C:${snap.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "-"}")
                if (cfg.showRam) add("R:${snap.ramUsagePercent.toInt()}%")
                if (cfg.showTemp) add("${"%.0f".format(snap.batteryTempC)}°C")
            }
            compactStatsLine?.text = compactParts.joinToString("  •  ")
        }

        // Update live gradient progress bars
        ramBar?.progress = snap.ramUsagePercent.toInt().coerceIn(0, 100)
        val tempNorm = (((snap.batteryTempC - 26f) / 24f) * 100f).toInt().coerceIn(0, 100)
        tempBar?.progress = tempNorm
        tempBar?.progressTintList = ColorStateList.valueOf(tempColor)

        // Highlight active mode & toggles
        updateTileState(btnModeSaver, presetId == PerformancePreset.BATTERY_SAVER.id, COLOR_EMERALD, d)
        updateTileState(btnModeBalanced, presetId == PerformancePreset.BALANCED.id, COLOR_CYAN, d)
        updateTileState(btnModePerf, presetId == PerformancePreset.PERFORMANCE.id, COLOR_AMBER, d)
        updateTileState(btnModeExtreme, presetId == PerformancePreset.EXTREME_PERFORMANCE.id, COLOR_CORAL, d)
        updateTileState(btnNetBoost, false, COLOR_TEAL, d)
        updateTileState(btnStab, cfg.imageStabilization, COLOR_IRIS, d)
        updateTileState(btnDnd, cfg.dndActive, COLOR_AMBER, d)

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
        tempC >= 43f -> COLOR_CORAL
        tempC >= 39.5f -> COLOR_AMBER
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
        val alphaTop = (opacity.coerceIn(0.25f, 1f) * 242).toInt()
        val alphaBot = (opacity.coerceIn(0.25f, 1f) * 248).toInt()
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
                Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent))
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
