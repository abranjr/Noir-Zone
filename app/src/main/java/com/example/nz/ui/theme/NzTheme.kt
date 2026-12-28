package com.example.nz.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.nz.core.AppLang
import com.example.nz.core.NzCatalog
import com.example.nz.core.ThemeSkinDef

// English fonts — bold modern gaming display + crisp readable sans
val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

// Bangla fonts — authentic conjunct rendering
val BalooDa2Family = FontFamily(
    Font(R.font.baloo_da_2, FontWeight.Normal),
    Font(R.font.baloo_da_2, FontWeight.SemiBold),
    Font(R.font.baloo_da_2, FontWeight.Bold),
)

val HindSiliguriFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
    Font(R.font.hind_siliguri, FontWeight.Medium),
    Font(R.font.hind_siliguri, FontWeight.SemiBold),
    Font(R.font.hind_siliguri, FontWeight.Bold),
)

@Immutable
data class NzPalette(
    val isLight: Boolean,
    val bgDeep: Color,
    val bgMid: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primarySoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val gold: Color = Color(0xFFF8C146),
    val goldDeep: Color = Color(0xFFC78A10),
    val ludoGreen: Color = Color(0xFF22C58B),
    val carromAmber: Color = Color(0xFFFFAE42),
    val snakesCoral: Color = Color(0xFFFF5E6C),
    val quizCyan: Color = Color(0xFF2CB9FF),
    val wordViolet: Color = Color(0xFFB47CFF),
    val danger: Color = Color(0xFFFF5263),
    val success: Color = Color(0xFF22C58B),
)

val LocalNzPalette = staticCompositionLocalOf { paletteForTheme(NzCatalog.themes.first()) }

fun paletteForTheme(skin: ThemeSkinDef): NzPalette {
    val primary = Color(skin.primaryHex)
    val accent = Color(skin.accentHex)
    return if (skin.isLight) {
        NzPalette(
            isLight = true,
            bgDeep = Color(0xFFF2F5FA),
            bgMid = Color(0xFFE9EFF7),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF7F9FC),
            glassFill = Color(0xE8FFFFFF),
            glassBorder = Color(0x1F0F172A),
            glassHighlight = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF141A26),
            textSecondary = Color(0xFF4F5D75),
            textMuted = Color(0xFF7A879C),
            primary = primary,
            primarySoft = primary.copy(alpha = 0.13f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.14f),
        )
    } else {
        val bg = Color(skin.bgHex)
        val surf = Color(skin.surfaceHex)
        NzPalette(
            isLight = false,
            bgDeep = bg,
            bgMid = surf,
            surface = surf,
            surfaceElevated = lerpColor(surf, Color.White, 0.055f),
            glassFill = lerpColor(surf, Color.White, 0.08f).copy(alpha = 0.88f),
            glassBorder = Color.White.copy(alpha = 0.11f),
            glassHighlight = Color.White.copy(alpha = 0.24f),
            textPrimary = Color(0xFFF4F7FC),
            textSecondary = Color(0xFF9EAAC2),
            textMuted = Color(0xFF6B7892),
            primary = primary,
            primarySoft = primary.copy(alpha = 0.18f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.18f),
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)

private fun buildTypography(lang: AppLang): Typography {
    val display = if (lang == AppLang.BANGLA) BalooDa2Family else SpaceGroteskFamily
    val body = if (lang == AppLang.BANGLA) HindSiliguriFamily else PlusJakartaSansFamily
    return Typography(
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
        headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
        headlineSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
    )
}

private val NzShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun NoirZonePlatformTheme(
    themeId: String,
    lang: AppLang,
    content: @Composable () -> Unit,
) {
    val skin = NzCatalog.themes.firstOrNull { it.id == themeId } ?: NzCatalog.themes.first()
    val palette = paletteForTheme(skin)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accent,
            onSecondary = Color.White,
            background = palette.bgDeep,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder,
            error = palette.danger,
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accent,
            onSecondary = Color.White,
            background = palette.bgDeep,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalNzPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(lang),
            shapes = NzShapes,
            content = content,
        )
    }
}
