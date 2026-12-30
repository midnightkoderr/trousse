package com.trousse.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.trousse.convert.MeasureUnit
import com.trousse.convert.UnitCategory
import com.trousse.tools.Tool
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** The degrees to subtract from what the level measures: lying flat in both directions, and standing on an edge. */
data class LevelOffsets(val x: Float = 0f, val y: Float = 0f, val edge: Float = 0f)

data class UserPreferences(
    val favorites: Set<Tool> = emptySet(),
    val wallpaperColors: Boolean = true,
    /** Corrects the pixel density that the device reports. */
    val rulerScale: Float = 1f,
    val levelOffsets: LevelOffsets = LevelOffsets(),
    val trueNorth: Boolean = false,
    /** Degrees from true north to magnetic north, positive to the east. */
    val declination: Float = 0f,
    /** Decibels to add to what the sound meter measures. */
    val soundOffset: Float = 0f,
    val unitCategory: UnitCategory = UnitCategory.LENGTH,
    /** The unit that the user last converted from in each category, if any. */
    val units: Map<UnitCategory, MeasureUnit> = emptyMap(),
)

class PreferencesRepository(private val store: DataStore<Preferences>) {
    val preferences: Flow<UserPreferences> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { stored ->
            val default = UserPreferences()
            UserPreferences(
                favorites = stored[FAVORITES].orEmpty().mapNotNull(Tool::fromId).toSet(),
                wallpaperColors = stored[WALLPAPER_COLORS] ?: default.wallpaperColors,
                rulerScale = stored[RULER_SCALE] ?: default.rulerScale,
                levelOffsets = LevelOffsets(
                    x = stored[LEVEL_X] ?: default.levelOffsets.x,
                    y = stored[LEVEL_Y] ?: default.levelOffsets.y,
                    edge = stored[LEVEL_EDGE] ?: default.levelOffsets.edge,
                ),
                trueNorth = stored[TRUE_NORTH] ?: default.trueNorth,
                declination = stored[DECLINATION] ?: default.declination,
                soundOffset = stored[SOUND_OFFSET] ?: default.soundOffset,
                unitCategory = UnitCategory.fromId(stored[UNIT_CATEGORY]) ?: default.unitCategory,
                units = UnitCategory.entries.mapNotNull { category ->
                    MeasureUnit.fromId(stored[unitKey(category)])?.let { category to it }
                }.toMap(),
            )
        }

    suspend fun setFavorite(tool: Tool, favorite: Boolean) = edit { stored ->
        val ids = stored[FAVORITES].orEmpty()
        stored[FAVORITES] = if (favorite) ids + tool.id else ids - tool.id
    }

    suspend fun setWallpaperColors(enabled: Boolean) = edit { it[WALLPAPER_COLORS] = enabled }

    suspend fun setRulerScale(scale: Float) = edit { it[RULER_SCALE] = scale }

    suspend fun setLevelOffsets(offsets: LevelOffsets) = edit {
        it[LEVEL_X] = offsets.x
        it[LEVEL_Y] = offsets.y
        it[LEVEL_EDGE] = offsets.edge
    }

    suspend fun setTrueNorth(enabled: Boolean) = edit { it[TRUE_NORTH] = enabled }

    suspend fun setDeclination(degrees: Float) = edit { it[DECLINATION] = degrees }

    suspend fun setSoundOffset(decibels: Float) = edit { it[SOUND_OFFSET] = decibels }

    suspend fun setUnitCategory(category: UnitCategory) = edit { it[UNIT_CATEGORY] = category.id }

    suspend fun setUnit(unit: MeasureUnit) = edit { it[unitKey(unit.category)] = unit.id }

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
        val RULER_SCALE = floatPreferencesKey("ruler_scale")
        val LEVEL_X = floatPreferencesKey("level_x")
        val LEVEL_Y = floatPreferencesKey("level_y")
        val LEVEL_EDGE = floatPreferencesKey("level_edge")
        val TRUE_NORTH = booleanPreferencesKey("true_north")
        val DECLINATION = floatPreferencesKey("declination")
        val SOUND_OFFSET = floatPreferencesKey("sound_offset")
        val UNIT_CATEGORY = stringPreferencesKey("unit_category")

        fun unitKey(category: UnitCategory) = stringPreferencesKey("unit_${category.id}")
    }
}
