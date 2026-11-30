package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.core.Board
import com.mobitech.lexivandrawordcrossword.core.Economy
import com.mobitech.lexivandrawordcrossword.core.Level
import com.mobitech.lexivandrawordcrossword.core.SelectionPath
import com.mobitech.lexivandrawordcrossword.ui.FeedbackKind
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Loaded
import com.mobitech.lexivandrawordcrossword.ui.WordFeedback
import com.mobitech.lexivandrawordcrossword.ui.components.CoinChip
import com.mobitech.lexivandrawordcrossword.ui.components.CrosswordGrid
import com.mobitech.lexivandrawordcrossword.ui.components.LetterWheel
import com.mobitech.lexivandrawordcrossword.ui.components.ScreenHeader
import com.mobitech.lexivandrawordcrossword.ui.components.toColor
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun PuzzleScreen(vm: GameViewModel, l: Loaded, level: Level) {
    val state by vm.state.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val highlight by vm.highlight.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val progress = state.progress(level.id)
    val board = remember(level, progress) { Board(level, progress) }
    val destination = l.content.destinationOf(level)
    val settings = state.settings

    // Selection: a drag builds `path` and submits on release; taps build it and need Submit.
    var path by remember(level.id) { mutableStateOf(SelectionPath()) }
    var tapMode by remember(level.id) { mutableStateOf(false) }
    var beforeGesture by remember(level.id) { mutableStateOf(SelectionPath()) }
    var askHint by remember { mutableStateOf(false) }

    LaunchedEffect(feedback?.id) {
        if (feedback != null) {
            delay(2600)
            vm.clearFeedback()
        }
    }

    val sky = destination.theme.sky.toColor()
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(sky.copy(alpha = 0.35f), Palette.Parchment, Palette.Parchment))),
    ) {
        ScreenHeader(
            title = "${destination.name} · Puzzle ${level.indexInDestination}",
            subtitle = "Bonus words ${state.bonusTotal % Economy.BONUS_MILESTONE}/${Economy.BONUS_MILESTONE} · ${board.level.words.count { board.isSolved(it) }}/${level.words.size} words",
            onBack = { vm.back() },
        ) { CoinChip(state.coins) }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wheelSize = min(min(maxWidth * 0.62f, maxHeight * 0.40f), 300.dp)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                CrosswordGrid(
                    board = board,
                    highlight = highlight,
                    reduceMotion = settings.reduceMotion,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                FeedbackLine(feedback, settings.reduceMotion)
                WordPreview(path.word(level.letters))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SideButton(label = "Shuffle", detail = "free", enabled = true) {
                        path = SelectionPath()
                        tapMode = false
                        vm.shuffle(level)
                    }
                    LetterWheel(
                        letters = level.letters,
                        order = board.wheel(),
                        selected = path.tiles,
                        onGestureStart = { tile ->
                            beforeGesture = if (tapMode) path else SelectionPath()
                            path = SelectionPath(listOf(tile))
                            vm.onTileEntered()
                        },
                        onGestureEnter = { tile ->
                            val next = path.enter(tile)
                            if (next != path) {
                                path = next
                                vm.onTileEntered()
                            }
                        },
                        onGestureEnd = { moved, first ->
                            if (moved && path.tiles.size >= 2) {
                                vm.submit(level, path.tiles)
                                path = SelectionPath()
                                tapMode = false
                            } else {
                                // A tap (or a tiny drag on one tile) toggles that tile in the tap selection.
                                path = beforeGesture.tap(first)
                                tapMode = !path.isEmpty
                            }
                        },
                        onAccessibilityTap = { tile ->
                            path = (if (tapMode) path else SelectionPath()).tap(tile)
                            tapMode = !path.isEmpty
                        },
                        modifier = Modifier.size(wheelSize),
                    )
                    SideButton(
                        label = "Hint",
                        detail = "${Economy.HINT_COST} coins",
                        enabled = !busy && !board.isComplete,
                    ) {
                        if (settings.confirmHints) askHint = true else vm.useHint(level)
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tapMode && !path.isEmpty) {
                        TextButton(onClick = { path = SelectionPath(); tapMode = false }) { Text("Clear") }
                        Button(
                            onClick = {
                                vm.submit(level, path.tiles)
                                path = SelectionPath()
                                tapMode = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Palette.Teal),
                        ) { Text("Submit word") }
                    } else if (board.isComplete) {
                        Button(onClick = { vm.showJourney() }) { Text("Puzzle complete · Journey map") }
                    } else {
                        Text(
                            "Swipe across letters, or tap them and press Submit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkSoft,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (askHint) {
        val canAfford = state.coins >= Economy.HINT_COST
        AlertDialog(
            onDismissRequest = { askHint = false },
            title = { Text("Use a hint?") },
            text = {
                Text(
                    if (canAfford) {
                        "Reveal one letter for ${Economy.HINT_COST} coins. You have ${state.coins} coins."
                    } else {
                        "A hint costs ${Economy.HINT_COST} coins and you have ${state.coins}. Find bonus words or finish puzzles to earn more."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = canAfford,
                    onClick = {
                        askHint = false
                        vm.useHint(level)
                    },
                ) { Text("Spend ${Economy.HINT_COST}") }
            },
            dismissButton = { TextButton(onClick = { askHint = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SideButton(label: String, detail: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(width = 76.dp, height = 64.dp),
        shape = RoundedCornerShape(18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(detail, fontSize = 11.sp)
        }
    }
}

@Composable
private fun WordPreview(word: String) {
    Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) {
        if (word.isNotEmpty()) {
            Text(
                word,
                modifier = Modifier
                    .background(Palette.Indigo, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Current word $word" },
                color = Palette.Parchment,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 3.sp,
            )
        }
    }
}

@Composable
private fun FeedbackLine(feedback: WordFeedback?, reduceMotion: Boolean) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(feedback?.id) {
        if (feedback?.kind == FeedbackKind.Invalid && !reduceMotion) {
            for (x in listOf(12f, -12f, 8f, -8f, 4f, 0f)) shake.animateTo(x, tween(45))
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .padding(horizontal = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = feedback, label = "feedback") { fb ->
            if (fb != null) {
                val color = when (fb.kind) {
                    FeedbackKind.Found -> Palette.Teal
                    FeedbackKind.Bonus -> Palette.Indigo
                    FeedbackKind.Repeat -> Palette.InkSoft
                    FeedbackKind.Invalid -> Palette.Error
                    FeedbackKind.Info -> Palette.Ink
                }
                Text(
                    fb.message,
                    modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
        }
    }
}
