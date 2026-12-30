package com.trousse

import android.app.Application
import android.content.Context
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.CameraXConfig
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.trousse.alarm.AlarmRepository
import com.trousse.alarm.Alarms
import com.trousse.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.preferencesStore by preferencesDataStore(name = "preferences")

/** Holds the objects that live as long as the app. */
class TrousseApplication : Application(), CameraXConfig.Provider {
    /** For work that has to finish even if the screen or service that started it is gone. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Not available before the first unlock after a restart. */
    val preferences by lazy { PreferencesRepository(preferencesStore) }

    /** In the storage that can be read before the first unlock, because alarms have to ring then as well. */
    val alarms by lazy {
        val files = createDeviceProtectedStorageContext().filesDir
        val store = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { files.resolve("alarms.preferences_pb") }
        Alarms(this, AlarmRepository(store))
    }

    /** Otherwise CameraX looks for this in a component that Android hides before the first unlock. */
    override fun getCameraXConfig(): CameraXConfig = Camera2Config.defaultConfig()
}
