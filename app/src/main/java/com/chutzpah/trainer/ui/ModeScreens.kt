package com.chutzpah.trainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.*
import com.chutzpah.trainer.engine.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ModesScreen(catalog: Catalog, game: GameProgress, navigate: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item { Text("Тренировочные режимы", style = MaterialTheme.typography.headlineMedium) }
        item { ModeTile("VERBAL STUDIO", "Диалоги с ответным ходом · дневник · архив",
            "assets/11_violet_cloud_emotions/dialogue.webp") { navigate("studio") } }
        item {
            ModeTile("THE ARENA", if ("M01" in game.completedIds) "Серии дуэлей · " + game.arenaStats.completedSeries + " завершено"
                else "Откроется после «Автопилота» (M01)", "assets/05_mechanical_keycap_variants/glossy_chart_red.webp") { navigate("arena") }
        }
        item {
            val cases = catalog.modeCases.filter { it.mode == UNMASK }
            ModeTile("UNMASK", "Доска расследований · " + cases.count { it.available(game.completedIds) } + "/" + cases.size + " доступно",
                "assets/09_frosted_neon_rgb/brain.webp") { navigate("practice/$UNMASK") }
        }
        item {
            val cases = catalog.modeCases.filter { it.mode == OTHER_SIDE }
            ModeTile("THE OTHER SIDE", "Смена позиции · " + cases.count { it.available(game.completedIds) } + "/" + cases.size + " доступно",
                "assets/11_violet_cloud_emotions/dialogue.webp") { navigate("practice/$OTHER_SIDE") }
        }
        item { ModeTile("NEUROLAB", "${neuroGames.count { it.available(game.completedIds) }}/12 упражнений доступно",
            "assets/09_frosted_neon_rgb/brain.webp") { navigate("neuro") } }
    }
}

