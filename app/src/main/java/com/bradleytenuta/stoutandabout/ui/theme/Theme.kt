package com.bradleytenuta.stoutandabout.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.bradleytenuta.stoutandabout.util.AppClock
import java.time.Clock

val LocalIsNightTheme = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = RubberHoseWhite,
    secondary = RubberHoseParchment,
    tertiary = RubberHoseBlack,
    background = RubberHoseBlack,
    surface = RubberHoseBlack,
    surfaceVariant = RubberHoseBlack,
    onPrimary = RubberHoseBlack,
    onSecondary = RubberHoseBlack,
    onTertiary = RubberHoseWhite,
    onBackground = RubberHoseWhite,
    onSurface = RubberHoseWhite,
    onSurfaceVariant = RubberHoseParchment,
    outline = RubberHoseWhite,
    primaryContainer = RubberHoseParchment,
    onPrimaryContainer = RubberHoseBlack
)

private val LightColorScheme = lightColorScheme(
    primary = RubberHoseBlack,
    secondary = RubberHoseWhite,
    tertiary = RubberHoseParchment,
    background = RubberHoseParchment,
    surface = RubberHoseParchment,
    surfaceVariant = RubberHoseWhite,
    onPrimary = RubberHoseWhite,
    onSecondary = RubberHoseBlack,
    onTertiary = RubberHoseBlack,
    onBackground = RubberHoseBlack,
    onSurface = RubberHoseBlack,
    onSurfaceVariant = RubberHoseBlack,
    outline = RubberHoseBlack,
    primaryContainer = RubberHoseBlack,
    onPrimaryContainer = RubberHoseWhite
)

/**
 * Forced local-clock Day/Night Rubber Hose theme:
 * - Day Mode (06:00–20:59): Parchment background, White elevated surfaces, Black ink.
 * - Night Mode (21:00–05:59): Black background/surfaces, White ink, Parchment accents.
 * Ignores OS dark-mode preference and keeps dynamicColor disabled permanently.
 */
@Composable
fun StoutAboutTheme(
    clock: Clock = AppClock.clock,
    darkTheme: Boolean = AppClock.isNightTime(clock),
    @Suppress("UNUSED_PARAMETER")
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalIsNightTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
