package com.chutzpah.trainer.data

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CatalogTest {
    private val content = File(requireNotNull(System.getProperty("chutzpah.content")))
    private fun load() = CatalogReader.read { File(content, it).readText() }

    @Test fun originalRegistriesAreReadable() {
        val catalog = load()
        assertTrue(catalog.missions.size >= 229)
        assertTrue(catalog.scriptedCount >= 166)
        assertTrue(catalog.characters.size >= 78)
        assertNotNull(catalog.mission("M01"))
        assertNull(catalog.mission("not-a-mission"))
        assertTrue(catalog.missions.any { !it.scripted })
        catalog.missions.mapNotNull { it.graphPath }.forEach { path ->
            assertTrue("Missing graph: $path", File(content.parentFile, path).isFile)
        }
    }

    @Test fun socialPackIsPresentAndNotDuplicated() {
        val catalog = load()
        val social = catalog.characters.filter { it.group == "social" }
        assertTrue(social.size >= 31)
        for (index in 1..31) {
            val id = "social_" + index.toString().padStart(2, '0')
            val entry = social.single { it.id == id }
            assertEquals(12, entry.exactFrames.size)
            entry.exactFrames.values.forEach {
                assertTrue("Missing frame ${it.path}", File(content.parentFile, it.path).isFile)
            }
        }
    }
}
