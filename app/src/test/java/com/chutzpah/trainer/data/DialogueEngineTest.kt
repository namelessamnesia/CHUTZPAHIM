package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DialogueEngineTest {
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val catalog = CatalogReader.read { File(content, it).readText() }
    private fun engine(id: String): DialogueEngine = DialogueEngine(ScenarioReader.read(
        requireNotNull(catalog.mission(id))) { File(content, it).readText() })
    private val json = Json { ignoreUnknownKeys = true }

    private fun walk(engine: DialogueEngine, attempt: Attempt): List<Attempt> {
        // Every displayed state must survive serialization unchanged, including order and actors.
        val restored = json.decodeFromString<Attempt>(json.encodeToString(Attempt.serializer(), attempt))
        assertEquals(attempt, restored)
        if (restored.finished) return listOf(restored)
        val choices = engine.choices(restored)
        if (choices.isEmpty()) return walk(engine, engine.advance(restored))
        return choices.flatMap { walk(engine, engine.choose(restored, it.id)) }
    }

    @Test fun everyAuthoredPathEndsAndFramesResolveWithoutSubstitutingActors() {
        listOf("M01", "GS01", "GS02", "GS35", "GS37").forEach { id ->
            val engine = engine(id)
            val endings = walk(engine, engine.start(seed = 123))
            assertTrue(id, endings.size >= 9)
            assertTrue(id, endings.map { it.nodeId }.distinct().size >= 3)
            endings.forEach { end ->
                val outcome = requireNotNull(engine.outcome(end))
                assertTrue(end.decisions <= engine.graph.maxDecisions)
                assertEquals(id, outcome.missionId)
                assertEquals(engine.graph.cast.toSet(), end.actors.keys)
            }
            for (node in engine.graph.nodes.values) for ((actorId, patch) in node.updates) {
                val actor = catalog.characters.single { it.id == actorId }
                val emotion = patch.emotion ?: "neutral"
                val frame = actor.resolveFrame(emotion)
                if (actor.exactFrames.isEmpty()) assertNull(frame)
                else {
                    assertNotNull("$id $actorId $emotion", frame)
                    val resolved = requireNotNull(frame)
                    assertTrue(File(content.parentFile, resolved.path).isFile)
                    assertTrue(actor.exactFrames.values.any { it.path == resolved.path } ||
                        actor.fallback.values.any { it.path == resolved.path })
                }
            }
        }
    }

    @Test fun legacyChoicesRevealFactsAndScoreWithoutCountingEmotion() {
        val e = engine("M01")
        val start = e.start(seed = 4)
        assertFalse("fact_1" in start.facts)
        assertNull(e.criterionPercent(start, "understanding"))
        assertEquals(3, e.choices(start).size)
        val verify = e.choose(start, "ask")
        assertEquals("evidence", verify.nodeId)
        assertTrue("fact_1" in verify.facts)
        assertEquals(2, verify.points)
        val end = e.choose(e.choose(verify, "apply"), "resolve")
        assertEquals(6, end.points)
        assertEquals(100, e.weightedPercent(end))
        assertEquals("resolved", e.outcome(end)?.ending)
        val rash = e.choose(start, "rash")
        assertTrue("premature" in rash.flags)
        assertEquals(0, e.criterionPercent(rash, "understanding"))
        val recover = e.choose(rash, "jump_repair")
        assertTrue("recovered" in recover.flags)
        assertEquals(1, recover.points)
        val exit = e.choose(e.choose(start, "pause"), "pause_exit")
        assertEquals("qualified_exit", e.outcome(exit)?.ending)
        assertNull(e.criterionPercent(exit, "information"))
    }

    private fun nextDecision(e: DialogueEngine, start: Attempt): Attempt {
        var a = start
        while (!a.finished && e.choices(a).isEmpty()) a = e.advance(a)
        return a
    }

    @Test fun groupActorsRemainIndependentAndOnlyReachedMemoryIsRecorded() {
        val e = engine("GS01")
        val first = e.start(seed = 99)
        assertEquals("confidence", first.actors.getValue("social_07").emotion)
        val second = e.advance(first)
        assertEquals("confidence", second.actors.getValue("social_07").emotion)
        assertEquals("confusion", second.actors.getValue("social_06").emotion)
        assertEquals("thoughtful", second.actors.getValue("social_31").emotion)
        assertEquals("joy", first.actors.getValue("social_06").emotion)
        val decision = nextDecision(e, second)
        assertTrue(decision.memory.isEmpty())
        val branch = e.choose(decision, "branch_1")
        assertEquals(JsonPrimitive(true), branch.memory["yoga_checked_votes"])
        assertFalse("yoga_schedule" in branch.memory)
        val finalDecision = nextDecision(e, branch)
        val end = nextDecision(e, e.choose(finalDecision, "ending_2"))
        assertTrue(end.finished)
        assertEquals(JsonPrimitive("one_optional"), end.memory["yoga_schedule"])
        assertNull(e.outcome(end)?.points)
        val game = GameProgress().record(end, e.outcome(end))
        assertTrue(game.recallFor("GS02").single().contains("GS01"))
        assertTrue(game.recallFor("GS35").isEmpty())
        assertTrue(game.recallFor("GS37").isEmpty())
        val replay = e.start(seed = 100)
        assertTrue(replay.memory.isEmpty())
        val persisted = game.record(replay, null)
        assertEquals(game.latestOutcomes, persisted.latestOutcomes)
    }

    @Test fun exactAndFallbackFramesAreDistinguished() {
        val actor = CharacterEntry("x", "X", "test", mapOf("neutral" to FrameEntry("neutral.webp")),
            mapOf("happy" to FallbackFrame("neutral.webp", "neutral")))
        assertEquals("neutral", actor.resolveFrame("happy")?.actualEmotion)
        assertEquals("happy", actor.resolveFrame("happy")?.requestedEmotion)
        assertNull(actor.copy(exactFrames = emptyMap(), fallback = emptyMap()).resolveFrame("happy"))
    }

    @Test fun technicalScoreRouteAndNonDecisionDoNotCountAsAChoice() {
        val graph = Scenario("test", "test", "", "", listOf("a"), "start", mapOf(
            "start" to SceneNode(choices = listOf(Choice("continue", "Дальше", "assess", decision = false))),
            "assess" to SceneNode(scoreRoutes = listOf(ScoreRoute(0.8, "high"), ScoreRoute(0.0, "low"))),
            "high" to SceneNode(ending = "resolved"), "low" to SceneNode(ending = "unresolved"),
        ), scoring = Scoring(emptyMap(), 2, emptyMap()))
        ScenarioReader.validate(graph)
        val e = DialogueEngine(graph)
        val end = e.choose(e.start(1), "continue")
        assertEquals("low", end.nodeId)
        assertEquals(0, end.decisions)
    }
}
