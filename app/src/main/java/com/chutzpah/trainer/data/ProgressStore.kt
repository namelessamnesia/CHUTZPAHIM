package com.chutzpah.trainer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PlayerProgress(
    val bookmarkedMissionId: String? = null,
    val reduceMotion: Boolean = false,
)

class ProgressStore(private val store: DataStore<Preferences>) {
    private val bookmark = stringPreferencesKey("bookmarked_mission_id")
    private val reduceMotion = booleanPreferencesKey("reduce_motion")

    val progress: Flow<PlayerProgress> = store.data.map {
        PlayerProgress(it[bookmark], it[reduceMotion] ?: false)
    }

    suspend fun bookmarkMission(id: String?) {
        store.edit { preferences ->
            if (id == null) preferences.remove(bookmark) else preferences[bookmark] = id
        }
    }

    suspend fun setReduceMotion(value: Boolean) {
        store.edit { it[reduceMotion] = value }
    }
}
