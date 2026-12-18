package com.chutzpah.trainer.ui

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chutzpah.trainer.R
import com.chutzpah.trainer.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Bounded, sampled, on-demand decode. No enumeration or preload of the character library. */
class LocalImages(private val assets: AssetManager) {
    private val cache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    suspend fun load(path: String, maxPixels: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "$path@$maxPixels"
        cache.get(key)?.let { return@withContext it }
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxPixels * 2) sample *= 2
            val decoded = assets.open(path).use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }?.asImageBitmap()
            if (decoded != null) cache.put(key, decoded)
            decoded
        } catch (_: java.io.IOException) { null }
        catch (_: IllegalArgumentException) { null }
    }
}

val LocalImageLoader = staticCompositionLocalOf<LocalImages> { error("Missing local image loader") }
val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun ProvideVisuals(reduceMotion: Boolean, content: @Composable () -> Unit) {
    val assets = LocalContext.current.assets
    val loader = remember(assets) { LocalImages(assets) }
    CompositionLocalProvider(LocalImageLoader provides loader, LocalReducedMotion provides reduceMotion, content = content)
}

@Composable
private fun assetBitmap(path: String?, size: Int): ImageBitmap? {
    val loader = LocalImageLoader.current
    val bitmap by produceState<ImageBitmap?>(null, path, size, loader) {
        value = path?.let { loader.load(it, size) }
    }
    return bitmap
}

@Composable
fun AssetArt(path: String?, modifier: Modifier = Modifier, description: String? = null,
    maxPixels: Int = 384, scale: ContentScale = ContentScale.Fit) {
    val bitmap = assetBitmap(path, maxPixels)
    if (bitmap != null) Image(bitmap, description, modifier, contentScale = scale)
    else Box(modifier)
}

@Composable
fun ArtworkIcon(path: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bitmap = assetBitmap(path, 256)
    Box(modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap, null, Modifier.padding(3.dp).fillMaxSize(), contentScale = ContentScale.Fit)
        else Text(label.take(12), fontSize = 10.sp)
    }
}

fun fontFamily(id: String): FontFamily = when (id) {
    "01_pixel_text" -> FontFamily(Font(R.font.ch_01_pixel_text))
    "02_brick" -> FontFamily(Font(R.font.ch_02_brick, weight = FontWeight.Bold))
    "03_hybrid" -> FontFamily(Font(R.font.ch_03_hybrid))
    "04_terminal" -> FontFamily(Font(R.font.ch_04_terminal))
    "05_matrix" -> FontFamily(Font(R.font.ch_05_matrix))
    "06_circuit" -> FontFamily(Font(R.font.ch_06_circuit))
    "07_arcade" -> FontFamily(Font(R.font.ch_07_arcade, weight = FontWeight.Bold))
    "08_italic_pixel" -> FontFamily(Font(R.font.ch_08_italic_pixel, style = FontStyle.Italic))
    "10_grotesk_compact" -> FontFamily(Font(R.font.ch_10_grotesk_compact))
    else -> FontFamily(Font(R.font.ch_09_grotesk))
}

