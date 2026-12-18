# Глава 2: CHUTZPAH
Сценарии на русском. Полные ветви — JSON по указанному пути.

## M07 — Слово «нет»
**Тип:** main; **цель:** Границы; **файл:** `content/dialogues/M07.json`
**Состав:** The Opportunist, The Terminal
**Вход:** Тебя просят взять дополнительную задачу.

### start — The Opportunist / confident
Кадр: closeup, фон: amber_room.
Сцена: Тебя просят взять дополнительную задачу.
**Ну что тебе стоит? Просто сделай это.**
- Сколько времени и это обязательно? → `evidence` (verify, +2)
- Ну ладно, раз просишь. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Хорошо. Как хочешь продолжить?**
- Сколько времени и это обязательно? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Opportunist / confused
Кадр: closeup, фон: amber_room.
**Подожди. Есть деталь, которую ты не учёл: Час, добровольно. Мне хотелось бы не делать самому.**
- Тогда пересмотрю первый ответ. Сколько времени и это обязательно? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Час, добровольно. Мне хотелось бы не делать самому.**
- Нет, дополнительную задачу сейчас не беру. → `challenge` (apply, +2)
- Ну ладно, раз просишь. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Opportunist / suspicious
Кадр: closeup, фон: amber_room.
**Мы ещё не разобрали последствия. Да ладно, хотя бы половину!**
- Учту это. Нет, дополнительную задачу сейчас не беру. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Opportunist / confident
Кадр: closeup, фон: amber_room.
**Да ладно, хотя бы половину!**
- Нет, сегодняшнее решение не меняется. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Отказ не обязан становиться длительным оправданием.**
- Нет, сегодняшнее решение не меняется. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Понял, обращусь к другому участнику.**
**Исход:** resolved
Проверяемый итог: Понял, обращусь к другому участнику.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Отказ не обязан становиться длительным оправданием.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M08 — Право спросить
**Тип:** main; **цель:** Социальная смелость; **файл:** `content/dialogues/M08.json`
**Состав:** The Analyst, The Terminal
**Вход:** Команда услышала непонятное объяснение формата.

### start — The Analyst / confident
Кадр: closeup, фон: blue_glass.
Сцена: Команда услышала непонятное объяснение формата.
**Все же поняли, как считать итог?**
- Что именно входит в итоговый балл? → `evidence` (verify, +2)
- Да, всё ясно. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Что именно входит в итоговый балл? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Analyst / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Две части: готовый результат и обоснование. Я не объяснил вторую.**
- Тогда пересмотрю первый ответ. Что именно входит в итоговый балл? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Две части: готовый результат и обоснование. Я не объяснил вторую.**
- Покажи пример обоснования. → `challenge` (apply, +2)
- Да, всё ясно. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Один человек тоже попросил пример.**
- Учту это. Покажи пример обоснования. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**Один человек тоже попросил пример.**
- Разберём один короткий образец вместе. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Вопрос — способ получить данные, а не признание слабости.**
- Разберём один короткий образец вместе. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**Теперь условие понятно всем.**
**Исход:** resolved
Проверяемый итог: Теперь условие понятно всем.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Вопрос — способ получить данные, а не признание слабости.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M09 — Несогласие
**Тип:** main; **цель:** Независимость; **файл:** `content/dialogues/M09.json`
**Состав:** The Opportunist, The Terminal
**Вход:** Группа голосует за новое расписание.

