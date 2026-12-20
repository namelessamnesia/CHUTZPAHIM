package com.chutzpah.trainer.ui

// Presentation-only helpers: the authored scenario graphs stay unchanged.

private val goalLabels = mapOf(
    "home_reflection" to "Разобрать результат миссии и выбрать один шаг для улучшения",
    "social_friction" to "Заметить усталость собеседницы и не делать выводов о её отношении",
    "hidden_agenda" to "Отличить факты о распределении времени от догадок о мотивах",
    "status_pressure" to "Высказать своё мнение, не поддаваясь давлению группы",
    "victim_play" to "Отличить настоящую обиду от давления и сохранить свой отказ",
    "charisma_test" to "Принять приглашение, не превращая шутку в насмешку",
    "intimidation" to "Сохранять спокойствие и проверять факты при запугивании",
    "dominance" to "Не отвечать на молчание и тон: вернуться к фактам",
    "authority_urgency" to "Проверить, действительно ли срочно, прежде чем решать",
    "hard_critique" to "Принять строгую критику по делу, но не оскорбление",
    "soft_manipulation" to "Отличить дружелюбие от давления и обозначить границу",
    "everyday_boundary" to "Вежливо обозначить границу в обычной ситуации",
    "action_play" to "Сделать первый набросок, не дожидаясь идеального плана",
)

private val rawGoalId = Regex("[a-z][a-z0-9_]*")
private val npcWord = Regex("\\bNPC\\b")

/** Authored goals that are bare identifiers are shown as readable Russian text. */
fun displayGoal(goal: String): String =
    goalLabels[goal] ?: if (rawGoalId.matches(goal)) "Пройти сценарий до конца" else goal

/** Replaces the internal word "NPC" with a natural nominative form for on-screen text. */
fun displayText(text: String): String = npcWord.replace(text) { match ->
    val before = text.substring(0, match.range.first).trimEnd()
    if (before.isEmpty() || before.last() in ".!?") "Собеседник" else "собеседник"
}
