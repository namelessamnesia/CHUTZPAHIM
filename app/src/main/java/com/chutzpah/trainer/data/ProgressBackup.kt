package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ProgressBackup(
    val format: String = "CHUTZPAH_PROGRESS",
    val version: Int = 1,
    val game: GameProgress,
    val settings: PlayerProgress,
)

object ProgressBackupCodec {
    const val MAX_BYTES = 16 * 1024 * 1024
    private val json = Json { encodeDefaults = true }
    fun encode(backup: ProgressBackup): ByteArray =
        json.encodeToString(ProgressBackup.serializer(), backup).toByteArray(Charsets.UTF_8).also {
            require(it.size <= MAX_BYTES)
        }
    fun decode(input: InputStream): ProgressBackup {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val size = input.read(buffer)
            if (size < 0) break
            require(result.size() + size <= MAX_BYTES) { "Backup too large" }
            result.write(buffer, 0, size)
        }
        return json.decodeFromString<ProgressBackup>(result.toString("UTF-8")).also {
            require(it.format == "CHUTZPAH_PROGRESS" && it.version == 1)
        }
    }

    suspend fun validate(backup: ProgressBackup, catalog: Catalog, loadScenario: suspend (Mission) -> Scenario) {
        require(backup.format == "CHUTZPAH_PROGRESS" && backup.version == 1)
        val game = backup.game
        val playable = catalog.missions.filter { it.playable }.associateBy { it.id }
        val known = catalog.missions.map { it.id }.toSet()
        require(backup.settings.bookmarkedMissionId == null || backup.settings.bookmarkedMissionId in known)
        require(backup.settings.visualTheme == "auto" || backup.settings.visualTheme in catalog.visuals.themes)
        require(game.trainingVersion in 0..1 && game.favoriteMissionIds.all { it in known })
        require(game.completedIds.all { it in playable } && game.bestPoints.keys.all { it in playable })
        require(game.attempts.keys.all { it in playable } && game.latestOutcomes.keys.all { it in playable })
        require(game.practice.keys.all { it in playable } && game.trainingHistory.size <= HISTORY_LIMIT)
        val engines = mutableMapOf<String, DialogueEngine>()
        suspend fun engine(id: String): DialogueEngine {
            require(id in playable)
            return engines[id] ?: DialogueEngine(loadScenario(playable.getValue(id))).also { engines[id] = it }
        }
        suspend fun validateAttempt(id: String, attempt: Attempt) {
            val e = engine(id)
            require(attempt.missionId == id && attempt.nodeId in e.graph.nodes)
            require(attempt.history.size <= 512 && attempt.recalled.size <= 16)
            // Reconstruct the saved state from original choices, including automatic transitions.
            var rebuilt = e.start(attempt.seed, attempt.recalled)
            val choices = attempt.history.filter { it.choiceId != null }
            var cursor = 0
            var steps = 0
            while (rebuilt != attempt && !rebuilt.finished && steps++ < 512) {
                if (e.choices(rebuilt).isEmpty()) rebuilt = e.advance(rebuilt)
                else {
                    require(cursor < choices.size)
                    val choice = choices[cursor++]
                    require(choice.node == rebuilt.nodeId)
                    rebuilt = e.choose(rebuilt, requireNotNull(choice.choiceId))
                }
            }
            require(rebuilt == attempt && cursor == choices.size) { "Invalid saved route" }
        }
        for ((id, attempt) in game.attempts) validateAttempt(id, attempt)
        val arena = game.arena
        require(game.arenaStats.completedSeries in 0..1_000_000 &&
            (game.arenaStats.bestFullAverage == null || game.arenaStats.bestFullAverage in 0..100))
        if (arena != null) {
            require(arena.token.isNotBlank() && arena.token.length <= 80)
            require(arena.missionIds.size in setOf(1, 3, 5) && arena.missionIds.distinct().size == arena.missionIds.size)
            val allowed = catalog.arenaPool(game.completedIds).map { it.id }.toSet()
            require(arena.missionIds.all { it in allowed })
            require(arena.attempts.keys.all { it in arena.missionIds })
            require(arena.scores.keys == arena.attempts.filterValues { it.finished }.keys)
            var previousFinished = true
            for (id in arena.missionIds) {
                val attempt = arena.attempts[id]
                if (attempt != null) {
                    require(previousFinished && attempt.recalled.isEmpty())
                    validateAttempt(id, attempt)
                    val e = engine(id)
                    require(e.graph.scoring != null)
                    if (attempt.finished) require(arena.scores[id] == e.weightedPercent(attempt))
                }
                previousFinished = attempt?.finished == true
            }
            if (arena.finished) require(game.arenaStats.completedSeries > 0)
        }
        val cases = catalog.modeCases.associateBy { it.id }
        for ((id, run) in game.modeRuns) {
            val case = requireNotNull(cases[id])
            require(case.available(game.completedIds))
            run.validate(case)
            val e = engine(case.sourceMissionId)
            require(case.clueIds.all { it in e.graph.facts })
            if (run.finished(case)) {
                val stats = requireNotNull(game.modeStats[id])
                require((stats.bestPercent ?: -1) >= run.percent(case))
            }
        }
        for ((id, stats) in game.modeStats) {
            require(id in game.modeRuns && stats.completed in 1..1_000_000 &&
                stats.bestPercent != null && stats.bestPercent in 0..100)
        }
        for ((id, run) in game.neuroRuns) {
            require(id == run.gameId && neuroGames.any { it.id == id })
            val e = NeuroLabEngine(catalog.neuroPack, run)
            require(e.game.available(game.completedIds))
            if (e.finished) {
                val stats = requireNotNull(game.neuroStats[e.key])
                require(stats.lastPercent == e.percent() && stats.bestPercent >= e.percent())
            }
        }
        val keys = neuroGames.flatMap { g -> (if (g.generated) 1..3 else 1..1).map { level -> "${g.id}/$level" } }.toSet()
        for ((key, stats) in game.neuroStats) {
            require(key in keys && key.substringBefore('/') in game.neuroRuns && stats.completed in 1..1_000_000)
            require(stats.lastPercent in 0..100 && stats.bestPercent in stats.lastPercent..100)
        }
        val studioCases = catalog.studioPack.cases.associateBy { it.id }
        for ((id, run) in game.studioRuns) {
            val case = requireNotNull(studioCases[id])
            require(case.available(game.completedIds))
            run.validate(case)
            if (run.finished) {
                val stats = requireNotNull(game.studioStats[id])
                require(stats.lastPercent == run.percent(case))
            }
        }
        for ((id, stats) in game.studioStats) {
            require(id in game.studioRuns && stats.completed in 1..1_000_000 &&
                stats.lastPercent in setOf(0, 50, 100) && stats.bestPercent in setOf(0, 50, 100) &&
                stats.bestPercent >= stats.lastPercent)
        }
        require(game.lifeEntries.size <= DIARY_LIMIT && game.lifeEntries.map { it.id }.distinct().size == game.lifeEntries.size)
        game.lifeEntries.forEach { it.validate(catalog.studioPack.life) }
        require(game.archiveFavorites.all { id -> catalog.archive.cards.any { it.id == id } })
        for ((id, outcome) in game.latestOutcomes) {
            require(outcome.missionId == id && engine(id).graph.nodes.values.any { it.ending == outcome.ending })
        }
        for ((id, points) in game.bestPoints) {
            val maximum = requireNotNull(engine(id).graph.scoring).maxPoints
            // Scores can be negative in authored graphs or exceed a nominal maximum.
            require(points in -maximum * 32..maximum * 32)
        }
        suspend fun validateResult(result: TrainingResult) {
            val e = engine(result.missionId)
            require(e.graph.nodes.values.any { it.ending == result.ending })
            require(result.percent == null || result.percent in 0..100)
            require(result.criteria.all { (key, value) -> key in criterionLabels && value in 0..100 })
            require(result.finishedAt == null || result.finishedAt in 0..253402300799999L)
            require(result.decisions.size <= 512)
        }
        for ((id, practice) in game.practice) {
            require(practice.latest.missionId == id && practice.attempts in 1..1_000_000)
            require(practice.bestPercent == null || practice.bestPercent in 0..100)
            require(practice.latest.percent == null || (practice.bestPercent ?: -1) >= practice.latest.percent)
            require(practice.reviewStep in 0..4 && (practice.reviewDueAt == null || practice.reviewDueAt in 0..253402300799999L))
            validateResult(practice.latest)
        }
        for (result in game.trainingHistory) {
            require(result.missionId in game.practice)
            validateResult(result)
        }
    }
}
