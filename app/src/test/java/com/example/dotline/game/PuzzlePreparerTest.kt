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
    fun takenPuzzleIsTheLevelOfItsSeed() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(1))

        val prepared = preparer.take(6)

        assertEquals(6, prepared.puzzle.size)
        assertEquals(LevelGenerator.generate(6, Random(prepared.puzzle.seed)), prepared.level)
    }

    @Test
    fun everySizeIsPreparedInTheBackground() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(2))

        preparer.start(7)
        repeat(500) { if (!Puzzle.sizes.all { preparer.isReady(it) }) delay(10) }

        assertTrue(Puzzle.sizes.all { preparer.isReady(it) })
    }

    @Test
    fun puzzlesDoNotDependOnTheOrderTheyAreTaken() = runBlocking {
        val first = PuzzlePreparer(this, Random(3))
        val second = PuzzlePreparer(this, Random(3))

        val sevenFirst = first.take(7)
        val fiveAfter = first.take(5)
        val fiveFirst = second.take(5)
        val sevenAfter = second.take(7)

        assertEquals(sevenFirst.puzzle, sevenAfter.puzzle)
        assertEquals(fiveAfter.puzzle, fiveFirst.puzzle)
    }

    @Test
    fun takingAPuzzlePreparesTheNextOneOfThatSize() = runBlocking {
        val preparer = PuzzlePreparer(this, Random(4))

        val taken = preparer.take(5)
        repeat(500) { if (!preparer.isReady(5)) delay(10) }

        assertTrue(preparer.isReady(5))
        assertNotEquals(taken.puzzle, preparer.take(5).puzzle)
    }
}
