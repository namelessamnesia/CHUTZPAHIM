package com.chutzpah.trainer.engine

import kotlin.random.Random

data class Finish(val line: String, val reaction: String, val lesson: String, val points: Int)
data class Exchange(
    val line: String, val reply: String, val effect: String, val points: Int,
    val finishes: List<Finish>
)
data class Duel(
    val id: String, val title: String, val partner: String, val goal: String, val opening: String,
    val signal: String, val alternatives: List<String>, val explanation: String,
    val drill: String, val exchanges: List<Exchange>
) {
    val readings get() = listOf(signal) + alternatives

    fun score(first: Int, last: Int, reading: Int): Int {
        require(reading in readings.indices)
        val turn = exchanges[first]
        return turn.points + turn.finishes[last].points + if (reading == 0) 1 else 0
    }

    fun order(step: Int, seed: Int, first: Int): List<Int> {
        val indices = when (step) {
            0 -> exchanges.indices
            1 -> exchanges[first].finishes.indices
            else -> readings.indices
        }
        return indices.shuffled(Random(seed + step))
    }
}
