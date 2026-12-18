# Глава 3: ACTION
Сценарии на русском. Полные ветви — JSON по указанному пути.

## M13 — Первый шаг
**Тип:** main; **цель:** Планирование; **файл:** `content/dialogues/M13.json`
**Состав:** The Terminal
**Вход:** В журнале записана большая цель: музыкальный фрагмент.

### start — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
Сцена: В журнале записана большая цель: музыкальный фрагмент.
**Есть цель. Где первое действие?**
- Какой минимальный результат можно сделать сегодня? → `evidence` (verify, +2)
- Сначала идеально изучу всё оборудование. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Хорошо. Как хочешь продолжить?**
- Какой минимальный результат можно сделать сегодня? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Подожди. Есть деталь, которую ты не учёл: Восемь тактов, без сведения.**
- Тогда пересмотрю первый ответ. Какой минимальный результат можно сделать сегодня? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Восемь тактов, без сведения.**
- Открою проект и набросаю восемь тактов за 15 минут. → `challenge` (apply, +2)
- Сначала идеально изучу всё оборудование. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Terminal / suspicious
Кадр: terminal_device, фон: terminal_dark.
**Мы ещё не разобрали последствия. Звук пока не нравится.**
- Учту это. Открою проект и набросаю восемь тактов за 15 минут. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Terminal / suspicious
Кадр: terminal_device, фон: terminal_dark.
**Звук пока не нравится.**
- Сохраню черновик и отмечу одну поправку. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Действие с ясным минимумом важнее ожидания идеального старта.**
- Сохраню черновик и отмечу одну поправку. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Terminal / confident
Кадр: terminal_device, фон: terminal_dark.
**Черновик появился; задача начата.**
**Исход:** resolved
Проверяемый итог: Черновик появился; задача начата.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Действие с ясным минимумом важнее ожидания идеального старта.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M14 — Перфекционист
**Тип:** main; **цель:** Инициатива; **файл:** `content/dialogues/M14.json`
**Состав:** The Skeptic, The Terminal
**Вход:** Черновая версия приложения работает.

### start — The Skeptic / neutral
Кадр: closeup, фон: black_stage.
Сцена: Черновая версия приложения работает.
**Это ещё недостаточно хорошо.**
- Какой дефект мешает первому тесту? → `evidence` (verify, +2)
- Перепишу всё с нуля. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Skeptic / neutral
Кадр: closeup, фон: black_stage.
**Хорошо. Как хочешь продолжить?**
- Какой дефект мешает первому тесту? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Skeptic / confused
Кадр: closeup, фон: black_stage.
**Подожди. Есть деталь, которую ты не учёл: Кнопка назад иногда не возвращает в меню.**
- Тогда пересмотрю первый ответ. Какой дефект мешает первому тесту? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Skeptic / neutral
Кадр: closeup, фон: black_stage.
**Кнопка назад иногда не возвращает в меню.**
- Исправлю навигацию, затем покажу черновик. → `challenge` (apply, +2)
- Перепишу всё с нуля. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Skeptic / suspicious
Кадр: closeup, фон: black_stage.
**Мы ещё не разобрали последствия. А цвет кнопок?**
- Учту это. Исправлю навигацию, затем покажу черновик. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Skeptic / suspicious
Кадр: closeup, фон: black_stage.
**А цвет кнопок?**
- Проверю позже, если он не мешает чтению. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Различай блокирующую ошибку и улучшение.**
- Проверю позже, если он не мешает чтению. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Skeptic / confident
Кадр: closeup, фон: black_stage.
**Теперь у версии есть критерий готовности.**
**Исход:** resolved
Проверяемый итог: Теперь у версии есть критерий готовности.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Различай блокирующую ошибку и улучшение.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M15 — Если — то
**Тип:** main; **цель:** Намерение к действию; **файл:** `content/dialogues/M15.json`
**Состав:** The Impulse, The Terminal
**Вход:** Задача откладывается из-за уведомлений.

