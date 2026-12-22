package com.antigravity.chinesechange.plugins.common

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build

data class MonetPalette(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val glowRunning: Int,
    val glowApproval: Int,
    val glowCompleted: Int,
    val isDark: Boolean
)

object MonetPaletteProvider {

    fun resolve(context: Context): MonetPalette {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching {
                val primary = context.getColor(
                    if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
                )
                val onPrimary = context.getColor(
                    if (isDark) android.R.color.system_accent1_800 else android.R.color.system_accent1_0
                )
                val primaryContainer = context.getColor(
                    if (isDark) android.R.color.system_accent1_700 else android.R.color.system_accent1_100
                )
                val onPrimaryContainer = context.getColor(
                    if (isDark) android.R.color.system_accent1_100 else android.R.color.system_accent1_900
                )
                val surface = context.getColor(
                    if (isDark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_10
                )
                val surfaceVariant = context.getColor(
                    if (isDark) android.R.color.system_neutral2_800 else android.R.color.system_neutral2_100
                )
                val onSurface = context.getColor(
                    if (isDark) android.R.color.system_neutral1_100 else android.R.color.system_neutral1_900
                )
                val onSurfaceVariant = context.getColor(
                    if (isDark) android.R.color.system_neutral2_200 else android.R.color.system_neutral2_700
                )
                val outline = context.getColor(
                    if (isDark) android.R.color.system_neutral2_500 else android.R.color.system_neutral2_300
                )
                val glowRunning = context.getColor(android.R.color.system_accent2_400)
                MonetPalette(
                    primary = primary,
                    onPrimary = onPrimary,
                    primaryContainer = primaryContainer,
                    onPrimaryContainer = onPrimaryContainer,
                    surface = surface,
                    surfaceVariant = surfaceVariant,
                    onSurface = onSurface,
                    onSurfaceVariant = onSurfaceVariant,
                    outline = outline,
                    glowRunning = glowRunning,
                    glowApproval = Color.parseColor("#F2A93B"),
                    glowCompleted = Color.parseColor("#3FB88B"),
                    isDark = isDark
                )
            }.getOrElse { morningMistFallback(isDark) }
        }

        return morningMistFallback(isDark)
    }

    /** Morning Mist Green (莫奈晨雾绿) fallback for Android 10–11. */
    fun morningMistFallback(isDark: Boolean): MonetPalette {
        return if (isDark) {
            MonetPalette(
                primary = Color.parseColor("#8CCCB3"),
                onPrimary = Color.parseColor("#0F3629"),
                primaryContainer = Color.parseColor("#234F3F"),
                onPrimaryContainer = Color.parseColor("#D4EFE3"),
                surface = Color.parseColor("#131A17"),
                surfaceVariant = Color.parseColor("#202B26"),
                onSurface = Color.parseColor("#E1ECE7"),
                onSurfaceVariant = Color.parseColor("#B4C6BD"),
                outline = Color.parseColor("#546B60"),
                glowRunning = Color.parseColor("#6AC7B5"),
                glowApproval = Color.parseColor("#F4B34C"),
                glowCompleted = Color.parseColor("#4FCE97"),
                isDark = true
            )
        } else {
            MonetPalette(
                primary = Color.parseColor("#2E6B57"),
                onPrimary = Color.parseColor("#FFFFFF"),
                primaryContainer = Color.parseColor("#CBE8DB"),
                onPrimaryContainer = Color.parseColor("#103326"),
                surface = Color.parseColor("#F3F8F5"),
                surfaceVariant = Color.parseColor("#E2ECE6"),
                onSurface = Color.parseColor("#19241F"),
                onSurfaceVariant = Color.parseColor("#44574E"),
                outline = Color.parseColor("#8EA599"),
                glowRunning = Color.parseColor("#3B9C88"),
                glowApproval = Color.parseColor("#E89B2D"),
                glowCompleted = Color.parseColor("#32A875"),
                isDark = false
            )
        }
    }
}
