package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BloodLinkLightColors = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = BlushPink,
    onPrimaryContainer = CrimsonDark,
    secondary = CrimsonSoft,
    onSecondary = PureWhite,
    secondaryContainer = BlushPinkContainer,
    onSecondaryContainer = CrimsonDark,
    tertiary = AvailableGreen,
    onTertiary = PureWhite,
    tertiaryContainer = AvailableGreenBg,
    onTertiaryContainer = AvailableGreen,
    background = WarmSurface,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftRoseSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftRoseSurface,
    surfaceContainer = BlushPink,
    surfaceContainerHigh = BlushPinkContainer,
    outline = OutlineNeutral,
    outlineVariant = BlushBorder,
    error = CrimsonPrimary,
    onError = PureWhite,
    errorContainer = BlushPinkContainer,
    onErrorContainer = CrimsonDark,
)

private val BloodLinkDarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = CrimsonSoft,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkPrimary,
    tertiary = DarkAvailableGreen,
    onTertiary = DarkAvailableGreenBg,
    tertiaryContainer = DarkAvailableGreenBg,
    onTertiaryContainer = DarkAvailableGreen,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkPrimary,
    onError = DarkOnPrimary,
    errorContainer = DarkPrimaryContainer,
    onErrorContainer = DarkOnPrimaryContainer,
)

private val BloodLinkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BloodLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BloodLinkDarkColors else BloodLinkLightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BloodLinkTypography,
        shapes = BloodLinkShapes,
        content = content,
    )
}