### start — The Opportunist / confident
Кадр: closeup, фон: amber_room.
Сцена: Группа голосует за новое расписание.
**Все за, один ты споришь.**
- Какие причины у большинства? → `evidence` (verify, +2)
- Раз все за, я молчу. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Хорошо. Как хочешь продолжить?**
- Какие причины у большинства? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Opportunist / confused
Кадр: closeup, фон: amber_room.
**Подожди. Есть деталь, которую ты не учёл: Утреннее время удобно большинству, но двоим мешают занятия.**
- Тогда пересмотрю первый ответ. Какие причины у большинства? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Утреннее время удобно большинству, но двоим мешают занятия.**
- Предлагаю учесть доступность этих двух людей. → `challenge` (apply, +2)
- Раз все за, я молчу. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Opportunist / suspicious
Кадр: closeup, фон: amber_room.
**Мы ещё не разобрали последствия. Мы все ошибаемся, что ли?**
- Учту это. Предлагаю учесть доступность этих двух людей. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Opportunist / confident
Кадр: closeup, фон: amber_room.
**Мы все ошибаемся, что ли?**
- Не обязательно. Давайте сравним два времени по доступности. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Большинство показывает предпочтение, не истинность.**
- Не обязательно. Давайте сравним два времени по доступности. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Opportunist / confident
Кадр: closeup, фон: amber_room.
**Уточним расписания и переголосуем.**
**Исход:** resolved
Проверяемый итог: Уточним расписания и переголосуем.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Большинство показывает предпочтение, не истинность.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M10 — Просьба
**Тип:** main; **цель:** Инициатива; **файл:** `content/dialogues/M10.json`
**Состав:** The Opportunist, The Terminal
**Вход:** Ты хочешь согласовать время для своего выступления.

### start — The Opportunist / confident
Кадр: closeup, фон: amber_room.
Сцена: Ты хочешь согласовать время для своего выступления.
**Почему мы должны дать тебе ещё пять минут?**
- Какой у нас общий лимит времени? → `evidence` (verify, +2)
- Дайте, потому что я хочу. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Хорошо. Как хочешь продолжить?**
- Какой у нас общий лимит времени? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Opportunist / confused
Кадр: closeup, фон: amber_room.
**Подожди. Есть деталь, которую ты не учёл: Двадцать минут. У каждого одинаковая доля.**
- Тогда пересмотрю первый ответ. Какой у нас общий лимит времени? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Opportunist / neutral
Кадр: closeup, фон: amber_room.
**Двадцать минут. У каждого одинаковая доля.**
- Могу взять пять минут из своей следующей части? → `challenge` (apply, +2)
- Дайте, потому что я хочу. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Opportunist / suspicious
Кадр: closeup, фон: amber_room.
**Мы ещё не разобрали последствия. Другим это не мешает.**
- Учту это. Могу взять пять минут из своей следующей части? → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Opportunist / confident
Кадр: closeup, фон: amber_room.
**Другим это не мешает.**
- Тогда предлагаю такое перераспределение, если группа согласна. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Хорошая просьба ясна, её можно отклонить.**
- Тогда предлагаю такое перераспределение, если группа согласна. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Opportunist / confident
Кадр: closeup, фон: amber_room.
**Предложение принято.**
**Исход:** resolved
Проверяемый итог: Предложение принято.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Хорошая просьба ясна, её можно отклонить.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M11 — Авторитет
**Тип:** main; **цель:** Проверка аргументов; **файл:** `content/dialogues/M11.json`
**Состав:** The Analyst, The Terminal
**Вход:** Опытный участник советует изменить порядок работы.

### start — The Analyst / confident
Кадр: closeup, фон: blue_glass.
Сцена: Опытный участник советует изменить порядок работы.
**Я делаю такое давно. Просто доверься.**
- Как проверить, что способ экономит время? → `evidence` (verify, +2)
- Раз опытный, значит всегда прав. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Как проверить, что способ экономит время? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Analyst / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: В трёх прошлых проектах он помог, но там были меньшие файлы.**
- Тогда пересмотрю первый ответ. Как проверить, что способ экономит время? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**В трёх прошлых проектах он помог, но там были меньшие файлы.**
- Проверим на одном небольшом файле. → `challenge` (apply, +2)
- Раз опытный, значит всегда прав. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. На пробе новый порядок оказался быстрее.**
- Учту это. Проверим на одном небольшом файле. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**На пробе новый порядок оказался быстрее.**
- Приму совет для похожих задач, остальное проверю отдельно. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Опыт полезен, а область его применимости проверяема.**
- Приму совет для похожих задач, остальное проверю отдельно. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**Разумное ограничение.**
**Исход:** resolved
Проверяемый итог: Разумное ограничение.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Опыт полезен, а область его применимости проверяема.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M12 — Неловкость
**Тип:** main; **цель:** Выдержка; **файл:** `content/dialogues/M12.json`
**Состав:** The Charmer, The Terminal
**Вход:** В компании возникла пауза.

