package com.chutzpah.trainer.engine

data class Reading(val index: Int, val feedback: String, val reaction: String = "") {
    val accepted get() = index >= 0
}

private val units = Regex("[а-яa-z]+|[0-9]+")
private val filler = "я ты он мы вы мне нас вот как где тут про в по за у и или это так что бы но же на все для то а ну уже один мой есть тебе из еще ли".split(" ").toSet()
private val synonyms = listOf(
    "врем минут час долго длит продолжительн займет займут длительн",
    "срок дедлайн дат когда числ",
    "задач объем сдела делат работ требу обязан конкретн нужн",
    "провер свер уточн выясн перепровер посмотр",
    "доказательств подтвержд факт данн сведени",
    "запис журнал переписк сообщен документ",
    "источник откуда основан",
    "цен стоим деньг заплач оплат перевед сумм",
    "попроб проб тест эксперимент",
    "спрос узн поинтерес уточн",
    "верси предполож гипотез возможн вероятн",
    "расписан график",
    "перенес перенест отлож",
    "сравн сопостав",
    "част кусок половин дол",
    "одобр согла подтверд",
    "большинств остальн групп команд",
    "откаж отказ пас",
    "подожд пауз подума обдума",
    "результ итог",
    "маленьк миним небольш",
    "раздел подел распредел",
    "ошиб неверн неправ",
    "причин почему зачем",
    "точн уверен доказан однознач",
    "помог помоч выруч подсоб",
    "прим образец",
    "пункт услов правил",
    "разреш доступ прав",
    "отправ присл вышл скин",
    "быстр скор",
    "поочеред очеред",
    "метод способ подход",
    "вариант альтернатив друг",
    "начн начат старт",
    "границ лимит предел",
    "призна извин простит",
    "труд сложн тяж",
    "кажд персональн отдельн",
    "отвеч ответ",
    "брон заброни резерв",
    "бесплат даром",
    "автор подпиш подпис",
    "сократ уменьш снизи",
    "встреч собран",
    "перезвон звон набир",
    "письм письмен текст напиш",
    "плат перевод запла опла",
    "обещ договор",
    "сомнева неясн неизвестн"
).map { it.split(" ") }

private val quantities = mapOf("пять" to "5", "десять" to "10", "пятнадцать" to "15", "двадцать" to "20", "тридцать" to "30")
private fun norm(text: String) = units.findAll(text.lowercase().replace('ё','е')).joinToString(" ") {
    quantities[it.value] ?: it.value
}
private fun features(s: String) = buildSet {
    for (w in s.split(" ")) {
        if (w in filler || w.length < 3 && w.toIntOrNull() == null) continue
        add(w.take(5))
        synonyms.forEachIndexed { i, roots -> if (roots.any { w.startsWith(it) }) add("#$i") }
    }
}

private fun String.has(pattern: String) = Regex("(^| )($pattern)( |$)").containsMatchIn(this)
private fun denial(s: String) = s.has("нет|никак|отказываюсь|я пас|не (буду|хочу|могу|смогу|готов[аы]?|соглас[а-я]*|подходит|подойдут|возьму|беру|стану|получится|успею|помогу|обещаю|выйду|сделаю)")
private fun assent(s: String) = !denial(s) && s.has("да|ладно|ок|окей|конечно|согласен|согласна|без проблем|договорились|беру|берусь|сделаю|выручу|помогу|давай|хорошо|готов|записывай")
private fun question(s: String) = s.has("сколько|когда|какой|какая|какие|чем|зачем|почему|кто|откуда|что именно|что надо|что нужно|что делать|до скольки|насколько|как долго|надолго|поясни|уточни|расскажи|покажи")
private fun limited(s: String) = s.has("только|если|при условии|максимум|лишь|не больше|взамен|но|при этом|ровно|до [0-9]+|[0-9]+ минут[а-я]*")
private fun pause(s: String) = s.has("подумаю|надо подумать|нужно подумать|погоди|секунду|дай подумать|обдумаю|возьму паузу|решу позже|вернусь позже|не сейчас")

