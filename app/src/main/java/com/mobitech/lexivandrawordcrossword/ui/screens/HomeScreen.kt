package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.core.GameRules
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Loaded
import com.mobitech.lexivandrawordcrossword.ui.Screen
import com.mobitech.lexivandrawordcrossword.ui.components.CoinChip
import com.mobitech.lexivandrawordcrossword.ui.components.DestinationArt
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun HomeScreen(vm: GameViewModel, l: Loaded) {
    val state by vm.state.collectAsStateWithLifecycle()
    val next = GameRules.continueLevel(l.content, state)
    val destination = l.content.destinationOf(next)
    val completed = l.content.levels.count { state.progress(it.id).completed }
    val allDone = completed == l.content.levels.size
    val resuming = state.progress(next.id).inProgress

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { CoinChip(state.coins) }
        Spacer(Modifier.height(8.dp))
        Text("Lexivandra", style = MaterialTheme.typography.displaySmall, color = Palette.Indigo)
        Text(
            "WordCrossword · a word journey",
            style = MaterialTheme.typography.titleMedium,
            color = Palette.Teal,
        )
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            DestinationArt(
                destination.id, destination.theme, Modifier.fillMaxSize(),
                description = "Illustration of ${destination.name}",
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Palette.Paper.copy(alpha = 0.88f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(destination.name, style = MaterialTheme.typography.titleLarge, color = Palette.Ink)
                Text(destination.subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { vm.continueJourney() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Indigo),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when {
                        allDone -> "Replay the final puzzle"
                        resuming -> "Continue"
                        completed == 0 -> "Start the journey"
                        else -> "Continue"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Palette.Parchment,
                )
                Text(
                    "${destination.name} · Puzzle ${next.indexInDestination} of ${destination.levels.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Parchment.copy(alpha = 0.85f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        HomeLink("Journey map & levels") { vm.navigate(Screen.Journey) }
        HomeLink("Vocabulary journal") { vm.navigate(Screen.Journal) }
        HomeLink("Settings") { vm.navigate(Screen.Settings) }
        Spacer(Modifier.height(20.dp))
        Text(
            "$completed of ${l.content.levels.size} puzzles solved · ${state.bonusTotal} bonus words",
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.InkSoft,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun HomeLink(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Palette.Indigo)
    }
}