### start — The Impulse / neutral
Кадр: torso, фон: white_studio.
Сцена: Задача откладывается из-за уведомлений.
**Опять собирался начать и отвлёкся?**
- Какое препятствие повторяется? → `evidence` (verify, +2)
- Буду просто заставлять себя. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Impulse / neutral
Кадр: torso, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Какое препятствие повторяется? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Impulse / confused
Кадр: torso, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: Телефон беру при первом уведомлении.**
- Тогда пересмотрю первый ответ. Какое препятствие повторяется? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Impulse / neutral
Кадр: torso, фон: white_studio.
**Телефон беру при первом уведомлении.**
- Если начну задачу, отключу уведомления на 15 минут. → `challenge` (apply, +2)
- Буду просто заставлять себя. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Impulse / suspicious
Кадр: torso, фон: white_studio.
**Мы ещё не разобрали последствия. Включилось ещё одно сообщение.**
- Учту это. Если начну задачу, отключу уведомления на 15 минут. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Impulse / suspicious
Кадр: torso, фон: white_studio.
**Включилось ещё одно сообщение.**
- Проверю после таймера, сейчас один шаг. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. План если–то связывает понятную ситуацию с действием.**
- Проверю после таймера, сейчас один шаг. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Impulse / confident
Кадр: torso, фон: white_studio.
**Ты сохранил внимание в выбранном интервале.**
**Исход:** resolved
Проверяемый итог: Ты сохранил внимание в выбранном интервале.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. План если–то связывает понятную ситуацию с действием.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M16 — Неудачная попытка
**Тип:** main; **цель:** Устойчивость; **файл:** `content/dialogues/M16.json`
**Состав:** The Joker, The Terminal
**Вход:** Демо не воспроизводится с первого запуска.

### start — The Joker / happy
Кадр: closeup, фон: black_stage.
Сцена: Демо не воспроизводится с первого запуска.
**Ну и результат. Стоило начинать?**
- Что именно сломалось? → `evidence` (verify, +2)
- Я вообще не способен это сделать. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Joker / neutral
Кадр: closeup, фон: black_stage.
**Хорошо. Как хочешь продолжить?**
- Что именно сломалось? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Joker / confused
Кадр: closeup, фон: black_stage.
**Подожди. Есть деталь, которую ты не учёл: Файл экспортирован в неверном формате.**
- Тогда пересмотрю первый ответ. Что именно сломалось? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Joker / neutral
Кадр: closeup, фон: black_stage.
**Файл экспортирован в неверном формате.**
- Попробую экспортировать в поддерживаемом формате. → `challenge` (apply, +2)
- Я вообще не способен это сделать. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Joker / suspicious
Кадр: closeup, фон: black_stage.
**Мы ещё не разобрали последствия. Вторая версия играет, но есть шум.**
- Учту это. Попробую экспортировать в поддерживаемом формате. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Joker / suspicious
Кадр: closeup, фон: black_stage.
**Вторая версия играет, но есть шум.**
- Проверю одну настройку и сохраню обе версии. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Неудача конкретного метода не характеризует личность.**
- Проверю одну настройку и сохраню обе версии. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Joker / confident
Кадр: closeup, фон: black_stage.
**Проба дала полезную информацию.**
**Исход:** resolved
Проверяемый итог: Проба дала полезную информацию.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Неудача конкретного метода не характеризует личность.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M17 — Новый опыт
**Тип:** main; **цель:** Любознательность; **файл:** `content/dialogues/M17.json`
**Состав:** Skater Joker, The Terminal
**Вход:** Доступны проба ритма, рисунок и логическая задача.

### start — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
Сцена: Доступны проба ритма, рисунок и логическая задача.
**Что хочешь попробовать — без обязательств?**
- Как долго длится проба? → `evidence` (verify, +2)
- Не буду пробовать: вдруг не умею. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Хорошо. Как хочешь продолжить?**
- Как долго длится проба? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Skater Joker / confused
Кадр: full_body, фон: neuro_lab.
**Подожди. Есть деталь, которую ты не учёл: Десять минут, можно остановиться.**
- Тогда пересмотрю первый ответ. Как долго длится проба? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Десять минут, можно остановиться.**
- Выберу ритм и запишу, что ожидаю. → `challenge` (apply, +2)
- Не буду пробовать: вдруг не умею. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Мы ещё не разобрали последствия. Оказалось легче начать, но трудно держать размер.**
- Учту это. Выберу ритм и запишу, что ожидаю. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Оказалось легче начать, но трудно держать размер.**
- Отмечу это и попробую медленный темп. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Новый опыт не требует заранее быть хорошим.**
- Отмечу это и попробую медленный темп. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
**Ожидание и опыт теперь можно сравнить.**
**Исход:** resolved
Проверяемый итог: Ожидание и опыт теперь можно сравнить.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Новый опыт не требует заранее быть хорошим.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## M18 — Противоречивые цели
**Тип:** main; **цель:** Приоритеты; **файл:** `content/dialogues/M18.json`
**Состав:** The Friendly, The Terminal
**Вход:** На неделе есть обязательства, отдых и свой проект.

