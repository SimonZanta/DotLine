package com.example.dotline.game

import java.time.LocalDate
import kotlin.random.Random

data class Puzzle(val size: Int, val seed: Long, val daily: Boolean = false, val friendTimeMs: Long? = null) {

    val code: String get() = if (friendTimeMs == null) "dotline:$size:$seed" else "dotline:$size:$seed:$friendTimeMs"

    companion object {
        val sizes = listOf(5, 6, 7, 8)

        fun daily(date: LocalDate): Puzzle {
            val size = listOf(5, 5, 6, 6, 7, 7, 8)[date.dayOfWeek.value - 1]
            return Puzzle(size, Random(date.toEpochDay()).nextLong(), daily = true)
        }

        fun fromCode(text: String): Puzzle? {
            val parts = text.trim().split(":")
            if (parts.size !in 3..4 || parts[0] != "dotline") return null
            val size = parts[1].toIntOrNull() ?: return null
            val seed = parts[2].toLongOrNull() ?: return null
            if (size !in sizes) return null
            if (parts.size == 3) return Puzzle(size, seed)
            val friendTimeMs = parts[3].toLongOrNull() ?: return null
            return Puzzle(size, seed, friendTimeMs = friendTimeMs)
        }
    }
}
