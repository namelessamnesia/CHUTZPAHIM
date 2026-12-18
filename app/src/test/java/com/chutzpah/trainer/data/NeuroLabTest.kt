package com.chutzpah.trainer.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.chutzpah.trainer.engine.*
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NeuroLabTest {
    @get:Rule val temp = TemporaryFolder()
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val packaged = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(content, it).readText() }
    private val pack = catalog.neuroPack
    private val json = Json

    @Test fun twelveGamesAllGeneratedLevelsAndAuthoredStagesHaveValidAnswers() {
        assertEquals(12, neuroGames.map { it.id }.distinct().size)
        assertEquals(18, pack.cases.size)
        assertEquals(36, pack.cases.sumOf { it.steps.size })
        assertArrayEquals(File(content,"modes/neuro_cases.json").readBytes(),File(packaged,"modes/neuro_cases.json").readBytes())
        pack.validate()
        val types = mutableSetOf<NeuroInput>()
        var sessions = 0
        var tasks = 0
        for (game in neuroGames) {
            assertFalse(game.available(emptySet()))
            assertTrue(game.available(setOf(game.unlock)))
            assertTrue(requireNotNull(catalog.mission(game.unlock)).playable)
            for (level in if (game.generated) 1..3 else 1..1) {
                for (seed in 0..15) {
                    var run = NeuroRun(game.id, seed, level)
                    var e = NeuroLabEngine(pack, run)
                    assertEquals(e.tasks, NeuroLabEngine(pack, run).tasks)
                    assertEquals(0, e.points)
                    for (task in e.tasks) {
                        types += task.input
                        tasks++
                        assertEquals(2,task.score(task.bestAnswer()))
                        assertEquals(0,task.score(NeuroAnswer(skipped=true)))
                        if (task.input in setOf(NeuroInput.CHOICE,NeuroInput.PROBABILITY,NeuroInput.SWITCH,NeuroInput.SIGNAL))
                            task.options.forEach { assertEquals(it.points,task.score(NeuroAnswer(listOf(it.id)))) }
                        if (task.study.isNotEmpty()) {
                            try { e.submit(task.bestAnswer()); fail("Study must be hidden first") } catch (_: IllegalArgumentException) {}
                            run = e.hideStudy()
                            assertTrue(run.studyHidden)
                            e = NeuroLabEngine(pack,run)
                        }
                        if (task.input == NeuroInput.GRID) {
                            assertTrue(task.correct.isNotEmpty())
                            assertEquals(1,task.score(NeuroAnswer(task.correct.dropLast(1))))
                        }
                        if (task.input == NeuroInput.PROBABILITY) {
                            val total = Regex("из (\\d+) случаев").find(task.detail)!!.groupValues[1].toInt()
                            val target = Regex("«([^»]+)»").find(task.prompt)!!.groupValues[1]
                            val count = Regex(Regex.escape(target)+": (\\d+)").find(task.detail)!!.groupValues[1].toInt()
                            assertEquals((100*count/total).toString()+"%",task.display(task.bestAnswer()))
                        }
                        run = e.submit(task.bestAnswer())
                        val decoded = json.decodeFromString<NeuroRun>(json.encodeToString(NeuroRun.serializer(),run))
                        assertEquals(run,decoded)
                        e = NeuroLabEngine(pack,decoded)
                    }
                    assertTrue(e.finished)
                    assertEquals(100,e.percent())
                    try { e.submit(NeuroAnswer(skipped=true)); fail("Cannot score twice") } catch (_: IllegalArgumentException) {}
                    sessions++
                }
            }
        }
        assertEquals(NeuroInput.entries.toSet(),types)
        println("NEUROLAB AUDIT: 12 games; $sessions seeded sessions; $tasks tasks; all maximum scores reachable")
    }

    @Test fun differentMechanicsHaveExpectedPartialOrIncorrectScores() {
        val switching = NeuroLabEngine(pack,NeuroRun("switch",9,3)).tasks
        assertTrue(switching.zipWithNext().all { (a,b) -> a.title != b.title })
        val signal = NeuroLabEngine(pack,NeuroRun("false_signal",9,2)).tasks
        assertEquals(signal.size/2,signal.count { it.bestAnswer().values == listOf("a") })
        val memory = NeuroLabEngine(pack,NeuroRun("memory_chain",9,3)).tasks.first()
        val reordered = memory.correct.toMutableList()
        val item = reordered[0]; reordered[0] = reordered[1]; reordered[1] = item
        assertEquals(1,memory.score(NeuroAnswer(reordered)))
        val recall = NeuroLabEngine(pack,NeuroRun("recall",9,3)).tasks.first()
        assertEquals(2,recall.score(NeuroAnswer(listOf(" " + recall.correct.first().uppercase() + ". "))))
        assertEquals(0,recall.score(NeuroAnswer(listOf("неизвестное слово"))))
        val reframe = NeuroLabEngine(pack,NeuroRun("reframe",9)).tasks.first()
        assertEquals(NeuroInput.MULTI,reframe.input)
        assertEquals(1,reframe.score(NeuroAnswer(reframe.bestAnswer().values.dropLast(1))))
        for (id in listOf("prediction","delayed_decision","first_move","counterexample","blind_spot")) {
            val tasks = NeuroLabEngine(pack,NeuroRun(id,3)).tasks
            assertEquals(6,tasks.size)
            assertTrue(tasks.chunked(2).all { (a,b) -> a.title == b.title && a.detail != b.detail })
        }
    }

    @Test fun independentStoreResumeAndBackupsRejectInvalidResults() = runBlocking {
        val file = temp.root.resolve("lab.preferences_pb")
        var job = SupervisorJob()
        fun open() = ProgressStore(PreferenceDataStoreFactory.create(scope=CoroutineScope(Dispatchers.IO+job)) { file })
        var store = open()
        try {
            try { store.startNeuro(pack,"memory_chain",2,null,7); fail("Locked exercise") } catch (_: IllegalStateException) {}
            val base = GameProgress(completedMissionIds = setOf("M01","M04","M06"),trainingVersion = 1)
            store.replace(ProgressBackup(game=base,settings=PlayerProgress()))
            store.startNeuro(pack,"memory_chain",2,null,7)
            val initial = store.game.first().neuroRuns.getValue("memory_chain")
            store.updateNeuro(pack,initial,null)
            try { store.updateNeuro(pack,initial,null); fail("Stale reveal") } catch (_: IllegalStateException) {}
            val hidden = store.snapshot()
            val memory = hidden.game.neuroRuns.getValue("memory_chain")
            assertTrue(memory.studyHidden)
            ProgressBackupCodec.validate(hidden,catalog) { ScenarioReader.read(it) { path -> File(content,path).readText() } }
            job.cancelAndJoin()
            job = SupervisorJob()
            store = open()
            assertEquals(hidden,store.snapshot())
            while (true) {
                val run = store.game.first().neuroRuns.getValue("memory_chain")
                val e = NeuroLabEngine(pack,run)
                if (e.finished) break
                val task = requireNotNull(e.current)
                store.updateNeuro(pack,run,if(task.study.isNotEmpty()&&!run.studyHidden) null else task.bestAnswer())
            }
            val saved = store.snapshot()
            val stats = saved.game.neuroStats.getValue("memory_chain/2")
            assertEquals(NeuroStats(1,100,100),stats)
            val end = saved.game.neuroRuns.getValue("memory_chain")
            try { store.updateNeuro(pack,end,NeuroAnswer(skipped=true)); fail("Finished exercise") } catch (_: IllegalArgumentException) {}
            assertEquals(base,saved.game.copy(neuroRuns=emptyMap(),neuroStats=emptyMap()))
            val restored = ProgressBackupCodec.decode(ByteArrayInputStream(ProgressBackupCodec.encode(saved)))
            assertEquals(saved,restored)
            suspend fun validate(b:ProgressBackup) = ProgressBackupCodec.validate(b,catalog) { ScenarioReader.read(it) { path -> File(content,path).readText() } }
            validate(restored)
            val forged = restored.copy(game=restored.game.copy(neuroStats=mapOf("memory_chain/2" to NeuroStats(1,100,90))))
            try { validate(forged); fail("Forged last score") } catch (_: IllegalArgumentException) {}
            val invalid = restored.copy(game=restored.game.copy(neuroRuns=mapOf("memory_chain" to end.copy(generatorVersion=9))))
            try { validate(invalid); fail("Unknown generator version") } catch (_: IllegalArgumentException) {}
            store.startNeuro(pack,"memory_chain",1,end,7)
            val replay = store.game.first()
            assertEquals(stats,replay.neuroStats.getValue("memory_chain/2"))
            assertFalse("memory_chain/1" in replay.neuroStats)
            assertEquals(0,replay.neuroRuns.getValue("memory_chain").answers.size)
        } finally { job.cancelAndJoin() }
    }
}
