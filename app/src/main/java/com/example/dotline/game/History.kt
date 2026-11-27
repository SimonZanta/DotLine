package com.example.dotline.game

data class HistoryEntry(val finishedAt: Long, val size: Int, val seed: Long, val timeMs: Long, val hints: Int)

object History {
    fun encode(entries: List<HistoryEntry>): String =
        entries.joinToString(";") { "${it.finishedAt},${it.size},${it.seed},${it.timeMs},${it.hints}" }

    fun decode(text: String): List<HistoryEntry> =
        text.split(";").filter { it.isNotBlank() }.map {
            val parts = it.split(",")
            HistoryEntry(parts[0].toLong(), parts[1].toInt(), parts[2].toLong(), parts[3].toLong(), parts[4].toInt())
        }
}