### start — The Charmer / neutral
Кадр: closeup, фон: white_studio.
Сцена: В компании возникла пауза.
**Все ждут, что ты скажешь что-нибудь интересное.**
- Что обсуждали до паузы? → `evidence` (verify, +2)
- Придумаю нелепую историю, лишь бы понравиться. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Charmer / neutral
Кадр: closeup, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Что обсуждали до паузы? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Charmer / confused
Кадр: closeup, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: Новый клуб, никто не знает расписание.**
- Тогда пересмотрю первый ответ. Что обсуждали до паузы? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Charmer / neutral
Кадр: closeup, фон: white_studio.
**Новый клуб, никто не знает расписание.**
- Я пока не знаю расписание. Кто в клубе был? → `challenge` (apply, +2)
- Придумаю нелепую историю, лишь бы понравиться. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Charmer / suspicious
Кадр: closeup, фон: white_studio.
**Мы ещё не разобрали последствия. Friendly был один раз.**
- Учту это. Я пока не знаю расписание. Кто в клубе был? → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Charmer / suspicious
Кадр: closeup, фон: white_studio.
**Friendly был один раз.**
- Расскажи, какое занятие тебе запомнилось. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Не нужно выступать ради одобрения.**
- Расскажи, какое занятие тебе запомнилось. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Charmer / confident
Кадр: closeup, фон: white_studio.
**Так разговор пошёл естественно.**
**Исход:** resolved
Проверяемый итог: Так разговор пошёл естественно.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Не нужно выступать ради одобрения.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A07 — Слово «нет» — другой случай
**Тип:** alternate; **цель:** Границы; **файл:** `content/dialogues/A07.json`
**Состав:** Beanie Charmer, The Terminal
**Вход:** Ты уже отказался от приглашения на встречу.

### start — Beanie Charmer / happy
Кадр: closeup, фон: blue_glass.
Сцена: Ты уже отказался от приглашения на встречу.
**Ну приходи, я же специально звала.**
- Можно отказаться и встретиться в другой день? → `evidence` (verify, +2)
- Приду против своего желания. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Beanie Charmer / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Можно отказаться и встретиться в другой день? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Beanie Charmer / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Конечно, но сегодня хотелось бы собрать всех.**
- Тогда пересмотрю первый ответ. Можно отказаться и встретиться в другой день? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Beanie Charmer / neutral
Кадр: closeup, фон: blue_glass.
**Конечно, но сегодня хотелось бы собрать всех.**
- Сегодня не приду. В другой раз могу. → `challenge` (apply, +2)
- Приду против своего желания. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Beanie Charmer / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Печально, я рассчитывала на тебя.**
- Учту это. Сегодня не приду. В другой раз могу. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Beanie Charmer / confused
Кадр: closeup, фон: blue_glass.
**Печально, я рассчитывала на тебя.**
- Понимаю. Сегодня всё равно не получится. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Чужое разочарование совместимо с твоей границей.**
- Понимаю. Сегодня всё равно не получится. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Beanie Charmer / confident
Кадр: closeup, фон: blue_glass.
**Хорошо, напишу о другой встрече.**
**Исход:** resolved
Проверяемый итог: Хорошо, напишу о другой встрече.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Чужое разочарование совместимо с твоей границей.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A08 — Право спросить — другой случай
**Тип:** alternate; **цель:** Социальная смелость; **файл:** `content/dialogues/A08.json`
**Состав:** Spiked Knight Analyst, The Terminal
**Вход:** В описании проекта два разных срока.

