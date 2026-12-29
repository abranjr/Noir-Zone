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
import com.example.nz.core.NzStoreCatalog

// SF Pro-like clean geometric display + readable sans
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
    val hairline: Color,
    val gold: Color = Color(0xFFFFB800),
    val goldDeep: Color = Color(0xFFC77D00),
    val ludoGreen: Color = Color(0xFF34C759),
    val carromAmber: Color = Color(0xFFFF9500),
    val snakesCoral: Color = Color(0xFFFF3B30),
    val quizCyan: Color = Color(0xFF007AFF),
    val wordViolet: Color = Color(0xFFAF52DE),
    val danger: Color = Color(0xFFFF3B30),
    val success: Color = Color(0xFF34C759),
)

val LocalNzPalette = staticCompositionLocalOf { iosPalette(isDark = false, accentId = "th_ios_blue") }
val LocalReduceMotion = staticCompositionLocalOf { false }

fun iosPalette(isDark: Boolean, accentId: String): NzPalette {
    val item = NzStoreCatalog.byId[accentId]
    val primary = if (item != null) Color(item.primaryHex) else Color(if (isDark) 0xFF0A84FF else 0xFF007AFF)
    val accent = if (item != null) Color(item.secondaryHex) else Color(if (isDark) 0xFF30D158 else 0xFF34C759)
    return if (isDark) {
        NzPalette(
            isLight = false,
            bgDeep = Color(0xFF000000),
            bgMid = Color(0xFF000000),
            surface = Color(0xFF1C1C1E),
            surfaceElevated = Color(0xFF2C2C2E),
            glassFill = Color(0xC21C1C1E),
            glassBorder = Color.White.copy(alpha = 0.14f),
            glassHighlight = Color.White.copy(alpha = 0.18f),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFAEAEB2),
            textMuted = Color(0xFF8E8E93),
            primary = primary,
            primarySoft = primary.copy(alpha = 0.20f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.18f),
            hairline = Color(0xFF38383A),
        )
    } else {
        NzPalette(
            isLight = true,
            bgDeep = Color(0xFFF2F2F7),
            bgMid = Color(0xFFF2F2F7),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF2F2F7),
            glassFill = Color(0xCCFFFFFF),
            glassBorder = Color(0x16000000),
            glassHighlight = Color.White.copy(alpha = 0.85f),
            textPrimary = Color(0xFF000000),
            textSecondary = Color(0xFF6C6C70),
            textMuted = Color(0xFF8E8E93),
            primary = primary,
            primarySoft = primary.copy(alpha = 0.10f),
            accent = accent,
            accentSoft = accent.copy(alpha = 0.12f),
            hairline = Color(0x1F3C3C43),
        )
    }
}

private fun buildTypography(lang: AppLang): Typography {
    val display = if (lang == AppLang.BANGLA) BalooDa2Family else PlusJakartaSansFamily
    val body = if (lang == AppLang.BANGLA) HindSiliguriFamily else PlusJakartaSansFamily
    return Typography(
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
        headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
        titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 23.sp),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 15.sp),
        labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 13.sp),
    )
}

private val NzShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun NoirZonePlatformTheme(
    themeId: String,
    lang: AppLang,
    isDarkMode: Boolean = false,
    reduceMotion: Boolean = false,
    accentItemId: String = "th_ios_blue",
    content: @Composable () -> Unit,
) {
    val palette = iosPalette(isDark = isDarkMode, accentId = accentItemId)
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
            outline = palette.hairline,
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
            outline = palette.hairline,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(
        LocalNzPalette provides palette,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(lang),
            shapes = NzShapes,
            content = content,
        )
    }
}