@Composable
private fun ModeTile(title: String, description: String, art: String, open: () -> Unit) {
    Card(onClick = open, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AssetArt(art, Modifier.size(62.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(description, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun <T> ModePicker(label: String, selected: T, entries: List<T>, name: (T) -> String, update: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton({ expanded = true }, Modifier.fillMaxWidth()) { Text(name(selected)) }
            DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                entries.forEach { entry ->
                    DropdownMenuItem(text = { Text(name(entry)) }, onClick = { update(entry); expanded = false })
                }
            }
        }
    }
}

@Composable
fun ArenaScreen(catalog: Catalog, game: GameProgress, store: ProgressStore, canSave: Boolean, open: (String) -> Unit) {
    var actor by rememberSaveable { mutableStateOf<String?>(null) }
    var skill by rememberSaveable { mutableStateOf<String?>(null) }
    var difficulty by rememberSaveable { mutableStateOf<Int?>(null) }
    var length by rememberSaveable { mutableIntStateOf(1) }
    var confirming by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val arena = game.arena
    val pool = remember(catalog, game.completedIds) { catalog.arenaPool(game.completedIds) }
    val matches = remember(pool, actor, skill, difficulty) {
        pool.filter { (actor == null || actor in it.actorIds) && (skill == null || skill in it.skills) &&
            (difficulty == null || difficulty == it.difficulty) }
    }
    fun start() {
        confirming = false
        if (busy || matches.size < length || !canSave) return
        busy = true
        scope.launch {
            try {
                store.startArena(catalog, ArenaFilter(actor, skill, difficulty), length, arena)
                error = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Не удалось начать серию. Обновите экран." }
            finally { busy = false }
        }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("THE ARENA", style = MaterialTheme.typography.headlineMedium)
            Text("Серии оригинальных диалогов с отдельным результатом. XP кампании не начисляется повторно.")
            if (pool.isEmpty()) Text("Сначала завершите M01 «Автопилот».")
            Text("Завершено серий: " + game.arenaStats.completedSeries)
            game.arenaStats.bestFullAverage?.let { Text("Лучший полностью оценённый результат: $it%") }
        }
        if (arena != null) {
            item {
                Text(if (arena.finished) "Итоги серии" else "Текущая серия", style = MaterialTheme.typography.titleLarge)
                LinearProgressIndicator(progress = { arena.scores.size.toFloat() / arena.missionIds.size }, modifier = Modifier.fillMaxWidth())
                Text("${arena.scores.size} из ${arena.missionIds.size} раундов завершены")
                if (arena.measured > 0) Text("Средняя оценка: ${arena.average}% · измерено ${arena.measured} из ${arena.scores.size}")
                if (arena.scores.size > arena.measured) Text("Раунды без наблюдаемых критериев не включаются в среднее.")
            }
            items(arena.missionIds, key = { it }) { id ->
                val current = id == arena.currentId
                val done = arena.attempts[id]?.finished == true
                val title = catalog.mission(id)?.title ?: id
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${arena.missionIds.indexOf(id) + 1}. $title", style = MaterialTheme.typography.titleMedium)
                        Text(when { done -> arena.scores[id]?.let { "$it%" } ?: "Без числовой оценки"; current -> "Текущий раунд"; else -> "Ожидает" })
                        if (done || current) TextButton({ open(id) }, enabled = canSave && !busy) {
                            Text(if (done) "Разбор" else if (arena.attempts[id] == null) "Начать раунд" else "Продолжить")
                        }
                    }
                }
            }
        }
        if (pool.isNotEmpty()) item {
            Text("Новая серия", style = MaterialTheme.typography.titleLarge)
            val actors = pool.flatMap { it.actorIds }.distinct().filterNot { it == "terminal" }.sortedBy { id -> catalog.characters.firstOrNull { it.id == id }?.name ?: id }
            val skills = pool.flatMap { it.skills }.distinct().sortedBy { skillLabels[it] ?: it }
            ModePicker("Собеседник", actor, listOf<String?>(null) + actors,
                { id -> if (id == null) "Любой" else catalog.characters.firstOrNull { it.id == id }?.name ?: id }) { actor = it }
            ModePicker("Навык", skill, listOf<String?>(null) + skills, { if (it == null) "Любой" else skillLabels[it] ?: it }) { skill = it }
            ModePicker("Сложность оригинальных сцен", difficulty, listOf<Int?>(null) + pool.mapNotNull { it.difficulty }.distinct().sorted(),
                { it?.let { d -> "Уровень $d" } ?: "Любая" }) { difficulty = it }
            ModePicker("Количество раундов", length, listOf(1,3,5), { "$it" }) { length = it }
            Text("Подходящих открытых сценариев: ${matches.size}")
            if (matches.size < length) Text("Уменьшите серию или измените фильтры.")
            Button({ if (arena != null && !arena.finished) confirming = true else start() },
                enabled = canSave && !busy && matches.size >= length, modifier = Modifier.fillMaxWidth()) { Text("Создать серию") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirming) AlertDialog(onDismissRequest = { confirming = false },
        title = { Text("Начать новую серию?") },
        text = { Text("Незавершённая серия будет заменена. Прогресс кампании не изменится.") },
        confirmButton = { Button({ start() }) { Text("Заменить") } },
        dismissButton = { TextButton({ confirming = false }) { Text("Отмена") } })
}

@Composable
fun ModeCaseList(catalog: Catalog, game: GameProgress, mode: String, open: (String) -> Unit, openMission: (String) -> Unit) {
    val cases = catalog.modeCases.filter { it.mode == mode }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
        item {
            Text(if (mode == UNMASK) "UNMASK" else "THE OTHER SIDE", style = MaterialTheme.typography.headlineMedium)
            Text(if (mode == UNMASK) "Исследуйте сведения по порядку. Отделяйте событие от предположения, пересматривайте версии после новых записей."
                else "Выберите исходную позицию. Сначала защищайте противоположную сторону, затем свою, после чего сформулируйте общий вывод.")
            Text("Случаи открываются после завершения связанных миссий; оценка режима отдельна.")
        }
        items(cases, key = { it.id }) { case ->
            val available = case.available(game.completedIds)
            val run = game.modeRuns[case.id]
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(case.title, style = MaterialTheme.typography.titleMedium)
                    if (available) {
                        game.modeStats[case.id]?.let { Text("Лучший результат: ${it.bestPercent}% · попыток: ${it.completed}") }
                        Button({ open(case.id) }) { Text(when { run == null -> "Начать"; run.finished(case) -> "Разбор / повтор"; else -> "Продолжить" }) }
                    } else {
                        Text("Откроется после ${case.sourceMissionId} · ${catalog.mission(case.sourceMissionId)?.title.orEmpty()}")
                        TextButton({ openMission(case.sourceMissionId) }) { Text("К миссии") }
                    }
                }
            }
        }
    }
}

