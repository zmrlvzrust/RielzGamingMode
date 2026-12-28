package com.example.service

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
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
import kotlinx.coroutines.launch

/**
 * Floating Performance HUD + XArena-style Side Panel Drawer + Non-touchable Game Filter Overlay.
 * Strictly follows Android 14/15 foregroundServiceType="specialUse" and SYSTEM_ALERT_WINDOW rules.
 */
class FloatingHudService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null

    private var rootView: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var handleView: TextView? = null
    private var bodyCard: LinearLayout? = null
    private var panelHeaderText: TextView? = null
    private var panelStatsText: TextView? = null
    private var panelActionsContainer: LinearLayout? = null
    private var sparklineView: HudSparklineView? = null

    private var isDrawerExpanded = false

    private var currentConfig: HudConfig = HudConfig()
    private var currentPreset: String = PerformancePreset.BALANCED.id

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
        val density = resources.displayMetrics.density
        val pad = (8 * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val handle = TextView(this).apply {
            text = "ARIEL\nHUD"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding((7 * density).toInt(), (10 * density).toInt(), (7 * density).toInt(), (10 * density).toInt())
            background = createGlassBackground(0.92f, 14f)
            setOnClickListener {
                isDrawerExpanded = !isDrawerExpanded
                applyConfigToView(currentConfig)
            }
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createGlassBackground(currentConfig.opacity, 14f)
            layoutParams = LinearLayout.LayoutParams(
                (212 * density).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (6 * density).toInt()
            }
        }

        val header = TextView(this).apply {
            text = "ARIEL GAME PANEL"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
        }

        val stats = TextView(this).apply {
            setTextColor(Color.parseColor("#E8F2FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
            setLineSpacing(2.5f * density, 1.0f)
        }

        val sparkline = HudSparklineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (26 * density).toInt()
            ).apply { topMargin = (4 * density).toInt() }
        }

        val actions = buildSidePanelActions(density)

        card.addView(header)
        card.addView(stats)
        card.addView(sparkline)
        card.addView(actions)

        root.addView(handle)
        root.addView(card)

        rootView = root
        handleView = handle
        bodyCard = card
        panelHeaderText = header
        panelStatsText = stats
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
            x = (8 * density).toInt()
            y = (84 * density).toInt()
        }
        params = lp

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

    private fun buildSidePanelActions(density: Float): LinearLayout {
        val app = application as ArielGamingApp
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (6 * density).toInt() }
        }

        // Mode Label + 3 Mode buttons
        box.addView(miniSectionTitle("MODE PERFORMA"))
        val modeRow = horizontalRow()
        modeRow.addView(miniActionButton("Hemat") {
            scope.launch {
                app.container.repository.setActivePreset(PerformancePreset.BATTERY_SAVER.id)
                app.container.repository.setMonitoringIntervalMs(2000L)
                toast("Mode: Penghemat Daya")
            }
        })
        modeRow.addView(miniActionButton("Seimbang") {
            scope.launch {
                app.container.repository.setActivePreset(PerformancePreset.BALANCED.id)
                app.container.repository.setMonitoringIntervalMs(1000L)
                toast("Mode: Seimbang")
            }
        })
        modeRow.addView(miniActionButton("Kinerja") {
            scope.launch {
                app.container.repository.setActivePreset(PerformancePreset.PERFORMANCE.id)
                app.container.repository.setMonitoringIntervalMs(600L)
                toast("Mode: Kinerja")
            }
        })
        box.addView(modeRow)

        // Quick Tools Row
        box.addView(miniSectionTitle("AKSI CEPAT"))
        val toolRow1 = horizontalRow()
        toolRow1.addView(miniActionButton("Bersih RAM") {
            scope.launch {
                val cands = app.container.gamesManager.getRecentBackgroundCandidates(emptySet())
                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                var n = 0
                cands.take(6).forEach { pkg ->
                    val ok = if (app.container.shizukuBridge.status.value.isReady) {
                        app.container.shizukuBridge.forceStopBackgroundApp(pkg).isSuccess
                    } else {
                        runCatching { am.killBackgroundProcesses(pkg) }.isSuccess
                    }
                    if (ok) n++
                }
                toast("Pembersihan Memori: $n app")
            }
        })
        toolRow1.addView(miniActionButton("Boost Net") {
            scope.launch {
                val next = !currentConfig.networkBoostActive
                app.container.repository.updateHudConfig(currentConfig.copy(networkBoostActive = next))
                val ms = if (next) app.container.telemetryMonitor.measureNetworkLatencyMs() else null
                toast(if (next) "Jaringan OK ${ms?.let { "• ${it}ms" } ?: ""}" else "Boost Net OFF")
            }
        })
        box.addView(toolRow1)

        val toolRow2 = horizontalRow()
        toolRow2.addView(miniActionButton("Stabilisasi") {
            scope.launch {
                val next = !currentConfig.imageStabilization
                app.container.repository.updateHudConfig(currentConfig.copy(imageStabilization = next))
                if (next && app.container.shizukuBridge.status.value.isReady) {
                    app.container.optimizationEngine.applyPeakRefreshRate(60f)
                }
                toast(if (next) "Stabilisasi Gambar ON" else "Stabilisasi OFF")
            }
        })
        toolRow2.addView(miniActionButton("DND") {
            scope.launch {
                val next = !currentConfig.dndActive
                val res = app.container.optimizationEngine.setDnd(next)
                if (res.isSuccess) {
                    app.container.repository.updateHudConfig(currentConfig.copy(dndActive = next))
                    toast(if (next) "DND ON" else "DND OFF")
                } else {
                    toast("Hubungkan Shizuku untuk DND")
                }
            }
        })
        box.addView(toolRow2)

        val bottomRow = horizontalRow()
        bottomRow.addView(miniActionButton("Restore") {
            scope.launch {
                if (app.container.shizukuBridge.status.value.isReady) {
                    app.container.optimizationEngine.restoreDisplayDefaults()
                    app.container.optimizationEngine.setDnd(false)
                }
                toast("Restore default dipanggil")
            }
        })
        bottomRow.addView(miniActionButton("Tutup") {
            isDrawerExpanded = false
            applyConfigToView(currentConfig)
        })
        box.addView(bottomRow)

        return box
    }

    private fun miniSectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(Color.parseColor("#8FA6C4"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        setPadding(0, (4 * resources.displayMetrics.density).toInt(), 0, (2 * resources.displayMetrics.density).toInt())
    }

    private fun horizontalRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun miniActionButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
        setTextColor(Color.parseColor("#EBF4FF"))
        minimumHeight = 0
        minimumWidth = 0
        val d = resources.displayMetrics.density
        setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 6f * d
            setColor(Color.argb(190, 20, 32, 48))
            setStroke(1, Color.argb(140, 0, 229, 255))
        }
        layoutParams = LinearLayout.LayoutParams(0, (28 * d).toInt(), 1f).apply {
            marginEnd = (3 * d).toInt()
            bottomMargin = (3 * d).toInt()
        }
        setOnClickListener { onClick() }
    }

    private fun applyConfigToView(cfg: HudConfig) {
        val root = rootView ?: return
        val lp = params ?: return
        val card = bodyCard ?: return
        val showCard = if (cfg.sidePanelMode) isDrawerExpanded else true
        handleView?.visibility = if (cfg.sidePanelMode) View.VISIBLE else View.GONE
        card.visibility = if (showCard) View.VISIBLE else View.GONE
        card.background = createGlassBackground(cfg.opacity, 14f)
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
        val modeLabel = when (presetId) {
            PerformancePreset.BATTERY_SAVER.id -> "Hemat Daya"
            PerformancePreset.PERFORMANCE.id, PerformancePreset.EXTREME_PERFORMANCE.id -> "Kinerja"
            else -> "Seimbang"
        }
        val fpsShort = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "--"
        handleView?.text = "ARIEL\n${fpsShort}fps\n${"%.0f".format(snap.batteryTempC)}°"
        panelHeaderText?.text = "ARIEL • $modeLabel"

        val parts = mutableListOf<String>()
        if (cfg.showFps) {
            val fpsText = snap.measuredAppFps?.let { "${it.toInt()}" } ?: "N/A"
            val low1 = snap.onePercentLowFps?.let { " (1%L:${it.toInt()})" } ?: ""
            parts += "FPS: $fpsText$low1"
        }
        if (cfg.showCpu) {
            parts += "CPU: ${snap.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A"} (${snap.cpuCoreCount}C)"
        }
        if (cfg.showGpu) {
            parts += "GPU: ${snap.gpuUsagePercent?.let { "${it.toInt()}%" } ?: "N/A"}"
        }
        if (cfg.showRam) {
            parts += "RAM: ${"%.1f".format(snap.ramUsedMb / 1024f)}/${"%.0f".format(snap.ramTotalMb / 1024f)}G (${snap.ramUsagePercent.toInt()}%)"
        }
        if (cfg.showTemp) {
            parts += "TMP: ${"%.1f".format(snap.batteryTempC)}°C • ${snap.thermalLevel.label}"
        }
        if (cfg.showPower) {
            parts += "PWR: ${snap.powerWatts?.let { "${"%.1f".format(it)}W*" } ?: "N/A"}"
        }
        if (cfg.networkBoostActive && snap.pingMs != null) {
            parts += "NET: ${snap.pingMs} ms"
        }
        panelStatsText?.text = if (cfg.compactMode) parts.joinToString("  ") else parts.joinToString("\n")
        val graphData = if (hist.ramSamples.size >= 2) hist.ramSamples else hist.tempSamples
        sparklineView?.setSeries(graphData)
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

    private fun createGlassBackground(opacity: Float, cornerDp: Float): GradientDrawable {
        val alpha = (opacity.coerceIn(0.25f, 1f) * 238).toInt()
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerDp * resources.displayMetrics.density
            setColor(Color.argb(alpha, 7, 11, 18))
            setStroke((1f * resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.argb(185, 0, 229, 255))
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
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            strokeWidth = 2f * context.resources.displayMetrics.density
            style = Paint.Style.STROKE
        }
        private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 140, 180, 220)
            strokeWidth = 1f
        }
        private var samples: List<Float> = emptyList()

        fun setSeries(data: List<Float>) {
            samples = data
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            canvas.drawLine(0f, h / 2f, w, h / 2f, gridPaint)
            if (samples.size < 2) return
            val min = samples.minOrNull() ?: 0f
            val max = (samples.maxOrNull() ?: 100f).coerceAtLeast(min + 1f)
            val path = Path()
            samples.forEachIndexed { idx, value ->
                val x = (idx.toFloat() / (samples.size - 1)) * w
                val norm = ((value - min) / (max - min)).coerceIn(0f, 1f)
                val y = h - 2f - norm * (h - 4f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, linePaint)
        }
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_HUD"
        private const val NOTIF_ID = 9201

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
