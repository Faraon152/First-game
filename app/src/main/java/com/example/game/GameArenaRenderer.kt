package com.example.game

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import com.example.data.ArenaTheme
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.StoryStageMechanic
import com.example.ui.theme.BorderRune
import com.example.ui.theme.CharcoalStone
import com.example.ui.theme.ChronoViolet
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.JadeSoul
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentIvory
import com.example.ui.theme.SpectralCyan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal class ArenaRenderCache {
    var lastTheme: ArenaTheme? = null
    var lastChrono: Boolean = false
    var lastW: Float = -1f
    var lastH: Float = -1f
    var floorBrush: Brush? = null
    var vignetteBrush: Brush? = null
    val diamondPath = Path()
    val hexPath = Path()
    val cloakPath = Path()
}

internal fun DrawScope.renderArena(
    sim: GameSimulation,
    placementHighlighted: Boolean,
    reclaimMode: Boolean,
    inspectedSentryId: Int?,
    joystickAnchor: Offset?,
    joystickKnob: Offset?,
    textPaint: Paint,
    cache: ArenaRenderCache = ArenaRenderCache()
) {
    val w = size.width
    val h = size.height

    val shakeX = if (sim.screenShake > 0f) (Random.nextFloat() - 0.5f) * w * sim.screenShake else 0f
    val shakeY = if (sim.screenShake > 0f) (Random.nextFloat() - 0.5f) * h * sim.screenShake else 0f
    fun px(nx: Float) = nx * w + shakeX
    fun py(ny: Float) = ny * h + shakeY

    // 1. Cached Procedural Arena Biome Floor Gradient & Ambient Drifting Embers
    if (cache.floorBrush == null || cache.lastTheme != sim.arenaTheme || cache.lastChrono != sim.chronoActive || cache.lastW != w) {
        val themeColors = when {
            sim.chronoActive -> listOf(Color(0xFF091526), Color(0xFF0E1729), Color(0xFF19112A))
            else -> when (sim.arenaTheme) {
                ArenaTheme.ASH_BASTION -> listOf(Color(0xFF101119), Color(0xFF1A1622), Color(0xFF261317))
                ArenaTheme.CHRONO_CRYPT -> listOf(Color(0xFF0B1420), Color(0xFF111C2D), Color(0xFF171A32))
                ArenaTheme.CRIMSON_RIFT -> listOf(Color(0xFF170D12), Color(0xFF211116), Color(0xFF2E1118))
                ArenaTheme.FROST_KEEP -> listOf(Color(0xFF0C1722), Color(0xFF132433), Color(0xFF182A3A))
                ArenaTheme.VOID_SANCTUM -> listOf(Color(0xFF110B1E), Color(0xFF19122E), Color(0xFF241336))
            }
        }
        cache.floorBrush = Brush.horizontalGradient(colors = themeColors, startX = 0f, endX = w)
        cache.lastTheme = sim.arenaTheme
        cache.lastChrono = sim.chronoActive
        cache.lastW = w
    }
    cache.floorBrush?.let { drawRect(brush = it) }

    val decalTint = when (sim.arenaTheme) {
        ArenaTheme.ASH_BASTION -> MoltenAmber.copy(alpha = 0.09f)
        ArenaTheme.CHRONO_CRYPT -> SpectralCyan.copy(alpha = 0.10f)
        ArenaTheme.CRIMSON_RIFT -> CrimsonEmber.copy(alpha = 0.10f)
        ArenaTheme.FROST_KEEP -> Color(0xFF7CE8FF).copy(alpha = 0.10f)
        ArenaTheme.VOID_SANCTUM -> ChronoViolet.copy(alpha = 0.12f)
    }
    for (decal in sim.arenaDecals) {
        val dc = Offset(px(decal.x), py(decal.y))
        val dr = decal.size * minOf(w, h)
        when (decal.variant) {
            0 -> drawCircle(color = decalTint, radius = dr, center = dc, style = Stroke(width = 1.6f))
            1 -> drawLine(
                color = decalTint,
                start = Offset(dc.x - dr, dc.y - dr * 0.4f),
                end = Offset(dc.x + dr, dc.y + dr * 0.4f),
                strokeWidth = 2f
            )
            else -> drawCircle(color = decalTint, radius = dr * 0.48f, center = dc)
        }
    }

    // Living Ambient Motes drifting slowly across the arena
    val moteBaseColor = when {
        sim.chronoActive -> SpectralCyan
        sim.arenaTheme == ArenaTheme.FROST_KEEP -> Color(0xFF9DF2FF)
        sim.arenaTheme == ArenaTheme.VOID_SANCTUM -> ChronoViolet
        else -> MoltenAmber
    }
    for (i in 0 until 16) {
        val seed = i * 0.37f
        val mx = ((seed * 1.9f + sim.elapsedSec * (0.018f + (i % 3) * 0.008f)) % 1.0f)
        val my = ((seed * 2.7f + sin(sim.elapsedSec * 0.8f + i) * 0.04f) % 1.0f).let { if (it < 0f) it + 1f else it }
        val pulse = 0.20f + 0.15f * sin(sim.elapsedSec * 2.2f + i)
        drawCircle(
            color = moteBaseColor.copy(alpha = pulse.coerceIn(0.05f, 0.35f)),
            radius = (2.2f + (i % 3) * 1.1f),
            center = Offset(mx * w, my * h)
        )
    }

    // 2. Lane conduits, procedural tile modifiers & tactical grid pedestals
    val cellW = (GRID_RIGHT - GRID_LEFT) / ARENA_COLS
    val cellH = (GRID_BOTTOM - GRID_TOP) / ARENA_LANES
    val lanePulseAlpha = 0.16f + 0.08f * sin(sim.elapsedSec * 2.8f)

    for (lane in 0 until ARENA_LANES) {
        val cy = py(sim.laneCenterY(lane))
        drawLine(
            color = if (sim.chronoActive) SpectralCyan.copy(alpha = lanePulseAlpha + 0.06f) else BorderRune.copy(alpha = 0.38f),
            start = Offset(px(GATE_LINE_X), cy),
            end = Offset(px(0.98f), cy),
            strokeWidth = 2.2f
        )

        for (col in 0 until ARENA_COLS) {
            val left = px(GRID_LEFT + col * cellW)
            val top = py(GRID_TOP + lane * cellH)
            val tileW = cellW * w
            val tileH = cellH * h
            val occupant = sim.sentries.firstOrNull { it.lane == lane && it.col == col }
            val occupied = occupant != null
            val tileMod = sim.tileModifierAt(lane, col)

            val tileColor = when {
                occupant != null && occupant.id == inspectedSentryId -> MoltenAmber.copy(alpha = 0.24f)
                reclaimMode && occupied -> CrimsonEmber.copy(alpha = 0.22f)
                placementHighlighted && !occupied -> SpectralCyan.copy(alpha = 0.14f)
                tileMod == TileModifierKind.POWER_RUNE -> MoltenAmber.copy(alpha = 0.16f)
                tileMod == TileModifierKind.HASTE_CONDUIT -> SpectralCyan.copy(alpha = 0.15f)
                tileMod == TileModifierKind.CURSED_STONE -> CrimsonEmber.copy(alpha = 0.15f)
                (lane + col) % 2 == 0 -> CharcoalStone.copy(alpha = 0.45f)
                else -> ObsidianSurface.copy(alpha = 0.45f)
            }
            drawRoundRect(
                color = tileColor,
                topLeft = Offset(left + 3f, top + 3f),
                size = Size(tileW - 6f, tileH - 6f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            if (tileMod != null && !occupied) {
                val tc = Offset(left + tileW / 2f, top + tileH / 2f)
                val tr = minOf(tileW, tileH) * 0.24f
                val modColor = when (tileMod) {
                    TileModifierKind.POWER_RUNE -> MoltenAmber
                    TileModifierKind.HASTE_CONDUIT -> SpectralCyan
                    TileModifierKind.CURSED_STONE -> CrimsonEmber
                }
                drawCircle(
                    color = modColor.copy(alpha = 0.50f),
                    radius = tr,
                    center = tc,
                    style = Stroke(width = 2f)
                )
                drawCircle(color = modColor.copy(alpha = 0.34f), radius = tr * 0.42f, center = tc)
            }
            if (placementHighlighted || (occupant != null && occupant.id == inspectedSentryId) || tileMod != null) {
                drawRoundRect(
                    color = when {
                        occupant != null && occupant.id == inspectedSentryId -> MoltenAmber
                        reclaimMode && occupied -> CrimsonEmber.copy(alpha = 0.65f)
                        placementHighlighted && !occupied -> SpectralCyan.copy(alpha = 0.55f)
                        tileMod == TileModifierKind.POWER_RUNE -> MoltenAmber.copy(alpha = 0.48f)
                        tileMod == TileModifierKind.HASTE_CONDUIT -> SpectralCyan.copy(alpha = 0.48f)
                        tileMod == TileModifierKind.CURSED_STONE -> CrimsonEmber.copy(alpha = 0.48f)
                        else -> BorderRune.copy(alpha = 0.25f)
                    },
                    topLeft = Offset(left + 3f, top + 3f),
                    size = Size(tileW - 6f, tileH - 6f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = if (occupant?.id == inspectedSentryId) 3f else 2f)
                )
            }
        }
    }

    // 3. Left Joystick Sanctuary Zone & Obsidian Gate Barrier
    val gateX = px(GATE_LINE_X)
    drawRect(
        color = ObsidianVoid.copy(alpha = 0.36f),
        topLeft = Offset(0f, 0f),
        size = Size(gateX, h)
    )
    drawCircle(
        color = SpectralCyan.copy(alpha = 0.10f),
        radius = minOf(gateX * 0.42f, h * 0.14f),
        center = Offset(gateX * 0.48f, h * 0.56f),
        style = Stroke(width = 1.6f)
    )
    drawCircle(
        color = SpectralCyan.copy(alpha = 0.16f),
        radius = minOf(gateX * 0.16f, h * 0.055f),
        center = Offset(gateX * 0.48f, h * 0.56f)
    )
    val gateGlowAlpha = 0.32f + 0.12f * sin(sim.elapsedSec * 3.5f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, MoltenAmber.copy(alpha = gateGlowAlpha)),
            startX = gateX * 0.35f,
            endX = gateX
        ),
        topLeft = Offset(0f, 0f),
        size = Size(gateX, h)
    )
    drawLine(
        color = MoltenAmber.copy(alpha = 0.90f),
        start = Offset(gateX, 0f),
        end = Offset(gateX, h),
        strokeWidth = 5f
    )
    // Animated drifting barrier runes along the Gate line
    for (rIdx in 0 until 6) {
        val ry = ((rIdx / 6f + sim.elapsedSec * 0.06f) % 1.0f) * h
        val rAlpha = 0.35f + 0.30f * sin(sim.elapsedSec * 3.0f + rIdx)
        drawCircle(
            color = (if (sim.chronoActive) SpectralCyan else MoltenAmber).copy(alpha = rAlpha.coerceIn(0.1f, 0.75f)),
            radius = 4.2f,
            center = Offset(gateX, ry)
        )
    }

    // Optional Ash Storm diagonal ember wind streaks (Stage 9)
    if (sim.stageMechanic == StoryStageMechanic.ASH_STORM_SURVIVE_GATE) {
        for (i in 0 until 10) {
            val sx = (1.0f - ((sim.elapsedSec * 0.28f + i * 0.13f) % 1.15f)) * w
            val sy = ((i * 0.19f + sim.elapsedSec * 0.09f) % 1.0f) * h
            drawLine(
                color = EmberGlow.copy(alpha = 0.28f),
                start = Offset(sx, sy),
                end = Offset(sx - w * 0.045f, sy + h * 0.03f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
    }

    // 4. Boss Meteor Strike Telegraphs
    for (meteor in sim.meteorStrikes) {
        val mc = Offset(px(meteor.x), py(meteor.y))
        val mr = meteor.radius * minOf(w, h)
        val frac = (1f - meteor.timer / meteor.maxTimer).coerceIn(0f, 1f)
        drawCircle(color = CrimsonEmber.copy(alpha = 0.16f + frac * 0.24f), radius = mr, center = mc)
        drawCircle(color = CrimsonEmber, radius = mr, center = mc, style = Stroke(width = 2.5f))
        drawCircle(color = EmberGlow.copy(alpha = 0.85f), radius = mr * frac, center = mc, style = Stroke(width = 2.5f))
    }

    // 5. Placed Ash Mines (Traps)
    for (trap in sim.traps) {
        val tc = Offset(px(trap.x), py(trap.y))
        val tr = minOf(w, h) * 0.026f
        val armed = trap.armTimer <= 0f
        drawCircle(
            color = if (armed) CrimsonEmber.copy(alpha = 0.25f) else MistAmberAlpha,
            radius = tr * 1.4f,
            center = tc
        )
        drawCircle(color = CharcoalStone, radius = tr, center = tc)
        drawCircle(
            color = if (armed) CrimsonEmber else MoltenAmber,
            radius = tr,
            center = tc,
            style = Stroke(width = 2.5f)
        )
        drawCircle(
            color = if (armed) EmberGlow else Color.Gray,
            radius = tr * 0.42f,
            center = tc
        )
    }

    // 6. Warden Lantern Dynamic Ambient Glow & Enlarged Essence Collection Aura
    val playerCenter = if (sim.isWardenDead) Offset(px(0.28f), py(0.50f)) else Offset(px(sim.playerX), py(sim.playerY))
    if (!sim.isWardenDead) {
        drawCircle(
            color = SpectralCyan.copy(alpha = 0.06f),
            radius = sim.orbMagnetRadius * minOf(w, h) * 0.45f,
            center = playerCenter,
            style = Stroke(width = 1.2f)
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                when {
                    sim.isWardenDead -> CrimsonEmber.copy(alpha = 0.24f)
                    sim.chronoActive -> SpectralCyan.copy(alpha = 0.26f)
                    else -> MoltenAmber.copy(alpha = 0.26f)
                },
                Color.Transparent
            ),
            center = playerCenter,
            radius = w * 0.19f
        ),
        center = playerCenter,
        radius = w * 0.19f
    )

    // 7. Essence Orbs & Collectible Power-Up Runes
    for (orb in sim.orbs) {
        val c = Offset(px(orb.x), py(orb.y))
        val orbColor = if (orb.healsPlayer) JadeSoul else SpectralCyan
        drawCircle(color = orbColor.copy(alpha = 0.28f), radius = w * 0.022f, center = c)
        drawCircle(color = orbColor, radius = w * 0.011f, center = c)
    }

    for (drop in sim.powerUpDrops) {
        val c = Offset(px(drop.x), py(drop.y))
        val bob = 1f + sin(drop.pulsePhase) * 0.12f
        val r = minOf(w, h) * 0.026f * bob
        val pColor = when (drop.type) {
            PowerUpType.RAPID_FIRE -> MoltenAmber
            PowerUpType.POWER_SURGE -> CrimsonEmber
            PowerUpType.CHRONO_SURGE -> SpectralCyan
            PowerUpType.GATE_AEGIS -> JadeSoul
            PowerUpType.ESSENCE_BURST -> Color(0xFF74F2CE)
        }
        drawCircle(color = pColor.copy(alpha = 0.26f), radius = r * 1.65f, center = c)
        drawCircle(color = ObsidianVoid, radius = r, center = c)
        drawCircle(color = pColor, radius = r, center = c, style = Stroke(width = 2.8f))
        drawCircle(color = ParchmentIvory, radius = r * 0.42f, center = c)
        val shortLabel = when (drop.type) {
            PowerUpType.RAPID_FIRE -> "x2 СКОР"
            PowerUpType.POWER_SURGE -> "УРОН+"
            PowerUpType.CHRONO_SURGE -> "ХРОНО+"
            PowerUpType.GATE_AEGIS -> "ЩИТ+"
            PowerUpType.ESSENCE_BURST -> "+35 ЭСС"
        }
        textPaint.color = pColor.toArgb()
        textPaint.textSize = 10.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText(shortLabel, c.x, c.y - r - 5f, textPaint)
    }

    // 7b. Interactive Story Stage Objects (Chrono Crystals, Rift Beacons, Blood Totems, Reality Pylons)
    for (obj in sim.interactiveObjects) {
        val oc = Offset(px(obj.x), py(obj.y))
        val pulse = 1f + sin(obj.pulsePhase) * 0.14f
        val r = minOf(w, h) * 0.033f * pulse
        val (oColor, shortTag) = when (obj.kind) {
            ArenaInteractiveKind.CHRONO_CRYSTAL -> SpectralCyan to "КРИСТАЛЛ"
            ArenaInteractiveKind.RIFT_BEACON -> ChronoViolet to "МАЯК"
            ArenaInteractiveKind.BLOOD_TOTEM -> CrimsonEmber to "ТОТЕМ!"
            ArenaInteractiveKind.REALITY_PYLON -> MoltenAmber to "ЯКОРЬ"
        }
        drawCircle(color = oColor.copy(alpha = 0.22f), radius = r * 1.65f, center = oc)
        drawCircle(color = ObsidianVoid.copy(alpha = 0.85f), radius = r, center = oc)
        cache.diamondPath.reset()
        cache.diamondPath.moveTo(oc.x, oc.y - r * 1.1f)
        cache.diamondPath.lineTo(oc.x + r * 0.95f, oc.y)
        cache.diamondPath.lineTo(oc.x, oc.y + r * 1.1f)
        cache.diamondPath.lineTo(oc.x - r * 0.95f, oc.y)
        cache.diamondPath.close()
        drawPath(path = cache.diamondPath, color = oColor.copy(alpha = 0.35f))
        drawPath(path = cache.diamondPath, color = oColor, style = Stroke(width = 3f))
        drawCircle(color = ParchmentIvory, radius = r * 0.32f, center = oc)
        textPaint.color = oColor.toArgb()
        textPaint.textSize = 10.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText(shortTag, oc.x, oc.y - r - 6f, textPaint)
    }

    // 8. Placed Sentries (all 8 types, equipped skin, freeze/sun buff rings, upgrade pips)
    for (s in sim.sentries) {
        val c = Offset(px(s.x), py(s.y))
        val baseColor = when (sim.sentrySkin) {
            SentrySkin.RUNIC -> when (s.type) {
                SentryType.HARVESTER -> JadeSoul
                SentryType.FROST_OBELISK -> SpectralCyan
                SentryType.BASTION_WALL -> Color(0xFF9DB5C8)
                SentryType.EMBER_BALLISTA -> MoltenAmber
                SentryType.LIGHTNING_SPIRE -> Color(0xFF63E6FF)
                SentryType.VOID_MONOLITH -> ChronoViolet
                SentryType.SUN_ALTAR -> Color(0xFFFFD166)
                SentryType.ASH_MORTAR -> EmberGlow
            }
            SentrySkin.INFERNAL -> when (s.type) {
                SentryType.HARVESTER, SentryType.SUN_ALTAR -> MoltenAmber
                SentryType.FROST_OBELISK, SentryType.LIGHTNING_SPIRE -> EmberGlow
                SentryType.BASTION_WALL -> Color(0xFFAA6852)
                else -> CrimsonEmber
            }
            SentrySkin.GLACIAL -> when (s.type) {
                SentryType.HARVESTER, SentryType.SUN_ALTAR -> Color(0xFF6EF3D6)
                SentryType.FROST_OBELISK, SentryType.LIGHTNING_SPIRE -> Color(0xFF9DF2FF)
                SentryType.BASTION_WALL -> Color(0xFFB5D8EE)
                else -> SpectralCyan
            }
            SentrySkin.VOID -> when (s.type) {
                SentryType.HARVESTER, SentryType.SUN_ALTAR -> ChronoViolet
                SentryType.FROST_OBELISK, SentryType.LIGHTNING_SPIRE -> Color(0xFFBA7BFF)
                SentryType.BASTION_WALL -> Color(0xFF8A7BB8)
                else -> Color(0xFFE06BFF)
            }
        }
        val bodyFill = when (sim.sentrySkin) {
            SentrySkin.RUNIC -> CharcoalStone
            SentrySkin.INFERNAL -> Color(0xFF281214)
            SentrySkin.GLACIAL -> Color(0xFF102230)
            SentrySkin.VOID -> Color(0xFF1A1026)
        }
        val r = minOf(w, h) * (0.035f + (s.level - 1) * 0.003f)
        val pulse = 1f + sin(s.pulseAnim) * 0.08f
        val isInspected = s.id == inspectedSentryId

        if (isInspected) {
            drawCircle(
                color = ParchmentIvory.copy(alpha = 0.85f),
                radius = r * 1.65f,
                center = c,
                style = Stroke(width = 2.5f)
            )
        }
        if (s.sunBuffTimer > 0f) {
            drawCircle(
                color = MoltenAmber.copy(alpha = 0.45f),
                radius = r * 1.52f,
                center = c,
                style = Stroke(width = 2f)
            )
        }

        drawCircle(
            color = baseColor.copy(alpha = 0.18f + (s.level - 1) * 0.06f),
            radius = r * 1.45f * pulse,
            center = c
        )

        when {
            s.type == SentryType.BASTION_WALL -> {
                drawRoundRect(
                    color = bodyFill,
                    topLeft = Offset(c.x - r * 0.9f, c.y - r * 1.25f),
                    size = Size(r * 1.8f, r * 2.5f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(c.x - r * 0.9f, c.y - r * 1.25f),
                    size = Size(r * 1.8f, r * 2.5f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 3.5f)
                )
            }
            s.type == SentryType.ASH_MORTAR -> {
                drawCircle(color = bodyFill, radius = r * 1.08f, center = c)
                drawCircle(color = baseColor, radius = r * 1.08f, center = c, style = Stroke(width = 3.5f))
                drawLine(
                    color = baseColor,
                    start = c,
                    end = Offset(c.x + r * 0.95f, c.y - r * 0.65f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            sim.sentrySkin == SentrySkin.INFERNAL -> {
                cache.diamondPath.reset()
                cache.diamondPath.moveTo(c.x, c.y - r * 1.15f)
                cache.diamondPath.lineTo(c.x + r * 1.15f, c.y)
                cache.diamondPath.lineTo(c.x, c.y + r * 1.15f)
                cache.diamondPath.lineTo(c.x - r * 1.15f, c.y)
                cache.diamondPath.close()
                drawPath(path = cache.diamondPath, color = bodyFill)
                drawPath(path = cache.diamondPath, color = baseColor, style = Stroke(width = 3.5f))
            }
            sim.sentrySkin == SentrySkin.GLACIAL -> {
                cache.hexPath.reset()
                for (i in 0 until 6) {
                    val a = Math.toRadians((i * 60 - 30).toDouble())
                    val hx = c.x + (cos(a) * r * 1.1f).toFloat()
                    val hy = c.y + (sin(a) * r * 1.1f).toFloat()
                    if (i == 0) cache.hexPath.moveTo(hx, hy) else cache.hexPath.lineTo(hx, hy)
                }
                cache.hexPath.close()
                drawPath(path = cache.hexPath, color = bodyFill)
                drawPath(path = cache.hexPath, color = baseColor, style = Stroke(width = 3.2f))
            }
            sim.sentrySkin == SentrySkin.VOID -> {
                drawCircle(color = bodyFill, radius = r * 1.05f, center = c)
                drawCircle(color = baseColor, radius = r * 1.05f, center = c, style = Stroke(width = 3f))
                drawCircle(color = SpectralCyan.copy(alpha = 0.55f), radius = r * 1.28f, center = c, style = Stroke(width = 1.5f))
            }
            else -> {
                drawCircle(color = bodyFill, radius = r, center = c)
                drawCircle(color = baseColor, radius = r, center = c, style = Stroke(width = 3.5f))
            }
        }

        if (s.level >= 2) {
            drawCircle(color = MoltenAmber.copy(alpha = 0.85f), radius = r * 1.22f, center = c, style = Stroke(width = 2f))
        }
        if (s.level >= 3) {
            drawCircle(color = ParchmentIvory.copy(alpha = 0.7f), radius = r * 0.72f, center = c, style = Stroke(width = 1.8f))
        }
        drawCircle(color = baseColor, radius = r * 0.42f, center = c)

        if (s.freezeTimer > 0f) {
            drawCircle(color = SpectralCyan.copy(alpha = 0.35f), radius = r * 1.25f, center = c)
            drawCircle(color = SpectralCyan, radius = r * 1.25f, center = c, style = Stroke(width = 2.5f))
        }

        // Level pips above sentry
        val pipSpacing = 8f
        val startPipX = c.x - ((s.level - 1) * pipSpacing) / 2f
        for (lvl in 0 until s.level) {
            drawCircle(
                color = if (s.level == 3) SpectralCyan else MoltenAmber,
                radius = 3f,
                center = Offset(startPipX + lvl * pipSpacing, c.y - r - 6f)
            )
        }

        if (s.hp < s.maxHp) {
            val bw = r * 2.1f
            drawRect(color = ObsidianVoid, topLeft = Offset(c.x - bw / 2f, c.y + r + 4f), size = Size(bw, 5f))
            drawRect(
                color = baseColor,
                topLeft = Offset(c.x - bw / 2f, c.y + r + 4f),
                size = Size(bw * (s.hp / s.maxHp).coerceIn(0f, 1f), 5f)
            )
        }
    }

    // 9. Dash Afterimage Ghosts
    for (ghost in sim.dashGhosts) {
        val alpha = (ghost.life / ghost.maxLife).coerceIn(0f, 1f) * 0.5f
        drawCircle(color = SpectralCyan.copy(alpha = alpha), radius = minOf(w, h) * 0.032f, center = Offset(px(ghost.x), py(ghost.y)))
    }

    // 10. Enemies (all 16 archetypes, variants, boss generations & animations)
    for (enemy in sim.enemies) {
        val c = Offset(px(enemy.x), py(enemy.y))
        val bossGenScale = if (enemy.kind == EnemyKind.BOSS) {
            when (enemy.splitGeneration) {
                1 -> 0.80f
                2 -> 0.62f
                else -> 1.15f
            }
        } else 1f
        val walkBob = 1f + sin(sim.elapsedSec * 7f + enemy.id) * 0.05f
        val r = minOf(w, h) * enemy.kind.radiusNorm * 1.35f * bossGenScale * walkBob

        if (enemy.aimTelegraph > 0f) {
            drawLine(
                color = (if (enemy.kind == EnemyKind.NECROMANCER || enemy.kind == EnemyKind.FROST_WEAVER) SpectralCyan else CrimsonEmber).copy(alpha = 0.55f),
                start = c,
                end = playerCenter,
                strokeWidth = 2f
            )
        }

        val bodyColor = when {
            enemy.hitFlash > 0f -> ParchmentIvory
            enemy.freezeTimer > 0f -> Color(0xFF8BE9FF)
            enemy.chillTimer > 0f -> SpectralCyan
            enemy.kind == EnemyKind.BOSS -> when (enemy.splitGeneration) {
                1 -> ChronoViolet
                2 -> EmberGlow
                else -> CrimsonEmber
            }
            enemy.kind == EnemyKind.SCARAB -> Color(0xFFD68A38)
            enemy.kind == EnemyKind.BRUTE -> Color(0xFF9E6B52)
            enemy.kind == EnemyKind.MARKSMAN -> ChronoViolet
            enemy.kind == EnemyKind.STALKER -> Color(0xFFD94A64)
            enemy.kind == EnemyKind.SAPPER -> EmberGlow
            enemy.kind == EnemyKind.NECROMANCER -> Color(0xFF7D4CDB)
            enemy.kind == EnemyKind.SHIELD_BEARER -> Color(0xFF5D7A96)
            enemy.kind == EnemyKind.CHRONO_PHANTOM -> Color(0xFF28B8C8)
            enemy.kind == EnemyKind.ASH_COLOSSUS -> Color(0xFFB8522E)
            enemy.kind == EnemyKind.VOID_LEECH -> Color(0xFF9F4BFF)
            enemy.kind == EnemyKind.BERSERKER -> if (enemy.hp < enemy.maxHp * 0.5f) Color(0xFFFF3D3D) else Color(0xFFC44536)
            enemy.kind == EnemyKind.FROST_WEAVER -> Color(0xFF4CB5E8)
            enemy.kind == EnemyKind.PLAGUE_CARRIER -> Color(0xFF6B9E3D)
            enemy.kind == EnemyKind.HEALER_ACOLYTE -> JadeSoul
            else -> Color(0xFFB33939)
        }

        // Variant Aura Ring
        if (enemy.variant != EnemyVariant.NORMAL) {
            val varColor = when (enemy.variant) {
                EnemyVariant.SWIFT -> MoltenAmber
                EnemyVariant.ARMORED -> Color(0xFFB0C4DE)
                EnemyVariant.VOLATILE -> CrimsonEmber
                EnemyVariant.VAMPIRIC -> Color(0xFFE03C6E)
                EnemyVariant.SPECTRAL -> SpectralCyan
                EnemyVariant.NORMAL -> Color.Transparent
            }
            drawCircle(
                color = varColor.copy(alpha = 0.65f),
                radius = r * 1.32f,
                center = c,
                style = Stroke(width = 2.2f)
            )
        }

        if (enemy.enrageApplied) {
            drawCircle(
                color = CrimsonEmber.copy(alpha = 0.45f),
                radius = r * 1.48f,
                center = c,
                style = Stroke(width = 2.4f)
            )
        }

        drawOval(
            color = ObsidianVoid.copy(alpha = 0.65f),
            topLeft = Offset(c.x - r * 0.9f, c.y + r * 0.45f),
            size = Size(r * 1.8f, r * 0.6f)
        )

        val alphaBody = if (enemy.variant == EnemyVariant.SPECTRAL) 0.72f else 1f
        when (enemy.kind) {
            EnemyKind.BRUTE, EnemyKind.BOSS, EnemyKind.SHIELD_BEARER, EnemyKind.ASH_COLOSSUS, EnemyKind.BERSERKER -> {
                drawRoundRect(
                    color = bodyColor.copy(alpha = alphaBody),
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = if (enemy.kind == EnemyKind.BOSS) MoltenAmber else ParchmentIvory.copy(alpha = 0.45f),
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = if (enemy.kind == EnemyKind.BOSS) 3.6f else 2.5f)
                )
                if (enemy.kind == EnemyKind.ASH_COLOSSUS || enemy.kind == EnemyKind.BOSS) {
                    drawCircle(color = MoltenAmber, radius = r * 0.34f, center = c)
                }
                if (enemy.shieldHp > 0f) {
                    drawArc(
                        color = SpectralCyan,
                        startAngle = 115f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 1.35f, c.y - r * 1.35f),
                        size = Size(r * 2.7f, r * 2.7f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                }
            }
            EnemyKind.NECROMANCER, EnemyKind.FROST_WEAVER, EnemyKind.HEALER_ACOLYTE -> {
                cache.diamondPath.reset()
                cache.diamondPath.moveTo(c.x, c.y - r * 1.25f)
                cache.diamondPath.lineTo(c.x + r * 1.05f, c.y)
                cache.diamondPath.lineTo(c.x, c.y + r * 1.2f)
                cache.diamondPath.lineTo(c.x - r * 1.05f, c.y)
                cache.diamondPath.close()
                drawPath(path = cache.diamondPath, color = bodyColor.copy(alpha = alphaBody))
                drawPath(path = cache.diamondPath, color = ParchmentIvory.copy(alpha = 0.65f), style = Stroke(width = 2f))
                drawCircle(color = MoltenAmber, radius = r * 0.30f, center = c)
            }
            EnemyKind.SAPPER, EnemyKind.PLAGUE_CARRIER -> {
                drawCircle(color = bodyColor.copy(alpha = 0.32f), radius = r * 1.35f, center = c)
                drawCircle(color = bodyColor.copy(alpha = alphaBody), radius = r, center = c)
                drawCircle(color = ParchmentIvory, radius = r * 0.38f, center = c)
            }
            EnemyKind.CHRONO_PHANTOM -> {
                drawCircle(color = bodyColor.copy(alpha = 0.30f), radius = r * 1.35f, center = c)
                drawCircle(color = bodyColor.copy(alpha = alphaBody), radius = r, center = c)
                drawCircle(color = ParchmentIvory, radius = r * 0.3f, center = Offset(c.x - r * 0.25f, c.y - r * 0.1f))
                drawCircle(color = ChronoViolet, radius = r * 1.05f, center = c, style = Stroke(width = 2.2f))
            }
            EnemyKind.VOID_LEECH -> {
                drawCircle(color = ChronoViolet.copy(alpha = 0.28f), radius = r * 1.4f, center = c)
                drawCircle(color = bodyColor.copy(alpha = alphaBody), radius = r * 0.9f, center = c)
                drawCircle(color = SpectralCyan, radius = r * 0.35f, center = c)
            }
            else -> {
                drawCircle(color = bodyColor.copy(alpha = alphaBody), radius = r, center = c)
                drawCircle(color = ObsidianVoid, radius = r * 0.35f, center = Offset(c.x - r * 0.25f, c.y - r * 0.1f))
            }
        }

        // Enemy HP (+ Shield) Bar
        val bw = r * 2.2f
        val hpFrac = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
        drawRect(color = ObsidianVoid.copy(alpha = 0.8f), topLeft = Offset(c.x - bw / 2f, c.y - r - 9f), size = Size(bw, 5f))
        drawRect(
            color = if (enemy.kind == EnemyKind.BOSS) MoltenAmber else CrimsonEmber,
            topLeft = Offset(c.x - bw / 2f, c.y - r - 9f),
            size = Size(bw * hpFrac, 5f)
        )
        if (enemy.maxShieldHp > 0f && enemy.shieldHp > 0f) {
            val shieldFrac = (enemy.shieldHp / enemy.maxShieldHp).coerceIn(0f, 1f)
            drawRect(
                color = SpectralCyan,
                topLeft = Offset(c.x - bw / 2f, c.y - r - 14f),
                size = Size(bw * shieldFrac, 3.5f)
            )
        }
    }

    // 11. Warden Hero or Respawn Beacon
    val heroR = minOf(w, h) * 0.036f
    if (sim.isWardenDead) {
        val pulse = 1f + sin(sim.elapsedSec * 7f) * 0.14f
        drawCircle(color = CrimsonEmber.copy(alpha = 0.28f), radius = heroR * 1.45f * pulse, center = playerCenter)
        drawCircle(color = SpectralCyan.copy(alpha = 0.85f), radius = heroR * 0.95f * pulse, center = playerCenter, style = Stroke(width = 2.5f))
        drawCircle(color = MoltenAmber.copy(alpha = 0.85f), radius = heroR * 0.35f, center = playerCenter)
        textPaint.color = ParchmentIvory.toArgb()
        textPaint.textSize = 11.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText("${sim.playerRespawnTimer.toInt() + 1}с", playerCenter.x, playerCenter.y - heroR * 1.4f, textPaint)
    } else {
        if (sim.novaCharge >= sim.novaMaxCharge) {
            val haloPulse = 1f + sin(sim.elapsedSec * 6f) * 0.14f
            drawCircle(
                color = EmberGlow.copy(alpha = 0.34f),
                radius = heroR * 1.65f * haloPulse,
                center = playerCenter,
                style = Stroke(width = 2.6f)
            )
        }
        drawOval(
            color = ObsidianVoid.copy(alpha = 0.7f),
            topLeft = Offset(playerCenter.x - heroR, playerCenter.y + heroR * 0.55f),
            size = Size(heroR * 2f, heroR * 0.65f)
        )
        cache.cloakPath.reset()
        cache.cloakPath.moveTo(playerCenter.x, playerCenter.y - heroR * 1.15f)
        cache.cloakPath.lineTo(playerCenter.x + heroR * 0.95f, playerCenter.y + heroR * 0.85f)
        cache.cloakPath.lineTo(playerCenter.x - heroR * 0.95f, playerCenter.y + heroR * 0.85f)
        cache.cloakPath.close()
        drawPath(path = cache.cloakPath, color = if (sim.playerHitFlash > 0f) CrimsonEmber else Color(0xFF282B3A))
        drawPath(path = cache.cloakPath, color = if (sim.chronoActive) SpectralCyan else MoltenAmber, style = Stroke(width = 2.5f))
        val eyeOffset = Offset(
            playerCenter.x + cos(sim.facingAngle) * heroR * 0.35f,
            playerCenter.y + sin(sim.facingAngle) * heroR * 0.35f - heroR * 0.25f
        )
        drawCircle(color = if (sim.chronoActive) SpectralCyan else MoltenAmber, radius = heroR * 0.24f, center = eyeOffset)
    }

    // 12. Chain Lightning Bolts
    for (bolt in sim.lightningBolts) {
        val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
        for (i in 0 until bolt.points.lastIndex) {
            val a = Offset(px(bolt.points[i].first), py(bolt.points[i].second))
            val b = Offset(px(bolt.points[i + 1].first), py(bolt.points[i + 1].second))
            val mid = Offset((a.x + b.x) / 2f + 10f, (a.y + b.y) / 2f - 10f)
            drawLine(color = SpectralCyan.copy(alpha = alpha * 0.6f), start = a, end = mid, strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(color = ParchmentIvory.copy(alpha = alpha), start = a, end = mid, strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(color = SpectralCyan.copy(alpha = alpha * 0.6f), start = mid, end = b, strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(color = ParchmentIvory.copy(alpha = alpha), start = mid, end = b, strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
    }

    // 13. Mortar Shells
    for (sh in sim.mortarShells) {
        val groundPos = Offset(px(sh.targetX), py(sh.targetY))
        drawCircle(color = EmberGlow.copy(alpha = 0.28f), radius = sh.splashRadius * minOf(w, h) * 0.45f, center = groundPos, style = Stroke(width = 1.6f))
        val sc = Offset(px(sh.x), py(sh.y))
        drawCircle(color = EmberGlow, radius = 9f, center = sc)
        drawCircle(color = ParchmentIvory, radius = 4.5f, center = sc)
    }

    // 14. Slash Arcs
    for (slash in sim.slashes) {
        val alpha = (slash.life / slash.maxLife).coerceIn(0f, 1f)
        val sc = Offset(px(slash.x), py(slash.y))
        val sr = slash.radius * minOf(w, h)
        val startDeg = Math.toDegrees(slash.angleRad.toDouble()).toFloat() - 55f
        drawArc(
            color = (if (slash.isChrono) SpectralCyan else MoltenAmber).copy(alpha = alpha),
            startAngle = startDeg,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(sc.x - sr, sc.y - sr),
            size = Size(sr * 2f, sr * 2f),
            style = Stroke(width = 12f * alpha, cap = StrokeCap.Round)
        )
    }

    // 15. Projectiles with velocity trails
    for (p in sim.projectiles) {
        val c = Offset(px(p.x), py(p.y))
        val pColor = when (p.colorType) {
            1 -> SpectralCyan
            2 -> EmberGlow
            3 -> CrimsonEmber
            4 -> ChronoViolet
            5 -> Color(0xFF7CE8FF)
            else -> MoltenAmber
        }
        val tail = Offset(c.x - p.vx * 26f, c.y - p.vy * 26f)
        drawLine(color = pColor.copy(alpha = 0.55f), start = tail, end = c, strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(color = ParchmentIvory, radius = if (p.fromPlayer) 5f else 6f, center = c)
        drawCircle(color = pColor, radius = if (p.fromPlayer) 7f else 8f, center = c, style = Stroke(width = 2.5f))
    }

    // 16. Shockwaves & Sparks
    for (sw in sim.shockwaves) {
        val progress = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
        val alpha = (1f - progress) * 0.75f
        val swColor = when (sw.colorType) {
            1 -> SpectralCyan
            2 -> CrimsonEmber
            3 -> ChronoViolet
            4 -> JadeSoul
            else -> MoltenAmber
        }
        drawCircle(
            color = swColor.copy(alpha = alpha),
            radius = sw.maxRadius * progress * minOf(w, h),
            center = Offset(px(sw.x), py(sw.y)),
            style = Stroke(width = 4f * (1f - progress) + 1f)
        )
    }

    for (sp in sim.sparks) {
        val alpha = (sp.life / sp.maxLife).coerceIn(0f, 1f)
        val spColor = when (sp.colorType) {
            1 -> SpectralCyan
            2 -> CrimsonEmber
            else -> MoltenAmber
        }
        drawCircle(color = spColor.copy(alpha = alpha), radius = 3.5f, center = Offset(px(sp.x), py(sp.y)))
    }

    // 17. Floating Combat Callouts
    for (callout in sim.callouts) {
        val alpha = ((callout.life / callout.maxLife) * 255).toInt().coerceIn(0, 255)
        textPaint.color = when (callout.colorType) {
            1 -> SpectralCyan.copy(alpha = alpha / 255f).toArgb()
            2 -> CrimsonEmber.copy(alpha = alpha / 255f).toArgb()
            3 -> JadeSoul.copy(alpha = alpha / 255f).toArgb()
            else -> MoltenAmber.copy(alpha = alpha / 255f).toArgb()
        }
        textPaint.textSize = 13.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText(callout.text, px(callout.x), py(callout.y), textPaint)
    }

    // 18. Cached Chrono-Shift Vignette Border
    if (sim.chronoActive) {
        if (cache.vignetteBrush == null || cache.lastH != h || cache.lastW != w) {
            cache.vignetteBrush = Brush.radialGradient(
                colors = listOf(Color.Transparent, SpectralCyan.copy(alpha = 0.22f)),
                center = Offset(w / 2f, h / 2f),
                radius = maxOf(w, h) * 0.65f
            )
            cache.lastH = h
        }
        cache.vignetteBrush?.let { drawRect(brush = it) }
    }

    // 19. Floating Virtual Joystick Visual
    if (joystickAnchor != null && joystickKnob != null) {
        drawCircle(color = ParchmentIvory.copy(alpha = 0.14f), radius = 95f, center = joystickAnchor)
        drawCircle(color = SpectralCyan.copy(alpha = 0.45f), radius = 95f, center = joystickAnchor, style = Stroke(width = 2.5f))
        drawCircle(color = MoltenAmber.copy(alpha = 0.85f), radius = 34f, center = joystickKnob)
    }
}

private val MistAmberAlpha = MoltenAmber.copy(alpha = 0.14f)
