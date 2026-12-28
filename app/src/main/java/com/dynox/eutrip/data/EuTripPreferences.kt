package com.dynox.eutrip.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

enum class AppThemeMode { SYSTEM, DARK, LIGHT }
enum class AppTextSizeMode { STANDARD, LARGE }
enum class AppLanguageMode { SYSTEM, PL, EN, DE }

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val textSizeMode: AppTextSizeMode = AppTextSizeMode.STANDARD,
    val languageMode: AppLanguageMode = AppLanguageMode.SYSTEM,
    val selectedCountryCode: String = "PL",
    val vignetteCountryCodes: Set<String> = setOf("CZ", "AT", "SI"),
    val checkedChecklistIds: Set<String> = emptySet(),
)

interface EuTripPreferences {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setTextSizeMode(mode: AppTextSizeMode)
    suspend fun setLanguageMode(mode: AppLanguageMode)
    suspend fun setSelectedCountryCode(code: String)
    suspend fun toggleVignetteCountry(code: String)
    suspend fun clearVignetteCountries()
    suspend fun toggleChecklistItem(id: String)
    suspend fun clearChecklist()
}

private val Context.euTripDataStore: DataStore<Preferences> by preferencesDataStore(name = "dynox_eutrip_prefs")

class DataStoreEuTripPreferences(private val context: Context) : EuTripPreferences {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val TEXT_SIZE = stringPreferencesKey("text_size_mode")
        val LANGUAGE = stringPreferencesKey("language_mode")
        val SELECTED_COUNTRY = stringPreferencesKey("selected_country_code")
        val VIGNETTE_COUNTRIES = stringSetPreferencesKey("vignette_country_codes")
        val CHECKLIST = stringSetPreferencesKey("checklist_checked_ids")
    }

    override val preferences: Flow<UserPreferences> = context.euTripDataStore.data.map { p ->
        UserPreferences(
            themeMode = runCatching { AppThemeMode.valueOf(p[Keys.THEME].orEmpty()) }
                .getOrDefault(AppThemeMode.DARK),
            textSizeMode = runCatching { AppTextSizeMode.valueOf(p[Keys.TEXT_SIZE].orEmpty()) }
                .getOrDefault(AppTextSizeMode.STANDARD),
            languageMode = runCatching { AppLanguageMode.valueOf(p[Keys.LANGUAGE].orEmpty()) }
                .getOrDefault(AppLanguageMode.SYSTEM),
            selectedCountryCode = p[Keys.SELECTED_COUNTRY]?.takeIf { it.isNotBlank() } ?: "PL",
            vignetteCountryCodes = p[Keys.VIGNETTE_COUNTRIES] ?: setOf("CZ", "AT", "SI"),
            checkedChecklistIds = p[Keys.CHECKLIST].orEmpty(),
        )
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.euTripDataStore.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setTextSizeMode(mode: AppTextSizeMode) {
        context.euTripDataStore.edit { it[Keys.TEXT_SIZE] = mode.name }
    }

    override suspend fun setLanguageMode(mode: AppLanguageMode) {
        context.euTripDataStore.edit { it[Keys.LANGUAGE] = mode.name }
    }

    override suspend fun setSelectedCountryCode(code: String) {
        context.euTripDataStore.edit { it[Keys.SELECTED_COUNTRY] = code }
    }

    override suspend fun toggleVignetteCountry(code: String) {
        context.euTripDataStore.edit { prefs ->
            val current = (prefs[Keys.VIGNETTE_COUNTRIES] ?: setOf("CZ", "AT", "SI")).toMutableSet()
            if (!current.add(code)) current.remove(code)
            prefs[Keys.VIGNETTE_COUNTRIES] = current
        }
    }

    override suspend fun clearVignetteCountries() {
        context.euTripDataStore.edit { prefs ->
            prefs[Keys.VIGNETTE_COUNTRIES] = emptySet()
        }
    }

    override suspend fun toggleChecklistItem(id: String) {
        context.euTripDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKLIST].orEmpty().toMutableSet()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.CHECKLIST] = current
        }
    }

    override suspend fun clearChecklist() {
        context.euTripDataStore.edit { prefs ->
            prefs[Keys.CHECKLIST] = emptySet()
        }
    }
}

class InMemoryEuTripPreferences(initial: UserPreferences = UserPreferences()) : EuTripPreferences {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setThemeMode(mode: AppThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setTextSizeMode(mode: AppTextSizeMode) {
        state.value = state.value.copy(textSizeMode = mode)
    }

    override suspend fun setLanguageMode(mode: AppLanguageMode) {
        state.value = state.value.copy(languageMode = mode)
    }

    override suspend fun setSelectedCountryCode(code: String) {
        state.value = state.value.copy(selectedCountryCode = code)
    }

    override suspend fun toggleVignetteCountry(code: String) {
        val next = state.value.vignetteCountryCodes.toMutableSet()
        if (!next.add(code)) next.remove(code)
        state.value = state.value.copy(vignetteCountryCodes = next)
    }

    override suspend fun clearVignetteCountries() {
        state.value = state.value.copy(vignetteCountryCodes = emptySet())
    }

    override suspend fun toggleChecklistItem(id: String) {
        val next = state.value.checkedChecklistIds.toMutableSet()
        if (!next.add(id)) next.remove(id)
        state.value = state.value.copy(checkedChecklistIds = next)
    }

    override suspend fun clearChecklist() {
        state.value = state.value.copy(checkedChecklistIds = emptySet())
    }
}
