package com.antigravity.chinesechange.core.host

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.core.model.OverlaySkin
import com.antigravity.chinesechange.core.store.ConfigStore
import com.antigravity.chinesechange.plugins.common.MonetPalette
import com.antigravity.chinesechange.plugins.common.MonetPaletteProvider
import com.antigravity.chinesechange.ui.MainActivity
import kotlin.math.abs

class FloatingBallController(
    private val context: Context,
    private val windowManager: WindowManager,
    private val configStore: ConfigStore,
    private val onToggleOverlay: () -> Unit,
    private val onXrayChanged: (Boolean) -> Unit
) {

    private val handler = Handler(Looper.getMainLooper())
    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var ballView: TextView? = null
    private var ballParams: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var attached = false
    private var palette: MonetPalette = MonetPaletteProvider.resolve(context)

    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var isDragging = false
    private var isLongPressing = false
    private var lastTapMs = 0L

    private val dimRunnable = Runnable {
        ballView?.animate()?.alpha(0.42f)?.setDuration(260L)?.start()
    }

    private val longPressRunnable = Runnable {
        if (!isDragging) {
            isLongPressing = true
            ballView?.text = "透视"
            onXrayChanged(true)
        }
    }

    private val singleTapRunnable = Runnable {
        onToggleOverlay()
        refreshBadge()
    }

    fun show() {
        palette = MonetPaletteProvider.resolve(context)
        if (attached) {
            refreshBadge()
            return
        }

        val sizePx = (48 * density).toInt()
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (context.resources.displayMetrics.widthPixels - sizePx - (10 * density).toInt())
            y = (context.resources.displayMetrics.heightPixels * 0.42f).toInt()
        }

        val view = TextView(context).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            paint.isFakeBoldText = true
            elevation = 8f * density
            setOnTouchListener { v, event -> handleTouch(v, event) }
        }

        ballView = view
        ballParams = params
        runCatching {
            windowManager.addView(view, params)
            attached = true
            refreshBadge()
            scheduleDim()
        }
    }

    fun hide() {
        handler.removeCallbacks(dimRunnable)
        handler.removeCallbacks(longPressRunnable)
        handler.removeCallbacks(singleTapRunnable)
        dismissQuickPanel()
        if (attached) {
            runCatching { ballView?.let { windowManager.removeView(it) } }
            attached = false
        }
        ballView = null
        ballParams = null
    }

    fun refreshBadge() {
        val view = ballView ?: return
        val cfg = configStore.config.value
        val active = cfg.overlayEnabled
        view.text = if (isLongPressing) "透视" else if (active) "中" else "EN"
        view.setTextColor(if (active) palette.onPrimary else palette.onSurface)
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (active) palette.primary else palette.surfaceVariant)
            setStroke((1.5f * density).toInt(), withAlpha(palette.outline, 130))
        }
    }

    private fun handleTouch(view: View, event: MotionEvent): Boolean {
        val params = ballParams ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                handler.removeCallbacks(dimRunnable)
                view.animate().alpha(1.0f).setDuration(120L).start()
                downRawX = event.rawX
                downRawY = event.rawY
                startX = params.x
                startY = params.y
                isDragging = false
                isLongPressing = false
                handler.postDelayed(longPressRunnable, 380L)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - downRawX).toInt()
                val dy = (event.rawY - downRawY).toInt()
                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                    handler.removeCallbacks(longPressRunnable)
                }
                if (isDragging && !isLongPressing) {
                    val maxX = (context.resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0)
                    val maxY = (context.resources.displayMetrics.heightPixels - params.height).coerceAtLeast(0)
                    params.x = (startX + dx).coerceIn(0, maxX)
                    params.y = (startY + dy).coerceIn(0, maxY)
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (isLongPressing) {
                    isLongPressing = false
                    onXrayChanged(false)
                    refreshBadge()
                    scheduleDim()
                    return true
                }
                if (isDragging) {
                    snapToEdge(view, params)
                    scheduleDim()
                    return true
                }
                val now = System.currentTimeMillis()
                if (now - lastTapMs < 260L) {
                    handler.removeCallbacks(singleTapRunnable)
                    lastTapMs = 0L
                    toggleQuickPanel()
                } else {
                    lastTapMs = now
                    handler.postDelayed(singleTapRunnable, 270L)
                }
                scheduleDim()
                return true
            }
        }
        return false
    }

    private fun snapToEdge(view: View, params: WindowManager.LayoutParams) {
        val screenW = context.resources.displayMetrics.widthPixels
        val margin = (8 * density).toInt()
        val targetX = if (params.x + params.width / 2 < screenW / 2) {
            margin
        } else {
            (screenW - params.width - margin).coerceAtLeast(0)
        }
        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 200L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                params.x = it.animatedValue as Int
                if (attached) {
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
            }
            start()
        }
    }

    private fun scheduleDim() {
        handler.removeCallbacks(dimRunnable)
        handler.postDelayed(dimRunnable, 3_000L)
    }

    private fun toggleQuickPanel() {
        if (panelView != null) {
            dismissQuickPanel()
            return
        }
        val cfg = configStore.config.value
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (14 * density).toInt()
            setPadding(pad, pad, pad, pad)
            elevation = 12f * density
            background = GradientDrawable().apply {
                cornerRadius = 20f * density
                setColor(withAlpha(palette.surface, 245))
                setStroke((1 * density).toInt(), withAlpha(palette.outline, 150))
            }
        }

        container.addView(TextView(context).apply {
            text = "Antigravity 快捷面板"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            paint.isFakeBoldText = true
            setTextColor(palette.onSurface)
            setPadding(0, 0, 0, (8 * density).toInt())
        })

        fun addAction(label: String, action: () -> Unit) {
            container.addView(TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(palette.onPrimaryContainer)
                val p = (10 * density).toInt()
                setPadding(p, (8 * density).toInt(), p, (8 * density).toInt())
                background = GradientDrawable().apply {
                    cornerRadius = 12f * density
                    setColor(palette.primaryContainer)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (6 * density).toInt() }
                setOnClickListener {
                    action()
                    dismissQuickPanel()
                    ServiceBridge.notifyConfigChanged()
                    refreshBadge()
                }
            })
        }

        addAction(if (cfg.overlayEnabled) "暂停汉化遮罩" else "开启汉化遮罩") {
            onToggleOverlay()
        }
        val nextSkin = OverlaySkin.entries[(cfg.overlaySkin.ordinal + 1) % OverlaySkin.entries.size]
        addAction("切换皮肤：${nextSkin.label}") {
            configStore.updateConfig { it.copy(overlaySkin = nextSkin) }
        }
        val nextEye = EyeCareMode.entries[(cfg.eyeCareMode.ordinal + 1) % EyeCareMode.entries.size]
        addAction("护眼滤镜：${nextEye.label}") {
            configStore.updateConfig { it.copy(eyeCareMode = nextEye) }
        }
        addAction(if (cfg.edgeGlowEnabled) "关闭边缘呼吸流光" else "开启边缘呼吸流光") {
            configStore.updateConfig { it.copy(edgeGlowEnabled = !it.edgeGlowEnabled) }
        }
        addAction(if (cfg.snifferEnabled) "关闭新词嗅探" else "开启新词嗅探") {
            configStore.updateConfig { it.copy(snifferEnabled = !it.snifferEnabled) }
        }
        addAction("打开插件盒主界面") {
            context.startActivity(
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
            )
        }

        val params = WindowManager.LayoutParams(
            (220 * density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        panelView = container
        panelParams = params
        runCatching { windowManager.addView(container, params) }
    }

    private fun dismissQuickPanel() {
        val view = panelView ?: return
        runCatching { windowManager.removeView(view) }
        panelView = null
        panelParams = null
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
