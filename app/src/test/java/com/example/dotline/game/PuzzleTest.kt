package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PuzzleTest {

    @Test
    fun codeReadsBackToSamePuzzle() {
        val puzzle = Puzzle(7, -8123456789L, Difficulty.Hard)

        assertEquals("dotline:7:-8123456789:hard", puzzle.code)
        assertEquals(puzzle, Puzzle.fromCode(puzzle.code))
    }

    @Test
    fun puzzleWithoutDifficultyReadsBack() {
        val puzzle = Puzzle(5, 42)

        assertEquals("dotline:5:42:-", puzzle.code)
        assertEquals(puzzle, Puzzle.fromCode(puzzle.code))
    }

    @Test
    fun codeCarriesTheSharersTime() {
        val puzzle = Puzzle(6, 123, Difficulty.Easy, friendTimeMs = 83_000)

        assertEquals("dotline:6:123:easy:83000", puzzle.code)
        assertEquals(puzzle, Puzzle.fromCode(puzzle.code))
    }

    @Test
    fun otherQrTextIsRejected() {
        assertNull(Puzzle.fromCode("https://example.com"))
        assertNull(Puzzle.fromCode("dotline:6:abc:easy"))
        assertNull(Puzzle.fromCode("dotline:6:123"))
    }

    @Test
    fun unsupportedSizeOrDifficultyIsRejected() {
        assertNull(Puzzle.fromCode("dotline:8:42:easy"))
        assertNull(Puzzle.fromCode("dotline:6:42:extreme"))
    }

    @Test
    fun codeWithBrokenTimeIsRejected() {
        assertNull(Puzzle.fromCode("dotline:6:123:easy:fast"))
    }

    @Test
    fun dailyPuzzleIsTheSameForTheSameDate() {
        val date = LocalDate.of(2026, 11, 30)

        assertEquals(Puzzle.daily(date, 6, Difficulty.Hard), Puzzle.daily(date, 6, Difficulty.Hard))
        assertTrue(Puzzle.daily(date, 6, Difficulty.Hard).daily)
    }

    @Test
    fun dailyPuzzleChangesEveryDay() {
        assertNotEquals(
            Puzzle.daily(LocalDate.of(2026, 11, 30), 6, Difficulty.Medium).seed,
            Puzzle.daily(LocalDate.of(2026, 12, 1), 6, Difficulty.Medium).seed,
        )
    }

    @Test
    fun everySizeAndDifficultyHasItsOwnDailyPuzzle() {
        val date = LocalDate.of(2026, 12, 1)
        val dailies = Puzzle.sizes.flatMap { size -> Difficulty.entries.map { Puzzle.daily(date, size, it) } }

        assertEquals(9, dailies.map { it.seed }.toSet().size)
    }

    @Test
    fun randomDailyDifficultyCyclesThroughAllDifficulties() {
        val monday = LocalDate.of(2026, 11, 30)

        assertEquals(Difficulty.entries.toSet(), (0L..2L).map { Puzzle.dailyDifficulty(monday.plusDays(it)) }.toSet())
    }
}
