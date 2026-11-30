package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.core.Destination
import com.mobitech.lexivandrawordcrossword.core.GameRules
import com.mobitech.lexivandrawordcrossword.core.GameState
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Loaded
import com.mobitech.lexivandrawordcrossword.ui.components.CoinChip
import com.mobitech.lexivandrawordcrossword.ui.components.DestinationArt
import com.mobitech.lexivandrawordcrossword.ui.components.ScreenHeader
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun JourneyScreen(vm: GameViewModel, l: Loaded) {
    val state by vm.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Journey", onBack = { vm.back() }, subtitle = "Six destinations, ${l.content.levels.size} puzzles") {
            CoinChip(state.coins)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(l.content.destinations, key = { it.id }) { d ->
                DestinationCard(vm, l, state, d)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationCard(vm: GameViewModel, l: Loaded, state: GameState, d: Destination) {
    val unlocked = GameRules.isDestinationUnlocked(l.content, state, d)
    val done = d.levels.count { state.progress(it.id).completed }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.Paper)
            .border(1.dp, Palette.Indigo.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
    ) {
        Box(Modifier.fillMaxWidth().height(120.dp)) {
            DestinationArt(d.id, d.theme, Modifier.fillMaxSize(), description = "Illustration of ${d.name}")
            if (!unlocked) {
                Box(
                    Modifier.fillMaxSize().background(Palette.IndigoDeep.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = Palette.Parchment)
                        Spacer(Modifier.size(8.dp))
                        Text("Finish the previous destination to unlock", color = Palette.Parchment)
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(d.name, style = MaterialTheme.typography.titleLarge)
                    Text(d.subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
                }
                Text("$done/${d.levels.size}", style = MaterialTheme.typography.titleMedium, color = Palette.Teal)
            }
            Spacer(Modifier.height(12.dp))
            PhraseRow(GameRules.phraseProgress(state, d))
            Text(
                "Hidden phrase · revealed by puzzles ${d.phrase.levelIndexes.joinToString(", ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkSoft,
            )
            if (done == d.levels.size) {
                Spacer(Modifier.height(8.dp))
                Text(d.phrase.meaning, style = MaterialTheme.typography.bodyMedium, color = Palette.Ink)
                Spacer(Modifier.height(8.dp))
                Text("Chapter fact: ${d.chapterFact}", style = MaterialTheme.typography.bodyMedium, color = Palette.Ink)
            }
            if (unlocked) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    d.levels.forEach { level ->
                        val p = state.progress(level.id)
                        val open = GameRules.isUnlocked(l.content, state, level)
                        val phraseLevel = level.indexInDestination in d.phrase.levelIndexes
                        val bg = when {
                            p.completed -> Palette.Teal
                            open -> Palette.Indigo
                            else -> Palette.ParchmentDark
                        }
                        val label = when {
                            p.completed -> "Puzzle ${level.indexInDestination}, completed. Tap to replay."
                            open -> "Puzzle ${level.indexInDestination}, ${if (p.inProgress) "in progress" else "ready"}"
                            else -> "Puzzle ${level.indexInDestination}, locked"
                        }
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .then(if (phraseLevel) Modifier.border(3.dp, Palette.Gold, CircleShape) else Modifier)
                                .clickable(enabled = open, role = Role.Button) { vm.openLevel(level) }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (open) {
                                Text(
                                    if (p.completed) "✓${level.indexInDestination}" else "${level.indexInDestination}",
                                    color = Palette.Parchment,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                            } else {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Palette.InkSoft, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Letter boxes for a destination's hidden phrase; unrevealed letters show as blanks. */
@Composable
fun PhraseRow(letters: List<Char?>) {
    FlowRowCompat(letters)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompat(letters: List<Char?>) {
    val words = mutableListOf<MutableList<Char?>>(mutableListOf())
    letters.forEach { if (it == ' ') words.add(mutableListOf()) else words.last().add(it) }
    val spoken = letters.joinToString("") { it?.toString() ?: "_" }
    FlowRow(
        Modifier.semantics { contentDescription = "Hidden phrase: $spoken" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        words.forEach { word ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                word.forEach { ch ->
                    Box(
                        Modifier
                            .size(22.dp, 28.dp)
                            .background(if (ch != null) Palette.Gold.copy(alpha = 0.3f) else Palette.ParchmentDark, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(ch?.toString() ?: "", fontWeight = FontWeight.Bold, color = Palette.Ink, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
