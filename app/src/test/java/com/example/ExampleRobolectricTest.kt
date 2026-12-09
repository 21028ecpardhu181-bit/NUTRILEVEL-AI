package com.example

import com.example.domain.HunterRank
import com.example.domain.LevelSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun `level system computes hunter rank progression deterministically`() {
        val level1 = LevelSystem.compute(0)
        assertEquals(1, level1.level)
        assertEquals(HunterRank.E, level1.rank)

        val level3 = LevelSystem.compute(350)
        assertEquals(3, level3.level)
        assertEquals(HunterRank.D, level3.rank)
    }
}
