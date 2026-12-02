package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightObsidian,
    primaryContainer = ColorTokens.DarkPrimaryContainer,
    onPrimaryContainer = IceWhite,
    secondary = LuminousAzure,
    onSecondary = MidnightObsidian,
    secondaryContainer = ElevatedMidnight,
    onSecondaryContainer = IceWhite,
    tertiary = CobaltAccent,
    onTertiary = IceWhite,
    background = MidnightObsidian,
    onBackground = IceWhite,
    surface = DeepSapphireSurface,
    onSurface = IceWhite,
    surfaceVariant = ElevatedMidnight,
    onSurfaceVariant = MistBlue,
    outline = SubtleMidnightBorder,
    error = CoralError
)

private val LightColorScheme = lightColorScheme(
    primary = OceanSapphire,
    onPrimary = FrostedCard,
    primaryContainer = SoftIceContainer,
    onPrimaryContainer = MidnightInk,
    secondary = DeepCobalt,
    onSecondary = FrostedCard,
    secondaryContainer = ColorTokens.LightSecondaryContainer,
    onSecondaryContainer = MidnightInk,
    tertiary = TealWave,
    onTertiary = FrostedCard,
    background = GlacierPearl,
    onBackground = MidnightInk,
    surface = FrostedCard,
    onSurface = MidnightInk,
    surfaceVariant = SoftIceContainer,
    onSurfaceVariant = SlateInk,
    outline = CrispFrostBorder,
    error = CoralError
)

private object ColorTokens {
    val DarkPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0A324D)
    val LightSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFDCE9FA)
}

val StonicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyStonicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkStonicColors else LightStonicColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalStonicColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StonicTypography,
            shapes = StonicShapes,
            content = content
        )
    }
}
