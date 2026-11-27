package com.example.dotline.game

data class Level(
    val size: Int,
    val numbers: Map<Int, Int>,
    val solution: List<Int>,
    val walls: Set<Pair<Int, Int>> = emptySet(),
) {
    val cellCount: Int get() = size * size
    val maxNumber: Int get() = numbers.values.max()

    fun cellOf(number: Int): Int = numbers.entries.first { it.value == number }.key

    fun row(cell: Int) = cell / size
    fun col(cell: Int) = cell % size

    fun isAdjacent(a: Int, b: Int): Boolean =
        Math.abs(row(a) - row(b)) + Math.abs(col(a) - col(b)) == 1

    fun hasWall(a: Int, b: Int): Boolean = Pair(minOf(a, b), maxOf(a, b)) in walls

    companion object {
        fun neighbors(cell: Int, size: Int): List<Int> {
            val r = cell / size
            val c = cell % size
            val result = ArrayList<Int>(4)
            if (r > 0) result.add(cell - size)
            if (r < size - 1) result.add(cell + size)
            if (c > 0) result.add(cell - 1)
            if (c < size - 1) result.add(cell + 1)
            return result
        }
    }
}
