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

    @Test
    fun backupRoundTrip_preservesAllProgressAndLeavesLegacyFieldsNull() {
        val original = com.example.domain.KhatmFlowBackupData(
            plan = com.example.domain.PacingCalculator.createDemoPlan("2026-12-28"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(userFirstName = "Amina"),
            simulatedDayOffset = 0,
            readingStreak = com.example.domain.ReadingStreakSavedData(
                completedDatesIso = setOf("2026-12-26", "2026-12-27", "2026-12-28"),
                lastCelebratedDateIso = "2026-12-28"
            ),
            tasbihState = TasbihSavedState(
                phraseIndex = 1,
                count = 17,
                targetCount = 33,
                totalSets = 4,
                materialCode = "amber",
                todayTotal = 83,
                todayDateIso = "2026-12-28",
                countsByDhikrEncoded = "subhanallah=17",
                targetsByDhikrEncoded = "subhanallah=33"
            ),
            readingBookmarks = listOf(
                com.example.domain.ReadingBookmark(
                    id = "page_293",
                    label = "Al-Kahf • p. 293",
                    prayerSlot = null,
                    madaniPage = 293,
                    displayPage = 293,
                    surahNumber = 18,
                    ayahNumber = 1,
                    updatedAtMillis = 123456L
                )
            ),
            recentReads = listOf(
                com.example.domain.RecentReadEntry(
                    madaniPage = 293,
                    surahNumber = 18,
                    surahEnglishName = "Al-Kahf",
                    updatedAtMillis = 123456L
                )
            ),
            duaBookmarkIds = setOf("dua_1", "dua_2"),
            disabledPrayerReminders = setOf("SUNRISE"),
            readNotificationIds = setOf("notif_1")
        )

        val json = com.example.domain.BackupAndGroupHelper.exportToJson(original)
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()

        assertTrue(restored.readingStreak?.completedDatesIso == original.readingStreak?.completedDatesIso)
        assertTrue(restored.tasbihState?.count == 17)
        assertTrue(restored.tasbihState?.todayTotal == 83)
        assertTrue(restored.tasbihState?.materialCode == "amber")
        assertTrue(restored.readingBookmarks?.singleOrNull()?.madaniPage == 293)
        assertTrue(restored.recentReads?.singleOrNull()?.surahNumber == 18)
        assertTrue(restored.duaBookmarkIds == setOf("dua_1", "dua_2"))
        assertTrue(restored.disabledPrayerReminders == setOf("SUNRISE"))
        assertTrue(restored.readNotificationIds == setOf("notif_1"))

        // Legacy v1 backup without new keys parses cleanly with nulls so existing DataStore keys stay intact
        val legacyJson = """{"version":1,"simulatedDayOffset":0,"settings":{}}"""
        val legacyRestored = com.example.domain.BackupAndGroupHelper.importFromJson(legacyJson).getOrThrow()
        assertTrue(legacyRestored.readingStreak == null)
        assertTrue(legacyRestored.tasbihState == null)
        assertTrue(legacyRestored.readingBookmarks == null)
        assertTrue(legacyRestored.duaBookmarkIds == null)
    }

    @Test
    fun tasbihCounterScreen_blocksOverwriteUntilLoadedThenHydratesSavedProgress() {
        var lastSaved: TasbihSavedState? = null
        val isLoadedState = androidx.compose.runtime.mutableStateOf(false)
        val savedStateHolder = androidx.compose.runtime.mutableStateOf(TasbihSavedState())

        composeRule.setContent {
            KhatmFlowTheme(darkTheme = true) {
                TasbihCounterScreen(
                    language = AppLanguage.AMHARIC,
                    savedState = savedStateHolder.value,
                    onUpdateState = { lastSaved = it },
                    onDismiss = {},
                    isLoaded = isLoadedState.value
                )
            }
        }

        // Tap before DataStore finishes loading must NOT persist zeros over user progress
        composeRule.onNodeWithTag("tasbih_tap_circle").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue("Expected no overwrite before hydration, got $lastSaved", lastSaved == null)

        // Deliver real persisted DataStore state and verify next tap increments from saved count (7 -> 8)
        val today = com.example.domain.DateHelper.todayIso()
        composeRule.runOnIdle {
            savedStateHolder.value = TasbihSavedState(
                phraseIndex = 0,
                count = 7,
                targetCount = 33,
                totalSets = 2,
                todayTotal = 42,
                todayDateIso = today
            )
            isLoadedState.value = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_tap_circle").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        assertTrue(
            "Expected count == 8 and todayTotal == 43 after hydration, got $lastSaved",
            lastSaved?.count == 8 && lastSaved?.todayTotal == 43
        )
    }
}
