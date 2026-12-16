package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SabteKhabDarkColorScheme = darkColorScheme(
    primary = SleepIndigo,
    onPrimary = TextPrimary,
    primaryContainer = SleepIndigoContainer,
    onPrimaryContainer = SleepVioletGlow,
    secondary = TealCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = TealDeep,
    onSecondaryContainer = TealCyan,
    tertiary = AmberUsage,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = ElevatedNavy,
    surfaceContainerHigh = NavyContainerHigh,
    outline = NavyOutline,
    outlineVariant = NavyOutline,
    error = CoralAlert,
    onError = MidnightNavy
)

val SleepShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SabteKhabTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = SabteKhabDarkColorScheme,
            typography = SleepTypography,
            shapes = SleepShapes,
            content = content
        )
    }
}
