package com.mobitech.lexivandrawordcrossword.core

import java.io.File

/** Locates the bundled assets whether tests run from the repo root or the core module. */
object TestContent {
    val assetsDir: File by lazy {
        val candidates = listOfNotNull(
            System.getProperty("lexivandra.assets")?.let { File(it) },
            File("app/src/main/assets"),
            File("../app/src/main/assets"),
        )
        candidates.firstOrNull { File(it, "content/destinations.json").exists() }
            ?: error("Could not find app/src/main/assets; set -Dlexivandra.assets")
    }

    val content: GameContent by lazy { ContentLoader.load { File(assetsDir, "content/$it").readText() } }
    val dictionary: WordDictionary by lazy { WordDictionary.fromText(File(assetsDir, "words/words.txt").readText()) }

    /** A small hand-made level with repeated letters (two L tiles, two O tiles). */
    fun balloonLevel(reward: Int = 20): Level = Level(
        id = "test-balloon", destinationId = "test", number = 1, indexInDestination = 1,
        letters = "BALLOON".toList(), rows = 4, cols = 7, reward = reward,
        words = listOf(
            PlacedWord("BALLOON", 0, 0, Direction.ACROSS),
            PlacedWord("BOA", 0, 0, Direction.DOWN),
            PlacedWord("LOAN", 0, 3, Direction.DOWN),
        ),
    )

    val miniDictionary = WordDictionary(listOf("balloon", "boa", "loan", "ball", "loon", "bolo", "all", "lab", "nab", "lob", "boon", "noon"))
}
