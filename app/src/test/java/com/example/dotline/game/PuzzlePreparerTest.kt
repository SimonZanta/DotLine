package com.example.dotline.game

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PuzzlePreparerTest {

    @Test
    fun takenPuzzleIsTheLevelOfItsSeedAndDifficulty() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(1))

        val prepared = preparer.take(6, Difficulty.Easy)

        assertEquals(Puzzle(6, prepared.puzzle.seed, Difficulty.Easy), prepared.puzzle)
        assertEquals(LevelGenerator.generate(6, Random(prepared.puzzle.seed), Difficulty.Easy), prepared.level)
    }

    @Test
    fun everySizeAndDifficultyIsPreparedInTheBackground() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(2))

        preparer.start(7, Difficulty.Hard)
        val all = Puzzle.sizes.flatMap { size -> Difficulty.entries.map { size to it } }
        repeat(1000) { if (!all.all { (size, difficulty) -> preparer.isReady(size, difficulty) }) delay(10) }

        assertTrue(all.all { (size, difficulty) -> preparer.isReady(size, difficulty) })
    }

    @Test
    fun puzzlesDoNotDependOnTheOrderTheyAreTaken() = runBlocking {
        val first = PuzzlePreparer(this, Random(3))
        val second = PuzzlePreparer(this, Random(3))

        val hardFirst = first.take(7, Difficulty.Hard)
        val easyAfter = first.take(5, Difficulty.Easy)
        val easyFirst = second.take(5, Difficulty.Easy)
        val hardAfter = second.take(7, Difficulty.Hard)

        assertEquals(hardFirst.puzzle, hardAfter.puzzle)
        assertEquals(easyAfter.puzzle, easyFirst.puzzle)
    }

    @Test
    fun takingAPuzzlePreparesTheNextOneOfThatKind() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(4))

        val taken = preparer.take(5, Difficulty.Medium)
        repeat(1000) { if (!preparer.isReady(5, Difficulty.Medium)) delay(10) }

        assertTrue(preparer.isReady(5, Difficulty.Medium))
        assertNotEquals(taken.puzzle, preparer.take(5, Difficulty.Medium).puzzle)
    }

    @Test
    fun randomDifficultyIsTheSameForTheSameStart() = runBlocking {
        val first = PuzzlePreparer(this, Random(5))
        val second = PuzzlePreparer(this, Random(5))

        assertEquals(List(10) { first.randomDifficulty() }, List(10) { second.randomDifficulty() })
    }
}
