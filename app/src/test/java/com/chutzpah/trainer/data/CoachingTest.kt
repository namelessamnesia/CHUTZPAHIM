package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CoachingTest {
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(assets, it).readText() }
    private fun graph(m: Mission) = ScenarioReader.read(m) { File(assets, it).readText() }

    @Test fun realisticRepliesPreserveTransitionsAndSupportRehearsal() {
        val updated = mutableSetOf<String>()
        var replacements = 0
        var trials = 0
        for (mission in catalog.missions.filter { it.playable }) {
            val g = graph(mission)
            val e = DialogueEngine(g)
            for ((id, node) in g.nodes) {
                val presented = node.choices.map { g.present(id, it) }
                node.choices.zip(presented).forEach { (old, new) ->
                    assertEquals(old, new.copy(text = old.text))
                    if (old.text != new.text) {
                        updated += mission.id
                        replacements++
                    }
                }
            }
            for (strategy in 0..2) {
                var state = e.start(strategy)
                while (!state.finished) {
                    val choices = e.choices(state)
                    state = if (choices.isEmpty()) e.advance(state)
                        else e.choose(state, choices[strategy % choices.size].id)
                }
                val saved = state
                val points = e.turns(state)
                assertEquals(state.decisions, points.size)
                for (turn in points) {
                    assertEquals(turn.spoken, turn.chosen.text)
                    for (choice in e.choices(turn.before)) {
                        val trial = e.tryChoice(turn.before, choice.id)
                        assertTrue(trial.after.finished || e.choices(trial.after).any { it.decision })
                        assertTrue(e.explain(turn.before, choice).isNotBlank())
                        assertTrue(trial.after.facts.containsAll(turn.before.facts))
                        trials++
                    }
                }
                assertEquals(saved, state)
            }
        }
        println("Coaching: ${updated.size} graphs, $replacements changed options, $trials branch trials")
        assertEquals(166, updated.size)
        assertEquals(143, pressureLines.size)
        assertEquals(85, phaseReplies.size)
        assertEquals(26, groupReplies.size)
    }

    @Test fun plansUseAvailableMissionsAndRevisitMistakes() {
        assertEquals(skillLabels.keys, practiceBySkill.keys)
        val fresh = GameProgress()
        val plan = lessonPlan(catalog, fresh, 0L)
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.all { it.mission.available(emptySet()) })
        val e = DialogueEngine(graph(requireNotNull(catalog.mission("M01"))))
        val start = e.start(24)
        val active = fresh.record(start, null)
        assertEquals("M01", lessonPlan(catalog, active, 0L).first().mission.id)
        val lost = e.choose(e.choose(start, "rash"), "jump_keep")
        val done = active.record(lost, e.outcome(lost)).withResult(TrainingResult.from(e, lost, 1L))
        assertTrue(e.turns(lost).first().needsWork)
        assertEquals("M01", lessonPlan(catalog, done, 2L).first().mission.id)
        val retried = e.tryChoice(e.turns(lost).first().before, "ask")
        assertEquals("evidence", retried.after.nodeId)
        assertTrue(retried.discovered.isNotEmpty())
        assertEquals(lost, done.attempts["M01"])
    }

    @Test fun backupsAllowOnlyKnownWording() = runBlocking {
        val e = DialogueEngine(graph(requireNotNull(catalog.mission("M01"))))
        val first = e.start(1)
        val current = e.choose(first, "rash")
        val oldLine = e.node(first).choices.single { it.id == "rash" }.text
        fun backup(line: String): ProgressBackup {
            val history = current.history.map { if (it.choiceId == "rash") it.copy(line = line) else it }
            return ProgressBackup(game = GameProgress().record(current.copy(history = history), null), settings = PlayerProgress())
        }
        assertNotEquals(oldLine, current.history.single { it.choiceId == "rash" }.line)
        for (text in listOf(oldLine, current.history.single { it.choiceId == "rash" }.line)) {
            ProgressBackupCodec.validate(backup(text), catalog) { graph(it) }
        }
        try {
            ProgressBackupCodec.validate(backup("invented"), catalog) { graph(it) }
            fail("Tampered choice accepted")
        } catch (_: IllegalArgumentException) {}
    }
}
