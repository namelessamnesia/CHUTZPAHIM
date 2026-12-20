package com.chutzpah.trainer.data

import com.chutzpah.trainer.engine.*
import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun allRoutesAndReplays() {
        assertEquals(10, duels.map { it.id }.distinct().size)
        var paths = 0
        duels.forEach { d ->
            assertEquals(3, d.exchanges.size)
            assertEquals(3, d.readings.distinct().size)
            assertEquals(3, d.exchanges.map { it.reply }.distinct().size)
            val results = mutableSetOf<Int>()
            for (i in d.order(0, 32, -1)) {
                val turn = d.exchanges[i]
                assertEquals(2, turn.finishes.map { it.line }.distinct().size)
                assertTrue(turn.finishes.any { it.points > 0 })
                for (j in d.order(1, 65, i)) {
                    for (k in d.order(2, 17, i)) {
                        val points = d.score(i, j, k)
                        assertTrue(points in 0..5)
                        assertEquals(d.score(i, j, 0) - (if (k == 0) 0 else 1), points)
                        results.add(points)
                        paths++
                    }
                }
            }
            assertTrue(d.id, 5 in results)
            assertTrue(d.id, results.size >= 4)
        }
        assertEquals(180, paths)
        assertEquals(3, studioSources.size)
        assertTrue(studioSources.all { source -> duels.any { it.id == source.duel } })
    }
}
