package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.StudioPack
import com.chutzpah.trainer.engine.ArchivePack
import com.chutzpah.trainer.engine.ModeCase
import com.chutzpah.trainer.engine.ModeCasePack
import com.chutzpah.trainer.engine.NeuroPack
import com.chutzpah.trainer.engine.neuroGames
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Mission(
    val id: String,
    val title: String,
    val group: String,
    val status: String,
    @SerialName("graph_schema") val graphSchema: String? = null,
    @SerialName("graph_path") val graphPath: String? = null,
    val chapter: Int? = null,
    val category: String? = null,
    val prerequisites: List<String> = emptyList(),
    val optional: Boolean = false,
    val skills: List<String> = emptyList(),
    val actorIds: List<String> = emptyList(),
    val difficulty: Int? = null,
) {
    val scripted: Boolean get() = !graphPath.isNullOrBlank()
    val playable: Boolean get() = scripted && graphSchema in setOf("legacy_1", "group_prototype_1")
    fun unmet(completed: Set<String>): List<String> = prerequisites.filterNot { it in completed }
    fun available(completed: Set<String>): Boolean = playable && unmet(completed).isEmpty()
}

@Serializable
data class MissionIndex(val entries: List<Mission>)

@Serializable
private data class UnlockRules(@SerialName("all_of") val allOf: List<String> = emptyList(), val optional: Boolean = false)

@Serializable
private data class LegacyMissionInfo(
    val id: String, val path: String, val chapter: Int, val type: String,
    val skills: List<String> = emptyList(),
    @SerialName("character_ids") val actorIds: List<String> = emptyList(),
    val difficulty: Int? = null,
    @SerialName("unlock_conditions") val unlock: UnlockRules = UnlockRules(),
)
@Serializable private data class LegacyIndex(val missions: List<LegacyMissionInfo>)

@Serializable
data class CharacterEntry(
    val id: String,
    val name: String,
    val group: String,
    @SerialName("exact_frames") val exactFrames: Map<String, FrameEntry> = emptyMap(),
    val fallback: Map<String, FallbackFrame> = emptyMap(),
    val pose: String? = null,
    @SerialName("background_embedded") val backgroundEmbedded: Boolean = false,
    @SerialName("default_background") val defaultBackground: String? = null,
    @SerialName("requested_emotions") val requestedEmotions: List<String> = emptyList(),
)

@Serializable
data class FallbackFrame(val path: String, @SerialName("actual_emotion") val actualEmotion: String)

data class ResolvedFrame(val path: String, val requestedEmotion: String, val actualEmotion: String)

fun CharacterEntry.resolveFrame(emotion: String): ResolvedFrame? {
    exactFrames[emotion]?.let { return ResolvedFrame(it.path, emotion, emotion) }
    fallback[emotion]?.let { return ResolvedFrame(it.path, emotion, it.actualEmotion) }
    return exactFrames["neutral"]?.let { ResolvedFrame(it.path, emotion, "neutral") }
}

@Serializable
data class FrameEntry(
    val path: String,
    val size: List<Int> = emptyList(),
    @SerialName("alpha_bbox") val alphaBox: List<Int> = emptyList(),
    val opaque: Boolean = false,
    val sha256: String? = null,
)

@Serializable
data class CharacterRegistry(val characters: Map<String, CharacterEntry>)

data class Catalog(val missions: List<Mission>, val characters: List<CharacterEntry>, val visuals: VisualRegistry = VisualRegistry(), val modeCases: List<ModeCase> = emptyList(), val neuroPack: NeuroPack = NeuroPack(emptyList()), val studioPack: StudioPack = StudioPack(), val archive: ArchivePack = ArchivePack()) {
    val scriptedCount: Int get() = missions.count { it.scripted }
    val playableCount: Int get() = missions.count { it.playable }
    fun availableCount(completed: Set<String>) = missions.count { it.available(completed) }
    fun mission(id: String?): Mission? = missions.firstOrNull { it.id == id }
}

object CatalogReader {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(open: (String) -> String): Catalog {
        val entries = json.decodeFromString<MissionIndex>(open("full_mission_index.json")).entries
        val index = json.decodeFromString<LegacyIndex>(open("dialogue_index.json")).missions
        require(index.map { it.id }.distinct().size == index.size)
        val legacy = index.associateBy { it.id }
        require(entries.filter { it.graphSchema == "legacy_1" }.map { it.id }.toSet() == legacy.keys) {
            "Индексы сценариев не совпадают"
        }
        val missions = entries.map { mission ->
            val info = legacy[mission.id]
            if (info == null) mission.copy(category = if (mission.playable) "social" else "concept")
            else {
                require(info.path == mission.graphPath)
                mission.copy(chapter = info.chapter, category = info.type, prerequisites = info.unlock.allOf,
                    optional = info.unlock.optional, skills = info.skills, actorIds = info.actorIds, difficulty = info.difficulty)
            }
        }
        val registry = json.decodeFromString<CharacterRegistry>(open("full_character_registry.json"))
        require(missions.map { it.id }.distinct().size == missions.size) { "Повтор ID миссии" }
        require(missions.all { mission -> mission.prerequisites.all { it in legacy } })
        require(registry.characters.all { (key, actor) -> key == actor.id }) { "Некорректный ID персонажа" }
        val cases = json.decodeFromString<ModeCasePack>(open("modes/practice_cases.json")).cases
        require(cases.map { it.id }.distinct().size == cases.size)
        cases.forEach { case ->
            case.validate()
            require(missions.any { it.id == case.sourceMissionId && it.playable })
        }
        val neuro = json.decodeFromString<NeuroPack>(open("modes/neuro_cases.json"))
        neuro.validate()
        require(neuroGames.all { game -> missions.any { it.id == game.unlock && it.playable } })
        val playable = missions.filter { it.playable }.map { it.id }.toSet()
        val studio = json.decodeFromString<StudioPack>(open("modes/studio.json")).also { it.validate(playable) }
        val archive = json.decodeFromString<ArchivePack>(open("modes/archive.json")).also { it.validate(playable) }
        return Catalog(missions, registry.characters.values.toList(), VisualRegistry.read(open), cases, neuro, studio, archive)
    }
}
