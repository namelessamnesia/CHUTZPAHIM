package com.chutzpah.trainer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.Catalog
import com.chutzpah.trainer.data.Mission
import com.chutzpah.trainer.data.ProgressStore
import com.chutzpah.trainer.engine.Attempt
import com.chutzpah.trainer.engine.DialogueEngine
import com.chutzpah.trainer.engine.GameProgress
import com.chutzpah.trainer.engine.Scenario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val criterionNames = mapOf(
    "understanding" to "Понимание", "logic" to "Логика", "information" to "Сведения",
    "clarity" to "Ясность", "independence" to "Самостоятельность", "consequences" to "Последствия",
)
private val reportNames = mapOf(
    "insight" to "Главный вывод", "observed" to "Наблюдение", "new_information" to "Новые сведения",
    "better_response" to "Возможный ответ", "resolution" to "Возможное решение",
    "after_action" to "Самопроверка", "consequence" to "Последствие", "debrief" to "Разбор",
)

/** One screen for every normalized scenario; final visual renderer belongs to stage 03. */
@Composable
fun PlayScreen(
    mission: Mission, catalog: Catalog, game: GameProgress, store: ProgressStore,
    loadScenario: suspend (Mission) -> Scenario, canSave: Boolean, exit: () -> Unit,
) {
    var engine by remember(mission.id) { mutableStateOf<DialogueEngine?>(null) }
    var error by remember(mission.id) { mutableStateOf<String?>(null) }
    var busy by remember(mission.id) { mutableStateOf(false) }
    var revision by remember(mission.id) { mutableIntStateOf(0) }
    var pending by remember(mission.id) { mutableStateOf<Attempt?>(null) }
    var showJournal by remember(mission.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val attempt = game.attempts[mission.id]
    val list = rememberLazyListState()

    LaunchedEffect(mission.id, revision) {
        try {
            engine = DialogueEngine(loadScenario(mission))
            error = null
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Не удалось загрузить исходный сценарий." }
    }
    LaunchedEffect(attempt) {
        if (attempt == pending) pending = null
        list.scrollToItem(0)
    }
    val loaded = engine
    fun apply(change: () -> Attempt) {
        if (busy || pending != null || !canSave || loaded == null) return
        busy = true
        scope.launch {
            try {
                val next = change()
                pending = next
                store.saveAttempt(loaded, attempt, next)
                error = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                pending = null
                error = "Не удалось сохранить ход. Попробуйте ещё раз."
            } finally { busy = false }
        }
    }

    if (loaded == null) {
        if (error == null) CircularProgressIndicator()
        else Column {
            Text(error.orEmpty())
            Button(onClick = { revision++ }) { Text("Повторить") }
        }
        return
    }
    val graph = loaded.graph
    val valid = attempt == null || (attempt.missionId == graph.id && attempt.nodeId in graph.nodes)
    val enabled = canSave && !busy && pending == null
    fun name(id: String?) = catalog.characters.firstOrNull { it.id == id }?.name ?: id ?: "Ситуация"
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(graph.title, style = MaterialTheme.typography.headlineMedium)
            Text(graph.goal, color = MaterialTheme.colorScheme.secondary)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        if (!valid) {
            item { Text("Сохранённая позиция не соответствует текущей версии сценария.") }
            item { Button({ apply { loaded.start(recalled = game.recallFor(mission.id)) } }, enabled = enabled) { Text("Начать заново") } }
        } else if (attempt == null) {
            item { Text(graph.context) }
            game.recallFor(mission.id).forEach { recalled -> item { Text(recalled) } }
            item { Button({ apply { loaded.start(recalled = game.recallFor(mission.id)) } }, enabled = enabled) { Text("Начать тренировку") } }
        } else {
            val node = loaded.node(attempt)
            item {
                Text(node.context ?: graph.context, style = MaterialTheme.typography.bodyMedium)
                attempt.recalled.forEach { Text(it, color = MaterialTheme.colorScheme.secondary) }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        node.speaker?.let { Text(name(it), style = MaterialTheme.typography.titleMedium) }
                        Text(node.line, style = MaterialTheme.typography.bodyLarge)
                        node.observation?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                    }
                }
            }
            if (attempt.finished) {
                item { Text("Разбор тренировки", style = MaterialTheme.typography.titleLarge) }
                node.report.filterKeys { it in reportNames }.forEach { (key, value) ->
                    item { Text(reportNames.getValue(key), style = MaterialTheme.typography.titleSmall); Text(value) }
                }
                if (graph.scoring != null) {
                    item {
                        Text("Очки: ${attempt.points} из ${graph.scoring.maxPoints}")
                        val weighted = loaded.weightedPercent(attempt)
                        Text(if (weighted == null) "Недостаточно данных для оценки" else "Оценка по наблюдавшимся критериям: $weighted%")
                    }
                    criterionNames.forEach { (key, label) ->
                        item { Text("$label: ${loaded.criterionPercent(attempt, key)?.let { "$it%" } ?: "недостаточно данных"}") }
                    }
                    val unseen = graph.facts.filterKeys { it !in attempt.facts }
                    if (unseen.isNotEmpty()) item {
                        Text("Сведения, которые можно было открыть", style = MaterialTheme.typography.titleSmall)
                        unseen.values.forEach { Text(it) }
                    }
                }
                item { Button({ apply { loaded.start(recalled = game.recallFor(mission.id)) } }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Повторить тренировку") } }
            } else if (node.choices.isNotEmpty()) {
                loaded.choices(attempt).forEach { choice ->
                    item { OutlinedButton({ apply { loaded.choose(attempt, choice.id) } }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(choice.text) } }
                }
            } else {
                item { Button({ apply { loaded.advance(attempt) } }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Дальше") } }
            }
            item { TextButton(onClick = { showJournal = !showJournal }) { Text(if (showJournal) "Скрыть журнал" else "Журнал разговора") } }
            if (showJournal) {
                if (attempt.facts.isNotEmpty()) item {
                    Text("Выясненные сведения", style = MaterialTheme.typography.titleMedium)
                    attempt.facts.mapNotNull { graph.facts[it] }.forEach { Text(it) }
                }
                attempt.history.forEach { event ->
                    item { Text("${if (event.choiceId != null) "Ваш выбор" else name(event.speaker)}: ${event.line}") }
                }
            }
        }
        item {
            TextButton(onClick = exit, enabled = !busy && pending == null) {
                Text(if (attempt?.finished == true) "К миссии" else "Выйти с сохранением")
            }
        }
        item { Text("", modifier = Modifier.padding(bottom = 12.dp)) }
    }
}
