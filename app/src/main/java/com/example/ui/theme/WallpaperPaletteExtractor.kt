package com.example.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.model.AccentPalette
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Harmonized color palette derived dynamically from the active wallpaper (system live wallpaper,
 * built-in Still wallpaper artwork, or user-chosen custom photo).
 */
data class WallpaperPalette(
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val surfaceTintArgb: Long,
    val matteSurfaceArgb: Long,
    val borderArgb: Long,
    val folderSurfaceArgb: Long,
    val drawerSurfaceArgb: Long,
    val textArgb: Long,
    val matteTextArgb: Long,
    val isLightWallpaper: Boolean,
    val closestAccentPalette: AccentPalette
) {
    val suggestedThemeMode: ThemeMode
        get() = if (isLightWallpaper) ThemeMode.LIGHT else ThemeMode.DARK
}

object WallpaperPaletteExtractor {

    private val paletteCache = ConcurrentHashMap<String, WallpaperPalette>()

    fun clearCacheForUri(uri: String?) {
        if (!uri.isNullOrBlank()) {
            paletteCache.remove("uri:$uri")
        }
    }

    fun extract(
        context: Context,
        style: WallpaperStyle,
        customWallpaperUri: String?,
        fallbackAccent: AccentPalette = AccentPalette.SAGE,
        fallbackDark: Boolean = false
    ): WallpaperPalette {
        return when (style) {
            WallpaperStyle.SYSTEM_LIVE -> {
                val systemColors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    runCatching {
                        WallpaperManager.getInstance(context)
                            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    }.getOrNull()
                } else {
                    null
                }
                if (systemColors != null) {
                    fromWallpaperColors(systemColors)
                } else {
                    buildFromSeedColors(
                        primaryInt = fallbackAccent.swatchHex.toInt(),
                        secondaryInt = shiftHue(fallbackAccent.swatchHex.toInt(), 24f),
                        isLight = !fallbackDark
                    )
                }
            }
            WallpaperStyle.CUSTOM_PHOTO -> {
                if (!customWallpaperUri.isNullOrBlank()) {
                    val key = "uri:$customWallpaperUri"
                    paletteCache[key] ?: sampleCustomPhotoPalette(context, customWallpaperUri)
                        ?.also { paletteCache[key] = it }
                        ?: curatedFallbackPalette(WallpaperStyle.MIST)
                } else {
                    curatedFallbackPalette(WallpaperStyle.MIST)
                }
            }
            WallpaperStyle.SOLID_MATTE -> {
                buildFromSeedColors(
                    primaryInt = fallbackAccent.swatchHex.toInt(),
                    secondaryInt = shiftHue(fallbackAccent.swatchHex.toInt(), 18f),
                    isLight = !fallbackDark
                )
            }
            WallpaperStyle.GRADIENT_DUSK -> {
                buildFromSeedColors(
                    primaryInt = 0xFF5B6B9EL.toInt(),
                    secondaryInt = 0xFF9C7AA8L.toInt(),
                    isLight = false
                )
            }
            else -> {
                val key = "style:${style.name}"
                paletteCache[key] ?: sampleBuiltInDrawablePalette(context, style)
                    ?.also { paletteCache[key] = it }
                    ?: curatedFallbackPalette(style).also { paletteCache[key] = it }
            }
        }
    }

    fun fromWallpaperColors(colors: WallpaperColors): WallpaperPalette {
        val primaryInt = colors.primaryColor.toArgb()
        val secondaryInt = colors.secondaryColor?.toArgb()
            ?: colors.tertiaryColor?.toArgb()
            ?: shiftHue(primaryInt, 28f)
        val lum = relativeLuminance(primaryInt)
        val isLight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0 || lum > 0.56f
        } else {
            lum > 0.52f
        }
        return buildFromSeedColors(primaryInt = primaryInt, secondaryInt = secondaryInt, isLight = isLight)
    }

    private fun drawableResForStyle(style: WallpaperStyle): Int? = when (style) {
        WallpaperStyle.ALPINE_DAWN -> R.drawable.img_wallpaper_alpine_dawn
        WallpaperStyle.ZEN_DUNES -> R.drawable.img_wallpaper_zen_dunes
        WallpaperStyle.BOTANICAL_GLASS -> R.drawable.img_wallpaper_botanical_glass
        WallpaperStyle.COSMIC_SILK -> R.drawable.img_wallpaper_cosmic_silk
        WallpaperStyle.MIST -> R.drawable.img_wallpaper_mist
        WallpaperStyle.DUSK -> R.drawable.img_wallpaper_dusk
        WallpaperStyle.SAGE -> R.drawable.img_wallpaper_sage
        else -> null
    }

    private fun curatedFallbackPalette(style: WallpaperStyle): WallpaperPalette = when (style) {
        WallpaperStyle.ALPINE_DAWN -> buildFromSeedColors(0xFF6B8FB8.toInt(), 0xFFE3A982.toInt(), isLight = true)
        WallpaperStyle.ZEN_DUNES -> buildFromSeedColors(0xFFB68C5A.toInt(), 0xFFD9B684.toInt(), isLight = false)
        WallpaperStyle.BOTANICAL_GLASS -> buildFromSeedColors(0xFF3E7A5E.toInt(), 0xFF79B896.toInt(), isLight = false)
        WallpaperStyle.COSMIC_SILK -> buildFromSeedColors(0xFF5D54A4.toInt(), 0xFF9E8CF2.toInt(), isLight = false)
        WallpaperStyle.MIST -> buildFromSeedColors(0xFF9C9182.toInt(), 0xFFC5B8A5.toInt(), isLight = true)
        WallpaperStyle.DUSK -> buildFromSeedColors(0xFF3F5678.toInt(), 0xFF8C74A6.toInt(), isLight = false)
        WallpaperStyle.SAGE -> buildFromSeedColors(0xFF548264.toInt(), 0xFF8BB89C.toInt(), isLight = true)
        else -> buildFromSeedColors(0xFF548264.toInt(), 0xFF7FA393.toInt(), isLight = false)
    }

    private fun sampleBuiltInDrawablePalette(context: Context, style: WallpaperStyle): WallpaperPalette? {
        val resId = drawableResForStyle(style) ?: return null
        val bitmap = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 64).coerceAtLeast(1)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }.getOrNull() ?: return null
        return try {
            extractFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun sampleCustomPhotoPalette(context: Context, uriString: String): WallpaperPalette? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val bitmap = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 64).coerceAtLeast(1)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull() ?: return null
        return try {
            extractFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun extractFromBitmap(bitmap: Bitmap): WallpaperPalette? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null

        val bucketCount = 12
        val bucketScore = FloatArray(bucketCount)
        val bucketRed = DoubleArray(bucketCount)
        val bucketGreen = DoubleArray(bucketCount)
        val bucketBlue = DoubleArray(bucketCount)
        val bucketPixels = IntArray(bucketCount)

        var totalLum = 0.0
        var totalRed = 0.0
        var totalGreen = 0.0
        var totalBlue = 0.0
        var sampled = 0

        val hsv = FloatArray(3)
        val stepX = (width / 24).coerceAtLeast(1)
        val stepY = (height / 24).coerceAtLeast(1)

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                if (AndroidColor.alpha(pixel) >= 128) {
                    val r = AndroidColor.red(pixel)
                    val g = AndroidColor.green(pixel)
                    val b = AndroidColor.blue(pixel)
                    totalRed += r
                    totalGreen += g
                    totalBlue += b
                    totalLum += relativeLuminance(pixel)
                    sampled++

                    AndroidColor.RGBToHSV(r, g, b, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (sat >= 0.14f && value >= 0.12f && value <= 0.96f) {
                        val bucket = ((hsv[0] / 30f).toInt()).coerceIn(0, bucketCount - 1)
                        val vibrancyWeight = (0.35f + sat * 1.4f) * (1f - abs(value - 0.58f) * 0.6f)
                        bucketScore[bucket] += vibrancyWeight
                        bucketRed[bucket] += r
                        bucketGreen[bucket] += g
                        bucketBlue[bucket] += b
                        bucketPixels[bucket]++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (sampled == 0) return null
        val avgLum = (totalLum / sampled).toFloat()
        val avgColor = AndroidColor.rgb(
            (totalRed / sampled).toInt().coerceIn(0, 255),
            (totalGreen / sampled).toInt().coerceIn(0, 255),
            (totalBlue / sampled).toInt().coerceIn(0, 255)
        )

        var bestBucket = -1
        var bestScore = 0f
        for (i in 0 until bucketCount) {
            if (bucketScore[i] > bestScore && bucketPixels[i] > 0) {
                bestScore = bucketScore[i]
                bestBucket = i
            }
        }

        val primaryInt = if (bestBucket >= 0) {
            AndroidColor.rgb(
                (bucketRed[bestBucket] / bucketPixels[bestBucket]).toInt().coerceIn(0, 255),
                (bucketGreen[bestBucket] / bucketPixels[bestBucket]).toInt().coerceIn(0, 255),
                (bucketBlue[bestBucket] / bucketPixels[bestBucket]).toInt().coerceIn(0, 255)
            )
        } else {
            avgColor
        }

        // Find a harmonious secondary bucket at least 2 hue steps away
        var secondBucket = -1
        var secondScore = 0f
        if (bestBucket >= 0) {
            for (i in 0 until bucketCount) {
                val dist = min(abs(i - bestBucket), bucketCount - abs(i - bestBucket))
                if (dist >= 2 && bucketScore[i] > secondScore && bucketPixels[i] > 0) {
                    secondScore = bucketScore[i]
                    secondBucket = i
                }
            }
        }

        val secondaryInt = if (secondBucket >= 0) {
            AndroidColor.rgb(
                (bucketRed[secondBucket] / bucketPixels[secondBucket]).toInt().coerceIn(0, 255),
                (bucketGreen[secondBucket] / bucketPixels[secondBucket]).toInt().coerceIn(0, 255),
                (bucketBlue[secondBucket] / bucketPixels[secondBucket]).toInt().coerceIn(0, 255)
            )
        } else {
            shiftHue(primaryInt, 28f)
        }

        return buildFromSeedColors(
            primaryInt = primaryInt,
            secondaryInt = secondaryInt,
            isLight = avgLum > 0.48f
        )
    }

    internal fun buildFromSeedColors(
        primaryInt: Int,
        secondaryInt: Int,
        isLight: Boolean
    ): WallpaperPalette {
        val primaryHsv = FloatArray(3)
        AndroidColor.colorToHSV(primaryInt, primaryHsv)
        val secondaryHsv = FloatArray(3)
        AndroidColor.colorToHSV(secondaryInt, secondaryHsv)

        val vividPrimary = AndroidColor.HSVToColor(
            floatArrayOf(
                primaryHsv[0],
                primaryHsv[1].coerceIn(0.28f, 0.78f),
                primaryHsv[2].coerceIn(0.45f, 0.82f)
            )
        )
        val vividSecondary = AndroidColor.HSVToColor(
            floatArrayOf(
                secondaryHsv[0],
                secondaryHsv[1].coerceIn(0.26f, 0.76f),
                secondaryHsv[2].coerceIn(0.52f, 0.88f)
            )
        )

        val surfaceTintInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.34f).coerceIn(0.08f, 0.24f),
                    0.96f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.62f).coerceIn(0.18f, 0.48f),
                    0.22f
                )
            )
        }

        val matteSurfaceInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.24f).coerceIn(0.06f, 0.18f),
                    0.95f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.45f).coerceIn(0.12f, 0.34f),
                    0.14f
                )
            )
        }

        val borderInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    secondaryHsv[0],
                    (secondaryHsv[1] * 0.65f).coerceIn(0.22f, 0.56f),
                    0.62f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    secondaryHsv[0],
                    (secondaryHsv[1] * 0.68f).coerceIn(0.28f, 0.65f),
                    0.86f
                )
            )
        }

        val folderSurfaceInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.28f).coerceIn(0.08f, 0.22f),
                    0.93f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.52f).coerceIn(0.16f, 0.42f),
                    0.18f
                )
            )
        }

        val drawerSurfaceInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.22f).coerceIn(0.06f, 0.16f),
                    0.94f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.48f).coerceIn(0.14f, 0.36f),
                    0.11f
                )
            )
        }

        val textInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.55f).coerceIn(0.18f, 0.45f),
                    0.16f
                )
            )
        } else {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    secondaryHsv[0],
                    (secondaryHsv[1] * 0.22f).coerceIn(0.05f, 0.16f),
                    0.98f
                )
            )
        }

        val matteTextInt = if (isLight) {
            AndroidColor.HSVToColor(
                floatArrayOf(
                    primaryHsv[0],
                    (primaryHsv[1] * 0.42f).coerceIn(0.12f, 0.34f),
                    0.14f
                )
            )
        } else {
            0xFFF7F8FAL.toInt()
        }

        return WallpaperPalette(
            primaryArgb = vividPrimary.toOpaqueLong(),
            secondaryArgb = vividSecondary.toOpaqueLong(),
            surfaceTintArgb = surfaceTintInt.toOpaqueLong(),
            matteSurfaceArgb = matteSurfaceInt.toOpaqueLong(),
            borderArgb = borderInt.toOpaqueLong(),
            folderSurfaceArgb = folderSurfaceInt.toOpaqueLong(),
            drawerSurfaceArgb = drawerSurfaceInt.toOpaqueLong(),
            textArgb = textInt.toOpaqueLong(),
            matteTextArgb = matteTextInt.toOpaqueLong(),
            isLightWallpaper = isLight,
            closestAccentPalette = mapToClosestAccentPalette(primaryHsv[0], primaryHsv[1])
        )
    }

    private fun mapToClosestAccentPalette(hue: Float, sat: Float): AccentPalette {
        if (sat < 0.12f) return AccentPalette.MONOCHROME
        return when {
            hue < 26f || hue >= 340f -> AccentPalette.TERRACOTTA
            hue < 68f -> AccentPalette.SAND
            hue < 168f -> AccentPalette.SAGE
            hue < 248f -> AccentPalette.SLATE
            else -> AccentPalette.LAVENDER
        }
    }

    private fun shiftHue(colorInt: Int, deltaDegrees: Float): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(colorInt, hsv)
        hsv[0] = (hsv[0] + deltaDegrees + 360f) % 360f
        return AndroidColor.HSVToColor(hsv)
    }

    private fun relativeLuminance(colorInt: Int): Float {
        val r = AndroidColor.red(colorInt) / 255f
        val g = AndroidColor.green(colorInt) / 255f
        val b = AndroidColor.blue(colorInt) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun Int.toOpaqueLong(): Long = (this.toLong() and 0x00FFFFFFL) or 0xFF000000L
}
