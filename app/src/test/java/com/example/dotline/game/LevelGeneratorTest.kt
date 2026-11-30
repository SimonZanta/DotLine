package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelGeneratorTest {

    @Test
    fun randomPathVisitsEveryCellOnceThroughAdjacentSteps() {
        val path = LevelGenerator.randomHamiltonianPath(7, Random(1))

        assertEquals(49, path.size)
        assertEquals((0 until 49).toSet(), path.toSet())
        for (i in 1 until path.size) {
            val a = path[i - 1]
            val b = path[i]
            assertEquals(1, Math.abs(a / 7 - b / 7) + Math.abs(a % 7 - b % 7))
        }
    }

    @Test
    fun randomPathIsNotTheStartingSnake() {
        val snake = listOf(0, 1, 2, 3, 4, 9, 8, 7, 6, 5, 10, 11, 12, 13, 14, 19, 18, 17, 16, 15, 20, 21, 22, 23, 24)

        val path = LevelGenerator.randomHamiltonianPath(5, Random(2))

        assertTrue(path != snake && path != snake.reversed())
    }

    @Test
    fun levelStartsWithOneAndEndsWithHighestNumber() {
        val level = LevelGenerator.generate(6, Random(3))

        assertEquals(1, level.numbers[level.solution.first()])
        assertEquals(level.maxNumber, level.numbers[level.solution.last()])
        assertEquals((1..level.maxNumber).toList(), level.numbers.values.sorted())
    }

    @Test
    fun numbersFollowSolutionOrder() {
        val level = LevelGenerator.generate(7, Random(4))

        val numbersAlongSolution = level.solution.mapNotNull { level.numbers[it] }

        assertEquals((1..level.maxNumber).toList(), numbersAlongSolution)
    }

    @Test
    fun generatedLevelHasExactlyOneSolution() {
        val level = LevelGenerator.generate(6, Random(5))

        assertEquals(1, Solver.countSolutions(6, level.numbers, limit = 2))
    }

    @Test
    fun solutionOfGeneratedLevelSolvesTheGame() {
        val level = LevelGenerator.generate(7, Random(6))

        var progress = Progress(level).press(level.solution.first())
        for (cell in level.solution.drop(1)) progress = progress.dragTo(cell)

        assertTrue(progress.isSolved)
    }

    @Test
    fun sameSeedGivesSameLevel() {
        assertEquals(LevelGenerator.generate(6, Random(7)), LevelGenerator.generate(6, Random(7)))
    }

    @Test
    fun manyLevelsOfEverySizeAreValidAndUnique() {
        val random = Random(8)
        for (size in Puzzle.sizes) {
            repeat(10) {
                val level = LevelGenerator.generate(size, random)

                assertEquals(size * size, level.solution.toSet().size)
                assertEquals(1, Solver.countSolutions(size, level.numbers, limit = 2, walls = level.walls))
            }
        }
    }

    @Test
    fun wallsNeverBlockTheSolution() {
        val random = Random(10)
        repeat(30) {
            val level = LevelGenerator.generate(6, random)

            for ((a, b) in level.solution.zipWithNext()) assertFalse(level.hasWall(a, b))
        }
    }

    @Test
    fun someLevelsHaveWallsAndSomeDoNot() {
        val random = Random(11)
        val levels = List(20) { LevelGenerator.generate(5, random) }

        assertTrue(levels.any { it.walls.isNotEmpty() })
        assertTrue(levels.any { it.walls.isEmpty() })
    }

    @Test
    fun wallsSeparateOnlyNeighbouringCells() {
        val level = List(10) { LevelGenerator.generate(7, Random(it)) }.first { it.walls.isNotEmpty() }

        for ((a, b) in level.walls) assertTrue(a < b && level.isAdjacent(a, b))
    }

    @Test
    fun levelsLeaveMostCellsWithoutNumbers() {
        val random = Random(9)
        for (size in Puzzle.sizes) {
            repeat(10) {
                val level = LevelGenerator.generate(size, random)
                println("size=$size numbers=${level.maxNumber}")

                assertTrue(level.maxNumber <= size * size / 3)
            }
        }
    }


    @Test
    fun wallsComeAsSingleBlocksAndAsConnectedLines() {
        val walled = List(40) { LevelGenerator.generate(7, Random(it)) }.filter { it.walls.isNotEmpty() }
        var single = 0
        var connected = 0
        for (level in walled) {
            val corners = level.walls.map { (a, b) ->
                if (b - a == 1) {
                    setOf(level.row(a) to level.col(b), level.row(a) + 1 to level.col(b))
                } else {
                    setOf(level.row(b) to level.col(a), level.row(b) to level.col(a) + 1)
                }
            }
            for ((i, wallCorners) in corners.withIndex()) {
                val touchesAnotherWall = corners.withIndex().any { (j, other) -> j != i && (wallCorners intersect other).isNotEmpty() }
                if (touchesAnotherWall) connected++ else single++
            }
        }

        assertTrue(single > 0)
        assertTrue(connected > 0)
    }
}
