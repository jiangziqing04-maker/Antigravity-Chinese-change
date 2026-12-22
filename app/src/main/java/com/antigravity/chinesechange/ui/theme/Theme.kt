package com.antigravity.chinesechange.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val MorningMistLight = lightColorScheme(
    primary = Color(0xFF2E6B57),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE8DB),
    onPrimaryContainer = Color(0xFF103326),
    secondary = Color(0xFF4F6B5F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2E5DB),
    onSecondaryContainer = Color(0xFF162B22),
    tertiary = Color(0xFF3E6373),
    tertiaryContainer = Color(0xFFC9E5F0),
    background = Color(0xFFF4F8F5),
    onBackground = Color(0xFF17201C),
    surface = Color(0xFFF4F8F5),
    onSurface = Color(0xFF17201C),
    surfaceVariant = Color(0xFFE0EAE4),
    onSurfaceVariant = Color(0xFF42544B),
    outline = Color(0xFF7B9186)
)

private val MorningMistDark = darkColorScheme(
    primary = Color(0xFF8CCCB3),
    onPrimary = Color(0xFF0F3629),
    primaryContainer = Color(0xFF234F3F),
    onPrimaryContainer = Color(0xFFD4EFE3),
    secondary = Color(0xFFB3CCC0),
    onSecondary = Color(0xFF1E352B),
    secondaryContainer = Color(0xFF344C41),
    onSecondaryContainer = Color(0xFFD0E7DB),
    tertiary = Color(0xFF9ACBE0),
    tertiaryContainer = Color(0xFF234B5B),
    background = Color(0xFF111815),
    onBackground = Color(0xFFDFE9E4),
    surface = Color(0xFF111815),
    onSurface = Color(0xFFDFE9E4),
    surfaceVariant = Color(0xFF1F2A25),
    onSurfaceVariant = Color(0xFFB4C6BD),
    outline = Color(0xFF566B61)
)

@Composable
fun AntigravityMonetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> MorningMistDark
        else -> MorningMistLight
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
