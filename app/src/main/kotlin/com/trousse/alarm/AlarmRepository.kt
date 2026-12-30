package com.trousse.alarm

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Stores the alarms, sorted by their time. */
class AlarmRepository(private val store: DataStore<Preferences>) {
    val alarms: Flow<List<Alarm>> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { decode(it[ALARMS]) }

    /** Stores [alarm], with a new id if it has none. Returns it as stored, or null if the storage fails. */
    suspend fun save(alarm: Alarm): Alarm? {
        var saved = alarm
        val worked = edit { alarms ->
            if (alarm.id == 0) saved = alarm.copy(id = (alarms.maxOfOrNull { it.id } ?: 0) + 1)
            alarms.filter { it.id != saved.id } + saved
        }
        return saved.takeIf { worked }
    }

    /** Returns the changed alarm, or null if there is none or the storage fails. */
    suspend fun update(id: Int, change: (Alarm) -> Alarm): Alarm? {
        var changed: Alarm? = null
        val worked = edit { alarms ->
            changed = alarms.find { it.id == id }?.let(change)
            alarms.map { alarm -> changed?.takeIf { it.id == alarm.id } ?: alarm }
        }
        return changed.takeIf { worked }
    }

    suspend fun delete(id: Int): Boolean = edit { alarms -> alarms.filter { it.id != id } }

    private suspend fun edit(change: (List<Alarm>) -> List<Alarm>): Boolean = try {
        store.edit { stored -> stored[ALARMS] = encode(change(decode(stored[ALARMS])).sortedBy { it.time }) }
        true
    } catch (_: IOException) {
        false
    }

    private companion object {
        val ALARMS = stringPreferencesKey("alarms")

        fun encode(alarms: List<Alarm>): String = JSONArray(alarms.map(::encode)).toString()

        fun encode(alarm: Alarm): JSONObject = JSONObject()
            .put("id", alarm.id)
            .put("time", alarm.time.toSecondOfDay())
            .put("days", JSONArray(alarm.days.map { it.value }))
            .put("label", alarm.label)
            .put("sound", alarm.sound)
            .put("vibrate", alarm.vibrate)
            .put("rampSeconds", alarm.rampSeconds)
            .put("snoozeLimit", alarm.snoozeLimit)
            .put("timeoutMinutes", alarm.timeoutMinutes)
            .put("salt", alarm.code?.salt)
            .put("hash", alarm.code?.hash)
            .put("codeTested", alarm.codeTested)
            .put("enabled", alarm.enabled)
            .put("snoozedUntil", alarm.snoozedUntil)
            .put("snoozesUsed", alarm.snoozesUsed)

        fun decode(text: String?): List<Alarm> {
            val array = JSONArray(text ?: return emptyList())
            return List(array.length()) { decode(array.getJSONObject(it)) }
        }

        fun decode(json: JSONObject): Alarm {
            val days = json.getJSONArray("days")
            return Alarm(
                id = json.getInt("id"),
                time = LocalTime.ofSecondOfDay(json.getLong("time")),
                days = List(days.length()) { DayOfWeek.of(days.getInt(it)) }.toSet(),
                label = json.getString("label"),
                sound = json.textOrNull("sound"),
                vibrate = json.getBoolean("vibrate"),
                rampSeconds = json.getInt("rampSeconds"),
                snoozeLimit = json.getInt("snoozeLimit"),
                timeoutMinutes = json.getInt("timeoutMinutes"),
                code = json.textOrNull("salt")?.let { CodeHash(it, json.getString("hash")) },
                codeTested = json.getBoolean("codeTested"),
                enabled = json.getBoolean("enabled"),
                snoozedUntil = if (json.has("snoozedUntil")) json.getLong("snoozedUntil") else null,
                snoozesUsed = json.getInt("snoozesUsed"),
            )
        }

        fun JSONObject.textOrNull(name: String): String? = if (has(name)) getString(name) else null
    }
}
