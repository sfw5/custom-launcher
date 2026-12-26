package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.model.AppKey
import com.example.model.LauncherAppInfo
import com.example.model.LauncherPreferences
import com.example.ui.screens.QuickSearchOverlay
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.detectQuickUrl
import com.example.ui.screens.evaluateQuickMath
import com.example.ui.screens.rankDeviceSettings
import com.example.ui.screens.rankStillSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
class QuickSearchRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleApps = listOf(
        LauncherAppInfo(AppKey("com.example.camera", "MainActivity"), "Camera"),
        LauncherAppInfo(AppKey("com.example.calendar", "MainActivity"), "Calendar"),
        LauncherAppInfo(AppKey("com.example.messages", "MainActivity"), "Messages"),
        LauncherAppInfo(AppKey("com.example.music", "MainActivity"), "Music Player")
    )

    @Test
    fun quickSearchCatalog_mathUrlAndSettingsRankingWorkAccurately() {
        assertEquals("360", evaluateQuickMath("24 * 15"))
        assertEquals("12", evaluateQuickMath("15% of 80"))
        assertEquals("5", evaluateQuickMath("(12 + 8) / 4"))
        assertNull(evaluateQuickMath("wifi"))
        assertNull(evaluateQuickMath("42"))
        assertNull(evaluateQuickMath("10 / 0"))

        assertEquals("https://github.com", detectQuickUrl("github.com"))
        assertEquals("https://example.org/docs", detectQuickUrl("https://example.org/docs"))
        assertNull(detectQuickUrl("hello world"))

        val wifiMatches = rankDeviceSettings("wifi")
        assertTrue(wifiMatches.any { it.id == "wifi" })
        assertEquals("wifi", wifiMatches.first().id)

        val displayMatches = rankDeviceSettings("refresh rate")
        assertTrue(displayMatches.any { it.id == "display" })

        val stillMatches = rankStillSettings("universal backdrop")
        assertTrue(stillMatches.any { it.tab == SettingsTab.APPEARANCE })
    }

    @Test
    fun quickSearchOverlay_searchesDeviceSettingsStillSettingsMathAndApps() {
        var launchedApp: LauncherAppInfo? = null
        var openedTab: SettingsTab? = null
        var dismissed = false

        composeTestRule.setContent {
            QuickSearchOverlay(
                apps = sampleApps,
                preferences = LauncherPreferences(),
                externalIconMap = emptyMap(),
                onLaunchApp = { launchedApp = it },
                onDismiss = { dismissed = true },
                onOpenSettingsTab = { openedTab = it }
            )
        }

        // Empty state shows quick device setting chips and quick apps
        composeTestRule.onNodeWithTag("quick_search_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_search_chip_wifi").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_search_app_com.example.camera").assertIsDisplayed()

        // Searching "bluetooth" surfaces Bluetooth device setting + web shortcuts
        val input = composeTestRule.onNodeWithTag("quick_search_input")
        input.performTextInput("bluetooth")
        composeTestRule.onNodeWithTag("quick_search_setting_bluetooth").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_search_web_google").assertIsDisplayed()

        // Searching math expression shows live calculator card
        input.performTextClearance()
        input.performTextInput("24 * 15")
        composeTestRule.onNodeWithTag("quick_search_calc_result").assertIsDisplayed()
        composeTestRule.onNodeWithText("= 360").assertIsDisplayed()

        // Searching domain shows direct URL opener
        input.performTextClearance()
        input.performTextInput("github.com")
        composeTestRule.onNodeWithTag("quick_search_open_url").assertIsDisplayed()

        // Searching Still setting tab jumps straight to Appearance tab
        input.performTextClearance()
        input.performTextInput("universal backdrop")
        composeTestRule.onNodeWithTag("quick_search_still_still_appearance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_search_still_still_appearance").performClick()
        assertEquals(SettingsTab.APPEARANCE, openedTab)
        assertTrue(dismissed)

        // Searching an app launches it
        dismissed = false
        input.performTextClearance()
        input.performTextInput("cam")
        composeTestRule.onNodeWithTag("quick_search_app_com.example.camera").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_search_app_com.example.camera").performClick()
        assertEquals("com.example.camera", launchedApp?.key?.packageName)
        assertTrue(dismissed)
    }
}
