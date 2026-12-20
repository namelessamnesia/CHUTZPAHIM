package com.chutzpah.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import com.chutzpah.trainer.engine.skillFor
import com.chutzpah.trainer.engine.turns
import com.chutzpah.trainer.engine.say
import com.chutzpah.trainer.engine.scene
import com.chutzpah.trainer.engine.partner
import com.chutzpah.trainer.engine.inCharacter
import com.chutzpah.trainer.engine.acceptModel
import com.chutzpah.trainer.engine.interpret
import com.chutzpah.trainer.engine.explain
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.Catalog
import com.chutzpah.trainer.data.Mission
import com.chutzpah.trainer.data.ProgressStore
import com.chutzpah.trainer.engine.Attempt
import com.chutzpah.trainer.engine.DialogueEngine
import com.chutzpah.trainer.engine.GameProgress
import com.chutzpah.trainer.engine.Scenario
import com.chutzpah.trainer.engine.TrainingProfile
import com.chutzpah.trainer.engine.criterionLabels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val reportNames = mapOf(
    "insight" to "Главный вывод", "observed" to "Наблюдение", "new_information" to "Новые сведения",
    "better_response" to "Возможный ответ", "resolution" to "Возможное решение",
    "after_action" to "Самопроверка", "consequence" to "Последствие", "debrief" to "Разбор",
)

