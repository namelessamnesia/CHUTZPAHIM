package com.chutzpah.trainer.engine

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.random.Random

data class NeuroGame(val id: String, val title: String, val description: String, val unlock: String, val generated: Boolean) {
    fun available(completed: Set<String>) = unlock in completed
}

val neuroGames = listOf(
    NeuroGame("switch", "Switch", "Смена правила классификации фигур и чисел", "M01", true),
    NeuroGame("false_signal", "False Signal", "Реакция только на целевую комбинацию", "M03", true),
    NeuroGame("memory_chain", "Memory Chain", "Восстановление последовательности реплик", "M04", true),
    NeuroGame("probability", "Probability", "Сравнение вероятностей объяснений по заданным данным", "M05", true),
    NeuroGame("blind_spot", "Blind Spot", "Проверка слабых мест собственного вывода", "M41", false),
    NeuroGame("reframe", "Reframe", "Выбор возможных альтернативных трактовок", "M14", false),
    NeuroGame("recall", "Recall", "Воспроизведение конкретного сведения без подсказки", "M06", true),
    NeuroGame("focus", "Focus", "Поиск целевых объектов среди отвлекающих", "M04", true),
    NeuroGame("first_move", "First Move", "Конкретный первый шаг и план при препятствии", "M13", false),
    NeuroGame("prediction", "Prediction", "Прогноз с последующей проверкой наблюдением", "M42", false),
    NeuroGame("counterexample", "Counterexample", "Контрпример и уточнение общего правила", "M22", false),
    NeuroGame("delayed_decision", "Delayed Decision", "Предварительное решение и пересмотр после новых фактов", "M38", false),
)
fun neuroGame(id: String) = neuroGames.single { it.id == id }

enum class NeuroInput { CHOICE, SWITCH, SIGNAL, SEQUENCE, TEXT, GRID, MULTI, PROBABILITY }

data class NeuroSymbol(val id: String, val shape: String, val number: Int)

@Serializable
data class NeuroCaseStep(val prompt: String, val detail: String, val options: List<ModeOption>, val multi: Boolean = false)

@Serializable
data class NeuroCase(val id: String, val game: String, val title: String, val steps: List<NeuroCaseStep>)

@Serializable
data class NeuroPack(val cases: List<NeuroCase>) {
    fun validate() {
        require(cases.map { it.id }.distinct().size == cases.size)
        val expected = neuroGames.filterNot { it.generated }.map { it.id }.toSet()
        require(cases.map { it.game }.toSet() == expected)
        require(expected.all { id -> cases.count { it.game == id } >= 3 })
        cases.forEach { case ->
            require(case.id.isNotBlank() && case.title.isNotBlank() && case.steps.size in 2..4)
            case.steps.forEach { step ->
                require(step.prompt.isNotBlank() && step.detail.isNotBlank())
                require(step.options.size in 2..5 && step.options.map { it.id }.distinct().size == step.options.size)
                require(step.options.all { it.id.isNotBlank() && it.text.isNotBlank() && it.explanation.isNotBlank() && it.points in 0..2 })
                require(step.options.any { it.points == 2 } && step.options.any { it.points == 0 })
                if (step.multi) require(step.options.all { it.points in setOf(0, 2) } && step.options.count { it.points == 2 } >= 2)
            }
        }
    }
}

@Serializable
data class NeuroAnswer(val values: List<String> = emptyList(), val skipped: Boolean = false)