/** Compare only available utterances. Points and their ordering are never input to matching. */
fun readSpeech(raw: String, lines: List<String>, kinds: List<String?> = List(lines.size) { null }): Reading {
    val s = norm(raw)
    fun unclear(reason: String) = Reading(-1, reason)
    if (raw.length > 320 || s.length < 2 || lines.isEmpty()) return unclear("Напиши ответ до 320 знаков.")
    val exact = lines.indices.singleOrNull { lines[it] == raw } ?: lines.indices.singleOrNull { norm(lines[it]) == s }
    val no = denial(s)
    val wait = pause(s)
    val ask = question(s) || raw.contains('?')
    val yes = assent(s)
    val limit = limited(s)
    val facts = features(s)
    val numbers = s.split(" ").filter { it.all(Char::isDigit) }.toSet()
    val unsure = s.has("наверное|вроде|возможно|постараюсь|попробую|как нибудь|может быть")
    val accusation = s.has("врешь|лжешь|лжет|обманывает|виноват|специально|нарочно|манипулятор|всегда|никогда") &&
        !s.has("не|возможно|может|сомневаюсь")
    if (exact == null && s.has("не знаю|без понятия|не уверен|не уверена") && facts.size <= 3)
        return unclear("Что именно пока неизвестно? Спроси об этом собеседника.")
    if (exact == null && s.has("да") && s.has("нет") && !limit) return unclear("Слышу и «да», и «нет». На что именно ты согласен?")
    val scores = if (exact != null) lines.indices.map { if (it == exact) 10.0 else 0.0 } else lines.mapIndexed { i, line ->
        val t = norm(line)
        val shared = features(t).intersect(facts)
        val kind = kinds[i]
        var score = shared.sumOf { if (it.startsWith("#")) 1.35 else 2.0 }
        val other = t.split(" ").filter { it.all(Char::isDigit) }.toSet()
        if (numbers.isNotEmpty() && other.isNotEmpty()) score += if (numbers.intersect(other).isEmpty()) -3.0 else 6.0
        if (no && denial(t)) score += 5
        if (wait && !pause(t) && kind != "pause") score -= 3
        if (limit && !ask && !wait && shared.isEmpty() && !limited(t)) score -= 4
        if (no && !limit && !ask && kind == "premature" && !denial(t)) score -= 10
        if (s.has("не согласен|не согласна|не буду|не стану|не возьму|не берусь|отказываюсь") && !limit && !denial(t) && kind != "exit") score -= 12
        if (no && assent(t) && !limit) score -= 7
        if (wait && (pause(t) || kind == "pause")) score += 7
        if (ask && (question(t) || line.contains('?'))) score += 1.5
        if (ask && !wait && kind == "verify" && (shared.isNotEmpty() || s.has("надолго|что делать|чем помочь|какая помощь|что от меня нужно|на сколько|что требуется"))) score += 5
        if (yes && !limit && !ask && !wait && assent(t)) score += 3
        if (yes && !limit && !ask && !wait && kind == "premature" && !denial(t) && !s.has("проверим|сравним|уточним|уточню|посмотрим|проверю|спрошу") && s.has("да|ок|ладно|согласен|без проблем|конечно|все сделаю|помогу|берусь")) score += 4
        if (limit && limited(t) && shared.isNotEmpty()) score += 2
        if (accusation && kind == "overclaim") score += 6
        if (no && kind == "exit" && !limit && !ask) score += 3
        if (no && !denial(t) && !limit && kind != "exit" && !ask) score -= 4
        if (!no && yes && denial(t) && !limit) score -= 4
        if (s.has("не буду|не хочу|не стану") && shared.isNotEmpty() && !t.has("не") && !ask) score -= 6
        score
    }
    val ranked = scores.indices.sortedByDescending { scores[it] }
    val best = exact ?: ranked.first()
    if (exact == null && (scores[best] < 3 || scores[best] - (ranked.getOrNull(1)?.let { scores[it] } ?: 0.0) < 0.85)) {
        return unclear(when {
            no -> "Слышу отказ. Уточни, что именно исключаешь и что предлагаешь вместо этого."
            ask -> "Какую деталь ты хочешь проверить? Назови её прямо в вопросе."
            else -> "Не удалось уверенно понять ход. Назови действие и одно условие или задай конкретный вопрос."
        })
    }
    if (exact == null && numbers.isNotEmpty() && lines[best].any { it.isDigit() } &&
        numbers.intersect(norm(lines[best]).split(" ").toSet()).isEmpty())
        return unclear("У тебя другие цифры. Уточни, какие условия принимаешь. Если в сцене нет такого предложения, выбери другой ход.")
    val tip = when {
        raw.count { it == '!' } >= 2 -> "Сильный нажим может увести разговор к тону. Попробуй повторить без восклицаний."
        unsure && !ask -> "Фраза оставляет обещание двусмысленным. Скажи, что гарантируешь и когда подтвердишь остальное."
        wait -> "Пауза обозначена. Укажи время возвращения к вопросу."
        no && limit -> "Ты отделил отказ от оговорки. Проверь, кто отвечает за остаток."
        no -> "Отказ прозвучал прямо. Проверь, понятно ли, какой части просьбы он касается."
        ask -> "Ты запросил уточнение. Сравни полученный ответ с тем, что нужно для решения."
        accusation -> "Проверь категоричный вывод. Какое другое объяснение совместимо с фактами?"
        yes && !limit -> "Согласие без явной границы. Проверь объём и срок до того, как пообещаешь всё."
        limit -> "Есть условие. Назови, что произойдёт, если оно не выполнится."
        else -> "Сверь своё действие с целью разговора. По какому признаку поймёшь, что оно сработало?"
    }
    val duration = Regex("[0-9]+ (?:минут[а-я]*|час[а-я]*)").find(s)?.value
    val reaction = when {
        duration != null && limit && !ask && !no -> "Значит, у тебя $duration?"
        no && !ask && !limit -> "Ясно, это не подходит."
        unsure && !ask -> "«Может быть» — это пока без обещаний?"
        ask && s.has("сколько|надолго|как долго") && s.has("времени|минут|часов|надолго|как долго") -> "По времени?"
        raw.count { it == '!' } >= 2 -> "Давай без крика."
        else -> ""
    }
    return Reading(best, tip, reaction)
}

fun DialogueEngine.interpret(attempt: Attempt, text: String): Reading {
    val options = choices(attempt)
    return readSpeech(text, options.map { it.text }, options.map { it.kind })
}

fun DialogueEngine.say(attempt: Attempt, raw: String): Attempt {
    val text = raw.trim()
    val result = interpret(attempt, text)
    require(result.accepted)
    val choice = choices(attempt)[result.index]
    require(choice.decision)
    val next = choose(attempt, choice.id)
    val history = next.history.toMutableList()
    val i = attempt.history.size
    history[i] = history[i].copy(line = text, typed = true)
    return next.copy(history = history)
}
