package com.chutzpah.trainer.engine

import com.chutzpah.trainer.data.Mission
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonPrimitive

/** Runtime representation shared by both authored graph formats. */
data class Scenario(
    val id: String,
    val title: String,
    val context: String,
    val goal: String,
    val cast: List<String>,
    val entry: String,
    val nodes: Map<String, SceneNode>,
    val facts: Map<String, String> = emptyMap(),
    val visibleFacts: Set<String> = emptySet(),
    val scoring: Scoring? = null,
    val shuffleChoices: Boolean = true,
    val maxDecisions: Int = 32,
    val layout: String? = null,
    val timer: JsonElement? = null,
)

data class SceneNode(
    val speaker: String? = null,
    val line: String = "",
    val context: String? = null,
    val updates: Map<String, ActorPatch> = emptyMap(),
    val shot: String? = null,
    val background: String? = null,
    val holdMs: Int = 0,
    val choices: List<Choice> = emptyList(),
    val next: String? = null,
    val scoreRoutes: List<ScoreRoute> = emptyList(),
    val evidence: Set<String> = emptySet(),
    val memory: Map<String, JsonElement> = emptyMap(),
    val observation: String? = null,
    val ending: String? = null,
    val report: Map<String, String> = emptyMap(),
    val reportFacts: Set<String> = emptySet(),
    val phase: Int? = null,
    val phaseTotal: Int? = null,
    val interaction: String? = null,
)

@Serializable
data class ActorPatch(val emotion: String? = null, val gaze: String? = null, val pose: String? = null)

@Serializable
data class Choice(
    val id: String,
    val text: String,
    val next: String,
    val decision: Boolean = true,
    val kind: String? = null,
    val points: Int = 0,
    @SerialName("revealed_fact_ids") val revealed: Set<String> = emptySet(),
    @SerialName("flags_add") val flags: Set<String> = emptySet(),
    @SerialName("criterion_delta") val criteria: Map<String, Int> = emptyMap(),
    /** Optional authored reason shown in the post-mission review for every option, including partial ones. */
    val explanation: String = "",
)

@Serializable
data class ScoreRoute(@SerialName("min_ratio") val minRatio: Double, val next: String)

@Serializable
data class Scoring(
    val weights: Map<String, Int>,
    @SerialName("max_points") val maxPoints: Int,
    @SerialName("criterion_max") val criterionMax: Map<String, Int>,
)

@Serializable private data class Fact(val id: String, val text: String)
@Serializable private data class Direction(val shot: String? = null, val background: String? = null, val interaction: String? = null)
@Serializable private data class LegacyScene(val background: String? = null, val layout: String? = null)
@Serializable private data class LegacyNode(
    val character: String,
    val emotion: String,
    val line: String,
    val context: String? = null,
    val choices: List<Choice> = emptyList(),
    val direction: Direction = Direction(),
    val evidence: Set<String> = emptySet(),
    @SerialName("auto_next_by_score") val scoreRoutes: List<ScoreRoute> = emptyList(),
    val ending: String? = null,
    val report: JsonObject = JsonObject(emptyMap()),
    val phase: Int? = null,
    @SerialName("phase_total") val phaseTotal: Int? = null,
)
@Serializable private data class LegacyGraph(
    @SerialName("schema_version") val schemaVersion: Int,
    val id: String,
    val title: String,
    val goal: String,
    val context: String,
    @SerialName("character_ids") val cast: List<String>,
    val entry: String,
    val scene: LegacyScene = LegacyScene(),
    val nodes: Map<String, LegacyNode>,
    @SerialName("visible_facts") val visible: List<Fact> = emptyList(),
    @SerialName("hidden_facts") val hidden: List<Fact> = emptyList(),
    val scoring: Scoring,
    @SerialName("shuffle_choices") val shuffle: Boolean = true,
    @SerialName("max_decisions") val maxDecisions: Int = 32,
    val timer: JsonElement? = null,
)

@Serializable private data class GroupBeat(
    val speaker: String? = null,
    val line: String,
    @SerialName("actor_updates") val updates: Map<String, ActorPatch> = emptyMap(),
    val shot: String? = null,
    @SerialName("hold_ms") val holdMs: Int = 0,
)
@Serializable private data class GroupNode(
    val type: String,
    val beats: List<GroupBeat> = emptyList(),
    val prompt: String? = null,
    val choices: List<Choice> = emptyList(),
    val next: String? = null,
    val observation: String? = null,
    val debrief: String? = null,
    @SerialName("memory_updates") val memory: Map<String, JsonElement> = emptyMap(),
)
@Serializable private data class GroupGraph(
    val id: String,
    val layout: String,
    val title: String,
    val location: String,
    val cast: List<String>,
    val context: String,
    val task: String,
    val entry: String,
    val nodes: Map<String, GroupNode>,
)
@Serializable private data class GroupPack(
    @SerialName("schema_version") val schemaVersion: String,
    val graphs: List<GroupGraph>,
)

