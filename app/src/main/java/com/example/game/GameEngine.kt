package com.example.game

import com.example.data.CombatAspect
import com.example.data.SectorConfig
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
    WRAITH("Пепельный Скиталец", 52f, 0.085f, 14f, 45, 0.024f),
    BRUTE("Железный Страж", 145f, 0.048f, 24f, 95, 0.033f),
    MARKSMAN("Хроно-Стрелок", 64f, 0.056f, 16f, 75, 0.025f),
    STALKER("Теневой Прыгун", 46f, 0.125f, 18f, 65, 0.022f),
    BOSS("Повелитель Врат", 680f, 0.036f, 38f, 600, 0.048f)
}

data class PlacedSentry(
    val id: Int,
    val type: SentryType,
    val lane: Int,
    val col: Int,
    val x: Float,
    val y: Float,
    var hp: Float,
    val maxHp: Float,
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
    val maxHp: Float,
    var attackCooldown: Float = 0.8f,
    var chillTimer: Float = 0f,
    var aimTelegraph: Float = 0f,
    var hitFlash: Float = 0f,
    var jumpCooldown: Float = 2.8f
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
    val durationSec: Int
)

class GameSimulation(
    val sector: SectorConfig,
    val profile: WardenProfile
) {
    val aspect: CombatAspect = profile.aspectEnum()
    private val bladeTier = profile.bladeLevel.toInt().coerceIn(1, 10)
    private val chronoTier = profile.chronoLevel.toInt().coerceIn(1, 10)
    private val wardTier = profile.wardLevel.toInt().coerceIn(1, 10)
    private val vitalityTier = profile.vitalityLevel.toInt().coerceIn(1, 10)

    private var nextEntityId = 1

    // Warden state
    var playerX = 0.22f
    var playerY = 0.50f
    var facingAngle = 0f
    var playerMaxHp = 120f + (vitalityTier - 1) * 18f
    var playerHp = playerMaxHp
    var dashCooldown = 0f
    val dashMaxCooldown = 1.65f
    var dashActiveTimer = 0f
    var dashVx = 0f
    var dashVy = 0f
    var attackCooldown = 0f
    var playerHitFlash = 0f

    // Chrono-Shift (Time Recoil!)
    var chronoEnergy = 65f
    val chronoMaxEnergy = 100f
    var chronoActive = false

    // Soul Nova (Diablo AoE blast)
    var novaCharge = 35f
    val novaMaxCharge = 100f

    // Gate & Economy (PvZ)
    var gateMaxHp = 220f + (vitalityTier - 1) * 32f
    var gateHp = gateMaxHp
    var essence = 110 + (wardTier - 1) * 12 + if (aspect == CombatAspect.OBELISK) 35 else 0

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

    // Visual juice
    var screenShake = 0f
    var autoFireEnabled = true

    // Input vector
    var moveInputX = 0f
    var moveInputY = 0f

    // Active entities
    val sentries = mutableListOf<PlacedSentry>()
    val enemies = mutableListOf<EnemyUnit>()
    val projectiles = mutableListOf<Projectile>()
    val orbs = mutableListOf<EssenceOrb>()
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

    fun toggleChrono(): Boolean {
        if (chronoActive) {
            chronoActive = false
            return false
        }
        if (chronoEnergy >= 22f) {
            chronoActive = true
            shockwaves.add(ShockwaveEffect(playerX, playerY, 0.24f, colorType = 1))
            addCallout("ХРОНО-СДВИГ!", playerX, playerY - 0.05f, colorType = 1)
            return true
        }
        return false
    }

    fun triggerDash() {
        if (dashCooldown > 0f || dashActiveTimer > 0f) return
        val dirX: Float
        val dirY: Float
        val mag = hypot(moveInputX, moveInputY)
        if (mag > 0.15f) {
            dirX = moveInputX / mag
            dirY = moveInputY / mag
        } else {
            dirX = cos(facingAngle)
            dirY = sin(facingAngle)
        }
        dashVx = dirX * 0.92f
        dashVy = dirY * 0.92f
        dashActiveTimer = 0.17f
        dashCooldown = dashMaxCooldown
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.09f, colorType = 1))
    }

    fun triggerNova() {
        if (novaCharge < novaMaxCharge) return
        novaCharge = 0f
        screenShake = max(screenShake, 0.018f)
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.38f, colorType = 0))
        shockwaves.add(ShockwaveEffect(playerX, playerY, 0.26f, colorType = 3))
        addCallout("СВЕРХНОВА ДУШ!", playerX, playerY - 0.07f, colorType = 0)

        val novaDmg = (78f + bladeTier * 14f) * (if (chronoActive) 1.35f else 1f)
        val radius = 0.34f
        val snapshot = enemies.toList()
        for (enemy in snapshot) {
            val d = hypot(enemy.x - playerX, enemy.y - playerY)
            if (d <= radius) {
                damageEnemy(enemy, novaDmg, knockback = 0.045f, isCrit = true)
            }
        }
        // Vaporize nearby enemy projectiles (Time Recoil defense!)
        projectiles.removeAll { p ->
            !p.fromPlayer && hypot(p.x - playerX, p.y - playerY) <= radius
        }
    }

    fun triggerPrimaryAttack() {
        if (attackCooldown > 0f) return
        val baseRate = if (aspect == CombatAspect.REAPER) 0.28f else 0.32f
        attackCooldown = if (chronoActive) baseRate * 0.78f else baseRate

        val target = findNearestEnemy(playerX, playerY)
        val angle = if (target != null) {
            atan2(target.y - playerY, target.x - playerX)
        } else {
            facingAngle
        }
        facingAngle = angle

        val meleeDamage = (30f + (bladeTier - 1) * 7f) *
            (if (aspect == CombatAspect.REAPER) 1.30f else 1f) *
            (if (chronoActive) 1.55f else 1f)
        val slashRadius = if (aspect == CombatAspect.REAPER) 0.155f else 0.13f

        slashes.add(
            SlashArcEffect(
                x = playerX + cos(angle) * 0.03f,
                y = playerY + sin(angle) * 0.03f,
                angleRad = angle,
                radius = slashRadius,
                isChrono = chronoActive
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
                    damageEnemy(enemy, meleeDamage, knockback = 0.022f, isCrit = chronoActive)
                    hitAnyMelee = true
                }
            }
        }

        // Fire spectral bolt along aim angle so ranged combat feels crisp too!
        val boltDmg = (20f + (bladeTier - 1) * 5f) *
            (if (chronoActive) 1.50f else 1f)
        val boltSpeed = 0.68f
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
                colorType = if (chronoActive) 1 else 0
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
                sentries.remove(existing)
                val refund = (existing.type.essenceCost * 0.6f).toInt()
                essence += refund
                addCallout("+$refund эссенции", existing.x, existing.y, colorType = 1)
                shockwaves.add(ShockwaveEffect(existing.x, existing.y, 0.07f, colorType = 1))
                return true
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
        val hpBonus = 1f + (wardTier - 1) * 0.12f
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
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedSec += dt

        // Chrono drain / recharge
        val drainRate = when {
            aspect == CombatAspect.CHRONO -> 13.5f - (chronoTier - 1) * 0.55f
            else -> 19.5f - (chronoTier - 1) * 0.7f
        }.coerceAtLeast(7f)

        if (chronoActive) {
            chronoEnergy = (chronoEnergy - drainRate * dt).coerceAtLeast(0f)
            if (chronoEnergy <= 0.1f) {
                chronoActive = false
            }
        } else {
            val regen = 4.2f + (chronoTier - 1) * 0.6f
            chronoEnergy = (chronoEnergy + regen * dt).coerceAtMost(chronoMaxEnergy)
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

        // Player cooldowns & movement
        dashCooldown = (dashCooldown - dt).coerceAtLeast(0f)
        attackCooldown = (attackCooldown - playerDt).coerceAtLeast(0f)

        if (dashActiveTimer > 0f) {
            dashActiveTimer -= dt
            playerX = (playerX + dashVx * dt).coerceIn(GATE_LINE_X + 0.02f, 0.94f)
            playerY = (playerY + dashVy * dt).coerceIn(0.06f, 0.94f)
            dashGhosts.add(DashGhost(playerX, playerY))
            if (aspect == CombatAspect.REAPER) {
                for (enemy in enemies.toList()) {
                    if (hypot(enemy.x - playerX, enemy.y - playerY) <= 0.055f) {
                        damageEnemy(enemy, (26f + bladeTier * 4f) * dt * 8f, knockback = 0.01f, isCrit = false)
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

        // Magnetize & collect Essence orbs
        val orbIter = orbs.iterator()
        while (orbIter.hasNext()) {
            val orb = orbIter.next()
            orb.life -= dt
            val dist = hypot(playerX - orb.x, playerY - orb.y)
            if (dist < 0.16f) {
                val pull = 0.52f * dt
                val angle = atan2(playerY - orb.y, playerX - orb.x)
                orb.x += cos(angle) * pull
                orb.y += sin(angle) * pull
            }
            if (dist < 0.042f) {
                if (orb.healsPlayer) {
                    playerHp = (playerHp + orb.amount).coerceAtMost(playerMaxHp)
                    addCallout("+${orb.amount} HP", orb.x, orb.y, colorType = 3)
                } else {
                    essence += orb.amount
                    addCallout("+${orb.amount}", orb.x, orb.y, colorType = 1)
                }
                orbIter.remove()
            } else if (orb.life <= 0f) {
                orbIter.remove()
            }
        }

        // Update Sentries
        val wardMult = (1f + (wardTier - 1) * 0.15f) * if (aspect == CombatAspect.OBELISK) 1.25f else 1f
        val sentryIter = sentries.iterator()
        while (sentryIter.hasNext()) {
            val s = sentryIter.next()
            if (s.hp <= 0f) {
                shockwaves.add(ShockwaveEffect(s.x, s.y, 0.07f, colorType = 2))
                sentryIter.remove()
                continue
            }
            s.pulseAnim = (s.pulseAnim + dt * 2.5f) % (2f * PI.toFloat())
            s.cooldown -= dt * (if (chronoActive) 1.15f else 1f)
            if (s.cooldown <= 0f) {
                when (s.type) {
                    SentryType.HARVESTER -> {
                        s.cooldown = 5.8f
                        orbs.add(
                            EssenceOrb(
                                id = nextEntityId++,
                                x = s.x + (Random.nextFloat() - 0.5f) * 0.04f,
                                y = s.y + (Random.nextFloat() - 0.5f) * 0.04f,
                                amount = (25 * (1f + (wardTier - 1) * 0.08f)).toInt()
                            )
                        )
                        shockwaves.add(ShockwaveEffect(s.x, s.y, 0.06f, colorType = 1))
                    }
                    SentryType.FROST_OBELISK -> {
                        val hasTarget = enemies.any { it.lane == s.lane && it.x > s.x - 0.05f }
                        if (hasTarget) {
                            s.cooldown = 1.25f
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = true,
                                    x = s.x + 0.02f,
                                    y = s.y,
                                    vx = 0.50f,
                                    vy = 0f,
                                    damage = 19f * wardMult,
                                    chills = true,
                                    colorType = 1
                                )
                            )
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.EMBER_BALLISTA -> {
                        val hasTarget = enemies.any { it.lane == s.lane && it.x > s.x - 0.05f }
                        if (hasTarget) {
                            s.cooldown = 1.05f
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = true,
                                    x = s.x + 0.025f,
                                    y = s.y,
                                    vx = 0.78f,
                                    vy = 0f,
                                    damage = 31f * wardMult,
                                    piercing = true,
                                    colorType = 2
                                )
                            )
                        } else {
                            s.cooldown = 0.25f
                        }
                    }
                    SentryType.VOID_MONOLITH -> {
                        val nearby = enemies.filter { hypot(it.x - s.x, it.y - s.y) <= 0.25f }
                        if (nearby.isNotEmpty()) {
                            s.cooldown = 1.85f
                            shockwaves.add(ShockwaveEffect(s.x, s.y, 0.25f, colorType = 3))
                            for (e in nearby) {
                                damageEnemy(e, 38f * wardMult, knockback = 0.015f, isCrit = false)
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
                        if (p.chills) enemy.chillTimer = 2.6f
                        damageEnemy(enemy, p.damage, knockback = 0.008f, isCrit = chronoActive)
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
                if (dashActiveTimer <= 0f && hypot(playerX - p.x, playerY - p.y) <= 0.032f) {
                    damagePlayer(p.damage)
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

        // Spawn wave enemies
        if (waveEnemiesRemainingToSpawn > 0) {
            spawnTimer -= worldDt
            if (spawnTimer <= 0f) {
                spawnWaveEnemy()
                waveEnemiesRemainingToSpawn--
                val baseInterval = (1.55f - currentWave * 0.08f).coerceAtLeast(0.55f)
                spawnTimer = baseInterval + Random.nextFloat() * 0.5f
            }
        } else if (enemies.isEmpty()) {
            if (currentWave >= sector.wavesCount) {
                finishRun(victory = true)
                return
            } else {
                if (betweenWaveTimer <= 0f) {
                    betweenWaveTimer = 2.6f
                    essence += 30
                    addCallout("ВОЛНА $currentWave ОТРАЖЕНА!", 0.45f, 0.25f, colorType = 3)
                } else {
                    betweenWaveTimer -= dt
                    if (betweenWaveTimer <= 0f) {
                        startWave(currentWave + 1)
                    }
                }
            }
        }

        // Update Enemies
        for (enemy in enemies.toList()) {
            if (enemy.hp <= 0f) continue
            if (enemy.hitFlash > 0f) enemy.hitFlash = (enemy.hitFlash - dt).coerceAtLeast(0f)
            if (enemy.chillTimer > 0f) enemy.chillTimer = (enemy.chillTimer - worldDt).coerceAtLeast(0f)
            val chillMult = if (enemy.chillTimer > 0f) 0.52f else 1f
            enemy.attackCooldown = (enemy.attackCooldown - worldDt).coerceAtLeast(0f)

            val distToPlayer = hypot(playerX - enemy.x, playerY - enemy.y)
            val blockingSentry = sentries.firstOrNull {
                it.lane == enemy.lane && enemy.x - it.x in -0.02f..0.055f
            }

            if (enemy.kind == EnemyKind.MARKSMAN || enemy.kind == EnemyKind.BOSS) {
                val desiredStopX = if (enemy.kind == EnemyKind.BOSS) 0.72f else 0.56f
                if (enemy.x > desiredStopX && blockingSentry == null) {
                    enemy.x -= enemy.kind.speed * chillMult * worldDt
                } else {
                    // Telegraph and fire ranged shot toward Warden or Gate!
                    if (enemy.attackCooldown <= 0.65f) {
                        enemy.aimTelegraph = 1f
                    }
                    if (enemy.attackCooldown <= 0f) {
                        enemy.aimTelegraph = 0f
                        enemy.attackCooldown = if (enemy.kind == EnemyKind.BOSS) 1.55f else 2.25f
                        val aimAngle = atan2(playerY - enemy.y, playerX - enemy.x)
                        val shots = if (enemy.kind == EnemyKind.BOSS) listOf(-0.22f, 0f, 0.22f) else listOf(0f)
                        for (offset in shots) {
                            val a = aimAngle + offset
                            projectiles.add(
                                Projectile(
                                    id = nextEntityId++,
                                    fromPlayer = false,
                                    x = enemy.x - 0.02f,
                                    y = enemy.y,
                                    vx = cos(a) * 0.34f,
                                    vy = sin(a) * 0.34f,
                                    damage = enemy.kind.damage,
                                    colorType = 3
                                )
                            )
                        }
                    }
                }
            } else {
                // Stalker lane leap ability
                if (enemy.kind == EnemyKind.STALKER) {
                    enemy.jumpCooldown -= worldDt
                    if (enemy.jumpCooldown <= 0f && enemy.x > 0.25f) {
                        enemy.jumpCooldown = 3.2f
                        enemy.x = (enemy.x - 0.09f).coerceAtLeast(GATE_LINE_X + 0.04f)
                        shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.06f, colorType = 2))
                    }
                }

                when {
                    distToPlayer <= enemy.kind.radiusNorm + 0.032f -> {
                        if (enemy.attackCooldown <= 0f) {
                            enemy.attackCooldown = 0.95f
                            if (dashActiveTimer <= 0f) {
                                damagePlayer(enemy.kind.damage)
                            }
                        }
                    }
                    blockingSentry != null -> {
                        if (enemy.attackCooldown <= 0f) {
                            enemy.attackCooldown = 1.0f
                            blockingSentry.hp -= enemy.kind.damage
                            spawnSparks(blockingSentry.x, blockingSentry.y, 2, 4)
                        }
                    }
                    enemy.x <= GATE_LINE_X + 0.015f -> {
                        if (enemy.attackCooldown <= 0f) {
                            enemy.attackCooldown = 1.05f
                            damageGate(enemy.kind.damage)
                        }
                    }
                    else -> {
                        // Slightly drift toward player if very close, otherwise march along lane
                        val laneY = laneCenterY(enemy.lane)
                        val targetY = if (distToPlayer < 0.18f) playerY else laneY
                        val dy = targetY - enemy.y
                        enemy.x -= enemy.kind.speed * chillMult * worldDt
                        enemy.y += dy.coerceIn(-0.04f, 0.04f) * 3f * worldDt
                    }
                }
            }
        }

        // Update visual effects
        updateVisualEffects(dt)

        if (gateHp <= 0f || playerHp <= 0f) {
            finishRun(victory = false)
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
        waveEnemiesRemainingToSpawn = 5 + wave * 3
        spawnTimer = 0.8f
    }

    private fun spawnWaveEnemy() {
        val lane = Random.nextInt(ARENA_LANES)
        val kind = when {
            currentWave == sector.wavesCount && waveEnemiesRemainingToSpawn == 1 -> EnemyKind.BOSS
            currentWave >= 4 && Random.nextFloat() < 0.20f -> EnemyKind.STALKER
            currentWave >= 3 && Random.nextFloat() < 0.26f -> EnemyKind.MARKSMAN
            currentWave >= 2 && Random.nextFloat() < 0.25f -> EnemyKind.BRUTE
            else -> EnemyKind.WRAITH
        }
        val hpScale = sector.difficultyMultiplier * (1f + (currentWave - 1) * 0.14f)
        enemies.add(
            EnemyUnit(
                id = nextEntityId++,
                kind = kind,
                lane = lane,
                x = 0.96f + Random.nextFloat() * 0.04f,
                y = laneCenterY(lane),
                hp = kind.baseHp * hpScale,
                maxHp = kind.baseHp * hpScale
            )
        )
    }

    private fun damageEnemy(enemy: EnemyUnit, amount: Float, knockback: Float, isCrit: Boolean) {
        enemy.hp -= amount
        enemy.hitFlash = 0.14f
        enemy.x = (enemy.x + knockback).coerceAtMost(0.95f)
        spawnSparks(enemy.x, enemy.y, colorType = if (isCrit) 1 else 0, count = if (isCrit) 7 else 4)

        val dmgText = if (isCrit) "${amount.toInt()}!" else "${amount.toInt()}"
        addCallout(dmgText, enemy.x, enemy.y - 0.025f, colorType = if (isCrit) 1 else 0)

        if (enemy.hp <= 0f) {
            enemies.remove(enemy)
            kills += 1
            if (chronoActive) chronoKills += 1
            comboCount += 1
            comboTimer = 3.2f
            val comboMult = 1f + (comboCount.coerceAtMost(12) * 0.05f)
            val chronoBonus = if (chronoActive) 1.5f else 1f
            score += (enemy.kind.scoreValue * comboMult * chronoBonus).toInt()
            chronoEnergy = (chronoEnergy + 9f).coerceAtMost(chronoMaxEnergy)
            novaCharge = (novaCharge + 10f).coerceAtMost(novaMaxCharge)
            shockwaves.add(ShockwaveEffect(enemy.x, enemy.y, 0.075f, colorType = if (chronoActive) 1 else 0))

            // Drop essence or healing shard
            val dropHeal = playerHp < playerMaxHp * 0.72f && Random.nextFloat() < 0.22f
            orbs.add(
                EssenceOrb(
                    id = nextEntityId++,
                    x = enemy.x,
                    y = enemy.y,
                    amount = if (dropHeal) 22 else if (enemy.kind == EnemyKind.BOSS) 60 else 14,
                    healsPlayer = dropHeal
                )
            )
        }
    }

    private fun damagePlayer(amount: Float) {
        playerHp = (playerHp - amount).coerceAtLeast(0f)
        playerHitFlash = 0.22f
        screenShake = max(screenShake, 0.012f)
        addCallout("-${amount.toInt()}", playerX, playerY - 0.04f, colorType = 2)
    }

    private fun damageGate(amount: Float) {
        gateHp = (gateHp - amount).coerceAtLeast(0f)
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
        val baseShards = (kills * 1.4f + currentWave * 16f + (if (victory) 65f else 15f)) * sector.rewardMultiplier
        finishedSummary = RunSummary(
            victory = victory,
            waveReached = currentWave,
            score = score,
            kills = kills,
            chronoKills = chronoKills,
            sentriesBuilt = sentriesBuilt,
            shardsEarned = baseShards.toInt().coerceAtLeast(10),
            durationSec = elapsedSec.toInt().coerceAtLeast(1)
        )
    }
}
