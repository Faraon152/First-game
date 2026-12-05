package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.WardenProfile
import com.example.ui.theme.BorderRune
import com.example.ui.theme.CharcoalStone
import com.example.ui.theme.ChronoViolet
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.JadeSoul
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentIvory
import com.example.ui.theme.SpectralCyan
import kotlinx.coroutines.delay
import kotlin.math.hypot

private class ArenaGestureTracker {
    var lastSwipeTimeNs: Long = 0L
    var lastSwipeDirX: Float = 0f
    var lastSwipeDirY: Float = 0f
    var lastTapTimeNs: Long = 0L
    var lastTapPos: Offset = Offset.Zero
}

@Composable
fun GameArenaScreen(
    sector: SectorConfig,
    profile: WardenProfile,
    sentrySkin: SentrySkin = SentrySkin.RUNIC,
    skillRanks: Map<String, Int> = emptyMap(),
    showAbilityHint: Boolean = false,
    onDismissAbilityHint: () -> Unit = {},
    onRunFinished: (RunSummary) -> Unit,
    onAbandonRun: () -> Unit
) {
    val sim = remember(sector.id, profile.userId, sentrySkin, skillRanks) {
        GameSimulation(sector, profile, sentrySkin = sentrySkin, skillRanks = skillRanks)
    }
    var tickCounter by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var selectedSentry by remember { mutableStateOf<SentryType?>(null) }
    var reclaimMode by remember { mutableStateOf(false) }
    var inspectedSentryId by remember { mutableStateOf<Int?>(null) }
    var autoFireState by remember { mutableStateOf(true) }
    var doubleSpeedState by remember { mutableStateOf(false) }
    var reportedFinish by remember { mutableStateOf(false) }
    var abilityHintVisible by remember(showAbilityHint) { mutableStateOf(showAbilityHint) }
    var activeAbilityTooltip by remember { mutableStateOf<String?>(null) }

    // Floating virtual joystick state (pixel space relative to outer arena touch region)
    var joystickAnchor by remember { mutableStateOf<Offset?>(null) }
    var joystickKnob by remember { mutableStateOf<Offset?>(null) }
    val gestureTracker = remember { ArenaGestureTracker() }

    LaunchedEffect(activeAbilityTooltip) {
        if (activeAbilityTooltip != null) {
            delay(4500L)
            activeAbilityTooltip = null
        }
    }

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

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    val showDashHint = {
        activeAbilityTooltip =
            "РЫВОК: сделайте два быстрых свайпа джойстиком в нужном направлении (работает внутри и за границами поля)."
    }
    val showNovaHint = {
        activeAbilityTooltip =
            "СВЕРХНОВА: при 100% заряда дважды быстро нажмите по полю джойстика (не конфликтует со свайпом)."
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight * 1.15f

        @Composable
        fun ArenaPlayfieldContainer(modifier: Modifier = Modifier) {
            var outerRootPos by remember { mutableStateOf(Offset.Zero) }
            var canvasRootPos by remember { mutableStateOf(Offset.Zero) }
            var canvasSizePx by remember { mutableStateOf(IntSize(1, 1)) }

            // Outer Box spans the entire margin around the field so the joystick works outside grid borders too
            Box(
                modifier = modifier
                    .onGloballyPositioned { coords ->
                        outerRootPos = coords.positionInRoot()
                    }
                    .pointerInput(selectedSentry, reclaimMode, isPaused) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            val relToCanvas = down.position - (canvasRootPos - outerRootPos)
                            val cw = canvasSizePx.width.toFloat().coerceAtLeast(1f)
                            val ch = canvasSizePx.height.toFloat().coerceAtLeast(1f)
                            val normX = relToCanvas.x / cw
                            val normY = relToCanvas.y / ch
                            val insideCanvas = normX in 0f..1f && normY in 0f..1f

                            if (selectedSentry != null || reclaimMode) {
                                inspectedSentryId = null
                                if (insideCanvas) {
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
                                }
                                down.consume()
                                return@awaitEachGesture
                            }

                            if (insideCanvas && sim.tryCollectPowerUpAt(normX, normY)) {
                                gestureTracker.lastTapTimeNs = 0L
                                gestureTracker.lastSwipeTimeNs = 0L
                                down.consume()
                                return@awaitEachGesture
                            }

                            val tappedCell = if (insideCanvas) sim.gridCellAt(normX, normY) else null
                            val tappedSentry = tappedCell?.let { sim.sentryAt(it.first, it.second) }

                            val anchor = down.position
                            val downTimeNs = System.nanoTime()
                            joystickAnchor = anchor
                            joystickKnob = anchor

                            val maxRadiusPx = 110f
                            val tapMaxDistPx = 20f
                            val swipeMinDistPx = 42f
                            val swipeMaxDurationNs = 290_000_000L
                            val doubleSwipeWindowNs = 460_000_000L
                            val doubleTapWindowNs = 340_000_000L
                            val doubleTapMaxSpreadPx = 76f

                            var maxDragDist = 0f
                            var swipeProcessedThisTouch = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    joystickAnchor = null
                                    joystickKnob = null
                                    sim.moveInputX = 0f
                                    sim.moveInputY = 0f

                                    val nowNs = System.nanoTime()
                                    if (!swipeProcessedThisTouch && maxDragDist < tapMaxDistPx) {
                                        // Strictly a tap — never chains with swipes
                                        gestureTracker.lastSwipeTimeNs = 0L
                                        if (tappedSentry != null) {
                                            gestureTracker.lastTapTimeNs = 0L
                                            inspectedSentryId = if (inspectedSentryId == tappedSentry.id) null else tappedSentry.id
                                        } else {
                                            inspectedSentryId = null
                                            val isDoubleTap =
                                                (nowNs - gestureTracker.lastTapTimeNs) <= doubleTapWindowNs &&
                                                    hypot(anchor.x - gestureTracker.lastTapPos.x, anchor.y - gestureTracker.lastTapPos.y) <= doubleTapMaxSpreadPx
                                            if (isDoubleTap) {
                                                gestureTracker.lastTapTimeNs = 0L
                                                sim.triggerNova()
                                            } else {
                                                gestureTracker.lastTapTimeNs = nowNs
                                                gestureTracker.lastTapPos = anchor
                                            }
                                        }
                                    } else if (!swipeProcessedThisTouch) {
                                        // Slow drag / movement: clear tap and swipe history
                                        gestureTracker.lastTapTimeNs = 0L
                                        gestureTracker.lastSwipeTimeNs = 0L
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

                                val nowNs = System.nanoTime()
                                if (!swipeProcessedThisTouch &&
                                    dist >= swipeMinDistPx &&
                                    (nowNs - downTimeNs) <= swipeMaxDurationNs
                                ) {
                                    swipeProcessedThisTouch = true
                                    // Swipe never chains with taps
                                    gestureTracker.lastTapTimeNs = 0L
                                    val dirX = delta.x / dist
                                    val dirY = delta.y / dist
                                    val timeSincePrevSwipe = nowNs - gestureTracker.lastSwipeTimeNs
                                    val dot = dirX * gestureTracker.lastSwipeDirX + dirY * gestureTracker.lastSwipeDirY
                                    if (timeSincePrevSwipe <= doubleSwipeWindowNs && dot >= 0.15f) {
                                        gestureTracker.lastSwipeTimeNs = 0L
                                        sim.triggerDash(customDirX = dirX, customDirY = dirY)
                                    } else {
                                        gestureTracker.lastSwipeTimeNs = nowNs
                                        gestureTracker.lastSwipeDirX = dirX
                                        gestureTracker.lastSwipeDirY = dirY
                                    }
                                }

                                change.consume()
                            }
                        }
                    }
                    .padding(horizontal = if (isLandscape) 6.dp else 8.dp, vertical = if (isLandscape) 4.dp else 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = 1.5.dp,
                            color = if (sim.chronoActive) SpectralCyan.copy(alpha = 0.7f) else BorderRune,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .onGloballyPositioned { coords ->
                            canvasRootPos = coords.positionInRoot()
                            canvasSizePx = coords.size
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        @Suppress("UNUSED_EXPRESSION")
                        tickCounter

                        renderArena(
                            sim = sim,
                            placementHighlighted = selectedSentry != null || reclaimMode,
                            reclaimMode = reclaimMode,
                            inspectedSentryId = inspectedSentryId,
                            joystickAnchor = null,
                            joystickKnob = null,
                            textPaint = textPaint
                        )
                    }

                    // Placement prompt pill
                    if (selectedSentry != null || reclaimMode) {
                        val chosen = selectedSentry
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (reclaimMode) CrimsonEmber else MoltenAmber),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = if (reclaimMode) "Нажмите на стража, чтобы разобрать"
                                        else "Поставить: ${chosen?.titleRu} (${chosen?.essenceCost} эсс.)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ParchmentIvory
                                    )
                                    if (chosen != null && !reclaimMode) {
                                        Text(
                                            text = chosen.roleRu,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SpectralCyan,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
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

                    // Active Power-Up Buff Timers strip
                    if (sim.rapidFireTimer > 0f || sim.powerSurgeTimer > 0f || sim.chronoSurgeTimer > 0f) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 8.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (sim.rapidFireTimer > 0f) {
                                ActiveBuffBadge("x2 СКОР ${sim.rapidFireTimer.toInt() + 1}с", MoltenAmber)
                            }
                            if (sim.powerSurgeTimer > 0f) {
                                ActiveBuffBadge("+75% УРОН ${sim.powerSurgeTimer.toInt() + 1}с", CrimsonEmber)
                            }
                            if (sim.chronoSurgeTimer > 0f) {
                                ActiveBuffBadge("x2 ХРОНО ${sim.chronoSurgeTimer.toInt() + 1}с", SpectralCyan)
                            }
                        }
                    }

                    // Warden Fallen +50% Enemy Enrage Banner
                    if (sim.isWardenDead) {
                        Surface(
                            color = CrimsonEmber.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CrimsonEmber),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (selectedSentry != null || reclaimMode) 56.dp else 8.dp)
                        ) {
                            Text(
                                text = "ХРАНИТЕЛЬ ПАЛ • ВОЗРОЖДЕНИЕ ${sim.playerRespawnTimer.toInt() + 1}с • ВРАГИ +50%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentIvory,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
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
                                .padding(
                                    top = when {
                                        sim.isWardenDead -> 36.dp
                                        selectedSentry != null || reclaimMode -> 56.dp
                                        else -> 6.dp
                                    }
                                )
                        )
                    }

                    // Wave Banner
                    AnimatedVisibility(
                        visible = sim.waveBannerTimer > 0f,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.88f),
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
                                    text = when {
                                        sim.currentWave == sector.wavesCount -> "ФИНАЛЬНЫЙ ШТУРМ — ${sector.bossTitleRu.uppercase()}"
                                        sim.currentWave == 1 -> "Локация: ${sim.arenaTheme.titleRu}"
                                        else -> "Отразите натиск и защитите Врата"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ParchmentIvory
                                )
                            }
                        }
                    }

                    // First-Time Wave 1 Ability Gesture Hint
                    if (abilityHintVisible && sim.currentWave == 1 && !isPaused && summary == null && inspectedSentryId == null) {
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, SpectralCyan.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .testTag("wave1_ability_hint_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = SpectralCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "УПРАВЛЕНИЕ СПОСОБНОСТЯМИ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MoltenAmber
                                    )
                                    Text(
                                        text = "• Рывок: два быстрых свайпа джойстиком.\n• Сверхнова: двойное нажатие по полю (при 100%).\n• Удерживайте таймеры «Рывок» / «Сверхнова» для справки.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentIvory
                                    )
                                }
                                Button(
                                    onClick = {
                                        abilityHintVisible = false
                                        onDismissAbilityHint()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SpectralCyan,
                                        contentColor = ObsidianVoid
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("dismiss_ability_hint_button")
                                ) {
                                    Text("ОК", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Floating Long-Press Ability Tooltip
                    val tooltip = activeAbilityTooltip
                    if (tooltip != null) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, ChronoViolet),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .widthIn(max = 420.dp)
                                .clickable { activeAbilityTooltip = null }
                                .testTag("ability_longpress_tooltip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tooltip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentIvory,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Закрыть подсказку",
                                    tint = MistGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Sentry Upgrade Floating Card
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

                // Floating Virtual Joystick Overlay (draws accurately even in margins outside the grid!)
                if (joystickAnchor != null && joystickKnob != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val anchor = joystickAnchor
                        val knob = joystickKnob
                        if (anchor != null && knob != null) {
                            drawCircle(
                                color = ParchmentIvory.copy(alpha = 0.14f),
                                radius = 95f,
                                center = anchor
                            )
                            drawCircle(
                                color = SpectralCyan.copy(alpha = 0.45f),
                                radius = 95f,
                                center = anchor,
                                style = Stroke(width = 2.5f)
                            )
                            drawCircle(
                                color = MoltenAmber.copy(alpha = 0.85f),
                                radius = 34f,
                                center = knob
                            )
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            // LANDSCAPE: Full-height large arena on left/center + all controls vertically on the right side
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    TopCombatHud(
                        tick = tickCounter,
                        sim = sim,
                        doubleSpeed = doubleSpeedState,
                        isLandscape = true,
                        onToggleSpeed = {
                            doubleSpeedState = !doubleSpeedState
                            sim.doubleSpeedEnabled = doubleSpeedState
                        },
                        onPauseClick = { isPaused = true }
                    )
                    ArenaPlayfieldContainer(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                RightVerticalTacticalDock(
                    tick = tickCounter,
                    sim = sim,
                    autoFire = autoFireState,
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
                    onToggleChrono = { sim.toggleChrono() },
                    onShowDashHint = showDashHint,
                    onShowNovaHint = showNovaHint
                )
            }
        } else {
            // PORTRAIT: Top HUD + Arena + Bottom Dock
            Column(modifier = Modifier.fillMaxSize()) {
                TopCombatHud(
                    tick = tickCounter,
                    sim = sim,
                    doubleSpeed = doubleSpeedState,
                    isLandscape = false,
                    onToggleSpeed = {
                        doubleSpeedState = !doubleSpeedState
                        sim.doubleSpeedEnabled = doubleSpeedState
                    },
                    onPauseClick = { isPaused = true }
                )

                ArenaPlayfieldContainer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                BottomTacticalDock(
                    tick = tickCounter,
                    sim = sim,
                    autoFire = autoFireState,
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
                    onToggleChrono = { sim.toggleChrono() },
                    onShowDashHint = showDashHint,
                    onShowNovaHint = showNovaHint
                )
            }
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
                    .background(ObsidianVoid.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        2.dp,
                        if (summary.victory) MoltenAmber else CrimsonEmber
                    ),
                    modifier = Modifier
                        .padding(16.dp)
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = (if (summary.victory) JadeSoul else CrimsonEmber).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (summary.victory) JadeSoul.copy(alpha = 0.6f) else CrimsonEmber.copy(alpha = 0.6f)
                            )
                        ) {
                            Text(
                                text = when {
                                    summary.victory && summary.bossDefeated -> "БОСС ПОВЕРЖЕН: ${sector.bossTitleRu.uppercase()}"
                                    summary.victory -> "РУБЕЖ ЗАЧИЩЕН"
                                    else -> "ОБОРОНА ПРОРВАНА"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.victory) JadeSoul else CrimsonEmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (summary.victory) "ПОБЕДА!" else "ПОРАЖЕНИЕ",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (summary.victory) MoltenAmber else CrimsonEmber,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${sector.nameRu} (${sector.difficultyLabelRu}) • ${summary.locationName.ifBlank { sim.arenaTheme.titleRu }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox("НАГРАДА (ОСКОЛКИ)", "+${summary.shardsEarned}", JadeSoul, Modifier.weight(1f))
                            SummaryStatBox("ВРЕМЯ", formatBattleDuration(summary.durationSec), SpectralCyan, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox("СЧЁТ (x${sector.rewardMultiplier})", "${summary.score}", MoltenAmber, Modifier.weight(1f))
                            SummaryStatBox("УБИТО ВРАГОВ", "${summary.kills} (Хроно: ${summary.chronoKills})", ParchmentIvory, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatBox("ВОЛНА", "${summary.waveReached}/${sector.wavesCount}", ParchmentIvory, Modifier.weight(1f))
                            SummaryStatBox("БАШЕН ПОСТРОЕНО", "${summary.sentriesBuilt}", ChronoViolet, Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(18.dp))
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
                            Icon(Icons.Filled.Home, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("В ЦИТАДЕЛЬ (ДОМОЙ)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