@Composable
fun visualTypography(body: String = "09_grotesk", title: String = "04_terminal"): Typography {
    val family = remember(body) { fontFamily(body) }
    val heading = remember(title) { fontFamily(title) }
    val base = Typography()
    return base.copy(
        headlineLarge = base.headlineLarge.copy(fontFamily = heading),
        headlineMedium = base.headlineMedium.copy(fontFamily = heading),
        titleLarge = base.titleLarge.copy(fontFamily = heading),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, fontSize = 17.sp, lineHeight = 23.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
}

@Composable
fun SceneTheme(theme: VisualTheme, content: @Composable () -> Unit) {
    val palette = if (theme.light) lightColorScheme(
        primary = Color(0xFF33544C), onPrimary = Color.White, background = Color(0xFFD4D5CF),
        surface = Color(0xFFF3F3EF), onBackground = Color(0xFF172322), onSurface = Color(0xFF172322),
        secondary = Color(0xFF425E58),
    ) else darkColorScheme(
        primary = Color(0xFFC5E89B), onPrimary = Color(0xFF26331B), background = Color(0xFF171A1D),
        surface = Color(0xFF292C31), onBackground = Color(0xFFF1F1EA), onSurface = Color(0xFFF1F1EA),
        secondary = Color(0xFFB4C3BB),
    )
    MaterialTheme(colorScheme = palette, typography = visualTypography(theme.font, theme.title)) {
        CompositionLocalProvider(LocalContentColor provides palette.onBackground, content = content)
    }
}

/** The supplied wide UI strips are three-sliced: rounded ends keep proportions,
 * only the middle texture may extend to fit wrapped Russian text. */
@Composable
fun TexturePanel(path: String, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val image = assetBitmap(path, 768)
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)) {
        if (image != null) Canvas(Modifier.matchParentSize()) {
            val dw = size.width.roundToInt().coerceAtLeast(1)
            val dh = size.height.roundToInt().coerceAtLeast(1)
            val cap = (image.width / 4).coerceAtLeast(1)
            val side = (cap.toFloat() * dh / image.height).roundToInt().coerceIn(1, maxOf(1, dw / 3))
            if (dw <= 2 * side || image.width <= 2 * cap) {
                drawImage(image, dstSize = IntSize(dw, dh))
            } else {
                drawImage(image, srcSize = IntSize(cap, image.height), dstSize = IntSize(side, dh))
                drawImage(image, srcOffset = IntOffset(cap, 0), srcSize = IntSize(image.width - 2*cap, image.height),
                    dstOffset = IntOffset(side, 0), dstSize = IntSize(dw - 2*side, dh))
                drawImage(image, srcOffset = IntOffset(image.width-cap, 0), srcSize = IntSize(cap, image.height),
                    dstOffset = IntOffset(dw-side, 0), dstSize = IntSize(side, dh))
            }
        }
        content()
    }
}

@Composable
fun TexturedAnswer(theme: VisualTheme, label: String, enabled: Boolean, index: Int? = null, action: () -> Unit) {
    TexturePanel(theme.path(theme.answer), Modifier.fillMaxWidth().heightIn(min = 52.dp)
        .alpha(if (enabled) 1f else .55f).clickable(enabled = enabled, role = Role.Button, onClick = action)) {
        val ink = if (theme.light) Color(0xFF152120) else Color(0xFFF4F5EF)
        val backing = if (theme.light) Color(0xFFF8F7EE).copy(alpha = .76f) else Color(0xFF121619).copy(alpha = .72f)
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp)).background(backing).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (index != null) Text(('A' + index).toString(), color = ink, fontFamily = fontFamily("04_terminal"))
            Text(label, color = ink, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        }
    }
}

private data class RenderedFrame(val path: String, val bitmap: ImageBitmap?, val info: FrameEntry?)

@Composable
fun ActorSprite(actor: CharacterEntry, emotion: String, visuals: VisualRegistry, modifier: Modifier = Modifier,
    fullStage: Boolean = false, maxPixels: Int = 768) {
    val loader = LocalImageLoader.current
    val resolved = actor.resolveFrame(emotion)
    val path = if (actor.id == "terminal") visuals.terminal[emotion] ?: visuals.terminal["neutral"] else resolved?.path
    val meta = actor.exactFrames.values.firstOrNull { it.path == path }
    val union = remember(actor) { SpriteGeometry.envelope(actor.exactFrames.values) }
    val profile = visuals.profiles[actor.id]?.scene
    val baseline = actor.group == "social" || actor.pose?.contains("standing") == true ||
        actor.pose?.contains("torso") == true || actor.pose?.contains("bust") == true ||
        profile?.shot?.contains("torso") == true || profile?.shot?.contains("full") == true
    var shown by remember(actor.id) { mutableStateOf<RenderedFrame?>(null) }
    LaunchedEffect(path, loader, maxPixels) {
        shown = path?.let { RenderedFrame(it, loader.load(it, maxPixels), meta) }
    }
    val duration = if (LocalReducedMotion.current) 0 else 220
    Crossfade(targetState = shown, modifier = modifier.semantics { contentDescription = actor.name },
        animationSpec = tween(duration), label = "expression") { frame ->
        val bitmap = frame?.bitmap
        if (frame == null || bitmap == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (path == null || frame != null) Text("Кадр недоступен", style = MaterialTheme.typography.bodySmall)
            }
        } else if (frame.info == null || union == null || !fullStage) {
            Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else Canvas(Modifier.fillMaxSize()) {
            val fit = SpriteGeometry.fit(frame.info, union, size.width, size.height,
                widthFraction = if (baseline || actor.backgroundEmbedded) .98f else profile?.visibleWidth ?: .76f,
                heightFraction = profile?.visibleHeight ?: .90f, baseline = baseline)
            if (fit != null) drawImage(bitmap, dstOffset = IntOffset(fit.x.roundToInt(), fit.y.roundToInt()),
                dstSize = IntSize(fit.width.roundToInt().coerceAtLeast(1), fit.height.roundToInt().coerceAtLeast(1)))
        }
    }
}

