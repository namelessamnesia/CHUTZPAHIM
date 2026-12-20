package com.chutzpah.trainer.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.engine.*
import kotlin.random.Random

@Composable
private fun Speech(who: String, line: String, mine: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = if (mine) 28.dp else 0.dp, end = if (mine) 0.dp else 28.dp),
        shape = MaterialTheme.shapes.large,
        color = if (mine) colors.primaryContainer else colors.surfaceVariant
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(who, style = MaterialTheme.typography.labelLarge)
            Text(line, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun StudioScreen(game: GameProgress, record: (String, Encounter?) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("verbal_studio", Context.MODE_PRIVATE) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val scores = remember(revision) { duels.associate { it.id to prefs.getInt("best.${it.id}", -1) } }
    val scene = duels.find { it.id == selected }
    val listScroll = rememberScrollState()
    fun open(id: String) { selected = id }
    if (scene != null) {
        BackHandler { selected = "" }
        key(scene.id) {
            val partnerId = "studio_" + scene.id
            StudioDuel(scene, scores.getValue(scene.id), game.encounters[partnerId].orEmpty(),
                { event -> record(partnerId, event) }, finish = { points ->
                val best = maxOf(points, prefs.getInt("best.${scene.id}", -1))
                prefs.edit().putInt("best.${scene.id}", best).apply()
                revision++
            }, close = { selected = "" }, diary = {
                selected = ""
                tab = 1
                query = scene.title
                favorites = false
            })
        }
        return
    }
    LaunchedEffect(tab, query, favorites) { listScroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(listScroll).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("VERBAL STUDIO", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Дуэли", "Дневник", "Архив").forEachIndexed { index, label ->
                FilterChip(selected = tab == index, onClick = { tab = index; query = ""; favorites = false },
                    label = { Text(label) })
            }
        }
        if (tab == 0) {
            Text("Пройдено ${scores.values.count { it >= 0 }} из ${duels.size}   ·   На 5 баллов — ${scores.values.count { it == 5 }}")
            Text("Сначала придумай ответ вслух. Выбери близкую реплику, выдержи встречный ход и проверь, что было известно в начале.")
            val pool = duels.filter { scores.getValue(it.id) < 5 }
            Button({ open(pool.ifEmpty { duels }.random().id) }, Modifier.fillMaxWidth()) {
                Text(if (pool.isEmpty()) "Случайная сцена" else "Случайная сцена без пятёрки")
            }
        } else if (tab == 1) {
            Text("REAL LIFE · Один план и итог на сцену. Записи и рекорды остаются на устройстве, в экспорт кампании не входят.")
        } else {
            Text("Приёмы открываются после дуэли. Книжные заметки — повод для упражнения. Все диалоги вымышлены.")
            FilterChip(favorites, { favorites = !favorites }, { Text("Только избранное") })
        }
        OutlinedTextField(query, { query = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (tab == 2) "Приём, сцена или книга" else "Поиск по сценам") })
        val visible = duels.filter { d ->
            val learned = scores.getValue(d.id) >= 0
            val terms = if (tab == 2 && learned) d.signal + " " + d.explanation else ""
            (tab != 2 || learned) && (!favorites || prefs.getBoolean("star.${d.id}", false)) &&
                "${d.title} ${d.partner} ${d.goal} $terms".contains(query.trim(), true)
        }
        val books = studioSources.filter { tab == 2 && !favorites &&
            "${it.title} ${it.chapter} ${it.note}".contains(query.trim(), true) }
        if (visible.isEmpty() && books.isEmpty()) Text("Нет совпадений. Проверь поиск и фильтры.")
        visible.forEach { d ->
            key(d.id) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val best = scores.getValue(d.id)
                        Text(d.title, style = MaterialTheme.typography.titleLarge)
                        when (tab) {
                            0 -> Text(d.goal)
                            1 -> {
                                Text(d.drill)
                                val noteKey = "note.${d.id}"
                                var note by remember { mutableStateOf(prefs.getString(noteKey, "").orEmpty()) }
                                OutlinedTextField(note, {
                                    note = it.take(800)
                                    prefs.edit().putString(noteKey, note).apply()
                                }, Modifier.fillMaxWidth(), minLines = 2,
                                    label = { Text("Если… то я… Что вышло?") },
                                    supportingText = { Text("Автосохранение · ${note.length}/800") })
                                if (note.isNotEmpty()) {
                                    var confirm by remember { mutableStateOf(false) }
                                    TextButton({ confirm = true }) { Text("Стереть запись") }
                                    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
                                        title = { Text("Стереть запись?") },
                                        confirmButton = { TextButton({
                                            prefs.edit().remove(noteKey).apply()
                                            note = ""
                                            confirm = false
                                        }) { Text("Стереть") } },
                                        dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
                                }
                            }
                            else -> {
                                Text(d.signal, color = MaterialTheme.colorScheme.primary)
                                Text("«${d.opening}»")
                                Text(d.explanation)
                                val star = "star.${d.id}"
                                val marked = prefs.getBoolean(star, false)
                                TextButton({
                                    prefs.edit().putBoolean(star, !marked).apply()
                                    revision++
                                }) { Text(if (marked) "Убрать из избранного" else "В избранное") }
                            }
                        }
                        OutlinedButton({ open(d.id) }) { Text(if (best < 0) "Начать" else "Повторить · рекорд $best/5") }
                    }
                }
            }
        }
        books.forEach { book ->
            Text(book.title, style = MaterialTheme.typography.titleLarge)
            Text(book.chapter, color = MaterialTheme.colorScheme.secondary)
            Text(book.note)
            OutlinedButton({ open(book.duel) }) { Text("Попробовать сцену") }
        }
    }
}

