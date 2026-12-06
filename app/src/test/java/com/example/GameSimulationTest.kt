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

    @Test
    fun bossHasMinimalKnockbackAndPowerUpsDoubleFireRate() {
        val sector = GAME_SECTORS.first()
        val sim = GameSimulation(sector, testProfile(), layoutSeed = 42L)
        assertEquals(3, sim.tileModifiers.size)
        assertTrue(sim.waveEnemiesRemainingToSpawn >= 12)

        // Spawn boss at final wave and verify micro-knockback
        sim.currentWave = sector.wavesCount
        sim.waveEnemiesRemainingToSpawn = 1
        sim.spawnTimer = 0f
        sim.step(0.02f)
        val boss = requireNotNull(sim.activeBoss())
        val bossStartX = boss.x
        sim.playerX = boss.x - 0.08f
        sim.playerY = boss.y
        sim.triggerPrimaryAttack()
        assertTrue((boss.x - bossStartX) <= 0.013f)

        // Rapid fire power-up cuts attack cooldown in half
        sim.attackCooldown = 0f
        sim.triggerPrimaryAttack()
        val normalCd = sim.attackCooldown
        sim.powerUpDrops.add(
            com.example.game.PowerUpDrop(
                id = 999,
                type = com.example.game.PowerUpType.RAPID_FIRE,
                x = 0.45f,
                y = 0.45f
            )
        )
        assertTrue(sim.tryCollectPowerUpAt(0.45f, 0.45f))
        sim.attackCooldown = 0f
        sim.triggerPrimaryAttack()
        val boostedCd = sim.attackCooldown
        assertTrue(boostedCd < normalCd * 0.6f)
    }

    @Test
    fun wardenRespawnsIn15SecWithEnragedEnemiesAndProgressiveWaves() {
        val sector = GAME_SECTORS.first()
        val sim = GameSimulation(sector, testProfile(), layoutSeed = 99L)
        val wave1Count = sim.waveEnemiesRemainingToSpawn
        sim.enemies.clear()
        // Advance to wave 4 and check strictly larger count
        sim.currentWave = 3
        sim.waveEnemiesRemainingToSpawn = 0
        repeat(70) { sim.step(0.04f) }
        assertEquals(4, sim.currentWave)
        assertTrue(sim.waveEnemiesRemainingToSpawn > wave1Count)

        // Spawn an enemy and kill the Warden
        sim.autoFireEnabled = false
        sim.spawnTimer = 0f
        repeat(5) { sim.step(0.04f) }
        val enemy = sim.enemies.first()
        val normalHp = enemy.maxHp
        enemy.x = 0.50f
        sim.playerX = enemy.x - 0.02f
        sim.playerY = enemy.y
        sim.playerHp = 5f
        enemy.attackCooldown = 0f
        repeat(5) { sim.step(0.04f) }

        assertTrue(sim.isWardenDead)
        assertNull(sim.finishedSummary)
        assertEquals(normalHp * 1.5f, enemy.maxHp, 0.5f)

        // Tick until Warden respawns after 15 seconds (keep gate safe)
        sim.gateHp = 9999f
        var steps = 0
        while (sim.isWardenDead && steps < 420) {
            sim.step(0.04f)
            steps++
        }
        assertFalse(sim.isWardenDead)
        assertTrue(sim.playerHp >= sim.playerMaxHp - 25f)
    }

    @Test
    fun skillTreeHas21NodesAndEnforcesPrerequisitesAndCodec() {
        assertEquals(21, com.example.data.SKILL_TREE_NODES.size)
        val core = com.example.data.SkillTreeCodec.nodeById("core_awakening")
        val bladeEdge = com.example.data.SkillTreeCodec.nodeById("blade_edge")
        val wardMagnet = com.example.data.SkillTreeCodec.nodeById("ward_magnet")
        assertNotNull(core)
        assertNotNull(bladeEdge)
        assertNotNull(wardMagnet)

        val emptyRanks = emptyMap<String, Int>()
        assertTrue(com.example.data.SkillTreeCodec.isNodeUnlocked(core!!, emptyRanks))
        assertFalse(com.example.data.SkillTreeCodec.isNodeUnlocked(bladeEdge!!, emptyRanks))

        val withCore = mapOf("core_awakening" to 1, "ward_blueprint" to 1, "ward_magnet" to 2)
        assertTrue(com.example.data.SkillTreeCodec.isNodeUnlocked(bladeEdge, withCore))
        assertTrue(com.example.data.SkillTreeCodec.isNodeUnlocked(wardMagnet!!, withCore))
        assertEquals(4, com.example.data.SkillTreeCodec.totalInvestedRanks(withCore))

        val encoded = com.example.data.SkillTreeCodec.encode(withCore)
        val decoded = com.example.data.SkillTreeCodec.decode(encoded)
        assertEquals(withCore, decoded)
    }

    @Test
    fun enlargedCollectionRadiusPullsDistantOrbsAndScalesWithMagnetSkill() {
        val sector = GAME_SECTORS.first()
        val baseSim = GameSimulation(sector, testProfile(), layoutSeed = 11L)
        assertTrue(baseSim.orbMagnetRadius >= 0.30f)
        assertTrue(baseSim.orbPickupRadius >= 0.075f)

        val magnetSim = GameSimulation(
            sector = sector,
            profile = testProfile(),
            skillRanks = mapOf("core_awakening" to 1, "ward_blueprint" to 1, "ward_magnet" to 3),
            layoutSeed = 11L
        )
        assertTrue(magnetSim.orbMagnetRadius > baseSim.orbMagnetRadius)
        assertTrue(magnetSim.orbPickupRadius > baseSim.orbPickupRadius)

        val initialEssence = baseSim.essence
        baseSim.orbs.add(
            com.example.game.EssenceOrb(
                id = 777,
                x = baseSim.playerX + 0.24f,
                y = baseSim.playerY,
                amount = 12,
                healsPlayer = false
            )
        )
        repeat(25) { baseSim.step(0.03f) }
        assertTrue(baseSim.essence >= initialEssence + 12)
        assertTrue(baseSim.orbs.none { it.id == 777 })
    }

    @Test
    fun skillTreeModifiersApplyAndLevelRewardsAreReduced() {
        val sector = GAME_SECTORS.first()
        val baseSim = GameSimulation(sector, testProfile(), layoutSeed = 7L)
        val skilledSim = GameSimulation(
            sector = sector,
            profile = testProfile(),
            skillRanks = mapOf(
                "core_awakening" to 2,
                "ward_blueprint" to 1,
                "ward_start" to 2,
                "vit_gate" to 2,
                "vit_respawn" to 2
            ),
            layoutSeed = 7L
        )
        assertEquals(baseSim.essence + 2 * 10 + 2 * 18, skilledSim.essence)
        assertEquals(baseSim.gateMaxHp + 2 * 45f, skilledSim.gateMaxHp, 0.1f)
        assertEquals(12f, skilledSim.wardenRespawnDuration, 0.01f)

        // Verify lower post-run Ash Shards payout
        baseSim.kills = 12
        baseSim.currentWave = 3
        baseSim.gateHp = 0f
        baseSim.step(0.02f)
        val summary = baseSim.finishedSummary
        assertNotNull(summary)
        assertTrue((summary?.shardsEarned ?: 999) < 40)
    }

    @Test
    fun splitterBossSplitsTwiceAcrossAllLanesAndTriggersImmediateVictory() {
        val splitterSector = GAME_SECTORS.first()
        val sim = GameSimulation(splitterSector, testProfile(), layoutSeed = 13L)
        sim.autoFireEnabled = false
        sim.currentWave = splitterSector.wavesCount
        sim.waveEnemiesRemainingToSpawn = 1
        sim.spawnTimer = 0f
        sim.step(0.02f)

        val gen0 = requireNotNull(sim.activeBoss())
        assertEquals(0, gen0.splitGeneration)

        // Kill Gen 0 -> spawns 2 Twin Echoes on lanes 1 & 3
        gen0.hp = 5f
        sim.playerX = gen0.x - 0.04f
        sim.playerY = gen0.y
        sim.attackCooldown = 0f
        sim.triggerPrimaryAttack()
        assertNull(sim.finishedSummary)
        val twins = sim.activeBosses()
        assertEquals(2, twins.size)
        assertTrue(twins.all { it.splitGeneration == 1 })
        assertEquals(setOf(1, 3), twins.map { it.lane }.toSet())

        // Kill both Twins -> spawns 5 Line Phantoms covering ALL 5 lanes 0..4
        for (twin in twins) {
            twin.hp = 5f
            sim.playerX = twin.x - 0.04f
            sim.playerY = twin.y
            sim.attackCooldown = 0f
            sim.triggerPrimaryAttack()
        }
        assertNull(sim.finishedSummary)
        val phantoms = sim.activeBosses()
        assertEquals(5, phantoms.size)
        assertTrue(phantoms.all { it.splitGeneration == 2 })
        assertEquals(setOf(0, 1, 2, 3, 4), phantoms.map { it.lane }.toSet())

        // Add a stray regular minion to confirm defeating the boss ends the level immediately
        sim.enemies.add(
            com.example.game.EnemyUnit(
                id = 9999,
                kind = EnemyKind.WRAITH,
                lane = 0,
                x = 0.85f,
                y = sim.laneCenterY(0),
                hp = 50f,
                maxHp = 50f
            )
        )

        for (phantom in phantoms) {
            phantom.hp = 5f
            sim.playerX = phantom.x - 0.04f
            sim.playerY = phantom.y
            sim.attackCooldown = 0f
            sim.triggerPrimaryAttack()
        }

        assertTrue(sim.bossKilled)
        val summary = sim.finishedSummary
        assertNotNull(summary)
        assertTrue(summary?.victory == true)
        assertTrue(summary?.bossDefeated == true)
        assertTrue(sim.enemies.isEmpty())
    }

    @Test
    fun newSentriesAndTacticalItemsWorkInCombat() {
        val sector = GAME_SECTORS[1]
        val deckWithVial = listOf(
            "S:${SentryType.BASTION_WALL.name}",
            "S:${SentryType.LIGHTNING_SPIRE.name}",
            "S:${SentryType.SUN_ALTAR.name}",
            "S:${SentryType.ASH_MORTAR.name}",
            "I:${com.example.data.TacticalItemType.ESSENCE_VIAL.name}",
            "I:${com.example.data.TacticalItemType.METEOR_SCROLL.name}"
        )
        val baseSim = GameSimulation(sector, testProfile(), deckCardIds = emptyList(), layoutSeed = 5L)
        val sim = GameSimulation(sector, testProfile(), deckCardIds = deckWithVial, layoutSeed = 5L)
        assertEquals(baseSim.essence + 30, sim.essence)
        assertTrue(sim.orbMagnetRadius > baseSim.orbMagnetRadius)

        sim.essence = 900
        assertTrue(sim.tryPlaceOrReclaimSentry(2, 3, SentryType.BASTION_WALL, false))
        assertTrue(sim.tryPlaceOrReclaimSentry(2, 1, SentryType.LIGHTNING_SPIRE, false))
        assertTrue(sim.tryPlaceOrReclaimSentry(1, 1, SentryType.SUN_ALTAR, false))
        assertTrue(sim.tryPlaceOrReclaimSentry(3, 0, SentryType.ASH_MORTAR, false))

        sim.gateHp = 80f
        assertTrue(sim.tryUseTacticalItem(com.example.data.TacticalItemType.GATE_REPAIR_SEAL))
        assertTrue(sim.gateHp > 80f)

        assertTrue(sim.tryUseTacticalItem(com.example.data.TacticalItemType.WAR_HORN))
        assertTrue(sim.warHornTimer > 0f)

        assertTrue(sim.tryUseTacticalItem(com.example.data.TacticalItemType.ASH_MINE, lane = 2, col = 4))
        assertEquals(1, sim.traps.size)

        val target = com.example.game.EnemyUnit(
            id = 8888,
            kind = EnemyKind.BRUTE,
            lane = 2,
            x = sim.colCenterX(2),
            y = sim.laneCenterY(2),
            hp = 400f,
            maxHp = 400f
        )
        sim.enemies.add(target)
        assertTrue(sim.tryUseTacticalItem(com.example.data.TacticalItemType.CHRONO_TRAP, lane = 2))
        assertTrue(target.freezeTimer > 0f)

        assertTrue(sim.tryUseTacticalItem(com.example.data.TacticalItemType.METEOR_SCROLL, lane = 2, col = 2))
        assertTrue(target.hp < 400f)

        sim.sentries.forEach { it.cooldown = 0f }
        sim.step(0.04f)
        assertTrue(sim.lightningBolts.isNotEmpty() || sim.mortarShells.isNotEmpty())
    }

    @Test
    fun storyProgressionStartsWithSingleTowerAndUnlocksCards() {
        val unlocked0 = com.example.data.DeckCodec.unlockedStoryCardIds(0)
        assertEquals(setOf("S:${SentryType.FROST_OBELISK.name}"), unlocked0)

        val unlocked1 = com.example.data.DeckCodec.unlockedStoryCardIds(1)
        assertTrue("S:${SentryType.HARVESTER.name}" in unlocked1)
        assertFalse("S:${SentryType.BASTION_WALL.name}" in unlocked1)

        val unlocked2 = com.example.data.DeckCodec.unlockedStoryCardIds(2)
        assertTrue("S:${SentryType.BASTION_WALL.name}" in unlocked2)
        assertFalse("I:${com.example.data.TacticalItemType.ASH_MINE.name}" in unlocked2)

        val unlocked3 = com.example.data.DeckCodec.unlockedStoryCardIds(3)
        assertTrue("S:${SentryType.BASTION_WALL.name}" in unlocked3)
        assertTrue("I:${com.example.data.TacticalItemType.ASH_MINE.name}" in unlocked3)

        // Stage 1 without Harvester spawns passive sky essence orbs over time
        val stage1 = com.example.data.STORY_STAGES.first()
        val sim = GameSimulation(
            sector = stage1.sector,
            profile = testProfile(),
            deckCardIds = unlocked0.toList(),
            layoutSeed = 21L
        )
        val startEssence = sim.essence
        assertTrue(sim.orbs.isEmpty())
        repeat(100) { sim.step(0.03f) }
        assertTrue(sim.orbs.isNotEmpty() || sim.essence > startEssence)
    }

    @Test
    fun soundEventsAreQueuedAndDrainedDuringSimulation() {
        val sim = GameSimulation(GAME_SECTORS.first(), testProfile(), layoutSeed = 17L)
        sim.essence = 300
        sim.tryPlaceOrReclaimSentry(1, 1, SentryType.FROST_OBELISK, false)
        sim.attackCooldown = 0f
        sim.triggerPrimaryAttack()
        val sounds = sim.drainSounds()
        assertTrue(com.example.audio.SoundEvent.PLACE_SENTRY in sounds)
        assertTrue(com.example.audio.SoundEvent.SLASH in sounds)
        assertTrue(com.example.audio.SoundEvent.BOLT in sounds)
        assertTrue(sim.drainSounds().isEmpty())
    }

    @Test
    fun playfieldShiftedRightAndPricesAreCleanMultiplesOfTen() {
        assertTrue(com.example.game.GATE_LINE_X >= 0.15f)
        assertTrue(com.example.game.GRID_LEFT > com.example.game.GATE_LINE_X)
        assertTrue(com.example.game.GRID_RIGHT > com.example.game.GRID_LEFT)

        SentryType.entries.forEach { s ->
            assertEquals("Tower ${s.name} cost must be multiple of 10", 0, s.essenceCost % 10)
        }
        com.example.data.TacticalItemType.entries.filter { !it.isPassive }.forEach { item ->
            assertEquals("Item ${item.name} cost must be multiple of 10", 0, item.essenceCost % 10)
        }

        val sim = GameSimulation(GAME_SECTORS.first(), testProfile(), layoutSeed = 3L)
        sim.essence = 500
        assertNull(sim.gridCellAt(0.08f, 0.50f))
        assertTrue(sim.tryPlaceOrReclaimSentry(2, 0, SentryType.FROST_OBELISK, false))
        val sentry = requireNotNull(sim.sentryAt(2, 0))
        val cost2 = requireNotNull(sim.sentryUpgradeCost(sentry))
        assertEquals(0, cost2 % 10)
    }

    @Test
    fun shopUnlocksAfterStageTwoAndAppliesModifiersAndConsumesSupplies() {
        assertFalse(com.example.data.isShopUnlocked(0))
        assertFalse(com.example.data.isShopUnlocked(1))
        assertTrue(com.example.data.isShopUnlocked(2))
        assertTrue(com.example.data.isShopUnlocked(5))

        var state = com.example.data.ShopPersistenceState()
            .withPurchased(com.example.data.ShopItemId.ALCHEMIST_POUCH)
            .withPurchased(com.example.data.ShopItemId.BASTION_HEART)
            .withPurchased(com.example.data.ShopItemId.BATTLE_RATION)
            .withPurchased(com.example.data.ShopItemId.AEGIS_SIGIL)

        assertEquals(1, state.rankOf(com.example.data.ShopItemId.ALCHEMIST_POUCH))
        assertEquals(1, state.stockOf(com.example.data.ShopItemId.BATTLE_RATION))

        val (afterConsume, activeSupplies) = state.consumeBattleSupplies()
        assertEquals(0, afterConsume.stockOf(com.example.data.ShopItemId.BATTLE_RATION))
        assertEquals(0, afterConsume.stockOf(com.example.data.ShopItemId.AEGIS_SIGIL))
        assertTrue(com.example.data.ShopItemId.BATTLE_RATION in activeSupplies)
        assertTrue(com.example.data.ShopItemId.AEGIS_SIGIL in activeSupplies)

        val sector = GAME_SECTORS.first()
        val baseSim = GameSimulation(sector, testProfile(), layoutSeed = 10L)
        val shopSim = GameSimulation(
            sector = sector,
            profile = testProfile(),
            shopState = afterConsume,
            activeSupplies = activeSupplies,
            layoutSeed = 10L
        )
        assertEquals(baseSim.essence + 20 + 50, shopSim.essence)
        assertEquals(baseSim.gateMaxHp + 35f + 100f, shopSim.gateMaxHp, 0.1f)
        assertEquals(baseSim.playerMaxHp + 35f, shopSim.playerMaxHp, 0.1f)
    }

    @Test
    fun storyStagesSelectivelyEnableUniqueMechanicsAndInteractiveObjects() {
        val stages = com.example.data.STORY_STAGES
        assertEquals(12, stages.size)
        assertEquals(com.example.data.StoryStageMechanic.NONE, stages[0].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.BUILD_HARVESTERS, stages[1].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.VASEBREAKER_PUZZLE, stages[2].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS, stages[3].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.CONVEYOR_BELT, stages[4].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.RUNE_BOWLING, stages[6].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.DESTROY_BLOOD_TOTEMS, stages[7].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.ECLIPSE_FOG, stages[8].mechanic)
        assertEquals(com.example.data.StoryStageMechanic.PORTAL_COMBAT, stages[10].mechanic)

        // Stage 2: building 2 Harvesters (waiting for placement cooldown between identical towers) completes objective
        val stage2 = stages[1].sector
        val sim2 = GameSimulation(stage2, testProfile(), layoutSeed = 4L)
        sim2.essence = 500
        assertTrue(sim2.tryPlaceOrReclaimSentry(1, 0, SentryType.HARVESTER, false))
        assertEquals(1, sim2.stageObjectiveProgress)
        assertFalse(sim2.stageObjectiveCompleted)
        // Immediate duplicate placement blocked by placement cooldown
        assertFalse(sim2.tryPlaceOrReclaimSentry(2, 0, SentryType.HARVESTER, false))
        repeat(90) { sim2.step(0.05f) }
        val essenceBeforeSecond = sim2.essence
        assertTrue(sim2.tryPlaceOrReclaimSentry(2, 0, SentryType.HARVESTER, false))
        assertTrue(sim2.stageObjectiveCompleted)
        assertEquals(essenceBeforeSecond - SentryType.HARVESTER.essenceCost + 60, sim2.essence)

        // Stage 8: spawns 2 Blood Totems initially and tapping both completes the objective
        val stage8 = stages[7].sector
        val sim8 = GameSimulation(stage8, testProfile(), layoutSeed = 8L)
        assertEquals(2, sim8.interactiveObjects.size)
        val firstTotem = sim8.interactiveObjects[0]
        val secondTotem = sim8.interactiveObjects[1]
        assertTrue(sim8.tryInteractAt(firstTotem.x, firstTotem.y))
        assertEquals(1, sim8.stageObjectiveProgress)
        assertTrue(sim8.tryInteractAt(secondTotem.x, secondTotem.y))
        assertTrue(sim8.stageObjectiveCompleted)
    }

    @Test
    fun chronoPhantomTeleportSynchronizesLaneIndex() {
        val sim = GameSimulation(GAME_SECTORS.last(), testProfile(), layoutSeed = 19L)
        sim.autoFireEnabled = false
        val phantom = com.example.game.EnemyUnit(
            id = 5555,
            kind = EnemyKind.CHRONO_PHANTOM,
            lane = 2,
            x = 0.72f,
            y = sim.laneCenterY(2),
            hp = 200f,
            maxHp = 200f,
            jumpCooldown = 0.01f
        )
        sim.enemies.add(phantom)
        sim.step(0.05f)
        val nearestLane = (0 until com.example.game.ARENA_LANES).minByOrNull { lane ->
            kotlin.math.abs(sim.laneCenterY(lane) - phantom.y)
        }
        assertEquals(nearestLane, phantom.lane)
    }

    @Test
    fun speedMultiplierRunsUpToFiveSubStepsAndTowerCooldownsRecover() {
        val sector = GAME_SECTORS.first()
        val sim1 = GameSimulation(sector, testProfile(), layoutSeed = 31L)
        val sim5 = GameSimulation(sector, testProfile(), layoutSeed = 31L)
        sim5.selectSpeedMultiplier(5)
        assertEquals(5, sim5.speedMultiplier)
        assertTrue(sim5.doubleSpeedEnabled)

        repeat(10) {
            sim1.step(0.02f)
            sim5.step(0.02f)
        }
        assertEquals(sim1.elapsedSec * 5f, sim5.elapsedSec, 0.002f)

        sim5.toggleSpeed1or2()
        assertEquals(1, sim5.speedMultiplier)
        sim5.toggleSpeed1or2()
        assertEquals(2, sim5.speedMultiplier)

        sim1.essence = 500
        assertTrue(sim1.tryPlaceOrReclaimSentry(0, 0, SentryType.FROST_OBELISK, false))
        assertTrue(sim1.sentryCooldownRemaining(SentryType.FROST_OBELISK) > 3.0f)
        assertFalse(sim1.tryPlaceOrReclaimSentry(1, 0, SentryType.FROST_OBELISK, false))
        repeat(95) { sim1.step(0.04f) }
        assertEquals(0f, sim1.sentryCooldownRemaining(SentryType.FROST_OBELISK), 0.01f)
        assertTrue(sim1.tryPlaceOrReclaimSentry(1, 0, SentryType.FROST_OBELISK, false))
    }

    @Test
    fun pvzMinigameMechanicsVasebreakerConveyorBowlingAndPortalsWork() {
        val minigames = com.example.data.MINIGAME_SECTORS
        assertEquals(5, minigames.size)

        // 1. Vasebreaker spawns 12 sealed urns and breaking them advances objective
        val vaseSector = minigames.first { it.id == "mini_vasebreaker" }
        val vaseSim = GameSimulation(vaseSector, testProfile(), layoutSeed = 41L)
        assertEquals(12, vaseSim.interactiveObjects.count { it.kind == com.example.game.ArenaInteractiveKind.ASH_URN })
        val urnsCopy = vaseSim.interactiveObjects.toList()
        urnsCopy.forEach { urn ->
            assertTrue(vaseSim.tryInteractAt(urn.x, urn.y))
        }
        assertTrue(vaseSim.stageObjectiveCompleted)
        assertEquals(12, vaseSim.stageObjectiveProgress)

        // 2. Conveyor Belt provides free cards and deploys without spending essence
        val convSector = minigames.first { it.id == "mini_conveyor" }
        val convSim = GameSimulation(convSector, testProfile(), layoutSeed = 42L)
        assertTrue(convSim.usesConveyorBelt)
        assertTrue(convSim.conveyorQueue.isNotEmpty())
        val firstCard = convSim.conveyorQueue.first()
        val essenceBefore = convSim.essence
        assertTrue(convSim.tryUseConveyorEntry(firstCard.uid, lane = 2, col = 1))
        assertEquals(essenceBefore, convSim.essence)

        // 3. Rune Bowling launches rolling boulders that damage and ricochet off enemies
        val bowlSector = minigames.first { it.id == "mini_bowling" }
        val bowlSim = GameSimulation(bowlSector, testProfile(), layoutSeed = 43L)
        assertEquals(com.example.data.StoryStageMechanic.RUNE_BOWLING, bowlSim.stageMechanic)
        bowlSim.autoFireEnabled = false
        bowlSim.enemies.add(
            com.example.game.EnemyUnit(
                id = 7711,
                kind = EnemyKind.WRAITH,
                lane = 2,
                x = 0.55f,
                y = bowlSim.laneCenterY(2),
                hp = 260f,
                maxHp = 260f
            )
        )
        val boulderEntry = bowlSim.conveyorQueue.firstOrNull { !it.isExplosiveBoulder } ?: bowlSim.conveyorQueue.first()
        assertTrue(bowlSim.tryUseConveyorEntry(boulderEntry.uid, lane = 2, col = 0))
        assertTrue(bowlSim.rollingBoulders.isNotEmpty())
        repeat(45) { bowlSim.step(0.03f) }
        val hitTarget = bowlSim.enemies.firstOrNull { it.id == 7711 }
        assertTrue(hitTarget == null || hitTarget.hp < 260f)

        // 4. Portal Combat spawns paired portals and warps player projectiles across lanes
        val portalSector = minigames.first { it.id == "mini_portals" }
        val portalSim = GameSimulation(portalSector, testProfile(), layoutSeed = 44L)
        val cyanPortals = portalSim.interactiveObjects.filter { it.kind == com.example.game.ArenaInteractiveKind.PORTAL_CYAN }
        assertEquals(2, cyanPortals.size)
        val entryPortal = cyanPortals[0]
        val exitPortal = cyanPortals[1]
        portalSim.projectiles.add(
            com.example.game.Projectile(
                id = 8822,
                fromPlayer = true,
                x = entryPortal.x,
                y = entryPortal.y,
                vx = 0.5f,
                vy = 0f,
                damage = 40f,
                colorType = 1
            )
        )
        portalSim.step(0.016f)
        val warped = portalSim.projectiles.firstOrNull { it.id == 8822 }
        assertNotNull(warped)
        assertTrue(kotlin.math.abs((warped?.y ?: 0f) - exitPortal.y) < 0.05f)
    }

    @Test
    fun soundEngineLifecycleLocksAudioWhenBackgrounded() {
        com.example.audio.GameSoundEngine.onAppBackgrounded()
        assertFalse(com.example.audio.GameSoundEngine.isForegroundAudioActive())
        com.example.audio.GameSoundEngine.onAppForegrounded()
        com.example.audio.GameSoundEngine.soundEnabled = true
        assertTrue(com.example.audio.GameSoundEngine.isForegroundAudioActive())
    }
}
