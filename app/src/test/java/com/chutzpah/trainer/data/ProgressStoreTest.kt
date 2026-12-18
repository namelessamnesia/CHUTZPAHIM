package com.chutzpah.trainer.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.chutzpah.trainer.engine.*
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProgressStoreTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun bookmarksAndSettingsSurviveNewStore() = runBlocking {
        val file = temp.root.resolve("test.preferences_pb")
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = scope) { file })
            assertEquals(PlayerProgress(), store.progress.first())
            store.bookmarkMission("M01")
            store.setReduceMotion(true)
            store.setVisualTheme("rose")
            assertEquals(PlayerProgress("M01", true, "rose"), store.progress.first())
        } finally {
            job.cancel()
            job.join()
        }
        val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            assertEquals(PlayerProgress("M01", true, "rose"), store.progress.first())
            store.bookmarkMission(null)
            assertEquals(PlayerProgress(null, true, "rose"), store.progress.first())
        } finally {
            secondScope.cancel()
        }
    }
    @Test fun dialoguePositionAndBestResultSurviveNewStore() = runBlocking {
        val content = File(requireNotNull(System.getProperty("chutzpah.content")))
        val catalog = CatalogReader.read { File(content, it).readText() }
        val engine = DialogueEngine(ScenarioReader.read(requireNotNull(catalog.mission("M01"))) {
            File(content, it).readText()
        })
        val file = temp.root.resolve("dialogue.preferences_pb")
        val firstScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val initial = engine.start(42)
        val mid = engine.choose(initial, "ask")
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = firstScope) { file })
            store.bookmarkMission("M01")
            store.saveAttempt(engine, null, initial)
            store.saveAttempt(engine, initial, mid)
            try {
                store.saveAttempt(engine, initial, mid)
                fail("A stale write must be rejected")
            } catch (_: IllegalStateException) {}
        } finally { firstScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelAndJoin() }
        val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            assertEquals(mid, store.game.first().attempts["M01"])
            assertEquals("M01", store.progress.first().bookmarkedMissionId)
            val challenge = engine.choose(mid, "apply")
            val end = engine.choose(challenge, "resolve")
            store.saveAttempt(engine, mid, challenge)
            store.saveAttempt(engine, challenge, end)
            val replay = engine.start(43)
            store.saveAttempt(engine, end, replay)
            val game = store.game.first()
            assertEquals(6, game.bestPoints["M01"])
            assertEquals("resolved", game.latestOutcomes["M01"]?.ending)
            assertEquals(replay, game.attempts["M01"])
        } finally { secondScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelAndJoin() }
    }
}
