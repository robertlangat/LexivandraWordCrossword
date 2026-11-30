package com.mobitech.lexivandrawordcrossword.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameRulesTest {
    private val level = TestContent.balloonLevel()
    private val dict = TestContent.miniDictionary
    private fun fresh() = GameRules.startLevel(GameState(), level)

    // B=0 A=1 L=2 L=3 O=4 O=5 N=6
    private val BALLOON = listOf(0, 1, 2, 3, 4, 5, 6)
    private val BOA = listOf(0, 4, 1)
    private val LOAN = listOf(2, 4, 1, 6)

    @Test
    fun levelLayoutIsValid() {
        assertEquals(emptyList<ValidationIssue>(), PuzzleValidator.validateLevel(level))
    }

    @Test
    fun repeatedLetterWordUsesSeparateTiles() {
        val (s, r) = GameRules.submit(fresh(), level, dict, BALLOON)
        assertTrue(r is SubmitResult.Found)
        assertEquals("BALLOON", r.word)
        // Re-using one L tile twice is rejected outright.
        val (_, bad) = GameRules.submit(s, level, dict, listOf(0, 1, 2, 2))
        assertTrue(bad is SubmitResult.InvalidSelection)
        // BALL via two different L tiles is a valid bonus word.
        val (_, ball) = GameRules.submit(s, level, dict, listOf(0, 1, 3, 2))
        assertTrue(ball is SubmitResult.Bonus)
    }

    @Test
    fun foundWordRevealsCellsIncludingCrossings() {
        val (s1, r1) = GameRules.submit(fresh(), level, dict, BOA)
        r1 as SubmitResult.Found
        assertEquals(setOf(Cell(0, 0), Cell(1, 0), Cell(2, 0)), r1.newCells)
        val (_, r2) = GameRules.submit(s1, level, dict, BALLOON)
        r2 as SubmitResult.Found
        // (0,0) was already shown by BOA, so BALLOON adds only its other six cells.
        assertEquals(6, r2.newCells.size)
        assertFalse(Cell(0, 0) in r2.newCells)
    }

    @Test
    fun repeatedAndInvalidWordsGiveClearFeedbackWithoutChangingState() {
        val (s1, _) = GameRules.submit(fresh(), level, dict, BOA)
        val (s2, again) = GameRules.submit(s1, level, dict, BOA)
        assertTrue(again is SubmitResult.AlreadyFound)
        assertEquals(s1, s2)
        val (s3, nonsense) = GameRules.submit(s1, level, dict, listOf(6, 0, 3)) // NBL
        assertTrue(nonsense is SubmitResult.NotAWord)
        assertEquals(s1, s3)
        val (_, short) = GameRules.submit(s1, level, dict, listOf(4, 6))
        assertTrue(short is SubmitResult.TooShort)
    }

    @Test
    fun bonusWordsAreValidatedAndCreditedOncePerLevel() {
        val (s1, r1) = GameRules.submit(fresh(), level, dict, listOf(2, 4, 5, 6)) // LOON
        assertTrue(r1 is SubmitResult.Bonus)
        assertEquals(setOf("LOON"), s1.progress(level.id).bonus)
        assertEquals(1, s1.bonusTotal)
        val (s2, r2) = GameRules.submit(s1, level, dict, listOf(3, 5, 4, 6)) // LOON from the other tiles
        assertTrue(r2 is SubmitResult.BonusAlready)
        assertEquals(1, s2.bonusTotal)
        // Bonus words are tracked separately from crossword answers.
        assertTrue(s2.progress(level.id).found.isEmpty())
    }

    @Test
    fun bonusMilestonePaysOnceAtEachThreshold() {
        val words = listOf(
            listOf(2, 4, 5, 6), // LOON
            listOf(0, 4, 2, 5), // BOLO
            listOf(1, 2, 3), // ALL
            listOf(2, 1, 0), // LAB
            listOf(6, 1, 0), // NAB
            listOf(2, 4, 0), // LOB
            listOf(0, 4, 5, 6), // BOON
            listOf(0, 1, 2, 3), // BALL
        )
        var s = fresh()
        val startCoins = s.coins
        var paid = 0
        words.forEachIndexed { i, tiles ->
            val (n, r) = GameRules.submit(s, level, dict, tiles)
            r as SubmitResult.Bonus
            if (i < 7) assertEquals(0, r.milestoneReward) else paid = r.milestoneReward
            s = n
        }
        assertEquals(Economy.BONUS_MILESTONE_REWARD, paid)
        assertEquals(startCoins + Economy.BONUS_MILESTONE_REWARD, s.coins)
        assertEquals(1, s.bonusMilestonesPaid)
    }

    @Test
    fun hintSpendsCoinsAndRevealsOneCell() {
        val s0 = fresh()
        val (s1, r) = GameRules.useHint(s0, level)
        r as HintResult.Revealed
        assertEquals(s0.coins - Economy.HINT_COST, s1.coins)
        assertEquals(Cell(0, 0), r.cell)
        assertEquals(setOf(Cell(0, 0)), s1.progress(level.id).revealed)
        val (_, r2) = GameRules.useHint(s1, level)
        r2 as HintResult.Revealed
        assertNotEquals(r.cell, r2.cell)
    }

    @Test
    fun hintWithoutEnoughCoinsChangesNothing() {
        val poor = fresh().copy(coins = Economy.HINT_COST - 1)
        val (s, r) = GameRules.useHint(poor, level)
        assertTrue(r is HintResult.NotEnoughCoins)
        assertEquals(poor, s)
    }

    @Test
    fun revealingEveryCellWithHintsCompletesTheLevel() {
        var s = fresh().copy(coins = 10_000)
        var completion: Completion? = null
        repeat(level.solution.size) {
            val (n, r) = GameRules.useHint(s, level)
            s = n
            if (r is HintResult.Revealed && r.completion != null) completion = r.completion
        }
        assertEquals(level.reward, completion!!.coinsAwarded)
        assertTrue(s.progress(level.id).completed)
        val (_, none) = GameRules.useHint(s, level)
        assertTrue(none is HintResult.NothingToReveal)
    }

    @Test
    fun completionRewardIsPaidOnlyOnceEvenOnReplay() {
        var s = fresh()
        val start = s.coins
        for (w in listOf(BOA, LOAN, BALLOON)) s = GameRules.submit(s, level, dict, w).first
        assertTrue(s.progress(level.id).completed)
        assertEquals(start + level.reward, s.coins)

        // Replay: answers reset, reward flag and bonus words kept.
        s = GameRules.startLevel(s, level)
        assertTrue(s.progress(level.id).found.isEmpty())
        assertTrue(s.progress(level.id).rewardClaimed)
        var last: SubmitResult? = null
        for (w in listOf(BOA, LOAN, BALLOON)) GameRules.submit(s, level, dict, w).also { s = it.first; last = it.second }
        val completion = (last as SubmitResult.Found).completion!!
        assertFalse(completion.firstTime)
        assertEquals(0, completion.coinsAwarded)
        assertEquals(start + level.reward, s.coins)
    }

    @Test
    fun shuffleRearrangesTheSameTiles() {
        val s0 = fresh()
        val s1 = GameRules.shuffle(s0, level, Random(7))
        val order = Board(level, s1.progress(level.id)).wheel()
        assertEquals(level.letters.indices.toList(), order.sorted())
        assertNotEquals(level.letters, order.map { level.letters[it] })
    }

    @Test
    fun levelsUnlockInOrderAndContinuePicksUnfinishedPuzzle() {
        val content = TestContent.content
        val first = content.levels[0]
        val second = content.levels[1]
        var s = GameState()
        assertTrue(GameRules.isUnlocked(content, s, first))
        assertFalse(GameRules.isUnlocked(content, s, second))
        s = s.withProgress(first.id, LevelProgress(completed = true, rewardClaimed = true))
        assertTrue(GameRules.isUnlocked(content, s, second))
        assertEquals(second, GameRules.continueLevel(content, s))
        s = GameRules.startLevel(s, first) // replay in progress
        assertEquals(first, GameRules.continueLevel(content, s))
    }

    @Test
    fun hiddenPhraseRevealsOnSelectedLevels() {
        val content = TestContent.content
        val kenya = content.destinations.first()
        var s = GameState()
        assertTrue(GameRules.phraseProgress(s, kenya).all { it == null || it == ' ' })
        // Completing a non-phrase level reveals nothing.
        s = s.withProgress(kenya.levels[0].id, LevelProgress(completed = true))
        assertTrue(GameRules.phraseProgress(s, kenya).all { it == null || it == ' ' })
        for (i in kenya.phrase.levelIndexes) s = s.withProgress(kenya.levels[i - 1].id, LevelProgress(completed = true))
        assertEquals(kenya.phrase.text, GameRules.phraseProgress(s, kenya).joinToString("") { it.toString() })
    }

    @Test
    fun nextHintCellIsNullWhenSolved() {
        val p = LevelProgress(found = level.answerSet)
        assertNull(Board(level, p).nextHintCell())
    }
}
