package com.trousse

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.trousse.data.PreferencesRepository

private val Context.preferencesStore by preferencesDataStore(name = "preferences")

/** Holds the objects that live as long as the app. */
class TrousseApplication : Application() {
    val preferences by lazy { PreferencesRepository(preferencesStore) }
}