### start — The Friendly / happy
Кадр: closeup, фон: silver_studio.
Сцена: На неделе есть обязательства, отдых и свой проект.
**Ты точно сможешь всё это уместить?**
- Какие задачи имеют реальные сроки? → `evidence` (verify, +2)
- Оставлю себе время только на работу. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Friendly / neutral
Кадр: closeup, фон: silver_studio.
**Хорошо. Как хочешь продолжить?**
- Какие задачи имеют реальные сроки? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Friendly / confused
Кадр: closeup, фон: silver_studio.
**Подожди. Есть деталь, которую ты не учёл: Две обязательные, проект гибкий, вечером нужно отдохнуть.**
- Тогда пересмотрю первый ответ. Какие задачи имеют реальные сроки? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Friendly / neutral
Кадр: closeup, фон: silver_studio.
**Две обязательные, проект гибкий, вечером нужно отдохнуть.**
- Сначала обязательные, выделю время на отдых и один проектный шаг. → `challenge` (apply, +2)
- Оставлю себе время только на работу. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Friendly / suspicious
Кадр: closeup, фон: silver_studio.
**Мы ещё не разобрали последствия. Появилось ещё одно предложение.**
- Учту это. Сначала обязательные, выделю время на отдых и один проектный шаг. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Friendly / confused
Кадр: closeup, фон: silver_studio.
**Появилось ещё одно предложение.**
- Отложу его до следующей недели. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Приоритеты включают отдых и ограничения.**
- Отложу его до следующей недели. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Friendly / happy
Кадр: closeup, фон: silver_studio.
**Расписание осталось выполнимым.**
**Исход:** resolved
Проверяемый итог: Расписание осталось выполнимым.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Приоритеты включают отдых и ограничения.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A13 — Первый шаг — другой случай
**Тип:** alternate; **цель:** Планирование; **файл:** `content/dialogues/A13.json`
**Состав:** Skater Joker, The Terminal
**Вход:** План изучения языка неделю лежит в блокноте.

### start — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
Сцена: План изучения языка неделю лежит в блокноте.
**Хочешь знать язык? Окей, что сделаешь прямо сейчас?**
- Что можно сделать за десять минут? → `evidence` (verify, +2)
- Сначала найду безупречный учебник. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Хорошо. Как хочешь продолжить?**
- Что можно сделать за десять минут? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Skater Joker / confused
Кадр: full_body, фон: neuro_lab.
**Подожди. Есть деталь, которую ты не учёл: Повторить пять знакомых слов и записать одну фразу.**
- Тогда пересмотрю первый ответ. Что можно сделать за десять минут? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Повторить пять знакомых слов и записать одну фразу.**
- Сделаю пять карточек и одну фразу. → `challenge` (apply, +2)
- Сначала найду безупречный учебник. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Мы ещё не разобрали последствия. Одно слово не запоминается.**
- Учту это. Сделаю пять карточек и одну фразу. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Одно слово не запоминается.**
- Оставлю его на повтор завтра. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Маленький проверяемый шаг создаёт обратную связь.**
- Оставлю его на повтор завтра. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
**Первое занятие завершено.**
**Исход:** resolved
Проверяемый итог: Первое занятие завершено.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Маленький проверяемый шаг создаёт обратную связь.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A14 — Перфекционист — другой случай
**Тип:** alternate; **цель:** Инициатива; **файл:** `content/dialogues/A14.json`
**Состав:** Spiked Knight Analyst, The Terminal
**Вход:** Плакат закончен, шрифт всё ещё можно менять.

