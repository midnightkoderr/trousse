package com.trousse.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.trousse.tools.Tool
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

data class UserPreferences(
    val favorites: Set<Tool> = emptySet(),
    val wallpaperColors: Boolean = true,
)

class PreferencesRepository(private val store: DataStore<Preferences>) {
    val preferences: Flow<UserPreferences> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { stored ->
            val default = UserPreferences()
            UserPreferences(
                favorites = stored[FAVORITES].orEmpty().mapNotNull(Tool::fromId).toSet(),
                wallpaperColors = stored[WALLPAPER_COLORS] ?: default.wallpaperColors,
            )
        }

    suspend fun setFavorite(tool: Tool, favorite: Boolean) = edit { stored ->
        val ids = stored[FAVORITES].orEmpty()
        stored[FAVORITES] = if (favorite) ids + tool.id else ids - tool.id
    }

    suspend fun setWallpaperColors(enabled: Boolean) = edit { it[WALLPAPER_COLORS] = enabled }

    private suspend fun edit(change: (MutablePreferences) -> Unit) {
        try {
            store.edit { change(it) }
        } catch (_: IOException) {
            // The storage is full or broken: the old value stays, which the screen shows as well
        }
    }

    private companion object {
        val FAVORITES = stringSetPreferencesKey("favorites")
        val WALLPAPER_COLORS = booleanPreferencesKey("wallpaper_colors")
    }
}
