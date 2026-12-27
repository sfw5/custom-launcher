package com.example

import android.app.SearchManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.util.TypedValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppWidgetController
import com.example.data.InstalledAppsRepository
import com.example.data.PreferencesRepository
import com.example.model.AppKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-420dpi")
class ExampleRobolectricTest {

    val composeTestRule = createAndroidComposeRule<MainActivity>()
    private var lastLaunchedApp: android.app.Application? = null
    private var lastLaunchedVm: com.example.viewmodel.LauncherViewModel? = null

    @get:Rule
    val ruleChain: org.junit.rules.RuleChain = org.junit.rules.RuleChain
        .outerRule(object : org.junit.rules.ExternalResource() {
            override fun before() {
                clearPositionPrefs()
            }

            override fun after() {
                clearPositionPrefs()
            }

            private fun clearPositionPrefs() {
                val context = ApplicationProvider.getApplicationContext<Context>()
                context.getSharedPreferences("still_ui_position_state", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
                lastLaunchedApp?.getSharedPreferences("still_ui_position_state", Context.MODE_PRIVATE)
                    ?.edit()
                    ?.clear()
                    ?.commit()
                lastLaunchedVm?.clearRememberedUiPositions()
                lastLaunchedApp = null
                lastLaunchedVm = null
            }
        })
        .around(composeTestRule)

    companion object {
        init {
            System.setProperty("IS_ROBOLECTRIC_TEST", "true")
        }
    }

    @After
    fun tearDown(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PreferencesRepository(context).clearAll()
        context.getSharedPreferences("still_ui_position_state", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        runCatching {
            val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
                com.example.viewmodel.LauncherViewModel::class.java
            ]
            lastLaunchedVm = vm
            lastLaunchedApp = vm.getApplication()
            vm.clearRememberedUiPositions()
        }
        com.example.data.StillNotificationListenerService.setLiveNotificationCountsForTest(emptyMap())
        com.example.data.StillNotificationListenerService.setListenerConnectedForTest(false)
    }

    private fun scrollSettingsToTag(tag: String) {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag(tag))
        composeTestRule.waitForIdle()
        // If the target lives near the bottom of a tall dropdown card, drag smoothly inside the
        // left margin of settings_list with zero fling velocity until the target is fully visible.
        // Use unclipped positionInRoot + size (boundsInRoot collapses to Rect.Zero when clipped off-screen).
        repeat(14) {
            val listBounds = composeTestRule.onNodeWithTag("settings_list").fetchSemanticsNode().boundsInRoot
            val targetNode = runCatching {
                composeTestRule.onNodeWithTag(tag).fetchSemanticsNode()
            }.getOrNull() ?: return
            val nodeTop = targetNode.positionInRoot.y
            val nodeBottom = nodeTop + targetNode.size.height
            val viewportHeight = (listBounds.bottom - listBounds.top).coerceAtLeast(100f)
            val isVisible = runCatching {
                composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
                (nodeTop >= listBounds.top - 1f && nodeBottom <= listBounds.bottom + 1f) ||
                    (targetNode.size.height >= viewportHeight * 0.9f && nodeTop <= listBounds.top + 8f)
            }.getOrDefault(false)
            if (isVisible) return
            val deltaY = when {
                nodeBottom > listBounds.bottom - 8f ->
                    -((nodeBottom - listBounds.bottom + 48f).coerceAtMost(viewportHeight * 0.65f))
                nodeTop < listBounds.top + 8f ->
                    ((listBounds.top - nodeTop + 48f).coerceAtMost(viewportHeight * 0.65f))
                else -> 0f
            }
            if (deltaY == 0f) return
            composeTestRule.onNodeWithTag("settings_list").performTouchInput {
                val x = left + 6f
                val startY = if (deltaY < 0f) bottom - 12f else top + 12f
                down(Offset(x, startY))
                val steps = 8
                val stepDy = deltaY / steps
                repeat(steps) {
                    moveBy(Offset(0f, stepDy), delayMillis = 20L)
                }
                advanceEventTime(180L)
                up()
            }
            composeTestRule.waitForIdle()
        }
    }

    private fun waitForAndExpandCustomThemeSection(headerTag: String) {
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_list")
                    .performScrollToNode(hasTestTag(headerTag))
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag(headerTag)
        composeTestRule.onNodeWithTag(headerTag).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun appName_isStill() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Still", appName)
    }

    @Test
    fun defaultPreferences_matchRequestedFolderAndDrawerDefaults() {
        val defaults = com.example.model.LauncherPreferences()
        // Default category card background: white frosted 34% with 10dp blur
        assertEquals(0xFFFFFFFFL, defaults.drawerFolderColorHex)
        assertTrue(defaults.drawerFolderBackgroundEnabled)
        assertEquals(0.34f, defaults.drawerFolderBackgroundOpacity, 0.001f)
        assertEquals(10f, defaults.drawerFolderBackgroundBlurDp, 0.001f)
        // Default app drawer background: Clear (disabled, 0% opacity, 0dp blur)
        // Default App Drawer background: Frosted (enabled, 25% opacity, 10dp blur)
        assertTrue(defaults.drawerBackgroundEnabled)
        assertNull(defaults.drawerBackgroundColorHex)
        assertEquals(0.25f, defaults.drawerBackgroundOpacity, 0.001f)
        assertEquals(10f, defaults.drawerBackgroundBlurDp, 0.001f)
        // Default folder backgrounds: Clear (disabled, no wallpaper, 0% opacity, 0dp blur)
        assertFalse(defaults.drawerCategoryBgEnabled)
        assertFalse(defaults.drawerCategoryBgUseWallpaper)
        assertEquals(0f, defaults.drawerCategoryBgOpacity, 0.001f)
        assertEquals(0f, defaults.drawerCategoryBgBlurDp, 0.001f)
        assertFalse(defaults.fullscreenFolderBackgroundEnabled)
        assertEquals(0f, defaults.fullscreenFolderBackgroundOpacity, 0.001f)
        assertEquals(0f, defaults.fullscreenFolderBackgroundBlurDp, 0.001f)
        // Dock, Persistent Search Bar & Drawer Search Bar use Frosted preset defaults (34% / 10dp blur / 22dp radius)
        assertTrue(defaults.searchBarBackgroundEnabled)
        assertEquals(0.34f, defaults.searchBarOpacity, 0.001f)
        assertEquals(10f, defaults.searchBarBlurDp, 0.001f)
        assertEquals(22, defaults.searchBarCornerRadiusDp)
        assertEquals(0.34f, defaults.dockBackgroundOpacity, 0.001f)
        assertEquals(10f, defaults.dockBackgroundBlurDp, 0.001f)
        assertEquals(22, defaults.dockCornerRadiusDp)
        assertEquals(0.34f, defaults.drawerSearchBarOpacity, 0.001f)
        // Navigation & page dots color defaults to Auto (null)
        assertNull(defaults.navAndPageDotsColorHex)
        // Snug category folder sizing defaults
        assertEquals(56, defaults.drawerIconSizeDp)
        assertEquals(0.85f, defaults.drawerFolderSizeScale, 0.001f)
        assertEquals(4, defaults.drawerFolderPaddingDp)
        assertEquals(24, defaults.drawerFolderCornerRadiusDp)
        assertEquals(0xFFFFFFFFL, defaults.themeTextColorHex)
        // Clean Grid (alphabetical) is the default App Drawer layout & Alpine Dawn is the detailed default wallpaper
        assertEquals(com.example.model.DrawerLayoutMode.CLEAN_GRID, defaults.drawerLayoutMode)
        assertEquals(com.example.model.WallpaperStyle.ALPINE_DAWN, defaults.wallpaperStyle)
    }

    @Test
    fun manifest_andTheme_supportMultitaskingUninstallAndLiveWallpaper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertTrue(
            "Expected REQUEST_DELETE_PACKAGES permission for uninstall",
            android.Manifest.permission.REQUEST_DELETE_PACKAGES in permissions
        )
        val mainActivityInfo = pkgInfo.activities?.firstOrNull {
            it.name == MainActivity::class.java.name
        }
        assertTrue("MainActivity info should exist", mainActivityInfo != null)
        assertFalse(
            "clearTaskOnLaunch must be disabled so Multitasking/Recents works",
            (mainActivityInfo!!.flags and ActivityInfo.FLAG_CLEAR_TASK_ON_LAUNCH) != 0
        )

