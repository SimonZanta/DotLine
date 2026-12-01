package com.example.dotline.ui

import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.blur
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.dotline.BuildConfig
import com.example.dotline.game.History
import com.example.dotline.game.HistoryEntry
import com.example.dotline.game.LevelGenerator
import com.example.dotline.game.Progress
import com.example.dotline.game.Puzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.width
import java.time.LocalDate
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import com.example.dotline.game.PuzzlePreparer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.dotline.game.Difficulty
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Shuffle
import kotlin.random.Random

enum class Screen { Game, History, Share, Scan }

@Composable
fun GameScreen(prefs: SharedPreferences, random: Random = Random.Default) {
    var levelNumber by remember { mutableIntStateOf(prefs.getInt("level", 1)) }
    val scope = rememberCoroutineScope()
    val preparer = remember { PuzzlePreparer(scope, random) }
    var difficultySetting by remember { mutableStateOf(Difficulty.entries.firstOrNull { it.name == prefs.getString("difficulty", "Medium") }) }
    var puzzle by remember {
        val size = prefs.getInt("size", 5)
        val difficulty = difficultySetting ?: preparer.randomDifficulty()
        mutableStateOf(Puzzle(size, preparer.nextSeed(size, difficulty), difficulty))
    }
    var showSettings by remember { mutableStateOf(false) }
    var resultHidden by remember { mutableStateOf(false) }
    var sizeSetting by remember { mutableIntStateOf(puzzle.size) }
    var loading by remember { mutableStateOf<Job?>(null) }
    var taken by remember { mutableStateOf<PuzzlePreparer.Prepared?>(null) }
    var loads by remember { mutableIntStateOf(0) }
    var progress by remember { mutableStateOf<Progress?>(null) }
    var history by remember { mutableStateOf(History.decode(prefs.getString("history", "") ?: "")) }
    var screen by remember { mutableStateOf(Screen.Game) }
    var sharing by remember { mutableStateOf(puzzle) }
    var shareBackTo by remember { mutableStateOf(Screen.Game) }
    var lastTab by remember { mutableStateOf(Screen.Game) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var hints by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(prefs.getBoolean("showTimer", false)) }
    val haptics = LocalHapticFeedback.current
    val solved = progress?.isSolved == true
    val shownTime = elapsed + hints * 1_000L
    val baseColor = if (puzzle.daily) Palette.Daily else Palette.PathColors[(levelNumber - 1) % Palette.PathColors.size]
    val pathColor by animateColorAsState(if (solved) Palette.Success else baseColor, tween(600), label = "path")

    LaunchedEffect(puzzle, loads) {
        progress = null
        val level = taken?.takeIf { it.puzzle == puzzle }?.level
            ?: withContext(Dispatchers.Default) { LevelGenerator.generate(puzzle.size, Random(puzzle.seed), puzzle.difficulty) }
        taken = null
        preparer.start(puzzle.size, puzzle.difficulty ?: Difficulty.Medium)
        if (BuildConfig.DEBUG) Log.d("Dotline", "puzzle=${puzzle.code} solution=${level.solution.joinToString(",")}")
        progress = Progress(level)
        elapsed = 0
        hints = 0
        started = false
        resultHidden = false
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(progress?.level, solved, screen, started) {
        if (progress == null || solved || screen != Screen.Game || !started) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val startedAt = SystemClock.elapsedRealtime() - elapsed
            while (true) {
                delay(250)
                elapsed = SystemClock.elapsedRealtime() - startedAt
            }
        }
    }

    LaunchedEffect(solved) {
        if (!solved) return@LaunchedEffect
        val level = progress!!.level
        history = history + HistoryEntry(System.currentTimeMillis(), puzzle.size, puzzle.seed, shownTime, hints, level.numbers, level.walls, puzzle.daily, puzzle.difficulty)
        prefs.edit { putString("history", History.encode(history)) }
    }

    fun load(next: Puzzle) {
        loading?.cancel()
        sizeSetting = next.size
        puzzle = next
        loads++
        prefs.edit { putInt("size", next.size) }
    }

    fun loadNew(size: Int) {
        progress = null
        sizeSetting = size
        loading?.cancel()
        loading = scope.launch {
            val prepared = preparer.take(size, difficultySetting ?: preparer.randomDifficulty())
            taken = prepared
            load(prepared.puzzle)
        }
    }

    fun update(next: Progress) {
        val before = progress ?: return
        if (before.isSolved) return
        if (next.path.size > before.path.size) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (next.isSolved) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (next.path.isNotEmpty()) started = true
        progress = next
    }

    fun share(target: Puzzle, from: Screen) {
        sharing = target
        shareBackTo = from
        screen = Screen.Share
    }

    fun go(to: Screen) {
        lastTab = screen
        screen = to
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    BackHandler(enabled = screen != Screen.Game) { go(if (screen == Screen.Share) shareBackTo else Screen.Game) }

    when (screen) {
        Screen.History -> {
            HistoryScreen(
                entries = history,
                onReplay = { entry ->
                    load(Puzzle(entry.size, entry.seed, entry.difficulty, daily = entry.daily))
                    go(Screen.Game)
                },
                onShare = { entry -> share(Puzzle(entry.size, entry.seed, entry.difficulty, friendTimeMs = entry.timeMs), Screen.History) },
                onDelete = { entry ->
                    history = history.filter { it != entry }
                    prefs.edit { putString("history", History.encode(history)) }
                },
                onRestore = { entry ->
                    history = (history + entry).sortedBy { it.finishedAt }
                    prefs.edit { putString("history", History.encode(history)) }
                },
                onPlay = { go(Screen.Game) },
                onScan = { go(Screen.Scan) },
                from = lastTab,
            )
            return
        }
        Screen.Share -> {
            ShareScreen(sharing, onBack = { screen = shareBackTo })
            return
        }
        Screen.Scan -> {
            ScanScreen(
                onScanned = { scanned ->
                    load(scanned)
                    go(Screen.Game)
                },
                onHistory = { go(Screen.History) },
                onPlay = { go(Screen.Game) },
                from = lastTab,
            )
            return
        }
        Screen.Game -> Unit
    }

    val showResult = solved && !resultHidden
    val blur by animateDpAsState(if (showResult || showSettings) 14.dp else 0.dp, tween(400), label = "blur")

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .blur(blur)
                .safeDrawingPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dotline", color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (puzzle.daily) "Daily puzzle" else "Level $levelNumber",
                        color = if (puzzle.daily) Palette.Daily else Palette.Muted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                PillButton("Daily", enabled = true, icon = Icons.Rounded.Today) {
                    val today = LocalDate.now()
                    load(Puzzle.daily(today, puzzle.size, difficultySetting ?: Puzzle.dailyDifficulty(today)))
                }
                Spacer(Modifier.width(12.dp))
                PillButton("Settings", enabled = true, icon = Icons.Rounded.Tune) { showSettings = true }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .shadow(6.dp, RoundedCornerShape(50), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                        .clip(RoundedCornerShape(50))
                        .background(Palette.Surface)
                        .clickable {
                            showTimer = !showTimer
                            prefs.edit { putBoolean("showTimer", showTimer) }
                        }
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "Timer", tint = Palette.Ink, modifier = Modifier.size(28.dp))
                    AnimatedVisibility(showTimer) {
                        Text(
                            formatTime(elapsed),
                            color = Palette.Ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Palette.Chip)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (difficultySetting == null) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Random difficulty", tint = Palette.Ink, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(puzzleLabel(puzzle), color = Palette.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))

            val current = progress
            if (current == null) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = baseColor, modifier = Modifier.size(36.dp))
                }
            } else {
                Board(
                    progress = current,
                    pathColor = pathColor,
                    onPress = { cell -> if (solved) resultHidden = false else progress?.let { update(it.press(cell)) } },
                    onDrag = { cell -> progress?.let { update(it.dragTo(cell)) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillButton("Undo", enabled = !solved, icon = Icons.AutoMirrored.Rounded.Undo) { progress?.let { update(it.undo()) } }
                PillButton("Restart", enabled = !solved, icon = Icons.Rounded.RestartAlt) { progress?.let { update(it.clear()) } }
                PillButton("Hint", enabled = !solved && current != null, icon = Icons.Rounded.Lightbulb) {
                    progress?.let {
                        hints++
                        update(it.hint())
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillButton("New", enabled = true, icon = Icons.Rounded.Add) { loadNew(puzzle.size) }
                PillButton("Share", enabled = current != null, icon = Icons.Rounded.Share) { share(puzzle.copy(friendTimeMs = null), Screen.Game) }
            }

            Spacer(Modifier.height(100.dp))
        }

        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            BottomBar(
                active = Screen.Game,
                from = lastTab,
                onHistory = { go(Screen.History) },
                onPlay = { go(Screen.Game) },
                onScan = { go(Screen.Scan) },
            )
        }

        AnimatedVisibility(showSettings, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
            SettingsPopup(
                size = sizeSetting,
                difficulty = difficultySetting,
                onDismiss = { showSettings = false },
                onChange = { size, difficulty ->
                    difficultySetting = difficulty
                    prefs.edit { putString("difficulty", difficulty?.name ?: "Random") }
                    if (puzzle.daily) {
                        val today = LocalDate.now()
                        load(Puzzle.daily(today, size, difficulty ?: Puzzle.dailyDifficulty(today)))
                    } else {
                        loadNew(size)
                    }
                },
            )
        }

        AnimatedVisibility(showResult, enter = fadeIn(tween(300)), exit = fadeOut(tween(200))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Palette.Ink.copy(alpha = 0.18f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { resultHidden = true }
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .animateEnterExit(enter = scaleIn(tween(300), initialScale = 0.9f))
                        .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                        .clip(RoundedCornerShape(32.dp))
                        .background(Palette.Surface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Solved!", color = Palette.Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(formatTime(shownTime), color = Palette.Ink, fontSize = 44.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${puzzleLabel(puzzle)}${if (puzzle.daily) " · Daily" else ""}${hintsLabel(hints)}",
                        color = Palette.Muted,
                        fontSize = 16.sp,
                    )
                    val friendTime = puzzle.friendTimeMs
                    if (friendTime != null) {
                        val diff = shownTime - friendTime
                        val gap = if (Math.abs(diff) >= 60_000) formatTime(Math.abs(diff)) else "${Math.abs(diff) / 1000} s"
                        val verdict = when {
                            Math.abs(diff) < 1_000 -> "same time"
                            diff < 0 -> "you were $gap faster"
                            else -> "your friend was $gap faster"
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Friend: ${formatTime(friendTime)} · $verdict",
                            color = Palette.Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Next level",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(Palette.Ink)
                            .clickable {
                                levelNumber++
                                prefs.edit { putInt("level", levelNumber) }
                                loadNew(puzzle.size)
                            }
                            .padding(vertical = 16.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            PillButton("Replay", enabled = true, icon = Icons.Rounded.Refresh) { load(puzzle) }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            PillButton("Share", enabled = true, icon = Icons.Rounded.Share) { share(puzzle.copy(friendTimeMs = shownTime), Screen.Game) }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            PillButton("History", enabled = true, icon = Icons.Rounded.History) { go(Screen.History) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PillButton(label: String, enabled: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val color = if (enabled) Palette.Ink else Palette.Muted
    Row(
        Modifier
            .shadow(6.dp, RoundedCornerShape(50), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
            .clip(RoundedCornerShape(50))
            .background(Palette.Surface)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (icon != null) 15.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
        } else {
            Text(label, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun BottomBar(active: Screen, from: Screen, onHistory: () -> Unit, onPlay: () -> Unit, onScan: () -> Unit) {
    val items = listOf(
        NavItem("History", Icons.Rounded.History, Screen.History, onHistory),
        NavItem("Play", Icons.Rounded.PlayArrow, Screen.Game, onPlay),
        NavItem("Scan", Icons.Rounded.QrCodeScanner, Screen.Scan, onScan),
    )
    val activeIndex = items.indexOfFirst { it.screen == active }
    val fromIndex = items.indexOfFirst { it.screen == from }.takeIf { it >= 0 } ?: activeIndex
    val bubble = remember { Animatable(fromIndex.toFloat()) }
    LaunchedEffect(activeIndex) { bubble.animateTo(activeIndex.toFloat(), tween(350)) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val slot = maxWidth / items.size
        Row(
            Modifier
                .padding(top = 22.dp)
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Palette.Surface)
                .navigationBarsPadding()
                .height(72.dp),
        ) {
            for (item in items) {
                val isActive = item.screen == active
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = item.onClick)
                        .padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    if (!isActive) {
                        Icon(item.icon, contentDescription = null, tint = Palette.NavIdle, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        item.label,
                        color = if (isActive) Palette.Ink else Palette.NavIdle,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    )
                }
            }
        }
        Box(
            Modifier
                .offset(x = slot * (bubble.value + 0.5f) - 30.dp)
                .size(60.dp)
                .shadow(10.dp, CircleShape, ambientColor = Palette.Ink, spotColor = Palette.Ink)
                .clip(CircleShape)
                .background(Palette.Background)
                .padding(5.dp)
                .clip(CircleShape)
                .background(Palette.Ink),
            contentAlignment = Alignment.Center,
        ) {
            Icon(items[activeIndex].icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector, val screen: Screen, val onClick: () -> Unit)

@Composable
fun BottomPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .shadow(12.dp, RoundedCornerShape(50), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
            .clip(RoundedCornerShape(50))
            .background(Palette.Ink)
            .clickable(onClick = onClick)
            .padding(horizontal = 32.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsPopup(size: Int, difficulty: Difficulty?, onDismiss: () -> Unit, onChange: (Int, Difficulty?) -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Ink.copy(alpha = 0.18f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                .clip(RoundedCornerShape(32.dp))
                .background(Palette.Surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Settings", color = Palette.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text("Grid", color = Palette.NavIdle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (option in Puzzle.sizes) {
                    ChoiceChip("$option×$option", option == size) { if (option != size) onChange(option, difficulty) }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Difficulty", color = Palette.NavIdle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (option in Difficulty.entries) {
                    ChoiceChip(option.name, option == difficulty) { if (option != difficulty) onChange(size, option) }
                }
            }
            Spacer(Modifier.height(10.dp))
            ChoiceChip("Random", difficulty == null, Icons.Rounded.Shuffle) { if (difficulty != null) onChange(size, null) }
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val color = if (selected) Color.White else Palette.Ink
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Palette.Ink else Palette.Chip)
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun puzzleLabel(puzzle: Puzzle): String = "${puzzle.size}×${puzzle.size}" + (puzzle.difficulty?.let { " · ${it.name}" } ?: "")

fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

fun hintsLabel(hints: Int): String = when (hints) {
    0 -> ""
    1 -> " · 1 hint"
    else -> " · $hints hints"
}
