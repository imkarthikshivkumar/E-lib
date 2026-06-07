package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// E-LIB Prime Theme Colors
val IndigoDefault = Color(0xFF4F46E5)
val DeepIndigoDark = Color(0xFF0F0F0F)
val ElectricBlueAccent = Color(0xFF6366F1)
val ElectricBlueAccentLight = Color(0xFF818CF8)
val WarmOrangeAccent = Color(0xFFF97316)
val WarmOrangeAccentLight = Color(0xFFFB923C)

// Brand Core Colors
val BrandPrimary = Color(0xFF4F46E5)
val BrandSecondary = Color(0xFFF97316)
val BrandTertiary = Color(0xFF818CF8)

val SoftWhiteBg = Color(0xFFF8FAFC)
val RichCharcoalBg = Color(0xFF0F0F0F)
val DarkSurfaceCard = Color(0xFF161819)

// Kindle-inspired Reader Theme Color Profiles
data class ReaderThemeColors(
    val background: Color,
    val textColor: Color,
    val paperColor: Color,
    val controlBg: Color
)

object ReaderThemes {
    val Sepia = ReaderThemeColors(
        background = Color(0xFFFAF2E6),
        textColor = Color(0xFF3B291A),
        paperColor = Color(0xFFF4ECD8),
        controlBg = Color(0xFFEADBCE)
    )
    val PaperWhite = ReaderThemeColors(
        background = Color(0xFFFAFAFA),
        textColor = Color(0xFF141416),
        paperColor = Color(0xFFFFFFFF),
        controlBg = Color(0xFFEBEBEB)
    )
    val DarkCharcoal = ReaderThemeColors(
        background = Color(0xFF121214),
        textColor = Color(0xFFDDDDDD),
        paperColor = Color(0xFF1A1A1E),
        controlBg = Color(0xFF2D2D34)
    )
    val Amoled = ReaderThemeColors(
        background = Color(0xFF000000),
        textColor = Color(0xFFCCCCCC),
        paperColor = Color(0xFF0C0C0C),
        controlBg = Color(0xFF1F1F1F)
    )
    val Mint = ReaderThemeColors(
        background = Color(0xFFE8F1E9),
        textColor = Color(0xFF1A3821),
        paperColor = Color(0xFFDCEDDE),
        controlBg = Color(0xFFCFE0D1)
    )
}
