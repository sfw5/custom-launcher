package com.example.ui.components

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.SystemWidgetProviderItem
import com.example.model.BuiltInWidgetType
import com.example.model.HelpTipKeys
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.LauncherPreferences
import com.example.model.TypographyPreset
import com.example.ui.theme.DockColorSwatches
import com.example.ui.theme.IconLabelColorSwatches
import com.example.viewmodel.LauncherViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

sealed interface CustomizeTarget {
    val targetBoundsInRoot: Rect?

    data class Widget(
        val widgetId: String,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class Dock(
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class HomeFolder(
        val folderId: String,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class DrawerSearchBar(
        val searchAtBottom: Boolean,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class DrawerCategoryBackdrop(
        val folderId: String,
        val folderName: String,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget
}

private data class SurfaceStyleSnapshot(
    val key: String,
    val title: String,
    val sectionHeading: String,
    val resetButtonLabel: String,
    val backgroundEnabled: Boolean,
    val useWallpaper: Boolean = false,
    val backgroundColorHex: Long?,
    val backgroundOpacity: Float,
    val backgroundBlurDp: Float,
    val cornerRadiusDp: Int,
    val showBorder: Boolean,
    val borderColorHex: Long?,
    val borderWidthDp: Float
)

/**
 * Unified, non-overlapping floating customization panel for Widgets, Persistent Search Bar,
 * Dock, and Folders. Automatically measures available clearance above vs below the edited element
 * so the sheet NEVER covers the surface being styled.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetCustomizeSheet(
    target: CustomizeTarget,
    preferences: LauncherPreferences,
    viewModel: LauncherViewModel,
    onDissolveHomeFolder: ((String) -> Unit)? = null,
    onDeleteHomeFolder: ((String) -> Unit)? = null,
    onOpenAppearanceTheme: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val widgetItem = if (target is CustomizeTarget.Widget) {
        preferences.widgets.firstOrNull { it.id == target.widgetId }
    } else null

    val homeFolder = if (target is CustomizeTarget.HomeFolder) {
        preferences.homeFolders[target.folderId]
    } else null

    if (target is CustomizeTarget.Widget && widgetItem == null) {
        LaunchedEffect(target) { onDismiss() }
        return
    }
    if (target is CustomizeTarget.HomeFolder && homeFolder == null) {
        LaunchedEffect(target) { onDismiss() }
        return
    }

    BackHandler(onBack = onDismiss)

    val snapshot: SurfaceStyleSnapshot = when (target) {
        is CustomizeTarget.Widget -> {
            val w = widgetItem!!
            SurfaceStyleSnapshot(
                key = "widget_${w.id}",
                title = "Customize ${w.builtInType?.title ?: w.providerLabel ?: "Widget"}",
                sectionHeading = "Widget Design",
                resetButtonLabel = "Reset Widget",
                backgroundEnabled = w.backgroundEnabled,
                backgroundColorHex = w.backgroundColorHex,
                backgroundOpacity = w.backgroundOpacity,
                backgroundBlurDp = w.backgroundBlurDp,
                cornerRadiusDp = w.cornerRadiusDp,
                showBorder = w.showBorder,
                borderColorHex = w.borderColorHex,
                borderWidthDp = w.borderWidthDp
            )
        }
        is CustomizeTarget.Dock -> SurfaceStyleSnapshot(
            key = "dock",
            title = "Customize Dock",
            sectionHeading = "Dock Design",
            resetButtonLabel = "Reset Dock",
            backgroundEnabled = preferences.dockBackgroundEnabled,
            backgroundColorHex = preferences.dockBackgroundColorHex,
            backgroundOpacity = preferences.dockBackgroundOpacity,
            backgroundBlurDp = preferences.dockBackgroundBlurDp,
            cornerRadiusDp = preferences.dockCornerRadiusDp,
            showBorder = preferences.dockShowBorder,
            borderColorHex = preferences.dockBorderColorHex,
            borderWidthDp = preferences.dockBorderWidthDp
        )
        is CustomizeTarget.HomeFolder -> {
            val openStyle = homeFolder!!.openStyle ?: preferences.homeFolderOpenStyle
            if (openStyle == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN) {
                SurfaceStyleSnapshot(
                    key = "home_folder_full_${target.folderId}",
                    title = "Customize ${homeFolder.name}",
                    sectionHeading = "Design",
                    resetButtonLabel = "Reset",
                    backgroundEnabled = preferences.fullscreenFolderBackgroundEnabled,
                    useWallpaper = preferences.fullscreenFolderUseWallpaper,
                    backgroundColorHex = preferences.fullscreenFolderColorHex ?: homeFolder.colorHex,
                    backgroundOpacity = preferences.fullscreenFolderBackgroundOpacity,
                    backgroundBlurDp = preferences.fullscreenFolderBackgroundBlurDp,
                    cornerRadiusDp = preferences.fullscreenFolderCornerRadiusDp,
                    showBorder = preferences.fullscreenFolderShowBorder,
                    borderColorHex = preferences.fullscreenFolderBorderColorHex,
                    borderWidthDp = preferences.fullscreenFolderBorderWidthDp
                )
            } else {
                val folderRadiusAsDp = (((preferences.drawerFolderCornerRadiusDp - 6).coerceAtLeast(0) / 44f) * 36f)
                    .roundToInt().coerceIn(0, 36)
                SurfaceStyleSnapshot(
                    key = "home_folder_${target.folderId}",
                    title = "Customize ${homeFolder.name}",
                    sectionHeading = "Design",
                    resetButtonLabel = "Reset",
                    backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                    useWallpaper = false,
                    backgroundColorHex = homeFolder.colorHex ?: preferences.drawerFolderColorHex,
                    backgroundOpacity = preferences.drawerFolderBackgroundOpacity,
                    backgroundBlurDp = preferences.drawerFolderBackgroundBlurDp,
                    cornerRadiusDp = folderRadiusAsDp,
                    showBorder = preferences.drawerFolderShowBorder,
                    borderColorHex = preferences.drawerFolderBorderColorHex,
                    borderWidthDp = preferences.drawerFolderBorderWidthDp
                )
            }
        }
        is CustomizeTarget.DrawerSearchBar -> SurfaceStyleSnapshot(
            key = "drawer_search_bar",
            title = "Customize Drawer Search Bar",
            sectionHeading = "Search Bar Design",
            resetButtonLabel = "Reset Bar",
            backgroundEnabled = preferences.drawerSearchBarBackgroundEnabled,
            backgroundColorHex = preferences.drawerSearchBarColorHex,
            backgroundOpacity = preferences.drawerSearchBarOpacity,
            backgroundBlurDp = preferences.drawerSearchBarBlurDp,
            cornerRadiusDp = preferences.drawerSearchBarCornerRadiusDp,
            showBorder = preferences.drawerSearchBarShowBorder,
            borderColorHex = preferences.drawerSearchBarBorderColorHex,
            borderWidthDp = preferences.drawerSearchBarBorderWidthDp
        )
        is CustomizeTarget.DrawerCategoryBackdrop -> SurfaceStyleSnapshot(
            key = "drawer_category_backdrop",
            title = "Customize ${target.folderName} Backdrop",
            sectionHeading = "Folder Backdrop",
            resetButtonLabel = "Reset Backdrop",
            backgroundEnabled = preferences.drawerCategoryBgEnabled,
            useWallpaper = preferences.drawerCategoryBgUseWallpaper,
            backgroundColorHex = preferences.drawerCategoryBgColorHex,
            backgroundOpacity = preferences.drawerCategoryBgOpacity,
            backgroundBlurDp = preferences.drawerCategoryBgBlurDp,
            cornerRadiusDp = 24,
            showBorder = false,
            borderColorHex = null,
            borderWidthDp = 1f
        )
    }

    // Smooth local slider drafts so continuous drags never snap backward during async DataStore writes
    var opacityDraft by remember(snapshot.key) { mutableFloatStateOf(snapshot.backgroundOpacity) }
    var isDraggingOpacity by remember(snapshot.key) { mutableStateOf(false) }
    LaunchedEffect(snapshot.backgroundOpacity, isDraggingOpacity) {
        if (!isDraggingOpacity) opacityDraft = snapshot.backgroundOpacity
    }

    var blurDraft by remember(snapshot.key) { mutableFloatStateOf(snapshot.backgroundBlurDp) }
    var isDraggingBlur by remember(snapshot.key) { mutableStateOf(false) }
    LaunchedEffect(snapshot.backgroundBlurDp, isDraggingBlur) {
        if (!isDraggingBlur) blurDraft = snapshot.backgroundBlurDp
    }

    var cornerRadiusDraft by remember(snapshot.key) { mutableFloatStateOf(snapshot.cornerRadiusDp.toFloat()) }
    var isDraggingCornerRadius by remember(snapshot.key) { mutableStateOf(false) }
    LaunchedEffect(snapshot.cornerRadiusDp, isDraggingCornerRadius) {
        if (!isDraggingCornerRadius) cornerRadiusDraft = snapshot.cornerRadiusDp.toFloat()
    }

    var borderWidthDraft by remember(snapshot.key) { mutableFloatStateOf(snapshot.borderWidthDp) }
    var isDraggingBorderWidth by remember(snapshot.key) { mutableStateOf(false) }
    LaunchedEffect(snapshot.borderWidthDp, isDraggingBorderWidth) {
        if (!isDraggingBorderWidth) borderWidthDraft = snapshot.borderWidthDp
    }

    var textSizeDraft by remember(snapshot.key) { mutableFloatStateOf(widgetItem?.textSizeScale ?: 1f) }
    var isDraggingTextSize by remember(snapshot.key) { mutableStateOf(false) }
    LaunchedEffect(widgetItem?.textSizeScale, isDraggingTextSize) {
        if (!isDraggingTextSize && widgetItem != null) textSizeDraft = widgetItem.textSizeScale
    }

    var justSyncedAll by remember(snapshot.key) { mutableStateOf(false) }

    val isFolderTarget = target is CustomizeTarget.HomeFolder
    val isCategoryBackdropTarget = target is CustomizeTarget.DrawerCategoryBackdrop
    val isUniversalBackdropActive = preferences.appearanceHomeSyncEnabled || preferences.syncAllWidgetBackgrounds
    val categoryBackdropOptionsEnabled = !isCategoryBackdropTarget || !isUniversalBackdropActive || preferences.drawerCategoryBgOverwrite
    val isFullscreenFolder = target is CustomizeTarget.HomeFolder &&
        ((homeFolder?.openStyle ?: preferences.homeFolderOpenStyle) == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN)
    val isPopupFolderTarget = isFolderTarget && !isFullscreenFolder
    val sheetContext = LocalContext.current
    val categoryBgPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                sheetContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setDrawerCategoryBgCustomWallpaperUri(uri.toString())
        }
    }

    fun applyBackgroundEnabled(enabled: Boolean) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundEnabled(target.widgetId, enabled)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundEnabled(enabled)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundEnabled(enabled)
                } else {
                    viewModel.setDrawerFolderBackgroundEnabled(enabled)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarBackgroundEnabled(enabled)
            is CustomizeTarget.DrawerCategoryBackdrop -> viewModel.setDrawerCategoryBgEnabled(enabled)
        }
    }

    fun applyBackgroundColor(hex: Long?) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundColorHex(target.widgetId, hex)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundColorHex(hex)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderColorHex(hex)
                } else {
                    viewModel.setDrawerFolderColorHex(hex)
                }
                viewModel.setHomeFolderColor(target.folderId, null)
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarColorHex(hex)
            is CustomizeTarget.DrawerCategoryBackdrop -> viewModel.setDrawerCategoryBgColorHex(hex)
        }
    }

    fun applyBackgroundOpacity(opacity: Float) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundOpacity(target.widgetId, opacity)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundOpacity(opacity)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundOpacity(opacity)
                } else {
                    viewModel.setDrawerFolderBackgroundOpacity(opacity)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarOpacity(opacity)
            is CustomizeTarget.DrawerCategoryBackdrop -> viewModel.setDrawerCategoryBgOpacity(opacity)
        }
    }

    fun applyBackgroundBlur(blurDp: Float) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundBlurDp(target.widgetId, blurDp)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundBlurDp(blurDp)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundBlurDp(blurDp)
                } else {
                    viewModel.setDrawerFolderBackgroundBlurDp(blurDp)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarBlurDp(blurDp)
            is CustomizeTarget.DrawerCategoryBackdrop -> viewModel.setDrawerCategoryBgBlurDp(blurDp)
        }
    }

    fun applyCornerRadius(radiusDp: Int) {
        justSyncedAll = false
        val clamped = radiusDp.coerceIn(0, 36)
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemCornerRadiusDp(target.widgetId, clamped)
            is CustomizeTarget.Dock -> viewModel.setDockCornerRadiusDp(clamped)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderCornerRadiusDp(clamped)
                } else {
                    val pct = ((clamped / 36f) * 44f + 6f).roundToInt().coerceIn(6, 50)
                    viewModel.setDrawerFolderCornerRadiusDp(pct)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarCornerRadiusDp(clamped)
            is CustomizeTarget.DrawerCategoryBackdrop -> Unit
        }
    }

    fun applyShowBorder(show: Boolean) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemShowBorder(target.widgetId, show)
            is CustomizeTarget.Dock -> viewModel.setDockShowBorder(show)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderShowBorder(show)
                } else {
                    viewModel.setDrawerFolderShowBorder(show)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarShowBorder(show)
            is CustomizeTarget.DrawerCategoryBackdrop -> Unit
        }
    }

    fun applyBorderColor(hex: Long?) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBorderColorHex(target.widgetId, hex)
            is CustomizeTarget.Dock -> viewModel.setDockBorderColorHex(hex)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBorderColorHex(hex)
                } else {
                    viewModel.setDrawerFolderBorderColorHex(hex)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarBorderColorHex(hex)
            is CustomizeTarget.DrawerCategoryBackdrop -> Unit
        }
    }

    fun applyBorderWidth(widthDp: Float) {
        justSyncedAll = false
        val clamped = widthDp.coerceIn(0.5f, 5f)
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBorderWidthDp(target.widgetId, clamped)
            is CustomizeTarget.Dock -> viewModel.setDockBorderWidthDp(clamped)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBorderWidthDp(clamped)
                } else {
                    viewModel.setDrawerFolderBorderWidthDp(clamped)
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.setDrawerSearchBarBorderWidthDp(clamped)
            is CustomizeTarget.DrawerCategoryBackdrop -> Unit
        }
    }

    fun applyPreset(
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int,
        showBorder: Boolean,
        colorHex: Long? = null,
        updateColor: Boolean = false,
        useWallpaper: Boolean = false
    ) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> {
                viewModel.applyWidgetDesignPreset(
                    widgetId = target.widgetId,
                    backgroundEnabled = backgroundEnabled,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusDp = cornerRadiusDp,
                    showBorder = showBorder
                )
                if (updateColor) {
                    viewModel.setWidgetItemBackgroundColorHex(target.widgetId, colorHex)
                }
            }
            is CustomizeTarget.Dock -> {
                viewModel.applyDockDesignPreset(
                    backgroundEnabled = backgroundEnabled,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusDp = cornerRadiusDp,
                    showBorder = showBorder
                )
                if (updateColor) {
                    viewModel.setDockBackgroundColorHex(colorHex)
                }
            }
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.applyFullscreenFolderDesignPreset(
                        backgroundEnabled = backgroundEnabled,
                        useWallpaper = useWallpaper,
                        opacity = opacity,
                        blurDp = blurDp,
                        cornerRadiusDp = cornerRadiusDp,
                        showBorder = showBorder
                    )
                    if (updateColor) {
                        viewModel.setFullscreenFolderColorHex(colorHex)
                        viewModel.setHomeFolderColor(target.folderId, null)
                    }
                } else {
                    viewModel.applyFolderDesignPreset(
                        backgroundEnabled = backgroundEnabled,
                        opacity = opacity,
                        blurDp = blurDp,
                        cornerRadiusPct = null,
                        showBorder = showBorder,
                        colorHex = colorHex,
                        updateColor = updateColor
                    )
                    if (updateColor) {
                        viewModel.setHomeFolderColor(target.folderId, null)
                    }
                }
            }
            is CustomizeTarget.DrawerSearchBar -> {
                viewModel.applyDrawerSearchBarDesignPreset(
                    backgroundEnabled = backgroundEnabled,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusDp = cornerRadiusDp,
                    showBorder = showBorder
                )
                if (updateColor) {
                    viewModel.setDrawerSearchBarColorHex(colorHex)
                }
            }
            is CustomizeTarget.DrawerCategoryBackdrop -> {
                viewModel.applyDrawerCategoryBgPreset(
                    backgroundEnabled = backgroundEnabled,
                    useWallpaper = useWallpaper,
                    opacity = opacity,
                    blurDp = blurDp
                )
            }
        }
    }

    fun resetTargetStyle() {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.resetWidgetStyle(target.widgetId)
            is CustomizeTarget.Dock -> viewModel.resetDockStyle()
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.resetFullscreenFolderStyle()
                } else {
                    viewModel.resetDrawerFolderStyle()
                }
            }
            is CustomizeTarget.DrawerSearchBar -> viewModel.resetDrawerSearchBarStyle()
            is CustomizeTarget.DrawerCategoryBackdrop -> viewModel.resetDrawerCategoryBgStyle()
        }
    }

    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeightDp = maxHeight
        val bounds = target.targetBoundsInRoot

        // Compute non-overlapping side & exact available vertical clearance so the popup never covers the target
        val (dockAtTop, maxSheetHeight) = remember(target, bounds, screenHeightDp, preferences.gridRows, widgetItem?.cellRow, widgetItem?.rowSpan) {
            when (target) {
                is CustomizeTarget.Dock -> {
                    val clearance = if (bounds != null && bounds.top > 0f) {
                        with(density) { bounds.top.toDp() } - 36.dp
                    } else {
                        screenHeightDp * 0.56f
                    }
                    true to clearance.coerceIn(220.dp, 420.dp)
                }
                is CustomizeTarget.DrawerSearchBar -> {
                    val clearance = if (bounds != null && bounds.height > 0f) {
                        if (target.searchAtBottom) {
                            with(density) { bounds.top.toDp() } - 32.dp
                        } else {
                            screenHeightDp - with(density) { bounds.bottom.toDp() } - 32.dp
                        }
                    } else {
                        screenHeightDp * 0.56f
                    }
                    target.searchAtBottom to clearance.coerceIn(220.dp, 420.dp)
                }
                is CustomizeTarget.Widget,
                is CustomizeTarget.HomeFolder,
                is CustomizeTarget.DrawerCategoryBackdrop -> {
                    if (bounds != null && bounds.height > 0f) {
                        val topSpace = with(density) { bounds.top.toDp() } - 28.dp
                        val bottomSpace = screenHeightDp - with(density) { bounds.bottom.toDp() } - 28.dp
                        val placeAtTop = topSpace >= bottomSpace
                        val available = (if (placeAtTop) topSpace else bottomSpace) - 12.dp
                        placeAtTop to available.coerceIn(190.dp, 420.dp)
                    } else if (widgetItem != null) {
                        val maxRows = preferences.gridRows.coerceIn(4, 6)
                        val centerRow = widgetItem.cellRow + (widgetItem.rowSpan / 2f)
                        val placeAtTop = centerRow >= (maxRows / 2f)
                        val maxH = (screenHeightDp * 0.44f).coerceIn(220.dp, 380.dp)
                        placeAtTop to maxH
                    } else {
                        false to (screenHeightDp * 0.46f).coerceIn(220.dp, 380.dp)
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = if (dockAtTop) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .windowInsetsPadding(if (dockAtTop) WindowInsets.statusBars else WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = maxSheetHeight)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .testTag("widget_customize_sheet")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snapshot.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("widget_customize_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close customization"
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        // Helpful backdrop customization tip
                        if (HelpTipKeys.CUSTOMIZE_BACKDROPS !in preferences.dismissedHelpTips) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("customize_backdrops_helpful_tip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "All Backdrops can be customized together in the Still Settings app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onOpenAppearanceTheme != null) {
                                        TextButton(
                                            onClick = {
                                                onDismiss()
                                                onOpenAppearanceTheme()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("customize_open_settings_button")
                                        ) {
                                            Text("Settings", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.dismissHelpTip(HelpTipKeys.CUSTOMIZE_BACKDROPS) },
                                        modifier = Modifier.testTag("customize_backdrops_helpful_tip_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Dismiss tip",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Home Folder display mode (Fullscreen vs Window Popup)
                        if (target is CustomizeTarget.HomeFolder && homeFolder != null) {
                            val currentOpenStyle = homeFolder.openStyle ?: preferences.homeFolderOpenStyle
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("customize_folder_open_style_row")
                            ) {
                                FilterChip(
                                    selected = currentOpenStyle == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN,
                                    onClick = {
                                        viewModel.setHomeFolderOpenStyle(
                                            target.folderId,
                                            HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                                        )
                                    },
                                    label = { Text(HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN.displayName) },
                                    modifier = Modifier.testTag("customize_folder_open_immersive")
                                )
                                FilterChip(
                                    selected = currentOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP,
                                    onClick = {
                                        viewModel.setHomeFolderOpenStyle(
                                            target.folderId,
                                            HomeFolderOpenStyle.WINDOW_POPUP
                                        )
                                    },
                                    label = { Text(HomeFolderOpenStyle.WINDOW_POPUP.displayName) },
                                    modifier = Modifier.testTag("customize_folder_open_window")
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (currentOpenStyle == HomeFolderOpenStyle.WINDOW_POPUP) {
                                Text(
                                    text = "Popup Width (${preferences.windowFolderWidthPercent}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.windowFolderWidthPercent.coerceIn(48, 92).toFloat(),
                                    onValueChange = { viewModel.setWindowFolderWidthPercent(it.roundToInt()) },
                                    valueRange = 48f..92f,
                                    modifier = Modifier.testTag("customize_folder_width_slider")
                                )
                                Text(
                                    text = "Popup Max Height (${preferences.windowFolderHeightPercent}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.windowFolderHeightPercent.coerceIn(28, 76).toFloat(),
                                    onValueChange = { viewModel.setWindowFolderHeightPercent(it.roundToInt()) },
                                    valueRange = 28f..76f,
                                    modifier = Modifier.testTag("customize_folder_height_slider")
                                )
                            } else {
                                Text(
                                    text = "Fullscreen Width (${preferences.fullscreenFolderWidthPercent}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.fullscreenFolderWidthPercent.coerceIn(65, 100).toFloat(),
                                    onValueChange = { viewModel.setFullscreenFolderWidthPercent(it.roundToInt()) },
                                    valueRange = 65f..100f,
                                    modifier = Modifier.testTag("customize_folder_width_slider")
                                )
                                Text(
                                    text = "Fullscreen Height (${preferences.fullscreenFolderHeightPercent}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = preferences.fullscreenFolderHeightPercent.coerceIn(50, 100).toFloat(),
                                    onValueChange = { viewModel.setFullscreenFolderHeightPercent(it.roundToInt()) },
                                    valueRange = 50f..100f,
                                    modifier = Modifier.testTag("customize_folder_height_slider")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // --- Unified Surface Design Section ---
                        Text(
                            text = snapshot.sectionHeading,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (target is CustomizeTarget.Widget) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Widgets can be themed in the Appearance tab of Still Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("widget_design_home_theme_hint")
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        if (isCategoryBackdropTarget && isUniversalBackdropActive) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (preferences.drawerCategoryBgOverwrite) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .testTag(
                                        if (preferences.drawerCategoryBgOverwrite) {
                                            "customize_category_bg_overwrite_banner"
                                        } else {
                                            "customize_category_bg_disabled_notice"
                                        }
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setDrawerCategoryBgOverwrite(!preferences.drawerCategoryBgOverwrite)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Overwrite",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Managed by Universal Backdrop. Toggle on to customize Folder Backdrop independently.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = preferences.drawerCategoryBgOverwrite,
                                        onCheckedChange = viewModel::setDrawerCategoryBgOverwrite,
                                        modifier = Modifier.testTag("customize_category_bg_overwrite_toggle")
                                    )
                                }
                            }
                        }

                        if (!isCategoryBackdropTarget) {
                        val isWallpaper = isFullscreenFolder && snapshot.useWallpaper
                        val isOutline = !isWallpaper &&
                            snapshot.showBorder &&
                            (!snapshot.backgroundEnabled ||
                                (snapshot.backgroundOpacity <= 0.01f && snapshot.backgroundBlurDp <= 0.5f))
                        val isSolid = !isWallpaper &&
                            !isOutline &&
                            snapshot.backgroundEnabled &&
                            snapshot.backgroundBlurDp <= 0.5f
                        val isFrosted = !isWallpaper &&
                            !isOutline &&
                            snapshot.backgroundEnabled &&
                            snapshot.backgroundBlurDp > 0.5f
                        val isClear = !isWallpaper &&
                            !snapshot.backgroundEnabled &&
                            !snapshot.showBorder

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("customize_widget_design_presets")
                        ) {
                            FilterChip(
                                selected = isFrosted,
                                onClick = {
                                    applyPreset(
                                        backgroundEnabled = true,
                                        opacity = 0.34f,
                                        blurDp = 10f,
                                        cornerRadiusDp = if (isFullscreenFolder) 0 else 22,
                                        showBorder = if (isFullscreenFolder) false else true,
                                        useWallpaper = false
                                    )
                                },
                                label = { Text("Frosted") },
                                modifier = Modifier.testTag("customize_widget_preset_frosted")
                            )
                            FilterChip(
                                selected = isSolid,
                                onClick = {
                                    applyPreset(
                                        backgroundEnabled = true,
                                        opacity = 1.0f,
                                        blurDp = 0f,
                                        cornerRadiusDp = if (isFullscreenFolder) 0 else 18,
                                        showBorder = if (isFullscreenFolder) false else true,
                                        colorHex = 0xFFF4F1EAL,
                                        updateColor = true,
                                        useWallpaper = false
                                    )
                                },
                                label = { Text("Solid") },
                                modifier = Modifier.testTag("customize_widget_preset_solid")
                            )
                            FilterChip(
                                selected = isOutline,
                                onClick = {
                                    applyPreset(
                                        backgroundEnabled = true,
                                        opacity = 0f,
                                        blurDp = 0f,
                                        cornerRadiusDp = if (isFullscreenFolder) 0 else 22,
                                        showBorder = true,
                                        useWallpaper = false
                                    )
                                },
                                label = { Text("Outline") },
                                modifier = Modifier.testTag("customize_widget_preset_outline")
                            )
                            if (target is CustomizeTarget.Widget || isFullscreenFolder) {
                                FilterChip(
                                    selected = isClear,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = false,
                                            opacity = 0f,
                                            blurDp = 0f,
                                            cornerRadiusDp = if (isFullscreenFolder) 0 else snapshot.cornerRadiusDp,
                                            showBorder = false,
                                            useWallpaper = false
                                        )
                                    },
                                    label = { Text("Clear") },
                                    modifier = Modifier.testTag("customize_widget_preset_clear")
                                )
                            }
                            if (isFullscreenFolder) {
                                FilterChip(
                                    selected = isWallpaper,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = true,
                                            opacity = 0f,
                                            blurDp = 0f,
                                            cornerRadiusDp = 0,
                                            showBorder = false,
                                            useWallpaper = true
                                        )
                                    },
                                    label = { Text("Wallpaper") },
                                    modifier = Modifier.testTag("customize_widget_preset_wallpaper")
                                )
                            }

                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (!isPopupFolderTarget) {
                            val isWidget = target is CustomizeTarget.Widget
                            Box(modifier = Modifier.testTag("widget_remove_background_toggle")) {
                                CustomizeToggleRow(
                                    title = if (isWidget) "Backdrop" else "Show Backdrop",
                                    subtitle = if (isWidget) "Turn off to remove backdrop" else "Turn off for a transparent surface over wallpaper",
                                    checked = snapshot.backgroundEnabled,
                                    onCheckedChange = ::applyBackgroundEnabled,
                                    modifier = Modifier.testTag("customize_bg_enabled_toggle")
                                )
                            }
                        }

                        // Outline preset for Window Popup Folders: Border Width at the top right under Outline,
                        // Folder Color wired directly to border color, and no Folder Border toggle.
                        if (isPopupFolderTarget && isOutline) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Border Width (${String.format(Locale.US, "%.1f", borderWidthDraft)} dp)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = borderWidthDraft,
                                onValueChange = { width ->
                                    isDraggingBorderWidth = true
                                    borderWidthDraft = width
                                    applyBorderWidth(width)
                                },
                                onValueChangeFinished = {
                                    isDraggingBorderWidth = false
                                    applyBorderWidth(borderWidthDraft)
                                },
                                valueRange = 0.5f..5f,
                                modifier = Modifier.testTag("customize_widget_border_width_slider")
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Color",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            CustomizeColorRow(
                                selectedHex = snapshot.borderColorHex ?: snapshot.backgroundColorHex,
                                onSelectHex = { hex ->
                                    applyBorderColor(hex)
                                    applyBackgroundColor(hex)
                                },
                                rowTag = "customize_color_row",
                                itemTagPrefix = "customize_color_"
                            )
                        }

                        val showColorControls = if (isPopupFolderTarget) {
                            isFrosted || isSolid
                        } else {
                            !isOutline && snapshot.backgroundEnabled
                        }
                        val showOpacityControls = if (isPopupFolderTarget) {
                            isFrosted || isSolid
                        } else {
                            !isOutline && snapshot.backgroundEnabled
                        }
                        val showBlurControls = if (isPopupFolderTarget) {
                            isFrosted
                        } else {
                            !isOutline && snapshot.backgroundEnabled && (!isSolid || isWallpaper)
                        }

                        if (showColorControls) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    isWallpaper -> "Tint Overlay"
                                    isPopupFolderTarget -> "Color"
                                    else -> "Backdrop Color"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            CustomizeColorRow(
                                selectedHex = snapshot.backgroundColorHex,
                                onSelectHex = ::applyBackgroundColor,
                                rowTag = "customize_color_row",
                                itemTagPrefix = "customize_color_"
                            )
                        }

                        if (showOpacityControls) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${if (isWallpaper) "Tint Opacity" else "Backdrop Opacity"} (${(opacityDraft * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = opacityDraft,
                                onValueChange = { opacity ->
                                    isDraggingOpacity = true
                                    opacityDraft = opacity
                                    applyBackgroundOpacity(opacity)
                                },
                                onValueChangeFinished = {
                                    isDraggingOpacity = false
                                    applyBackgroundOpacity(opacityDraft)
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("customize_opacity_slider")
                            )
                        }

                        if (showBlurControls) {
                            Text(
                                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    "Backdrop Blur (${blurDraft.roundToInt()} dp)"
                                } else {
                                    "Backdrop Blur (${blurDraft.roundToInt()} dp · Soft frost on Android 12+)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = blurDraft.coerceIn(if (isPopupFolderTarget) 1f else 0f, 24f),
                                onValueChange = { blur ->
                                    isDraggingBlur = true
                                    blurDraft = blur
                                    applyBackgroundBlur(blur)
                                },
                                onValueChangeFinished = {
                                    isDraggingBlur = false
                                    applyBackgroundBlur(blurDraft)
                                },
                                valueRange = if (isPopupFolderTarget) 1f..24f else 0f..24f,
                                modifier = Modifier.testTag("customize_blur_slider")
                            )
                        }

                        if (snapshot.backgroundEnabled || isFullscreenFolder || (isPopupFolderTarget && isOutline)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Corner Radius (${cornerRadiusDraft.roundToInt()} dp)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = cornerRadiusDraft,
                                onValueChange = { radius ->
                                    isDraggingCornerRadius = true
                                    cornerRadiusDraft = radius
                                    if (abs(radius.roundToInt() - snapshot.cornerRadiusDp) >= 1) {
                                        applyCornerRadius(radius.roundToInt())
                                    }
                                },
                                onValueChangeFinished = {
                                    isDraggingCornerRadius = false
                                    applyCornerRadius(cornerRadiusDraft.roundToInt())
                                },
                                valueRange = 0f..36f,
                                modifier = Modifier.testTag("customize_widget_corner_radius_slider")
                            )
                        }

                        if (!(isPopupFolderTarget && isOutline)) {
                            CustomizeToggleRow(
                                title = "Border",
                                subtitle = if (isFolderTarget) "Show an edge outline" else "Show an edge outline around this element",
                                checked = snapshot.showBorder,
                                onCheckedChange = ::applyShowBorder,
                                modifier = Modifier.testTag("customize_widget_border_toggle")
                            )

                            if (snapshot.showBorder) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Border Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                CustomizeBorderColorRow(
                                    selectedHex = snapshot.borderColorHex,
                                    disabledHex = if (isPopupFolderTarget && isSolid) snapshot.backgroundColorHex else null,
                                    onSelectHex = ::applyBorderColor
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Border Width (${String.format(Locale.US, "%.1f", borderWidthDraft)} dp)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = borderWidthDraft,
                                    onValueChange = { width ->
                                        isDraggingBorderWidth = true
                                        borderWidthDraft = width
                                        applyBorderWidth(width)
                                    },
                                    onValueChangeFinished = {
                                        isDraggingBorderWidth = false
                                        applyBorderWidth(borderWidthDraft)
                                    },
                                    valueRange = 0.5f..5f,
                                    modifier = Modifier.testTag("customize_widget_border_width_slider")
                                )
                            }
                        }
                        } else if (categoryBackdropOptionsEnabled) {
                            val catUseWallpaper = preferences.drawerCategoryBgUseWallpaper
                            val catEnabled = preferences.drawerCategoryBgEnabled
                            val catOpacity = opacityDraft
                            val catBlur = blurDraft
                            val catClear = !catUseWallpaper && (!catEnabled || preferences.drawerCategoryBgOpacity <= 0.01f)
                            val catSolid = !catUseWallpaper && catEnabled && preferences.drawerCategoryBgOpacity > 0.01f && preferences.drawerCategoryBgBlurDp <= 0.5f
                            val catFrosted = !catUseWallpaper && catEnabled && preferences.drawerCategoryBgOpacity > 0.01f && preferences.drawerCategoryBgBlurDp > 0.5f
                            val showCatBlurSlider = !catClear && (catUseWallpaper || preferences.drawerCategoryBgBlurDp > 0.5f)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("customize_widget_design_presets")
                            ) {
                                FilterChip(
                                    selected = catFrosted,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = true,
                                            useWallpaper = false,
                                            opacity = 0.85f,
                                            blurDp = 12f,
                                            cornerRadiusDp = 24,
                                            showBorder = false
                                        )
                                    },
                                    label = { Text("Frosted") },
                                    modifier = Modifier.testTag("customize_widget_preset_frosted")
                                )
                                FilterChip(
                                    selected = catSolid,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = true,
                                            useWallpaper = false,
                                            opacity = 0.94f,
                                            blurDp = 0f,
                                            cornerRadiusDp = 24,
                                            showBorder = false
                                        )
                                    },
                                    label = { Text("Solid") },
                                    modifier = Modifier.testTag("customize_widget_preset_solid")
                                )
                                FilterChip(
                                    selected = catClear,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = false,
                                            useWallpaper = false,
                                            opacity = 0f,
                                            blurDp = 0f,
                                            cornerRadiusDp = 24,
                                            showBorder = false
                                        )
                                    },
                                    label = { Text("Clear") },
                                    modifier = Modifier.testTag("customize_widget_preset_clear")
                                )
                                FilterChip(
                                    selected = catUseWallpaper,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = true,
                                            useWallpaper = true,
                                            opacity = 0.25f,
                                            blurDp = 10f,
                                            cornerRadiusDp = 24,
                                            showBorder = false
                                        )
                                    },
                                    label = { Text("Custom Wallpaper") },
                                    modifier = Modifier.testTag("customize_widget_preset_wallpaper")
                                )
                            }

                            if (catUseWallpaper) {
                                val hasCustomCatPhoto = !preferences.drawerCategoryBgCustomWallpaperUri.isNullOrBlank()
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (hasCustomCatPhoto) {
                                        "Custom wallpaper photo active for opened category folders"
                                    } else {
                                        "Choose a custom photo wallpaper for opened category folders"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            categoryBgPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("customize_category_bg_pick_wallpaper_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoLibrary,
                                            contentDescription = "Choose custom category wallpaper",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (hasCustomCatPhoto) "Change Custom Wallpaper" else "Choose Custom Wallpaper"
                                        )
                                    }
                                    if (hasCustomCatPhoto) {
                                        TextButton(
                                            onClick = { viewModel.setDrawerCategoryBgCustomWallpaperUri(null) },
                                            modifier = Modifier.testTag("customize_category_bg_clear_wallpaper_button")
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }

                            if (catEnabled || catUseWallpaper) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (catUseWallpaper) "Tint Overlay" else "Backdrop Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                CustomizeColorRow(
                                    selectedHex = snapshot.backgroundColorHex,
                                    onSelectHex = ::applyBackgroundColor,
                                    rowTag = "customize_color_row",
                                    itemTagPrefix = "customize_color_"
                                )
                            }

                            if (!catClear) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${if (catUseWallpaper) "Tint Opacity" else "Backdrop Opacity"} (${(catOpacity * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = catOpacity.coerceIn(0f, 1f),
                                    onValueChange = { opacity ->
                                        isDraggingOpacity = true
                                        opacityDraft = opacity
                                        applyBackgroundOpacity(opacity)
                                    },
                                    onValueChangeFinished = {
                                        isDraggingOpacity = false
                                        applyBackgroundOpacity(opacityDraft)
                                    },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.testTag("customize_opacity_slider")
                                )
                            }

                            if (showCatBlurSlider) {
                                Text(
                                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        "Backdrop Blur (${catBlur.roundToInt()} dp)"
                                    } else {
                                        "Backdrop Blur (${catBlur.roundToInt()} dp · Soft frost on Android 12+)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = catBlur.coerceIn(if (catUseWallpaper) 0f else 1f, 24f),
                                    onValueChange = { blur ->
                                        isDraggingBlur = true
                                        blurDraft = blur
                                        applyBackgroundBlur(blur)
                                    },
                                    onValueChangeFinished = {
                                        isDraggingBlur = false
                                        applyBackgroundBlur(blurDraft)
                                    },
                                    valueRange = if (catUseWallpaper) 0f..24f else 1f..24f,
                                    modifier = Modifier.testTag("customize_blur_slider")
                                )
                            }
                        }

                        if (target is CustomizeTarget.Dock) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Size & Layout",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Dock Backdrop Width (${if (preferences.dockWidthPercent == 0) "Auto" else "${preferences.dockWidthPercent}%"})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = if (preferences.dockWidthPercent == 0) 35f else preferences.dockWidthPercent.coerceIn(40, 100).toFloat(),
                                onValueChange = { raw ->
                                    val v = raw.roundToInt()
                                    viewModel.setDockWidthPercent(if (v < 40) 0 else v)
                                },
                                valueRange = 35f..100f,
                                modifier = Modifier.testTag("customize_dock_width_slider")
                            )
                            Text(
                                text = "Dock Backdrop Height (${if (preferences.dockHeightDp == 0) "Auto" else "${preferences.dockHeightDp} dp"})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = if (preferences.dockHeightDp == 0) 48f else preferences.dockHeightDp.coerceIn(52, 180).toFloat(),
                                onValueChange = { raw ->
                                    val v = raw.roundToInt()
                                    viewModel.setDockHeightDp(if (v < 52) 0 else v)
                                },
                                valueRange = 48f..180f,
                                modifier = Modifier.testTag("customize_dock_height_slider")
                            )
                            Text(
                                text = "Dock Icon Size (${preferences.dockIconSizeDp} dp)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = preferences.dockIconSizeDp.coerceIn(36, 84).toFloat(),
                                onValueChange = { viewModel.setDockIconSizeDp(it.roundToInt()) },
                                valueRange = 36f..84f,
                                modifier = Modifier.testTag("customize_dock_icon_size_slider")
                            )
                        }



                        // Built-in widget text & font customization
                        if (widgetItem != null && widgetItem.builtInType != null) {
                            val w = widgetItem
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Text & Font",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("customize_widget_font_row")
                            ) {
                                FilterChip(
                                    selected = w.fontPreset == null,
                                    onClick = {
                                        justSyncedAll = false
                                        viewModel.setWidgetItemFontPreset(w.id, null)
                                    },
                                    label = { Text("Theme") },
                                    modifier = Modifier.testTag("customize_widget_font_theme")
                                )
                                 if (onOpenAppearanceTheme != null) {
                                     Text(
                                         text = "Change Theme Settings in the Appearance Tab.",
                                         style = MaterialTheme.typography.bodySmall,
                                         color = MaterialTheme.colorScheme.primary,
                                         modifier = Modifier
                                             .padding(top = 4.dp, bottom = 6.dp)
                                             .clickable {
                                                 onDismiss()
                                                 onOpenAppearanceTheme()
                                             }
                                             .testTag("customize_widget_change_theme_link")
                                     )
                                 }
                                 TypographyPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = w.fontPreset == preset,
                                        onClick = {
                                            justSyncedAll = false
                                            viewModel.setWidgetItemFontPreset(w.id, preset)
                                        },
                                        label = {
                                            Text(
                                                text = preset.displayName,
                                                fontFamily = widgetFontFamily(preset)
                                            )
                                        },
                                        modifier = Modifier.testTag("customize_widget_font_${preset.name.lowercase()}")
                                    )
                                }
                            }

                            if (w.fontPreset == null) {
                                Text(
                                    text = "Following Appearance Text & Font settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .testTag("customize_widget_using_theme_hint")
                                )
                            } else {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Text Color",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WidgetTextColorRow(
                                    selectedHex = w.textColorHex,
                                    onSelectHex = { hex ->
                                        justSyncedAll = false
                                        viewModel.setWidgetItemTextColorHex(w.id, hex)
                                    }
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Text Size (${(textSizeDraft * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = textSizeDraft,
                                    onValueChange = { scale ->
                                        justSyncedAll = false
                                        isDraggingTextSize = true
                                        textSizeDraft = scale
                                        viewModel.setWidgetItemTextSizeScale(w.id, scale)
                                    },
                                    onValueChangeFinished = {
                                        isDraggingTextSize = false
                                        viewModel.setWidgetItemTextSizeScale(w.id, textSizeDraft)
                                    },
                                    valueRange = 0.8f..1.4f,
                                    modifier = Modifier.testTag("customize_widget_text_size_slider")
                                )

                                CustomizeToggleRow(
                                    title = "Bold Text",
                                    subtitle = "Give widget typography a stronger weight",
                                    checked = w.textBold,
                                    onCheckedChange = { bold ->
                                        justSyncedAll = false
                                        viewModel.setWidgetItemTextBold(w.id, bold)
                                    },
                                    modifier = Modifier.testTag("customize_widget_text_bold_toggle")
                                )

                                CustomizeToggleRow(
                                    title = "Text Shadow",
                                    subtitle = "Add a soft drop shadow for contrast over wallpapers",
                                    checked = w.textShadowEnabled,
                                    onCheckedChange = { shadow ->
                                        justSyncedAll = false
                                        viewModel.setWidgetItemTextShadowEnabled(w.id, shadow)
                                    },
                                    modifier = Modifier.testTag("customize_widget_text_shadow_toggle")
                                )

                                CustomizeToggleRow(
                                    title = "High Contrast Text",
                                    subtitle = "Boost legibility with crisp ink and a protective backdrop",
                                    checked = w.textHighContrast,
                                    onCheckedChange = { hc ->
                                        justSyncedAll = false
                                        viewModel.setWidgetItemTextHighContrast(w.id, hc)
                                    },
                                    modifier = Modifier.testTag("customize_widget_text_high_contrast_toggle")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Widget Controls",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BuiltInWidgetControlsSection(
                                widget = w,
                                onUpdate = { updated ->
                                    justSyncedAll = false
                                    viewModel.updateWidgetItem(w.id) { updated }
                                }
                            )
                        }

                        // Home folder quick actions (moved here so Open Folder stays clean)
                        if (target is CustomizeTarget.HomeFolder && (onDissolveHomeFolder != null || onDeleteHomeFolder != null)) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onDissolveHomeFolder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDissolveHomeFolder(target.folderId)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("customize_folder_ungroup_button")
                                    ) {
                                        Icon(Icons.Outlined.FolderOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ungroup")
                                    }
                                }
                                if (onDeleteHomeFolder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDeleteHomeFolder(target.folderId)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("customize_folder_remove_button")
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Remove")
                                    }
                                }
                            }
                        }

                        if (categoryBackdropOptionsEnabled) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { resetTargetStyle() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("customize_reset_style_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = snapshot.resetButtonLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isCategoryBackdropTarget) {
                                    Button(
                                        onClick = {
                                            viewModel.syncAllFromDesign(
                                                backgroundEnabled = snapshot.backgroundEnabled,
                                                backgroundColorHex = snapshot.backgroundColorHex,
                                                backgroundOpacity = snapshot.backgroundOpacity,
                                                backgroundBlurDp = snapshot.backgroundBlurDp,
                                                cornerRadiusDp = snapshot.cornerRadiusDp,
                                                showBorder = snapshot.showBorder,
                                                borderColorHex = snapshot.borderColorHex,
                                                borderWidthDp = snapshot.borderWidthDp
                                            )
                                            justSyncedAll = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("customize_sync_all_button")
                                    ) {
                                        Icon(
                                            imageVector = if (justSyncedAll) Icons.Outlined.Check else Icons.Outlined.Sync,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (justSyncedAll) "Synchronized" else "Synchronize",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun CustomizeColorRow(
    selectedHex: Long?,
    onSelectHex: (Long?) -> Unit,
    rowTag: String = "customize_color_row",
    itemTagPrefix: String = "customize_color_"
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag(rowTag)
    ) {
        items(DockColorSwatches) { (name, hex) ->
            val selected = selectedHex == hex
            val swatchColor = hex?.let { Color(it) }
                ?: MaterialTheme.colorScheme.surfaceContainerHigh
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectHex(hex) }
                    .padding(4.dp)
                    .testTag("$itemTagPrefix${name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = name,
                            tint = if (swatchColor.luminance() > 0.5f) {
                                Color(0xFF1A1C19)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CustomizeBorderColorRow(
    selectedHex: Long?,
    onSelectHex: (Long?) -> Unit,
    disabledHex: Long? = null
) {
    val borderSwatches = remember {
        listOf(
            "Auto" to null,
            "White" to 0xFFFFFFFFL,
            "Alabaster" to 0xFFF4F1EAL,
            "Ink" to 0xFF1A1C19L,
            "Sage" to 0xFF548264L,
            "Slate" to 0xFF4A6F94L,
            "Clay" to 0xFFB55D45L,
            "Gold" to 0xFFC59B43L,
            "Plum" to 0xFF72649EL
        )
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("customize_border_color_row")
    ) {
        items(borderSwatches) { (name, hex) ->
            val isDisabled = disabledHex != null && hex != null && hex == disabledHex
            val selected = selectedHex == hex && !isDisabled
            val swatchColor = hex?.let { Color(it) }
                ?: MaterialTheme.colorScheme.outline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .alpha(if (isDisabled) 0.28f else 1f)
                    .clickable(enabled = !isDisabled) { onSelectHex(hex) }
                    .padding(4.dp)
                    .testTag("customize_border_color_${name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = name,
                            tint = if (swatchColor.luminance() > 0.5f) {
                                Color(0xFF1A1C19)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun WidgetTextColorRow(
    selectedHex: Long?,
    onSelectHex: (Long?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("customize_widget_text_color_row")
    ) {
        items(IconLabelColorSwatches) { (name, hex) ->
            val selected = selectedHex == hex
            val swatchColor = hex?.let { Color(it) }
                ?: MaterialTheme.colorScheme.onBackground
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectHex(hex) }
                    .padding(4.dp)
                    .testTag("customize_widget_text_color_${name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = name,
                            tint = if (swatchColor.luminance() > 0.5f) {
                                Color(0xFF1A1C19)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuiltInWidgetControlsSection(
    widget: HomeWidgetItem,
    onUpdate: (HomeWidgetItem) -> Unit
) {
    when (widget.builtInType) {
        BuiltInWidgetType.CLOCK -> {
            CustomizeToggleRow(
                title = "24-Hour Clock",
                subtitle = "Toggle between 24-hour and 12-hour AM/PM time",
                checked = widget.clockUse24Hour,
                onCheckedChange = { onUpdate(widget.copy(clockUse24Hour = it)) },
                modifier = Modifier.testTag("customize_ctrl_clock_24h")
            )
            CustomizeToggleRow(
                title = "Show Seconds",
                subtitle = "Display live ticking seconds on the clock face",
                checked = widget.clockShowSeconds,
                onCheckedChange = { onUpdate(widget.copy(clockShowSeconds = it)) },
                modifier = Modifier.testTag("customize_ctrl_clock_seconds")
            )
        }
        BuiltInWidgetType.AT_A_GLANCE -> {
            val modes = listOf("Calm", "Focus", "Deep Work", "Away")
            Text(
                text = "Focus Status",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("customize_ctrl_glance_modes")
            ) {
                modes.forEach { mode ->
                    FilterChip(
                        selected = widget.atAGlanceFocusMode == mode,
                        onClick = { onUpdate(widget.copy(atAGlanceFocusMode = mode)) },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("customize_ctrl_glance_${mode.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }
        BuiltInWidgetType.QUICK_NOTE -> {
            CustomizeToggleRow(
                title = "Mark Note Completed",
                subtitle = "Show check mark and strike-through on the current reminder",
                checked = widget.quickNoteCompleted,
                onCheckedChange = { onUpdate(widget.copy(quickNoteCompleted = it)) },
                modifier = Modifier.testTag("customize_ctrl_note_completed")
            )
        }
        BuiltInWidgetType.DEVICE_VITALS -> {
            CustomizeToggleRow(
                title = "Expanded Vitals",
                subtitle = "Include free storage detail directly inside the widget",
                checked = widget.vitalsExpanded,
                onCheckedChange = { onUpdate(widget.copy(vitalsExpanded = it)) },
                modifier = Modifier.testTag("customize_ctrl_vitals_expanded")
            )
        }
        null -> Unit
    }
}

