package com.example

import com.example.data.GAME_SECTORS
import com.example.data.SentryType
import com.example.data.WardenProfile
import com.example.game.EnemyKind
import com.example.game.GameSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {

    private fun testProfile() = WardenProfile(
        userId = "test_warden",
        displayName = "Тестер",
        bladeLevel = 2L,
        chronoLevel = 2L,
        wardLevel = 2L,
        vitalityLevel = 2L
    )

    @Test
    fun doubleSpeedRunsTwoSubStepsPerFrame() {
        val easySector = GAME_SECTORS.first()
        val simNormal = GameSimulation(easySector, testProfile())
        val simFast = GameSimulation(easySector, testProfile()).apply { doubleSpeedEnabled = true }

        repeat(20) {
            simNormal.step(0.016f)
            simFast.step(0.016f)
        }

        assertEquals(simNormal.elapsedSec * 2f, simFast.elapsedSec, 0.001f)
    }

    @Test
    fun sentryUpgradeProgressesToMaxLevelAndBoostsStats() {
        val easySector = GAME_SECTORS.first()
        val sim = GameSimulation(easySector, testProfile())
        sim.essence = 500

        assertTrue(sim.tryPlaceOrReclaimSentry(lane = 2, col = 1, selectedType = SentryType.FROST_OBELISK, reclaimMode = false))
        val sentry = sim.sentryAt(2, 1)
        assertNotNull(sentry)
        requireNotNull(sentry)
        assertEquals(1, sentry.level)
        val initialMaxHp = sentry.maxHp

        val costLv2 = sim.sentryUpgradeCost(sentry)
        assertNotNull(costLv2)
        assertTrue(sim.upgradeSentry(sentry.id))
        assertEquals(2, sentry.level)
        assertTrue(sentry.maxHp > initialMaxHp)

        val costLv3 = sim.sentryUpgradeCost(sentry)
        assertNotNull(costLv3)
        assertTrue(sim.upgradeSentry(sentry.id))
        assertEquals(3, sentry.level)
        assertNull(sim.sentryUpgradeCost(sentry))
        assertFalse(sim.upgradeSentry(sentry.id))
    }

    @Test
    fun lateWaveEnemiesIncludeNewArchetypesAndShields() {
        val hardSector = GAME_SECTORS.last()
        val sim = GameSimulation(hardSector, testProfile())
        sim.currentWave = 9

        val spawnedKinds = mutableSetOf<EnemyKind>()
        repeat(320) {
            sim.waveEnemiesRemainingToSpawn = 5
            sim.spawnTimer = 0f
            sim.step(0.02f)
            sim.enemies.forEach { spawnedKinds.add(it.kind) }
            val shielded = sim.enemies.firstOrNull {
                it.kind == EnemyKind.SHIELD_BEARER || it.kind == EnemyKind.ASH_COLOSSUS
            }
            if (shielded != null) {
                assertTrue(shielded.shieldHp > 0f)
            }
            sim.enemies.clear()
        }

        assertTrue(EnemyKind.SAPPER in spawnedKinds)
        assertTrue(EnemyKind.NECROMANCER in spawnedKinds)
        assertTrue(EnemyKind.SHIELD_BEARER in spawnedKinds)
        assertTrue(EnemyKind.CHRONO_PHANTOM in spawnedKinds)
        assertTrue(EnemyKind.ASH_COLOSSUS in spawnedKinds)
        assertTrue(EnemyKind.VOID_LEECH in spawnedKinds)
    }

    @Test
    fun finalWaveSpawnsUniqueBossForEverySector() {
        assertEquals(5, GAME_SECTORS.size)
        GAME_SECTORS.forEach { sector ->
            val sim = GameSimulation(sector, testProfile())
            sim.currentWave = sector.wavesCount
            sim.waveEnemiesRemainingToSpawn = 1
            sim.spawnTimer = 0f
            sim.step(0.02f)

            val boss = sim.activeBoss()
            assertNotNull("Boss must spawn at final unit of sector ${sector.id}", boss)
            assertEquals(EnemyKind.BOSS, boss?.kind)
        }
    }
}
