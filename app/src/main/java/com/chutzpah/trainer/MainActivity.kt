package com.chutzpah.trainer

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.datastore.preferences.preferencesDataStore
import com.chutzpah.trainer.data.CatalogReader
import com.chutzpah.trainer.data.ProgressStore
import com.chutzpah.trainer.engine.ScenarioReader
import com.chutzpah.trainer.ui.ChutzpahApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Context.progressDataStore by preferencesDataStore(name = "trainer_progress")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val progress = ProgressStore(applicationContext.progressDataStore)
        val assets = applicationContext.assets
        setContent {
            ChutzpahApp(progress, loadCatalog = {
                withContext(Dispatchers.IO) {
                    CatalogReader.read { path -> assets.open(path).bufferedReader().use { it.readText() } }
                }
            }, loadScenario = { mission ->
                withContext(Dispatchers.IO) {
                    ScenarioReader.read(mission) { path -> assets.open(path).bufferedReader().use { it.readText() } }
                }
            })
        }
    }
}
