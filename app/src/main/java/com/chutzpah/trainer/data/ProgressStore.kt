package com.chutzpah.trainer.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.chutzpah.trainer.engine.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Serializable
data class PlayerProgress(
    val bookmarkedMissionId: String? = null,
    val reduceMotion: Boolean = false,
    val visualTheme: String = "auto",
)

class ProgressStore(private val store: DataStore<Preferences>, private val now: () -> Long = System::currentTimeMillis) {
    private val bookmark = stringPreferencesKey("bookmarked_mission_id")
    private val reduceMotion = booleanPreferencesKey("reduce_motion")
    private val theme = stringPreferencesKey("visual_theme")
    private val gameKey = stringPreferencesKey("dialogue_progress_v1")
    private val json = Json { ignoreUnknownKeys = true }
    private fun gameFrom(preferences: Preferences): GameProgress =
        preferences[gameKey]?.let { json.decodeFromString<GameProgress>(it) } ?: GameProgress()
    private fun settingsFrom(preferences: Preferences) =
        PlayerProgress(preferences[bookmark], preferences[reduceMotion] ?: false, preferences[theme] ?: "auto")

    val game: Flow<GameProgress> = store.data.map(::gameFrom)
    val progress: Flow<PlayerProgress> = store.data.map(::settingsFrom)

    // Only information that actually survived the old save can be recovered; no invented dates.
    suspend fun migrateTraining(loadEngine: suspend (String) -> DialogueEngine?) {
        val snapshot = game.first()
        if (snapshot.trainingVersion >= 1) return
        var migrated = snapshot
        for ((id, outcome) in snapshot.latestOutcomes) {
            if (id in snapshot.practice) continue
            val attempt = snapshot.attempts[id]
            val result = if (attempt?.finished == true) {
                val engine = loadEngine(id)
                if (engine != null && attempt.nodeId in engine.graph.nodes && engine.outcome(attempt) != null)
                    TrainingResult.from(engine, attempt, null) else TrainingResult.legacy(outcome)
            } else TrainingResult.legacy(outcome)
            migrated = migrated.withResult(result)
        }
        store.edit { preferences ->
            // No migration is allowed to overwrite a concurrently modified save.
            if (gameFrom(preferences) == snapshot) {
                preferences[gameKey] = json.encodeToString(GameProgress.serializer(), migrated.copy(trainingVersion = 1))
            }
        }
    }

