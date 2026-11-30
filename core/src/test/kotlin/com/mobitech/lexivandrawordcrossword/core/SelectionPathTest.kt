package com.mobitech.lexivandrawordcrossword.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionPathTest {
    private val letters = "BALLOON".toList() // tiles: 0=B 1=A 2=L 3=L 4=O 5=O 6=N

    @Test
    fun dragBuildsWordInOrder() {
        val p = SelectionPath().enter(0).enter(1).enter(2).enter(3)
        assertEquals("BALL", p.word(letters))
    }

    @Test
    fun eachTileIsCountedOncePerWord() {
        // Re-entering tile 2 (an L already used) must not add a second L.
        val p = SelectionPath().enter(0).enter(1).enter(2).enter(1).enter(2).enter(2)
        assertEquals(listOf(0, 1, 2), p.tiles)
        assertEquals("BAL", p.word(letters))
        val q = SelectionPath().enter(2).enter(4).enter(0).enter(2)
        assertEquals(listOf(2, 4, 0), q.tiles)
    }

    @Test
    fun repeatedLettersNeedSeparateTiles() {
        val p = SelectionPath().enter(0).enter(4).enter(5).enter(6)
        assertEquals("BOON", p.word(letters))
        assertEquals(4, p.tiles.toSet().size)
    }

    @Test
    fun movingBackToPreviousTileBacktracks() {
        val p = SelectionPath().enter(0).enter(1).enter(2).enter(1)
        assertEquals(listOf(0, 1), p.tiles)
        val q = p.enter(0)
        assertEquals(listOf(0), q.tiles)
        val r = q.enter(4).enter(5)
        assertEquals("BOO", r.word(letters))
    }

    @Test
    fun tapSelectAddsAndRemovesLastTile() {
        var p = SelectionPath().tap(6).tap(4).tap(1)
        assertEquals("NOA", p.word(letters))
        p = p.tap(1)
        assertEquals("NO", p.word(letters))
        p = p.tap(6) // not the last tile -> ignored
        assertEquals(listOf(6, 4), p.tiles)
        p = p.tap(4).tap(6)
        assertTrue(p.isEmpty)
    }
}
