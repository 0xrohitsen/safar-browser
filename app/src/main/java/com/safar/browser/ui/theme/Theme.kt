package com.safar.browser.ui.theme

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

fun getDarkColorScheme(accent: String): androidx.compose.material3.ColorScheme {
    val primaryColor = when (accent) {
        "emerald" -> AccentEmeraldDark
        "violet" -> AccentVioletDark
        "crimson" -> AccentCrimsonDark
        "amber" -> AccentAmberDark
        else -> AccentBlueDark
    }
    val secondaryColor = when (accent) {
        "emerald" -> AccentEmeraldLight
        "violet" -> AccentVioletLight
        "crimson" -> AccentCrimsonLight
        "amber" -> AccentAmberLight
        else -> CobaltAccent
    }

    return darkColorScheme(
        primary = primaryColor,
        onPrimary = Color(0xFF0F172A),
        primaryContainer = primaryColor.copy(alpha = 0.2f),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = secondaryColor,
        onSecondary = Color.White,
        secondaryContainer = secondaryColor.copy(alpha = 0.25f),
        onSecondaryContainer = Color(0xFFDBEAFE),
        background = DarkBg,
        onBackground = DarkTextPrimary,
        surface = DarkSurface,
        onSurface = DarkTextPrimary,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkTextSecondary,
        outline = DarkBorder
    )
}

fun getLightColorScheme(accent: String): androidx.compose.material3.ColorScheme {
    val primaryColor = when (accent) {
        "emerald" -> AccentEmeraldLight
        "violet" -> AccentVioletLight
        "crimson" -> AccentCrimsonLight
        "amber" -> AccentAmberLight
        else -> AccentBlueLight
    }
    val secondaryColor = when (accent) {
        "emerald" -> Color(0xFF047857)
        "violet" -> Color(0xFF6D28D9)
        "crimson" -> Color(0xFFB91C1C)
        "amber" -> Color(0xFFB45309)
        else -> Color(0xFF1D4ED8)
    }

    return lightColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = primaryColor.copy(alpha = 0.12f),
        onPrimaryContainer = primaryColor,
        secondary = secondaryColor,
        onSecondary = Color.White,
        secondaryContainer = secondaryColor.copy(alpha = 0.15f),
        onSecondaryContainer = secondaryColor,
        background = LightBg,
        onBackground = LightTextPrimary,
        surface = LightSurface,
        onSurface = LightTextPrimary,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightTextSecondary,
        outline = LightBorder
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeAccent: String = "blue",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> getDarkColorScheme(themeAccent)
        else -> getLightColorScheme(themeAccent)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
