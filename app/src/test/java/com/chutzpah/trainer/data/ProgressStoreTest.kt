package com.chutzpah.trainer.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
            assertEquals(PlayerProgress("M01", true), store.progress.first())
        } finally {
            job.cancel()
            job.join()
        }
        val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = ProgressStore(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            assertEquals(PlayerProgress("M01", true), store.progress.first())
            store.bookmarkMission(null)
            assertEquals(PlayerProgress(null, true), store.progress.first())
        } finally {
            secondScope.cancel()
        }
    }
}
