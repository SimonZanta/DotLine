package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    @Test
    fun entriesReadBackUnchanged() {
        val entries = listOf(
            HistoryEntry(1_700_000_000_000, 5, 42, 61_000, 0, mapOf(0 to 1, 7 to 2, 24 to 3), setOf(1 to 2, 3 to 8)),
            HistoryEntry(1_700_000_100_000, 8, -7, 125_500, 3, mapOf(63 to 1, 9 to 2), emptySet()),
            HistoryEntry(1_700_000_200_000, 6, 99, 40_000, 0, mapOf(0 to 1, 35 to 2), setOf(1 to 2), daily = true),
        )

        assertEquals(entries, History.decode(History.encode(entries)))
    }

    @Test
    fun emptyTextIsEmptyHistory() {
        assertEquals(emptyList<HistoryEntry>(), History.decode(""))
    }

    @Test
    fun entriesSavedWithoutPuzzleDataAreSkipped() {
        assertEquals(emptyList<HistoryEntry>(), History.decode("1700000000000,5,42,61000,0"))
    }

    @Test
    fun entriesSavedBeforeDailyPuzzlesLoadAsNotDaily() {
        val entry = History.decode("1700000000000,5,42,61000,0,0:1.24:2,1-2").single()

        assertEquals(false, entry.daily)
        assertEquals(mapOf(0 to 1, 24 to 2), entry.numbers)
    }
}
