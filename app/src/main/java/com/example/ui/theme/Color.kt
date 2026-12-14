package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light base tokens — warm alabaster & stone
val WarmAlabaster = Color(0xFFF7F5F0)
val WarmSurface = Color(0xFFEEEBE3)
val WarmSurfaceHigh = Color(0xFFE4DFD5)
val InkCharcoal = Color(0xFF1A1C19)
val InkMuted = Color(0xFF5D615B)
val HairlineLight = Color(0xFFD5D0C5)

// Dark base tokens — calm slate charcoal
val SlateNight = Color(0xFF121417)
val SlateSurface = Color(0xFF1C1F24)
val SlateSurfaceHigh = Color(0xFF272B31)
val MistWhite = Color(0xFFF0EFEA)
val MistMuted = Color(0xFFA3A7A1)
val HairlineDark = Color(0xFF2F343B)

// OLED Black tokens
val OledBlack = Color(0xFF000000)
val OledSurface = Color(0xFF0E0F11)
val OledSurfaceHigh = Color(0xFF191B1F)

// Accent Palettes
val SagePrimaryLight = Color(0xFF3E684E)
val SagePrimaryDark = Color(0xFF9AC9AA)
val SageContainerLight = Color(0xFFC2E8CD)
val SageContainerDark = Color(0xFF254B34)

val TerracottaPrimaryLight = Color(0xFF9A4A35)
val TerracottaPrimaryDark = Color(0xFFFFB59F)
val TerracottaContainerLight = Color(0xFFFFDBD1)
val TerracottaContainerDark = Color(0xFF6B2B1B)

val SlateBluePrimaryLight = Color(0xFF3A5C7D)
val SlateBluePrimaryDark = Color(0xFFA6C8EA)
val SlateBlueContainerLight = Color(0xFFCFE4FB)
val SlateBlueContainerDark = Color(0xFF214262)

val SandPrimaryLight = Color(0xFF7B5E30)
val SandPrimaryDark = Color(0xFFE5C48E)
val SandContainerLight = Color(0xFFFCE0B5)
val SandContainerDark = Color(0xFF584019)

val LavenderPrimaryLight = Color(0xFF5F5485)
val LavenderPrimaryDark = Color(0xFFC8BCEE)
val LavenderContainerLight = Color(0xFFE5DEFF)
val LavenderContainerDark = Color(0xFF423866)

val MonoPrimaryLight = Color(0xFF2C2E2B)
val MonoPrimaryDark = Color(0xFFE2E3DE)
val MonoContainerLight = Color(0xFFE0E1DC)
val MonoContainerDark = Color(0xFF3A3C38)

// Official Google Discover 4-color accents
val GoogleBlue = Color(0xFF4285F4)
val GoogleRed = Color(0xFFEA4335)
val GoogleYellow = Color(0xFFFBBC05)
val GoogleGreen = Color(0xFF34A853)

// Curated Dock Background Swatch Hexes (null = Theme Surface Container)
val DockColorSwatches: List<Pair<String, Long?>> = listOf(
    "Theme" to null,
    "Alabaster" to 0xFFF4F1EA,
    "Charcoal" to 0xFF1D2025,
    "OLED" to 0xFF000000,
    "Sage" to 0xFF2E4D3A,
    "Slate" to 0xFF2A425A,
    "Terracotta" to 0xFF6B3224,
    "Sand" to 0xFF5D4826
)

// Curated Home Icon Text Color Swatches (null = Theme onBackground)
val IconLabelColorSwatches: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "White" to 0xFFFFFFFF,
    "Ink" to 0xFF1A1C19,
    "Alabaster" to 0xFFF4F1EA,
    "Sage" to 0xFF3E684E,
    "Slate" to 0xFF3A5C7D,
    "Terracotta" to 0xFF9A4A35
)

