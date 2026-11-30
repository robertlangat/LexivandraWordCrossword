package com.mobitech.lexivandrawordcrossword.core

import kotlin.random.Random

object Economy {
    const val STARTING_COINS = 100
    const val HINT_COST = 25
    const val MIN_WORD_LENGTH = 3
    /** A bonus milestone is reached every this many bonus words. */
    const val BONUS_MILESTONE = 8
    const val BONUS_MILESTONE_REWARD = 25
}

sealed class SubmitResult {
    abstract val word: String

    data class Found(
        override val word: String,
        val newCells: Set<Cell>,
        val completion: Completion?,
    ) : SubmitResult()

    data class AlreadyFound(override val word: String) : SubmitResult()
    data class Bonus(override val word: String, val milestoneReward: Int) : SubmitResult()
    data class BonusAlready(override val word: String) : SubmitResult()
    data class TooShort(override val word: String) : SubmitResult()
    data class NotAWord(override val word: String) : SubmitResult()
    data class InvalidSelection(override val word: String) : SubmitResult()
    data class LevelAlreadyComplete(override val word: String) : SubmitResult()
}

sealed class HintResult {
    data class Revealed(val cell: Cell, val cost: Int, val completion: Completion?) : HintResult()
    data class NotEnoughCoins(val cost: Int, val balance: Int) : HintResult()
    data object NothingToReveal : HintResult()
}

/** Produced when a level is finished. [coinsAwarded] is 0 on replays. */
data class Completion(val levelId: String, val coinsAwarded: Int, val firstTime: Boolean)

/** The player-visible state of one level play-through. */
class Board(val level: Level, val progress: LevelProgress) {
    val visibleCells: Set<Cell> by lazy {
        val set = HashSet<Cell>(progress.revealed)
        for (w in level.words) if (w.word in progress.found) set.addAll(w.cells)
        set
    }

    fun isSolved(word: PlacedWord): Boolean = word.word in progress.found || visibleCells.containsAll(word.cells)

    val isComplete: Boolean get() = level.words.all { isSolved(it) }

    /** Tile indexes in their current (possibly shuffled) wheel order. */
    fun wheel(): List<Int> =
        progress.tileOrder.takeIf { it.size == level.letters.size && it.sorted() == level.letters.indices.toList() }
            ?: level.letters.indices.toList()

    /** The cell a hint would uncover: first hidden cell of the first unsolved word. */
    fun nextHintCell(): Cell? =
        level.words.firstOrNull { !isSolved(it) }?.cells?.firstOrNull { it !in visibleCells }
}

/**
 * Pure game rules. Every function returns a new [GameState] plus an outcome, so
 * the repository can persist the whole transition in one atomic write.
 */
object GameRules {

    /** Unlocked if it is the first level or the previous level has ever been completed. */
    fun isUnlocked(content: GameContent, state: GameState, level: Level): Boolean {
        val prev = content.previous(level) ?: return true
        return state.progress(prev.id).completed
    }

    fun isDestinationUnlocked(content: GameContent, state: GameState, destination: Destination): Boolean =
        destination.levels.firstOrNull()?.let { isUnlocked(content, state, it) } ?: false

    /** The level the Continue button opens: the last one played if unfinished, else the first unfinished one. */
    fun continueLevel(content: GameContent, state: GameState): Level {
        state.lastLevelId?.let { id ->
            val lvl = content.level(id)
            if (lvl != null && state.progress(id).inProgress) return lvl
        }
        return content.levels.firstOrNull { !state.progress(it.id).completed } ?: content.levels.last()
    }

    /**
     * Opens a level. A completed level that is not mid-replay starts a fresh
     * replay (answers and hint reveals cleared, bonus words and reward flag kept).
     */
    fun startLevel(state: GameState, level: Level): GameState {
        val p = state.progress(level.id)
        val next = if (p.completed && !p.inProgress) {
            p.copy(found = emptySet(), revealed = emptySet(), inProgress = true, tileOrder = emptyList())
        } else {
            p.copy(inProgress = true)
        }
        return state.withProgress(level.id, next).copy(lastLevelId = level.id)
    }

