package com.mobitech.lexivandrawordcrossword.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs the puzzle validator against every bundled level. */
class BundledPuzzleTest {
    private val content = TestContent.content

    @Test
    fun allBundledPuzzlesPassValidation() {
        val issues = PuzzleValidator.validate(content, TestContent.dictionary)
        issues.forEach { println(it) }
        assertEquals("Validator errors", emptyList<ValidationIssue>(), issues.filter { it.isError })
        assertEquals("Validator warnings", emptyList<ValidationIssue>(), issues)
        println("Validated ${content.levels.size} levels in ${content.destinations.size} destinations")
    }

    @Test
    fun journeyShapeMatchesTheDesign() {
        assertTrue(content.levels.size >= 60)
        assertEquals(6, content.destinations.size)
        assertEquals("kenya", content.destinations.first().id)
        assertEquals(listOf("kenya", "petra", "kyoto", "cappadocia", "andes", "reef"), content.destinations.map { it.id })
        assertEquals(3, content.levels.first().letters.size)
        assertEquals((1..content.levels.size).toList(), content.levels.map { it.number })
        // Wheels never shrink by more than one tile from one level to the next.
        content.levels.zipWithNext().forEach { (a, b) -> assertTrue("${a.id}->${b.id}", b.letters.size >= a.letters.size - 1) }
    }

    @Test
    fun everyLevelIsSolvableThroughTheRules() {
        for (level in content.levels) {
            var s = GameRules.startLevel(GameState(), level)
            for (w in level.words) {
                // Build tile indexes for the word, using each tile once.
                val used = HashSet<Int>()
                val tiles = w.word.map { ch -> level.letters.indices.first { level.letters[it] == ch && it !in used }.also { used.add(it) } }
                s = GameRules.submit(s, level, TestContent.dictionary, tiles).first
            }
            assertTrue(level.id, s.progress(level.id).completed)
            assertEquals(level.id, Economy.STARTING_COINS + level.reward, s.coins)
        }
    }

    @Test
    fun everyLevelHasPostcardText() {
        content.levels.forEach { assertTrue(it.id, !it.note.isNullOrBlank() || !it.fact.isNullOrBlank()) }
    }
}
