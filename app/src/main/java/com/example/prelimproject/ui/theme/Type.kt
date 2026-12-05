package com.example.prelimproject.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.prelimproject.R

// Geist is the closest bundled match to SF Pro's proportions.
val GeistFontFamily = FontFamily(
    Font(R.font.geist, weight = FontWeight.Light),
    Font(R.font.geist, weight = FontWeight.Normal),
    Font(R.font.geist, weight = FontWeight.Medium),
    Font(R.font.geist, weight = FontWeight.SemiBold),
    Font(R.font.geist, weight = FontWeight.Bold),
    Font(R.font.geist, weight = FontWeight.ExtraBold)
)

private fun ios(size: Int, weight: FontWeight, line: Int, tracking: Double) = TextStyle(
    fontFamily = GeistFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

/** The iOS Dynamic Type scale at the default text size. */
object IosType {
    val largeTitle = ios(34, FontWeight.Bold, 41, -0.4)
    val title1 = ios(28, FontWeight.Bold, 34, -0.4)
    val title2 = ios(22, FontWeight.Bold, 28, -0.3)
    val title3 = ios(20, FontWeight.SemiBold, 25, -0.2)
    val headline = ios(17, FontWeight.SemiBold, 22, -0.4)
    val body = ios(17, FontWeight.Normal, 22, -0.4)
    val callout = ios(16, FontWeight.Normal, 21, -0.3)
    val subheadline = ios(15, FontWeight.Normal, 20, -0.2)
    val footnote = ios(13, FontWeight.Normal, 18, -0.1)
    val caption = ios(12, FontWeight.Normal, 16, 0.0)
    val caption2 = ios(11, FontWeight.Medium, 13, 0.1)
}

/** Material typography mapped onto the iOS scale, for the few Material widgets still used. */
val MaterialTypography = Typography(
    displayLarge = IosType.largeTitle,
    displayMedium = IosType.largeTitle,
    headlineLarge = IosType.title1,
    headlineMedium = IosType.title2,
    titleLarge = IosType.title3,
    titleMedium = IosType.headline,
    bodyLarge = IosType.body,
    bodyMedium = IosType.subheadline,
    bodySmall = IosType.footnote,
    labelLarge = IosType.subheadline,
    labelMedium = IosType.footnote,
    labelSmall = IosType.caption2
)
