package com.example.dotline.ui

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.dotline.game.Level
import com.example.dotline.game.LevelGenerator
import com.example.dotline.game.Progress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dotline.game.HistoryEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onReplay: (HistoryEntry) -> Unit,
    onShare: (HistoryEntry) -> Unit,
    onBack: () -> Unit,
) {
    val dateFormat = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
    var preview by remember { mutableStateOf<HistoryEntry?>(null) }
    val blur by animateDpAsState(if (preview != null) 14.dp else 0.dp, tween(300), label = "blur")
    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        Column(
            Modifier
                .fillMaxSize()
                .blur(blur)
                .safeDrawingPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("History", color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                PillButton("Back", enabled = true, onClick = onBack)
            }
            Spacer(Modifier.height(20.dp))
            if (entries.isEmpty()) {
                Text("No solved puzzles yet", color = Palette.Muted, fontSize = 16.sp)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(entries.reversed()) { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Palette.Surface)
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
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${entry.size}×${entry.size}",
                            color = Palette.Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Palette.Chip)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                formatTime(entry.timeMs) + hintsLabel(entry.hints),
                                color = Palette.Ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(dateFormat.format(Date(entry.finishedAt)), color = Palette.Muted, fontSize = 13.sp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                            PillButton("Replay", enabled = true, icon = Icons.Rounded.Refresh) { onReplay(entry) }
                            PillButton("Share", enabled = true, icon = Icons.Rounded.Share) { onShare(entry) }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(preview != null, enter = fadeIn(tween(200))) {
            val shown = preview
            if (shown != null) LevelPreview(shown)
        }
    }
}

@Composable
private fun LevelPreview(entry: HistoryEntry) {
    val level by produceState<Level?>(null, entry) {
        value = withContext(Dispatchers.Default) { LevelGenerator.generate(entry.size, Random(entry.seed)) }
    }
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
            val shown = level
            if (shown == null) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Muted, modifier = Modifier.size(32.dp))
                }
            } else {
                Board(Progress(shown), Palette.PathColors[0], onPress = {}, onDrag = {}, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
