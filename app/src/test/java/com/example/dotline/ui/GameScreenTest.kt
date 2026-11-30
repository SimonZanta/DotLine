package com.example.dotline.ui

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.dotline.game.History
import com.example.dotline.game.Level
import com.example.dotline.game.LevelGenerator
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h873dp-xxhdpi")
class GameScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val prefs = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences("dotline-test", Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        prefs.edit().clear().commit()
        rule.mainClock.autoAdvance = false
    }

    private fun waitForBoard(size: Int = 5) {
        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithContentDescription("$size×$size board").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tap(label: String) {
        rule.onNodeWithText(label).performClick()
        repeat(5) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun historyRow() = rule.onNodeWithText("· 5×5", substring = true)

    private fun tapHistoryRow() {
        historyRow().performClick()
        repeat(5) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun tapIcon(label: String) {
        rule.onNodeWithContentDescription(label).performClick()
        repeat(5) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun drag(level: Level, cells: List<Int>) {
        rule.onNodeWithTag("board").performTouchInput {
            val cell = width.toFloat() / level.size
            fun center(index: Int) = Offset((index % level.size + 0.5f) * cell, (index / level.size + 0.5f) * cell)
            down(center(cells.first()))
            for (index in cells.drop(1)) moveTo(center(index))
            up()
        }
        rule.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun drawingTheSolutionSolvesTheLevelAndOpensTheNextOne() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        drag(level, level.solution)

        rule.onNodeWithText("Solved!").assertExists()
        rule.onNodeWithText("Next level").performClick()
        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithText("Level 2").fetchSemanticsNodes().isNotEmpty()
        }
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)

        rule.onNodeWithText("Solved!").assertDoesNotExist()
    }

    @Test
    fun leavingACellEmptyDoesNotSolveTheLevel() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        drag(level, level.solution.dropLast(1))

        rule.onNodeWithText("Solved!").assertDoesNotExist()
    }

    @Test
    fun afterClearTheLastStepAloneDoesNotSolve() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        drag(level, level.solution.dropLast(1))
        tapIcon("Clear")
        drag(level, level.solution.takeLast(2))

        rule.onNodeWithText("Solved!").assertDoesNotExist()
    }

    @Test
    fun timerRunsWhileSolving() {
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        ShadowSystemClock.advanceBy(Duration.ofMillis(1_100))
        rule.mainClock.advanceTimeBy(500)

        rule.onNodeWithText("0:01").assertExists()
    }

    @Test
    fun timerPausesWhileTheAppIsInTheBackground() {
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        ShadowSystemClock.advanceBy(Duration.ofMillis(1_100))
        rule.mainClock.advanceTimeBy(500)

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(30))
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.mainClock.advanceTimeBy(500)

        rule.onNodeWithText("0:01").assertExists()
    }

    @Test
    fun usingHintsSolvesTheLevelAndCountsThem() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        repeat(level.cellCount) { tapIcon("Hint") }
        rule.mainClock.advanceTimeBy(1_000)

        rule.onNodeWithText("Solved!").assertExists()
        rule.onNodeWithText("${level.cellCount} hints", substring = true).assertExists()
    }

    @Test
    fun pickingASizeStartsAPuzzleOfThatSize() {
        val seeds = Random(42)
        seeds.nextLong()
        val level = LevelGenerator.generate(7, Random(seeds.nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        tap("7×7")
        waitForBoard(7)
        drag(level, level.solution)

        rule.onNodeWithText("Solved!").assertExists()
    }

    @Test
    fun solvedPuzzleIsInHistoryAndReplayGivesTheSamePuzzle() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)

        tapIcon("History")
        waitForText("History")
        val saved = History.decode(prefs.getString("history", "")!!).single()
        assertEquals(level.numbers, saved.numbers)
        assertEquals(level.walls, saved.walls)
        historyRow().assertExists()
        tapHistoryRow()
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Solved!").assertDoesNotExist()
        drag(level, level.solution)

        rule.onNodeWithText("Solved!").assertExists()
    }

    @Test
    fun shareShowsTheQrScreenForTheCurrentPuzzle() {
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()

        tapIcon("Share")
        waitForText("5×5 puzzle")

        rule.onNodeWithText("5×5 puzzle").assertExists()
    }

    @Test
    fun replayingAPuzzleSelectsItsSize() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tap("7×7")
        waitForBoard(7)
        tapIcon("History")
        waitForText("History")

        tapHistoryRow()
        waitForBoard(5)

        rule.onNodeWithText("5×5").assertIsSelected()
        rule.onNodeWithText("7×7").assertIsNotSelected()
    }

    @Test
    fun newPuzzleAfterReplayKeepsTheReplayedSize() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tap("7×7")
        waitForBoard(7)
        tapIcon("History")
        waitForText("History")
        tapHistoryRow()
        waitForBoard(5)

        tapIcon("New")

        waitForBoard(5)
        rule.onNodeWithText("5×5").assertIsSelected()
    }

    @Test
    fun popupReplayStartsTheSamePuzzleAgain() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)

        tapIcon("Replay")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Solved!").assertDoesNotExist()
        drag(level, level.solution)

        rule.onNodeWithText("Solved!").assertExists()
    }

    @Test
    fun popupShareOpensTheQrOfTheSolvedPuzzle() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)

        rule.onAllNodesWithContentDescription("Share").onLast().performClick()

        waitForText("5×5 puzzle")
    }

    @Test
    fun popupBlocksTheBoardUntilNextLevel() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)

        tap("7×7")

        rule.onNodeWithText("Solved!").assertExists()
        rule.onAllNodesWithText("5×5").onFirst().assertIsSelected()
    }

    @Test
    fun holdingAHistoryRowShowsThePuzzleUntilReleased() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tapIcon("History")
        waitForText("History")

        historyRow().performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(400)
        rule.onAllNodesWithText("5×5 · ", substring = true).assertCountEquals(0)
        rule.mainClock.advanceTimeBy(200)
        repeat(20) {
            if (rule.onAllNodesWithText("5×5 · ", substring = true).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeByFrame()
        }
        rule.onNodeWithText("5×5 · ", substring = true).assertExists()
        waitForBoard()
        historyRow().performTouchInput { up() }

        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithContentDescription("5×5 board").fetchSemanticsNodes().isEmpty()
        }
        rule.onNodeWithText("History").assertExists()
    }


    @Test
    fun sharingFromHistoryShowsThatPuzzleAndBackReturnsToHistory() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tap("7×7")
        waitForBoard(7)
        tapIcon("History")
        waitForText("History")

        tapIcon("Share")
        waitForText("5×5 puzzle")
        tap("Back")

        waitForText("History")
    }

    @Test
    fun historyGroupsTodaysGamesUnderToday() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)

        tapIcon("History")

        waitForText("Today")
    }

    @Test
    fun swipingAHistoryEntryLeftDeletesIt() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tapIcon("History")
        waitForText("Today")

        historyRow().performTouchInput { swipeLeft() }
        rule.mainClock.advanceTimeBy(1_000)

        waitForText("No solved puzzles yet")
        assertEquals("", prefs.getString("history", null))
        rule.mainClock.advanceTimeBy(5_000)
        rule.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun undoRightAfterSwipingBringsTheEntryBack() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tapIcon("History")
        waitForText("Today")
        val saved = prefs.getString("history", null)
        historyRow().performTouchInput { swipeLeft() }
        rule.mainClock.advanceTimeBy(1_000)
        waitForText("Undo")

        tap("Undo")

        waitForText("· 5×5", substring = true)
        rule.mainClock.advanceTimeBy(1_000)
        historyRow().assertIsDisplayed()
        assertEquals(saved, prefs.getString("history", null))
    }

    @Test
    fun popupHistoryButtonOpensHistory() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)

        rule.onAllNodesWithContentDescription("History").onLast().performClick()

        waitForText("Today")
    }

    @Test
    fun quickShortSwipeDoesNotDeleteAHistoryEntry() {
        val level = LevelGenerator.generate(5, Random(Random(42).nextLong()))
        rule.setContent { GameScreen(prefs, Random(42)) }
        waitForBoard()
        drag(level, level.solution)
        tap("Next level")
        waitForBoard()
        rule.mainClock.advanceTimeBy(1_000)
        tapIcon("History")
        waitForText("Today")
        val saved = prefs.getString("history", null)

        historyRow().performTouchInput {
            swipe(start = centerRight, end = Offset(centerRight.x - width * 0.35f, centerRight.y), durationMillis = 80)
        }
        rule.mainClock.advanceTimeBy(1_000)

        historyRow().assertIsDisplayed()
        rule.onNodeWithText("Undo").assertDoesNotExist()
        assertEquals(saved, prefs.getString("history", null))
    }
}
