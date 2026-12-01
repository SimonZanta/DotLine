package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DifficultyTest {

    @Test
    fun generatedLevelsHaveTheRequestedDifficultyAndOneSolution() {
        for (size in Puzzle.sizes) {
            for (difficulty in Difficulty.entries) {
                val level = LevelGenerator.generate(size, Random(size * 10L + difficulty.ordinal), difficulty)

                assertEquals(difficulty, DifficultyGrader.grade(level).difficulty)
                assertEquals(1, Solver.countSolutions(size, level.numbers, limit = 2, walls = level.walls))
            }
        }
    }

    @Test
    fun sameSeedAndDifficultyGiveTheSameLevel() {
        assertEquals(
            LevelGenerator.generate(6, Random(7), Difficulty.Easy),
            LevelGenerator.generate(6, Random(7), Difficulty.Easy),
        )
    }

    @Test
    fun makingALevelEasierOnlyAddsNumbersAlongItsSolution() {
        val base = (1..30).map { LevelGenerator.generate(6, Random(it.toLong())) }
            .first { DifficultyGrader.reach(it, Difficulty.Easy) != null && DifficultyGrader.grade(it).difficulty != Difficulty.Easy }

        val easy = DifficultyGrader.reach(base, Difficulty.Easy)!!

        assertTrue(easy.numbers.keys.containsAll(base.numbers.keys))
        assertTrue(easy.numbers.size > base.numbers.size)
        assertEquals((1..easy.maxNumber).toList(), easy.solution.mapNotNull { easy.numbers[it] })
        assertEquals(base.solution, easy.solution)
        assertEquals(base.walls, easy.walls)
    }

    @Test
    fun easyLevelsShowMoreNumbersThanHardOnes() {
        val easy = (1..15).map { LevelGenerator.generate(7, Random(it.toLong()), Difficulty.Easy).maxNumber }.average()
        val hard = (1..15).map { LevelGenerator.generate(7, Random(it.toLong()), Difficulty.Hard).maxNumber }.average()

        assertTrue(easy > hard + 3)
    }

    @Test
    fun easyLevelsNumberAtMostAThirdOfTheCells() {
        val counts = (1..15).map { LevelGenerator.generate(7, Random(it.toLong()), Difficulty.Easy).maxNumber }

        assertTrue(counts.all { it <= 49 / 3 })
    }
}
