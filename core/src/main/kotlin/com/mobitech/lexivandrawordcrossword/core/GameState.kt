package com.mobitech.lexivandrawordcrossword.core

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val confirmHints: Boolean = true,
    val reduceMotion: Boolean = false,
)

/** Saved progress for one level. */
data class LevelProgress(
    /** Answers found by the player in the current play-through. */
    val found: Set<String> = emptySet(),
    /** Cells uncovered with hints in the current play-through. */
    val revealed: Set<Cell> = emptySet(),
    /** Bonus words credited on this level. Never cleared, so replays cannot farm them. */
    val bonus: Set<String> = emptySet(),
    /** Current wheel arrangement as a permutation of tile indexes (empty = default order). */
    val tileOrder: List<Int> = emptyList(),
    /** True once the level has ever been completed. */
    val completed: Boolean = false,
    /** True once the completion reward has been paid. Never reset. */
    val rewardClaimed: Boolean = false,
    /** True while a play-through has started and not yet been finished. */
    val inProgress: Boolean = false,
    val hintsUsed: Int = 0,
)

data class GameState(
    val coins: Int = Economy.STARTING_COINS,
    val levels: Map<String, LevelProgress> = emptyMap(),
    /** Total bonus words credited across all levels. */
    val bonusTotal: Int = 0,
    /** Number of bonus milestones already paid out. */
    val bonusMilestonesPaid: Int = 0,
    /** Answers the player has found at least once, for the vocabulary journal. */
    val journal: Set<String> = emptySet(),
    val lastLevelId: String? = null,
    val settings: Settings = Settings(),
) {
    fun progress(levelId: String): LevelProgress = levels[levelId] ?: LevelProgress()

    fun withProgress(levelId: String, progress: LevelProgress): GameState =
        copy(levels = levels + (levelId to progress))

    /** Bonus words collected on every level, for the journal. */
    val bonusWords: Set<String> get() = levels.values.flatMapTo(sortedSetOf()) { it.bonus }
}

object SaveCodec {
    const val VERSION = 1

    fun encode(state: GameState): String = Json.write(
        linkedMapOf(
            "version" to VERSION,
            "coins" to state.coins,
            "bonusTotal" to state.bonusTotal,
            "bonusMilestonesPaid" to state.bonusMilestonesPaid,
            "journal" to state.journal.sorted(),
            "lastLevelId" to state.lastLevelId,
            "settings" to linkedMapOf(
                "sound" to state.settings.sound,
                "haptics" to state.settings.haptics,
                "confirmHints" to state.settings.confirmHints,
                "reduceMotion" to state.settings.reduceMotion,
            ),
            "levels" to state.levels.toSortedMap().mapValues { (_, p) ->
                linkedMapOf(
                    "found" to p.found.sorted(),
                    "revealed" to p.revealed.map { it.key() }.sorted(),
                    "bonus" to p.bonus.sorted(),
                    "tileOrder" to p.tileOrder,
                    "completed" to p.completed,
                    "rewardClaimed" to p.rewardClaimed,
                    "inProgress" to p.inProgress,
                    "hintsUsed" to p.hintsUsed,
                )
            },
        ),
    )

    fun decode(text: String): GameState {
        val o = Json.parse(text).asObj("save")
        val s = (o["settings"] as? Map<*, *>)?.let { @Suppress("UNCHECKED_CAST") (it as Map<String, Any?>) } ?: emptyMap()
        val levels = (o["levels"] as? Map<*, *>)?.entries?.associate { (k, v) ->
            val p = v.asObj("level progress")
            k.toString() to LevelProgress(
                found = p.strings("found").toSet(),
                revealed = p.strings("revealed").map { Cell.parse(it) }.toSet(),
                bonus = p.strings("bonus").toSet(),
                tileOrder = (p["tileOrder"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
                completed = p.boolOr("completed", false),
                rewardClaimed = p.boolOr("rewardClaimed", false),
                inProgress = p.boolOr("inProgress", false),
                hintsUsed = p.intOr("hintsUsed", 0),
            )
        } ?: emptyMap()
        return GameState(
            coins = o.intOr("coins", Economy.STARTING_COINS),
            levels = levels,
            bonusTotal = o.intOr("bonusTotal", 0),
            bonusMilestonesPaid = o.intOr("bonusMilestonesPaid", 0),
            journal = o.strings("journal").toSet(),
            lastLevelId = o.strOrNull("lastLevelId"),
            settings = Settings(
                sound = s.boolOr("sound", true),
                haptics = s.boolOr("haptics", true),
                confirmHints = s.boolOr("confirmHints", true),
                reduceMotion = s.boolOr("reduceMotion", false),
            ),
        )
    }

    private fun Map<String, Any?>.strings(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
}
