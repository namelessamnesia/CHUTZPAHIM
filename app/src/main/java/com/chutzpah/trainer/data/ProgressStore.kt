package com.chutzpah.trainer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.chutzpah.trainer.engine.Attempt
import com.chutzpah.trainer.engine.DialogueEngine
import com.chutzpah.trainer.engine.GameProgress
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PlayerProgress(
    val bookmarkedMissionId: String? = null,
    val reduceMotion: Boolean = false,
    val visualTheme: String = "auto",
)

class ProgressStore(private val store: DataStore<Preferences>) {
    private val bookmark = stringPreferencesKey("bookmarked_mission_id")
    private val reduceMotion = booleanPreferencesKey("reduce_motion")
    private val theme = stringPreferencesKey("visual_theme")
    private val gameKey = stringPreferencesKey("dialogue_progress_v1")
    private val json = Json { ignoreUnknownKeys = true }
    private fun gameFrom(preferences: Preferences): GameProgress =
        preferences[gameKey]?.let { json.decodeFromString<GameProgress>(it) } ?: GameProgress()

    val game: Flow<GameProgress> = store.data.map(::gameFrom)

    /** Save a complete transition before exposing it; reject stale/double-tap writes. */
    suspend fun saveAttempt(engine: DialogueEngine, expected: Attempt?, next: Attempt) {
        require(next.missionId == engine.graph.id)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(current.attempts[next.missionId] == expected) { "Attempt changed before save" }
            val updated = current.record(next, engine.outcome(next))
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), updated)
        }
    }

    val progress: Flow<PlayerProgress> = store.data.map {
        PlayerProgress(it[bookmark], it[reduceMotion] ?: false, it[theme] ?: "auto")
    }

    suspend fun bookmarkMission(id: String?) {
        store.edit { preferences ->
            if (id == null) preferences.remove(bookmark) else preferences[bookmark] = id
        }
    }

    suspend fun setVisualTheme(value: String) {
        store.edit { it[theme] = value }
    }

    suspend fun setReduceMotion(value: Boolean) {
        store.edit { it[reduceMotion] = value }
    }
}
