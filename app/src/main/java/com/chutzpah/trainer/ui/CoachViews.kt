package com.chutzpah.trainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.engine.*

@Composable
internal fun RecallPrompt(prompt: String, label: String = "Показать варианты", content: @Composable () -> Unit) {
    var draft by rememberSaveable { mutableStateOf("") }
    var revealed by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(prompt, style = MaterialTheme.typography.titleMedium)
        if (!revealed) {
            OutlinedTextField(draft, { draft = it.take(240) }, Modifier.fillMaxWidth(),
                label = { Text("Ответь вслух или запиши") }, maxLines = 4)
            Button({ revealed = true }, Modifier.fillMaxWidth()) { Text(label) }
        } else {
            if (draft.isNotBlank()) Text("Твой вариант\n$draft")
            content()
        }
    }
}

@Composable
internal fun TransferCard(skill: String) {
    val exercise = practiceBySkill.getValue(skill)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Новая ситуация · ${skillLabels.getValue(skill)}", style = MaterialTheme.typography.titleLarge)
            RecallPrompt(exercise.question, "Сравнить с примером") {
                Text(exercise.test, style = MaterialTheme.typography.titleMedium)
                Text("«${exercise.example}»")
                Text("Практика вне игры", color = MaterialTheme.colorScheme.primary)
                Text(exercise.field)
            }
        }
    }
}

