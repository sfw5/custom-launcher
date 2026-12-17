package com.example.ui.components

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LauncherPreferences
import com.example.model.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private const val MAX_BLUR_CACHE_ENTRIES = 16
private val blurredWallpaperCache = ConcurrentHashMap<String, ImageBitmap>()
private val wallpaperLightnessCache = ConcurrentHashMap<String, Boolean>()

@Volatile
private var cachedSystemWallpaperTriple: Triple<Color, Color, Color>? = null

@Volatile
private var cachedSystemWallpaperLight: Boolean? = null

private fun wallpaperDrawableResId(style: WallpaperStyle): Int? = when (style) {
    WallpaperStyle.ALPINE_DAWN -> R.drawable.img_wallpaper_alpine_dawn
    WallpaperStyle.ZEN_DUNES -> R.drawable.img_wallpaper_zen_dunes
    WallpaperStyle.BOTANICAL_GLASS -> R.drawable.img_wallpaper_botanical_glass
    WallpaperStyle.COSMIC_SILK -> R.drawable.img_wallpaper_cosmic_silk
    WallpaperStyle.MIST -> R.drawable.img_wallpaper_mist
    WallpaperStyle.DUSK -> R.drawable.img_wallpaper_dusk
    WallpaperStyle.SAGE -> R.drawable.img_wallpaper_sage
    else -> null
}

private fun quantizedBlurBucket(blurDp: Float): Int =
    ((blurDp.coerceIn(1f, 24f) / 4f).roundToInt() * 4).coerceIn(4, 24)

/**
 * Fast separable box blur on a tiny downsampled bitmap (typically ~96x160).
 * Running 2 passes produces a smooth Gaussian-like frosted backdrop in <2ms on CPU,
 * allowing every frosted tile/widget/dock to blit the shared GPU texture in a single pass
 * instead of spawning 10-16 expensive live RenderEffect blur passes per frame.
 */
private fun fastBoxBlurBitmap(source: Bitmap, radius: Int): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= 2 || h <= 2 || radius <= 0) return source
    val r = radius.coerceIn(1, (minOf(w, h) / 2).coerceAtLeast(1))
    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    repeat(2) {
        // Horizontal pass
        val div = r * 2 + 1
        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -r..r) {
                val px = pixels[rowOffset + i.coerceIn(0, w - 1)]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                temp[rowOffset + x] = (0xFF shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val removeX = (x - r).coerceIn(0, w - 1)
                val addX = (x + r + 1).coerceIn(0, w - 1)
                val pRemove = pixels[rowOffset + removeX]
                val pAdd = pixels[rowOffset + addX]
                rSum += ((pAdd shr 16) and 0xFF) - ((pRemove shr 16) and 0xFF)
                gSum += ((pAdd shr 8) and 0xFF) - ((pRemove shr 8) and 0xFF)
                bSum += (pAdd and 0xFF) - (pRemove and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -r..r) {
                val px = temp[i.coerceIn(0, h - 1) * w + x]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                pixels[y * w + x] = (0xFF shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val removeY = (y - r).coerceIn(0, h - 1)
                val addY = (y + r + 1).coerceIn(0, h - 1)
                val pRemove = temp[removeY * w + x]
                val pAdd = temp[addY * w + x]
                rSum += ((pAdd shr 16) and 0xFF) - ((pRemove shr 16) and 0xFF)
                gSum += ((pAdd shr 8) and 0xFF) - ((pRemove shr 8) and 0xFF)
                bSum += (pAdd and 0xFF) - (pRemove and 0xFF)
            }
        }
    }

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun buildBlurredBackdropBitmap(
    context: Context,
    style: WallpaperStyle,
    customWallpaperUri: String?,
    blurBucket: Int
): ImageBitmap? {
    val cacheKey = "${style.name}|${customWallpaperUri.orEmpty()}|$blurBucket"
    blurredWallpaperCache[cacheKey]?.let { return it }

    val decoded = runCatching {
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 8
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        when {
            style == WallpaperStyle.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank() -> {
                context.contentResolver.openInputStream(Uri.parse(customWallpaperUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }
            style == WallpaperStyle.CUSTOM_PHOTO -> {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_mist, opts)
            }
            else -> {
                val resId = wallpaperDrawableResId(style) ?: return null
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }
        }
    }.getOrNull() ?: return null

    return runCatching {
        val targetWidth = 96
        val aspect = if (decoded.width > 0) decoded.height.toFloat() / decoded.width.toFloat() else 1.6f
        val targetHeight = (targetWidth * aspect).roundToInt().coerceIn(64, 192)
        val scaled = if (decoded.width != targetWidth || decoded.height != targetHeight) {
            Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        val blurRadiusPx = (blurBucket / 3).coerceIn(2, 10)
        val blurred = fastBoxBlurBitmap(scaled, blurRadiusPx)
        if (blurred !== scaled) scaled.recycle()
        val imageBitmap = blurred.asImageBitmap()
        if (blurredWallpaperCache.size >= MAX_BLUR_CACHE_ENTRIES) {
            blurredWallpaperCache.clear()
        }
        blurredWallpaperCache[cacheKey] = imageBitmap
        imageBitmap
    }.getOrNull()
}

@Composable
private fun rememberBlurredBackdropBitmap(
    style: WallpaperStyle,
    customWallpaperUri: String?,
    blurDp: Float
): ImageBitmap? {
    val needsBitmap = blurDp > 0.5f &&
        (wallpaperDrawableResId(style) != null || style == WallpaperStyle.CUSTOM_PHOTO)
    if (!needsBitmap) return null

    val context = LocalContext.current
    val bucket = quantizedBlurBucket(blurDp)
    val cacheKey = "${style.name}|${customWallpaperUri.orEmpty()}|$bucket"
    val initial = remember(cacheKey) { blurredWallpaperCache[cacheKey] }
    var bitmap by remember(cacheKey) { mutableStateOf(initial) }

    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.Default) {
                buildBlurredBackdropBitmap(context, style, customWallpaperUri, bucket)
            }
        }
    }
    return bitmap
}