data class NeuroTask(
    val id: String,
    val title: String,
    val prompt: String,
    val input: NeuroInput = NeuroInput.CHOICE,
    val detail: String = "",
    val options: List<ModeOption> = emptyList(),
    val symbols: List<NeuroSymbol> = emptyList(),
    val study: List<String> = emptyList(),
    val correct: List<String> = emptyList(),
    val explanation: String = "",
) {
    private fun normalize(value: String): String = value.lowercase(Locale.ROOT).replace('ё','е')
        .trim().trimEnd('.', ',', '!', '?').trim().replace(Regex("\\s+"), " ")

    fun score(answer: NeuroAnswer): Int {
        val values = answer.values
        if (answer.skipped) { require(values.isEmpty()); return 0 }
        require(values.size <= 20 && values.all { it.length <= 120 })
        return when (input) {
            NeuroInput.TEXT -> {
                require(values.size == 1)
                if (correct.any { normalize(it) == normalize(values.single()) }) 2 else 0
            }
            NeuroInput.SEQUENCE -> {
                require(values.size == correct.size && values.distinct().size == values.size && values.all { v -> options.any { it.id == v } })
                val positions = values.zip(correct).count { (a,b) -> a == b }
                if (positions == correct.size) 2 else if (positions * 2 >= correct.size) 1 else 0
            }
            NeuroInput.GRID, NeuroInput.MULTI -> {
                val valid = if (input == NeuroInput.GRID) symbols.map { it.id } else options.map { it.id }
                require(values.distinct().size == values.size && values.all { it in valid })
                val target = if (input == NeuroInput.GRID) correct.toSet() else options.filter { it.points == 2 }.map { it.id }.toSet()
                val selected = values.toSet()
                val errors = (target - selected).size + (selected - target).size
                if (errors == 0) 2 else if (errors == 1) 1 else 0
            }
            else -> {
                require(values.size == 1)
                requireNotNull(options.singleOrNull { it.id == values.single() }).points
            }
        }
    }

    fun bestAnswer(): NeuroAnswer = NeuroAnswer(when (input) {
        NeuroInput.TEXT -> listOf(correct.first())
        NeuroInput.SEQUENCE, NeuroInput.GRID -> correct
        NeuroInput.MULTI -> options.filter { it.points == 2 }.map { it.id }
        else -> listOf(options.first { it.points == 2 }.id)
    })

    fun display(answer: NeuroAnswer): String {
        if (answer.skipped) return "Пропуск"
        if (answer.values.isEmpty()) return "Ничего не выбрано"
        return answer.values.joinToString(if (input == NeuroInput.SEQUENCE) " → " else " · ") { id ->
            options.firstOrNull { it.id == id }?.text ?: symbols.firstOrNull { it.id == id }?.let { "${it.shape} ${it.number} (ячейка ${symbols.indexOf(it) + 1})" } ?: id
        }
    }
    fun feedback(answer: NeuroAnswer): String {
        val specific = if (input in setOf(NeuroInput.CHOICE, NeuroInput.SIGNAL, NeuroInput.SWITCH, NeuroInput.PROBABILITY))
            options.firstOrNull { it.id == answer.values.firstOrNull() }?.explanation.orEmpty()
        else if (input == NeuroInput.MULTI) options.joinToString("\n") { "${it.text} — ${it.explanation}" } else ""
        return listOf(specific, explanation).filter { it.isNotBlank() }.joinToString("\n")
    }
}

@Serializable
data class NeuroRun(
    val gameId: String, val seed: Int, val difficulty: Int = 1, val generatorVersion: Int = 1,
    val answers: List<NeuroAnswer> = emptyList(), val studyHidden: Boolean = false,
)

@Serializable
data class NeuroStats(val completed: Int = 0, val bestPercent: Int = 0, val lastPercent: Int = 0) {
    fun record(percent: Int) = NeuroStats(completed + 1, maxOf(bestPercent, percent), percent)
}

class NeuroLabEngine(private val pack: NeuroPack, val run: NeuroRun) {
    val game = neuroGame(run.gameId)
    val key: String get() = "${game.id}/${run.difficulty}"
    val tasks: List<NeuroTask>
    val finished: Boolean get() = run.answers.size == tasks.size
    val current: NeuroTask? get() = tasks.getOrNull(run.answers.size)
    val points: Int get() = tasks.zip(run.answers).sumOf { (task, answer) -> task.score(answer) }
    val maxPoints: Int get() = tasks.size * 2
    fun percent(): Int { require(finished); return points * 100 / maxPoints }

    init {
        require(run.generatorVersion == 1 && run.difficulty in 1..3)
        require(game.generated || run.difficulty == 1)
        val random = Random(run.seed)
        tasks = when (game.id) {
            "switch" -> switches(random, run.difficulty)
            "false_signal" -> signals(random, run.difficulty)
            "memory_chain" -> sequences(random, run.difficulty)
            "probability" -> probability(random, run.difficulty)
            "recall" -> recalls(random, run.difficulty)
            "focus" -> grids(random, run.difficulty)
            else -> pack.cases.filter { it.game == game.id }.shuffled(random).flatMap { case ->
                case.steps.mapIndexed { index, step ->
                    NeuroTask("${case.id}/$index", case.title, step.prompt,
                        if (step.multi) NeuroInput.MULTI else NeuroInput.CHOICE,
                        detail = step.detail, options = step.options.shuffled(random))
                }
            }
        }
        require(tasks.isNotEmpty() && tasks.size <= 20 && tasks.map { it.id }.distinct().size == tasks.size)
        require(run.answers.size <= tasks.size)
        tasks.zip(run.answers).forEach { (task, answer) -> task.score(answer) }
        require(!run.studyHidden || current?.study?.isNotEmpty() == true)
    }

