# Актуальное обновление — COMPLETE PACK
**Это объединённый handoff, не Android/APK.** Начинать с START_HERE.md. Текущие данные: 78 персонажей (77 с арт-кадрами), 763 отдельных кадра, 61 полный набор из 12 кадров, 173 недостающих состояния, 172 UI, 10 TTF, 10 существующих фонов. В каталоге 229 сценарных единиц: 166 графов и 63 концепта. 18 новых фонов, парные/сидячие позы, недостающие иконки — backlog. Новое разрешение ассетов: content/full_character_registry.json > прежние lookup и manifest. Оригинальные графы не изменялись.

PASS legacy validator: 153 графа, 2008 узлов; 169 исторических классических файлов. PASS full validator: SHA-256 763 кадров, ссылки ассетов/UI/шрифтов/фонов, 229 записей каталога, 13 social графов и 130 узлов. Android/визуальная QA не проводились.

---
## История прежней версии (старые числа и статусы)

# v0.3.2 — объединённый архив, фактическая проверка

FULL: visual files/hash verified
PASS: asset metadata 169 exact 169 fallback 155 terminal states without art 12 characters 28 backgrounds 10 Pillow True
PASS: dialogue {'missions': 153, 'nodes': 2008, 'choices': 3667, 'ends': 558, 'score_states': 12317}
Decision ranges: normal 2 7 boss [('B01', 5), ('B02', 5), ('B03', 6), ('B04', 8), ('B05', 7), ('B06', 10), ('B07', 8), ('B08', 8), ('B09', 8), ('B10', 20)]
Android and visuals NOT tested.

Все бинарники включены; дополнительный ZIP не нужен. Android не собран.

# v0.3.1 — проверка раздельной поставки

CORE-only проверка:
```
CORE-ONLY: binary validation skipped
PASS: asset metadata 169 exact 169 fallback 155 terminal states without art 12 characters 28 backgrounds 10 Pillow True
PASS: dialogue {'missions': 153, 'nodes': 2008, 'choices': 3667, 'ends': 558, 'score_states': 12317}
Decision ranges: normal 2 7 boss [('B01', 5), ('B02', 5), ('B03', 6), ('B04', 8), ('B05', 7), ('B06', 10), ('B07', 8), ('B08', 8), ('B09', 8), ('B10', 20)]
Android and visuals NOT tested.
```

Извлечение отдельного ASSETS и полная проверка на копии CORE:
```
PASS: attached CHUTZPAH_ASSETS_v0.3.1 239 verified files
FULL: visual files/hash verified
PASS: asset metadata 169 exact 169 fallback 155 terminal states without art 12 characters 28 backgrounds 10 Pillow True
PASS: dialogue {'missions': 153, 'nodes': 2008, 'choices': 3667, 'ends': 558, 'score_states': 12317}
Decision ranges: normal 2 7 boss [('B01', 5), ('B02', 5), ('B03', 6), ('B04', 8), ('B05', 7), ('B06', 10), ('B07', 8), ('B08', 8), ('B09', 8), ('B10', 20)]
Android and visuals NOT tested.
```

При конвертации всех 223 исходных PNG проверено попиксельное совпадение alpha-канала и размера. Для WebP RGB с потерями, исходники не изменены. Все 153 сценария сохранены. Android, качество отображения, CI и APK не тестировались (исходников нет).

# Отчёт v0.3.0 — фактически запущенный тест

PASS: assets 169 exact 169 fallback 155 terminal states without art 12 characters 28 backgrounds 10 Pillow True
PASS: dialogue {'missions': 153, 'nodes': 2008, 'choices': 3667, 'ends': 558, 'score_states': 12317}
Decision ranges: normal 2 7 boss [('B01', 5), ('B02', 5), ('B03', 6), ('B04', 8), ('B05', 7), ('B06', 10), ('B07', 8), ('B08', 8), ('B09', 8), ('B10', 20)]
Android and visuals NOT tested.


- Проверены PNG: размер, альфа-границы, SHA-256.
- Проверены 153 JSON-графа, все достижимые узлы, концовки при фактическом счёте, отсутствие циклов и ссылки.
- Уникальные score states = комбинации узла, балла, количества решений, не все возможные истории из-за объединения эквивалентных состояний.
- Не проверены Android, отрисовка, эмоциональный арт, runtime, GitHub Actions и человеческое прохождение.
