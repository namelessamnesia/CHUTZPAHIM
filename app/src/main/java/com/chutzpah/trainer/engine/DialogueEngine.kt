package com.chutzpah.trainer.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.random.Random

@Serializable
data class ActorState(val emotion: String = "neutral", val gaze: String? = null, val pose: String? = null) {
    fun apply(patch: ActorPatch) = ActorState(patch.emotion ?: emotion, patch.gaze ?: gaze, patch.pose ?: pose)
}

@Serializable
data class Transcript(
    val node: String,
    val speaker: String?,
    val line: String,
    val choiceId: String? = null,
    val points: Int = 0,
    val criteria: Map<String, Int> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val revealed: Set<String> = emptySet(),
    val typed: Boolean = false,
    val ai: List<ModelTurn> = emptyList(),
)

@Serializable
data class Attempt(
    val missionId: String,
    val nodeId: String,
    val seed: Int,
    val actors: Map<String, ActorState>,
    val order: Map<String, List<String>> = emptyMap(),
    val history: List<Transcript> = emptyList(),
    val facts: Set<String> = emptySet(),
    val flags: Set<String> = emptySet(),
    val points: Int = 0,
    val criteria: Map<String, Int> = emptyMap(),
    val observedCriteria: Set<String> = emptySet(),
    val decisions: Int = 0,
    val memory: Map<String, JsonElement> = emptyMap(),
    val recalled: List<String> = emptyList(),
    val finished: Boolean = false,
)

@Serializable
data class Outcome(
    val missionId: String,
    val ending: String,
    val points: Int? = null,
    val memory: Map<String, JsonElement> = emptyMap(),
    val consequence: String? = null,
    val sceneLine: String? = null,
    val qualifiedForUnlock: Boolean? = null,
) {
    val unlocksNext: Boolean get() = qualifiedForUnlock ?: (ending in setOf("resolved", "partial", "qualified_exit", "review"))
}

@Serializable
data class GameProgress(
    val attempts: Map<String, Attempt> = emptyMap(),
    val latestOutcomes: Map<String, Outcome> = emptyMap(),
    val bestPoints: Map<String, Int> = emptyMap(),
    // Monotonic: a failed replay must not lock a chapter already earned.
    val completedMissionIds: Set<String> = emptySet(),
    val practice: Map<String, MissionPractice> = emptyMap(),
    val trainingHistory: List<TrainingResult> = emptyList(),
    val favoriteMissionIds: Set<String> = emptySet(),
    val trainingVersion: Int = 0,
    val arena: ArenaSession? = null,
    val arenaStats: ArenaStats = ArenaStats(),
    val modeRuns: Map<String, ModeRun> = emptyMap(),
    val modeStats: Map<String, ModeStats> = emptyMap(),
    val neuroRuns: Map<String, NeuroRun> = emptyMap(),
    val neuroStats: Map<String, NeuroStats> = emptyMap(),
    val encountersSeeded: Boolean = false,
    val encounters: Map<String, List<Encounter>> = emptyMap(),
) {
    val completedIds: Set<String> get() = completedMissionIds + latestOutcomes.values.filter { it.unlocksNext }.map { it.missionId }

    /** Authored links within the same circle (or a subset of the original participants). */
    fun recallFor(missionId: String): List<String> {
        val link = recallLinks[missionId] ?: return emptyList()
        val source = latestOutcomes[link.first] ?: return emptyList()
        if (link.second !in source.memory) return emptyList()
        val observed = listOfNotNull(source.sceneLine, source.consequence).distinct().joinToString(" — ")
        return if (observed.isBlank()) emptyList() else listOf("Предыдущая встреча (${source.missionId}): $observed")
    }

    companion object {
        val recallLinks = mapOf(
            "GS02" to ("GS01" to "yoga_schedule"),
            "GS09" to ("GS03" to "gym_agreement"),
            "GS05" to ("GS04" to "art_feedback"),
            "GS36" to ("GS04" to "art_feedback"),
            "GS10" to ("GS08" to "media_context"),
        )
    }

    fun record(attempt: Attempt, outcome: Outcome?): GameProgress {
        require(outcome == null || outcome.missionId == attempt.missionId && attempt.finished)
        val best = outcome?.points?.let { points ->
            bestPoints + (attempt.missionId to maxOf(points, bestPoints[attempt.missionId] ?: points))
        } ?: bestPoints
        return copy(attempts = attempts + (attempt.missionId to attempt),
            latestOutcomes = if (outcome != null) latestOutcomes + (attempt.missionId to outcome) else latestOutcomes,
            bestPoints = best,
            completedMissionIds = completedIds + if (outcome?.unlocksNext == true) setOf(attempt.missionId) else emptySet())
    }
}

