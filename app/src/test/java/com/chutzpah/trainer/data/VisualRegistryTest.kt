package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.DialogueEngine
import com.chutzpah.trainer.engine.ScenarioReader
import com.chutzpah.trainer.ui.stageCast
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.awt.Font

class VisualRegistryTest {
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private val assets = File(requireNotNull(System.getProperty("chutzpah.assets")))
    private val fonts = File(requireNotNull(System.getProperty("chutzpah.fonts")), "font")
    private val catalog = CatalogReader.read { File(content, it).readText() }

    @Test fun packagedArtMatchesRegistryAndIncludesOnlyRuntimeSources() {
        var count = 0
        for (actor in catalog.characters) for (frame in actor.exactFrames.values) {
            val file = File(assets, frame.path)
            assertTrue(frame.path, file.isFile)
            assertEquals(frame.path, frame.sha256, MessageDigest.getInstance("SHA-256")
                .digest(file.readBytes()).joinToString("") { "%02x".format(it) })
            ++count
        }
        assertTrue(count >= 763)
        val ui = catalog.visuals.themes.values.flatMap { theme ->
            listOf(theme.answer, theme.nav, theme.journal, theme.speech).map(theme::path)
        } + catalog.visuals.terminal.values + catalog.visuals.bindings.values
        ui.forEach { assertTrue(it, File(assets, it).isFile) }
        assertEquals(12, catalog.visuals.themes.size)
        val packs = File(assets, "assets").listFiles().orEmpty().filter { it.name.matches(Regex("[0-9]{2}_.*")) }
        assertEquals(12, packs.size)
        assertEquals(10, File(assets, "assets/backgrounds").listFiles().orEmpty().size)
        assertFalse(File(assets, "assets/references").exists())
        assertFalse(File(assets, "assets/sheets").exists())
        assertFalse(File(assets, "design").exists())
        assertTrue(File(assets, "licenses/inter_OFL.txt").isFile)
    }

    @Test fun fontResourcesPreserveOriginalTtfAndCyrillic() {
        val files = fonts.listFiles().orEmpty()
        assertEquals(10, files.size)
        for (file in files) {
            assertTrue(file.name.endsWith(".ttf"))
            assertArrayEquals(File(content.parentFile, "fonts/${file.name.removePrefix("ch_")}").readBytes(), file.readBytes())
            val font = Font.createFont(Font.TRUETYPE_FONT, file)
            assertEquals(file.name, -1, font.canDisplayUpTo("АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя"))
        }
    }

    @Test fun unionScaleIsStableAndSilhouetteFitsAt360And430Dp() {
        for (actor in catalog.characters.filter { it.exactFrames.isNotEmpty() }) {
            val union = requireNotNull(SpriteGeometry.envelope(actor.exactFrames.values))
            for (width in listOf(360f, 430f, 110f, 130f)) {
                val scales = mutableSetOf<Float>()
                val height = if (width < 200) 260f else 320f
                for (frame in actor.exactFrames.values) {
                    val f = requireNotNull(SpriteGeometry.fit(frame, union, width, height, .98f, .9f, baseline = true))
                    scales.add(f.scale)
                    val w = frame.size[0].toFloat()
                    val h = frame.size[1].toFloat()
                    assertEquals(w / h, f.width / f.height, .0001f)
                    val b = frame.alphaBox
                    assertTrue(actor.id, f.x + b[0] / w * f.width >= -.01f)
                    assertTrue(actor.id, f.x + b[2] / w * f.width <= width + .01f)
                    assertTrue(actor.id, f.y + b[1] / h * f.height >= -.01f)
                    assertTrue(actor.id, f.y + b[3] / h * f.height <= height + .01f)
                }
                assertEquals(actor.id, 1, scales.size)
            }
        }
    }

    @Test fun groupCameraNeverExceedsThreeActorsAndIncludesSpeaker() {
        for (id in listOf("GS01", "GS35")) {
            val graph = ScenarioReader.read(requireNotNull(catalog.mission(id))) { File(content, it).readText() }
            val e = DialogueEngine(graph)
            val a = e.start(123)
            for ((_, node) in graph.nodes) {
                val cast = stageCast(graph, node, a)
                assertTrue(cast.size in 1..3)
                if (node.speaker != null) assertTrue(node.speaker in cast)
                assertEquals(graph.cast.filter { it in cast }, cast)
            }
        }
        assertNull(catalog.visuals.background("yoga"))
        assertNotNull(catalog.visuals.background("silver_studio"))
    }
}
