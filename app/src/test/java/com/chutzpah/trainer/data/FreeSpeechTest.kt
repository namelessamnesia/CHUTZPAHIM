package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FreeSpeechTest {
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(assets, it).readText() }
    private fun graph(m: Mission) = ScenarioReader.read(m) { File(assets, it).readText() }

    @Test fun paraphrasesAndBackups() = runBlocking {
        val e = DialogueEngine(graph(requireNotNull(catalog.mission("M01"))))
        for (seed in 1..6) {
            val a = e.start(seed)
            assertFalse(e.interpret(a, "бла бла").accepted)
            assertFalse(e.interpret(a, "да нет").accepted)
            assertFalse(e.interpret(a, "нет, не буду").accepted)
            assertEquals("jump", e.say(a, "Да, без проблем").nodeId)
            assertEquals("pause", e.say(a, "Дай подумать").nodeId)
            val b = e.say(a, "Сколько времени это займёт?")
            assertEquals("evidence", b.nodeId)
            val c = e.say(b, "У меня только пятнадцать минут")
            assertEquals("challenge", c.nodeId)
            assertEquals(4, c.points)
            assertEquals("У меня только пятнадцать минут", e.turns(c).last().spoken)
            val backup = ProgressBackup(game = GameProgress().record(c, null), settings = PlayerProgress())
            ProgressBackupCodec.validate(ProgressBackupCodec.decode(ProgressBackupCodec.encode(backup).inputStream()), catalog) { graph(it) }
        }
    }

    @Test fun everyDialogueRoutesTypedAnswers() {
        var count = 0
        for (m in catalog.missions.filter { it.playable }) {
            val e = DialogueEngine(graph(m))
            for ((node, n) in e.graph.nodes) {
                val options = n.choices.map { e.graph.present(node, it) }
                for ((i, c) in options.withIndex()) if (c.decision) {
                    val r = readSpeech(c.text, options.map { it.text }, options.map { it.kind })
                    assertEquals("${m.id} $node ${c.text}", i, r.index)
                    count++
                }
            }
        }
        assertTrue(count > 3000)
        for (d in duels) {
            val lines = d.exchanges.map { it.line }
            lines.forEachIndexed { i, l -> assertEquals(i, readSpeech(l, lines).index) }
            d.exchanges.forEach { turn ->
                val replies = turn.finishes.map { it.line }
                replies.forEachIndexed { i, l -> assertEquals(i, readSpeech(l, replies).index) }
            }
        }
    }
}
