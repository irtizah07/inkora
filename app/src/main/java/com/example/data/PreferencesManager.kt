package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.inkoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "inkora_prefs")

data class InkoraPreferences(
  val isDarkTheme: Boolean = true,
  val onboardingCompleted: Boolean = false,
  val fontSizePreset: String = "MEDIUM",
  val defaultNoteColor: String = "DEFAULT",
  val defaultNoteFontSize: String = "MEDIUM",
  val defaultThreadColor: String = "#2563EB",
  val defaultPinColor: String = "#38BDF8",
  val gridVisible: Boolean = true,
)

class PreferencesManager(context: Context) {
  private val appContext = context.applicationContext
  private val dataStore = appContext.inkoraDataStore
  private val bootPrefs = appContext.getSharedPreferences("inkora_boot_cache", Context.MODE_PRIVATE)

  private object Keys {
    val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val FONT_SIZE_PRESET = stringPreferencesKey("font_size_preset")
    val DEFAULT_NOTE_COLOR = stringPreferencesKey("default_note_color")
    val DEFAULT_NOTE_FONT_SIZE = stringPreferencesKey("default_note_font_size")
    val DEFAULT_THREAD_COLOR = stringPreferencesKey("default_thread_color")
    val DEFAULT_PIN_COLOR = stringPreferencesKey("default_pin_color")
    val GRID_VISIBLE = booleanPreferencesKey("grid_visible")
  }

  /** Fast synchronous read so startup avoids flashing the wrong theme or onboarding screen. */
  fun getInitialSnapshot(): InkoraPreferences =
    InkoraPreferences(
      isDarkTheme = bootPrefs.getBoolean("is_dark_theme", true),
      onboardingCompleted = bootPrefs.getBoolean("onboarding_completed", false),
      fontSizePreset = bootPrefs.getString("font_size_preset", "MEDIUM") ?: "MEDIUM",
      defaultNoteColor = bootPrefs.getString("default_note_color", "DEFAULT") ?: "DEFAULT",
      defaultNoteFontSize = bootPrefs.getString("default_note_font_size", "MEDIUM") ?: "MEDIUM",
      defaultThreadColor = bootPrefs.getString("default_thread_color", "#2563EB") ?: "#2563EB",
      defaultPinColor = bootPrefs.getString("default_pin_color", "#38BDF8") ?: "#38BDF8",
      gridVisible = bootPrefs.getBoolean("grid_visible", true),
    )

  val preferencesFlow: Flow<InkoraPreferences> =
    dataStore.data.map { prefs ->
      InkoraPreferences(
        isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: bootPrefs.getBoolean("is_dark_theme", true),
        onboardingCompleted =
          prefs[Keys.ONBOARDING_COMPLETED] ?: bootPrefs.getBoolean("onboarding_completed", false),
        fontSizePreset =
          prefs[Keys.FONT_SIZE_PRESET]
            ?: bootPrefs.getString("font_size_preset", "MEDIUM")
            ?: "MEDIUM",
        defaultNoteColor =
          prefs[Keys.DEFAULT_NOTE_COLOR]
            ?: bootPrefs.getString("default_note_color", "DEFAULT")
            ?: "DEFAULT",
        defaultNoteFontSize =
          prefs[Keys.DEFAULT_NOTE_FONT_SIZE]
            ?: bootPrefs.getString("default_note_font_size", "MEDIUM")
            ?: "MEDIUM",
        defaultThreadColor =
          prefs[Keys.DEFAULT_THREAD_COLOR]
            ?: bootPrefs.getString("default_thread_color", "#2563EB")
            ?: "#2563EB",
        defaultPinColor =
          prefs[Keys.DEFAULT_PIN_COLOR]
            ?: bootPrefs.getString("default_pin_color", "#38BDF8")
            ?: "#38BDF8",
        gridVisible = prefs[Keys.GRID_VISIBLE] ?: bootPrefs.getBoolean("grid_visible", true),
      )
    }

  suspend fun setDarkTheme(isDark: Boolean) {
    bootPrefs.edit().putBoolean("is_dark_theme", isDark).apply()
    dataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    bootPrefs.edit().putBoolean("onboarding_completed", completed).apply()
    dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setFontSizePreset(preset: String) {
    bootPrefs.edit().putString("font_size_preset", preset).apply()
    dataStore.edit { it[Keys.FONT_SIZE_PRESET] = preset }
  }

  suspend fun setDefaultNoteColor(colorKey: String) {
    bootPrefs.edit().putString("default_note_color", colorKey).apply()
    dataStore.edit { it[Keys.DEFAULT_NOTE_COLOR] = colorKey }
  }

  suspend fun setDefaultNoteFontSize(preset: String) {
    bootPrefs.edit().putString("default_note_font_size", preset).apply()
    dataStore.edit { it[Keys.DEFAULT_NOTE_FONT_SIZE] = preset }
  }

  suspend fun setDefaultThreadColor(hex: String) {
    bootPrefs.edit().putString("default_thread_color", hex).apply()
    dataStore.edit { it[Keys.DEFAULT_THREAD_COLOR] = hex }
  }

  suspend fun setDefaultPinColor(hex: String) {
    bootPrefs.edit().putString("default_pin_color", hex).apply()
    dataStore.edit { it[Keys.DEFAULT_PIN_COLOR] = hex }
  }

  suspend fun setGridVisible(visible: Boolean) {
    bootPrefs.edit().putBoolean("grid_visible", visible).apply()
    dataStore.edit { it[Keys.GRID_VISIBLE] = visible }
  }

  suspend fun applyRestoredPreferences(prefs: InkoraPreferences) {
    bootPrefs
      .edit()
      .putBoolean("is_dark_theme", prefs.isDarkTheme)
      .putBoolean("onboarding_completed", prefs.onboardingCompleted)
      .putString("font_size_preset", prefs.fontSizePreset)
      .putString("default_note_color", prefs.defaultNoteColor)
      .putString("default_note_font_size", prefs.defaultNoteFontSize)
      .putString("default_thread_color", prefs.defaultThreadColor)
      .putString("default_pin_color", prefs.defaultPinColor)
      .putBoolean("grid_visible", prefs.gridVisible)
      .apply()
    dataStore.edit {
      it[Keys.IS_DARK_THEME] = prefs.isDarkTheme
      it[Keys.ONBOARDING_COMPLETED] = prefs.onboardingCompleted
      it[Keys.FONT_SIZE_PRESET] = prefs.fontSizePreset
      it[Keys.DEFAULT_NOTE_COLOR] = prefs.defaultNoteColor
      it[Keys.DEFAULT_NOTE_FONT_SIZE] = prefs.defaultNoteFontSize
      it[Keys.DEFAULT_THREAD_COLOR] = prefs.defaultThreadColor
      it[Keys.DEFAULT_PIN_COLOR] = prefs.defaultPinColor
      it[Keys.GRID_VISIBLE] = prefs.gridVisible
    }
  }
}
