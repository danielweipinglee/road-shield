package com.roadshield.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.roadshield.app.engine.AlertEvent
import com.roadshield.app.engine.UnitsFormatter
import kotlin.math.abs

/**
 * Lightweight, draggable floating mini-gauge overlay (神盾-style) that sits cleanly
 * over Google Maps / Waze while Road Shield protects in the background.
 * Tap speed pill to reopen Road Shield; tap ✕ to stop protection & close cleanly.
 */
class FloatingGaugeOverlay(
    private val context: Context,
    private val onReopenApp: () -> Unit,
    private val onQuickMarkSpot: () -> Unit,
    private val onStopProtection: () -> Unit,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootView: LinearLayout? = null
    private var speedText: TextView? = null
    private var statusText: TextView? = null
    private var backgroundDrawable: GradientDrawable? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    fun isShowing(): Boolean = rootView != null

    @SuppressLint("ClickableViewAccessibility")
    fun show(speedMps: Double, useMetric: Boolean, activeAlert: AlertEvent?) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (rootView != null) {
                updateOnMain(speedMps, useMetric, activeAlert)
                return@post
            }

            val density = context.resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()

            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#EB0B0F14"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(2), Color.parseColor("#14B8A6"))
            }
            backgroundDrawable = bg

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = bg
                setPadding(dp(14), dp(8), dp(10), dp(8))
            }

            val infoCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }

            val speedTv = TextView(context).apply {
                setTextColor(Color.parseColor("#F8FAFC"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.DEFAULT_BOLD
            }
            val statusTv = TextView(context).apply {
                setTextColor(Color.parseColor("#14B8A6"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                maxLines = 1
            }
            speedText = speedTv
            statusText = statusTv

            infoCol.addView(speedTv)
            infoCol.addView(statusTv)

            val markBtn = TextView(context).apply {
                text = "＋"
                setTextColor(Color.parseColor("#14B8A6"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(4), dp(8), dp(4))
                setOnClickListener { onQuickMarkSpot() }
            }

            val closeBtn = TextView(context).apply {
                text = "✕"
                setTextColor(Color.parseColor("#94A3B8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(dp(8), dp(4), dp(6), dp(4))
                setOnClickListener { onStopProtection() }
            }

            container.addView(infoCol)
            container.addView(markBtn)
            container.addView(closeBtn)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16)
                y = dp(120)
            }
            layoutParams = params

            var initialX = 0
            var initialY = 0
            var touchX = 0f
            var touchY = 0f
            var moved = false

            infoCol.setOnTouchListener { _: View, event: MotionEvent ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()
                        if (abs(dx) > 8 || abs(dy) > 8) moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        rootView?.let { windowManager.updateViewLayout(it, params) }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) onReopenApp()
                        true
                    }
                    else -> false
                }
            }

            rootView = container
            windowManager.addView(container, params)
            updateOnMain(speedMps, useMetric, activeAlert)
        }
    }

    fun update(speedMps: Double, useMetric: Boolean, activeAlert: AlertEvent?) {
        if (rootView == null) return
        mainHandler.post { updateOnMain(speedMps, useMetric, activeAlert) }
    }

    private fun updateOnMain(speedMps: Double, useMetric: Boolean, activeAlert: AlertEvent?) {
        val speedVal = UnitsFormatter.speedValue(speedMps, useMetric)
        val unit = UnitsFormatter.speedUnitLabel(useMetric)
        speedText?.text = "$speedVal $unit"
        val density = context.resources.displayMetrics.density
        if (activeAlert != null) {
            val dist = UnitsFormatter.formatDistance(activeAlert.distanceMeters, useMetric)
            statusText?.text = "ALERT · $dist"
            statusText?.setTextColor(Color.parseColor("#F59E0B"))
            backgroundDrawable?.setStroke((2 * density).toInt(), Color.parseColor("#F59E0B"))
        } else {
            statusText?.text = "Road Shield Active"
            statusText?.setTextColor(Color.parseColor("#14B8A6"))
            backgroundDrawable?.setStroke((2 * density).toInt(), Color.parseColor("#14B8A6"))
        }
    }

    fun hide() {
        mainHandler.post {
            rootView?.let {
                try {
                    windowManager.removeView(it)
                } catch (_: Exception) {
                }
            }
            rootView = null
            speedText = null
            statusText = null
            backgroundDrawable = null
            layoutParams = null
        }
    }
}
