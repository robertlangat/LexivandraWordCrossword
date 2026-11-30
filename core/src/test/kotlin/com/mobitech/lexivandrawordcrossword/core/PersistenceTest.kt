package com.mobitech.lexivandrawordcrossword.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PersistenceTest {
    private val level = TestContent.balloonLevel()
    private val dict = TestContent.miniDictionary

    @Test
    fun saveAndResumeRestoresAnUnfinishedPuzzle() {
        val dir = Files.createTempDirectory("lexivandra").toFile()
        val file = File(dir, "save.json")
        val repo = GameRepository(AtomicFileStore(file))
        repo.update { GameRules.startLevel(it, level) }
        repo.transact { GameRules.submit(it, level, dict, listOf(0, 4, 1)) } // BOA
        repo.transact { GameRules.submit(it, level, dict, listOf(2, 4, 5, 6)) } // LOON bonus
        repo.transact { GameRules.useHint(it, level) }
        repo.update { GameRules.shuffle(it, level) }
        repo.update { it.copy(settings = it.settings.copy(sound = false, reduceMotion = true)) }
        val before = repo.state

        // Simulate the app being killed and relaunched.
        val reopened = GameRepository(AtomicFileStore(file))
        assertEquals(before, reopened.state)
        val p = reopened.state.progress(level.id)
        assertEquals(setOf("BOA"), p.found)
        assertEquals(setOf("LOON"), p.bonus)
        assertEquals(1, p.revealed.size)
        assertTrue(p.inProgress)
        assertFalse(reopened.state.settings.sound)
        assertEquals(level.id, reopened.state.lastLevelId)
        assertFalse(File(dir, "save.json.tmp").exists())
        dir.deleteRecursively()
    }

    @Test
    fun failedWriteLeavesPreviousStateInPlace() {
        val store = MemoryStore()
        val repo = GameRepository(store)
        repo.update { GameRules.startLevel(it, level) }
        val before = repo.state
        val savedText = store.text
        store.failNextWrite = true
        try {
            repo.transact { GameRules.useHint(it, level) }
            fail("expected write failure")
        } catch (expected: java.io.IOException) {
        }
        // Neither the coin deduction nor the reveal happened, in memory or on disk.
        assertEquals(before, repo.state)
        assertEquals(savedText, store.text)
        assertEquals(before, GameRepository(store).state)
    }

    @Test
    fun hintPurchaseIsSavedTogetherWithItsCost() {
        val store = MemoryStore()
        val repo = GameRepository(store)
        repo.update { GameRules.startLevel(it, level) }
        val writes = store.writes
        repo.transact { GameRules.useHint(it, level) }
        assertEquals(writes + 1, store.writes) // one atomic write for coins + revealed cell
        val reloaded = GameRepository(store).state
        assertEquals(Economy.STARTING_COINS - Economy.HINT_COST, reloaded.coins)
        assertEquals(1, reloaded.progress(level.id).revealed.size)
    }

    @Test
    fun rewardCannotBeDuplicatedAcrossRestarts() {
        val store = MemoryStore()
        var repo = GameRepository(store)
        repo.update { GameRules.startLevel(it, level) }
        for (w in listOf(listOf(0, 4, 1), listOf(2, 4, 1, 6), listOf(0, 1, 2, 3, 4, 5, 6))) {
            repo.transact { GameRules.submit(it, level, dict, w) }
        }
        val coinsAfter = repo.state.coins
        repo = GameRepository(store) // restart
        repo.update { GameRules.startLevel(it, level) } // replay
        for (w in listOf(listOf(0, 4, 1), listOf(2, 4, 1, 6), listOf(0, 1, 2, 3, 4, 5, 6))) {
            repo.transact { GameRules.submit(it, level, dict, w) }
        }
        assertEquals(coinsAfter, repo.state.coins)
    }

    @Test
    fun corruptSaveFallsBackToNewGame() {
        val repo = GameRepository(MemoryStore("{ not json"))
        assertEquals(GameState(), repo.state)
    }

    @Test
    fun codecRoundTrip() {
        val s = GameState(
            coins = 321, bonusTotal = 9, bonusMilestonesPaid = 1, journal = setOf("LION", "TEA"), lastLevelId = "kenya-03",
            levels = mapOf("kenya-03" to LevelProgress(setOf("NOW"), setOf(Cell(1, 2)), setOf("WON"), listOf(2, 0, 1), true, true, false, 3)),
            settings = Settings(sound = false, haptics = false, confirmHints = false, reduceMotion = true),
        )
        assertEquals(s, SaveCodec.decode(SaveCodec.encode(s)))
    }

    @Test
    fun jsonHandlesEscapes() {
        val text = Json.write(mapOf("a" to "line\n\"quote\" ü", "n" to listOf(1, 2.5, true, null)))
        @Suppress("UNCHECKED_CAST")
        val back = Json.parse(text) as Map<String, Any?>
        assertEquals("line\n\"quote\" ü", back["a"])
        assertEquals(listOf(1L, 2.5, true, null), back["n"])
    }
}
