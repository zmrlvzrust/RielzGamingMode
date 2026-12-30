package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen ultra-dim black touch-lock overlay for AFK auto-farm gaming sessions.
 * Uses per-window screenBrightness = 0.01f (zero extra permissions; restores automatically on close).
 * Unlock via double-tap anywhere OR holding the "Buka Kunci" pill briefly.
 */
class AfkDimOverlayController(
    private val context: Context,
    private val windowManager: WindowManager
) {
    private var rootView: FrameLayout? = null
    private var infoStack: LinearLayout? = null
    private var clockText: TextView? = null
    private var statsText: TextView? = null
    private var hintText: TextView? = null
    private var isShowing = false

    private var lastTapMs = 0L
    private var shiftIndex = 0
    private val handler = Handler(Looper.getMainLooper())
    private val clockFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var lastBatteryPct: Int = 0
    private var lastTempC: Float = 0f

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isShowing) return
            updateClockAndBurnInShift()
            handler.postDelayed(this, 15_000L)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show(batteryPct: Int, tempC: Float) {
        if (isShowing) {
            updateStats(batteryPct, tempC)
            return
        }
        lastBatteryPct = batteryPct
        lastTempC = tempC
        val d = context.resources.displayMetrics.density

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#F5000000"))
            isClickable = true
            isFocusable = true
        }

        val stack = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
        }

        val badge = TextView(context).apply {
            text = "AFK • LAYAR GELAP"
            setTextColor(Color.parseColor("#7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.16f
            setPadding((14 * d).toInt(), (6 * d).toInt(), (14 * d).toInt(), (6 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 50f * d
                setColor(Color.argb(28, 30, 200, 255))
                setStroke(1, Color.argb(85, 30, 200, 255))
            }
        }

        val clock = TextView(context).apply {
            text = clockFmt.format(Date())
            setTextColor(Color.argb(145, 226, 240, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (14 * d).toInt() }
        }

        val stats = TextView(context).apply {
            text = formatStats(batteryPct, tempC)
            setTextColor(Color.argb(120, 148, 178, 210))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (6 * d).toInt() }
        }

        val unlockBtn = TextView(context).apply {
            text = "KETUK 2× / TAHAN UNTUK BUKA"
            setTextColor(Color.argb(150, 226, 240, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            minHeight = (48 * d).toInt()
            setPadding((22 * d).toInt(), (12 * d).toInt(), (22 * d).toInt(), (12 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 50f * d
                setColor(Color.argb(26, 255, 255, 255))
                setStroke(1, Color.argb(72, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (26 * d).toInt() }
        }

        val hint = TextView(context).apply {
            text = "Sentuhan game terkunci • Hemat daya & suhu layar"
            setTextColor(Color.argb(85, 148, 178, 210))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (12 * d).toInt() }
        }

        stack.addView(badge)
        stack.addView(clock)
        stack.addView(stats)
        stack.addView(unlockBtn)
        stack.addView(hint)

        val stackLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        )
        root.addView(stack, stackLp)

        // Double-tap anywhere on screen to unlock safely
        root.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val now = System.currentTimeMillis()
                if (now - lastTapMs in 80L..420L) {
                    lastTapMs = 0L
                    hide()
                } else {
                    lastTapMs = now
                    hint.text = "Ketuk sekali lagi untuk membuka layar"
                    handler.postDelayed({
                        if (isShowing) {
                            hint.text = "Sentuhan game terkunci • Hemat daya & suhu layar"
                        }
                    }, 900L)
                }
            }
            true
        }

        // Also support long-press or double-tap on the pill button
        var holdTriggered = false
        val holdUnlock = Runnable {
            holdTriggered = true
            hide()
        }
        unlockBtn.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    holdTriggered = false
                    hint.text = "Tahan sebentar untuk membuka..."
                    handler.postDelayed(holdUnlock, 650L)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(holdUnlock)
                    if (!holdTriggered) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs in 80L..450L) {
                            lastTapMs = 0L
                            hide()
                        } else {
                            lastTapMs = now
                            hint.text = "Ketuk 1× lagi atau tahan tombol"
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdUnlock)
                    true
                }
                else -> true
            }
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            screenBrightness = 0.01f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            windowManager.addView(root, lp)
            rootView = root
            infoStack = stack
            clockText = clock
            statsText = stats
            hintText = hint
            isShowing = true
            handler.removeCallbacks(tickRunnable)
            handler.postDelayed(tickRunnable, 15_000L)
        } catch (_: Throwable) {
            isShowing = false
        }
    }

    fun updateStats(batteryPct: Int, tempC: Float) {
        lastBatteryPct = batteryPct
        lastTempC = tempC
        if (!isShowing) return
        statsText?.text = formatStats(batteryPct, tempC)
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        if (!isShowing) return
        isShowing = false
        try {
            rootView?.let { windowManager.removeView(it) }
        } catch (_: Throwable) {
        }
        rootView = null
        infoStack = null
        clockText = null
        statsText = null
        hintText = null
    }

    fun isActive(): Boolean = isShowing

    private fun updateClockAndBurnInShift() {
        clockText?.text = clockFmt.format(Date())
        statsText?.text = formatStats(lastBatteryPct, lastTempC)
        // Subtle OLED burn-in protection shift
        shiftIndex = (shiftIndex + 1) % 5
        val d = context.resources.displayMetrics.density
        val offsets = arrayOf(
            0f to 0f,
            0f to -14f * d,
            8f * d to 12f * d,
            -8f * d to -8f * d,
            0f to 16f * d
        )
        val (ox, oy) = offsets[shiftIndex]
        infoStack?.translationX = ox
        infoStack?.translationY = oy
    }

    private fun formatStats(batteryPct: Int, tempC: Float): String {
        val tempLabel = if (tempC > 0f) "${"%.1f".format(tempC)}°C" else "--°C"
        return "Baterai $batteryPct%  •  Suhu $tempLabel"
    }
}
