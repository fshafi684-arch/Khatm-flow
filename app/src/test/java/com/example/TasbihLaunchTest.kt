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

        // Realistic single-bead scrub down moves EXACTLY +1 bead, and scrub up moves EXACTLY -1 bead
        val countBeforeDrag = lastSaved?.count ?: 0
        composeRule.onNodeWithTag("tasbih_counter_screen").performTouchInput { swipeDown() }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue(
            "Expected EXACTLY +1 bead after one full swipeDown, before=$countBeforeDrag after=$lastSaved",
            (lastSaved?.count ?: 0) == countBeforeDrag + 1
        )
        val countAfterDown = lastSaved?.count ?: 0
        composeRule.onNodeWithTag("tasbih_counter_screen").performTouchInput { swipeUp() }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue(
            "Expected EXACTLY -1 bead after one full swipeUp, before=$countAfterDown after=$lastSaved",
            (lastSaved?.count ?: 0) == countAfterDown - 1
        )

        // Open Dhikr picker sheet and select Subhanallah
        composeRule.onNodeWithTag("tasbih_dhikr_selector").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_dhikr_option_subhanallah").performClick()
        composeRule.waitForIdle()

        // Open Settings sheet, switch to Amber & Oltu stone, pick target 100, toggle Left hand
        composeRule.onNodeWithTag("tasbih_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_material_amber").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_material_oltu_stone").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_target_100").performClick()
        composeRule.waitForIdle()
        assertTrue("Expected targetCount == 100, got $lastSaved", lastSaved?.targetCount == 100)
        composeRule.onNodeWithTag("tasbih_setting_left_hand")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue("Expected leftHanded == true, got $lastSaved", lastSaved?.leftHanded == true)
    }

    @Test
    fun strandEngine_nonCountingDividersAndStartEndImame_andBarSegmentation() {
        // Starter and end imame only, no counting for imame or flat disk dividers
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(0, 33) == com.example.ui.StrandPiece.IMAME
        )
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(33, 33) == com.example.ui.StrandPiece.BEAD
        )
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(34, 33) == com.example.ui.StrandPiece.IMAME
        )
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(0, 33) == 0)
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(33, 33) == 33)
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(34, 33) == 33)

        // 99-bead Salah dhikr: flat disk dividers at 34 and 68 do NOT count; end imame at 102 does NOT count
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(34, 99) == com.example.ui.StrandPiece.DISK_DIVIDER
        )
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(33, 99) == 33)
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(34, 99) == 33)
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(35, 99) == 34)
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(68, 99) == com.example.ui.StrandPiece.DISK_DIVIDER
        )
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(68, 99) == 66)
        assertTrue(
            com.example.ui.TasbihStrandEngine.pieceAtSlot(102, 99) == com.example.ui.StrandPiece.IMAME
        )
        assertTrue(com.example.ui.TasbihStrandEngine.countForSlot(102, 99) == 99)

        // Progress bar broken ONLY for After prayer 3x33 ritual
        val afterPrayer = com.example.ui.TasbihDhikrCatalog.items.first { it.isAfterPrayerRitual }
        val laIlaha = com.example.ui.TasbihDhikrCatalog.items.first { it.id == "la_ilaha_illallah" }
        val subhanallah = com.example.ui.TasbihDhikrCatalog.items.first { it.id == "subhanallah" }
        assertTrue(
            com.example.ui.TasbihStrandEngine.displayState(afterPrayer, 40, AppLanguage.ENGLISH).segmentFractions.size == 3
        )
        assertTrue(
            com.example.ui.TasbihStrandEngine.displayState(laIlaha, 7, AppLanguage.ENGLISH).segmentFractions.size == 1
        )
        assertTrue(
            com.example.ui.TasbihStrandEngine.displayState(subhanallah, 12, AppLanguage.ENGLISH).segmentFractions.size == 1
        )
        assertTrue(
            com.example.ui.TasbihStrandEngine.displayState(laIlaha, 5, AppLanguage.ENGLISH, targetOverride = 0).segmentFractions.isEmpty()
        )

        // Round beads continue behind the pointed starter imame (at start) and beyond the ending imame (at end)
        val startLower = com.example.ui.TasbihStrandEngine.lowerStackBySlot(0, 33)
        assertTrue(startLower.size >= 4)
        assertTrue(startLower[0] == com.example.ui.StrandPiece.IMAME)
        assertTrue(startLower[1] == com.example.ui.StrandPiece.BEAD)
        assertTrue(startLower[2] == com.example.ui.StrandPiece.BEAD)

        val endUpper = com.example.ui.TasbihStrandEngine.upperStackBySlot(34, 33)
        assertTrue(endUpper.size >= 4)
        assertTrue(endUpper.all { it == com.example.ui.StrandPiece.BEAD })

        val endLower = com.example.ui.TasbihStrandEngine.lowerStackBySlot(34, 33)
        assertTrue(endLower.size >= 4)
        assertTrue(endLower[0] == com.example.ui.StrandPiece.IMAME)
        assertTrue(endLower[1] == com.example.ui.StrandPiece.BEAD)
        assertTrue(endLower[2] == com.example.ui.StrandPiece.BEAD)
    }
}