@Composable
private fun rememberSystemWallpaperColors(
    useSystemColors: Boolean,
    fallbackPrimary: Color,
    fallbackSecondary: Color,
    fallbackTertiary: Color
): Triple<Color, Color, Color> {
    val context = LocalContext.current
    return remember(useSystemColors, fallbackPrimary, fallbackSecondary, fallbackTertiary) {
        if (!useSystemColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            Triple(fallbackPrimary, fallbackSecondary, fallbackTertiary)
        } else {
            cachedSystemWallpaperTriple ?: run {
                val colors = runCatching {
                    WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                }.getOrNull()
                if (colors != null) {
                    val p = Color(colors.primaryColor.toArgb())
                    val s = colors.secondaryColor?.let { Color(it.toArgb()) } ?: p
                    val t = colors.tertiaryColor?.let { Color(it.toArgb()) } ?: s
                    Triple(p, s, t).also { cachedSystemWallpaperTriple = it }
                } else {
                    Triple(fallbackPrimary, fallbackSecondary, fallbackTertiary)
                }
            }
        }
    }
}

@Composable
fun WallpaperBackground(
    style: WallpaperStyle,
    customWallpaperUri: String?,
    dimAlpha: Float = 0f,
    blurDp: Float = 0f,
    extraDimAlpha: Float = 0f,
    alignment: Alignment = Alignment.Center,
    isPreview: Boolean = false,
    opaqueSystemLiveBackdrop: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cachedBlurred = rememberBlurredBackdropBitmap(style, customWallpaperUri, blurDp)
    val blurMod = if (
        cachedBlurred == null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        blurDp > 0.5f
    ) {
        // Only fall back to RenderEffect on a single full-screen backdrop if no pre-blurred bitmap exists
        Modifier.blur(radius = blurDp.coerceAtMost(18f).dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (cachedBlurred != null && blurDp > 0.5f) {
            Image(
                bitmap = cachedBlurred,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = alignment,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (style) {
                WallpaperStyle.SYSTEM_LIVE -> {
                    if (isPreview || blurDp > 0.5f || opaqueSystemLiveBackdrop) {
                        SystemWallpaperPreviewCanvas(
                            useSystemColors = !isPreview,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Transparent surface lets Android's real system/live wallpaper show through
                        // via windowShowWallpaper=true in Theme.StillLauncher.
                        Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
                    }
                }
                WallpaperStyle.ALPINE_DAWN -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_alpine_dawn),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.ZEN_DUNES -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_zen_dunes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.BOTANICAL_GLASS -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_botanical_glass),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.COSMIC_SILK -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_cosmic_silk),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.MIST -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_mist),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.DUSK -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_dusk),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.SAGE -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_sage),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = alignment,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                WallpaperStyle.SOLID_MATTE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (blurDp > 0.5f) {
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                                            MaterialTheme.colorScheme.background,
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.background,
                                            MaterialTheme.colorScheme.background
                                        )
                                    )
                                }
                            )
                    )
                }
                WallpaperStyle.GRADIENT_DUSK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.background,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            )
                    )
                }
                WallpaperStyle.CUSTOM_PHOTO -> {
                    if (!customWallpaperUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(customWallpaperUri),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize().then(blurMod)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_wallpaper_mist),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize().then(blurMod)
                        )
                    }
                }
            }
        }

        val baseScrimColor = MaterialTheme.colorScheme.background
        val totalOverlayAlpha = (dimAlpha + extraDimAlpha).coerceIn(0f, 0.92f)
        if (totalOverlayAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseScrimColor.copy(alpha = totalOverlayAlpha))
            )
        }
    }
}