/** One screen for every normalized scenario, with authored UI and independent scene layers. */
@Composable
fun PlayScreen(
    mission: Mission, catalog: Catalog, game: GameProgress, store: ProgressStore,
    loadScenario: suspend (Mission) -> Scenario, canSave: Boolean, themeOverride: String, arenaToken: String? = null, exit: () -> Unit,
) {
    var engine by remember(mission.id) { mutableStateOf<DialogueEngine?>(null) }
    var error by remember(mission.id) { mutableStateOf<String?>(null) }
    var busy by remember(mission.id) { mutableStateOf(false) }
    var revision by remember(mission.id) { mutableIntStateOf(0) }
    var pending by remember(mission.id) { mutableStateOf<Attempt?>(null) }
    var showJournal by remember(mission.id) { mutableStateOf(false) }
    var blind by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val arenaMode = arenaToken != null
    val attempt = if (arenaMode) game.arena?.takeIf { it.token == arenaToken }?.attempts?.get(mission.id)
        else game.attempts[mission.id]
    val recall = if (arenaMode) emptyList() else game.recallFor(mission.id)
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
                if (arenaToken != null) store.saveArenaAttempt(arenaToken, loaded, attempt, next)
                else store.saveAttempt(loaded, attempt, next)
                error = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                pending = null
                error = "Не удалось сохранить ход. Попробуйте ещё раз."
            } finally { busy = false }
        }
    }

    if (loaded == null) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ArtworkIcon("assets/04_lime_pixel_keycaps/back.webp", "Назад", onClick = exit)
            if (error == null) CircularProgressIndicator()
            else {
                Text(error.orEmpty())
                Button(onClick = { revision++ }) { Text("Повторить") }
            }
        }
        return
    }
    val graph = loaded.graph
    val valid = attempt == null || (attempt.missionId == graph.id && attempt.nodeId in graph.nodes)
    val enabled = canSave && !busy && pending == null
    fun name(id: String?) = catalog.characters.firstOrNull { it.id == id }?.name ?: id ?: "Ситуация"
    val sceneNode = if (valid && attempt != null) loaded.node(attempt) else null
    val focused = focusedActor(graph, sceneNode, attempt)
    val theme = catalog.visuals.theme(focused, graph.layout, themeOverride)
    val background = sceneNode?.background ?: catalog.characters.firstOrNull { it.id == focused }?.defaultBackground
    val isConversation = graph.layout in setOf("group_chat", "social_feed")
    SceneTheme(theme) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val stageHeight = (maxHeight * .48f).coerceIn(190.dp, 420.dp)
            val opaque = catalog.characters.firstOrNull { it.id == focused }?.backgroundEmbedded == true
            if (mission.graphSchema == "legacy_1" && !opaque) {
                AssetArt(catalog.visuals.background(background), Modifier.matchParentSize(), maxPixels = 1024,
                    scale = ContentScale.Crop)
                // A consistent scrim keeps the authored screen legible when theme contrast changes.
                val darkBackground = background in setOf("black_stage", "graphite", "terminal_dark", "final_stage", "neuro_lab")
                Box(Modifier.matchParentSize().background(if (theme.light) Color(0xFFF2F2E9).copy(alpha = if (darkBackground) .79f else .20f)
                    else Color(0xFF121619).copy(alpha = if (darkBackground) .36f else .70f)))
            }
            LazyColumn(state = list, modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                ArtworkIcon(theme.path(theme.nav), "Назад", onClick = exit)
                Text(if (sceneNode?.phase != null) "${mission.id} · ${sceneNode.phase}/${sceneNode.phaseTotal}" else mission.id, fontFamily = fontFamily("04_terminal"), style = MaterialTheme.typography.titleMedium)
                ArtworkIcon(if (isConversation) "assets/11_violet_cloud_emotions/dialogue.webp" else theme.path(theme.journal), "Журнал") {
                    showJournal = !showJournal
                }
            }
            if (arenaMode) Text("ARENA · Раунд ${(game.arena?.missionIds?.indexOf(mission.id) ?: 0) + 1}/${game.arena?.missionIds?.size ?: 1}")
            Text(graph.title, style = MaterialTheme.typography.headlineMedium)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        if (!valid) {
            item { Text("Сохранённая позиция не соответствует текущей версии сценария.") }
            item { Button({ apply { loaded.start(recalled = recall) } }, enabled = enabled) { Text("Начать заново") } }
        } else if (attempt == null) {
            item {
                Text(graph.context)
                Text(graph.goal, color = MaterialTheme.colorScheme.secondary)
                if (graph.timer != null && graph.timer != kotlinx.serialization.json.JsonNull) Text("Таймер отключён; можно отвечать в своём темпе.")
            }
            if (isConversation) item { ConversationScene(graph, null, null, catalog, theme) }
            else item { StageScene(graph, null, null, catalog, stageHeight) }
            recall.forEach { recalled -> item { Text(recalled) } }
            item { TexturedAnswer(theme, "Начать тренировку", enabled) { apply { loaded.start(recalled = recall) } } }
        } else {
            val node = loaded.node(attempt)
            item {
                Text(node.context ?: graph.context, style = MaterialTheme.typography.bodyMedium)
                attempt.recalled.forEach { Text(it, color = MaterialTheme.colorScheme.secondary) }
            }
            val spoken = attempt.history.lastOrNull { it.choiceId != null }
            if (spoken?.typed == true && spoken.ai.isEmpty() && node.speaker != null && graph.scoring != null) {
                item {
                    val turn = remember(attempt) { loaded.turns(attempt).last() }
                    val reaction = remember(turn) { loaded.interpret(turn.before, spoken.line).reaction }
                    if (reaction.isNotBlank()) Text("${name(node.speaker)} · $reaction", style = MaterialTheme.typography.titleMedium)
                }
            }
            if (isConversation) {
                item { ConversationScene(graph, node, attempt, catalog, theme) }
            } else {
                item { StageScene(graph, node, attempt, catalog, stageHeight) }
                item { SpeechPanel(node, theme) }
            }
            item { SpeechResult(loaded, attempt) }
            val evidence = node.evidence.filter { it in attempt.facts }
            if (evidence.isNotEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Новые сведения", style = MaterialTheme.typography.titleSmall)
                        evidence.mapNotNull { graph.facts[it] }.forEach { Text(it) }
                    }
                }
            }
            if (attempt.finished) {
                item {
                    Text("Разбор тренировки", style = MaterialTheme.typography.titleLarge)
                    val profile = TrainingProfile(game, catalog)
                    if (arenaMode) Text("Результат серии сохранён отдельно от кампании.")
                    else Text("XP за освоение миссии: ${profile.missionXp(mission.id)} / 100 · Уровень ${profile.level}")
                    if (graph.scoring == null) Text("Для этой сцены нет авторской числовой оценки.")
                }
                item(key = "workshop-${attempt.seed}") { BranchWorkshop(loaded, attempt, game, ::name) }
                item(key = "transfer-${attempt.seed}") { TransferCard(skillFor(mission, catalog, game)) }
                node.report.filterKeys { it in reportNames }.forEach { (key, value) ->
                    item { Text(reportNames.getValue(key), style = MaterialTheme.typography.titleSmall); Text(value) }
                }
                if (node.reportFacts.isNotEmpty()) item {
                    Text("Сведения по пройденным фазам", style = MaterialTheme.typography.titleSmall)
                    node.reportFacts.filter { it in attempt.facts }.mapNotNull { graph.facts[it] }.forEach { Text(it) }
                }
                if (graph.scoring != null) {
                    item {
                        Text("Очки: ${attempt.points} из ${graph.scoring.maxPoints}")
                        val weighted = loaded.weightedPercent(attempt)
                        Text(if (weighted == null) "Недостаточно данных для оценки" else "Оценка по наблюдавшимся критериям: $weighted%")
                    }
                    criterionLabels.forEach { (key, label) ->
                        item { Text("$label: ${loaded.criterionPercent(attempt, key)?.let { "$it%" } ?: "недостаточно данных"}") }
                    }
                    val unseen = graph.facts.filterKeys { it !in attempt.facts }
                    if (unseen.isNotEmpty()) item {
                        Text("Сведения, которые можно было открыть", style = MaterialTheme.typography.titleSmall)
                        unseen.values.forEach { Text(it) }
                    }
                }
                if (arenaMode) item { TexturedAnswer(theme, "К итогам серии", enabled, action = exit) }
                else item { TexturedAnswer(theme, "Повторить тренировку", enabled) { apply { loaded.start(recalled = recall) } } }
            } else if (node.choices.isNotEmpty()) {
                val options = loaded.choices(attempt)
                item(key = "choice-${attempt.seed}-${attempt.nodeId}") {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        val decision = options.any { it.decision }
                        if (decision) {
                            val previous = remember(attempt) { loaded.turns(attempt).lastOrNull() }
                            if (previous != null && attempt.history.lastOrNull { it.typed || it.choiceId != null }?.typed != true) {
                                var show by rememberSaveable { mutableStateOf(false) }
                                TextButton({ show = !show }) { Text(if (show) "Скрыть разбор" else "Разобрать прошлый ход") }
                                if (show) {
                                    Text("Ты · ${previous.spoken}")
                                    Text(loaded.explain(previous.before, previous.chosen))
                                }
                            }
                            TextButton({ blind = !blind }) { Text(if (blind) "Сразу показывать варианты" else "Сначала отвечать самому") }
                        }
                        val answers: @Composable () -> Unit = {
                            options.forEachIndexed { index, choice ->
                                TexturedAnswer(theme, choice.text, enabled, index.takeIf { choice.decision }) {
                                    apply { loaded.choose(attempt, choice.id) }
                                }
                            }
                        }
                        if (decision && blind) FreeReply(enabled,
                            read = { loaded.interpret(attempt, it) },
                            send = { text, _ -> apply { loaded.say(attempt, text) } },
                            scene = loaded.partner(attempt).let { id ->
                                loaded.scene(attempt, ::name).inCharacter(id, game.encounters[id].orEmpty())
                            },
                            onModel = { turns -> apply { loaded.acceptModel(attempt, turns) } },
                            choices = answers)
                        else answers()
                    }
                }
            } else {
                item { TexturedAnswer(theme, "Дальше", enabled) { apply { loaded.advance(attempt) } } }
            }
            item { TextButton(onClick = { showJournal = !showJournal }) { Text(if (showJournal) "Скрыть журнал" else "Журнал разговора") } }
            if (showJournal) {
                if (attempt.recalled.isNotEmpty()) item {
                    Text("Вспомнили", style = MaterialTheme.typography.titleMedium)
                    attempt.recalled.forEach { Text(it) }
                }
                if (attempt.facts.isNotEmpty()) item {
                    Text("Выясненные сведения", style = MaterialTheme.typography.titleMedium)
                    attempt.facts.mapNotNull { graph.facts[it] }.forEach { Text(it) }
                }
                attempt.history.forEach { event ->
                    if (event.ai.isNotEmpty()) item {
                        event.ai.forEach { Text("Ты · ${it.line}\nСобеседник · ${it.reply}\n${it.review}") }
                    } else item { Text("${if (event.choiceId != null) "Ваш выбор" else name(event.speaker)}: ${event.line}") }
                }
            }
        }
        item {
            TextButton(onClick = exit, enabled = !busy && pending == null) {
                Text(if (arenaMode) "К серии ARENA" else if (attempt?.finished == true) "К миссии" else "Выйти с сохранением")
            }
        }
        item { Text("", modifier = Modifier.padding(bottom = 12.dp)) }
            }
        }
    }
}