@Composable
internal fun BranchWorkshop(engine: DialogueEngine, attempt: Attempt, game: GameProgress, name: (String?) -> String) {
    val turns = remember(engine, attempt) { engine.turns(attempt) }
    if (turns.isEmpty()) return
    var index by rememberSaveable(attempt.seed) { mutableIntStateOf(turns.indexOfFirst { it.needsWork }.coerceAtLeast(0)) }
    val turn = turns[index]
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Развилка ${index+1} из ${turns.size}", style = MaterialTheme.typography.titleLarge)
            Text("Пробуй другие ходы. Сохранение, XP и результат серии останутся прежними.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ index-- }, enabled = index > 0) { Text("‹ Раньше") }
                TextButton({ index++ }, enabled = index < turns.lastIndex) { Text("Дальше ›") }
            }
            key(index) {
                var path by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
                val trials = remember(turn, path) {
                    var cursor = turn.before
                    path.map { id -> engine.tryChoice(cursor, id.substringBefore('\n')).also { cursor = it.after } }
                }
                val current = trials.lastOrNull()?.after ?: turn.before
                val graph = engine.graph
                val node = engine.node(current)
                Text(node.context ?: graph.context, style = MaterialTheme.typography.bodyMedium)
                if (trials.isEmpty()) {
                    current.history.filter { it.choiceId == null }.takeLast(if (graph.scoring == null) 5 else 1).forEach {
                        Text("${name(it.speaker)} · ${it.line}")
                    }
                } else {
                    val before = trials.dropLast(1).lastOrNull()?.after ?: turn.before
                    val move = engine.choices(before).single { it.id == path.last().substringBefore('\n') }
                    val spoken = path.last().substringAfter('\n', move.text)
                    if ('\n' in path.last()) Text(engine.interpret(before, spoken).feedback)
                    Text("Ты · $spoken", style = MaterialTheme.typography.titleMedium)
                    trials.last().responses.forEach { Text("${name(it.speaker)} · ${it.line}") }
                    Text(engine.explain(before, move))
                    if (path.size == 1) {
                        Text("В первом прохождении · ${turn.spoken}", style = MaterialTheme.typography.titleSmall)
                        if (move.id != turn.chosen.id) {
                            val original = engine.tryChoice(turn.before, turn.chosen.id)
                            original.responses.forEach { Text("${name(it.speaker)} · ${it.line}") }
                            Text(engine.explain(turn.before, turn.chosen))
                        }
                    }
                    if (current.finished) {
                        Text("Финал пробы", style = MaterialTheme.typography.titleMedium)
                        engine.outcome(current)?.consequence?.let { Text(it) }
                        engine.weightedPercent(current)?.let { Text("По критериям · $it%") }
                    }
                    TextButton({ path = ArrayList(path.dropLast(1)) }) { Text("Отменить последний ход") }
                    if (path.size > 1) TextButton({ path = arrayListOf() }) { Text("К исходной развилке") }
                }
                if (!current.finished) {
                    val facts = current.facts.mapNotNull { graph.facts[it] }
                    if (facts.isNotEmpty()) {
                        var expanded by rememberSaveable(current.nodeId) { mutableStateOf(false) }
                        TextButton({ expanded = !expanded }) { Text("Что уже известно · ${facts.size}") }
                        if (expanded) facts.forEach { Text(it) }
                    }
                    key(current.nodeId) {
                        FreeReply(true, { engine.interpret(current, it) }, { line, index ->
                            path = ArrayList(path + (engine.choices(current)[index].id + "\n" + line))
                        }, scene = engine.partner(current).let { id -> engine.scene(current, name).inCharacter(id, game.encounters[id].orEmpty()) }) {
                            engine.choices(current).forEach { choice ->
                                OutlinedButton({ path = ArrayList(path + choice.id) }, Modifier.fillMaxWidth()) { Text(choice.text) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PracticePlan(catalog: com.chutzpah.trainer.data.Catalog, game: GameProgress, navigate: (String) -> Unit) {
    val plan = remember(game, catalog) { lessonPlan(catalog, game, System.currentTimeMillis()) }
    if (plan.isEmpty()) return
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("План тренировки", style = MaterialTheme.typography.titleLarge)
            plan.forEachIndexed { i, lesson ->
                val id = lesson.mission.id
                val route = if (game.attempts[id]?.finished == true) "drill" else "play"
                Text("${i+1} · ${lesson.why}", style = MaterialTheme.typography.labelLarge)
                val label = "${lesson.mission.title} · ${skillLabels[lesson.skill]}"
                if (i == 0) Button({ navigate("$route/$id") }, Modifier.fillMaxWidth()) { Text(label) }
                else OutlinedButton({ navigate("$route/$id") }, Modifier.fillMaxWidth()) { Text(label) }
            }
        }
    }
}

@Composable
internal fun DrillScreen(mission: com.chutzpah.trainer.data.Mission, attempt: Attempt,
                         catalog: com.chutzpah.trainer.data.Catalog, game: GameProgress,
                         load: suspend (com.chutzpah.trainer.data.Mission) -> Scenario, replay: () -> Unit) {
    var engine by remember(mission.id) { mutableStateOf<DialogueEngine?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(mission.id) {
        try { engine = DialogueEngine(load(mission)) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    androidx.compose.foundation.lazy.LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 12.dp), modifier = Modifier.fillMaxSize().imePadding()) {
        item { Text(mission.title, style = MaterialTheme.typography.headlineMedium) }
        val loaded = engine
        if (loaded == null) item {
            if (failed) Text("Не удалось загрузить сцену.") else CircularProgressIndicator()
        } else {
            item { BranchWorkshop(loaded, attempt, game) { id -> catalog.characters.find { it.id == id }?.name ?: id ?: "Ситуация" } }
            item { TransferCard(skillFor(mission, catalog, game)) }
            item {
                Text("Чтобы обновить оценку и дату повторения, пройди миссию заново.")
                Button(replay, Modifier.fillMaxWidth()) { Text("К полному прохождению") }
            }
        }
    }
}

@Composable
internal fun FreeReply(enabled: Boolean, read: (String) -> Reading, send: (String, Int) -> Unit,
                       scene: LanguageScene? = null, onModel: ((List<ModelTurn>) -> Unit)? = null,
                       choices: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (scene != null && com.chutzpah.trainer.data.LocalModel.enabled(context)) {
        var use by rememberSaveable { mutableStateOf(true) }
        TextButton({ use = !use }) { Text(if (use) "Обычный ввод" else "Вернуться к Qwen3") }
        if (use) {
            ModelChat(scene, enabled) { turns ->
                if (onModel != null) onModel(turns) else send(turns.last().line, turns.last().route)
            }
            return
        }
    }
    var draft by rememberSaveable { mutableStateOf("") }
    var warning by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(draft, { draft = it.take(320); warning = "" }, Modifier.fillMaxWidth(),
            enabled = enabled, label = { Text("Твоя реплика") }, maxLines = 5,
            supportingText = { Text("Офлайн · сопоставление с ходами сцены · ${draft.length}/320") })
        if (warning.isNotEmpty()) Text(warning, color = MaterialTheme.colorScheme.error)
        Button({
            val line = draft.trim()
            val match = read(line)
            if (match.accepted) send(line, match.index) else warning = match.feedback
        }, Modifier.fillMaxWidth(), enabled = enabled && draft.isNotBlank()) { Text("Ответить своими словами") }
        TextButton({ show = !show }) { Text(if (show) "Скрыть варианты" else "Показать варианты") }
        if (show) choices()
    }
}

@Composable
internal fun SpeechResult(engine: DialogueEngine, attempt: Attempt) {
    val last = attempt.history.lastOrNull { it.choiceId != null && engine.graph.nodes[it.node]?.choices?.any { c -> c.id == it.choiceId && c.decision } == true }
    if (last?.typed != true) return
    val turn = remember(attempt) { engine.turns(attempt).last() }
    val reading = remember(turn) { engine.interpret(turn.before, last.line) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Ты · ${last.line}", style = MaterialTheme.typography.titleMedium)
            val max = engine.choices(turn.before).maxOf { it.points }
            if (max > 0) Text("За ход · ${turn.chosen.points}/$max")
            Text("Распознано как «${turn.chosen.text}»")
            if (last.ai.isEmpty()) Text(reading.feedback)
            else {
                Text("Реакция персонажа · " + last.ai.last().reply)
                Text(last.ai.last().review)
            }
            Text(engine.explain(turn.before, turn.chosen))
        }
    }
}
