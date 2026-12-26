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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DockStyle
import com.example.model.LauncherPreferences
import com.example.model.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow
import kotlin.math.roundToInt

private const val MAX_BLUR_CACHE_ENTRIES = 16
private const val MAX_SAMPLED_WALLPAPER_CACHE_ENTRIES = 24
private val blurredWallpaperCache = ConcurrentHashMap<String, ImageBitmap>()
private val sampledWallpaperCache = ConcurrentHashMap<String, ImageBitmap>()
private val wallpaperLuminanceCache = ConcurrentHashMap<String, Float>()

private val systemWallpaperTripleState = mutableStateOf<Triple<Color, Color, Color>?>(null)
private val systemWallpaperLuminanceState = mutableStateOf<Float?>(null)
private val systemWallpaperListenerRegistered = AtomicBoolean(false)

private fun ensureSystemWallpaperColorsObserved(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
    val appContext = context.applicationContext ?: context
    if (systemWallpaperLuminanceState.value == null || systemWallpaperTripleState.value == null) {
        val colors = runCatching {
            WallpaperManager.getInstance(appContext).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        if (colors != null) {
            val p = Color(colors.primaryColor.toArgb())
            val s = colors.secondaryColor?.let { Color(it.toArgb()) } ?: p
            val t = colors.tertiaryColor?.let { Color(it.toArgb()) } ?: s
            systemWallpaperTripleState.value = Triple(p, s, t)
            wallpaperColorsLuminance(colors)?.let { systemWallpaperLuminanceState.value = it }
        }
    }
    if (systemWallpaperListenerRegistered.compareAndSet(false, true)) {
        val wm = runCatching { WallpaperManager.getInstance(appContext) }.getOrNull()
        if (wm != null) {
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if (colors != null && (which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    val p = Color(colors.primaryColor.toArgb())
                    val s = colors.secondaryColor?.let { Color(it.toArgb()) } ?: p
                    val t = colors.tertiaryColor?.let { Color(it.toArgb()) } ?: s
                    systemWallpaperTripleState.value = Triple(p, s, t)
                    wallpaperColorsLuminance(colors)?.let { systemWallpaperLuminanceState.value = it }
                }
            }
            val registered = runCatching {
                wm.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
                true
            }.getOrDefault(false)
            if (!registered) {
                systemWallpaperListenerRegistered.set(false)
            }
        } else {
            systemWallpaperListenerRegistered.set(false)
        }
    }
}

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

suspend fun prewarmBlurredBackdropBitmap(
    context: Context,
    style: WallpaperStyle,
    customWallpaperUri: String?,
    blurDp: Float
) {
    val needsBitmap = blurDp > 0.5f &&
        (wallpaperDrawableResId(style) != null || style == WallpaperStyle.CUSTOM_PHOTO)
    if (!needsBitmap) return
    val bucket = quantizedBlurBucket(blurDp)
    val cacheKey = "${style.name}|${customWallpaperUri.orEmpty()}|$bucket"
    if (blurredWallpaperCache.containsKey(cacheKey)) return
    withContext(Dispatchers.Default) {
        buildBlurredBackdropBitmap(context, style, customWallpaperUri, bucket)
    }
}

@Composable
fun rememberSampledWallpaperBitmap(
    resId: Int,
    targetWidthPx: Int = 540
): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = "$resId|$targetWidthPx"
    val initial = remember(cacheKey) { sampledWallpaperCache[cacheKey] }
    var bitmap by remember(cacheKey) { mutableStateOf(initial) }

    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            val decoded = withContext(Dispatchers.IO) {
                sampledWallpaperCache[cacheKey]?.let { return@withContext it }
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeResource(context.resources, resId, bounds)
                    var sample = 1
                    val srcWidth = bounds.outWidth
                    if (srcWidth > targetWidthPx && targetWidthPx > 0) {
                        while (srcWidth / (sample * 2) >= targetWidthPx) {
                            sample *= 2
                        }
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()?.also { img ->
                        if (sampledWallpaperCache.size >= MAX_SAMPLED_WALLPAPER_CACHE_ENTRIES) {
                            sampledWallpaperCache.clear()
                        }
                        sampledWallpaperCache[cacheKey] = img
                    }
                }.getOrNull()
            }
            if (decoded != null) {
                bitmap = decoded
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
    if (!useSystemColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
        return remember(fallbackPrimary, fallbackSecondary, fallbackTertiary) {
            Triple(fallbackPrimary, fallbackSecondary, fallbackTertiary)
        }
    }
    val context = LocalContext.current
    remember(context) {
        ensureSystemWallpaperColorsObserved(context)
        Unit
    }
    return systemWallpaperTripleState.value ?: remember(fallbackPrimary, fallbackSecondary, fallbackTertiary) {
        Triple(fallbackPrimary, fallbackSecondary, fallbackTertiary)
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
                WallpaperStyle.ALPINE_DAWN,
                WallpaperStyle.ZEN_DUNES,
                WallpaperStyle.BOTANICAL_GLASS,
                WallpaperStyle.COSMIC_SILK,
                WallpaperStyle.MIST,
                WallpaperStyle.DUSK,
                WallpaperStyle.SAGE -> {
                    val resId = wallpaperDrawableResId(style) ?: R.drawable.img_wallpaper_mist
                    val useSampledPreview = isPreview && System.getProperty("IS_ROBOLECTRIC_TEST") != "true"
                    if (useSampledPreview) {
                        val previewBitmap = rememberSampledWallpaperBitmap(resId = resId, targetWidthPx = 540)
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = alignment,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.fillMaxSize().then(blurMod)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = alignment,
                            modifier = Modifier.fillMaxSize().then(blurMod)
                        )
                    }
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

fun effectiveDockShape(preferences: LauncherPreferences): Shape = when (preferences.dockStyle) {
    DockStyle.ROUNDED -> RoundedCornerShape(preferences.dockCornerRadiusDp.coerceIn(0, 36).dp)
    DockStyle.RECTANGLE -> RoundedCornerShape(0.dp)
    DockStyle.SHELF_3D -> RoundedCornerShape(0.dp)
    DockStyle.NONE -> RoundedCornerShape(0.dp)
}

@Composable
fun FrostedDockContainer(
    preferences: LauncherPreferences,
    shape: Shape = effectiveDockShape(preferences),
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val customBorder = preferences.dockBorderColorHex?.let { Color(it) }
    val dockBorderWidth = preferences.dockBorderWidthDp.coerceIn(0.5f, 5f)
    when (preferences.dockStyle) {
        DockStyle.NONE -> {
            Box(modifier = modifier, content = content)
            return
        }
        DockStyle.SHELF_3D -> {
            val baseColor = preferences.dockBackgroundColorHex?.let { Color(it) }
                ?: MaterialTheme.colorScheme.surfaceContainerHigh
            val shelfOpacity = if (preferences.dockBackgroundEnabled) {
                preferences.dockBackgroundOpacity.coerceIn(0.28f, 1f)
            } else {
                0.55f
            }
            val topLight = lerp(baseColor, Color.White, 0.24f)
            val topBack = lerp(baseColor, Color.Black, 0.14f)
            val frontTop = lerp(baseColor, Color.White, 0.10f)
            val frontBottom = lerp(baseColor, Color.Black, 0.34f)
            val bevelHighlight = Color.White.copy(alpha = (0.48f * shelfOpacity).coerceIn(0.18f, 0.65f))
            val rimColor = customBorder ?: lerp(baseColor, Color.White, 0.35f).copy(
                alpha = (0.45f * shelfOpacity).coerceIn(0.16f, 0.6f)
            )
            val showBorder = preferences.dockShowBorder

            Box(
                modifier = modifier.drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 4f || h <= 4f) return@drawBehind
                    val shadowSpace = if (isPreview) 3.dp.toPx() else 6.dp.toPx()
                    val lipHeight = (if (isPreview) 6.dp.toPx() else 12.dp.toPx())
                        .coerceAtMost(h * 0.24f)
                    val deckDepth = (if (isPreview) 11.dp.toPx() else 21.dp.toPx())
                        .coerceAtMost(h * 0.38f)
                    val sideMargin = if (isPreview) 2.dp.toPx() else 4.dp.toPx()
                    val taper = (if (isPreview) 8.dp.toPx() else 18.dp.toPx())
                        .coerceAtMost(w * 0.08f)

                    val frontBottomY = h - shadowSpace
                    val frontTopY = frontBottomY - lipHeight
                    val backY = (frontTopY - deckDepth).coerceAtLeast(0f)

                    val frontLeftX = sideMargin
                    val frontRightX = w - sideMargin
                    val backLeftX = frontLeftX + taper
                    val backRightX = frontRightX - taper
                    val lipRadius = if (isPreview) 2.dp.toPx() else 3.5.dp.toPx()

                    // Soft recessed cast shadow directly beneath the front shelf lip
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = (0.34f * shelfOpacity).coerceIn(0.12f, 0.42f)),
                                Color.Transparent
                            ),
                            startY = frontBottomY - 1.dp.toPx(),
                            endY = h
                        ),
                        topLeft = Offset(frontLeftX + 2.dp.toPx(), frontBottomY - 1.dp.toPx()),
                        size = Size((frontRightX - frontLeftX - 4.dp.toPx()).coerceAtLeast(1f), shadowSpace + 1.dp.toPx()),
                        cornerRadius = CornerRadius(lipRadius * 1.5f, lipRadius * 1.5f)
                    )

                    // Perspective top deck surface
                    val topDeckPath = Path().apply {
                        moveTo(backLeftX, backY)
                        lineTo(backRightX, backY)
                        lineTo(frontRightX, frontTopY)
                        lineTo(frontLeftX, frontTopY)
                        close()
                    }
                    drawPath(
                        path = topDeckPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                topBack.copy(alpha = (shelfOpacity * 0.88f).coerceIn(0.22f, 0.98f)),
                                baseColor.copy(alpha = (shelfOpacity * 0.96f).coerceIn(0.26f, 0.98f)),
                                topLight.copy(alpha = shelfOpacity.coerceIn(0.28f, 1f))
                            ),
                            startY = backY,
                            endY = frontTopY
                        )
                    )

                    // Subtle glossy sheen ribbon across the deck leading edge
                    val sheenTopY = backY + deckDepth * 0.56f
                    val sheenLeftX = backLeftX + (frontLeftX - backLeftX) * 0.56f
                    val sheenRightX = backRightX + (frontRightX - backRightX) * 0.56f
                    val sheenPath = Path().apply {
                        moveTo(sheenLeftX, sheenTopY)
                        lineTo(sheenRightX, sheenTopY)
                        lineTo(frontRightX, frontTopY)
                        lineTo(frontLeftX, frontTopY)
                        close()
                    }
                    drawPath(
                        path = sheenPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (0.18f * shelfOpacity).coerceIn(0.06f, 0.24f))
                            ),
                            startY = sheenTopY,
                            endY = frontTopY
                        )
                    )

                    // Solid vertical front thickness bevel face
                    val frontFacePath = Path().apply {
                        moveTo(frontLeftX, frontTopY)
                        lineTo(frontRightX, frontTopY)
                        lineTo(frontRightX, frontBottomY - lipRadius)
                        quadraticTo(frontRightX, frontBottomY, frontRightX - lipRadius, frontBottomY)
                        lineTo(frontLeftX + lipRadius, frontBottomY)
                        quadraticTo(frontLeftX, frontBottomY, frontLeftX, frontBottomY - lipRadius)
                        close()
                    }
                    drawPath(
                        path = frontFacePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                frontTop.copy(alpha = (shelfOpacity * 0.98f).coerceIn(0.32f, 1f)),
                                frontBottom.copy(alpha = (shelfOpacity * 0.98f).coerceIn(0.36f, 1f))
                            ),
                            startY = frontTopY,
                            endY = frontBottomY
                        )
                    )

                    // Crisp specular front-edge crease highlight
                    drawLine(
                        color = bevelHighlight,
                        start = Offset(frontLeftX + 1.dp.toPx(), frontTopY + 0.5.dp.toPx()),
                        end = Offset(frontRightX - 1.dp.toPx(), frontTopY + 0.5.dp.toPx()),
                        strokeWidth = if (isPreview) 1.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    if (showBorder) {
                        val outlineStroke = Stroke(width = dockBorderWidth.dp.toPx().coerceAtLeast(1f))
                        drawPath(path = topDeckPath, color = rimColor, style = outlineStroke)
                        drawPath(path = frontFacePath, color = rimColor.copy(alpha = (rimColor.alpha * 0.85f).coerceIn(0f, 1f)), style = outlineStroke)
                    }
                },
                content = content
            )
            return
        }
        DockStyle.ROUNDED,
        DockStyle.RECTANGLE -> Unit
    }

    val effectiveShape = if (preferences.dockStyle == DockStyle.RECTANGLE) {
        RoundedCornerShape(0.dp)
    } else {
        shape
    }
    if (!preferences.dockBackgroundEnabled) {
        val fallbackOutline = adaptiveWallpaperContentColor(
            style = preferences.wallpaperStyle,
            customWallpaperUri = preferences.customWallpaperUri
        ).copy(alpha = 0.28f)
        Box(
            modifier = modifier
                .clip(effectiveShape)
                .then(
                    if (preferences.dockShowBorder) {
                        Modifier.border(
                            width = dockBorderWidth.dp,
                            color = customBorder ?: fallbackOutline,
                            shape = effectiveShape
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
        shape = effectiveShape,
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
    val enabled = preferences.drawerBackgroundEnabled
    val baseColor = preferences.drawerBackgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surface
    FrostedSurfaceContainer(
        wallpaperStyle = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri,
        baseColor = baseColor,
        opacity = if (enabled) preferences.drawerBackgroundOpacity else 0f,
        blurDp = if (enabled) preferences.drawerBackgroundBlurDp else 0f,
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

private fun srgbChannelToLinear(channel: Float): Float {
    return if (channel <= 0.04045f) {
        channel / 12.92f
    } else {
        ((channel + 0.055f) / 1.055f).pow(2.4f)
    }
}

/**
 * Picks crisp white or deep ink based on exact WCAG 2.1 contrast ratio against [bgLuminance]
 * (linear relative luminance in 0..1). Avoids the linear-vs-perceptual threshold mismatch
 * where mid-bright backgrounds (~0.22..0.49 linear luminance) previously received white text.
 */
fun contrastingInkColorForLuminance(bgLuminance: Float): Color {
    val lum = bgLuminance.coerceIn(0f, 1f)
    val whiteContrast = (1.0f + 0.05f) / (lum + 0.05f)
    val darkInk = Color(0xFF141715)
    val darkContrast = (lum + 0.05f) / (darkInk.luminance() + 0.05f)
    return if (darkContrast >= whiteContrast) darkInk else Color.White
}

/**
 * Computes the effective blended linear relative luminance of a solid or frosted surface
 * composited over a backdrop with [backdropLuminance], accounting for frosted tint alpha
 * (`opacity * 0.78f`) and subtle glass sheen.
 */
fun effectiveSurfaceLuminance(
    backdropLuminance: Float,
    backgroundEnabled: Boolean,
    surfaceColor: Color,
    opacity: Float,
    blurDp: Float
): Float {
    val baseLum = backdropLuminance.coerceIn(0f, 1f)
    if (!backgroundEnabled || opacity <= 0.01f) return baseLum
    val clampedOpacity = opacity.coerceIn(0f, 1f)
    val isFrosted = blurDp > 0.5f && clampedOpacity > 0.01f
    val effectiveAlpha = if (isFrosted) {
        (clampedOpacity * 0.78f).coerceIn(0.10f, 0.90f)
    } else {
        clampedOpacity
    }
    val surfaceLum = surfaceColor.luminance()
    val sheenBoost = if (isFrosted) {
        0.08f * (blurDp.coerceIn(0f, 24f) / 24f) * (1f - clampedOpacity * 0.25f)
    } else {
        0f
    }
    val composited = surfaceLum * effectiveAlpha + baseLum * (1f - effectiveAlpha)
    return (composited + sheenBoost * (1f - composited)).coerceIn(0f, 1f)
}

private fun sampleBitmapLuminance(bitmap: Bitmap?): Float? {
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
            val r = srgbChannelToLinear(((pixel shr 16) and 0xFF) / 255f)
            val g = srgbChannelToLinear(((pixel shr 8) and 0xFF) / 255f)
            val b = srgbChannelToLinear((pixel and 0xFF) / 255f)
            // WCAG 2.1 linear relative luminance
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
            count++
            x += stepX
        }
        y += stepY
    }
    if (count == 0) return null
    return (sum / count).toFloat().coerceIn(0f, 1f)
}

private fun sampleDrawableLuminance(context: Context, resId: Int, cacheKey: String): Float? {
    wallpaperLuminanceCache[cacheKey]?.let { return it }
    val result = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
        val lum = sampleBitmapLuminance(bmp)
        bmp?.recycle()
        lum
    }.getOrNull()
    if (result != null) {
        wallpaperLuminanceCache[cacheKey] = result
    }
    return result
}

private fun sampleUriLuminance(context: Context, uriString: String): Float? {
    wallpaperLuminanceCache[uriString]?.let { return it }
    val result = runCatching {
        val uri = Uri.parse(uriString)
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream, null, opts)
            val lum = sampleBitmapLuminance(bmp)
            bmp?.recycle()
            lum
        }
    }.getOrNull()
    if (result != null) {
        wallpaperLuminanceCache[uriString] = result
    }
    return result
}

private fun wallpaperColorsLuminance(colors: WallpaperColors?): Float? {
    if (colors == null) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if ((colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0) {
            return 0.76f
        }
    }
    val primaryLum = Color(colors.primaryColor.toArgb()).luminance()
    val secondaryLum = colors.secondaryColor?.let { Color(it.toArgb()).luminance() }
    val tertiaryLum = colors.tertiaryColor?.let { Color(it.toArgb()).luminance() }
    val weighted = when {
        secondaryLum != null && tertiaryLum != null -> primaryLum * 0.50f + secondaryLum * 0.30f + tertiaryLum * 0.20f
        secondaryLum != null -> primaryLum * 0.65f + secondaryLum * 0.35f
        else -> primaryLum
    }
    return weighted.coerceIn(0f, 1f)
}

@Composable
fun rememberAdaptiveWallpaperLuminance(
    style: WallpaperStyle,
    customWallpaperUri: String?
): Float {
    val context = LocalContext.current
    val fallbackLuminance = MaterialTheme.colorScheme.background.luminance()

    if (style == WallpaperStyle.SYSTEM_LIVE) {
        remember(context) {
            ensureSystemWallpaperColorsObserved(context)
            Unit
        }
        return systemWallpaperLuminanceState.value ?: fallbackLuminance
    }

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

    val initialLuminance = remember(style, customWallpaperUri, fallbackLuminance) {
        when (style) {
            WallpaperStyle.ALPINE_DAWN -> wallpaperLuminanceCache["res_alpine_dawn"] ?: 0.56f
            WallpaperStyle.ZEN_DUNES -> wallpaperLuminanceCache["res_zen_dunes"] ?: 0.14f
            WallpaperStyle.BOTANICAL_GLASS -> wallpaperLuminanceCache["res_botanical_glass"] ?: 0.10f
            WallpaperStyle.COSMIC_SILK -> wallpaperLuminanceCache["res_cosmic_silk"] ?: 0.08f
            WallpaperStyle.MIST -> wallpaperLuminanceCache["res_mist"] ?: 0.70f
            WallpaperStyle.DUSK -> wallpaperLuminanceCache["res_dusk"] ?: 0.09f
            WallpaperStyle.SAGE -> wallpaperLuminanceCache["res_sage"] ?: 0.55f
            WallpaperStyle.SOLID_MATTE, WallpaperStyle.GRADIENT_DUSK -> fallbackLuminance
            WallpaperStyle.CUSTOM_PHOTO -> {
                if (!customWallpaperUri.isNullOrBlank()) {
                    wallpaperLuminanceCache[customWallpaperUri] ?: fallbackLuminance
                } else {
                    wallpaperLuminanceCache["res_mist"] ?: 0.70f
                }
            }
            WallpaperStyle.SYSTEM_LIVE -> fallbackLuminance
        }
    }

    var luminance by remember(style, customWallpaperUri, fallbackLuminance) {
        mutableStateOf(initialLuminance)
    }

    val needsSampling = cacheKey != null && !wallpaperLuminanceCache.containsKey(cacheKey)
    if (needsSampling) {
        LaunchedEffect(style, customWallpaperUri) {
            val resId = wallpaperDrawableResId(style)
            val sampled = withContext(Dispatchers.IO) {
                when {
                    resId != null && cacheKey != null -> sampleDrawableLuminance(context, resId, cacheKey)
                    style == WallpaperStyle.CUSTOM_PHOTO -> {
                        if (!customWallpaperUri.isNullOrBlank()) {
                            sampleUriLuminance(context, customWallpaperUri)
                        } else {
                            sampleDrawableLuminance(context, R.drawable.img_wallpaper_mist, "res_mist")
                        }
                    }
                    else -> null
                }
            }
            if (sampled != null) luminance = sampled
        }
    }

    return luminance
}

@Composable
fun rememberAdaptiveWallpaperIsLight(
    style: WallpaperStyle,
    customWallpaperUri: String?
): Boolean {
    val lum = rememberAdaptiveWallpaperLuminance(style, customWallpaperUri)
    return contrastingInkColorForLuminance(lum) != Color.White
}

@Composable
fun adaptiveWallpaperContentColor(
    style: WallpaperStyle,
    customWallpaperUri: String?
): Color {
    val lum = rememberAdaptiveWallpaperLuminance(style, customWallpaperUri)
    return contrastingInkColorForLuminance(lum)
}

@Composable
fun dockContentColor(preferences: LauncherPreferences): Color {
    val wallpaperLum = rememberAdaptiveWallpaperLuminance(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    if (preferences.dockStyle == DockStyle.NONE) {
        return contrastingInkColorForLuminance(wallpaperLum)
    }
    val surfaceColor = preferences.dockBackgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    val effectiveEnabled = if (preferences.dockStyle == DockStyle.SHELF_3D) {
        false
    } else {
        preferences.dockBackgroundEnabled
    }
    val blendedLum = effectiveSurfaceLuminance(
        backdropLuminance = wallpaperLum,
        backgroundEnabled = effectiveEnabled,
        surfaceColor = surfaceColor,
        opacity = preferences.dockBackgroundOpacity,
        blurDp = preferences.dockBackgroundBlurDp
    )
    return contrastingInkColorForLuminance(blendedLum)
}

@Composable
fun drawerEffectiveLuminance(preferences: LauncherPreferences): Float {
    val wallpaperLum = rememberAdaptiveWallpaperLuminance(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    val surfaceColor = preferences.drawerBackgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.background
    return effectiveSurfaceLuminance(
        backdropLuminance = wallpaperLum,
        backgroundEnabled = preferences.drawerBackgroundEnabled,
        surfaceColor = surfaceColor,
        opacity = preferences.drawerBackgroundOpacity,
        blurDp = preferences.drawerBackgroundBlurDp
    )
}

@Composable
fun drawerContentColor(preferences: LauncherPreferences): Color {
    return contrastingInkColorForLuminance(drawerEffectiveLuminance(preferences))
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
    val drawerLum = drawerEffectiveLuminance(preferences)
    val surfaceColor = preferences.drawerSearchBarColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    val blendedLum = effectiveSurfaceLuminance(
        backdropLuminance = drawerLum,
        backgroundEnabled = preferences.drawerSearchBarBackgroundEnabled,
        surfaceColor = surfaceColor,
        opacity = preferences.drawerSearchBarOpacity,
        blurDp = preferences.drawerSearchBarBlurDp
    )
    return contrastingInkColorForLuminance(blendedLum)
}

@Composable
fun searchBarContentColor(preferences: LauncherPreferences): Color {
    val wallpaperLum = rememberAdaptiveWallpaperLuminance(
        style = preferences.wallpaperStyle,
        customWallpaperUri = preferences.customWallpaperUri
    )
    val enabled = if (preferences.searchBarMatchDock) {
        preferences.dockBackgroundEnabled
    } else {
        preferences.searchBarBackgroundEnabled
    }
    val hex = if (preferences.searchBarMatchDock) {
        preferences.dockBackgroundColorHex
    } else {
        preferences.searchBarColorHex
    }
    val opacity = if (preferences.searchBarMatchDock) {
        preferences.dockBackgroundOpacity
    } else {
        preferences.searchBarOpacity
    }
    val blurDp = if (preferences.searchBarMatchDock) {
        preferences.dockBackgroundBlurDp
    } else {
        preferences.searchBarBlurDp
    }
    val surfaceColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainer
    val blendedLum = effectiveSurfaceLuminance(
        backdropLuminance = wallpaperLum,
        backgroundEnabled = enabled,
        surfaceColor = surfaceColor,
        opacity = opacity,
        blurDp = blurDp
    )
    return contrastingInkColorForLuminance(blendedLum).copy(alpha = 0.92f)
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
    customWallpaperUri: String? = null,
    backgroundBlurDp: Float = 0f
): Color {
    val backdropLum = if (wallpaperStyle != null) {
        rememberAdaptiveWallpaperLuminance(wallpaperStyle, customWallpaperUri)
    } else {
        MaterialTheme.colorScheme.background.luminance()
    }
    val surfaceColor = backgroundColorHex?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceContainer
    val blendedLum = effectiveSurfaceLuminance(
        backdropLuminance = backdropLum,
        backgroundEnabled = backgroundEnabled,
        surfaceColor = surfaceColor,
        opacity = backgroundOpacity,
        blurDp = backgroundBlurDp
    )
    return contrastingInkColorForLuminance(blendedLum)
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

    val blurOpacityFactor = (clampedOpacity / 0.25f).coerceIn(0f, 1f)
    val systemGradientBrush = remember(useFrosted, systemColors, fallbackSurfaceHigh, blurOpacityFactor) {
        if (useFrosted && systemColors != null) {
            Brush.linearGradient(
                colors = listOf(
                    systemColors.first.copy(alpha = 0.42f * blurOpacityFactor),
                    fallbackSurfaceHigh.copy(alpha = 0.65f * blurOpacityFactor),
                    systemColors.third.copy(alpha = 0.36f * blurOpacityFactor)
                )
            )
        } else {
            null
        }
    }
    val duskGradientBrush = remember(useFrosted, wallpaperStyle, fallbackPrimary, fallbackBg, fallbackSurfaceHigh, blurOpacityFactor) {
        if (useFrosted && wallpaperStyle == WallpaperStyle.GRADIENT_DUSK) {
            Brush.verticalGradient(
                colors = listOf(
                    fallbackPrimary.copy(alpha = 0.28f * blurOpacityFactor),
                    fallbackBg.copy(alpha = 0.55f * blurOpacityFactor),
                    fallbackSurfaceHigh.copy(alpha = 0.45f * blurOpacityFactor)
                )
            )
        } else {
            null
        }
    }
    val frostTintBrush = remember(useFrosted, baseColor, clampedOpacity) {
        if (useFrosted) {
            val frostTintAlpha = (clampedOpacity * 0.78f).coerceIn(0.10f, 0.90f)
            Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = (frostTintAlpha * 1.12f).coerceAtMost(0.95f)),
                    baseColor.copy(alpha = frostTintAlpha),
                    baseColor.copy(alpha = (frostTintAlpha * 0.88f).coerceAtMost(0.95f))
                )
            )
        } else {
            null
        }
    }
    val sheenBrush = remember(useFrosted, baseColor, clampedBlur, clampedOpacity) {
        if (useFrosted) {
            val blurStrength = (clampedBlur / 24f).coerceIn(0.15f, 1f)
            val sheenBase = if (baseColor.luminance() > 0.5f) {
                Color.White
            } else {
                Color.White.copy(alpha = 0.85f)
            }
            Brush.verticalGradient(
                colors = listOf(
                    sheenBase.copy(alpha = 0.20f * blurStrength * (1f - (clampedOpacity * 0.25f))),
                    sheenBase.copy(alpha = 0.05f * blurStrength),
                    sheenBase.copy(alpha = 0.12f * blurStrength)
                )
            )
        } else {
            null
        }
    }
    val solidFillColor = remember(baseColor, clampedOpacity) { baseColor.copy(alpha = clampedOpacity) }

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                if (useFrosted) {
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
                    } else if (systemGradientBrush != null) {
                        drawRect(brush = systemGradientBrush)
                    } else if (duskGradientBrush != null) {
                        drawRect(brush = duskGradientBrush)
                    }

                    if (frostTintBrush != null) {
                        drawRect(brush = frostTintBrush)
                    }
                    if (sheenBrush != null) {
                        drawRect(brush = sheenBrush)
                    }
                } else if (clampedOpacity > 0.005f) {
                    drawRect(color = solidFillColor)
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
