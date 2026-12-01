package com.example.dotline.game

import kotlin.random.Random

object LevelGenerator {

    fun generate(size: Int, random: Random, difficulty: Difficulty? = null): Level {
        while (true) {
            val level = uniqueLevel(size, random)
            if (difficulty == null) return level
            DifficultyGrader.reach(level, difficulty)?.let { return it }
        }
    }

    private fun uniqueLevel(size: Int, random: Random): Level {
        val path = randomHamiltonianPath(size, random)
        val last = path.size - 1
        val positionInPath = IntArray(path.size)
        for ((index, cell) in path.withIndex()) positionInPath[cell] = index
        val walls = mutableSetOf<Pair<Int, Int>>()
        if (random.nextBoolean()) {
            val pathEdges = path.zipWithNext().map { (a, b) -> Pair(minOf(a, b), maxOf(a, b)) }.toSet()
            val target = size + random.nextInt(size)
            var attempts = 0
            while (walls.size < target && attempts < 50) {
                attempts++
                var row = random.nextInt(1, size)
                var col = random.nextInt(1, size)
                val chain = mutableListOf<Pair<Int, Int>>()
                repeat(random.nextInt(1, 5)) {
                    for ((dr, dc) in listOf(0 to 1, 0 to -1, 1 to 0, -1 to 0).shuffled(random)) {
                        val wall = wallAlongGridLine(row, col, row + dr, col + dc, size) ?: continue
                        if (wall in pathEdges || wall in walls || wall in chain) continue
                        chain.add(wall)
                        row += dr
                        col += dc
                        break
                    }
                }
                walls.addAll(chain)
            }
        }
        val checkpoints = sortedSetOf(0, last)
        for (index in 0 until last step size) checkpoints.add(index)
        while (true) {
            val numbers = checkpoints.withIndex().associate { (rank, index) -> path[index] to rank + 1 }
            val result = Solver.solve(size, numbers, limit = 100, walls = walls)
            if (!result.gaveUp && result.solutions.size == 1) {
                for (index in checkpoints.filter { it != 0 && it != last }.shuffled(random)) {
                    checkpoints.remove(index)
                    val fewer = checkpoints.withIndex().associate { (rank, i) -> path[i] to rank + 1 }
                    if (Solver.countSolutions(size, fewer, limit = 2, walls = walls, maxSteps = 20_000) != 1) checkpoints.add(index)
                }
                val finalNumbers = checkpoints.withIndex().associate { (rank, index) -> path[index] to rank + 1 }
                return Level(size, finalNumbers, path, walls)
            }
            val others = result.solutions.filter { it != path }
            var bestIndexes = mutableListOf<Int>()
            var bestKilled = -1
            for (index in 1 until last) {
                if (index in checkpoints) continue
                var killed = 0
                for (other in others) {
                    val visitOrder = other.map { positionInPath[it] }.filter { it in checkpoints || it == index }
                    if (visitOrder != visitOrder.sorted()) killed++
                }
                if (killed > bestKilled) {
                    bestKilled = killed
                    bestIndexes = mutableListOf(index)
                } else if (killed == bestKilled) {
                    bestIndexes.add(index)
                }
            }
            checkpoints.add(bestIndexes.random(random))
        }
    }

    // Grid line between two neighbouring corners (corner rows/cols go 0..size), as the pair of cells it separates.
    private fun wallAlongGridLine(row1: Int, col1: Int, row2: Int, col2: Int, size: Int): Pair<Int, Int>? {
        if (row1 == row2) {
            val col = minOf(col1, col2)
            if (row1 !in 1 until size || col !in 0 until size) return null
            return Pair((row1 - 1) * size + col, row1 * size + col)
        }
        val row = minOf(row1, row2)
        if (col1 !in 1 until size || row !in 0 until size) return null
        return Pair(row * size + col1 - 1, row * size + col1)
    }

    fun randomHamiltonianPath(size: Int, random: Random): List<Int> {
        val path = ArrayList<Int>(size * size)
        for (r in 0 until size) {
            for (c in 0 until size) {
                path.add(if (r % 2 == 0) r * size + c else r * size + (size - 1 - c))
            }
        }
        repeat(size * size * size * 10) {
            if (random.nextBoolean()) path.reverse()
            val end = path[path.size - 1]
            val options = Level.neighbors(end, size).filter { it != path[path.size - 2] }
            val target = options.random(random)
            val i = path.indexOf(target)
            path.subList(i + 1, path.size).reverse()
        }
        return path
    }
}
