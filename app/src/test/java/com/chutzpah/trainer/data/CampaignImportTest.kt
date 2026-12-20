package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.math.BigInteger

class CampaignImportTest {
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(assets, it).readText() }
    private fun scenario(mission: Mission) = ScenarioReader.read(mission) { File(assets, it).readText() }
    private fun engine(id: String) = DialogueEngine(scenario(requireNotNull(catalog.mission(id))))
    private val json = Json { ignoreUnknownKeys = true }

    private data class RouteKey(val node: String, val points: Int, val decisions: Int)
    private data class Coverage(val paths: BigInteger, val states: Int, val endings: Set<String>)

    /**
     * The authored graphs branch only by selected choice or accumulated points. Histories, facts
     * and actor states do not alter routing. Memoizing node/points/decision count therefore
     * counts every choice chain exactly, including B10's 3^20 chains, without exponential memory.
     * Each distinct routing state is executed through DialogueEngine, not a separate simulator.
     */
    private fun cover(engine: DialogueEngine): Coverage {
        val graph = engine.graph
        val memo = hashMapOf<RouteKey, BigInteger>()
        val reached = mutableSetOf<String>()
        val endings = mutableSetOf<String>()
        val choicesSeen = mutableSetOf<Pair<String, String>>()
        fun walk(attempt: Attempt): BigInteger {
            val key = RouteKey(attempt.nodeId, attempt.points, attempt.decisions)
            memo[key]?.let { return it }
            assertTrue("decision cap", attempt.decisions <= graph.maxDecisions)
            assertTrue("fact outside graph", attempt.facts.all { it in graph.facts })
            assertEquals(graph.cast.toSet(), attempt.actors.keys)
            graph.scoring?.let { assertTrue("points out of range: ${attempt.points}/${it.maxPoints}", attempt.points in 0..it.maxPoints) }
            if (reached.add(attempt.nodeId)) {
                val restored = json.decodeFromString<Attempt>(json.encodeToString(Attempt.serializer(), attempt))
                assertEquals(attempt, restored)
                assertEquals(engine.choices(attempt), engine.choices(restored))
            }
            val node = engine.node(attempt)
            val count = if (attempt.finished) {
                endings.add(attempt.nodeId)
                assertNotNull(engine.outcome(attempt))
                BigInteger.ONE
            } else {
                val options = engine.choices(attempt)
                assertEquals(node.choices.map { it.id }.toSet(), options.map { it.id }.toSet())
                if (options.isEmpty()) {
                    val next = engine.advance(attempt)
                    assertEquals(attempt.decisions, next.decisions)
                    walk(next)
                } else options.fold(BigInteger.ZERO) { sum, choice ->
                    choicesSeen.add(attempt.nodeId to choice.id)
                    val next = engine.choose(attempt, choice.id)
                    assertEquals(attempt.decisions + if (choice.decision) 1 else 0, next.decisions)
                    assertEquals(attempt.points + choice.points, next.points)
                    assertTrue(next.facts.containsAll(attempt.facts + choice.revealed))
                    assertTrue(next.flags.containsAll(attempt.flags + choice.flags))
                    sum + walk(next)
                }
            }
            memo[key] = count
            return count
        }
        val paths = walk(engine.start(seed = 314159))
        assertEquals(graph.nodes.filterValues { it.scoreRoutes.isEmpty() }.keys, reached)
        assertEquals(graph.nodes.filterValues { it.ending != null }.keys, endings)
        assertEquals(graph.nodes.flatMap { (id, node) -> node.choices.map { id to it.id } }.toSet(), choicesSeen)
        return Coverage(paths, memo.size, endings)
    }

    @Test fun everyIndexedReadyGraphIsPackagedUnchangedAndAllRoutesAreReachable() {
        val ready = catalog.missions.filter { it.playable }
        assertEquals(166, ready.size)
        assertEquals(153, ready.count { it.graphSchema == "legacy_1" })
        assertEquals(13, ready.count { it.graphSchema == "group_prototype_1" })
        assertEquals(63, catalog.missions.count { !it.playable })
        val paths = ready.map { requireNotNull(it.graphPath).removePrefix("content/") }.toSet()
        assertEquals(154, paths.size) // 153 individual graphs and one group pack.
        paths.forEach { path -> assertArrayEquals(path, File(content, path).readBytes(), File(assets, path).readBytes()) }
        assertEquals(153, File(assets, "dialogues").listFiles().orEmpty().count { it.extension == "json" })

        val failures = mutableListOf<String>()
        var allPaths = BigInteger.ZERO
        var allStates = 0
        var endingCount = 0
        var fallbackCount = 0
        var timerCount = 0
        for (mission in ready) {
            runCatching {
                val graph = scenario(mission)
                assertEquals(mission.id, graph.id)
                graph.cast.forEach { id -> assertNotNull("Missing actor $id", catalog.characters.firstOrNull { it.id == id }) }
                for (node in graph.nodes.values) for ((actorId, patch) in node.updates) {
                    val actor = catalog.characters.single { it.id == actorId }
                    val emotion = patch.emotion ?: "neutral"
                    if (actorId == "terminal") {
                        val path = catalog.visuals.terminal[emotion] ?: catalog.visuals.terminal["neutral"]
                        assertTrue("Missing Terminal panel", path != null && File(assets, path).isFile)
                    } else {
                        val frame = requireNotNull(actor.resolveFrame(emotion)) { "Missing fallback $actorId/$emotion" }
                        assertTrue(frame.path, File(assets, frame.path).isFile)
                        assertTrue(actor.exactFrames.values.any { it.path == frame.path } || actor.fallback.values.any { it.path == frame.path })
                        if (frame.actualEmotion != frame.requestedEmotion) fallbackCount++
                    }
                }
                val coverage = cover(DialogueEngine(graph))
                allPaths += coverage.paths
                allStates += coverage.states
                endingCount += coverage.endings.size
                if (graph.timer != null && graph.timer != kotlinx.serialization.json.JsonNull) timerCount++
                if (mission.id == "B10") assertEquals(BigInteger.valueOf(3).pow(20), coverage.paths)
            }.onFailure { error -> failures.add("${mission.id}: ${error.javaClass.simpleName}: ${error.message}") }
        }
        assertTrue("Campaign failures:\n" + failures.joinToString("\n"), failures.isEmpty())
        println("CAMPAIGN AUDIT: ${ready.size} graphs; $allStates routing states; $endingCount reachable endings; $allPaths choice chains; $fallbackCount fallback references; $timerCount authored timers")
    }

    @Test fun prerequisitesAreAuthoritativeAndCompletionNeverRelocks() {
        val start = GameProgress()
        val m01 = requireNotNull(catalog.mission("M01"))
        val m02 = requireNotNull(catalog.mission("M02"))
        val a01 = requireNotNull(catalog.mission("A01"))
        val b01 = requireNotNull(catalog.mission("B01"))
        assertTrue(m01.available(start.completedIds))
        assertFalse(m02.available(start.completedIds))
        assertFalse(a01.available(start.completedIds))
        assertFalse(b01.available(start.completedIds))
        val e = engine("M01")
        val initial = e.start(7)
        val completed = e.choose(e.choose(e.choose(initial, "ask"), "apply"), "resolve")
        val game = start.record(completed, e.outcome(completed))
        assertTrue(m02.available(game.completedIds))
        assertTrue(a01.available(game.completedIds))
        assertFalse(b01.available(game.completedIds))
        val failed = e.choose(e.choose(e.start(8), "rash"), "jump_keep")
        assertFalse(e.outcome(failed)!!.unlocksNext)
        val restarted = game.record(failed, e.outcome(failed))
        assertTrue(m02.available(restarted.completedIds))
        assertEquals(6, restarted.bestPoints["M01"])
        val exit = e.choose(e.choose(e.start(9), "pause"), "pause_exit")
        assertTrue(e.outcome(exit)!!.unlocksNext)
        // Old saves lack completedMissionIds. Their authored qualified/completed endings still count.
        val old = json.decodeFromString<GameProgress>("""{"latestOutcomes":{"M01":{"missionId":"M01","ending":"resolved","points":6}}}""")
        assertTrue("M01" in old.completedIds)
        assertTrue(m02.available(old.completedIds))
        // Topologically complete everything that can open, proving there is no broken gate chain.
        val ready = catalog.missions.filter { it.playable }
        val done = mutableSetOf<String>()
        while (true) {
            val next = ready.filter { it.id !in done && it.available(done) }
            if (next.isEmpty()) break
            done.addAll(next.map { it.id })
        }
        assertEquals(ready.map { it.id }.toSet(), done)
        assertFalse(requireNotNull(catalog.mission("CITY01")).available(done))
    }

    @Test fun authoredRecallDoesNotLeakIntoUnrelatedCircles() {
        for ((target, link) in GameProgress.recallLinks) {
            val source = engine(link.first).graph
            val destination = engine(target).graph
            assertTrue("Unexpected audience in $target", destination.cast.all { it in source.cast })
            assertTrue("Missing memory key ${link.second}", source.nodes.values.any { link.second in it.memory })
            val outcome = Outcome(link.first, "review", memory = mapOf(link.second to JsonPrimitive("observed")),
                consequence = "Разбор", sceneLine = "Реплика")
            val game = GameProgress(latestOutcomes = mapOf(link.first to outcome))
            assertTrue(game.recallFor(target).single().contains("Реплика"))
            assertTrue(game.recallFor("GS35").isEmpty())
            assertTrue(game.recallFor("GS37").isEmpty())
            assertTrue(GameProgress(latestOutcomes = mapOf(link.first to outcome.copy(memory = emptyMap()))).recallFor(target).isEmpty())
        }
    }

    @Test fun rewrittenSampleMissionsExplainEveryOptionAndKeepScoring() {
        for (id in listOf("M05", "M33")) {
            val e = engine(id)
            val choices = e.graph.nodes.values.flatMap { it.choices }
            assertTrue(id, choices.isNotEmpty() && choices.all { it.explanation.isNotBlank() })
            assertEquals(id, choices.size, choices.map { it.text }.toSet().size)
            val start = e.start(seed = 5)
            val full = e.choose(e.choose(e.choose(start, "ask"), "apply"), "resolve")
            assertEquals(id, 6, full.points)
            val partial = e.choose(e.choose(e.choose(start, "ask_soft"), "apply_soft"), "resolve_soft")
            assertEquals(id, 3, partial.points)
            assertEquals(id, 3, partial.decisions)
        }
    }

    @Test fun bossPauseIsACountedDecisionWorthNoPointsAndContinueIsNot() {
        val e = engine("B10")
        val initial = e.start(7)
        val pause = e.choose(initial, "phase01_pause")
        assertEquals(1, pause.decisions)
        // Pausing is always allowed and reveals facts, but it must not earn credit by itself.
        assertEquals(0, pause.points)
        assertTrue(pause.observedCriteria.isEmpty())
        val proceed = e.choose(pause, e.choices(pause).single().id)
        assertEquals(1, proceed.decisions)
        assertEquals(2, e.node(proceed).phase)
    }
}
