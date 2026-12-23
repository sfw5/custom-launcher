package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Container-based Material 3 Window Size Classes calculated from [BoxWithConstraints]
 * so layouts adapt cleanly across phones, foldables, tablets (portrait & landscape),
 * and multi-window split-screen without querying [LocalConfiguration].
 */
enum class LayoutWindowClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class AdaptiveLayoutMetrics(
    val windowClass: LayoutWindowClass,
    val containerWidth: Dp,
    val containerHeight: Dp,
    val isLandscapeLike: Boolean,
    // Home screen
    val homeCanvasMaxWidth: Dp,
    val homeGridMarginH: Dp,
    val homeGridMarginV: Dp,
    val homeGridGapX: Dp,
    val homeGridGapY: Dp,
    val homeSearchBarMaxWidth: Dp,
    val homeDockMaxWidth: Dp,
    val homeDockOuterPaddingH: Dp,
    val homeDockInnerPaddingV: Dp,
    val homeIconMaxSizeDp: Int,
    // App Drawer
    val drawerContentMaxWidth: Dp,
    val drawerSearchBarMaxWidth: Dp,
    val drawerHorizontalPadding: Dp,
    val drawerCategoryColumns: Int,
    val drawerCategoryCardMaxSide: Dp,
    val drawerCategorySpacing: Dp,
    val drawerGridColumnBoost: Int,
    val drawerListMaxWidth: Dp,
    val drawerListColumns: Int,
    val drawerOpenedFolderMaxWidth: Dp,
    val drawerOpenedFolderColumns: Int,
    // Home folders
    val homeFolderPopupMaxWidth: Dp,
    val homeFolderPopupColumns: Int,
    val homeFolderFullscreenMaxWidth: Dp,
    val homeFolderFullscreenColumns: Int,
    // Settings
    val useNavigationRail: Boolean,
    val useTwoPaneSettings: Boolean,
    val settingsContentMaxWidth: Dp,
    val settingsPreviewPaneWidth: Dp,
    val settingsHorizontalPadding: Dp,
    // Modals, search overlays & page manager
    val modalDialogMaxWidth: Dp,
    val searchOverlayMaxWidth: Dp,
    val pageManagerCardWidth: Dp,
    val pageManagerCardAspectRatio: Float,
    val pageManagerBottomBarMaxWidth: Dp
) {
    val isTablet: Boolean
        get() = windowClass != LayoutWindowClass.COMPACT

    val isExpanded: Boolean
        get() = windowClass == LayoutWindowClass.EXPANDED

    fun effectiveDrawerGridColumns(configuredColumns: Int): Int {
        if (configuredColumns in 2..8) return configuredColumns
        return when (windowClass) {
            LayoutWindowClass.COMPACT -> if (isLandscapeLike && containerWidth >= 520.dp) 5 else 4
            LayoutWindowClass.MEDIUM -> if (isLandscapeLike) 6 else 5
            LayoutWindowClass.EXPANDED -> if (isLandscapeLike && containerWidth >= 1040.dp) 7 else 6
        }
    }

    fun effectiveDrawerCategoryColumns(configuredColumns: Int): Int {
        if (configuredColumns in 2..8) return configuredColumns
        return drawerCategoryColumns.coerceIn(2, 8)
    }

    fun effectiveDrawerOpenedFolderColumns(configuredColumns: Int): Int {
        if (configuredColumns in 2..8) return configuredColumns.coerceIn(2, 8)
        return drawerOpenedFolderColumns.coerceIn(3, 6)
    }

    fun effectiveDrawerListColumns(configuredColumns: Int): Int {
        if (configuredColumns in 2..8) {
            return if (isTablet) configuredColumns.coerceIn(1, 2) else 1
        }
        return drawerListColumns.coerceIn(1, 2)
    }

    fun adaptiveHomeGapX(cols: Int): Dp = when {
        cols >= 7 -> 3.dp
        cols == 6 -> 4.dp
        cols == 5 -> 5.dp
        else -> homeGridGapX
    }

    fun adaptiveHomeGapY(rows: Int): Dp = when {
        rows >= 7 -> 3.dp
        rows == 6 -> 4.dp
        else -> homeGridGapY
    }

    fun adaptiveDrawerGridGap(cols: Int, userPaddingDp: Int): Dp {
        val base = when {
            cols >= 7 -> 4.dp
            cols == 6 -> 6.dp
            cols == 5 -> 7.dp
            else -> 9.dp
        }
        return (base + (userPaddingDp / 6f).dp).coerceIn(3.dp, 16.dp)
    }

    fun adaptiveDrawerIconSizeDp(
        requestedDp: Int,
        cellWidth: Dp,
        cellHeight: Dp,
        labelReserveDp: Dp
    ): Int {
        val screenScale = when (windowClass) {
            LayoutWindowClass.COMPACT -> if (containerWidth < 360.dp) 0.94f else 1f
            LayoutWindowClass.MEDIUM -> 1.12f
            LayoutWindowClass.EXPANDED -> 1.20f
        }
        val maxFitW = (cellWidth - 10.dp).value
        val maxFitH = (cellHeight - labelReserveDp - 10.dp).value
        val maxUpper = when (windowClass) {
            LayoutWindowClass.COMPACT -> 68
            LayoutWindowClass.MEDIUM -> 84
            LayoutWindowClass.EXPANDED -> 92
        }
        val maxCellFit = minOf(maxFitW, maxFitH).toInt().coerceIn(26, maxUpper)
        return kotlin.math.round(requestedDp.coerceIn(36, 84) * screenScale)
            .toInt()
            .coerceIn(26, maxCellFit)
    }
}

