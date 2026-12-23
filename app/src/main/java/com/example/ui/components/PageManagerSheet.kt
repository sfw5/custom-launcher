package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.model.BuiltInWidgetType
import com.example.model.ExternalIconPackInfo
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.theme.calculateAdaptiveLayoutMetrics
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.Dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageManagerSheet(
    preferences: LauncherPreferences,
    appsByKey: Map<String, LauncherAppInfo>,
    externalIconPacks: List<ExternalIconPackInfo> = emptyList(),
    externalIconMap: Map<String, Drawable>,
    homePages: List<List<String>>,
    widgets: List<HomeWidgetItem>,
    activeHomePageIndex: Int,
    defaultHomePageIndex: Int,
    onDismiss: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onSetDefaultPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onSelectSystemIconPack: () -> Unit = {},
    onSelectExternalIconPack: (String) -> Unit = {},
    onOpenIconPackSettings: () -> Unit = {},
    onOpenWallpapers: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onToggleHomeLabels: () -> Unit = {},
    onToggleLockLayout: () -> Unit = {},
    onOpenThemes: () -> Unit = {}
) {
    var customizeMenuExpanded by remember { mutableStateOf(false) }

    BackHandler {
        onDismiss()
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeHomePageIndex) {
        if (activeHomePageIndex in homePages.indices) {
            listState.scrollToItem(activeHomePageIndex)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("page_manager_sheet")
    ) {
        val adaptive = remember(maxWidth, maxHeight) {
            calculateAdaptiveLayoutMetrics(maxWidth, maxHeight)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = if (adaptive.isTablet) 24.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Title + Done button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = adaptive.homeCanvasMaxWidth)
                    .padding(horizontal = if (adaptive.isTablet) 32.dp else 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Home Pages",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "${homePages.size} of 9 pages · Tap a preview to open",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("page_manager_done_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Done")
                }
            }

            // Zoomed-out Home Screen Overview horizontal carousel
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = if (adaptive.isTablet) 40.dp else 24.dp),
                horizontalArrangement = Arrangement.spacedBy(if (adaptive.isTablet) 24.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(homePages) { idx, pageSlots ->
                    val pageWidgets = widgets.filter { it.pageIndex == idx }
                    val isDefault = idx == defaultHomePageIndex
                    val isActive = idx == activeHomePageIndex
                    ZoomedOutHomePageCard(
                        pageIndex = idx,
                        totalPages = homePages.size,
                        pageSlots = pageSlots,
                        pageWidgets = pageWidgets,
                        preferences = preferences,
                        appsByKey = appsByKey,
                        externalIconMap = externalIconMap,
                        isDefault = isDefault,
                        isActive = isActive,
                        cardWidth = adaptive.pageManagerCardWidth,
                        cardAspectRatio = adaptive.pageManagerCardAspectRatio,
                        onSelect = {
                            onJumpToPage(idx)
                            onDismiss()
                        },
                        onSetDefault = { onSetDefaultPage(idx) },
                        onDelete = { onDeletePage(idx) }
                    )
                }

                // Inline "+" Add Page zoomed-out card
                if (homePages.size < 9) {
                    item(key = "add_page_card") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(adaptive.pageManagerCardWidth)
                        ) {
                            Spacer(modifier = Modifier.height(34.dp))
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = Color.White.copy(alpha = 0.34f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(adaptive.pageManagerCardAspectRatio)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onAddPage
                                    )
                                    .testTag("page_manager_add_page_button")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = "Add new Home page",
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Add Page",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(48.dp))
                        }
                    }
                }
            }

            // Bottom Home Customization Dock: Wallpaper, Widgets, and Settings
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = adaptive.pageManagerBottomBarMaxWidth)
                        .testTag("page_manager_bottom_actions")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PageManagerBottomActionItem(
                            icon = Icons.Outlined.Wallpaper,
                            label = "Wallpaper",
                            onClick = {
                                onDismiss()
                                onOpenWallpapers()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_manager_wallpaper_button")
                        )
                        PageManagerBottomActionItem(
                            icon = Icons.Outlined.Widgets,
                            label = "Widgets",
                            onClick = {
                                onDismiss()
                                onOpenWidgets()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_manager_widgets_button")
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            PageManagerBottomActionItem(
                                icon = Icons.Outlined.Tune,
                                label = "Customize",
                                onClick = { customizeMenuExpanded = !customizeMenuExpanded },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("page_manager_customize_button")
                            )
                            DropdownMenu(
                                expanded = customizeMenuExpanded,
                                onDismissRequest = { customizeMenuExpanded = false },
                                modifier = Modifier.testTag("home_customize_dropdown_menu")
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (preferences.showAppLabelsHome) "Hide App Labels" else "Show App Labels") },
                                    onClick = {
                                        onToggleHomeLabels()
                                        customizeMenuExpanded = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (preferences.showAppLabelsHome) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = null
                                        )
                                    },
                                    modifier = Modifier.testTag("home_customize_toggle_labels")
                                )
                                DropdownMenuItem(
                                    text = { Text(if (preferences.homeLayoutLocked) "Unlock Layout" else "Lock Layout") },
                                    onClick = {
                                        onToggleLockLayout()
                                        customizeMenuExpanded = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (preferences.homeLayoutLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    modifier = Modifier.testTag("home_customize_toggle_lock")
                                )
                                DropdownMenuItem(
                                    text = { Text("Themes") },
                                    onClick = {
                                        customizeMenuExpanded = false
                                        onDismiss()
                                        onOpenThemes()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null
                                        )
                                    },
                                    modifier = Modifier.testTag("home_customize_open_themes")
                                )
                            }
                        }

                        PageManagerBottomActionItem(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_manager_settings_button")
                        )
                    }
                }
            }
        }


    }
}

