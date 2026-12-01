package com.example.fittrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Orange, onPrimary = Color(0xFF21180F),
    primaryContainer = Color(0xFFFFDBC9), onPrimaryContainer = Color(0xFF381305),
    secondary = Graphite, onSecondary = Paper,
    secondaryContainer = Graphite, onSecondaryContainer = Paper,
    tertiary = BurntOrange, onTertiary = Paper,
    background = Cream, onBackground = Ink, surface = Cream, onSurface = Ink,
    surfaceVariant = Color(0xFFEAE2D7), onSurfaceVariant = Color(0xFF6B655D),
    surfaceContainerLowest = Paper, surfaceContainerLow = Paper,
    surfaceContainer = Color(0xFFECE6DD), surfaceContainerHigh = Color(0xFFE6DED3),
    surfaceContainerHighest = Color(0xFFDED7CD), surfaceTint = Color.Transparent,
    outline = Color(0xFF81766A), outlineVariant = Color(0xFFDED7CD),
    inverseSurface = Graphite, inverseOnSurface = Paper, inversePrimary = OrangeLight,
    error = Color(0xFFA12723), onError = Color.White
)
private val DarkColors = darkColorScheme(
    primary = OrangeLight, onPrimary = Color(0xFF21180F),
    primaryContainer = Color(0xFF61301D), onPrimaryContainer = Color(0xFFFFDBC9),
    secondary = Cream, onSecondary = Ink,
    secondaryContainer = Color(0xFF292926), onSecondaryContainer = Paper,
    tertiary = Color(0xFFFF9A6E), onTertiary = Color(0xFF381305),
    background = Night, onBackground = Cream, surface = Night, onSurface = Cream,
    surfaceVariant = Color(0xFF383834), onSurfaceVariant = Color(0xFFB1ABA2),
    surfaceContainerLowest = Color(0xFF10100F), surfaceContainerLow = Charcoal,
    surfaceContainer = Charcoal, surfaceContainerHigh = Color(0xFF2D2D29),
    surfaceContainerHighest = Color(0xFF383834), surfaceTint = Color.Transparent,
    outline = Color(0xFF938B80), outlineVariant = Color(0xFF383834),
    inverseSurface = Cream, inverseOnSurface = Ink, inversePrimary = BurntOrange,
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

@Composable
fun FitTrackTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 48.dp) {
        MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = FitTrackTypography, shapes = FitTrackShapes, content = content)
    }
}
