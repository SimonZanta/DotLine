package com.example.dotline.game

import java.time.LocalDate
import kotlin.random.Random

data class Puzzle(
    val size: Int,
    val seed: Long,
    val difficulty: Difficulty? = null,
    val daily: Boolean = false,
    val friendTimeMs: Long? = null,
) {

    val code: String
        get() {
            val base = "dotline:$size:$seed:${difficulty?.name?.lowercase() ?: "-"}"
            return if (friendTimeMs == null) base else "$base:$friendTimeMs"
        }

    companion object {
        val sizes = listOf(5, 6, 7)

        fun daily(date: LocalDate, size: Int, difficulty: Difficulty): Puzzle =
            Puzzle(size, Random(date.toEpochDay() * 100 + size * 10 + difficulty.ordinal).nextLong(), difficulty, daily = true)

        fun dailyDifficulty(date: LocalDate): Difficulty = Difficulty.entries[(date.toEpochDay() % Difficulty.entries.size).toInt()]

        fun fromCode(text: String): Puzzle? {
            val parts = text.trim().split(":")
            if (parts.size !in 4..5 || parts[0] != "dotline") return null
            val size = parts[1].toIntOrNull() ?: return null
            val seed = parts[2].toLongOrNull() ?: return null
            if (size !in sizes) return null
            val difficulty = if (parts[3] == "-") null else Difficulty.entries.firstOrNull { it.name.lowercase() == parts[3] } ?: return null
            if (parts.size == 4) return Puzzle(size, seed, difficulty)
            val friendTimeMs = parts[4].toLongOrNull() ?: return null
            return Puzzle(size, seed, difficulty, friendTimeMs = friendTimeMs)
        }
    }
}
