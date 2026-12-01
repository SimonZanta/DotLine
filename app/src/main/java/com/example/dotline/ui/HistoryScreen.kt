package com.example.dotline.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dotline.game.HistoryEntry
import com.example.dotline.game.Level
import com.example.dotline.game.Progress
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onReplay: (HistoryEntry) -> Unit,
    onShare: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onRestore: (HistoryEntry) -> Unit,
    onPlay: () -> Unit,
    onScan: () -> Unit,
    from: Screen,
) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMM", locale)
    val timeFormat = DateTimeFormatter.ofPattern("HH:mm", locale)
    var preview by remember { mutableStateOf<HistoryEntry?>(null) }
    var removed by remember { mutableStateOf<HistoryEntry?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            delay(4_000)
            removed = null
        }
    }
    val blur by animateDpAsState(if (preview != null) 14.dp else 0.dp, tween(300), label = "blur")
    val days = entries.reversed().groupBy { Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate() }

    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        Column(
            Modifier
                .fillMaxSize()
                .blur(blur)
                .safeDrawingPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            Text("History", color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (entries.isEmpty()) {
                Text("No solved puzzles yet", color = Palette.Muted, fontSize = 16.sp)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 130.dp)) {
                for ((day, dayEntries) in days) {
                    item(key = "day-$day") {
                        val label = when (day) {
                            today -> "Today"
                            today.minusDays(1) -> "Yesterday"
                            else -> day.format(dayFormat)
                        }
                        Text(
                            label,
                            color = Palette.Muted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .animateItem(fadeInSpec = tween(600), placementSpec = tween(500), fadeOutSpec = tween(500))
                                .padding(top = 12.dp, start = 4.dp),
                        )
                    }
                    items(dayEntries, key = { it.finishedAt }) { entry ->
                        var rowWidth by remember { mutableIntStateOf(0) }
                        lateinit var dismissState: SwipeToDismissBoxState
                        dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                val pastHalf = Math.abs(dismissState.requireOffset()) >= rowWidth / 2f
                                val remove = value == SwipeToDismissBoxValue.EndToStart && pastHalf
                                if (remove) {
                                    onDelete(entry)
                                    removed = entry
                                }
                                remove || value == SwipeToDismissBoxValue.Settled
                            },
                            positionalThreshold = { totalDistance -> totalDistance / 2 },
                        )
                        LaunchedEffect(Unit) {
                            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                        }
                        SwipeToDismissBox(
                            state = dismissState,
                            modifier = Modifier
                                .animateItem(fadeInSpec = tween(600), placementSpec = tween(500), fadeOutSpec = tween(500))
                                .onSizeChanged { rowWidth = it.width },
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Palette.Delete)
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            },
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (entry.daily) Palette.DailyTint else Palette.Surface)
                                    .pointerInput(entry) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            val endedBeforeHold = withTimeoutOrNull(500) {
                                                waitForUpOrCancellation()
                                                true
                                            }
                                            if (endedBeforeHold == null) {
                                                preview = entry
                                                do {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    event.changes.forEach { it.consume() }
                                                } while (event.changes.any { it.pressed })
                                                preview = null
                                            }
                                        }
                                    }
                                    .clickable { onReplay(entry) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val level = remember(entry) { Level(entry.size, entry.numbers, emptyList(), entry.walls) }
                                Board(Progress(level), Palette.PathColors[0], onPress = {}, onDrag = {}, modifier = Modifier.size(64.dp), interactive = false)
                                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                    Text(
                                        formatTime(entry.timeMs) + hintsLabel(entry.hints),
                                        color = Palette.Ink,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        Instant.ofEpochMilli(entry.finishedAt).atZone(zone).format(timeFormat) + " · ${entry.size}×${entry.size}" + (entry.difficulty?.let { " · ${it.name}" } ?: "") + if (entry.daily) " · Daily" else "",
                                        color = Palette.Muted,
                                        fontSize = 13.sp,
                                    )
                                }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Palette.Chip)
                                        .clickable { onShare(entry) }
                                        .padding(14.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Palette.Ink, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                removed != null,
                enter = fadeIn(tween(200)) + slideInVertically { it },
                exit = fadeOut(tween(200)) + slideOutVertically { it },
            ) {
                Row(
                    Modifier
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(50), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                        .clip(RoundedCornerShape(50))
                        .background(Palette.Ink)
                        .padding(start = 24.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Puzzle removed", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(
                        "Undo",
                        color = Palette.PathColors[0],
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                removed?.let(onRestore)
                                removed = null
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
            BottomBar(active = Screen.History, from = from, onHistory = {}, onPlay = onPlay, onScan = onScan)
        }

        AnimatedVisibility(preview != null, enter = fadeIn(tween(200))) {
            val shown = preview
            if (shown != null) LevelPreview(shown)
        }
    }
}

@Composable
private fun LevelPreview(entry: HistoryEntry) {
    val level = remember(entry) { Level(entry.size, entry.numbers, emptyList(), entry.walls) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Ink.copy(alpha = 0.18f))
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                .clip(RoundedCornerShape(32.dp))
                .background(Palette.Background)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${entry.size}×${entry.size} · ${formatTime(entry.timeMs)}${hintsLabel(entry.hints)}",
                color = Palette.Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))
            Board(Progress(level), Palette.PathColors[0], onPress = {}, onDrag = {}, modifier = Modifier.fillMaxWidth())
        }
    }
}
