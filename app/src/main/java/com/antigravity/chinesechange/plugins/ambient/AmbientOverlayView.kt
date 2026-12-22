package com.antigravity.chinesechange.plugins.ambient

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import com.antigravity.chinesechange.core.model.AgentState
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.plugins.common.MonetPalette
import com.antigravity.chinesechange.plugins.common.MonetPaletteProvider
import kotlin.math.PI
import kotlin.math.sin

class AmbientOverlayView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val filterPaint = Paint()
    private val rect = RectF()

    private var agentState: AgentState = AgentState.IDLE
    private var edgeGlowEnabled: Boolean = true
    private var eyeCareMode: EyeCareMode = EyeCareMode.NONE
    private var palette: MonetPalette = MonetPaletteProvider.resolve(context)
    private var phase: Float = 0f

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun updateState(
        agentState: AgentState,
        edgeGlowEnabled: Boolean,
        eyeCareMode: EyeCareMode,
        palette: MonetPalette
    ) {
        this.agentState = agentState
        this.edgeGlowEnabled = edgeGlowEnabled
        this.eyeCareMode = eyeCareMode
        this.palette = palette
        updateAnimationState()
        invalidate()
    }

    private fun updateAnimationState() {
        val shouldAnimate = isAttachedToWindow && edgeGlowEnabled && agentState != AgentState.IDLE
        if (shouldAnimate && !animator.isRunning) {
            animator.start()
        } else if (!shouldAnimate && animator.isRunning) {
            animator.cancel()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimationState()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. Eye-care screen filter
        when (eyeCareMode) {
            EyeCareMode.ULTRA_DARK -> {
                filterPaint.color = Color.argb(110, 8, 10, 12)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), filterPaint)
            }
            EyeCareMode.WARM_PAPER -> {
                filterPaint.color = Color.argb(46, 255, 198, 118)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), filterPaint)
            }
            EyeCareMode.NONE -> Unit
        }

        // 2. Rounded-corner edge breathing glow
        if (!edgeGlowEnabled || agentState == AgentState.IDLE) return

        val baseColor = when (agentState) {
            AgentState.WAITING_APPROVAL -> palette.glowApproval
            AgentState.RUNNING -> palette.glowRunning
            AgentState.COMPLETED -> palette.glowCompleted
            AgentState.IDLE -> return
        }

        val pulseSpeed = if (agentState == AgentState.WAITING_APPROVAL) 2.0 else 1.0
        val breath = (0.5 + 0.5 * sin(phase * 2.0 * PI * pulseSpeed)).toFloat()
        val innerAlpha = ((0.35f + 0.50f * breath) * 255).toInt().coerceIn(0, 255)
        val outerAlpha = ((0.12f + 0.24f * breath) * 255).toInt().coerceIn(0, 255)

        val w = width.toFloat()
        val h = height.toFloat()
        val shift = phase * h * 0.45f
        val shader = LinearGradient(
            0f, -shift, w, h - shift,
            intArrayOf(
                withAlpha(baseColor, innerAlpha),
                withAlpha(palette.primary, (innerAlpha * 0.7f).toInt()),
                withAlpha(baseColor, innerAlpha)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.MIRROR
        )

        val cornerRadius = 28f * density
        val outerStroke = 14f * density
        outerGlowPaint.strokeWidth = outerStroke
        outerGlowPaint.color = withAlpha(baseColor, outerAlpha)
        rect.set(outerStroke / 2f, outerStroke / 2f, w - outerStroke / 2f, h - outerStroke / 2f)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, outerGlowPaint)

        val innerStroke = 4.5f * density
        glowPaint.strokeWidth = innerStroke
        glowPaint.shader = shader
        rect.set(innerStroke / 2f, innerStroke / 2f, w - innerStroke / 2f, h - innerStroke / 2f)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glowPaint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