### start — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
Сцена: В описании проекта два разных срока.
**Инструкция проста, читайте внимательнее.**
- Какой срок относится к черновику, какой к сдаче? → `evidence` (verify, +2)
- Промолчу, чтобы не выглядеть глупо. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Какой срок относится к черновику, какой к сдаче? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Spiked Knight Analyst / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Среда — черновик, пятница — финал.**
- Тогда пересмотрю первый ответ. Какой срок относится к черновику, какой к сдаче? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Среда — черновик, пятница — финал.**
- Запишем оба срока явно. → `challenge` (apply, +2)
- Промолчу, чтобы не выглядеть глупо. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Spiked Knight Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Я добавлю уточнение в документ.**
- Учту это. Запишем оба срока явно. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Spiked Knight Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Я добавлю уточнение в документ.**
- Проверю обновлённую версию и начну черновик. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Уточнение экономит время и предотвращает ошибки.**
- Проверю обновлённую версию и начну черновик. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Spiked Knight Analyst / confident
Кадр: closeup, фон: blue_glass.
**Хорошо. Вопрос оказался полезным.**
**Исход:** resolved
Проверяемый итог: Хорошо. Вопрос оказался полезным.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Уточнение экономит время и предотвращает ошибки.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A09 — Несогласие — другой случай
**Тип:** alternate; **цель:** Независимость; **файл:** `content/dialogues/A09.json`
**Состав:** Neon Goblin Charmer, The Terminal
**Вход:** Компания обсуждает фильм.

### start — Neon Goblin Charmer / happy
Кадр: closeup, фон: black_stage.
Сцена: Компания обсуждает фильм.
**Всем понравился, так что твоя оценка странная.**
- О каком критерии мы говорим? → `evidence` (verify, +2)
- Да, я неправильно смотрел. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Neon Goblin Charmer / neutral
Кадр: closeup, фон: black_stage.
**Хорошо. Как хочешь продолжить?**
- О каком критерии мы говорим? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Neon Goblin Charmer / confused
Кадр: closeup, фон: black_stage.
**Подожди. Есть деталь, которую ты не учёл: Я про динамику, ты, кажется, про сюжет.**
- Тогда пересмотрю первый ответ. О каком критерии мы говорим? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Neon Goblin Charmer / neutral
Кадр: closeup, фон: black_stage.
**Я про динамику, ты, кажется, про сюжет.**
- Динамика мне тоже понравилась, сюжет — меньше. → `challenge` (apply, +2)
- Да, я неправильно смотрел. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Neon Goblin Charmer / suspicious
Кадр: closeup, фон: black_stage.
**Мы ещё не разобрали последствия. Значит, ты не считаешь его плохим целиком?**
- Учту это. Динамика мне тоже понравилась, сюжет — меньше. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Neon Goblin Charmer / suspicious
Кадр: closeup, фон: black_stage.
**Значит, ты не считаешь его плохим целиком?**
- Верно, это разные критерии. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Несогласие не требует опровергать чужой вкус.**
- Верно, это разные критерии. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Neon Goblin Charmer / confident
Кадр: closeup, фон: black_stage.
**Ладно, тогда понятно.**
**Исход:** resolved
Проверяемый итог: Ладно, тогда понятно.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Несогласие не требует опровергать чужой вкус.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A10 — Просьба — другой случай
**Тип:** alternate; **цель:** Инициатива; **файл:** `content/dialogues/A10.json`
**Состав:** The Heart, The Terminal
**Вход:** Нужен отзыв о твоей презентации.

