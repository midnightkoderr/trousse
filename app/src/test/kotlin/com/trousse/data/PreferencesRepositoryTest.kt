package com.trousse.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.trousse.tools.Tool
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val store by lazy {
        PreferenceDataStoreFactory.create { folder.root.resolve("test.preferences_pb") }
    }
    private val repository by lazy { PreferencesRepository(store) }

    @Test
    fun `starts with the defaults and stores changes`() = runBlocking {
        assertEquals(UserPreferences(), repository.preferences.first())

        repository.setFavorite(Tool.LEVEL, true)
        repository.setFavorite(Tool.RULER, true)
        repository.setFavorite(Tool.LEVEL, false)
        repository.setWallpaperColors(false)

        assertEquals(
            UserPreferences(favorites = setOf(Tool.RULER), wallpaperColors = false),
            repository.preferences.first(),
        )
    }

    @Test
    fun `stores the calibration of the tools`() = runBlocking {
        val offsets = LevelOffsets(x = 0.4f, y = -1.2f, edge = 0.1f)
        repository.setRulerScale(1.05f)
        repository.setLevelOffsets(offsets)
        repository.setTrueNorth(true)
        repository.setDeclination(-3.5f)
        repository.setSoundOffset(2.5f)

        assertEquals(
            UserPreferences(
                rulerScale = 1.05f,
                levelOffsets = offsets,
                trueNorth = true,
                declination = -3.5f,
                soundOffset = 2.5f,
            ),
            repository.preferences.first(),
        )
    }

    @Test
    fun `ignores favorites that this version does not know`() = runBlocking {
        store.edit { it[stringSetPreferencesKey("favorites")] = setOf("ruler", "from_the_future") }
        assertEquals(setOf(Tool.RULER), repository.preferences.first().favorites)
    }
}
