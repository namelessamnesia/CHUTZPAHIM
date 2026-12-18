package com.chutzpah.trainer.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class VisualTheme(
    val name: String = "Аппаратные панели",
    val font: String = "09_grotesk",
    val title: String = "06_circuit",
    val answer: String = "08_charcoal_inset/answer_02",
    val nav: String = "04_lime_pixel_keycaps/back",
    val journal: String = "05_mechanical_keycap_variants/glossy_idea_navy",
    val tone: String = "dark",
    val speech: String = "06_hardware_display_transport/display_extra_wide",
) {
    val light get() = tone == "light"
    fun path(asset: String) = "assets/$asset.webp"
}

@Serializable
data class SceneProfile(
    val shot: String? = null,
    @SerialName("visible_width_fraction") val visibleWidth: Float = .76f,
    @SerialName("max_visible_height_fraction_of_stage") val visibleHeight: Float = .90f,
)
@Serializable
data class VisualProfile(
    val theme: String,
    @SerialName("preferred_background") val preferredBackground: String? = null,
    @SerialName("scene_profile") val scene: SceneProfile? = null,
)
@Serializable
data class Location(
    val id: String, val name: String,
    @SerialName("asset_status") val status: String,
)

@Serializable
private data class ThemePack(
    val themes: Map<String, VisualTheme>,
    @SerialName("character_profiles") val profiles: Map<String, VisualProfile>,
    @SerialName("terminal_ui_sprite_policy") val terminal: Map<String, String>,
)
@Serializable private data class BindingPack(val bindings: Map<String, String>)

data class VisualRegistry(
    val themes: Map<String, VisualTheme> = emptyMap(),
    val profiles: Map<String, VisualProfile> = emptyMap(),
    val terminal: Map<String, String> = emptyMap(),
    val bindings: Map<String, String> = emptyMap(),
    val locations: Map<String, Location> = emptyMap(),
) {
    fun theme(actorId: String?, layout: String?, override: String): VisualTheme {
        val id = if (override != "auto" && override in themes) override else when (layout) {
            "group_chat" -> "violet"
            "social_feed" -> "charcoal"
            "ensemble" -> "charcoal"
            "memory" -> "violet"
            else -> profiles[actorId]?.theme ?: "hardware"
        }
        return themes[id] ?: VisualTheme()
    }
    fun background(id: String?): String? = id?.takeIf { it in studioBackgrounds }?.let { "assets/backgrounds/$it.png" }
    companion object {
        private val studioBackgrounds = setOf("amber_room", "black_stage", "blue_glass", "final_stage",
            "graphite", "neuro_lab", "pink_studio", "silver_studio", "terminal_dark", "white_studio")
        fun read(open: (String) -> String): VisualRegistry {
            val json = Json { ignoreUnknownKeys = true }
            val themePack = json.decodeFromString<ThemePack>(open("ui/ui_theme_registry.json"))
            val bindings = json.decodeFromString<BindingPack>(open("social/11_ui_asset_bindings.json"))
            val locations = json.decodeFromString<List<Location>>(open("social/03_locations.json"))
            return VisualRegistry(themePack.themes, themePack.profiles, themePack.terminal, bindings.bindings,
                locations.associateBy { it.id })
        }
    }
}
