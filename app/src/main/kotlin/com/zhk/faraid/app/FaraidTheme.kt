package com.zhk.faraid.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ledger: muted teal page, white cards, deep teal accent. */
private val TealPrimary = Color(0xFF0F5C5C)
private val TealPrimaryDark = Color(0xFF7ECFC8)
private val PageTeal = Color(0xFFD3DEDD)
private val Hairline = Color(0xFFC3CECD)
private val Ink = Color(0xFF1A1C1E)
private val DarkPage = Color(0xFF101817)

private val LightScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EBEA),
    onPrimaryContainer = Color(0xFF083D3D),
    secondary = Color(0xFF3D5C5C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4F0F0),
    onSecondaryContainer = Color(0xFF1A2E2E),
    tertiary = Color(0xFF2F4A6A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD9E3F0),
    onTertiaryContainer = Color(0xFF152033),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410002),
    background = PageTeal,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFC9D4D3),
    onSurfaceVariant = Color(0xFF4E5C5B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = PageTeal,
    surfaceContainerHigh = Color(0xFFC9D4D3),
    surfaceContainerHighest = Color(0xFFBEC9C8),
    outline = Color(0xFF9AA8A7),
    outlineVariant = Hairline,
)

private val DarkScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF083D3D),
    primaryContainer = Color(0xFF0F5C5C),
    onPrimaryContainer = Color(0xFFD5EBEA),
    secondary = Color(0xFFA9C9C8),
    onSecondary = Color(0xFF1A2E2E),
    secondaryContainer = Color(0xFF2A3F3F),
    onSecondaryContainer = Color(0xFFD5EBEA),
    tertiary = Color(0xFFA8C0E0),
    onTertiary = Color(0xFF152033),
    tertiaryContainer = Color(0xFF2A3A52),
    onTertiaryContainer = Color(0xFFD9E3F0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkPage,
    onBackground = Color(0xFFE4EEED),
    surface = Color(0xFF1A2323),
    onSurface = Color(0xFFE4EEED),
    surfaceVariant = Color(0xFF2A3535),
    onSurfaceVariant = Color(0xFFB7C4C3),
    surfaceContainerLowest = Color(0xFF0C1212),
    surfaceContainerLow = Color(0xFF1A2323),
    surfaceContainer = DarkPage,
    surfaceContainerHigh = Color(0xFF2A3535),
    surfaceContainerHighest = Color(0xFF354040),
    outline = Color(0xFF6B7A79),
    outlineVariant = Color(0xFF2F3C3C),
)

/**
 * Typography with generous line height. Share explanations are prose, sometimes in Arabic
 * transliteration with diacritics, and the default Material line heights clip the marks.
 */
private val FaraidTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
)

private val FaraidShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun FaraidTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = FaraidTypography,
        shapes = FaraidShapes,
        content = content,
    )
}
