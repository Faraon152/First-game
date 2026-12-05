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
import com.example.data.SentryType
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

internal fun DrawScope.renderArena(
    sim: GameSimulation,
    placementHighlighted: Boolean,
    reclaimMode: Boolean,
    inspectedSentryId: Int?,
    joystickAnchor: Offset?,
    joystickKnob: Offset?,
    textPaint: Paint
) {
    val w = size.width
    val h = size.height

    val shakeX = if (sim.screenShake > 0f) (Random.nextFloat() - 0.5f) * w * sim.screenShake else 0f
    val shakeY = if (sim.screenShake > 0f) (Random.nextFloat() - 0.5f) * h * sim.screenShake else 0f
    fun px(nx: Float) = nx * w + shakeX
    fun py(ny: Float) = ny * h + shakeY

    // 1. Dark Gothic Arena Floor Gradient
    drawRect(
        brush = Brush.horizontalGradient(
            colors = if (sim.chronoActive) {
                listOf(Color(0xFF0A1424), Color(0xFF0E1320), Color(0xFF160E20))
            } else {
                listOf(Color(0xFF11121A), Color(0xFF151620), Color(0xFF1A1116))
            }
        )
    )

    // 2. Lane conduits & PvZ tactical grid pedestals
    val cellW = (GRID_RIGHT - GRID_LEFT) / ARENA_COLS
    val cellH = (GRID_BOTTOM - GRID_TOP) / ARENA_LANES

    for (lane in 0 until ARENA_LANES) {
        val cy = py(sim.laneCenterY(lane))
        drawLine(
            color = if (sim.chronoActive) SpectralCyan.copy(alpha = 0.14f) else BorderRune.copy(alpha = 0.35f),
            start = Offset(px(GATE_LINE_X), cy),
            end = Offset(px(0.98f), cy),
            strokeWidth = 2f
        )

        for (col in 0 until ARENA_COLS) {
            val left = px(GRID_LEFT + col * cellW)
            val top = py(GRID_TOP + lane * cellH)
            val tileW = cellW * w
            val tileH = cellH * h
            val occupant = sim.sentries.firstOrNull { it.lane == lane && it.col == col }
            val occupied = occupant != null

            val tileColor = when {
                occupant != null && occupant.id == inspectedSentryId -> MoltenAmber.copy(alpha = 0.24f)
                reclaimMode && occupied -> CrimsonEmber.copy(alpha = 0.22f)
                placementHighlighted && !occupied -> SpectralCyan.copy(alpha = 0.14f)
                (lane + col) % 2 == 0 -> CharcoalStone.copy(alpha = 0.45f)
                else -> ObsidianSurface.copy(alpha = 0.45f)
            }
            drawRoundRect(
                color = tileColor,
                topLeft = Offset(left + 3f, top + 3f),
                size = Size(tileW - 6f, tileH - 6f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            if (placementHighlighted || (occupant != null && occupant.id == inspectedSentryId)) {
                drawRoundRect(
                    color = when {
                        occupant != null && occupant.id == inspectedSentryId -> MoltenAmber
                        reclaimMode && occupied -> CrimsonEmber.copy(alpha = 0.65f)
                        !occupied -> SpectralCyan.copy(alpha = 0.55f)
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

    // 3. Obsidian Gate Barrier on the left
    val gateX = px(GATE_LINE_X)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(MoltenAmber.copy(alpha = 0.35f), Color.Transparent),
            startX = 0f,
            endX = gateX
        ),
        topLeft = Offset(0f, 0f),
        size = Size(gateX, h)
    )
    drawLine(
        color = MoltenAmber.copy(alpha = 0.85f),
        start = Offset(gateX, 0f),
        end = Offset(gateX, h),
        strokeWidth = 5f
    )

    // 4. Warden Lantern Dynamic Ambient Glow
    val playerCenter = Offset(px(sim.playerX), py(sim.playerY))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (sim.chronoActive) SpectralCyan else MoltenAmber).copy(alpha = 0.24f),
                Color.Transparent
            ),
            center = playerCenter,
            radius = w * 0.19f
        ),
        center = playerCenter,
        radius = w * 0.19f
    )

    // 5. Essence Orbs
    for (orb in sim.orbs) {
        val c = Offset(px(orb.x), py(orb.y))
        val orbColor = if (orb.healsPlayer) JadeSoul else SpectralCyan
        drawCircle(color = orbColor.copy(alpha = 0.28f), radius = w * 0.022f, center = c)
        drawCircle(color = orbColor, radius = w * 0.011f, center = c)
    }

    // 6. Placed Sentries with Level Rings & Selection Highlight
    for (s in sim.sentries) {
        val c = Offset(px(s.x), py(s.y))
        val baseColor = when (s.type) {
            SentryType.HARVESTER -> JadeSoul
            SentryType.FROST_OBELISK -> SpectralCyan
            SentryType.EMBER_BALLISTA -> MoltenAmber
            SentryType.VOID_MONOLITH -> ChronoViolet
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

        drawCircle(
            color = baseColor.copy(alpha = 0.18f + (s.level - 1) * 0.06f),
            radius = r * 1.45f * pulse,
            center = c
        )
        drawCircle(color = CharcoalStone, radius = r, center = c)
        drawCircle(color = baseColor, radius = r, center = c, style = Stroke(width = 3.5f))

        if (s.level >= 2) {
            drawCircle(
                color = MoltenAmber.copy(alpha = 0.85f),
                radius = r * 1.22f,
                center = c,
                style = Stroke(width = 2f)
            )
        }
        if (s.level >= 3) {
            drawCircle(
                color = ParchmentIvory.copy(alpha = 0.7f),
                radius = r * 0.72f,
                center = c,
                style = Stroke(width = 1.8f)
            )
        }
        drawCircle(color = baseColor, radius = r * 0.42f, center = c)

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

        // Sentry HP micro-bar if damaged
        if (s.hp < s.maxHp) {
            val bw = r * 2.1f
            drawRect(
                color = ObsidianVoid,
                topLeft = Offset(c.x - bw / 2f, c.y + r + 4f),
                size = Size(bw, 5f)
            )
            drawRect(
                color = baseColor,
                topLeft = Offset(c.x - bw / 2f, c.y + r + 4f),
                size = Size(bw * (s.hp / s.maxHp).coerceIn(0f, 1f), 5f)
            )
        }
    }

    // 7. Dash Afterimage Ghosts
    for (ghost in sim.dashGhosts) {
        val alpha = (ghost.life / ghost.maxLife).coerceIn(0f, 1f) * 0.5f
        drawCircle(
            color = SpectralCyan.copy(alpha = alpha),
            radius = minOf(w, h) * 0.032f,
            center = Offset(px(ghost.x), py(ghost.y))
        )
    }

    // 8. Enemies (including Sapper, Necromancer, Shield-Bearer, Chrono-Phantom)
    for (enemy in sim.enemies) {
        val c = Offset(px(enemy.x), py(enemy.y))
        val r = minOf(w, h) * enemy.kind.radiusNorm * 1.35f

        if (enemy.aimTelegraph > 0f) {
            drawLine(
                color = (if (enemy.kind == EnemyKind.NECROMANCER) ChronoViolet else CrimsonEmber).copy(alpha = 0.5f),
                start = c,
                end = playerCenter,
                strokeWidth = 2f
            )
        }

        val bodyColor = when {
            enemy.hitFlash > 0f -> ParchmentIvory
            enemy.chillTimer > 0f -> SpectralCyan
            enemy.kind == EnemyKind.BOSS -> CrimsonEmber
            enemy.kind == EnemyKind.BRUTE -> Color(0xFF9E6B52)
            enemy.kind == EnemyKind.MARKSMAN -> ChronoViolet
            enemy.kind == EnemyKind.STALKER -> Color(0xFFD94A64)
            enemy.kind == EnemyKind.SAPPER -> EmberGlow
            enemy.kind == EnemyKind.NECROMANCER -> Color(0xFF7D4CDB)
            enemy.kind == EnemyKind.SHIELD_BEARER -> Color(0xFF5D7A96)
            enemy.kind == EnemyKind.CHRONO_PHANTOM -> Color(0xFF28B8C8)
            enemy.kind == EnemyKind.ASH_COLOSSUS -> Color(0xFFB8522E)
            enemy.kind == EnemyKind.VOID_LEECH -> Color(0xFF9F4BFF)
            else -> Color(0xFFB33939)
        }

        // Shadow under enemy
        drawOval(
            color = ObsidianVoid.copy(alpha = 0.65f),
            topLeft = Offset(c.x - r * 0.9f, c.y + r * 0.45f),
            size = Size(r * 1.8f, r * 0.6f)
        )

        when (enemy.kind) {
            EnemyKind.BRUTE, EnemyKind.BOSS, EnemyKind.SHIELD_BEARER, EnemyKind.ASH_COLOSSUS -> {
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = if (enemy.kind == EnemyKind.ASH_COLOSSUS) MoltenAmber.copy(alpha = 0.75f)
                    else ParchmentIvory.copy(alpha = 0.4f),
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = if (enemy.kind == EnemyKind.ASH_COLOSSUS) 3.5f else 2.5f)
                )
                if (enemy.kind == EnemyKind.ASH_COLOSSUS) {
                    drawCircle(color = EmberGlow, radius = r * 0.35f, center = c)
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
            EnemyKind.NECROMANCER -> {
                val diamond = Path().apply {
                    moveTo(c.x, c.y - r * 1.25f)
                    lineTo(c.x + r * 1.05f, c.y)
                    lineTo(c.x, c.y + r * 1.2f)
                    lineTo(c.x - r * 1.05f, c.y)
                    close()
                }
                drawPath(path = diamond, color = bodyColor)
                drawPath(path = diamond, color = SpectralCyan.copy(alpha = 0.65f), style = Stroke(width = 2f))
                drawCircle(color = MoltenAmber, radius = r * 0.30f, center = c)
            }
            EnemyKind.SAPPER -> {
                drawCircle(color = CrimsonEmber.copy(alpha = 0.35f), radius = r * 1.35f, center = c)
                drawCircle(color = bodyColor, radius = r, center = c)
                drawCircle(color = ParchmentIvory, radius = r * 0.40f, center = c)
            }
            EnemyKind.CHRONO_PHANTOM -> {
                drawCircle(color = bodyColor.copy(alpha = 0.30f), radius = r * 1.35f, center = c)
                drawCircle(color = bodyColor, radius = r, center = c)
                drawCircle(color = ParchmentIvory, radius = r * 0.3f, center = Offset(c.x - r * 0.25f, c.y - r * 0.1f))
                drawCircle(color = ChronoViolet, radius = r * 1.05f, center = c, style = Stroke(width = 2.2f))
            }
            EnemyKind.VOID_LEECH -> {
                drawCircle(color = ChronoViolet.copy(alpha = 0.28f), radius = r * 1.4f, center = c)
                drawCircle(color = bodyColor, radius = r * 0.9f, center = c)
                drawCircle(color = SpectralCyan, radius = r * 0.35f, center = c)
            }
            else -> {
                drawCircle(color = bodyColor, radius = r, center = c)
                drawCircle(color = ObsidianVoid, radius = r * 0.35f, center = Offset(c.x - r * 0.25f, c.y - r * 0.1f))
            }
        }

        // Enemy HP (+ optional Shield) Bar
        val bw = r * 2.2f
        val hpFrac = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
        drawRect(
            color = ObsidianVoid.copy(alpha = 0.8f),
            topLeft = Offset(c.x - bw / 2f, c.y - r - 9f),
            size = Size(bw, 5f)
        )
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

    // 9. Warden Hero
    val heroR = minOf(w, h) * 0.036f
    drawOval(
        color = ObsidianVoid.copy(alpha = 0.7f),
        topLeft = Offset(playerCenter.x - heroR, playerCenter.y + heroR * 0.55f),
        size = Size(heroR * 2f, heroR * 0.65f)
    )
    val cloakPath = Path().apply {
        moveTo(playerCenter.x, playerCenter.y - heroR * 1.15f)
        lineTo(playerCenter.x + heroR * 0.95f, playerCenter.y + heroR * 0.85f)
        lineTo(playerCenter.x - heroR * 0.95f, playerCenter.y + heroR * 0.85f)
        close()
    }
    drawPath(
        path = cloakPath,
        color = if (sim.playerHitFlash > 0f) CrimsonEmber else Color(0xFF282B3A)
    )
    drawPath(
        path = cloakPath,
        color = if (sim.chronoActive) SpectralCyan else MoltenAmber,
        style = Stroke(width = 2.5f)
    )
    val eyeOffset = Offset(
        playerCenter.x + cos(sim.facingAngle) * heroR * 0.35f,
        playerCenter.y + sin(sim.facingAngle) * heroR * 0.35f - heroR * 0.25f
    )
    drawCircle(
        color = if (sim.chronoActive) SpectralCyan else MoltenAmber,
        radius = heroR * 0.24f,
        center = eyeOffset
    )

    // 10. Slash Arcs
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

    // 11. Projectiles with velocity trails
    for (p in sim.projectiles) {
        val c = Offset(px(p.x), py(p.y))
        val pColor = when (p.colorType) {
            1 -> SpectralCyan
            2 -> EmberGlow
            3 -> CrimsonEmber
            4 -> ChronoViolet
            else -> MoltenAmber
        }
        val tail = Offset(c.x - p.vx * 26f, c.y - p.vy * 26f)
        drawLine(color = pColor.copy(alpha = 0.55f), start = tail, end = c, strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(color = ParchmentIvory, radius = if (p.fromPlayer) 5f else 6f, center = c)
        drawCircle(color = pColor, radius = if (p.fromPlayer) 7f else 8f, center = c, style = Stroke(width = 2.5f))
    }

    // 12. Shockwaves & Sparks
    for (sw in sim.shockwaves) {
        val progress = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
        val alpha = (1f - progress) * 0.75f
        val swColor = when (sw.colorType) {
            1 -> SpectralCyan
            2 -> CrimsonEmber
            3 -> ChronoViolet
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
        drawCircle(
            color = spColor.copy(alpha = alpha),
            radius = 3.5f,
            center = Offset(px(sp.x), py(sp.y))
        )
    }

    // 13. Floating Combat Callouts
    for (callout in sim.callouts) {
        val alpha = ((callout.life / callout.maxLife) * 255).toInt().coerceIn(0, 255)
        textPaint.color = when (callout.colorType) {
            1 -> SpectralCyan.copy(alpha = alpha / 255f).toArgb()
            2 -> CrimsonEmber.copy(alpha = alpha / 255f).toArgb()
            3 -> JadeSoul.copy(alpha = alpha / 255f).toArgb()
            else -> MoltenAmber.copy(alpha = alpha / 255f).toArgb()
        }
        textPaint.textSize = 13.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText(
            callout.text,
            px(callout.x),
            py(callout.y),
            textPaint
        )
    }

    // 14. Chrono-Shift High-Contrast Vignette Border
    if (sim.chronoActive) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, SpectralCyan.copy(alpha = 0.22f)),
                center = Offset(w / 2f, h / 2f),
                radius = maxOf(w, h) * 0.65f
            )
        )
    }

    // 15. Floating Virtual Joystick Visual
    if (joystickAnchor != null && joystickKnob != null) {
        drawCircle(
            color = ParchmentIvory.copy(alpha = 0.14f),
            radius = 95f,
            center = joystickAnchor
        )
        drawCircle(
            color = SpectralCyan.copy(alpha = 0.45f),
            radius = 95f,
            center = joystickAnchor,
            style = Stroke(width = 2.5f)
        )
        drawCircle(
            color = MoltenAmber.copy(alpha = 0.85f),
            radius = 34f,
            center = joystickKnob
        )
    }
}
