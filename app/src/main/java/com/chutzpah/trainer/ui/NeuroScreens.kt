package com.chutzpah.trainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.*
import com.chutzpah.trainer.engine.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun neuroTheme(catalog: Catalog) = catalog.visuals.themes["neuro"] ?: VisualTheme(tone = "light")

@Composable
fun NeuroLabScreen(catalog: Catalog, game: GameProgress, open: (String) -> Unit, openMission: (String) -> Unit) {
    SceneTheme(neuroTheme(catalog)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(10.dp)) {
                item {
                    Backdrop(catalog.visuals, "neuro_lab", Modifier.fillMaxWidth().height(138.dp).clip(RoundedCornerShape(16.dp))) {
                        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AssetArt("assets/09_frosted_neon_rgb/brain.webp", Modifier.size(84.dp))
                            Column(Modifier.weight(1f).background(Color(0xFFF3F5EC).copy(alpha=.88f), RoundedCornerShape(12.dp)).padding(10.dp)) {
                                Text("NEUROLAB", style = MaterialTheme.typography.headlineMedium)
                                Text("${neuroGames.count { it.available(game.completedIds) }} / 12 доступно")
                            }
                        }
                    }
                    Text("Практика конкретных задач, а не измерение IQ. Без таймера и штрафов за пропущенные дни.",
                        Modifier.padding(vertical = 8.dp))
                }
                items(neuroGames, key = { it.id }) { exercise ->
                    val available = exercise.available(game.completedIds)
                    val run = game.neuroRuns[exercise.id]
                    val engine = remember(run, catalog.neuroPack) { run?.let { runCatching { NeuroLabEngine(catalog.neuroPack, it) }.getOrNull() } }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(exercise.title, style = MaterialTheme.typography.titleLarge)
                            Text(exercise.description)
                            if (available) {
                                val stats = game.neuroStats.filterKeys { it.substringBefore('/') == exercise.id }
                                if (stats.isNotEmpty()) Text("Завершено подходов: " + stats.values.sumOf { it.completed })
                                if (engine != null && !engine.finished) Text("В работе: ${engine.run.answers.size}/${engine.tasks.size}")
                                Button({ open(exercise.id) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(when { engine == null -> "Начать"; engine.finished -> "Разбор / новый подход"; else -> "Продолжить" })
                                }
                            } else {
                                Text("После ${exercise.unlock} · ${catalog.mission(exercise.unlock)?.title.orEmpty()}")
                                TextButton({ openMission(exercise.unlock) }) { Text("К миссии") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NeuroGameScreen(exercise: NeuroGame, catalog: Catalog, game: GameProgress, store: ProgressStore, canSave: Boolean) {
    val pack = catalog.neuroPack
    val run = game.neuroRuns[exercise.id]
    val engine = remember(run, pack) { run?.let { runCatching { NeuroLabEngine(pack, it) }.getOrNull() } }
    var setup by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var level by rememberSaveable(exercise.id) { mutableIntStateOf(run?.difficulty ?: 1) }
    var busy by remember(exercise.id) { mutableStateOf(false) }
    var error by remember(exercise.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val theme = neuroTheme(catalog)
    fun save(action: suspend () -> Unit) {
        if (busy || !canSave) return
        busy = true
        scope.launch {
            try { action(); error = null; setup = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "Не удалось сохранить ход. Попробуйте ещё раз." }
            finally { busy = false }
        }
    }
    LaunchedEffect(run?.seed, run?.answers?.size, run?.studyHidden) { list.scrollToItem(0) }
    SceneTheme(theme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(12.dp)) {
                item {
                    Text(exercise.title, style = MaterialTheme.typography.headlineMedium)
                    Text(exercise.description)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                if (run != null && engine == null) item {
                    Text("Сохранение этого упражнения несовместимо с текущей версией.")
                }
                else if (run == null || setup) {
                    item {
                        if (exercise.generated) {
                            Text("Сложность", style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..3).forEach { value ->
                                    FilterChip(selected = level == value, onClick = { level = value },
                                        label = { Text("$value") }, modifier = Modifier.weight(1f))
                                }
                            }
                            Text("Уровни меняют объём и правила заданий; рекорды считаются отдельно.")
                        } else Text("Новый порядок авторских ситуаций и ответов.")
                        Button({ save { store.startNeuro(pack, exercise.id, if (exercise.generated) level else 1, run) } },
                            enabled = canSave && !busy, modifier = Modifier.fillMaxWidth()) { Text("Начать подход") }
                        if (setup) TextButton({ setup = false }) { Text("К разбору") }
                        val stats = game.neuroStats.filterKeys { it.substringBefore('/') == exercise.id }.toSortedMap()
                        stats.forEach { (key, stat) ->
                            Text("Уровень ${key.substringAfter('/')}: лучший ${stat.bestPercent}% · последний ${stat.lastPercent}% · подходов ${stat.completed}")
                        }
                    }
                } else if (engine != null) {
                    item {
                        Text("Выполнено ${run.answers.size.coerceAtMost(engine.tasks.size)}/${engine.tasks.size} · уровень ${run.difficulty}")
                        LinearProgressIndicator(progress = { run.answers.size.toFloat()/engine.tasks.size }, modifier = Modifier.fillMaxWidth())
                    }
                    if (engine.finished) {
                        item {
                            Text("Результат: ${engine.points}/${engine.maxPoints} · ${engine.percent()}%", style = MaterialTheme.typography.headlineMedium)
                            game.neuroStats[engine.key]?.let { Text("Лучший: ${it.bestPercent}% · подходов: ${it.completed}") }
                            if (exercise.id == "false_signal") {
                                val pairs = engine.tasks.zip(run.answers)
                                val misses = pairs.count { (t,a) -> t.options.first { it.points == 2 }.id == "a" && !a.skipped && a.values == listOf("b") }
                                val falseAlarms = pairs.count { (t,a) -> t.options.first { it.points == 2 }.id == "b" && !a.skipped && a.values == listOf("a") }
                                Text("Пропущено сигналов: $misses · ложных срабатываний: $falseAlarms · пропусков задания: ${run.answers.count { it.skipped }}")
                            }
                            Text("Оценка этого подхода. Она не измеряет интеллект или когнитивные функции вне игры.")
                            Button({ setup = true }, modifier = Modifier.fillMaxWidth(), enabled = canSave && !busy) { Text("Новый подход") }
                        }
                        item(key = "retry-${run.seed}") {
                            val misses = remember(engine) { engine.tasks.zip(run.answers)
                                .filter { (task, answer) -> task.score(answer) < 2 }
                                .map { (task, _) -> task.copy(options = task.options.shuffled(kotlin.random.Random(run.seed xor task.id.hashCode()))) } }
                            CorrectionRound(misses, theme)
                        }
                        items(engine.tasks.zip(run.answers), key = { it.first.id }) { (task, answer) ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                                    if (task.detail.isNotBlank()) Text(task.detail)
                                    if (task.symbols.isNotEmpty()) {
                                        if (task.input == NeuroInput.GRID) SymbolGrid(task.symbols, answer.values, false) {}
                                        else SymbolTile(task.symbols.single(), false, Modifier.fillMaxWidth().height(105.dp))
                                    }
                                    Text(task.prompt)
                                    Text("Ответ: ${task.display(answer)} · ${task.score(answer)}/2")
                                    Text("Вариант на 2 балла: ${task.display(task.bestAnswer())}", style = MaterialTheme.typography.titleSmall)
                                    task.feedback(answer).takeIf { it.isNotBlank() }?.let { Text(it) }
                                }
                            }
                        }
                    } else {
                        val task = requireNotNull(engine.current)
                        if (run.answers.isNotEmpty() && exercise.id in setOf("switch","false_signal")) item {
                            val previous = engine.tasks[run.answers.lastIndex]
                            val answer = run.answers.last()
                            Text("Предыдущий ход: ${previous.score(answer)}/2 · ${previous.feedback(answer)}", style = MaterialTheme.typography.bodySmall)
                        }
                        item {
                            key(run.seed, task.id) {
                                NeuroTaskContent(task, run.studyHidden, theme, canSave && !busy,
                                    hide = { save { store.updateNeuro(pack, run, null) } },
                                    submit = { answer -> save { store.updateNeuro(pack, run, answer) } })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeuroTaskContent(task: NeuroTask, studyHidden: Boolean, theme: VisualTheme, enabled: Boolean,
                    hide: () -> Unit, submit: (NeuroAnswer) -> Unit, retry: Boolean = false) {
    var chosen by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var text by rememberSaveable { mutableStateOf("") }
    fun toggle(id: String) {
        chosen = if (id in chosen) ArrayList(chosen.filterNot { it == id }) else ArrayList(chosen + id)
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(task.title, style = MaterialTheme.typography.titleLarge)
        if (task.study.isNotEmpty() && !studyHidden) {
            Text("Запомните материал. Переходите дальше, когда будете готовы.")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    task.study.forEachIndexed { index, line -> Text("${index+1}. $line", style = MaterialTheme.typography.bodyLarge) }
                }
            }
            Button(hide, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Скрыть и воспроизвести") }
        } else {
            if (task.detail.isNotBlank()) Card(Modifier.fillMaxWidth()) { Text(task.detail, Modifier.padding(13.dp)) }
            if (task.input == NeuroInput.SWITCH || task.input == NeuroInput.SIGNAL)
                SymbolTile(task.symbols.single(), false, Modifier.fillMaxWidth().height(150.dp))
            Text(task.prompt, style = MaterialTheme.typography.titleMedium)
            when(task.input) {
                NeuroInput.TEXT -> {
                    OutlinedTextField(text, { text = it.take(120) }, modifier = Modifier.fillMaxWidth(), enabled = enabled,
                        singleLine = true, label = { Text("Короткий ответ") })
                    Text("Проверка по допустимым коротким вариантам, не анализ свободной речи.", style = MaterialTheme.typography.bodySmall)
                    Button({ submit(NeuroAnswer(listOf(text))) }, enabled = enabled && text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Проверить") }
                }
                NeuroInput.SEQUENCE -> {
                    Text("Выбрано ${chosen.size}/${task.correct.size}")
                    chosen.forEachIndexed { index,id ->
                        val option = task.options.single { it.id == id }
                        TextButton({ chosen = ArrayList(chosen.filterNot { it == id }) }, enabled = enabled) { Text("${index+1}. ${option.text}  ×") }
                    }
                    task.options.filterNot { it.id in chosen }.forEach { option ->
                        OutlinedButton({ chosen = ArrayList(chosen + option.id) },
                            enabled = enabled && chosen.size < task.correct.size, modifier = Modifier.fillMaxWidth()) { Text(option.text) }
                    }
                    Button({ submit(NeuroAnswer(chosen.toList())) }, enabled = enabled && chosen.size == task.correct.size,
                        modifier = Modifier.fillMaxWidth()) { Text("Проверить порядок") }
                }
                NeuroInput.GRID -> {
                    SymbolGrid(task.symbols, chosen, enabled) { toggle(it) }
                    Text("Выбрано ячеек: ${chosen.size}")
                    Button({ submit(NeuroAnswer(chosen.toList())) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Проверить набор") }
                }
                NeuroInput.MULTI -> {
                    task.options.forEach { opt ->
                        FilterChip(selected = opt.id in chosen, onClick = { toggle(opt.id) }, enabled = enabled,
                            label = { Text(opt.text, Modifier.padding(vertical = 5.dp)) }, modifier = Modifier.fillMaxWidth())
                    }
                    Button({ submit(NeuroAnswer(chosen.toList())) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Проверить версии") }
                }
                else -> task.options.forEach { opt ->
                    TexturedAnswer(theme, opt.text, enabled) { submit(NeuroAnswer(listOf(opt.id))) }
                }
            }
            TextButton({ submit(NeuroAnswer(skipped = true)) }, enabled = enabled) { Text(if (retry) "Посмотреть решение" else "Пропустить (0 баллов)") }
        }
    }
}

@Composable
private fun SymbolGrid(symbols: List<NeuroSymbol>, selectedIds: List<String>, enabled: Boolean, toggle: (String) -> Unit) {
    val columns = if (symbols.size == 16) 4 else 3
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        symbols.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { symbol ->
                    val selected = symbol.id in selectedIds
                    Card(onClick = { toggle(symbol.id) }, enabled = enabled,
                        modifier = Modifier.weight(1f).semantics { this.selected = selected },
                        colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFFB8DA9C) else Color(0xFFF3F5EF),
                            disabledContainerColor = if (selected) Color(0xFFB8DA9C) else Color(0xFFF3F5EF))) {
                        SymbolTile(symbol, selected, Modifier.fillMaxWidth().height(94.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SymbolTile(symbol: NeuroSymbol, selected: Boolean, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) Color(0xFFB8DA9C) else Color(0xFFE7EDE5)),
        contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius = size.minDimension * .44f
                    val center = Offset(size.width/2,size.height/2)
                    val color = when (symbol.shape) {
                        "Круг" -> Color(0xFF80B5C7)
                        "Треугольник" -> Color(0xFFE1BE72)
                        else -> Color(0xFFA6C493)
                    }
                    when (symbol.shape) {
                        "Круг" -> drawCircle(color,radius,center)
                        "Треугольник" -> drawPath(Path().apply {
                            moveTo(center.x,center.y-radius); lineTo(center.x-radius,center.y+radius*.85f)
                            lineTo(center.x+radius,center.y+radius*.85f); close()
                        },color)
                        else -> drawRect(color,Offset(center.x-radius,center.y-radius),Size(radius*2,radius*2))
                    }
                }
                Text(symbol.number.toString(), color = Color(0xFF172622), style = MaterialTheme.typography.titleLarge)
            }
            Text(symbol.shape, color = Color(0xFF26342B), style = MaterialTheme.typography.labelSmall)
            if (selected) Text("Выбрано", color = Color(0xFF26342B), style = MaterialTheme.typography.labelSmall)
        }
    }
}

// Reuse each input's real validator. A retry never writes over the original scored run.
@Composable
internal fun CorrectionRound(tasks: List<NeuroTask>, theme: VisualTheme) {
    if (tasks.isEmpty()) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    var correct by rememberSaveable { mutableIntStateOf(0) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Работа над ошибками", style = MaterialTheme.typography.titleLarge)
            if (index >= tasks.size) {
                Text("На полный балл со второй попытки · $correct из ${tasks.size}")
                OutlinedButton({ index = 0; correct = 0; round++ }) { Text("Пройти ошибки ещё раз") }
            } else key(round, index) {
                val task = tasks[index]
                var hidden by rememberSaveable { mutableStateOf(false) }
                var answer by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
                var skipped by rememberSaveable { mutableStateOf(false) }
                val result = answer?.let { NeuroAnswer(it, skipped) }
                Text("Задание ${index+1} из ${tasks.size} · первый результат сохранён")
                if (result == null) {
                    NeuroTaskContent(task, hidden, theme, true, hide = { hidden = true },
                        submit = { value -> skipped = value.skipped; answer = ArrayList(value.values) }, retry = true)
                } else {
                    val points = task.score(result)
                    Text("Твой ответ · $points/2\n${task.display(result)}")
                    Text(task.feedback(result))
                    if (points < 2) {
                        Text("Сравни · ${task.display(task.bestAnswer())}")
                        val why = task.feedback(task.bestAnswer())
                        if (why.isNotBlank() && why != task.feedback(result)) Text(why)
                    }
                    Button({ if (points == 2) correct++; index++ }) {
                        Text(if (index == tasks.lastIndex) "Подвести итог" else "Следующая ошибка")
                    }
                }
            }
        }
    }
}