### start — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
Сцена: Плакат закончен, шрифт всё ещё можно менять.
**Не выглядит идеально.**
- Что обязательно исправить до показа? → `evidence` (verify, +2)
- Не покажу никому, пока не идеально. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Что обязательно исправить до показа? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Spiked Knight Analyst / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Название плохо читается на расстоянии.**
- Тогда пересмотрю первый ответ. Что обязательно исправить до показа? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Название плохо читается на расстоянии.**
- Проверю читаемость и отправлю тестовую версию. → `challenge` (apply, +2)
- Не покажу никому, пока не идеально. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Spiked Knight Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Человек предложил другой оттенок.**
- Учту это. Проверю читаемость и отправлю тестовую версию. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Spiked Knight Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Человек предложил другой оттенок.**
- Запишу пожелание; решение после проверки назначения. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Временный критерий готовности предотвращает бесконечную доработку.**
- Запишу пожелание; решение после проверки назначения. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Spiked Knight Analyst / confident
Кадр: closeup, фон: blue_glass.
**Прототип готов для обратной связи.**
**Исход:** resolved
Проверяемый итог: Прототип готов для обратной связи.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Временный критерий готовности предотвращает бесконечную доработку.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A15 — Если — то — другой случай
**Тип:** alternate; **цель:** Намерение к действию; **файл:** `content/dialogues/A15.json`
**Состав:** Ivory Terminal Plush, The Terminal
**Вход:** После уроков трудно открыть учебный файл.

### start — Ivory Terminal Plush / neutral
Кадр: torso_closeup, фон: white_studio.
Сцена: После уроков трудно открыть учебный файл.
**Что мешает началу?**
- Когда легче сесть за задачу? → `evidence` (verify, +2)
- Буду ругать себя, пока не сделаю. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Ivory Terminal Plush / neutral
Кадр: torso_closeup, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Когда легче сесть за задачу? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Ivory Terminal Plush / confused
Кадр: torso_closeup, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: После отдыха, пока на столе уже лежит тетрадь.**
- Тогда пересмотрю первый ответ. Когда легче сесть за задачу? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Ivory Terminal Plush / neutral
Кадр: torso_closeup, фон: white_studio.
**После отдыха, пока на столе уже лежит тетрадь.**
- Если отдохну, открою тетрадь и решу один пример. → `challenge` (apply, +2)
- Буду ругать себя, пока не сделаю. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Ivory Terminal Plush / suspicious
Кадр: torso_closeup, фон: white_studio.
**Мы ещё не разобрали последствия. Сегодня пример оказался трудным.**
- Учту это. Если отдохну, открою тетрадь и решу один пример. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Ivory Terminal Plush / suspicious
Кадр: torso_closeup, фон: white_studio.
**Сегодня пример оказался трудным.**
- Запишу, где застрял, и попрошу объяснение. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Снижай препятствие, не повышая давление на себя.**
- Запишу, где застрял, и попрошу объяснение. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Ivory Terminal Plush / confident
Кадр: torso_closeup, фон: white_studio.
**Есть след выполненной попытки.**
**Исход:** resolved
Проверяемый итог: Есть след выполненной попытки.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Снижай препятствие, не повышая давление на себя.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A16 — Неудачная попытка — другой случай
**Тип:** alternate; **цель:** Устойчивость; **файл:** `content/dialogues/A16.json`
**Состав:** Skater Joker, The Terminal
**Вход:** Первый рисунок не похож на задумку.

### start — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
Сцена: Первый рисунок не похож на задумку.
**Ну, это не шедевр.**
- Что могу улучшить одной попыткой? → `evidence` (verify, +2)
- Выкину все материалы. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Хорошо. Как хочешь продолжить?**
- Что могу улучшить одной попыткой? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Skater Joker / confused
Кадр: full_body, фон: neuro_lab.
**Подожди. Есть деталь, которую ты не учёл: Пропорции объекта; цвет пока нормальный.**
- Тогда пересмотрю первый ответ. Что могу улучшить одной попыткой? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Пропорции объекта; цвет пока нормальный.**
- Сделаю ещё один набросок пропорций. → `challenge` (apply, +2)
- Выкину все материалы. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Мы ещё не разобрали последствия. Следующий лучше, но медленнее.**
- Учту это. Сделаю ещё один набросок пропорций. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Следующий лучше, но медленнее.**
- Сравню, какой приём помог, не требуя идеала. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Эксперимент оценивают по полученному знанию.**
- Сравню, какой приём помог, не требуя идеала. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
**Теперь у тебя две полезные попытки.**
**Исход:** resolved
Проверяемый итог: Теперь у тебя две полезные попытки.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Эксперимент оценивают по полученному знанию.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A17 — Новый опыт — другой случай
**Тип:** alternate; **цель:** Любознательность; **файл:** `content/dialogues/A17.json`
**Состав:** The Analyst, The Terminal
**Вход:** Ты учишь определения одним способом.

