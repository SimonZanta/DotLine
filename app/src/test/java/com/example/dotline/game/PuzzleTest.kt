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
        val puzzle = Puzzle(7, -8123456789L)

        assertEquals(puzzle, Puzzle.fromCode(puzzle.code))
    }

    @Test
    fun otherQrTextIsRejected() {
        assertNull(Puzzle.fromCode("https://example.com"))
        assertNull(Puzzle.fromCode("dotline:6:abc"))
    }

    @Test
    fun unsupportedSizeIsRejected() {
        assertNull(Puzzle.fromCode("dotline:12:42"))
    }

    @Test
    fun codeCarriesTheSharersTime() {
        val puzzle = Puzzle(6, 123, friendTimeMs = 83_000)

        assertEquals("dotline:6:123:83000", puzzle.code)
        assertEquals(puzzle, Puzzle.fromCode(puzzle.code))
    }

    @Test
    fun codeWithoutTimeHasNoFriendTime() {
        assertNull(Puzzle.fromCode("dotline:6:123")!!.friendTimeMs)
    }

    @Test
    fun codeWithBrokenTimeIsRejected() {
        assertNull(Puzzle.fromCode("dotline:6:123:fast"))
    }

    @Test
    fun dailyPuzzleIsTheSameForTheSameDate() {
        assertEquals(Puzzle.daily(LocalDate.of(2026, 11, 30)), Puzzle.daily(LocalDate.of(2026, 11, 30)))
        assertTrue(Puzzle.daily(LocalDate.of(2026, 11, 30)).daily)
    }

    @Test
    fun dailyPuzzleChangesEveryDay() {
        assertNotEquals(Puzzle.daily(LocalDate.of(2026, 11, 30)).seed, Puzzle.daily(LocalDate.of(2026, 12, 1)).seed)
    }

    @Test
    fun dailyGridGrowsThroughTheWeek() {
        val monday = LocalDate.of(2026, 11, 30)
        val sizes = (0L..6L).map { Puzzle.daily(monday.plusDays(it)).size }

        assertEquals(listOf(5, 5, 6, 6, 7, 7, 8), sizes)
    }
}
