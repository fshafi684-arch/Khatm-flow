package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.example.data.TasbihSavedState
import com.example.model.AppLanguage
import com.example.ui.TasbihCounterScreen
import com.example.ui.theme.KhatmFlowTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class TasbihLaunchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tasbihCounterScreen_opensTapsSwitchesSheetsAndMaterialsWithoutCrashing() {
        var lastSaved: TasbihSavedState? = null
        composeRule.setContent {
            KhatmFlowTheme(darkTheme = true) {
                TasbihCounterScreen(
                    language = AppLanguage.AMHARIC,
                    savedState = TasbihSavedState(),
                    onUpdateState = { lastSaved = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("tasbih_counter_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_tap_circle").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue("Expected count >= 1 after tap drop, got $lastSaved", (lastSaved?.count ?: 0) >= 1)

        // Realistic single-bead drag down (+1) and drag up (-1)
        val countBeforeDrag = lastSaved?.count ?: 0
        composeRule.onNodeWithTag("tasbih_counter_screen").performTouchInput { swipeDown() }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue(
            "Expected count increased after dragging bead down, before=$countBeforeDrag after=$lastSaved",
            (lastSaved?.count ?: 0) > countBeforeDrag
        )
        val countAfterDown = lastSaved?.count ?: 0
        composeRule.onNodeWithTag("tasbih_counter_screen").performTouchInput { swipeUp() }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue(
            "Expected count decreased after dragging bead back up, before=$countAfterDown after=$lastSaved",
            (lastSaved?.count ?: 0) < countAfterDown
        )

        // Open Dhikr picker sheet and select Subhanallah
        composeRule.onNodeWithTag("tasbih_dhikr_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_dhikr_option_subhanallah").performClick()
        composeRule.waitForIdle()

        // Open Settings sheet, switch to Amber & Oltu stone, toggle Left hand
        composeRule.onNodeWithTag("tasbih_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_material_amber").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_material_oltu_stone").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_setting_left_hand")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue("Expected leftHanded == true, got $lastSaved", lastSaved?.leftHanded == true)
    }
}