### start — The Analyst / confident
Кадр: closeup, фон: blue_glass.
Сцена: Ты учишь определения одним способом.
**Попробуем вспомнить без подсказок?**
- Как проведём короткую проверку? → `evidence` (verify, +2)
- Буду перечитывать, пока кажется знакомым. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Хорошо. Как хочешь продолжить?**
- Как проведём короткую проверку? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Analyst / confused
Кадр: closeup, фон: blue_glass.
**Подожди. Есть деталь, которую ты не учёл: Пять карточек: ответ, потом сверка.**
- Тогда пересмотрю первый ответ. Как проведём короткую проверку? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Analyst / neutral
Кадр: closeup, фон: blue_glass.
**Пять карточек: ответ, потом сверка.**
- Отвечу по памяти и отмечу ошибки. → `challenge` (apply, +2)
- Буду перечитывать, пока кажется знакомым. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Analyst / suspicious
Кадр: closeup, фон: blue_glass.
**Мы ещё не разобрали последствия. Два ответа перепутаны.**
- Учту это. Отвечу по памяти и отмечу ошибки. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**Два ответа перепутаны.**
- Повторю их позже, не просто перечитаю все. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Самопроверка выявляет пробелы лучше ощущения знакомости.**
- Повторю их позже, не просто перечитаю все. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Analyst / confident
Кадр: closeup, фон: blue_glass.
**У нас есть результат проверки.**
**Исход:** resolved
Проверяемый итог: У нас есть результат проверки.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Самопроверка выявляет пробелы лучше ощущения знакомости.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## A18 — Противоречивые цели — другой случай
**Тип:** alternate; **цель:** Приоритеты; **файл:** `content/dialogues/A18.json`
**Состав:** Orange Jacket Friendly, The Terminal
**Вход:** Планы на неделю меняются из-за встречи.

### start — Orange Jacket Friendly / happy
Кадр: full_body, фон: white_studio.
Сцена: Планы на неделю меняются из-за встречи.
**Перенести всё под встречу?**
- Насколько она обязательна? → `evidence` (verify, +2)
- Сдвину все занятия. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Orange Jacket Friendly / neutral
Кадр: full_body, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Насколько она обязательна? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Orange Jacket Friendly / confused
Кадр: full_body, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: Можно прийти в любой из двух дней.**
- Тогда пересмотрю первый ответ. Насколько она обязательна? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Orange Jacket Friendly / neutral
Кадр: full_body, фон: white_studio.
**Можно прийти в любой из двух дней.**
- Выберу свободный день, остальные планы сохранятся. → `challenge` (apply, +2)
- Сдвину все занятия. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Orange Jacket Friendly / suspicious
Кадр: full_body, фон: white_studio.
**Мы ещё не разобрали последствия. Во второй день встреча короче.**
- Учту это. Выберу свободный день, остальные планы сохранятся. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Orange Jacket Friendly / suspicious
Кадр: full_body, фон: white_studio.
**Во второй день встреча короче.**
- Тогда он подходит лучше. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Гибкость полезна, но не ценой всех обязательств.**
- Тогда он подходит лучше. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Orange Jacket Friendly / happy
Кадр: full_body, фон: white_studio.
**Договорились.**
**Исход:** resolved
Проверяемый итог: Договорились.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Гибкость полезна, но не ценой всех обязательств.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## B03 — THE LOOP
**Тип:** boss; **цель:** ACTION; **файл:** `content/dialogues/B03.json`
**Состав:** The Terminal, The Skeptic, Skater Joker, Spiked Knight Analyst, The Impulse, Ivory Terminal Plush
**Вход:** Нужно закончить короткую демонстрацию за два вечера.

