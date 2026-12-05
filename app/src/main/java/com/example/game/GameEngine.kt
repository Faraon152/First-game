package com.example.game

import com.example.data.ArenaTheme
import com.example.data.CombatAspect
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.WardenProfile
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val ARENA_LANES = 5
const val ARENA_COLS = 5
const val GRID_LEFT = 0.11f
const val GRID_RIGHT = 0.71f
const val GRID_TOP = 0.08f
const val GRID_BOTTOM = 0.92f
const val GATE_LINE_X = 0.085f

enum class EnemyKind(
    val titleRu: String,
    val baseHp: Float,
    val speed: Float,
    val damage: Float,
    val scoreValue: Int,
    val radiusNorm: Float
) {
    WRAITH("Пепельный Скиталец", 78f, 0.078f, 14f, 45, 0.024f),
    BRUTE("Железный Страж", 185f, 0.048f, 24f, 95, 0.033f),
    MARKSMAN("Хроно-Стрелок", 86f, 0.056f, 16f, 75, 0.025f),
    STALKER("Теневой Прыгун", 68f, 0.120f, 18f, 65, 0.022f),
    SAPPER("Взрывной Подрывник", 62f, 0.126f, 38f, 85, 0.024f),
    NECROMANCER("Пепельный Призыватель", 112f, 0.044f, 18f, 130, 0.029f),
    SHIELD_BEARER("Бастионный Щитоносец", 142f, 0.052f, 22f, 120, 0.031f),
    CHRONO_PHANTOM("Исказитель Времени", 88f, 0.112f, 20f, 115, 0.025f),
    ASH_COLOSSUS("Пепельный Колосс", 225f, 0.038f, 28f, 165, 0.036f),
    VOID_LEECH("Пожиратель Искры", 76f, 0.108f, 18f, 120, 0.023f),
    BOSS("Повелитель Врат", 740f, 0.036f, 38f, 600, 0.048f)
}

enum class PowerUpType(
    val titleRu: String,
    val effectRu: String,
    val durationSec: Float
) {
    RAPID_FIRE("Шквал огня", "x2 скорость атаки", 9f),
    POWER_SURGE("Ярость Пепла", "+75% урон героя и башен", 8f),
    CHRONO_SURGE("Хроно-Импульс", "+45 Хроно и x2 реген", 7f),
    GATE_AEGIS("Щит Врат", "+55 HP Вратам и герою", 0f),
    ESSENCE_BURST("Кладезь", "+35 Эссенции", 0f)
}

enum class TileModifierKind(
    val titleRu: String,
    val hintRu: String
) {
    POWER_RUNE("Руна Мощи", "+22% урона башне"),
    HASTE_CONDUIT("Поток Времени", "+25% темпа башне"),
    CURSED_STONE("Проклятая Плита", "+4 эсс. с врагов, но они быстрее")
}

data class ArenaTileMod(
    val lane: Int,
    val col: Int,
    val kind: TileModifierKind
)

data class ArenaDecal(
    val x: Float,
    val y: Float,
    val size: Float,
    val variant: Int
)

data class PowerUpDrop(
    val id: Int,
    val type: PowerUpType,
    var x: Float,
    var y: Float,
    var life: Float = 15f,
    var pulsePhase: Float = 0f
)

data class PlacedSentry(
    val id: Int,
    val type: SentryType,
    val lane: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    var hp: Float,
    var maxHp: Float,
    var level: Int = 1,
    var cooldown: Float = 0.4f,
    var pulseAnim: Float = 0f
)

data class EnemyUnit(
    val id: Int,
    val kind: EnemyKind,
    val lane: Int,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var shieldHp: Float = 0f,
    val maxShieldHp: Float = 0f,
    val isSummon: Boolean = false,
    var attackCooldown: Float = 0.8f,
    var chillTimer: Float = 0f,
    var aimTelegraph: Float = 0f,
    var hitFlash: Float = 0f,
    var jumpCooldown: Float = 2.8f,
    var specialCooldown: Float = 3.2f,
    var enrageApplied: Boolean = false
)

