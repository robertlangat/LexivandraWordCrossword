package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.core.GameRules
import com.mobitech.lexivandrawordcrossword.core.Level
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Loaded
import com.mobitech.lexivandrawordcrossword.ui.components.CoinChip
import com.mobitech.lexivandrawordcrossword.ui.components.findActivity
import com.mobitech.lexivandrawordcrossword.ui.components.DestinationArt
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun CompletionScreen(vm: GameViewModel, l: Loaded, level: Level, coinsAwarded: Int, firstTime: Boolean) {
    val state by vm.state.collectAsStateWithLifecycle()
    val destination = l.content.destinationOf(level)
    val next = l.content.next(level)
    val chapterDone = level.indexInDestination == destination.levels.size
    val isPhraseLevel = level.indexInDestination in destination.phrase.levelIndexes
    val phrase = GameRules.phraseProgress(state, destination)
    val phraseComplete = phrase.none { it == null }
    val activity = LocalContext.current.findActivity()
    // Interstitials only appear here, as the player leaves the completion page.
    fun leave(action: () -> Unit) = vm.ads.showInterstitialIfDue(activity, action)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp))) {
            DestinationArt(destination.id, destination.theme, Modifier.fillMaxSize(), description = "Illustration of ${destination.name}")
            CoinChip(state.coins, Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (chapterDone) "${destination.name} complete!" else "Puzzle complete!",
            style = MaterialTheme.typography.headlineMedium,
            color = Palette.Indigo,
            textAlign = TextAlign.Center,
        )
        Text(
            if (firstTime) "+$coinsAwarded coins" else "Replay finished · rewards were already collected",
            style = MaterialTheme.typography.titleMedium,
            color = if (firstTime) Palette.Teal else Palette.InkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))

        val fact = level.fact
        val note = level.note
        if (fact != null) JournalCard("Did you know?", fact)
        if (note != null) JournalCard("From the travel journal", note)

        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .background(Palette.Paper, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Text(
                if (isPhraseLevel && firstTime) "New letters in the hidden phrase!" else "Hidden phrase",
                style = MaterialTheme.typography.titleMedium,
                color = Palette.Indigo,
            )
            Spacer(Modifier.height(8.dp))
            PhraseRow(phrase)
            if (phraseComplete) {
                Spacer(Modifier.height(6.dp))
                Text(destination.phrase.meaning, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (chapterDone) {
            Spacer(Modifier.height(12.dp))
            JournalCard("Chapter fact · ${destination.name}", destination.chapterFact)
            if (next != null) {
                val nextDest = l.content.destinationOf(next)
                Text(
                    "Next stop unlocked: ${nextDest.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.Teal,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Text(
                    "You have completed the whole Lexivandra journey. Every puzzle can be replayed from the Journey map.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        if (next != null) {
            Button(
                onClick = { leave { vm.openLevel(next, replaceCurrent = true) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Indigo),
                shape = RoundedCornerShape(18.dp),
            ) { Text("Next puzzle", style = MaterialTheme.typography.titleMedium) }
        }
        OutlinedButton(
            onClick = { leave { vm.openLevel(level, replaceCurrent = true) } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text("Replay this puzzle") }
        OutlinedButton(
            onClick = { leave { vm.showJourney() } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text("Journey map") }
    }
}

@Composable
private fun JournalCard(title: String, body: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Palette.Paper, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.Teal)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Palette.Ink)
    }
}
