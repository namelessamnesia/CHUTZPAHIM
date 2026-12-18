package com.chutzpah.trainer.data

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
) {
    val scripted: Boolean get() = !graphPath.isNullOrBlank()
}

@Serializable
data class MissionIndex(val entries: List<Mission>)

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

data class Catalog(val missions: List<Mission>, val characters: List<CharacterEntry>, val visuals: VisualRegistry = VisualRegistry()) {
    val scriptedCount: Int get() = missions.count { it.scripted }
    fun mission(id: String?): Mission? = missions.firstOrNull { it.id == id }
}

object CatalogReader {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(open: (String) -> String): Catalog {
        val missions = json.decodeFromString<MissionIndex>(open("full_mission_index.json")).entries
        val registry = json.decodeFromString<CharacterRegistry>(open("full_character_registry.json"))
        require(missions.map { it.id }.distinct().size == missions.size) { "Повтор ID миссии" }
        require(registry.characters.all { (key, actor) -> key == actor.id }) { "Некорректный ID персонажа" }
        return Catalog(missions, registry.characters.values.toList(), VisualRegistry.read(open))
    }
}
