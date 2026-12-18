package com.chutzpah.trainer.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chutzpah.trainer.data.Catalog
import com.chutzpah.trainer.data.Mission
import com.chutzpah.trainer.data.PlayerProgress
import com.chutzpah.trainer.data.ProgressStore
import com.chutzpah.trainer.engine.Scenario
import com.chutzpah.trainer.engine.GameProgress
import com.chutzpah.trainer.engine.DialogueEngine
import com.chutzpah.trainer.engine.TrainingProfile
import com.chutzpah.trainer.engine.neuroGames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private val TerminalColors = darkColorScheme(
    primary = Color(0xFFC8D8AA),
    onPrimary = Color(0xFF202919),
    background = Color(0xFF15191B),
    surface = Color(0xFF202628),
    onSurface = Color(0xFFE3E8DF),
    secondary = Color(0xFFB1C2C1),
)

@Composable
fun ChutzpahApp(store: ProgressStore, loadCatalog: suspend () -> Catalog, loadScenario: suspend (Mission) -> Scenario) {
    MaterialTheme(colorScheme = TerminalColors, typography = visualTypography()) {
        var catalog by remember { mutableStateOf<Catalog?>(null) }
        var loadError by remember { mutableStateOf(false) }
        var reload by remember { mutableStateOf(0) }
        var storageError by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        val progressFlow = remember(store) {
            store.progress.catch { error ->
                if (error is CancellationException) throw error
                storageError = true
                emit(PlayerProgress())
            }
        }
        val progress by progressFlow.collectAsStateWithLifecycle(initialValue = PlayerProgress())
        val gameFlow = remember(store) {
            store.game.catch { error ->
                if (error is CancellationException) throw error
                storageError = true
            }
        }
        val game by gameFlow.collectAsStateWithLifecycle(initialValue = null)
        LaunchedEffect(reload) {
            loadError = false
            try {
                val loaded = loadCatalog()
                try {
                    store.migrateTraining { id -> loaded.mission(id)?.takeIf { it.playable }?.let { DialogueEngine(loadScenario(it)) } }
                } catch (error: CancellationException) { throw error }
                catch (_: Exception) { storageError = true }
                catalog = loaded
            }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { loadError = true }
        }
        fun save(operation: suspend () -> Unit) {
            scope.launch {
                try { operation() }
                catch (error: CancellationException) { throw error }
                catch (_: Exception) { snackbar.showSnackbar("Не удалось сохранить изменения") }
            }
        }
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val home = entry?.destination?.route == "home" || entry == null
        val playing = entry?.destination?.route in setOf("play/{id}", "arenaPlay/{id}")

        ProvideVisuals(progress.reduceMotion) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                if (playing) Spacer(Modifier.statusBarsPadding())
                else Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 4.dp, start = 16.dp, end = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!home) ArtworkIcon("assets/04_lime_pixel_keycaps/back.webp", "Назад") { nav.popBackStack() }
                        Text("CHUTZPAH", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = if (playing) 0.dp else 16.dp)) {
                if (storageError) Text("Сохранения недоступны. Перезапустите приложение.")
                val loaded = catalog
                if (loaded == null) {
                    if (loadError) {
                        Text("Не удалось прочитать локальный каталог.")
                        Button(onClick = { reload++ }) { Text("Повторить") }
                    } else CircularProgressIndicator()
                } else {
                    NavHost(
                        navController = nav,
                        startDestination = "home",
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                    ) {
                        composable("home") {
                            Home(loaded, progress, game, navigate = { nav.navigate(it) })
                        }
                        composable("campaign") {
                            MissionList(loaded, game) { nav.navigate("mission/${it.id}") }
                        }
                        composable(
                            "mission/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { back ->
                            val mission = loaded.mission(back.arguments?.getString("id"))
                            if (mission == null) Text("Миссия не найдена.")
                            else MissionDetail(loaded, mission, progress.bookmarkedMissionId == mission.id, !storageError && game != null,
                                game, play = { nav.navigate("play/${mission.id}") },
                                toggleFavorite = { save { store.toggleFavorite(mission.id) } }) {
                                save { store.bookmarkMission(if (progress.bookmarkedMissionId == mission.id) null else mission.id) }
                            }
                        }
                        composable("play/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val mission = loaded.mission(back.arguments?.getString("id"))
                            val savedGame = game
                            if (mission == null || !mission.playable) Text("Прохождение недоступно.")
                            else if (savedGame == null) {
                                if (storageError) Text("Не удалось загрузить сохранения.") else CircularProgressIndicator()
                            } else if (!mission.available(savedGame.completedIds) && mission.id !in savedGame.attempts) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Сначала завершите предыдущие тренировки.")
                                    Button(onClick = { nav.popBackStack() }) { Text("Назад") }
                                }
                            } else PlayScreen(mission, loaded, savedGame, store, loadScenario, !storageError, progress.visualTheme) { nav.popBackStack() }
                        }
                        composable("modes") {
                            game?.let { ModesScreen(loaded, it) { route -> nav.navigate(route) } }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("arena") {
                            game?.let { ArenaScreen(loaded, it, store, !storageError) { id -> nav.navigate("arenaPlay/$id") } }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("arenaPlay/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val mission = loaded.mission(back.arguments?.getString("id"))
                            val saved = game
                            val arena = saved?.arena
                            if (mission == null || saved == null || arena == null || mission.id !in arena.missionIds ||
                                (arena.currentId != mission.id && arena.attempts[mission.id]?.finished != true)) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Раунд недоступен.")
                                    Button({ nav.popBackStack() }) { Text("К серии") }
                                }
                            } else PlayScreen(mission, loaded, saved, store, loadScenario, !storageError,
                                progress.visualTheme, arenaToken = arena.token) { nav.popBackStack() }
                        }
                        composable("practice/{mode}", arguments = listOf(navArgument("mode") { type = NavType.StringType })) { back ->
                            game?.let { saved ->
                                ModeCaseList(loaded, saved, back.arguments?.getString("mode").orEmpty(),
                                    open = { nav.navigate("modeCase/$it") }, openMission = { nav.navigate("mission/$it") })
                            }
                        }
                        composable("modeCase/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val saved = game
                            val case = loaded.modeCases.firstOrNull { it.id == back.arguments?.getString("id") }
                            if (case == null || saved == null || !case.available(saved.completedIds)) Text("Тренировка ещё недоступна.")
                            else ModeCaseScreen(case, loaded, saved, store, loadScenario, !storageError)
                        }
                        composable("neuro") {
                            game?.let { saved ->
                                NeuroLabScreen(loaded, saved, open = { nav.navigate("neuroGame/$it") },
                                    openMission = { nav.navigate("mission/$it") })
                            } ?: Text("Загрузка прогресса…")
                        }
                        composable("neuroGame/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val saved = game
                            val exercise = neuroGames.firstOrNull { it.id == back.arguments?.getString("id") }
                            if (saved == null || exercise == null || !exercise.available(saved.completedIds)) Text("Упражнение ещё недоступно.")
                            else NeuroGameScreen(exercise, loaded, saved, store, !storageError)
                        }
                        composable("studio") {
                            game?.let { StudioList(loaded, it, { id -> nav.navigate("studioCase/$id") }, { id -> nav.navigate("mission/$id") }) }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("studioCase/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val saved = game
                            val case = loaded.studioPack.cases.firstOrNull { it.id == back.arguments?.getString("id") }
                            if (saved == null || case == null || !case.available(saved.completedIds)) Text("Упражнение недоступно.")
                            else StudioScreen(case, saved, store, !storageError)
                        }
                        composable("life") {
                            game?.let { LifeList(loaded, it, !storageError) { id -> nav.navigate("lifeEntry/$id") } }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("lifeEntry/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val saved = game
                            val id = back.arguments?.getString("id")
                            if (saved == null) Text("Загрузка прогресса…")
                            else if (id == "new" && saved.lifeEntries.size < com.chutzpah.trainer.engine.DIARY_LIMIT)
                                LifeEditor(loaded, null, store, !storageError) { nav.popBackStack() }
                            else saved.lifeEntries.firstOrNull { it.id == id }?.let { record ->
                                LifeEditor(loaded, record, store, !storageError) { nav.popBackStack() }
                            } ?: Text("Запись недоступна.")
                        }
                        composable("archive") {
                            game?.let { ArchiveList(loaded, it) { id -> nav.navigate("archiveCard/$id") } }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("archiveCard/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val saved = game
                            val card = loaded.archive.cards.firstOrNull { it.id == back.arguments?.getString("id") }
                            if (saved == null || card == null) Text("Статья недоступна.")
                            else ArchiveDetail(loaded, card, saved, !storageError,
                                { save { store.toggleArchive(loaded.archive, card.id) } }, { id -> nav.navigate("mission/$id") })
                        }
                        composable("characters") { CharacterList(loaded) { nav.navigate("character/${it.id}") } }
                        composable("character/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { back ->
                            val actor = loaded.characters.firstOrNull { it.id == back.arguments?.getString("id") }
                            if (actor == null) Text("Персонаж не найден.")
                            else LazyColumn { item { CharacterGallery(actor, loaded.visuals) } }
                        }
                        composable("profile") {
                            game?.let { ProfileScreen(loaded, it, progress) { route -> nav.navigate(route) } }
                                ?: Text("Загрузка прогресса…")
                        }
                        composable("history") {
                            game?.let { HistoryScreen(loaded, it) { id -> nav.navigate("mission/$id") } }
                        }
                        composable("review") {
                            game?.let { ReviewScreen(loaded, it) { id -> nav.navigate("mission/$id") } }
                        }
                        composable("favorites") {
                            game?.let { FavoritesScreen(loaded, it) { id -> nav.navigate("mission/$id") } }
                        }
                        composable("settings") {
                            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Heading("Настройки")
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Уменьшить движение", Modifier.weight(1f))
                                    Switch(checked = progress.reduceMotion, enabled = !storageError, onCheckedChange = { value ->
                                        save { store.setReduceMotion(value) }
                                    })
                                }
                                Text("Отключает плавную смену кадров.")
                                ThemePicker(loaded.visuals, progress.visualTheme, !storageError) { value ->
                                    save { store.setVisualTheme(value) }
                                }
                                Text("Приложение не требует подключения к интернету.")
                                BackupControls(store, loaded, loadScenario, !storageError && game != null)
                                Spacer(Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun Home(catalog: Catalog, progress: PlayerProgress, game: GameProgress?, navigate: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                Backdrop(catalog.visuals, "terminal_dark", Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))) {
                    AssetArt(catalog.visuals.terminal["neutral"], Modifier.align(Alignment.TopCenter).size(192.dp), maxPixels = 512)
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(92.dp).padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center) {
                        AssetArt("assets/06_hardware_display_transport/display_extra_wide.webp", Modifier.fillMaxSize(), maxPixels = 768)
                        Text("CHUTZPAH", color = Color(0xFFBBDD91), fontFamily = fontFamily("05_matrix"),
                            style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }
        val active = game?.attempts?.values?.lastOrNull { !it.finished }
        if (active != null) item {
            Button(onClick = { navigate("play/${active.missionId}") }, modifier = Modifier.fillMaxWidth()) {
                Text("Продолжить диалог: ${catalog.mission(active.missionId)?.title ?: active.missionId}")
            }
        }
        val saved = catalog.mission(progress.bookmarkedMissionId)
        if (saved != null) item {
            Button(onClick = { navigate("mission/${saved.id}") }, modifier = Modifier.fillMaxWidth()) {
                Text("Закладка: ${saved.title}")
            }
        }
        item {
            MenuButton("Кампания", "${catalog.availableCount(game?.completedIds.orEmpty())} доступны · ${catalog.playableCount} тренировок", "assets/02_plush_crystal/plush_home.webp") {
                navigate("campaign")
            }
        }
        item {
            MenuButton("Персонажи", "${catalog.characters.size} NPC · ${catalog.characters.count { it.group == "social" }} социальных", "assets/09_frosted_neon_rgb/brain.webp") {
                navigate("characters")
            }
        }
        item { MenuButton("Режимы", "7 дополнительных режимов", "assets/09_frosted_neon_rgb/brain.webp") { navigate("modes") } }
        item { MenuButton("NeuroLab", "12 упражнений · внимание, память и мышление", "assets/09_frosted_neon_rgb/brain.webp") { navigate("neuro") } }
        item { MenuButton("The Archive", "Понятия, источники и биографии", "assets/11_violet_cloud_emotions/dialogue.webp") { navigate("archive") } }
        item { MenuButton("Повторение", "Тренировки и рекомендации", "assets/11_violet_cloud_emotions/dialogue.webp") { navigate("review") } }
        item { MenuButton("Профиль", game?.let { "Уровень ${TrainingProfile(it, catalog).level} · ${TrainingProfile(it, catalog).xp} XP" } ?: "Локальные сохранения", "assets/05_mechanical_keycap_variants/glossy_chart_red.webp") { navigate("profile") } }
        item { MenuButton("Настройки", "Оформление и доступность", "assets/08_charcoal_inset/settings.webp") { navigate("settings") } }
        item { Text("Версия 0.5.2", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun MenuButton(title: String, info: String, art: String? = null, action: () -> Unit) {
    Card(onClick = action, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (art != null) AssetArt(art, Modifier.size(56.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(info, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

private fun groupName(group: String): String = when (group) {
    "classic" -> "Классика"
    "city" -> "Город"
    "social" -> "Социальные ситуации"
    else -> group
}

private fun categoryName(category: String?): String = when (category) {
    "main" -> "Основная"
    "alternate" -> "Альтернативная"
    "boss" -> "Босс"
    "bonus" -> "Бонусная"
    "expansion" -> "Дополнительная"
    "social" -> "Социальная"
    "concept" -> "Концепция"
    else -> "Тренировка"
}

@Composable
private fun MissionList(catalog: Catalog, game: GameProgress?, open: (Mission) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var chapter by rememberSaveable { mutableStateOf(0) }
    var categoryOpen by remember { mutableStateOf(false) }
    var chapterOpen by remember { mutableStateOf(false) }
    val completed = game?.completedIds.orEmpty()
    val filters = linkedMapOf("all" to "Все", "available" to "Доступные", "completed" to "Пройденные",
        "main" to "Основные", "alternate" to "Альтернативные", "boss" to "Боссы",
        "bonus" to "Бонусные", "expansion" to "Дополнительные", "social" to "Социальные", "concept" to "Концепции")
    val filtered = remember(catalog, search, filter, chapter, completed) {
        catalog.missions.filter { mission ->
            val query = mission.title.contains(search, true) || mission.id.contains(search, true)
            val matches = when (filter) {
                "all" -> true
                "available" -> mission.available(completed)
                "completed" -> mission.id in completed
                else -> mission.category == filter
            }
            query && matches && (chapter == 0 || mission.chapter == chapter)
        }
    }
    Column {
        Heading("Кампания")
        Text("${completed.size} из ${catalog.playableCount} тренировок пройдено",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Найти миссию") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                OutlinedButton({ categoryOpen = true }, modifier = Modifier.fillMaxWidth()) { Text(filters.getValue(filter)) }
                DropdownMenu(categoryOpen, { categoryOpen = false }) {
                    filters.forEach { (key, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { filter = key; categoryOpen = false }) }
                }
            }
            Box(Modifier.weight(1f)) {
                OutlinedButton({ chapterOpen = true }, modifier = Modifier.fillMaxWidth()) { Text(if (chapter == 0) "Все главы" else "Глава $chapter") }
                DropdownMenu(chapterOpen, { chapterOpen = false }) {
                    (0..10).forEach { value -> DropdownMenuItem(text = { Text(if (value == 0) "Все главы" else "Глава $value") },
                        onClick = { chapter = value; chapterOpen = false }) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) Text("Ничего не найдено")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { mission ->
                val active = game?.attempts?.get(mission.id)
                val status = when {
                    !mission.playable -> "Концепция"
                    active?.finished == false -> "В процессе"
                    mission.id in completed -> "Пройдена"
                    active?.finished == true -> "Нужен повтор"
                    mission.available(completed) -> "Доступна"
                    else -> "Закрыта"
                }
                val chapterText = mission.chapter?.let { "Гл. $it · " }.orEmpty()
                MenuButton(mission.title, "${mission.id} · $chapterText${categoryName(mission.category)} · $status",
                    if (mission.playable && !mission.available(completed) && active == null) "assets/08_charcoal_inset/lock.webp" else null) { open(mission) }
            }
        }
    }
}

@Composable
private fun MissionDetail(catalog: Catalog, mission: Mission, marked: Boolean, canSave: Boolean, game: GameProgress?,
    play: () -> Unit, toggleFavorite: () -> Unit, toggleBookmark: () -> Unit) {
    val unmet = mission.unmet(game?.completedIds.orEmpty())
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Heading(mission.title)
            Text("${mission.id} · ${categoryName(mission.category)}${mission.chapter?.let { " · Глава $it" }.orEmpty()}")
        }
        if (mission.playable) {
            if (unmet.isNotEmpty() && game?.attempts?.containsKey(mission.id) != true) {
                item { Text("Для открытия завершите:", style = MaterialTheme.typography.titleMedium) }
                unmet.forEach { id -> item { Text("$id — ${catalog.mission(id)?.title ?: id}") } }
            } else item {
                Button(onClick = play, enabled = canSave) {
                    Text(when (game?.attempts?.get(mission.id)?.finished) {
                        true -> "Разбор / повторить"
                        false -> "Продолжить"
                        null -> "Начать"
                    })
                }
            }
            game?.bestPoints?.get(mission.id)?.let { points -> item { Text("Лучший результат: $points очков") } }
            game?.practice?.get(mission.id)?.let { practice -> item {
                Text("Прохождений: ${practice.attempts} · XP: ${TrainingProfile(requireNotNull(game), catalog).missionXp(mission.id)}")
                practice.bestPercent?.let { Text("Лучшая оценка: $it%") }
            } }
        } else item { Text("Концепция. Готового сценария пока нет.") }
        item {
            OutlinedButton(onClick = toggleFavorite, enabled = canSave) {
                Text(if (mission.id in game?.favoriteMissionIds.orEmpty()) "Убрать из избранного" else "В избранное")
            }
            Button(onClick = toggleBookmark, enabled = canSave) {
                Text(if (marked) "Убрать закладку" else "Сохранить миссию")
            }
        }
    }
}

@Composable
private fun CharacterList(catalog: Catalog, open: (com.chutzpah.trainer.data.CharacterEntry) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    val filtered = remember(catalog, search) {
        catalog.characters.filter { it.name.contains(search, true) || it.id.contains(search, true) || groupName(it.group).contains(search, true) }
    }
    Column {
        Heading("Персонажи")
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Найти персонажа или группу") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        Text("Выберите персонажа для просмотра выражений.", style = MaterialTheme.typography.bodySmall)
        if (filtered.isEmpty()) Text("Ничего не найдено")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { actor ->
                Card(onClick = { open(actor) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActorSprite(actor, "neutral", catalog.visuals, Modifier.size(72.dp), maxPixels = 160)
                        Column(Modifier.weight(1f)) {
                            Text(actor.name, style = MaterialTheme.typography.titleMedium)
                            Text("${groupName(actor.group)} · ${actor.exactFrames.size} кадров")
                        }
                    }
                }
            }
        }
    }
}