@Composable
private fun PageManagerBottomActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ZoomedOutHomePageCard(
    pageIndex: Int,
    totalPages: Int,
    pageSlots: List<String>,
    pageWidgets: List<HomeWidgetItem>,
    preferences: LauncherPreferences,
    appsByKey: Map<String, LauncherAppInfo>,
    externalIconMap: Map<String, Drawable>,
    isDefault: Boolean,
    isActive: Boolean,
    cardWidth: Dp = 216.dp,
    cardAspectRatio: Float = 0.56f,
    onSelect: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val gridCols = preferences.gridColumns.coerceIn(3, 8)
    val gridRows = preferences.gridRows.coerceIn(4, 8)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        // Top header above the miniature screen: Default Home star + Page Label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDefault) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                contentColor = if (isDefault) MaterialTheme.colorScheme.onPrimary else Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSetDefault)
                    .testTag("page_manager_default_$pageIndex")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isDefault) Icons.Filled.Home else Icons.Outlined.Home,
                        contentDescription = "Set Page ${pageIndex + 1} as Default Home",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isDefault) "Home ${pageIndex + 1}" else "Page ${pageIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Miniature device-proportioned live Home screen frame
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.24f),
            border = BorderStroke(
                width = if (isActive) 2.5.dp else 1.2.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.32f)
            ),
            shadowElevation = if (isActive) 12.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(cardAspectRatio)
                .clickable(onClick = onSelect)
                .testTag("page_manager_item_$pageIndex")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f))
                    .padding(10.dp)
            ) {
                val previewW = maxWidth
                val previewH = maxHeight
                val cellW = previewW / gridCols
                val cellH = previewH / gridRows

                // Miniature widgets
                pageWidgets.forEach { widget ->
                    val safeCol = widget.cellCol.coerceIn(0, gridCols - 1)
                    val safeRow = widget.cellRow.coerceIn(0, gridRows - 1)
                    val safeColSpan = widget.colSpan.coerceIn(1, gridCols - safeCol)
                    val safeRowSpan = widget.rowSpan.coerceIn(1, gridRows - safeRow)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .offset(x = cellW * safeCol, y = cellH * safeRow)
                            .size(width = cellW * safeColSpan - 4.dp, height = cellH * safeRowSpan - 4.dp)
                            .padding(2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        ) {
                            when (widget.builtInType) {
                                BuiltInWidgetType.CLOCK -> {
                                    Text(
                                        text = "12:00",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Light,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                else -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Widgets,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = widget.builtInType?.title ?: widget.providerLabel ?: "Widget",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Miniature app icons & Home folders on the grid
                val capacity = gridCols * gridRows
                for (slotIdx in 0 until capacity) {
                    val raw = pageSlots.getOrNull(slotIdx).orEmpty()
                    if (raw.isBlank()) continue
                    val col = slotIdx % gridCols
                    val row = slotIdx / gridCols
                    val blockedByWidget = pageWidgets.any { w -> w.occupiesCell(col, row, gridCols, gridRows) }
                    if (blockedByWidget) continue

                    val folderId = HomeFolderItem.folderIdFromSlot(raw)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(x = cellW * col, y = cellH * row)
                            .size(width = cellW, height = cellH)
                    ) {
                        if (folderId != null) {
                            val folder = preferences.homeFolders[folderId]
                            val folderApps = folder?.appKeys?.mapNotNull { appsByKey[it] }.orEmpty().take(4)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        folder?.colorHex?.let { Color(it).copy(alpha = 0.38f) }
                                            ?: MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                    )
                                    .border(0.75.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(2.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    for (r in 0..1) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                            for (c in 0..1) {
                                                val subApp = folderApps.getOrNull(r * 2 + c)
                                                if (subApp != null) {
                                                    ThemedAppIcon(
                                                        app = subApp,
                                                        iconPackStyle = preferences.iconPackStyle,
                                                        size = 10.dp,
                                                        override = preferences.appOverrides[subApp.key.serialized()],
                                                        externalDrawable = externalIconMap.resolveExternalIcon(subApp)
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.size(10.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val app = appsByKey[raw]
                            if (app != null) {
                                ThemedAppIcon(
                                    app = app,
                                    iconPackStyle = preferences.iconPackStyle,
                                    size = 26.dp,
                                    override = preferences.appOverrides[app.key.serialized()],
                                    externalDrawable = externalIconMap.resolveExternalIcon(app)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom control for this page: Delete Page
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (totalPages > 1) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("page_manager_delete_$pageIndex")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete Page ${pageIndex + 1}",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