@Composable
private fun StudioDuel(d: Duel, best: Int, memory: List<Encounter>, record: (Encounter?) -> Unit, finish: (Int) -> Unit, close: () -> Unit, diary: () -> Unit) {
    val partnerId = "studio_" + d.id
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var first by rememberSaveable { mutableIntStateOf(-1) }
    var last by rememberSaveable { mutableIntStateOf(-1) }
    var reading by rememberSaveable { mutableIntStateOf(-1) }
    var draft by rememberSaveable { mutableStateOf("") }
    var secondDraft by rememberSaveable { mutableStateOf("") }
    var firstTip by rememberSaveable { mutableStateOf("") }
    var lastTip by rememberSaveable { mutableStateOf("") }
    var firstLog by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var lastLog by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val turn = d.exchanges.getOrNull(first)
    val end = turn?.finishes?.getOrNull(last)
    val step = when {
        turn == null -> 0
        end == null -> 1
        reading < 0 -> 2
        else -> 3
    }
    fun replay(keepFirst: Boolean) {
        if (!keepFirst) { first = -1; draft = "" }
        last = -1
        reading = -1
        secondDraft = ""
        lastLog = arrayListOf()
        if (!keepFirst) firstLog = arrayListOf()
        lastTip = ""
        if (!keepFirst) firstTip = ""
        seed = Random.nextInt()
    }
    key(step, seed) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(close) { Text("‹  К списку") }
            Text(d.title, style = MaterialTheme.typography.headlineSmall)
            Text(listOf("01 / Ответ", "02 / Встречный ход", "03 / Проверка версии", "Разбор")[step],
                color = MaterialTheme.colorScheme.primary)
            Text(d.goal)
            if (step == 0 && memory.isNotEmpty()) {
                var expanded by rememberSaveable { mutableStateOf(false) }
                TextButton({ expanded = !expanded }) { Text("Память встреч · ${memory.size}") }
                if (expanded) {
                    memory.asReversed().forEach { Text(it.cue + "\nТы · " + it.answer) }
                    var confirm by remember { mutableStateOf(false) }
                    TextButton({ if (confirm) { record(null); expanded = false } else confirm = true }) {
                        Text(if (confirm) "Подтвердить очистку" else "Очистить память собеседника")
                    }
                }
            }
            Speech(d.partner, d.opening)
            if (turn != null) {
                Speech("Ты", draft.ifBlank { turn.line }, true)
                val intro = if (draft.isEmpty()) "" else remember(draft) { readSpeech(draft, d.exchanges.map { it.line }).reaction }
                Speech(d.partner, listOf(intro, turn.reply).filter { it.isNotEmpty() }.joinToString(" "))
            }
            if (end != null) {
                Speech("Ты", secondDraft.ifBlank { end.line }, true)
                Speech(d.partner, end.reaction)
            }
            val context = listOf(d.opening) + firstLog + (turn?.let { listOf(draft.ifBlank { it.line }, it.reply) }.orEmpty()) +
                lastLog + (end?.let { listOf(secondDraft.ifBlank { it.line }, it.reaction) }.orEmpty())
            if (step < 2) {
                val lines = if (step == 0) d.exchanges.map { it.line } else d.exchanges[first].finishes.map { it.line }
                fun chooseLine(index: Int, line: String) {
                    val tip = if (line.isBlank()) "" else readSpeech(line, lines).feedback
                    if (step == 0) { draft = line; firstTip = tip; first = index }
                    else { secondDraft = line; lastTip = tip; last = index }
                }
                if (step == 1 && firstTip.isNotEmpty()) Text(firstTip)
                FreeReply(true, { readSpeech(it, lines) }, { line, index -> chooseLine(index, line) },
                    scene = LanguageScene(d.partner, d.goal, context, lines).inCharacter(partnerId, memory), onModel = { turns ->
                        chooseLine(turns.last().route, turns.last().line)
                        val log = ArrayList(turns.flatMap { listOf("Игрок: " + it.line, d.partner + ": " + it.reply) })
                        val review = turns.joinToString("\n") { it.reply + "\n" + it.review }
                        if (step == 0) { firstLog = log; firstTip = review }
                        else { lastLog = log; lastTip = review }
                    }) {
                    d.order(step, seed, first).forEach { i ->
                        OutlinedButton({ chooseLine(i, "") }, Modifier.fillMaxWidth()) { Text(lines[i]) }
                    }
                }
            } else if (step == 2) {
                Text("Что точнее всего описывает первую реплику собеседника?", style = MaterialTheme.typography.titleMedium)
                fun rate(index: Int) {
                    reading = index
                    val score = d.score(first, last, index)
                    val weak = when (d.id) {
                        "bill" -> TestMove.CROWD
                        "print" -> TestMove.TIME
                        "shift", "rent", "credit" -> TestMove.TRADE
                        "queue", "call", "scope" -> TestMove.LIMIT
                        else -> TestMove.CHECK
                    }
                    val exchange = d.exchanges[first]
                    val ending = exchange.finishes[last]
                    record(if (exchange.points < ending.points)
                        Encounter(d.title, d.opening, draft.ifBlank { exchange.line }, weak, exchange.points == 2)
                    else Encounter(d.title, exchange.reply, secondDraft.ifBlank { ending.line }, weak, ending.points == 2))
                    finish(score)
                }
                FreeReply(true, { readSpeech(it, d.readings) }, { _, index -> rate(index) },
                    scene = LanguageScene("Тренер", d.goal + " Разбери первую фразу", context, d.readings)) {
                    d.order(step, seed, first).forEach { i ->
                        OutlinedButton({ rate(i) }, Modifier.fillMaxWidth()) { Text(d.readings[i]) }
                    }
                }
            } else if (turn != null && end != null) {
                Text("Итог ${d.score(first, last, reading)}/5 · рекорд $best/5", style = MaterialTheme.typography.titleLarge)
                if (firstTip.isNotBlank()) Text(firstTip + "\nБлижайшая реплика · " + turn.line)
                Text("Первый ответ · ${turn.points}/2\n${turn.effect}")
                if (lastTip.isNotBlank()) Text(lastTip + "\nБлижайшая реплика · " + end.line)
                Text("Встречный ход · ${end.points}/2\n${end.lesson}")
                if (reading != 0) Text("Твоя версия — ${d.readings[reading]}")
                Text("Разбор · ${if (reading == 0) 1 else 0}/1\n${d.signal}", style = MaterialTheme.typography.titleMedium)
                Text(d.explanation)
                val other = turn.finishes.filterIndexed { index, _ -> index != last }.maxBy { it.points }
                Speech("Другой ход · ${other.points}/2", other.line, true)
                Speech(d.partner, other.reaction)
                Text(other.lesson)
                Text(d.drill, color = MaterialTheme.colorScheme.secondary)
                Button({ replay(true) }, Modifier.fillMaxWidth()) { Text("Переиграть второй ход") }
                OutlinedButton({ replay(false) }, Modifier.fillMaxWidth()) { Text("Сменить первый ответ") }
                OutlinedButton(diary, Modifier.fillMaxWidth()) { Text("Записать план в дневник") }
                TextButton(close) { Text("К списку") }
            }
        }
    }
}
