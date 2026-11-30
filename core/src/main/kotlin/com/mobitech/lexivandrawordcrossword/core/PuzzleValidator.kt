package com.mobitech.lexivandrawordcrossword.core

data class ValidationIssue(val levelId: String, val message: String, val isError: Boolean = true) {
    override fun toString(): String = "${if (isError) "ERROR" else "WARN"} [$levelId] $message"
}

/**
 * Checks bundled puzzles: grid bounds, matching intersections, connected
 * layouts, duplicate answers, clean grids (no accidental words) and whether
 * each answer can be built from the level's letter tiles.
 */
object PuzzleValidator {
    const val MIN_TILES = 3
    const val MAX_TILES = 8
    const val MAX_GRID = 12

    fun validate(content: GameContent, dictionary: WordDictionary? = null): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        val seenIds = HashSet<String>()
        for (level in content.levels) {
            if (!seenIds.add(level.id)) issues += ValidationIssue(level.id, "Duplicate level id")
            issues += validateLevel(level, dictionary)
            for (w in level.words) {
                if (w.word !in content.glossary) {
                    issues += ValidationIssue(level.id, "No journal definition for ${w.word}", isError = false)
                }
            }
        }
        for (d in content.destinations) {
            if (d.levels.isEmpty()) issues += ValidationIssue(d.id, "Destination has no levels")
            if (d.phrase.text.isBlank()) issues += ValidationIssue(d.id, "Hidden phrase is empty")
            for (idx in d.phrase.levelIndexes) {
                if (idx !in 1..d.levels.size) issues += ValidationIssue(d.id, "Phrase level $idx out of range")
            }
            if (d.chapterFact.isBlank()) issues += ValidationIssue(d.id, "Missing chapter fact")
        }
        return issues
    }

    fun validateLevel(level: Level, dictionary: WordDictionary? = null): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        fun err(msg: String) { issues += ValidationIssue(level.id, msg) }

        if (level.letters.size !in MIN_TILES..MAX_TILES) err("Wheel has ${level.letters.size} tiles; expected $MIN_TILES-$MAX_TILES")
        if (level.letters.any { it !in 'A'..'Z' }) err("Letter tiles must be A-Z")
        if (level.rows !in 1..MAX_GRID || level.cols !in 1..MAX_GRID) err("Grid ${level.rows}x${level.cols} outside 1..$MAX_GRID")
        if (level.reward <= 0) err("Reward must be positive")
        if (level.words.size < 2) err("A crossword needs at least two answers")

        val tileCounts = level.letters.groupingBy { it }.eachCount()
        val seen = HashSet<String>()
        for (w in level.words) {
            if (!seen.add(w.word)) err("Duplicate answer ${w.word}")
            if (w.word.length < Economy.MIN_WORD_LENGTH) err("${w.word} is shorter than ${Economy.MIN_WORD_LENGTH}")
            if (w.word.any { it !in 'A'..'Z' }) err("${w.word} contains non A-Z characters")
            val need = w.word.groupingBy { it }.eachCount()
            for ((ch, n) in need) {
                if ((tileCounts[ch] ?: 0) < n) err("${w.word} needs $n x '$ch' but the wheel has ${tileCounts[ch] ?: 0}")
            }
            for (c in w.cells) {
                if (c.row !in 0 until level.rows || c.col !in 0 until level.cols) {
                    err("${w.word} leaves the grid at (${c.row},${c.col})")
                    break
                }
            }
            if (dictionary != null && !dictionary.contains(w.word)) err("${w.word} is not in the bundled word list")
        }

        // Intersections: same letter where words cross; never two words overlapping in one direction.
        val letterAt = HashMap<Cell, Char>()
        val dirsAt = HashMap<Cell, MutableSet<Direction>>()
        for (w in level.words) {
            w.cells.forEachIndexed { i, c ->
                val prev = letterAt.put(c, w.word[i])
                if (prev != null && prev != w.word[i]) err("Mismatched crossing at (${c.row},${c.col}): '$prev' vs '${w.word[i]}' in ${w.word}")
                if (!dirsAt.getOrPut(c) { HashSet() }.add(w.direction)) err("${w.word} overlaps another ${w.direction.key} answer at (${c.row},${c.col})")
            }
        }

        // Connectivity: every answer reachable from the first through shared cells.
        if (level.words.isNotEmpty()) {
            val owners = HashMap<Cell, MutableList<Int>>()
            level.words.forEachIndexed { idx, w -> w.cells.forEach { owners.getOrPut(it) { mutableListOf() }.add(idx) } }
            val visited = HashSet<Int>()
            val queue = ArrayDeque(listOf(0))
            while (queue.isNotEmpty()) {
                val i = queue.removeFirst()
                if (!visited.add(i)) continue
                level.words[i].cells.forEach { c -> owners[c]?.forEach { if (it !in visited) queue.add(it) } }
            }
            val unreachable = level.words.indices.filter { it !in visited }.map { level.words[it].word }
            if (unreachable.isNotEmpty()) err("Layout is not connected; unreachable: ${unreachable.joinToString()}")
        }

        // Clean grid: every run of 2+ letters must be exactly one answer at that spot.
        val placed = level.words.map { Triple(it.word, it.cells.first(), it.direction) }.toSet()
        for (dir in Direction.entries) {
            val lines = if (dir == Direction.ACROSS) level.rows else level.cols
            val length = if (dir == Direction.ACROSS) level.cols else level.rows
            for (line in 0 until lines) {
                var run = StringBuilder()
                var start: Cell? = null
                for (k in 0..length) {
                    val cell = if (dir == Direction.ACROSS) Cell(line, k) else Cell(k, line)
                    val ch = if (k < length) letterAt[cell] else null
                    if (ch != null) {
                        if (run.isEmpty()) start = cell
                        run.append(ch)
                    } else {
                        if (run.length >= 2 && Triple(run.toString(), start!!, dir) !in placed) {
                            err("Unintended ${dir.key} letters '$run' at (${start.row},${start.col}); answers must only touch where they cross")
                        }
                        run = StringBuilder()
                    }
                }
            }
        }
        return issues
    }
}
