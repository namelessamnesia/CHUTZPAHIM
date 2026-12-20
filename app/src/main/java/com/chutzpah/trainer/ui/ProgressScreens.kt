package com.chutzpah.trainer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.*
import com.chutzpah.trainer.engine.*
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun dateLabel(time: Long?) = time?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) } ?: "Дата не сохранена"
private fun endingLabel(ending: String) = when (ending) {
    "resolved" -> "Решение найдено"
    "partial" -> "Частичное решение"
    "qualified_exit" -> "Выход из ситуации"
    "review" -> "Разбор"
    else -> "Нужен повтор"
}

@Composable
fun ProfileScreen(catalog: Catalog, game: GameProgress, settings: PlayerProgress, navigate: (String) -> Unit) {
    val profile = remember(game, catalog) { TrainingProfile(game, catalog) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            Text("Профиль", style = MaterialTheme.typography.headlineMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Уровень ${profile.level} / 40 · ${profile.rank}", style = MaterialTheme.typography.titleLarge)
                    Text("${profile.xp} XP")
                    LinearProgressIndicator(progress = { if (profile.level == 40) 1f else (profile.xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL }, modifier = Modifier.fillMaxWidth())
                    if (profile.level < 40) Text("До следующего уровня: ${XP_PER_LEVEL - profile.xp % XP_PER_LEVEL} XP")
                    Text("Пройдено: ${profile.completedCount} / ${catalog.playableCount}")
                    Text("Завершённых попыток: ${profile.reviewedCount} · в работе: ${game.attempts.values.count { !it.finished }}")
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ navigate("review") }, Modifier.weight(1f)) { Text("Повторение") }
                OutlinedButton({ navigate("history") }, Modifier.weight(1f)) { Text("Журнал") }
            }
            OutlinedButton({ navigate("favorites") }, Modifier.fillMaxWidth()) { Text("Избранное · ${game.favoriteMissionIds.size}") }
            catalog.mission(settings.bookmarkedMissionId)?.let { mission ->
                TextButton({ navigate("mission/${mission.id}") }) { Text("Закладка: ${mission.title}") }
            }
        }
        item {
            Text("Дополнительные режимы", style = MaterialTheme.typography.titleLarge)
            Text("ARENA: ${game.arenaStats.completedSeries} серий")
            Text("UNMASK: ${catalog.modeCases.count { it.mode == UNMASK && it.id in game.modeStats }} дел")
            Text("THE OTHER SIDE: ${catalog.modeCases.count { it.mode == OTHER_SIDE && it.id in game.modeStats }} заданий")
            Text("NEUROLAB: ${game.neuroStats.keys.map { it.substringBefore('/') }.distinct().size}/12 упражнений · ${game.neuroStats.values.sumOf { it.completed }} подходов")
            TextButton({ navigate("neuro") }) { Text("Открыть NeuroLab") }
            TextButton({ navigate("modes") }) { Text("Открыть режимы") }
        }
        item {
            Text("14 навыков", style = MaterialTheme.typography.titleLarge)
            Text("Игровая оценка по последним результатам миссий с соответствующими авторскими тегами. Не психологическая диагностика.")
        }
        items(profile.skills, key = { it.label }) { skill ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(skill.label, style = MaterialTheme.typography.titleMedium)
                val tag = skillLabels.entries.single { it.value == skill.label }.key
                var practice by rememberSaveable { mutableStateOf(false) }
                TextButton({ practice = !practice }) { Text(if (practice) "Свернуть" else "Проверить себя") }
                if (practice) {
                    TransferCard(tag)
                    val next = catalog.missions.filter { tag in it.skills && it.available(game.completedIds) }
                        .minByOrNull { game.practice[it.id]?.latest?.percent ?: -1 }
                    if (next != null) OutlinedButton({ navigate("play/${next.id}") }) { Text(next.title) }
                }
                if (skill.percent == null) Text("Недостаточно данных", color = MaterialTheme.colorScheme.secondary)
                else {
                    LinearProgressIndicator(progress = { skill.percent / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("${skill.percent}/100 · ${skill.observedMissions} тренировок")
                }
            }
        }
        item {
            Text("По категориям", style = MaterialTheme.typography.titleLarge)
            val categories = linkedMapOf("main" to "Основные", "alternate" to "Альтернативные", "boss" to "Боссы",
                "bonus" to "Бонусные", "expansion" to "Дополнительные", "social" to "Социальные")
            categories.forEach { (key, title) ->
                val missions = catalog.missions.filter { it.playable && it.category == key }
                Text("$title: ${missions.count { it.id in game.completedIds }} / ${missions.size}")
            }
        }
    }
}

