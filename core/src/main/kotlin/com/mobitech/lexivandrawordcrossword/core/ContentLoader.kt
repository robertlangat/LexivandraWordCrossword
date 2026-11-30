package com.mobitech.lexivandrawordcrossword.core

/**
 * Loads structured puzzle content. [readText] resolves a path relative to the
 * content root (on Android: the `content/` assets folder).
 */
object ContentLoader {
    fun load(readText: (String) -> String): GameContent {
        val root = Json.parse(readText("destinations.json")).asObj("destinations.json")
        var number = 0
        val destinations = root["destinations"].asList("destinations").map { raw ->
            val d = raw.asObj("destination")
            val id = d.str("id")
            val theme = d["theme"].asObj("theme")
            val phrase = d["phrase"].asObj("phrase")
            val levelDoc = Json.parse(readText(d.str("levelFile"))).asObj(d.str("levelFile"))
            val levels = levelDoc["levels"].asList("levels").mapIndexed { idx, lr ->
                number++
                parseLevel(lr.asObj("level"), id, number, idx + 1)
            }
            Destination(
                id = id,
                name = d.str("name"),
                subtitle = d.strOrNull("subtitle") ?: "",
                theme = Theme(
                    sky = parseColor(theme.str("sky")),
                    ground = parseColor(theme.str("ground")),
                    accent = parseColor(theme.str("accent")),
                    ink = parseColor(theme.str("ink")),
                ),
                chapterFact = d.str("chapterFact"),
                phrase = HiddenPhrase(
                    text = phrase.str("text").uppercase(),
                    meaning = phrase.strOrNull("meaning") ?: "",
                    levelIndexes = phrase["levels"].asList("phrase.levels").map { (it as Number).toInt() },
                ),
                levels = levels,
            )
        }
        val glossary = runCatching { Json.parse(readText("glossary.json")).asObj("glossary") }
            .getOrDefault(emptyMap())
            .mapNotNull { (k, v) -> (v as? String)?.let { k.uppercase() to it } }
            .toMap()
        return GameContent(destinations, glossary)
    }

    fun parseLevel(o: Map<String, Any?>, destinationId: String, number: Int, indexInDestination: Int): Level =
        Level(
            id = o.str("id"),
            destinationId = destinationId,
            number = number,
            indexInDestination = indexInDestination,
            letters = o.str("letters").uppercase().toList(),
            rows = o.int("rows"),
            cols = o.int("cols"),
            reward = o.int("reward"),
            words = o["words"].asList("words").map {
                val w = it.asObj("word")
                PlacedWord(w.str("word").uppercase(), w.int("row"), w.int("col"), Direction.parse(w.str("dir")))
            },
            note = o.strOrNull("note"),
            fact = o.strOrNull("fact"),
        )

    /** Parses "#RRGGBB" into an opaque ARGB long. */
    fun parseColor(hex: String): Long {
        val h = hex.removePrefix("#")
        require(h.length == 6) { "Colour must be #RRGGBB: $hex" }
        return 0xFF000000L or h.toLong(16)
    }
}
