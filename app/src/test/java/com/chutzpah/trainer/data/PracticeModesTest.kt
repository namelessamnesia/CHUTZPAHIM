package com.chutzpah.trainer.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.chutzpah.trainer.engine.*
import java.io.File
import java.io.ByteArrayInputStream
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PracticeModesTest {
    @get:Rule val temp = TemporaryFolder()
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val packaged = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(content, it).readText() }
    private fun scenario(mission: Mission) = ScenarioReader.read(mission) { File(content, it).readText() }
    private fun engine(id: String) = DialogueEngine(scenario(requireNotNull(catalog.mission(id))))

    @Test fun authoredReferencesAndAllPracticeBranchesAreValid() {
        assertEquals(10, catalog.modeCases.size)
        assertEquals(5, catalog.modeCases.count { it.mode == UNMASK })
        assertEquals(5, catalog.modeCases.count { it.mode == OTHER_SIDE })
        assertArrayEquals(File(content, "modes/practice_cases.json").readBytes(), File(packaged, "modes/practice_cases.json").readBytes())
        var endings = 0
        for (case in catalog.modeCases) {
            case.validate()
            val graph = engine(case.sourceMissionId).graph
            assertTrue(case.clueIds.all { it in graph.facts })
            assertFalse(case.available(emptySet()))
            assertTrue(case.available(setOf(case.sourceMissionId)))
            fun walk(initial: ModeRun) {
                initial.validate(case)
                if (initial.finished(case)) {
                    assertTrue(initial.percent(case) in 0..100)
                    endings++
                    return
                }
                val step = requireNotNull(initial.step(case))
                if (initial.revealed < step.requiredClues) {
                    try { initial.answer(case, step.options.first().id); fail("Cannot answer before inspecting clue") }
                    catch (_: IllegalArgumentException) {}
                    walk(initial.reveal(case))
                } else {
                    assertEquals(initial.options(case), initial.options(case))
                    for (opt in initial.options(case)) walk(initial.answer(case, opt.id))
                }
            }
            if (case.mode == UNMASK) walk(ModeRun(case.id, 123))
            else for (side in listOf("left", "right")) {
                val run = ModeRun(case.id, 123, side)
                assertNotEquals(side, run.step(case)?.role)
                assertEquals(side, case.stepsFor(side)[1].role)
                assertNull(case.stepsFor(side).last().role)
                walk(run)
            }
        }
        assertEquals(405, endings)
        println("MODE AUDIT: ${catalog.modeCases.size} cases, $endings complete answer paths; all clues resolve")
    }

    @Test fun arenaUsesRealActorsSkillsDifficultyAndUnlocks() {
        assertTrue(catalog.arenaPool(emptySet()).isEmpty())
        val all = catalog.missions.filter { it.playable }.map { it.id }.toSet()
        val pool = catalog.arenaPool(all)
        assertEquals(153, pool.size)
        assertTrue(pool.all { it.actorIds.isNotEmpty() && (it.difficulty ?: 0) in 1..10 })
        val selected = catalog.arenaPool(all, ArenaFilter("analyst", "Logical Thinking", 4))
        assertTrue(selected.isNotEmpty())
        assertTrue(selected.all { "analyst" in it.actorIds && "Logical Thinking" in it.skills && it.difficulty == 4 })
        val session = ArenaSession.create(pool, 5, 17, "test")
        assertEquals(5, session.missionIds.distinct().size)
        assertEquals(session, ArenaSession.create(pool, 5, 17, "test"))
        assertFalse(session.finished)
        assertNull(session.average)
    }

    @Test fun separatePersistenceResumeBackupAndNoDuplicateScoring() = runBlocking {
        val file = temp.root.resolve("modes.preferences_pb")
        var job = SupervisorJob()
        fun store() = ProgressStore(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file })
        var store = store()
        val base = GameProgress(completedMissionIds = setOf("M01","M04","M09"), trainingVersion = 1)
        val unmask = catalog.modeCases.single { it.sourceMissionId == "M04" }
        val side = catalog.modeCases.single { it.sourceMissionId == "M09" }
        try {
            store.replace(ProgressBackup(game = base, settings = PlayerProgress()))
            store.startArena(catalog, ArenaFilter(), 3, null, 6, "series")
            val session = requireNotNull(store.game.first().arena)
            val e = engine(requireNotNull(session.currentId))
            val start = e.start(15)
            store.saveArenaAttempt(session.token, e, null, start)
            store.startMode(unmask, null, null, 12)
            val u = store.game.first().modeRuns.getValue(unmask.id)
            store.updateMode(unmask, u, unmask.steps[0].options.first().id)
            val first = store.game.first().modeRuns.getValue(unmask.id)
            store.updateMode(unmask, first, null)
            try { store.updateMode(unmask, first, null); fail("Stale mode write accepted") }
            catch (_: IllegalStateException) {}
            val before = store.snapshot()
            ProgressBackupCodec.validate(before, catalog) { scenario(it) }
            job.cancelAndJoin()
            job = SupervisorJob()
            store = store()
            assertEquals(before, store.snapshot())
            while (true) {
                val current = requireNotNull(store.game.first().arena)
                val id = current.currentId ?: break
                val engine = engine(id)
                var attempt = current.attempts[id]
                if (attempt == null) {
                    attempt = engine.start(42)
                    store.saveArenaAttempt(current.token, engine, null, attempt)
                }
                while (!attempt!!.finished) {
                    val previous = attempt
                    val choices = engine.choices(previous)
                    attempt = if (choices.isEmpty()) engine.advance(previous) else engine.choose(previous, choices.maxBy { it.points }.id)
                    store.saveArenaAttempt(current.token, engine, previous, attempt)
                }
            }
            val arenaDone = requireNotNull(store.game.first().arena)
            assertTrue(arenaDone.finished)
            assertEquals(1, store.game.first().arenaStats.completedSeries)
            val last = arenaDone.attempts.getValue(arenaDone.missionIds.last())
            try { store.saveArenaAttempt(arenaDone.token, engine(last.missionId), last, last); fail("Finished series updated") }
            catch (_: IllegalArgumentException) {}
            store.startMode(side, "left", null, 22)
            for (case in listOf(unmask, side)) {
                while (true) {
                    val run = store.game.first().modeRuns.getValue(case.id)
                    val step = run.step(case) ?: break
                    store.updateMode(case, run, if (run.revealed < step.requiredClues) null else step.options.maxBy { it.points }.id)
                }
                assertEquals(1, store.game.first().modeStats.getValue(case.id).completed)
            }
            val done = store.snapshot()
            // Arena shares only witnessed exchanges with partners. Rebuild those from
            // the recorded series, then compare every other campaign field as before.
            val expected = arenaDone.missionIds.fold(base) { game, id ->
                game.seedEncounters(engine(id), arenaDone.attempts.getValue(id))
            }
            assertTrue(expected.encounters.isNotEmpty())
            assertEquals(expected, done.game.copy(arena = null, arenaStats = ArenaStats(), modeRuns = emptyMap(), modeStats = emptyMap()))
            val restored = ProgressBackupCodec.decode(ByteArrayInputStream(ProgressBackupCodec.encode(done)))
            assertEquals(done, restored)
            ProgressBackupCodec.validate(restored, catalog) { scenario(it) }
            val forged = restored.copy(game = restored.game.copy(arena = arenaDone.copy(scores = mapOf(arenaDone.missionIds.first() to 100))))
            try { ProgressBackupCodec.validate(forged, catalog) { scenario(it) }; fail("Forged summary accepted") }
            catch (_: IllegalArgumentException) {}
            val badRun = restored.game.modeRuns.getValue(unmask.id).copy(revealed = 0)
            val bad = restored.copy(game = restored.game.copy(modeRuns = restored.game.modeRuns + (unmask.id to badRun)))
            try { ProgressBackupCodec.validate(bad, catalog) { scenario(it) }; fail("Invalid clue state accepted") }
            catch (_: IllegalArgumentException) {}
        } finally { job.cancelAndJoin() }
    }
}