    fun submit(
        state: GameState,
        level: Level,
        dictionary: WordDictionary,
        tiles: List<Int>,
    ): Pair<GameState, SubmitResult> {
        val word = tiles.joinToString("") { idx -> level.letters.getOrNull(idx)?.toString() ?: "?" }
        if (tiles.isEmpty() || tiles.toSet().size != tiles.size || tiles.any { it !in level.letters.indices }) {
            return state to SubmitResult.InvalidSelection(word)
        }
        val progress = state.progress(level.id)
        val board = Board(level, progress)
        if (word.length < Economy.MIN_WORD_LENGTH) return state to SubmitResult.TooShort(word)

        val target = level.words.firstOrNull { it.word == word }
        if (target != null) {
            if (word in progress.found) return state to SubmitResult.AlreadyFound(word)
            if (board.isComplete) return state to SubmitResult.LevelAlreadyComplete(word)
            val newCells = target.cells.filterTo(LinkedHashSet()) { it !in board.visibleCells }
            val updated = progress.copy(found = progress.found + word)
            var next = state.withProgress(level.id, updated).copy(journal = state.journal + word)
            val (completedState, completion) = completeIfSolved(next, level)
            next = completedState
            return next to SubmitResult.Found(word, newCells, completion)
        }

        if (!dictionary.contains(word)) return state to SubmitResult.NotAWord(word)
        if (word in progress.bonus) return state to SubmitResult.BonusAlready(word)

        val total = state.bonusTotal + 1
        val milestones = total / Economy.BONUS_MILESTONE
        val newMilestones = (milestones - state.bonusMilestonesPaid).coerceAtLeast(0)
        val reward = newMilestones * Economy.BONUS_MILESTONE_REWARD
        val next = state.withProgress(level.id, progress.copy(bonus = progress.bonus + word)).copy(
            bonusTotal = total,
            bonusMilestonesPaid = state.bonusMilestonesPaid + newMilestones,
            coins = state.coins + reward,
        )
        return next to SubmitResult.Bonus(word, reward)
    }

    /** Spends coins and reveals one cell in a single state transition. */
    fun useHint(state: GameState, level: Level, cost: Int = Economy.HINT_COST): Pair<GameState, HintResult> {
        val progress = state.progress(level.id)
        val board = Board(level, progress)
        val cell = board.nextHintCell() ?: return state to HintResult.NothingToReveal
        if (state.coins < cost) return state to HintResult.NotEnoughCoins(cost, state.coins)
        val updated = progress.copy(revealed = progress.revealed + cell, hintsUsed = progress.hintsUsed + 1)
        val spent = state.withProgress(level.id, updated).copy(coins = state.coins - cost)
        val (next, completion) = completeIfSolved(spent, level)
        return next to HintResult.Revealed(cell, cost, completion)
    }

    fun shuffle(state: GameState, level: Level, random: Random = Random.Default): GameState {
        val progress = state.progress(level.id)
        val current = Board(level, progress).wheel()
        if (current.size < 2) return state
        var order = current.shuffled(random)
        var guard = 0
        // Make sure the arrangement visibly changes (letters, not just identical tiles).
        while (order.map { level.letters[it] } == current.map { level.letters[it] } && guard++ < 20) {
            order = current.shuffled(random)
        }
        return state.withProgress(level.id, progress.copy(tileOrder = order))
    }

    fun updateSettings(state: GameState, settings: Settings): GameState = state.copy(settings = settings)

    private fun completeIfSolved(state: GameState, level: Level): Pair<GameState, Completion?> {
        val progress = state.progress(level.id)
        if (!Board(level, progress).isComplete) return state to null
        val firstTime = !progress.rewardClaimed
        val award = if (firstTime) level.reward else 0
        val done = progress.copy(completed = true, rewardClaimed = true, inProgress = false)
        return state.withProgress(level.id, done).copy(coins = state.coins + award) to
            Completion(level.id, award, firstTime)
    }

    /** Hidden phrase with unrevealed letters as null; spaces are kept as ' '. */
    fun phraseProgress(state: GameState, destination: Destination): List<Char?> {
        val phrase = destination.phrase
        val letterPositions = phrase.text.indices.filter { phrase.text[it] != ' ' }
        val parts = phrase.levelIndexes.size.coerceAtLeast(1)
        val revealedParts = phrase.levelIndexes.indices.filter { k ->
            val lvl = destination.levels.getOrNull(phrase.levelIndexes[k] - 1)
            lvl != null && state.progress(lvl.id).completed
        }.toSet()
        val visible = HashSet<Int>()
        letterPositions.forEachIndexed { n, pos ->
            val part = n * parts / letterPositions.size
            if (part in revealedParts) visible.add(pos)
        }
        return phrase.text.mapIndexed { i, ch -> if (ch == ' ') ' ' else if (i in visible) ch else null }
    }
}
