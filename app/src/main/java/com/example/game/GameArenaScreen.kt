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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.ArrowUpward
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import kotlin.math.hypot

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
    var inspectedSentryId by remember { mutableStateOf<Int?>(null) }
    var autoFireState by remember { mutableStateOf(true) }
    var doubleSpeedState by remember { mutableStateOf(false) }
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight * 1.15f

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP TACTICAL HUD
            TopCombatHud(
                tick = tickCounter,
                sim = sim,
                doubleSpeed = doubleSpeedState,
                isLandscape = isLandscape,
                onToggleSpeed = {
                    doubleSpeedState = !doubleSpeedState
                    sim.doubleSpeedEnabled = doubleSpeedState
                },
                onPauseClick = { isPaused = true }
            )

            // 2. LIVE ARENA CANVAS + TOUCH CONTROLLER (aspect-balanced in landscape!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isLandscape) 2.dp else 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val arenaWidth = if (isLandscape) minOf(maxWidth, maxHeight * 1.68f) else maxWidth
                Box(
                    modifier = Modifier
                        .width(arenaWidth)
                        .fillMaxHeight()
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
                                    inspectedSentryId = null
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

                                val tappedCell = sim.gridCellAt(normX, normY)
                                val tappedSentry = tappedCell?.let { sim.sentryAt(it.first, it.second) }

                                // Virtual floating joystick + tap-to-inspect tower detection
                                val anchor = down.position
                                joystickAnchor = anchor
                                joystickKnob = anchor
                                val maxRadiusPx = 110f
                                var maxDragDist = 0f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        joystickAnchor = null
                                        joystickKnob = null
                                        sim.moveInputX = 0f
                                        sim.moveInputY = 0f
                                        if (maxDragDist < 18f) {
                                            inspectedSentryId = when {
                                                tappedSentry != null && inspectedSentryId == tappedSentry.id -> null
                                                tappedSentry != null -> tappedSentry.id
                                                else -> null
                                            }
                                        }
                                        break
                                    }
                                    val delta = change.position - anchor
                                    val dist = hypot(delta.x, delta.y)
                                    if (dist > maxDragDist) maxDragDist = dist
                                    val clamped = if (dist > maxRadiusPx) {
                                        Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
                                    } else {
                                        delta
                                    }
                                    joystickKnob = anchor + clamped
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
                        inspectedSentryId = inspectedSentryId,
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

                // Active Final Boss HP Bar
                val activeBoss = sim.activeBoss()
                if (activeBoss != null) {
                    BossHealthBanner(
                        bossTitle = sector.bossTitleRu,
                        boss = activeBoss,
                        compact = isLandscape,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (selectedSentry != null || reclaimMode) 44.dp else 6.dp)
                    )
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
                                text = if (sim.currentWave == sector.wavesCount) {
                                    "ФИНАЛЬНЫЙ ШТУРМ — ${sector.bossTitleRu.uppercase()}"
                                } else {
                                    "Отразите натиск и защитите Врата"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentIvory
                            )
                        }
                    }
                }
                // Sentry Upgrade Floating Card (when player taps an existing tower)
                val inspectedSentry = inspectedSentryId?.let { sim.sentryById(it) }
                if (inspectedSentry != null && selectedSentry == null && !reclaimMode) {
                    SentryUpgradeCard(
                        tick = tickCounter,
                        sim = sim,
                        sentry = inspectedSentry,
                        onUpgrade = { sim.upgradeSentry(inspectedSentry.id) },
                        onReclaim = {
                            if (sim.reclaimSentryById(inspectedSentry.id)) {
                                inspectedSentryId = null
                            }
                        },
                        onClose = { inspectedSentryId = null },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                }
            }

            // 3. BOTTOM COMBAT ABILITIES + PVZ SENTRY DOCK
            BottomTacticalDock(
                tick = tickCounter,
                sim = sim,
                autoFire = autoFireState,
                isLandscape = isLandscape,
                selectedSentry = selectedSentry,
                reclaimMode = reclaimMode,
                onSelectSentry = { type ->
                    inspectedSentryId = null
                    reclaimMode = false
                    selectedSentry = if (selectedSentry == type) null else type
                },
                onToggleReclaim = {
                    inspectedSentryId = null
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
private fun BossHealthBanner(
    bossTitle: String,
    boss: EnemyUnit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.75f)),
        modifier = modifier
            .widthIn(max = if (compact) 280.dp else 320.dp)
            .fillMaxWidth(if (compact) 0.55f else 0.78f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "БОСС: $bossTitle",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MoltenAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${boss.hp.toInt()}/${boss.maxHp.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentIvory
                )
            }
            Spacer(Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = { (boss.hp / boss.maxHp).coerceIn(0f, 1f) },
                color = CrimsonEmber,
                trackColor = AshSlate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            if (boss.maxShieldHp > 0f && boss.shieldHp > 0f) {
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { (boss.shieldHp / boss.maxShieldHp).coerceIn(0f, 1f) },
                    color = SpectralCyan,
                    trackColor = AshSlate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun TopCombatHud(
    tick: Int,
    sim: GameSimulation,
    doubleSpeed: Boolean,
    isLandscape: Boolean,
    onToggleSpeed: () -> Unit,
    onPauseClick: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    Surface(
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "В ${sim.currentWave}/${sim.sector.wavesCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MoltenAmber
                    )
                    Text(
                        text = "ЭСС:${sim.essence}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpectralCyan
                    )
                    Text(
                        text = "${sim.score}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentIvory
                    )
                    if (sim.comboCount >= 2) {
                        Text(
                            text = "x${sim.comboCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGlow
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudBar(
                        label = "ВР ${(sim.gateHp).toInt()}",
                        progress = (sim.gateHp / sim.gateMaxHp).coerceIn(0f, 1f),
                        color = MoltenAmber,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = "ХР ${(sim.playerHp).toInt()}",
                        progress = (sim.playerHp / sim.playerMaxHp).coerceIn(0f, 1f),
                        color = JadeSoul,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (sim.chronoActive) "ХРО!" else "ХРО ${(sim.chronoEnergy).toInt()}%",
                        progress = (sim.chronoEnergy / sim.chronoMaxEnergy).coerceIn(0f, 1f),
                        color = SpectralCyan,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                SpeedToggleChip(
                    doubleSpeed = doubleSpeed,
                    compact = true,
                    onClick = onToggleSpeed
                )

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("pause_battle_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Пауза",
                        tint = ParchmentIvory,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpeedToggleChip(
                            doubleSpeed = doubleSpeed,
                            compact = false,
                            onClick = onToggleSpeed
                        )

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
                        compact = false,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = "ХРАНИТЕЛЬ ${(sim.playerHp).toInt()}",
                        progress = (sim.playerHp / sim.playerMaxHp).coerceIn(0f, 1f),
                        color = JadeSoul,
                        compact = false,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (sim.chronoActive) "ХРОНО АКТИВ" else "ХРОНО ${(sim.chronoEnergy).toInt()}%",
                        progress = (sim.chronoEnergy / sim.chronoMaxEnergy).coerceIn(0f, 1f),
                        color = SpectralCyan,
                        compact = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedToggleChip(
    doubleSpeed: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (doubleSpeed) MoltenAmber else AshSlate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (doubleSpeed) MoltenAmber else BorderRune),
        modifier = Modifier
            .height(if (compact) 32.dp else 38.dp)
            .clickable(onClick = onClick)
            .testTag("speed_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.FastForward,
                contentDescription = if (doubleSpeed) "Скорость x2" else "Скорость x1",
                tint = if (doubleSpeed) ObsidianVoid else MistGray,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = if (doubleSpeed) "x2" else "x1",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (doubleSpeed) ObsidianVoid else ParchmentIvory
            )
        }
    }
}

@Composable
private fun HudBar(
    label: String,
    progress: Float,
    color: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = if (compact) 10.sp else 11.sp,
            color = MistGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = AshSlate,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 4.dp else 5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun BottomTacticalDock(
    tick: Int,
    sim: GameSimulation,
    autoFire: Boolean,
    isLandscape: Boolean,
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
        if (isLandscape) {
            // Single sleek horizontal row in landscape so the arena gets maximum vertical breathing room!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionAbilityButton(
                    label = if (sim.chronoActive) "СТОП" else "ХРОНО",
                    icon = Icons.Filled.Timelapse,
                    accent = SpectralCyan,
                    active = sim.chronoActive,
                    enabled = sim.chronoActive || sim.chronoEnergy >= 22f,
                    compact = true,
                    onClick = onToggleChrono,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("chrono_shift_button")
                )
                ActionAbilityButton(
                    label = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "РЫВОК",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    active = sim.dashActiveTimer > 0f,
                    enabled = sim.dashCooldown <= 0f,
                    compact = true,
                    onClick = onDash,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("dash_button")
                )
                val novaReady = sim.novaCharge >= sim.novaMaxCharge
                ActionAbilityButton(
                    label = if (novaReady) "НОВА!" else "${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    active = novaReady,
                    enabled = novaReady,
                    compact = true,
                    onClick = onNova,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("nova_button")
                )
                StrikeAutoToggleButton(
                    autoFire = autoFire,
                    compact = true,
                    onAttack = onAttack,
                    onSetAutoFire = onSetAutoFire,
                    modifier = Modifier.weight(1.30f)
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(BorderRune)
                )

                SentryCardButton(
                    type = SentryType.HARVESTER,
                    icon = Icons.Filled.Bolt,
                    accent = JadeSoul,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.HARVESTER,
                    compact = true,
                    onClick = { onSelectSentry(SentryType.HARVESTER) },
                    modifier = Modifier.weight(0.76f)
                )
                SentryCardButton(
                    type = SentryType.FROST_OBELISK,
                    icon = Icons.Filled.AcUnit,
                    accent = SpectralCyan,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.FROST_OBELISK,
                    compact = true,
                    onClick = { onSelectSentry(SentryType.FROST_OBELISK) },
                    modifier = Modifier.weight(0.76f)
                )
                SentryCardButton(
                    type = SentryType.EMBER_BALLISTA,
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = MoltenAmber,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.EMBER_BALLISTA,
                    compact = true,
                    onClick = { onSelectSentry(SentryType.EMBER_BALLISTA) },
                    modifier = Modifier.weight(0.76f)
                )
                SentryCardButton(
                    type = SentryType.VOID_MONOLITH,
                    icon = Icons.Filled.Shield,
                    accent = ChronoViolet,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.VOID_MONOLITH,
                    compact = true,
                    onClick = { onSelectSentry(SentryType.VOID_MONOLITH) },
                    modifier = Modifier.weight(0.76f)
                )
                Surface(
                    color = if (reclaimMode) CrimsonEmber.copy(alpha = 0.25f) else CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (reclaimMode) CrimsonEmber else BorderRune),
                    modifier = Modifier
                        .height(42.dp)
                        .clickable(onClick = onToggleReclaim)
                        .testTag("reclaim_sentry_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Снять стража",
                            tint = if (reclaimMode) CrimsonEmber else MistGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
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
                        compact = false,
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
                        compact = false,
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
                        compact = false,
                        onClick = onNova,
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("nova_button")
                    )
                    StrikeAutoToggleButton(
                        autoFire = autoFire,
                        compact = false,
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
                        compact = false,
                        onClick = { onSelectSentry(SentryType.HARVESTER) },
                        modifier = Modifier.weight(1f)
                    )
                    SentryCardButton(
                        type = SentryType.FROST_OBELISK,
                        icon = Icons.Filled.AcUnit,
                        accent = SpectralCyan,
                        essence = sim.essence,
                        selected = selectedSentry == SentryType.FROST_OBELISK,
                        compact = false,
                        onClick = { onSelectSentry(SentryType.FROST_OBELISK) },
                        modifier = Modifier.weight(1f)
                    )
                    SentryCardButton(
                        type = SentryType.EMBER_BALLISTA,
                        icon = Icons.Filled.LocalFireDepartment,
                        accent = MoltenAmber,
                        essence = sim.essence,
                        selected = selectedSentry == SentryType.EMBER_BALLISTA,
                        compact = false,
                        onClick = { onSelectSentry(SentryType.EMBER_BALLISTA) },
                        modifier = Modifier.weight(1f)
                    )
                    SentryCardButton(
                        type = SentryType.VOID_MONOLITH,
                        icon = Icons.Filled.Shield,
                        accent = ChronoViolet,
                        essence = sim.essence,
                        selected = selectedSentry == SentryType.VOID_MONOLITH,
                        compact = false,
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
}

@Composable
private fun ActionAbilityButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    active: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = when {
            active -> accent.copy(alpha = 0.26f)
            enabled -> CharcoalStone
            else -> ObsidianVoid
        },
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) accent else if (enabled) accent.copy(alpha = 0.55f) else BorderRune
        ),
        modifier = modifier
            .height(if (compact) 42.dp else 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else MistGray.copy(alpha = 0.45f),
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 10.sp else 11.sp,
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
    compact: Boolean,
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
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.height(if (compact) 42.dp else 48.dp)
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
                    .padding(horizontal = if (compact) 4.dp else 6.dp)
                    .testTag("strike_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FlashOn,
                    contentDescription = "Удар",
                    tint = if (!autoFire) ObsidianVoid else MoltenAmber,
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "УДАР",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 10.sp else 11.sp,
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
                    .padding(horizontal = if (compact) 4.dp else 6.dp)
                    .testTag("toggle_autofire_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 5.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (autoFire) ObsidianVoid else MistGray.copy(alpha = 0.45f))
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "АВТО",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 10.sp else 11.sp,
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
    compact: Boolean,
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
            .height(if (compact) 42.dp else 50.dp)
            .clickable(onClick = onClick)
            .testTag("sentry_card_${type.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = if (compact) 2.dp else 4.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.titleRu,
                    tint = if (canAfford) accent else MistGray.copy(alpha = 0.45f),
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "${type.essenceCost}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 10.sp else 11.sp,
                    color = if (canAfford) accent else CrimsonEmber.copy(alpha = 0.7f)
                )
            }
            if (!compact) {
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
}

@Composable
private fun SentryUpgradeCard(
    tick: Int,
    sim: GameSimulation,
    sentry: PlacedSentry,
    onUpgrade: () -> Unit,
    onReclaim: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    val upgradeCost = sim.sentryUpgradeCost(sentry)
    val refund = sim.sentrySellRefund(sentry)
    val canAfford = upgradeCost != null && sim.essence >= upgradeCost
    val accent = when (sentry.type) {
        SentryType.HARVESTER -> JadeSoul
        SentryType.FROST_OBELISK -> SpectralCyan
        SentryType.EMBER_BALLISTA -> MoltenAmber
        SentryType.VOID_MONOLITH -> ChronoViolet
    }

    Surface(
        color = ObsidianSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("sentry_upgrade_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sentry.type.titleRu} • Ур. ${sentry.level}/${sim.maxSentryLevel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (upgradeCost != null) {
                            "${sim.sentryUpgradePreview(sentry)} • HP ${sentry.hp.toInt()}/${sentry.maxHp.toInt()}"
                        } else {
                            "Максимальный уровень • HP ${sentry.hp.toInt()}/${sentry.maxHp.toInt()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Закрыть",
                        tint = MistGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (upgradeCost != null) {
                    Button(
                        onClick = onUpgrade,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoltenAmber,
                            contentColor = ObsidianVoid,
                            disabledContainerColor = AshSlate,
                            disabledContentColor = MistGray.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(44.dp)
                            .testTag("upgrade_sentry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "УЛУЧШИТЬ • $upgradeCost",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "МАКС. УРОВЕНЬ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onReclaim,
                    border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonEmber),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(44.dp)
                        .testTag("sell_sentry_button")
                ) {
                    Text(
                        text = "СНЯТЬ +$refund",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
