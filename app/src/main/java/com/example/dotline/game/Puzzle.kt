package com.example.dotline.game

data class Puzzle(val size: Int, val seed: Long) {

    val code: String get() = "dotline:$size:$seed"

    companion object {
        val sizes = listOf(5, 6, 7, 8)

        fun fromCode(text: String): Puzzle? {
            val parts = text.trim().split(":")
            if (parts.size != 3 || parts[0] != "dotline") return null
            val size = parts[1].toIntOrNull() ?: return null
            val seed = parts[2].toLongOrNull() ?: return null
            if (size !in sizes) return null
            return Puzzle(size, seed)
        }
    }
}
