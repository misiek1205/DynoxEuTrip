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
    fun switchesCountryAndTrailerSpeedLimit() {
        val prefs = InMemoryEuTripPreferences()
        composeRule.setContent {
            EuTripApp(
                catalog = catalog,
                preferences = prefs,
                isDynoxInstalled = false,
                onOpenDynox = {},
            )
        }

        // Default AT car motorway is 130
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("130", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.MODE_TRAILER).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("80", substring = true)

        // Switch to Germany car mode -> no limit
        composeRule.onNodeWithTag("${EuTripTestTags.COUNTRY_CHIP_PREFIX}DE").performClick()
        composeRule.onNodeWithTag(EuTripTestTags.MODE_CAR).performClick()
        composeRule.onNodeWithTag(EuTripTestTags.SPEED_MOTORWAY).assertTextContains("No limit*", substring = true)
    }

    @Test
    fun vignetteCalculatorUpdatesForSwissTrailer() {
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
        composeRule.onNodeWithTag(EuTripTestTags.VIG_TOTAL).assertIsDisplayed()

        // Scroll to CH card and enable it, then scroll back up to trailer switch
        composeRule.onNodeWithTag(EuTripTestTags.LIST_VIGNETTES)
            .performScrollToNode(hasTestTag("${EuTripTestTags.VIG_TOGGLE_PREFIX}CH"))
        composeRule.onNodeWithTag("${EuTripTestTags.VIG_TOGGLE_PREFIX}CH").performClick()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_VIGNETTES)
            .performScrollToNode(hasTestTag(EuTripTestTags.VIG_TRAILER_SWITCH))
        composeRule.onNodeWithTag(EuTripTestTags.VIG_TRAILER_SWITCH).performClick()

        composeRule.onNodeWithTag(EuTripTestTags.LIST_VIGNETTES)
            .performScrollToNode(hasText("+ separate trailer vignette included"))
        composeRule.onNodeWithText("+ separate trailer vignette included").assertIsDisplayed()
    }

    @Test
    fun polishFinesShowsRecidivismAndLicenseSuspensionAlert() {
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

        composeRule.onNodeWithTag(EuTripTestTags.LIST_FINES)
            .performScrollToNode(hasTestTag(EuTripTestTags.FINE_RESULT_AMOUNT))
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertTextContains("3000", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_POINTS).assertTextContains("13", substring = true)
        composeRule.onNodeWithTag(EuTripTestTags.FINE_LICENSE_LOSS_ALERT).assertIsDisplayed()
    }

    @Test
    fun moreScreenHandlesChecklistLanguageAllSisterAppsAndPrivacy() {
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
        composeRule.onNodeWithTag(EuTripTestTags.LIST_FINES)
            .performScrollToNode(hasTestTag(EuTripTestTags.FINE_RESULT_AMOUNT))
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag(EuTripTestTags.LIST_FINES)
            .performScrollToNode(hasTestTag(EuTripTestTags.FINE_RESULT_AMOUNT))
        composeRule.onNodeWithTag(EuTripTestTags.FINE_RESULT_AMOUNT).assertIsDisplayed()
    }
}
