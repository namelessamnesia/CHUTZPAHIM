package com.chutzpah.trainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.*
import com.chutzpah.trainer.engine.*
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun StudioList(catalog: Catalog, game: GameProgress, open: (String) -> Unit, mission: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("Verbal Studio", style = MaterialTheme.typography.headlineMedium)
            Text("Выбери ответ, сформулируй свой и сравни с критериями. Свободный текст оцениваешь только ты.")
            CategoryMenu("Категория", filter, catalog.studioPack.cases.map { it.category }.distinct()) { filter = it }
        }
        items(catalog.studioPack.cases.filter { filter.isEmpty() || it.category == filter }, key = { it.id }) { case ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(case.category, style = MaterialTheme.typography.labelMedium)
                    Text(case.title, style = MaterialTheme.typography.titleLarge)
                    game.studioStats[case.id]?.let { Text("Подходов: " + it.completed + " · лучший ответ: " + it.bestPercent + "%") }
                    if (case.available(game.completedIds)) Button({ open(case.id) }) {
                        Text(when (game.studioRuns[case.id]?.finished) { true -> "Разбор / повторить"; false -> "Продолжить"; null -> "Начать" })
                    } else {
                        Text("После " + case.unlock + " · " + catalog.mission(case.unlock)?.title.orEmpty())
                        TextButton({ mission(case.unlock) }) { Text("К миссии") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryMenu(label: String, selected: String, categories: List<String>, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ expanded = true }) { Text(label + ": " + selected.ifEmpty { "Все" }) }
        DropdownMenu(expanded, { expanded = false }) {
            (listOf("") + categories).forEach { name ->
                DropdownMenuItem(text = { Text(name.ifEmpty { "Все" }) }, onClick = { change(name); expanded = false })
            }
        }
    }
}

@Composable
private fun NoteField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true) {
    OutlinedTextField(value, { if (it.length <= NOTE_LIMIT) onChange(it) }, Modifier.fillMaxWidth(),
        enabled = enabled, label = { Text(label) }, minLines = 2, maxLines = 5,
        supportingText = { Text(value.length.toString() + "/" + NOTE_LIMIT) })
}

@Composable
fun StudioScreen(case: StudioCase, game: GameProgress, store: ProgressStore, canSave: Boolean) {
    val run = game.studioRuns[case.id]
    var draft by rememberSaveable(case.id, run?.seed, run?.choice, run?.draft) { mutableStateOf(run?.draft.orEmpty()) }
    var checks by rememberSaveable(case.id, run?.seed, run?.choice, run?.checked) {
        mutableStateOf(ArrayList(run?.checked.orEmpty()))
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun save(action: suspend () -> Unit) {
        if (!canSave || busy) return
        busy = true
        scope.launch {
            try { action(); error = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true }
            finally { busy = false }
        }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text(case.title, style = MaterialTheme.typography.headlineMedium)
            Text(case.context)
            Text(case.prompt, style = MaterialTheme.typography.titleMedium)
            if (error) Text("Не удалось сохранить. Повторите попытку.", color = MaterialTheme.colorScheme.error)
        }
        if (run == null) item {
            Button({ save { store.startStudio(case, null) } }, enabled = canSave && !busy) { Text("Начать упражнение") }
        } else if (run.choice == null) {
            item {
                NoteField(draft, { draft = it }, "Свой вариант (необязательно)", !busy && canSave)
                OutlinedButton({ save { store.updateStudio(case, run, run.copy(draft = draft)) } },
                    enabled = canSave && !busy && draft != run.draft) { Text("Сохранить черновик") }
            }
            items(run.options(case), key = { it.id }) { option ->
                OutlinedButton({ save { store.updateStudio(case, run, run.select(case, option.id, draft)) } },
                    Modifier.fillMaxWidth(), enabled = canSave && !busy) { Text(option.text) }
            }
        } else {
            val chosen = case.options.single { it.id == run.choice }
            item {
                Text("Твой выбор: " + chosen.text, style = MaterialTheme.typography.titleMedium)
                Text(chosen.explanation)
                Text("Оценка выбранной реплики: " + run.percent(case) + "%")
                Text("Другие варианты", style = MaterialTheme.typography.titleMedium)
            }
            items(case.options.filter { it.id != run.choice }, key = { it.id }) { option ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text(option.text); Text(option.explanation) } }
            }
            item {
                Text("Один возможный вариант", style = MaterialTheme.typography.titleMedium)
                Text(case.example)
                if (run.finished) {
                    if (run.draft.isNotBlank()) { Text("Твоя формулировка", style = MaterialTheme.typography.titleMedium); SelectionContainer { Text(run.draft) } }
                    Text("Самопроверка: " + run.checked.size + "/" + case.criteria.size + " · не влияет на баллы")
                    case.criteria.forEachIndexed { i, label -> Text((if (i in run.checked) "✓ " else "— ") + label) }
                    Button({ save { store.startStudio(case, run) } }, enabled = canSave && !busy) { Text("Повторить") }
                } else {
                    NoteField(draft, { draft = it }, "Своя формулировка после разбора", !busy && canSave)
                    Text("Отметь только то, что действительно получилось.")
                    case.criteria.forEachIndexed { i, label ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(i in checks, { checked ->
                                checks = ArrayList(if (checked) checks + i else checks - i)
                            }, enabled = !busy && canSave)
                            Text(label)
                        }
                    }
                    OutlinedButton({ save { store.updateStudio(case, run, run.copy(draft = draft, checked = checks.toSet())) } },
                        enabled = canSave && !busy && (draft != run.draft || checks.toSet() != run.checked)) { Text("Сохранить черновик") }
                    Button({ save { store.updateStudio(case, run, run.finish(case, draft, checks.toSet())) } },
                        enabled = canSave && !busy, modifier = Modifier.fillMaxWidth()) { Text("Завершить") }
                }
            }
        }
    }
}

