package com.chutzpah.trainer.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.LocalModel
import com.chutzpah.trainer.engine.*
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
internal fun ModelSettings() {
    val c = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf(LocalModel.installed(c)) }
    var active by remember { mutableStateOf(LocalModel.enabled(c)) }
    fun runTask(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = ""
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: LinkageError) { status = "Телефон не поддерживает эту сборку LiteRT." }
            catch (_: Exception) { status = if (installed) "Модель не смогла выполнить проверку. Повтори после освобождения памяти." else "Проверь файл Qwen3_1.7B.litertlm и свободное место. Импорт принимает только проверенную версию." }
            finally {
                installed = LocalModel.installed(c)
                active = LocalModel.enabled(c)
                busy = false
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runTask { LocalModel.install(c, uri) }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Диалоги с Qwen3 · 1,7B", style = MaterialTheme.typography.titleLarge)
            Text("Реплики обрабатываются на телефоне. Модель может ошибаться. Длинные разговоры передаются с кратким пересказом начала.")
            if (busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Подожди, пока завершится операция…")
            } else if (!installed) {
                Text("Скачай модель в браузере и выбери её здесь. Файл занимает 1,75 ГБ, для импорта нужна ещё одна копия. На слабых устройствах возможны долгие ответы и нехватка памяти.")
                Button({
                    try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LocalModel.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (_: Exception) { status = LocalModel.url }
                }) { Text("1 · Открыть загрузку модели") }
                OutlinedButton({ picker.launch(arrayOf("*/*")) }) { Text("2 · Выбрать файл и проверить") }
            } else {
                Text(if (active) "Модель включена" else "Файл установлен · модель выключена")
                Switch(active, { value -> runTask {
                    LocalModel.toggle(c, value)
                    if (!value) LocalModel.release(c, false)
                } })
                if (active) OutlinedButton({ runTask {
                    val probe = LanguageScene("Коллега", "Просишь взять дополнительную смену.",
                        listOf("Коллега: Выйдешь в субботу?"), listOf("Да, выйду", "Нет, я занят"))
                    val result = LocalModel.respond(c, probe, emptyList(), "В субботу никак, у меня свои планы.")
                    status = (if (result.route == 1) "Проверка пройдена. Модель распознала отказ." else
                        "Модель работает, но не распознала тестовый отказ.") + "\n" + result.reply + "\n" + result.review
                } }) { Text("Проверить модель на примере") }
                var confirm by remember { mutableStateOf(false) }
                TextButton({ confirm = true }) { Text("Удалить модель с устройства") }
                if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Удалить файл модели из приложения?") },
                    confirmButton = { TextButton({ confirm = false; runTask { LocalModel.release(c, true) } }) { Text("Удалить") } },
                    dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
            }
            if (status.isNotBlank()) Text(status)
        }
    }
}

@Composable
internal fun ModelChat(scene: LanguageScene, enabled: Boolean, commit: (List<ModelTurn>) -> Unit) {
    val c = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var saved by rememberSaveable { mutableStateOf("[]") }
    val log = remember(saved) { Json.decodeFromString<List<ModelTurn>>(saved) }
    var draft by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(false) }
    Text("Qwen3 · ${scene.role}", style = MaterialTheme.typography.titleMedium)
    if (log.size > 1) {
        TextButton({ open = !open }) { Text(if (open) "Свернуть" else "Предыдущие реплики · ${log.size-1}") }
        if (open) log.dropLast(1).forEach { Text("Ты · ${it.line}\n${scene.role} · ${it.reply}") }
    }
    log.lastOrNull()?.let { turn ->
        Text("Ты · ${turn.line}")
        Text("${scene.role} · ${turn.reply}", style = MaterialTheme.typography.titleLarge)
        var review by rememberSaveable(log.size) { mutableStateOf(false) }
        TextButton({ review = !review }) { Text(if (review) "Скрыть разбор" else "Разобрать фразу с тренером") }
        if (review) Text(turn.review)
        if (turn.route >= 0) {
            Text("Ход в сценарии · ${scene.options[turn.route]}")
            Button({ commit(log) }, enabled = enabled && !busy) { Text("Засчитать ход и продолжить сцену") }
        } else Text("Уточни свой ответ. Очки пока не изменились.")
        TextButton({ saved = Json.encodeToString(log.dropLast(1)); draft = turn.line }, enabled = !busy) { Text("Переформулировать") }
    }
    if (log.size < 12) {
        OutlinedTextField(draft, { draft = it.take(320) }, Modifier.fillMaxWidth(), enabled = enabled && !busy,
            label = { Text(if (log.isEmpty()) "Ответить персонажу" else "Продолжить разговор") }, maxLines = 5)
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Модель готовит ответ на телефоне…")
        } else Button({
            busy = true
            error = ""
            scope.launch {
                try {
                    val result = LocalModel.respond(c, scene, log, draft.trim())
                    saved = Json.encodeToString(log + result)
                    draft = ""
                } catch (e: CancellationException) { throw e }
                catch (_: LinkageError) { error = "Устройство не поддерживает эту сборку модели." }
                catch (_: Exception) { error = "Не удалось получить полный ответ модели. Повтори или переключись на обычный ввод. Ход не потрачен." }
                finally { busy = false }
            }
        }, enabled = enabled && draft.isNotBlank()) { Text("Отправить · ${log.size+1}/12") }
    } else Text("Лимит обсуждения этого хода. Засчитай ответ или переформулируй последнюю фразу.")
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
}
