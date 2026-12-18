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
)

@Serializable
data class FrameEntry(val path: String)

@Serializable
data class CharacterRegistry(val characters: Map<String, CharacterEntry>)

data class Catalog(val missions: List<Mission>, val characters: List<CharacterEntry>) {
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
        return Catalog(missions, registry.characters.values.toList())
    }
}
