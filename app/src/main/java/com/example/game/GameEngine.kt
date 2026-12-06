package com.example.game

import com.example.audio.SoundEvent
import com.example.data.ALL_DECK_CARDS
import com.example.data.ArenaTheme
import com.example.data.BossArchetype
import com.example.data.CombatAspect
import com.example.data.DEFAULT_WAVES_DECK_IDS
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.ShopItemId
import com.example.data.ShopPersistenceState
import com.example.data.StoryStageMechanic
import com.example.data.TacticalItemType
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
const val GRID_LEFT = 0.19f
const val GRID_RIGHT = 0.78f
const val GRID_TOP = 0.08f
const val GRID_BOTTOM = 0.92f
const val GATE_LINE_X = 0.165f

enum class EnemyKind(
    val titleRu: String,
    val baseHp: Float,
    val speed: Float,
    val damage: Float,
    val scoreValue: Int,
    val radiusNorm: Float,
    val abilitySummaryRu: String = ""
) {
    WRAITH("Пепельный Скиталец", 78f, 0.080f, 14f, 45, 0.024f, "Быстрый пехотинец наступления"),
    SCARAB("Пепельный Скарабей", 44f, 0.146f, 11f, 35, 0.018f, "Мелкий стремительный рой"),
    BRUTE("Железный Страж", 195f, 0.048f, 24f, 95, 0.033f, "Тяжёлый танк ближнего боя"),
    MARKSMAN("Хроно-Стрелок", 90f, 0.056f, 17f, 75, 0.025f, "Обстреливает издали багровыми болтами"),
    STALKER("Теневой Прыгун", 72f, 0.122f, 18f, 65, 0.022f, "Совершает рывки вперёд к Вратам"),
    SAPPER("Взрывной Подрывник", 66f, 0.128f, 38f, 85, 0.024f, "Взрывается при контакте или в толпе"),
    NECROMANCER("Пепельный Призыватель", 118f, 0.044f, 18f, 130, 0.029f, "Призывает Скитальцев и бьёт зарядами"),
    SHIELD_BEARER("Бастионный Щитоносец", 150f, 0.052f, 22f, 120, 0.031f, "Носит передний энергетический щит"),
    CHRONO_PHANTOM("Исказитель Времени", 94f, 0.112f, 20f, 115, 0.025f, "Меняет линии и устойчив к Хроно"),
    ASH_COLOSSUS("Пепельный Колосс", 240f, 0.039f, 28f, 165, 0.036f, "Сейсмический удар вокруг себя"),
    VOID_LEECH("Пожиратель Искры", 80f, 0.110f, 18f, 120, 0.023f, "Высасывает Хроно-энергию при попадании"),
    BERSERKER("Яростный Берсерк", 136f, 0.072f, 25f, 125, 0.028f, "Ускоряется при падении HP ниже 50%"),
    FROST_WEAVER("Морозный Ткач", 122f, 0.050f, 18f, 135, 0.027f, "Замедляет башни ледяными сферами"),
    PLAGUE_CARRIER("Чумной Носитель", 168f, 0.048f, 22f, 140, 0.031f, "Распадается на 2 Скарабеев после смерти"),
    HEALER_ACOLYTE("Жрец Пепла", 104f, 0.045f, 14f, 130, 0.026f, "Лечит раненых союзников импульсом"),
    BOSS("Владыка Рубежа", 780f, 0.036f, 38f, 650, 0.048f, "Уникальный босс сектора")
}

enum class EnemyVariant(
    val titleRu: String,
    val speedMult: Float = 1f,
    val hpMult: Float = 1f
) {
    NORMAL("Обычный"),
    SWIFT("Стремительный", speedMult = 1.28f),
    ARMORED("Панцирный", hpMult = 1.38f),
    VOLATILE("Взрывной"),
    VAMPIRIC("Кровожадный"),
    SPECTRAL("Призрачный")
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
    ESSENCE_BURST("Кладезь", "+30 Эссенции", 0f)
}

enum class TileModifierKind(
    val titleRu: String,
    val hintRu: String
) {
    POWER_RUNE("Руна Мощи", "+22% урона башне"),
    HASTE_CONDUIT("Поток Времени", "+25% темпа башне"),
    CURSED_STONE("Проклятая Плита", "+3 эсс. с врагов, но они быстрее")
}

data class ArenaTileMod(val lane: Int, val col: Int, val kind: TileModifierKind)
data class ArenaDecal(val x: Float, val y: Float, val size: Float, val variant: Int)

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
    var pulseAnim: Float = 0f,
    var freezeTimer: Float = 0f,
    var sunBuffTimer: Float = 0f
)

data class PlacedTrap(
    val id: Int,
    val lane: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    var armTimer: Float = 0.65f,
    val damage: Float = 240f
)

enum class ArenaInteractiveKind(val titleRu: String) {
    CHRONO_CRYSTAL("Хроно-Кристалл"),
    RIFT_BEACON("Маяк Разлома"),
    BLOOD_TOTEM("Кровавый Тотем"),
    REALITY_PYLON("Якорь Реальности"),
    ASH_URN("Тайная Урна"),
    PORTAL_CYAN("Бирюзовый Портал"),
    PORTAL_VIOLET("Астральный Портал")
}

data class ArenaInteractiveObject(
    val id: Int,
    val kind: ArenaInteractiveKind,
    val x: Float,
    val y: Float,
    var pulsePhase: Float = 0f,
    var life: Float = 36f,
    val payloadIndex: Int = 0
)

data class ConveyorCardEntry(
    val uid: Int,
    val cardId: String,
    val isExplosiveBoulder: Boolean = false
)

