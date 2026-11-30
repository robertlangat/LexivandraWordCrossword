package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Loaded
import com.mobitech.lexivandrawordcrossword.ui.components.ScreenHeader
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

private data class JournalEntry(val word: String, val definition: String?, val bonus: Boolean)

@Composable
fun JournalScreen(vm: GameViewModel, l: Loaded) {
    val state by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val entries = remember(state.journal, state.levels) {
        val answers = state.journal.map { JournalEntry(it, l.content.glossary[it], bonus = false) }
        val bonus = state.bonusWords.filter { it !in state.journal }.map { JournalEntry(it, l.content.glossary[it], bonus = true) }
        (answers + bonus).sortedBy { it.word }
    }
    val shown = entries.filter { query.isBlank() || it.word.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "Vocabulary journal",
            onBack = { vm.back() },
            subtitle = "${state.journal.size} crossword words · ${state.bonusWords.size} bonus words",
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search your words") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        if (entries.isEmpty()) {
            Text(
                "Words you discover on your journey will be collected here, with short definitions.",
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.InkSoft,
            )
        }
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            items(shown, key = { it.word + it.bonus }) { e ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(Palette.Paper, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        e.word + if (e.bonus) "  · bonus" else "",
                        fontWeight = FontWeight.Bold,
                        color = if (e.bonus) Palette.Teal else Palette.Indigo,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        e.definition ?: "Bonus word — no definition bundled for this one yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (e.definition != null) Palette.Ink else Palette.InkSoft,
                    )
                }
            }
        }
    }
}
