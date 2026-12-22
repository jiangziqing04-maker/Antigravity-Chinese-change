package com.antigravity.chinesechange.plugins.l10n

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import com.antigravity.chinesechange.core.model.OverlaySkin
import com.antigravity.chinesechange.core.model.TranslationTarget
import com.antigravity.chinesechange.plugins.common.MonetPalette
import com.antigravity.chinesechange.plugins.common.MonetPaletteProvider
import java.io.File
import kotlin.math.max
import kotlin.math.min

class TranslationOverlayView(context: Context) : View(context) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val screenOffset = IntArray(2)

    private var targets: List<TranslationTarget> = emptyList()
    private var skin: OverlaySkin = OverlaySkin.MONET_MIST
    private var opacity: Float = 0.94f
    private var palette: MonetPalette = MonetPaletteProvider.resolve(context)
    private var loadedFontPath: String? = null
    private var customTypeface: Typeface? = null

    private val density = context.resources.displayMetrics.density

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun updateStyle(
        skin: OverlaySkin,
        opacity: Float,
        customFontPath: String?,
        palette: MonetPalette
    ) {
        this.skin = skin
        this.opacity = opacity.coerceIn(0.45f, 1.0f)
        this.palette = palette
        if (customFontPath != loadedFontPath) {
            loadedFontPath = customFontPath
            customTypeface = customFontPath?.let { path ->
                val f = File(path)
                if (f.exists()) runCatching { Typeface.createFromFile(f) }.getOrNull() else null
            }
        }
        invalidate()
    }

    fun submitTargets(newTargets: List<TranslationTarget>) {
        targets = newTargets
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (targets.isEmpty()) return

        getLocationOnScreen(screenOffset)
        val ox = screenOffset[0]
        val oy = screenOffset[1]
        val alphaInt = (opacity * 255).toInt().coerceIn(80, 255)
        val typeface = customTypeface ?: Typeface.DEFAULT
        textPaint.typeface = typeface
        badgeTextPaint.typeface = typeface

        for (target in targets) {
            val l = (target.left - ox).toFloat()
            val t = (target.top - oy).toFloat()
            val r = (target.right - ox).toFloat()
            val b = (target.bottom - oy).toFloat()
            if (r - l < 8f || b - t < 8f) continue
            if (b < 0f || t > height || r < 0f || l > width) continue

            val padH = if (skin == OverlaySkin.NATIVE_SEAMLESS) 2f * density else 5f * density
            val padV = if (skin == OverlaySkin.NATIVE_SEAMLESS) 1f * density else 2f * density
            rect.set(
                (l - padH).coerceAtLeast(0f),
                (t - padV).coerceAtLeast(0f),
                (r + padH).coerceAtMost(width.toFloat()),
                (b + padV).coerceAtMost(height.toFloat())
            )

            val corner = when (skin) {
                OverlaySkin.MONET_MIST -> min(12f * density, rect.height() * 0.42f)
                OverlaySkin.NATIVE_SEAMLESS -> 4f * density
                OverlaySkin.BILINGUAL_BADGE -> 8f * density
            }

            when (skin) {
                OverlaySkin.MONET_MIST -> {
                    bgPaint.color = withAlpha(palette.primaryContainer, (alphaInt * 0.96f).toInt())
                    canvas.drawRoundRect(rect, corner, corner, bgPaint)
                    borderPaint.strokeWidth = 1f * density
                    borderPaint.color = withAlpha(palette.primary, (alphaInt * 0.30f).toInt())
                    canvas.drawRoundRect(rect, corner, corner, borderPaint)
                    textPaint.color = palette.onPrimaryContainer
                }
                OverlaySkin.NATIVE_SEAMLESS -> {
                    bgPaint.color = withAlpha(palette.surface, alphaInt)
                    canvas.drawRoundRect(rect, corner, corner, bgPaint)
                    textPaint.color = palette.onSurface
                }
                OverlaySkin.BILINGUAL_BADGE -> {
                    bgPaint.color = withAlpha(palette.surfaceVariant, alphaInt)
                    canvas.drawRoundRect(rect, corner, corner, bgPaint)
                    borderPaint.strokeWidth = 1f * density
                    borderPaint.color = withAlpha(palette.outline, (alphaInt * 0.55f).toInt())
                    canvas.drawRoundRect(rect, corner, corner, borderPaint)
                    textPaint.color = palette.onSurface
                }
            }

            val availW = max(16f, rect.width() - padH * 1.6f)
            val availH = max(12f, rect.height())
            val maxTextPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                target.textSizeSp.coerceIn(10f, 22f),
                resources.displayMetrics
            )
            var sizePx = min(maxTextPx, if (skin == OverlaySkin.BILINGUAL_BADGE) availH * 0.56f else availH * 0.68f)
            sizePx = sizePx.coerceAtLeast(9f * density)
            textPaint.textSize = sizePx

            // Auto-shrink slightly to avoid clipping short UI labels
            val measured = textPaint.measureText(target.translatedText)
            if (measured > availW) {
                val scale = (availW / measured).coerceIn(0.72f, 1.0f)
                textPaint.textSize = (sizePx * scale).coerceAtLeast(8.5f * density)
            }

            val fitted = TextUtils.ellipsize(
                target.translatedText,
                textPaint,
                availW,
                TextUtils.TruncateAt.END
            ).toString()

            val fm = textPaint.fontMetrics
            if (skin == OverlaySkin.BILINGUAL_BADGE && availH >= 22f * density) {
                val mainY = rect.top + availH * 0.50f - (fm.ascent + fm.descent) * 0.35f
                canvas.drawText(fitted, rect.left + padH * 0.8f, mainY, textPaint)

                badgeTextPaint.color = withAlpha(palette.primary, 200)
                badgeTextPaint.textSize = max(7f * density, textPaint.textSize * 0.60f)
                val origFitted = TextUtils.ellipsize(
                    target.originalText,
                    badgeTextPaint,
                    availW,
                    TextUtils.TruncateAt.END
                ).toString()
                canvas.drawText(
                    origFitted,
                    rect.left + padH * 0.8f,
                    rect.bottom - 3f * density,
                    badgeTextPaint
                )
            } else {
                val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
                canvas.drawText(fitted, rect.left + padH * 0.8f, baseline, textPaint)
            }
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
