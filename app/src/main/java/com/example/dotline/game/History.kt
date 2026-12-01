package com.example.dotline.game

data class HistoryEntry(
    val finishedAt: Long,
    val size: Int,
    val seed: Long,
    val timeMs: Long,
    val hints: Int,
    val numbers: Map<Int, Int>,
    val walls: Set<Pair<Int, Int>>,
    val daily: Boolean = false,
    val difficulty: Difficulty? = null,
)

object History {
    fun encode(entries: List<HistoryEntry>): String =
        entries.joinToString(";") { entry ->
            val numbers = entry.numbers.entries.joinToString(".") { "${it.key}:${it.value}" }
            val walls = entry.walls.joinToString(".") { "${it.first}-${it.second}" }
            val daily = if (entry.daily) "daily" else ""
            val difficulty = entry.difficulty?.name ?: ""
            "${entry.finishedAt},${entry.size},${entry.seed},${entry.timeMs},${entry.hints},$numbers,$walls,$daily,$difficulty"
        }

    fun decode(text: String): List<HistoryEntry> =
        text.split(";").map { it.split(",") }.filter { it.size in 7..9 }.map { parts ->
            val numbers = parts[5].split(".").filter { it.isNotBlank() }.associate {
                val (cell, number) = it.split(":")
                cell.toInt() to number.toInt()
            }
            val walls = parts[6].split(".").filter { it.isNotBlank() }.map {
                val (a, b) = it.split("-")
                a.toInt() to b.toInt()
            }.toSet()
            val daily = parts.getOrNull(7) == "daily"
            val difficulty = Difficulty.entries.firstOrNull { it.name == parts.getOrNull(8) }
            HistoryEntry(parts[0].toLong(), parts[1].toInt(), parts[2].toLong(), parts[3].toLong(), parts[4].toInt(), numbers, walls, daily, difficulty)
        }
}
