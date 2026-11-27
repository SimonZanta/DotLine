package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
}