class DialogueEngine(val graph: Scenario) {
    fun start(seed: Int = Random.nextInt(), recalled: List<String> = emptyList()): Attempt =
        enter(Attempt(graph.id, graph.entry, seed, graph.cast.associateWith { ActorState() },
            facts = graph.visibleFacts, recalled = recalled), graph.entry)

    fun node(attempt: Attempt): SceneNode {
        require(attempt.missionId == graph.id)
        return graph.nodes.getValue(attempt.nodeId)
    }

    fun choices(attempt: Attempt): List<Choice> {
        val node = node(attempt)
        return attempt.order[attempt.nodeId].orEmpty().map { id -> graph.present(attempt.nodeId, node.choices.single { it.id == id }) }
    }

    fun choose(attempt: Attempt, choiceId: String): Attempt {
        require(!attempt.finished)
        val node = node(attempt)
        val choice = graph.present(attempt.nodeId, node.choices.single { it.id == choiceId })
        val count = attempt.decisions + if (choice.decision) 1 else 0
        require(count <= graph.maxDecisions) { "Decision limit exceeded" }
        val totals = attempt.criteria.toMutableMap()
        choice.criteria.forEach { (key, value) -> totals[key] = (totals[key] ?: 0) + value }
        val updated = attempt.copy(
            history = attempt.history + Transcript(attempt.nodeId, null, choice.text, choice.id,
                choice.points, choice.criteria, choice.flags, choice.revealed),
            decisions = count, points = attempt.points + choice.points,
            criteria = totals, flags = attempt.flags + choice.flags, facts = attempt.facts + choice.revealed,
            observedCriteria = if (choice.decision && (choice.kind !in setOf("pause", "exit") || choice.criteria.isNotEmpty())) attempt.observedCriteria + node.choices.flatMap { it.criteria.keys } else attempt.observedCriteria,
        )
        return enter(updated, choice.next)
    }

    fun advance(attempt: Attempt): Attempt {
        require(!attempt.finished)
        return enter(attempt, requireNotNull(node(attempt).next))
    }

    private fun enter(attempt: Attempt, id: String): Attempt {
        require(attempt.history.size < 512) { "Transition limit exceeded" }
        val node = graph.nodes.getValue(id)
        if (node.scoreRoutes.isNotEmpty()) {
            val ratio = attempt.points.toDouble() / requireNotNull(graph.scoring).maxPoints
            return enter(attempt, node.scoreRoutes.first { ratio >= it.minRatio }.next)
        }
        val actors = attempt.actors.toMutableMap()
        node.updates.forEach { (key, value) -> actors[key] = actors.getValue(key).apply(value) }
        val ids = node.choices.map { it.id }
        val ordered = attempt.order[id] ?: if (graph.shuffleChoices) ids.shuffled(Random(attempt.seed xor id.hashCode())) else ids
        val lines = listOfNotNull(
            node.line.takeIf { it.isNotBlank() }?.let { Transcript(id, node.speaker, it) },
            node.observation?.let { Transcript(id, null, it) },
        )
        return attempt.copy(nodeId = id, actors = actors, order = attempt.order + (id to ordered),
            history = attempt.history + lines, facts = attempt.facts + node.evidence,
            memory = attempt.memory + node.memory, finished = node.ending != null)
    }

    fun outcome(attempt: Attempt): Outcome? {
        if (!attempt.finished) return null
        val node = node(attempt)
        val ending = requireNotNull(node.ending)
        val last = attempt.history.lastOrNull { it.choiceId != null }
        val lastKind = graph.nodes[last?.node]?.choices?.firstOrNull { it.id == last?.choiceId }?.kind
        val qualified = ending in setOf("resolved", "partial", "review") ||
            (ending == "qualified_exit" && lastKind == "exit")
        return Outcome(graph.id, ending, attempt.points.takeIf { graph.scoring != null },
            attempt.memory, node.report["consequence"] ?: node.report["debrief"], node.line, qualified)
    }

    /** A dimension not encountered is unknown, not a zero. */
    fun criterionPercent(attempt: Attempt, criterion: String): Int? {
        if (criterion !in attempt.observedCriteria) return null
        val max = graph.scoring?.criterionMax?.get(criterion)?.takeIf { it > 0 } ?: return null
        return ((attempt.criteria[criterion] ?: 0) * 100 / max).coerceIn(0, 100)
    }

    fun weightedPercent(attempt: Attempt): Int? {
        val weights = graph.scoring?.weights ?: return null
        val known = weights.mapNotNull { (key, weight) -> criterionPercent(attempt, key)?.let { it to weight } }
        val denominator = known.sumOf { it.second }
        return if (denominator == 0) null else known.sumOf { (score, weight) -> score * weight } / denominator
    }
}
