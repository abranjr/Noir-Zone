package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoirZoneColorScheme = lightColorScheme(
    primary = AltaTerracotta,
    onPrimary = CourtyardCard,
    primaryContainer = AltaTerracottaLight,
    onPrimaryContainer = AltaTerracotta,
    secondary = PaddyGreen,
    onSecondary = CourtyardCard,
    secondaryContainer = PaddyGreenLight,
    onSecondaryContainer = PaddyGreen,
    tertiary = MarigoldGold,
    onTertiary = CourtyardInk,
    tertiaryContainer = MarigoldLight,
    onTertiaryContainer = MarigoldDeep,
    background = CourtyardCream,
    onBackground = CourtyardInk,
    surface = CourtyardCard,
    onSurface = CourtyardInk,
    surfaceVariant = CourtyardWarm,
    onSurfaceVariant = CourtyardInkSoft,
    outline = CourtyardBorder,
    error = WrongRed,
    onError = CourtyardCard,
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
