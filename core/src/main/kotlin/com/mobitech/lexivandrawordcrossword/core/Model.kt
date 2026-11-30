package com.mobitech.lexivandrawordcrossword.core

enum class Direction(val dr: Int, val dc: Int, val key: String) {
    ACROSS(0, 1, "across"),
    DOWN(1, 0, "down");

    companion object {
        fun parse(value: String): Direction =
            entries.firstOrNull { it.key == value.lowercase() }
                ?: throw JsonException("Unknown direction '$value'")
    }
}

data class Cell(val row: Int, val col: Int) {
    fun key(): String = "$row,$col"

    companion object {
        fun parse(key: String): Cell {
            val (r, c) = key.split(',')
            return Cell(r.trim().toInt(), c.trim().toInt())
        }
    }
}

data class PlacedWord(val word: String, val row: Int, val col: Int, val direction: Direction) {
    val cells: List<Cell> by lazy {
        List(word.length) { i -> Cell(row + direction.dr * i, col + direction.dc * i) }
    }
}

data class Level(
    val id: String,
    val destinationId: String,
    /** 1-based position across the whole journey. */
    val number: Int,
    /** 1-based position within the destination. */
    val indexInDestination: Int,
    /** The letter tiles on the wheel. Repeated letters are separate tiles. */
    val letters: List<Char>,
    val rows: Int,
    val cols: Int,
    val reward: Int,
    val words: List<PlacedWord>,
    val note: String? = null,
    val fact: String? = null,
) {
    /** Letter expected in each occupied cell (assumes a validated level). */
    val solution: Map<Cell, Char> by lazy {
        val map = LinkedHashMap<Cell, Char>()
        for (w in words) w.cells.forEachIndexed { i, cell -> map[cell] = w.word[i] }
        map
    }

    val answerSet: Set<String> by lazy { words.map { it.word }.toSet() }
}

data class Theme(val sky: Long, val ground: Long, val accent: Long, val ink: Long)

data class HiddenPhrase(val text: String, val meaning: String, val levelIndexes: List<Int>)

data class Destination(
    val id: String,
    val name: String,
    val subtitle: String,
    val theme: Theme,
    val chapterFact: String,
    val phrase: HiddenPhrase,
    val levels: List<Level>,
)

class GameContent(
    val destinations: List<Destination>,
    val glossary: Map<String, String>,
) {
    val levels: List<Level> = destinations.flatMap { it.levels }
    private val byId = levels.associateBy { it.id }

    fun level(id: String): Level? = byId[id]
    fun destination(id: String): Destination? = destinations.firstOrNull { it.id == id }
    fun destinationOf(level: Level): Destination = destination(level.destinationId)!!
    fun next(level: Level): Level? = levels.getOrNull(levels.indexOf(level) + 1)
    fun previous(level: Level): Level? = levels.getOrNull(levels.indexOf(level) - 1)
}