@Composable
private fun SystemWallpaperPreviewCanvas(
    useSystemColors: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val fallbackSecondary = MaterialTheme.colorScheme.secondary
    val fallbackTertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh

    val (primary, secondary, tertiary) = rememberSystemWallpaperColors(
        useSystemColors = useSystemColors,
        fallbackPrimary = fallbackPrimary,
        fallbackSecondary = fallbackSecondary,
        fallbackTertiary = fallbackTertiary
    )

    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primary.copy(alpha = 0.48f),
                    surface.copy(alpha = 0.72f),
                    tertiary.copy(alpha = 0.42f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.25f),
                radius = size.maxDimension * 0.62f
            ),
            center = Offset(size.width * 0.78f, size.height * 0.25f),
            radius = size.maxDimension * 0.62f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.78f),
                radius = size.maxDimension * 0.55f
            ),
            center = Offset(size.width * 0.22f, size.height * 0.78f),
            radius = size.maxDimension * 0.55f
        )
    }
}

@Composable
fun FrostedDockContainer(
    preferences: LauncherPreferences,
    shape: Shape = RoundedCornerShape(preferences.dockCornerRadiusDp.coerceIn(0, 36).dp),
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val customBorder = preferences.dockBorderColorHex?.let { Color(it) }
    val dockBorderWidth = preferences.dockBorderWidthDp.coerceIn(0.5f, 5f)
    if (!preferences.dockBackgroundEnabled) {
        val fallbackOutline = adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.28f)
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (preferences.dockShowBorder) {
                        Modifier.border(
                            width = dockBorderWidth.dp,
                            color = customBorder ?: fallbackOutline,
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
        return
    }

    val baseColor = preferences.dockBackgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = preferences.dockBackgroundOpacity,
        blurDp = preferences.dockBackgroundBlurDp,
        shape = shape,
        showBorder = preferences.dockShowBorder,
        borderColor = customBorder,
        borderWidthDp = dockBorderWidth,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

@Composable
fun FrostedDrawerContainer(
    preferences: LauncherPreferences,
    shape: Shape = RoundedCornerShape(0.dp),
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (!preferences.drawerBackgroundEnabled) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Color.Transparent),
            content = content
        )
        return
    }

    val baseColor = preferences.drawerBackgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surface
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = preferences.drawerBackgroundOpacity,
        blurDp = preferences.drawerBackgroundBlurDp,
        shape = shape,
        wallpaperAlignment = Alignment.Center,
        showBorder = false,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

