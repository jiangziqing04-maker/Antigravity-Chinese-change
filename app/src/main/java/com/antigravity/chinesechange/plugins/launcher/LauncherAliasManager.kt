package com.antigravity.chinesechange.plugins.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Icon
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import com.antigravity.chinesechange.core.model.LauncherIconPreset
import java.io.File
import kotlin.math.min

object LauncherAliasManager {

    const val TARGET_PACKAGE = "com.google.android.apps.antigravity"

    fun renderPresetIcon(preset: LauncherIconPreset, sizePx: Int = 256): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sizePx.toFloat()

        // Rounded Monet background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s, s,
                preset.bgTopHex.toInt(),
                preset.bgBottomHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, s, s), s * 0.24f, s * 0.24f, bgPaint)

        // Subtle Monet organic orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.accentHex.toInt()
            alpha = 46
        }
        canvas.drawCircle(s * 0.72f, s * 0.28f, s * 0.32f, orbPaint)

        // Stylized floating 'A' arch
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.glyphHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = s * 0.085f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            moveTo(s * 0.30f, s * 0.73f)
            lineTo(s * 0.50f, s * 0.25f)
            lineTo(s * 0.70f, s * 0.73f)
        }
        canvas.drawPath(path, glyphPaint)

        val arcPath = Path().apply {
            moveTo(s * 0.36f, s * 0.56f)
            quadTo(s * 0.50f, s * 0.49f, s * 0.64f, s * 0.56f)
        }
        glyphPaint.strokeWidth = s * 0.06f
        canvas.drawPath(arcPath, glyphPaint)

        // Spark accent dot
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.accentHex.toInt()
        }
        canvas.drawCircle(s * 0.72f, s * 0.27f, s * 0.06f, sparkPaint)

        return bitmap
    }

    fun loadCustomIconBitmap(customIconPath: String?, sizePx: Int = 256): Bitmap? {
        if (customIconPath.isNullOrBlank()) return null
        val file = File(customIconPath)
        if (!file.exists()) return null
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val side = min(raw.width, raw.height)
            val x = (raw.width - side) / 2
            val y = (raw.height - side) / 2
            val cropped = Bitmap.createBitmap(raw, x, y, side, side)
            Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true)
        }.getOrNull()
    }

    fun pinShortcut(
        context: Context,
        label: String,
        preset: LauncherIconPreset,
        customIconPath: String?
    ): Result<Unit> {
        val manager = context.getSystemService(ShortcutManager::class.java)
            ?: return Result.failure(IllegalStateException("当前系统不支持 ShortcutManager"))

        if (!manager.isRequestPinShortcutSupported) {
            return Result.failure(IllegalStateException("当前桌面不支持固定快捷方式"))
        }

        val bitmap = loadCustomIconBitmap(customIconPath) ?: renderPresetIcon(preset)
        val launchIntent = Intent(context, ProxyLaunchActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val safeLabel = label.trim().ifBlank { "Antigravity" }
        val shortcutId = "ag_proxy_${preset.id}_${safeLabel.hashCode()}"
        val info = ShortcutInfo.Builder(context, shortcutId)
            .setShortLabel(safeLabel)
            .setLongLabel(safeLabel)
            .setIcon(Icon.createWithBitmap(bitmap))
            .setIntent(launchIntent)
            .build()

        val accepted = manager.requestPinShortcut(info, null)
        return if (accepted) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("桌面拒绝了固定快捷方式请求"))
        }
    }

    fun isTargetAppInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(TARGET_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun launchTargetApp(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(TARGET_PACKAGE) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
