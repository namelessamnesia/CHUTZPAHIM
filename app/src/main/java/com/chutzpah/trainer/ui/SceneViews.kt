package com.chutzpah.trainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chutzpah.trainer.data.Catalog
import com.chutzpah.trainer.data.VisualTheme
import com.chutzpah.trainer.engine.Attempt
import com.chutzpah.trainer.engine.SceneNode
import com.chutzpah.trainer.engine.Scenario

fun focusedActor(graph: Scenario, node: SceneNode?, attempt: Attempt?): String? =
    node?.speaker ?: attempt?.history?.lastOrNull { it.speaker != null }?.speaker ?: graph.cast.firstOrNull()

/** Stable cast ordering; a new speaker can enter the shot, but emotion changes do not move slots. */
fun stageCast(graph: Scenario, node: SceneNode?, attempt: Attempt?): List<String> {
    val speaker = focusedActor(graph, node, attempt)
    if (graph.layout !in setOf("ensemble", "memory")) return listOfNotNull(speaker)
    val priority = (listOfNotNull(speaker) + node?.updates?.keys.orEmpty() + graph.cast).distinct()
    val max = if (node?.shot == "two_shot" || graph.layout == "memory") 2 else 3
    val selected = priority.take(max).toSet()
    return graph.cast.filter { it in selected }
}

@Composable
fun StageScene(graph: Scenario, node: SceneNode?, attempt: Attempt?, catalog: Catalog, height: Dp) {
    val visible = stageCast(graph, node, attempt)
    val actors = visible.mapNotNull { id -> catalog.characters.firstOrNull { it.id == id } }
    val focus = focusedActor(graph, node, attempt)
    val group = graph.layout in setOf("ensemble", "memory")
    val embedded = actors.any { it.backgroundEmbedded }
    val background = node?.background ?: actors.firstOrNull()?.defaultBackground
    val visuals = catalog.visuals
    val location = visuals.locations[background]
    val stageModifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(if (group) 18.dp else 8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Embedded city photos retain their baked-in background; never cut them out or stretch them.
        val foreground: @Composable BoxScope.() -> Unit = {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                actors.forEach { actor -> key(actor.id) {
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ActorSprite(actor, attempt?.actors?.get(actor.id)?.emotion ?: "neutral", visuals,
                            Modifier.weight(1f).fillMaxWidth(), fullStage = true)
                        Surface(color = if (actor.id == node?.speaker || actor.id == focus && !group) Color(0xFF33483F) else Color(0xFF25292E),
                            shape = RoundedCornerShape(20.dp)) {
                            Text(actor.name, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = Color(0xFFF0F2ED), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } }
            }
        }
        if (group || embedded) {
            Backdrop(visuals, if (embedded) null else background, stageModifier, foreground)
        } else Box(stageModifier, content = foreground)
        if (group) {
            val others = graph.cast.filterNot { it in visible }.map { id -> catalog.characters.firstOrNull { it.id == id }?.name ?: id }
            if (others.isNotEmpty()) Text("Также в разговоре: ${others.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall)
            if (location != null && visuals.background(background) == null) Text("${location.name} · временный фон",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ConversationScene(graph: Scenario, node: SceneNode?, attempt: Attempt?, catalog: Catalog, theme: VisualTheme) {
    val isChat = graph.layout == "group_chat"
    val actors = graph.cast.mapNotNull { id -> catalog.characters.firstOrNull { it.id == id } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetArt(if (isChat) "assets/11_violet_cloud_emotions/dialogue.webp" else "assets/10_notifications_dialogue/notice_person.webp",
                        Modifier.size(44.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (isChat) "Групповой чат" else "Обсуждение публикации", style = MaterialTheme.typography.titleMedium)
                        Text("${actors.size} участника", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    actors.forEach { actor ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            ActorSprite(actor, "neutral", catalog.visuals, Modifier.size(46.dp), maxPixels = 128)
                            Text(actor.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        val messages = attempt?.history.orEmpty().filter { it.speaker != null }.takeLast(if (isChat) 5 else 3)
        messages.forEach { message ->
            val actor = actors.firstOrNull { it.id == message.speaker }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (actor != null) ActorSprite(actor, "neutral", catalog.visuals, Modifier.size(46.dp), maxPixels = 128)
                Surface(shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier.weight(1f), color = if (theme.light) MaterialTheme.colorScheme.surface else Color(0xFF34323F)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(actor?.name ?: message.speaker.orEmpty(), color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium)
                        Text(message.line, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (node?.speaker == null && !node?.line.isNullOrBlank()) SpeechPanel(node, theme)
        else node?.observation?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun SpeechPanel(node: SceneNode?, theme: VisualTheme) {
    if (node == null) return
    if (node.speaker == "terminal") {
        TexturePanel("assets/06_hardware_display_transport/display_extra_wide.webp", Modifier.fillMaxWidth()) {
            Text(node.line, Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF12181B)).padding(10.dp), color = Color(0xFFD0F3AB),
                fontFamily = fontFamily("04_terminal"), style = MaterialTheme.typography.bodyLarge)
        }
    } else Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(node.line, style = MaterialTheme.typography.bodyLarge)
            node.observation?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
        }
    }
}
