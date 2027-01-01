package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val AtkinsonFontFamily = FontFamily(
    Font(R.font.atkinson_hyperlegible, FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible, FontWeight.Medium),
    Font(R.font.atkinson_hyperlegible, FontWeight.SemiBold),
    Font(R.font.atkinson_hyperlegible, FontWeight.Bold)
)

val DisplayJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

fun buildAccessibleTypography(scaleMultiplier: Float = 1.0f): Typography {
    fun scaled(sp: Float) = (sp * scaleMultiplier).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = DisplayJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(46f),
            lineHeight = scaled(52f),
            letterSpacing = (-0.5).sp
        ),
        displayMedium = TextStyle(
            fontFamily = DisplayJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(34f),
            lineHeight = scaled(40f)
        ),
        headlineMedium = TextStyle(
            fontFamily = DisplayJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(26f),
            lineHeight = scaled(32f)
        ),
        headlineSmall = TextStyle(
            fontFamily = DisplayJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(22f),
            lineHeight = scaled(28f)
        ),
        titleLarge = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(21f),
            lineHeight = scaled(27f),
            letterSpacing = 0.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(18f),
            lineHeight = scaled(24f),
            letterSpacing = 0.2.sp
        ),
        titleSmall = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(16f),
            lineHeight = scaled(22f)
        ),
        bodyLarge = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(18f),
            lineHeight = scaled(25f),
            letterSpacing = 0.3.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(16f),
            lineHeight = scaled(22f),
            letterSpacing = 0.25.sp
        ),
        labelLarge = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(16f),
            lineHeight = scaled(20f),
            letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = AtkinsonFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(14f),
            lineHeight = scaled(18f),
            letterSpacing = 0.3.sp
        )
    )
}
