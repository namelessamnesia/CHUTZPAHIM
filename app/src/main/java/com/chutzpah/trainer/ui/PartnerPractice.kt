package com.chutzpah.trainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.engine.*
import kotlin.random.Random

@Composable
internal fun PartnerPractice(id: String, name: String, memory: List<Encounter>, enabled: Boolean,
                            record: (Encounter?) -> Unit) {
    val voice = voices[id] ?: return
    var show by rememberSaveable(id) { mutableStateOf(false) }
    var confirm by rememberSaveable(id) { mutableStateOf(false) }
    var round by rememberSaveable(id) { mutableIntStateOf(0) }
    var result by rememberSaveable(id) { mutableStateOf("") }
    var review by rememberSaveable(id) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().imePadding().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Личный спарринг", style = MaterialTheme.typography.titleLarge)
        Text(voice.style)
        if (result.isEmpty()) key(round) {
            val move = memory.nextMove(id)
            val cue = voice.opening + "\n" + move.line
            val options = remember(move, round) { listOf(move.answer, move.fail).shuffled(Random(id.hashCode() xor round)) }
            memory.lastOrNull()?.let { Text("В прошлый раз ты ответил «${it.answer}»", style = MaterialTheme.typography.bodySmall) }
            Text("«$cue»", style = MaterialTheme.typography.titleMedium)
            fun finish(line: String, index: Int, analysis: String) {
                if (result.isNotEmpty() || !enabled) return
                val ok = options[index] == move.answer
                record(Encounter("Спарринг", cue, line, move, ok))
                result = "Ты · $line\n\n$name · " + (if (analysis.isNotBlank()) analysis.substringBefore("\n") else if (ok) "Хорошо, давай уточним условия." else voice.push)
                review = listOf(if (ok) "Устоял" else "Стоит повторить", voice.tactic,
                    move.skill + " · " + move.why, "Вариант · " + move.answer, analysis.substringAfter("\n", "")).filter { it.isNotBlank() }.joinToString("\n\n")
            }
            FreeReply(enabled, { readSpeech(it, options) }, { line, i -> finish(line, i, "") },
                scene = LanguageScene(name, cue, emptyList(), options).inCharacter(id, memory),
                onModel = { turns -> finish(turns.last().line, turns.last().route,
                    turns.last().reply + "\n" + turns.last().review) }) {
                options.forEachIndexed { i, option ->
                    OutlinedButton({ finish(option, i, "") }, Modifier.fillMaxWidth(), enabled = enabled) { Text(option) }
                }
            }
        } else {
            Text(result)
            Text(review)
            Button({ result = ""; round++ }, enabled = enabled) { Text("Следующая проверка") }
        }
        TextButton({ show = !show }) { Text(if (show) "Скрыть память" else "Что помнит $name · ${memory.size}/12") }
        if (show) {
            Text("Приём · ${voice.tactic}")
            Text("Для повторения · ${memory.nextMove(id).skill}")
            Text("В резервную копию входят последние 12 записей. Для диалога модель получает три недавних фрагмента. Очистка не меняет журнал и баллы.")
            memory.asReversed().forEach {
                HorizontalDivider()
                Text(it.source + " · " + it.move.skill + when (it.passed) { true -> " · получилось"; false -> " · повторить"; null -> " · без оценки" })
                Text("«${it.cue}»\nТы · ${it.answer}")
            }
            if (memory.isNotEmpty()) TextButton({ confirm = true }, enabled = enabled) { Text("Очистить память этого героя") }
            if (confirm) AlertDialog(onDismissRequest = { confirm = false },
                title = { Text("Забыть эти встречи?") },
                confirmButton = { TextButton({ confirm = false; result = ""; round++; record(null) }) { Text("Очистить") } },
                dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
        }
    }
}