private fun LifeStatus.label(): String = when(this) {
    LifeStatus.PLANNED -> "Запланировано"
    LifeStatus.DONE -> "Выполнено"
    LifeStatus.SKIPPED -> "Пропущено"
}

@Composable
fun LifeList(catalog: Catalog, game: GameProgress, canSave: Boolean, open: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("Real Life", style = MaterialTheme.typography.headlineMedium)
            Text("Личные добровольные задания. Никаких штрафов или XP. Дневник хранится на устройстве и входит в экспорт прогресса.")
            Text("Записей: " + game.lifeEntries.size + "/" + DIARY_LIMIT)
            Button({ open("new") }, enabled = canSave && game.lifeEntries.size < DIARY_LIMIT) { Text("Новый план") }
            CategoryMenu("Статус", filter, LifeStatus.entries.map { it.label() }) { filter = it }
        }
        items(game.lifeEntries.filter { filter.isEmpty() || it.status.label() == filter }.sortedByDescending { it.updatedAt }, key = { it.id }) { entry ->
            Card(onClick = { open(entry.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(catalog.studioPack.life.first { it.id == entry.templateId }.title, style = MaterialTheme.typography.labelMedium)
                    Text(entry.goal, style = MaterialTheme.typography.titleMedium)
                    Text(entry.status.label() + " · " + DateFormat.getDateInstance().format(Date(entry.updatedAt)))
                    Text("Если " + entry.trigger + ", то " + entry.action)
                }
            }
        }
    }
}

