package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LanguageSceneTest {
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(assets, it).readText() }
    private fun graph(m: Mission) = ScenarioReader.read(m) { File(assets, it).readText() }
    private fun sample(n: Int) = """ХОД: $n
ОТВЕТ: А если разделим?
РАЗБОР: Уточнил срок, но не объём.
ПОСЛЕДСТВИЕ: Остаток могут оставить тебе.
ВАРИАНТ: Сколько всего папок?"""

    @Test fun memoryAndReplay() = runBlocking {
        val e = DialogueEngine(graph(requireNotNull(catalog.mission("M01"))))
        val start = e.start(122)
        val scene = e.scene(start) { it.orEmpty() }
        val index = e.choices(start).indexOfFirst { it.id == "ask" }
        val turns = listOf(scene.parse("Уточним", sample(0)), scene.parse("Сколько папок?", sample(index+1)))
        val next = e.acceptModel(start, turns)
        assertEquals(e.choose(start, "ask").points, next.points)
        assertTrue(e.scene(next) { it.orEmpty() }.history.contains("Игрок: Уточним"))
        val save = ProgressBackup(game = GameProgress().record(next, null), settings = PlayerProgress())
        val restored = ProgressBackupCodec.decode(ProgressBackupCodec.encode(save).inputStream())
        ProgressBackupCodec.validate(restored, catalog) { graph(it) }
        assertEquals(save, restored)
        for (bad in listOf(sample(99), sample(-1), "ОТВЕТ: привет", sample(1).repeat(2))) {
            assertThrows(IllegalArgumentException::class.java) { scene.parse("вопрос", bad) }
        }
    }

    @Test fun allScenesUseActualAvailableChoices() {
        for (m in catalog.missions.filter { it.playable }) {
            val e = DialogueEngine(graph(m))
            var s = e.start(42)
            while (!s.finished) {
                val choices = e.choices(s)
                s = when {
                    choices.isEmpty() -> e.advance(s)
                    !choices.first().decision -> e.choose(s, choices.first().id)
                    else -> {
                        val scene = e.scene(s) { it.orEmpty() }
                        assertEquals(choices.map { it.text }, scene.options)
                        val next = e.acceptModel(s, listOf(scene.parse("мои слова", sample(1))))
                        assertEquals(e.choose(s, choices.first().id).nodeId, next.nodeId)
                        next
                    }
                }
            }
        }
    }
}
