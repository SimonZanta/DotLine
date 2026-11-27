package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {

    // 3x3 grid, cells numbered 0..8 row by row. Solution is the snake 0 1 2 5 4 3 6 7 8.
    private val level = Level(
        size = 3,
        numbers = mapOf(0 to 1, 5 to 2, 8 to 3),
        solution = listOf(0, 1, 2, 5, 4, 3, 6, 7, 8),
    )

    @Test
    fun pathMustStartOnNumberOne() {
        assertEquals(emptyList<Int>(), Progress(level).press(4).path)
        assertEquals(listOf(0), Progress(level).press(0).path)
    }

    @Test
    fun dragToAdjacentCellExtendsPath() {
        val progress = Progress(level).press(0).dragTo(1)

        assertEquals(listOf(0, 1), progress.path)
    }

    @Test
    fun dragFarInStraightLineFillsCellsInBetween() {
        val progress = Progress(level).press(0).dragTo(2)

        assertEquals(listOf(0, 1, 2), progress.path)
    }

    @Test
    fun numberOutOfOrderBlocksPath() {
        val progress = Progress(level).press(0).dragTo(3).dragTo(6).dragTo(7).dragTo(8)

        assertEquals(listOf(0, 3, 6, 7), progress.path)
    }

    @Test
    fun cannotStepOntoVisitedCell() {
        val progress = Progress(level).press(0).dragTo(1).dragTo(4).dragTo(3)

        assertFalse(progress.canExtend(0))
    }

    @Test
    fun draggingBackOntoPathShortensIt() {
        val progress = Progress(level).press(0).dragTo(2).dragTo(5).dragTo(1)

        assertEquals(listOf(0, 1), progress.path)
    }

    @Test
    fun pressingCellOnPathCutsPathThere() {
        val progress = Progress(level).press(0).dragTo(2).press(1)

        assertEquals(listOf(0, 1), progress.path)
    }

    @Test
    fun undoRemovesLastCellButKeepsStart() {
        val progress = Progress(level).press(0).dragTo(1).undo().undo()

        assertEquals(listOf(0), progress.path)
    }

    @Test
    fun clearEmptiesPath() {
        assertEquals(emptyList<Int>(), Progress(level).press(0).dragTo(2).clear().path)
    }

    @Test
    fun pathStopsAtLastNumber() {
        val noEndLevel = Level(3, mapOf(0 to 1, 1 to 2), listOf(0, 1))

        val progress = Progress(noEndLevel).press(0).dragTo(1).dragTo(2)

        assertEquals(listOf(0, 1), progress.path)
    }

    @Test
    fun reachedNumberCountsNumbersOnPath() {
        assertEquals(2, Progress(level).press(0).dragTo(2).dragTo(5).reachedNumber)
    }

    @Test
    fun fullPathEndingOnLastNumberIsSolved() {
        var progress = Progress(level).press(0)
        for (cell in level.solution.drop(1)) progress = progress.dragTo(cell)

        assertTrue(progress.isSolved)
    }

    @Test
    fun reachingLastNumberWithEmptyCellsLeftIsNotSolved() {
        val shortcut = Level(3, mapOf(0 to 1, 2 to 2), listOf())

        val progress = Progress(shortcut).press(0).dragTo(2)

        assertEquals(listOf(0, 1, 2), progress.path)
        assertFalse(progress.isSolved)
    }

    @Test
    fun wallBlocksStepBetweenCells() {
        val walled = level.copy(walls = setOf(0 to 1))

        val progress = Progress(walled).press(0).dragTo(1)

        assertEquals(listOf(0), progress.path)
    }

    @Test
    fun hintOnEmptyBoardPlacesNumberOne() {
        assertEquals(listOf(0), Progress(level).hint().path)
    }

    @Test
    fun hintAddsOneCorrectCell() {
        val progress = Progress(level).press(0).dragTo(1).hint()

        assertEquals(listOf(0, 1, 2), progress.path)
    }

    @Test
    fun hintReplacesWrongPartWithOneCorrectCell() {
        val progress = Progress(level).press(0).dragTo(3).hint()

        assertEquals(listOf(0, 1), progress.path)
    }

    @Test
    fun oneHintPerCellSolvesLevel() {
        var progress = Progress(level)
        repeat(level.cellCount) { progress = progress.hint() }

        assertTrue(progress.isSolved)
    }
}
