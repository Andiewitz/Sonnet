package com.example.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val AppColorScheme = darkColorScheme(
    primary = TintBlue,
    onPrimary = Color.White,
    primaryContainer = TintSolid,
    onPrimaryContainer = Color.White,
    secondary = Surface2,
    onSecondary = TextPrimary,
    secondaryContainer = Surface1,
    onSecondaryContainer = TextPrimary,
    tertiary = Lime400,
    onTertiary = Color.Black,
    tertiaryContainer = Lime950,
    onTertiaryContainer = Lime400,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    outline = SeparatorColor,
    outlineVariant = Surface3,
    error = DangerColor,
    onError = Color.White
)

@Composable
fun AppTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val motionSettings = rememberSystemMotionSettings()
    val sonnetHaptics = rememberAndroidSonnetHaptics()

    CompositionLocalProvider(
        LocalMotionSettings provides motionSettings,
        LocalSonnetHaptics provides sonnetHaptics
    ) {
        MaterialTheme(
            colorScheme = AppColorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
