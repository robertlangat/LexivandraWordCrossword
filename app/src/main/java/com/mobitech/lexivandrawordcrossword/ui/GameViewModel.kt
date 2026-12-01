package com.mobitech.lexivandrawordcrossword.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mobitech.lexivandrawordcrossword.LexivandraApp
import com.mobitech.lexivandrawordcrossword.core.Cell
import com.mobitech.lexivandrawordcrossword.core.Completion
import com.mobitech.lexivandrawordcrossword.core.Economy
import com.mobitech.lexivandrawordcrossword.core.GameContent
import com.mobitech.lexivandrawordcrossword.core.GameRepository
import com.mobitech.lexivandrawordcrossword.core.GameRules
import com.mobitech.lexivandrawordcrossword.core.GameState
import com.mobitech.lexivandrawordcrossword.core.HintResult
import com.mobitech.lexivandrawordcrossword.core.Level
import com.mobitech.lexivandrawordcrossword.core.Settings
import com.mobitech.lexivandrawordcrossword.core.SubmitResult
import com.mobitech.lexivandrawordcrossword.core.WordDictionary
import com.mobitech.lexivandrawordcrossword.feedback.Haptics
import com.mobitech.lexivandrawordcrossword.feedback.Sound
import com.mobitech.lexivandrawordcrossword.feedback.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

sealed interface Screen {
    data object Home : Screen
    data object Journey : Screen
    data class Puzzle(val levelId: String) : Screen
    data class Complete(val levelId: String, val coinsAwarded: Int, val firstTime: Boolean) : Screen
    data object Journal : Screen
    data object Settings : Screen
    data object About : Screen
}

enum class FeedbackKind { Found, Bonus, Repeat, Invalid, Info }

data class WordFeedback(val id: Long, val kind: FeedbackKind, val message: String)

