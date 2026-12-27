package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoirZoneColorScheme = lightColorScheme(
    primary = EmeraldGreen,
    onPrimary = CardWhite,
    primaryContainer = MintSoft,
    onPrimaryContainer = TextPrimary,
    secondary = SkyBlueDeep,
    onSecondary = CardWhite,
    secondaryContainer = SkyBlueSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = LavenderDeep,
    onTertiary = CardWhite,
    tertiaryContainer = LavenderSoft,
    onTertiaryContainer = TextPrimary,
    background = SoftWhite,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = IvoryBg,
    onSurfaceVariant = TextSecondaryReadable,
    outline = LightBorder,
    error = WrongRed,
    onError = CardWhite,
    errorContainer = WrongRedSoft,
    onErrorContainer = WrongRed,
)

private val NoirZoneShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun NoirZoneTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NoirZoneColorScheme,
        typography = Typography,
        shapes = NoirZoneShapes,
        content = content,
    )
}
