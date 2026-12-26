package com.example

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.example.model.LauncherPreferences
import com.example.ui.screens.LocalSettingsSectionExpansionState
import com.example.ui.screens.SettingsDropdownSectionCard
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSectionExpansionController
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.SettingsToggleDropdownCard
import com.example.viewmodel.LauncherViewModel
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
class SettingsSectionWindowRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var previousTestProp: String? = null

    @Before
    fun clearLegacyTestProperty() {
        previousTestProp = System.getProperty("IS_ROBOLECTRIC_TEST")
        System.clearProperty("IS_ROBOLECTRIC_TEST")
    }

    @After
    fun restoreLegacyTestProperty() {
        val prev = previousTestProp
        if (prev != null) {
            System.setProperty("IS_ROBOLECTRIC_TEST", prev)
        } else {
            System.clearProperty("IS_ROBOLECTRIC_TEST")
        }
    }

    @Test
    fun settingsSections_renderIndentedList_minimizeCleanly_andAutoMinimizeSiblings() {
        composeTestRule.setContent {
            var dockChecked by remember { mutableStateOf(true) }
            val controller = remember {
                SettingsSectionExpansionController(
                    getPersistedExpanded = { null },
                    persistExpanded = { _, _ -> },
                    singleOpenInGroup = true
                )
            }
            CompositionLocalProvider(LocalSettingsSectionExpansionState provides controller) {
                androidx.compose.foundation.layout.Column {
                    SettingsDropdownSectionCard(
                        title = "Home Layout",
                        subtitle = "Rows and columns",
                        icon = Icons.Outlined.Home,
                        sectionTag = "inline_home_layout",
                        initialExpanded = false
                    ) {
                        Text(
                            text = "Home Layout Content",
                            modifier = Modifier.testTag("inline_home_layout_content")
                        )
                    }
                    SettingsToggleDropdownCard(
                        title = "Dock",
                        subtitle = "Bottom dock bar",
                        icon = Icons.Outlined.ViewCarousel,
                        checked = dockChecked,
                        onCheckedChange = { dockChecked = it },
                        sectionTag = "inline_dock",
                        toggleTag = "inline_dock_toggle",
                        initialExpanded = false
                    ) {
                        Text(
                            text = "Dock Content",
                            modifier = Modifier.testTag("inline_dock_content")
                        )
                    }
                }
            }
        }

        // 1. Sections start minimized cleanly
        composeTestRule.onNodeWithTag("inline_home_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inline_dock_content").assertDoesNotExist()

        // 2. Tapping Home Layout opens its indented list with visible horizontal indentation
        composeTestRule.onNodeWithTag("inline_home_layout_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_home_layout_indented_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertIsDisplayed()

        val headerLeft = composeTestRule.onNodeWithTag("inline_home_layout_header")
            .fetchSemanticsNode().boundsInRoot.left
        val indentedLeft = composeTestRule.onNodeWithTag("inline_home_layout_indented_list")
            .fetchSemanticsNode().boundsInRoot.left
        assertTrue(
            "Expected indented list ($indentedLeft) to be clearly indented past header ($headerLeft)",
            indentedLeft > headerLeft + 16f
        )

        // 3. Tapping Minimize button collapses the indented list cleanly
        composeTestRule.onNodeWithTag("inline_home_layout_minimize_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertDoesNotExist()

        // 4. Opening Home Layout then opening Dock auto-minimizes Home Layout
        composeTestRule.onNodeWithTag("inline_home_layout_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertIsDisplayed()

        composeTestRule.onNodeWithTag("inline_dock_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_dock_indented_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_dock_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertDoesNotExist()

        // 5. Toggling Dock off also minimizes its indented list
        composeTestRule.onNodeWithTag("inline_dock_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_dock_content").assertDoesNotExist()
    }

    @Test
    fun settingsTabs_supportHorizontalSwipingBetweenAllTabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        composeTestRule.setContent {
            SettingsScreen(
                preferences = LauncherPreferences(),
                installedApps = emptyList(),
                externalIconPacks = emptyList(),
                externalIconMap = emptyMap(),
                viewModel = viewModel,
                initialTab = SettingsTab.HOME,
                onNavigateBack = {}
            )
        }

        // Starts on Home tab
        composeTestRule.onNodeWithTag("settings_tab_home").assertIsSelected()
        composeTestRule.onNodeWithTag("home_settings_pinned_preview").assertIsDisplayed()

        // Swipe left -> Appearance tab
        composeTestRule.onNodeWithTag("settings_tab_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_appearance").assertIsSelected()
        composeTestRule.onNodeWithTag("appearance_settings_pinned_preview").assertIsDisplayed()

        // Swipe left -> App Drawer tab
        composeTestRule.onNodeWithTag("settings_tab_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").assertIsSelected()
        composeTestRule.onNodeWithTag("app_drawer_settings_pinned_preview").assertIsDisplayed()

        // Swipe left -> Miscellaneous (Gestures) tab
        composeTestRule.onNodeWithTag("settings_tab_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_gestures").assertIsSelected()

        // Swipe right -> back to App Drawer tab
        composeTestRule.onNodeWithTag("settings_tab_pager").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_tab_app_drawer").assertIsSelected()
    }

    @Test
    fun settingsSubheaders_expandIntoSeparateRightFolder_withPinnedSubtitle_andTopTabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LauncherViewModel(app)

        composeTestRule.setContent {
            SettingsScreen(
                preferences = LauncherPreferences(showDock = true),
                installedApps = emptyList(),
                externalIconPacks = emptyList(),
                externalIconMap = emptyMap(),
                viewModel = viewModel,
                initialTab = SettingsTab.HOME,
                onNavigateBack = {}
            )
        }

        // Tabs remain at the top (no left navigation rail) and no folder is open initially
        composeTestRule.onNodeWithTag("settings_tab_home").assertIsDisplayed().assertIsSelected()
        composeTestRule.onNodeWithTag("settings_navigation_rail").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_home_layout_section_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_right_section_pane").assertDoesNotExist()

        // Tap Home Layout subheader -> expands into separate folder with pinned subheader subtitle
        composeTestRule.onNodeWithTag("settings_home_layout_section_header").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_right_section_pane").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_home_layout_section_folder_subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_home_layout_section_right_pane").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_layout_locked_toggle").assertIsDisplayed()

        val subtitleBounds = composeTestRule.onNodeWithTag("settings_home_layout_section_folder_subtitle")
            .fetchSemanticsNode().boundsInRoot
        val folderBounds = composeTestRule.onNodeWithTag("settings_home_layout_section_right_pane")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected pinned subheader subtitle (${subtitleBounds.bottom}) to sit above folder content (${folderBounds.top})",
            subtitleBounds.bottom <= folderBounds.top + 2f
        )

        // Tap Back button in pinned subtitle bar -> closes folder and returns to subheader list
        composeTestRule.onNodeWithTag("settings_home_layout_section_minimize_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_right_section_pane").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_dock_section_header").assertIsDisplayed()

        // Tap Dock subheader -> opens Dock folder with pinned subtitle bar and toggle switch
        composeTestRule.onNodeWithTag("settings_dock_section_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_dock_section_folder_subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_dock_section_right_pane").assertIsDisplayed()
        composeTestRule.onNodeWithTag("show_dock_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_grid_size_row").assertIsDisplayed()

        // Re-tapping the active Home top tab closes the open folder and returns to the tab subheaders
        composeTestRule.onNodeWithTag("settings_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_right_section_pane").assertDoesNotExist()
        composeTestRule.onNodeWithTag("settings_home_layout_section_header").assertIsDisplayed()
    }
}
