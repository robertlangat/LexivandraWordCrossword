package com.mobitech.lexivandrawordcrossword.core

/** Offline English word list (one lowercase word per line). */
class WordDictionary(words: Collection<String>) {
    private val words: Set<String> = words.mapTo(HashSet()) { it.trim().lowercase() }.filterTo(HashSet()) { it.isNotEmpty() }

    val size: Int get() = words.size

    fun contains(word: String): Boolean = word.lowercase() in words

    companion object {
        fun fromText(text: String): WordDictionary = WordDictionary(text.lineSequence().toList())
    }
}
