package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Test

class SolverTest {

    @Test
    fun cornerToCornerOnTwoByTwoHasOneSolution() {
        assertEquals(1, Solver.countSolutions(2, mapOf(0 to 1, 2 to 2), limit = 5))
    }

    @Test
    fun diagonalCornersOnTwoByTwoHaveNoSolution() {
        assertEquals(0, Solver.countSolutions(2, mapOf(0 to 1, 3 to 2), limit = 5))
    }

    @Test
    fun openThreeByThreeHasSeveralSolutions() {
        assertEquals(2, Solver.countSolutions(3, mapOf(0 to 1, 8 to 2), limit = 2))
    }

    @Test
    fun fullyNumberedGridHasOneSolution() {
        val snake = listOf(0, 1, 2, 5, 4, 3, 6, 7, 8)
        val numbers = snake.withIndex().associate { (i, cell) -> cell to i + 1 }

        assertEquals(1, Solver.countSolutions(3, numbers, limit = 2))
    }

    @Test
    fun wallOnTheOnlyRouteLeavesNoSolution() {
        assertEquals(0, Solver.countSolutions(2, mapOf(0 to 1, 2 to 2), limit = 5, walls = setOf(1 to 3)))
    }

    @Test
    fun wallCanMakeAPuzzleUnique() {
        assertEquals(1, Solver.countSolutions(3, mapOf(0 to 1, 8 to 2), limit = 2, walls = setOf(3 to 4)))
    }
}
