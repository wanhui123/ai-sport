package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView

private val SportColorScheme = lightColorScheme(
    primary = SportPrimary,
    onPrimary = Color.White,
    secondary = SportAccentBlue,
    onSecondary = Color.White,
    tertiary = SportAccentGreen,
    onTertiary = Color.White,
    background = SportDarkBg,
    onBackground = SportTextBright,
    surface = SportCardBg,
    onSurface = SportTextBright,
    surfaceVariant = SportCardBgPressed,
    onSurfaceVariant = SportTextSub,
    outline = SportDivider,
    outlineVariant = SportDivider,
    error = Color(0xFFB3261E)
)

private val LightColorScheme = SportColorScheme

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Geometric Balance light theme is the standard!
    dynamicColor: Boolean = false, // Custom styled typography and shapes
    content: @Composable () -> Unit,
) {
    val colorScheme = SportColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
