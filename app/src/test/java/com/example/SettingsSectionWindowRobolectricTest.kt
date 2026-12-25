package com.example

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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.screens.LocalForceSectionWindowInTest
import com.example.ui.screens.SettingsDropdownSectionCard
import com.example.ui.screens.SettingsToggleDropdownCard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-420dpi")
class SettingsSectionWindowRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsSections_openAsStandaloneWindows_whenWindowModeEnabled() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalForceSectionWindowInTest provides true) {
                var dockChecked by remember { mutableStateOf(true) }
                androidx.compose.foundation.layout.Column {
                    SettingsDropdownSectionCard(
                        title = "Home Layout",
                        subtitle = "Rows and columns",
                        icon = Icons.Outlined.Home,
                        sectionTag = "window_home_layout"
                    ) {
                        Text(
                            text = "Home Layout Content",
                            modifier = Modifier.testTag("window_home_layout_content")
                        )
                    }
                    SettingsToggleDropdownCard(
                        title = "Dock",
                        subtitle = "Bottom dock bar",
                        icon = Icons.Outlined.ViewCarousel,
                        checked = dockChecked,
                        onCheckedChange = { dockChecked = it },
                        sectionTag = "window_dock",
                        toggleTag = "window_dock_toggle"
                    ) {
                        Text(
                            text = "Dock Window Content",
                            modifier = Modifier.testTag("window_dock_content")
                        )
                    }
                }
            }
        }

        // 1. Neither section expands inline when window mode is active
        composeTestRule.onNodeWithTag("window_home_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_home_layout_window").assertDoesNotExist()
        composeTestRule.onNodeWithTag("window_home_layout_content").assertDoesNotExist()
        composeTestRule.onNodeWithTag("window_dock_content").assertDoesNotExist()

        // 2. Tapping Home Layout opens its standalone window and Done dismisses it
        composeTestRule.onNodeWithTag("window_home_layout_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("window_home_layout_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_home_layout_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_home_layout_window_done").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("window_home_layout_window").assertDoesNotExist()

        // 3. Tapping Dock header opens its standalone window and Close dismisses it
        composeTestRule.onNodeWithTag("window_dock_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("window_dock_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_dock_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_dock_window_close").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("window_dock_window").assertDoesNotExist()
    }
}
