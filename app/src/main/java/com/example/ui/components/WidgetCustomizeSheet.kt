package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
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
import com.example.model.HomeFolderOpenStyle
import com.example.model.HomeWidgetItem
import com.example.model.LauncherPreferences
import com.example.model.SearchBarMode
import com.example.model.SearchBarPosition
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

    data class SearchBar(
        val position: SearchBarPosition,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class HomeFolder(
        val folderId: String,
        override val targetBoundsInRoot: Rect? = null
    ) : CustomizeTarget

    data class DrawerFolder(
        val folderId: String? = null,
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
        is CustomizeTarget.SearchBar -> SurfaceStyleSnapshot(
            key = "search_bar",
            title = "Customize Search Bar",
            sectionHeading = "Search Bar Design",
            resetButtonLabel = "Reset Bar",
            backgroundEnabled = if (preferences.searchBarMatchDock) {
                preferences.dockBackgroundEnabled
            } else {
                preferences.searchBarBackgroundEnabled
            },
            backgroundColorHex = if (preferences.searchBarMatchDock) {
                preferences.dockBackgroundColorHex
            } else {
                preferences.searchBarColorHex
            },
            backgroundOpacity = if (preferences.searchBarMatchDock) {
                preferences.dockBackgroundOpacity
            } else {
                preferences.searchBarOpacity
            },
            backgroundBlurDp = if (preferences.searchBarMatchDock) {
                preferences.dockBackgroundBlurDp
            } else {
                preferences.searchBarBlurDp
            },
            cornerRadiusDp = if (preferences.searchBarMatchDock) {
                preferences.dockCornerRadiusDp
            } else {
                preferences.searchBarCornerRadiusDp
            },
            showBorder = if (preferences.searchBarMatchDock) {
                preferences.dockShowBorder
            } else {
                preferences.searchBarShowBorder
            },
            borderColorHex = if (preferences.searchBarMatchDock) {
                preferences.dockBorderColorHex
            } else {
                preferences.searchBarBorderColorHex
            },
            borderWidthDp = if (preferences.searchBarMatchDock) {
                preferences.dockBorderWidthDp
            } else {
                preferences.searchBarBorderWidthDp
            }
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
        is CustomizeTarget.DrawerFolder -> {
            val folderRadiusAsDp = (((preferences.drawerFolderCornerRadiusDp - 6).coerceAtLeast(0) / 44f) * 36f)
                .roundToInt().coerceIn(0, 36)
            SurfaceStyleSnapshot(
                key = "drawer_folder_${target.folderId ?: "all"}",
                title = "Customize",
                sectionHeading = "Design",
                resetButtonLabel = "Reset",
                backgroundEnabled = preferences.drawerFolderBackgroundEnabled,
                backgroundColorHex = preferences.drawerFolderColorHex,
                backgroundOpacity = preferences.drawerFolderBackgroundOpacity,
                backgroundBlurDp = preferences.drawerFolderBackgroundBlurDp,
                cornerRadiusDp = folderRadiusAsDp,
                showBorder = preferences.drawerFolderShowBorder,
                borderColorHex = preferences.drawerFolderBorderColorHex,
                borderWidthDp = preferences.drawerFolderBorderWidthDp
            )
        }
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

    val isFolderTarget = target is CustomizeTarget.HomeFolder ||
        target is CustomizeTarget.DrawerFolder
    val isFullscreenFolder = target is CustomizeTarget.HomeFolder &&
        ((homeFolder?.openStyle ?: preferences.homeFolderOpenStyle) == HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN)
    val isPopupFolderTarget = isFolderTarget && !isFullscreenFolder

    fun applyBackgroundEnabled(enabled: Boolean) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundEnabled(target.widgetId, enabled)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundEnabled(enabled)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarBackgroundEnabled(enabled)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundEnabled(enabled)
                } else {
                    viewModel.setDrawerFolderBackgroundEnabled(enabled)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderBackgroundEnabled(enabled)
        }
    }

    fun applyBackgroundColor(hex: Long?) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundColorHex(target.widgetId, hex)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundColorHex(hex)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarColorHex(hex)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderColorHex(hex)
                } else {
                    viewModel.setDrawerFolderColorHex(hex)
                }
                viewModel.setHomeFolderColor(target.folderId, null)
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderColorHex(hex)
        }
    }

    fun applyBackgroundOpacity(opacity: Float) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundOpacity(target.widgetId, opacity)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundOpacity(opacity)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarOpacity(opacity)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundOpacity(opacity)
                } else {
                    viewModel.setDrawerFolderBackgroundOpacity(opacity)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderBackgroundOpacity(opacity)
        }
    }

    fun applyBackgroundBlur(blurDp: Float) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBackgroundBlurDp(target.widgetId, blurDp)
            is CustomizeTarget.Dock -> viewModel.setDockBackgroundBlurDp(blurDp)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarBlurDp(blurDp)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBackgroundBlurDp(blurDp)
                } else {
                    viewModel.setDrawerFolderBackgroundBlurDp(blurDp)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderBackgroundBlurDp(blurDp)
        }
    }

    fun applyCornerRadius(radiusDp: Int) {
        justSyncedAll = false
        val clamped = radiusDp.coerceIn(0, 36)
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemCornerRadiusDp(target.widgetId, clamped)
            is CustomizeTarget.Dock -> viewModel.setDockCornerRadiusDp(clamped)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarCornerRadiusDp(clamped)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderCornerRadiusDp(clamped)
                } else {
                    val pct = ((clamped / 36f) * 44f + 6f).roundToInt().coerceIn(6, 50)
                    viewModel.setDrawerFolderCornerRadiusDp(pct)
                }
            }
            is CustomizeTarget.DrawerFolder -> {
                val pct = ((clamped / 36f) * 44f + 6f).roundToInt().coerceIn(6, 50)
                viewModel.setDrawerFolderCornerRadiusDp(pct)
            }
        }
    }

    fun applyShowBorder(show: Boolean) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemShowBorder(target.widgetId, show)
            is CustomizeTarget.Dock -> viewModel.setDockShowBorder(show)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarShowBorder(show)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderShowBorder(show)
                } else {
                    viewModel.setDrawerFolderShowBorder(show)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderShowBorder(show)
        }
    }

    fun applyBorderColor(hex: Long?) {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBorderColorHex(target.widgetId, hex)
            is CustomizeTarget.Dock -> viewModel.setDockBorderColorHex(hex)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarBorderColorHex(hex)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBorderColorHex(hex)
                } else {
                    viewModel.setDrawerFolderBorderColorHex(hex)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderBorderColorHex(hex)
        }
    }

    fun applyBorderWidth(widthDp: Float) {
        justSyncedAll = false
        val clamped = widthDp.coerceIn(0.5f, 5f)
        when (target) {
            is CustomizeTarget.Widget -> viewModel.setWidgetItemBorderWidthDp(target.widgetId, clamped)
            is CustomizeTarget.Dock -> viewModel.setDockBorderWidthDp(clamped)
            is CustomizeTarget.SearchBar -> viewModel.setSearchBarBorderWidthDp(clamped)
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.setFullscreenFolderBorderWidthDp(clamped)
                } else {
                    viewModel.setDrawerFolderBorderWidthDp(clamped)
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.setDrawerFolderBorderWidthDp(clamped)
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
            is CustomizeTarget.SearchBar -> {
                viewModel.applySearchBarDesignPreset(
                    backgroundEnabled = backgroundEnabled,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusDp = cornerRadiusDp,
                    showBorder = showBorder
                )
                if (updateColor) {
                    viewModel.setSearchBarColorHex(colorHex)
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
            is CustomizeTarget.DrawerFolder -> {
                viewModel.applyFolderDesignPreset(
                    backgroundEnabled = backgroundEnabled,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusPct = null,
                    showBorder = showBorder,
                    colorHex = colorHex,
                    updateColor = updateColor
                )
            }
        }
    }

    fun resetTargetStyle() {
        justSyncedAll = false
        when (target) {
            is CustomizeTarget.Widget -> viewModel.resetWidgetStyle(target.widgetId)
            is CustomizeTarget.Dock -> viewModel.resetDockStyle()
            is CustomizeTarget.SearchBar -> viewModel.resetSearchBarStyle()
            is CustomizeTarget.HomeFolder -> {
                if (isFullscreenFolder) {
                    viewModel.resetFullscreenFolderStyle()
                } else {
                    viewModel.resetDrawerFolderStyle()
                }
            }
            is CustomizeTarget.DrawerFolder -> viewModel.resetDrawerFolderStyle()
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
                is CustomizeTarget.SearchBar -> {
                    if (target.position == SearchBarPosition.TOP) {
                        val clearance = if (bounds != null && bounds.bottom > 0f) {
                            screenHeightDp - with(density) { bounds.bottom.toDp() } - 36.dp
                        } else {
                            screenHeightDp * 0.62f
                        }
                        false to clearance.coerceIn(240.dp, 440.dp)
                    } else {
                        val clearance = if (bounds != null && bounds.top > 0f) {
                            with(density) { bounds.top.toDp() } - 36.dp
                        } else {
                            screenHeightDp * 0.54f
                        }
                        true to clearance.coerceIn(220.dp, 400.dp)
                    }
                }
                is CustomizeTarget.Widget,
                is CustomizeTarget.HomeFolder,
                is CustomizeTarget.DrawerFolder -> {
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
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
                        // Persistent Search Bar icon customization (mode-specific)
                        if (target is CustomizeTarget.SearchBar) {
                            if (preferences.searchBarMode == SearchBarMode.GOOGLE_SEARCH) {
                                Text(
                                    text = "Google Icon",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                CustomizeToggleRow(
                                    title = "Monochrome Icon",
                                    subtitle = "Tint the Google G icon to match search bar text",
                                    checked = preferences.searchBarGoogleIconMonochrome,
                                    onCheckedChange = viewModel::setSearchBarGoogleIconMonochrome,
                                    modifier = Modifier.testTag("customize_search_bar_google_mono_toggle")
                                )
                            } else {
                                Text(
                                    text = "Search Icon Color",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                CustomizeColorRow(
                                    selectedHex = preferences.searchBarAppIconColorHex,
                                    onSelectHex = viewModel::setSearchBarAppIconColorHex,
                                    rowTag = "customize_search_bar_app_color_row",
                                    itemTagPrefix = "customize_search_bar_app_color_"
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(10.dp))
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
                        Spacer(modifier = Modifier.height(6.dp))

                        val isWallpaper = isFullscreenFolder && snapshot.useWallpaper
                        val isSolid = !isWallpaper &&
                            snapshot.backgroundEnabled &&
                            snapshot.backgroundBlurDp <= 0.5f
                        val isOutline = !isWallpaper &&
                            !snapshot.backgroundEnabled &&
                            snapshot.showBorder
                        val isFrosted = !isWallpaper &&
                            snapshot.backgroundEnabled &&
                            snapshot.backgroundBlurDp > 0.5f
                        val isClear = !isPopupFolderTarget &&
                            !isWallpaper &&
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
                                        backgroundEnabled = false,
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
                            if (!isPopupFolderTarget) {
                                FilterChip(
                                    selected = isClear,
                                    onClick = {
                                        applyPreset(
                                            backgroundEnabled = false,
                                            opacity = 0f,
                                            blurDp = 0f,
                                            cornerRadiusDp = if (isFullscreenFolder) 0 else 22,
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
                            CustomizeToggleRow(
                                title = "Show Background",
                                subtitle = "Turn off for a transparent surface over wallpaper",
                                checked = snapshot.backgroundEnabled,
                                onCheckedChange = ::applyBackgroundEnabled,
                                modifier = Modifier.testTag("customize_bg_enabled_toggle")
                            )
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
                            snapshot.backgroundEnabled
                        }
                        val showOpacityControls = if (isPopupFolderTarget) {
                            isFrosted || isSolid
                        } else {
                            snapshot.backgroundEnabled
                        }
                        val showBlurControls = if (isPopupFolderTarget) {
                            isFrosted
                        } else {
                            snapshot.backgroundEnabled && (!isSolid || isWallpaper)
                        }

                        if (showColorControls) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when {
                                    isWallpaper -> "Tint Overlay"
                                    isPopupFolderTarget -> "Color"
                                    else -> "Background Color"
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
                                text = "${if (isWallpaper) "Tint Opacity" else "Background Opacity"} (${(opacityDraft * 100).roundToInt()}%)",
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
                                    "Background Blur (${blurDraft.roundToInt()} dp)"
                                } else {
                                    "Background Blur (${blurDraft.roundToInt()} dp · Soft frost on Android 12+)"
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

                        if (!isFolderTarget) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    if (target is CustomizeTarget.Widget) {
                                        viewModel.syncAllFromWidget(target.widgetId)
                                    } else {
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
                                    }
                                    justSyncedAll = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customize_sync_all_button")
                            ) {
                                Icon(
                                    imageVector = if (justSyncedAll) Icons.Outlined.Check else Icons.Outlined.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (justSyncedAll) {
                                        "Synced to Widgets, Dock, Search Bars & Folders"
                                    } else {
                                        "Sync All"
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = ::resetTargetStyle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("customize_reset_widget_style_button")
                                ) {
                                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(snapshot.resetButtonLabel)
                                }
                                OutlinedButton(
                                    onClick = {
                                        justSyncedAll = false
                                        viewModel.resetAllBackgrounds()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("customize_reset_all_backgrounds_button")
                                ) {
                                    Text("Reset All")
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

/**
 * Customization sheet shown right after selecting a widget in WidgetPickerSheet
 * and BEFORE placing it onto the Home screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrePlaceWidgetCustomizeSheet(
    initialDraft: HomeWidgetItem,
    systemProvider: SystemWidgetProviderItem? = null,
    preferences: LauncherPreferences,
    onDismiss: () -> Unit,
    onPlaceWidget: (HomeWidgetItem) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialDraft.id) { mutableStateOf(initialDraft) }
    val title = draft.builtInType?.title ?: systemProvider?.widgetLabel ?: draft.providerLabel ?: "Widget"
    val hasSystemConfigure = systemProvider?.providerInfo?.configure != null

    val systemPreviewBitmap = remember(systemProvider?.providerInfo?.provider) {
        runCatching {
            systemProvider?.providerInfo?.loadPreviewImage(context, 0)?.toImageBitmap()
        }.getOrNull()
    }
    val systemAppIconBitmap = remember(systemProvider?.appIcon) {
        systemProvider?.appIcon?.toImageBitmap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("pre_place_widget_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Configure $title",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Configure options and style before placing on Home",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("pre_place_widget_close_button")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel placing widget")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Pinned Live Widget Preview over wallpaper
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(if (draft.rowSpan >= 2) 144.dp else 104.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("pre_place_widget_preview")
            ) {
                WallpaperBackground(
                    style = preferences.wallpaperStyle,
                    customWallpaperUri = preferences.customWallpaperUri,
                    isPreview = true
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (draft.builtInType != null) {
                        BuiltInWidgetPreviewCard(
                            widget = draft,
                            preferences = preferences,
                            quickNoteText = preferences.quickNoteText.ifBlank { "Morning review at 9:30 AM" },
                            interactive = true,
                            isPreview = true,
                            onUpdateWidget = { draft = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FrostedWidgetContainer(
                            preferences = preferences,
                            backgroundEnabled = draft.backgroundEnabled,
                            backgroundColorHex = draft.backgroundColorHex,
                            backgroundOpacity = draft.backgroundOpacity,
                            backgroundBlurDp = draft.backgroundBlurDp,
                            shape = RoundedCornerShape(draft.cornerRadiusDp.coerceIn(0, 36).dp),
                            showBorder = draft.showBorder,
                            borderColorHex = draft.borderColorHex,
                            borderWidthDp = draft.borderWidthDp,
                            isPreview = true,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (systemPreviewBitmap != null) {
                                    Image(
                                        bitmap = systemPreviewBitmap,
                                        contentDescription = "$title preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (systemAppIconBitmap != null) {
                                            Image(
                                                bitmap = systemAppIconBitmap,
                                                contentDescription = title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Widgets,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Configure Widget Controls before placing
                if (draft.builtInType != null) {
                    Text(
                        text = "Widget Configuration",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("pre_place_widget_controls_heading")
                    )
                    BuiltInWidgetControlsSection(
                        widget = draft,
                        onUpdate = { draft = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                } else if (hasSystemConfigure) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pre_place_system_configure_notice")
                    ) {
                        Text(
                            text = "This widget includes app-specific settings. Tapping Configure & Place opens its setup screen before adding it to Home.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Surface Design Presets (no separate Background toggle; preset drives settings)
                Text(
                    text = "Widget Design",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val isClear = !draft.backgroundEnabled && !draft.showBorder
                val isOutline = !draft.backgroundEnabled && draft.showBorder
                val isSolid = draft.backgroundEnabled && draft.backgroundBlurDp <= 0.5f
                val isFrosted = draft.backgroundEnabled && draft.backgroundBlurDp > 0.5f

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("pre_place_presets_row")
                ) {
                    FilterChip(
                        selected = isFrosted,
                        onClick = {
                            draft = draft.copy(
                                backgroundEnabled = true,
                                backgroundOpacity = 0.34f,
                                backgroundBlurDp = 10f,
                                cornerRadiusDp = 22,
                                showBorder = true
                            )
                        },
                        label = { Text("Frosted") },
                        modifier = Modifier.testTag("pre_place_preset_frosted")
                    )
                    FilterChip(
                        selected = isSolid,
                        onClick = {
                            val nextBg = draft.backgroundColorHex ?: 0xFFF4F1EAL
                            val nextBorder = if (draft.borderColorHex == nextBg) {
                                if (nextBg == 0xFFF4F1EAL || nextBg == 0xFFFFFFFFL) 0xFF1A1C19L else 0xFFFFFFFFL
                            } else {
                                draft.borderColorHex
                            }
                            draft = draft.copy(
                                backgroundEnabled = true,
                                backgroundColorHex = nextBg,
                                backgroundOpacity = 1.0f,
                                backgroundBlurDp = 0f,
                                cornerRadiusDp = 18,
                                showBorder = true,
                                borderColorHex = nextBorder
                            )
                        },
                        label = { Text("Solid") },
                        modifier = Modifier.testTag("pre_place_preset_solid")
                    )
                    FilterChip(
                        selected = isOutline,
                        onClick = {
                            draft = draft.copy(
                                backgroundEnabled = false,
                                backgroundOpacity = 0f,
                                backgroundBlurDp = 0f,
                                cornerRadiusDp = 22,
                                showBorder = true
                            )
                        },
                        label = { Text("Outline") },
                        modifier = Modifier.testTag("pre_place_preset_outline")
                    )
                    FilterChip(
                        selected = isClear,
                        onClick = {
                            draft = draft.copy(
                                backgroundEnabled = false,
                                backgroundOpacity = 0f,
                                backgroundBlurDp = 0f,
                                cornerRadiusDp = 22,
                                showBorder = false
                            )
                        },
                        label = { Text("Clear") },
                        modifier = Modifier.testTag("pre_place_preset_clear")
                    )
                }

                // Preset-specific design controls:
                // Frosted -> Color + Opacity + Blur + Corner Radius + Border
                // Solid -> Color + Opacity + Corner Radius + Border (non-matching Border Color)
                // Outline -> Border Width + Border Color + Corner Radius
                // Clear -> none
                if (isFrosted || isSolid) {
                    Text(
                        text = "Background Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CustomizeColorRow(
                        selectedHex = draft.backgroundColorHex,
                        onSelectHex = { hex ->
                            val nextBorder = if (isSolid && hex != null && draft.borderColorHex == hex) {
                                if (hex == 0xFFF4F1EAL || hex == 0xFFFFFFFFL) 0xFF1A1C19L else 0xFFFFFFFFL
                            } else {
                                draft.borderColorHex
                            }
                            draft = draft.copy(backgroundColorHex = hex, borderColorHex = nextBorder)
                        },
                        rowTag = "pre_place_color_row",
                        itemTagPrefix = "pre_place_color_"
                    )
                    Text(
                        text = "Background Opacity (${(draft.backgroundOpacity * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = draft.backgroundOpacity,
                        onValueChange = { draft = draft.copy(backgroundOpacity = it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("pre_place_opacity_slider")
                    )
                }

                if (isFrosted) {
                    Text(
                        text = "Frosted Blur (${draft.backgroundBlurDp.roundToInt()} dp)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = draft.backgroundBlurDp.coerceIn(1f, 24f),
                        onValueChange = { draft = draft.copy(backgroundBlurDp = it.coerceIn(1f, 24f)) },
                        valueRange = 1f..24f,
                        modifier = Modifier.testTag("pre_place_blur_slider")
                    )
                }

                if (isOutline) {
                    Text(
                        text = "Border Width (${String.format(Locale.US, "%.1f", draft.borderWidthDp)} dp)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = draft.borderWidthDp,
                        onValueChange = { draft = draft.copy(borderWidthDp = it.coerceIn(0.5f, 5f)) },
                        valueRange = 0.5f..5f,
                        modifier = Modifier.testTag("pre_place_border_width_slider")
                    )
                    Text(
                        text = "Border Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CustomizeBorderColorRow(
                        selectedHex = draft.borderColorHex,
                        onSelectHex = { draft = draft.copy(borderColorHex = it) }
                    )
                }

                if (!isClear) {
                    Text(
                        text = "Corner Radius (${draft.cornerRadiusDp} dp)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = draft.cornerRadiusDp.toFloat(),
                        onValueChange = { draft = draft.copy(cornerRadiusDp = it.roundToInt().coerceIn(0, 36)) },
                        valueRange = 0f..36f,
                        modifier = Modifier.testTag("pre_place_radius_slider")
                    )
                }

                if (isFrosted || isSolid) {
                    CustomizeToggleRow(
                        title = "Border",
                        subtitle = "Show an edge outline around this widget",
                        checked = draft.showBorder,
                        onCheckedChange = { draft = draft.copy(showBorder = it) },
                        modifier = Modifier.testTag("pre_place_border_toggle")
                    )

                    if (draft.showBorder) {
                        Text(
                            text = "Border Color",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CustomizeBorderColorRow(
                            selectedHex = draft.borderColorHex,
                            disabledHex = if (isSolid) draft.backgroundColorHex else null,
                            onSelectHex = { draft = draft.copy(borderColorHex = it) }
                        )
                        Text(
                            text = "Border Width (${String.format(Locale.US, "%.1f", draft.borderWidthDp)} dp)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Slider(
                            value = draft.borderWidthDp,
                            onValueChange = { draft = draft.copy(borderWidthDp = it.coerceIn(0.5f, 5f)) },
                            valueRange = 0.5f..5f,
                            modifier = Modifier.testTag("pre_place_border_width_slider")
                        )
                    }
                }

                if (draft.builtInType != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = "Text & Font",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = draft.fontPreset == null,
                            onClick = { draft = draft.copy(fontPreset = null) },
                            label = { Text("Global") }
                        )
                        TypographyPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = draft.fontPreset == preset,
                                onClick = { draft = draft.copy(fontPreset = preset) },
                                label = { Text(preset.displayName, fontFamily = widgetFontFamily(preset)) }
                            )
                        }
                    }
                    Text(
                        text = "Text Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    WidgetTextColorRow(
                        selectedHex = draft.textColorHex,
                        onSelectHex = { draft = draft.copy(textColorHex = it) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pre_place_widget_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onPlaceWidget(draft) },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("pre_place_widget_confirm_button")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasSystemConfigure) "Configure & Place" else "Place Widget")
                }
            }
        }
    }
}