@Composable
fun HistoryScreen(catalog: Catalog, game: GameProgress, open: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<Int?>(null) }
    val entries = remember(game.trainingHistory, search) {
        game.trainingHistory.asReversed().withIndex().filter { (_, result) ->
            result.missionId.contains(search, true) || catalog.mission(result.missionId)?.title?.contains(search, true) == true
        }
    }
    Column {
        Text("Журнал решений", style = MaterialTheme.typography.headlineMedium)
        Text("Последние $HISTORY_LIMIT прохождений; прежние сохранения без даты отмечены отдельно.")
        OutlinedTextField(search, { search = it; expanded = null }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Поиск по миссиям") })
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            if (entries.isEmpty()) item { Text("Нет записей по этому запросу.") }
            items(entries, key = { it.index }) { (index, result) ->
                Card(onClick = { expanded = if (expanded == index) null else index }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(catalog.mission(result.missionId)?.title ?: result.missionId, style = MaterialTheme.typography.titleMedium)
                        Text("${dateLabel(result.finishedAt)} · ${endingLabel(result.ending)}")
                        Text(result.percent?.let { "Оценка: $it%" } ?: "Без числовой оценки")
                        if (expanded == index) {
                            result.criteria.forEach { (key, score) -> Text("${criterionLabels[key] ?: key}: $score%") }
                            result.decisions.forEachIndexed { i, decision -> Text("${i + 1}. $decision") }
                            result.consequence?.let { Text(it) }
                            TextButton({ open(result.missionId) }) { Text("К тренировке") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewScreen(catalog: Catalog, game: GameProgress, open: (String) -> Unit) {
    val now = System.currentTimeMillis()
    val profile = remember(catalog, game) { TrainingProfile(game, catalog) }
    val due = profile.recommendations(now)
    val scheduled = catalog.missions.filter {
        it.available(game.completedIds) && game.attempts[it.id]?.finished != false &&
            (game.practice[it.id]?.reviewDueAt ?: Long.MIN_VALUE) > now
    }.sortedBy { game.practice[it.id]?.reviewDueAt }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            Text("Повторение", style = MaterialTheme.typography.headlineMedium)
            Text("1, 3, 7, 14 и 30 дней между успешными повторениями. После сложного результата — один день. Пропуски не штрафуются.")
            Text("Готовы к повторению: ${due.size}", style = MaterialTheme.typography.titleMedium)
            if (due.isEmpty()) Text("Пока нет рекомендаций. Можно повторить любую доступную тренировку из кампании.")
        }
        items(due, key = { it.id }) { mission ->
            ReviewCard(mission, game.practice.getValue(mission.id)) { open(mission.id) }
        }
        if (scheduled.isNotEmpty()) item { Text("Запланировано", style = MaterialTheme.typography.titleLarge) }
        items(scheduled, key = { it.id }) { mission ->
            ReviewCard(mission, game.practice.getValue(mission.id)) { open(mission.id) }
        }
    }
}

@Composable
private fun ReviewCard(mission: Mission, practice: MissionPractice, open: () -> Unit) {
    Card(onClick = open, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(mission.title, style = MaterialTheme.typography.titleMedium)
            Text(practice.latest.percent?.let { "Последняя оценка: $it%" } ?: endingLabel(practice.latest.ending))
            Text(practice.reviewDueAt?.let { "Повтор: ${dateLabel(it)}" } ?: "Рекомендуется повторить")
        }
    }
}

@Composable
fun FavoritesScreen(catalog: Catalog, game: GameProgress, open: (String) -> Unit) {
    val favorites = catalog.missions.filter { it.id in game.favoriteMissionIds }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Избранное", style = MaterialTheme.typography.headlineMedium)
            if (favorites.isEmpty()) Text("Добавляйте миссии в избранное на их экране.")
        }
        items(favorites, key = { it.id }) { mission ->
            Card(onClick = { open(mission.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(mission.title, style = MaterialTheme.typography.titleMedium)
                    Text(mission.id)
                }
            }
        }
    }
}

@Composable
fun BackupControls(store: ProgressStore, catalog: Catalog, loadScenario: suspend (Mission) -> Scenario, canSave: Boolean) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ProgressBackup?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    val snapshot = store.snapshot()
                    withContext(Dispatchers.IO) {
                        val bytes = ProgressBackupCodec.encode(snapshot)
                        requireNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                    }
                    status = "Резервная копия сохранена."
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { status = "Не удалось записать резервную копию." }
                finally { busy = false }
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    pending = withContext(Dispatchers.IO) {
                        val backup = requireNotNull(resolver.openInputStream(uri)).use(ProgressBackupCodec::decode)
                        ProgressBackupCodec.validate(backup, catalog, loadScenario)
                        backup
                    }
                    status = null
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { status = "Файл повреждён, несовместим или содержит неверное состояние. Сохранения не изменены." }
                finally { busy = false }
            }
        }
    }
    Text("Резервная копия", style = MaterialTheme.typography.titleLarge)
    Text("Файл JSON содержит личный игровой прогресс и настройки. Храните его в удобном вам месте.")
    OutlinedButton({ export.launch("CHUTZPAH-progress.json") }, enabled = canSave && !busy && pending == null, modifier = Modifier.fillMaxWidth()) { Text("Экспортировать") }
    OutlinedButton({ import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, enabled = canSave && !busy && pending == null, modifier = Modifier.fillMaxWidth()) { Text("Импортировать") }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    status?.let { Text(it) }
    pending?.let { backup ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Заменить сохранения?") },
            text = { Text("В копии ${backup.game.completedIds.size} пройденных миссий. Восстановление заменит текущий прогресс, историю и настройки. Сначала экспортируйте текущую копию, если хотите её сохранить.") },
            dismissButton = { TextButton({ pending = null }) { Text("Отмена") } },
            confirmButton = {
                Button({
                    pending = null
                    busy = true
                    scope.launch {
                        try {
                            store.replace(backup)
                            store.migrateTraining { id -> catalog.mission(id)?.takeIf { it.playable }?.let { DialogueEngine(loadScenario(it)) } }
                            status = "Прогресс восстановлен."
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { status = "Не удалось завершить восстановление." }
                        finally { busy = false }
                    }
                }) { Text("Заменить") }
            })
    }
}
