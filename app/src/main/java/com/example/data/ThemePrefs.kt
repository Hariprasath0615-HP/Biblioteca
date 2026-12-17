package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.biblioticaDataStore by preferencesDataStore(name = "bibliotica_prefs")

class ThemePrefs(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyReducedMotion = booleanPreferencesKey("reduced_motion")

    val darkThemeFlow: Flow<Boolean?> = context.biblioticaDataStore.data.map { it[keyDarkTheme] }
    val reducedMotionFlow: Flow<Boolean> = context.biblioticaDataStore.data.map { it[keyReducedMotion] ?: false }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.biblioticaDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.biblioticaDataStore.edit { it[keyReducedMotion] = enabled }
    }
}