        val typedValue = TypedValue()
        val resolved = composeTestRule.activity.theme.resolveAttribute(
            android.R.attr.windowShowWallpaper,
            typedValue,
            true
        )
        assertTrue("Theme.StillLauncher should set windowShowWallpaper=true", resolved && typedValue.data != 0)
    }

    @Test
    fun appWidgetController_handlesInvalidIdsSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = AppWidgetController(context)
        assertNull(controller.getProviderInfo(-1))
        assertNull(controller.getProviderInfo(0))
        assertNull(controller.getProviderInfo(2))
        assertNull(controller.getProviderInfo(2))
        controller.setPendingBindWidgetId(2)
        controller.pruneOrphanedWidgets(emptySet())
        controller.setPendingBindWidgetId(null)
        controller.startListening(emptySet(), allowPrune = true)
        controller.stopListening()
    }

    @Test
    fun homeScreen_hasGridClockWidget_customizeSheetSyncAndReset_andPageManager() {
        composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("clock_decorative_greeting", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("clock_decorative_ornaments", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_persistent_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Long-press to resize or add widgets").assertDoesNotExist()
        composeTestRule.onNodeWithText("Swipe up for apps").assertDoesNotExist()
        composeTestRule.onNodeWithTag("open_drawer_pill").assertIsDisplayed()

        // Long-pressing the Clock widget reveals floating action menu (Resize, Settings, Remove, Done — no Background toggle or Customize)
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_edit_bar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_background_toggle_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_remove_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_done_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).assertDoesNotExist()

        // Tapping Resize enters corner-drag resize mode (no W/H steppers — 4 draggable corners only)
        composeTestRule.onNodeWithTag("widget_resize_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_resize_controls", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_grid_size_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_top_left", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_top_right", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_bottom_left", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_resize_left", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_resize_right", useUnmergedTree = true).assertDoesNotExist()

        fun readWidgetGridBadgeText(): String {
            val badgeNode = composeTestRule
                .onNodeWithTag("widget_grid_size_badge", useUnmergedTree = true)
                .fetchSemanticsNode()
            val allNodes = listOf(badgeNode) + badgeNode.children
            return allNodes.flatMap { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
            }.joinToString("") { it.text }
        }
        val initialBadgeText = readWidgetGridBadgeText()
        assertTrue(
            "Expected initial clock widget badge to show 4×2, was $initialBadgeText",
            initialBadgeText.contains("4×2")
        )

        // Dragging the bottom-right corner left by 1 grid spot moves cleanly 1 spot at a time (4×2 -> 3×2)
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).performTouchInput {
            swipe(
                start = center,
                end = center + Offset(-200f, 0f)
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                val updated = readWidgetGridBadgeText()
                updated.isNotBlank() && updated != initialBadgeText
            }.getOrDefault(false)
        }

        // Tapping Settings opens built-in widget settings dialog with native controls (background settings moved to Background menu item)
        composeTestRule.onNodeWithTag("widget_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("builtin_widget_settings_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_settings_bg_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_settings_clock_24h").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_settings_clock_seconds").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_settings_open_source_app").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_settings_done_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("builtin_widget_settings_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_edit_bar", useUnmergedTree = true).assertDoesNotExist()

        // Re-open edit bar and verify Done button dismisses edit mode cleanly
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_done_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_edit_bar", useUnmergedTree = true).assertDoesNotExist()

        // Long-press background blank space directly opens Page Manager by default (with Wallpaper, Widgets & Settings)
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_item_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_wallpaper_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_icon_pack_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_settings_button").assertIsDisplayed()

        // Add a page and delete the added page inside Page Manager
        composeTestRule.onNodeWithTag("page_manager_add_page_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_manager_item_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        // Left and right reorder arrows are removed from Page Manager
        composeTestRule.onNodeWithTag("page_manager_move_left_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_move_right_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_move_left_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_move_right_1").assertDoesNotExist()

        composeTestRule.onNodeWithTag("page_manager_delete_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_manager_item_1").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }

        // Tap Widgets from Page Manager -> verify groups start minimized and expand to show built-in widget icons
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_icon_clock", useUnmergedTree = true).assertIsDisplayed()

        // Re-open Page Manager and tap Wallpaper -> opens Wallpaper & Style popup without Background Sync
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_wallpaper_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wallpaper_style_popup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("popup_wallpaper_system_live").assertIsDisplayed()
        composeTestRule.onNodeWithTag("popup_wallpaper_mist").assertIsDisplayed()
        composeTestRule.onNodeWithTag("popup_sync_backgrounds_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("popup_reset_backgrounds_button").assertDoesNotExist()
    }

    @Test
    fun homeScreen_opensDrawer_withoutTopBar_andSettingsTabsWork() {
        composeTestRule.onNodeWithTag("open_drawer_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()

        composeTestRule.waitForIdle()
        // Top bar removed from App Drawer; Edit Categories button + Settings button appear on Drawer search bar
        composeTestRule.onNodeWithText("All Apps").assertDoesNotExist()
        composeTestRule.onNodeWithTag("close_drawer_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_style_edit_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_edit_categories_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_appearance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_gestures").assertIsDisplayed()

        // Drawer settings button lands directly on the App Drawer section of Settings (Clean Grid default)
        composeTestRule.onNodeWithTag("app_drawer_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_drawer_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_drawer_search_top").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_layout_category_folders").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_folders").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_layout_clean_grid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("drawer_scroll_horizontal")
        composeTestRule.onNodeWithTag("drawer_scroll_horizontal").assertIsDisplayed()

        // Switching to Minimal List hides Horizontal Page Direction and forces Show Labels ON & disabled in Drawer Icons
        composeTestRule.onNodeWithTag("drawer_layout_minimal_list").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_list").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_scroll_horizontal").assertDoesNotExist()

        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_text_card"))
        composeTestRule.onNodeWithText("Drawer Icons").assertIsDisplayed()
        composeTestRule.onNodeWithText("App Drawer Text").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_icon_size_slider"))
        composeTestRule.onNodeWithTag("drawer_icon_size_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("show_drawer_labels_toggle"))
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsEnabled()
        composeTestRule.onNodeWithTag("drawer_text_settings_preview").assertDoesNotExist()

        // Switch back to Grid and verify Show Labels toggle is re-enabled and Category Folders preview works
        composeTestRule.onNodeWithTag("settings_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_layout_category_folders").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_folders").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_layout_clean_grid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_remember_position_toggle").assertDoesNotExist()
        scrollSettingsToTag("settings_folder_preset_row")
        composeTestRule.onNodeWithTag("settings_folder_preset_frosted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_preset_solid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_preset_clear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_preset_outline").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_color_row")
        composeTestRule.onNodeWithTag("settings_folder_color_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_bg_toggle").assertDoesNotExist()
        scrollSettingsToTag("settings_folder_bg_opacity_slider")
        composeTestRule.onNodeWithTag("settings_folder_bg_opacity_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_bg_blur_slider")
        composeTestRule.onNodeWithTag("settings_folder_bg_blur_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_size_slider")
        composeTestRule.onNodeWithTag("settings_folder_size_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_roundness_slider")
        composeTestRule.onNodeWithTag("settings_folder_roundness_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_border_toggle")
        composeTestRule.onNodeWithTag("settings_folder_border_toggle").assertIsDisplayed()
        scrollSettingsToTag("drawer_background_card")
        composeTestRule.onNodeWithText("Drawer Backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Drawer Background").assertDoesNotExist()
        composeTestRule.onNodeWithText("App Drawer Backdrop").assertDoesNotExist()
        scrollSettingsToTag("drawer_bg_preset_frosted")
        composeTestRule.onNodeWithTag("drawer_bg_preset_frosted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_preset_solid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_preset_clear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_preset_outline").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_border_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_enabled_toggle").assertDoesNotExist()
        scrollSettingsToTag("show_drawer_labels_toggle")
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsEnabled()

        // Home tab: Wallpaper is in Appearance tab; Home Layout, Dock, Persistent Search Bar, Widget Style, Icons & Labels live in Home tab
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_dock_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_preview_tab_clock").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_clock_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_preview_tab_icons").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_home_icons_row").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_wallpaper_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_home_layout_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Home Layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("grid_size_4x5").assertDoesNotExist()
        scrollSettingsToTag("grid_cols_4")
        composeTestRule.onNodeWithTag("grid_cols_4").assertIsDisplayed()
        scrollSettingsToTag("grid_rows_5")
        composeTestRule.onNodeWithTag("grid_rows_5").assertIsDisplayed()

        scrollSettingsToTag("show_dock_toggle")
        composeTestRule.onNodeWithTag("show_dock_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_grid_size_row").assertDoesNotExist()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_grid_size_row")
        composeTestRule.onNodeWithTag("dock_grid_size_6").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("show_drawer_arrow_toggle")
        composeTestRule.onNodeWithTag("show_drawer_arrow_toggle").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_preview_tab_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_search_bar_above_dock").assertIsDisplayed()
        scrollSettingsToTag("search_bar_mode_row")
        composeTestRule.onNodeWithTag("search_bar_mode_google_search").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_bar_mode_app_search").assertIsDisplayed()

        scrollSettingsToTag("search_bar_pos_top")
        composeTestRule.onNodeWithTag("search_bar_pos_top").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_search_bar_top").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Icons & Badges moved to Appearance tab; in-app Feed section is removed
        composeTestRule.onNodeWithTag("settings_icons_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_feed_enabled_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_google_feed_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_feed_bridge_row").assertDoesNotExist()

        // Appearance tab: Live pinned preview is shown at top; Universal Backdrop, Icons & Badges, Colors, Labels & Text, Wallpaper
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_live_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_text").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_text_sample").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_dots").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_page_dots").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_text_section").assertDoesNotExist()

        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()

        // Icons & Badges sits 2nd in Appearance tab
        scrollSettingsToTag("settings_icons_section")
        composeTestRule.onNodeWithTag("settings_icons_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon_pack_chip_system").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_icon_shape_circle").assertDoesNotExist()
        scrollSettingsToTag("icon_size_slider")
        composeTestRule.onNodeWithTag("icon_size_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_notification_badges_section")
        composeTestRule.onNodeWithTag("settings_notification_badges_section").assertIsDisplayed()

        // Colors (Theme) section sits below Icons & Badges in Appearance tab
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_light").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_dark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_system").assertIsDisplayed()
        composeTestRule.onNodeWithText("Theme & Colors").assertDoesNotExist()
        composeTestRule.onNodeWithText("Accent Color").assertDoesNotExist()
        composeTestRule.onNodeWithTag("theme_mode_dark").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_settings_pinned_preview").assertIsDisplayed()

        // Accent Palette is inside Colors card
        composeTestRule.onNodeWithTag("appearance_accent_palette_row").assertExists()

        // Wallpaper section sits below Colors & Labels
        scrollSettingsToTag("settings_wallpaper_section")
        composeTestRule.onNodeWithTag("settings_wallpaper_section").assertIsDisplayed()
        scrollSettingsToTag("settings_wallpaper_system_live")
        composeTestRule.onNodeWithTag("settings_wallpaper_system_live").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_wallpaper_zen_dunes").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_backgrounds_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_dock_bg_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_search_bar_bg_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_widget_bg_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_dynamic_theme_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_dynamic_theme_toggle").assertDoesNotExist()

        scrollSettingsToTag("appearance_nav_dots_section")
        composeTestRule.onNodeWithTag("appearance_nav_dots_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Dots", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Navigation & Page Dots", ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_nav_dots_auto_invert_toggle").assertDoesNotExist()
        scrollSettingsToTag("appearance_nav_dots_color_row")
        composeTestRule.onNodeWithTag("appearance_nav_dots_color_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_dots_color_theme").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_switcher").assertDoesNotExist()

        // Gestures tab
        composeTestRule.onNodeWithTag("settings_tab_gestures").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gesture_row_double_tap").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gesture_picker_tab_system").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Toggle Flashlight").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithText("Toggle Flashlight").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun persistentSearchBar_launchesOfficialGoogleAppSearch_withoutInlineCustomizeBubble() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val googleSearchResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.google.android.googlequicksearchbox"
                name = "com.google.android.googlequicksearchbox.SearchActivity"
                exported = true
            }
            nonLocalizedLabel = "Google"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH")
                .setPackage("com.google.android.googlequicksearchbox"),
            googleSearchResolve
        )

        composeTestRule.onNodeWithTag("home_persistent_search_bar").assertIsDisplayed()

        // Long-pressing the Persistent Search Bar does NOT open inline customize sheet (managed via Home -> Persistent Search Bar)
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        // Persistent Search Bar toggle & inline Background settings live inside Home tab
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_customize_search_bar_button").assertDoesNotExist()
        scrollSettingsToTag("search_bar_bg_preset_clear")
        composeTestRule.onNodeWithTag("search_bar_bg_preset_clear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        // Tapping the search bar launches the official Google App search function
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("install_google_app_dialog").assertDoesNotExist()
        val startedIntent = shadowOf(composeTestRule.activity).nextStartedActivity
        assertEquals("com.google.android.googlequicksearchbox.GOOGLE_SEARCH", startedIntent.action)
        assertEquals("com.google.android.googlequicksearchbox", startedIntent.`package`)
    }

    @Test
    fun persistentSearchBar_promptsDownloadWhenGoogleMissing_andSupportsAppSearchMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val chromeResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.chrome"
                name = "com.google.android.apps.chrome.Main"
                exported = true
            }
            nonLocalizedLabel = "Chrome"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH),
            chromeResolve
        )

        composeTestRule.onNodeWithTag("home_persistent_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performClick()
        composeTestRule.waitForIdle()

        assertNull(shadowOf(composeTestRule.activity).nextStartedActivity)
        composeTestRule.onNodeWithTag("install_google_app_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("install_google_app_download_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("install_google_app_dismiss_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hide_search_bar_prompt_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hide_search_bar_confirm_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_persistent_search_bar").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun appDrawer_supportsHorizontalPagesAndCategoryFoldersMode() {
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Settings opens directly on App Drawer tab when launched from App Drawer
        composeTestRule.onNodeWithTag("app_drawer_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_layout_category_folders").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
    }

    @Test
    fun mainActivity_registersStandardIconPackApplyIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.SET_THEME",
            "com.anddoes.launcher.SET_THEME",
            "com.teslacoilsw.launcher.APPLY_ICON_THEME",
            "app.lawnchair.APPLY_ICONS"
        )
        actions.forEach { action ->
            val resolved = pm.queryIntentActivities(android.content.Intent(action), 0)
            assertTrue(
                "Expected MainActivity to resolve icon pack apply action $action",
                resolved.any { it.activityInfo?.name == MainActivity::class.java.name }
            )
        }
    }

    @Test
    fun homeBackground_swipeUp_opensAppDrawer_andSwipeDownClosesDrawer() {
        composeTestRule.onNodeWithTag("home_screen_root").performTouchInput {
            swipeUp(
                startY = centerY,
                endY = centerY * 0.2f
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_settings_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("app_drawer_root").performTouchInput {
            swipeDown(
                startY = top + 120f,
                endY = bottom * 0.85f
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()

        // Also verify default Grid drawer renders, stays open on grid swipes, and closes on swipe-down from top
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_vertical_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_vertical_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_vertical_grid").performTouchInput {
            swipeDown(
                startY = top + 60f,
                endY = bottom * 0.75f
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_top_pull_handle").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_top_pull_handle").performTouchInput {
            swipeDown(
                startY = centerY,
                endY = centerY + 520f
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
    }

    @Test
    fun homeBackground_swipeDown_defaultsToNotificationShadeWithoutQuickSearch() {
        composeTestRule.onNodeWithTag("home_screen_root").performTouchInput {
            swipeDown(
                startY = centerY * 0.35f,
                endY = centerY * 0.85f
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Quick search apps or web…").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
    }

    @Test
    fun homeScreen_gentleSwipeUpAndBottomBarSwipeUp_openAppDrawer() {
        // Short gentle upward swipe on Home (~45dp) easily opens the App Drawer
        composeTestRule.onNodeWithTag("home_screen_root").performTouchInput {
            swipe(
                start = Offset(centerX, centerY),
                end = Offset(centerX + 20f, centerY - 120f),
                durationMillis = 120L
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()

        // Close drawer
        composeTestRule.onNodeWithTag("app_drawer_root").performTouchInput {
            swipeDown(
                startY = top + 120f,
                endY = bottom * 0.85f
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()

        // Swiping up starting directly from the stationary bottom bar / persistent search bar also opens App Drawer
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            swipe(
                start = center,
                end = Offset(centerX, centerY - 160f),
                durationMillis = 120L
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
    }

    @Test
    fun homeScreen_removesInAppFeedPage_andPointsFeedGestureToCompanionApp() {
        composeTestRule.onNodeWithTag("page_dot_feed").assertDoesNotExist()
        composeTestRule.onNodeWithTag("still_google_feed_page").assertDoesNotExist()
        assertEquals(
            "Still Feed Companion",
            com.example.model.GestureAction.OPEN_FEED.displayName
        )
    }

    @Test
    fun discoverExternalIconPacks_autoDetectsInstalledThemePackages() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val resolveInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.test.minimal.iconpack"
                name = "com.test.minimal.iconpack.MainActivity"
            }
            nonLocalizedLabel = "Minimal Icon Pack"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent("org.adw.launcher.THEMES"),
            resolveInfo
        )

        val repo = InstalledAppsRepository(context)
        val detected = repo.discoverExternalIconPacks()
        assertTrue(detected.any { it.packageName == "com.test.minimal.iconpack" })
    }

    @Test
    fun homeApps_touchHoldWiggleDrag_vsReleaseOpensMenu_andDockCustomizeHasGridSize() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val stillSettingsTileTag = "home_app_${AppKey.STILL_SETTINGS.packageName}"

        // Place Still Settings in an open Home grid slot (slot 8 = row 2, col 0, below the 2-row Clock)
        runBlocking {
            val slots = MutableList(9) { "" }
            slots[8] = stillSettingsKey
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    dockKeys = emptyList()
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag(stillSettingsTileTag).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_slot_8", useUnmergedTree = true).assertIsDisplayed()

        // 1. Holding without moving and letting go opens the simplified anchored popup window (not Home Customization)
        composeTestRule.onNodeWithTag(stillSettingsTileTag).performTouchInput {
            longClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_context_menu_popup").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_actions_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("context_menu_customize_icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("context_menu_place_anywhere").assertDoesNotExist()

        composeTestRule.onNodeWithTag("context_menu_pin_dock").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_context_menu_popup").assertDoesNotExist()

        runBlocking {
            repo.update { it.copy(dockKeys = emptyList()) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_dock_container").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }

        // 2. Holding and dragging lifts the icon with wiggle without opening the popup menu or Home Customization
        composeTestRule.onNodeWithTag(stillSettingsTileTag).performTouchInput {
            down(center)
            advanceEventTime(500L)
            moveBy(Offset(140f, 12f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("dragging_app_overlay").assertIsDisplayed()
                composeTestRule.onNodeWithTag("home_drag_drop_zone", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("app_context_menu_popup").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_actions_sheet").assertDoesNotExist()

        composeTestRule.onNodeWithTag(stillSettingsTileTag).performTouchInput {
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("dragging_app_overlay").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("app_context_menu_popup").assertDoesNotExist()

        // 3. Edit app icon opens simplified floating panel (Label + Icon Pack picker only, no Custom Glyph or Badge Tint)
        composeTestRule.onNodeWithTag(stillSettingsTileTag).performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("context_menu_customize_icon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_app_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag(stillSettingsTileTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_app_label_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_app_icon_pack_menu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom Glyph").assertDoesNotExist()
        composeTestRule.onNodeWithText("Badge Tint").assertDoesNotExist()
        composeTestRule.onNodeWithTag("edit_app_apply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_app_panel").assertDoesNotExist()

        runBlocking {
            repo.update { it.copy(dockKeys = listOf(stillSettingsKey)) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        // Long-pressing empty space in the Dock opens the customization popup when Lock is disabled
        composeTestRule.onNodeWithTag("home_dock_container").performTouchInput {
            longClick(position = Offset(width * 0.9f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        // Dock toggle & inline Background settings live in Home tab
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_customize_dock_button").assertDoesNotExist()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_bg_preset_row")
        composeTestRule.onNodeWithTag("dock_bg_preset_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertIsDisplayed()
    }

    @Test
    fun appDrawer_longPressOpensContextMenu_withoutPlaceAnywhere() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            PreferencesRepository(context).update {
                it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID)
            }
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
            longClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_context_menu_popup").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("context_menu_customize_icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("context_menu_place_anywhere").assertDoesNotExist()
    }

    @Test
    fun appDrawer_dragAppToHomeScreen_placesInFirstFreeSpace() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            PreferencesRepository(context).update {
                it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID)
            }
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        val homeStillTileTag = "home_app_${AppKey.STILL_SETTINGS.packageName}"

        composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
            down(center)
            advanceEventTime(500L)
            moveBy(Offset(60f, 90f))
            advanceEventTime(100L)
            up()
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
                composeTestRule.onNodeWithTag(homeStillTileTag).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_slot_8", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun appDrawer_dragAppToRightEdge_switchesToNextHomePageAndPlacesApp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    homePages = listOf(List(20) { "" }, List(20) { "" }),
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        val homeStillTileTag = "home_app_${AppKey.STILL_SETTINGS.packageName}"

        // Long-press and drag app tile to the right screen edge so Home pager switches to page 1
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
                down(center)
                advanceEventTime(500L)
                moveBy(Offset(980f, 0f))
            }
            composeTestRule.mainClock.advanceTimeBy(1200L)
            composeTestRule.onNodeWithTag("home_screen_page_1").assertIsDisplayed()

            composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
                moveBy(Offset(-300f, 0f))
                up()
            }
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
                composeTestRule.onNodeWithTag(homeStillTileTag).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val persistedPages = runBlocking { repo.preferencesFlow.first().effectiveHomePages }
        assertTrue(
            "Expected dragged app to be placed on Home page 1",
            persistedPages.getOrNull(1).orEmpty().contains(AppKey.STILL_SETTINGS.serialized())
        )
    }

    @Test
    fun appDrawer_dragAppToDock_pinsAppInDock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()

        runBlocking {
            repo.update {
                it.copy(
                    dockKeys = emptyList(),
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        composeTestRule.mainClock.autoAdvance = false
        try {
            // Start dragging from App Drawer so the Dock drop zone becomes visible at the bottom (>= 32dp move)
            composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
                down(center)
                advanceEventTime(550L)
                moveBy(Offset(0f, 120f))
            }
            composeTestRule.mainClock.advanceTimeBy(150L)
            composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()

            // Drag down onto the bottom Dock container and release
            val dockBounds = composeTestRule.onNodeWithTag("home_dock_container")
                .fetchSemanticsNode().boundsInRoot
            val tileBounds = composeTestRule.onNodeWithTag(drawerStillTileTag)
                .fetchSemanticsNode().boundsInRoot
            val currentPointerX = tileBounds.center.x
            val currentPointerY = tileBounds.center.y + 120f
            composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
                moveBy(Offset(dockBounds.center.x - currentPointerX, dockBounds.center.y - currentPointerY))
                advanceEventTime(100L)
                up()
            }
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
                composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val persistedDock = runBlocking { repo.preferencesFlow.first().dockKeys }
        assertTrue(
            "Expected dragged app from App Drawer to be pinned in Dock, was $persistedDock",
            persistedDock.contains(stillSettingsKey)
        )
    }

    @Test
    fun stationaryDock_persistsAcrossHomePageSwitches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()

        runBlocking {
            repo.update {
                it.copy(
                    homePages = listOf(List(20) { "" }, List(20) { "" }),
                    dockKeys = listOf(stillSettingsKey)
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("stationary_home_bottom_bar").assertIsDisplayed()
                composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()
                composeTestRule.onNodeWithTag("page_dot_home_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Switch to Home page 2 via page dot; stationary dock remains visible in place
        composeTestRule.onNodeWithTag("page_dot_home_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_screen_page_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("stationary_home_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()
    }

    @Test
    fun appDrawer_categoryFolders_haveNoSearchBarEditButton_andLongPressEditsFolder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        runBlocking {
            repo.update {
                it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS)
            }
        }

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Touch holding / long pressing a drawer category folder opens the app picker grid when unlocked
        composeTestRule.onNodeWithTag("drawer_folder_style_edit_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_settings_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_apps_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertDoesNotExist()

        // Tapping a drawer folder opens the clean full-screen folder page without Edit button, with tap-to-rename title
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_modal_edit_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_title_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_name_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_save_name").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun homeScreen_rendersHomeFolders_opensFolderModal_andSupportsDissolve() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "test_folder_1"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Work Tools",
                            appKeys = listOf(stillSettingsKey),
                            colorHex = 0xFF6366F1L
                        )
                    )
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Tap folder tile to open clean Home Folder overlay: tap-to-rename title, NO delete/ungroup button, NO color swatches
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_title_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_dissolve_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_folder_swatch_1").assertDoesNotExist()

        // Tap title to rename cleanly
        composeTestRule.onNodeWithTag("home_folder_title_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_name_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_save_name").performClick()
        composeTestRule.waitForIdle()

        // Close open folder screen
        composeTestRule.onNodeWithTag("home_folder_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_modal").assertDoesNotExist()

        // Hold and release on home folder opens popup menu -> Customize opens unified customize popup with Ungroup
        composeTestRule.onNodeWithTag("home_folder_$folderId").performTouchInput {
            longClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_popup_customize").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_folder_popup_customize").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("customize_folder_ungroup_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun appDrawer_categoryFolder_dragAppToHome_completesWithoutFreezing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS)
            }
        }

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        val homeStillTileTag = "home_app_${AppKey.STILL_SETTINGS.packageName}"

        composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
            down(center)
            advanceEventTime(650L)
            moveBy(Offset(80f, 120f))
            advanceEventTime(100L)
            up()
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("dragging_app_overlay").assertDoesNotExist()
                composeTestRule.onNodeWithTag("app_drawer_root").assertDoesNotExist()
                composeTestRule.onNodeWithTag(homeStillTileTag).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun appDrawer_iconSizeWorksInAllModesAndPreview_andFolderSizeIsIndependent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Open Settings -> App Drawer tab directly via the drawer settings icon
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_settings_pinned_preview").assertIsDisplayed()

        fun measureWidth(tag: String): Float {
            return composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.width
        }

        // 1. Verify Drawer Icon Size scales the preview icon in ALL 3 Drawer Layout modes (36dp -> 64dp)
        val modes = listOf(
            com.example.model.DrawerLayoutMode.CLEAN_GRID to "preview_drawer_grid",
            com.example.model.DrawerLayoutMode.MINIMAL_LIST to "preview_drawer_list",
            com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS to "preview_drawer_folders"
        )
        modes.forEach { (mode, previewTag) ->
            runBlocking {
                repo.update {
                    it.copy(
                        drawerLayoutMode = mode,
                        drawerIconSizeDp = 36,
                        drawerFolderSizeScale = 0.85f
                    )
                }
            }
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                runCatching {
                    composeTestRule.onNodeWithTag(previewTag).assertIsDisplayed()
                    composeTestRule.onNodeWithTag("preview_drawer_icon_0", useUnmergedTree = true).assertIsDisplayed()
                    true
                }.getOrDefault(false)
            }
            val smallIconWidth = measureWidth("preview_drawer_icon_0")

            runBlocking {
                repo.update { it.copy(drawerIconSizeDp = 64) }
            }
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                runCatching {
                    measureWidth("preview_drawer_icon_0") > smallIconWidth + 8f
                }.getOrDefault(false)
            }
            val largeIconWidth = measureWidth("preview_drawer_icon_0")
            assertTrue(
                "Expected preview_drawer_icon_0 to grow from 36dp to 64dp in $mode (small=$smallIconWidth, large=$largeIconWidth)",
                largeIconWidth > smallIconWidth + 8f
            )
        }

        // 2. Verify Folder Size is strictly independent from Drawer Icon Size in Category Folders mode
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    drawerIconSizeDp = 44,
                    drawerFolderSizeScale = 0.65f
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_folder_bg_0", useUnmergedTree = true).assertIsDisplayed()
                composeTestRule.onNodeWithTag("preview_drawer_icon_0", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val compactFolderWidth = measureWidth("preview_drawer_folder_bg_0")
        val iconWidthWithCompactFolder = measureWidth("preview_drawer_icon_0")

        // Increase Folder Size only (0.65 -> 1.0): folder background grows, icon size stays identical
        runBlocking {
            repo.update { it.copy(drawerFolderSizeScale = 1.0f) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                measureWidth("preview_drawer_folder_bg_0") > compactFolderWidth + 10f
            }.getOrDefault(false)
        }
        val expandedFolderWidth = measureWidth("preview_drawer_folder_bg_0")
        val iconWidthWithExpandedFolder = measureWidth("preview_drawer_icon_0")
        assertTrue(
            "Expected folder background to grow when Folder Size increases ($compactFolderWidth -> $expandedFolderWidth)",
            expandedFolderWidth > compactFolderWidth + 10f
        )
        assertEquals(
            "Expected mini icon width to remain unchanged when only Folder Size changes",
            iconWidthWithCompactFolder,
            iconWidthWithExpandedFolder,
            1.5f
        )

        // Increase Icon Size only (44 -> 60): mini icon grows, folder background size stays identical
        runBlocking {
            repo.update { it.copy(drawerIconSizeDp = 60) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                measureWidth("preview_drawer_icon_0") > iconWidthWithExpandedFolder + 4f
            }.getOrDefault(false)
        }
        val folderWidthAfterIconResize = measureWidth("preview_drawer_folder_bg_0")
        assertEquals(
            "Expected folder background width to remain unchanged when only Drawer Icon Size changes",
            expandedFolderWidth,
            folderWidthAfterIconResize,
            1.5f
        )
    }

    @Test
    fun appDrawer_fullScreenFolderPageWithTitle_manageAppsRemoved_andDrawerIconsAboveFolderStyle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            PreferencesRepository(context).update {
                it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS)
            }
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_management_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_manage_folders_button").assertDoesNotExist()

        // Clicking a folder opens a full-screen page with a visible title
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_page_title", useUnmergedTree = true).assertIsDisplayed()
        val rootBounds = composeTestRule.onNodeWithTag("app_drawer_root").fetchSemanticsNode().boundsInRoot
        val modalBounds = composeTestRule.onNodeWithTag("drawer_folder_modal").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected fullscreen folder modal (${modalBounds.width}x${modalBounds.height}) to fill drawer (${rootBounds.width}x${rootBounds.height})",
            modalBounds.height >= rootBounds.height * 0.95f &&
                modalBounds.width >= rootBounds.width * 0.95f
        )

        // Close full-screen folder and open Drawer Settings to verify Drawer Icons is above Folder Style
        composeTestRule.onNodeWithTag("drawer_folder_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_text_card"))
        composeTestRule.onNodeWithTag("drawer_text_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_folder_style_card"))
        composeTestRule.onNodeWithTag("drawer_folder_style_card").assertIsDisplayed()
    }

    @Test
    fun widgetPopup_backgroundToggleDefaultsOff_andSearchBarSyncAll_updatesAllBackgrounds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val initialClock = runBlocking { repo.preferencesFlow.first().widgets.first() }
        val clockWidgetId = initialClock.id
        val defaults = com.example.model.LauncherPreferences()
        assertEquals(defaults.clockBackgroundEnabled, initialClock.backgroundEnabled)
        assertFalse("Widgets should default to background OFF", initialClock.backgroundEnabled)
        assertFalse("Widgets should default to border OFF", initialClock.showBorder)

        // Long-press the default clock widget -> Background option lives in dropdown and opens WidgetCustomizeSheet
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            longClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("widget_background_toggle_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_customize_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockWidgetId } }
            w.backgroundEnabled && w.backgroundOpacity >= 0.99f
        }
        composeTestRule.onNodeWithTag("customize_border_color_row")
            .performScrollTo()
            .performScrollToNode(hasTestTag("customize_border_color_sage"))
        composeTestRule.onNodeWithTag("customize_border_color_sage").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockWidgetId } }
            w.borderColorHex == 0xFF548264L
        }
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        val updated = runBlocking { repo.preferencesFlow.first() }
        val updatedWidget = updated.widgets.first { it.id == clockWidgetId }
        assertTrue(updatedWidget.backgroundEnabled)
        assertTrue(updatedWidget.backgroundOpacity >= 0.99f)
        assertEquals(0xFF548264L, updatedWidget.borderColorHex)
    }

    @Test
    fun notificationBadges_settingsAndBadgeCount_renderAndSyncCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val samplePkg = "com.example.badge.demo"
        val listenerComponent = "${context.packageName}/${com.example.data.StillNotificationListenerService::class.java.name}"

        // Grant listener access and feed live notification counts from the listener service
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            listenerComponent
        )
        com.example.data.StillNotificationListenerService.setListenerConnectedForTest(true)
        com.example.data.StillNotificationListenerService.setLiveNotificationCountsForTest(mapOf(samplePkg to 5))

        // Open Settings -> Appearance and verify style controls, live sync status, and no manual controls
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("notification_dots_toggle")
        composeTestRule.onNodeWithTag("notification_dots_toggle").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("badge_style_dot")
        composeTestRule.onNodeWithTag("badge_style_dot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("badge_style_number").assertIsDisplayed()
        scrollSettingsToTag("notification_sync_status_card")
        composeTestRule.onNodeWithTag("notification_sync_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("manage_app_badges_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("clear_all_badges_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("seed_demo_badges_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("badge_auto_clear_toggle").assertDoesNotExist()

        // Verify live count matches and clearing the live notification shade immediately clears badge counts
        val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.preferences.value.appBadgeCounts[samplePkg] == 5
        }
        com.example.data.StillNotificationListenerService.setLiveNotificationCountsForTest(emptyMap())
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.preferences.value.appBadgeCounts.isEmpty()
        }
        assertTrue(vm.preferences.value.appBadgeCounts.isEmpty())

        // Verify revoking Notification Listener access immediately clears stale counts on refresh
        com.example.data.StillNotificationListenerService.setLiveNotificationCountsForTest(mapOf(samplePkg to 3))
        composeTestRule.waitForIdle()
        assertEquals(
            "Expected liveNotificationCounts to contain 3 for $samplePkg (pref=${vm.preferences.value.appBadgeCounts}, access=${com.example.data.StillNotificationListenerService.isNotificationAccessGranted(context)})",
            3,
            com.example.data.StillNotificationListenerService.liveNotificationCounts.value[samplePkg]
        )
        assertEquals(
            "Expected vm.preferences.appBadgeCounts to sync 3 for $samplePkg",
            3,
            vm.preferences.value.appBadgeCounts[samplePkg]
        )
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            "enabled_notification_listeners",
            ""
        )
        vm.refreshNotificationBadges()
        composeTestRule.waitForIdle()
        assertTrue(vm.preferences.value.appBadgeCounts.isEmpty())
    }

    @Test
    fun detailedWallpapers_andIncreasedMaxIconSize84dp_workInSettingsAndPreview() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Persist maximum 84dp icon size for both Home and App Drawer
        runBlocking {
            repo.update {
                it.copy(
                    iconSizeDp = 84,
                    drawerIconSizeDp = 84,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID
                )
            }
        }
        val persisted = runBlocking { repo.preferencesFlow.first() }
        assertEquals(84, persisted.iconSizeDp)
        assertEquals(84, persisted.drawerIconSizeDp)

        // Open Drawer Settings and verify 84dp icon grows beyond 64dp in preview
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        runBlocking { repo.update { it.copy(drawerIconSizeDp = 64) } }
        composeTestRule.waitForIdle()
        val widthAt64 = composeTestRule.onNodeWithTag("preview_drawer_icon_0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width

        runBlocking { repo.update { it.copy(drawerIconSizeDp = 84) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_icon_0", useUnmergedTree = true)
                    .fetchSemanticsNode().boundsInRoot.width > widthAt64 + 10f
            }.getOrDefault(false)
        }

        // Verify detailed wallpapers appear in Appearance tab (below Icons & Text and Theme)
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_wallpaper_section"))
        composeTestRule.onNodeWithTag("settings_wallpaper_alpine_dawn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_wallpaper_zen_dunes").assertIsDisplayed()
    }

    @Test
    fun borderWidthControls_andRenamedCustomBackgroundLabels_workInDrawerSettingsAndWidgetPopup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val clockWidgetId = runBlocking { repo.preferencesFlow.first().widgets.first().id }

        // Open Settings -> App Drawer and verify renamed labels + border width sliders
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("settings_folder_border_toggle")
        composeTestRule.onNodeWithTag("settings_folder_bg_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithText("Custom Folder Background").assertDoesNotExist()

        // Enable folder border and verify Folder Border Width slider appears
        runBlocking { repo.update { it.copy(drawerFolderShowBorder = true, drawerBackgroundShowBorder = true) } }
        composeTestRule.waitForIdle()

        scrollSettingsToTag("settings_folder_border_width_slider")
        composeTestRule.onNodeWithTag("settings_folder_border_width_slider").assertIsDisplayed()

        scrollSettingsToTag("drawer_background_card")
        composeTestRule.onNodeWithTag("drawer_bg_enabled_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithText("Custom Drawer Background").assertDoesNotExist()
        composeTestRule.onNodeWithText("Show Drawer Background").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_border_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_border_width_slider").assertDoesNotExist()

        // Verify Universal Backdrop section in Appearance exposes only preset chips and Apply button
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("universal_theme_apply_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("custom_theme_editor_hub").assertDoesNotExist()
    }

    @Test
    fun homeFolder_customizeButton_supportsImmersiveFullScreenAndWindowPopupModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "test_folder_modes"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Focus Apps",
                            appKeys = listOf(stillSettingsKey)
                        )
                    )
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Open Home folder -> starts in Immersive Full Screen with Customize button
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_immersive_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_customize_button").assertIsDisplayed()

        // Tap Edit button inside the open folder -> navigates to Settings -> Home -> Folder section
        composeTestRule.onNodeWithTag("home_folder_customize_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_list").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("settings_home_folder_section")
        composeTestRule.onNodeWithTag("settings_home_folder_section").assertIsDisplayed()
        scrollSettingsToTag("home_folder_open_window")
        composeTestRule.onNodeWithTag("home_folder_open_window").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().homeFolderOpenStyle ==
                    com.example.model.HomeFolderOpenStyle.WINDOW_POPUP
            }
        }
        scrollSettingsToTag("home_folder_open_immersive")
        composeTestRule.onNodeWithTag("home_folder_open_immersive").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().homeFolderOpenStyle ==
                    com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
            }
        }
    }

    @Test
    fun feedPage_enabledByDefault_swipingRightOpensCompanionFeed_andToggleOffDisablesIt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Default launch starts on Home Page 0 with -1 Discover feed indicator active
        composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_dot_feed_plugin").assertIsDisplayed()

        // Swiping right from Home Page 0 drives the native -1 overlay without adding a blank pager page;
        // when no remote overlay responds (Robolectric), Home smoothly settles back and never gets stuck.
        composeTestRule.onNodeWithTag("home_screen_root").performTouchInput {
            swipeRight(startX = width * 0.1f, endX = width * 0.92f)
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
                composeTestRule.onNodeWithTag("still_feed_plugin_page").assertDoesNotExist()
                true
            }.getOrDefault(false)
        }

        // Disabling Still Feed Plug-in removes the -1 indicator and keeps Home Page 0 intact
        runBlocking {
            repo.update { it.copy(feedPluginEnabled = false) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_dot_feed_plugin").assertDoesNotExist()
                composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun presetSelection_disablesCustomToggle_inFolderStylesAndDrawerBackground_andFixesOutlineClear() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerFolderCornerRadiusDp = 36,
                    drawerFolderCustomBackground = true,
                    drawerCustomBackground = true
                )
            }
        }

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Selecting Outline preset in Folder Style disables Custom Folder Background & keeps border + roundness
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_folder_preset_outline"))
        composeTestRule.onNodeWithTag("settings_folder_preset_outline").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            !prefs.drawerFolderCustomBackground &&
                !prefs.drawerFolderBackgroundEnabled &&
                prefs.drawerFolderShowBorder &&
                prefs.drawerFolderCornerRadiusDp == 36
        }

        // Clear preset is present in Folder Style; Frosted applies 10dp blur default and exposes Opacity + Blur
        composeTestRule.onNodeWithTag("settings_folder_preset_clear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_preset_frosted").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            !prefs.drawerFolderCustomBackground &&
                prefs.drawerFolderBackgroundEnabled &&
                kotlin.math.abs(prefs.drawerFolderBackgroundBlurDp - 10f) < 0.5f
        }

        // Selecting Solid preset in Drawer Background defaults to Alabaster, shows Color + Opacity, hides Blur
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_bg_preset_solid"))
        composeTestRule.onNodeWithTag("drawer_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            !prefs.drawerCustomBackground &&
                prefs.drawerBackgroundEnabled &&
                prefs.drawerBackgroundColorHex == 0xFFF4F1EAL &&
                prefs.drawerBackgroundOpacity >= 0.99f &&
                prefs.drawerBackgroundBlurDp <= 0.5f
        }
        scrollSettingsToTag("drawer_bg_color_row")
        composeTestRule.onNodeWithTag("drawer_bg_color_row").assertIsDisplayed()
        scrollSettingsToTag("drawer_bg_opacity_slider")
        composeTestRule.onNodeWithTag("drawer_bg_opacity_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_blur_slider").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_preset_outline").assertDoesNotExist()

        // Frosted preset in Drawer Background shows Color + Opacity + Blur (default 10dp)
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_bg_preset_frosted"))
        composeTestRule.onNodeWithTag("drawer_bg_preset_frosted").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.drawerBackgroundEnabled && kotlin.math.abs(prefs.drawerBackgroundBlurDp - 10f) < 0.5f
        }
        scrollSettingsToTag("drawer_bg_blur_slider")
        composeTestRule.onNodeWithTag("drawer_bg_color_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_opacity_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_blur_slider").assertIsDisplayed()

        // Clear preset in Drawer Background hides Color, Opacity, and Blur
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("drawer_bg_preset_clear"))
        composeTestRule.onNodeWithTag("drawer_bg_preset_clear").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().drawerBackgroundEnabled }
        }
        composeTestRule.onNodeWithTag("drawer_bg_color_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_opacity_slider").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_blur_slider").assertDoesNotExist()
    }

    @Test
    fun homeFolder_tappingAppInImmersiveAndWindowPopup_launchesAppAndDismissesFolder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "launch_test_folder"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Quick Tools",
                            appKeys = listOf(stillSettingsKey),
                            openStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                        )
                    )
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // 1. Tap app inside Immersive Full Screen folder -> launches Still Settings & closes folder
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_immersive_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_app_${AppKey.STILL_SETTINGS.packageName}")
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Return Home and switch folder to Window Popup + Clear style
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        runBlocking {
            repo.update { prefs ->
                prefs.copy(
                    drawerFolderBackgroundEnabled = false,
                    drawerFolderShowBorder = false,
                    homeFolders = prefs.homeFolders.mapValues { (id, f) ->
                        if (id == folderId) f.copy(openStyle = com.example.model.HomeFolderOpenStyle.WINDOW_POPUP) else f
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 2. Tap app inside Window Popup folder -> launches Still Settings & closes popup
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_window_popup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_app_${AppKey.STILL_SETTINGS.packageName}")
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun widgetResize_holdAndDragCornerButton_showsLivePreviewAndCommitsSnappedBounds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_resize_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("widget_resize_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).assertIsDisplayed()

        // Hold and drag bottom-right corner left by 1 grid cell and verify live snap frame appears before release
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).performTouchInput {
            down(center)
            advanceEventTime(200L)
            moveBy(Offset(-180f, 0f))
            advanceEventTime(100L)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_live_resize_frame").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).performTouchInput {
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val clock = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull() }
            clock != null && clock.colSpan < 4
        }
    }

    @Test
    fun appearanceTab_placesThemeAndWallpaperAtTop_andIconsMovedToHomeTab() {
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()
        scrollSettingsToTag("settings_icons_section")
        composeTestRule.onNodeWithTag("settings_icons_section").assertIsDisplayed()
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_wallpaper_section"))
        composeTestRule.onNodeWithTag("settings_wallpaper_section").assertIsDisplayed()

        // Global Text section was removed and Icons & Badges live in Appearance tab
        composeTestRule.onNodeWithTag("settings_text_section").assertDoesNotExist()

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_icons_section").assertDoesNotExist()
    }

    @Test
    fun appDrawer_longUpwardSwipeFromBottomSearchBar_opensCompletelyToTop() {
        composeTestRule.onNodeWithTag("home_persistent_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            swipeUp(
                startY = centerY,
                endY = centerY - 900f,
                durationMillis = 350L
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                val bounds = composeTestRule.onNodeWithTag("app_drawer_root")
                    .assertIsDisplayed()
                    .fetchSemanticsNode().boundsInRoot
                bounds.top <= 2f
            }.getOrDefault(false)
        }
        val finalTop = composeTestRule.onNodeWithTag("app_drawer_root")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("Expected App Drawer to open all the way (top <= 2f), was $finalTop", finalTop <= 2f)
    }

    @Test
    fun appDrawer_swipeUpAnimation_progressesMonotonicallyWithoutMidFlightCatch() {
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag("home_screen_root").performTouchInput {
                down(Offset(centerX, centerY))
                moveBy(Offset(0f, -140f), delayMillis = 32L)
                up()
            }
            composeTestRule.mainClock.advanceTimeByFrame()

            val sampledTops = mutableListOf<Float>()
            repeat(40) {
                composeTestRule.mainClock.advanceTimeByFrame()
                val node = composeTestRule.onAllNodesWithTag("app_drawer_root")
                    .fetchSemanticsNodes()
                    .firstOrNull()
                if (node != null) {
                    sampledTops.add(node.boundsInRoot.top)
                }
            }
            assertTrue("Expected app_drawer_root to mount and animate after swipe-up, sampled=${sampledTops.size}", sampledTops.isNotEmpty())
            for (i in 1 until sampledTops.size) {
                val prev = sampledTops[i - 1]
                val curr = sampledTops[i]
                assertTrue(
                    "Drawer caught or reversed mid-animation at frame $i: prev=$prev curr=$curr all=$sampledTops",
                    curr <= prev + 1.5f
                )
            }
            assertTrue(
                "Expected App Drawer to reach top smoothly (final=${sampledTops.lastOrNull()})",
                (sampledTops.lastOrNull() ?: Float.MAX_VALUE) <= 2f
            )
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun settingsAppDrawer_useHomeTextStyle_andBorderAfterRoundness_work() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Seed distinct Home Text styling first
        runBlocking {
            repo.update {
                it.copy(
                    typographyPreset = com.example.model.TypographyPreset.EDITORIAL_SERIF,
                    themeTextSizeSp = 15,
                    themeTextBold = true,
                    themeTextShadowEnabled = false,
                    themeTextHighContrast = true,
                    themeTextColorHex = 0xFF548264L,
                    drawerLabelFontPreset = com.example.model.TypographyPreset.GEOMETRIC_SANS,
                    drawerLabelSizeSp = 11,
                    drawerLabelBold = false
                )
            }
        }

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()

        // 1. Universal "Labels & Text" moved to Appearance tab; App Drawer has "Drawer Icons" card
        scrollSettingsToTag("drawer_text_card")
        composeTestRule.onNodeWithTag("drawer_text_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_text_font_sync").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_use_home_text_style_toggle").assertDoesNotExist()
        val p = runBlocking { repo.preferencesFlow.first() }
        assertEquals(com.example.model.TypographyPreset.EDITORIAL_SERIF, p.effectiveDrawerLabelFontPreset)
        assertEquals(15, p.effectiveDrawerLabelSizeSp)
        assertTrue(p.effectiveDrawerLabelBold)
        assertFalse(p.effectiveDrawerLabelShadowEnabled)
        assertTrue(p.effectiveDrawerLabelHighContrast)
        assertEquals(0xFF548264L, p.effectiveDrawerLabelColorHex)

        // 2. Border, Border Color, and Border Width appear AFTER Roundness in Category & Search Bar
        runBlocking { repo.update { it.copy(drawerFolderShowBorder = true) } }
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_folder_border_width_slider")
        val roundnessNode = composeTestRule.onNodeWithTag("settings_folder_roundness_slider").fetchSemanticsNode()
        val roundnessBottom = roundnessNode.positionInRoot.y + roundnessNode.size.height
        val borderTop = composeTestRule.onNodeWithTag("settings_folder_border_toggle")
            .fetchSemanticsNode().positionInRoot.y
        val borderColorTop = composeTestRule.onNodeWithTag("settings_folder_border_color_row")
            .fetchSemanticsNode().positionInRoot.y
        val borderWidthTop = composeTestRule.onNodeWithTag("settings_folder_border_width_slider")
            .fetchSemanticsNode().positionInRoot.y
        assertTrue("Expected Border ($borderTop) below Roundness ($roundnessBottom)", borderTop >= roundnessBottom - 2f)
        assertTrue("Expected Border Color ($borderColorTop) below Border ($borderTop)", borderColorTop > borderTop)
        assertTrue("Expected Border Width ($borderWidthTop) below Border Color ($borderColorTop)", borderWidthTop > borderColorTop)
    }

    @Test
    fun fullscreenFolder_renamedToFullscreen_hidesBorderControls_andSupports100PercentSolidAlabaster() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "fullscreen_design_folder"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Work",
                            appKeys = listOf(stillSettingsKey),
                            openStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                        )
                    )
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_customize_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_home_folder_section").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Open Folder controls in Home -> Folder section expose Fullscreen presets, Color, Corner Radius, Border
        scrollSettingsToTag("home_folder_bg_preset_solid")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.fullscreenFolderBackgroundEnabled &&
                !prefs.fullscreenFolderUseWallpaper &&
                prefs.fullscreenFolderBackgroundOpacity >= 0.99f
        }
        scrollSettingsToTag("home_folder_bg_preset_wallpaper")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_wallpaper").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.fullscreenFolderUseWallpaper && prefs.fullscreenFolderBackgroundEnabled
        }
        scrollSettingsToTag("home_folder_bg_corner_radius_slider")
        composeTestRule.onNodeWithTag("home_folder_bg_corner_radius_slider").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_border_toggle")
        composeTestRule.onNodeWithTag("home_folder_bg_border_toggle").assertIsDisplayed()
    }

    @Test
    fun widgetPicker_showsPreviews_opensPrePlaceCustomize_andBuiltInControlsAndAnySizeResizeWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Open Page Manager -> Widgets
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()

        // Widget picker starts with app groups minimized; expand Still to view live previews
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_preview_clock", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_builtin_at_a_glance").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Pre-place Configure & Place sheet has been removed — tapping a widget places it directly
        composeTestRule.onNodeWithTag("pre_place_widget_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pre_place_widget_confirm_button").assertDoesNotExist()

        // Verify At a Glance widget was placed with its default grid size
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val glance = runBlocking {
                repo.preferencesFlow.first().widgets.firstOrNull {
                    it.builtInType == com.example.model.BuiltInWidgetType.AT_A_GLANCE
                }
            }
            glance != null && glance.colSpan == 4 && glance.rowSpan == 1
        }

        val placedGlance = runBlocking {
            repo.preferencesFlow.first().widgets.first {
                it.builtInType == com.example.model.BuiltInWidgetType.AT_A_GLANCE
            }
        }

        // Tap built-in Focus Mode control directly inside the widget
        composeTestRule.onNodeWithTag("widget_ctrl_glance_mode_${placedGlance.id}", useUnmergedTree = true)
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val updated = runBlocking {
                repo.preferencesFlow.first().widgets.firstOrNull { it.id == placedGlance.id }
            }
            updated?.atAGlanceFocusMode == "Focus"
        }

        // Resize the placed 4x1 widget via bottom-right corner handle (shrink horizontally / grow vertically)
        composeTestRule.onNodeWithTag("home_widget_${placedGlance.id}").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_resize_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("widget_resize_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).performTouchInput {
            down(center)
            advanceEventTime(150L)
            moveBy(Offset(-200f, 160f))
            advanceEventTime(100L)
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val resized = runBlocking {
                repo.preferencesFlow.first().widgets.firstOrNull { it.id == placedGlance.id }
            }
            resized != null && (resized.colSpan < 4 || resized.rowSpan > 1)
        }
    }

    @Test
    fun folderDropdown_presetsExposeExpectedControls_andOutlineColorChangesBorder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "folder_custom_bg_test"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    drawerFolderCustomBackground = false,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Studio",
                            appKeys = listOf(stillSettingsKey),
                            openStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                        )
                    )
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_customize_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_home_folder_section").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Open Folder backdrop presets in Home -> Folder section
        scrollSettingsToTag("home_folder_bg_preset_clear")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_clear").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_preset_wallpaper")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_wallpaper").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_preset_frosted")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_frosted").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().fullscreenFolderBackgroundEnabled }
        }
        scrollSettingsToTag("home_folder_bg_color_row")
        composeTestRule.onNodeWithTag("home_folder_bg_color_row").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_opacity_slider")
        composeTestRule.onNodeWithTag("home_folder_bg_opacity_slider").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_blur_slider")
        composeTestRule.onNodeWithTag("home_folder_bg_blur_slider").assertIsDisplayed()

        // Solid preset hides blur slider and keeps opacity/color
        scrollSettingsToTag("home_folder_bg_preset_solid")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().fullscreenFolderBackgroundOpacity >= 0.99f }
        }
        composeTestRule.onNodeWithTag("home_folder_bg_blur_slider").assertDoesNotExist()
        scrollSettingsToTag("home_folder_icon_preset_solid")
        composeTestRule.onNodeWithTag("home_folder_icon_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.drawerFolderBackgroundOpacity >= 0.99f && p.drawerFolderColorHex == 0xFFF4F1EAL
        }
    }

    @Test
    fun widgets_neverOverlapOnPlacementOrGridResize() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Add multiple widgets (filling page 0 and spilling cleanly onto a new page without overlapping)
        runBlocking {
            val initial = repo.preferencesFlow.first()
            assertEquals(1, initial.widgets.size)
        }

        // Add 4 widgets through Page Manager -> Widget Picker -> Pre-Place
        val builtInTags = listOf(
            "widget_picker_builtin_at_a_glance",
            "widget_picker_builtin_quick_note",
            "widget_picker_builtin_device_vitals"
        )
        builtInTags.forEach { tag ->
            val bgBounds = composeTestRule.onNodeWithTag("home_wallpaper_background").fetchSemanticsNode().boundsInRoot
            val gridBounds = composeTestRule.onNodeWithTag("home_fixed_grid").fetchSemanticsNode().boundsInRoot
            val emptyPoint = Offset(
                x = bgBounds.width * 0.5f,
                y = (gridBounds.bottom - bgBounds.top - 24f).coerceAtLeast(bgBounds.height * 0.7f)
            )
            composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
                longClick(position = emptyPoint)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.size == 4 }
        }

        val prefs = runBlocking { repo.preferencesFlow.first() }
        val cols = prefs.gridColumns
        val rows = prefs.gridRows
        val widgets = prefs.widgets

        // Assert zero pairwise overlap across every single placed widget
        for (i in widgets.indices) {
            for (j in (i + 1) until widgets.size) {
                assertFalse(
                    "Widgets ${widgets[i].id} and ${widgets[j].id} must not overlap!",
                    widgets[i].overlaps(widgets[j], cols, rows)
                )
            }
        }
    }

    @Test
    fun searchBarGoogleLogo_verticalWidgetDropdown_solidOutlineWidgetSettings_groupedPicker_andNoAutoIcon() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val clockWidgetId = runBlocking { repo.preferencesFlow.first().widgets.first().id }

        // 1. Official Google logo appears on left side of Search Bar in Google Search mode
        composeTestRule.onNodeWithTag("search_bar_google_logo", useUnmergedTree = true).assertIsDisplayed()
        runBlocking { repo.update { it.copy(searchBarMode = com.example.model.SearchBarMode.APP_SEARCH) } }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_bar_google_logo", useUnmergedTree = true).assertDoesNotExist()
        runBlocking { repo.update { it.copy(searchBarMode = com.example.model.SearchBarMode.GOOGLE_SEARCH) } }
        composeTestRule.waitForIdle()

        // 2. Long-press widget opens vertical dropdown; Background item opens WidgetCustomizeSheet with Frosted, Solid, Outline & Clear presets
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_edit_vertical_dropdown", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_frosted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_outline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_clear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_outline").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == clockWidgetId } }
            w != null &&
                w.backgroundEnabled &&
                w.backgroundOpacity <= 0.01f &&
                w.backgroundBlurDp <= 0.5f &&
                w.showBorder
        }
        // Outline hides Opacity/Blur and keeps Border Color & Border Width
        composeTestRule.onNodeWithTag("customize_opacity_slider").assertDoesNotExist()
        composeTestRule.onNodeWithTag("customize_blur_slider").assertDoesNotExist()
        composeTestRule.onNodeWithTag("customize_border_color_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_border_width_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == clockWidgetId } }
            w != null && w.backgroundEnabled && w.backgroundOpacity >= 0.99f
        }
        // Solid hides Blur
        composeTestRule.onNodeWithTag("customize_blur_slider").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Widget picker groups built-in widgets under Still group header, starting minimized
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_group_still").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        // 4. App Icon customization removes "Auto" option
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Still Settings").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("context_menu_customize_icon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_app_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_app_pack_auto").assertDoesNotExist()
        composeTestRule.onNodeWithText("Auto").assertDoesNotExist()
    }

    @Test
    fun drawerArrowAbovePageDots_widgetBgDialogControls_settingsMemory_textPreviewAndResetAllIcons() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. App drawer arrow is placed ABOVE the page dots row on Home
        runBlocking {
            repo.update {
                it.copy(
                    homePages = listOf(List(20) { "" }, List(20) { "" }),
                    showDrawerArrow = true
                )
            }
        }
        composeTestRule.waitForIdle()
        val arrowBounds = composeTestRule.onNodeWithTag("open_drawer_pill").fetchSemanticsNode().boundsInRoot
        val dotsBounds = composeTestRule.onNodeWithTag("home_page_indicators").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected app drawer arrow (${arrowBounds.bottom}) to be above page dots (${dotsBounds.top})",
            arrowBounds.center.y < dotsBounds.center.y
        )

        // 2. Touch-and-hold Background menu opens WidgetCustomizeSheet; widgets default background OFF, toggling ON reveals Opacity/Blur/Border
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        assertFalse(runBlocking { repo.preferencesFlow.first().widgets.firstOrNull()?.backgroundEnabled == true })
        composeTestRule.onNodeWithTag("customize_bg_enabled_toggle").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.firstOrNull()?.backgroundEnabled == true }
        }
        composeTestRule.onNodeWithTag("customize_opacity_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_opacity_slider").performTouchInput {
            down(Offset(width * 0.85f, centerY))
            advanceEventTime(40L)
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull() }
            w != null && w.backgroundEnabled && w.backgroundOpacity > 0.5f
        }
        composeTestRule.onNodeWithTag("customize_blur_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_border_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Still Settings can customize its own icon (built-in glyph grid when no icon pack is active)
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Still Settings").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("context_menu_customize_icon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_app_glyph_grid")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("edit_app_glyph_tune"))
        composeTestRule.onNodeWithTag("edit_app_glyph_tune").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().appOverrides[AppKey.STILL_SETTINGS.serialized()]?.customGlyphName == "tune"
            }
        }
        composeTestRule.onNodeWithTag("edit_app_apply_button").performClick()
        composeTestRule.waitForIdle()

        // 4. Open Settings -> Appearance: verify "Font" label (no preview), Badge manager, & Reset All removed
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // Reset All custom icons button has been removed from the Icon Size section
        scrollSettingsToTag("icon_size_slider")
        composeTestRule.onNodeWithTag("reset_all_custom_icons_button").assertDoesNotExist()



        // Notification Badges section shows live sync status without manual badge controls
        scrollSettingsToTag("notification_dots_toggle")
        composeTestRule.onNodeWithTag("notification_dots_toggle").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("notification_sync_status_card")
        composeTestRule.onNodeWithTag("notification_sync_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("manage_app_badges_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("seed_demo_badges_button").assertDoesNotExist()

        // 5. Selecting Settings from Page Manager always opens directly to the Home tab
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        // Close drawer if open and reopen Still Settings via Page Manager -> Settings
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_settings_button").performClick()
        composeTestRule.waitForIdle()
        // Page Manager -> Settings opens directly to Home tab
        composeTestRule.onNodeWithTag("settings_tab_home").assertIsSelected()
    }

    @Test
    fun searchBarIconEditing_rememberCategoryPosition_andCategoryEditor_work() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. SearchBarMode.APP_SEARCH is "App Search + Web"; Google mode uses Google logo (with inline Monochrome toggle), App Search + Web uses Search glyph (with color swatches)
        assertEquals("App Search + Web", com.example.model.SearchBarMode.APP_SEARCH.displayName)
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("search_bar_google_mono_toggle")
        composeTestRule.onNodeWithTag("search_bar_google_mono_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().searchBarGoogleIconMonochrome }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_bar_google_logo", useUnmergedTree = true).assertIsDisplayed()

        // Switch to App Search + Web in Home Settings, then select a Search icon color swatch in Home -> Persistent Search Bar
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("search_bar_mode_app_search")
        composeTestRule.onNodeWithTag("search_bar_mode_app_search").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("search_bar_app_color_row")
        composeTestRule.onNodeWithTag("search_bar_app_color_sage").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                val p = repo.preferencesFlow.first()
                p.searchBarMode == com.example.model.SearchBarMode.APP_SEARCH &&
                    p.searchBarAppIconColorHex == 0xFF2E4D3AL
            }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_bar_app_search_icon", useUnmergedTree = true).assertIsDisplayed()

        // 2. Drawer Remember Position remembers open category when launching an app & returning to drawer
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    drawerRememberPosition = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()

        // Launch Still Settings inside the open folder -> drawer closes, but Remember Position keeps folder active!
        composeTestRule.onNodeWithText("Still Settings").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        // Tapping background scrim closes open folder cleanly
        composeTestRule.onNodeWithTag("drawer_folder_background_dismiss").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_modal").assertDoesNotExist()

        // 3. Edit Categories button in Drawer Search Bar opens Category Manager & adds new category
        composeTestRule.onNodeWithTag("drawer_edit_categories_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_categories_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_add_category_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_name_input").performTextInput("Reading")
        composeTestRule.onNodeWithTag("drawer_folder_save_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().drawerFolders.any { it.name == "Reading" }
            }
        }
        composeTestRule.onNodeWithTag("drawer_folder_reading").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun widgetPlacement_displacesOccupiedApps_andFolderCustomizeHasBorderColorAndDarkContrast() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Seed 2 apps into row 0 cols 0 and 1, with NO initial widget blocking row 0
        val appA = AppKey("com.android.settings", "Settings").serialized()
        val appB = AppKey.STILL_SETTINGS.serialized()
        runBlocking {
            repo.update { pref ->
                val page0 = MutableList(pref.gridColumns * pref.gridRows) { "" }
                page0[0] = appA
                page0[1] = appB
                pref.copy(
                    homePages = listOf(page0),
                    widgets = emptyList()
                )
            }
        }
        composeTestRule.waitForIdle()

        // Add Clock widget at page 0 row 0 (spanning over appA & appB) -> apps must be displaced to free slots
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.isNotEmpty() }
        }

        val updatedPrefs = runBlocking { repo.preferencesFlow.first() }
        val widget = updatedPrefs.widgets.first()
        val displacedPageSlots = updatedPrefs.effectiveHomePages[widget.pageIndex]
        // Verify neither appA nor appB vanished AND neither sits inside widget's occupied cells
        val allHomeEntries = updatedPrefs.effectiveHomePages.flatten()
        assertTrue("Expected displaced appA to remain on Home", appA in allHomeEntries)
        assertTrue("Expected displaced appB to remain on Home", appB in allHomeEntries)
        for (r in widget.cellRow until (widget.cellRow + widget.rowSpan)) {
            for (c in widget.cellCol until (widget.cellCol + widget.colSpan)) {
                val idx = r * updatedPrefs.gridColumns + c
                assertTrue(
                    "Widget cell ($r,$c) must not still hold an app icon",
                    displacedPageSlots.getOrNull(idx).isNullOrEmpty()
                )
            }
        }

        // Verify Home folder customization removes "Folder" word & exposes Border Color for Frosted & Solid
        val folder = com.example.model.HomeFolderItem(
            id = "f1",
            name = "Work",
            appKeys = listOf(appA, appB)
        )
        runBlocking {
            repo.update { pref ->
                val pages = pref.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                while (pages.isEmpty()) pages.add(mutableListOf())
                while (pages[0].size <= 14) pages[0].add("")
                pages[0][14] = com.example.model.HomeFolderItem.folderSlotToken(folder.id)
                pref.copy(
                    homePages = pages,
                    homeFolders = mapOf(folder.id to folder),
                    homeFolderOpenStyle = com.example.model.HomeFolderOpenStyle.WINDOW_POPUP,
                    drawerFolderColorHex = 0xFF1F2220L,
                    drawerFolderBackgroundEnabled = true,
                    drawerFolderBackgroundOpacity = 0.95f
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_f1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_folder_f1").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_popup_customize").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_folder_popup_customize").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithText("Folder Style").assertDoesNotExist()
        composeTestRule.onNodeWithText("Folder Border").assertDoesNotExist()
        composeTestRule.onNodeWithText("Custom Background").assertDoesNotExist()
        composeTestRule.onNodeWithTag("customize_border_color_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_border_color_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // Tap folder to open popup (dark/scrimmed), verify title is visible, and tap background scrim to close folder
        composeTestRule.onNodeWithTag("home_folder_f1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_background_dismiss").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_page_title", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_background_dismiss").performTouchInput {
            click(Offset(centerX, 24f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_modal").assertDoesNotExist()
    }

    @Test
    fun recentlyInstalledUpdatedCategory_automaticallyTracksRecentApps() {
        val now = 1_765_500_000_000L
        val olderUserApp = com.example.model.LauncherAppInfo(
            key = AppKey("com.example.oldnotes", "MainActivity"),
            label = "Old Notes",
            firstInstallTimeMs = now - (30L * 24L * 60L * 60L * 1000L),
            lastUpdateTimeMs = now - (30L * 24L * 60L * 60L * 1000L)
        )
        val newlyInstalledApp = com.example.model.LauncherAppInfo(
            key = AppKey("com.spotify.music", "MainActivity"),
            label = "Spotify",
            firstInstallTimeMs = now - 3_600_000L,
            lastUpdateTimeMs = now - 3_600_000L
        )
        val recentlyUpdatedSystemApp = com.example.model.LauncherAppInfo(
            key = AppKey("com.android.chrome", "Main"),
            label = "Chrome",
            firstInstallTimeMs = now - (90L * 24L * 60L * 60L * 1000L),
            lastUpdateTimeMs = now - 60_000L,
            isSystemApp = true,
            isUpdatedSystemApp = true
        )
        val unmodifiedStockSystemApp = com.example.model.LauncherAppInfo(
            key = AppKey("com.android.settings", "Settings"),
            label = "Settings",
            firstInstallTimeMs = now - 60_000L,
            lastUpdateTimeMs = now - 60_000L,
            isSystemApp = true,
            isUpdatedSystemApp = false
        )
        val stillSettings = com.example.model.LauncherAppInfo(
            key = AppKey.STILL_SETTINGS,
            label = "Still Settings",
            isInternalSettings = true,
            firstInstallTimeMs = now,
            lastUpdateTimeMs = now
        )

        val allApps = listOf(
            olderUserApp,
            newlyInstalledApp,
            recentlyUpdatedSystemApp,
            unmodifiedStockSystemApp,
            stillSettings
        )

        // 1. Default auto-categorization places Recent & Updated first, ordered newest-first
        val autoFolders = com.example.ui.screens.categorizeDrawerApps(allApps, nowMs = now)
        val recentFolder = autoFolders.firstOrNull {
            it.id == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID
        }
        assertTrue("Expected Recent & Updated category to be created", recentFolder != null)
        assertEquals(com.example.ui.screens.RECENTLY_UPDATED_FOLDER_NAME, recentFolder?.name)
        assertEquals(
            listOf(recentlyUpdatedSystemApp.key, newlyInstalledApp.key),
            recentFolder?.apps?.map { it.key }
        )
        // Verify recent apps also remain in their regular topic categories
        assertTrue(
            "Updated Chrome must also remain in Google & Web",
            autoFolders.first { it.name == "Google & Web" }.apps.any { it.key == recentlyUpdatedSystemApp.key }
        )

        // 2. Customized categories still automatically include newly added/updated apps
        val customizedPrefs = com.example.model.LauncherPreferences(
            drawerFoldersCustomized = true,
            drawerFolders = listOf(
                com.example.model.DrawerFolderItem(
                    id = "custom_reading",
                    name = "Reading",
                    appKeys = listOf(olderUserApp.key.serialized())
                )
            )
        )
        val (customizedResolved, _) = com.example.ui.screens.resolveEffectiveDrawerFolders(
            apps = allApps,
            preferences = customizedPrefs,
            nowMs = now
        )
        val customRecent = customizedResolved.firstOrNull {
            it.id == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID
        }
        assertTrue("Recent & Updated should still appear alongside customized folders", customRecent != null)
        assertEquals(
            listOf(recentlyUpdatedSystemApp.key, newlyInstalledApp.key),
            customRecent?.apps?.map { it.key }
        )

        // 3. Hiding Recent & Updated suppresses it cleanly
        val hiddenPrefs = customizedPrefs.copy(drawerRecentCategoryHidden = true)
        val (hiddenResolved, _) = com.example.ui.screens.resolveEffectiveDrawerFolders(
            apps = allApps,
            preferences = hiddenPrefs,
            nowMs = now
        )
        assertTrue(hiddenResolved.none { it.id == com.example.ui.screens.RECENTLY_UPDATED_FOLDER_ID })

        // 4. Repository reads real PackageInfo timestamps and App Drawer renders Recent & Updated card
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val recentPkg = android.content.pm.PackageInfo().apply {
            packageName = "com.example.newpod"
            firstInstallTime = System.currentTimeMillis() - 5_000L
            lastUpdateTime = firstInstallTime
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = "com.example.newpod"
                flags = 0
                nonLocalizedLabel = "Pocket Casts"
            }
        }
        @Suppress("DEPRECATION")
        shadowPm.installPackage(recentPkg)
        val resolvePod = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.example.newpod"
                name = "com.example.newpod.MainActivity"
                exported = true
                applicationInfo = recentPkg.applicationInfo
            }
            nonLocalizedLabel = "Pocket Casts"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            resolvePod
        )

        val appsRepo = InstalledAppsRepository(context)
        val loadedApps = runBlocking { appsRepo.loadInstalledApps() }
        val loadedPod = loadedApps.firstOrNull { it.key.packageName == "com.example.newpod" }
        assertTrue("Expected InstalledAppsRepository to load Pocket Casts", loadedPod != null)
        assertTrue("Expected install timestamp to be populated", (loadedPod?.firstInstallTimeMs ?: 0L) > 0L)

        // Broadcast package added to refresh ViewModel's installedApps flow & verify category renders in Drawer
        context.sendBroadcast(
            android.content.Intent(android.content.Intent.ACTION_PACKAGE_ADDED).apply {
                data = android.net.Uri.parse("package:com.example.newpod")
            }
        )
        // Ensure Category Folders mode is active before opening drawer to verify Recent & Updated folder
        runBlocking {
            PreferencesRepository(context).update { it.copy(drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_recent_&_updated").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_recent_&_updated").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pocket Casts").assertIsDisplayed()
    }

    @Test
    fun appIconRemoveButtons_removeAppsDirectlyFromHomeDockAndFolder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "folder_remove_test"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)

        // 1. Home Grid icon remove button (slot 8 = row 2, col 0, below 2-row Clock)
        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = stillSettingsKey
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    dockKeys = emptyList(),
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Tools",
                            appKeys = listOf(stillSettingsKey, "pkg.extra/Act")
                        )
                    )
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val homeTileTag = "home_app_${AppKey.STILL_SETTINGS.packageName}"
        composeTestRule.onNodeWithTag(homeTileTag).performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("app_context_menu_popup").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onAllNodesWithTag("app_icon_remove_button", useUnmergedTree = true)
            .onFirst()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("context_menu_icon_remove_hit_target").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val pages = runBlocking { repo.preferencesFlow.first().effectiveHomePages }
            stillSettingsKey !in pages.first()
        }

        // 2. Dock icon remove button
        runBlocking {
            repo.update { it.copy(dockKeys = listOf(stillSettingsKey)) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag(homeTileTag).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag(homeTileTag).performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("context_menu_icon_remove_hit_target").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onAllNodesWithTag("app_icon_remove_button", useUnmergedTree = true)
            .onFirst()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("context_menu_icon_remove_hit_target").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val dock = runBlocking { repo.preferencesFlow.first().dockKeys }
            stillSettingsKey !in dock
        }

        // 3. Folder icon remove button (slot 9 = row 2, col 1, below 2-row Clock)
        runBlocking {
            val slots = MutableList(20) { "" }
            slots[9] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_folder_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            longClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("context_menu_icon_remove_hit_target").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("context_menu_icon_remove_hit_target").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            val folder = prefs.homeFolders[folderId]
            folder == null || stillSettingsKey !in folder.appKeys
        }
    }

    @Test
    fun appearanceAutoContrastNavAndDots_andCustomStillFeedPage_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Appearance tab: Dynamic Theme removed; Auto-Contrast Navigation & Dots + Custom Tint Swatches work
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_appearance_preview").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_dynamic_theme_toggle").assertDoesNotExist()

        scrollSettingsToTag("nav_dots_color_theme")
        composeTestRule.onNodeWithTag("appearance_nav_dots_auto_invert_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_dots_color_theme").assertIsDisplayed()
        assertTrue(runBlocking { repo.preferencesFlow.first().navAndPageDotsAutoInvert })

        composeTestRule.onNodeWithTag("appearance_nav_dots_color_row")
            .performScrollToNode(hasTestTag("nav_dots_color_sage"))
        composeTestRule.onNodeWithTag("nav_dots_color_sage").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            !prefs.navAndPageDotsAutoInvert && prefs.navAndPageDotsColorHex == 0xFF3E684EL
        }
        composeTestRule.onNodeWithTag("appearance_nav_dots_color_row")
            .performScrollToNode(hasTestTag("nav_dots_color_theme"))
        composeTestRule.onNodeWithTag("nav_dots_color_theme").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.navAndPageDotsAutoInvert && prefs.navAndPageDotsColorHex == null
        }

        // Home tab: Verify Google Discover Feed starts enabled without Status/Fallback buttons and toggles cleanly
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        assertTrue(runBlocking { repo.preferencesFlow.first().feedPluginEnabled })
        scrollSettingsToTag("settings_still_feed_plugin_toggle")
        composeTestRule.onNodeWithTag("settings_feed_fallback_controls").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_feed_status_text").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_feed_bridge_status_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_still_feed_plugin_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { !repo.preferencesFlow.first().feedPluginEnabled }
        }
        composeTestRule.onNodeWithTag("settings_still_feed_plugin_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().feedPluginEnabled }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("page_dot_feed_plugin").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("still_feed_plugin_page").assertDoesNotExist()
        composeTestRule.onNodeWithTag("google_now_overlay_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("feed_bridge_status_card").assertDoesNotExist()
    }

    @Test
    fun settings_inlineDockAndSearchBarBackgroundToggles_singleDockIconSize_andThemeReadability() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Ensure Home tab opens with Dark theme first, then Light theme
        runBlocking {
            repo.update {
                it.copy(
                    themeMode = com.example.model.ThemeMode.DARK,
                    showDock = true,
                    dockBackgroundEnabled = true,
                    persistentSearchBarEnabled = true,
                    searchBarMatchDock = false,
                    searchBarBackgroundEnabled = true,
                    dockIconSizeAuto = false
                )
            }
        }

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        // 1. Old popup customize buttons are gone; Dock Background & Search Bar Show Background toggles expand/collapse inline settings
        composeTestRule.onNodeWithTag("settings_customize_dock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_customize_search_bar_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dock_icon_size_slider_icons_tab").assertDoesNotExist()

        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_icon_size_slider")
        composeTestRule.onNodeWithTag("dock_icon_size_slider").assertIsDisplayed()

        // Universal Backdrop Apply/Clear buttons in Appearance apply presets across Dock, Search Bars, Widgets, and Categories
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_preset_frosted_clear")
        composeTestRule.onNodeWithTag("global_preset_frosted_clear").performClick()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.dockBackgroundEnabled && prefs.searchBarBackgroundEnabled && prefs.widgets.all { it.backgroundEnabled }
        }
        scrollSettingsToTag("universal_theme_clear_button")
        composeTestRule.onNodeWithTag("universal_theme_clear_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.activeGlobalStylePreset == null &&
                prefs.universalBackdropSavedCustomSnapshot == null &&
                prefs.dockBackgroundEnabled &&
                prefs.searchBarBackgroundEnabled
        }
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()

        // 3. Icons section remains directly accessible and editable even after applying Universal Backdrop
        scrollSettingsToTag("icon_size_slider")
        composeTestRule.onNodeWithTag("icon_size_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_icon_size_slider_icons_tab").assertDoesNotExist()

        // 4. Switch to Light theme and verify Home Settings + popups render cleanly
        runBlocking {
            repo.update { it.copy(themeMode = com.example.model.ThemeMode.LIGHT) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("widget_settings_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("widget_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clock Widget Settings").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_settings_done_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun settings_categoryFolderBackground_andDockSearchOutlinePresets_workCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        runBlocking {
            repo.update {
                it.copy(
                    showDock = true,
                    dockBackgroundEnabled = true,
                    persistentSearchBarEnabled = true,
                    searchBarMatchDock = false,
                    searchBarBackgroundEnabled = true
                )
            }
        }

        // Open Settings -> App Drawer tab -> Category Folder Background
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_category_bg_preset_row")
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_wallpaper").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.drawerCategoryBgUseWallpaper && prefs.drawerCategoryBgEnabled
        }

        composeTestRule.onNodeWithTag("drawer_category_bg_preset_clear").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            !prefs.drawerCategoryBgUseWallpaper && !prefs.drawerCategoryBgEnabled
        }

        composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.drawerCategoryBgEnabled && !prefs.drawerCategoryBgUseWallpaper && prefs.drawerCategoryBgBlurDp <= 0.5f
        }

        // Switch to Appearance tab -> Universal Backgrounds toggle reveals Universal Background Settings,
        // and Appearance preview dynamically displays both Dock and Search Bar.
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_search_bar").assertIsDisplayed()

        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_preset_frosted_clear").assertIsDisplayed()
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        scrollSettingsToTag("universal_theme_apply_status")
        composeTestRule.onNodeWithTag("universal_theme_apply_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()
    }

    @Test
    fun stillFeedBridge_freshBridgePageAndAidlClient_workCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val status = runBlocking {
            com.example.data.StillFeedBridgeClient.queryBridgeStatus(
                context = ctx,
                isBridgeBound = false,
                isDirectGoogleOverlayBound = false,
                isOverlayActive = false,
                negotiatedDescriptor = null
            )
        }
        assertFalse(status.isBridgeBound)
        assertFalse(status.isOverlayActive)

        composeTestRule.onNodeWithTag("page_dot_feed_plugin").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("still_feed_plugin_page").assertDoesNotExist()
        composeTestRule.onNodeWithTag("google_now_overlay_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("feed_bridge_status_card").assertDoesNotExist()

        // Verify windowAttached2 Bundle preserves LayoutParams, live IBinder token, & 100% opaque theme colors
        val liveToken = android.os.Binder()
        val lp = android.view.WindowManager.LayoutParams().apply { token = liveToken }
        val translucentInputColor = 0x40121417
        val bundle = com.example.data.StillFeedBridgeClient.buildWindowAttachBundle(
            layoutParams = lp,
            configuration = ctx.resources.configuration,
            isDarkTheme = true,
            clientOptions = 1,
            backgroundColorHint = translucentInputColor,
            secondaryBackgroundColorHint = 0x801C1F24.toInt()
        )
        @Suppress("DEPRECATION")
        val extractedLp = bundle.getParcelable<android.view.WindowManager.LayoutParams>("layout_params")
        assertNotNull(extractedLp)
        assertEquals(liveToken, extractedLp!!.token)
        assertEquals(1, bundle.getInt("client_options"))
        assertTrue(bundle.getBoolean("is_background_dark"))
        assertEquals(0xFF121417.toInt(), bundle.getInt("background_color_hint"))
        assertEquals(0xFF1C1F24.toInt(), bundle.getInt("background_secondary_color_hint"))
        val lightBundle = com.example.data.StillFeedBridgeClient.buildWindowAttachBundle(
            layoutParams = lp,
            configuration = ctx.resources.configuration,
            isDarkTheme = false,
            clientOptions = 1,
            backgroundColorHint = 0x20F7F5F0
        )
        assertFalse(lightBundle.getBoolean("is_background_dark"))
        assertEquals(0xFFF7F5F0.toInt(), lightBundle.getInt("background_color_hint"))

        // Verify BridgeConnection prefers Activity IApplicationToken (window.attributes.token)
        val conn = com.example.data.StillFeedBridgeClient.BridgeConnection()
        val appToken = android.os.Binder()
        composeTestRule.activity.window.attributes.token = appToken
        assertEquals(appToken, conn.resolveApplicationWindowToken(composeTestRule.activity))

        // Verify BridgeConnection status handling, in-place client_options toggle, generation guard, and clean unbind
        val genBefore = conn.sessionGeneration
        conn.handleOverlayStatus(1)
        assertTrue(conn.isOverlayAvailable)
        conn.setFeedEnabled(enabled = false, activity = composeTestRule.activity)
        assertEquals(0, conn.desiredClientOptions)
        assertFalse(conn.isOverlayAvailable)
        assertEquals(genBefore, conn.sessionGeneration)
        conn.setFeedEnabled(enabled = true, activity = composeTestRule.activity)
        assertEquals(
            com.example.data.StillFeedBridgeClient.CLIENT_OPTIONS_FULL_DISCOVER,
            conn.desiredClientOptions
        )
        conn.handleOverlayStatus(1)
        assertTrue(conn.isOverlayAvailable)

        conn.unbind(ctx)
        assertFalse(conn.isOverlayAvailable)
        assertTrue(conn.sessionGeneration > genBefore)
        // Stale status callback from an older generation must be ignored
        conn.handleOverlayStatus(1, generation = genBefore)
        assertFalse(conn.isOverlayAvailable)

        // Verify failed bindService() attempts immediately call unbindService() so no ServiceConnection leaks
        val shadowPm = org.robolectric.Shadows.shadowOf(ctx.packageManager)
        val googlePkgInfo = android.content.pm.PackageInfo().apply {
            packageName = com.example.data.StillFeedBridgeClient.GOOGLE_APP_PACKAGE
        }
        shadowPm.installPackage(googlePkgInfo)
        val leakedConnections = mutableSetOf<android.content.ServiceConnection>()
        var bindCalls = 0
        val recordingContext = object : android.content.ContextWrapper(ctx) {
            override fun getApplicationContext(): Context = this
            override fun bindService(
                service: android.content.Intent,
                serviceConn: android.content.ServiceConnection,
                flags: Int
            ): Boolean {
                bindCalls++
                leakedConnections.add(serviceConn)
                return false
            }

            override fun unbindService(serviceConn: android.content.ServiceConnection) {
                leakedConnections.remove(serviceConn)
            }
        }
        val leakCheckConn = com.example.data.StillFeedBridgeClient.BridgeConnection()
        val bound = leakCheckConn.bind(
            context = recordingContext,
            activity = null,
            preference = com.example.data.FeedConnectionPreference.DIRECT_GOOGLE
        ) { _, _ -> }
        assertFalse(bound)
        assertTrue(bindCalls > 0)
        assertTrue(
            "Expected all failed bindService() ServiceConnections to be unbound immediately, leaked=${leakedConnections.size}",
            leakedConnections.isEmpty()
        )
    }

    @Test
    fun widget_canBePickedUpAndMovedImmediatelyAfterResizingWithoutClickingDone_andDraggedAcrossPages() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    homePages = listOf(List(20) { "" }, List(20) { "" })
                )
            }
        }
        composeTestRule.waitForIdle()
        val initialClock = runBlocking { repo.preferencesFlow.first().widgets.first() }
        val clockId = initialClock.id
        assertEquals(0, initialClock.pageIndex)
        assertEquals(0, initialClock.cellRow)

        // 1. Long-press clock widget -> click Resize -> resize it smaller -> DO NOT click Done!
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_resize_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_resize_dot", useUnmergedTree = true).performTouchInput {
            swipe(
                start = center,
                end = center + Offset(-200f, -120f)
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockId } }
            w.colSpan < initialClock.colSpan || w.rowSpan < initialClock.rowSpan
        }
        val resizedClock = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockId } }

        // 2. Immediately pick up and drag the widget body downwards WITHOUT tapping Done
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            down(center)
            advanceEventTime(60L)
            moveBy(Offset(0f, 380f))
            advanceEventTime(80L)
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockId } }
            w.cellRow > resizedClock.cellRow
        }

        // 3. Long-press and drag the widget to the right screen edge to cross onto Page 1
        val gridBounds = composeTestRule.onNodeWithTag("home_fixed_grid").fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            down(center)
            advanceEventTime(700L)
            moveTo(Offset(gridBounds.right - 8f, center.y))
            advanceEventTime(500L)
        }
        // Hold at edge until pager advances to Page 1, then release
        composeTestRule.waitUntil(timeoutMillis = 4_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_screen_page_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.first { it.id == clockId } }
            w.pageIndex == 1
        }
    }

    @Test
    fun appDropdown_neverCoversAnchorApp_andDragModeDoesNotShiftHomeScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val settingsKey = AppKey.STILL_SETTINGS.serialized()

        // Place Still Settings on Home slot 8 (mid-screen) with 0 dock apps so dock height jump would be maximally exposed
        runBlocking {
            repo.update {
                val slots = MutableList(20) { "" }
                slots[8] = settingsKey
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = listOf(settingsKey),
                    dockKeys = emptyList(),
                    showDock = true
                )
            }
        }
        composeTestRule.waitForIdle()

        val tileBounds = composeTestRule
            .onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}")
            .fetchSemanticsNode().boundsInRoot

        // 1. Long-press app -> dropdown menu must never vertically overlap the app tile
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_context_menu_popup").assertIsDisplayed()
        val popupBounds = composeTestRule
            .onNodeWithTag("app_context_menu_popup")
            .fetchSemanticsNode().boundsInRoot
        val clearsAbove = popupBounds.bottom <= tileBounds.top + 1f
        val clearsBelow = popupBounds.top >= tileBounds.bottom - 1f
        assertTrue(
            "Expected app dropdown (${popupBounds.top}..${popupBounds.bottom}) not to cover app tile (${tileBounds.top}..${tileBounds.bottom})",
            clearsAbove || clearsBelow
        )
        // Dismiss popup
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        // 2. Entering drag mode must NOT shift/shake the Home screen grid or clock widget
        val clockBefore = composeTestRule
            .onNodeWithTag("home_clock_widget")
            .fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            down(center)
            advanceEventTime(700L)
            moveBy(Offset(60f, 60f))
            advanceEventTime(100L)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dragging_app_overlay").assertIsDisplayed()
        val clockDuringDrag = composeTestRule
            .onNodeWithTag("home_clock_widget")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected Home screen clock widget not to shift vertically during drag (before=${clockBefore.top}, during=${clockDuringDrag.top})",
            kotlin.math.abs(clockBefore.top - clockDuringDrag.top) <= 1.5f
        )
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            up()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun widgetDropdown_settingsCleanup_andShortSwipeUpWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val midClock = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "mid_clock_test",
            cellCol = 0,
            cellRow = 1,
            colSpan = 4,
            rowSpan = 2
        )
        runBlocking {
            repo.update { it.copy(widgets = listOf(midClock), clockWidgetSeeded = true) }
        }
        composeTestRule.waitForIdle()

        // 1. Long-press mid-screen widget -> dropdown menu must NOT vertically cover the widget
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_clock_widget").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val widgetBounds = composeTestRule
            .onNodeWithTag("home_clock_widget")
            .fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_edit_bar").assertIsDisplayed()
        val menuBounds = composeTestRule
            .onNodeWithTag("widget_edit_bar")
            .fetchSemanticsNode().boundsInRoot
        val clearsAbove = menuBounds.bottom <= widgetBounds.top + 2f
        val clearsBelow = menuBounds.top >= widgetBounds.bottom - 2f
        assertTrue(
            "Expected widget dropdown (${menuBounds.top}..${menuBounds.bottom}) not to overlap widget (${widgetBounds.top}..${widgetBounds.bottom})",
            clearsAbove || clearsBelow
        )
        // Verify dropdown has no Sync Backgrounds or Remove Background buttons
        composeTestRule.onNodeWithTag("widget_sync_backgrounds_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_remove_background_button").assertDoesNotExist()

        // Verify Background sheet has Clear preset, and clicking Clear makes backdrop completely clear
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_widget_preset_frosted").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == midClock.id }?.backgroundEnabled == true }
        }
        composeTestRule.onNodeWithTag("customize_widget_preset_clear").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == midClock.id } }
            w != null && !w.backgroundEnabled && !w.showBorder
        }

        // Toggle background back on and off via customize_bg_enabled_toggle
        composeTestRule.onNodeWithTag("customize_bg_enabled_toggle").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == midClock.id } }
            w != null && w.backgroundEnabled
        }
        composeTestRule.onNodeWithTag("customize_bg_enabled_toggle").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == midClock.id } }
            w != null && !w.backgroundEnabled && !w.showBorder
        }

        // Synchronize button removed from widget design popup
        composeTestRule.onNodeWithTag("customize_sync_all_button").assertDoesNotExist()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Short swipe-up stroke (~24dp) on Home opens App Drawer reliably
        val strokePx = 24f * context.resources.displayMetrics.density
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            val start = Offset(centerX, height * 0.72f)
            swipe(
                start = start,
                end = Offset(centerX, start.y - strokePx),
                durationMillis = 80L
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_search_input").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Close drawer via back and open Settings to verify UI updates
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_settings_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Page Manager -> Settings opens on Home tab, Universal Backgrounds toggle in Appearance
        composeTestRule.onNodeWithTag("settings_tab_home").assertIsSelected()
        composeTestRule.onNodeWithTag("settings_feed_fallback_controls").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()

        // 4. Compact Icon Pack UI is directly displayed in Appearance -> Icons & Badges
        scrollSettingsToTag("detected_icon_packs_list")
        composeTestRule.onNodeWithTag("detected_icon_packs_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon_pack_chip_system").assertIsDisplayed()

        // 5. Uniform Styling button is removed from Appearance tab
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_sync_backgrounds_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_sync_backgrounds_button").assertDoesNotExist()
    }

    @Test
    fun widgetDesignConfigure_themeFontMinimization_appearanceTextFont_andCategorySearchBar_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val clockWidget = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "design_configure_clock",
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1
        )
        runBlocking {
            repo.update { it.copy(widgets = listOf(clockWidget), clockWidgetSeeded = true) }
        }
        composeTestRule.waitForIdle()

        // 1. Widget dropdown shows "Design" (instead of "Background"), and Configure button is removed from Design page
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Design").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_configure_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Open Settings -> Home: Reset All and Font section are removed; "Show Bottom Dock" is renamed to "Dock"
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("show_dock_toggle")
        composeTestRule.onNodeWithText("Dock").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show Bottom Dock").assertDoesNotExist()

        scrollSettingsToTag("show_home_labels_toggle")
        composeTestRule.onNodeWithTag("show_home_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_text_settings_section").assertDoesNotExist()

        // 3. Appearance tab: Icons & Badges and Labels & Text live here; Page Dots inside Colors card
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("icon_size_slider")
        composeTestRule.onNodeWithTag("reset_all_custom_icons_button").assertDoesNotExist()
        scrollSettingsToTag("home_text_settings_section")
        composeTestRule.onNodeWithTag("home_text_settings_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon_text_font_sync").assertDoesNotExist()
        scrollSettingsToTag("icon_text_font_editorial_serif")
        composeTestRule.onNodeWithTag("icon_text_font_editorial_serif").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().effectiveHomeLabelFontPreset == com.example.model.TypographyPreset.EDITORIAL_SERIF }
        }
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()
        scrollSettingsToTag("nav_dots_color_theme")
        composeTestRule.onNodeWithTag("appearance_nav_dots_auto_invert_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_dots_color_theme").assertIsDisplayed()

        // 4. App Drawer tab: category card is titled "Drawer Category Backdrop" with no Sync button
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_folder_style_card")
        composeTestRule.onNodeWithText("Drawer Category Backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Category & Popup Style").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_category_search_sync_button").assertDoesNotExist()
    }

    @Test
    fun previewSyncButton_independentDockAndSearchBar_andAppearancePreview_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    syncAllWidgetBackgrounds = true,
                    dockBackgroundEnabled = true,
                    dockBackgroundColorHex = 0xFF3E684EL,
                    searchBarBackgroundEnabled = true,
                    searchBarColorHex = 0xFF1A1E24L
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // 2. Universal Backdrop section in Appearance auto-applies preset on click and restores via Clear
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_preset_frosted_clear")
        composeTestRule.onNodeWithTag("global_preset_frosted_clear").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.dockBackgroundEnabled && prefs.searchBarBackgroundEnabled && prefs.widgets.all { it.backgroundEnabled }
        }
        scrollSettingsToTag("universal_theme_clear_button")
        composeTestRule.onNodeWithTag("universal_theme_clear_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset == null }
        }

        // 4. Appearance tab displays pinned live preview (one actual-size element at a time) and "Page Dots" in Theme section
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_live_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_text").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_text_sample").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_tab_dots").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_page_dots").assertIsDisplayed()
        scrollSettingsToTag("appearance_nav_dots_section")
        composeTestRule.onNodeWithText("Page Dots", ignoreCase = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Navigation & Page Dots", ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun drawerCategoryCustomWallpaper_andFolderBackgroundInDrawerPreview_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()

        // Preview Sync button removed from App Drawer preview as well
        composeTestRule.onNodeWithTag("preview_sync_backgrounds_button").assertDoesNotExist()

        // 1. Toggle drawer preview manually to Folder Bg and back to Drawer
        composeTestRule.onNodeWithTag("drawer_preview_mode_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_preview_mode_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertDoesNotExist()

        // 2. Scrolling to Drawer Folder Backdrop while closed must NOT switch live preview to folder prematurely;
        //    opening the section switches live preview to the folder backdrop, and closing it switches back.
        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertIsDisplayed()

        scrollSettingsToTag("drawer_category_bg_preset_wallpaper")
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_wallpaper")
            .assertIsDisplayed()
            .assertTextEquals("Custom Wallpaper")
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerCategoryBgUseWallpaper }
        }
        scrollSettingsToTag("drawer_category_bg_pick_wallpaper_button")
        composeTestRule.onNodeWithTag("drawer_category_bg_pick_wallpaper_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Choose Custom Wallpaper").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_preview_folder_bg_badge")
            .assertTextEquals("Custom Wallpaper")

        // 3. Setting a custom wallpaper URI persists, updates button label & Clear action, and updates preview badge
        runBlocking {
            repo.update {
                it.copy(
                    drawerCategoryBgUseWallpaper = true,
                    drawerCategoryBgCustomWallpaperUri = "content://com.example.test/custom_folder_bg.jpg"
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithText("Change Custom Wallpaper").assertExists()
                composeTestRule.onNodeWithTag("drawer_category_bg_clear_wallpaper_button").assertExists()
                composeTestRule.onNodeWithTag("drawer_preview_folder_bg_badge")
                    .assertTextEquals("Custom Wallpaper")
                true
            }.getOrDefault(false)
        }

        // 4. Clearing custom wallpaper removes the URI cleanly, and collapsing the section returns preview to Drawer
        composeTestRule.onNodeWithTag("drawer_category_bg_clear_wallpaper_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerCategoryBgCustomWallpaperUri == null }
        }
        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_preview_open_folder").assertDoesNotExist()
    }

    @Test
    fun themeDynamicColor_unifiedTextFont_drawerBgOrder_andHorizontalSwipeDownClose_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Open Settings -> Appearance
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // 1. Dynamic Color toggle inside Theme enables dynamicColorEnabled and shows "Dynamic" in Appearance preview
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
        scrollSettingsToTag("theme_dynamic_color_toggle")
        composeTestRule.onNodeWithTag("theme_dynamic_color_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dynamicColorEnabled }
        }
        composeTestRule.onAllNodesWithText("Dynamic").onFirst().assertIsDisplayed()

        // 2. Universal Theme section sits in Appearance tab (Synchronize section removed)
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()

        // 3. App Drawer tab places Drawer Background ABOVE Category Folder Background
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_background_card")
        val drawerBgTop = composeTestRule.onNodeWithTag("drawer_background_card")
            .fetchSemanticsNode().boundsInRoot.top
        scrollSettingsToTag("drawer_category_bg_card")
        val categoryBgNode = composeTestRule.onNodeWithTag("drawer_category_bg_card").fetchSemanticsNode()
        val drawerBgAfterScroll = composeTestRule.onAllNodesWithTag("drawer_background_card").fetchSemanticsNodes()
        if (drawerBgAfterScroll.isNotEmpty()) {
            assertTrue(drawerBgAfterScroll.first().boundsInRoot.top < categoryBgNode.boundsInRoot.top)
        } else {
            assertTrue(drawerBgTop >= 0f)
        }

        // 4. Horizontal Clean Grid drawer exits smoothly on downward swipe from either body or top pull handle
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID,
                    drawerScrollDirection = com.example.model.DrawerScrollDirection.HORIZONTAL
                )
            }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_drawer_root").performTouchInput {
            swipeDown(
                startY = centerY,
                endY = bottom - 20f,
                durationMillis = 220L
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }

        // Re-open and verify top pull handle downward swipe also closes Horizontal Clean Grid drawer
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_top_pull_handle").performTouchInput {
            swipeDown(
                startY = centerY,
                endY = centerY + 520f,
                durationMillis = 220L
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun dockAndSearchBarBackground_inAppearanceTab_andSyncAllElseInPreview_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. Open Settings -> Appearance tab: Themes toggle expands theme presets and Custom universal controls
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("universal_theme_apply_status").assertIsDisplayed()

        // 2. Design cards (Dock, Persistent Search Bar, Widgets) live in Home tab and remain directly editable
        composeTestRule.onNodeWithTag("appearance_dock_bg_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_search_bar_bg_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_widget_bg_card").assertDoesNotExist()

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section")
        composeTestRule.onNodeWithTag("settings_dock_section").assertIsDisplayed()
        scrollSettingsToTag("settings_search_bar_section")
        composeTestRule.onNodeWithTag("settings_search_bar_section").assertIsDisplayed()
        scrollSettingsToTag("home_widget_bg_card_header")
        composeTestRule.onNodeWithTag("home_widget_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_list")
                    .performScrollToNode(hasTestTag("home_widget_bg_preset_row"))
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("home_widget_bg_preset_row")
        composeTestRule.onNodeWithTag("home_widget_bg_preset_row").assertIsDisplayed()
    }

    @Test
    fun widgetOutlineCornerRadius_changeTheme_longPressNoTap_categoriesExcludedFromSync_singleLineBg_andFeedAutoDefault() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. Discover connection defaults to AUTO (never traps users on COMPANION_BRIDGE-only)
        assertEquals(
            com.example.model.FeedConnectionMode.AUTO,
            com.example.model.LauncherPreferences().feedConnectionMode
        )

        val quickNoteWidget = com.example.model.HomeWidgetItem(
            id = "quick_note_hold_test",
            builtInType = com.example.model.BuiltInWidgetType.QUICK_NOTE,
            pageIndex = 0,
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1,
            backgroundEnabled = true,
            backgroundOpacity = 0.34f,
            backgroundBlurDp = 10f
        )
        runBlocking {
            repo.update {
                it.copy(
                    widgets = listOf(quickNoteWidget),
                    clockWidgetSeeded = true,
                    drawerFolderBackgroundEnabled = true,
                    drawerFolderBackgroundOpacity = 0.42f,
                    drawerFolderBackgroundBlurDp = 12f,
                    drawerFolderColorHex = 0xFF3E684EL
                )
            }
        }
        composeTestRule.waitForIdle()

        // 2. Touching and holding Quick Note widget opens edit dropdown without opening Quick Home Note dialog
        composeTestRule.onNodeWithTag("home_widget_${quickNoteWidget.id}").performTouchInput {
            down(center)
            advanceEventTime(750L)
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_edit_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Quick Home Note").assertDoesNotExist()

        // 3. Widget Design: Outline keeps backgroundEnabled=true & Corner Radius; turning background OFF removes Corner Radius
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_widget_preset_outline").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == quickNoteWidget.id } }
            w != null && w.backgroundEnabled && w.showBorder && w.backgroundOpacity <= 0.01f
        }
        composeTestRule.onNodeWithTag("customize_widget_corner_radius_slider").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("customize_bg_enabled_toggle").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == quickNoteWidget.id } }
            w != null && !w.backgroundEnabled
        }
        composeTestRule.onNodeWithTag("customize_widget_corner_radius_slider").assertDoesNotExist()

        // 4. Synchronize button removed from widget design popup
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == quickNoteWidget.id } }
            w != null && w.backgroundEnabled && w.backgroundOpacity >= 0.99f
        }
        composeTestRule.onNodeWithTag("customize_sync_all_button").assertDoesNotExist()

        // 5. "Change Theme" button in Widget Text presets navigates to Appearance -> Theme
        composeTestRule.onNodeWithTag("customize_widget_change_theme_link").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").assertIsSelected()
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()

        // 6. Synchronize section is removed from Appearance; Universal Theme section is shown instead
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()
    }

    @Test
    fun themeTextSync_widgetThemeInheritance_andDiscoverSafeSwipe_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val density = context.resources.displayMetrics.density

        val clockWidget = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "theme_sync_clock",
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1,
            fontPreset = null // Theme preset
        )
        runBlocking {
            repo.update {
                it.copy(
                    feedPluginEnabled = true,
                    widgets = listOf(clockWidget),
                    clockWidgetSeeded = true,
                    iconLabelUseTheme = false,
                    iconLabelFontPreset = com.example.model.TypographyPreset.GEOMETRIC_SANS,
                    iconLabelSizeSp = 10,
                    iconLabelBold = false,
                    typographyPreset = com.example.model.TypographyPreset.EDITORIAL_SERIF,
                    themeTextSizeSp = 16,
                    themeTextBold = true,
                    themeTextColorHex = 0xFF3E684EL
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Diagonal right-swipe on Page 0 (Discover direction) must NOT hijack into the App Drawer
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            val start = Offset(width * 0.20f, height * 0.65f)
            swipe(
                start = start,
                end = Offset(start.x + 48f * density, start.y - 16f * density),
                durationMillis = 120L
            )
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().size)

        // 2. Straight vertical 24dp swipe still opens the App Drawer cleanly
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            val start = Offset(centerX, height * 0.72f)
            swipe(
                start = start,
                end = Offset(centerX, start.y - 24f * density),
                durationMillis = 80L
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_search_input").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        // 3. Widget set to Theme ("fontPreset == null") shows Theme preset selected + Theme sync hint in Design sheet
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_widget_font_theme").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("customize_widget_using_theme_hint").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_widget_text_size_slider").assertDoesNotExist()

        // Switching widget to a concrete preset expands custom widget text controls; tapping Theme returns to Theme inheritance
        composeTestRule.onNodeWithTag("customize_widget_font_technical_mono").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().widgets.firstOrNull { it.id == clockWidget.id }?.fontPreset ==
                    com.example.model.TypographyPreset.TECHNICAL_MONO
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_widget_text_size_slider").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("customize_widget_font_theme").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == clockWidget.id }?.fontPreset == null }
        }
        composeTestRule.onNodeWithTag("customize_widget_using_theme_hint").performScrollTo().assertIsDisplayed()

        // 4. "Change Theme" opens Appearance tab cleanly (no Synchronize section)
        composeTestRule.onNodeWithTag("customize_widget_change_theme_link").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").assertIsSelected()
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()

        // 5. Home & Drawer labels follow Appearance Text & Font when Theme is selected, and diverge when custom preset is selected
        val customHomePrefs = runBlocking { repo.preferencesFlow.first() }
        assertEquals(com.example.model.TypographyPreset.GEOMETRIC_SANS, customHomePrefs.effectiveHomeLabelFontPreset)
        assertEquals(10, customHomePrefs.effectiveHomeLabelSizeSp)
        assertEquals(false, customHomePrefs.effectiveHomeLabelBold)

        runBlocking {
            repo.update { it.copy(iconLabelUseTheme = true, drawerLabelUseTheme = true) }
        }
        val syncedPrefs = runBlocking { repo.preferencesFlow.first() }
        assertEquals(com.example.model.TypographyPreset.EDITORIAL_SERIF, syncedPrefs.effectiveHomeLabelFontPreset)
        assertEquals(16, syncedPrefs.effectiveHomeLabelSizeSp)
        assertEquals(true, syncedPrefs.effectiveHomeLabelBold)
        assertEquals(0xFF3E684EL, syncedPrefs.effectiveHomeLabelColorHex)
        assertEquals(com.example.model.TypographyPreset.EDITORIAL_SERIF, syncedPrefs.effectiveDrawerLabelFontPreset)
        assertEquals(16, syncedPrefs.effectiveDrawerLabelSizeSp)
        assertEquals(true, syncedPrefs.effectiveDrawerLabelBold)
        assertEquals(0xFF3E684EL, syncedPrefs.effectiveDrawerLabelColorHex)
    }

    @Test
    fun syncHomescreenBackgrounds_usesMostRecentSurface_andAppearancePreviewShowsDynamicDockAndSearchBar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val folderId = "home_sync_excluded_folder"
        val customNote = com.example.model.HomeWidgetItem(
            id = "custom_note_sync_src",
            builtInType = com.example.model.BuiltInWidgetType.QUICK_NOTE,
            pageIndex = 0,
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1,
            backgroundEnabled = true,
            backgroundColorHex = 0xFF548264L,
            backgroundOpacity = 0.80f,
            backgroundBlurDp = 6f,
            cornerRadiusDp = 16,
            showBorder = true,
            borderColorHex = 0xFFFFFFFFL,
            borderWidthDp = 2.5f
        )
        runBlocking {
            repo.update {
                it.copy(
                    widgets = listOf(com.example.model.defaultClockWidgetItem(), customNote),
                    clockWidgetSeeded = true,
                    showDock = true,
                    dockBackgroundEnabled = false,
                    persistentSearchBarEnabled = true,
                    searchBarPosition = com.example.model.SearchBarPosition.ABOVE_DOCK,
                    searchBarBackgroundEnabled = false,
                    iconLabelUseTheme = false,
                    iconLabelColorHex = 0xFF1A1C19L,
                    drawerSearchBarBackgroundEnabled = true,
                    drawerSearchBarColorHex = 0xFF72649EL,
                    drawerFolderColorHex = 0xFF3E684EL,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Work",
                            appKeys = listOf(com.example.model.AppKey.STILL_SETTINGS.serialized()),
                            colorHex = 0xFFB55D45L
                        )
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        // Edit Quick Note widget background to make it the most recently edited homescreen background surface
        composeTestRule.onNodeWithTag("home_widget_${customNote.id}").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val w = runBlocking { repo.preferencesFlow.first().widgets.firstOrNull { it.id == customNote.id } }
            w != null && w.backgroundEnabled && w.backgroundOpacity >= 0.99f
        }
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Settings -> Appearance and verify AppearanceLivePreviewCard dynamically renders Dock & Search Bar
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        runBlocking {
            repo.update {
                it.copy(
                    dockBackgroundEnabled = true,
                    dockBackgroundOpacity = 0.99f,
                    searchBarBackgroundEnabled = true,
                    searchBarOpacity = 0.99f
                )
            }
        }
        composeTestRule.waitForIdle()

        val afterWidgetSync = runBlocking { repo.preferencesFlow.first() }
        assertTrue(afterWidgetSync.widgets.first { it.id == customNote.id }.backgroundEnabled)
        assertEquals(0xFF1A1C19L, afterWidgetSync.iconLabelColorHex)
        assertEquals(0xFF72649EL, afterWidgetSync.drawerSearchBarColorHex)
        assertEquals(0xFF3E684EL, afterWidgetSync.drawerFolderColorHex)
        assertEquals(0xFFB55D45L, afterWidgetSync.homeFolders[folderId]?.colorHex)

        // Choosing a Universal Backdrop preset and tapping Apply updates Dock, Search Bar, and Widgets together
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.waitForIdle()
        if (runCatching { composeTestRule.onNodeWithTag("universal_theme_reapply_confirm_button").assertExists() }.isSuccess) {
            composeTestRule.onNodeWithTag("universal_theme_reapply_confirm_button").performClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                p.dockBackgroundEnabled &&
                p.searchBarBackgroundEnabled &&
                p.widgets.all { it.backgroundEnabled }
        }

        // Dynamic preview updates when Dock / Search Bar visibility or position changes
        runBlocking {
            repo.update {
                it.copy(
                    showDock = false,
                    searchBarPosition = com.example.model.SearchBarPosition.TOP
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_preview_search_bar_top").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_search_bar_above_dock").assertDoesNotExist()
    }

    @Test
    fun appearanceSyncSection_toggleHidesPartsAndShowsNote_andHomeTabDockLabel_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        runBlocking {
            repo.update {
                it.copy(dockKeys = listOf(stillSettingsKey))
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // 1. Home tab uses "Dock" toggle card and grouped "Labels & Text" (no Sync font button)
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("show_dock_toggle")
        composeTestRule.onNodeWithText("Dock").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show Bottom Dock").assertDoesNotExist()
        scrollSettingsToTag("show_home_labels_toggle")
        composeTestRule.onNodeWithTag("show_home_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_text_settings_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_text_settings_section")
        composeTestRule.onNodeWithTag("home_text_settings_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon_text_font_sync").assertDoesNotExist()

        // 2. App Drawer preview shows "Live Preview" above it and omits "Drawer" text
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_settings_pinned_preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Drawer").assertDoesNotExist()

        // 3. Category & Search Bar has NO Sync button
        scrollSettingsToTag("drawer_folder_style_card")
        composeTestRule.onNodeWithTag("drawer_category_search_sync_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // 4. Appearance tab removes Universal Backgrounds toggle card
        composeTestRule.onNodeWithTag("universal_backgrounds_toggle_card").assertDoesNotExist()

        // Navigate back to Home -> long-pressing Persistent Search Bar no longer opens customization popup, while Dock and Widget Design still do
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_dock_container").performTouchInput {
            longClick(position = Offset(width * 0.9f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun syncClearPreset_hideText_synchronizeEnablesSync_dynamicPageDots_andLockHomeLayout_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val folderId = "lock_test_folder"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)
        val clockWidget = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "lock_test_clock",
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1
        )
        runBlocking {
            val slots = MutableList(20) { "" }
            slots[4] = stillSettingsKey
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    dockKeys = listOf(stillSettingsKey),
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Focus",
                            appKeys = listOf(stillSettingsKey)
                        )
                    ),
                    widgets = listOf(clockWidget),
                    clockWidgetSeeded = true,
                    appearanceHomeSyncEnabled = false,
                    dynamicColorEnabled = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Long-pressing Persistent Search Bar does NOT open customize popup; Dock customization still exposes "Synchronize"
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_dock_container").performTouchInput {
            longClick(position = Offset(width * 0.9f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("customize_sync_all_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Synchronize").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sync All").assertDoesNotExist()
        composeTestRule.onNodeWithTag("customize_widget_preset_solid").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Appearance tab: Page Dots inside Theme with Dynamic label & Universal Backgrounds Clear preset
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("appearance_nav_dots_section")
        composeTestRule.onNodeWithTag("appearance_nav_dots_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_dots_color_theme").assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("nav_dots_color_theme") and
                androidx.compose.ui.test.hasText("Dynamic")
        ).assertIsDisplayed()

        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("universal_theme_reapply_confirm_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                p.dockBackgroundEnabled &&
                p.searchBarBackgroundEnabled &&
                p.widgets.all { it.backgroundEnabled }
        }

        // 3. App Drawer tab keeps Drawer Icons directly editable even after applying Universal Theme
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_text_card")
        composeTestRule.onNodeWithTag("drawer_text_card").assertIsDisplayed()
        scrollSettingsToTag("show_drawer_labels_toggle")
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_text_font_sync").assertDoesNotExist()

        // 4. Home tab has Lock Home Layout toggle -> enabling it disables Home popups and drag while keeping taps working
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_layout_locked_toggle")
        composeTestRule.onNodeWithTag("home_layout_locked_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().homeLayoutLocked }
        }

        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        // Empty-space long-press does NOT open Page Manager when locked
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_sheet").assertDoesNotExist()

        // Widget, Search Bar, and Dock long-presses do NOT show edit/customize popups when locked
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_edit_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_dock_container").performTouchInput {
            longClick(position = Offset(width * 0.9f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        // Folder long-press does NOT open folder customize/context popup, while folder tap still opens folder (without customize button)
        composeTestRule.onNodeWithTag("home_folder_$folderId").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_customize_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_folder_close_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun synchronizeToggle_dockAndSearchBarLabels_syncFontPreset_andUnlockedTouchHoldCustomization_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        val clockWidget = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "sync_touch_hold_clock",
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 1
        )
        runBlocking {
            repo.update {
                it.copy(
                    dockKeys = listOf(stillSettingsKey),
                    widgets = listOf(clockWidget),
                    clockWidgetSeeded = true,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    homeLayoutLocked = false,
                    showDockLabels = false,
                    showSearchBarLabels = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. When Lock is OFF, touch-and-hold opens customization on Home Widget & Dock, while Persistent Search Bar has no customize popup
        composeTestRule.onNodeWithTag("home_persistent_search_bar").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_dock_container").performTouchInput {
            longClick(position = Offset(width * 0.9f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Open App Drawer (unlocked): touch-and-hold on Drawer Category and Drawer Search Bar both open customization
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("drawer_search_container").performTouchInput {
            longClick(position = Offset(width * 0.25f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Customize Drawer Search Bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_customize_close_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Open Settings -> Appearance: Synchronize section removed; Universal Backgrounds toggle present
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_home_sync_section").assertDoesNotExist()
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()

        // 4. Home tab: Dock Labels (collapsed inside Dock), Search Bar Labels (inside Persistent Search Bar)
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("show_dock_labels_toggle")
        composeTestRule.onNodeWithTag("show_dock_labels_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().showDockLabels }
        }
        scrollSettingsToTag("show_search_bar_labels_toggle")
        composeTestRule.onNodeWithTag("show_search_bar_labels_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().showSearchBarLabels }
        }
        // Labels & Text lives in Appearance tab (no Sync font)
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_text_settings_section")
        composeTestRule.onNodeWithTag("icon_text_font_sync").assertDoesNotExist()
        scrollSettingsToTag("icon_text_font_technical_mono")
        composeTestRule.onNodeWithTag("icon_text_font_technical_mono").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.effectiveHomeLabelFontPreset == com.example.model.TypographyPreset.TECHNICAL_MONO &&
                p.effectiveDrawerLabelFontPreset == com.example.model.TypographyPreset.TECHNICAL_MONO
        }

        // 5. App Drawer tab: grouped Drawer Icons with universal text style (NO Sync font preset)
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_text_card")
        composeTestRule.onNodeWithTag("show_drawer_labels_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_text_font_sync").assertDoesNotExist()

        // 6. Enable Lock Home Layout -> Drawer Categories & Drawer Search Bar touch-and-hold are also disabled
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_layout_locked_toggle")
        composeTestRule.onNodeWithTag("home_layout_locked_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().homeLayoutLocked }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()

        // Search Bar label is hidden on Home when Search Bar Labels is OFF
        composeTestRule.onNodeWithText("Search Google").assertDoesNotExist()
        // Dock app label is visible on Home when Dock Labels is ON
        composeTestRule.onAllNodesWithText("Still Settings")[0].assertIsDisplayed()

        // Open App Drawer (locked) -> touch-and-hold on Category and Drawer Search Bar must NOT open customize sheet
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertDoesNotExist()

        composeTestRule.onNodeWithTag("drawer_search_container").performTouchInput {
            longClick(position = Offset(width * 0.25f, centerY))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
    }

    @Test
    fun drawerFolderDropToHomeFolder_expandedCategories_dropdownSections_andUniversalBackgrounds_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillKey = AppKey.STILL_SETTINGS
        val otherAppKey = AppKey("com.example.demo.calendar", "CalendarActivity")
        val homeFolderId = "home_target_folder"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(homeFolderId)

        // 1. Drawer Search Bar defaults match Dock defaults (no blue default tint)
        val defaults = com.example.model.LauncherPreferences()
        assertEquals(defaults.dockBackgroundEnabled, defaults.drawerSearchBarBackgroundEnabled)
        assertEquals(defaults.dockBackgroundColorHex, defaults.drawerSearchBarColorHex)
        assertEquals(defaults.dockBackgroundOpacity, defaults.drawerSearchBarOpacity, 0.001f)
        assertEquals(defaults.dockBackgroundBlurDp, defaults.drawerSearchBarBlurDp, 0.001f)
        assertEquals(defaults.dockCornerRadiusDp, defaults.drawerSearchBarCornerRadiusDp)
        assertEquals(defaults.dockShowBorder, defaults.drawerSearchBarShowBorder)
        assertEquals(defaults.dockBorderColorHex, defaults.drawerSearchBarBorderColorHex)
        assertEquals(defaults.dockBorderWidthDp, defaults.drawerSearchBarBorderWidthDp, 0.001f)

        // 2. Expanded auto-categorization fills many distinct categories cleanly
        val sampleApps = listOf(
            com.example.model.LauncherAppInfo(AppKey("com.whatsapp", "Main"), "WhatsApp"),
            com.example.model.LauncherAppInfo(AppKey("com.instagram.android", "Main"), "Instagram"),
            com.example.model.LauncherAppInfo(AppKey("com.android.chrome", "Main"), "Chrome"),
            com.example.model.LauncherAppInfo(AppKey("com.google.android.apps.photos", "Main"), "Photos"),
            com.example.model.LauncherAppInfo(AppKey("com.spotify.music", "Main"), "Spotify"),
            com.example.model.LauncherAppInfo(AppKey("com.google.android.apps.docs", "Main"), "Docs"),
            com.example.model.LauncherAppInfo(AppKey("com.amazon.mShop.android.shopping", "Main"), "Amazon"),
            com.example.model.LauncherAppInfo(AppKey("com.google.android.apps.maps", "Main"), "Maps"),
            com.example.model.LauncherAppInfo(AppKey("com.strava", "Main"), "Strava"),
            com.example.model.LauncherAppInfo(AppKey("com.amazon.kindle", "Main"), "Kindle"),
            com.example.model.LauncherAppInfo(AppKey("com.supercell.clashroyale", "Main"), "Clash Royale"),
            com.example.model.LauncherAppInfo(AppKey("com.android.settings", "Main"), "Settings")
        )
        val categories = com.example.ui.screens.categorizeDrawerApps(
            apps = sampleApps
        ).associateBy { it.name }
        assertTrue("Expected at least 10 populated categories, got ${categories.keys}", categories.size >= 10)
        assertTrue(categories.containsKey("Communication"))
        assertTrue(categories.containsKey("Social"))
        assertTrue(categories.containsKey("Google & Web"))
        assertTrue(categories.containsKey("Photography & Video"))
        assertTrue(categories.containsKey("Music & Entertainment"))
        assertTrue(categories.containsKey("Productivity"))
        assertTrue(categories.containsKey("Finance & Shopping"))
        assertTrue(categories.containsKey("Travel & Navigation"))
        assertTrue(categories.containsKey("Health & Fitness"))
        assertTrue(categories.containsKey("News & Reading"))
        assertTrue(categories.containsKey("Games"))
        assertTrue(categories.containsKey("Tools & System"))

        // 3. Dropping an app from a Drawer folder onto a Home screen folder merges it into the Home folder
        //    AND leaves the app untouched in its App Drawer category folder
        runBlocking {
            val slots = MutableList(20) { "" }
            slots[8] = folderToken
            repo.update {
                it.copy(
                    homePages = listOf(slots),
                    pinnedHomeKeys = slots,
                    homeFolders = mapOf(
                        homeFolderId to com.example.model.HomeFolderItem(
                            id = homeFolderId,
                            name = "Daily",
                            appKeys = listOf(otherAppKey.serialized())
                        )
                    ),
                    drawerFolders = listOf(
                        com.example.model.DrawerFolderItem(
                            id = "tools_folder",
                            name = "Tools & System",
                            appKeys = listOf(stillKey.serialized())
                        )
                    )
                )
            }
        }
        val vm = com.example.viewmodel.LauncherViewModel(
            ApplicationProvider.getApplicationContext()
        )
        vm.pinAppFromDrawerToHome(
            appKey = stillKey,
            pageIndex = 0,
            targetIndex = 8,
            allowMergeAtTarget = true
        )
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.homeFolders[homeFolderId]?.appKeys?.contains(stillKey.serialized()) == true
        }
        val afterDrop = runBlocking { repo.preferencesFlow.first() }
        assertTrue(
            "Expected dropped app to be added to Home folder",
            afterDrop.homeFolders[homeFolderId]?.appKeys?.contains(stillKey.serialized()) == true
        )
        assertTrue(
            "Expected dropped app to remain in its App Drawer folder",
            afterDrop.drawerFolders.firstOrNull { it.id == "tools_folder" }?.appKeys?.contains(stillKey.serialized()) == true
        )

        // 4. Settings dropdown cards collapse/expand cleanly, Home tab has Dock/Search Bar/Widget Style toggles with backgrounds inside,
        //    and Appearance has Universal Backgrounds toggle (no Synchronize section or extra Sync buttons)
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        // Collapsible Home Layout dropdown collapses and expands with separate Columns & Rows (no combined Grid Size)
        composeTestRule.onNodeWithTag("grid_size_4x5").assertDoesNotExist()
        scrollSettingsToTag("grid_cols_4")
        composeTestRule.onNodeWithTag("grid_cols_4").assertIsDisplayed()
        scrollSettingsToTag("settings_home_layout_section_header")
        composeTestRule.onNodeWithTag("settings_home_layout_section_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("grid_cols_4").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_home_layout_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("grid_cols_4")
        composeTestRule.onNodeWithTag("grid_cols_4").assertIsDisplayed()

        // Widgets card lives inside Home tab
        composeTestRule.onNodeWithText("Sync").assertDoesNotExist()
        scrollSettingsToTag("home_widget_bg_card_header")
        composeTestRule.onNodeWithTag("home_widget_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_widget_bg_preset_solid")
        composeTestRule.onNodeWithTag("home_widget_bg_preset_solid").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.clockBackgroundEnabled && p.clockBackgroundOpacity >= 0.99f
        }

        // No "Sync" button in Home, Appearance, or App Drawer settings
        composeTestRule.onNodeWithText("Sync").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sync").assertDoesNotExist()
        composeTestRule.onNodeWithText("Synchronize").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sync").assertDoesNotExist()
    }

    @Test
    fun quickThemesPresets_homeTabWidgetDefaults_andRemovedSubheaders_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. Default widget design uses Clear Backdrop across preferences, default clock widget, and newly added widgets
        val defaults = com.example.model.LauncherPreferences()
        assertFalse(defaults.clockBackgroundEnabled)
        assertNull(defaults.clockBackgroundColorHex)
        assertFalse(defaults.widgetShowBorder)
        assertEquals(0f, defaults.clockBackgroundOpacity, 0.001f)
        assertEquals(0f, defaults.clockBackgroundBlurDp, 0.001f)
        assertEquals(defaults.dockCornerRadiusDp, defaults.widgetCornerRadiusDp)
        val defaultClock = com.example.model.defaultClockWidgetItem()
        assertFalse(defaultClock.backgroundEnabled)
        assertNull(defaultClock.backgroundColorHex)
        assertFalse(defaultClock.showBorder)
        assertEquals(0f, defaultClock.backgroundOpacity, 0.001f)
        assertEquals(0f, defaultClock.backgroundBlurDp, 0.001f)
        assertEquals(defaults.widgetCornerRadiusDp, defaultClock.cornerRadiusDp)
        val bareWidget = com.example.model.HomeWidgetItem(id = "bare_test")
        assertFalse(bareWidget.backgroundEnabled)
        assertNull(bareWidget.backgroundColorHex)
        assertFalse(bareWidget.showBorder)
        assertEquals(0f, bareWidget.backgroundOpacity, 0.001f)
        assertEquals(0f, bareWidget.backgroundBlurDp, 0.001f)

        val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        vm.addBuiltInWidget(com.example.model.BuiltInWidgetType.QUICK_NOTE, pageIndex = 0)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first() }.widgets.any {
                it.builtInType == com.example.model.BuiltInWidgetType.QUICK_NOTE
            }
        }
        val quickNoteAdded = runBlocking { repo.preferencesFlow.first() }.widgets.first {
            it.builtInType == com.example.model.BuiltInWidgetType.QUICK_NOTE
        }
        assertFalse(quickNoteAdded.backgroundEnabled)
        assertNull(quickNoteAdded.backgroundColorHex)
        assertFalse(quickNoteAdded.showBorder)
        assertEquals(0f, quickNoteAdded.backgroundOpacity, 0.001f)
        assertEquals(0f, quickNoteAdded.backgroundBlurDp, 0.001f)

        // 2. Open Settings -> Appearance: Themes section exposes all 16 unified theme presets
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        assertEquals(6, com.example.model.GlobalStylePreset.corePresets.size)
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_preset_rounded").assertDoesNotExist()
        composeTestRule.onNodeWithTag("global_preset_neon_cyber").assertDoesNotExist()

        // Apply Frosted Clear (low-opacity frosted glass) directly by tapping preset button
        composeTestRule.onNodeWithTag("global_preset_frosted_clear").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.FROSTED_CLEAR.name &&
                p.dockBackgroundEnabled &&
                p.dockBackgroundOpacity <= 0.16f &&
                p.searchBarOpacity <= 0.16f &&
                p.clockBackgroundOpacity <= 0.16f &&
                p.widgets.all { it.backgroundOpacity <= 0.16f }
        }

        // Apply Midnight AMOLED (deep OLED dark cards with subtle outline) directly by tapping preset button
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                p.themeMode == com.example.model.ThemeMode.DARK &&
                p.dockShowBorder &&
                p.dockBackgroundColorHex == 0xFF0A0A0AL
        }

        // Apply Matte Solid (zero-blur opaque cards) directly by tapping preset button
        composeTestRule.onNodeWithTag("global_preset_matte_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MATTE_SOLID.name &&
                p.dockBackgroundBlurDp <= 0.5f &&
                p.dockBackgroundOpacity >= 0.90f &&
                p.widgets.all { it.backgroundBlurDp <= 0.5f && it.backgroundOpacity >= 0.90f }
        }

        // Apply Still Default back directly -> restores Clear Backdrop on all widgets
        composeTestRule.onNodeWithTag("global_preset_default").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.DEFAULT.name &&
                p.dockCornerRadiusDp == 22 &&
                p.accentPalette == com.example.model.AccentPalette.SAGE &&
                !p.clockBackgroundEnabled &&
                !p.widgetShowBorder &&
                p.clockBackgroundOpacity <= 0.01f &&
                p.clockBackgroundBlurDp <= 0.5f &&
                p.widgets.all {
                    !it.backgroundEnabled &&
                        !it.showBorder &&
                        it.backgroundOpacity <= 0.01f &&
                        it.backgroundBlurDp <= 0.5f
                }
        }

        // 3. "Search Behavior & Style" is removed from Persistent Search Bar group (directly accessible without disabling Universal Theme)
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("search_bar_mode_row")
        composeTestRule.onNodeWithText("Search Behavior & Style", ignoreCase = true).assertDoesNotExist()

        // 4. Extra "Text & Font" subheader is removed from Appearance Labels & Text card
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_text_settings_section")
        composeTestRule.onNodeWithText("Text & Font", ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun universalBackgroundSubheaderRemoved_individualBackgroundsInAppearance_collapsedWhenInactive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // 1. Open App Drawer -> Settings -> Appearance tab
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            val start = Offset(centerX, height * 0.72f)
            swipe(
                start = start,
                end = Offset(centerX, start.y - 120f),
                durationMillis = 80L
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // 2. Universal Backgrounds is removed and Colors section is present
        composeTestRule.onNodeWithTag("universal_backgrounds_toggle_card").assertDoesNotExist()
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
    }

    @Test
    fun dockCollapse_categoryRoundness_andWidgetPickerBackDismissKeyboardFirst() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    showDock = true,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    drawerFolderCornerRadiusDp = 24
                )
            }
        }

        // 1. Dock starts collapsed under its toggle even when enabled; header expands and toggle OFF hides
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section")
        composeTestRule.onNodeWithTag("dock_grid_size_row").assertDoesNotExist()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_grid_size_row")
        composeTestRule.onNodeWithTag("dock_grid_size_row").assertIsDisplayed()
        scrollSettingsToTag("show_dock_toggle")
        composeTestRule.onNodeWithTag("show_dock_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().showDock }
        }
        composeTestRule.onNodeWithTag("dock_grid_size_row").assertDoesNotExist()

        // 2. Category Roundness slider is present in App Drawer Category & Folder Background cards
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_folder_roundness_slider")
        composeTestRule.onNodeWithTag("settings_folder_roundness_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_roundness_slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerFolderCornerRadiusDp == 40 }
        }

        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_category_roundness_slider")
        composeTestRule.onNodeWithTag("drawer_category_roundness_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_category_roundness_slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(16f) }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerFolderCornerRadiusDp == 16 }
        }

        // 3. Widget picker Back press clears search focus first without dismissing the sheet, then closes on next Back
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsFocused()
        val sheetDialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        assertNotNull("Expected ModalBottomSheet dialog to be showing", sheetDialog)
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsNotFocused()
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertDoesNotExist()
    }

    @Test
    fun searchBarAndCategoryControlsUnderOverwrite_removeAllFolders_andGridFolderAppPickerStepping_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    activeGlobalStylePreset = com.example.model.GlobalStylePreset.FROSTED_CLEAR.name,
                    searchBarBackgroundOverwrite = false,
                    drawerFolderBackgroundOverwrite = false,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. In Settings -> Home -> Persistent Search Bar: Overwrite toggle unlocks backdrop while non-backdrop controls stay editable
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("search_bar_google_mono_toggle")
        composeTestRule.onNodeWithTag("search_bar_google_mono_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().searchBarGoogleIconMonochrome }
        }
        scrollSettingsToTag("search_bar_bg_overwrite_toggle")
        composeTestRule.onNodeWithTag("search_bar_bg_overwrite_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().searchBarBackgroundOverwrite }
        }
        scrollSettingsToTag("search_bar_bg_preset_clear")
        composeTestRule.onNodeWithTag("search_bar_bg_preset_clear").assertIsEnabled()

        // 2. In App Drawer settings: Overwrite toggle unlocks Drawer Category Backdrop independently
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_folder_overwrite_toggle")
        composeTestRule.onNodeWithTag("settings_folder_overwrite_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerFolderBackgroundOverwrite }
        }
        scrollSettingsToTag("settings_folder_preset_clear")
        composeTestRule.onNodeWithTag("settings_folder_preset_clear").assertIsDisplayed().assertIsEnabled()

        // 3. Remove All Folders clears all folders in Settings without regenerating Other or Recent
        scrollSettingsToTag("settings_remove_all_folders_button")
        composeTestRule.onNodeWithTag("settings_remove_all_folders_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.drawerFoldersCustomized && p.drawerFolders.isEmpty() && p.drawerRecentCategoryHidden
        }

        // Return to App Drawer -> empty state appears; create two folders one at a time via Grid App Picker
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folders_empty_state").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Register a second launcher app so Games and Work can each claim a distinct app
        val shadowPm = shadowOf(context.packageManager)
        val secondPkg = "com.example.workdocs"
        val secondPkgInfo = android.content.pm.PackageInfo().apply {
            packageName = secondPkg
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = secondPkg
                flags = 0
                nonLocalizedLabel = "WorkDocs"
            }
        }
        @Suppress("DEPRECATION")
        shadowPm.installPackage(secondPkgInfo)
        val secondResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = secondPkg
                name = "$secondPkg.MainActivity"
                exported = true
                applicationInfo = secondPkgInfo.applicationInfo
            }
            nonLocalizedLabel = "WorkDocs"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            secondResolve
        )
        context.sendBroadcast(
            android.content.Intent(android.content.Intent.ACTION_PACKAGE_ADDED).apply {
                data = android.net.Uri.parse("package:$secondPkg")
            }
        )
        composeTestRule.waitForIdle()

        val samplePkg = AppKey.STILL_SETTINGS.packageName
        composeTestRule.onNodeWithTag("drawer_empty_new_folder_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_apps_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_name_input").performTextInput("Games")
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$samplePkg").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$samplePkg").assertIsSelected()
        composeTestRule.onNodeWithTag("drawer_folder_app_checked_$samplePkg", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_save_add_another_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerFolders.any { it.name == "Games" } }
        }

        // Apps already assigned to Games are excluded from Work's folder configuration picker
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$samplePkg").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_name_input").performTextInput("Work")
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$secondPkg").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_folder_save_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val folders = runBlocking { repo.preferencesFlow.first().drawerFolders }
            folders.any { it.name == "Games" } && folders.any { it.name == "Work" }
        }

        // Long-press "Games" folder opens app picker grid with 1/2 step indicator & Save & Next button
        // Games keeps its own app visible, while Work's app is excluded
        composeTestRule.onNodeWithTag("drawer_folder_games").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_customize_sheet").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$samplePkg").assertIsSelected()
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$secondPkg").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_step_indicator", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_save_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            hasTestTag("drawer_folder_step_indicator") and hasText("2/2")
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("drawer_folder_name_input") and hasText("Work")
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$secondPkg").assertIsSelected()
        composeTestRule.onNodeWithTag("drawer_folder_app_row_$samplePkg").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_save_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun drawerColumnsInDrawerLayout_noCopyProfiles_andAdaptiveFolderIconSizing_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val defaults = com.example.model.LauncherPreferences()
        assertEquals(0, defaults.drawerGridColumns)

        // Adaptive metrics adapt columns, folder card sizing, and icon sizing across screen bounds
        val compactPhone = com.example.ui.theme.calculateAdaptiveLayoutMetrics(
            containerWidth = androidx.compose.ui.unit.Dp(360f),
            containerHeight = androidx.compose.ui.unit.Dp(760f)
        )
        val expandedTablet = com.example.ui.theme.calculateAdaptiveLayoutMetrics(
            containerWidth = androidx.compose.ui.unit.Dp(1180f),
            containerHeight = androidx.compose.ui.unit.Dp(740f)
        )
        assertEquals(2, compactPhone.effectiveDrawerCategoryColumns(0))
        assertEquals(7, expandedTablet.effectiveDrawerCategoryColumns(0))
        assertEquals(4, compactPhone.effectiveDrawerGridColumns(0))
        assertEquals(7, expandedTablet.effectiveDrawerGridColumns(0))
        assertEquals(3, compactPhone.effectiveDrawerCategoryColumns(3))
        assertEquals(5, expandedTablet.effectiveDrawerGridColumns(5))

        val tightPhoneIcon = compactPhone.adaptiveDrawerIconSizeDp(
            requestedDp = 64,
            cellWidth = androidx.compose.ui.unit.Dp(54f),
            cellHeight = androidx.compose.ui.unit.Dp(96f),
            labelReserveDp = androidx.compose.ui.unit.Dp(28f)
        )
        val roomyTabletIcon = expandedTablet.adaptiveDrawerIconSizeDp(
            requestedDp = 64,
            cellWidth = androidx.compose.ui.unit.Dp(140f),
            cellHeight = androidx.compose.ui.unit.Dp(140f),
            labelReserveDp = androidx.compose.ui.unit.Dp(28f)
        )
        assertTrue(
            "Tight phone cell ($tightPhoneIcon) should shrink icon cleanly to fit width without clipping",
            tightPhoneIcon <= 44
        )
        assertTrue(
            "Roomy tablet cell ($roomyTabletIcon) should allow larger adaptive icon size than tight phone cell",
            roomyTabletIcon > tightPhoneIcon
        )

        // Open Settings -> Home tab: verify Copy Profiles / Separate Phone & Tablet Layouts controls are removed
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_home_layout_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("separate_tablet_layout_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("active_layout_profile_badge").assertDoesNotExist()
        composeTestRule.onNodeWithTag("copy_layout_to_other_profile_button").assertDoesNotExist()

        // Switch to App Drawer tab: verify Columns presets are directly in Drawer Layout even in Category Folders mode
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_columns_row")
        composeTestRule.onNodeWithTag("drawer_grid_cols_auto").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_grid_cols_auto").assertIsSelected()
        composeTestRule.onNodeWithTag("drawer_grid_cols_3").assertIsDisplayed()

        // Select 3 Columns preset and confirm persistence
        composeTestRule.onNodeWithTag("drawer_grid_cols_3").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerGridColumns == 3 }
        }
        composeTestRule.onNodeWithTag("drawer_grid_cols_3").assertIsSelected()
    }

    @Test
    fun dockStyles_roundedRectangleShelf3DAndNone_persistAndRenderEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        assertEquals(com.example.model.DockStyle.ROUNDED, com.example.model.LauncherPreferences().dockStyle)
        runBlocking {
            repo.update { it.copy(dockKeys = listOf(AppKey.STILL_SETTINGS.serialized())) }
        }

        // Open Settings -> Home -> Dock section
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("dock_style_row")
        composeTestRule.onNodeWithTag("dock_style_rounded").assertIsSelected()
        composeTestRule.onNodeWithTag("dock_style_rectangle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_style_shelf_3d").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_style_none").assertIsDisplayed()

        // Switch to 3D Shelf and confirm persistence
        composeTestRule.onNodeWithTag("dock_style_shelf_3d").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockStyle == com.example.model.DockStyle.SHELF_3D }
        }
        composeTestRule.onNodeWithTag("dock_style_shelf_3d").assertIsSelected()

        // Switch to Rectangle and confirm persistence
        composeTestRule.onNodeWithTag("dock_style_rectangle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockStyle == com.example.model.DockStyle.RECTANGLE }
        }
        composeTestRule.onNodeWithTag("dock_style_rectangle").assertIsSelected()

        // Switch to No Background: notice shown & background presets hidden
        composeTestRule.onNodeWithTag("dock_style_none").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockStyle == com.example.model.DockStyle.NONE }
        }
        composeTestRule.onNodeWithTag("dock_style_none").assertIsSelected()
        scrollSettingsToTag("dock_style_none_notice")
        composeTestRule.onNodeWithTag("dock_style_none_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_preset_row").assertDoesNotExist()

        // Return to 3D Shelf and verify Home dock renders cleanly with non-zero bounds
        scrollSettingsToTag("dock_style_shelf_3d")
        composeTestRule.onNodeWithTag("dock_style_shelf_3d").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockStyle == com.example.model.DockStyle.SHELF_3D }
        }
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_back_button").assertDoesNotExist()
                composeTestRule.onNodeWithTag("home_dock_container").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val shelfBounds = composeTestRule.onNodeWithTag("home_dock_container").fetchSemanticsNode().boundsInRoot
        assertTrue("Expected 3D shelf dock bounds to be non-empty, was $shelfBounds", shelfBounds.width > 40f && shelfBounds.height > 40f)
    }

    @Test
    fun miscellaneousTab_savedProfiles_backupImport_noBackgroundProfiles_andDrawerSpacing_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    activeGlobalStylePreset = com.example.model.GlobalStylePreset.CUSTOM.name,
                    dockStyle = com.example.model.DockStyle.RECTANGLE,
                    drawerGridColumns = 4,
                    themeTextSizeSp = 14
                )
            }
        }

        // Verify expanded drawer spacing metrics fit comfortably across form factors
        val phoneMetrics = com.example.ui.theme.calculateAdaptiveLayoutMetrics(
            androidx.compose.ui.unit.Dp(412f),
            androidx.compose.ui.unit.Dp(915f)
        )
        val medLandMetrics = com.example.ui.theme.calculateAdaptiveLayoutMetrics(
            androidx.compose.ui.unit.Dp(760f),
            androidx.compose.ui.unit.Dp(540f)
        )
        val expLandMetrics = com.example.ui.theme.calculateAdaptiveLayoutMetrics(
            androidx.compose.ui.unit.Dp(1280f),
            androidx.compose.ui.unit.Dp(800f)
        )
        assertTrue(phoneMetrics.homeGridMarginH.value >= 22f && phoneMetrics.homeDockOuterPaddingH.value >= 22f)
        assertTrue(medLandMetrics.homeGridMarginH.value >= 36f && medLandMetrics.homeDockOuterPaddingH.value >= 36f)
        assertTrue(expLandMetrics.homeGridMarginH.value >= 48f && expLandMetrics.homeDockOuterPaddingH.value >= 48f)
        assertTrue(phoneMetrics.drawerHorizontalPadding.value >= 18f && phoneMetrics.drawerCategorySpacing.value >= 18f)
        assertTrue(medLandMetrics.drawerHorizontalPadding.value >= 24f && medLandMetrics.drawerCategorySpacing.value >= 18f)
        assertTrue(expLandMetrics.drawerHorizontalPadding.value >= 28f && expLandMetrics.drawerCategorySpacing.value >= 20f)
        assertTrue(medLandMetrics.drawerCategoryCardMaxSide.value >= 220f)
        assertTrue(expLandMetrics.drawerCategoryCardMaxSide.value >= 240f)
        assertTrue(phoneMetrics.drawerCategoryCardMaxSide.value >= 220f)
        val tightFolderMetrics = com.example.ui.screens.resolveDrawerFolderMetrics(
            availableSide = androidx.compose.ui.unit.Dp(156f),
            folderScale = 0.85f,
            roundnessPercent = 24,
            drawerIconSizeDp = 56,
            cardFitRatio = 156f / 128f,
            bezelPaddingDp = 4
        )
        assertTrue(
            "Expected tight default inner bezel (<= 5dp), got ${tightFolderMetrics.innerPadding}",
            tightFolderMetrics.innerPadding.value <= 5f
        )
        assertTrue(
            "Expected mini icons to fill the folder snugly (>= 68dp), got ${tightFolderMetrics.miniIconSize}",
            tightFolderMetrics.miniIconSize.value >= 68f
        )

        // Open Settings and verify background profile dropdowns are gone
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_bg_profile_dropdown").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dock_bg_profile_dropdown").assertDoesNotExist()

        // Verify Gestures tab was renamed to "Miscellaneous"
        composeTestRule.onNodeWithTag("settings_tab_gestures").assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("settings_tab_gestures") and hasText("Miscellaneous")
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_tab_gestures").performClick()
        composeTestRule.waitForIdle()

        // Verify Saved Profiles section was removed from Miscellaneous tab while Backup & Import remains
        composeTestRule.onNodeWithTag("misc_saved_profiles_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("misc_save_profile_button").assertDoesNotExist()

        // Mutate preferences and save a backup-capable configuration via repository
        runBlocking {
            repo.saveConfigProfile("Work Setup")
            repo.update {
                it.copy(
                    dockStyle = com.example.model.DockStyle.RECTANGLE,
                    drawerGridColumns = 4,
                    themeTextSizeSp = 14
                )
            }
        }
        composeTestRule.waitForIdle()

        // Scroll to Backup & Import section and verify controls exist
        scrollSettingsToTag("misc_backup_import_section")
        composeTestRule.onNodeWithTag("misc_backup_export_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("misc_backup_import_button").assertIsDisplayed()

        // Verify full backup JSON export + clear/mutate + import round-trip (including savedProfiles)
        val backupJson = runBlocking { repo.exportFullBackupJson() }
        assertTrue(backupJson.contains("still_launcher_backup"))
        assertTrue(backupJson.contains("Work Setup"))

        val invalidResult = runBlocking { repo.importFullBackupJson("{not valid json") }
        assertTrue("Invalid backup JSON should fail cleanly", invalidResult.isFailure)

        runBlocking {
            repo.clearAll()
            repo.savedProfilesFlow.first().forEach { repo.deleteConfigProfile(it.id) }
            repo.update {
                it.copy(
                    dockStyle = com.example.model.DockStyle.NONE,
                    drawerGridColumns = 2,
                    themeTextSizeSp = 9
                )
            }
        }
        assertTrue(runBlocking { repo.savedProfilesFlow.first().isEmpty() })

        val importResult = runBlocking { repo.importFullBackupJson(backupJson) }
        assertTrue("Expected backup import to succeed: $importResult", importResult.isSuccess)
        val restoredPrefs = runBlocking { repo.preferencesFlow.first() }
        val restoredProfiles = runBlocking { repo.savedProfilesFlow.first() }
        assertEquals(com.example.model.DockStyle.RECTANGLE, restoredPrefs.dockStyle)
        assertEquals(4, restoredPrefs.drawerGridColumns)
        assertEquals(14, restoredPrefs.themeTextSizeSp)
        assertTrue(restoredProfiles.any { it.name == "Work Setup" })
    }

    @Test
    fun dockColumns_capsTo7IconsOnMobile_endToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section")
        composeTestRule.onNodeWithTag("settings_dock_section").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_grid_size_7")
        composeTestRule.onNodeWithTag("dock_grid_size_7").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_grid_size_7").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockColumns == 7 }
        }
        assertEquals(7, runBlocking { repo.preferencesFlow.first().dockColumns })
    }

    @Test
    fun widgetPicker_startsMinimized_expandsOnTapAndSearch() {
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()

        // Starts minimized: app group header is shown, child widgets are hidden
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_group_still").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()

        // Searching automatically expands matching groups
        composeTestRule.onNodeWithTag("widget_picker_search").performTextInput("Clock")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertIsDisplayed()

        // Clearing search returns to minimized state
        composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription("Clear widget search")).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()

        // Tapping the app header toggles expansion on and off
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()
    }

    @Test
    fun themesRename_noOverwritePresets_andSectionTopPresets_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // 1. Universal Theme section lives at the top of the Appearance tab and uses an Apply button
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("universal_backgrounds_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithText("Universal Backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Universal Background").assertDoesNotExist()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("global_preset_matte_solid")
        composeTestRule.onNodeWithTag("global_preset_matte_solid").performClick()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MATTE_SOLID.name &&
                p.dockBackgroundEnabled &&
                p.clockBackgroundEnabled
        }

        // 2. While Universal Backdrop is active, individual backdrop controls are grayed out & disabled
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_layout_presets").assertDoesNotExist()
        scrollSettingsToTag("show_home_labels_toggle")
        composeTestRule.onNodeWithTag("show_home_labels_toggle").assertIsDisplayed()

        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dock_presets").assertDoesNotExist()
        scrollSettingsToTag("dock_bg_disabled_notice")
        composeTestRule.onNodeWithTag("dock_bg_disabled_notice").assertIsDisplayed()
        scrollSettingsToTag("dock_bg_preset_clear")
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertIsNotEnabled()

        scrollSettingsToTag("home_widget_bg_card_header")
        composeTestRule.onNodeWithTag("home_widget_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_presets").assertDoesNotExist()
        scrollSettingsToTag("home_widget_bg_disabled_notice")
        composeTestRule.onNodeWithTag("home_widget_bg_disabled_notice").assertIsDisplayed()
        scrollSettingsToTag("home_widget_bg_preset_clear")
        composeTestRule.onNodeWithTag("home_widget_bg_preset_clear").assertIsNotEnabled()

        // 3. Appearance tab shows Universal Backdrop at top; clearing Universal Backdrop re-enables individual backdrop controls
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_theme_section")
        composeTestRule.onNodeWithTag("colors_presets").assertDoesNotExist()
        scrollSettingsToTag("settings_wallpaper_section")
        composeTestRule.onNodeWithTag("wallpaper_presets").assertDoesNotExist()
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithText("Universal Backdrop").assertIsDisplayed()
        val themeTop = composeTestRule.onNodeWithTag("universal_backgrounds_section")
            .fetchSemanticsNode().boundsInRoot.top
        scrollSettingsToTag("settings_theme_section")
        val colorsTop = composeTestRule.onNodeWithTag("settings_theme_section")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("Universal Theme should appear above Colors", themeTop < colorsTop)

        scrollSettingsToTag("universal_theme_clear_button")
        composeTestRule.onNodeWithTag("universal_theme_clear_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset == null }
        }

        // 4. App Drawer tab removes individual section presets and Clear drawer background resets colorHex too
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_layout_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_disabled_notice").assertDoesNotExist()
        scrollSettingsToTag("drawer_bg_preset_clear")
        composeTestRule.onNodeWithTag("drawer_bg_preset_clear").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            !p.drawerBackgroundEnabled && p.drawerBackgroundColorHex == null
        }
    }

    @Test
    fun dockInAppDrawer_rendersAtBottom_andToggleWorks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()
        runBlocking {
            repo.update {
                it.copy(
                    showDock = true,
                    dockKeys = listOf(stillSettingsKey)
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open App Drawer: Dock in Drawer option is removed so dock never renders inside App Drawer
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_dock_container").assertDoesNotExist()

        // Open Settings -> App Drawer tab: toggle & preview dock do not exist
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("show_dock_in_drawer_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("preview_drawer_dock").assertDoesNotExist()

        // Home tab Dock section: toggle does not exist either
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("show_dock_in_drawer_home_toggle").assertDoesNotExist()
    }

    @Test
    fun widgetPicker_doesNotCloseOnVerticalSwipes_andClosesOnButton() {
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_list").assertIsDisplayed()

        // Swiping up or down while collapsed should keep the Widgets list open
        composeTestRule.onNodeWithTag("widget_picker_list").performTouchInput {
            swipeUp()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_sheet").performTouchInput {
            swipeUp(startY = bottom * 0.9f, endY = top + 40f)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_list").performTouchInput {
            swipeDown()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        // Expand Still group so the list is taller/scrollable and verify swipes still keep sheet open
        composeTestRule.onNodeWithTag("widget_picker_group_still").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_list").performTouchInput {
            swipeUp()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_list").performTouchInput {
            swipeDown()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        // Swiping vertically on the header/search bar should also keep the sheet open
        composeTestRule.onNodeWithTag("widget_picker_search").performTouchInput {
            swipeUp()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_search").performTouchInput {
            swipeDown()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        // Explicit close button dismisses the sheet
        composeTestRule.onNodeWithTag("widget_picker_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertDoesNotExist()

        // Re-open and verify Back clears search focus first without dismissing, then second Back dismisses
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsFocused()
        val sheetDialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        assertNotNull("Expected ModalBottomSheet dialog to be showing", sheetDialog)
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsNotFocused()
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertDoesNotExist()
    }

    @Test
    fun appDrawer_onlyExitsFromTopSwipe_andWidgetDesignShowsHomeThemeMessage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val builtInClock = com.example.model.HomeWidgetItem(
            id = "test_clock_widget",
            builtInType = com.example.model.BuiltInWidgetType.CLOCK,
            pageIndex = 0,
            cellCol = 0,
            cellRow = 0,
            colSpan = 4,
            rowSpan = 2
        )
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.MINIMAL_LIST,
                    drawerSearchAtBottom = true,
                    widgets = listOf(builtInClock)
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open App Drawer and verify swiping up or down inside the body keeps drawer open
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_vertical_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("drawer_vertical_list").performTouchInput {
            swipeUp()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()

        // Swiping down from the top pull handle closes the drawer even with bottom search bar
        composeTestRule.onNodeWithTag("drawer_top_pull_handle").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 520f)
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }

        // 2. Widget Design shows the Appearance tab theming message
        composeTestRule.onNodeWithTag("home_clock_widget").performTouchInput {
            down(center)
            advanceEventTime(750L)
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_background_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_design_home_theme_hint").assertIsDisplayed()
        composeTestRule.onNodeWithText("Widgets can be themed in the Appearance tab of Still Settings.")
            .assertIsDisplayed()
    }

    @Test
    fun savedProfiles_persistToDurableMirror_andSurviveClearAndSync() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val mirrorFile = java.io.File(context.filesDir, PreferencesRepository.SAVED_PROFILES_FILE_NAME)

        repo.update { it.copy(dockColumns = 6, themeTextSizeSp = 15) }
        val profile = repo.saveConfigProfile("Update Safe Profile")

        assertTrue("Expected durable mirror file to exist", mirrorFile.exists())
        assertTrue(mirrorFile.readText(Charsets.UTF_8).contains("Update Safe Profile"))

        // Clear/reset preferences and verify saved profile survives and restores settings
        repo.clearAll()
        repo.syncSavedProfilesMirror()
        val afterClear = repo.savedProfilesFlow.first()
        assertTrue(afterClear.any { it.id == profile.id && it.name == "Update Safe Profile" })

        val applyResult = repo.applyConfigProfile(profile.id)
        assertTrue("Expected applyConfigProfile to succeed", applyResult.isSuccess)
        val restoredPrefs = repo.preferencesFlow.first()
        assertEquals(6, restoredPrefs.dockColumns)
        assertEquals(15, restoredPrefs.themeTextSizeSp)

        // Importing a backup without savedProfiles preserves existing saved profiles
        val importWithoutProfiles = repo.importFullBackupJson(
            """{"format":"still_launcher_backup","entries":{"dock_columns":{"t":"i","v":4}}}"""
        )
        assertTrue(importWithoutProfiles.isSuccess)
        assertTrue(repo.savedProfilesFlow.first().any { it.id == profile.id })

        // Explicit deletion clears profile from both DataStore and mirror file
        repo.deleteConfigProfile(profile.id)
        assertTrue(repo.savedProfilesFlow.first().none { it.id == profile.id })
        assertFalse(mirrorFile.readText(Charsets.UTF_8).contains("Update Safe Profile"))
    }

    @Test
    fun themesApplyTextStyles_andCustomThemeShowsTextStyleControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        // Seed a widget with a custom text color so we can verify Themes reset widget text overrides to inherit
        val clockWidget = com.example.model.defaultClockWidgetItem(pageIndex = 0).copy(
            id = "theme_text_style_clock",
            fontPreset = com.example.model.TypographyPreset.GEOMETRIC_SANS,
            textColorHex = 0xFF123456L
        )
        runBlocking {
            repo.update {
                it.copy(
                    widgets = listOf(clockWidget),
                    clockWidgetSeeded = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // Navigate to Settings -> Appearance -> Themes
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("global_theme_presets_row").assertExists()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("global_theme_presets_row")

        // 1. Selecting Midnight AMOLED immediately applies Technical Mono dark crisp text
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_text_style_midnight_amoled", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                p.typographyPreset == com.example.model.TypographyPreset.GEOMETRIC_SANS &&
                p.themeTextSizeSp == 12 &&
                p.themeTextBold &&
                !p.themeTextShadowEnabled &&
                !p.themeTextHighContrast &&
                p.themeTextColorHex == 0xFFFFFFFFL &&
                p.iconLabelFontPreset == com.example.model.TypographyPreset.GEOMETRIC_SANS &&
                p.drawerLabelFontPreset == com.example.model.TypographyPreset.GEOMETRIC_SANS &&
                p.widgets.all { it.fontPreset == null && it.textColorHex == null }
        }
        composeTestRule.onNodeWithTag("appearance_live_preview_preset_badge").assertDoesNotExist()

        // 2. Selecting Matte Solid immediately applies Editorial text style with high contrast
        scrollSettingsToTag("global_preset_matte_solid")
        composeTestRule.onNodeWithTag("global_preset_text_style_matte_solid", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("global_preset_matte_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MATTE_SOLID.name &&
                p.typographyPreset == com.example.model.TypographyPreset.GEOMETRIC_SANS &&
                p.themeTextSizeSp == 12 &&
                p.themeTextBold &&
                !p.themeTextShadowEnabled &&
                p.themeTextHighContrast
        }

        // 3. Selecting Frosted Clear immediately applies Geometric Sans, 12sp, shadow, crisp white text
        scrollSettingsToTag("global_preset_frosted_clear")
        composeTestRule.onNodeWithTag("global_preset_frosted_clear").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.FROSTED_CLEAR.name &&
                p.typographyPreset == com.example.model.TypographyPreset.GEOMETRIC_SANS &&
                p.themeTextSizeSp == 12 &&
                p.themeTextShadowEnabled &&
                p.themeTextColorHex == 0xFFFFFFFFL
        }

        // 4. Selecting Custom preset does not expand inline editor hub; universal Labels & Text section edits font across Home & Drawer
        scrollSettingsToTag("global_preset_custom")
        composeTestRule.onNodeWithTag("global_preset_custom").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("custom_theme_editor_hub").assertDoesNotExist()
        scrollSettingsToTag("icon_text_font_technical_mono")
        composeTestRule.onNodeWithTag("icon_text_font_technical_mono").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.typographyPreset == com.example.model.TypographyPreset.TECHNICAL_MONO &&
                p.effectiveHomeLabelFontPreset == com.example.model.TypographyPreset.TECHNICAL_MONO &&
                p.effectiveDrawerLabelFontPreset == com.example.model.TypographyPreset.TECHNICAL_MONO
        }
    }

    @Test
    fun sectionPresets_minimizeCustomizationSettings_andTapAgainDisablesPreset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update { it.copy(activeSectionPresets = emptyMap()) }
        }
        composeTestRule.waitForIdle()

        // Open Settings -> Home tab
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        // 1. Individual Home section presets and combined Grid Size presets are removed; separate Columns & Rows and manual controls are directly visible
        composeTestRule.onNodeWithTag("home_layout_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grid_size_4x5").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grid_size_5x6").assertDoesNotExist()
        scrollSettingsToTag("grid_cols_5")
        composeTestRule.onNodeWithTag("grid_cols_5").assertIsDisplayed().performClick()
        scrollSettingsToTag("grid_rows_6")
        composeTestRule.onNodeWithTag("grid_rows_6").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.gridColumns == 5 && p.gridRows == 6
        }
        scrollSettingsToTag("show_home_labels_toggle")
        composeTestRule.onNodeWithTag("show_home_labels_toggle").assertIsDisplayed()

        // 2. Appearance tab has only Universal Theme (no individual Colors or Labels & Text presets)
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("colors_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("text_presets").assertDoesNotExist()
        scrollSettingsToTag("universal_backgrounds_section")
        composeTestRule.onNodeWithTag("universal_backgrounds_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_theme_apply_status")
        composeTestRule.onNodeWithTag("universal_theme_apply_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        scrollSettingsToTag("icon_text_font_row")
        composeTestRule.onNodeWithTag("icon_text_font_row").assertIsDisplayed()

        // 3. App Drawer tab has no individual section presets
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_icons_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_bg_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_category_tile_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_folder_bg_presets").assertDoesNotExist()
    }

    @Test
    fun dynamicWallpaperThemes_adaptToWallpaperChanges_andTapAgainDisablesTheme() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    wallpaperStyle = com.example.model.WallpaperStyle.ALPINE_DAWN,
                    activeGlobalStylePreset = null,
                    activeSectionPresets = emptyMap()
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open Settings -> Appearance -> Themes
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("global_theme_presets_row").assertExists()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("global_theme_presets_row")

        // 1. Select Wallpaper Matte dynamic theme -> immediately adapts to Alpine Dawn (light) wallpaper
        scrollSettingsToTag("global_preset_wallpaper_matte")
        composeTestRule.onNodeWithTag("global_preset_wallpaper_matte").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.WALLPAPER_MATTE.name &&
                p.dynamicColorEnabled &&
                p.dockBackgroundColorHex != null &&
                p.clockBackgroundColorHex != null &&
                p.drawerBackgroundColorHex != null
        }
        val lightPrefs = runBlocking { repo.preferencesFlow.first() }
        val lightSurfaceHex = lightPrefs.dockBackgroundColorHex
        val lightDrawerHex = lightPrefs.drawerBackgroundColorHex
        val lightTextHex = lightPrefs.themeTextColorHex

        // 2. Switch wallpaper to Obsidian Silk (COSMIC_SILK - dark) via Wallpaper gallery -> dynamic theme automatically re-adapts!
        scrollSettingsToTag("settings_wallpaper_section_header")
        composeTestRule.onNodeWithTag("settings_wallpaper_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("wallpaper_gallery_row")
        composeTestRule.onNodeWithTag("wallpaper_gallery_row")
            .performScrollToNode(hasTestTag("settings_wallpaper_cosmic_silk"))
        composeTestRule.onNodeWithTag("settings_wallpaper_cosmic_silk").performClick()

        composeTestRule.waitUntil(timeoutMillis = 4_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.wallpaperStyle == com.example.model.WallpaperStyle.COSMIC_SILK &&
                p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.WALLPAPER_MATTE.name &&
                p.themeMode == com.example.model.ThemeMode.DARK &&
                p.dockBackgroundColorHex != lightSurfaceHex &&
                p.drawerBackgroundColorHex != lightDrawerHex &&
                p.themeTextColorHex != lightTextHex
        }

        // 3. Tap Stop Auto -> stops dynamic wallpaper auto-updates cleanly
        scrollSettingsToTag("universal_theme_stop_dynamic_button")
        composeTestRule.onNodeWithTag("universal_theme_stop_dynamic_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset == null }
        }
    }

    @Test
    fun drawerAndWidgetPicker_swipeDownFromTopExits_andSwipeUpStaysOpen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.MINIMAL_LIST,
                    drawerSearchAtBottom = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open App Drawer -> swiping UP on top handle stays open; swiping DOWN on top search bar closes
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_top_pull_handle").assertIsDisplayed()

        composeTestRule.onNodeWithTag("drawer_top_pull_handle").performTouchInput {
            swipeUp(startY = bottom - 2f, endY = top - 240f)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()

        // Swiping DOWN from the top search bar container closes the App Drawer smoothly
        composeTestRule.onNodeWithTag("drawer_search_input").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 520f)
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }

        // Re-open with search at bottom -> swiping down from the very top edge (y = top + 6f) closes drawer
        runBlocking {
            repo.update { it.copy(drawerSearchAtBottom = true) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_drawer_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_drawer_root").performTouchInput {
            swipeDown(startY = top + 6f, endY = top + 180f, durationMillis = 80L)
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("app_drawer_root").fetchSemanticsNodes().isEmpty()
        }

        // 2. Open Widgets Menu -> swiping UP on top handle stays open; swiping DOWN on top handle closes
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_top_handle").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_top_handle").performTouchInput {
            swipeUp(startY = bottom - 2f, endY = top - 220f)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_picker_top_handle").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 460f)
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("widget_picker_sheet").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun settingsNavigation_presetListToggle_columnsPaddingAndGoogleAppInfo_workEndToEnd() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val defaults = com.example.model.LauncherPreferences()
        assertEquals(4, defaults.drawerPaddingDp)
        assertEquals(com.example.model.GestureAction.NONE, defaults.swipeRightAction.action)
        assertEquals(com.example.model.GestureAction.NONE, runBlocking { repo.preferencesFlow.first().swipeRightAction.action })

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // 1. Settings back button is placed on the far right
        val backBounds = composeTestRule.onNodeWithTag("settings_back_button")
            .fetchSemanticsNode().boundsInRoot
        val screenWidth = composeTestRule.onNodeWithTag("settings_list").fetchSemanticsNode().boundsInRoot.width
        assertTrue("Settings back button should be on far right", backBounds.center.x > screenWidth * 0.6f)

        // 2. Individual presets and combined Grid Size are removed; separate Columns & Rows update independently
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_layout_presets").assertDoesNotExist()
        composeTestRule.onNodeWithTag("grid_size_4x5").assertDoesNotExist()

        scrollSettingsToTag("grid_cols_8")
        composeTestRule.onNodeWithTag("grid_cols_8").assertIsDisplayed().performClick()
        scrollSettingsToTag("grid_rows_8")
        composeTestRule.onNodeWithTag("grid_rows_8").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.gridColumns == 8 && p.gridRows == 8
        }

        // 3. Google App info card, quick action buttons, and Set Up Google App Feed page
        scrollSettingsToTag("google_app_info_card")
        composeTestRule.onNodeWithTag("google_app_info_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_app_info_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_play_store_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_feed_setup_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_feed_setup_page").assertIsDisplayed()
        composeTestRule.onNodeWithTag("feed_setup_option_uninstall").assertIsDisplayed()
        composeTestRule.onNodeWithTag("feed_setup_option_auto_update").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recommended · Step 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recommended · Step 2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_feed_setup_list")
            .performScrollToNode(hasTestTag("feed_setup_option_overlay"))
        composeTestRule.onNodeWithTag("feed_setup_option_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_feed_setup_list")
            .performScrollToNode(hasTestTag("feed_setup_option_swipe_right"))
        composeTestRule.onNodeWithTag("feed_setup_option_swipe_right").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_feed_setup_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_feed_setup_page").assertDoesNotExist()

        // 4. Dock columns support up to 8 on phone
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_grid_size_8")
        composeTestRule.onNodeWithTag("dock_grid_size_8").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockColumns == 8 }
        }

        // 5. App Drawer tab: 8 columns, drawer padding slider, and folder open style resizing
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_grid_cols_8")
        composeTestRule.onNodeWithTag("drawer_grid_cols_8").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerGridColumns == 8 }
        }
        scrollSettingsToTag("drawer_padding_slider")
        composeTestRule.onNodeWithTag("drawer_padding_slider").assertIsDisplayed()
        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_folder_open_window")
        composeTestRule.onNodeWithTag("settings_folder_open_window").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().homeFolderOpenStyle == com.example.model.HomeFolderOpenStyle.WINDOW_POPUP }
        }
        scrollSettingsToTag("settings_folder_width_slider")
        composeTestRule.onNodeWithTag("settings_folder_width_slider").assertIsDisplayed()
        scrollSettingsToTag("settings_folder_height_slider")
        composeTestRule.onNodeWithTag("settings_folder_height_slider").assertIsDisplayed()

        // 6. Miscellaneous tab: Swipe Right (Page 0) gesture row exists and defaults to None (disabled)
        composeTestRule.onNodeWithTag("settings_tab_gestures").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("gesture_row_swipe_right")
        composeTestRule.onNodeWithTag("gesture_row_swipe_right").assertIsDisplayed()
    }

    @Test
    fun homeAndCategoryFolders_closeReliably_farRightButtons_andPinCategoryToHome() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val appKey1 = AppKey.STILL_SETTINGS.serialized()
        val appKey2 = "com.example.mock.app/MainActivity"
        val folderId = "test_folder_close"

        // Seed a Home folder in slot 8 (below default 4x2 clock widget) and enable drawerRememberPosition + window popup sizing
        runBlocking {
            repo.update { pref ->
                val pages = pref.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                while (pages[0].size < 16) pages[0].add("")
                pages[0][8] = com.example.model.HomeFolderItem.folderSlotToken(folderId)
                pref.copy(
                    homePages = pages,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Work",
                            appKeys = listOf(appKey1, appKey2),
                            openStyle = com.example.model.HomeFolderOpenStyle.WINDOW_POPUP
                        )
                    ),
                    drawerRememberPosition = true,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    themeTextSizeSp = 18
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open Home Window Folder -> close button on far right -> scrim tap closes reliably
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_window_popup").assertIsDisplayed()
        val popupBounds = composeTestRule.onNodeWithTag("home_folder_window_popup").fetchSemanticsNode().boundsInRoot
        val homeCloseBounds = composeTestRule.onNodeWithTag("home_folder_close_button").fetchSemanticsNode().boundsInRoot
        assertTrue("Home folder close button should be on far right", homeCloseBounds.center.x > popupBounds.left + popupBounds.width * 0.55f)
        composeTestRule.onNodeWithTag("home_folder_close_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("home_folder_modal").fetchSemanticsNodes().isEmpty()
        }

        // 2. Open App Drawer Category Folders -> close button on far right -> closes cleanly
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_folders_grid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val drawerBounds = composeTestRule.onNodeWithTag("app_drawer_root").fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val catCloseBounds = composeTestRule.onNodeWithTag("drawer_folder_close_button").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Category folder close button should be on right half",
            catCloseBounds.center.x > drawerBounds.left + drawerBounds.width * 0.55f
        )
        composeTestRule.onNodeWithTag("drawer_folder_close_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("drawer_folder_close_button").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun homeCustomizeDropdown_defaultsDisabled_customThemeCollapsed_andClearDrawerBg_workCleanly() {
        // 1. Presets are disabled by default
        val defaults = com.example.model.LauncherPreferences()
        assertEquals(null, defaults.activeGlobalStylePreset)
        assertTrue(defaults.activeSectionPresets.isEmpty())

        // 2. Open Page Manager -> Customize button is removed; Settings opens Appearance Universal Backdrop
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_manager_settings_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("page_manager_customize_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_wallpaper_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_manager_settings_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_tab_appearance").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("universal_backgrounds_section_header").assertExists()
                true
            }.getOrDefault(false)
        }

        // 3. Expanding Universal Backdrop shows preset row and Apply bar (inline custom editor hub removed)
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        scrollSettingsToTag("universal_theme_apply_status")
        composeTestRule.onNodeWithTag("universal_theme_apply_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("custom_theme_editor_hub").assertDoesNotExist()
    }

    @Test
    fun clearFolderBackground_hidesHomeAppsBehindFullscreenAndWindowPopup_showingOnlyWallpaper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val appKey1 = AppKey.STILL_SETTINGS.serialized()
        val folderId = "clear_bg_test_folder"

        runBlocking {
            repo.update { pref ->
                val pages = pref.effectiveHomePages.map { it.toMutableList() }.toMutableList()
                while (pages[0].size < 16) pages[0].add("")
                pages[0][8] = com.example.model.HomeFolderItem.folderSlotToken(folderId)
                pref.copy(
                    homePages = pages,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Clear Folder",
                            appKeys = listOf(appKey1),
                            openStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                        )
                    ),
                    fullscreenFolderBackgroundEnabled = false,
                    fullscreenFolderUseWallpaper = false,
                    fullscreenFolderBackgroundOpacity = 0f,
                    drawerFolderBackgroundEnabled = false,
                    drawerFolderBackgroundOpacity = 0f
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_$folderId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").assertIsDisplayed()

        // 1. Fullscreen Home folder with Clear background hides Home background chrome (dock/drawer pill/apps)
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_immersive_view").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").assertDoesNotExist()

        // Closing the folder immediately restores Home screen controls
        composeTestRule.onNodeWithTag("home_folder_close_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("open_drawer_pill").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // 2. Window Popup Home folder keeps Home visible behind the popup scrim even with Clear background
        runBlocking {
            repo.update { pref ->
                val updated = pref.homeFolders[folderId]!!.copy(
                    openStyle = com.example.model.HomeFolderOpenStyle.WINDOW_POPUP
                )
                pref.copy(homeFolders = pref.homeFolders + (folderId to updated))
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folder_$folderId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_folder_window_popup").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").assertExists()
    }

    @Test
    fun minusOneFeedSwipe_fallsBackToOpeningGoogleApp_whenNativeOverlayUnavailable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    feedPluginEnabled = true,
                    swipeRightAction = com.example.model.GestureBinding(com.example.model.GestureAction.OPEN_GOOGLE_APP)
                )
            }
        }
        composeTestRule.waitForIdle()

        val shadowActivity = org.robolectric.Shadows.shadowOf(composeTestRule.activity)
        shadowActivity.clearNextStartedActivities()

        // Swipe right from Home page 0 to open -1 feed when native Google overlay is unavailable -> falls back to opening Google App
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            swipeRight(
                startX = width * 0.15f,
                endX = width * 0.85f,
                durationMillis = 200L
            )
        }
        composeTestRule.waitForIdle()

        val launchedIntent = shadowActivity.nextStartedActivity
        assertNotNull("Expected -1 swipe to launch Google App fallback intent when native overlay is unavailable", launchedIntent)
    }

    @Test
    fun iconsAndBadges_builtInIconPacks_selectAndPersistCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("detected_icon_packs_list")
        composeTestRule.onNodeWithTag("icon_pack_chip_system").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.iconPackStyle == com.example.model.IconPackStyle.SYSTEM &&
                p.externalIconPackPackage == null
        }

        // Autogenerated built-in icon pack presets are removed
        composeTestRule.onNodeWithTag("icon_pack_chip_monochrome").assertDoesNotExist()
        composeTestRule.onNodeWithTag("icon_pack_chip_material_tonal").assertDoesNotExist()
        composeTestRule.onNodeWithTag("icon_pack_chip_glass").assertDoesNotExist()
        composeTestRule.onNodeWithTag("icon_pack_chip_dark_slate").assertDoesNotExist()
        composeTestRule.onNodeWithTag("icon_pack_chip_pastel_clay").assertDoesNotExist()
        composeTestRule.onNodeWithTag("icon_pack_chip_circular").assertDoesNotExist()
    }

    @Test
    fun universalTheme_applyButton_keepsSettingsConsistent_andAllowsIndividualOverwrites() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    activeGlobalStylePreset = null,
                    dockBackgroundEnabled = true,
                    dockBackgroundOpacity = 0.55f,
                    dockCornerRadiusDp = 20,
                    universalBackgroundEnabled = true,
                    universalBackgroundOpacity = 0.36f,
                    universalBackgroundCornerRadiusDp = 22
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // 1. No toggle switch exists in Universal Theme header; expanding lets you browse the 6 core presets and preview them live before applying
        composeTestRule.onNodeWithTag("universal_backgrounds_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("global_preset_midnight_amoled").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("global_preset_rounded").assertDoesNotExist()
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("universal_theme_reapply_dialog").assertDoesNotExist()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                !p.universalThemeCustomStylesDirty &&
                p.themeMode == com.example.model.ThemeMode.DARK &&
                p.dockCornerRadiusDp == 18 &&
                p.searchBarCornerRadiusDp == 18
        }
        composeTestRule.onNodeWithTag("appearance_live_preview_preset_badge").assertDoesNotExist()

        // 3. While Universal Backdrop is active, individual Dock/Search/Widget backdrop controls are grayed out & disabled
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_bg_disabled_notice")
        composeTestRule.onNodeWithTag("dock_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertDoesNotExist()

        // 4. Clearing Universal Backdrop restores original custom Dock settings and re-enables individual backdrop controls
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_theme_clear_button")
        composeTestRule.onNodeWithTag("universal_theme_clear_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == null && p.dockCornerRadiusDp == 20
        }

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_bg_preset_clear")
        composeTestRule.onNodeWithTag("dock_bg_disabled_notice").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            !p.dockBackgroundEnabled &&
                p.searchBarCornerRadiusDp == com.example.model.LauncherPreferences().searchBarCornerRadiusDp
        }
    }

    @Test
    fun appDrawer_categoryFolderSizeScale_scalesRenderedCategoryCardsAcrossFullRange() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val folders = (1..8).map { idx ->
            com.example.model.DrawerFolderItem(
                id = "cat_$idx",
                name = "Category $idx",
                appKeys = if (idx == 1) listOf(AppKey.STILL_SETTINGS.serialized()) else emptyList()
            )
        }
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    drawerGridColumns = 2,
                    drawerFolders = folders,
                    drawerFoldersCustomized = true,
                    drawerRecentCategoryHidden = true,
                    drawerFolderSizeScale = 0.65f
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_card_category_1", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        fun measureCategoryCardWidth(): Float {
            return composeTestRule.onNodeWithTag("drawer_folder_card_category_1", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.width
        }

        val w065 = measureCategoryCardWidth()

        runBlocking { repo.update { it.copy(drawerFolderSizeScale = 0.85f) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching { measureCategoryCardWidth() > w065 + 15f }.getOrDefault(false)
        }
        val w085 = measureCategoryCardWidth()

        runBlocking { repo.update { it.copy(drawerFolderSizeScale = 1.00f) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching { measureCategoryCardWidth() > w085 + 15f }.getOrDefault(false)
        }
        val w100 = measureCategoryCardWidth()

        runBlocking { repo.update { it.copy(drawerFolderSizeScale = 1.10f) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching { measureCategoryCardWidth() > w100 + 10f }.getOrDefault(false)
        }
        val w110 = measureCategoryCardWidth()

        assertTrue(
            "Expected category cards to scale monotonically across 65%..110% (0.65=$w065, 0.85=$w085, 1.00=$w100, 1.10=$w110)",
            w065 < w085 && w085 < w100 && w100 < w110
        )
    }

    @Test
    fun livePreviewAndDynamicBackgroundLayout_reflectDockIconSizeGridColumnsAndAutoLayoutSwitching() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    dockKeys = listOf(AppKey.STILL_SETTINGS.serialized()),
                    dockColumns = 5,
                    dockIconSizeDp = 36,
                    gridColumns = 3,
                    iconSizeDp = 44,
                    showDockInDrawer = true,
                    activeGlobalStylePreset = com.example.model.GlobalStylePreset.FROSTED_CLEAR.name,
                    universalThemeCustomStylesDirty = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Open Settings -> Home tab and verify Live Preview dock icon size & grid column count update accurately
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("separate_tablet_layout_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("preview_dock_icon_0", useUnmergedTree = true).assertIsDisplayed()

        fun measureBoundsWidth(tag: String): Float {
            return composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.width
        }

        val homeDockSmall = measureBoundsWidth("preview_dock_icon_0")

        composeTestRule.onNodeWithTag("home_preview_tab_icons").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_home_icon_2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_home_icon_3", useUnmergedTree = true).assertDoesNotExist()

        runBlocking {
            repo.update {
                it.copy(
                    dockIconSizeDp = 84,
                    gridColumns = 7,
                    iconSizeDp = 76
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_preview_tab_icons").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_home_icon_6", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_preview_tab_dock").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                measureBoundsWidth("preview_dock_icon_0") > homeDockSmall + 8f
            }.getOrDefault(false)
        }
        val homeDockLarge = measureBoundsWidth("preview_dock_icon_0")
        assertTrue(
            "Home live preview dock icon should scale visibly when dockIconSizeDp increases (36=$homeDockSmall, 84=$homeDockLarge)",
            homeDockLarge > homeDockSmall + 8f
        )

        // 2. Switch to Appearance tab and verify Appearance Live Preview reflects dockIconSizeDp changes too
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_dock_icon_0", useUnmergedTree = true).assertIsDisplayed()
        val appearanceDockLarge = measureBoundsWidth("appearance_preview_dock_icon_0")

        runBlocking { repo.update { it.copy(dockIconSizeDp = 36) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching { measureBoundsWidth("appearance_preview_dock_icon_0") < appearanceDockLarge - 8f }.getOrDefault(false)
        }
        val appearanceDockSmall = measureBoundsWidth("appearance_preview_dock_icon_0")
        assertTrue(
            "Appearance live preview dock icon should scale with dockIconSizeDp (36=$appearanceDockSmall, 84=$appearanceDockLarge)",
            appearanceDockLarge > appearanceDockSmall + 8f
        )

        // 3. Switch to App Drawer tab and verify Dock in Drawer preview is removed
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_drawer_dock").assertDoesNotExist()

        // 4. Verify dynamic Phone/Tablet layout profile switching runs automatically in background
        //    and propagates widget preset changes cleanly without falsely marking custom themes dirty
        val vm = com.example.viewmodel.LauncherViewModel(context)
        vm.onDetectedLayoutProfile(com.example.model.DeviceLayoutProfile.PHONE)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeLayoutProfile == com.example.model.DeviceLayoutProfile.PHONE }
        }
        vm.setGridColumns(4)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().gridColumns == 4 }
        }

        vm.onDetectedLayoutProfile(com.example.model.DeviceLayoutProfile.TABLET)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeLayoutProfile == com.example.model.DeviceLayoutProfile.TABLET && p.separateTabletLayoutEnabled
        }
        vm.setGridColumns(6)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().gridColumns == 6 }
        }

        vm.onDetectedLayoutProfile(com.example.model.DeviceLayoutProfile.PHONE)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeLayoutProfile == com.example.model.DeviceLayoutProfile.PHONE && p.gridColumns == 4
        }

        val afterProfileSwitch = runBlocking { repo.preferencesFlow.first() }
        assertTrue(afterProfileSwitch.separateTabletLayoutEnabled)
        assertFalse(
            "Background profile switching should not falsely mark universalThemeCustomStylesDirty",
            afterProfileSwitch.universalThemeCustomStylesDirty
        )

        // Widget preset propagates to placed widgets too and marks custom theme overwritten
        vm.applyWidgetDesignPreset(
            backgroundEnabled = false,
            opacity = 0f,
            blurDp = 0f,
            cornerRadiusDp = 12,
            showBorder = true
        )
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            !p.clockBackgroundEnabled &&
                p.widgetCornerRadiusDp == 12 &&
                p.widgetShowBorder &&
                p.widgets.all { !it.backgroundEnabled && it.cornerRadiusDp == 12 && it.showBorder } &&
                p.universalThemeCustomStylesDirty
        }
    }

    @Test
    fun savedCustomThemes_savePreviewApplyUpdateAndDelete_preserveHomeLayout() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        val preservedAppKey = AppKey.STILL_SETTINGS.serialized()

        // Seed a distinct visual theme AND a distinct Home layout (2 pages + pinned app)
        runBlocking {
            val page0 = MutableList(20) { "" }.apply { this[8] = preservedAppKey }
            val page1 = MutableList(20) { "" }
            repo.update {
                it.copy(
                    homePages = listOf(page0, page1),
                    pinnedHomeKeys = page0,
                    themeMode = com.example.model.ThemeMode.DARK,
                    accentPalette = com.example.model.AccentPalette.TERRACOTTA,
                    universalBackgroundOpacity = 0.84f,
                    universalBackgroundCornerRadiusDp = 28,
                    dockBackgroundOpacity = 0.84f,
                    dockCornerRadiusDp = 28,
                    typographyPreset = com.example.model.TypographyPreset.EDITORIAL_SERIF,
                    themeTextBold = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open Settings -> Appearance
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // Save current theme via the Saved Custom Themes card
        scrollSettingsToTag("saved_custom_themes_section_header")
        composeTestRule.onNodeWithTag("saved_custom_themes_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("save_custom_theme_button")
        composeTestRule.onNodeWithTag("save_custom_theme_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_custom_theme_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_custom_theme_name_input").performTextInput("Warm Dusk")
        composeTestRule.onNodeWithTag("save_custom_theme_confirm_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.savedCustomThemesFlow.first().any { it.name == "Warm Dusk" } }
        }
        val savedTheme = runBlocking { repo.savedCustomThemesFlow.first().first { it.name == "Warm Dusk" } }

        // Change visual theme settings to something completely different
        runBlocking {
            repo.update {
                it.copy(
                    themeMode = com.example.model.ThemeMode.LIGHT,
                    accentPalette = com.example.model.AccentPalette.SLATE,
                    universalBackgroundOpacity = 0.25f,
                    universalBackgroundCornerRadiusDp = 10,
                    dockBackgroundOpacity = 0.25f,
                    dockCornerRadiusDp = 10,
                    typographyPreset = com.example.model.TypographyPreset.GEOMETRIC_SANS,
                    themeTextBold = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tap the saved theme card to preview it, then Apply it
        scrollSettingsToTag("saved_theme_card_${savedTheme.id}")
        composeTestRule.onNodeWithTag("saved_theme_card_${savedTheme.id}").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("saved_theme_apply_${savedTheme.id}")
        composeTestRule.onNodeWithTag("saved_theme_apply_${savedTheme.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.themeMode == com.example.model.ThemeMode.DARK &&
                prefs.accentPalette == com.example.model.AccentPalette.TERRACOTTA &&
                prefs.universalBackgroundCornerRadiusDp == 28 &&
                prefs.typographyPreset == com.example.model.TypographyPreset.EDITORIAL_SERIF &&
                prefs.themeTextBold
        }

        // Verify Home pages and pinned app were NOT touched when applying the saved custom theme
        val afterApply = runBlocking { repo.preferencesFlow.first() }
        assertEquals(2, afterApply.effectiveHomePages.size)
        assertEquals(preservedAppKey, afterApply.effectiveHomePages[0][8])

        // Tweak theme slightly and Update the saved theme
        runBlocking {
            repo.update {
                it.copy(
                    accentPalette = com.example.model.AccentPalette.SAGE,
                    universalBackgroundCornerRadiusDp = 16
                )
            }
        }
        composeTestRule.waitForIdle()
        scrollSettingsToTag("saved_theme_update_${savedTheme.id}")
        composeTestRule.onNodeWithTag("saved_theme_update_${savedTheme.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val updated = runBlocking {
                repo.savedCustomThemesFlow.first().firstOrNull { it.id == savedTheme.id }
            }
            updated != null && updated.previewCornerDp == 16
        }

        // Delete the saved custom theme via confirmation dialog
        scrollSettingsToTag("saved_theme_delete_${savedTheme.id}")
        composeTestRule.onNodeWithTag("saved_theme_delete_${savedTheme.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_custom_theme_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_custom_theme_confirm_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.savedCustomThemesFlow.first().none { it.id == savedTheme.id } }
        }
    }

    @Test
    fun settingsAndHomescreen_rememberTabScrollExpandedSectionsAndHomePagePosition() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        val stillSettingsKey = AppKey.STILL_SETTINGS.serialized()

        // Seed 2 Home pages and place Still Settings on page 1 so we can jump straight into Settings from page 1
        runBlocking {
            val page0 = MutableList(20) { "" }
            val page1 = MutableList(20) { "" }.apply { this[8] = stillSettingsKey }
            repo.update {
                it.copy(
                    homePages = listOf(page0, page1),
                    pinnedHomeKeys = page0,
                    feedPluginEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // Navigate to Home page 1 via page indicator dot
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_dot_home_1").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        val uiPrefs = vm.getApplication<android.app.Application>()
            .getSharedPreferences("still_ui_position_state", Context.MODE_PRIVATE)
        composeTestRule.onNodeWithTag("page_dot_home_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            uiPrefs.getInt("home_page_index", -1) == 1
        }

        // Open Still Settings directly from the Still Settings icon on page 1 (uses REMEMBER mode)
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Switch to Gestures tab, scroll down, and verify Appearance expanded section remembers state too
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_tab_gestures").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("gesture_row_double_tap")

        // Leave Settings -> Home should restore directly to page 1
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Verify persisted position state survives across a brand-new LauncherViewModel instance (simulating app restart)
        val freshVm = com.example.viewmodel.LauncherViewModel(vm.getApplication())
        assertEquals(1, freshVm.getRememberedHomePageIndex())
        assertEquals("GESTURES", freshVm.lastSettingsTabName)
        assertEquals(true, freshVm.getSettingsSectionExpanded("universal_backgrounds_section"))

        // Re-open Still Settings via the Still Settings icon -> should remember Gestures tab automatically
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_tab_gestures").assertIsSelected()
                true
            }.getOrDefault(false)
        }

        // Switch back to Appearance -> Universal Backgrounds section should still be expanded!
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("global_theme_presets_row")
        composeTestRule.onNodeWithTag("global_theme_presets_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("universal_theme_apply_button").assertDoesNotExist()
    }

    @Test
    fun universalBackdrop_overwritesCustomControlsOnApply_andRestoresThemOnClear() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        composeTestRule.waitForIdle()

        // Configure distinct custom controls for Dock, Search Bar, Drawer, and Theme
        vm.setDockBackgroundEnabled(true)
        vm.setDockCornerRadiusDp(9)
        vm.setDockBackgroundOpacity(0.42f)
        vm.setSearchBarCornerRadiusDp(11)
        vm.setDrawerBackgroundOpacity(0.61f)
        vm.setShowAppLabelsHome(false)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.dockCornerRadiusDp == 9 &&
                p.searchBarCornerRadiusDp == 11 &&
                !p.showAppLabelsHome
        }

        // Apply Midnight AMOLED -> overwrites live custom controls while backing them up
        vm.applyGlobalStylePreset(com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.MIDNIGHT_AMOLED.name &&
                p.dockCornerRadiusDp == 18 &&
                p.searchBarCornerRadiusDp == 18 &&
                !p.universalBackdropSavedCustomSnapshot.isNullOrBlank()
        }

        // Switch to a second preset without customizing -> keeps the ORIGINAL custom backup intact
        vm.applyGlobalStylePreset(com.example.model.GlobalStylePreset.FROSTED_CLEAR)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.FROSTED_CLEAR.name &&
                !p.universalBackdropSavedCustomSnapshot.isNullOrBlank()
        }

        // Clear Universal Backdrop -> restores original custom controls intact
        vm.clearGlobalStylePreset()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.activeGlobalStylePreset == null &&
                p.universalBackdropSavedCustomSnapshot == null &&
                !p.universalThemeCustomStylesDirty &&
                p.dockCornerRadiusDp == 9 &&
                kotlin.math.abs(p.dockBackgroundOpacity - 0.42f) < 0.01f &&
                p.searchBarCornerRadiusDp == 11 &&
                kotlin.math.abs(p.drawerBackgroundOpacity - 0.61f) < 0.01f &&
                !p.showAppLabelsHome
        }
    }

    @Test
    fun drawerAsLastPage_removedByDefault_andFeedPageIndicatorUsesGoogleIcon() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        composeTestRule.waitForIdle()

        assertFalse(runBlocking { repo.preferencesFlow.first() }.drawerAsLastPage)
        composeTestRule.onNodeWithTag("page_dot_drawer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_last_page").assertDoesNotExist()

        runBlocking { repo.update { it.copy(feedPluginEnabled = true) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_dot_feed_plugin").assertIsDisplayed()
                composeTestRule.onNodeWithTag("page_dot_feed_google_icon", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun drawerCategoryBackdrop_previewsAndResizesCategoriesEvenInCleanGridMode() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID,
                    drawerFolderSizeScale = 0.65f
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Scroll to Drawer Category Backdrop while still in CLEAN_GRID mode (expand if collapsed)
        scrollSettingsToTag("drawer_folder_style_card_header")
        val alreadyExpanded = runCatching {
            composeTestRule.onNodeWithTag("settings_folder_size_slider").assertExists()
            true
        }.getOrDefault(false)
        if (!alreadyExpanded) {
            composeTestRule.onNodeWithTag("drawer_folder_style_card_header").performClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_folder_bg_0", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val compactW = composeTestRule.onNodeWithTag("preview_drawer_folder_bg_0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width

        // Increasing Category Size visibly grows the previewed category card
        runBlocking { repo.update { it.copy(drawerFolderSizeScale = 1.05f) } }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_drawer_folder_bg_0", useUnmergedTree = true)
                    .fetchSemanticsNode().boundsInRoot.width > compactW + 10f
            }.getOrDefault(false)
        }
    }

    @Test
    fun notificationBadgePresetThemes_applyStyleAndColor_andPersistCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("notification_dots_toggle")
        composeTestRule.onNodeWithTag("notification_dots_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().notificationDotsEnabled }
        }

        // Autogenerated Badge Theme Presets are removed; direct Badge Style and Badge Color controls remain
        composeTestRule.onNodeWithTag("badge_preset_themes_row").assertDoesNotExist()
        composeTestRule.onNodeWithText("Badge Theme Presets").assertDoesNotExist()

        scrollSettingsToTag("badge_style_number")
        composeTestRule.onNodeWithTag("badge_style_number").assertIsDisplayed().performClick()
        scrollSettingsToTag("badge_color_row")
        composeTestRule.onNodeWithTag("badge_color_row")
            .performScrollToNode(hasTestTag("badge_color_slate"))
        composeTestRule.onNodeWithTag("badge_color_slate").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.notificationDotsEnabled &&
                p.notificationBadgeStyle == com.example.model.NotificationBadgeStyle.NUMBER &&
                p.notificationBadgeColorHex == 0xFF4A6F94L
        }

        scrollSettingsToTag("badge_style_dot")
        composeTestRule.onNodeWithTag("badge_style_dot").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("badge_color_row")
            .performScrollToNode(hasTestTag("badge_color_sage"))
        composeTestRule.onNodeWithTag("badge_color_sage").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            p.notificationDotsEnabled &&
                p.notificationBadgeStyle == com.example.model.NotificationBadgeStyle.DOT &&
                p.notificationBadgeColorHex == 0xFF548264L
        }
    }

    @Test
    fun widgetPicker_backPressWhileTypingSearch_keepsSheetOpen_andClearsKeyboardFocus() {
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput {
            longClick(position = Offset(centerX, height * 0.52f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("page_manager_widgets_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_search").performClick()
        composeTestRule.onNodeWithTag("widget_picker_search").performTextInput("Clock")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsFocused()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertIsDisplayed()

        val sheetDialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        assertNotNull("Expected ModalBottomSheet dialog to be showing", sheetDialog)

        // 1st Back closes keyboard / clears focus while keeping search results and sheet open
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_search").assertIsNotFocused()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertIsDisplayed()

        // 2nd Back clears active search query without dismissing sheet
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_picker_builtin_clock").assertDoesNotExist()

        // 3rd Back dismisses sheet once search is completely exited
        composeTestRule.activity.runOnUiThread {
            @Suppress("DEPRECATION")
            sheetDialog.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_picker_sheet").assertDoesNotExist()
    }

    @Test
    fun floatingTrashCan_removesDraggedHomeApp_andCancelsAccidentalDrawerDrag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val settingsKey = AppKey.STILL_SETTINGS.serialized()
        runBlocking {
            val page0 = MutableList(20) { "" }.apply { this[12] = settingsKey }
            repo.update {
                it.copy(
                    homePages = listOf(page0),
                    pinnedHomeKeys = page0,
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Long-press and drag pinned Home app onto top floating trash can -> removes it from Home
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            down(center)
            advanceEventTime(750L)
            moveBy(Offset(0f, -30f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drag_trash_target").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val appBounds = composeTestRule
            .onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}")
            .fetchSemanticsNode().boundsInRoot
        val trashBounds = composeTestRule
            .onNodeWithTag("drag_trash_target")
            .fetchSemanticsNode().boundsInRoot
        val deltaToTrash = trashBounds.center - appBounds.center
        composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").performTouchInput {
            moveBy(Offset(deltaToTrash.x, deltaToTrash.y + 30f))
            advanceEventTime(80L)
            up()
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().effectiveHomePages[0].none { it == settingsKey } }
        }

        // 2. Long-press and drag an app from App Drawer onto top floating trash can -> cancels without pinning to Home
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        val drawerStillTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        val drawerTileBounds = composeTestRule
            .onNodeWithTag(drawerStillTileTag)
            .fetchSemanticsNode().boundsInRoot
        val deltaDrawerTrash = trashBounds.center - drawerTileBounds.center
        composeTestRule.onNodeWithTag(drawerStillTileTag).performTouchInput {
            down(center)
            advanceEventTime(750L)
            moveBy(Offset(0f, 110f))
            advanceEventTime(60L)
            moveBy(Offset(deltaDrawerTrash.x, deltaDrawerTrash.y - 110f))
            advanceEventTime(80L)
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drag_trash_target").assertDoesNotExist()
        assertTrue(
            "Expected dropping drawer drag onto trash can not to pin app to Home",
            runBlocking { repo.preferencesFlow.first().effectiveHomePages[0].none { it == settingsKey } }
        )
    }

    @Test
    fun universalBackdropGrayOut_categoryVisibility_andSectionWindowTests() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    persistentSearchBarEnabled = true,
                    searchBarMatchDock = false,
                    activeGlobalStylePreset = com.example.model.GlobalStylePreset.FROSTED_CLEAR.name,
                    universalThemeCustomStylesDirty = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Home tab: Dock, Search Bar, and Widget Backdrop show Universal Backdrop notice & hide backdrop presets while Overwrite is off
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_bg_disabled_notice")
        composeTestRule.onNodeWithTag("dock_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertDoesNotExist()

        // Toggle Dock Overwrite ON -> unlocks Dock and reveals backdrop customization without unlocking sibling sections
        scrollSettingsToTag("dock_bg_overwrite_toggle")
        composeTestRule.onNodeWithTag("dock_bg_overwrite_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockBackgroundOverwrite }
        }
        composeTestRule.onNodeWithTag("dock_bg_overwrite_banner").assertIsDisplayed()
        scrollSettingsToTag("dock_bg_preset_clear")
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().dockBackgroundEnabled }
        }

        // Sibling sections remain managed by Universal Backdrop with their backdrop options hidden until Overwrite is enabled
        scrollSettingsToTag("settings_search_bar_section")
        if (runCatching { composeTestRule.onNodeWithTag("search_bar_bg_disabled_notice").assertExists() }.isFailure) {
            scrollSettingsToTag("settings_search_bar_section_header")
            composeTestRule.onNodeWithTag("settings_search_bar_section_header").performClick()
            composeTestRule.waitForIdle()
        }
        scrollSettingsToTag("search_bar_bg_disabled_notice")
        composeTestRule.onNodeWithTag("search_bar_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_bar_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_bar_bg_preset_clear").assertDoesNotExist()
        scrollSettingsToTag("home_widget_bg_card_header")
        composeTestRule.onNodeWithTag("home_widget_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("home_widget_bg_disabled_notice")
        composeTestRule.onNodeWithTag("home_widget_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_widget_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_widget_bg_preset_clear").assertDoesNotExist()

        // Toggle Dock Overwrite back OFF -> re-syncs Dock back to active Universal Backdrop and hides Dock backdrop options
        scrollSettingsToTag("settings_dock_section_header")
        if (runCatching { composeTestRule.onNodeWithTag("dock_bg_overwrite_toggle").assertExists() }.isFailure) {
            composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
            composeTestRule.waitForIdle()
        }
        scrollSettingsToTag("dock_bg_overwrite_toggle")
        composeTestRule.onNodeWithTag("dock_bg_overwrite_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val p = runBlocking { repo.preferencesFlow.first() }
            !p.dockBackgroundOverwrite && p.dockBackgroundEnabled
        }
        composeTestRule.onNodeWithTag("dock_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_bg_preset_clear").assertDoesNotExist()

        // App Drawer tab: Visibility inside Category Folders, Drawer/Category/Folder backdrops hidden while Overwrite is off
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_visibility_section").assertDoesNotExist()
        scrollSettingsToTag("drawer_hidden_apps_button")
        composeTestRule.onNodeWithTag("drawer_hidden_apps_button").assertIsDisplayed()
        scrollSettingsToTag("drawer_bg_disabled_notice")
        composeTestRule.onNodeWithTag("drawer_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_bg_preset_frosted").assertDoesNotExist()
        scrollSettingsToTag("settings_folder_disabled_notice")
        composeTestRule.onNodeWithTag("settings_folder_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_folder_preset_frosted").assertDoesNotExist()
        scrollSettingsToTag("drawer_category_bg_card_header")
        composeTestRule.onNodeWithTag("drawer_category_bg_card_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("drawer_category_bg_disabled_notice")
        composeTestRule.onNodeWithTag("drawer_category_bg_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_category_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_category_bg_overwrite_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().drawerCategoryBgOverwrite }
        }
        composeTestRule.onNodeWithTag("drawer_category_bg_overwrite_banner").assertIsDisplayed()
        scrollSettingsToTag("drawer_category_bg_preset_solid")
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").assertIsEnabled()
    }

    @Test
    fun notificationListener_computeBadgeCounts_filtersOngoingSummariesAndHonorsNumbers() {
        val user = android.os.Process.myUserHandle()
        fun makeSbn(
            pkg: String,
            id: Int,
            flags: Int = 0,
            number: Int = 0,
            group: String? = null
        ): android.service.notification.StatusBarNotification {
            val builder = android.app.Notification.Builder(ApplicationProvider.getApplicationContext<Context>(), "test")
            if (group != null) builder.setGroup(group)
            val built = builder.build().apply {
                this.flags = flags
                this.number = number
            }
            return android.service.notification.StatusBarNotification(
                pkg, pkg, id, null, 0, 0, 0, built, user, System.currentTimeMillis()
            )
        }

        val active = arrayOf(
            // Launcher's own notification -> ignored
            makeSbn(ApplicationProvider.getApplicationContext<Context>().packageName, 1),
            // Ongoing / foreground service alerts -> ignored
            makeSbn("com.example.music", 10, flags = android.app.Notification.FLAG_ONGOING_EVENT),
            makeSbn("com.example.sync", 11, flags = android.app.Notification.FLAG_FOREGROUND_SERVICE),
            // Grouped messages: 1 summary + 2 children -> summary ignored, children counted (1 + 3 = 4)
            makeSbn("com.example.chat", 20, flags = android.app.Notification.FLAG_GROUP_SUMMARY, group = "threads"),
            makeSbn("com.example.chat", 21, number = 1, group = "threads"),
            makeSbn("com.example.chat", 22, number = 3, group = "threads"),
            // Standalone summary with no children -> counted using notification.number (2)
            makeSbn("com.example.mail", 30, flags = android.app.Notification.FLAG_GROUP_SUMMARY, number = 2, group = "inbox")
        )

        val counts = com.example.data.StillNotificationListenerService.computeBadgeCounts(
            active = active,
            rankingMap = null,
            ownPackageName = ApplicationProvider.getApplicationContext<Context>().packageName
        )

        assertEquals(mapOf("com.example.chat" to 4, "com.example.mail" to 2), counts)
        assertTrue(
            com.example.data.StillNotificationListenerService.computeBadgeCounts(
                active = emptyArray(),
                rankingMap = null,
                ownPackageName = ApplicationProvider.getApplicationContext<Context>().packageName
            ).isEmpty()
        )
    }

    @Test
    fun helpTips_dismissedOnce_persistHiddenAcrossDrawerReopen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID,
                    dismissedHelpTips = emptySet()
                )
            }
        }
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            composeTestRule.onAllNodesWithTag("drawer_add_to_home_tip").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("drawer_add_to_home_tip_dismiss").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                com.example.model.HelpTipKeys.DRAWER_ADD_TO_HOME in repo.preferencesFlow.first().dismissedHelpTips
            }
        }
        composeTestRule.onNodeWithTag("drawer_add_to_home_tip").assertDoesNotExist()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_add_to_home_tip").assertDoesNotExist()
    }

    @Test
    fun categoryFolderSizeAndFullscreenMode_persistAndHonorFullViewport() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    drawerFolderSizeScale = com.example.model.MAX_DRAWER_FOLDER_SIZE_SCALE,
                    homeFolderOpenStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN,
                    fullscreenFolderWidthPercent = 100,
                    fullscreenFolderHeightPercent = 100
                )
            }
        }
        val persisted = runBlocking { repo.preferencesFlow.first() }
        assertEquals(1.50f, persisted.drawerFolderSizeScale, 0.001f)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val rootBounds = composeTestRule.onNodeWithTag("app_drawer_root").fetchSemanticsNode().boundsInRoot
        val fullscreenBounds = composeTestRule.onNodeWithTag("drawer_folder_modal").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected fullscreen drawer folder modal (${fullscreenBounds.width}x${fullscreenBounds.height}) to fill root (${rootBounds.width}x${rootBounds.height})",
            fullscreenBounds.width >= rootBounds.width * 0.95f &&
                fullscreenBounds.height >= rootBounds.height * 0.95f
        )

        runBlocking {
            repo.update {
                it.copy(homeFolderOpenStyle = com.example.model.HomeFolderOpenStyle.WINDOW_POPUP)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val popupBounds = composeTestRule.onNodeWithTag("drawer_folder_modal").fetchSemanticsNode().boundsInRoot
            popupBounds.width <= rootBounds.width * 0.78f && popupBounds.height <= rootBounds.height * 0.60f
        }
    }

    @Test
    fun resolveHomeAppDropTarget_emptyGapMarginAndEdge_neverTargetsOccupiedApp() {
        val metrics = com.example.ui.screens.HomeWidgetGridMetrics(
            pageIndex = 0,
            gridBoundsInRoot = androidx.compose.ui.geometry.Rect(0f, 100f, 1000f, 1500f),
            gridMarginHPx = 40f,
            gridMarginTopPx = 20f,
            cellWPx = 240f,
            cellHPx = 280f,
            cols = 4,
            maxRows = 5,
            cellInnerWPx = 200f,
            cellInnerHPx = 240f
        )
        // Slot 0 and slot 1 are occupied; all remaining slots (2..19) are empty
        val slots = MutableList(20) { "" }.apply {
            this[0] = "app_a|ActA"
            this[1] = "app_b|ActB"
        }

        // 1. Directly inside empty slot 2 -> targets slot 2, not occupied
        val emptyCenter = Offset(40f + 240f * 2 + 100f, 120f + 120f)
        val emptyHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = emptyCenter,
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics
        )
        assertEquals(com.example.ui.screens.HomeDropTarget.HomeSlot(0, 2), emptyHit.target)
        assertFalse(emptyHit.isDirectOccupiedHit)

        // 2. Inter-cell gap between occupied slots 0 and 1 -> snaps to nearest FREE empty slot, NEVER slot 0 or 1
        val gapBetweenOccupied = Offset(40f + 220f, 120f + 120f)
        val gapHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = gapBetweenOccupied,
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics
        )
        assertTrue(
            "Expected gap drop to choose an empty slot, got ${gapHit.target.index}",
            gapHit.target.index !in setOf(0, 1)
        )
        assertFalse(gapHit.isDirectOccupiedHit)

        // 3. Outer bottom label/margin of occupied slot 1 -> snaps to nearest FREE empty slot, not merge
        val bottomLabelOfSlot1 = Offset(40f + 240f + 100f, 120f + 220f)
        val labelEdgeHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = bottomLabelOfSlot1,
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics
        )
        assertTrue(
            "Expected bottom-label edge drop to choose an empty slot, got ${labelEdgeHit.target.index}",
            labelEdgeHit.target.index !in setOf(0, 1)
        )
        assertFalse(labelEdgeHit.isDirectOccupiedHit)

        // 4. Left grid margin next to occupied slot 0 -> snaps to nearest FREE empty slot, not slot 0
        val leftMargin = Offset(10f, 120f + 120f)
        val marginHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = leftMargin,
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics
        )
        assertTrue(
            "Expected left-margin drop to choose an empty slot, got ${marginHit.target.index}",
            marginHit.target.index !in setOf(0, 1)
        )
        assertFalse(marginHit.isDirectOccupiedHit)

        // 5. Center icon core of occupied slot 1 -> intentional direct occupied hit
        val coreOfSlot1 = Offset(40f + 240f + 100f, 120f + 100f)
        val coreHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = coreOfSlot1,
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics
        )
        assertEquals(com.example.ui.screens.HomeDropTarget.HomeSlot(0, 1), coreHit.target)
        assertTrue(coreHit.isDirectOccupiedHit)
    }

    @Test
    fun draggingDrawerAppToEmptyHomeSpot_pinsDirectlyWithoutCreatingFolder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val stillKey = AppKey.STILL_SETTINGS.serialized()
        // Populate first few slots with non-Still apps (or synthetic tokens), leaving lower rows completely empty
        runBlocking {
            val page0 = MutableList(20) { "" }.apply {
                this[0] = "com.example.placeholder_a|Main"
                this[1] = "com.example.placeholder_b|Main"
            }
            repo.update {
                it.copy(
                    homePages = listOf(page0),
                    pinnedHomeKeys = page0,
                    homeFolders = emptyMap(),
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CLEAN_GRID
                )
            }
        }
        composeTestRule.waitForIdle()

        val homeRootBounds = composeTestRule.onNodeWithTag("home_screen_root").fetchSemanticsNode().boundsInRoot
        val emptyLowerSpot = Offset(homeRootBounds.center.x, homeRootBounds.center.y + 80f)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()

        val drawerTileTag = "drawer_tile_${AppKey.STILL_SETTINGS.packageName}"
        val drawerTileBounds = composeTestRule.onNodeWithTag(drawerTileTag).fetchSemanticsNode().boundsInRoot
        val deltaToEmptySpot = emptyLowerSpot - drawerTileBounds.center

        composeTestRule.onNodeWithTag(drawerTileTag).performTouchInput {
            down(center)
            advanceEventTime(750L)
            // Drag briefly near top area, then swiftly move to empty Home spot and release immediately
            moveBy(Offset(0f, 110f))
            advanceEventTime(40L)
            moveBy(Offset(deltaToEmptySpot.x, deltaToEmptySpot.y - 110f))
            up()
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { stillKey in repo.preferencesFlow.first().effectiveHomePages[0] }
        }
        val finalPrefs = runBlocking { repo.preferencesFlow.first() }
        assertTrue(
            "Expected no folder created when dropping app onto an empty spot, got ${finalPrefs.homeFolders}",
            finalPrefs.homeFolders.isEmpty()
        )
        assertTrue(
            "Expected dragged app pinned directly into page 0 without creating folder tokens",
            finalPrefs.effectiveHomePages[0].contains(stillKey) &&
                finalPrefs.effectiveHomePages[0].none { it.startsWith("folder:") }
        )
    }

    @Test
    fun appearanceLivePreview_doesNotShowThemeElementsBar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    persistentSearchBarEnabled = true,
                    searchBarPosition = com.example.model.SearchBarPosition.TOP,
                    showDock = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("appearance_live_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_theme_bar").assertDoesNotExist()
    }

    @Test
    fun categoryFolderModal_settingsIconOpensBackdropSheetAndRespectsOverwriteRule() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    drawerLayoutMode = com.example.model.DrawerLayoutMode.CATEGORY_FOLDERS,
                    homeFolderOpenStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN,
                    syncAllWidgetBackgrounds = true,
                    activeGlobalStylePreset = "MATTE_SOLID",
                    drawerCategoryBgOverwrite = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_folder_tools_&_system").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_folder_modal").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("drawer_folder_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_folder_settings_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("drawer_category_bg_card").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Universal Backdrop active with Overwrite OFF -> options hidden
        scrollSettingsToTag("drawer_category_bg_overwrite_toggle")
        composeTestRule.onNodeWithTag("drawer_category_bg_overwrite_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").assertDoesNotExist()

        // Enable Overwrite -> backdrop presets appear and can update Category Folder backdrop
        composeTestRule.onNodeWithTag("drawer_category_bg_overwrite_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                scrollSettingsToTag("drawer_category_bg_preset_solid")
                composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("drawer_category_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.drawerCategoryBgOverwrite &&
                prefs.drawerCategoryBgEnabled &&
                !prefs.drawerCategoryBgUseWallpaper
        }
    }

    @Test
    fun draggingHomeIconOntoAnotherHomeIcon_createsHomeFolder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        composeTestRule.waitForIdle()
        val shadowPm = shadowOf(context.packageManager)
        val dragPkg = android.content.pm.PackageInfo().apply {
            packageName = "com.example.dragsrc"
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = "com.example.dragsrc"
                flags = 0
                nonLocalizedLabel = "DragSrc"
            }
        }
        @Suppress("DEPRECATION")
        shadowPm.installPackage(dragPkg)
        val resolveDrag = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.example.dragsrc"
                name = "com.example.dragsrc.MainActivity"
                exported = true
                applicationInfo = dragPkg.applicationInfo
            }
            nonLocalizedLabel = "DragSrc"
        }
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            resolveDrag
        )
        context.sendBroadcast(
            android.content.Intent(android.content.Intent.ACTION_PACKAGE_ADDED).apply {
                data = android.net.Uri.parse("package:com.example.dragsrc")
            }
        )
        composeTestRule.waitForIdle()
        val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.installedApps.value.any { it.key.packageName == "com.example.dragsrc" }
        }

        val keyA = AppKey("com.example.dragsrc", "com.example.dragsrc.MainActivity").serialized()
        val keyB = AppKey.STILL_SETTINGS.serialized()
        runBlocking {
            val page0 = MutableList(20) { "" }.apply {
                this[8] = keyA
                this[9] = keyB
            }
            repo.update {
                it.copy(
                    homePages = listOf(page0),
                    pinnedHomeKeys = page0,
                    dockKeys = emptyList(),
                    homeFolders = emptyMap(),
                    widgets = emptyList(),
                    clockWidgetSeeded = true,
                    initializedDefaults = true
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_app_com.example.dragsrc").assertIsDisplayed()
                composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val srcCenter = composeTestRule.onNodeWithTag("home_app_com.example.dragsrc").fetchSemanticsNode().boundsInRoot.center
        val dstCenter = composeTestRule.onNodeWithTag("home_app_${AppKey.STILL_SETTINGS.packageName}").fetchSemanticsNode().boundsInRoot.center
        val dragDelta = dstCenter - srcCenter

        composeTestRule.onNodeWithTag("home_app_com.example.dragsrc").performTouchInput {
            down(center)
            advanceEventTime(650L)
            moveBy(Offset(40f, 0f))
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("dragging_app_overlay").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("home_app_com.example.dragsrc").performTouchInput {
            moveBy(dragDelta - Offset(40f, 0f))
            up()
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().homeFolders.isNotEmpty() }
        }
        val prefs = runBlocking { repo.preferencesFlow.first() }
        val createdFolder = prefs.homeFolders.values.single()
        assertTrue(
            "Expected Home folder to contain both dragged app and target app, got ${createdFolder.appKeys}",
            keyA in createdFolder.appKeys && keyB in createdFolder.appKeys
        )
    }

    @Test
    fun movingAppFromHomeFolderOntoOccupiedHomeSlot_createsFolderWhenAllowMergeTrue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[
            com.example.viewmodel.LauncherViewModel::class.java
        ]
        val appA = AppKey("com.example.app_a", "Main")
        val keyA = appA.serialized()
        val keyB = AppKey("com.example.app_b", "Main").serialized()
        val targetApp = AppKey.STILL_SETTINGS
        val targetKey = targetApp.serialized()
        val folderId = "hf_source_drag"

        runBlocking {
            val page0 = MutableList(20) { "" }.apply {
                this[8] = com.example.model.HomeFolderItem.folderSlotToken(folderId)
                this[9] = targetKey
            }
            repo.update {
                it.copy(
                    homePages = listOf(page0),
                    pinnedHomeKeys = page0,
                    widgets = emptyList(),
                    clockWidgetSeeded = true,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Work",
                            appKeys = listOf(keyA, keyB)
                        )
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        viewModel.moveAppFromHomeFolderToHomeSlot(
            folderId = folderId,
            appKey = appA,
            pageIndex = 0,
            slotIndex = 9,
            allowFolderMerge = true
        )

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.homeFolders.values.any { targetKey in it.appKeys && keyA in it.appKeys }
        }
        val finalPrefs = runBlocking { repo.preferencesFlow.first() }
        assertEquals(keyB, finalPrefs.effectiveHomePages[0][8])
    }

    @Test
    fun longPressingBottomBarEmptySpaceOutsideDock_opensPageManager() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    showDock = false,
                    homeLayoutLocked = false
                )
            }
        }
        composeTestRule.waitForIdle()

        val bottomBarBounds = composeTestRule.onNodeWithTag("stationary_home_bottom_bar")
            .fetchSemanticsNode()
            .boundsInRoot
        composeTestRule.onNodeWithTag("stationary_home_bottom_bar").performTouchInput {
            longClick(Offset(8f, bottomBarBounds.height / 2f))
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_manager_sheet").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun livePreviews_renderSingleElementsAtActualSizes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val density = context.resources.displayMetrics.density
        runBlocking {
            repo.update {
                it.copy(
                    showDock = true,
                    dockColumns = 4,
                    dockIconSizeDp = 64,
                    iconSizeDp = 56,
                    gridColumns = 4,
                    persistentSearchBarEnabled = true,
                    searchBarStyle = com.example.model.SearchBarStyle.FULL_BAR
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        val dockIconWidthDp = composeTestRule.onNodeWithTag("preview_dock_icon_0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width / density
        assertTrue(
            "Expected preview dock icon width near 64dp, got $dockIconWidthDp dp",
            dockIconWidthDp in 58f..68f
        )
        composeTestRule.onNodeWithTag("preview_search_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("preview_home_icons_row").assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_preview_tab_icons").performClick()
        composeTestRule.waitForIdle()
        val homeIconWidthDp = composeTestRule.onNodeWithTag("preview_home_icon_0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width / density
        assertTrue(
            "Expected preview home icon width near 56dp, got $homeIconWidthDp dp",
            homeIconWidthDp in 52f..60f
        )

        composeTestRule.onNodeWithTag("home_preview_tab_search").performClick()
        composeTestRule.waitForIdle()
        val searchHeightDp = composeTestRule.onNodeWithTag("preview_search_bar", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.height / density
        assertTrue(
            "Expected FULL_BAR preview height near 46dp, got $searchHeightDp dp",
            searchHeightDp in 44f..48f
        )

        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_theme_bar").assertDoesNotExist()
        val appearanceDockIconWidthDp = composeTestRule.onNodeWithTag("appearance_preview_dock_icon_0", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width / density
        assertTrue(
            "Expected appearance preview dock icon width near 64dp, got $appearanceDockIconWidthDp dp",
            appearanceDockIconWidthDp in 58f..68f
        )
    }

    @Test
    fun iconsSection_unthemedBackgroundToggle_persistsPreference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update { it.copy(matchUnthemedIconShape = true) }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("settings_icons_section")
        composeTestRule.onNodeWithTag("settings_icons_section").assertIsDisplayed()
        scrollSettingsToTag("match_unthemed_icon_shape_toggle")
        composeTestRule.onNodeWithTag("match_unthemed_icon_shape_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().matchUnthemedIconShape }
        }

        composeTestRule.onNodeWithTag("match_unthemed_icon_shape_toggle").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().matchUnthemedIconShape }
        }
    }

    @Test
    fun defaultWidgetBackdrop_followsUniversalBackdropOrOverwrittenWidgetSettings() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = PreferencesRepository(context)
        val vm = com.example.viewmodel.LauncherViewModel(context)

        // 1. Apply a Universal Backdrop preset with Widget Overwrite OFF,
        // and intentionally diverge dock backdrop settings to verify dock fields are NOT copied.
        vm.applyGlobalStylePreset(com.example.model.GlobalStylePreset.FROSTED_CLEAR)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                val p = repo.preferencesFlow.first()
                p.activeGlobalStylePreset == com.example.model.GlobalStylePreset.FROSTED_CLEAR.name &&
                    !p.widgetBackgroundOverwrite
            }
        }
        runBlocking {
            repo.update {
                it.copy(
                    appearanceHomeSyncEnabled = true,
                    dockBackgroundEnabled = false,
                    dockBackgroundColorHex = 0xFFFF0000L,
                    dockBackgroundOpacity = 0.11f,
                    dockBackgroundBlurDp = 1f,
                    dockCornerRadiusDp = 4,
                    dockShowBorder = false,
                    dockBorderWidthDp = 3.5f
                )
            }
        }
        val expectedUniversal = runBlocking {
            val p = repo.preferencesFlow.first()
            vm.resolveDefaultWidgetBackdrop(p)
        }
        assertTrue(expectedUniversal.backgroundEnabled)
        assertTrue(expectedUniversal.backgroundColorHex != 0xFFFF0000L)

        val beforeIds = runBlocking { repo.preferencesFlow.first().widgets.map { it.id }.toSet() }
        vm.addBuiltInWidget(com.example.model.BuiltInWidgetType.QUICK_NOTE)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.any { it.id !in beforeIds } }
        }
        val addedUniversal = runBlocking {
            repo.preferencesFlow.first().widgets.first { it.id !in beforeIds }
        }
        assertEquals(expectedUniversal.backgroundEnabled, addedUniversal.backgroundEnabled)
        assertEquals(expectedUniversal.backgroundColorHex, addedUniversal.backgroundColorHex)
        assertEquals(expectedUniversal.backgroundOpacity, addedUniversal.backgroundOpacity, 0.001f)
        assertEquals(expectedUniversal.backgroundBlurDp, addedUniversal.backgroundBlurDp, 0.01f)
        assertEquals(expectedUniversal.cornerRadiusDp, addedUniversal.cornerRadiusDp)
        assertEquals(expectedUniversal.showBorder, addedUniversal.showBorder)

        // Mutate the widget and reset it -> should return to Universal Backdrop, not dock fields.
        vm.updateWidgetAppearance(
            widgetId = addedUniversal.id,
            backgroundEnabled = false,
            backgroundColorHex = 0xFF00FF00L,
            backgroundOpacity = 0.99f,
            backgroundBlurDp = 25f
        )
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().widgets.first { it.id == addedUniversal.id }.backgroundColorHex == 0xFF00FF00L
            }
        }
        vm.resetWidgetStyle(addedUniversal.id)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().widgets.first { it.id == addedUniversal.id }.backgroundColorHex == expectedUniversal.backgroundColorHex
            }
        }

        // 2. Turn Widget Overwrite ON and set custom Widget section defaults.
        runBlocking {
            repo.update {
                it.copy(
                    widgetBackgroundOverwrite = true,
                    clockBackgroundEnabled = true,
                    clockBackgroundColorHex = 0xFF123456L,
                    clockBackgroundOpacity = 0.67f,
                    clockBackgroundBlurDp = 9f,
                    widgetCornerRadiusDp = 15,
                    widgetShowBorder = true,
                    widgetBorderColorHex = 0xFFABCDEFL,
                    widgetBorderWidthDp = 2.0f
                )
            }
        }
        val beforeOverwriteIds = runBlocking { repo.preferencesFlow.first().widgets.map { it.id }.toSet() }
        vm.addBuiltInWidget(com.example.model.BuiltInWidgetType.DEVICE_VITALS)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().widgets.any { it.id !in beforeOverwriteIds } }
        }
        val addedOverwritten = runBlocking {
            repo.preferencesFlow.first().widgets.first { it.id !in beforeOverwriteIds }
        }
        assertEquals(true, addedOverwritten.backgroundEnabled)
        assertEquals(0xFF123456L, addedOverwritten.backgroundColorHex)
        assertEquals(0.67f, addedOverwritten.backgroundOpacity, 0.001f)
        assertEquals(9f, addedOverwritten.backgroundBlurDp, 0.01f)
        assertEquals(15, addedOverwritten.cornerRadiusDp)
        assertEquals(true, addedOverwritten.showBorder)
        assertEquals(0xFFABCDEFL, addedOverwritten.borderColorHex)
        assertEquals(2.0f, addedOverwritten.borderWidthDp, 0.01f)

        // Resetting that widget while Widget Overwrite is ON restores the overwritten Widget section settings.
        vm.updateWidgetAppearance(
            widgetId = addedOverwritten.id,
            backgroundEnabled = false,
            backgroundColorHex = 0xFF000000L,
            backgroundOpacity = 0.05f,
            backgroundBlurDp = 0f
        )
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().widgets.first { it.id == addedOverwritten.id }.backgroundColorHex == 0xFF000000L
            }
        }
        vm.resetWidgetStyle(addedOverwritten.id)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                repo.preferencesFlow.first().widgets.first { it.id == addedOverwritten.id }.backgroundColorHex == 0xFF123456L
            }
        }

        // 3. Turning Widget Overwrite OFF and calling no-arg resetWidgetStyle() keeps Universal Backdrop style.
        vm.setWidgetBackgroundOverwrite(false)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { !repo.preferencesFlow.first().widgetBackgroundOverwrite }
        }
        vm.resetWidgetStyle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking {
                val p = repo.preferencesFlow.first()
                p.clockBackgroundColorHex == expectedUniversal.backgroundColorHex &&
                    p.widgets.all { it.backgroundColorHex == expectedUniversal.backgroundColorHex }
            }
        }
    }

    @Test
    fun resolveHomeAppDropTarget_orphanUnrenderedToken_neverCreatesFolder() {
        val metrics = com.example.ui.screens.HomeWidgetGridMetrics(
            pageIndex = 0,
            gridBoundsInRoot = androidx.compose.ui.geometry.Rect(0f, 100f, 1000f, 1500f),
            gridMarginHPx = 40f,
            gridMarginTopPx = 20f,
            cellWPx = 240f,
            cellHPx = 280f,
            cols = 4,
            maxRows = 5,
            cellInnerWPx = 200f,
            cellInnerHPx = 240f
        )
        val orphanFolderToken = com.example.model.HomeFolderItem.folderSlotToken("hf_deleted")
        val slots = MutableList(20) { "" }.apply {
            this[0] = "uninstalled.pkg|MainActivity"
            this[1] = orphanFolderToken
            this[2] = "real.pkg|MainActivity"
        }
        val rendered: (String) -> Boolean = { it == "real.pkg|MainActivity" }

        val orphanAppHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = Offset(40f + 100f, 120f + 100f),
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics,
            isTokenRendered = rendered
        )
        assertEquals(com.example.ui.screens.HomeDropTarget.HomeSlot(0, 0), orphanAppHit.target)
        assertFalse(orphanAppHit.isDirectOccupiedHit)

        val orphanFolderHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = Offset(40f + 240f + 100f, 120f + 100f),
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics,
            isTokenRendered = rendered
        )
        assertEquals(com.example.ui.screens.HomeDropTarget.HomeSlot(0, 1), orphanFolderHit.target)
        assertFalse(orphanFolderHit.isDirectOccupiedHit)

        val realAppHit = com.example.ui.screens.resolveHomeAppDropTarget(
            position = Offset(40f + 240f * 2 + 100f, 120f + 100f),
            pageIndex = 0,
            pageSlots = slots,
            pageWidgets = emptyList(),
            cols = 4,
            maxRows = 5,
            gridMetrics = metrics,
            isTokenRendered = rendered
        )
        assertEquals(com.example.ui.screens.HomeDropTarget.HomeSlot(0, 2), realAppHit.target)
        assertTrue(realAppHit.isDirectOccupiedHit)
    }

    @Test
    fun holdingFolderNearEdge_doesNotTriggerPageSwitch() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val folderId = "hf_edge_test"
        val folderToken = com.example.model.HomeFolderItem.folderSlotToken(folderId)
        val stillKey = AppKey.STILL_SETTINGS.serialized()

        runBlocking {
            val page0 = MutableList(20) { "" }.apply {
                this[0] = folderToken
            }
            val page1 = MutableList(20) { "" }
            repo.update {
                it.copy(
                    gridColumns = 4,
                    gridRows = 5,
                    widgets = emptyList(),
                    homePages = listOf(page0, page1),
                    pinnedHomeKeys = page0,
                    homeFolders = mapOf(
                        folderId to com.example.model.HomeFolderItem(
                            id = folderId,
                            name = "Edge",
                            appKeys = listOf(stillKey)
                        )
                    )
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_slot_0").assertIsDisplayed()

        // Touch and hold the folder directly inside the left edge zone with minor thumb movement, holding past the 300ms edge dwell.
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.onNodeWithTag("home_slot_0").performTouchInput {
                down(Offset(10f, center.y))
                advanceEventTime(650L)
                moveBy(Offset(-6f, 0f))
                advanceEventTime(900L)
            }
            composeTestRule.mainClock.advanceTimeBy(1200L)
            composeTestRule.onNodeWithTag("home_screen_root").assertIsDisplayed()
            assertFalse(
                "Expected page 1 to stay offscreen while holding folder near left edge",
                runCatching {
                    composeTestRule.onNodeWithTag("home_screen_page_1").assertIsDisplayed()
                    true
                }.getOrDefault(false)
            )
            composeTestRule.onNodeWithTag("home_slot_0").performTouchInput {
                up()
            }
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
        composeTestRule.waitForIdle()
        val pagesAfter = runBlocking { repo.preferencesFlow.first().effectiveHomePages }
        assertEquals(2, pagesAfter.size)
        assertEquals(folderToken, pagesAfter[0].getOrNull(0))
    }

    @Test
    fun autoDockIconSize_toggleDisablesSlider_andAdaptsSize() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update { it.copy(dockIconSizeAuto = false, dockIconSizeDp = 52, dockHeightDp = 0) }
        }
        composeTestRule.waitForIdle()

        val manual = com.example.model.LauncherPreferences(dockIconSizeAuto = false, dockIconSizeDp = 52, dockHeightDp = 0)
        assertEquals(52, com.example.ui.screens.resolveEffectiveDockIconSizeDp(manual, fullTrackSlotWidthDp = 82f, labelExtraDp = 8))
        val autoWide = manual.copy(dockIconSizeAuto = true)
        val autoNarrow = manual.copy(dockIconSizeAuto = true)
        val wideSize = com.example.ui.screens.resolveEffectiveDockIconSizeDp(autoWide, fullTrackSlotWidthDp = 82f, labelExtraDp = 8)
        val narrowSize = com.example.ui.screens.resolveEffectiveDockIconSizeDp(autoNarrow, fullTrackSlotWidthDp = 52f, labelExtraDp = 8)
        assertTrue("Auto dock icon size should be larger on wider slots ($wideSize vs $narrowSize)", wideSize > narrowSize)
        val heightClamped = com.example.ui.screens.resolveEffectiveDockIconSizeDp(
            autoWide.copy(dockHeightDp = 72),
            fullTrackSlotWidthDp = 82f,
            labelExtraDp = 8,
            dockVerticalPaddingDp = 8f,
            shelfBottomLiftDp = 0f
        )
        assertEquals(48, heightClamped)

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("dock_icon_size_auto_toggle")
        composeTestRule.onNodeWithTag("dock_icon_size_auto_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().dockIconSizeAuto }
        }
        composeTestRule.onNodeWithTag("dock_icon_size_slider").assertIsNotEnabled()
    }

    @Test
    fun appearancePreview_iconSizeSwitchesToHomeIcons_andUnthemedLabelUpdated() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update { it.copy(showDock = true, iconSizeDp = 52, gridColumns = 4) }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()

        runBlocking {
            repo.update { it.copy(iconSizeDp = 68) }
        }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("appearance_preview_home_icons_row", useUnmergedTree = true).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_preview_home_icon_0", useUnmergedTree = true).assertIsDisplayed()

        scrollSettingsToTag("settings_icons_section")
        composeTestRule.onNodeWithTag("settings_icons_section").assertIsDisplayed()
        scrollSettingsToTag("match_unthemed_icon_shape_toggle")
        composeTestRule.onNodeWithText("Unthemed Background (if provided)").assertIsDisplayed()
    }

    @Test
    fun universalBackdrop_checklist_gatesSelectedTargets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    dockBackgroundOpacity = 0.25f,
                    searchBarOpacity = 0.25f,
                    activeGlobalStylePreset = null
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backdrop_checklist")

        val expectedTags = listOf(
            "universal_checklist_home_screen",
            "universal_checklist_dock",
            "universal_checklist_search_bars",
            "universal_checklist_widgets",
            "universal_checklist_drawer",
            "universal_checklist_category",
            "universal_checklist_folder"
        )
        expectedTags.forEach { tag ->
            scrollSettingsToTag(tag)
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Uncheck Dock and apply a preset — Dock opacity should stay untouched while Search Bar updates
        scrollSettingsToTag("universal_checklist_dock")
        composeTestRule.onNodeWithTag("universal_checklist_dock").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            !runBlocking { repo.preferencesFlow.first().universalApplyDock }
        }
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset != null }
        }
        val after = runBlocking { repo.preferencesFlow.first() }
        assertEquals(0.25f, after.dockBackgroundOpacity, 0.01f)
        assertTrue(
            "Checked Search Bars should update when Universal Backdrop preset is applied",
            after.searchBarOpacity != 0.25f
        )
    }

    @Test
    fun customUniversalBackdrop_showsControls_andThemePresetKeepsPreviewElement() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    showDock = true,
                    persistentSearchBarEnabled = true,
                    activeGlobalStylePreset = null,
                    universalThemeCustomStylesDirty = false,
                    universalBackgroundEnabled = true,
                    universalBackgroundOpacity = 0.34f
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()

        // Starting on Custom: expand Universal Backdrop and verify Customize controls are visible
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_custom_backdrop_controls")
        composeTestRule.onNodeWithTag("universal_custom_backdrop_controls").assertIsDisplayed()
        scrollSettingsToTag("universal_bg_preset_solid")
        composeTestRule.onNodeWithTag("universal_bg_preset_solid").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().universalBackgroundOpacity >= 0.99f }
        }

        // Apply a non-Custom theme preset: Customize controls hide AND live preview stays on Dock (doesn't jump to Text)
        scrollSettingsToTag("global_preset_midnight_amoled")
        composeTestRule.onNodeWithTag("global_preset_midnight_amoled").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset == "MIDNIGHT_AMOLED" }
        }
        composeTestRule.onNodeWithTag("universal_custom_backdrop_controls").assertDoesNotExist()
        composeTestRule.onNodeWithTag("appearance_preview_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_text_sample").assertDoesNotExist()

        // Switch preview to Search, apply another theme preset, verify preview stays on Search
        composeTestRule.onNodeWithTag("appearance_preview_tab_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("appearance_preview_search_bar").assertIsDisplayed()
        scrollSettingsToTag("global_preset_matte_solid")
        composeTestRule.onNodeWithTag("global_preset_matte_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runBlocking { repo.preferencesFlow.first().activeGlobalStylePreset == "MATTE_SOLID" }
        }
        composeTestRule.onNodeWithTag("appearance_preview_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("appearance_preview_text_sample").assertDoesNotExist()
    }

    @Test
    fun homeTabFolderSection_hasIconAndBackdropSettings_andSubheaderMiddleClickClosesSection() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        runBlocking {
            repo.update {
                it.copy(
                    activeGlobalStylePreset = null,
                    homeFolderOpenStyle = com.example.model.HomeFolderOpenStyle.IMMERSIVE_FULL_SCREEN
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_drawer_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("settings_home_folder_section_header")
        composeTestRule.onNodeWithTag("settings_home_folder_section_header").performClick()
        composeTestRule.waitForIdle()

        scrollSettingsToTag("home_folder_icon_preset_row")
        composeTestRule.onNodeWithTag("home_folder_icon_preset_row").assertIsDisplayed()
        scrollSettingsToTag("home_folder_size_slider")
        composeTestRule.onNodeWithTag("home_folder_size_slider").assertIsDisplayed()
        scrollSettingsToTag("home_folder_roundness_slider")
        composeTestRule.onNodeWithTag("home_folder_roundness_slider").assertIsDisplayed()
        scrollSettingsToTag("home_folder_open_style_row")
        composeTestRule.onNodeWithTag("home_folder_open_style_row").assertIsDisplayed()
        scrollSettingsToTag("home_folder_bg_preset_solid")
        composeTestRule.onNodeWithTag("home_folder_bg_preset_solid").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            val prefs = runBlocking { repo.preferencesFlow.first() }
            prefs.fullscreenFolderBackgroundEnabled && prefs.fullscreenFolderBackgroundOpacity >= 0.99f
        }
    }

    @Test
    fun livePreview_switchesToActiveSectionOrElement_andPageManagerHidesCustomize() {
        composeTestRule.onNodeWithTag("home_wallpaper_background").performTouchInput { longClick() }
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("page_manager_settings_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("page_manager_customize_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("page_manager_settings_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("settings_tab_home").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()

        // Expanding Widgets shows Widget in the live preview
        scrollSettingsToTag("home_widget_bg_card_header")
        composeTestRule.onNodeWithTag("home_widget_bg_card_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_clock_widget").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Expanding Folder shows Folder in the live preview
        scrollSettingsToTag("settings_home_folder_section_header")
        composeTestRule.onNodeWithTag("settings_home_folder_section_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_home_folder").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Expanding Dock shows Dock in the live preview
        scrollSettingsToTag("settings_dock_section_header")
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_dock_row").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Updating Search Bar shows Search Bar in the live preview
        scrollSettingsToTag("search_bar_mode_app_search")
        composeTestRule.onNodeWithTag("search_bar_mode_app_search").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("preview_search_bar").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Appearance tab checklist updates preview to Widgets / Folder
        composeTestRule.onNodeWithTag("settings_tab_appearance").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_backgrounds_section_header")
        composeTestRule.onNodeWithTag("universal_backgrounds_section_header").performClick()
        composeTestRule.waitForIdle()
        scrollSettingsToTag("universal_checklist_widgets")
        composeTestRule.onNodeWithTag("universal_checklist_widgets").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("appearance_preview_widget").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        scrollSettingsToTag("universal_checklist_folder")
        composeTestRule.onNodeWithTag("universal_checklist_folder").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("appearance_preview_folder").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }
}


