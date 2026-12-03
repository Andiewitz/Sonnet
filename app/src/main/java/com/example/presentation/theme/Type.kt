package com.example.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Primary font: Plus Jakarta Sans (400, 500, 600, 700, 800)
val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.W400),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.W500),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.W600),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.W700),
    Font(R.font.plus_jakarta_sans, FontWeight.W800)
)

// Secondary font: DM Mono (400, 500) for tabular numbers that must not jitter
val DmMonoFontFamily = FontFamily(
    Font(R.font.dm_mono, FontWeight.W400),
    Font(R.font.dm_mono, FontWeight.W500)
)

// Semantic Family Aliases
val headerFontFamily = PlusJakartaFontFamily
val subheaderFontFamily = PlusJakartaFontFamily
val bodyFontFamily = PlusJakartaFontFamily
val displayFontFamily = PlusJakartaFontFamily
val monoFontFamily = DmMonoFontFamily

// Dedicated Design System TextStyles
val MonoTextStyle = TextStyle(
    fontFamily = DmMonoFontFamily,
    fontWeight = FontWeight.W500,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum"
)

val CuratedTitleStyle = TextStyle(
    fontFamily = PlusJakartaFontFamily,
    fontWeight = FontWeight.W800,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.66).sp // -0.03em
)

fun String.asCuratedTitle(): String = lowercase()

// Material 3 Typography aligned with Section 4.2 Dynamic Type scale (Dark Mode weights)
val Typography = Typography(
    // display: 48 / 52, W800, -0.03em (Artist name, hero headers)
    displayLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W800,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.32).sp
    ),
    // large-title: 34 / 41, W800, -0.025em (Screen titles: Home, Library, Search)
    displayMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W800,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.85).sp
    ),
    // title-1: 28 / 34, W700, -0.02em (Album title, lyrics)
    displaySmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.56).sp
    ),
    // title-1 alias for screen headers
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.56).sp
    ),
    // title-2: 22 / 28, W700, -0.015em (Shelf headers)
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.33).sp
    ),
    // title-3: 20 / 25, W700, -0.01em (Card titles)
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    // title-2: 22 / 28, W700
    titleLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.33).sp
    ),
    // headline: 17 / 22, W700 (Button labels, emphasized rows)
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    // subhead: 15 / 20, W500 (Row subtitles)
    titleSmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W500,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    // body: 17 / 22, W500 on dark backgrounds (Row titles use W600)
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W500,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    // callout: 16 / 21, W500 (Descriptions, menu items)
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W500,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    // subhead: 15 / 20, W500
    bodySmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W500,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    // button / emphasis label
    labelLarge = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    // footnote: 13 / 18, W500, 0.005em
    labelMedium = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W500,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.06.sp
    ),
    // caption: 12 / 16, W600, 0.01em (Badges, tab labels — minimum size 12sp)
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.W600,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.12.sp
    )
)