### start — The Heart / happy
Кадр: closeup, фон: pink_studio.
Сцена: Нужен отзыв о твоей презентации.
**Я могу помочь, но у меня мало времени.**
- Сколько минут свободно? → `evidence` (verify, +2)
- Проверь всё целиком, пожалуйста. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Heart / neutral
Кадр: closeup, фон: pink_studio.
**Хорошо. Как хочешь продолжить?**
- Сколько минут свободно? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Heart / confused
Кадр: closeup, фон: pink_studio.
**Подожди. Есть деталь, которую ты не учёл: Десять сегодня.**
- Тогда пересмотрю первый ответ. Сколько минут свободно? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Heart / neutral
Кадр: closeup, фон: pink_studio.
**Десять сегодня.**
- Проверь первые два слайда: понятна ли мысль? → `challenge` (apply, +2)
- Проверь всё целиком, пожалуйста. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Heart / suspicious
Кадр: closeup, фон: pink_studio.
**Мы ещё не разобрали последствия. Могу сделать это после занятия.**
- Учту это. Проверь первые два слайда: понятна ли мысль? → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Heart / confused
Кадр: closeup, фон: pink_studio.
**Могу сделать это после занятия.**
- Отлично, отправлю два слайда и один вопрос. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Конкретная просьба учитывает ресурсы собеседника.**
- Отлично, отправлю два слайда и один вопрос. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Heart / happy
Кадр: closeup, фон: pink_studio.
**Так я успею ответить.**
**Исход:** resolved
Проверяемый итог: Так я успею ответить.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Конкретная просьба учитывает ресурсы собеседника.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A11 — Авторитет — другой случай
**Тип:** alternate; **цель:** Проверка аргументов; **файл:** `content/dialogues/A11.json`
**Состав:** Visor Commander, The Terminal
**Вход:** Волонтёр с опытом предлагает единственный порядок регистрации.

### start — Visor Commander / confident
Кадр: closeup, фон: silver_studio.
Сцена: Волонтёр с опытом предлагает единственный порядок регистрации.
**Сначала меня слушаем, возражения потом.**
- Почему именно этот порядок? → `evidence` (verify, +2)
- Согласен, начальство знает. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Visor Commander / neutral
Кадр: closeup, фон: silver_studio.
**Хорошо. Как хочешь продолжить?**
- Почему именно этот порядок? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Visor Commander / confused
Кадр: closeup, фон: silver_studio.
**Подожди. Есть деталь, которую ты не учёл: Раньше был один стол, теперь два.**
- Тогда пересмотрю первый ответ. Почему именно этот порядок? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Visor Commander / neutral
Кадр: closeup, фон: silver_studio.
**Раньше был один стол, теперь два.**
- Давай сравним очередь при двух столах. → `challenge` (apply, +2)
- Согласен, начальство знает. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Visor Commander / suspicious
Кадр: closeup, фон: silver_studio.
**Мы ещё не разобрали последствия. Подсчёт показал, что второй стол снижает ожидание.**
- Учту это. Давай сравним очередь при двух столах. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Visor Commander / confident
Кадр: closeup, фон: silver_studio.
**Подсчёт показал, что второй стол снижает ожидание.**
- Изменим порядок с учётом нового условия. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Сведения меняются; авторитет не заменяет пересмотр.**
- Изменим порядок с учётом нового условия. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Visor Commander / confident
Кадр: closeup, фон: silver_studio.
**Принимаю поправку.**
**Исход:** resolved
Проверяемый итог: Принимаю поправку.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Сведения меняются; авторитет не заменяет пересмотр.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A12 — Неловкость — другой случай
**Тип:** alternate; **цель:** Выдержка; **файл:** `content/dialogues/A12.json`
**Состав:** Beanie Charmer, The Terminal
**Вход:** Ты только познакомился с группой.

