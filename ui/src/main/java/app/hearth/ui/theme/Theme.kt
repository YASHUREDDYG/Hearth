package app.hearth.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = HearthPrimary,
    onPrimary = HearthSurface,
    primaryContainer = HearthPrimaryPressed,
    onPrimaryContainer = HearthSurface,
    secondary = HearthTextSecondary,
    onSecondary = HearthSurface,
    error = HearthError,
    onError = HearthSurface,
    background = HearthBackground,
    onBackground = HearthTextPrimary,
    surface = HearthSurface,
    onSurface = HearthTextPrimary,
    outline = HearthBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = HearthPrimary,
    onPrimary = HearthTextPrimary,
    secondary = HearthTextSecondary,
    onSecondary = HearthTextPrimary,
    error = HearthError,
    background = HearthTextPrimary, // Inverse for dark mode
    onBackground = HearthBackground,
    surface = HearthTextPrimary,
    onSurface = HearthBackground,
    outline = HearthBorder
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val rippleConfiguration = getHearthRippleConfiguration(colorScheme.primary)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HearthTypography
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides rippleConfiguration,
            content = content
        )
    }
}
