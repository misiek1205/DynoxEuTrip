package com.dynox.eutrip.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.dynox.eutrip.R
import com.dynox.eutrip.data.AppLanguageMode
import com.dynox.eutrip.data.EuTripPreferences
import com.dynox.eutrip.data.UserPreferences
import com.dynox.eutrip.domain.AppLang
import com.dynox.eutrip.domain.EuTripCatalog
import com.dynox.eutrip.ui.components.EuTripTestTags
import com.dynox.eutrip.ui.screens.CountriesScreen
import com.dynox.eutrip.ui.screens.FinesScreen
import com.dynox.eutrip.ui.screens.MoreScreen
import com.dynox.eutrip.ui.screens.VignettesScreen
import com.dynox.eutrip.ui.theme.EuTripTheme
import kotlinx.coroutines.launch
import java.util.Locale

enum class EuTripTab {
    COUNTRIES,
    VIGNETTES,
    FINES,
    MORE,
}

@Composable
fun EuTripApp(
    catalog: EuTripCatalog,
    preferences: EuTripPreferences,
    isDynoxInstalled: Boolean,
    onOpenDynox: () -> Unit,
) {
    val prefs by preferences.preferences.collectAsState(initial = UserPreferences())
    val scope = rememberCoroutineScope()

    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val activityResultOwner = LocalActivityResultRegistryOwner.current
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current

    val systemLang = baseConfig.locales.get(0).language.lowercase(Locale.ROOT)
    val lang = when (prefs.languageMode) {
        AppLanguageMode.PL -> AppLang.PL
        AppLanguageMode.EN -> AppLang.EN
        AppLanguageMode.DE -> AppLang.DE
        AppLanguageMode.SYSTEM -> when (systemLang) {
            "pl" -> AppLang.PL
            "de" -> AppLang.DE
            else -> AppLang.EN
        }
    }

    val localizedContext = remember(baseContext, baseConfig, prefs.languageMode) {
        when (prefs.languageMode) {
            AppLanguageMode.SYSTEM -> baseContext
            AppLanguageMode.PL -> {
                val cfg = Configuration(baseConfig).apply { setLocale(Locale.forLanguageTag("pl")) }
                baseContext.createConfigurationContext(cfg)
            }
            AppLanguageMode.EN -> {
                val cfg = Configuration(baseConfig).apply { setLocale(Locale.ENGLISH) }
                baseContext.createConfigurationContext(cfg)
            }
            AppLanguageMode.DE -> {
                val cfg = Configuration(baseConfig).apply { setLocale(Locale.GERMAN) }
                baseContext.createConfigurationContext(cfg)
            }
        }
    }

    var activeTabName by rememberSaveable { mutableStateOf(EuTripTab.COUNTRIES.name) }
    val activeTab = runCatching { EuTripTab.valueOf(activeTabName) }.getOrDefault(EuTripTab.COUNTRIES)

    val providers = buildList<ProvidedValue<*>> {
        add(LocalContext provides localizedContext)
        add(LocalResources provides localizedContext.resources)
        add(LocalConfiguration provides localizedContext.resources.configuration)
        if (activityResultOwner != null) add(LocalActivityResultRegistryOwner provides activityResultOwner)
        if (backDispatcherOwner != null) add(LocalOnBackPressedDispatcherOwner provides backDispatcherOwner)
    }.toTypedArray()

    CompositionLocalProvider(*providers) {
        EuTripTheme(themeMode = prefs.themeMode, textSizeMode = prefs.textSizeMode) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = activeTab == EuTripTab.COUNTRIES,
                            onClick = { activeTabName = EuTripTab.COUNTRIES.name },
                            icon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_countries), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(EuTripTestTags.NAV_COUNTRIES),
                        )
                        NavigationBarItem(
                            selected = activeTab == EuTripTab.VIGNETTES,
                            onClick = { activeTabName = EuTripTab.VIGNETTES.name },
                            icon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_vignettes), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(EuTripTestTags.NAV_VIGNETTES),
                        )
                        NavigationBarItem(
                            selected = activeTab == EuTripTab.FINES,
                            onClick = { activeTabName = EuTripTab.FINES.name },
                            icon = { Icon(Icons.Rounded.Gavel, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_fines), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(EuTripTestTags.NAV_FINES),
                        )
                        NavigationBarItem(
                            selected = activeTab == EuTripTab.MORE,
                            onClick = { activeTabName = EuTripTab.MORE.name },
                            icon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_more), maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag(EuTripTestTags.NAV_MORE),
                        )
                    }
                },
            ) { innerPadding ->
                when (activeTab) {
                    EuTripTab.COUNTRIES -> CountriesScreen(
                        catalog = catalog,
                        selectedCountryCode = prefs.selectedCountryCode,
                        lang = lang,
                        onSelectCountry = { scope.launch { preferences.setSelectedCountryCode(it) } },
                        onGoToVignettes = { activeTabName = EuTripTab.VIGNETTES.name },
                        modifier = Modifier.padding(innerPadding),
                    )
                    EuTripTab.VIGNETTES -> VignettesScreen(
                        catalog = catalog,
                        selectedCountryCodes = prefs.vignetteCountryCodes,
                        lang = lang,
                        onToggleCountry = { scope.launch { preferences.toggleVignetteCountry(it) } },
                        onClearCountries = { scope.launch { preferences.clearVignetteCountries() } },
                        modifier = Modifier.padding(innerPadding),
                    )
                    EuTripTab.FINES -> FinesScreen(
                        catalog = catalog,
                        lang = lang,
                        modifier = Modifier.padding(innerPadding),
                    )
                    EuTripTab.MORE -> MoreScreen(
                        catalog = catalog,
                        prefs = prefs,
                        lang = lang,
                        isDynoxInstalled = isDynoxInstalled,
                        onOpenDynox = onOpenDynox,
                        onToggleChecklist = { scope.launch { preferences.toggleChecklistItem(it) } },
                        onClearChecklist = { scope.launch { preferences.clearChecklist() } },
                        onThemeChange = { scope.launch { preferences.setThemeMode(it) } },
                        onTextSizeChange = { scope.launch { preferences.setTextSizeMode(it) } },
                        onLanguageChange = { scope.launch { preferences.setLanguageMode(it) } },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
