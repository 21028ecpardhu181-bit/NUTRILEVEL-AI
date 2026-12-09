package com.example.domain

/**
 * Deterministic RPG progression calculator backed solely by verified persisted XP.
 * Level N requires (100 * N) XP to advance to Level N + 1.
 *
 * Level Title Tiers (Phase 7 Spec):
 * - Level 1..4: Beginner
 * - Level 5..9: Health Explorer
 * - Level 10..19: Nutrition Warrior
 * - Level 20..29: Fitness Elite
 * - Level 30..49: Health Master
 * - Level 50+: Legendary
 */
object LevelSystem {
    fun compute(totalXp: Int): PlayerLevelInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        var remaining = safeXp
        while (true) {
            val needed = xpRequiredForLevel(level)
            if (remaining < needed) {
                val rank = HunterRank.entries
                    .filter { level >= it.minLevel }
                    .maxByOrNull { it.minLevel }
                    ?: HunterRank.E
                val progress = (remaining.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
                return PlayerLevelInfo(
                    level = level,
                    rank = rank,
                    totalXp = safeXp,
                    xpIntoLevel = remaining,
                    xpForNextLevel = needed,
                    progress = progress,
                    levelTierTitle = tierTitleForLevel(level)
                )
            }
            remaining -= needed
            level++
        }
    }

    fun tierTitleForLevel(level: Int): String = when {
        level >= 50 -> "Legendary"
        level >= 30 -> "Health Master"
        level >= 20 -> "Fitness Elite"
        level >= 10 -> "Nutrition Warrior"
        level >= 5 -> "Health Explorer"
        else -> "Beginner"
    }

    fun xpRequiredForLevel(level: Int): Int = 100 * level.coerceAtLeast(1)
}