@Composable
fun LifeEditor(catalog: Catalog, original: LifeEntry?, store: ProgressStore, canSave: Boolean, close: () -> Unit) {
    val templates = catalog.studioPack.life
    var templateId by rememberSaveable { mutableStateOf(original?.templateId ?: templates.first().id) }
    var goal by rememberSaveable { mutableStateOf(original?.goal.orEmpty()) }
    var trigger by rememberSaveable { mutableStateOf(original?.trigger.orEmpty()) }
    var action by rememberSaveable { mutableStateOf(original?.action.orEmpty()) }
    var obstacle by rememberSaveable { mutableStateOf(original?.obstacle.orEmpty()) }
    var response by rememberSaveable { mutableStateOf(original?.response.orEmpty()) }
    var reflection by rememberSaveable { mutableStateOf(original?.reflection.orEmpty()) }
    var statusName by rememberSaveable { mutableStateOf((original?.status ?: LifeStatus.PLANNED).name) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val template = templates.first { it.id == templateId }
    val status = LifeStatus.valueOf(statusName)
    fun save(operation: suspend () -> Unit) {
        if (busy || !canSave) return
        busy = true
        scope.launch {
            try { operation(); close() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true }
            finally { busy = false }
        }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text(if (original == null) "Новый план" else "Запись дневника", style = MaterialTheme.typography.headlineMedium)
            CategoryMenu("Тип", template.title, templates.map { it.title }) { title ->
                if (title.isNotEmpty()) templateId = templates.first { it.title == title }.id
            }
            Text(template.description)
            Text("Пример: " + template.example, style = MaterialTheme.typography.bodySmall)
            if (error) Text("Не удалось сохранить. Черновик остался на экране.", color = MaterialTheme.colorScheme.error)
            NoteField(goal, { goal = it }, "Моя цель", !busy)
            NoteField(trigger, { trigger = it }, "Если… (ситуация)", !busy)
            NoteField(action, { action = it }, "То… (моё действие)", !busy)
            NoteField(obstacle, { obstacle = it }, "Возможное препятствие (необязательно)", !busy)
            NoteField(response, { response = it }, "Запасной вариант", !busy)
            Text("Статус", style = MaterialTheme.typography.titleMedium)
            LifeStatus.entries.forEach { value ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(status == value, { statusName = value.name }, enabled = !busy)
                    Text(value.label())
                }
            }
            NoteField(reflection, { reflection = it }, "Что произошло / что изменить", !busy)
            if (obstacle.isBlank() != response.isBlank()) Text("Укажи оба поля запасного варианта или оставь оба пустыми.")
            Button({
                val now = maxOf(System.currentTimeMillis(), original?.updatedAt ?: 0)
                val next = LifeEntry(original?.id ?: java.util.UUID.randomUUID().toString(), templateId,
                    original?.createdAt ?: now, now, goal.trim(), trigger.trim(), action.trim(),
                    obstacle.trim(), response.trim(), status, reflection.trim())
                save { store.saveLife(catalog.studioPack, original, next) }
            }, enabled = canSave && !busy && goal.isNotBlank() && trigger.isNotBlank() && action.isNotBlank() &&
                obstacle.isBlank() == response.isBlank(), modifier = Modifier.fillMaxWidth()) { Text("Сохранить запись") }
            if (original != null) TextButton({ confirmDelete = true }, enabled = canSave && !busy) { Text("Удалить запись") }
        }
    }
    if (confirmDelete && original != null) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text("Удалить запись?") }, text = { Text("Это действие нельзя отменить.") },
        confirmButton = { TextButton({ confirmDelete = false; save { store.removeLife(original) } }) { Text("Удалить") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена") } })
}

@Composable
fun ArchiveList(catalog: Catalog, game: GameProgress, open: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    val cards = catalog.archive.search(query, category.takeIf { it.isNotEmpty() }, if (favorites) game.archiveFavorites else null)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text("The Archive", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(query, { query = it.take(150) }, Modifier.fillMaxWidth(), label = { Text("Поиск понятия, имени или темы") }, singleLine = true)
            CategoryMenu("Раздел", category, catalog.archive.cards.map { it.category }.distinct()) { category = it }
            FilterChip(favorites, { favorites = !favorites }, label = { Text("Избранное · " + game.archiveFavorites.size) })
            if (cards.isEmpty()) Text("Ничего не найдено")
        }
        items(cards, key = { it.id }) { card ->
            Card(onClick = { open(card.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(card.category, style = MaterialTheme.typography.labelMedium)
                    Text((if (card.id in game.archiveFavorites) "★ " else "") + card.title, style = MaterialTheme.typography.titleLarge)
                    Text(card.summary)
                }
            }
        }
    }
}
@Composable
fun ArchiveDetail(catalog: Catalog, card: ArchiveCard, game: GameProgress, canSave: Boolean, toggle: () -> Unit, mission: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Text(card.title, style = MaterialTheme.typography.headlineMedium)
            OutlinedButton(toggle, enabled = canSave) { Text(if (card.id in game.archiveFavorites) "Убрать из избранного" else "В избранное") }
            Text(card.summary)
            Text("Как применить", style = MaterialTheme.typography.titleLarge)
            Text(card.application)
            Text("Ограничения", style = MaterialTheme.typography.titleLarge)
            Text(card.limitations)
            Text("Источники", style = MaterialTheme.typography.titleLarge)
        }
        items(card.citations) { citation ->
            val src = catalog.archive.sources.single { it.id == citation.sourceId }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(src.type, style = MaterialTheme.typography.labelMedium)
                    Text(src.authors + " (" + src.year + ")")
                    Text(src.title, style = MaterialTheme.typography.titleMedium)
                    Text(src.publication)
                    Text(citation.locator)
                    src.url?.let { SelectionContainer { Text(it, color = MaterialTheme.colorScheme.primary) } }
                }
            }
        }
        if (card.missionIds.isNotEmpty()) item { Text("Связанные упражнения", style = MaterialTheme.typography.titleLarge) }
        items(card.missionIds) { id ->
            TextButton({ mission(id) }) { Text(id + " · " + catalog.mission(id)?.title.orEmpty()) }
        }
    }
}