    fun hideStudy(): NeuroRun {
        require(current?.study?.isNotEmpty() == true && !run.studyHidden)
        return run.copy(studyHidden = true)
    }

    fun submit(answer: NeuroAnswer): NeuroRun {
        val task = requireNotNull(current)
        require(task.study.isEmpty() || run.studyHidden)
        task.score(answer)
        return run.copy(answers = run.answers + answer, studyHidden = false)
    }
}

private val shapes = listOf("Круг", "Треугольник", "Квадрат")
private fun symbol(random: Random, id: String, allowed: List<String> = shapes) =
    NeuroSymbol(id, allowed.random(random), random.nextInt(1,10))
private fun binary(a: String, b: String, correctA: Boolean, explanation: String) = listOf(
    ModeOption("a", a, if (correctA) 2 else 0, explanation),
    ModeOption("b", b, if (correctA) 0 else 2, explanation),
)
private fun trials(level: Int) = 4 + 2 * level

private fun switches(random: Random, level: Int): List<NeuroTask> {
    val initial = random.nextBoolean()
    return (0 until trials(level)).map { i ->
        val byShape = if ((i / (4-level)) % 2 == 0) initial else !initial
        val s = symbol(random, "s", shapes.take(2))
        val rule = if (byShape) "Правило: форма" else "Правило: чётность числа"
        val options = if (byShape) binary("Круг","Треугольник",s.shape=="Круг","По форме: ${s.shape.lowercase()}. Число не влияет.")
            else binary("Чётное","Нечётное",s.number % 2 == 0,"Число ${s.number} — " + if (s.number % 2 == 0) "чётное." else "нечётное.")
        NeuroTask("switch$i",rule,"Классифицируйте объект по указанному правилу.",NeuroInput.SWITCH,
            options=options,symbols=listOf(s))
    }
}

private fun signals(random: Random, level: Int): List<NeuroTask> {
    val target = shapes.random(random)
    val parity = random.nextBoolean()
    val targets = List(trials(level)/2) { true } + List(trials(level)/2) { false }
    return targets.shuffled(random).mapIndexed { i, isTarget ->
        val matchShape = isTarget || random.nextBoolean()
        val shape = if (matchShape) target else shapes.filter { it != target }.random(random)
        val even = if (isTarget) parity else if (matchShape) !parity else random.nextBoolean()
        val number = (1..9).filter { (it % 2 == 0) == even }.random(random)
        val rule = "$target и " + if (parity) "чётное число" else "нечётное число"
        val reason = if (isTarget) "Оба признака совпали." else "Хотя бы один признак не совпал."
        NeuroTask("signal$i", "Цель: $rule", "Есть ли целевой сигнал?", NeuroInput.SIGNAL,
            options=binary("Сигнал","Не сигнал",isTarget,reason),symbols=listOf(NeuroSymbol("s",shape,number)))
    }
}

private val lines = listOf("Поздоровался", "Назвал тему", "Задал вопрос", "Уточнил срок", "Показал запись",
    "Назвал условие", "Предложил вариант", "Сделал паузу", "Подвёл итог", "Попросил уточнить",
    "Записал решение", "Попрощался", "Спросил о цели", "Сравнил варианты")
private fun sequences(random: Random, level: Int) = (0 until 2+level).map { i ->
    val sequence = lines.shuffled(random).take(2+level)
    val extras = lines.filterNot { it in sequence }.shuffled(random).take(1)
    val all = (sequence + extras).shuffled(random)
    NeuroTask("sequence$i", "Последовательность разговора", "Восстановите порядок увиденных реплик/действий.", NeuroInput.SEQUENCE,
        options=all.map { ModeOption("line"+lines.indexOf(it),it,0,"") }, study=sequence,
        correct=sequence.map { "line"+lines.indexOf(it) }, explanation="2 балла за полный порядок, 1 — если на месте не менее половины элементов.")
}

