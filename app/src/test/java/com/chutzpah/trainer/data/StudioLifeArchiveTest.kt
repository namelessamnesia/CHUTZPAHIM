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

class StudioLifeArchiveTest {
    @get:Rule val temp = TemporaryFolder()
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val packaged = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val catalog = CatalogReader.read { File(content, it).readText() }
    private val studio = catalog.studioPack
    private val archive = catalog.archive

    @Test fun allSpeechOptionsAndArchiveReferences() {
        assertEquals(10, studio.cases.size)
        assertEquals(5, studio.cases.map { it.category }.distinct().size)
        assertEquals(6, studio.life.size)
        assertEquals(11, archive.cards.size)
        assertEquals(7, archive.sources.size)
        for (name in listOf("studio","archive"))
            assertArrayEquals(File(content,"modes/$name.json").readBytes(), File(packaged,"modes/$name.json").readBytes())
        var routes = 0
        for (case in studio.cases) {
            assertFalse(case.available(emptySet()))
            assertTrue(case.available(setOf(case.unlock)))
            val initial = StudioRun(case.id, 13)
            assertEquals(initial.options(case), initial.options(case))
            for (option in initial.options(case)) {
                val selected = initial.select(case, option.id, "Моя реплика")
                assertEquals(option.points * 50, selected.percent(case))
                val end = selected.finish(case, "Новая реплика", setOf(0))
                assertTrue(end.finished)
                assertEquals(selected.percent(case), end.percent(case))
                assertEquals(end, Json.decodeFromString<StudioRun>(Json.encodeToString(StudioRun.serializer(),end)))
                routes++
            }
        }
        assertEquals(30, routes)
        assertEquals(listOf("reappraise"), archive.search("ЭМОЦИИ ПАУЗА",null).map { it.id })
        assertTrue(archive.search("Ларри", "Биографии").any { it.id == "show" })
        assertEquals(listOf("anchor"),archive.search("",null,setOf("anchor")).map { it.id })
        assertTrue(archive.search("неизвестное-слово",null).isEmpty())
        println("STUDIO/LIFE/ARCHIVE AUDIT: $routes choices, 6 diary templates, 11 cards, 7 sources")
    }

    @Test fun persistenceAndBackupValidation() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = temp.root.resolve("studio.preferences_pb")
        val initial = GameProgress(completedMissionIds = studio.cases.map { it.unlock }.toSet())
        val case = studio.cases.first()
        val planned = LifeEntry("test",studio.life.first().id,100L,100L,"Цель","Утро","Действие")
        var final: GameProgress
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = scope) { file })
            store.replace(ProgressBackup(game = initial, settings = PlayerProgress()))
            store.startStudio(case,null,13)
            val start = store.game.first().studioRuns.getValue(case.id)
            val draft = start.copy(draft = "Черновик")
            store.updateStudio(case,start,draft)
            val chosen = draft.select(case,case.options.maxBy { it.points }.id,draft.draft)
            store.updateStudio(case,draft,chosen)
            val finished = chosen.finish(case,"Ответ",setOf(0))
            store.updateStudio(case,chosen,finished)
            try { store.updateStudio(case,chosen,finished); fail("Stale finish") } catch (_: IllegalStateException) {}
            store.startStudio(case,finished,14)
            store.saveLife(studio,null,planned)
            val done = planned.copy(updatedAt=200L,status=LifeStatus.DONE,reflection="Получилось")
            store.saveLife(studio,planned,done)
            val skipped = done.copy(updatedAt=300L,status=LifeStatus.SKIPPED)
            store.saveLife(studio,done,skipped)
            val extra = planned.copy(id="extra")
            store.saveLife(studio,null,extra)
            store.removeLife(extra)
            store.toggleArchive(archive,"anchor")
            store.toggleArchive(archive,"show")
            store.toggleArchive(archive,"show")
            final = store.game.first()
            assertEquals(1,final.studioStats.getValue(case.id).completed)
            assertEquals(100,final.studioStats.getValue(case.id).bestPercent)
            assertEquals(listOf(skipped),final.lifeEntries)
            assertEquals(setOf("anchor"),final.archiveFavorites)
            assertEquals(initial,final.copy(studioRuns=emptyMap(),studioStats=emptyMap(),lifeEntries=emptyList(),archiveFavorites=emptySet()))
            val backup = store.snapshot()
            val decoded = ProgressBackupCodec.decode(ByteArrayInputStream(ProgressBackupCodec.encode(backup)))
            assertEquals(backup,decoded)
            ProgressBackupCodec.validate(decoded,catalog) { error("No campaign routes in fixture") }
            for (bad in listOf(final.copy(lifeEntries=listOf(done,done)),final.copy(archiveFavorites=setOf("unknown")),
                final.copy(lifeEntries=listOf(done.copy(goal="x".repeat(NOTE_LIMIT+1)))),
                final.copy(studioRuns=mapOf(case.id to StudioRun(case.id,1,choice="unknown"))))) {
                try {
                    ProgressBackupCodec.validate(decoded.copy(game=bad),catalog) { error("Unexpected load") }
                    fail("Invalid backup accepted")
                } catch (_: IllegalArgumentException) {}
            }
        } finally { scope.coroutineContext[Job]?.cancelAndJoin() }
        val second = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val restored = ProgressStore(PreferenceDataStoreFactory.create(scope=second) { file })
            assertEquals(final,restored.game.first())
        } finally { second.cancel() }
        assertEquals(GameProgress(),Json.decodeFromString<GameProgress>("{}"))
    }
}
