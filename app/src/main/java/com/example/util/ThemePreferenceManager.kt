package com.example.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val raw: String, val label: String) {
  SYSTEM("system", "Ikuti Sistem"),
  LIGHT("light", "Terang"),
  DARK("dark", "Gelap");

  companion object {
    fun fromRaw(raw: String?): ThemeMode =
      entries.firstOrNull { it.raw == raw } ?: SYSTEM
  }
}

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "guyub_theme_prefs"
)

object ThemePreferenceManager {
  private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

  fun observeThemeMode(context: Context): Flow<ThemeMode> =
    context.applicationContext.themeDataStore.data.map { prefs ->
      ThemeMode.fromRaw(prefs[KEY_THEME_MODE])
    }

  suspend fun setThemeMode(context: Context, mode: ThemeMode) {
    context.applicationContext.themeDataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = mode.raw
    }
  }
}