data class RollingBoulder(
    val id: Int,
    var lane: Int,
    var x: Float,
    var y: Float,
    var vx: Float = 0.44f,
    var vy: Float = 0f,
    val explosive: Boolean = false,
    val damage: Float = 115f,
    var ricochetsLeft: Int = 5,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class EnemyUnit(
    val id: Int,
    val kind: EnemyKind,
    val variant: EnemyVariant = EnemyVariant.NORMAL,
    var lane: Int,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var shieldHp: Float = 0f,
    val maxShieldHp: Float = 0f,
    val isSummon: Boolean = false,
    var attackCooldown: Float = 0.8f,
    var chillTimer: Float = 0f,
    var freezeTimer: Float = 0f,
    var aimTelegraph: Float = 0f,
    var hitFlash: Float = 0f,
    var jumpCooldown: Float = 2.8f,
    var specialCooldown: Float = 3.2f,
    var enrageApplied: Boolean = false,
    val bossArchetype: BossArchetype? = null,
    val splitGeneration: Int = 0,
    var phaseThresholdTriggered: Int = 0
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
    val slowsSentry: Boolean = false,
    val colorType: Int = 0, // 0=amber, 1=frost, 2=ballista, 3=enemy crimson, 4=void, 5=ice enemy
    var life: Float = 2.6f,
    val hitIds: MutableSet<Int> = mutableSetOf(),
    val warpedPortalIds: MutableSet<Int> = mutableSetOf()
)

data class MortarShell(
    val id: Int,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    var x: Float = startX,
    var y: Float = startY,
    var progress: Float = 0f,
    val duration: Float = 0.85f,
    val damage: Float,
    val splashRadius: Float
)

data class BossMeteorStrike(
    val id: Int,
    val x: Float,
    val y: Float,
    var timer: Float = 1.65f,
    val maxTimer: Float = 1.65f,
    val radius: Float = 0.13f,
    val damage: Float = 52f
)

data class LightningBoltEffect(
    val points: List<Pair<Float, Float>>,
    var life: Float = 0.24f,
    val maxLife: Float = 0.24f
)

data class EssenceOrb(
    val id: Int,
    var x: Float,
    var y: Float,
    val amount: Int,
    val healsPlayer: Boolean = false,
    var life: Float = 15f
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
    val colorType: Int, // 0=amber, 1=cyan, 2=crimson, 3=violet, 4=jade heal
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
    val colorType: Int,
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
    val locationName: String = "",
    val storyStageNumber: Int = 0,
    val stageObjectiveCompleted: Boolean = false
)

class GameSimulation(
    val sector: SectorConfig,
    val profile: WardenProfile,
    val sentrySkin: SentrySkin = SentrySkin.RUNIC,
    val skillRanks: Map<String, Int> = emptyMap(),
    val deckCardIds: List<String> = DEFAULT_WAVES_DECK_IDS,
    val shopState: ShopPersistenceState = ShopPersistenceState(),
    val activeSupplies: List<ShopItemId> = emptyList(),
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

    private val hasEssenceVial = "I:${TacticalItemType.ESSENCE_VIAL.name}" in deckCardIds
    private val hasHarvesterInDeck = "S:${SentryType.HARVESTER.name}" in deckCardIds

    // Shop Artifacts & Single-Run Supplies
    private val emberArtifactRank = shopState.rankOf(ShopItemId.EMBER_CORE)
    private val bastionArtifactRank = shopState.rankOf(ShopItemId.BASTION_HEART)
    private val alchemistArtifactRank = shopState.rankOf(ShopItemId.ALCHEMIST_POUCH)
    private val chronoGlassRank = shopState.rankOf(ShopItemId.CHRONO_GLASS)
    private val hasBattleRation = ShopItemId.BATTLE_RATION in activeSupplies
    private val hasAegisSigil = ShopItemId.AEGIS_SIGIL in activeSupplies
    private val shopDamageMult = 1f + emberArtifactRank * 0.10f
    private val shopAttackHasteMult = if (hasBattleRation) 1.10f else 1f

    private var nextEntityId = 1
    private var hitSoundEmittedThisFrame = false
    val pendingSounds = mutableListOf<SoundEvent>()

    private fun emitSound(event: SoundEvent) {
        if (event == SoundEvent.HIT) {
            if (hitSoundEmittedThisFrame) return
            hitSoundEmittedThisFrame = true
        }
        if (pendingSounds.size < 24) {
            pendingSounds.add(event)
        }
    }

    fun drainSounds(): List<SoundEvent> {
        if (pendingSounds.isEmpty()) return emptyList()
        val copy = pendingSounds.toList()
        pendingSounds.clear()
        return copy
    }

    // Procedural Arena Location & Tactical Tile Modifiers
    private val layoutRng = Random(layoutSeed)
    val arenaTheme: ArenaTheme = sector.preferredTheme ?: ArenaTheme.entries[layoutRng.nextInt(ArenaTheme.entries.size)]
    val tileModifiers: List<ArenaTileMod> = generateTileModifiers(layoutRng)
    val arenaDecals: List<ArenaDecal> = generateArenaDecals(layoutRng)

    // Warden state
    var playerX = 0.28f
    var playerY = 0.50f
    var facingAngle = 0f
    var playerMaxHp = 120f + (vitalityTier - 1) * 18f + vitGateRank * 20f + (if (hasAegisSigil) 35f else 0f)
    var playerHp = playerMaxHp
    var dashCooldown = 0f
    val dashMaxCooldown = 1.65f * (1f - chronoDashRank * 0.10f).coerceAtLeast(0.55f)
    var dashActiveTimer = 0f
    var dashVx = 0f
    var dashVy = 0f
    var attackCooldown = 0f
    var playerHitFlash = 0f
    var playerRespawnTimer = 0f
    private var spawnInvulnTimer = 0f
    val wardenRespawnDuration: Float = (15f - vitRespawnRank * 1.5f).coerceAtLeast(9f)
    val isWardenDead: Boolean get() = playerRespawnTimer > 0f

    // Enlarged Essence & Power-Up Collection Radii (+ optional Essence Vial artifact)
    private val vialRadiusBonus = if (hasEssenceVial) 1.15f else 1f
    val orbMagnetRadius: Float = 0.30f * (1f + wardMagnetRank * 0.22f) * vialRadiusBonus
    val orbPickupRadius: Float = 0.075f * (1f + wardMagnetRank * 0.16f) * vialRadiusBonus
    val orbPullSpeed: Float = 0.82f * (1f + wardMagnetRank * 0.18f) * vialRadiusBonus

    // Buff & Item Timers
    var rapidFireTimer = 0f
    var powerSurgeTimer = 0f
    var chronoSurgeTimer = 0f
    var warHornTimer = 0f
    private var passiveSkyEssenceTimer = 2.5f
    val itemCooldowns = mutableMapOf<TacticalItemType, Float>()

    // Chrono-Shift
    val chronoMaxEnergy = (100f + chronoPoolRank * 15f) * (1f + chronoGlassRank * 0.14f)
    var chronoEnergy = (65f + chronoPoolRank * 10f).coerceAtMost(chronoMaxEnergy)
    var chronoActive = false

    // Soul Nova
    var novaCharge = 35f
    val novaMaxCharge = 100f

    // Gate & Economy
    var gateMaxHp = 220f + (vitalityTier - 1) * 32f + vitGateRank * 45f + bastionArtifactRank * 35f + (if (hasAegisSigil) 100f else 0f)
    var gateHp = gateMaxHp
    var essence = 100 + (wardTier - 1) * 10 + coreRank * 10 + wardStartRank * 18 +
        (if (aspect == CombatAspect.OBELISK) 35 else 0) +
        (if (hasEssenceVial) 30 else 0) +
        alchemistArtifactRank * 20 +
        (if (hasBattleRation) 50 else 0)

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
    private var splitterFirstTwinDone = false
    private var bossSpawnedThisRun = false

    // Visual juice & Controls
    var screenShake = 0f
    var autoFireEnabled = true
    var speedMultiplier: Int = 1
        set(value) {
            field = value.coerceIn(1, 5)
        }
    var doubleSpeedEnabled: Boolean
        get() = speedMultiplier >= 2
        set(value) {
            speedMultiplier = if (value) 2 else 1
        }
    val maxSentryLevel = 3
    val sentryCooldowns = mutableMapOf<SentryType, Float>()

    // Input vector
    var moveInputX = 0f
    var moveInputY = 0f

    // Active entities
    val sentries = mutableListOf<PlacedSentry>()
    val traps = mutableListOf<PlacedTrap>()
    val enemies = mutableListOf<EnemyUnit>()
    val projectiles = mutableListOf<Projectile>()
    val mortarShells = mutableListOf<MortarShell>()
    val meteorStrikes = mutableListOf<BossMeteorStrike>()
    val lightningBolts = mutableListOf<LightningBoltEffect>()
    val orbs = mutableListOf<EssenceOrb>()
    val powerUpDrops = mutableListOf<PowerUpDrop>()
    val slashes = mutableListOf<SlashArcEffect>()
    val shockwaves = mutableListOf<ShockwaveEffect>()
    val dashGhosts = mutableListOf<DashGhost>()
    val sparks = mutableListOf<ParticleSpark>()
    val callouts = mutableListOf<FloatingCallout>()
    val conveyorQueue = mutableListOf<ConveyorCardEntry>()
    val rollingBoulders = mutableListOf<RollingBoulder>()

    // Selective Story Stage Mechanics & Interactive Objectives
    val stageMechanic: StoryStageMechanic = sector.stageMechanic
    val usesConveyorBelt: Boolean
        get() = stageMechanic == StoryStageMechanic.CONVEYOR_BELT ||
            stageMechanic == StoryStageMechanic.RUNE_BOWLING
    val fogEnabled: Boolean
        get() = stageMechanic == StoryStageMechanic.ECLIPSE_FOG
    val interactiveObjects = mutableListOf<ArenaInteractiveObject>()
    var stageObjectiveProgress = 0
    val stageObjectiveTarget: Int = when (stageMechanic) {
        StoryStageMechanic.BUILD_HARVESTERS -> 2
        StoryStageMechanic.VASEBREAKER_PUZZLE -> 12
        StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS -> 8
        StoryStageMechanic.CONVEYOR_BELT -> sector.wavesCount
        StoryStageMechanic.SEAL_BEACONS -> 3
        StoryStageMechanic.RUNE_BOWLING -> sector.wavesCount
        StoryStageMechanic.DESTROY_BLOOD_TOTEMS -> 2
        StoryStageMechanic.ECLIPSE_FOG -> sector.wavesCount
        StoryStageMechanic.ASH_STORM_SURVIVE_GATE -> 1
        StoryStageMechanic.PORTAL_COMBAT -> sector.wavesCount
        StoryStageMechanic.ACTIVATE_REALITY_PYLONS -> 3
        StoryStageMechanic.NONE -> 0
    }
    var stageObjectiveCompleted = false
    private var mechanicSpawnTimer = 2.5f
    private var ashStormEmberTimer = 4.2f
    private var conveyorDeliveryTimer = 1.6f
    private var builtHarvestersCount = 0
    private var totalInteractiveSpawned = 0

    var finishedSummary: RunSummary? = null
        private set

    fun toggleSpeed1or2() {
        speedMultiplier = if (speedMultiplier == 1) 2 else 1
    }

    fun selectSpeedMultiplier(mult: Int) {
        speedMultiplier = mult.coerceIn(1, 5)
    }

    fun sentryCooldownRemaining(type: SentryType): Float = sentryCooldowns[type] ?: 0f

    fun isPointVisibleInFog(x: Float, y: Float): Boolean {
        if (!fogEnabled) return true
        if (x <= GRID_LEFT + 0.14f) return true
        if (!isWardenDead && hypot(playerX - x, playerY - y) <= 0.25f) return true
        return sentries.any { s ->
            val revealRadius = if (s.type == SentryType.SUN_ALTAR) 0.27f else 0.15f
            hypot(s.x - x, s.y - y) <= revealRadius
        }
    }

    init {
        startWave(1)
        initStageMechanic()
    }

    private fun initStageMechanic() {
        when (stageMechanic) {
            StoryStageMechanic.VASEBREAKER_PUZZLE -> {
                val cells = mutableListOf<Pair<Int, Int>>()
                for (lane in 0 until ARENA_LANES) {
                    for (col in 1 until ARENA_COLS) {
                        cells.add(lane to col)
                    }
                }
                cells.shuffle(layoutRng)
                val payloads = (0 until 12).shuffled(layoutRng)
                cells.take(12).forEachIndexed { idx, (lane, col) ->
                    spawnInteractive(
                        kind = ArenaInteractiveKind.ASH_URN,
                        preferredLane = lane,
                        preferredCol = col,
                        payloadIndex = payloads[idx]
                    )
                }
            }
            StoryStageMechanic.CONVEYOR_BELT -> {
                pushRandomConveyorCard()
                pushRandomConveyorCard()
            }
            StoryStageMechanic.RUNE_BOWLING -> {
                pushRandomBoulderCard()
                pushRandomBoulderCard()
            }
            StoryStageMechanic.PORTAL_COMBAT -> {
                spawnInteractive(ArenaInteractiveKind.PORTAL_CYAN, preferredLane = 0, preferredCol = 3)
                spawnInteractive(ArenaInteractiveKind.PORTAL_CYAN, preferredLane = 3, preferredCol = 2)
                spawnInteractive(ArenaInteractiveKind.PORTAL_VIOLET, preferredLane = 1, preferredCol = 4)
                spawnInteractive(ArenaInteractiveKind.PORTAL_VIOLET, preferredLane = 4, preferredCol = 1)
            }
            StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS -> {
                spawnInteractive(ArenaInteractiveKind.CHRONO_CRYSTAL)
            }
            StoryStageMechanic.SEAL_BEACONS -> {
                spawnInteractive(ArenaInteractiveKind.RIFT_BEACON)
            }
            StoryStageMechanic.DESTROY_BLOOD_TOTEMS -> {
                spawnInteractive(ArenaInteractiveKind.BLOOD_TOTEM, preferredCol = 3, preferredLane = 1)
                spawnInteractive(ArenaInteractiveKind.BLOOD_TOTEM, preferredCol = 4, preferredLane = 3)
            }
            StoryStageMechanic.ASH_STORM_SURVIVE_GATE -> {
                stageObjectiveProgress = 1
                stageObjectiveCompleted = true
            }
            StoryStageMechanic.ACTIVATE_REALITY_PYLONS -> {
                spawnInteractive(ArenaInteractiveKind.REALITY_PYLON, preferredCol = 2, preferredLane = 2)
            }
            StoryStageMechanic.NONE, StoryStageMechanic.BUILD_HARVESTERS, StoryStageMechanic.ECLIPSE_FOG -> Unit
        }
    }

    private fun pushRandomConveyorCard() {
        if (conveyorQueue.size >= 6) return
        val sentryPool = listOf(
            SentryType.FROST_OBELISK,
            SentryType.EMBER_BALLISTA,
            SentryType.BASTION_WALL,
            SentryType.LIGHTNING_SPIRE,
            SentryType.VOID_MONOLITH,
            SentryType.ASH_MORTAR,
            SentryType.SUN_ALTAR
        )
        val roll = layoutRng.nextFloat()
        val cardId = when {
            roll < 0.78f -> "S:${sentryPool[layoutRng.nextInt(sentryPool.size)].name}"
            roll < 0.90f -> "I:${TacticalItemType.ASH_MINE.name}"
            else -> "I:${TacticalItemType.METEOR_SCROLL.name}"
        }
        conveyorQueue.add(ConveyorCardEntry(uid = nextEntityId++, cardId = cardId, isExplosiveBoulder = false))
    }

    private fun pushRandomBoulderCard() {
        if (conveyorQueue.size >= 6) return
        val explosive = layoutRng.nextFloat() < 0.28f
        conveyorQueue.add(
            ConveyorCardEntry(
                uid = nextEntityId++,
                cardId = "S:${SentryType.BASTION_WALL.name}",
                isExplosiveBoulder = explosive
            )
        )
    }

    fun tryUseConveyorEntry(uid: Int, lane: Int, col: Int): Boolean {
        val idx = conveyorQueue.indexOfFirst { it.uid == uid }
        if (idx < 0) return false
        val entry = conveyorQueue[idx]

        if (stageMechanic == StoryStageMechanic.RUNE_BOWLING) {
            val launchCol = col.coerceIn(0, 1)
            val bx = colCenterX(launchCol)
            val by = laneCenterY(lane)
            rollingBoulders.add(
                RollingBoulder(
                    id = nextEntityId++,
                    lane = lane,
                    x = bx,
                    y = by,
                    vx = if (entry.isExplosiveBoulder) 0.42f else 0.48f,
                    vy = 0f,
                    explosive = entry.isExplosiveBoulder,
                    damage = if (entry.isExplosiveBoulder) 250f else 125f
                )
            )
            conveyorQueue.removeAt(idx)
            addShockwave(bx, by, 0.08f, colorType = if (entry.isExplosiveBoulder) 2 else 0)
            emitSound(SoundEvent.PLACE_SENTRY)
            return true
        }

        if (entry.cardId.startsWith("S:")) {
            val type = SentryType.entries.firstOrNull { it.name == entry.cardId.removePrefix("S:") } ?: return false
            if (sentryAt(lane, col) != null) {
                addCallout("Клетка занята", colCenterX(col), laneCenterY(lane), colorType = 2)
                return false
            }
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
            conveyorQueue.removeAt(idx)
            addShockwave(sx, sy, 0.085f, colorType = 0)
            addCallout(type.shortTitleRu, sx, sy - 0.035f, colorType = 0)
            emitSound(SoundEvent.PLACE_SENTRY)
            return true
        } else if (entry.cardId.startsWith("I:")) {
            val itemType = TacticalItemType.entries.firstOrNull { it.name == entry.cardId.removePrefix("I:") } ?: return false
            val savedEssence = essence
            val savedCd = itemCooldowns[itemType] ?: 0f
            itemCooldowns.remove(itemType)
            essence = savedEssence + itemType.essenceCost
            val ok = tryUseTacticalItem(itemType, lane, col)
            if (ok) {
                essence = savedEssence
                itemCooldowns.remove(itemType)
                conveyorQueue.removeAt(idx)
            } else {
                essence = savedEssence
                if (savedCd > 0f) itemCooldowns[itemType] = savedCd
            }
            return ok
        }
        return false
    }

    private fun spawnInteractive(
        kind: ArenaInteractiveKind,
        preferredLane: Int? = null,
        preferredCol: Int? = null,
        payloadIndex: Int = 0
    ) {
        val lane = preferredLane ?: layoutRng.nextInt(ARENA_LANES)
        val col = preferredCol ?: (1 + layoutRng.nextInt((ARENA_COLS - 1).coerceAtLeast(1)))
        val ix = colCenterX(col)
        val iy = laneCenterY(lane)
        totalInteractiveSpawned++
        interactiveObjects.add(
            ArenaInteractiveObject(
                id = nextEntityId++,
                kind = kind,
                x = ix,
                y = iy,
                life = if (kind == ArenaInteractiveKind.CHRONO_CRYSTAL) 24f else 999f,
                payloadIndex = payloadIndex
            )
        )
        addShockwave(ix, iy, 0.09f, colorType = if (kind == ArenaInteractiveKind.BLOOD_TOTEM) 2 else 1)
    }

    fun stageObjectiveStatusRu(): String? = when (stageMechanic) {
        StoryStageMechanic.NONE -> null
        StoryStageMechanic.BUILD_HARVESTERS -> "Жнецы: $stageObjectiveProgress/$stageObjectiveTarget"
        StoryStageMechanic.VASEBREAKER_PUZZLE -> "Урны: $stageObjectiveProgress/$stageObjectiveTarget"
        StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS -> "Хроно-убийства: $stageObjectiveProgress/$stageObjectiveTarget"
        StoryStageMechanic.CONVEYOR_BELT -> "Конвейер • Волна $currentWave/${sector.wavesCount}"
        StoryStageMechanic.SEAL_BEACONS -> "Маяки: $stageObjectiveProgress/$stageObjectiveTarget"
        StoryStageMechanic.RUNE_BOWLING -> "Таран • Волна $currentWave/${sector.wavesCount}"
        StoryStageMechanic.DESTROY_BLOOD_TOTEMS -> "Тотемы: $stageObjectiveProgress/$stageObjectiveTarget"
        StoryStageMechanic.ECLIPSE_FOG -> "Мгла • Волна $currentWave/${sector.wavesCount}"
        StoryStageMechanic.ASH_STORM_SURVIVE_GATE -> {
            val pct = ((gateHp / gateMaxHp) * 100f).toInt().coerceIn(0, 100)
            "Врата: $pct% (цель ≥60%)"
        }
        StoryStageMechanic.PORTAL_COMBAT -> "Порталы • Волна $currentWave/${sector.wavesCount}"
        StoryStageMechanic.ACTIVATE_REALITY_PYLONS -> "Якоря: $stageObjectiveProgress/$stageObjectiveTarget"
    }

    private fun completeStageObjective(rewardText: String) {
        if (stageObjectiveCompleted) return
        stageObjectiveCompleted = true
        emitSound(SoundEvent.OBJECTIVE_COMPLETE)
        addCallout(rewardText, 0.50f, 0.28f, colorType = 3)
    }

    fun tryInteractAt(normX: Float, normY: Float): Boolean {
        val obj = interactiveObjects.firstOrNull {
            it.kind != ArenaInteractiveKind.PORTAL_CYAN &&
                it.kind != ArenaInteractiveKind.PORTAL_VIOLET &&
                hypot(it.x - normX, it.y - normY) <= 0.075f
        } ?: return false
        activateInteractiveObject(obj)
        interactiveObjects.remove(obj)
        return true
    }

    private fun activateInteractiveObject(obj: ArenaInteractiveObject) {
        when (obj.kind) {
            ArenaInteractiveKind.ASH_URN -> {
                stageObjectiveProgress = (stageObjectiveProgress + 1).coerceAtMost(stageObjectiveTarget)
                val cell = gridCellAt(obj.x, obj.y) ?: (2 to 2)
                val (lane, col) = cell
                when (obj.payloadIndex) {
                    0, 1, 2, 3, 4 -> {
                        val types = listOf(
                            SentryType.FROST_OBELISK,
                            SentryType.HARVESTER,
                            SentryType.EMBER_BALLISTA,
                            SentryType.BASTION_WALL,
                            SentryType.LIGHTNING_SPIRE
                        )
                        val type = types[obj.payloadIndex]
                        if (sentryAt(lane, col) == null) {
                            val hpBonus = 1f + (wardTier - 1) * 0.12f + wardBlueprintRank * 0.12f
                            sentries.add(
                                PlacedSentry(
                                    id = nextEntityId++,
                                    type = type,
                                    lane = lane,
                                    col = col,
                                    x = obj.x,
                                    y = obj.y,
                                    hp = type.maxHp * hpBonus,
                                    maxHp = type.maxHp * hpBonus
                                )
                            )
                            sentriesBuilt += 1
                            addCallout("${type.shortTitleRu}!", obj.x, obj.y - 0.03f, colorType = 3)
                        } else {
                            essence += 30
                            addCallout("+30 ЭСС.", obj.x, obj.y - 0.03f, colorType = 0)
                        }
                        addShockwave(obj.x, obj.y, 0.14f, colorType = 4)
                        emitSound(SoundEvent.PLACE_SENTRY)
                    }
                    5, 6, 7 -> {
                        val bonus = 35
                        essence += bonus
                        chronoEnergy = (chronoEnergy + 20f).coerceAtMost(chronoMaxEnergy)
                        addShockwave(obj.x, obj.y, 0.14f, colorType = 1)
                        addCallout("+$bonus ЭСС.!", obj.x, obj.y - 0.03f, colorType = 1)
                        emitSound(SoundEvent.ORB)
                    }
                    else -> {
                        val kind = when (obj.payloadIndex) {
                            8 -> EnemyKind.WRAITH
                            9 -> EnemyKind.BRUTE
                            10 -> EnemyKind.SCARAB
                            else -> EnemyKind.STALKER
                        }
                        val hpScale = sector.difficultyMultiplier * (1f + (currentWave - 1) * 0.14f)
                        val hp = kind.baseHp * hpScale
                        enemies.add(
                            EnemyUnit(
                                id = nextEntityId++,
                                kind = kind,
                                variant = if (obj.payloadIndex == 11) EnemyVariant.SWIFT else EnemyVariant.NORMAL,
                                lane = lane,
                                x = obj.x,
                                y = obj.y,
                                hp = hp,
                                maxHp = hp,
                                enrageApplied = isWardenDead
                            )
                        )
                        addShockwave(obj.x, obj.y, 0.14f, colorType = 2)
                        addCallout("ЗАСАДА!", obj.x, obj.y - 0.03f, colorType = 2)
                        emitSound(SoundEvent.EXPLOSION)
                    }
                }
                if (stageObjectiveProgress >= stageObjectiveTarget) {
                    essence += 55
                    completeStageObjective("ВСЕ УРНЫ ОТКРЫТЫ! +55 ЭСС.")
                }
            }
            ArenaInteractiveKind.PORTAL_CYAN, ArenaInteractiveKind.PORTAL_VIOLET -> Unit
            ArenaInteractiveKind.CHRONO_CRYSTAL -> {
                chronoEnergy = (chronoEnergy + 30f).coerceAtMost(chronoMaxEnergy)
                addShockwave(obj.x, obj.y, 0.24f, colorType = 1)
                for (enemy in enemies.toList()) {
                    if (hypot(enemy.x - obj.x, enemy.y - obj.y) <= 0.25f) {
                        enemy.freezeTimer = max(enemy.freezeTimer, 2.2f)
                        enemy.chillTimer = max(enemy.chillTimer, 4.0f)
                    }
                }
                addCallout("+30 ХРОНО • ЛЁД!", obj.x, obj.y - 0.03f, colorType = 1)
                emitSound(SoundEvent.CHRONO_ON)
            }
            ArenaInteractiveKind.RIFT_BEACON -> {
                stageObjectiveProgress = (stageObjectiveProgress + 1).coerceAtMost(stageObjectiveTarget)
                essence += 25
                novaCharge = (novaCharge + 28f).coerceAtMost(novaMaxCharge)
                addShockwave(obj.x, obj.y, 0.22f, colorType = 3)
                for (enemy in enemies.toList()) {
                    if (hypot(enemy.x - obj.x, enemy.y - obj.y) <= 0.24f) {
                        damageEnemy(enemy, 75f, knockback = 0.010f, isCrit = true, bypassShield = true)
                    }
                }
                addCallout("МАЯК $stageObjectiveProgress/$stageObjectiveTarget (+25)", obj.x, obj.y - 0.03f, colorType = 1)
                emitSound(SoundEvent.STORY_EVENT)
                if (stageObjectiveProgress >= stageObjectiveTarget) {
                    essence += 55
                    novaCharge = novaMaxCharge
                    completeStageObjective("МАЯКИ ЗАПЕЧАТАНЫ! +55 ЭСС.")
                }
            }
            ArenaInteractiveKind.BLOOD_TOTEM -> {
                stageObjectiveProgress = (stageObjectiveProgress + 1).coerceAtMost(stageObjectiveTarget)
                essence += 30
                addShockwave(obj.x, obj.y, 0.20f, colorType = 2)
                spawnSparks(obj.x, obj.y, colorType = 2, count = 10)
                addCallout("ТОТЕМ СЛОМАН $stageObjectiveProgress/$stageObjectiveTarget", obj.x, obj.y - 0.03f, colorType = 0)
                emitSound(SoundEvent.EXPLOSION)
                if (stageObjectiveProgress >= stageObjectiveTarget) {
                    essence += 45
                    gateHp = (gateHp + 40f).coerceAtMost(gateMaxHp)
                    completeStageObjective("ЯРОСТЬ СНЯТА! +45 ЭСС.")
                }
            }
            ArenaInteractiveKind.REALITY_PYLON -> {
                stageObjectiveProgress = (stageObjectiveProgress + 1).coerceAtMost(stageObjectiveTarget)
                chronoEnergy = (chronoEnergy + 35f).coerceAtMost(chronoMaxEnergy)
                addShockwave(obj.x, obj.y, 0.26f, colorType = 0)
                for (boss in activeBosses()) {
                    boss.shieldHp = (boss.shieldHp * 0.35f).coerceAtLeast(0f)
                    damageEnemy(boss, 140f, knockback = 0.004f, isCrit = true, bypassShield = true)
                }
                addCallout("ЯКОРЬ $stageObjectiveProgress/$stageObjectiveTarget!", obj.x, obj.y - 0.04f, colorType = 0)
                emitSound(SoundEvent.STORY_EVENT)
                if (stageObjectiveProgress >= stageObjectiveTarget) {
                    for (boss in activeBosses()) {
                        boss.shieldHp = 0f
                        damageEnemy(boss, 240f, knockback = 0.005f, isCrit = true, bypassShield = true)
                    }
                    completeStageObjective("БАРЬЕР АБСОЛЮТА РАЗБИТ!")
                }
            }
        }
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

    private fun generateArenaDecals(rng: Random): List<ArenaDecal> =
        List(14) {
            ArenaDecal(
                x = 0.04f + rng.nextFloat() * 0.92f,
                y = 0.06f + rng.nextFloat() * 0.88f,
                size = 0.012f + rng.nextFloat() * 0.025f,
                variant = rng.nextInt(3)
            )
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

    fun activeBosses(): List<EnemyUnit> =
        enemies.filter { it.kind == EnemyKind.BOSS }

    fun activeBoss(): EnemyUnit? = activeBosses().firstOrNull()

    fun totalBossHp(): Pair<Float, Float> {
        val list = activeBosses()
        if (list.isEmpty()) return 0f to 1f
        return list.sumOf { it.hp.toDouble() }.toFloat() to list.sumOf { it.maxHp.toDouble() }.toFloat().coerceAtLeast(1f)
    }

    fun itemCooldownRemaining(type: TacticalItemType): Float = itemCooldowns[type] ?: 0f

    private fun roundUp10(raw: Int): Int = ((raw + 9) / 10) * 10

    fun sentryUpgradeCost(sentry: PlacedSentry): Int? {
        val discount = (1f - wardKeystoneRank * 0.10f).coerceAtLeast(0.65f)
        return when (sentry.level) {
            1 -> roundUp10((sentry.type.essenceCost * 0.80f * discount).toInt()).coerceAtLeast(30)
            2 -> roundUp10((sentry.type.essenceCost * 1.25f * discount).toInt()).coerceAtLeast(50)
            else -> null
        }
    }

    fun sentrySellRefund(sentry: PlacedSentry): Int {
        val discount = (1f - wardKeystoneRank * 0.10f).coerceAtLeast(0.65f)
        var total = sentry.type.essenceCost
        if (sentry.level >= 2) total += roundUp10((sentry.type.essenceCost * 0.80f * discount).toInt()).coerceAtLeast(30)
        if (sentry.level >= 3) total += roundUp10((sentry.type.essenceCost * 1.25f * discount).toInt()).coerceAtLeast(50)
        return (((total * 0.6f).toInt() + 2) / 5) * 5
    }

    fun sentryUpgradePreview(sentry: PlacedSentry): String = when (sentry.type) {
        SentryType.HARVESTER -> if (sentry.level == 1) "+40% эссенции • быстрее сбор" else "+40% эссенции • макс. прочность"
        SentryType.FROST_OBELISK -> if (sentry.level == 1) "+38% урон • быстрее выстрел" else "Двойной залп холода • +38% урон"
        SentryType.BASTION_WALL -> if (sentry.level == 1) "+42% брони • шипы x1.4" else "Полное лечение • шипы x1.8"
        SentryType.EMBER_BALLISTA -> if (sentry.level == 1) "+38% урон • выше темп" else "Парный огненный залп • +38% урон"
        SentryType.LIGHTNING_SPIRE -> if (sentry.level == 1) "+38% урон • 4 цели" else "5 целей молнией • +38% урон"
        SentryType.VOID_MONOLITH -> if (sentry.level == 1) "+38% урон • шире волна" else "Замедление • бронебойный импульс"
        SentryType.SUN_ALTAR -> if (sentry.level == 1) "Сильнее лечение башен" else "+45% ускорение соседей"
        SentryType.ASH_MORTAR -> if (sentry.level == 1) "+38% урон • шире взрыв" else "Ускоренный обстрел • +38% урон"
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
        emitSound(SoundEvent.UPGRADE_SENTRY)
        return true
    }

    fun reclaimSentryById(sentryId: Int): Boolean {
        val existing = sentryById(sentryId) ?: return false
        sentries.remove(existing)
        val refund = sentrySellRefund(existing)
        essence += refund
        addCallout("+$refund эссенции", existing.x, existing.y, colorType = 1)
        shockwaves.add(ShockwaveEffect(existing.x, existing.y, 0.07f, colorType = 1))
        emitSound(SoundEvent.RECLAIM)
        return true
    }

    fun tryUseTacticalItem(type: TacticalItemType, lane: Int? = null, col: Int? = null): Boolean {
        if (type.isPassive) return false
        if ((itemCooldowns[type] ?: 0f) > 0f) return false
        if (essence < type.essenceCost) {
            addCallout("Мало эссенции!", playerX, playerY - 0.04f, colorType = 2)
            return false
        }
        val wardMult = 1f + (wardTier - 1) * 0.14f + wardBlueprintRank * 0.12f + coreRank * 0.08f
        return when (type) {
            TacticalItemType.ASH_MINE -> {
                if (lane == null || col == null) return false
                if (traps.any { it.lane == lane && it.col == col }) return false
                essence -= type.essenceCost
                itemCooldowns[type] = type.cooldownSec
                val tx = colCenterX(col)
                val ty = laneCenterY(lane)
                traps.add(PlacedTrap(nextEntityId++, lane, col, tx, ty, damage = 240f * wardMult))
                addCallout("МИНА!", tx, ty - 0.03f, colorType = 0)
                emitSound(SoundEvent.PLACE_SENTRY)
                true
            }
            TacticalItemType.CHRONO_TRAP -> {
                if (lane == null) return false
                essence -= type.essenceCost
                itemCooldowns[type] = type.cooldownSec
                val ly = laneCenterY(lane)
                shockwaves.add(ShockwaveEffect(0.50f, ly, 0.30f, colorType = 1))
                for (enemy in enemies.toList()) {
                    if (enemy.lane == lane || kotlin.math.abs(enemy.y - ly) <= 0.10f) {
                        enemy.freezeTimer = max(enemy.freezeTimer, 2.4f)
                        enemy.chillTimer = max(enemy.chillTimer, 4.5f)
                    }
                }
                addCallout("ХРОНО-КАПКАН!", 0.48f, ly - 0.04f, colorType = 1)
                emitSound(SoundEvent.CHRONO_ON)
                true
            }
            TacticalItemType.METEOR_SCROLL -> {
                if (lane == null || col == null) return false
                essence -= type.essenceCost
                itemCooldowns[type] = type.cooldownSec
                val mx = colCenterX(col)
                val my = laneCenterY(lane)
                val dmg = 310f * wardMult
                shockwaves.add(ShockwaveEffect(mx, my, 0.19f, colorType = 2))
                shockwaves.add(ShockwaveEffect(mx, my, 0.12f, colorType = 0))
                spawnSparks(mx, my, colorType = 2, count = 16)
                screenShake = max(screenShake, 0.016f)
                for (enemy in enemies.toList()) {
                    if (hypot(enemy.x - mx, enemy.y - my) <= 0.19f) {
                        enemy.chillTimer = max(enemy.chillTimer, 2.5f)
                        damageEnemy(enemy, dmg, knockback = 0.015f, isCrit = true, bypassShield = true)
                    }
                }
                addCallout("МЕТЕОР!", mx, my - 0.05f, colorType = 2)
                emitSound(SoundEvent.EXPLOSION)
                true
            }
            TacticalItemType.GATE_REPAIR_SEAL -> {
                essence -= type.essenceCost
                itemCooldowns[type] = type.cooldownSec
                gateHp = (gateHp + 85f).coerceAtMost(gateMaxHp)
                for (s in sentries) {
                    s.hp = (s.hp + s.maxHp * 0.45f).coerceAtMost(s.maxHp)
                }
                shockwaves.add(ShockwaveEffect(GATE_LINE_X + 0.04f, 0.50f, 0.22f, colorType = 4))
                addCallout("ПОЧИНКА +85", GATE_LINE_X + 0.12f, 0.42f, colorType = 3)
                emitSound(SoundEvent.UPGRADE_SENTRY)
                true
            }
            TacticalItemType.WAR_HORN -> {
                essence -= type.essenceCost
                itemCooldowns[type] = type.cooldownSec
                warHornTimer = max(warHornTimer, 7f)
                rapidFireTimer = max(rapidFireTimer, 5f)
                shockwaves.add(ShockwaveEffect(playerX, playerY, 0.24f, colorType = 0))
                addCallout("БОЕВОЙ ГОРН!", playerX, playerY - 0.05f, colorType = 0)
                emitSound(SoundEvent.POWER_UP)
                true
            }
            TacticalItemType.ESSENCE_VIAL -> false
        }
    }

    fun toggleChrono(): Boolean {
        if (isWardenDead) return false
        if (chronoActive) {
            chronoActive = false
            emitSound(SoundEvent.CHRONO_OFF)
            return false
        }
        if (chronoEnergy >= 22f) {
            chronoActive = true
            shockwaves.add(ShockwaveEffect(playerX, playerY, 0.24f, colorType = 1))
            if (chronoKeystoneRank > 0) {
                emitChronoKeystonePulse()
            }
            addCallout("ХРОНО-СДВИГ!", playerX, playerY - 0.05f, colorType = 1)
            emitSound(SoundEvent.CHRONO_ON)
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
        emitSound(SoundEvent.DASH)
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
        emitSound(SoundEvent.NOVA)

        val novaDmg = (82f + bladeTier * 14f) *
            (1f + coreRank * 0.08f + bladeKeystoneRank * 0.15f) *
            shopDamageMult *
            (if (chronoActive) 1.35f else 1f) *
            (if (powerSurgeTimer > 0f) 1.75f else 1f)
        for (enemy in enemies.toList()) {
            if (hypot(enemy.x - playerX, enemy.y - playerY) <= radius) {
                damageEnemy(enemy, novaDmg, knockback = 0.024f, isCrit = true, bypassShield = true)
            }
        }
        projectiles.removeAll { p ->
            !p.fromPlayer && hypot(p.x - playerX, p.y - playerY) <= radius
        }
        return true
    }

    fun tryCollectPowerUpAt(normX: Float, normY: Float): Boolean {
        val hit = powerUpDrops.firstOrNull { hypot(it.x - normX, it.y - normY) <= 0.07f }
        if (hit != null) {
            applyPowerUp(hit)
            powerUpDrops.remove(hit)
            return true
        }
        return tryInteractAt(normX, normY)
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
            PowerUpType.ESSENCE_BURST -> essence += 30
        }
        shockwaves.add(ShockwaveEffect(drop.x, drop.y, 0.14f, colorType = 0))
        addCallout("${drop.type.titleRu.uppercase()}!", drop.x, drop.y - 0.04f, colorType = 0)
        emitSound(SoundEvent.POWER_UP)
    }

    fun triggerPrimaryAttack() {
        if (isWardenDead || attackCooldown > 0f) return
        val baseRate = if (aspect == CombatAspect.REAPER) 0.28f else 0.32f
        val rapidMult = if (rapidFireTimer > 0f) 0.50f else 1.0f
        val hasteDiv = (1f + bladeHasteRank * 0.08f) * shopAttackHasteMult
        attackCooldown = ((if (chronoActive) baseRate * 0.78f else baseRate) * rapidMult) / hasteDiv

        val target = findNearestEnemy(playerX, playerY)
        val angle = if (target != null) {
            atan2(target.y - playerY, target.x - playerX)
        } else {
            facingAngle
        }
        facingAngle = angle

        val treeDmgMult = (1f + coreRank * 0.08f + bladeEdgeRank * 0.12f) * shopDamageMult
        val surgeMult = if (powerSurgeTimer > 0f) 1.75f else 1f
        val meleeDamage = (30f + (bladeTier - 1) * 7f) *
            treeDmgMult *
            (if (aspect == CombatAspect.REAPER) 1.30f else 1f) *
            (if (chronoActive) 1.55f else 1f) *
            surgeMult
        val slashRadius = (if (aspect == CombatAspect.REAPER) 0.155f else 0.13f) * (1f + bladeReachRank * 0.10f)
        val critChance = bladeCritRank * 0.08f

        if (slashes.size >= 8) slashes.removeAt(0)
        slashes.add(
            SlashArcEffect(
                x = playerX + cos(angle) * 0.03f,
                y = playerY + sin(angle) * 0.03f,
                angleRad = angle,
                radius = slashRadius,
                isChrono = chronoActive || rapidFireTimer > 0f
            )
        )
        emitSound(SoundEvent.SLASH)

        var hitAnyMelee = false
        for (enemy in enemies.toList()) {
            val dx = enemy.x - playerX
            val dy = enemy.y - playerY
            val dist = hypot(dx, dy)
            if (dist <= slashRadius + enemy.kind.radiusNorm) {
                val enemyAngle = atan2(dy, dx)
                if (absAngleDiff(angle, enemyAngle) <= 1.45f || dist < 0.055f) {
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
        emitSound(SoundEvent.BOLT)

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
        val cdLeft = sentryCooldownRemaining(type)
        if (cdLeft > 0.05f && !usesConveyorBelt) {
            addCallout("Откат ${"%.1f".format(cdLeft)}с", colCenterX(col), laneCenterY(lane), colorType = 2)
            return false
        }
        if (essence < type.essenceCost) {
            addCallout("Мало эссенции!", colCenterX(col), laneCenterY(lane), colorType = 2)
            return false
        }
        essence -= type.essenceCost
        sentryCooldowns[type] = type.placementCooldownSec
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
        if (stageMechanic == StoryStageMechanic.BUILD_HARVESTERS && type == SentryType.HARVESTER && !stageObjectiveCompleted) {
            builtHarvestersCount++
            stageObjectiveProgress = builtHarvestersCount.coerceAtMost(stageObjectiveTarget)
            if (stageObjectiveProgress >= stageObjectiveTarget) {
                essence += 60
                gateHp = (gateHp + 30f).coerceAtMost(gateMaxHp)
                completeStageObjective("ЗАДАЧА: 2 ЖНЕЦА! +60 ЭСС.")
            }
        }
        addShockwave(sx, sy, 0.085f, colorType = if (type == SentryType.VOID_MONOLITH) 3 else 0)
        addCallout(type.shortTitleRu, sx, sy - 0.035f, colorType = 0)
        emitSound(SoundEvent.PLACE_SENTRY)
        return true
    }

    fun step(rawDt: Float) {
        if (finishedSummary != null) return
        val subSteps = speedMultiplier.coerceIn(1, 5)
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        repeat(subSteps) {
            if (finishedSummary == null) {
                stepSingleFrame(dt)
            }
        }
    }

    private fun stepSingleFrame(dt: Float) {
        elapsedSec += dt
        hitSoundEmittedThisFrame = false

        if (rapidFireTimer > 0f) rapidFireTimer = (rapidFireTimer - dt).coerceAtLeast(0f)
        if (powerSurgeTimer > 0f) powerSurgeTimer = (powerSurgeTimer - dt).coerceAtLeast(0f)
        if (chronoSurgeTimer > 0f) chronoSurgeTimer = (chronoSurgeTimer - dt).coerceAtLeast(0f)
        if (warHornTimer > 0f) warHornTimer = (warHornTimer - dt).coerceAtLeast(0f)

        itemCooldowns.keys.toList().forEach { k ->
            val rem = (itemCooldowns[k] ?: 0f) - dt
            if (rem <= 0f) itemCooldowns.remove(k) else itemCooldowns[k] = rem
        }
        sentryCooldowns.keys.toList().forEach { sType ->
            val rem = (sentryCooldowns[sType] ?: 0f) - dt
            if (rem <= 0f) sentryCooldowns.remove(sType) else sentryCooldowns[sType] = rem
        }

        // Story Stage 1 (PvZ Day 1 style before Harvester is unlocked): periodic sky essence orb drop
        if (!hasHarvesterInDeck) {
            passiveSkyEssenceTimer -= dt
            if (passiveSkyEssenceTimer <= 0f) {
                passiveSkyEssenceTimer = 4.6f
                orbs.add(
                    EssenceOrb(
                        id = nextEntityId++,
                        x = GRID_LEFT + 0.08f + Random.nextFloat() * 0.44f,
                        y = 0.16f + Random.nextFloat() * 0.68f,
                        amount = 15
                    )
                )
            }
        }

        val drainRate = (when {
            aspect == CombatAspect.CHRONO -> 13.5f - (chronoTier - 1) * 0.55f
            else -> 19.5f - (chronoTier - 1) * 0.7f
        } * (1f - chronoSlowRank * 0.11f)).coerceAtLeast(4.5f)

        if (chronoActive) {
            chronoEnergy = (chronoEnergy - drainRate * dt).coerceAtLeast(0f)
            if (chronoEnergy <= 0.1f) {
                chronoActive = false
                emitSound(SoundEvent.CHRONO_OFF)
            }
        } else {
            val baseRegen = (4.2f + (chronoTier - 1) * 0.6f) * (1f + chronoPoolRank * 0.12f) * (1f + chronoGlassRank * 0.14f)
            val regen = if (chronoSurgeTimer > 0f) baseRegen * 2.1f else baseRegen
            chronoEnergy = (chronoEnergy + regen * dt).coerceAtMost(chronoMaxEnergy)
        }

        updateStageMechanics(dt)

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

        dashCooldown = (dashCooldown - dt).coerceAtLeast(0f)
        attackCooldown = (attackCooldown - playerDt).coerceAtLeast(0f)
        if (spawnInvulnTimer > 0f) spawnInvulnTimer = (spawnInvulnTimer - dt).coerceAtLeast(0f)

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
                if (dashGhosts.size >= 12) dashGhosts.removeAt(0)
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
                    emitSound(SoundEvent.ORB)
                    orbIter.remove()
                    continue
                }
            }
            if (orb.life <= 0f) {
                orbIter.remove()
            }
        }

        // Magnetize & collect Power-Up drops
        val dropMagnetR = 0.28f * (1f + wardMagnetRank * 0.20f) * vialRadiusBonus
        val dropPickupR = 0.072f * (1f + wardMagnetRank * 0.14f) * vialRadiusBonus
        val dropIter = powerUpDrops.iterator()
        while (dropIter.hasNext()) {
            val drop = dropIter.next()
            drop.life -= dt
            drop.pulsePhase = (drop.pulsePhase + dt * 4f) % (2f * PI.toFloat())
            if (!isWardenDead) {
                val dist = hypot(playerX - drop.x, playerY - drop.y)
                if (dist < dropMagnetR) {
                    val pull = 0.68f * dt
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

        // Update Placed Ash Mines
        val trapIter = traps.iterator()
        while (trapIter.hasNext()) {
            val trap = trapIter.next()
            if (trap.armTimer > 0f) {
                trap.armTimer -= dt
                continue
            }
            val triggerEnemy = enemies.firstOrNull { hypot(it.x - trap.x, it.y - trap.y) <= 0.07f }
            if (triggerEnemy != null) {
                shockwaves.add(ShockwaveEffect(trap.x, trap.y, 0.15f, colorType = 2))
                spawnSparks(trap.x, trap.y, colorType = 2, count = 14)
                screenShake = max(screenShake, 0.012f)
                addCallout("БАБАХ!", trap.x, trap.y - 0.03f, colorType = 2)
                emitSound(SoundEvent.EXPLOSION)
                for (e in enemies.toList()) {
                    if (hypot(e.x - trap.x, e.y - trap.y) <= 0.15f) {
                        damageEnemy(e, trap.damage, knockback = 0.014f, isCrit = true, bypassShield = true)
                    }
                }
                trapIter.remove()
            }
        }

        // Update Boss Meteor Strikes
        val meteorIter = meteorStrikes.iterator()
        while (meteorIter.hasNext()) {
            val m = meteorIter.next()
            m.timer -= worldDt
            if (m.timer <= 0f) {
                shockwaves.add(ShockwaveEffect(m.x, m.y, m.radius, colorType = 2))
                spawnSparks(m.x, m.y, colorType = 2, count = 12)
                screenShake = max(screenShake, 0.015f)
                emitSound(SoundEvent.EXPLOSION)
                for (s in sentries) {
                    if (hypot(s.x - m.x, s.y - m.y) <= m.radius) {
                        s.hp -= m.damage
                    }
                }
                if (!isWardenDead && dashActiveTimer <= 0f && hypot(playerX - m.x, playerY - m.y) <= m.radius) {
                    damagePlayer(m.damage * 0.6f)
                }
                meteorIter.remove()
            }
        }

        // Update Sentries
        val wardMult = (1f + (wardTier - 1) * 0.15f + wardBlueprintRank * 0.12f + coreRank * 0.08f) *
            (if (aspect == CombatAspect.OBELISK) 1.25f else 1f) *
            (if (powerSurgeTimer > 0f) 1.75f else 1f)
        val keystoneRateBonus = 1f + wardKeystoneRank * 0.12f
        val hornMult = if (warHornTimer > 0f) 1.55f else 1f
        val sentryIter = sentries.iterator()
        while (sentryIter.hasNext()) {
            val s = sentryIter.next()
            if (s.hp <= 0f) {
                shockwaves.add(ShockwaveEffect(s.x, s.y, 0.07f, colorType = 2))
                sentryIter.remove()
                continue
            }
            if (s.freezeTimer > 0f) {
                s.freezeTimer = (s.freezeTimer - dt).coerceAtLeast(0f)
                continue
            }
            if (s.sunBuffTimer > 0f) {
                s.sunBuffTimer = (s.sunBuffTimer - dt).coerceAtLeast(0f)
            }
            val tileMod = tileModifierAt(s.lane, s.col)
            val tileDmgMult = if (tileMod == TileModifierKind.POWER_RUNE) 1.22f else 1f
            val tileRateMult = if (tileMod == TileModifierKind.HASTE_CONDUIT) 1.25f else 1f
            val sunMult = if (s.sunBuffTimer > 0f) 1.32f else 1f
            val levelDmgMult = (1f + (s.level - 1) * 0.38f) * tileDmgMult
            val levelRateMult = (1f + (s.level - 1) * 0.22f) * tileRateMult * keystoneRateBonus * hornMult * sunMult

            s.pulseAnim = (s.pulseAnim + dt * (2.5f + (s.level - 1) * 0.6f)) % (2f * PI.toFloat())
            s.cooldown -= dt * (if (chronoActive) 1.15f else 1f)
            if (s.cooldown <= 0f) {
                when (s.type) {
                    SentryType.HARVESTER -> {
                        val harvestRateMult = levelRateMult * (1f + wardHarvesterRank * 0.08f)
                        s.cooldown = 5.6f / harvestRateMult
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
                                        vx = 0.52f,
                                        vy = vyOff,
                                        damage = 19f * wardMult * levelDmgMult,
                                        chills = true,
                                        colorType = 1
                                    )
                                )
                            }
                            emitSound(SoundEvent.SENTRY_FROST)
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.BASTION_WALL -> {
                        // Passive sturdy wall; reflects melee spikes when upgraded or attacked
                        s.cooldown = 1.4f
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
                            emitSound(SoundEvent.SENTRY_BALLISTA)
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.LIGHTNING_SPIRE -> {
                        val maxTargets = 2 + s.level
                        val chainTargets = enemies
                            .filter { hypot(it.x - s.x, it.y - s.y) <= 0.44f }
                            .sortedBy { hypot(it.x - s.x, it.y - s.y) }
                            .take(maxTargets)
                        if (chainTargets.isNotEmpty()) {
                            s.cooldown = 1.45f / levelRateMult
                            val pts = mutableListOf(s.x to s.y)
                            chainTargets.forEachIndexed { idx, enemy ->
                                pts.add(enemy.x to enemy.y)
                                val falloff = (1f - idx * 0.14f).coerceAtLeast(0.55f)
                                damageEnemy(
                                    enemy,
                                    28f * wardMult * levelDmgMult * falloff,
                                    knockback = 0.004f,
                                    isCrit = false,
                                    bypassShield = true
                                )
                            }
                            lightningBolts.add(LightningBoltEffect(pts))
                            emitSound(SoundEvent.SENTRY_LIGHTNING)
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
                                if (s.level >= 3) e.chillTimer = max(e.chillTimer, 1.8f)
                                damageEnemy(
                                    e,
                                    38f * wardMult * levelDmgMult,
                                    knockback = 0.008f,
                                    isCrit = false,
                                    bypassShield = s.level >= 3
                                )
                            }
                            emitSound(SoundEvent.SENTRY_VOID)
                        } else {
                            s.cooldown = 0.3f
                        }
                    }
                    SentryType.SUN_ALTAR -> {
                        s.cooldown = 1.75f
                        val healAmt = (6f + s.level * 4f) * (1f + wardBlueprintRank * 0.10f)
                        shockwaves.add(ShockwaveEffect(s.x, s.y, 0.23f, colorType = 4))
                        for (other in sentries) {
                            if (hypot(other.x - s.x, other.y - s.y) <= 0.23f) {
                                other.sunBuffTimer = max(other.sunBuffTimer, 2.2f + s.level * 0.4f)
                                if (other.hp < other.maxHp) {
                                    other.hp = (other.hp + healAmt).coerceAtMost(other.maxHp)
                                }
                            }
                        }
                    }
                    SentryType.ASH_MORTAR -> {
                        val target = enemies.maxByOrNull { it.x } // Focus front/dense line or lead enemy
                        if (target != null) {
                            s.cooldown = 2.45f / levelRateMult
                            val splashR = 0.14f + (s.level - 1) * 0.025f
                            mortarShells.add(
                                MortarShell(
                                    id = nextEntityId++,
                                    startX = s.x,
                                    startY = s.y,
                                    targetX = target.x,
                                    targetY = target.y,
                                    damage = 54f * wardMult * levelDmgMult,
                                    splashRadius = splashR
                                )
                            )
                            emitSound(SoundEvent.SENTRY_MORTAR)
                        } else {
                            s.cooldown = 0.35f
                        }
                    }
                }
            }
        }

        // Update Mortar Shells
        val shellIter = mortarShells.iterator()
        while (shellIter.hasNext()) {
            val sh = shellIter.next()
            sh.progress += dt / sh.duration
            val t = sh.progress.coerceIn(0f, 1f)
            sh.x = sh.startX + (sh.targetX - sh.startX) * t
            val arcLift = sin(t * PI.toFloat()) * 0.14f
            sh.y = sh.startY + (sh.targetY - sh.startY) * t - arcLift
            if (sh.progress >= 1f) {
                shockwaves.add(ShockwaveEffect(sh.targetX, sh.targetY, sh.splashRadius, colorType = 0))
                spawnSparks(sh.targetX, sh.targetY, colorType = 0, count = 10)
                emitSound(SoundEvent.EXPLOSION)
                for (enemy in enemies.toList()) {
                    if (hypot(enemy.x - sh.targetX, enemy.y - sh.targetY) <= sh.splashRadius) {
                        damageEnemy(enemy, sh.damage, knockback = 0.008f, isCrit = true)
                    }
                }
                shellIter.remove()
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

            if (p.fromPlayer && stageMechanic == StoryStageMechanic.PORTAL_COMBAT) {
                val entryPortal = interactiveObjects.firstOrNull { obj ->
                    (obj.kind == ArenaInteractiveKind.PORTAL_CYAN || obj.kind == ArenaInteractiveKind.PORTAL_VIOLET) &&
                        obj.id !in p.warpedPortalIds &&
                        hypot(obj.x - p.x, obj.y - p.y) <= 0.042f
                }
                if (entryPortal != null) {
                    val exitPortal = interactiveObjects.firstOrNull {
                        it.kind == entryPortal.kind && it.id != entryPortal.id
                    }
                    if (exitPortal != null) {
                        p.warpedPortalIds.add(entryPortal.id)
                        p.warpedPortalIds.add(exitPortal.id)
                        p.x = exitPortal.x + 0.025f
                        p.y = exitPortal.y
                        addShockwave(entryPortal.x, entryPortal.y, 0.055f, colorType = 1)
                        addShockwave(exitPortal.x, exitPortal.y, 0.065f, colorType = 3)
                    }
                }
            }

            if (p.fromPlayer) {
                var removed = false
                for (enemy in enemies.toList()) {
                    if (enemy.id in p.hitIds) continue
                    if (hypot(enemy.x - p.x, enemy.y - p.y) <= enemy.kind.radiusNorm + 0.015f) {
                        p.hitIds.add(enemy.id)
                        if (enemy.variant == EnemyVariant.SPECTRAL && Random.nextFloat() < 0.22f) {
                            addCallout("УКЛОН", enemy.x, enemy.y - 0.03f, colorType = 1)
                            continue
                        }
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
                if (!isWardenDead && dashActiveTimer <= 0f && hypot(playerX - p.x, playerY - p.y) <= 0.032f) {
                    damagePlayer(p.damage)
                    if (p.colorType == 4) {
                        chronoEnergy = (chronoEnergy - 8f).coerceAtLeast(0f)
                    }
                    projIter.remove()
                    continue
                }
                val hitSentry = sentries.firstOrNull { hypot(it.x - p.x, it.y - p.y) <= 0.036f }
                if (hitSentry != null) {
                    hitSentry.hp -= p.damage * 0.7f
                    if (p.slowsSentry) {
                        hitSentry.cooldown += 1.4f
                    }
                    spawnSparks(p.x, p.y, 2, 4)
                    projIter.remove()
                    continue
                }
                if (p.x <= GATE_LINE_X) {
                    damageGate(p.damage * 0.65f)
                    projIter.remove()
                    continue
                }
            }
        }

        // Spawn wave enemies (harder mid & late game pacing!)
        if (waveEnemiesRemainingToSpawn > 0) {
            spawnTimer -= worldDt
            if (spawnTimer <= 0f) {
                spawnWaveEnemy()
                waveEnemiesRemainingToSpawn--
                val baseInterval = (1.58f - (currentWave - 1) * 0.12f).coerceAtLeast(0.28f)
                val jitter = (0.38f - currentWave * 0.02f).coerceAtLeast(0.08f)
                spawnTimer = baseInterval + Random.nextFloat() * jitter
            }
        } else if (enemies.isEmpty() || (currentWave >= sector.wavesCount && bossSpawnedThisRun && activeBosses().isEmpty() && bossKilled)) {
            if (currentWave >= sector.wavesCount) {
                // Ensure any trailing minions burst when final wave / boss is beaten
                for (stray in enemies.toList()) {
                    spawnSparks(stray.x, stray.y, colorType = 0, count = 6)
                }
                enemies.clear()
                finishRun(victory = true)
                return
            } else {
                if (betweenWaveTimer <= 0f) {
                    betweenWaveTimer = 2.5f
                    val waveClearBonus = when {
                        sector.difficultyMultiplier <= 1.05f -> 18
                        sector.difficultyMultiplier <= 1.45f -> 22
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

        val totemBuffActive = stageMechanic == StoryStageMechanic.DESTROY_BLOOD_TOTEMS &&
            interactiveObjects.any { it.kind == ArenaInteractiveKind.BLOOD_TOTEM }
        val totemSpeedMult = if (totemBuffActive) 1.22f else 1f
        val enrageMult = if (isWardenDead) 1.5f else 1f
        // Update Enemies
        for (enemy in enemies.toList()) {
            if (enemy.hp <= 0f) continue
            if (enemy.hitFlash > 0f) enemy.hitFlash = (enemy.hitFlash - dt).coerceAtLeast(0f)
            if (enemy.freezeTimer > 0f) {
                enemy.freezeTimer = (enemy.freezeTimer - worldDt).coerceAtLeast(0f)
                continue
            }
            if (enemy.chillTimer > 0f) enemy.chillTimer = (enemy.chillTimer - worldDt).coerceAtLeast(0f)
            val chillMult = if (enemy.chillTimer > 0f) 0.52f else 1f
            val standingCell = gridCellAt(enemy.x, enemy.y)
            val onCursedStone = standingCell != null && tileModifierAt(standingCell.first, standingCell.second) == TileModifierKind.CURSED_STONE
            val tileSpeedMult = if (onCursedStone) 1.15f else 1f
            val berserkMult = if (enemy.kind == EnemyKind.BERSERKER && enemy.hp < enemy.maxHp * 0.5f) 1.55f else 1f
            val moveSpeedMult = enemy.variant.speedMult * berserkMult * totemSpeedMult
            val enemyDt = (if (enemy.kind == EnemyKind.CHRONO_PHANTOM && chronoActive) dt * 0.55f else worldDt) * tileSpeedMult * enrageMult
            enemy.attackCooldown = (enemy.attackCooldown - enemyDt * berserkMult).coerceAtLeast(0f)

            val distToPlayer = if (isWardenDead) Float.MAX_VALUE else hypot(playerX - enemy.x, playerY - enemy.y)
            val blockingSentry = sentries.firstOrNull {
                it.lane == enemy.lane && enemy.x - it.x in -0.02f..0.055f
            }

            when (enemy.kind) {
                EnemyKind.BOSS -> updateBossBehavior(enemy, chillMult, enemyDt, blockingSentry, enrageMult)
                EnemyKind.MARKSMAN, EnemyKind.FROST_WEAVER -> {
                    val desiredStopX = if (enemy.kind == EnemyKind.FROST_WEAVER) 0.62f else 0.56f
                    if (enemy.x > desiredStopX && blockingSentry == null) {
                        enemy.x -= enemy.kind.speed * moveSpeedMult * chillMult * enemyDt
                    } else {
                        if (enemy.attackCooldown <= 0.65f) enemy.aimTelegraph = 1f
                        if (enemy.attackCooldown <= 0f) {
                            enemy.aimTelegraph = 0f
                            enemy.attackCooldown = if (enemy.kind == EnemyKind.FROST_WEAVER) 2.15f else 2.25f
                            val aimY = if (isWardenDead) laneCenterY(enemy.lane) else playerY
                            val aimX = if (isWardenDead) GATE_LINE_X else playerX
                            val aimAngle = atan2(aimY - enemy.y, aimX - enemy.x)
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = false,
                                    x = enemy.x - 0.02f,
                                    y = enemy.y,
                                    vx = cos(aimAngle) * 0.34f * enrageMult,
                                    vy = sin(aimAngle) * 0.34f * enrageMult,
                                    damage = enemy.kind.damage * enrageMult,
                                    slowsSentry = enemy.kind == EnemyKind.FROST_WEAVER,
                                    colorType = if (enemy.kind == EnemyKind.FROST_WEAVER) 5 else 3
                                )
                            )
                        }
                    }
                }
                EnemyKind.HEALER_ACOLYTE -> {
                    val stopX = 0.72f
                    if (enemy.x > stopX && blockingSentry == null) {
                        enemy.x -= enemy.kind.speed * moveSpeedMult * chillMult * enemyDt
                    } else {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0f) {
                            enemy.specialCooldown = 3.2f
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.22f, colorType = 4))
                            for (ally in enemies) {
                                if (ally.id != enemy.id && hypot(ally.x - enemy.x, ally.y - enemy.y) <= 0.22f) {
                                    ally.hp = (ally.hp + ally.maxHp * 0.14f + 16f).coerceAtMost(ally.maxHp)
                                }
                            }
                            addCallout("+ЛЕЧЕНИЕ", enemy.x, enemy.y - 0.03f, colorType = 3)
                        }
                    }
                }
                EnemyKind.NECROMANCER -> {
                    val stopX = 0.76f
                    if (enemy.x > stopX && blockingSentry == null) {
                        enemy.x -= enemy.kind.speed * moveSpeedMult * chillMult * enemyDt
                    } else {
                        enemy.specialCooldown -= enemyDt
                        if (enemy.specialCooldown <= 0.75f) enemy.aimTelegraph = 1f
                        if (enemy.specialCooldown <= 0f) {
                            enemy.aimTelegraph = 0f
                            enemy.specialCooldown = 4.6f
                            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.14f, colorType = 3))
                            if (enemies.size < 26) {
                                addCallout("ПРИЗЫВ!", enemy.x, enemy.y - 0.03f, colorType = 2)
                                val summonLane = (enemy.lane + if (Random.nextBoolean()) 1 else -1)
                                    .coerceIn(0, ARENA_LANES - 1)
                                val hpScale = sector.difficultyMultiplier * (1f + (currentWave - 1) * 0.12f)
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
                            emitSound(SoundEvent.EXPLOSION)
                        }
                        else -> enemy.x -= enemy.kind.speed * moveSpeedMult * chillMult * enemyDt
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
                            addShockwave(enemy.x, enemy.y, 0.075f, colorType = 1)
                            enemies.find { it.id == enemy.id }?.let { ph ->
                                ph.lane = newLane
                                ph.y = laneCenterY(newLane)
                                ph.x = (ph.x - 0.04f).coerceAtLeast(GATE_LINE_X + 0.04f)
                                addShockwave(ph.x, ph.y, 0.075f, colorType = 1)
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
                                    if (enemy.variant == EnemyVariant.VAMPIRIC) {
                                        enemy.hp = (enemy.hp + 14f).coerceAtMost(enemy.maxHp)
                                    }
                                }
                            }
                        }
                        blockingSentry != null -> {
                            if (enemy.attackCooldown <= 0f) {
                                enemy.attackCooldown = 1.0f
                                blockingSentry.hp -= enemy.kind.damage * enrageMult
                                spawnSparks(blockingSentry.x, blockingSentry.y, 2, 4)
                                if (enemy.variant == EnemyVariant.VAMPIRIC) {
                                    enemy.hp = (enemy.hp + 12f).coerceAtMost(enemy.maxHp)
                                }
                                if (blockingSentry.type == SentryType.BASTION_WALL) {
                                    val thornDmg = (16f + blockingSentry.level * 8f) * (1f + wardBlueprintRank * 0.12f)
                                    damageEnemy(enemy, thornDmg, knockback = 0.005f, isCrit = false)
                                }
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
                            enemy.x -= enemy.kind.speed * moveSpeedMult * chillMult * enemyDt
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

        updateVisualEffects(dt)

        if (gateHp <= 0f) {
            finishRun(victory = false)
        }
    }

    private fun updateBossBehavior(
        boss: EnemyUnit,
        chillMult: Float,
        enemyDt: Float,
        blockingSentry: PlacedSentry?,
        enrageMult: Float
    ) {
        val arch = boss.bossArchetype ?: sector.bossArchetype
        val desiredStopX = when (boss.splitGeneration) {
            2 -> GATE_LINE_X + 0.02f // Split generation 2 line phantoms rush each lane toward the Gate!
            else -> 0.72f
        }

        if (boss.splitGeneration == 2) {
            val distToPlayer = if (isWardenDead) Float.MAX_VALUE else hypot(playerX - boss.x, playerY - boss.y)
            when {
                !isWardenDead && distToPlayer <= boss.kind.radiusNorm + 0.03f -> {
                    if (boss.attackCooldown <= 0f && dashActiveTimer <= 0f) {
                        boss.attackCooldown = 0.9f
                        damagePlayer(20f * enrageMult)
                    }
                }
                blockingSentry != null -> {
                    if (boss.attackCooldown <= 0f) {
                        boss.attackCooldown = 0.9f
                        blockingSentry.hp -= 24f * enrageMult
                        spawnSparks(blockingSentry.x, blockingSentry.y, 2, 4)
                    }
                }
                boss.x <= GATE_LINE_X + 0.02f -> {
                    if (boss.attackCooldown <= 0f) {
                        boss.attackCooldown = 1.0f
                        damageGate(24f * enrageMult)
                    }
                }
                else -> boss.x -= boss.kind.speed * 2.1f * chillMult * enemyDt
            }
            return
        }

        if (boss.x > desiredStopX && blockingSentry == null) {
            boss.x -= boss.kind.speed * chillMult * enemyDt
        } else {
            if (boss.attackCooldown <= 0.6f) boss.aimTelegraph = 1f
            if (boss.attackCooldown <= 0f) {
                boss.aimTelegraph = 0f
                boss.attackCooldown = when (arch) {
                    BossArchetype.REAPER_OVERLORD -> 1.35f
                    BossArchetype.GATE_ABSOLUTE -> 1.25f
                    else -> 1.52f
                }
                val aimY = if (isWardenDead) laneCenterY(boss.lane) else playerY
                val aimX = if (isWardenDead) GATE_LINE_X else playerX
                val aimAngle = atan2(aimY - boss.y, aimX - boss.x)
                val shots = when {
                    boss.splitGeneration == 1 -> listOf(-0.14f, 0.14f)
                    arch == BossArchetype.GATE_ABSOLUTE -> listOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)
                    arch == BossArchetype.REAPER_OVERLORD -> listOf(-0.26f, 0f, 0.26f)
                    else -> listOf(-0.20f, 0f, 0.20f)
                }
                for (offset in shots) {
                    val a = aimAngle + offset
                    projectiles.add(
                        Projectile(
                            id = nextEntityId++,
                            fromPlayer = false,
                            x = boss.x - 0.02f,
                            y = boss.y,
                            vx = cos(a) * 0.34f * enrageMult,
                            vy = sin(a) * 0.34f * enrageMult,
                            damage = boss.kind.damage * 0.85f * enrageMult,
                            colorType = 3
                        )
                    )
                }
            }

            boss.specialCooldown -= enemyDt
            if (boss.specialCooldown <= 0f) {
                when (arch) {
                    BossArchetype.SPLITTER -> {
                        boss.specialCooldown = 5.0f
                        val nextLane = Random.nextInt(ARENA_LANES)
                        boss.lane = nextLane
                        boss.y = laneCenterY(nextLane)
                        addShockwave(boss.x, boss.y, 0.14f, colorType = 3)
                    }
                    BossArchetype.CHRONO_ARCHITECT -> {
                        boss.specialCooldown = 5.2f
                        val nextLane = Random.nextInt(ARENA_LANES)
                        boss.lane = nextLane
                        boss.y = laneCenterY(nextLane)
                        sentries.randomOrNull()?.let { targetSentry ->
                            targetSentry.freezeTimer = max(targetSentry.freezeTimer, 3.0f)
                            addShockwave(targetSentry.x, targetSentry.y, 0.09f, colorType = 1)
                            addCallout("ЗАМОРОЗКА!", targetSentry.x, targetSentry.y - 0.03f, colorType = 1)
                        }
                        if (enemies.size < 24) {
                            val gl = Random.nextInt(ARENA_LANES)
                            val hp = EnemyKind.CHRONO_PHANTOM.baseHp * sector.difficultyMultiplier * 0.7f * enrageMult
                            enemies.add(
                                EnemyUnit(
                                    id = nextEntityId++,
                                    kind = EnemyKind.CHRONO_PHANTOM,
                                    lane = gl,
                                    x = (boss.x - 0.04f).coerceAtMost(0.92f),
                                    y = laneCenterY(gl),
                                    hp = hp,
                                    maxHp = hp,
                                    isSummon = true,
                                    enrageApplied = isWardenDead
                                )
                            )
                        }
                    }
                    BossArchetype.REAPER_OVERLORD -> {
                        boss.specialCooldown = 4.8f
                        val nextLane = Random.nextInt(ARENA_LANES)
                        boss.lane = nextLane
                        boss.y = laneCenterY(nextLane)
                        if (enemies.size < 24) {
                            val gl = Random.nextInt(ARENA_LANES)
                            val kind = if (Random.nextBoolean()) EnemyKind.BERSERKER else EnemyKind.STALKER
                            val hp = kind.baseHp * sector.difficultyMultiplier * 0.75f * enrageMult
                            enemies.add(
                                EnemyUnit(
                                    id = nextEntityId++,
                                    kind = kind,
                                    lane = gl,
                                    x = (boss.x - 0.04f).coerceAtMost(0.92f),
                                    y = laneCenterY(gl),
                                    hp = hp,
                                    maxHp = hp,
                                    isSummon = true,
                                    enrageApplied = isWardenDead
                                )
                            )
                        }
                    }
                    BossArchetype.ASH_EMPEROR -> {
                        boss.specialCooldown = 4.5f
                        val targetSentry = sentries.randomOrNull()
                        val mx = targetSentry?.x ?: colCenterX(Random.nextInt(ARENA_COLS))
                        val my = targetSentry?.y ?: laneCenterY(Random.nextInt(ARENA_LANES))
                        meteorStrikes.add(BossMeteorStrike(nextEntityId++, x = mx, y = my))
                        addCallout("МЕТЕОР!", mx, my - 0.04f, colorType = 2)
                    }
                    BossArchetype.GATE_ABSOLUTE -> {
                        boss.specialCooldown = 4.6f
                        val nextLane = Random.nextInt(ARENA_LANES)
                        boss.lane = nextLane
                        boss.y = laneCenterY(nextLane)
                        addShockwave(boss.x, boss.y, 0.18f, colorType = 3)
                        val targetSentry = sentries.randomOrNull()
                        if (targetSentry != null) {
                            meteorStrikes.add(BossMeteorStrike(nextEntityId++, x = targetSentry.x, y = targetSentry.y, damage = 44f))
                        }
                    }
                }
            }

            // Threshold abilities (Reaper Blood Nova at 66%/33%, Gate Absolute Clone at 50%)
            val hpRatio = boss.hp / boss.maxHp.coerceAtLeast(1f)
            if (arch == BossArchetype.REAPER_OVERLORD && boss.splitGeneration == 0) {
                if ((boss.phaseThresholdTriggered == 0 && hpRatio <= 0.66f) ||
                    (boss.phaseThresholdTriggered == 1 && hpRatio <= 0.33f)
                ) {
                    boss.phaseThresholdTriggered++
                    shockwaves.add(ShockwaveEffect(boss.x, boss.y, 0.30f, colorType = 2))
                    addCallout("КРОВАВАЯ ВОЛНА!", boss.x, boss.y - 0.05f, colorType = 2)
                    emitSound(SoundEvent.BOSS_SPLIT)
                    if (!isWardenDead && dashActiveTimer <= 0f) damagePlayer(18f * enrageMult)
                }
            } else if (arch == BossArchetype.GATE_ABSOLUTE && boss.splitGeneration == 0 && boss.phaseThresholdTriggered == 0 && hpRatio <= 0.50f) {
                boss.phaseThresholdTriggered = 1
                val cloneLane = (boss.lane + 2) % ARENA_LANES
                val cloneHp = boss.maxHp * 0.40f
                enemies.add(
                    EnemyUnit(
                        id = nextEntityId++,
                        kind = EnemyKind.BOSS,
                        lane = cloneLane,
                        x = boss.x,
                        y = laneCenterY(cloneLane),
                        hp = cloneHp,
                        maxHp = cloneHp,
                        bossArchetype = arch,
                        splitGeneration = 1,
                        enrageApplied = isWardenDead
                    )
                )
                shockwaves.add(ShockwaveEffect(boss.x, laneCenterY(cloneLane), 0.22f, colorType = 3))
                addCallout("ТЕНЕВОЙ ДВОЙНИК!", boss.x, boss.y - 0.05f, colorType = 3)
                emitSound(SoundEvent.BOSS_SPLIT)
            }
        }
    }

    private fun detonateSapper(sapper: EnemyUnit, hitPlayer: Boolean, sentry: PlacedSentry?) {
        val enrageMult = if (isWardenDead) 1.5f else 1f
        enemies.remove(sapper)
        shockwaves.add(ShockwaveEffect(sapper.x, sapper.y, 0.13f, colorType = 2))
        spawnSparks(sapper.x, sapper.y, colorType = 2, count = 12)
        screenShake = max(screenShake, 0.013f)
        addCallout("ВЗРЫВ!", sapper.x, sapper.y - 0.03f, colorType = 2)
        emitSound(SoundEvent.EXPLOSION)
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
        lightningBolts.removeAll { l -> l.life -= dt; l.life <= 0f }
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
        val midLateBump = (wave - 3).coerceAtLeast(0) * 2
        waveEnemiesRemainingToSpawn = when (stageMechanic) {
            StoryStageMechanic.VASEBREAKER_PUZZLE -> if (wave < sector.wavesCount) 3 + wave else 4
            StoryStageMechanic.RUNE_BOWLING -> 10 + wave * 6 + (wave * wave) / 3
            else -> 8 + wave * 5 + (wave * wave) / 4 + midLateBump + (sector.difficultyMultiplier * 2.2f).toInt()
        }
        spawnTimer = 0.85f
        when (stageMechanic) {
            StoryStageMechanic.CONVEYOR_BELT,
            StoryStageMechanic.RUNE_BOWLING,
            StoryStageMechanic.ECLIPSE_FOG,
            StoryStageMechanic.PORTAL_COMBAT -> {
                stageObjectiveProgress = wave.coerceAtMost(stageObjectiveTarget)
                if (wave >= sector.wavesCount) {
                    stageObjectiveCompleted = true
                }
            }
            else -> Unit
        }
        if (wave > 1) emitSound(SoundEvent.WAVE_START)
    }

    private fun spawnWaveEnemy() {
        val isFinalBossSpawn = currentWave == sector.wavesCount && waveEnemiesRemainingToSpawn == 1
        val lane = if (isFinalBossSpawn) ARENA_LANES / 2 else Random.nextInt(ARENA_LANES)
        val roll = Random.nextFloat()
        val kind = when {
            isFinalBossSpawn -> EnemyKind.BOSS
            currentWave >= 8 && roll < 0.10f -> EnemyKind.VOID_LEECH
            currentWave >= 7 && roll < 0.19f -> EnemyKind.FROST_WEAVER
            currentWave >= 7 && roll < 0.28f -> EnemyKind.ASH_COLOSSUS
            currentWave >= 6 && roll < 0.37f -> EnemyKind.PLAGUE_CARRIER
            currentWave >= 6 && roll < 0.46f -> EnemyKind.CHRONO_PHANTOM
            currentWave >= 5 && roll < 0.54f -> EnemyKind.HEALER_ACOLYTE
            currentWave >= 5 && roll < 0.62f -> EnemyKind.BERSERKER
            currentWave >= 5 && roll < 0.70f -> EnemyKind.SHIELD_BEARER
            currentWave >= 4 && roll < 0.78f -> EnemyKind.NECROMANCER
            currentWave >= 4 && roll < 0.85f -> EnemyKind.STALKER
            currentWave >= 3 && roll < 0.91f -> EnemyKind.SAPPER
            currentWave >= 3 && roll < 0.95f -> EnemyKind.MARKSMAN
            currentWave >= 2 && roll < 0.98f -> EnemyKind.BRUTE
            currentWave >= 2 && roll < 0.99f -> EnemyKind.SCARAB
            else -> EnemyKind.WRAITH
        }

        val variant = if (isFinalBossSpawn) {
            EnemyVariant.NORMAL
        } else {
            val varChance = (0.18f + (currentWave - 1) * 0.045f).coerceAtMost(0.48f)
            if (Random.nextFloat() < varChance) {
                val pool = EnemyVariant.entries.filter { it != EnemyVariant.NORMAL }
                pool[Random.nextInt(pool.size)]
            } else {
                EnemyVariant.NORMAL
            }
        }

        val midLateScale = 1f + (currentWave - 1) * 0.16f + (currentWave - 3).coerceAtLeast(0) * 0.04f
        val hpScale = sector.difficultyMultiplier * midLateScale
        val bossMult = if (isFinalBossSpawn) (1f + (sector.wavesCount - 6).coerceAtLeast(0) * 0.06f) else 1f
        val enrageMult = if (isWardenDead) 1.5f else 1f
        val maxHp = kind.baseHp * hpScale * bossMult * enrageMult * variant.hpMult
        val shield = when {
            kind == EnemyKind.SHIELD_BEARER -> maxHp * 0.50f
            kind == EnemyKind.ASH_COLOSSUS -> maxHp * 0.35f
            variant == EnemyVariant.ARMORED -> maxHp * 0.25f
            kind == EnemyKind.BOSS && sector.difficultyMultiplier >= 1.6f -> maxHp * 0.28f
            else -> 0f
        }
        val spawnX = 0.96f + Random.nextFloat() * 0.04f
        val spawnY = laneCenterY(lane)
        enemies.add(
            EnemyUnit(
                id = nextEntityId++,
                kind = kind,
                variant = variant,
                lane = lane,
                x = spawnX,
                y = spawnY,
                hp = maxHp,
                maxHp = maxHp,
                shieldHp = shield,
                maxShieldHp = shield,
                enrageApplied = isWardenDead,
                bossArchetype = if (isFinalBossSpawn) sector.bossArchetype else null,
                splitGeneration = 0
            )
        )
        if (isFinalBossSpawn) {
            bossSpawnedThisRun = true
            screenShake = max(screenShake, 0.016f)
            shockwaves.add(ShockwaveEffect(spawnX, spawnY, 0.24f, colorType = 2))
            addCallout("БОСС: ${sector.bossTitleRu.uppercase()}!", 0.56f, 0.32f, colorType = 2)
            emitSound(SoundEvent.BOSS_SPAWN)
        }
    }

    private fun damageEnemy(
        enemy: EnemyUnit,
        amount: Float,
        knockback: Float,
        isCrit: Boolean,
        bypassShield: Boolean = false
    ) {
        if (enemy.hp <= 0f) return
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
        emitSound(if (isCrit) SoundEvent.CRIT else SoundEvent.HIT)

        if (enemy.hp <= 0f) {
            handleEnemyDeath(enemy)
        }
    }

    private fun handleEnemyDeath(enemy: EnemyUnit) {
        enemies.remove(enemy)
        kills += 1
        if (chronoActive) {
            chronoKills += 1
            if (stageMechanic == StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS && !stageObjectiveCompleted) {
                stageObjectiveProgress = (stageObjectiveProgress + 1).coerceAtMost(stageObjectiveTarget)
                if (stageObjectiveProgress >= stageObjectiveTarget) {
                    essence += 55
                    completeStageObjective("ХРОНО-ЦЕЛЬ ВЫПОЛНЕНА! +55 ЭСС.")
                }
            }
        }
        comboCount += 1
        comboTimer = 3.2f
        val comboMult = 1f + (comboCount.coerceAtMost(12) * 0.05f)
        val chronoBonus = if (chronoActive) 1.5f else 1f
        score += (enemy.kind.scoreValue * comboMult * chronoBonus).toInt()
        chronoEnergy = (chronoEnergy + 9f).coerceAtMost(chronoMaxEnergy)
        novaCharge = (novaCharge + 10f * (1f + chronoNovaRank * 0.18f)).coerceAtMost(novaMaxCharge)
        addShockwave(enemy.x, enemy.y, 0.075f, colorType = if (chronoActive) 1 else 0)
        emitSound(SoundEvent.KILL)

        // Boss Splitting & Multi-Phase Defeat Check
        if (enemy.kind == EnemyKind.BOSS) {
            val arch = enemy.bossArchetype ?: sector.bossArchetype
            if (arch == BossArchetype.SPLITTER && enemy.splitGeneration == 0) {
                // Split Phase 1 -> 2 Twin Echoes on lanes 1 & 3
                val echoHp = (enemy.maxHp * 0.45f).coerceAtLeast(120f)
                listOf(1, 3).forEach { echoLane ->
                    enemies.add(
                        EnemyUnit(
                            id = nextEntityId++,
                            kind = EnemyKind.BOSS,
                            lane = echoLane,
                            x = (enemy.x + 0.02f).coerceIn(0.45f, 0.90f),
                            y = laneCenterY(echoLane),
                            hp = echoHp,
                            maxHp = echoHp,
                            bossArchetype = arch,
                            splitGeneration = 1,
                            enrageApplied = isWardenDead
                        )
                    )
                }
                shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.26f, colorType = 3))
                addCallout("РАЗДЕЛЕНИЕ x2!", enemy.x, enemy.y - 0.05f, colorType = 3)
                emitSound(SoundEvent.BOSS_SPLIT)
                return
            } else if (arch == BossArchetype.SPLITTER && enemy.splitGeneration == 1) {
                // Split Phase 2 -> Total of 5 Line Phantoms covering ALL 5 lanes (0..4)!
                val lanesToSpawn = if (!splitterFirstTwinDone) {
                    splitterFirstTwinDone = true
                    listOf(0, 1)
                } else {
                    listOf(2, 3, 4)
                }
                val phantomHp = (enemy.maxHp * 0.42f).coerceAtLeast(65f)
                lanesToSpawn.forEach { phLane ->
                    enemies.add(
                        EnemyUnit(
                            id = nextEntityId++,
                            kind = EnemyKind.BOSS,
                            lane = phLane,
                            x = (enemy.x + 0.03f).coerceIn(0.45f, 0.90f),
                            y = laneCenterY(phLane),
                            hp = phantomHp,
                            maxHp = phantomHp,
                            bossArchetype = arch,
                            splitGeneration = 2,
                            enrageApplied = isWardenDead
                        )
                    )
                }
                shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.22f, colorType = 3))
                addCallout("ФАНТОМЫ ПО ЛИНИЯМ!", enemy.x, enemy.y - 0.05f, colorType = 2)
                emitSound(SoundEvent.BOSS_SPLIT)
                return
            }

            if (activeBosses().isEmpty()) {
                bossKilled = true
                if (currentWave >= sector.wavesCount && waveEnemiesRemainingToSpawn <= 0) {
                    for (stray in enemies.toList()) {
                        spawnSparks(stray.x, stray.y, colorType = 0, count = 6)
                    }
                    enemies.clear()
                    finishRun(victory = true)
                    return
                }
            }
        }

        // Plague Carrier spawns 2 Ash Scarabs on death
        if (enemy.kind == EnemyKind.PLAGUE_CARRIER && enemies.size < 28) {
            val sHp = EnemyKind.SCARAB.baseHp * sector.difficultyMultiplier * (1f + currentWave * 0.08f)
            listOf(-0.04f, 0.04f).forEach { dyOff ->
                val nLane = (enemy.lane + if (dyOff < 0) -1 else 1).coerceIn(0, ARENA_LANES - 1)
                enemies.add(
                    EnemyUnit(
                        id = nextEntityId++,
                        kind = EnemyKind.SCARAB,
                        lane = nLane,
                        x = enemy.x.coerceIn(0.14f, 0.94f),
                        y = (enemy.y + dyOff).coerceIn(GRID_TOP, GRID_BOTTOM),
                        hp = sHp,
                        maxHp = sHp,
                        isSummon = true,
                        enrageApplied = isWardenDead
                    )
                )
            }
            addCallout("РОЙ!", enemy.x, enemy.y - 0.03f, colorType = 2)
        }

        // Volatile variant blasts nearby targets
        if (enemy.variant == EnemyVariant.VOLATILE) {
            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.11f, colorType = 2))
            for (s in sentries) {
                if (hypot(s.x - enemy.x, s.y - enemy.y) <= 0.11f) s.hp -= 18f
            }
        }

        // Cursed Stone tile bonus essence on kill
        val deathCell = gridCellAt(enemy.x, enemy.y)
        if (deathCell != null && tileModifierAt(deathCell.first, deathCell.second) == TileModifierKind.CURSED_STONE) {
            essence += 3
            addCallout("+3 ПЛИТА", enemy.x, enemy.y - 0.05f, colorType = 0)
        }

        // Sapper killed at range triggers chain explosion on nearby enemies!
        if (enemy.kind == EnemyKind.SAPPER) {
            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.12f, colorType = 2))
            emitSound(SoundEvent.EXPLOSION)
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
            EnemyKind.ASH_COLOSSUS, EnemyKind.NECROMANCER, EnemyKind.SHIELD_BEARER,
            EnemyKind.CHRONO_PHANTOM, EnemyKind.VOID_LEECH, EnemyKind.FROST_WEAVER,
            EnemyKind.PLAGUE_CARRIER, EnemyKind.HEALER_ACOLYTE, EnemyKind.BERSERKER -> 0.26f
            else -> if (enemy.isSummon) 0.04f else 0.09f
        } * greedDropBonus).coerceAtMost(1f)
        if (powerUpDrops.size < 3 && Random.nextFloat() < powerUpChance) {
            val chosenPowerUp = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
            powerUpDrops.add(
                PowerUpDrop(
                    id = nextEntityId++,
                    type = chosenPowerUp,
                    x = enemy.x.coerceIn(GRID_LEFT + 0.02f, 0.88f),
                    y = enemy.y.coerceIn(0.10f, 0.88f)
                )
            )
        }

        val dropHeal = playerHp < playerMaxHp * 0.72f && Random.nextFloat() < 0.20f
        if (dropHeal) {
            orbs.add(EssenceOrb(nextEntityId++, enemy.x, enemy.y, amount = 22, healsPlayer = true))
        } else {
            val (dropChance, orbValue) = essenceDropFor(enemy)
            if (Random.nextFloat() < dropChance) {
                orbs.add(EssenceOrb(nextEntityId++, enemy.x, enemy.y, amount = orbValue, healsPlayer = false))
            }
        }
    }

    private fun essenceDropFor(enemy: EnemyUnit): Pair<Float, Int> {
        val isEasy = sector.difficultyMultiplier <= 1.05f
        val isMedium = sector.difficultyMultiplier in 1.06f..1.45f
        if (enemy.isSummon) {
            return (if (isEasy) 0.12f else 0.20f) to 3
        }
        return when (enemy.kind) {
            EnemyKind.BOSS -> 1.0f to (if (isEasy) 25 else if (isMedium) 30 else 35)
            EnemyKind.ASH_COLOSSUS, EnemyKind.PLAGUE_CARRIER -> 1.0f to (if (isEasy) 10 else if (isMedium) 12 else 15)
            EnemyKind.NECROMANCER, EnemyKind.SHIELD_BEARER, EnemyKind.CHRONO_PHANTOM,
            EnemyKind.VOID_LEECH, EnemyKind.FROST_WEAVER, EnemyKind.HEALER_ACOLYTE,
            EnemyKind.BERSERKER -> 0.88f to (if (isEasy) 7 else if (isMedium) 9 else 11)
            EnemyKind.BRUTE, EnemyKind.MARKSMAN, EnemyKind.SAPPER -> when {
                isEasy -> 0.58f to 6
                isMedium -> 0.68f to 7
                else -> 0.78f to 9
            }
            EnemyKind.WRAITH, EnemyKind.STALKER, EnemyKind.SCARAB -> when {
                isEasy -> 0.34f to 4
                isMedium -> 0.44f to 5
                else -> 0.54f to 6
            }
        }
    }

    private fun damagePlayer(amount: Float) {
        if (isWardenDead || spawnInvulnTimer > 0f) return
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
        spawnInvulnTimer = 2.0f
        playerX = 0.28f
        playerY = 0.50f
        playerHp = playerMaxHp
        playerHitFlash = 0.35f
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.25f, colorType = 1))
        addCallout("ХРАНИТЕЛЬ ВОЗРОЖДЁН!", playerX, playerY - 0.05f, colorType = 3)
        emitSound(SoundEvent.UPGRADE_SENTRY)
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

    private fun updateStageMechanics(dt: Float) {
        if (stageMechanic == StoryStageMechanic.NONE) return

        val iter = interactiveObjects.iterator()
        while (iter.hasNext()) {
            val obj = iter.next()
            obj.life -= dt
            obj.pulsePhase = (obj.pulsePhase + dt * 3.6f) % (2f * PI.toFloat())
            val autoCollectable = obj.kind != ArenaInteractiveKind.ASH_URN &&
                obj.kind != ArenaInteractiveKind.PORTAL_CYAN &&
                obj.kind != ArenaInteractiveKind.PORTAL_VIOLET
            if (autoCollectable && !isWardenDead && hypot(playerX - obj.x, playerY - obj.y) <= 0.085f) {
                activateInteractiveObject(obj)
                iter.remove()
                continue
            }
            if (obj.life <= 0f) {
                iter.remove()
            }
        }

        // Update Rolling Boulders (Rune Bowling mini-game)
        if (rollingBoulders.isNotEmpty()) {
            val bIter = rollingBoulders.iterator()
            while (bIter.hasNext()) {
                val b = bIter.next()
                b.x += b.vx * dt
                b.y += b.vy * dt
                if (b.y < GRID_TOP + 0.04f) {
                    b.y = GRID_TOP + 0.04f
                    b.vy = kotlin.math.abs(b.vy)
                } else if (b.y > GRID_BOTTOM - 0.04f) {
                    b.y = GRID_BOTTOM - 0.04f
                    b.vy = -kotlin.math.abs(b.vy)
                }
                if (b.x > 0.98f || b.ricochetsLeft <= 0) {
                    bIter.remove()
                    continue
                }
                val hitEnemy = enemies.firstOrNull { e ->
                    e.id !in b.hitIds && hypot(e.x - b.x, e.y - b.y) <= e.kind.radiusNorm + 0.032f
                }
                if (hitEnemy != null) {
                    if (b.explosive) {
                        addShockwave(b.x, b.y, 0.18f, colorType = 2)
                        spawnSparks(b.x, b.y, colorType = 2, count = 14)
                        emitSound(SoundEvent.EXPLOSION)
                        screenShake = max(screenShake, 0.014f)
                        for (e in enemies.toList()) {
                            if (hypot(e.x - b.x, e.y - b.y) <= 0.18f) {
                                damageEnemy(e, b.damage, knockback = 0.012f, isCrit = true, bypassShield = true)
                            }
                        }
                        bIter.remove()
                        continue
                    } else {
                        b.hitIds.add(hitEnemy.id)
                        b.ricochetsLeft -= 1
                        damageEnemy(hitEnemy, b.damage, knockback = 0.010f, isCrit = true, bypassShield = false)
                        addShockwave(b.x, b.y, 0.08f, colorType = 0)
                        emitSound(SoundEvent.HIT)
                        b.vy = when {
                            kotlin.math.abs(b.vy) < 0.02f -> if (b.y > 0.5f) -0.26f else 0.26f
                            else -> -b.vy
                        }
                    }
                }
            }
        }

        when (stageMechanic) {
            StoryStageMechanic.CONVEYOR_BELT -> {
                conveyorDeliveryTimer -= dt
                if (conveyorDeliveryTimer <= 0f) {
                    conveyorDeliveryTimer = 3.2f
                    pushRandomConveyorCard()
                }
            }
            StoryStageMechanic.RUNE_BOWLING -> {
                conveyorDeliveryTimer -= dt
                if (conveyorDeliveryTimer <= 0f) {
                    conveyorDeliveryTimer = 2.3f
                    pushRandomBoulderCard()
                }
            }
            StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS -> {
                mechanicSpawnTimer -= dt
                if (mechanicSpawnTimer <= 0f) {
                    mechanicSpawnTimer = 7.5f
                    if (interactiveObjects.size < 2) {
                        spawnInteractive(ArenaInteractiveKind.CHRONO_CRYSTAL)
                    }
                }
            }
            StoryStageMechanic.SEAL_BEACONS -> {
                if (!stageObjectiveCompleted && interactiveObjects.isEmpty() && totalInteractiveSpawned < stageObjectiveTarget) {
                    mechanicSpawnTimer -= dt
                    if (mechanicSpawnTimer <= 0f) {
                        mechanicSpawnTimer = 4.5f
                        spawnInteractive(ArenaInteractiveKind.RIFT_BEACON)
                    }
                }
            }
            StoryStageMechanic.ACTIVATE_REALITY_PYLONS -> {
                if (!stageObjectiveCompleted && interactiveObjects.isEmpty() && totalInteractiveSpawned < stageObjectiveTarget) {
                    mechanicSpawnTimer -= dt
                    if (mechanicSpawnTimer <= 0f) {
                        mechanicSpawnTimer = if (activeBosses().isNotEmpty()) 2.0f else 6.0f
                        spawnInteractive(ArenaInteractiveKind.REALITY_PYLON)
                    }
                }
            }
            StoryStageMechanic.ASH_STORM_SURVIVE_GATE -> {
                stageObjectiveCompleted = gateHp >= gateMaxHp * 0.60f
                stageObjectiveProgress = if (stageObjectiveCompleted) 1 else 0
                ashStormEmberTimer -= dt
                if (ashStormEmberTimer <= 0f) {
                    ashStormEmberTimer = 5.4f
                    val ex = GRID_LEFT + 0.06f + Random.nextFloat() * 0.48f
                    val ey = 0.14f + Random.nextFloat() * 0.72f
                    orbs.add(EssenceOrb(nextEntityId++, ex, ey, amount = 18, healsPlayer = false))
                    spawnSparks(ex, ey, colorType = 0, count = 6)
                }
            }
            else -> Unit
        }
    }

    private fun addShockwave(x: Float, y: Float, maxRadius: Float, colorType: Int) {
        if (shockwaves.size >= 14) shockwaves.removeAt(0)
        shockwaves.add(ShockwaveEffect(x, y, maxRadius, colorType))
    }

    private fun spawnSparks(x: Float, y: Float, colorType: Int, count: Int) {
        val room = (70 - sparks.size).coerceAtLeast(0)
        val actualCount = count.coerceAtMost(room)
        repeat(actualCount) {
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
        if (callouts.size >= 12) callouts.removeAt(0)
        callouts.add(FloatingCallout(nextEntityId++, text, x, y, colorType))
    }

    private fun finishRun(victory: Boolean) {
        if (stageMechanic == StoryStageMechanic.ASH_STORM_SURVIVE_GATE) {
            stageObjectiveCompleted = victory && gateHp >= gateMaxHp * 0.60f
        }
        val objectiveShardBonus = if (victory && stageObjectiveCompleted && stageMechanic != StoryStageMechanic.NONE) 15f else 0f
        val baseShards = (kills * 0.60f + currentWave * 8f + (if (victory) 30f else 6f)) * sector.rewardMultiplier + objectiveShardBonus
        val greedMult = 1f + vitGreedRank * 0.08f
        emitSound(if (victory) SoundEvent.VICTORY else SoundEvent.DEFEAT)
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
            locationName = arenaTheme.titleRu,
            storyStageNumber = sector.storyStageNumber,
            stageObjectiveCompleted = stageObjectiveCompleted
        )
    }
}
