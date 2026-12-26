package com.example

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Text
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
import com.example.ui.screens.SettingsDropdownSectionCard
import com.example.ui.screens.SettingsToggleDropdownCard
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

    @Test
    fun settingsSections_expandAndCollapseInline_withoutModalWindows() {
        composeTestRule.setContent {
            var dockChecked by remember { mutableStateOf(true) }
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

        // 1. Sections start collapsed when initialExpanded = false
        composeTestRule.onNodeWithTag("inline_home_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inline_dock_content").assertDoesNotExist()

        // 2. Tapping Home Layout header expands inline (no modal window) and tapping again collapses it
        composeTestRule.onNodeWithTag("inline_home_layout_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_home_layout_window").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertIsDisplayed()

        composeTestRule.onNodeWithTag("inline_home_layout_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_home_layout_content").assertDoesNotExist()

        // 3. Tapping Dock header expands inline (no modal window) and toggling off collapses it
        composeTestRule.onNodeWithTag("inline_dock_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_dock_window").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inline_dock_content").assertIsDisplayed()

        composeTestRule.onNodeWithTag("inline_dock_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("inline_dock_content").assertDoesNotExist()
    }
}