private fun probability(random: Random, level: Int) = (0 until trials(level)).map { i ->
    val total = listOf(10,20,25)[level-1]
    val a = random.nextInt(1,total-1)
    val b = random.nextInt(1,total-a)
    val c = total-a-b
    val counts = listOf(a,b,c)
    val names = listOf("Ошибка доступа","Несовпадение версий","Задержка отправки")
    val target = random.nextInt(3)
    val answer = counts[target]*100/total
    val candidates = (listOf(answer) + counts.map { it*100/total } + (0..100 step 100/total).toList().shuffled(random))
        .distinct().take(4).shuffled(random)
    NeuroTask("prob$i", "Условная модель причин", "Если случай равновероятно выбран из этой группы, какова вероятность причины «${names[target]}»?",
        NeuroInput.PROBABILITY, detail="Условная выборка из $total случаев. " + names.zip(counts).joinToString(" · ") { (n,k) -> "$n: $k" },
        options=candidates.map { ModeOption("p$it","$it%",if(it==answer) 2 else 0,"${counts[target]} из $total = $answer%. Это доля в условии, не оценка реального человека.") })
}

private val recallPool = listOf(
    Triple("Место встречи — библиотека.","Где встреча?","библиотека"),
    Triple("В качестве пароля использовали слово «гранит».","Какое слово назвали?","гранит"),
    Triple("Файл назвали «Эскиз».","Как назвали файл?","эскиз"),
    Triple("Участник выбрал синий блокнот.","Какого цвета блокнот?","синий"),
    Triple("Проверку назначили на четверг.","На какой день?","четверг"),
    Triple("На столе лежал ключ.","Какой предмет был на столе?","ключ"),
    Triple("В резервной папке было семь файлов.","Сколько файлов было в папке?","семь"),
    Triple("Встреча состоится в кабинете 24.","Какой номер кабинета?","24"),
    Triple("Документ передали через Анну.","Через кого передали документ?","анна"),
    Triple("Тема встречи — расписание.","Какая тема встречи?","расписание"),
    Triple("Код заказа — 73.","Какой код заказа?","73"),
    Triple("Перенос предложили на понедельник.","На какой день предложили перенос?","понедельник")
)
private fun recalls(random: Random, level: Int) = recallPool.shuffled(random).take(3+level).mapIndexed { i, (fact,question,answer) ->
    val distractors = recallPool.filter { it.first != fact }.shuffled(random).take(level-1).map { it.first }
    val accepted = when(answer) {
        "семь" -> listOf(answer,"7")
        "анна" -> listOf(answer,"анну")
        "синий" -> listOf(answer,"синего","синего цвета")
        "библиотека" -> listOf(answer,"в библиотеке","в библиотеку")
        else -> listOf(answer)
    }
    NeuroTask("recall$i","Точные сведения",question,NeuroInput.TEXT,study=(listOf(fact)+distractors).shuffled(random),
        correct=accepted,explanation="Проверяется только короткий ответ по словарю допустимых вариантов, не смысл произвольного текста.")
}

private fun grids(random: Random, level: Int) = (0 until 2+level).map { i ->
    val target = shapes.random(random)
    val even = random.nextBoolean()
    val condition: (NeuroSymbol)->Boolean = { s -> s.shape == target && (level == 1 || (s.number%2==0)==even) }
    val count = if (level == 1) 9 else if (level == 2) 12 else 16
    val generated = (0 until count).map { symbol(random,"cell$it") }.toMutableList()
    if (generated.none(condition)) {
        val index = random.nextInt(count)
        generated[index] = generated[index].copy(shape=target,number=if(even) 2 else 3)
    }
    val rule = if (level==1) target.lowercase()+" — любая цифра" else target.lowercase()+" и "+if(even) "чётное число" else "нечётное число"
    NeuroTask("focus$i","Выделите целевые фигуры","Выберите все ячейки: $rule.",NeuroInput.GRID,
        symbols=generated,correct=generated.filter(condition).map{it.id},
        explanation="2 балла за точный набор, 1 — за одну лишнюю или пропущенную ячейку.")
}
