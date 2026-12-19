package com.chutzpah.trainer.engine

import com.chutzpah.trainer.data.Catalog
import kotlinx.serialization.Serializable

val skillLabels = linkedMapOf(
    "Chutzpah" to "Хуцпа",
    "Logical Thinking" to "Логическое мышление",
    "Social Intelligence" to "Социальный интеллект",
    "Verbal Precision" to "Точность речи",
    "Emotional Regulation" to "Регуляция эмоций",
    "Independence" to "Самостоятельность",
    "Observation" to "Наблюдательность",
    "Negotiation" to "Переговоры",
    "Manipulation Recognition" to "Распознавание давления",
    "Initiative" to "Инициативность",
    "Cognitive Flexibility" to "Гибкость мышления",
    "Intellectual Honesty" to "Интеллектуальная честность",
    "Humor" to "Юмор",
    "Decision Making" to "Принятие решений",
)

val criterionLabels = linkedMapOf(
    "understanding" to "Понимание", "logic" to "Логика", "information" to "Сведения",
    "clarity" to "Ясность", "independence" to "Самостоятельность", "consequences" to "Последствия",
)

const val HISTORY_LIMIT = 300
private const val DAY_MS = 86_400_000L
const val XP_PER_LEVEL = 350
val rankLabels = listOf("Novice", "Observer", "Challenger", "Analyst", "Strategist",
    "Dialectician", "Independent", "Master of Chutzpah")

@Serializable
data class TrainingResult(
    val missionId: String,
    val ending: String,
    val finishedAt: Long? = null,
    val percent: Int? = null,
    val criteria: Map<String, Int> = emptyMap(),
    val points: Int? = null,
    val qualified: Boolean,
    val decisions: List<String> = emptyList(),
    val consequence: String? = null,
) {
    companion object {
        fun from(engine: DialogueEngine, attempt: Attempt, time: Long?): TrainingResult {
            val outcome = requireNotNull(engine.outcome(attempt))
            return TrainingResult(outcome.missionId, outcome.ending, time, engine.weightedPercent(attempt),
                criterionLabels.keys.mapNotNull { key -> engine.criterionPercent(attempt, key)?.let { key to it } }.toMap(),
                outcome.points, outcome.unlocksNext, attempt.history.filter { it.choiceId != null }.map { it.line },
                outcome.consequence)
        }
        fun legacy(outcome: Outcome) = TrainingResult(outcome.missionId, outcome.ending,
            points = outcome.points, qualified = outcome.unlocksNext, consequence = outcome.consequence)
    }
}

@Serializable
data class MissionPractice(
    val attempts: Int = 0,
    val bestPercent: Int? = null,
    val latest: TrainingResult,
    val reviewDueAt: Long? = null,
    val reviewStep: Int = 0,
) {
    companion object {
        private val intervals = listOf(1L, 3L, 7L, 14L, 30L)
        fun updated(previous: MissionPractice?, result: TrainingResult): MissionPractice {
            val good = result.qualified && result.percent?.let { it >= 80 } != false
            val step = if (good && previous != null && previous.reviewDueAt != null &&
                result.finishedAt != null && result.finishedAt >= previous.reviewDueAt && previous.reviewStep >= 0)
                (previous.reviewStep + 1).coerceAtMost(intervals.lastIndex)
            else if (good) previous?.reviewStep ?: 0 else 0
            // Early replays must not indefinitely postpone an already scheduled review.
            val due = if (good && previous?.reviewDueAt != null && result.finishedAt != null &&
                result.finishedAt < previous.reviewDueAt) previous.reviewDueAt
            else result.finishedAt?.let { it + intervals[step] * DAY_MS }
            return MissionPractice((previous?.attempts ?: 0) + 1,
                listOfNotNull(previous?.bestPercent, result.percent).maxOrNull(), result, due, step)
        }
    }
}

fun GameProgress.withResult(result: TrainingResult): GameProgress = copy(
    practice = practice + (result.missionId to MissionPractice.updated(practice[result.missionId], result)),
    trainingHistory = (trainingHistory + result).takeLast(HISTORY_LIMIT),
)

data class SkillScore(val label: String, val percent: Int?, val observedMissions: Int)

class TrainingProfile(private val game: GameProgress, private val catalog: Catalog) {
    // XP reflects unique qualified missions and best measured score (never repetition count).
    // A bare exit still unlocks the next mission, but a scored mission closed with 0 points earns no completion XP.
    private fun substantive(id: String): Boolean =
        (game.bestPoints[id] ?: 1) > 0 || (game.practice[id]?.bestPercent ?: 0) > 0
    fun missionXp(id: String): Int = (if (id in game.completedIds && substantive(id)) 50 else 0) +
        (game.practice[id]?.bestPercent ?: 0) / 2
    val xp: Int get() = catalog.missions.filter { it.playable }.sumOf { missionXp(it.id) }
    val level: Int get() = (1 + xp / XP_PER_LEVEL).coerceAtMost(40)
    val rank: String get() = rankLabels[(level - 1) / 5]
    val completedCount: Int get() = catalog.missions.count { it.playable && it.id in game.completedIds }
    val reviewedCount: Int get() = game.practice.values.sumOf { it.attempts }
    val skills: List<SkillScore> get() = skillLabels.map { (skill, label) ->
        // Authored skill tags determine relevance. One latest measured result per tagged mission.
        val values = catalog.missions.filter { it.playable && skill in it.skills }
            .mapNotNull { game.practice[it.id]?.latest?.percent }
        SkillScore(label, values.takeIf { it.isNotEmpty() }?.average()?.toInt(), values.size)
    }
    fun recommendations(now: Long) = catalog.missions.filter { mission ->
        mission.available(game.completedIds) && game.attempts[mission.id]?.finished != false &&
            game.practice[mission.id]?.let { it.reviewDueAt == null || it.reviewDueAt <= now } == true
    }.sortedWith(compareBy({ game.practice[it.id]?.latest?.percent ?: 101 }, { game.practice[it.id]?.reviewDueAt ?: 0L }))
}
