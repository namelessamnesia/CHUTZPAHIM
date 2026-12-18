# Навигация по репозиторию
Это пакет материалов, не готовый Android-проект. Первоначально 1386 файлов. Начинай с CLAUDE.md, PROGRESS.md и ROADMAP_REPO.md. START_HERE.md содержит исходные правила контента и рендера; старые инструкции про ZIP/CI заменены CLAUDE.md.

| Путь | Назначение |
|---|---|
| content/full_pack_summary.json | актуальные числа |
| content/full_character_registry.json | точные кадры, fallback |
| content/full_mission_index.json | графы и концепты |
| content/asset_backlog.json | недостающие ресурсы |
| content/dialogues/ | 153 исходных графа |
| content/social/ | групповые графы, контракт, UI |
| content/city/ | городские концепты и NPC |
| content/ui/ | привязки UI |
| assets/characters/, assets/new_npc/, assets/sprites/ | кадры персонажей |
| assets/character_emotions/, assets/sheets/, assets/references/ | дополнительные материалы и исходники; проверять назначение по реестру |
| assets/01_*–12_*, assets/backgrounds/, fonts/ | UI, фоны, шрифты |
| design/ | визуальные макеты, манифесты, прототипы |
| docs/, handoff/, MASTER_PROMPT.md | исходное ТЗ и история; открывать по задаче |
| tools/ | существующие валидаторы; не запускать prepare_assets.py повторно |
| licenses/ | проверка прав |

`python tools/repo_inventory.py` выводит компактную сводку без чтения изображений. Исходные файлы сохранены без изменений; исходные контрольные суммы в REPO_ORIGINAL.sha256. Старые документы могут содержать устаревшие цифры и требования ZIP — не применять их к текущей поставке.
