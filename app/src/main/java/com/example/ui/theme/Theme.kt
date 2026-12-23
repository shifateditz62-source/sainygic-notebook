package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.FontSizeOption

@Immutable
data class SainygicExtendedColors(
    val border: Color,
    val mutedText: Color,
    val pressedAccent: Color,
    val danger: Color,
    val isLight: Boolean
)

val LocalSainygicColors = staticCompositionLocalOf {
    SainygicExtendedColors(
        border = OledBorder,
        mutedText = OledTextSecondary,
        pressedAccent = RoyalPurplePressed,
        danger = DangerRed,
        isLight = false
    )
}

private val OledDarkColorScheme = darkColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = RoyalPurplePressed,
    onPrimaryContainer = Color.White,
    secondary = RoyalPurplePressed,
    onSecondary = Color.White,
    background = OledBackground,
    onBackground = OledTextPrimary,
    surface = OledSurface,
    onSurface = OledTextPrimary,
    surfaceVariant = OledSurface,
    onSurfaceVariant = OledTextSecondary,
    outline = OledBorder,
    outlineVariant = OledBorder,
    error = DangerRed,
    onError = Color.White
)

private val CrispLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = RoyalPurplePressed,
    secondary = RoyalPurplePressed,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = DangerRed,
    onError = Color.White
)

private val SainygicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SainygicTheme(
    isLightTheme: Boolean = false,
    fontSizeOption: FontSizeOption = FontSizeOption.MEDIUM,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isLightTheme) CrispLightColorScheme else OledDarkColorScheme
    val extendedColors = if (isLightTheme) {
        SainygicExtendedColors(
            border = LightBorder,
            mutedText = LightTextSecondary,
            pressedAccent = RoyalPurplePressed,
            danger = DangerRed,
            isLight = true
        )
    } else {
        SainygicExtendedColors(
            border = OledBorder,
            mutedText = OledTextSecondary,
            pressedAccent = RoyalPurplePressed,
            danger = DangerRed,
            isLight = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightTheme
                controller.isAppearanceLightNavigationBars = isLightTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalSainygicColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = sainygicTypography(fontSizeOption),
            shapes = SainygicShapes,
            content = content
        )
    }
}