data class Projectile(
    val id: Int,
    val fromPlayer: Boolean,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val piercing: Boolean = false,
    val chills: Boolean = false,
    val colorType: Int = 0, // 0=amber bolt, 1=frost, 2=ballista, 3=enemy crimson
    var life: Float = 2.6f,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class EssenceOrb(
    val id: Int,
    var x: Float,
    var y: Float,
    val amount: Int,
    val healsPlayer: Boolean = false,
    var life: Float = 14f
)

data class SlashArcEffect(
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val radius: Float,
    val isChrono: Boolean,
    var life: Float = 0.22f,
    val maxLife: Float = 0.22f
)

data class ShockwaveEffect(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val colorType: Int, // 0=amber, 1=cyan chrono, 2=crimson, 3=violet void
    var life: Float = 0.42f,
    val maxLife: Float = 0.42f
)

data class DashGhost(
    val x: Float,
    val y: Float,
    var life: Float = 0.28f,
    val maxLife: Float = 0.28f
)

data class ParticleSpark(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val colorType: Int,
    var life: Float,
    val maxLife: Float
)

data class FloatingCallout(
    val id: Int,
    val text: String,
    var x: Float,
    var y: Float,
    val colorType: Int, // 0=amber, 1=cyan, 2=crimson, 3=jade
    var life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

data class RunSummary(
    val victory: Boolean,
    val waveReached: Int,
    val score: Int,
    val kills: Int,
    val chronoKills: Int,
    val sentriesBuilt: Int,
    val shardsEarned: Int,
    val durationSec: Int,
    val bossDefeated: Boolean = false,
    val locationName: String = ""
)

class GameSimulation(
    val sector: SectorConfig,
    val profile: WardenProfile,
    val sentrySkin: SentrySkin = SentrySkin.RUNIC,
    val skillRanks: Map<String, Int> = emptyMap(),
    layoutSeed: Long = System.nanoTime()
) {
    val aspect: CombatAspect = profile.aspectEnum()
    private fun treeRank(id: String): Int = (skillRanks[id] ?: 0).coerceAtLeast(0)

    private val coreRank = treeRank("core_awakening")
    private val bladeEdgeRank = treeRank("blade_edge")
    private val bladeReachRank = treeRank("blade_reach")
    private val bladeCritRank = treeRank("blade_crit")
    private val bladeHasteRank = treeRank("blade_haste")
    private val bladeKeystoneRank = treeRank("blade_keystone")

    private val chronoPoolRank = treeRank("chrono_pool")
    private val chronoSlowRank = treeRank("chrono_slow")
    private val chronoDashRank = treeRank("chrono_dash")
    private val chronoNovaRank = treeRank("chrono_nova")
    private val chronoKeystoneRank = treeRank("chrono_keystone")

    private val wardBlueprintRank = treeRank("ward_blueprint")
    private val wardStartRank = treeRank("ward_start")
    private val wardMagnetRank = treeRank("ward_magnet")
    private val wardHarvesterRank = treeRank("ward_harvester")
    private val wardKeystoneRank = treeRank("ward_keystone")

    private val vitGateRank = treeRank("vit_gate")
    private val vitArmorRank = treeRank("vit_armor")
    private val vitRespawnRank = treeRank("vit_respawn")
    private val vitGreedRank = treeRank("vit_greed")
    private val vitKeystoneRank = treeRank("vit_keystone")

    private val bladeTier = profile.bladeLevel.toInt().coerceIn(1, 10)
    private val chronoTier = profile.chronoLevel.toInt().coerceIn(1, 10)
    private val wardTier = profile.wardLevel.toInt().coerceIn(1, 10)
    private val vitalityTier = profile.vitalityLevel.toInt().coerceIn(1, 10)

    private var nextEntityId = 1

    // Procedural Arena Location & Tactical Tile Modifiers
    private val layoutRng = Random(layoutSeed)
    val arenaTheme: ArenaTheme = ArenaTheme.entries[layoutRng.nextInt(ArenaTheme.entries.size)]
    val tileModifiers: List<ArenaTileMod> = generateTileModifiers(layoutRng)
    val arenaDecals: List<ArenaDecal> = generateArenaDecals(layoutRng)

    // Warden state
    var playerX = 0.22f
    var playerY = 0.50f
    var facingAngle = 0f
    var playerMaxHp = 120f + (vitalityTier - 1) * 18f + vitGateRank * 20f
    var playerHp = playerMaxHp
    var dashCooldown = 0f
    val dashMaxCooldown = 1.65f * (1f - chronoDashRank * 0.10f).coerceAtLeast(0.55f)
    var dashActiveTimer = 0f
    var dashVx = 0f
    var dashVy = 0f
    var attackCooldown = 0f
    var playerHitFlash = 0f
    var playerRespawnTimer = 0f
    val wardenRespawnDuration: Float = (15f - vitRespawnRank * 1.5f).coerceAtLeast(9f)
    val isWardenDead: Boolean get() = playerRespawnTimer > 0f

    // Enlarged Essence & Power-Up Collection Radii (upgraded further via Magnet skill node)
    val orbMagnetRadius: Float = 0.30f * (1f + wardMagnetRank * 0.22f)
    val orbPickupRadius: Float = 0.075f * (1f + wardMagnetRank * 0.16f)
    val orbPullSpeed: Float = 0.82f * (1f + wardMagnetRank * 0.18f)

    // Temporary Power-Up Buff Timers
    var rapidFireTimer = 0f
    var powerSurgeTimer = 0f
    var chronoSurgeTimer = 0f

    // Chrono-Shift (Time Recoil!)
    val chronoMaxEnergy = 100f + chronoPoolRank * 15f
    var chronoEnergy = (65f + chronoPoolRank * 10f).coerceAtMost(chronoMaxEnergy)
    var chronoActive = false

    // Soul Nova (Diablo AoE blast)
    var novaCharge = 35f
    val novaMaxCharge = 100f

    // Gate & Economy (PvZ)
    var gateMaxHp = 220f + (vitalityTier - 1) * 32f + vitGateRank * 45f
    var gateHp = gateMaxHp
    var essence = 95 + (wardTier - 1) * 10 + coreRank * 10 + wardStartRank * 18 +
        if (aspect == CombatAspect.OBELISK) 35 else 0

    // Wave & Score
    var currentWave = 1
    var waveBannerTimer = 2.4f
    var waveEnemiesRemainingToSpawn = 0
    var spawnTimer = 1.2f
    var betweenWaveTimer = 0f
    var elapsedSec = 0f
    var score = 0
    var kills = 0
    var chronoKills = 0
    var sentriesBuilt = 0
    var comboCount = 0
    var comboTimer = 0f
    var bossKilled = false

    // Visual juice & Controls
    var screenShake = 0f
    var autoFireEnabled = true
    var doubleSpeedEnabled = false

    val maxSentryLevel = 3

    // Input vector
    var moveInputX = 0f
    var moveInputY = 0f

    // Active entities
    val sentries = mutableListOf<PlacedSentry>()
    val enemies = mutableListOf<EnemyUnit>()
    val projectiles = mutableListOf<Projectile>()
    val orbs = mutableListOf<EssenceOrb>()
    val powerUpDrops = mutableListOf<PowerUpDrop>()
    val slashes = mutableListOf<SlashArcEffect>()
    val shockwaves = mutableListOf<ShockwaveEffect>()
    val dashGhosts = mutableListOf<DashGhost>()
    val sparks = mutableListOf<ParticleSpark>()
    val callouts = mutableListOf<FloatingCallout>()

    var finishedSummary: RunSummary? = null
        private set

    init {
        startWave(1)
    }

    private fun generateTileModifiers(rng: Random): List<ArenaTileMod> {
        val count = 3
        val used = mutableSetOf<Pair<Int, Int>>()
        val mods = mutableListOf<ArenaTileMod>()
        val kinds = listOf(
            TileModifierKind.POWER_RUNE,
            TileModifierKind.HASTE_CONDUIT,
            TileModifierKind.CURSED_STONE
        )
        var attempts = 0
        while (mods.size < count && attempts < 30) {
            attempts++
            val lane = rng.nextInt(ARENA_LANES)
            val col = rng.nextInt(ARENA_COLS)
            if (used.add(lane to col)) {
                mods.add(ArenaTileMod(lane, col, kinds[mods.size % kinds.size]))
            }
        }
        return mods
    }

    private fun generateArenaDecals(rng: Random): List<ArenaDecal> {
        return List(14) {
            ArenaDecal(
                x = 0.04f + rng.nextFloat() * 0.92f,
                y = 0.06f + rng.nextFloat() * 0.88f,
                size = 0.012f + rng.nextFloat() * 0.025f,
                variant = rng.nextInt(3)
            )
        }
    }

    fun tileModifierAt(lane: Int, col: Int): TileModifierKind? =
        tileModifiers.firstOrNull { it.lane == lane && it.col == col }?.kind

    fun laneCenterY(lane: Int): Float {
        val cellH = (GRID_BOTTOM - GRID_TOP) / ARENA_LANES
        return GRID_TOP + cellH * (lane + 0.5f)
    }

    fun colCenterX(col: Int): Float {
        val cellW = (GRID_RIGHT - GRID_LEFT) / ARENA_COLS
        return GRID_LEFT + cellW * (col + 0.5f)
    }

    fun gridCellAt(normX: Float, normY: Float): Pair<Int, Int>? {
        if (normX < GRID_LEFT || normX > GRID_RIGHT || normY < GRID_TOP || normY > GRID_BOTTOM) return null
        val col = (((normX - GRID_LEFT) / (GRID_RIGHT - GRID_LEFT)) * ARENA_COLS).toInt()
            .coerceIn(0, ARENA_COLS - 1)
        val lane = (((normY - GRID_TOP) / (GRID_BOTTOM - GRID_TOP)) * ARENA_LANES).toInt()
            .coerceIn(0, ARENA_LANES - 1)
        return lane to col
    }

    fun sentryAt(lane: Int, col: Int): PlacedSentry? =
        sentries.firstOrNull { it.lane == lane && it.col == col }

    fun sentryById(id: Int): PlacedSentry? =
        sentries.firstOrNull { it.id == id }

    fun activeBoss(): EnemyUnit? =
        enemies.firstOrNull { it.kind == EnemyKind.BOSS }

    fun sentryUpgradeCost(sentry: PlacedSentry): Int? {
        val discount = (1f - wardKeystoneRank * 0.10f).coerceAtLeast(0.65f)
        return when (sentry.level) {
            1 -> ((sentry.type.essenceCost * 0.75f * discount).toInt()).coerceAtLeast(22)
            2 -> ((sentry.type.essenceCost * 1.15f * discount).toInt()).coerceAtLeast(34)
            else -> null
        }
    }

    fun sentrySellRefund(sentry: PlacedSentry): Int {
        val discount = (1f - wardKeystoneRank * 0.10f).coerceAtLeast(0.65f)
        var total = sentry.type.essenceCost
        if (sentry.level >= 2) total += (sentry.type.essenceCost * 0.75f * discount).toInt().coerceAtLeast(22)
        if (sentry.level >= 3) total += (sentry.type.essenceCost * 1.15f * discount).toInt().coerceAtLeast(34)
        return (total * 0.6f).toInt()
    }

    fun sentryUpgradePreview(sentry: PlacedSentry): String = when (sentry.type) {
        SentryType.HARVESTER -> if (sentry.level == 1) "+40% эссенции • быстрее сбор" else "+40% эссенции • макс. прочность"
        SentryType.FROST_OBELISK -> if (sentry.level == 1) "+38% урон • быстрее выстрел" else "Двойной залп холода • +38% урон"
        SentryType.EMBER_BALLISTA -> if (sentry.level == 1) "+38% урон • выше темп" else "Парный огненный залп • +38% урон"
        SentryType.VOID_MONOLITH -> if (sentry.level == 1) "+38% урон • шире волна" else "Замедление • бронебойный импульс"
    }

    fun upgradeSentry(sentryId: Int): Boolean {
        val sentry = sentryById(sentryId) ?: return false
        val cost = sentryUpgradeCost(sentry) ?: return false
        if (essence < cost) {
            addCallout("Мало эссенции!", sentry.x, sentry.y - 0.03f, colorType = 2)
            return false
        }
        essence -= cost
        sentry.level += 1
        val hpBonus = (1f + (wardTier - 1) * 0.12f + wardBlueprintRank * 0.12f) * (1f + (sentry.level - 1) * 0.42f)
        val newMaxHp = sentry.type.maxHp * hpBonus
        sentry.maxHp = newMaxHp
        sentry.hp = newMaxHp
        shockwaves.add(
            ShockwaveEffect(
                sentry.x,
                sentry.y,
                0.105f,
                colorType = if (sentry.type == SentryType.VOID_MONOLITH) 3 else 1
            )
        )
        addCallout("УР. ${sentry.level}!", sentry.x, sentry.y - 0.04f, colorType = 1)
        return true
    }

    fun reclaimSentryById(sentryId: Int): Boolean {
        val existing = sentryById(sentryId) ?: return false
        sentries.remove(existing)
        val refund = sentrySellRefund(existing)
        essence += refund
        addCallout("+$refund эссенции", existing.x, existing.y, colorType = 1)
        shockwaves.add(ShockwaveEffect(existing.x, existing.y, 0.07f, colorType = 1))
        return true
    }

    fun toggleChrono(): Boolean {
        if (isWardenDead) return false
        if (chronoActive) {
            chronoActive = false
            return false
        }
        if (chronoEnergy >= 22f) {
            chronoActive = true
            shockwaves.add(ShockwaveEffect(playerX, playerY, 0.24f, colorType = 1))
            if (chronoKeystoneRank > 0) {
                emitChronoKeystonePulse()
            }
            addCallout("ХРОНО-СДВИГ!", playerX, playerY - 0.05f, colorType = 1)
            return true
        }
        return false
    }

    fun triggerDash(customDirX: Float? = null, customDirY: Float? = null): Boolean {
        if (isWardenDead || dashCooldown > 0f || dashActiveTimer > 0f) return false
        val dirX: Float
        val dirY: Float
        if (customDirX != null && customDirY != null) {
            val customMag = hypot(customDirX, customDirY)
            if (customMag > 0.05f) {
                dirX = customDirX / customMag
                dirY = customDirY / customMag
            } else {
                dirX = cos(facingAngle)
                dirY = sin(facingAngle)
            }
        } else {
            val mag = hypot(moveInputX, moveInputY)
            if (mag > 0.15f) {
                dirX = moveInputX / mag
                dirY = moveInputY / mag
            } else {
                dirX = cos(facingAngle)
                dirY = sin(facingAngle)
            }
        }
        facingAngle = atan2(dirY, dirX)
        val dashSpeed = 0.96f * (1f + chronoDashRank * 0.10f)
        dashVx = dirX * dashSpeed
        dashVy = dirY * dashSpeed
        dashActiveTimer = 0.18f
        dashCooldown = dashMaxCooldown
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.09f, colorType = 1))
        if (chronoKeystoneRank > 0) {
            emitChronoKeystonePulse()
        }
        addCallout("РЫВОК!", playerX, playerY - 0.04f, colorType = 1)
        return true
    }

    private fun emitChronoKeystonePulse() {
        val pulseR = 0.22f
        val dmg = 20f * chronoKeystoneRank
        shockwaves.add(ShockwaveEffect(playerX, playerY, pulseR, colorType = 1))
        for (enemy in enemies.toList()) {
            if (hypot(enemy.x - playerX, enemy.y - playerY) <= pulseR) {
                enemy.chillTimer = max(enemy.chillTimer, 1.5f * chronoKeystoneRank)
                damageEnemy(enemy, dmg, knockback = 0.005f, isCrit = false)
            }
        }
    }

    fun triggerNova(): Boolean {
        if (isWardenDead || novaCharge < novaMaxCharge) return false
        novaCharge = 0f
        screenShake = max(screenShake, 0.018f)
        val radius = 0.34f * (1f + chronoNovaRank * 0.08f)
        shockwaves.add(ShockwaveEffect(playerX, playerY, radius + 0.04f, colorType = 0))
        shockwaves.add(ShockwaveEffect(playerX, playerY, radius * 0.72f, colorType = 3))
        addCallout("СВЕРХНОВА ДУШ!", playerX, playerY - 0.07f, colorType = 0)

        val novaDmg = (78f + bladeTier * 14f) *
            (1f + coreRank * 0.08f + bladeKeystoneRank * 0.15f) *
            (if (chronoActive) 1.35f else 1f) *
            (if (powerSurgeTimer > 0f) 1.75f else 1f)
        val snapshot = enemies.toList()
        for (enemy in snapshot) {
            val d = hypot(enemy.x - playerX, enemy.y - playerY)
            if (d <= radius) {
                damageEnemy(enemy, novaDmg, knockback = 0.024f, isCrit = true, bypassShield = true)
            }
        }
        // Vaporize nearby enemy projectiles (Time Recoil defense!)
        projectiles.removeAll { p ->
            !p.fromPlayer && hypot(p.x - playerX, p.y - playerY) <= radius
        }
        return true
    }

    fun tryCollectPowerUpAt(normX: Float, normY: Float): Boolean {
        val hit = powerUpDrops.firstOrNull { hypot(it.x - normX, it.y - normY) <= 0.065f } ?: return false
        applyPowerUp(hit)
        powerUpDrops.remove(hit)
        return true
    }

    private fun applyPowerUp(drop: PowerUpDrop) {
        when (drop.type) {
            PowerUpType.RAPID_FIRE -> rapidFireTimer = max(rapidFireTimer, drop.type.durationSec)
            PowerUpType.POWER_SURGE -> powerSurgeTimer = max(powerSurgeTimer, drop.type.durationSec)
            PowerUpType.CHRONO_SURGE -> {
                chronoEnergy = (chronoEnergy + 45f).coerceAtMost(chronoMaxEnergy)
                chronoSurgeTimer = max(chronoSurgeTimer, drop.type.durationSec)
            }
            PowerUpType.GATE_AEGIS -> {
                gateHp = (gateHp + 55f).coerceAtMost(gateMaxHp)
                playerHp = (playerHp + 45f).coerceAtMost(playerMaxHp)
            }
            PowerUpType.ESSENCE_BURST -> {
                essence += 35
            }
        }
        shockwaves.add(ShockwaveEffect(drop.x, drop.y, 0.14f, colorType = 0))
        addCallout("${drop.type.titleRu.uppercase()}!", drop.x, drop.y - 0.04f, colorType = 0)
    }

    fun triggerPrimaryAttack() {
        if (isWardenDead || attackCooldown > 0f) return
        val baseRate = if (aspect == CombatAspect.REAPER) 0.28f else 0.32f
        val rapidMult = if (rapidFireTimer > 0f) 0.50f else 1.0f
        val hasteDiv = 1f + bladeHasteRank * 0.08f
        attackCooldown = ((if (chronoActive) baseRate * 0.78f else baseRate) * rapidMult) / hasteDiv

        val target = findNearestEnemy(playerX, playerY)
        val angle = if (target != null) {
            atan2(target.y - playerY, target.x - playerX)
        } else {
            facingAngle
        }
        facingAngle = angle

        val treeDmgMult = 1f + coreRank * 0.08f + bladeEdgeRank * 0.12f
        val surgeMult = if (powerSurgeTimer > 0f) 1.75f else 1f
        val meleeDamage = (30f + (bladeTier - 1) * 7f) *
            treeDmgMult *
            (if (aspect == CombatAspect.REAPER) 1.30f else 1f) *
            (if (chronoActive) 1.55f else 1f) *
            surgeMult
        val slashRadius = (if (aspect == CombatAspect.REAPER) 0.155f else 0.13f) * (1f + bladeReachRank * 0.10f)
        val critChance = bladeCritRank * 0.08f

        slashes.add(
            SlashArcEffect(
                x = playerX + cos(angle) * 0.03f,
                y = playerY + sin(angle) * 0.03f,
                angleRad = angle,
                radius = slashRadius,
                isChrono = chronoActive || rapidFireTimer > 0f
            )
        )

        var hitAnyMelee = false
        val enemyCopy = enemies.toList()
        for (enemy in enemyCopy) {
            val dx = enemy.x - playerX
            val dy = enemy.y - playerY
            val dist = hypot(dx, dy)
            if (dist <= slashRadius + enemy.kind.radiusNorm) {
                val enemyAngle = atan2(dy, dx)
                val diff = absAngleDiff(angle, enemyAngle)
                if (diff <= 1.45f || dist < 0.055f) {
                    val rolledCrit = critChance > 0f && Random.nextFloat() < critChance
                    val finalDmg = if (rolledCrit) meleeDamage * 1.75f else meleeDamage
                    val wasAlive = enemy.hp > 0f
                    damageEnemy(
                        enemy,
                        finalDmg,
                        knockback = 0.012f,
                        isCrit = chronoActive || powerSurgeTimer > 0f || rolledCrit,
                        bypassShield = true
                    )
                    if (wasAlive && enemy.hp <= 0f && bladeKeystoneRank > 0) {
                        playerHp = (playerHp + bladeKeystoneRank * 2f).coerceAtMost(playerMaxHp)
                    }
                    hitAnyMelee = true
                }
            }
        }

        // Fire spectral bolt along aim angle so ranged combat feels crisp too!
        val boltCrit = critChance > 0f && Random.nextFloat() < critChance
        val boltDmg = (20f + (bladeTier - 1) * 5f) *
            treeDmgMult *
            (if (chronoActive) 1.50f else 1f) *
            surgeMult *
            (if (boltCrit) 1.75f else 1f)
        val boltSpeed = (if (rapidFireTimer > 0f) 0.82f else 0.68f) * (1f + bladeReachRank * 0.08f)
        projectiles.add(
            Projectile(
                id = nextEntityId++,
                fromPlayer = true,
                x = playerX + cos(angle) * 0.03f,
                y = playerY + sin(angle) * 0.03f,
                vx = cos(angle) * boltSpeed,
                vy = sin(angle) * boltSpeed,
                damage = boltDmg,
                piercing = chronoActive,
                colorType = if (rapidFireTimer > 0f) 2 else if (chronoActive) 1 else 0
            )
        )

        if (hitAnyMelee) {
            screenShake = max(screenShake, 0.006f)
        }
    }

    fun tryPlaceOrReclaimSentry(lane: Int, col: Int, selectedType: SentryType?, reclaimMode: Boolean): Boolean {
        val existing = sentries.firstOrNull { it.lane == lane && it.col == col }
        if (reclaimMode) {
            if (existing != null) {
                return reclaimSentryById(existing.id)
            }
            return false
        }
        val type = selectedType ?: return false
        if (existing != null) {
            addCallout("Клетка занята", colCenterX(col), laneCenterY(lane), colorType = 2)
            return false
        }
        if (essence < type.essenceCost) {
            addCallout("Мало эссенции!", colCenterX(col), laneCenterY(lane), colorType = 2)
            return false
        }
        essence -= type.essenceCost
        val sx = colCenterX(col)
        val sy = laneCenterY(lane)
        val hpBonus = 1f + (wardTier - 1) * 0.12f + wardBlueprintRank * 0.12f
        sentries.add(
            PlacedSentry(
                id = nextEntityId++,
                type = type,
                lane = lane,
                col = col,
                x = sx,
                y = sy,
                hp = type.maxHp * hpBonus,
                maxHp = type.maxHp * hpBonus
            )
        )
        sentriesBuilt += 1
        shockwaves.add(ShockwaveEffect(sx, sy, 0.085f, colorType = if (type == SentryType.VOID_MONOLITH) 3 else 0))
        addCallout(type.shortTitleRu, sx, sy - 0.035f, colorType = 0)
        return true
    }

    fun step(rawDt: Float) {
        if (finishedSummary != null) return
        val subSteps = if (doubleSpeedEnabled) 2 else 1
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        repeat(subSteps) {
            if (finishedSummary == null) {
                stepSingleFrame(dt)
            }
        }
    }

    private fun stepSingleFrame(dt: Float) {
        elapsedSec += dt

        // Chrono drain / recharge & Power-Up Buff timers
        if (rapidFireTimer > 0f) rapidFireTimer = (rapidFireTimer - dt).coerceAtLeast(0f)
        if (powerSurgeTimer > 0f) powerSurgeTimer = (powerSurgeTimer - dt).coerceAtLeast(0f)
        if (chronoSurgeTimer > 0f) chronoSurgeTimer = (chronoSurgeTimer - dt).coerceAtLeast(0f)

        val drainRate = (when {
            aspect == CombatAspect.CHRONO -> 13.5f - (chronoTier - 1) * 0.55f
            else -> 19.5f - (chronoTier - 1) * 0.7f
        } * (1f - chronoSlowRank * 0.11f)).coerceAtLeast(4.5f)

        if (chronoActive) {
            chronoEnergy = (chronoEnergy - drainRate * dt).coerceAtLeast(0f)
            if (chronoEnergy <= 0.1f) {
                chronoActive = false
            }
        } else {
            val baseRegen = (4.2f + (chronoTier - 1) * 0.6f) * (1f + chronoPoolRank * 0.12f)
            val regen = if (chronoSurgeTimer > 0f) baseRegen * 2.1f else baseRegen
            chronoEnergy = (chronoEnergy + regen * dt).coerceAtMost(chronoMaxEnergy)
        }

        // Bastion Keystone passive regeneration for Gate and live Warden
        if (vitKeystoneRank > 0) {
            val regenHp = vitKeystoneRank * 1.5f * dt
            gateHp = (gateHp + regenHp).coerceAtMost(gateMaxHp)
            if (!isWardenDead) {
                playerHp = (playerHp + regenHp).coerceAtMost(playerMaxHp)
            }
        }

        val worldTimeScale = if (chronoActive) 0.26f else 1.0f
        val playerTimeScale = if (chronoActive) 1.15f else 1.0f
        val worldDt = dt * worldTimeScale
        val playerDt = dt * playerTimeScale

        if (waveBannerTimer > 0f) waveBannerTimer = (waveBannerTimer - dt).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - dt * 0.06f).coerceAtLeast(0f)
        if (playerHitFlash > 0f) playerHitFlash = (playerHitFlash - dt).coerceAtLeast(0f)
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboCount = 0
        }

        // Player cooldowns, respawn countdown, & movement
        dashCooldown = (dashCooldown - dt).coerceAtLeast(0f)
        attackCooldown = (attackCooldown - playerDt).coerceAtLeast(0f)

        if (isWardenDead) {
            playerRespawnTimer = (playerRespawnTimer - dt).coerceAtLeast(0f)
            if (playerRespawnTimer <= 0f) {
                respawnWarden()
            }
        } else {
            if (dashActiveTimer > 0f) {
                dashActiveTimer -= dt
                playerX = (playerX + dashVx * dt).coerceIn(GATE_LINE_X + 0.02f, 0.94f)
                playerY = (playerY + dashVy * dt).coerceIn(0.06f, 0.94f)
                dashGhosts.add(DashGhost(playerX, playerY))
                if (aspect == CombatAspect.REAPER) {
                    for (enemy in enemies.toList()) {
                        if (hypot(enemy.x - playerX, enemy.y - playerY) <= 0.055f) {
                            damageEnemy(enemy, (26f + bladeTier * 4f) * dt * 8f, knockback = 0.006f, isCrit = false, bypassShield = true)
                        }
                    }
                }
            } else {
                val mag = hypot(moveInputX, moveInputY)
                if (mag > 0.08f) {
                    val speed = 0.26f * playerTimeScale
                    val nx = moveInputX / max(1f, mag)
                    val ny = moveInputY / max(1f, mag)
                    playerX = (playerX + nx * speed * dt).coerceIn(GATE_LINE_X + 0.02f, 0.94f)
                    playerY = (playerY + ny * speed * dt).coerceIn(0.06f, 0.94f)
                    facingAngle = atan2(ny, nx)
                }
            }

            // Auto-attack when enemy is on the field and autoFire is on
            if (autoFireEnabled && enemies.isNotEmpty() && attackCooldown <= 0f && dashActiveTimer <= 0f) {
                val nearest = findNearestEnemy(playerX, playerY)
                if (nearest != null && hypot(nearest.x - playerX, nearest.y - playerY) < 0.65f) {
                    triggerPrimaryAttack()
                }
            }
        }

        // Magnetize & collect Essence orbs (Enlarged collection zone + Magnet skill!)
        val orbIter = orbs.iterator()
        while (orbIter.hasNext()) {
            val orb = orbIter.next()
            orb.life -= dt
            if (!isWardenDead) {
                val dist = hypot(playerX - orb.x, playerY - orb.y)
                if (dist < orbMagnetRadius) {
                    val pull = orbPullSpeed * dt
                    val angle = atan2(playerY - orb.y, playerX - orb.x)
                    orb.x += cos(angle) * pull
                    orb.y += sin(angle) * pull
                }
                if (dist < orbPickupRadius) {
                    if (orb.healsPlayer) {
                        playerHp = (playerHp + orb.amount).coerceAtMost(playerMaxHp)
                        addCallout("+${orb.amount} HP", orb.x, orb.y, colorType = 3)
                    } else {
                        essence += orb.amount
                        addCallout("+${orb.amount}", orb.x, orb.y, colorType = 1)
                    }
                    orbIter.remove()
                    continue
                }
            }
            if (orb.life <= 0f) {
                orbIter.remove()
            }
        }

        // Magnetize & collect Power-Up drops
        val dropMagnetR = 0.24f * (1f + wardMagnetRank * 0.20f)
        val dropPickupR = 0.068f * (1f + wardMagnetRank * 0.14f)
        val dropIter = powerUpDrops.iterator()
        while (dropIter.hasNext()) {
            val drop = dropIter.next()
            drop.life -= dt
            drop.pulsePhase = (drop.pulsePhase + dt * 4f) % (2f * PI.toFloat())
            if (!isWardenDead) {
                val dist = hypot(playerX - drop.x, playerY - drop.y)
                if (dist < dropMagnetR) {
                    val pull = 0.62f * dt
                    val angle = atan2(playerY - drop.y, playerX - drop.x)
                    drop.x += cos(angle) * pull
                    drop.y += sin(angle) * pull
                }
                if (dist < dropPickupR) {
                    applyPowerUp(drop)
                    dropIter.remove()
                    continue
                }
            }
            if (drop.life <= 0f) {
                dropIter.remove()
            }
        }

        // Update Sentries (with level scaling, Skill Tree, tile modifiers, and Power Surge!)
        val wardMult = (1f + (wardTier - 1) * 0.15f + wardBlueprintRank * 0.12f + coreRank * 0.08f) *
            (if (aspect == CombatAspect.OBELISK) 1.25f else 1f) *
            (if (powerSurgeTimer > 0f) 1.75f else 1f)
        val keystoneRateBonus = 1f + wardKeystoneRank * 0.12f
        val sentryIter = sentries.iterator()
        while (sentryIter.hasNext()) {
            val s = sentryIter.next()
            if (s.hp <= 0f) {
                shockwaves.add(ShockwaveEffect(s.x, s.y, 0.07f, colorType = 2))
                sentryIter.remove()
                continue
            }
            val tileMod = tileModifierAt(s.lane, s.col)
            val tileDmgMult = if (tileMod == TileModifierKind.POWER_RUNE) 1.22f else 1f
            val tileRateMult = if (tileMod == TileModifierKind.HASTE_CONDUIT) 1.25f else 1f
            val levelDmgMult = (1f + (s.level - 1) * 0.38f) * tileDmgMult
            val levelRateMult = (1f + (s.level - 1) * 0.22f) * tileRateMult * keystoneRateBonus
            s.pulseAnim = (s.pulseAnim + dt * (2.5f + (s.level - 1) * 0.6f)) % (2f * PI.toFloat())
            s.cooldown -= dt * (if (chronoActive) 1.15f else 1f)
            if (s.cooldown <= 0f) {
                when (s.type) {
                    SentryType.HARVESTER -> {
                        val harvestRateMult = levelRateMult * (1f + wardHarvesterRank * 0.08f)
                        s.cooldown = 5.8f / harvestRateMult
                        val orbYield = (20 * (1f + (wardTier - 1) * 0.08f + wardHarvesterRank * 0.16f) * (1f + (s.level - 1) * 0.40f)).toInt()
                        orbs.add(
                            EssenceOrb(
                                id = nextEntityId++,
                                x = s.x + (Random.nextFloat() - 0.5f) * 0.04f,
                                y = s.y + (Random.nextFloat() - 0.5f) * 0.04f,
                                amount = orbYield
                            )
                        )
                        shockwaves.add(ShockwaveEffect(s.x, s.y, 0.06f, colorType = 1))
                    }
                    SentryType.FROST_OBELISK -> {
                        val hasTarget = enemies.any { it.lane == s.lane && it.x > s.x - 0.05f }
                        if (hasTarget) {
                            s.cooldown = 1.25f / levelRateMult
                            val vyOffsets = if (s.level >= 3) listOf(-0.045f, 0.045f) else listOf(0f)
                            for (vyOff in vyOffsets) {
                                projectiles.add(
                                    Projectile(
                                        id = nextEntityId++,
                                        fromPlayer = true,
                                        x = s.x + 0.02f,
                                        y = s.y,
                                        vx = 0.50f,
                                        vy = vyOff,
                                        damage = 19f * wardMult * levelDmgMult,
                                        chills = true,
                                        colorType = 1
                                    )
                                )
                            }
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.EMBER_BALLISTA -> {
                        val hasTarget = enemies.any { it.lane == s.lane && it.x > s.x - 0.05f }
                        if (hasTarget) {
                            s.cooldown = 1.05f / levelRateMult
                            val yOffsets = if (s.level >= 3) listOf(-0.015f, 0.015f) else listOf(0f)
                            for (yOff in yOffsets) {
                                projectiles.add(
                                    Projectile(
                                        id = nextEntityId++,
                                        fromPlayer = true,
                                        x = s.x + 0.025f,
                                        y = s.y + yOff,
                                        vx = 0.78f,
                                        vy = 0f,
                                        damage = 31f * wardMult * levelDmgMult,
                                        piercing = true,
                                        colorType = 2
                                    )
                                )
                            }
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.VOID_MONOLITH -> {
                        val pulseRadius = 0.25f + (s.level - 1) * 0.045f
                        val nearby = enemies.filter { hypot(it.x - s.x, it.y - s.y) <= pulseRadius }
                        if (nearby.isNotEmpty()) {
                            s.cooldown = 1.85f / levelRateMult
                            shockwaves.add(ShockwaveEffect(s.x, s.y, pulseRadius, colorType = 3))
                            for (e in nearby) {
                                if (s.level >= 3) {
                                    e.chillTimer = max(e.chillTimer, 1.8f)
                                }
                                damageEnemy(
                                    e,
                                    38f * wardMult * levelDmgMult,
                                    knockback = 0.008f,
                                    isCrit = false,
                                    bypassShield = s.level >= 3
                                )
                            }
                        } else {
                            s.cooldown = 0.3f
                        }
                    }
                }
            }
        }

        // Update Projectiles
        val projIter = projectiles.iterator()
        while (projIter.hasNext()) {
            val p = projIter.next()
            val stepDt = if (p.fromPlayer) playerDt else worldDt
            p.life -= stepDt
            p.x += p.vx * stepDt
            p.y += p.vy * stepDt
            if (p.life <= 0f || p.x < -0.05f || p.x > 1.05f || p.y < -0.05f || p.y > 1.05f) {
                projIter.remove()
                continue
            }

            if (p.fromPlayer) {
                var removed = false
                for (enemy in enemies.toList()) {
                    if (enemy.id in p.hitIds) continue
                    if (hypot(enemy.x - p.x, enemy.y - p.y) <= enemy.kind.radiusNorm + 0.015f) {
                        p.hitIds.add(enemy.id)
                        if (p.chills) enemy.chillTimer = max(enemy.chillTimer, 2.6f)
                        damageEnemy(enemy, p.damage, knockback = 0.004f, isCrit = chronoActive)
                        if (!p.piercing) {
                            projIter.remove()
                            removed = true
                            break
                        }
                    }
                }
                if (removed) continue
            } else {
                // Enemy projectile vs Warden (dash gives invulnerability frames!)
                if (!isWardenDead && dashActiveTimer <= 0f && hypot(playerX - p.x, playerY - p.y) <= 0.032f) {
                    damagePlayer(p.damage)
                    if (p.colorType == 4) {
                        chronoEnergy = (chronoEnergy - 8f).coerceAtLeast(0f)
                    }
                    projIter.remove()
                    continue
                }
                // Enemy projectile vs Sentries
                val hitSentry = sentries.firstOrNull { hypot(it.x - p.x, it.y - p.y) <= 0.034f }
                if (hitSentry != null) {
                    hitSentry.hp -= p.damage * 0.7f
                    spawnSparks(p.x, p.y, 2, 4)
                    projIter.remove()
                    continue
                }
                // Enemy projectile vs Gate
                if (p.x <= GATE_LINE_X) {
                    damageGate(p.damage * 0.65f)
                    projIter.remove()
                    continue
                }
            }
        }

        // Spawn wave enemies (higher waves spawn more enemies AND spawn faster!)
        if (waveEnemiesRemainingToSpawn > 0) {
            spawnTimer -= worldDt
            if (spawnTimer <= 0f) {
                spawnWaveEnemy()
                waveEnemiesRemainingToSpawn--
                val baseInterval = (1.65f - (currentWave - 1) * 0.11f).coerceAtLeast(0.32f)
                val jitter = (0.42f - currentWave * 0.02f).coerceAtLeast(0.10f)
                spawnTimer = baseInterval + Random.nextFloat() * jitter
            }
        } else if (enemies.isEmpty()) {
            if (currentWave >= sector.wavesCount) {
                finishRun(victory = true)
                return
            } else {
                if (betweenWaveTimer <= 0f) {
                    betweenWaveTimer = 2.6f
                    val waveClearBonus = when {
                        sector.difficultyMultiplier <= 1.05f -> 18
                        sector.difficultyMultiplier <= 1.40f -> 22
                        else -> 26
                    }
                    essence += waveClearBonus
                    addCallout("ВОЛНА $currentWave ОТРАЖЕНА! +$waveClearBonus", 0.45f, 0.25f, colorType = 3)
                } else {
                    betweenWaveTimer -= dt
                    if (betweenWaveTimer <= 0f) {
                        startWave(currentWave + 1)
                    }
                }
            }
        }

        val enrageMult = if (isWardenDead) 1.5f else 1f
        // Update Enemies
        for (enemy in enemies.toList()) {
            if (enemy.hp <= 0f) continue
            if (enemy.hitFlash > 0f) enemy.hitFlash = (enemy.hitFlash - dt).coerceAtLeast(0f)
            if (enemy.chillTimer > 0f) enemy.chillTimer = (enemy.chillTimer - worldDt).coerceAtLeast(0f)
            val chillMult = if (enemy.chillTimer > 0f) 0.52f else 1f
            val standingCell = gridCellAt(enemy.x, enemy.y)
            val onCursedStone = standingCell != null && tileModifierAt(standingCell.first, standingCell.second) == TileModifierKind.CURSED_STONE
            val tileSpeedMult = if (onCursedStone) 1.15f else 1f
            // Chrono-Phantom partially resists Chrono-Shift slow; enraged enemies move 50% faster during respawn!
            val enemyDt = (if (enemy.kind == EnemyKind.CHRONO_PHANTOM && chronoActive) dt * 0.55f else worldDt) * tileSpeedMult * enrageMult
            enemy.attackCooldown = (enemy.attackCooldown - enemyDt).coerceAtLeast(0f)

            val distToPlayer = if (isWardenDead) Float.MAX_VALUE else hypot(playerX - enemy.x, playerY - enemy.y)
            val blockingSentry = sentries.firstOrNull {
                it.lane == enemy.lane && enemy.x - it.x in -0.02f..0.055f
            }

            when (enemy.kind) {
                EnemyKind.MARKSMAN, EnemyKind.BOSS -> {
                    val desiredStopX = if (enemy.kind == EnemyKind.BOSS) 0.72f else 0.56f
                    if (enemy.x > desiredStopX && blockingSentry == null) {
                        enemy.x -= enemy.kind.speed * chillMult * enemyDt
                    } else {
                        if (enemy.attackCooldown <= 0.65f) {
                            enemy.aimTelegraph = 1f
                        }
                        if (enemy.attackCooldown <= 0f) {
                            enemy.aimTelegraph = 0f
                            enemy.attackCooldown = if (enemy.kind == EnemyKind.BOSS) 1.48f else 2.25f
                            val aimY = if (isWardenDead) laneCenterY(enemy.lane) else playerY
                            val aimX = if (isWardenDead) GATE_LINE_X else playerX
                            val aimAngle = atan2(aimY - enemy.y, aimX - enemy.x)
                            val shots = when {
                                enemy.kind != EnemyKind.BOSS -> listOf(0f)
                                sector.difficultyMultiplier >= 1.7f -> listOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)
                                else -> listOf(-0.22f, 0f, 0.22f)
                            }
                            for (offset in shots) {
                                val a = aimAngle + offset
                                projectiles.add(
                                    Projectile(
                                        id = nextEntityId++,
                                        fromPlayer = false,
                                        x = enemy.x - 0.02f,
                                        y = enemy.y,
                                        vx = cos(a) * 0.34f * enrageMult,
                                        vy = sin(a) * 0.34f * enrageMult,
                                        damage = enemy.kind.damage * (if (enemy.kind == EnemyKind.BOSS) 0.9f else 1f) * enrageMult,
                                        colorType = 3
                                    )
                                )
                            }
                        }

                        if (enemy.kind == EnemyKind.BOSS) {
                            enemy.specialCooldown -= enemyDt
                            if (enemy.specialCooldown <= 0f) {
                                enemy.specialCooldown = 5.4f
                                shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.17f, colorType = 2))
                                if (sector.difficultyMultiplier >= 1.3f && enemies.size < 24) {
                                    val guardLane = Random.nextInt(ARENA_LANES)
                                    val guardKind = if (sector.difficultyMultiplier >= 2.1f) EnemyKind.STALKER else EnemyKind.WRAITH
                                    val guardHp = guardKind.baseHp * sector.difficultyMultiplier * 0.85f * enrageMult
                                    enemies.add(
                                        EnemyUnit(
                                            id = nextEntityId++,
                                            kind = guardKind,
                                            lane = guardLane,
                                            x = (enemy.x - 0.04f).coerceAtMost(0.95f),
                                            y = laneCenterY(guardLane),
                                            hp = guardHp,
                                            maxHp = guardHp,
                                            isSummon = true,
                                            enrageApplied = isWardenDead
                                        )
                                    )
                                }
                                if (sector.difficultyMultiplier >= 1.7f) {
                                    val nextBossLane = Random.nextInt(ARENA_LANES)
                                    enemy.y = laneCenterY(nextBossLane)
                                }
                            }
                        }
                    }
                }
                EnemyKind.NECROMANCER -> {
                    val stopX = 0.76f
                    if (enemy.x > stopX && blockingSentry == null) {
                        enemy.x -= enemy.kind.speed * chillMult * enemyDt
                    } else {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0.75f) {
                            enemy.aimTelegraph = 1f
                        }
                        if (enemy.specialCooldown <= 0f) {
                            enemy.aimTelegraph = 0f
                            enemy.specialCooldown = 4.6f
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.14f, colorType = 3))
                            if (enemies.size < 26) {
                                addCallout("ПРИЗЫВ!", enemy.x, enemy.y - 0.03f, colorType = 2)
                                val summonLane = (enemy.lane + if (Random.nextBoolean()) 1 else -1)
                                    .coerceIn(0, ARENA_LANES - 1)
                                val hpScale = sector.difficultyMultiplier * (1f + (currentWave - 1) * 0.10f)
                                val summonHp = EnemyKind.WRAITH.baseHp * 0.75f * hpScale * enrageMult
                                enemies.add(
                                    EnemyUnit(
                                        id = nextEntityId++,
                                        kind = EnemyKind.WRAITH,
                                        lane = summonLane,
                                        x = (enemy.x - 0.04f).coerceAtMost(0.95f),
                                        y = laneCenterY(summonLane),
                                        hp = summonHp,
                                        maxHp = summonHp,
                                        isSummon = true,
                                        enrageApplied = isWardenDead
                                    )
                                )
                            }
                        }
                        if (enemy.attackCooldown <= 0f) {
                            enemy.attackCooldown = 2.6f
                            val aimY = if (isWardenDead) laneCenterY(enemy.lane) else playerY
                            val aimX = if (isWardenDead) GATE_LINE_X else playerX
                            val aimAngle = atan2(aimY - enemy.y, aimX - enemy.x)
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = false,
                                    x = enemy.x - 0.02f,
                                    y = enemy.y,
                                    vx = cos(aimAngle) * 0.28f * enrageMult,
                                    vy = sin(aimAngle) * 0.28f * enrageMult,
                                    damage = enemy.kind.damage * enrageMult,
                                    colorType = 3
                                )
                            )
                        }
                    }
                }
                EnemyKind.SAPPER -> {
                    when {
                        !isWardenDead && distToPlayer <= enemy.kind.radiusNorm + 0.034f -> detonateSapper(enemy, hitPlayer = true, sentry = null)
                        blockingSentry != null -> detonateSapper(enemy, hitPlayer = false, sentry = blockingSentry)
                        enemy.x <= GATE_LINE_X + 0.02f -> {
                            damageGate(enemy.kind.damage * enrageMult)
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.12f, colorType = 2))
                            spawnSparks(enemy.x, enemy.y, colorType = 2, count = 10)
                            enemies.remove(enemy)
                        }
                        else -> {
                            enemy.x -= enemy.kind.speed * chillMult * enemyDt
                        }
                    }
                }
                else -> {
                    if (enemy.kind == EnemyKind.STALKER) {
                        enemy.jumpCooldown -= enemyDt
                        if (enemy.jumpCooldown <= 0f && enemy.x > 0.25f) {
                            enemy.jumpCooldown = 3.2f
                            enemy.x = (enemy.x - 0.09f).coerceAtLeast(GATE_LINE_X + 0.04f)
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.06f, colorType = 2))
                        }
                    } else if (enemy.kind == EnemyKind.CHRONO_PHANTOM) {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0f && enemy.x > 0.18f) {
                            enemy.specialCooldown = 2.9f
                            val newLane = Random.nextInt(ARENA_LANES)
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.075f, colorType = 1))
                            enemies.find { it.id == enemy.id }?.let { ph ->
                                ph.y = laneCenterY(newLane)
                                ph.x = (ph.x - 0.04f).coerceAtLeast(GATE_LINE_X + 0.04f)
                                shockwaves.add(ShockwaveEffect(ph.x, ph.y, 0.075f, colorType = 1))
                            }
                        }
                    } else if (enemy.kind == EnemyKind.ASH_COLOSSUS) {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0f) {
                            enemy.specialCooldown = 3.8f
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.15f, colorType = 2))
                            for (s in sentries) {
                                if (hypot(s.x - enemy.x, s.y - enemy.y) <= 0.15f) {
                                    s.hp -= 16f * enrageMult
                                }
                            }
                            if (!isWardenDead && dashActiveTimer <= 0f && distToPlayer <= 0.15f) {
                                damagePlayer(14f * enrageMult)
                            }
                        }
                    } else if (enemy.kind == EnemyKind.VOID_LEECH) {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0f) {
                            enemy.specialCooldown = 2.4f
                            val aimY = if (isWardenDead) laneCenterY(enemy.lane) else playerY
                            val aimX = if (isWardenDead) GATE_LINE_X else playerX
                            val aimAngle = atan2(aimY - enemy.y, aimX - enemy.x)
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = false,
                                    x = enemy.x - 0.02f,
                                    y = enemy.y,
                                    vx = cos(aimAngle) * 0.36f * enrageMult,
                                    vy = sin(aimAngle) * 0.36f * enrageMult,
                                    damage = 14f * enrageMult,
                                    colorType = 4
                                )
                            )
                        }
                    }

                    when {
                        !isWardenDead && distToPlayer <= enemy.kind.radiusNorm + 0.032f -> {
                            if (enemy.attackCooldown <= 0f) {
                                enemy.attackCooldown = 0.95f
                                if (dashActiveTimer <= 0f) {
                                    damagePlayer(enemy.kind.damage * enrageMult)
                                }
                            }
                        }
                        blockingSentry != null -> {
                            if (enemy.attackCooldown <= 0f) {
                                enemy.attackCooldown = 1.0f
                                blockingSentry.hp -= enemy.kind.damage * enrageMult
                                spawnSparks(blockingSentry.x, blockingSentry.y, 2, 4)
                            }
                        }
                        enemy.x <= GATE_LINE_X + 0.015f -> {
                            if (enemy.attackCooldown <= 0f) {
                                enemy.attackCooldown = 1.05f
                                damageGate(enemy.kind.damage * enrageMult)
                            }
                        }
                        else -> {
                            val laneY = laneCenterY(enemy.lane)
                            val targetY = if (!isWardenDead && distToPlayer < 0.18f && enemy.kind != EnemyKind.CHRONO_PHANTOM) playerY else laneY
                            val dy = targetY - enemy.y
                            enemy.x -= enemy.kind.speed * chillMult * enemyDt
                            if (enemy.kind == EnemyKind.VOID_LEECH) {
                                enemy.y = (enemy.y + sin(elapsedSec * 5f + enemy.id) * 0.085f * enemyDt)
                                    .coerceIn(GRID_TOP, GRID_BOTTOM)
                            } else {
                                enemy.y += dy.coerceIn(-0.04f, 0.04f) * 3f * enemyDt
                            }
                        }
                    }
                }
            }
        }

        // Update visual effects
        updateVisualEffects(dt)

        if (gateHp <= 0f) {
            finishRun(victory = false)
        }
    }

    private fun detonateSapper(sapper: EnemyUnit, hitPlayer: Boolean, sentry: PlacedSentry?) {
        val enrageMult = if (isWardenDead) 1.5f else 1f
        enemies.remove(sapper)
        shockwaves.add(ShockwaveEffect(sapper.x, sapper.y, 0.13f, colorType = 2))
        spawnSparks(sapper.x, sapper.y, colorType = 2, count = 12)
        screenShake = max(screenShake, 0.013f)
        addCallout("ВЗРЫВ!", sapper.x, sapper.y - 0.03f, colorType = 2)
        if (!isWardenDead && hitPlayer && dashActiveTimer <= 0f) {
            damagePlayer(sapper.kind.damage * 0.75f * enrageMult)
        }
        if (sentry != null) {
            for (s in sentries) {
                if (hypot(s.x - sapper.x, s.y - sapper.y) <= 0.11f) {
                    s.hp -= sapper.kind.damage * enrageMult
                }
            }
        }
    }

    private fun updateVisualEffects(dt: Float) {
        slashes.removeAll { s -> s.life -= dt; s.life <= 0f }
        shockwaves.removeAll { sw -> sw.life -= dt; sw.life <= 0f }
        dashGhosts.removeAll { g -> g.life -= dt; g.life <= 0f }
        callouts.removeAll { c -> c.life -= dt; c.y -= 0.028f * dt; c.life <= 0f }
        val sparkIter = sparks.iterator()
        while (sparkIter.hasNext()) {
            val sp = sparkIter.next()
            sp.life -= dt
            sp.x += sp.vx * dt
            sp.y += sp.vy * dt
            if (sp.life <= 0f) sparkIter.remove()
        }
    }

    private fun startWave(wave: Int) {
        currentWave = wave
        waveBannerTimer = 2.3f
        waveEnemiesRemainingToSpawn = 8 + wave * 5 + (wave * wave) / 4 + (sector.difficultyMultiplier * 2).toInt()
        spawnTimer = 0.85f
    }

    private fun spawnWaveEnemy() {
        val isFinalBossSpawn = currentWave == sector.wavesCount && waveEnemiesRemainingToSpawn == 1
        val lane = if (isFinalBossSpawn) ARENA_LANES / 2 else Random.nextInt(ARENA_LANES)
        val roll = Random.nextFloat()
        val kind = when {
            isFinalBossSpawn -> EnemyKind.BOSS
            currentWave >= 8 && roll < 0.13f -> EnemyKind.VOID_LEECH
            currentWave >= 7 && roll < 0.24f -> EnemyKind.ASH_COLOSSUS
            currentWave >= 6 && roll < 0.36f -> EnemyKind.CHRONO_PHANTOM
            currentWave >= 5 && roll < 0.48f -> EnemyKind.SHIELD_BEARER
            currentWave >= 4 && roll < 0.59f -> EnemyKind.NECROMANCER
            currentWave >= 4 && roll < 0.70f -> EnemyKind.STALKER
            currentWave >= 3 && roll < 0.80f -> EnemyKind.SAPPER
            currentWave >= 3 && roll < 0.90f -> EnemyKind.MARKSMAN
            currentWave >= 2 && roll < 0.96f -> EnemyKind.BRUTE
            else -> EnemyKind.WRAITH
        }
        val hpScale = sector.difficultyMultiplier * (1f + (currentWave - 1) * 0.14f)
        val bossMult = if (isFinalBossSpawn) (1f + (sector.wavesCount - 6) * 0.06f).coerceAtLeast(1f) else 1f
        val enrageMult = if (isWardenDead) 1.5f else 1f
        val maxHp = kind.baseHp * hpScale * bossMult * enrageMult
        val shield = when {
            kind == EnemyKind.SHIELD_BEARER -> maxHp * 0.50f
            kind == EnemyKind.ASH_COLOSSUS -> maxHp * 0.35f
            kind == EnemyKind.BOSS && sector.difficultyMultiplier >= 1.7f -> maxHp * 0.30f
            else -> 0f
        }
        val spawnX = 0.96f + Random.nextFloat() * 0.04f
        val spawnY = laneCenterY(lane)
        enemies.add(
            EnemyUnit(
                id = nextEntityId++,
                kind = kind,
                lane = lane,
                x = spawnX,
                y = spawnY,
                hp = maxHp,
                maxHp = maxHp,
                shieldHp = shield,
                maxShieldHp = shield,
                enrageApplied = isWardenDead
            )
        )
        if (isFinalBossSpawn) {
            screenShake = max(screenShake, 0.016f)
            shockwaves.add(ShockwaveEffect(spawnX, spawnY, 0.24f, colorType = 2))
            addCallout("БОСС: ${sector.bossTitleRu.uppercase()}!", 0.56f, 0.32f, colorType = 2)
        }
    }

    private fun damageEnemy(
        enemy: EnemyUnit,
        amount: Float,
        knockback: Float,
        isCrit: Boolean,
        bypassShield: Boolean = false
    ) {
        var remainingDmg = amount
        if (enemy.shieldHp > 0f && !bypassShield) {
            val absorbed = min(enemy.shieldHp, remainingDmg * 0.78f)
            enemy.shieldHp = (enemy.shieldHp - absorbed).coerceAtLeast(0f)
            remainingDmg = (remainingDmg - absorbed * 0.9f).coerceAtLeast(1f)
            spawnSparks(enemy.x - 0.02f, enemy.y, colorType = 1, count = 4)
            if (enemy.shieldHp <= 0f) {
                addCallout("ЩИТ РАЗБИТ!", enemy.x, enemy.y - 0.03f, colorType = 1)
                shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.08f, colorType = 1))
            }
        } else if (enemy.shieldHp > 0f && bypassShield) {
            enemy.shieldHp = (enemy.shieldHp - remainingDmg * 0.6f).coerceAtLeast(0f)
        }

        enemy.hp -= remainingDmg
        enemy.hitFlash = 0.14f
        val knockbackResistance = when (enemy.kind) {
            EnemyKind.BOSS -> 0.12f
            EnemyKind.ASH_COLOSSUS, EnemyKind.BRUTE, EnemyKind.SHIELD_BEARER -> 0.35f
            else -> 0.50f
        }
        val actualKnockback = (knockback * knockbackResistance).coerceAtMost(0.012f)
        enemy.x = (enemy.x + actualKnockback).coerceAtMost(0.95f)
        spawnSparks(enemy.x, enemy.y, colorType = if (isCrit) 1 else 0, count = if (isCrit) 7 else 4)

        val dmgText = if (isCrit) "${remainingDmg.toInt()}!" else "${remainingDmg.toInt()}"
        addCallout(dmgText, enemy.x, enemy.y - 0.025f, colorType = if (isCrit) 1 else 0)

        if (enemy.hp <= 0f) {
            enemies.remove(enemy)
            kills += 1
            if (enemy.kind == EnemyKind.BOSS) {
                bossKilled = true
            }
            if (chronoActive) chronoKills += 1
            comboCount += 1
            comboTimer = 3.2f
            val comboMult = 1f + (comboCount.coerceAtMost(12) * 0.05f)
            val chronoBonus = if (chronoActive) 1.5f else 1f
            score += (enemy.kind.scoreValue * comboMult * chronoBonus).toInt()
            chronoEnergy = (chronoEnergy + 9f).coerceAtMost(chronoMaxEnergy)
            novaCharge = (novaCharge + 10f * (1f + chronoNovaRank * 0.18f)).coerceAtMost(novaMaxCharge)
            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.075f, colorType = if (chronoActive) 1 else 0))

            // Cursed Stone tile bonus essence on kill
            val deathCell = gridCellAt(enemy.x, enemy.y)
            if (deathCell != null && tileModifierAt(deathCell.first, deathCell.second) == TileModifierKind.CURSED_STONE) {
                essence += 4
                addCallout("+4 ПЛИТА", enemy.x, enemy.y - 0.05f, colorType = 0)
            }

            // Sapper killed at range triggers chain explosion on nearby enemies!
            if (enemy.kind == EnemyKind.SAPPER) {
                shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.12f, colorType = 2))
                for (other in enemies.toList()) {
                    if (hypot(other.x - enemy.x, other.y - enemy.y) <= 0.11f) {
                        damageEnemy(other, 42f, knockback = 0.008f, isCrit = false, bypassShield = true)
                    }
                }
            }

            // Power-Up Orb Drops!
            val greedDropBonus = 1f + vitGreedRank * 0.08f
            val powerUpChance = (when (enemy.kind) {
                EnemyKind.BOSS -> 1.0f
                EnemyKind.ASH_COLOSSUS, EnemyKind.NECROMANCER, EnemyKind.SHIELD_BEARER, EnemyKind.CHRONO_PHANTOM, EnemyKind.VOID_LEECH -> 0.28f
                else -> if (enemy.isSummon) 0.04f else 0.09f
            } * greedDropBonus).coerceAtMost(1f)
            if (powerUpDrops.size < 3 && Random.nextFloat() < powerUpChance) {
                val chosenPowerUp = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                powerUpDrops.add(
                    PowerUpDrop(
                        id = nextEntityId++,
                        type = chosenPowerUp,
                        x = enemy.x.coerceIn(0.14f, 0.88f),
                        y = enemy.y.coerceIn(0.10f, 0.88f)
                    )
                )
            }

            // Balanced essence drops by sector difficulty (much leaner on Easy, fair on Hard)
            val dropHeal = playerHp < playerMaxHp * 0.72f && Random.nextFloat() < 0.20f
            if (dropHeal) {
                orbs.add(
                    EssenceOrb(
                        id = nextEntityId++,
                        x = enemy.x,
                        y = enemy.y,
                        amount = 22,
                        healsPlayer = true
                    )
                )
            } else {
                val (dropChance, orbValue) = essenceDropFor(enemy)
                if (Random.nextFloat() < dropChance) {
                    orbs.add(
                        EssenceOrb(
                            id = nextEntityId++,
                            x = enemy.x,
                            y = enemy.y,
                            amount = orbValue,
                            healsPlayer = false
                        )
                    )
                }
            }
        }
    }

    private fun essenceDropFor(enemy: EnemyUnit): Pair<Float, Int> {
        val isEasy = sector.difficultyMultiplier <= 1.05f
        val isMedium = sector.difficultyMultiplier in 1.06f..1.45f
        if (enemy.isSummon) {
            return (if (isEasy) 0.18f else 0.28f) to 4
        }
        return when (enemy.kind) {
            EnemyKind.BOSS -> 1.0f to when {
                isEasy -> 34
                isMedium -> 42
                else -> 50
            }
            EnemyKind.ASH_COLOSSUS -> 1.0f to when {
                isEasy -> 14
                isMedium -> 17
                else -> 20
            }
            EnemyKind.NECROMANCER, EnemyKind.SHIELD_BEARER, EnemyKind.CHRONO_PHANTOM, EnemyKind.VOID_LEECH -> 1.0f to when {
                isEasy -> 11
                isMedium -> 13
                else -> 16
            }
            EnemyKind.BRUTE, EnemyKind.MARKSMAN, EnemyKind.SAPPER -> when {
                isEasy -> 0.72f to 8
                isMedium -> 0.82f to 10
                else -> 0.90f to 12
            }
            EnemyKind.WRAITH, EnemyKind.STALKER -> when {
                isEasy -> 0.44f to 6
                isMedium -> 0.56f to 7
                else -> 0.66f to 8
            }
        }
    }

    private fun damagePlayer(amount: Float) {
        if (isWardenDead) return
        val armorMult = (1f - vitArmorRank * 0.06f).coerceAtLeast(0.55f)
        val reduced = (amount * armorMult).coerceAtLeast(1f)
        playerHp = (playerHp - reduced).coerceAtLeast(0f)
        playerHitFlash = 0.22f
        screenShake = max(screenShake, 0.012f)
        addCallout("-${reduced.toInt()}", playerX, playerY - 0.04f, colorType = 2)
        if (playerHp <= 0f) {
            enterWardenRespawn()
        }
    }

    private fun enterWardenRespawn() {
        playerHp = 0f
        playerRespawnTimer = wardenRespawnDuration
        chronoActive = false
        dashActiveTimer = 0f
        moveInputX = 0f
        moveInputY = 0f
        screenShake = max(screenShake, 0.020f)
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.22f, colorType = 2))
        addCallout("ПАЛ! ВОЗРОЖДЕНИЕ ${wardenRespawnDuration.toInt()}с", 0.45f, 0.36f, colorType = 2)
        for (enemy in enemies) {
            if (!enemy.enrageApplied) {
                enemy.maxHp *= 1.5f
                enemy.hp *= 1.5f
                enemy.enrageApplied = true
            }
        }
    }

    private fun respawnWarden() {
        playerRespawnTimer = 0f
        playerX = 0.22f
        playerY = 0.50f
        playerHp = playerMaxHp
        playerHitFlash = 0.35f
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.25f, colorType = 1))
        addCallout("ХРАНИТЕЛЬ ВОЗРОЖДЁН!", playerX, playerY - 0.05f, colorType = 3)
        for (enemy in enemies) {
            if (enemy.enrageApplied) {
                enemy.maxHp = (enemy.maxHp / 1.5f).coerceAtLeast(1f)
                enemy.hp = (enemy.hp / 1.5f).coerceAtLeast(1f)
                enemy.enrageApplied = false
            }
        }
    }

    private fun damageGate(amount: Float) {
        val armorMult = (1f - vitArmorRank * 0.06f).coerceAtLeast(0.55f)
        gateHp = (gateHp - amount * armorMult).coerceAtLeast(0f)
        screenShake = max(screenShake, 0.014f)
    }

    private fun findNearestEnemy(x: Float, y: Float): EnemyUnit? =
        enemies.minByOrNull { hypot(it.x - x, it.y - y) }

    private fun absAngleDiff(a: Float, b: Float): Float {
        var d = ((a - b) % (2f * PI.toFloat()))
        if (d > PI) d -= 2f * PI.toFloat()
        if (d < -PI) d += 2f * PI.toFloat()
        return kotlin.math.abs(d)
    }

    private fun spawnSparks(x: Float, y: Float, colorType: Int, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 0.08f + Random.nextFloat() * 0.16f
            sparks.add(
                ParticleSpark(
                    x = x,
                    y = y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    colorType = colorType,
                    life = 0.30f,
                    maxLife = 0.30f
                )
            )
        }
    }

    private fun addCallout(text: String, x: Float, y: Float, colorType: Int) {
        if (callouts.size > 16) callouts.removeAt(0)
        callouts.add(FloatingCallout(nextEntityId++, text, x, y, colorType))
    }

    private fun finishRun(victory: Boolean) {
        val baseShards = (kills * 0.55f + currentWave * 7f + (if (victory) 28f else 5f)) * sector.rewardMultiplier
        val greedMult = 1f + vitGreedRank * 0.08f
        finishedSummary = RunSummary(
            victory = victory,
            waveReached = currentWave,
            score = score,
            kills = kills,
            chronoKills = chronoKills,
            sentriesBuilt = sentriesBuilt,
            shardsEarned = (baseShards * greedMult).toInt().coerceAtLeast(6),
            durationSec = elapsedSec.toInt().coerceAtLeast(1),
            bossDefeated = bossKilled,
            locationName = arenaTheme.titleRu
        )
    }
}
