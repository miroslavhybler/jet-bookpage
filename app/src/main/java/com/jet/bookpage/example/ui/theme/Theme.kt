package com.jet.bookpage.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp

private val Paper = lightColorScheme(
    primary = Color(0xFF335740),
    onPrimary = Color(0xFFFFFFFF),
    surface = Color(0xFFFCF9EF),
    onSurface = Color(0xFF222E25),
    onSurfaceVariant = Color(0xFF47564B),
    surfaceContainer = Color(0xFFE9E8DC),
    outlineVariant = Color(0xFFC7CABB),
)

private val NightPaper = darkColorScheme(
    primary = Color(0xFFB0CFAD),
    onPrimary = Color(0xFF193720),
    surface = Color(0xFF252B26),
    onSurface = Color(0xFFE5E7DB),
    onSurfaceVariant = Color(0xFFBBC5BA),
    surfaceContainer = Color(0xFF191E1A),
    outlineVariant = Color(0xFF515D51),
)

private val DefaultType = Typography()
private val ReaderType = Typography(
    headlineLarge = DefaultType.headlineLarge.copy(
        fontFamily = FontFamily.Serif, fontSize = 42.sp, lineHeight = 48.sp, letterSpacing = (-1.5).sp,
    ),
    titleLarge = DefaultType.titleLarge.copy(fontFamily = FontFamily.Serif),
    titleMedium = DefaultType.titleMedium.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
    bodyLarge = DefaultType.bodyLarge.copy(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 27.sp),
    labelSmall = DefaultType.labelSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.sp),
)

@Composable
fun JetbookpageTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) NightPaper else Paper,
        typography = ReaderType,
        content = content,
    )
}