class Loaded(val content: GameContent, val dictionary: WordDictionary, val repository: GameRepository)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as LexivandraApp).container

    /** All saves happen on one background thread, in order. */
    val ads = container.ads

    private val saveThread = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val sounds = SoundPlayer()
    private val haptics = Haptics(app)

    private val _loaded = MutableStateFlow<Loaded?>(null)
    val loaded: StateFlow<Loaded?> = _loaded.asStateFlow()

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _backStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val backStack: StateFlow<List<Screen>> = _backStack.asStateFlow()

    private val _feedback = MutableStateFlow<WordFeedback?>(null)
    val feedback: StateFlow<WordFeedback?> = _feedback.asStateFlow()

    /** Cells revealed by the most recent action, highlighted briefly on the grid. */
    private val _highlight = MutableStateFlow<Set<Cell>>(emptySet())
    val highlight: StateFlow<Set<Cell>> = _highlight.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var feedbackId = 0L
    private val listener: (GameState) -> Unit = { _state.value = it }

    init {
        viewModelScope.launch(saveThread) {
            val l = Loaded(container.content, container.dictionary, container.repository)
            l.repository.addListener(listener)
            _state.value = l.repository.state
            _loaded.value = l
        }
    }

    override fun onCleared() {
        _loaded.value?.repository?.removeListener(listener)
        sounds.release()
        saveThread.close()
    }

    // ---- Navigation -------------------------------------------------------

    fun navigate(screen: Screen) {
        _backStack.value = _backStack.value + screen
    }

    /** Returns false when there is nothing to go back to (the activity should finish). */
    fun back(): Boolean {
        val stack = _backStack.value
        if (stack.size <= 1) return false
        _backStack.value = stack.dropLast(1)
        return true
    }

    fun goHome() {
        _backStack.value = listOf(Screen.Home)
    }

    /** Leaves a finished puzzle (or its completion page) for the Journey map without stacking duplicates. */
    fun showJourney() {
        val trimmed = _backStack.value.dropLast(1)
        _backStack.value = if (trimmed.lastOrNull() == Screen.Journey) trimmed else trimmed + Screen.Journey
    }

    private fun replaceTop(screen: Screen) {
        _backStack.value = _backStack.value.dropLast(1) + screen
    }

    // ---- Game actions -----------------------------------------------------

    fun openLevel(level: Level, replaceCurrent: Boolean = false) {
        val l = _loaded.value ?: return
        if (!GameRules.isUnlocked(l.content, _state.value, level)) return
        _feedback.value = null
        _highlight.value = emptySet()
        viewModelScope.launch(saveThread) {
            l.repository.update { GameRules.startLevel(it, level) }
        }
        if (replaceCurrent) replaceTop(Screen.Puzzle(level.id)) else navigate(Screen.Puzzle(level.id))
    }

    fun continueJourney() {
        val l = _loaded.value ?: return
        openLevel(GameRules.continueLevel(l.content, _state.value))
    }

    fun submit(level: Level, tiles: List<Int>) {
        val l = _loaded.value ?: return
        if (tiles.isEmpty()) return
        viewModelScope.launch(saveThread) {
            val result = l.repository.transact { GameRules.submit(it, level, l.dictionary, tiles) }
            handleSubmit(level, result)
        }
    }

    private suspend fun handleSubmit(level: Level, result: SubmitResult) {
        val settings = _state.value.settings
        when (result) {
            is SubmitResult.Found -> {
                _highlight.value = result.newCells
                post(FeedbackKind.Found, "${result.word} — nice find!")
                play(settings, Sound.Found)
                if (settings.haptics) haptics.success()
                result.completion?.let { finishLevel(level, it) }
            }
            is SubmitResult.Bonus -> {
                val inMeter = _state.value.bonusTotal % Economy.BONUS_MILESTONE
                val msg = if (result.milestoneReward > 0) {
                    "Bonus word ${result.word}! Milestone reached: +${result.milestoneReward} coins"
                } else {
                    "Bonus word ${result.word}! ($inMeter/${Economy.BONUS_MILESTONE} to next reward)"
                }
                post(FeedbackKind.Bonus, msg)
                play(settings, Sound.Bonus)
                if (settings.haptics) haptics.success()
            }
            is SubmitResult.AlreadyFound -> {
                post(FeedbackKind.Repeat, "${result.word} is already on the grid")
                play(settings, Sound.Tap)
            }
            is SubmitResult.BonusAlready -> {
                post(FeedbackKind.Repeat, "${result.word} was already counted as a bonus word")
                play(settings, Sound.Tap)
            }
            is SubmitResult.LevelAlreadyComplete -> post(FeedbackKind.Repeat, "This puzzle is already complete")
            is SubmitResult.TooShort -> post(FeedbackKind.Info, "Words need at least ${Economy.MIN_WORD_LENGTH} letters")
            is SubmitResult.NotAWord -> {
                post(FeedbackKind.Invalid, "${result.word} isn't in the word list")
                play(settings, Sound.Wrong)
                if (settings.haptics) haptics.error()
            }
            is SubmitResult.InvalidSelection -> post(FeedbackKind.Invalid, "Each letter tile can be used once per word")
        }
    }

    fun useHint(level: Level) {
        val l = _loaded.value ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch(saveThread) {
            try {
                val settings = _state.value.settings
                when (val r = l.repository.transact { GameRules.useHint(it, level) }) {
                    is HintResult.Revealed -> {
                        _highlight.value = setOf(r.cell)
                        post(FeedbackKind.Info, "Hint used: -${r.cost} coins")
                        play(settings, Sound.Hint)
                        r.completion?.let { finishLevel(level, it) }
                    }
                    is HintResult.NotEnoughCoins ->
                        post(FeedbackKind.Invalid, "You need ${r.cost} coins for a hint (you have ${r.balance}). Bonus words and new levels earn coins.")
                    HintResult.NothingToReveal -> post(FeedbackKind.Info, "Every cell is already revealed")
                }
            } catch (e: Exception) {
                post(FeedbackKind.Invalid, "Couldn't save the hint. Your coins were not spent.")
            } finally {
                _busy.value = false
            }
        }
    }

    fun shuffle(level: Level) {
        val l = _loaded.value ?: return
        viewModelScope.launch(saveThread) {
            l.repository.update { GameRules.shuffle(it, level) }
            play(_state.value.settings, Sound.Tap)
        }
    }

    fun updateSettings(settings: Settings) {
        val l = _loaded.value ?: return
        viewModelScope.launch(saveThread) { l.repository.update { GameRules.updateSettings(it, settings) } }
    }

    fun onTileEntered() {
        val s = _state.value.settings
        if (s.haptics) haptics.tick()
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private suspend fun finishLevel(level: Level, completion: Completion) {
        play(_state.value.settings, Sound.Complete)
        delay(if (_state.value.settings.reduceMotion) 300 else 1100)
        withContext(Dispatchers.Main) {
            ads.onLevelCompleted(level.number)
            val top = _backStack.value.lastOrNull()
            if (top is Screen.Puzzle && top.levelId == level.id) {
                replaceTop(Screen.Complete(level.id, completion.coinsAwarded, completion.firstTime))
            }
        }
    }

    private fun post(kind: FeedbackKind, message: String) {
        _feedback.value = WordFeedback(++feedbackId, kind, message)
    }

    private fun play(settings: Settings, sound: Sound) {
        if (settings.sound) sounds.play(sound)
    }
}