@Composable
fun FrostedFolderContainer(
    preferences: LauncherPreferences,
    colorHex: Long?,
    backgroundEnabled: Boolean = true,
    opacity: Float = 0.35f,
    blurDp: Float = 10f,
    shape: Shape = RoundedCornerShape(22.dp),
    showBorder: Boolean = preferences.drawerFolderShowBorder,
    borderColor: Color? = preferences.drawerFolderBorderColorHex?.let { Color(it) },
    borderWidth: androidx.compose.ui.unit.Dp = preferences.drawerFolderBorderWidthDp.coerceIn(0.5f, 5f).dp,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (!backgroundEnabled) {
        val resolvedOutlineColor = borderColor ?: adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.80f)
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (showBorder) {
                        Modifier.border(
                            width = borderWidth,
                            color = resolvedOutlineColor,
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
        return
    }
    val baseColor = colorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = opacity,
        blurDp = blurDp,
        shape = shape,
        wallpaperAlignment = Alignment.Center,
        showBorder = showBorder,
        borderColor = if (showBorder) borderColor else null,
        borderWidthDp = borderWidth.value,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

private fun sampleBitmapIsLight(bitmap: Bitmap?): Boolean? {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return null
    var sum = 0.0
    var count = 0
    val stepX = (bitmap.width / 16).coerceAtLeast(1)
    val stepY = (bitmap.height / 16).coerceAtLeast(1)
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            val r = ((pixel shr 16) and 0xFF) / 255.0
            val g = ((pixel shr 8) and 0xFF) / 255.0
            val b = (pixel and 0xFF) / 255.0
            // Perceived luminance (Rec. 709)
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
            count++
            x += stepX
        }
        y += stepY
    }
    if (count == 0) return null
    return (sum / count) >= 0.50
}

private fun sampleDrawableIsLight(context: Context, resId: Int, cacheKey: String): Boolean? {
    wallpaperLightnessCache[cacheKey]?.let { return it }
    val result = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
        val light = sampleBitmapIsLight(bmp)
        bmp?.recycle()
        light
    }.getOrNull()
    if (result != null) {
        wallpaperLightnessCache[cacheKey] = result
    }
    return result
}

private fun sampleUriIsLight(context: Context, uriString: String): Boolean? {
    wallpaperLightnessCache[uriString]?.let { return it }
    val result = runCatching {
        val uri = Uri.parse(uriString)
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream, null, opts)
            val light = sampleBitmapIsLight(bmp)
            bmp?.recycle()
            light
        }
    }.getOrNull()
    if (result != null) {
        wallpaperLightnessCache[uriString] = result
    }
    return result
}

private fun wallpaperColorsIndicateLight(colors: WallpaperColors?): Boolean? {
    if (colors == null) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if ((colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0) {
            return true
        }
    }
    val samples = listOfNotNull(colors.primaryColor, colors.secondaryColor, colors.tertiaryColor)
    if (samples.isEmpty()) return null
    val avgLum = samples.map { Color(it.toArgb()).luminance() }.average()
    return avgLum >= 0.50
}

