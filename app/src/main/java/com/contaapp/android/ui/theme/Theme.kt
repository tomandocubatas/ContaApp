package com.contaapp.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF0D7A6F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5EE),
    onPrimaryContainer = Color(0xFF043832),
    secondary = Color(0xFF1557B0),
    secondaryContainer = Color(0xFFE7F0FF),
    onSecondaryContainer = Color(0xFF082D63),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0E1726),
    surface = Color.White,
    onSurface = Color(0xFF0E1726),
    surfaceVariant = Color(0xFFEBF1F8),
    onSurfaceVariant = Color(0xFF4B5C73),
    outline = Color(0xFFD0DCEB),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFFECEE),
    onErrorContainer = Color(0xFF8C1D18)
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF1FD6A8),
    onPrimary = Color(0xFF031712),
    primaryContainer = Color(0xFF083B35),
    onPrimaryContainer = Color(0xFFCFFAF0),
    secondary = Color(0xFF74B9FF),
    secondaryContainer = Color(0xFF102A47),
    onSecondaryContainer = Color(0xFFDCEEFF),
    background = Color(0xFF060D1A),
    onBackground = Color(0xFFEEF4FF),
    surface = Color(0xFF0C1829),
    onSurface = Color(0xFFEEF4FF),
    surfaceVariant = Color(0xFF13233A),
    onSurfaceVariant = Color(0xFF9DB0C9),
    outline = Color(0xFF243854),
    error = Color(0xFFFF6B6B),
    errorContainer = Color(0xFF3A151B),
    onErrorContainer = Color(0xFFFFD8DC)
)

/** Cifras de ancho fijo: los importes de una lista quedan alineados dígito a dígito. */
private const val TABULAR_FIGURES = "tnum"

private fun TextStyle.contaStyle(weight: FontWeight, spacing: Float): TextStyle = copy(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    letterSpacing = spacing.sp,
    fontFeatureSettings = TABULAR_FIGURES
)

// Jerarquía: titulares y títulos con más peso y tracking cerrado; cuerpo y etiquetas con tracking contenido.
private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.contaStyle(FontWeight.Bold, -0.5f),
        displayMedium = base.displayMedium.contaStyle(FontWeight.Bold, -0.4f),
        displaySmall = base.displaySmall.contaStyle(FontWeight.Bold, -0.3f),
        headlineLarge = base.headlineLarge.contaStyle(FontWeight.Bold, -0.3f),
        headlineMedium = base.headlineMedium.contaStyle(FontWeight.Bold, -0.2f),
        headlineSmall = base.headlineSmall.contaStyle(FontWeight.SemiBold, -0.1f),
        titleLarge = base.titleLarge.contaStyle(FontWeight.SemiBold, 0f),
        titleMedium = base.titleMedium.contaStyle(FontWeight.SemiBold, 0.1f),
        titleSmall = base.titleSmall.contaStyle(FontWeight.SemiBold, 0.1f),
        bodyLarge = base.bodyLarge.contaStyle(FontWeight.Normal, 0.1f),
        bodyMedium = base.bodyMedium.contaStyle(FontWeight.Normal, 0.1f),
        bodySmall = base.bodySmall.contaStyle(FontWeight.Normal, 0.2f),
        labelLarge = base.labelLarge.contaStyle(FontWeight.Medium, 0.1f),
        labelMedium = base.labelMedium.contaStyle(FontWeight.Medium, 0.3f),
        labelSmall = base.labelSmall.contaStyle(FontWeight.Medium, 0.3f)
    )
}

/** Estilos de importe: siempre cifras tabulares, de mayor a menor protagonismo. */
val Typography.amountHero: TextStyle get() = headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
val Typography.amountLarge: TextStyle get() = headlineSmall.copy(fontWeight = FontWeight.Black)
val Typography.amountMedium: TextStyle get() = titleMedium.copy(fontWeight = FontWeight.Bold)
val Typography.amountSmall: TextStyle get() = bodyMedium.copy(fontWeight = FontWeight.SemiBold)

/** Colores de marca y de estado que no existen en [ColorScheme]; cada tema aporta su variante. */
data class ContaPalette(
    val coral: Color,
    val teal: Color,
    val amber: Color,
    val danger: Color,
    val ink: Color,
    val muted: Color,
    val surface: Color,
    val blue: Color,
    val sky: Color,
    val mint: Color,
    val orange: Color,
    val background: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
    val debt: Color
)

private val LightPalette = ContaPalette(
    coral = Color(0xFFFF5A52),
    teal = Color(0xFF0F766E),
    amber = Color(0xFFF59E0B),
    danger = Color(0xFFDC2626),
    ink = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    surface = Color.White,
    blue = Color(0xFF0D47A1),
    sky = Color(0xFF1E88E5),
    mint = Color(0xFF22C55E),
    orange = Color(0xFFF59E0B),
    background = Color(0xFFF1F5F9),
    income = Color(0xFF0F766E),
    expense = Color(0xFFC62F2A),
    warning = Color(0xFFB45309),
    debt = Color(0xFFC2410C)
)

private val DarkPalette = ContaPalette(
    coral = Color(0xFFFF8A80),
    teal = Color(0xFF2DD4BF),
    amber = Color(0xFFFBBF24),
    danger = Color(0xFFFF7B7B),
    ink = Color(0xFFEAF2FF),
    muted = Color(0xFF94A3B8),
    surface = Color(0xFF0A1524),
    blue = Color(0xFF72B7FF),
    sky = Color(0xFF64B5F6),
    mint = Color(0xFF4ADE80),
    orange = Color(0xFFFBBF24),
    background = Color(0xFF050B16),
    income = Color(0xFF2DD4BF),
    expense = Color(0xFFFF8A80),
    warning = Color(0xFFFBBF24),
    debt = Color(0xFFFB923C)
)

val LocalContaPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun ContaTheme(darkMode: Boolean? = null, dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    val dark = darkMode ?: isSystemInDarkTheme()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    CompositionLocalProvider(LocalContaPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
