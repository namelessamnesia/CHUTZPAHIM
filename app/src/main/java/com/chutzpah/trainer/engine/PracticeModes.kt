package com.chutzpah.trainer.engine

import com.chutzpah.trainer.data.Catalog
import com.chutzpah.trainer.data.Mission
import kotlinx.serialization.Serializable
import kotlin.random.Random

const val UNMASK = "unmask"
const val OTHER_SIDE = "other_side"

data class ArenaFilter(val actor: String? = null, val skill: String? = null, val difficulty: Int? = null)

fun Catalog.arenaPool(completed: Set<String>, filter: ArenaFilter = ArenaFilter()): List<Mission> =
    if ("M01" !in completed) emptyList() else missions.filter {
        it.graphSchema == "legacy_1" && it.available(completed) &&
            (filter.actor == null || filter.actor in it.actorIds) &&
            (filter.skill == null || filter.skill in it.skills) &&
            (filter.difficulty == null || filter.difficulty == it.difficulty)
    }

@Serializable
data class ArenaSession(
    val token: String,
    val missionIds: List<String>,
    val attempts: Map<String, Attempt> = emptyMap(),
    val scores: Map<String, Int?> = emptyMap(),
) {
    val currentId: String? get() = missionIds.firstOrNull { attempts[it]?.finished != true }
    val finished: Boolean get() = currentId == null
    val measured: Int get() = scores.values.count { it != null }
    val average: Int? get() = scores.values.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.toInt()

    fun record(engine: DialogueEngine, expected: Attempt?, next: Attempt): ArenaSession {
        val id = engine.graph.id
        require(id == currentId && next.missionId == id && engine.graph.scoring != null)
        check(attempts[id] == expected && expected != next && expected?.finished != true)
        require(next.recalled.isEmpty())
        return copy(attempts = attempts + (id to next),
            scores = if (next.finished) scores + (id to engine.weightedPercent(next)) else scores)
    }

    companion object {
        fun create(candidates: List<Mission>, length: Int, seed: Int, token: String): ArenaSession {
            require(length in setOf(1, 3, 5) && candidates.distinctBy { it.id }.size >= length)
            return ArenaSession(token, candidates.distinctBy { it.id }.shuffled(Random(seed)).take(length).map { it.id })
        }
    }
}

@Serializable
data class ArenaStats(val completedSeries: Int = 0, val bestFullAverage: Int? = null) {
    fun record(session: ArenaSession): ArenaStats {
        require(session.finished)
        val score = session.average.takeIf { session.measured == session.missionIds.size }
        return ArenaStats(completedSeries + 1, listOfNotNull(bestFullAverage, score).maxOrNull())
    }
}

@Serializable
data class ModeOption(val id: String, val text: String, val points: Int, val explanation: String)

@Serializable
data class ModeStep(val id: String, val prompt: String, val options: List<ModeOption>,
    val requiredClues: Int = 0, val role: String? = null)

@Serializable
data class ModeCase(
    val id: String,
    val mode: String,
    val sourceMissionId: String,
    val title: String,
    val clueIds: List<String> = emptyList(),
    val left: String? = null,
    val right: String? = null,
    val steps: List<ModeStep>,
    val takeaway: String,
) {
    fun available(completed: Set<String>) = sourceMissionId in completed
    fun stepsFor(side: String?): List<ModeStep> {
        if (mode == UNMASK) { require(side == null); return steps }
        require(side in setOf("left", "right"))
        // First defend the side other than one's initial choice, then switch back, then synthesize.
        return steps.filter { it.role != null && it.role != side } +
            steps.filter { it.role == side } + steps.filter { it.role == null }
    }
    fun validate() {
        require(id.isNotBlank() && title.isNotBlank() && takeaway.isNotBlank())
        require(mode in setOf(UNMASK, OTHER_SIDE) && steps.size in 2..12)
        require(steps.map { it.id }.distinct().size == steps.size && clueIds.distinct().size == clueIds.size)
        require(clueIds.size <= 8)
        if (mode == OTHER_SIDE) {
            require(!left.isNullOrBlank() && !right.isNullOrBlank())
            require(steps.any { it.role == "left" } && steps.any { it.role == "right" } && steps.any { it.role == null })
            require(steps.all { it.role in setOf(null, "left", "right") && it.requiredClues == 0 })
        } else {
            require(left == null && right == null && steps.all { it.role == null })
            require(clueIds.isNotEmpty() && steps.last().requiredClues == clueIds.size)
            require(steps.zipWithNext().all { (a,b) -> a.requiredClues <= b.requiredClues })
        }
        steps.forEach { step ->
            require(step.id.isNotBlank() && step.prompt.isNotBlank() && step.requiredClues in 0..clueIds.size)
            require(step.options.size in 2..5 && step.options.map { it.id }.distinct().size == step.options.size)
            require(step.options.all { it.id.isNotBlank() && it.text.isNotBlank() && it.explanation.isNotBlank() && it.points in 0..2 })
            require(step.options.maxOf { it.points } == 2 && step.options.minOf { it.points } == 0)
        }
    }
}

@Serializable
data class ModeCasePack(val cases: List<ModeCase>)

@Serializable
data class ModeRun(val caseId: String, val seed: Int, val side: String? = null,
    val answers: List<String> = emptyList(), val revealed: Int = 0,
    val discussions: Map<String, List<ModelTurn>> = emptyMap()) {
    fun finished(case: ModeCase) = answers.size == case.steps.size
    fun step(case: ModeCase) = case.stepsFor(side).getOrNull(answers.size)
    fun options(case: ModeCase): List<ModeOption> = step(case)?.let {
        it.options.shuffled(Random(seed xor it.id.hashCode()))
    }.orEmpty()
    fun reveal(case: ModeCase): ModeRun {
        val step = requireNotNull(step(case))
        require(case.mode == UNMASK && revealed < step.requiredClues)
        return copy(revealed = revealed + 1)
    }
    fun answer(case: ModeCase, optionId: String): ModeRun {
        require(case.id == caseId)
        val step = requireNotNull(step(case))
        require(revealed >= step.requiredClues && step.options.any { it.id == optionId })
        return copy(answers = answers + optionId)
    }
    fun points(case: ModeCase): Int = case.stepsFor(side).zip(answers).sumOf { (step, answer) ->
        step.options.single { it.id == answer }.points
    }
    fun percent(case: ModeCase): Int {
        require(finished(case))
        return points(case) * 100 / (case.steps.size * 2)
    }
    fun validate(case: ModeCase) {
        require(case.id == caseId)
        val steps = case.stepsFor(side)
        require(answers.size <= steps.size && revealed in 0..case.clueIds.size)
        require(steps.zip(answers).all { (step, answer) -> step.requiredClues <= revealed && step.options.any { it.id == answer } })
        discussions.forEach { (key, turns) ->
            val index = steps.indexOfFirst { it.id == key }
            require(index in answers.indices && turns.size in 1..12)
            val options = steps[index].options.shuffled(Random(seed xor key.hashCode()))
            turns.forEach { it.validate(options.size) }
            require(options.getOrNull(turns.last().route)?.id == answers[index])
        }
        if (case.mode == OTHER_SIDE) require(revealed == 0)
        else require(revealed <= (step(case)?.requiredClues ?: case.clueIds.size))
    }
}

@Serializable
data class ModeStats(val completed: Int = 0, val bestPercent: Int? = null) {
    fun record(case: ModeCase, run: ModeRun) = ModeStats(completed + 1,
        maxOf(bestPercent ?: 0, run.percent(case)))
}