@Composable
fun rememberAdaptiveWallpaperIsLight(
    style: WallpaperStyle,
    customWallpaperUri: String?
): Boolean {
    val context = LocalContext.current
    val fallbackLight = MaterialTheme.colorScheme.background.luminance() >= 0.50f

    val cacheKey = remember(style, customWallpaperUri) {
        when (style) {
            WallpaperStyle.ALPINE_DAWN -> "res_alpine_dawn"
            WallpaperStyle.ZEN_DUNES -> "res_zen_dunes"
            WallpaperStyle.BOTANICAL_GLASS -> "res_botanical_glass"
            WallpaperStyle.COSMIC_SILK -> "res_cosmic_silk"
            WallpaperStyle.MIST -> "res_mist"
            WallpaperStyle.DUSK -> "res_dusk"
            WallpaperStyle.SAGE -> "res_sage"
            WallpaperStyle.CUSTOM_PHOTO -> customWallpaperUri?.takeIf { it.isNotBlank() } ?: "res_mist"
            else -> null
        }
    }

    val initialLight = remember(style, customWallpaperUri, fallbackLight) {
        when (style) {
            WallpaperStyle.ALPINE_DAWN -> wallpaperLightnessCache["res_alpine_dawn"] ?: true
            WallpaperStyle.ZEN_DUNES -> wallpaperLightnessCache["res_zen_dunes"] ?: false
            WallpaperStyle.BOTANICAL_GLASS -> wallpaperLightnessCache["res_botanical_glass"] ?: false
            WallpaperStyle.COSMIC_SILK -> wallpaperLightnessCache["res_cosmic_silk"] ?: false
            WallpaperStyle.MIST -> wallpaperLightnessCache["res_mist"] ?: true
            WallpaperStyle.DUSK -> wallpaperLightnessCache["res_dusk"] ?: false
            WallpaperStyle.SAGE -> wallpaperLightnessCache["res_sage"] ?: true
            WallpaperStyle.SOLID_MATTE, WallpaperStyle.GRADIENT_DUSK -> fallbackLight
            WallpaperStyle.CUSTOM_PHOTO -> {
                if (!customWallpaperUri.isNullOrBlank()) {
                    wallpaperLightnessCache[customWallpaperUri] ?: fallbackLight
                } else {
                    wallpaperLightnessCache["res_mist"] ?: true
                }
            }
            WallpaperStyle.SYSTEM_LIVE -> {
                cachedSystemWallpaperLight ?: run {
                    val systemColors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        runCatching {
                            WallpaperManager.getInstance(context)
                                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                        }.getOrNull()
                    } else null
                    val computed = wallpaperColorsIndicateLight(systemColors)
                    if (computed != null) {
                        cachedSystemWallpaperLight = computed
                    }
                    computed ?: fallbackLight
                }
            }
        }
    }

    var isLight by remember(style, customWallpaperUri, fallbackLight) {
        mutableStateOf(initialLight)
    }

    // Skip spawning IO coroutines when lightness is already cached in memory
    val needsSampling = cacheKey != null && !wallpaperLightnessCache.containsKey(cacheKey)
    if (needsSampling) {
        LaunchedEffect(style, customWallpaperUri) {
            val resId = wallpaperDrawableResId(style)
            val sampled = withContext(Dispatchers.IO) {
                when {
                    resId != null && cacheKey != null -> sampleDrawableIsLight(context, resId, cacheKey)
                    style == WallpaperStyle.CUSTOM_PHOTO -> {
                        if (!customWallpaperUri.isNullOrBlank()) {
                            sampleUriIsLight(context, customWallpaperUri)
                        } else {
                            sampleDrawableIsLight(context, R.drawable.img_wallpaper_mist, "res_mist")
                        }
                    }
                    else -> null
                }
            }
            if (sampled != null) isLight = sampled
        }
    }

    if (style == WallpaperStyle.SYSTEM_LIVE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        DisposableEffect(context, style) {
            val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if (colors != null && (which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    val p = Color(colors.primaryColor.toArgb())
                    val s = colors.secondaryColor?.let { Color(it.toArgb()) } ?: p
                    val t = colors.tertiaryColor?.let { Color(it.toArgb()) } ?: s
                    cachedSystemWallpaperTriple = Triple(p, s, t)
                    wallpaperColorsIndicateLight(colors)?.let {
                        cachedSystemWallpaperLight = it
                        isLight = it
                    }
                }
            }
            runCatching {
                wm?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            }
            onDispose {
                runCatching { wm?.removeOnColorsChangedListener(listener) }
            }
        }
    }

    return isLight
}

@Composable
fun adaptiveWallpaperContentColor(
    style: WallpaperStyle,
    customWallpaperUri: String?
): Color {
    return if (rememberAdaptiveWallpaperIsLight(style, customWallpaperUri)) {
        Color(0xFF141715)
    } else {
        Color.White
    }
}

@Composable
fun drawerContentColor(preferences: LauncherPreferences): Color {
    if (!preferences.drawerBackgroundEnabled || preferences.drawerBackgroundOpacity < 0.35f) {
        return adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        )
    }
    val hex = preferences.drawerBackgroundColorHex ?: return MaterialTheme.colorScheme.onBackground
    return if (Color(hex).luminance() < 0.45f) {
        Color.White
    } else {
        Color(0xFF1F2220)
    }
}

