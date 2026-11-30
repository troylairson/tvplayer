package com.iptvplayer.app.ui.theme

import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Typography
import com.iptvplayer.app.R

/** VT323: a terminal/cable-box face for channel numbers, the clock and headings (SIL OFL). */
val LedFont = FontFamily(Font(R.font.vt323))

/** Amber LED numerals with a soft glow, like a cable box display. */
fun ledStyle(size: Float, glow: androidx.compose.ui.graphics.Color = Amber) = TextStyle(
    fontFamily = LedFont,
    fontSize = size.sp,
    color = glow,
    shadow = Shadow(color = glow.copy(alpha = 0.55f), offset = Offset.Zero, blurRadius = size * 0.35f),
)

@OptIn(ExperimentalTvMaterial3Api::class)
val IptvTypography = Typography(
    displayLarge  = TextStyle(fontFamily = LedFont, fontSize = 64.sp),
    displayMedium = TextStyle(fontFamily = LedFont, fontSize = 52.sp),
    headlineLarge = TextStyle(fontFamily = LedFont, fontSize = 40.sp),
    headlineMedium= TextStyle(fontFamily = LedFont, fontSize = 32.sp),
    titleLarge    = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium   = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium),
    bodyLarge     = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium    = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelLarge    = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp),
    labelMedium   = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp),
)
