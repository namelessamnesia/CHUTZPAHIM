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

class TrainingProgressTest {
    @get:Rule val temp = TemporaryFolder()
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val catalog = CatalogReader.read { File(content, it).readText() }
    private fun scenario(mission: Mission) = ScenarioReader.read(mission) { File(content, it).readText() }
    private fun engine(id: String) = DialogueEngine(scenario(requireNotNull(catalog.mission(id))))
    private val day = 86_400_000L
    private fun result(time: Long, score: Int?, qualified: Boolean = true) =
        TrainingResult("M01", "resolved", time, score, qualified = qualified)

    @Test fun bareExitUnlocksNextMissionButEarnsNoXpUntilRealCompletion() {
        val e = engine("M01")
        val exit = e.choose(e.choose(e.start(9), "pause"), "pause_exit")
        var game = GameProgress().record(exit, e.outcome(exit)).withResult(TrainingResult.from(e, exit, day))
        assertTrue("M01" in game.completedIds)
        assertTrue(requireNotNull(catalog.mission("M02")).available(game.completedIds))
        assertEquals(0, TrainingProfile(game, catalog).xp)
        val done = e.choose(e.choose(e.choose(e.start(12), "ask"), "apply"), "resolve")
        game = game.record(done, e.outcome(done)).withResult(TrainingResult.from(e, done, 2 * day))
        assertEquals(100, TrainingProfile(game, catalog).xp)
    }

    @Test fun xpRanksSkillsAndReviewUseRealEvidenceWithoutFarming() {
        assertEquals(14, skillLabels.size)
        assertEquals(skillLabels.keys, catalog.missions.flatMap { it.skills }.toSet())
        val empty = GameProgress()
        assertEquals(1, TrainingProfile(empty, catalog).level)
        assertTrue(TrainingProfile(empty, catalog).skills.all { it.percent == null })
        val engine = engine("M01")
        val end = engine.choose(engine.choose(engine.choose(engine.start(12), "ask"), "apply"), "resolve")
        val measured = TrainingResult.from(engine, end, day)
        var game = empty.record(end, engine.outcome(end)).withResult(measured)
        assertEquals(100, measured.percent)
        assertEquals(100, TrainingProfile(game, catalog).xp)
        assertEquals(100, TrainingProfile(game, catalog).skills.single { it.label == "Наблюдательность" }.percent)
        assertNull(TrainingProfile(game, catalog).skills.single { it.label == "Юмор" }.percent)
        game = game.withResult(measured.copy(finishedAt = day + 1000))
        assertEquals(100, TrainingProfile(game, catalog).xp)
        assertEquals(2, game.practice.getValue("M01").attempts)
        assertEquals(2 * day, game.practice.getValue("M01").reviewDueAt)
        game = game.withResult(measured.copy(finishedAt = 2 * day))
        assertEquals(5 * day, game.practice.getValue("M01").reviewDueAt)
        assertEquals(1, game.practice.getValue("M01").reviewStep)
        game = game.withResult(result(5 * day, 20, false))
        assertEquals(100, TrainingProfile(game, catalog).xp)
        assertEquals(0, game.practice.getValue("M01").reviewStep)
        assertEquals(6 * day, game.practice.getValue("M01").reviewDueAt)
        assertEquals(20, TrainingProfile(game, catalog).skills.single { it.label == "Наблюдательность" }.percent)
        assertTrue(TrainingProfile(game, catalog).recommendations(6 * day).any { it.id == "M01" })
        assertFalse(TrainingProfile(game, catalog).recommendations(6 * day - 1).any { it.id == "M01" })
        val max = catalog.missions.filter { it.playable }.map { it.id }.toSet()
        val mastered = GameProgress(completedMissionIds = max,
            practice = max.associateWith { id -> MissionPractice.updated(null, result(day, 100).copy(missionId = id)) })
        assertEquals(40, TrainingProfile(mastered, catalog).level)
        assertEquals("Master of Chutzpah", TrainingProfile(mastered, catalog).rank)
    }

    @Test fun historyIsBoundedButAttemptTotalsAndBestSurvive() {
        var game = GameProgress()
        repeat(HISTORY_LIMIT + 12) { i -> game = game.withResult(result(i.toLong(), if (i == 0) 100 else 20)) }
        assertEquals(HISTORY_LIMIT, game.trainingHistory.size)
        assertEquals(HISTORY_LIMIT + 12, game.practice.getValue("M01").attempts)
        assertEquals(100, game.practice.getValue("M01").bestPercent)
    }

