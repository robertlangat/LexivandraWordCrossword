package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.components.ScreenHeader
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun AboutScreen(vm: GameViewModel) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("About & credits", onBack = { vm.back() })
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Section(
                "Lexivandra WordCrossword",
                "An original word-puzzle journey. Puzzle layouts, destination notes and facts, " +
                    "word definitions, illustrations, sounds and the app icon were created for this game.",
            )
            Section(
                "Word list",
                "Bonus words are checked offline against a list derived from SCOWL (Spell Checker Oriented Word Lists) " +
                    "by Kevin Atkinson, via the Hunspell en_US dictionary. Copyright 2000-2011 Kevin Atkinson. " +
                    "Permission to use, copy, modify, distribute and sell these word lists, the associated scripts, " +
                    "the output created from the scripts, and its documentation for any purpose is hereby granted " +
                    "without fee, provided that the above copyright notice appears in all copies and that both that " +
                    "copyright notice and this permission notice appear in supporting documentation. Kevin Atkinson " +
                    "makes no representations about the suitability of this array for any purpose. It is provided " +
                    "\"as is\" without express or implied warranty. SCOWL also incorporates public-domain sources " +
                    "and WordNet 1.6 (Copyright 1997 Princeton University).",
            )
            Section(
                "Artwork and sound",
                "Destination scenes are drawn in code from simple shapes; the chimes are synthesised on the device. " +
                    "No third-party images or audio files are bundled.",
            )
            Section(
                "Privacy & ads",
                "Lexivandra is free and supported by ads from Google AdMob. Ads may use your device's advertising ID; " +
                    "where required by law you are asked for consent first, and you can change your choice in Settings. " +
                    "There are no accounts or in-app purchases, and your game progress stays on your device. " +
                    "Privacy policy: github.com/robertlangat/LexivandraWordCrossword/blob/main/PRIVACY_POLICY.md",
            )
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = Palette.Indigo)
    Spacer(Modifier.height(6.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = Palette.Ink)
    Spacer(Modifier.height(20.dp))
}
