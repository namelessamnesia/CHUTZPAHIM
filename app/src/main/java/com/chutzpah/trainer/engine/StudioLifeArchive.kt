package com.chutzpah.trainer.engine

import kotlinx.serialization.Serializable
import kotlin.random.Random

const val NOTE_LIMIT = 600
const val DIARY_LIMIT = 200

@Serializable
data class StudioCase(val id: String, val category: String, val title: String, val unlock: String,
    val context: String, val prompt: String, val options: List<ModeOption>, val example: String,
    val criteria: List<String>) {
    fun available(completed: Set<String>) = unlock in completed
    fun validate() {
        require(id.isNotBlank() && category.isNotBlank() && title.isNotBlank() && context.isNotBlank() &&
            prompt.isNotBlank() && example.isNotBlank())
        require(criteria.size in 2..5 && criteria.distinct().size == criteria.size && criteria.all { it.isNotBlank() })
        require(options.size in 3..5 && options.map { it.id }.distinct().size == options.size)
        require(options.all { it.id.isNotBlank() && it.text.isNotBlank() && it.explanation.isNotBlank() && it.points in 0..2 })
        require(options.minOf { it.points } == 0 && options.maxOf { it.points } == 2)
    }
}

@Serializable
data class StudioRun(val caseId: String, val seed: Int, val choice: String? = null,
    val draft: String = "", val checked: Set<Int> = emptySet(), val finished: Boolean = false) {
    fun options(case: StudioCase) = case.options.shuffled(Random(seed))
    fun validate(case: StudioCase) {
        require(caseId == case.id && draft.length <= NOTE_LIMIT)
        require(choice == null || case.options.any { it.id == choice })
        require(checked.all { it in case.criteria.indices })
        require(choice != null || (checked.isEmpty() && !finished))
        require(!finished || choice != null)
    }
    fun select(case: StudioCase, id: String, text: String): StudioRun {
        require(choice == null && !finished)
        return copy(choice = id, draft = text).also { it.validate(case) }
    }
    fun finish(case: StudioCase, text: String, checks: Set<Int>): StudioRun {
        require(!finished && choice != null)
        return copy(draft = text, checked = checks, finished = true).also { it.validate(case) }
    }
    fun percent(case: StudioCase) = case.options.single { it.id == choice }.points * 50
}

@Serializable
data class LifeTemplate(val id: String, val title: String, val description: String, val example: String)
@Serializable
enum class LifeStatus { PLANNED, DONE, SKIPPED }
@Serializable
data class LifeEntry(val id: String, val templateId: String, val createdAt: Long, val updatedAt: Long,
    val goal: String, val trigger: String, val action: String, val obstacle: String = "",
    val response: String = "", val status: LifeStatus = LifeStatus.PLANNED, val reflection: String = "") {
    fun validate(templates: List<LifeTemplate>) {
        require(id.isNotBlank() && id.length <= 80 && templates.any { it.id == templateId })
        require(createdAt in 0..253402300799999L && updatedAt in createdAt..253402300799999L)
        require(goal.isNotBlank() && trigger.isNotBlank() && action.isNotBlank())
        require(listOf(goal, trigger, action, obstacle, response, reflection).all { it.length <= NOTE_LIMIT })
        require(obstacle.isBlank() == response.isBlank())
    }
}
@Serializable
data class StudioPack(val cases: List<StudioCase> = emptyList(), val life: List<LifeTemplate> = emptyList()) {
    fun validate(playable: Set<String>) {
        require(cases.map { it.id }.distinct().size == cases.size && life.map { it.id }.distinct().size == life.size)
        cases.forEach { it.validate(); require(it.unlock in playable) }
        require(life.all { listOf(it.id, it.title, it.description, it.example).all(String::isNotBlank) })
    }
}
@Serializable
data class ArchiveSource(val id: String, val authors: String, val year: Int, val title: String,
    val publication: String, val type: String, val url: String? = null)
@Serializable
data class ArchiveCitation(val sourceId: String, val locator: String)
@Serializable
data class ArchiveCard(val id: String, val category: String, val title: String, val summary: String,
    val application: String, val limitations: String, val tags: List<String>, val citations: List<ArchiveCitation>,
    val missionIds: List<String> = emptyList()) {
    fun matches(query: String): Boolean {
        fun normalized(s: String) = s.lowercase().replace('ё', 'е')
        val haystack = normalized((listOf(title, category, summary, application) + tags).joinToString(" "))
        return normalized(query).trim().split(Regex("\\s+")).all { it in haystack }
    }
}
@Serializable
data class ArchivePack(val sources: List<ArchiveSource> = emptyList(), val cards: List<ArchiveCard> = emptyList()) {
    fun validate(playable: Set<String>) {
        require(sources.map { it.id }.distinct().size == sources.size && cards.map { it.id }.distinct().size == cards.size)
        require(sources.all { it.year in 1900..2100 && listOf(it.id, it.authors, it.title, it.publication, it.type).all(String::isNotBlank) &&
            (it.url == null || it.url.startsWith("https://")) })
        cards.forEach { card ->
            require(listOf(card.id, card.category, card.title, card.summary, card.application, card.limitations).all(String::isNotBlank))
            require(card.citations.isNotEmpty() && card.citations.all { c -> c.locator.isNotBlank() && sources.any { it.id == c.sourceId } })
            require(card.missionIds.all { it in playable })
        }
    }
    fun search(query: String, category: String?, favorites: Set<String>? = null) = cards.filter {
        (category == null || it.category == category) && (favorites == null || it.id in favorites) && it.matches(query)
    }
}
