package com.chutzpah.trainer.engine

// Keep IDs, scores, authored transitions and unlock rules stable, including on old saves.
internal fun Scenario.present(node: String, choice: Choice): Choice {
    if (choice.kind == "premature") phaseReplies["$id/$node"]?.let { return choice.copy(text = it) }
    if (scoring == null) groupReplies["$id/${choice.id}"]?.let { return choice.copy(text = it) }
    val line = pressureLines[id] ?: return choice
    val text = when (choice.id) {
        "rash", "ignore" -> line.first
        "ignore_twist" -> line.reply
        "reconsider_keep" -> "Всё же так. ${line.reply}"
        "jump_keep", "misread_keep" -> line.first ?: nodes["start"]?.choices?.find { it.id == "rash" }?.text
        "confirm_overclaim" -> "В следующий раз с этим человеком буду сразу исходить из той же причины."
        "confirm_facts" -> "Отмечу, что изменило мой ответ, и что ещё стоит проверить."
        "confirm_uncertain" -> "Решение есть. Причину поступка оставлю открытой."
        "jump_repair" -> nodes["start"]?.choices?.find { it.id == "ask" }?.let { "Стоп, я поторопился. ${it.text}" }
        "misread_repair" -> nodes["evidence"]?.choices?.find { it.id == "apply" }?.text
        else -> null
    }
    return if (text == null || node !in nodes) choice else choice.copy(text = text)
}

data class TurningPoint(val before: Attempt, val chosen: Choice, val spoken: String) {
    val needsWork get() = chosen.kind in setOf("premature", "maintain", "overclaim")
}

// Reconstruct prefixes through the engine so boss scores, group beats and conditional facts survive.
fun DialogueEngine.turns(attempt: Attempt): List<TurningPoint> = buildList {
    var cursor = start(attempt.seed, attempt.recalled)
    for (event in attempt.history) {
        val id = event.choiceId ?: continue
        while (node(cursor).next != null) cursor = advance(cursor)
        require(event.node == cursor.nodeId)
        val choice = choices(cursor).single { it.id == id }
        if (choice.decision) add(TurningPoint(cursor, choice, event.line))
        cursor = choose(cursor, id)
    }
}

data class Trial(val after: Attempt, val responses: List<Transcript>, val discovered: List<String>)

fun DialogueEngine.tryChoice(before: Attempt, id: String): Trial {
    var after = choose(before, id)
    while (!after.finished) {
        val n = node(after)
        after = when {
            n.next != null -> advance(after)
            n.choices.size == 1 && !n.choices.single().decision -> choose(after, n.choices.single().id)
            else -> break
        }
    }
    return Trial(after, after.history.drop(before.history.size).filter { it.choiceId == null },
        (after.facts - before.facts).mapNotNull { graph.facts[it] })
}

fun DialogueEngine.explain(before: Attempt, choice: Choice): String {
    val detail = pressureLines[graph.id]
    if (detail != null && before.nodeId in setOf("challenge", "reconsider")) {
        return if (choice.kind == "exit") "Ты не взял новое обязательство. Что потребуется узнать перед возвращением?"
        else if (choice.kind in setOf("resolve", "recover")) "Риск, который удалось обойти. ${detail.cost}"
        else detail.cost
    }
    val check = node(before).choices.firstOrNull { it.kind in setOf("verify", "apply", "recover", "resolve") }
    return when (choice.kind) {
        "premature", "maintain" -> if (check != null) "Сравни с другим ходом «${check.text}». Какое обязательство или допущение меняется?"
            else "Назови допущение, на которое опирается твой ответ. Как его проверить?"
        "overclaim" -> "Можно подтвердить событие. Для вывода о постоянном мотиве нужны другие случаи. Придумай второе объяснение."
        "verify" -> "Сравни доступные сведения до вопроса и после. Что конкретно изменило бы твоё решение?"
        "recover" -> "Ты изменил ответ после уточнения. Какой вопрос помог бы узнать это на ход раньше?"
        "pause" -> "Пауза даёт время. Назови, что проверишь и когда вернёшься с ответом."
        "exit" -> "Разговор остановлен. Что сохранил отказ и какой вариант теперь упущен?"
        "reflect" -> "Отдели то, что можно процитировать, от своей версии причин."
        "apply", "resolve" -> "Назови условие, при котором этот ход перестанет работать. Как тогда изменится твоя реплика?"
        else -> "Сравни реакции участников. Кто ответил за себя, а за кого вывод сделали другие?"
    }
}