@Composable
fun FrostedSearchBarContainer(
    preferences: LauncherPreferences,
    shape: Shape = RoundedCornerShape(
        (if (preferences.searchBarMatchDock) preferences.dockCornerRadiusDp else preferences.searchBarCornerRadiusDp)
            .coerceIn(0, 36).dp
    ),
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (preferences.searchBarMatchDock) {
        val dockBorder = preferences.dockBorderColorHex?.let { Color(it) }
        val dockBorderWidth = preferences.dockBorderWidthDp.coerceIn(0.5f, 5f)
        if (!preferences.dockBackgroundEnabled) {
            Box(
                modifier = modifier
                    .clip(shape)
                    .then(
                        if (preferences.dockShowBorder) {
                            Modifier.border(
                                width = dockBorderWidth.dp,
                                color = dockBorder ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                shape = shape
                            )
                        } else {
                            Modifier
                        }
                    ),
                content = content
            )
            return
        }
        val dockBaseColor = preferences.dockBackgroundColorHex?.let { Color(it) }
            ?: MaterialTheme.colorScheme.surfaceContainer
        FrostedSurfaceContainer(
            wallpaperStyle = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri,
            baseColor = dockBaseColor,
            opacity = preferences.dockBackgroundOpacity,
            blurDp = preferences.dockBackgroundBlurDp,
            shape = shape,
            showBorder = preferences.dockShowBorder,
            borderColor = dockBorder,
            borderWidthDp = dockBorderWidth,
            isPreview = isPreview,
            modifier = modifier,
            content = content
        )
        return
    }

    val customBorder = preferences.searchBarBorderColorHex?.let { Color(it) }
    val searchBorderWidth = preferences.searchBarBorderWidthDp.coerceIn(0.5f, 5f)
    if (!preferences.searchBarBackgroundEnabled) {
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (preferences.searchBarShowBorder) {
                        Modifier.border(
                            width = searchBorderWidth.dp,
                            color = customBorder ?: adaptiveWallpaperContentColor(
                                style = preferences.wallpaperStyle,
                                customWallpaperUri = preferences.customWallpaperUri
                            ).copy(alpha = 0.24f),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
        return
    }

    val baseColor = preferences.searchBarColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = preferences.searchBarOpacity,
        blurDp = preferences.searchBarBlurDp,
        shape = shape,
        showBorder = preferences.searchBarShowBorder,
        borderColor = customBorder,
        borderWidthDp = searchBorderWidth,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

@Composable
fun FrostedDrawerSearchBarContainer(
    preferences: LauncherPreferences,
    shape: Shape = RoundedCornerShape(preferences.drawerSearchBarCornerRadiusDp.coerceIn(0, 36).dp),
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val customBorder = preferences.drawerSearchBarBorderColorHex?.let { Color(it) }
    val drawerSearchBorderWidth = preferences.drawerSearchBarBorderWidthDp.coerceIn(0.5f, 5f)
    if (!preferences.drawerSearchBarBackgroundEnabled) {
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (preferences.drawerSearchBarShowBorder) {
                        Modifier.border(
                            width = drawerSearchBorderWidth.dp,
                            color = customBorder ?: drawerContentColor(preferences).copy(alpha = 0.26f),
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
        return
    }
    val baseColor = preferences.drawerSearchBarColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = preferences.drawerSearchBarOpacity.coerceIn(0f, 1f),
        blurDp = preferences.drawerSearchBarBlurDp.coerceIn(0f, 24f),
        shape = shape,
        wallpaperAlignment = Alignment.BottomCenter,
        showBorder = preferences.drawerSearchBarShowBorder,
        borderColor = customBorder,
        borderWidthDp = drawerSearchBorderWidth,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

@Composable
fun drawerSearchBarContentColor(preferences: LauncherPreferences): Color {
    if (!preferences.drawerSearchBarBackgroundEnabled || preferences.drawerSearchBarOpacity < 0.35f) {
        return drawerContentColor(preferences)
    }
    val hex = preferences.drawerSearchBarColorHex ?: return MaterialTheme.colorScheme.onSurface
    return if (Color(hex).luminance() < 0.45f) {
        Color.White
    } else {
        Color(0xFF1F2220)
    }
}

@Composable
fun searchBarContentColor(preferences: LauncherPreferences): Color {
    val effectiveHex = if (preferences.searchBarMatchDock) {
        if (preferences.dockBackgroundEnabled) preferences.dockBackgroundColorHex else null
    } else {
        if (preferences.searchBarBackgroundEnabled) preferences.searchBarColorHex else null
    }
    val effectiveOpacity = if (preferences.searchBarMatchDock) {
        if (preferences.dockBackgroundEnabled) preferences.dockBackgroundOpacity else 0f
    } else {
        if (preferences.searchBarBackgroundEnabled) preferences.searchBarOpacity else 0f
    }
    if (effectiveOpacity < 0.35f) {
        return adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.90f)
    }
    if (effectiveHex == null) {
        return MaterialTheme.colorScheme.onSurfaceVariant
    }
    return if (Color(effectiveHex).luminance() < 0.45f) {
        Color.White.copy(alpha = 0.90f)
    } else {
        Color(0xFF1F2220).copy(alpha = 0.85f)
    }
}

@Composable
fun FrostedWidgetContainer(
    preferences: LauncherPreferences,
    backgroundEnabled: Boolean,
    backgroundColorHex: Long?,
    backgroundOpacity: Float,
    backgroundBlurDp: Float,
    shape: Shape = RoundedCornerShape(22.dp),
    showBorder: Boolean = true,
    borderColorHex: Long? = null,
    borderWidthDp: Float = 1.5f,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val customBorder = borderColorHex?.let { Color(it) }
    val clampedBorderWidth = borderWidthDp.coerceIn(0.5f, 5f)
    if (!backgroundEnabled) {
        val outlineColor = customBorder ?: adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.28f)
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (showBorder) {
                        Modifier.border(
                            width = clampedBorderWidth.dp,
                            color = outlineColor,
                            shape = shape
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
        return
    }

    val baseColor = backgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = backgroundOpacity,
        blurDp = backgroundBlurDp,
        shape = shape,
        wallpaperAlignment = Alignment.TopCenter,
        showBorder = showBorder,
        borderColor = customBorder,
        borderWidthDp = clampedBorderWidth,
        isPreview = isPreview,
        modifier = modifier,
        content = content
    )
}

@Composable
fun widgetContentColor(
    backgroundEnabled: Boolean,
    backgroundColorHex: Long?,
    backgroundOpacity: Float,
    wallpaperStyle: WallpaperStyle? = null,
    customWallpaperUri: String? = null
): Color {
    if (!backgroundEnabled || backgroundOpacity < 0.35f) {
        return if (wallpaperStyle != null) {
            adaptiveWallpaperContentColor(wallpaperStyle, customWallpaperUri)
        } else {
            MaterialTheme.colorScheme.onBackground
        }
    }
    val hex = backgroundColorHex ?: return MaterialTheme.colorScheme.onSurface
    return if (Color(hex).luminance() < 0.45f) {
        Color.White
    } else {
        Color(0xFF1F2220)
    }
}

@Composable
private fun FrostedSurfaceContainer(
    wallpaperStyle: WallpaperStyle,
    customWallpaperUri: String?,
    baseColor: Color,
    opacity: Float,
    blurDp: Float,
    shape: Shape,
    wallpaperAlignment: Alignment = Alignment.BottomCenter,
    showBorder: Boolean = true,
    borderColor: Color? = null,
    borderWidthDp: Float = 1.5f,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val clampedOpacity = opacity.coerceIn(0f, 1f)
    val clampedBlur = blurDp.coerceIn(0f, 24f)
    val clampedBorderWidth = borderWidthDp.coerceIn(0.5f, 5f)
    val useFrosted = clampedBlur > 0.5f && clampedOpacity > 0.01f

    val resolvedBorderColor = if (showBorder) {
        borderColor ?: if (clampedOpacity <= 0.01f) {
            adaptiveWallpaperContentColor(wallpaperStyle, customWallpaperUri).copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
        }
    } else {
        Color.Transparent
    }

    val cachedBlurredBitmap = if (useFrosted) {
        rememberBlurredBackdropBitmap(
            style = wallpaperStyle,
            customWallpaperUri = customWallpaperUri,
            blurDp = clampedBlur
        )
    } else {
        null
    }

    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val fallbackSecondary = MaterialTheme.colorScheme.secondary
    val fallbackTertiary = MaterialTheme.colorScheme.tertiary
    val fallbackBg = MaterialTheme.colorScheme.background
    val fallbackSurfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val systemColors = if (useFrosted && wallpaperStyle == WallpaperStyle.SYSTEM_LIVE) {
        rememberSystemWallpaperColors(
            useSystemColors = !isPreview,
            fallbackPrimary = fallbackPrimary,
            fallbackSecondary = fallbackSecondary,
            fallbackTertiary = fallbackTertiary
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                if (useFrosted) {
                    val blurOpacityFactor = (clampedOpacity / 0.25f).coerceIn(0f, 1f)
                    if (cachedBlurredBitmap != null && size.width > 0f && size.height > 0f) {
                        val bw = cachedBlurredBitmap.width
                        val bh = cachedBlurredBitmap.height
                        if (bw > 0 && bh > 0) {
                            val dstW = size.width
                            val dstH = size.height
                            val scale = maxOf(dstW / bw.toFloat(), dstH / bh.toFloat())
                            val srcW = (dstW / scale).roundToInt().coerceIn(1, bw)
                            val srcH = (dstH / scale).roundToInt().coerceIn(1, bh)
                            val srcX = ((bw - srcW) / 2).coerceIn(0, (bw - srcW).coerceAtLeast(0))
                            val srcY = when (wallpaperAlignment) {
                                Alignment.TopCenter, Alignment.TopStart, Alignment.TopEnd -> 0
                                Alignment.BottomCenter, Alignment.BottomStart, Alignment.BottomEnd ->
                                    (bh - srcH).coerceAtLeast(0)
                                else -> ((bh - srcH) / 2).coerceIn(0, (bh - srcH).coerceAtLeast(0))
                            }
                            drawImage(
                                image = cachedBlurredBitmap,
                                srcOffset = IntOffset(srcX, srcY),
                                srcSize = IntSize(srcW, srcH),
                                dstSize = IntSize(
                                    dstW.roundToInt().coerceAtLeast(1),
                                    dstH.roundToInt().coerceAtLeast(1)
                                ),
                                alpha = blurOpacityFactor,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                    } else if (systemColors != null) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    systemColors.first.copy(alpha = 0.42f * blurOpacityFactor),
                                    fallbackSurfaceHigh.copy(alpha = 0.65f * blurOpacityFactor),
                                    systemColors.third.copy(alpha = 0.36f * blurOpacityFactor)
                                )
                            )
                        )
                    } else if (wallpaperStyle == WallpaperStyle.GRADIENT_DUSK) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    fallbackPrimary.copy(alpha = 0.28f * blurOpacityFactor),
                                    fallbackBg.copy(alpha = 0.55f * blurOpacityFactor),
                                    fallbackSurfaceHigh.copy(alpha = 0.45f * blurOpacityFactor)
                                )
                            )
                        )
                    }

                    val frostTintAlpha = (clampedOpacity * 0.78f).coerceIn(0.10f, 0.90f)
                    val blurStrength = (clampedBlur / 24f).coerceIn(0.15f, 1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                baseColor.copy(alpha = (frostTintAlpha * 1.12f).coerceAtMost(0.95f)),
                                baseColor.copy(alpha = frostTintAlpha),
                                baseColor.copy(alpha = (frostTintAlpha * 0.88f).coerceAtMost(0.95f))
                            )
                        )
                    )
                    val sheenBase = if (baseColor.luminance() > 0.5f) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                sheenBase.copy(alpha = 0.20f * blurStrength * (1f - (clampedOpacity * 0.25f))),
                                sheenBase.copy(alpha = 0.05f * blurStrength),
                                sheenBase.copy(alpha = 0.12f * blurStrength)
                            )
                        )
                    )
                } else if (clampedOpacity > 0.005f) {
                    drawRect(color = baseColor.copy(alpha = clampedOpacity))
                }
            }
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = clampedBorderWidth.dp,
                        color = resolvedBorderColor,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
