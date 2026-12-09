package com.example

import com.example.domain.HunterRank
import com.example.domain.LevelSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelSystemTest {

    @Test
    fun zeroXp_startsAtLevelOneRankE() {
        val info = LevelSystem.compute(0)
        assertEquals(1, info.level)
        assertEquals(HunterRank.E, info.rank)
        assertEquals(0, info.xpIntoLevel)
        assertEquals(100, info.xpForNextLevel)
        assertEquals(0f, info.progress, 0.001f)
    }

    @Test
    fun exactThresholds_advanceLevelAndRankCorrectly() {
        // Level 1 needs 100, Level 2 needs 200 -> 300 XP reaches Level 3 (Rank D)
        val level3 = LevelSystem.compute(300)
        assertEquals(3, level3.level)
        assertEquals(HunterRank.D, level3.rank)
        assertEquals(0, level3.xpIntoLevel)
        assertEquals(300, level3.xpForNextLevel)

        val midLevel = LevelSystem.compute(150)
        assertEquals(2, midLevel.level)
        assertEquals(50, midLevel.xpIntoLevel)
        assertEquals(200, midLevel.xpForNextLevel)
        assertEquals(0.25f, midLevel.progress, 0.001f)
    }
}
