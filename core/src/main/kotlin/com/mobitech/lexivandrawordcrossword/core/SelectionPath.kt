package com.mobitech.lexivandrawordcrossword.core

/**
 * The tiles a player has touched in the current gesture, in order. Each tile
 * can be used at most once per word, so a word with repeated letters needs
 * separate tiles that show the same letter.
 */
data class SelectionPath(val tiles: List<Int> = emptyList()) {
    /**
     * Called when the finger enters [tile]. Moving back onto the previous tile
     * removes the last one (backtracking); touching any other used tile is ignored.
     */
    fun enter(tile: Int): SelectionPath = when {
        tiles.isEmpty() -> SelectionPath(listOf(tile))
        tiles.last() == tile -> this
        tiles.size >= 2 && tiles[tiles.size - 2] == tile -> SelectionPath(tiles.dropLast(1))
        tile in tiles -> this
        else -> SelectionPath(tiles + tile)
    }

    /** Tap-to-select: tapping a new tile adds it, tapping the last tile removes it. */
    fun tap(tile: Int): SelectionPath = when {
        tiles.isNotEmpty() && tiles.last() == tile -> SelectionPath(tiles.dropLast(1))
        tile in tiles -> this
        else -> SelectionPath(tiles + tile)
    }

    fun word(letters: List<Char>): String = buildString { tiles.forEach { append(letters[it]) } }

    val isEmpty: Boolean get() = tiles.isEmpty()
}
