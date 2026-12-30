package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HubDarkColorScheme = darkColorScheme(
    primary = SapphirePrimary,
    onPrimary = TextPrimary,
    primaryContainer = DeepCobalt,
    onPrimaryContainer = TextPrimary,
    secondary = IceCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = SurfaceHighlight,
    onSecondaryContainer = CyanSoft,
    tertiary = IndigoInfo,
    onTertiary = TextPrimary,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightBase,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightBase,
    surfaceContainer = SurfaceNavy,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighlight,
    outline = BorderGlow,
    outlineVariant = BorderSubtle,
    error = CrimsonError,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = TextPrimary,
)

private val HubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZeeshanDigitalHubTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HubDarkColorScheme,
        typography = Typography,
        shapes = HubShapes,
        content = content,
    )
}
