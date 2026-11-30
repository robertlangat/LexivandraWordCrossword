package com.mobitech.lexivandrawordcrossword.core

import org.junit.Assert.assertTrue
import org.junit.Test

/** Makes sure the validator actually catches each kind of broken puzzle. */
class ValidatorSelfTest {
    private fun level(letters: String, rows: Int, cols: Int, vararg words: PlacedWord) = Level(
        "bad", "test", 1, 1, letters.toList(), rows, cols, 10, words.toList(),
    )

    private fun messages(l: Level) = PuzzleValidator.validateLevel(l).map { it.message }

    @Test
    fun detectsOutOfBounds() {
        val m = messages(level("CAT", 3, 3, PlacedWord("CAT", 0, 1, Direction.ACROSS), PlacedWord("ACT", 0, 2, Direction.DOWN)))
        assertTrue(m.toString(), m.any { "leaves the grid" in it })
    }

    @Test
    fun detectsMismatchedIntersection() {
        val m = messages(level("CATS", 3, 3, PlacedWord("CAT", 0, 0, Direction.ACROSS), PlacedWord("ACT", 0, 0, Direction.DOWN)))
        assertTrue(m.toString(), m.any { "Mismatched crossing" in it })
    }

    @Test
    fun detectsDisconnectedLayout() {
        val m = messages(level("CAT", 5, 5, PlacedWord("CAT", 0, 0, Direction.ACROSS), PlacedWord("ACT", 2, 2, Direction.DOWN)))
        assertTrue(m.toString(), m.any { "not connected" in it })
    }

    @Test
    fun detectsDuplicateAnswers() {
        val m = messages(level("CAT", 3, 3, PlacedWord("CAT", 0, 0, Direction.ACROSS), PlacedWord("CAT", 0, 0, Direction.DOWN)))
        assertTrue(m.toString(), m.any { "Duplicate answer" in it })
    }

    @Test
    fun detectsWordsThatCannotBeFormedFromTiles() {
        // TOOT needs two O tiles but the wheel only has one.
        val m = messages(level("TOE", 4, 4, PlacedWord("TOE", 0, 0, Direction.ACROSS), PlacedWord("TOOT", 0, 0, Direction.DOWN)))
        assertTrue(m.toString(), m.any { "needs 2 x 'O'" in it })
    }

    @Test
    fun detectsAccidentalAdjacentLetters() {
        val m = messages(
            level(
                "TARE", 4, 4,
                PlacedWord("ART", 0, 0, Direction.ACROSS),
                PlacedWord("ATE", 0, 0, Direction.DOWN),
                PlacedWord("EAR", 1, 1, Direction.ACROSS),
            ),
        )
        assertTrue(m.toString(), m.any { "Unintended" in it })
    }
}
