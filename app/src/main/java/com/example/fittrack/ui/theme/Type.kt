package com.example.fittrack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.fittrack.R

private val DisplayFont = FontFamily(Font(R.font.oswald_600, FontWeight.SemiBold))
private val BodyFont = FontFamily(
    Font(R.font.manrope_400), Font(R.font.manrope_600, FontWeight.SemiBold),
    Font(R.font.manrope_700, FontWeight.Bold), Font(R.font.manrope_800, FontWeight.ExtraBold))
private fun body(size: Int, height: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = BodyFont, fontSize = size.sp, lineHeight = height.sp, fontWeight = weight)
private fun display(size: Int, height: Int) = TextStyle(fontFamily = DisplayFont,
    fontSize = size.sp, lineHeight = height.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)

val FitTrackTypography = Typography(
    displayLarge = display(52, 58), displayMedium = display(44, 49), displaySmall = display(38, 44),
    headlineLarge = display(34, 40), headlineMedium = display(30, 36), headlineSmall = display(26, 32),
    titleLarge = body(20, 28, FontWeight.Bold), titleMedium = body(16, 24, FontWeight.Bold),
    titleSmall = body(14, 20, FontWeight.Bold), bodyLarge = body(16, 24),
    bodyMedium = body(14, 22), bodySmall = body(12, 18),
    labelLarge = body(14, 20, FontWeight.Bold), labelMedium = body(12, 18, FontWeight.SemiBold),
    labelSmall = body(11, 16, FontWeight.Bold).copy(letterSpacing = 1.sp)
)
