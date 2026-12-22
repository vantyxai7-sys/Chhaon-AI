package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chhaonDataStore by preferencesDataStore(name = "chhaon_preferences")

enum class UnitSystem(val label: String) {
    METRIC("Metric (m, km)"),
    IMPERIAL("Imperial (ft, mi)")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "en",
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val countryCode: String = "IN",
    val city: String = "Pune"
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val CITY = stringPreferencesKey("city")
    }

    val preferences: Flow<UserPreferences> = context.chhaonDataStore.data.map { prefs ->
        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM
        val units = UnitSystem.entries.firstOrNull { it.name == prefs[Keys.UNIT_SYSTEM] } ?: UnitSystem.METRIC
        UserPreferences(
            themeMode = theme,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            unitSystem = units,
            countryCode = prefs[Keys.COUNTRY_CODE] ?: "IN",
            city = prefs[Keys.CITY] ?: "Pune"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.chhaonDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(code: String) {
        context.chhaonDataStore.edit { it[Keys.LANGUAGE] = if (code == "hi") "hi" else "en" }
    }

    suspend fun setUnitSystem(unit: UnitSystem) {
        context.chhaonDataStore.edit { it[Keys.UNIT_SYSTEM] = unit.name }
    }

    suspend fun setLocation(countryCode: String, city: String) {
        context.chhaonDataStore.edit {
            it[Keys.COUNTRY_CODE] = countryCode
            it[Keys.CITY] = city
        }
    }
}