    /** Save a complete transition and earned progress atomically; reject stale/double-tap writes. */
    suspend fun saveAttempt(engine: DialogueEngine, expected: Attempt?, next: Attempt) {
        require(next.missionId == engine.graph.id)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(current.attempts[next.missionId] == expected && expected != next) { "Attempt changed before save" }
            val outcome = engine.outcome(next)
            var updated = current.record(next, outcome)
            if (outcome != null) {
                check(expected?.finished != true) { "Attempt already finished" }
                updated = updated.withResult(TrainingResult.from(engine, next, now()))
            }
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), updated)
        }
    }

    suspend fun startArena(catalog: Catalog, filter: ArenaFilter, length: Int, expected: ArenaSession?,
        seed: Int = kotlin.random.Random.nextInt(), token: String = java.util.UUID.randomUUID().toString()) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(current.arena == expected)
            val session = ArenaSession.create(catalog.arenaPool(current.completedIds, filter), length, seed, token)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(arena = session))
        }
    }

    suspend fun saveArenaAttempt(token: String, engine: DialogueEngine, expected: Attempt?, next: Attempt) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            val arena = requireNotNull(current.arena)
            check(arena.token == token)
            val updated = arena.record(engine, expected, next)
            val stats = if (updated.finished) current.arenaStats.record(updated) else current.arenaStats
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(arena = updated, arenaStats = stats))
        }
    }

    suspend fun startMode(case: ModeCase, side: String?, expected: ModeRun?, seed: Int = kotlin.random.Random.nextInt()) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(case.available(current.completedIds) && current.modeRuns[case.id] == expected)
            check(expected == null || expected.finished(case))
            val run = ModeRun(case.id, seed, side)
            run.validate(case)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(),
                current.copy(modeRuns = current.modeRuns + (case.id to run)))
        }
    }

    // null option requests the next source clue; otherwise commits a single answer.
    suspend fun updateMode(case: ModeCase, expected: ModeRun, optionId: String?) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(case.available(current.completedIds) && current.modeRuns[case.id] == expected && !expected.finished(case))
            val next = if (optionId == null) expected.reveal(case) else expected.answer(case, optionId)
            next.validate(case)
            val stats = if (next.finished(case)) current.modeStats +
                (case.id to (current.modeStats[case.id] ?: ModeStats()).record(case, next)) else current.modeStats
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(),
                current.copy(modeRuns = current.modeRuns + (case.id to next), modeStats = stats))
        }
    }

    suspend fun startNeuro(pack: NeuroPack, id: String, difficulty: Int, expected: NeuroRun?,
        seed: Int = kotlin.random.Random.nextInt()) {
        val next = NeuroRun(id, seed, difficulty)
        val engine = NeuroLabEngine(pack, next)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(engine.game.available(current.completedIds) && current.neuroRuns[id] == expected)
            check(expected == null || NeuroLabEngine(pack, expected).finished)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(),
                current.copy(neuroRuns = current.neuroRuns + (id to next)))
        }
    }

    // null action hides study material; otherwise commits an answer and its result atomically.
    suspend fun updateNeuro(pack: NeuroPack, expected: NeuroRun, answer: NeuroAnswer?) {
        val engine = NeuroLabEngine(pack, expected)
        val next = if (answer == null) engine.hideStudy() else engine.submit(answer)
        val updated = NeuroLabEngine(pack, next)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(engine.game.available(current.completedIds) && current.neuroRuns[expected.gameId] == expected)
            val stats = if (updated.finished) current.neuroStats + (updated.key to
                (current.neuroStats[updated.key] ?: NeuroStats()).record(updated.percent())) else current.neuroStats
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(),
                current.copy(neuroRuns = current.neuroRuns + (expected.gameId to next), neuroStats = stats))
        }
    }

    suspend fun startStudio(case: StudioCase, expected: StudioRun?, seed: Int = kotlin.random.Random.nextInt()) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(case.available(current.completedIds) && current.studioRuns[case.id] == expected)
            check(expected == null || expected.finished)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                studioRuns = current.studioRuns + (case.id to StudioRun(case.id, seed))))
        }
    }

    suspend fun updateStudio(case: StudioCase, expected: StudioRun, next: StudioRun) {
        expected.validate(case)
        next.validate(case)
        check(!expected.finished && expected.seed == next.seed)
        check(if (expected.choice == null) !next.finished else next.choice == expected.choice)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(case.available(current.completedIds) && current.studioRuns[case.id] == expected)
            val stats = if (next.finished) current.studioStats + (case.id to
                (current.studioStats[case.id] ?: NeuroStats()).record(next.percent(case))) else current.studioStats
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                studioRuns = current.studioRuns + (case.id to next), studioStats = stats))
        }
    }

    suspend fun saveLife(pack: StudioPack, expected: LifeEntry?, next: LifeEntry) {
        next.validate(pack.life)
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(current.lifeEntries.firstOrNull { it.id == next.id } == expected)
            check(expected == null || (next.id == expected.id && next.createdAt == expected.createdAt && next.updatedAt >= expected.updatedAt))
            check(expected != null || current.lifeEntries.size < DIARY_LIMIT)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                lifeEntries = current.lifeEntries.filterNot { it.id == next.id } + next))
        }
    }

    suspend fun removeLife(expected: LifeEntry) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            check(expected in current.lifeEntries)
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                lifeEntries = current.lifeEntries - expected))
        }
    }

    suspend fun toggleArchive(pack: ArchivePack, id: String) {
        require(pack.cards.any { it.id == id })
        store.edit { preferences ->
            val current = gameFrom(preferences)
            val favorites = current.archiveFavorites
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                archiveFavorites = if (id in favorites) favorites - id else favorites + id))
        }
    }

    suspend fun toggleFavorite(id: String) {
        store.edit { preferences ->
            val current = gameFrom(preferences)
            val favorites = current.favoriteMissionIds
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), current.copy(
                favoriteMissionIds = if (id in favorites) favorites - id else favorites + id))
        }
    }

    suspend fun snapshot(): ProgressBackup {
        val preferences = store.data.first()
        return ProgressBackup(game = gameFrom(preferences), settings = settingsFrom(preferences))
    }

    /** The caller validates the whole file and explicitly confirms replacement before calling. */
    suspend fun replace(backup: ProgressBackup) {
        store.edit { preferences ->
            preferences[gameKey] = json.encodeToString(GameProgress.serializer(), backup.game)
            val settings = backup.settings
            if (settings.bookmarkedMissionId == null) preferences.remove(bookmark)
            else preferences[bookmark] = settings.bookmarkedMissionId
            preferences[reduceMotion] = settings.reduceMotion
            preferences[theme] = settings.visualTheme
        }
    }

    suspend fun bookmarkMission(id: String?) {
        store.edit { preferences ->
            if (id == null) preferences.remove(bookmark) else preferences[bookmark] = id
        }
    }

    suspend fun setVisualTheme(value: String) { store.edit { it[theme] = value } }
    suspend fun setReduceMotion(value: Boolean) { store.edit { it[reduceMotion] = value } }
}
