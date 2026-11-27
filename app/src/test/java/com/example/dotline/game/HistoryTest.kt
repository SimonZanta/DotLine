package com.example.dotline.game

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    @Test
    fun entriesReadBackUnchanged() {
        val entries = listOf(
            HistoryEntry(1_700_000_000_000, 5, 42, 61_000, 0),
            HistoryEntry(1_700_000_100_000, 8, -7, 125_500, 3),
        )

        assertEquals(entries, History.decode(History.encode(entries)))
    }

    @Test
    fun emptyTextIsEmptyHistory() {
        assertEquals(emptyList<HistoryEntry>(), History.decode(""))
    }
}
