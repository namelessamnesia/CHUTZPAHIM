# Матрица требований
Статусы: SPEC — описание есть, не реализовано; DRAFT — черновой материал; DONE — проверено. Нельзя менять SPEC в DONE за наличие текста.

| ID | Требование | Статус | Доказательство |
|---|---|---|---|
| R01 | CHUTZPAH, Android 15, русский UI, сохранить старый код/данные | SPEC | MASTER_PROMPT |
| R02 | 10 глав, 60+60+10 | SPEC | campaign.json, CAMPAIGN.md |
| R03 | 10 бонусов, 5 новых NPC | SPEC | bonus_missions.json |
| R04 | 14 NPC, 24 состояния на каждого, Terminal | DRAFT | characters.json, assets.json; 156 PNG, пробелы |
| R05 | Terminal как физическое интерактивное меню с эмоциями | SPEC | 09_terminal_home.png |
| R06 | 10 фонов, переключение и 2.5D/3D | DRAFT | backgrounds.json; файлы есть, UI нет |
| R07 | 7 режимов, 12 NeuroLab | SPEC | GAME_DESIGN.md |
| R08 | 40 уровней, 8 рангов, 14 навыков, 100 баллов | SPEC | GAME_DESIGN.md |
| R09 | Единые движки, JSON, нелинейность, сохранение | DRAFT | demo_dialogue.json (данные) |
| R10 | Доказательные источники, архив, отсутствие выдуманных цитат | SPEC | SOURCES.md |
| R11 | Offline, импорт/экспорт, replay, доступность | SPEC | MASTER_PROMPT |
| R12 | GitHub браузер + Gradle wrapper + APK workflow | SPEC | GITHUB_BUILD.md; код отсутствует |
| R13 | Полный ZIP после каждой итерации, обновляемые журналы | DONE | текущий handoff, манифест |
| R14 | Никакой потери существующих функций и контента | SPEC | проверить при получении исходников |
| R15 | Не использовать мимику как детектор лжи; оценка навыков, не диагноз | SPEC | MASTER_PROMPT |
| R16 | Тесты графов, ассетов, офлайн, миграции, сборки | DRAFT | проверка пакета в TEST_REPORT; Android не тестировался |

| R17 | Использовать готовые 156 PNG, lookup и каталог; запрет повторной нарезки | DONE (пакет); SPEC (Android) | ASSET_INTEGRATION, sprite_lookup.json |
| R18 | Крупный план всех лиц, торс для Impulse/Shadow, стабильный pivot, постановка всех 140 сцен | SPEC | SCENE_DIRECTION, scene_direction.json |
| R19 | 17 референсов, сохранение исходных паков и read-only проверка | DONE (пакет) | assets/references, tools/validate_package.py |


## Доп. требования v0.2.0
- [x] Зафиксировано правило false impression / внешность не равна характеру.
- [x] Добавлены 13 новых персонажей-референсов и миссии к ним.
- [x] Зафиксирован ZIP-only workflow для GitHub.
- [x] Зафиксировано имя APK `CHUTZPAH_vX.Y.Z*.apk`.
- [ ] На этапах исходников необходимо реально производить `upload.zip` и именованный APK.

## v0.3.0
- Импорт 153 файлов из dialogue_index; все 28 actor ID, сцены и мимика.
- Сохранить идентификаторы, состояние, seed, историю, журнал, scores, условия разблокировки.
- При merge c более новым артом сохранить его lookup и manifest; сценарии не требуют повторной нарезки.
- Передавать полный ZIP, полный handoff и upload.zip при готовом Android; имя APK CHUTZPAH_vX.Y.Z.


## v0.3.1
- Двухархивная поставка. Bundle ID должен соответствовать content/asset_bundle.json, автоматически проверять sha256, размер/альфа. Не считать core-only тест полной проверкой.


## v0.3.2 — действует вместо требований раздельной поставки
- Полный единый ZIP с готовыми WebP/PNG, не повторять нарезку. При наличии реального Android-проекта дополнительно выдавать upload.zip для GitHub Actions.
