package com.mobitech.lexivandrawordcrossword.core

import java.io.File
import java.io.FileOutputStream

/** Where the single save document lives. */
interface StateStore {
    fun read(): String?
    fun write(text: String)
}

/**
 * Writes the whole save to a temporary file, syncs it to disk and renames it
 * over the old save. A crash or force-close leaves either the old or the new
 * save intact, never a half-written one.
 */
class AtomicFileStore(private val file: File) : StateStore {
    private val temp = File(file.parentFile, file.name + ".tmp")

    override fun read(): String? = if (file.exists()) file.readText() else null

    override fun write(text: String) {
        file.parentFile?.mkdirs()
        FileOutputStream(temp).use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (!temp.renameTo(file)) {
            // Some filesystems refuse to rename over an existing file.
            file.delete()
            if (!temp.renameTo(file)) throw java.io.IOException("Could not replace ${file.path}")
        }
    }
}

class MemoryStore(var text: String? = null) : StateStore {
    var writes = 0
    var failNextWrite = false
    override fun read(): String? = text
    override fun write(text: String) {
        if (failNextWrite) {
            failNextWrite = false
            throw java.io.IOException("simulated write failure")
        }
        this.text = text
        writes++
    }
}

/**
 * Holds the current [GameState]. Every change is a pure transition that is
 * written to the store before it becomes visible, so coins and progress are
 * always saved together (no lost hint purchases, no duplicated rewards).
 */
class GameRepository(private val store: StateStore) {
    private val lock = Any()
    private val listeners = mutableListOf<(GameState) -> Unit>()

    @Volatile
    var state: GameState = load()
        private set

    private fun load(): GameState = try {
        store.read()?.let { SaveCodec.decode(it) } ?: GameState()
    } catch (e: Exception) {
        GameState()
    }

    fun addListener(listener: (GameState) -> Unit) {
        synchronized(lock) { listeners.add(listener) }
    }

    fun removeListener(listener: (GameState) -> Unit) {
        synchronized(lock) { listeners.remove(listener) }
    }

    /** Applies [transition], persists the result, then publishes it. */
    fun <R> transact(transition: (GameState) -> Pair<GameState, R>): R {
        val (result, snapshot) = synchronized(lock) {
            val (next, result) = transition(state)
            if (next != state) {
                store.write(SaveCodec.encode(next))
                state = next
            }
            result to listeners.toList()
        }
        val current = state
        snapshot.forEach { it(current) }
        return result
    }

    fun update(transition: (GameState) -> GameState) {
        transact { transition(it) to Unit }
    }
}