### start — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
Сцена: Нужно закончить короткую демонстрацию за два вечера.
**Первый шаг?**
- Создам рабочий экран и проверю вход. → `start_good` (apply, +2)
- Сначала переделаю всю концепцию. → `start_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `start_pause` (pause, +1)

### start_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Простой экран позволяет провести первый тест.**
- Дальше → `p02` (continue, +0)

### start_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Простой экран позволяет провести первый тест.**
- Дальше → `p02` (continue, +0)

### start_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Простой экран позволяет провести первый тест.**
- Дальше → `p02` (continue, +0)

### p02 — The Skeptic / neutral
Кадр: closeup, фон: black_stage.
Сцена: Первый тест показал ошибку.
**Кнопка не открывает миссию.**
- Исправлю переход и повторю тест. → `p02_good` (apply, +2)
- Удалю черновик и начну новый. → `p02_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p02_pause` (pause, +1)

### p02_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Ошибка локализована в одном переходе.**
- Дальше → `p03` (continue, +0)

### p02_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Ошибка локализована в одном переходе.**
- Дальше → `p03` (continue, +0)

### p02_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Ошибка локализована в одном переходе.**
- Дальше → `p03` (continue, +0)

### p03 — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
Сцена: Черновик неидеален, но открывается.
**Ну что, покажешь его кому-то?**
- Покажу как прототип и задам один вопрос о навигации. → `p03_good` (apply, +2)
- Спрячу, пока он не станет идеальным. → `p03_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p03_pause` (pause, +1)

### p03_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Тестовый пользователь нашёл неправильно подписанную кнопку.**
- Дальше → `p04` (continue, +0)

### p03_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Тестовый пользователь нашёл неправильно подписанную кнопку.**
- Дальше → `p04` (continue, +0)

### p03_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Тестовый пользователь нашёл неправильно подписанную кнопку.**
- Дальше → `p04` (continue, +0)

### p04 — Spiked Knight Analyst / neutral
Кадр: closeup, фон: blue_glass.
Сцена: Пришёл второй отзыв.
**Текст мелковат, цвет можно обсуждать бесконечно.**
- Увеличу текст; цвет отложу до отдельной проверки. → `p04_good` (apply, +2)
- Буду менять все цвета каждый раз по отзывам. → `p04_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p04_pause` (pause, +1)

### p04_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Читаемость — проверяемое требование.**
- Дальше → `p05` (continue, +0)

### p04_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Читаемость — проверяемое требование.**
- Дальше → `p05` (continue, +0)

### p04_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Читаемость — проверяемое требование.**
- Дальше → `p05` (continue, +0)

### p05 — The Impulse / neutral
Кадр: torso, фон: white_studio.
Сцена: Появилась идея добавить ещё четыре экрана.
**Успеем всё за вечер, да?**
- Сначала завершу обещанный экран; новое запишу. → `p05_good` (apply, +2)
- Добавлю сразу всё, даже не тестируя. → `p05_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p05_pause` (pause, +1)

### p05_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Первоначальный объём помещается в ресурс.**
- Дальше → `p06` (continue, +0)

### p05_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Первоначальный объём помещается в ресурс.**
- Дальше → `p06` (continue, +0)

### p05_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Первоначальный объём помещается в ресурс.**
- Дальше → `p06` (continue, +0)

### p06 — Ivory Terminal Plush / neutral
Кадр: torso_closeup, фон: white_studio.
Сцена: Черновик готов. Одна проблема записана на потом.
**Считаем этап провалом или результатом?**
- Результат — работающий экран и список известных дефектов. → `p06_good` (apply, +2)
- Раз не идеально, считать нечего. → `p06_bad` (premature, +0)
- Пока не подтверждаю решение. Нужны данные. → `p06_pause` (pause, +1)

### p06_good — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Полученный результат: Следующий этап может продолжиться с сохранённой версии.**
- Дальше → `assess` (continue, +0)

### p06_bad — The Terminal / confused
Кадр: terminal_device, фон: terminal_dark.
**Проверка после твоего ответа: Следующий этап может продолжиться с сохранённой версии.**
- Дальше → `assess` (continue, +0)

### p06_pause — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Сведения для решения: Следующий этап может продолжиться с сохранённой версии.**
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

## E03 — Первая попытка
**Тип:** bonus; **цель:** Первая попытка; **файл:** `content/dialogues/E03.json`
**Состав:** The Impulse, The Terminal
**Вход:** Ты хочешь закончить большой список сегодня.

### start — The Impulse / neutral
Кадр: torso, фон: white_studio.
Сцена: Ты хочешь закончить большой список сегодня.
**Хочу сделать всё сразу!**
- Какой результат реалистичен за полчаса? → `evidence` (verify, +2)
- Буду работать без остановки, пока всё не готово. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — The Impulse / neutral
Кадр: torso, фон: white_studio.
**Хорошо. Как хочешь продолжить?**
- Какой результат реалистичен за полчаса? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — The Impulse / confused
Кадр: torso, фон: white_studio.
**Подожди. Есть деталь, которую ты не учёл: Один черновик и список следующих шагов.**
- Тогда пересмотрю первый ответ. Какой результат реалистичен за полчаса? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — The Impulse / neutral
Кадр: torso, фон: white_studio.
**Один черновик и список следующих шагов.**
- Сделаю черновик и затем оценю ресурс. → `challenge` (apply, +2)
- Буду работать без остановки, пока всё не готово. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — The Impulse / suspicious
Кадр: torso, фон: white_studio.
**Мы ещё не разобрали последствия. Черновик получился неидеальным.**
- Учту это. Сделаю черновик и затем оценю ресурс. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — The Impulse / suspicious
Кадр: torso, фон: white_studio.
**Черновик получился неидеальным.**
- Сохраню, запланирую следующую попытку. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Инициатива лучше работает с реалистичными границами.**
- Сохраню, запланирую следующую попытку. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — The Impulse / confident
Кадр: torso, фон: white_studio.
**Выполнен конкретный шаг.**
**Исход:** resolved
Проверяемый итог: Выполнен конкретный шаг.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Инициатива лучше работает с реалистичными границами.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.

## X13 — Пробуй
**Тип:** expansion; **цель:** action_play; **файл:** `content/dialogues/X13.json`
**Состав:** Skater Joker, The Terminal
**Вход:** Яркая экспериментальная студия; предлагается сделать первый набросок.

### start — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
Сцена: Яркая экспериментальная студия; предлагается сделать первый набросок.
**Давай не ждать, пока будешь готов идеально.**
- Какой безопасный творческий тест предложишь? → `evidence` (verify, +2)
- Не стану, вдруг будет смешно. → `jump` (premature, +0)
- Секунду, мне нужно подумать. → `pause` (pause, +0)

### pause — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Хорошо. Как хочешь продолжить?**
- Какой безопасный творческий тест предложишь? → `evidence` (verify, +2)
- Сейчас не готов продолжить. Вернусь к вопросу позже. → `end_exit` (exit, +0)

### jump — Skater Joker / confused
Кадр: full_body, фон: neuro_lab.
**Подожди. Есть деталь, которую ты не учёл: Три эскиза линии за пять минут; можно остановиться.**
- Тогда пересмотрю первый ответ. Какой безопасный творческий тест предложишь? → `evidence` (recover, +1)
- Оставлю первоначальное решение, не буду проверять. → `end_weak` (maintain, +0)
- Поставлю решение на паузу. → `end_exit` (exit, +0)

### evidence — Skater Joker / neutral
Кадр: full_body, фон: neuro_lab.
**Три эскиза линии за пять минут; можно остановиться.**
- Попробую один эскиз, потом посмотрю. → `challenge` (apply, +2)
- Не стану, вдруг будет смешно. → `misread` (premature, +0)
- Пока не принимаю решение; сохраню выясненные условия. → `end_exit` (exit, +0)

### misread — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Мы ещё не разобрали последствия. Первый оказался кривее задуманного.**
- Учту это. Попробую один эскиз, потом посмотрю. → `challenge` (recover, +1)
- Не меняю решение. → `end_weak` (maintain, +0)
- Остановлюсь, пока не уверен в решении. → `end_exit` (exit, +0)

### challenge — Skater Joker / suspicious
Кадр: full_body, фон: neuro_lab.
**Первый оказался кривее задуманного.**
- Сделаю второй, изменив одну деталь. → `end_done` (resolve, +2)
- Оставлю прежнее решение, новую деталь учитывать не буду. → `reconsider` (premature, +0)
- Возьму паузу или закончу разговор без нового обязательства. → `end_exit` (exit, +0)

### reconsider — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Новая деталь влияет на решение. Небольшая проба помогает действовать при неопределённости.**
- Сделаю второй, изменив одну деталь. → `end_done` (recover, +1)
- Оставлю решение без изменения. → `end_weak` (maintain, +0)
- Сохраню ситуацию и вернусь позже. → `end_exit` (exit, +0)

### end_done — Skater Joker / happy
Кадр: full_body, фон: neuro_lab.
**Есть два эскиза и наблюдение о методе.**
**Исход:** resolved
Проверяемый итог: Есть два эскиза и наблюдение о методе.

### end_weak — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Разговор завершён до проверки важной детали.**
**Исход:** unresolved
Решение осталось без нужной проверки. Небольшая проба помогает действовать при неопределённости.

### end_exit — The Terminal / neutral
Кадр: terminal_device, фон: terminal_dark.
**Ты завершил разговор без нового обязательства.**
**Исход:** qualified_exit
Выход допустим; если цель требует данных, вернись к проверке позже.