object ScenarioReader {
    private val json = Json { ignoreUnknownKeys = true }
    fun read(mission: Mission, open: (String) -> String): Scenario {
        val path = requireNotNull(mission.graphPath)
        require(mission.playable && path.startsWith("content/") && ".." !in path.split('/'))
        val source = open(path.removePrefix("content/"))
        val scenario = when (mission.graphSchema) {
            "legacy_1" -> legacy(source)
            "group_prototype_1" -> group(source, mission.id)
            else -> error("Unsupported graph schema: ${mission.graphSchema}")
        }
        require(scenario.id == mission.id)
        validate(scenario)
        return scenario
    }

    private fun legacy(source: String): Scenario {
        val graph = json.decodeFromString<LegacyGraph>(source)
        require(graph.schemaVersion == 1)
        return Scenario(
            graph.id, graph.title, graph.context, graph.goal, graph.cast, graph.entry,
            graph.nodes.mapValues { (_, node) ->
                SceneNode(
                    speaker = node.character, line = node.line, context = node.context,
                    updates = mapOf(node.character to ActorPatch(emotion = node.emotion)),
                    shot = node.direction.shot, background = node.direction.background ?: graph.scene.background,
                    choices = node.choices, scoreRoutes = node.scoreRoutes,
                    evidence = node.evidence, ending = node.ending,
                    report = node.report.mapNotNull { (key, value) ->
                        (value as? JsonPrimitive)?.takeIf { it.isString }?.let { key to it.content }
                    }.toMap(),
                    reportFacts = (node.report["phase_facts"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }.toSet(),
                    phase = node.phase, phaseTotal = node.phaseTotal, interaction = node.direction.interaction,
                )
            },
            facts = (graph.visible + graph.hidden).associate { it.id to it.text },
            visibleFacts = graph.visible.map { it.id }.toSet(),
            scoring = graph.scoring, shuffleChoices = graph.shuffle, maxDecisions = graph.maxDecisions,
            layout = graph.scene.layout?.takeUnless { it == "dialogue" }, timer = graph.timer,
        )
    }

    private fun group(source: String, id: String): Scenario {
        val pack = json.decodeFromString<GroupPack>(source)
        require(pack.schemaVersion == "group_prototype_1")
        val graph = pack.graphs.single { it.id == id }
        val nodes = buildMap {
            for ((key, node) in graph.nodes) {
                require('#' !in key)
                when (node.type) {
                    "decision" -> put(key, SceneNode(line = requireNotNull(node.prompt),
                        choices = node.choices, background = graph.location))
                    "scene", "ending" -> {
                        require(node.beats.isNotEmpty())
                        node.beats.forEachIndexed { index, beat ->
                            val last = index == node.beats.lastIndex
                            put(if (index == 0) key else "$key#$index", SceneNode(
                                speaker = beat.speaker, line = beat.line, updates = beat.updates,
                                shot = beat.shot, background = graph.location, holdMs = beat.holdMs,
                                next = if (last) node.next else "$key#${index + 1}",
                                memory = if (last) node.memory else emptyMap(),
                                observation = if (last) node.observation else null,
                                ending = if (last && node.type == "ending") "review" else null,
                                report = if (last && node.debrief != null) mapOf("debrief" to node.debrief) else emptyMap(),
                            ))
                        }
                    }
                    else -> error("Unknown group node type: ${node.type}")
                }
            }
        }
        return Scenario(graph.id, graph.title, graph.context, graph.task, graph.cast,
            graph.entry, nodes, scoring = null, layout = graph.layout)
    }

    fun validate(graph: Scenario) {
        require(graph.entry in graph.nodes && graph.maxDecisions > 0)
        require(graph.cast.distinct().size == graph.cast.size)
        val reached = mutableSetOf<String>()
        val active = mutableSetOf<String>()
        fun visit(id: String) {
            require(id !in active) { "Cycle at $id" }
            if (!reached.add(id)) return
            active.add(id)
            val node = requireNotNull(graph.nodes[id]) { "Unknown node $id" }
            require(node.speaker == null || node.speaker in graph.cast)
            require(node.updates.keys.all { it in graph.cast })
            require(node.evidence.all { it in graph.facts })
            require(node.reportFacts.all { it in graph.facts })
            require(node.phase == null || node.phaseTotal != null && node.phase in 1..node.phaseTotal)
            require(node.choices.all { it.points >= 0 && it.criteria.values.all { v -> v >= 0 } })
            require(node.choices.map { it.id }.distinct().size == node.choices.size)
            require(node.choices.all { choice -> choice.revealed.all { it in graph.facts } })
            val edges = node.choices.map { it.next } + listOfNotNull(node.next) + node.scoreRoutes.map { it.next }
            require(listOf(node.choices.isNotEmpty(), node.next != null, node.scoreRoutes.isNotEmpty(), node.ending != null).count { it } == 1) {
                "Node $id must have exactly one transition type"
            }
            if (node.scoreRoutes.isNotEmpty()) {
                require(graph.scoring != null && graph.scoring.maxPoints > 0)
                require(node.scoreRoutes.last().minRatio == 0.0)
                require(node.scoreRoutes.zipWithNext().all { (a, b) -> a.minRatio >= b.minRatio })
            }
            edges.forEach(::visit)
            active.remove(id)
        }
        visit(graph.entry)
        require(reached == graph.nodes.keys) { "Unreachable nodes: ${graph.nodes.keys - reached}" }
        require(graph.visibleFacts.all { it in graph.facts })
    }
}
