package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SectorConfig
import com.example.data.SentryType
import com.example.data.WardenProfile
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BorderRune
import com.example.ui.theme.CharcoalStone
import com.example.ui.theme.ChronoViolet
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.JadeSoul
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentIvory
import com.example.ui.theme.SpectralCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameArenaScreen(
    sector: SectorConfig,
    profile: WardenProfile,
    onRunFinished: (RunSummary) -> Unit,
    onAbandonRun: () -> Unit
) {
    val sim = remember(sector.id, profile.userId) { GameSimulation(sector, profile) }
    var tickCounter by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var selectedSentry by remember { mutableStateOf<SentryType?>(null) }
    var reclaimMode by remember { mutableStateOf(false) }
    var autoFireState by remember { mutableStateOf(true) }
    var reportedFinish by remember { mutableStateOf(false) }

    // Floating virtual joystick state (screen pixel space relative to canvas)
    var joystickAnchor by remember { mutableStateOf<Offset?>(null) }
    var joystickKnob by remember { mutableStateOf<Offset?>(null) }

    BackHandler {
        if (sim.finishedSummary == null) {
            isPaused = !isPaused
        }
    }

    LaunchedEffect(isPaused) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastNanos == 0L) lastNanos = frameTimeNanos
                val rawDt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameTimeNanos
                if (!isPaused && sim.finishedSummary == null) {
                    sim.step(rawDt)
                    tickCounter++
                }
            }
        }
    }

    val summary = sim.finishedSummary
    LaunchedEffect(summary) {
        if (summary != null && !reportedFinish) {
            reportedFinish = true
            onRunFinished(summary)
        }
    }

    // Native Paint for crisp floating damage numbers
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP TACTICAL HUD
            TopCombatHud(
                tick = tickCounter,
                sim = sim,
                onPauseClick = { isPaused = true }
            )

            // 2. LIVE ARENA CANVAS + TOUCH CONTROLLER
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.5.dp,
                        color = if (sim.chronoActive) SpectralCyan.copy(alpha = 0.7f) else BorderRune,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedSentry, reclaimMode, isPaused) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val normX = down.position.x / w
                                val normY = down.position.y / h

                                if (selectedSentry != null || reclaimMode) {
                                    val cell = sim.gridCellAt(normX, normY)
                                    if (cell != null) {
                                        val placed = sim.tryPlaceOrReclaimSentry(
                                            lane = cell.first,
                                            col = cell.second,
                                            selectedType = selectedSentry,
                                            reclaimMode = reclaimMode
                                        )
                                        if (placed) {
                                            selectedSentry = null
                                            reclaimMode = false
                                        }
                                    }
                                    down.consume()
                                    return@awaitEachGesture
                                }

                                // Virtual floating joystick anywhere on arena!
                                joystickAnchor = down.position
                                joystickKnob = down.position
                                val maxRadiusPx = 110f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        joystickAnchor = null
                                        joystickKnob = null
                                        sim.moveInputX = 0f
                                        sim.moveInputY = 0f
                                        break
                                    }
                                    val delta = change.position - (joystickAnchor ?: change.position)
                                    val dist = hypot(delta.x, delta.y)
                                    val clamped = if (dist > maxRadiusPx) {
                                        Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
                                    } else {
                                        delta
                                    }
                                    joystickKnob = (joystickAnchor ?: down.position) + clamped
                                    sim.moveInputX = (clamped.x / maxRadiusPx).coerceIn(-1f, 1f)
                                    sim.moveInputY = (clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                                    change.consume()
                                }
                            }
                        }
                ) {
                    // Read tickCounter so Compose invalidates every frame
                    @Suppress("UNUSED_EXPRESSION")
                    tickCounter

                    renderArena(
                        sim = sim,
                        placementHighlighted = selectedSentry != null || reclaimMode,
                        reclaimMode = reclaimMode,
                        joystickAnchor = joystickAnchor,
                        joystickKnob = joystickKnob,
                        textPaint = textPaint
                    )
                }

                // Placement prompt pill
                if (selectedSentry != null || reclaimMode) {
                    Surface(
                        color = ObsidianSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (reclaimMode) CrimsonEmber else MoltenAmber
                        ),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (reclaimMode) "Нажмите на стража, чтобы разобрать"
                                else "Нажмите на пьедестал: ${selectedSentry?.titleRu}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ParchmentIvory
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Отмена",
                                tint = MistGray,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        selectedSentry = null
                                        reclaimMode = false
                                    }
                            )
                        }
                    }
                }

                // Wave Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = sim.waveBannerTimer > 0f,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, MoltenAmber)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ВОЛНА ${sim.currentWave} / ${sector.wavesCount}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MoltenAmber
                            )
                            Text(
                                text = if (sim.currentWave == sector.wavesCount) "ФИНАЛЬНЫЙ ШТУРМ — ПОВЕЛИТЕЛЬ ВРАТ"
                                else "Отразите натиск и защитите Врата",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentIvory
                            )
                        }
                    }
                }
            }

            // 3. BOTTOM COMBAT ABILITIES + PVZ SENTRY DOCK
            BottomTacticalDock(
                tick = tickCounter,
                sim = sim,
                autoFire = autoFireState,
                selectedSentry = selectedSentry,
                reclaimMode = reclaimMode,
                onSelectSentry = { type ->
                    reclaimMode = false
                    selectedSentry = if (selectedSentry == type) null else type
                },
                onToggleReclaim = {
                    selectedSentry = null
                    reclaimMode = !reclaimMode
                },
                onAttack = { sim.triggerPrimaryAttack() },
                onSetAutoFire = { enabled ->
                    autoFireState = enabled
                    sim.autoFireEnabled = enabled
                },
                onDash = { sim.triggerDash() },
                onToggleChrono = { sim.toggleChrono() },
                onNova = { sim.triggerNova() }
            )
        }

        // PAUSE OVERLAY
        if (isPaused && summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, BorderRune),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ПАУЗА",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MoltenAmber
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${sector.nameRu} • Волна ${sim.currentWave}/${sector.wavesCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGray
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { isPaused = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoltenAmber,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_battle_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ПРОДОЛЖИТЬ БОЙ", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onAbandonRun,
                            border = BorderStroke(1.dp, CrimsonEmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonEmber),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("abandon_battle_button")
                        ) {
                            Text("ВЕРНУТЬСЯ В ЦИТАДЕЛЬ")
                        }
                    }
                }
            }
        }

        // VICTORY / DEFEAT SUMMARY OVERLAY
        if (summary != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (summary.victory) MoltenAmber else CrimsonEmber
                    ),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (summary.victory) "ВРАТА УСТОЯЛИ" else "ВРАТА ПАЛИ",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (summary.victory) MoltenAmber else CrimsonEmber,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sector.nameRu,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MistGray
                        )
                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatBox("СЧЁТ", "${summary.score}", MoltenAmber, Modifier.weight(1f))
                            SummaryStatBox("ОСКОЛКИ", "+${summary.shardsEarned}", JadeSoul, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatBox("УБИЙСТВ", "${summary.kills}", ParchmentIvory, Modifier.weight(1f))
                            SummaryStatBox("ХРОНО-ФРАГИ", "${summary.chronoKills}", SpectralCyan, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatBox("ВОЛНА", "${summary.waveReached}/${sector.wavesCount}", ParchmentIvory, Modifier.weight(1f))
                            SummaryStatBox("СТРАЖЕЙ", "${summary.sentriesBuilt}", ChronoViolet, Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = onAbandonRun,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (summary.victory) MoltenAmber else ParchmentIvory,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("finish_return_citadel_button")
                        ) {
                            Text("В ЦИТАДЕЛЬ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        }
    }
}

@Composable
private fun TopCombatHud(
    tick: Int,
    sim: GameSimulation,
    onPauseClick: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    Surface(
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "В ${sim.currentWave}/${sim.sector.wavesCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MoltenAmber
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "ЭСС: ${sim.essence}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SpectralCyan
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "ОЧКИ: ${sim.score}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentIvory
                    )
                    if (sim.comboCount >= 2) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "x${sim.comboCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmberGlow
                        )
                    }
                }

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pause_battle_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Пауза",
                        tint = ParchmentIvory
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // 3 compact telemetry bars: Gate HP, Warden HP, Chrono Energy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudBar(
                    label = "ВРАТА ${(sim.gateHp).toInt()}",
                    progress = (sim.gateHp / sim.gateMaxHp).coerceIn(0f, 1f),
                    color = MoltenAmber,
                    modifier = Modifier.weight(1f)
                )
                HudBar(
                    label = "ХРАНИТЕЛЬ ${(sim.playerHp).toInt()}",
                    progress = (sim.playerHp / sim.playerMaxHp).coerceIn(0f, 1f),
                    color = JadeSoul,
                    modifier = Modifier.weight(1f)
                )
                HudBar(
                    label = if (sim.chronoActive) "ХРОНО АКТИВ" else "ХРОНО ${(sim.chronoEnergy).toInt()}%",
                    progress = (sim.chronoEnergy / sim.chronoMaxEnergy).coerceIn(0f, 1f),
                    color = SpectralCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HudBar(label: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MistGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = AshSlate,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun BottomTacticalDock(
    tick: Int,
    sim: GameSimulation,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    reclaimMode: Boolean,
    onSelectSentry: (SentryType) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onDash: () -> Unit,
    onToggleChrono: () -> Unit,
    onNova: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active Combat Abilities Row (Time Recoil + Dash + Nova + Combined Strike/Auto Toggle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionAbilityButton(
                    label = if (sim.chronoActive) "СТОП" else "ХРОНО",
                    icon = Icons.Filled.Timelapse,
                    accent = SpectralCyan,
                    active = sim.chronoActive,
                    enabled = sim.chronoActive || sim.chronoEnergy >= 22f,
                    onClick = onToggleChrono,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("chrono_shift_button")
                )
                ActionAbilityButton(
                    label = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "РЫВОК",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    active = sim.dashActiveTimer > 0f,
                    enabled = sim.dashCooldown <= 0f,
                    onClick = onDash,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("dash_button")
                )
                val novaReady = sim.novaCharge >= sim.novaMaxCharge
                ActionAbilityButton(
                    label = if (novaReady) "НОВА!" else "НОВА ${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    active = novaReady,
                    enabled = novaReady,
                    onClick = onNova,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("nova_button")
                )
                StrikeAutoToggleButton(
                    autoFire = autoFire,
                    onAttack = onAttack,
                    onSetAutoFire = onSetAutoFire,
                    modifier = Modifier.weight(1.55f)
                )
            }

            // PvZ Sentry Summon Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SentryCardButton(
                    type = SentryType.HARVESTER,
                    icon = Icons.Filled.Bolt,
                    accent = JadeSoul,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.HARVESTER,
                    onClick = { onSelectSentry(SentryType.HARVESTER) },
                    modifier = Modifier.weight(1f)
                )
                SentryCardButton(
                    type = SentryType.FROST_OBELISK,
                    icon = Icons.Filled.AcUnit,
                    accent = SpectralCyan,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.FROST_OBELISK,
                    onClick = { onSelectSentry(SentryType.FROST_OBELISK) },
                    modifier = Modifier.weight(1f)
                )
                SentryCardButton(
                    type = SentryType.EMBER_BALLISTA,
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = MoltenAmber,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.EMBER_BALLISTA,
                    onClick = { onSelectSentry(SentryType.EMBER_BALLISTA) },
                    modifier = Modifier.weight(1f)
                )
                SentryCardButton(
                    type = SentryType.VOID_MONOLITH,
                    icon = Icons.Filled.Shield,
                    accent = ChronoViolet,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.VOID_MONOLITH,
                    onClick = { onSelectSentry(SentryType.VOID_MONOLITH) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = if (reclaimMode) CrimsonEmber.copy(alpha = 0.25f) else CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (reclaimMode) CrimsonEmber else BorderRune),
                    modifier = Modifier
                        .height(50.dp)
                        .clickable(onClick = onToggleReclaim)
                        .testTag("reclaim_sentry_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Снять стража",
                            tint = if (reclaimMode) CrimsonEmber else MistGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionAbilityButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = when {
            active -> accent.copy(alpha = 0.26f)
            enabled -> CharcoalStone
            else -> ObsidianVoid
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) accent else if (enabled) accent.copy(alpha = 0.55f) else BorderRune
        ),
        modifier = modifier
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else MistGray.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) ParchmentIvory else MistGray.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StrikeAutoToggleButton(
    autoFire: Boolean,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strikeBg by animateColorAsState(
        targetValue = if (!autoFire) MoltenAmber else CharcoalStone,
        label = "strikeBg"
    )
    val autoBg by animateColorAsState(
        targetValue = if (autoFire) SpectralCyan else CharcoalStone,
        label = "autoBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (autoFire) SpectralCyan else MoltenAmber,
        label = "strikeAutoBorder"
    )

    Surface(
        color = CharcoalStone,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.height(48.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Manual Strike segment: taps strike immediately (and switch off Auto if active)
            Row(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .background(strikeBg)
                    .clickable {
                        if (autoFire) {
                            onSetAutoFire(false)
                        }
                        onAttack()
                    }
                    .padding(horizontal = 6.dp)
                    .testTag("strike_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FlashOn,
                    contentDescription = "Удар",
                    tint = if (!autoFire) ObsidianVoid else MoltenAmber,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "УДАР",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (!autoFire) ObsidianVoid else ParchmentIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(BorderRune)
            )

            // Auto-Attack toggle segment inside the same unified switch
            Row(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight()
                    .background(autoBg)
                    .clickable { onSetAutoFire(!autoFire) }
                    .padding(horizontal = 6.dp)
                    .testTag("toggle_autofire_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (autoFire) ObsidianVoid else MistGray.copy(alpha = 0.45f))
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "АВТО",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (autoFire) ObsidianVoid else MistGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SentryCardButton(
    type: SentryType,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    essence: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canAfford = essence >= type.essenceCost
    Surface(
        color = when {
            selected -> accent.copy(alpha = 0.28f)
            canAfford -> CharcoalStone
            else -> ObsidianVoid.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else if (canAfford) BorderRune else BorderRune.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick)
            .testTag("sentry_card_${type.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.titleRu,
                    tint = if (canAfford) accent else MistGray.copy(alpha = 0.45f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${type.essenceCost}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canAfford) accent else CrimsonEmber.copy(alpha = 0.7f)
                )
            }
            Text(
                text = type.shortTitleRu,
                style = MaterialTheme.typography.labelSmall,
                color = if (canAfford) ParchmentIvory else MistGray.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.renderArena(
    sim: GameSimulation,
    placementHighlighted: Boolean,
    reclaimMode: Boolean,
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
        // Subtle lane runic trace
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
            val occupied = sim.sentries.any { it.lane == lane && it.col == col }

            val tileColor = when {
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
            if (placementHighlighted) {
                drawRoundRect(
                    color = if (reclaimMode && occupied) CrimsonEmber.copy(alpha = 0.65f)
                    else if (!occupied) SpectralCyan.copy(alpha = 0.55f)
                    else BorderRune.copy(alpha = 0.25f),
                    topLeft = Offset(left + 3f, top + 3f),
                    size = Size(tileW - 6f, tileH - 6f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2f)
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

    // 4. Warden Lantern Dynamic Ambient Glow (Death's Door / Diablo chiaroscuro!)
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

    // 6. Placed Sentries
    for (s in sim.sentries) {
        val c = Offset(px(s.x), py(s.y))
        val baseColor = when (s.type) {
            SentryType.HARVESTER -> JadeSoul
            SentryType.FROST_OBELISK -> SpectralCyan
            SentryType.EMBER_BALLISTA -> MoltenAmber
            SentryType.VOID_MONOLITH -> ChronoViolet
        }
        val r = minOf(w, h) * 0.036f
        val pulse = 1f + sin(s.pulseAnim) * 0.08f
        drawCircle(color = baseColor.copy(alpha = 0.20f), radius = r * 1.45f * pulse, center = c)
        drawCircle(color = CharcoalStone, radius = r, center = c)
        drawCircle(color = baseColor, radius = r, center = c, style = Stroke(width = 3.5f))
        drawCircle(color = baseColor, radius = r * 0.42f, center = c)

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

    // 8. Enemies & Marksman Sniper Sightlines (CounterSpy / Time Recoil!)
    for (enemy in sim.enemies) {
        val c = Offset(px(enemy.x), py(enemy.y))
        val r = minOf(w, h) * enemy.kind.radiusNorm * 1.35f

        if (enemy.aimTelegraph > 0f) {
            drawLine(
                color = CrimsonEmber.copy(alpha = 0.45f),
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
            else -> Color(0xFFB33939)
        }

        // Shadow under enemy
        drawOval(
            color = ObsidianVoid.copy(alpha = 0.65f),
            topLeft = Offset(c.x - r * 0.9f, c.y + r * 0.45f),
            size = Size(r * 1.8f, r * 0.6f)
        )

        if (enemy.kind == EnemyKind.BRUTE || enemy.kind == EnemyKind.BOSS) {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = ParchmentIvory.copy(alpha = 0.4f),
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 2.5f)
            )
        } else {
            drawCircle(color = bodyColor, radius = r, center = c)
            drawCircle(color = ObsidianVoid, radius = r * 0.35f, center = Offset(c.x - r * 0.25f, c.y - r * 0.1f))
        }

        // Enemy HP Bar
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
    }

    // 9. Warden Hero (Hooded Reaper-Warden silhouette + directional blade/lantern)
    val heroR = minOf(w, h) * 0.036f
    drawOval(
        color = ObsidianVoid.copy(alpha = 0.7f),
        topLeft = Offset(playerCenter.x - heroR, playerCenter.y + heroR * 0.55f),
        size = Size(heroR * 2f, heroR * 0.65f)
    )
    // Cloak triangle + hood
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
    // Glowing eyes / visor toward facingAngle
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