@Composable
fun ModeCaseScreen(case: ModeCase, catalog: Catalog, game: GameProgress, store: ProgressStore,
                   loadScenario: suspend (Mission) -> Scenario, canSave: Boolean) {
    var source by remember(case.id) { mutableStateOf<Scenario?>(null) }
    var error by remember(case.id) { mutableStateOf<String?>(null) }
    var revision by remember(case.id) { mutableIntStateOf(0) }
    var busy by remember(case.id) { mutableStateOf(false) }
    var startingOver by remember(case.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val run = game.modeRuns[case.id]
    val list = rememberLazyListState()
    LaunchedEffect(case.id, revision) {
        try {
            val graph = loadScenario(requireNotNull(catalog.mission(case.sourceMissionId)))
            require(case.clueIds.all { it in graph.facts })
            source = graph
            error = null
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Не удалось загрузить материалы дела." }
    }
    fun save(action: suspend () -> Unit) {
        if (busy || !canSave) return
        busy = true
        scope.launch {
            try { action(); error = null; startingOver = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Не удалось сохранить ход. Повторите попытку." }
            finally { busy = false }
        }
    }
    fun start(side: String?) = save { store.startMode(case, side, run) }
    val graph = source
    if (graph == null) {
        Column { if (error == null) CircularProgressIndicator() else { Text(error.orEmpty()); Button({ revision++ }) { Text("Повторить") } } }
        return
    }
    val activeStep = run?.step(case)
    val isDone = run?.finished(case) == true
    val enabled = !busy && canSave
    LaunchedEffect(run?.answers?.size) { list.scrollToItem(0) }
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text(if (case.mode == UNMASK) "UNMASK" else "THE OTHER SIDE", style = MaterialTheme.typography.labelLarge)
            Text(case.title, style = MaterialTheme.typography.headlineMedium)
            Text(graph.context)
            if (case.mode == UNMASK) {
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                    Text("Исходное сообщение", style = MaterialTheme.typography.labelLarge)
                    Text(graph.nodes.getValue(graph.entry).line)
                } }
            } else case.clueIds.forEach { id -> Text(graph.facts.getValue(id), color = MaterialTheme.colorScheme.secondary) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        if (run == null || startingOver) {
            item {
                if (case.mode == UNMASK) Button({ start(null) }, enabled = enabled) { Text("Открыть дело") }
                else {
                    Text("Какую сторону вы изначально предпочитаете?", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton({ start("left") }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(requireNotNull(case.left)) }
                    OutlinedButton({ start("right") }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(requireNotNull(case.right)) }
                    if (startingOver) TextButton({ startingOver = false }) { Text("К разбору") }
                }
            }
        } else {
            item {
                LinearProgressIndicator(progress = { run.answers.size.toFloat() / case.steps.size }, modifier = Modifier.fillMaxWidth())
                Text("Решений: ${run.answers.size} из ${case.steps.size}")
                if (case.mode == OTHER_SIDE) Text("Исходная позиция: ${if (run.side == "left") case.left else case.right}")
            }
            if (isDone) item(key = "redo-${run.seed}") {
                val errors = case.stepsFor(run.side).zip(run.answers).mapNotNull { (step, id) ->
                    if (step.options.single { it.id == id }.points == 2) null
                    else NeuroTask(step.id, case.title, step.prompt,
                        detail = case.clueIds.take(step.requiredClues).joinToString("\n") { graph.facts.getValue(it) },
                        options = step.options.shuffled(kotlin.random.Random(run.seed + step.id.hashCode())))
                }
                CorrectionRound(errors, neuroTheme(catalog))
            }
            if (case.mode == UNMASK && !isDone) item {
                Text("Доска сведений", style = MaterialTheme.typography.titleLarge)
                case.clueIds.forEachIndexed { i, id ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Запись ${i + 1}", style = MaterialTheme.typography.labelMedium)
                            if (i < run.revealed) Text(graph.facts.getValue(id))
                            else if (i == run.revealed && activeStep != null && i < activeStep.requiredClues)
                                TextButton({ save { store.updateMode(case, run, null) } }, enabled = enabled) { Text("Проверить запись") }
                            else Text("Пока не открыта", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            if (activeStep != null) {
                val past = case.stepsFor(run.side).zip(run.answers).lastOrNull()
                if (past != null) item {
                    val chosen = past.first.options.single { it.id == past.second }
                    Text("Предыдущий ход: ${chosen.points}/2", style = MaterialTheme.typography.labelLarge)
                    Text(chosen.explanation)
                }
                item {
                    if (activeStep.role != null) Text(if (activeStep.role == run.side) "Смена роли · Ваша исходная сторона" else "Смена роли · Противоположная сторона",
                        style = MaterialTheme.typography.titleMedium)
                    Text(activeStep.prompt, style = MaterialTheme.typography.titleLarge)
                    if (run.revealed < activeStep.requiredClues) Text("Сначала откройте доступную запись.")
                }
                if (run.revealed >= activeStep.requiredClues) item(key = "predict-${run.seed}-${activeStep.id}") {
                    val options = run.options(case)
                    val log = case.stepsFor(run.side).zip(run.answers).flatMap { (step, answer) ->
                        listOf(step.prompt) + (run.discussions[step.id]?.flatMap { listOf("Игрок: " + it.line, it.reply) }
                            ?: listOf(step.options.single { it.id == answer }.text))
                    }
                    val clues = case.clueIds.take(if (case.mode == UNMASK) run.revealed else case.clueIds.size)
                    FreeReply(enabled, { readSpeech(it, options.map { o -> o.text }) }, { _, index ->
                        save { store.updateMode(case, run, options[index].id) }
                    }, scene = LanguageScene("Собеседник", listOf(case.title, graph.context, activeStep.prompt,
                        clues.joinToString { graph.facts.getValue(it) }, case.left.orEmpty(), case.right.orEmpty(),
                        activeStep.role.orEmpty()).joinToString("\n"), log, options.map { it.text }),
                        onModel = { turns -> save { store.updateMode(case, run, options[turns.last().route].id, turns) } }) {
                        run.options(case).forEach { option ->
                            OutlinedButton({ save { store.updateMode(case, run, option.id) } },
                                enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(option.text) }
                        }
                    }
                }
            }
            if (isDone) {
                item {
                    Text("Разбор · ${run.points(case)}/${case.steps.size * 2} (${run.percent(case)}%)", style = MaterialTheme.typography.titleLarge)
                    if (case.mode == UNMASK) case.clueIds.forEach { Text(graph.facts.getValue(it)) }
                    Text(case.takeaway)
                }
                items(case.stepsFor(run.side).zip(run.answers), key = { it.first.id }) { (step, answer) ->
                    val chosen = step.options.single { it.id == answer }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(step.prompt, style = MaterialTheme.typography.titleMedium)
                            run.discussions[step.id]?.forEach { Text("Ты · ${it.line}\n${it.reply}\n${it.review}") }
                            Text("Ваш ответ · ${chosen.points}/2: ${chosen.text}")
                            Text(chosen.explanation)
                            if (chosen.points != 2) step.options.filter { it.points == 2 }.forEach {
                                Text("Вариант: ${it.text}", style = MaterialTheme.typography.titleSmall)
                                Text(it.explanation)
                            }
                        }
                    }
                }
                item { Button({ if (case.mode == UNMASK) start(null) else startingOver = true }, enabled = enabled) { Text("Повторить") } }
            }
        }
    }
}
