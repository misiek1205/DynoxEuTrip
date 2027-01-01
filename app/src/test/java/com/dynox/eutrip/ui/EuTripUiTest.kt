package com.dynox.eutrip.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.dynox.eutrip.data.InMemoryEuTripPreferences
import com.dynox.eutrip.domain.EuTripCatalog
import com.dynox.eutrip.domain.EuTripCatalogParser
import com.dynox.eutrip.ui.components.EuTripTestTags
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class EuTripUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var catalog: EuTripCatalog

    @Before
    fun setUp() {
        val raw = File("src/main/assets/eu_trip_catalog.json").readText()
        catalog = EuTripCatalogParser.parse(raw)
    }

    @Test
    fun switchesCountryViaBottomSheetAndTrailerSpeedLimit() {
        val prefs = InMemoryEuTripPreferences()
        composeRule.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        // Default pinned selector shows Poland and motorway 140
        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_SELECTOR_CARD).assertTextContains("Poland", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("140", substring = true)

        // Open bottom sheet picker and pick Austria
        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_SELECTOR_CARD).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_PICKER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag("${EuTripTestTags.COUNTRY_OPTION_PREFIX}AT").performClick()

        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_SELECTOR_CARD).assertTextContains("Austria", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("130", substring = true)

        composeRule.onNodeWithTag(EuTripTestTags.MODE_TRAILER).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("80", substring = true)

        // Open bottom sheet picker again and pick Germany -> car mode -> no limit + footnote
        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_SELECTOR_CARD).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_PICKER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag("${EuTripTestTags.COUNTRY_OPTION_PREFIX}DE").performClick()
        composeRule.onNodeWithTag(EuTripTestTags.MODE_CAR).performClick()

        composeRule.onNodeWithTag(EuTripTestTags.COUNTRY_SELECTOR_CARD).assertTextContains("Germany", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("No limit*", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_NO_LIMIT_NOTE).assertIsDisplayed()
    }

    @Test
    fun vignetteCalculatorUpdatesPinnedTotalForSwissTrailerAndResets() {
        val prefs = InMemoryEuTripPreferences()
        composeRule.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(EuTripTestTags.NAV_VIGNETTES).performClick()
        // Total is pinned and immediately visible
        composeRule.onNodeWithTag(EuTripTestTags.VIG_TOTAL).assertIsDisplayed()

        // Scroll to CH card and enable it, then toggle pinned trailer switch
        composeRule.onNodeWithTag(EuTripTestTags.LIST_VIGNETTES)
            .performScrollToNode(hasTestTag("${EuTripTestTags.VIG_TOGGLE_PREFIX}CH"))
        composeRule.onNodeWithTag("${EuTripTestTags.VIG_TOGGLE_PREFIX}CH").performClick()
        composeRule.onNodeWithTag(EuTripTestTags.VIG_TRAILER_SWITCH).performClick()

        composeRule.onNodeWithText("+ separate trailer vignette included").assertIsDisplayed()

        // Reset clears selected countries and displays empty prompt
        composeRule.onNodeWithTag(EuTripTestTags.VIG_RESET_BTN).performClick()
        composeRule.onNodeWithText("Tap countries below to estimate your route vignette cost.").assertIsDisplayed()
    }

    @Test
    fun polishFinesUpdatesPinnedResultWithRecidivismAndSuspension() {
        val prefs = InMemoryEuTripPreferences()
        composeRule.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(EuTripTestTags.NAV_FINES).performClick()
        composeRule.onNodeWithTag("${EuTripTestTags.FINE_BRACKET_PREFIX}u60").performClick()
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RECIDIVISM_SWITCH).performClick()

        // Pinned result updates immediately without scrolling
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertTextContains("3000", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_POINTS).assertTextContains("13", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.FINE_LICENSE_LOSS_ALERT).assertIsDisplayed()
    }

    @Test
    fun moreScreenHandlesChecklistResetLanguageSisterAppsAndPrivacy() {
        val prefs = InMemoryEuTripPreferences()
        composeRule.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = true,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(EuTripTestTags.NAV_MORE).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_HEADER).assertTextContains("0 / 8", substring = true)
        composeRule.onNodeWithTag("${EuTripTestTags.CHECKLIST_ITEM_PREFIX}docs").performClick()
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_HEADER).assertTextContains("1 / 8", substring = true)

        // Reset checklist back to 0 / 8
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_RESET_BTN).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_HEADER).assertTextContains("0 / 8", substring = true)

        // Switch PL -> DE -> EN
        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.LANG_PL))
        composeRule.onNodeWithTag(EuTripTestTags.LANG_PL).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.CHECKLIST_HEADER))
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_HEADER).assertTextContains("Przed trasą", substring = true)

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.LANG_DE))
        composeRule.onNodeWithTag(EuTripTestTags.LANG_DE).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.CHECKLIST_HEADER))
        composeRule.onNodeWithTag(EuTripTestTags.CHECKLIST_HEADER).assertTextContains("Vor der Abfahrt", substring = true)

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.LANG_EN))
        composeRule.onNodeWithTag(EuTripTestTags.LANG_EN).performClick()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasText("Dynox Crash Report PDF"))
        composeRule.onNodeWithText("Dynox Crash Report PDF").assertIsDisplayed()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.PRIVACY_ROW))
        composeRule.onNodeWithTag(EuTripTestTags.PRIVACY_ROW).assertIsDisplayed()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasTestTag(EuTripTestTags.OFFICIAL_EU_SOURCE_ROW))
        composeRule.onNodeWithTag(EuTripTestTags.OFFICIAL_EU_SOURCE_ROW).assertIsDisplayed()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_MORE)
            .performScrollToNode(hasText("does NOT represent any government entity", substring = true))
        composeRule.onNodeWithText("does NOT represent any government entity", substring = true).assertIsDisplayed()
    }

    @Test
    fun restoresActiveTabAcrossStateRecreation() {
        val restorationTester = StateRestorationTester(composeRule)
        val prefs = InMemoryEuTripPreferences()
        restorationTester.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        composeRule.onNodeWithTag(EuTripTestTags.NAV_FINES).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertIsDisplayed()
    }
}