@Composable
fun Backdrop(visuals: VisualRegistry, id: String?, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val path = visuals.background(id)
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF41474A), Color(0xFF24282D))))) {
        if (path != null) AssetArt(path, Modifier.matchParentSize(), maxPixels = 1024, scale = ContentScale.Crop)
        content()
    }
}

private val emotionNames = mapOf(
    "neutral" to "Нейтральность", "happy" to "Радость", "joy" to "Радость", "laughing" to "Смех",
    "smug" to "Самодовольство", "confident" to "Уверенность", "confidence" to "Уверенность",
    "suspicious" to "Подозрительность", "skepticism" to "Скепсис", "sad" to "Печаль",
    "sadness" to "Печаль", "defeated" to "Уныние", "angry" to "Гнев", "anger" to "Гнев",
    "furious" to "Ярость", "shocked" to "Потрясение", "surprise" to "Удивление",
    "confused" to "Замешательство", "confusion" to "Замешательство", "nervous" to "Волнение",
    "annoyance" to "Раздражение", "thoughtful" to "Задумчивость", "empathy" to "Сочувствие",
)
fun emotionName(id: String): String = emotionNames[id] ?: id

@Composable
fun CharacterGallery(actor: CharacterEntry, visuals: VisualRegistry) {
    var emotion by remember(actor.id) { mutableStateOf("neutral") }
    var expanded by remember { mutableStateOf(false) }
    val emotions = (actor.requestedEmotions + actor.exactFrames.keys + actor.fallback.keys).distinct()
    val frame = actor.resolveFrame(emotion)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(actor.name, style = MaterialTheme.typography.headlineMedium)
        Backdrop(visuals, if (actor.backgroundEmbedded) null else actor.defaultBackground,
            Modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(18.dp))) {
            ActorSprite(actor, emotion, visuals, Modifier.fillMaxSize(), fullStage = true)
        }
        Box {
            OutlinedButton({ expanded = true }) { Text("Выражение: ${emotionName(emotion)}") }
            DropdownMenu(expanded, { expanded = false }) {
                emotions.forEach { key -> DropdownMenuItem(text = { Text(emotionName(key)) },
                    onClick = { emotion = key; expanded = false }) }
            }
        }
        when {
            actor.id == "terminal" -> Text("Панель эмоций из оригинального UI-пака; полный корпус пока в разработке.")
            frame == null -> Text("Оригинальный кадр отсутствует.")
            frame.requestedEmotion != frame.actualEmotion -> Text("Нет отдельного кадра: показано «${emotionName(frame.actualEmotion)}».")
        }
        Text("Готовых отдельных кадров: ${actor.exactFrames.size}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ThemePicker(visuals: VisualRegistry, selected: String, canSave: Boolean, choose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Оформление диалогов", style = MaterialTheme.typography.titleMedium)
        Box {
            OutlinedButton({ open = true }, enabled = canSave, modifier = Modifier.fillMaxWidth()) {
                Text(visuals.themes[selected]?.name ?: "Автоматически по сцене")
            }
            DropdownMenu(open, { open = false }) {
                DropdownMenuItem(text = { Text("Автоматически по сцене") }, onClick = { choose("auto"); open = false })
                visuals.themes.forEach { (key, theme) -> DropdownMenuItem(text = { Text(theme.name) },
                    onClick = { choose(key); open = false }) }
            }
        }
    }
}
