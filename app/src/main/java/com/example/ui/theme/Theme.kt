package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AccentPalette
import com.example.model.ThemeMode
import com.example.model.TypographyPreset

private val StillShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StillTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.SAGE,
    dynamicColorEnabled: Boolean = false,
    typographyPreset: TypographyPreset = TypographyPreset.GEOMETRIC_SANS,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme: ColorScheme = if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        buildPaletteColorScheme(
            isDark = isDark,
            accentPalette = accentPalette
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = stillTypography(typographyPreset),
        shapes = StillShapes,
        content = content
    )
}

private fun buildPaletteColorScheme(
    isDark: Boolean,
    accentPalette: AccentPalette
): ColorScheme {
    val (primary, primaryContainer, onPrimary, onPrimaryContainer) = when (accentPalette) {
        AccentPalette.SAGE -> if (isDark) {
            Quad(SagePrimaryDark, SageContainerDark, Color(0xFF0F291A), SageContainerLight)
        } else {
            Quad(SagePrimaryLight, SageContainerLight, Color.White, Color(0xFF102A1A))
        }
        AccentPalette.TERRACOTTA -> if (isDark) {
            Quad(TerracottaPrimaryDark, TerracottaContainerDark, Color(0xFF3E1308), TerracottaContainerLight)
        } else {
            Quad(TerracottaPrimaryLight, TerracottaContainerLight, Color.White, Color(0xFF3A1207))
        }
        AccentPalette.SLATE -> if (isDark) {
            Quad(SlateBluePrimaryDark, SlateBlueContainerDark, Color(0xFF0E2942), SlateBlueContainerLight)
        } else {
            Quad(SlateBluePrimaryLight, SlateBlueContainerLight, Color.White, Color(0xFF102A42))
        }
        AccentPalette.SAND -> if (isDark) {
            Quad(SandPrimaryDark, SandContainerDark, Color(0xFF36250A), SandContainerLight)
        } else {
            Quad(SandPrimaryLight, SandContainerLight, Color.White, Color(0xFF322209))
        }
        AccentPalette.LAVENDER -> if (isDark) {
            Quad(LavenderPrimaryDark, LavenderContainerDark, Color(0xFF281F4A), LavenderContainerLight)
        } else {
            Quad(LavenderPrimaryLight, LavenderContainerLight, Color.White, Color(0xFF271F48))
        }
        AccentPalette.MONOCHROME -> if (isDark) {
            Quad(MonoPrimaryDark, MonoContainerDark, Color(0xFF151614), Color(0xFFF3F4F0))
        } else {
            Quad(MonoPrimaryLight, MonoContainerLight, Color.White, Color(0xFF181917))
        }
    }

    return if (isDark) {
        val bg = SlateNight
        val surf = SlateSurface
        val surfHigh = SlateSurfaceHigh
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = surfHigh,
            onSecondaryContainer = MistWhite,
            tertiary = primary,
            background = bg,
            onBackground = MistWhite,
            surface = bg,
            onSurface = MistWhite,
            surfaceVariant = surf,
            onSurfaceVariant = MistMuted,
            surfaceContainerLowest = bg,
            surfaceContainerLow = bg,
            surfaceContainer = surf,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHigh,
            outline = HairlineDark,
            outlineVariant = HairlineDark.copy(alpha = 0.6f)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = WarmSurfaceHigh,
            onSecondaryContainer = InkCharcoal,
            tertiary = primary,
            background = WarmAlabaster,
            onBackground = InkCharcoal,
            surface = WarmAlabaster,
            onSurface = InkCharcoal,
            surfaceVariant = WarmSurface,
            onSurfaceVariant = InkMuted,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = WarmAlabaster,
            surfaceContainer = WarmSurface,
            surfaceContainerHigh = WarmSurfaceHigh,
            surfaceContainerHighest = WarmSurfaceHigh,
            outline = HairlineLight,
            outlineVariant = HairlineLight.copy(alpha = 0.7f)
        )
    }
}

private data class Quad(
    val a: Color,
    val b: Color,
    val c: Color,
    val d: Color
)
