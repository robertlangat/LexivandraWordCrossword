package com.mobitech.lexivandrawordcrossword.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobitech.lexivandrawordcrossword.ads.BannerAd
import com.mobitech.lexivandrawordcrossword.ui.screens.AboutScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.CompletionScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.HomeScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.JournalScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.JourneyScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.PuzzleScreen
import com.mobitech.lexivandrawordcrossword.ui.screens.SettingsScreen
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun LexivandraRoot(vm: GameViewModel = viewModel()) {
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val stack by vm.backStack.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity

    BackHandler(enabled = true) {
        if (!vm.back()) activity?.finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Parchment)
            .safeDrawingPadding(),
    ) {
        val l = loaded
        if (l == null) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Lexivandra", style = MaterialTheme.typography.displaySmall, color = Palette.Indigo)
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(color = Palette.Teal)
            }
        } else {
            val screen = stack.last()
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { ScreenContent(vm, l, screen) }
                // No banner on the puzzle screen: it sits right next to the letter wheel,
                // where accidental taps would be likely (and against AdMob policy).
                if (screen !is Screen.Puzzle) BannerAd(vm.ads)
            }
        }
    }
}

@Composable
private fun ScreenContent(vm: GameViewModel, l: Loaded, screen: Screen) {
    when (screen) {
        Screen.Home -> HomeScreen(vm, l)
        Screen.Journey -> JourneyScreen(vm, l)
        is Screen.Puzzle -> {
            val level = l.content.level(screen.levelId)
            if (level != null) PuzzleScreen(vm, l, level) else MissingLevel(vm)
        }
        is Screen.Complete -> {
            val level = l.content.level(screen.levelId)
            if (level != null) CompletionScreen(vm, l, level, screen.coinsAwarded, screen.firstTime) else MissingLevel(vm)
        }
        Screen.Journal -> JournalScreen(vm, l)
        Screen.Settings -> SettingsScreen(vm)
        Screen.About -> AboutScreen(vm)
    }
}

/** A saved screen pointed at a level that no longer exists (e.g. after a content update). */
@Composable
private fun MissingLevel(vm: GameViewModel) {
    LaunchedEffect(Unit) { vm.goHome() }
}