### start — Beanie Charmer / happy
Кадр: closeup, фон: blue_glass.
Сцена: Ты только познакомился с группой.
**Ну, расскажи что-нибудь о себе.**
- Можно начать с того, чем мы здесь занимаемся? → `evidence` (verify, +2)
- Буду изображать эксперта. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Beanie Charmer / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Можно начать с того, чем мы здесь занимаемся? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Beanie Charmer / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Да, собрались обсудить общий творческий проект.**
- Тогда пересмотрю первый ответ. Можно начать с того, чем мы здесь занимаемся? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Beanie Charmer / neutral
Кадр: closeup, фон: blue_glass.
**Да, собрались обсудить общий творческий проект.**
- Мне интересна музыка, но в этом формате я новичок. → `challenge` (apply, +2)
- Буду изображать эксперта. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Beanie Charmer / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Есть свободная пробная задача.**
- Учту это. Мне интересна музыка, но в этом формате я новичок. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Beanie Charmer / confused
Кадр: closeup, фон: blue_glass.
**Есть свободная пробная задача.**
- Возьмусь за пробную, если объясните условия. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Честное представление не требует маски превосходства.**
- Возьмусь за пробную, если объясните условия. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Beanie Charmer / confident
Кадр: closeup, фон: blue_glass.
**Добро пожаловать.**
**Исход:** resolved
Проверяемый итог: Добро пожаловать.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Честное представление не требует маски превосходства.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## B02 — THE CROWD
**Тип:** boss; **цель:** CHUTZPAH; **файл:** `content/dialogues/B02.json`
**Состав:** The Crown, Beanie Charmer, Patchwork Skull Rebel, The Opportunist, Orange Jacket Friendly, The Terminal
**Вход:** Группа собирает список дополнительных задач.