fun calculateAdaptiveLayoutMetrics(
    containerWidth: Dp,
    containerHeight: Dp
): AdaptiveLayoutMetrics {
    val windowClass = when {
        containerWidth >= 840.dp -> LayoutWindowClass.EXPANDED
        containerWidth >= 600.dp -> LayoutWindowClass.MEDIUM
        else -> LayoutWindowClass.COMPACT
    }
    val isLandscapeLike = containerWidth > containerHeight

    // Calculate Page Manager preview card width & aspect ratio so cards match the device's
    // actual proportions without overflowing vertically on short landscape tablets.
    val pageCardAspect = when {
        windowClass == LayoutWindowClass.COMPACT && !isLandscapeLike -> 0.56f
        isLandscapeLike -> (containerWidth / containerHeight.coerceAtLeast(1.dp)).coerceIn(1.05f, 1.38f)
        else -> (containerWidth / containerHeight.coerceAtLeast(1.dp)).coerceIn(0.66f, 0.80f)
    }
    val availableCarouselH = (containerHeight - 250.dp).coerceIn(180.dp, 460.dp)
    val pageCardWidth = when (windowClass) {
        LayoutWindowClass.COMPACT -> if (isLandscapeLike) {
            (availableCarouselH * pageCardAspect).coerceIn(220.dp, 280.dp)
        } else {
            216.dp
        }
        LayoutWindowClass.MEDIUM -> (availableCarouselH * pageCardAspect).coerceIn(240.dp, 320.dp)
        LayoutWindowClass.EXPANDED -> (availableCarouselH * pageCardAspect).coerceIn(280.dp, 380.dp)
    }

    return when (windowClass) {
        LayoutWindowClass.COMPACT -> AdaptiveLayoutMetrics(
            windowClass = windowClass,
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            isLandscapeLike = isLandscapeLike,
            homeCanvasMaxWidth = 580.dp,
            homeGridMarginH = 10.dp,
            homeGridMarginV = 6.dp,
            homeGridGapX = 6.dp,
            homeGridGapY = 6.dp,
            homeSearchBarMaxWidth = 420.dp,
            homeDockMaxWidth = 520.dp,
            homeDockOuterPaddingH = 14.dp,
            homeDockInnerPaddingV = 9.dp,
            homeIconMaxSizeDp = 72,
            drawerContentMaxWidth = 600.dp,
            drawerSearchBarMaxWidth = 600.dp,
            drawerHorizontalPadding = 18.dp,
            drawerCategoryColumns = 2,
            drawerCategoryCardMaxSide = 240.dp,
            drawerCategorySpacing = 18.dp,
            drawerGridColumnBoost = 0,
            drawerListMaxWidth = 600.dp,
            drawerListColumns = 1,
            drawerOpenedFolderMaxWidth = 560.dp,
            drawerOpenedFolderColumns = 4,
            homeFolderPopupMaxWidth = 396.dp,
            homeFolderPopupColumns = 3,
            homeFolderFullscreenMaxWidth = 560.dp,
            homeFolderFullscreenColumns = 4,
            useNavigationRail = false,
            useTwoPaneSettings = false,
            settingsContentMaxWidth = 640.dp,
            settingsPreviewPaneWidth = 0.dp,
            settingsHorizontalPadding = 16.dp,
            modalDialogMaxWidth = 460.dp,
            searchOverlayMaxWidth = 560.dp,
            pageManagerCardWidth = pageCardWidth,
            pageManagerCardAspectRatio = pageCardAspect,
            pageManagerBottomBarMaxWidth = 480.dp
        )

        LayoutWindowClass.MEDIUM -> AdaptiveLayoutMetrics(
            windowClass = windowClass,
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            isLandscapeLike = isLandscapeLike,
            homeCanvasMaxWidth = 800.dp,
            homeGridMarginH = 24.dp,
            homeGridMarginV = 12.dp,
            homeGridGapX = 12.dp,
            homeGridGapY = 10.dp,
            homeSearchBarMaxWidth = 400.dp,
            homeDockMaxWidth = 740.dp,
            homeDockOuterPaddingH = 24.dp,
            homeDockInnerPaddingV = 10.dp,
            homeIconMaxSizeDp = 74,
            drawerContentMaxWidth = if (isLandscapeLike) containerWidth.coerceAtMost(960.dp) else 820.dp,
            drawerSearchBarMaxWidth = 560.dp,
            drawerHorizontalPadding = if (isLandscapeLike) 24.dp else 28.dp,
            drawerCategoryColumns = if (isLandscapeLike) 5 else 3,
            drawerCategoryCardMaxSide = if (isLandscapeLike) 240.dp else 260.dp,
            drawerCategorySpacing = if (isLandscapeLike) 18.dp else 22.dp,
            drawerGridColumnBoost = 1,
            drawerListMaxWidth = 640.dp,
            drawerListColumns = 1,
            drawerOpenedFolderMaxWidth = 660.dp,
            drawerOpenedFolderColumns = 5,
            homeFolderPopupMaxWidth = 468.dp,
            homeFolderPopupColumns = 4,
            homeFolderFullscreenMaxWidth = 660.dp,
            homeFolderFullscreenColumns = 5,
            useNavigationRail = true,
            useTwoPaneSettings = false,
            settingsContentMaxWidth = 680.dp,
            settingsPreviewPaneWidth = 0.dp,
            settingsHorizontalPadding = 24.dp,
            modalDialogMaxWidth = 540.dp,
            searchOverlayMaxWidth = 620.dp,
            pageManagerCardWidth = pageCardWidth,
            pageManagerCardAspectRatio = pageCardAspect,
            pageManagerBottomBarMaxWidth = 520.dp
        )

        LayoutWindowClass.EXPANDED -> AdaptiveLayoutMetrics(
            windowClass = windowClass,
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            isLandscapeLike = isLandscapeLike,
            homeCanvasMaxWidth = if (containerWidth >= 1160.dp) 1140.dp else 1040.dp,
            homeGridMarginH = 36.dp,
            homeGridMarginV = 14.dp,
            homeGridGapX = 16.dp,
            homeGridGapY = 12.dp,
            homeSearchBarMaxWidth = 420.dp,
            homeDockMaxWidth = 1080.dp,
            homeDockOuterPaddingH = 32.dp,
            homeDockInnerPaddingV = 10.dp,
            homeIconMaxSizeDp = 76,
            drawerContentMaxWidth = when {
                isLandscapeLike -> containerWidth.coerceAtMost(1440.dp)
                containerWidth >= 1160.dp -> 1200.dp
                else -> 1080.dp
            },
            drawerSearchBarMaxWidth = 620.dp,
            drawerHorizontalPadding = if (isLandscapeLike) 28.dp else 36.dp,
            drawerCategoryColumns = when {
                isLandscapeLike && containerWidth >= 1040.dp -> 7
                isLandscapeLike -> 6
                containerWidth >= 1120.dp -> 5
                else -> 4
            },
            drawerCategoryCardMaxSide = 260.dp,
            drawerCategorySpacing = if (isLandscapeLike) 20.dp else 24.dp,
            drawerGridColumnBoost = 2,
            drawerListMaxWidth = 860.dp,
            drawerListColumns = 2,
            drawerOpenedFolderMaxWidth = 800.dp,
            drawerOpenedFolderColumns = 6,
            homeFolderPopupMaxWidth = 520.dp,
            homeFolderPopupColumns = 4,
            homeFolderFullscreenMaxWidth = 800.dp,
            homeFolderFullscreenColumns = 6,
            useNavigationRail = true,
            useTwoPaneSettings = true,
            settingsContentMaxWidth = 700.dp,
            settingsPreviewPaneWidth = if (containerWidth >= 1120.dp) 396.dp else 344.dp,
            settingsHorizontalPadding = 28.dp,
            modalDialogMaxWidth = 580.dp,
            searchOverlayMaxWidth = 680.dp,
            pageManagerCardWidth = pageCardWidth,
            pageManagerCardAspectRatio = pageCardAspect,
            pageManagerBottomBarMaxWidth = 560.dp
        )
    }
}
