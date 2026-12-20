package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class EncounterTest {
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(assets, it).readText() }
    private fun engine(m: Mission) = DialogueEngine(ScenarioReader.read(m) { File(assets, it).readText() })

    @Test fun coverageAndIsolation() {
        val all = catalog.characters.map { it.id } + duels.map { "studio_" + it.id }
        assertEquals(all.toSet(), voices.keys)
        assertEquals(88, voices.values.map { it.style }.distinct().size)
        assertEquals(88, voices.values.map { it.opening }.distinct().size)
        assertEquals(88, voices.values.map { it.tactic }.distinct().size)
        var game = GameProgress()
        all.forEach { id ->
            repeat(14) { game = game.rememberMove(id, Encounter("test", "cue", "secret-$id-$it", TestMove.LIMIT, false)) }
        }
        for (id in all) {
            val log = game.encounters.getValue(id)
            assertEquals(12, log.size)
            val scene = LanguageScene(id, "test", emptyList(), listOf("1")).inCharacter(id, log)
            assertTrue(scene.context.contains("secret-$id-13"))
            assertFalse(scene.context.contains("secret-$id-10"))
            assertEquals(3, Regex("secret-").findAll(scene.context).count())
            assertTrue(scene.context.contains(voices.getValue(id).style))
        }
    }

    @Test fun repeatWeakSkillThenRotate() {
        val miss = Encounter("s", "q", "a", TestMove.CROWD, false)
        assertEquals(TestMove.CROWD, listOf(miss).nextMove("friendly"))
        assertNotEquals(TestMove.CROWD, listOf(miss, miss).nextMove("friendly"))
        assertNotEquals(TestMove.CROWD, listOf(miss, miss.copy(passed = true)).nextMove("friendly"))
    }

    @Test fun oldAttemptsAndTypedAnswers() = runBlocking {
        val e = engine(requireNotNull(catalog.mission("M01")))
        val start = e.start(21)
        val said = e.say(start, "Сколько времени это займёт?")
        val game = GameProgress().observe(e, start, said)
        val log = game.encounters.getValue("friendly")
        assertEquals("Сколько времени это займёт?", log.single().answer)
        assertEquals(game, GameProgress().seedEncounters(e, said))
        val b = ProgressBackup(game = game, settings = PlayerProgress())
        val restored = ProgressBackupCodec.decode(ProgressBackupCodec.encode(b).inputStream())
        ProgressBackupCodec.validate(restored, catalog) { engine(it).graph }
        assertEquals(b, restored)
    }

    @Test fun reconstructAllGraphs() {
        for (m in catalog.missions.filter { it.playable }) {
            val e = engine(m)
            var s = e.start(25)
            var actual = GameProgress()
            while (!s.finished) {
                val option = e.choices(s).firstOrNull()
                val next = if (option == null) e.advance(s) else e.choose(s, option.id)
                actual = actual.observe(e, s, next)
                s = next
            }
            assertEquals(m.id, actual, GameProgress().seedEncounters(e, s))
            assertTrue(actual.encounters.keys.all { it in e.graph.cast })
            if (e.graph.scoring == null) assertTrue(actual.encounters.values.flatten().all { it.passed == null })
        }
    }
}