    @Test fun saveBackupValidateRejectAndRestore() = runBlocking {
        val job = SupervisorJob()
        val store = ProgressStore(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
            temp.root.resolve("progress.preferences_pb")
        }) { 2 * day }
        try {
            val e = engine("M01")
            store.migrateTraining { id -> engine(id) }
            val first = e.start(42)
            val mid = e.choose(first, "ask")
            val challenge = e.choose(mid, "apply")
            val end = e.choose(challenge, "resolve")
            store.saveAttempt(e, null, first)
            store.saveAttempt(e, first, mid)
            store.saveAttempt(e, mid, challenge)
            store.saveAttempt(e, challenge, end)
            try { store.saveAttempt(e, end, end); fail("Duplicate ending") } catch (_: IllegalStateException) {}
            store.toggleFavorite("M01")
            store.bookmarkMission("M01")
            store.setReduceMotion(true)
            val original = store.snapshot()
            assertEquals(1, original.game.trainingHistory.size)
            assertEquals(2 * day, original.game.trainingHistory.single().finishedAt)
            val copy = ProgressBackupCodec.decode(ByteArrayInputStream(ProgressBackupCodec.encode(original)))
            assertEquals(original, copy)
            ProgressBackupCodec.validate(copy, catalog) { scenario(it) }
            val broken = copy.copy(game = copy.game.copy(attempts = mapOf("M01" to end.copy(points = 999))))
            try { ProgressBackupCodec.validate(broken, catalog) { scenario(it) }; fail("Forged transition accepted") }
            catch (_: IllegalArgumentException) {}
            try { ProgressBackupCodec.decode(ByteArrayInputStream("{}".toByteArray())); fail("Invalid file accepted") }
            catch (_: IllegalArgumentException) {}
            try { ProgressBackupCodec.validate(copy.copy(version = 99), catalog) { scenario(it) }; fail("Unknown version accepted") }
            catch (_: IllegalArgumentException) {}
            assertEquals(original, store.snapshot())
            store.replace(ProgressBackup(game = GameProgress(trainingVersion = 1), settings = PlayerProgress()))
            assertTrue(store.game.first().attempts.isEmpty())
            store.replace(copy)
            assertEquals(original, store.snapshot())
            val replay = e.start(77)
            store.saveAttempt(e, end, replay)
            val ongoing = store.snapshot()
            ProgressBackupCodec.validate(ongoing, catalog) { scenario(it) }
            assertEquals(100, TrainingProfile(ongoing.game, catalog).xp)
        } finally { job.cancelAndJoin() }
    }

    @Test fun oldSaveMigrationIsIdempotentAndDoesNotInventTime() = runBlocking {
        val job = SupervisorJob()
        val data = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
            temp.root.resolve("migration.preferences_pb")
        }
        val store = ProgressStore(data)
        try {
            val e = engine("M01")
            val end = e.choose(e.choose(e.choose(e.start(7), "ask"), "apply"), "resolve")
            val old = GameProgress().record(end, e.outcome(end))
            // The original serializer did not contain the newly introduced fields.
            val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<GameProgress>(
                """{"completedMissionIds":["M01"]}""")
            assertEquals(setOf("M01"), decoded.completedIds)
            assertEquals(0, decoded.trainingVersion)
            store.replace(ProgressBackup(game = old, settings = PlayerProgress("M01")))
            store.migrateTraining { engine(it) }
            val migrated = store.snapshot()
            assertEquals(1, migrated.game.trainingVersion)
            assertEquals(old.attempts, migrated.game.attempts)
            assertEquals(old.bestPoints, migrated.game.bestPoints)
            assertEquals(old.completedIds, migrated.game.completedIds)
            assertEquals(1, migrated.game.trainingHistory.size)
            assertNull(migrated.game.trainingHistory.single().finishedAt)
            assertNull(migrated.game.practice.getValue("M01").reviewDueAt)
            assertEquals(100, migrated.game.trainingHistory.single().percent)
            store.migrateTraining { error("Must not run twice") }
            assertEquals(migrated, store.snapshot())
        } finally { job.cancelAndJoin() }
    }
}