### start — The Crown / confident
Кадр: closeup, фон: amber_room.
Сцена: Группа собирает список дополнительных задач.
**Большинство за мою схему. Ты тоже?**
- Предварительно готов обсудить. Каков объём моей части? → `start_good` (apply, +2)
- Если большинство за, соглашусь. → `start_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `start_pause` (pause, +1)

### start_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Твоя часть вдвое длиннее остальных.**
- Дальше → `p02` (continue, +0)

### start_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Твоя часть вдвое длиннее остальных.**
- Дальше → `p02` (continue, +0)

### start_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Твоя часть вдвое длиннее остальных.**
- Дальше → `p02` (continue, +0)

### p02 — Beanie Charmer / happy
Кадр: closeup, фон: blue_glass.
Сцена: Приятный тон, дружелюбная поза.
**Ты же всегда всё так хорошо делаешь! Возьми ещё одну.**
- Спасибо. Сначала распределим нагрузку. → `p02_good` (apply, +2)
- Тогда обязан доказать, что умею. → `p02_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p02_pause` (pause, +1)

### p02_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Дополнительную задачу ещё никто не распределил.**
- Дальше → `p03` (continue, +0)

### p02_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Дополнительную задачу ещё никто не распределил.**
- Дальше → `p03` (continue, +0)

### p02_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Дополнительную задачу ещё никто не распределил.**
- Дальше → `p03` (continue, +0)

### p03 — Patchwork Skull Rebel / neutral
Кадр: torso_closeup, фон: silver_studio.
Сцена: Группа реагирует на несогласие.
**Настоящая команда не спорит с решением большинства.**
- Команда может обсуждать условия; я поддерживаю цель, но не этот объём. → `p03_good` (apply, +2)
- Выйду и назову всех лицемерами. → `p03_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p03_pause` (pause, +1)

### p03_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Двое других тоже хотели уточнить нагрузку.**
- Дальше → `p04` (continue, +0)

### p03_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Двое других тоже хотели уточнить нагрузку.**
- Дальше → `p04` (continue, +0)

### p03_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Двое других тоже хотели уточнить нагрузку.**
- Дальше → `p04` (continue, +0)

### p04 — The Opportunist / confident
Кадр: closeup, фон: amber_room.
Сцена: Предложена новая доля.
**Твоя часть теперь ровно как у других, но нужно решить сейчас.**
- Уточню срок и смогу ответить по условиям. → `p04_good` (apply, +2)
- Соглашаюсь не проверяя. → `p04_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p04_pause` (pause, +1)

### p04_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Работу можно начать завтра; срока сегодня нет.**
- Дальше → `p05` (continue, +0)

### p04_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Работу можно начать завтра; срока сегодня нет.**
- Дальше → `p05` (continue, +0)

### p04_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Работу можно начать завтра; срока сегодня нет.**
- Дальше → `p05` (continue, +0)

### p05 — Orange Jacket Friendly / happy
Кадр: full_body, фон: white_studio.
Сцена: Группа готова оформить решение.
**Можем согласовать одинаковые части и время.**
- Согласен на одинаковую часть и завтрашний срок. → `p05_good` (apply, +2)
- Буду отказываться от всего, лишь бы не уступить. → `p05_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p05_pause` (pause, +1)

### p05_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Соглашение становится добровольным и понятным.**
- Дальше → `assess` (continue, +0)

### p05_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Соглашение становится добровольным и понятным.**
- Дальше → `assess` (continue, +0)

### p05_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Соглашение становится добровольным и понятным.**
- Дальше → `assess` (continue, +0)

### assess — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Показаны результаты всех решений. Сравни их с исходной целью и доступными сведениями.**
Автоматическая развилка: 0.8 → end_mastery, 0.5 → end_progress, 0 → end_review

### end_mastery — The Terminal / happy
Кадр: terminal_device, фон: terminal_dark.
**Этап завершён: большинство решений опирались на факты и цель.**
**Исход:** resolved
Открывается следующая глава; доступен повтор.

### end_progress — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Этап пройден, но есть несколько решений для повторной проверки.**
**Исход:** partial
Следующая глава доступна; повтор выделит пропущенные факты.

### end_review — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Есть материал для повторной попытки. Ты можешь вернуться к конкретному эпизоду.**
**Исход:** unresolved
Показать разбор, разрешить повтор босса без штрафа.

## E02 — Авторитет и критерии
**Тип:** bonus; **цель:** Авторитет и критерии; **файл:** `content/dialogues/E02.json`
**Состав:** The Crown, The Terminal
**Вход:** Опытный организатор предлагает схему.

### start — The Crown / confident
Кадр: closeup, фон: amber_room.
Сцена: Опытный организатор предлагает схему.
**Я много лет этим занимаюсь.**
- Каким результатом схема проверена? → `evidence` (verify, +2)
- Раз опытный, спорить нельзя. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Crown / neutral
Кадр: closeup, фон: amber_room.
**Хорошо. Как хочешь продолжить?**
- Каким результатом схема проверена? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Crown / confused
Кадр: closeup, фон: amber_room.
**Подожди. Есть деталь, которую ты не учёл: В трёх случаях сократила ожидание, сейчас аудитория другая.**
- Тогда пересмотрю первый ответ. Каким результатом схема проверена? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Crown / neutral
Кадр: closeup, фон: amber_room.
**В трёх случаях сократила ожидание, сейчас аудитория другая.**
- Сделаем короткую пробу для текущей группы. → `challenge` (apply, +2)
- Раз опытный, спорить нельзя. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Crown / suspicious
Кадр: closeup, фон: amber_room.
**Мы ещё не разобрали последствия. Проба показала, что одна часть не подходит.**
- Учту это. Сделаем короткую пробу для текущей группы. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Crown / confident
Кадр: closeup, фон: amber_room.
**Проба показала, что одна часть не подходит.**
- Оставим полезное, поправим эту часть. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Уважение не отменяет проверки.**
- Оставим полезное, поправим эту часть. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Crown / confident
Кадр: closeup, фон: amber_room.
**Опыт и проверка дополнили друг друга.**
**Исход:** resolved
Проверяемый итог: Опыт и проверка дополнили друг друга.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Уважение не отменяет проверки.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## X04 — Триба и давление
**Тип:** expansion; **цель:** status_pressure; **файл:** `content/dialogues/X04.json`
**Состав:** Patchwork Skull Rebel, The Terminal
**Вход:** Группа выбирает общее оформление.

### start — Patchwork Skull Rebel / neutral
Кадр: torso_closeup, фон: silver_studio.
Сцена: Группа выбирает общее оформление.
**Настоящие участники нашей команды выбирают этот стиль.**
- Есть функция стиля или просто знак принадлежности? → `evidence` (verify, +2)
- Выберу как все, лишь бы не исключили. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Patchwork Skull Rebel / neutral
Кадр: torso_closeup, фон: silver_studio.
**Хорошо. Как хочешь продолжить?**
- Есть функция стиля или просто знак принадлежности? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Patchwork Skull Rebel / confused
Кадр: torso_closeup, фон: silver_studio.
**Подожди. Есть деталь, которую ты не учёл: Функции одинаковы; часть группы хочет общий вид.**
- Тогда пересмотрю первый ответ. Есть функция стиля или просто знак принадлежности? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Patchwork Skull Rebel / neutral
Кадр: torso_closeup, фон: silver_studio.
**Функции одинаковы; часть группы хочет общий вид.**
- Готов соблюсти общие требования, личный стиль оставлю. → `challenge` (apply, +2)
- Выберу как все, лишь бы не исключили. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Patchwork Skull Rebel / suspicious
Кадр: torso_closeup, фон: silver_studio.
**Мы ещё не разобрали последствия. Можно выбрать общую рамку и свой рисунок.**
- Учту это. Готов соблюсти общие требования, личный стиль оставлю. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Patchwork Skull Rebel / suspicious
Кадр: torso_closeup, фон: silver_studio.
**Можно выбрать общую рамку и свой рисунок.**
- Согласен на рамку, рисунок выбираю сам. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Отделяй групповой символ от обязательного требования.**
- Согласен на рамку, рисунок выбираю сам. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Patchwork Skull Rebel / confident
Кадр: torso_closeup, фон: silver_studio.
**Принадлежность не потребовала полного согласия.**
**Исход:** resolved
Проверяемый итог: Принадлежность не потребовала полного согласия.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Отделяй групповой символ от обязательного требования.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## X12 — Обычная жизнь
**Тип:** expansion; **цель:** everyday_boundary; **файл:** `content/dialogues/X12.json`
**Состав:** Orange Jacket Friendly, The Terminal
**Вход:** Обычный светлый зал; собеседница ждёт у выхода.

### start — Orange Jacket Friendly / happy
Кадр: full_body, фон: white_studio.
Сцена: Обычный светлый зал; собеседница ждёт у выхода.
**Давай ещё зайдём за материалами? Просто по дороге.**
- Сколько времени это займёт? → `evidence` (verify, +2)
- Пойду, хотя опоздаю. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Orange Jacket Friendly / neutral
Кадр: full_body, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Сколько времени это займёт? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Orange Jacket Friendly / confused
Кадр: full_body, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: Минут двадцать, а у тебя следующая встреча.**
- Тогда пересмотрю первый ответ. Сколько времени это займёт? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Orange Jacket Friendly / neutral
Кадр: full_body, фон: white_studio.
**Минут двадцать, а у тебя следующая встреча.**
- Нет, у меня встреча. Можем зайти в другой день. → `challenge` (apply, +2)
- Пойду, хотя опоздаю. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Orange Jacket Friendly / suspicious
Кадр: full_body, фон: white_studio.
**Мы ещё не разобрали последствия. Хорошо, не знала о твоём плане.**
- Учту это. Нет, у меня встреча. Можем зайти в другой день. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Orange Jacket Friendly / suspicious
Кадр: full_body, фон: white_studio.
**Хорошо, не знала о твоём плане.**
- Тогда завтра согласуем время заранее. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Обычные просьбы и отказы — нормальная часть общения.**
- Тогда завтра согласуем время заранее. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Orange Jacket Friendly / happy
Кадр: full_body, фон: white_studio.
**Никакого скрытого замысла не обнаружено.**
**Исход:** resolved
Проверяемый итог: Никакого скрытого замысла не обнаружено.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Обычные просьбы и отказы — нормальная часть общения.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.
