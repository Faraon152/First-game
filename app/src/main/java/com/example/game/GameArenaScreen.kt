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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.data.DEFAULT_WAVES_DECK_IDS
import com.example.data.DeckCard
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.ShopItemId
import com.example.data.ShopPersistenceState
import com.example.data.StoryStageMechanic
import com.example.data.TacticalItemType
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
    deckCardIds: List<String> = DEFAULT_WAVES_DECK_IDS,
    shopState: ShopPersistenceState = ShopPersistenceState(),
    activeSupplies: List<ShopItemId> = emptyList(),
    storySpeakerRu: String? = null,
    storyDialogueRu: String? = null,
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    showAbilityHint: Boolean = false,
    onAbilityHintShown: () -> Unit = {},
    onRunFinished: (RunSummary) -> Unit,
    onAbandonRun: () -> Unit
) {
    val sim = remember(sector.id, profile.userId, sentrySkin, skillRanks, deckCardIds, shopState, activeSupplies) {
        GameSimulation(
            sector = sector,
            profile = profile,
            sentrySkin = sentrySkin,
            skillRanks = skillRanks,
            deckCardIds = deckCardIds,
            shopState = shopState,
            activeSupplies = activeSupplies
        )
    }
    var tickCounter by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var selectedSentry by remember { mutableStateOf<SentryType?>(null) }
    var selectedItem by remember { mutableStateOf<TacticalItemType?>(null) }
    var selectedConveyorUid by remember { mutableStateOf<Int?>(null) }
    var reclaimMode by remember { mutableStateOf(false) }
    var inspectedSentryId by remember { mutableStateOf<Int?>(null) }
    var autoFireState by remember { mutableStateOf(true) }
    var speedMultiplierState by remember { mutableIntStateOf(1) }
    var finishedSummaryState by remember(sim) { mutableStateOf<RunSummary?>(null) }
    var reportedFinish by remember(sim) { mutableStateOf(false) }

    var abilityHintVisible by remember(sim, showAbilityHint) { mutableStateOf(showAbilityHint) }
    var storyDispatchVisible by remember(sim, storyDialogueRu) { mutableStateOf(!storyDialogueRu.isNullOrBlank()) }
    var hintCountRecorded by remember(sim) { mutableStateOf(false) }
    var activeAbilityTooltip by remember { mutableStateOf<String?>(null) }

    // Floating virtual joystick state
    var joystickAnchor by remember { mutableStateOf<Offset?>(null) }
    var joystickKnob by remember { mutableStateOf<Offset?>(null) }
    val gestureTracker = remember { ArenaGestureTracker() }
    val renderCache = remember(sim) { ArenaRenderCache() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (finishedSummaryState == null) {
                    isPaused = true
                }
                GameSoundEngine.onAppBackgrounded()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                GameSoundEngine.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            GameSoundEngine.stopAllSounds()
        }
    }

    LaunchedEffect(storyDispatchVisible, sim) {
        if (storyDispatchVisible) {
            delay(4600L)
            storyDispatchVisible = false
        }
    }

    // Record & auto-hide Wave 1 tutorial hint after 3 seconds (stops permanently after 3 showings)
    LaunchedEffect(abilityHintVisible, sim) {
        if (abilityHintVisible) {
            if (!hintCountRecorded) {
                hintCountRecorded = true
                onAbilityHintShown()
            }
            delay(3000L)
            abilityHintVisible = false
        }
    }

    LaunchedEffect(activeAbilityTooltip) {
        if (activeAbilityTooltip != null) {
            delay(4000L)
            activeAbilityTooltip = null
        }
    }

    BackHandler {
        if (finishedSummaryState == null) {
            if (showExitConfirm) {
                showExitConfirm = false
            } else {
                isPaused = !isPaused
            }
        }
    }

    LaunchedEffect(sim, isPaused, showExitConfirm) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastNanos == 0L) lastNanos = frameTimeNanos
                val rawDt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameTimeNanos
                if (!isPaused && !showExitConfirm && finishedSummaryState == null) {
                    sim.step(rawDt)
                    val sounds = sim.drainSounds()
                    val finished = sim.finishedSummary
                    if (finished != null) {
                        finishedSummaryState = finished
                        GameSoundEngine.stopCombatAndPlayFinish(
                            if (finished.victory) SoundEvent.VICTORY else SoundEvent.DEFEAT
                        )
                    } else {
                        sounds.forEach { sound -> GameSoundEngine.play(sound) }
                    }
                    tickCounter++
                }
            }
        }
    }

    val summary = finishedSummaryState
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

    val handleSelectDeckCard: (DeckCard) -> Unit = { card ->
        inspectedSentryId = null
        reclaimMode = false
        selectedConveyorUid = null
        GameSoundEngine.play(SoundEvent.UI_CLICK)
        when (card) {
            is DeckCard.SentryCard -> {
                selectedItem = null
                selectedSentry = if (selectedSentry == card.sentry) null else card.sentry
            }
            is DeckCard.ItemCard -> {
                selectedSentry = null
                when {
                    card.item.isPassive -> {
                        activeAbilityTooltip = "${card.titleRu} (Пассивно): ${card.roleRu}"
                    }
                    card.item == TacticalItemType.GATE_REPAIR_SEAL || card.item == TacticalItemType.WAR_HORN -> {
                        selectedItem = null
                        sim.tryUseTacticalItem(card.item)
                    }
                    else -> {
                        selectedItem = if (selectedItem == card.item) null else card.item
                    }
                }
            }
        }
    }

    val handleSelectConveyorEntry: (ConveyorCardEntry) -> Unit = { entry ->
        inspectedSentryId = null
        reclaimMode = false
        selectedSentry = null
        selectedItem = null
        GameSoundEngine.play(SoundEvent.UI_CLICK)
        selectedConveyorUid = if (selectedConveyorUid == entry.uid) null else entry.uid
    }

    val placementActive = selectedSentry != null || selectedItem != null || selectedConveyorUid != null || reclaimMode

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isLandscape = maxWidth > maxHeight * 1.15f

        @Composable
        fun ArenaPlayfieldContainer(modifier: Modifier = Modifier) {
            var outerRootPos by remember { mutableStateOf(Offset.Zero) }
            var canvasRootPos by remember { mutableStateOf(Offset.Zero) }
            var canvasSizePx by remember { mutableStateOf(IntSize(1, 1)) }

            Box(
                modifier = modifier
                    .onGloballyPositioned { coords -> outerRootPos = coords.positionInRoot() }
                    .pointerInput(selectedSentry, selectedItem, selectedConveyorUid, reclaimMode, isPaused, showExitConfirm) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            val relToCanvas = down.position - (canvasRootPos - outerRootPos)
                            val cw = canvasSizePx.width.toFloat().coerceAtLeast(1f)
                            val ch = canvasSizePx.height.toFloat().coerceAtLeast(1f)
                            val normX = relToCanvas.x / cw
                            val normY = relToCanvas.y / ch
                            val insideCanvas = normX in 0f..1f && normY in 0f..1f
                            val inLeftJoystickZone = normX < GATE_LINE_X

                            if ((selectedSentry != null || selectedItem != null || selectedConveyorUid != null || reclaimMode) && !inLeftJoystickZone) {
                                inspectedSentryId = null
                                if (insideCanvas) {
                                    val cell = sim.gridCellAt(normX, normY)
                                    if (cell != null) {
                                        val convUid = selectedConveyorUid
                                        val actItem = selectedItem
                                        if (convUid != null) {
                                            if (sim.tryUseConveyorEntry(convUid, lane = cell.first, col = cell.second)) {
                                                selectedConveyorUid = null
                                            }
                                        } else if (actItem != null) {
                                            if (sim.tryUseTacticalItem(actItem, lane = cell.first, col = cell.second)) {
                                                selectedItem = null
                                            }
                                        } else {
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
                                }
                                down.consume()
                                return@awaitEachGesture
                            }

                            if (insideCanvas && !inLeftJoystickZone && sim.tryCollectPowerUpAt(normX, normY)) {
                                gestureTracker.lastTapTimeNs = 0L
                                gestureTracker.lastSwipeTimeNs = 0L
                                down.consume()
                                return@awaitEachGesture
                            }

                            val tappedCell = if (insideCanvas && !inLeftJoystickZone) sim.gridCellAt(normX, normY) else null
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
                                    if (!swipeProcessedThisTouch && maxDragDist < tapMaxDistPx && !inLeftJoystickZone) {
                                        gestureTracker.lastSwipeTimeNs = 0L
                                        if (tappedSentry != null) {
                                            gestureTracker.lastTapTimeNs = 0L
                                            inspectedSentryId = if (inspectedSentryId == tappedSentry.id) null else tappedSentry.id
                                            GameSoundEngine.play(SoundEvent.UI_CLICK)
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
                    .padding(
                        start = if (isLandscape) 18.dp else 14.dp,
                        end = if (isLandscape) 6.dp else 8.dp,
                        top = 4.dp,
                        bottom = 4.dp
                    ),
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
                            placementHighlighted = placementActive,
                            reclaimMode = reclaimMode,
                            inspectedSentryId = inspectedSentryId,
                            joystickAnchor = null,
                            joystickKnob = null,
                            textPaint = textPaint,
                            cache = renderCache
                        )
                    }

                    // Placement prompt pill
                    if (placementActive) {
                        val chosenSentry = selectedSentry
                        val chosenItem = selectedItem
                        val chosenConveyor = selectedConveyorUid
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.72f),
                            shape = HudPanelShape,
                            border = BorderStroke(1.2.dp, (if (reclaimMode) CrimsonEmber else MoltenAmber).copy(alpha = 0.85f)),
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
                                        text = when {
                                            reclaimMode -> "Нажмите на стража, чтобы разобрать"
                                            chosenConveyor != null && sim.stageMechanic == StoryStageMechanic.RUNE_BOWLING ->
                                                "Выберите линию слева для запуска катящегося щита!"
                                            chosenConveyor != null -> "Выберите свободную клетку на поле (бесплатно)"
                                            chosenItem != null -> "Применить: ${chosenItem.titleRu} (${chosenItem.essenceCost} эсс.)"
                                            else -> "Поставить: ${chosenSentry?.titleRu} (${chosenSentry?.essenceCost} эсс.)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ParchmentIvory
                                    )
                                    val sub = when {
                                        chosenItem != null && !reclaimMode -> chosenItem.roleRu
                                        chosenSentry != null && !reclaimMode -> chosenSentry.roleRu
                                        else -> null
                                    }
                                    if (sub != null) {
                                        Text(
                                            text = sub,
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
                                            selectedItem = null
                                            selectedConveyorUid = null
                                            reclaimMode = false
                                        }
                                )
                            }
                        }
                    }

                    // Active Power-Up Buff Timers strip
                    if (sim.rapidFireTimer > 0f || sim.powerSurgeTimer > 0f || sim.chronoSurgeTimer > 0f || sim.warHornTimer > 0f) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 8.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (sim.rapidFireTimer > 0f) ActiveBuffBadge("x2 СКОР ${sim.rapidFireTimer.toInt() + 1}с", MoltenAmber)
                            if (sim.powerSurgeTimer > 0f) ActiveBuffBadge("+75% УРОН ${sim.powerSurgeTimer.toInt() + 1}с", CrimsonEmber)
                            if (sim.chronoSurgeTimer > 0f) ActiveBuffBadge("x2 ХРОНО ${sim.chronoSurgeTimer.toInt() + 1}с", SpectralCyan)
                            if (sim.warHornTimer > 0f) ActiveBuffBadge("ГОРН +55% ${sim.warHornTimer.toInt() + 1}с", JadeSoul)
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
                                .padding(top = if (placementActive) 56.dp else 8.dp)
                        ) {
                            Text(
                                text = "ХРАНИТЕЛЬ ПАЛ • ВОЗР. ${sim.playerRespawnTimer.toInt() + 1}с • ВРАГИ +50%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ParchmentIvory,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Story Stage Objective Pill (shown only on stages with special mechanics)
                    val objectiveText = sim.stageObjectiveStatusRu()
                    if (objectiveText != null) {
                        val objColor = if (sim.stageObjectiveCompleted) JadeSoul else MoltenAmber
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, objColor.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 8.dp, top = 8.dp)
                                .testTag("stage_objective_pill")
                        ) {
                            Text(
                                text = if (sim.stageObjectiveCompleted && sim.stageMechanic != StoryStageMechanic.ASH_STORM_SURVIVE_GATE) "✓ $objectiveText" else objectiveText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = objColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Active Final Boss HP Bar (tracks splitting phases too!)
                    val bosses = sim.activeBosses()
                    if (bosses.isNotEmpty()) {
                        BossHealthBanner(
                            bossTitle = sector.bossTitleRu,
                            activeBosses = bosses,
                            compact = isLandscape,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(
                                    top = when {
                                        sim.isWardenDead -> 36.dp
                                        placementActive -> 56.dp
                                        else -> 6.dp
                                    }
                                )
                        )
                    }

                    // Wave 1 Translucent Story Dialogue Dispatch
                    AnimatedVisibility(
                        visible = storyDispatchVisible && !abilityHintVisible && sim.currentWave == 1 && !isPaused && summary == null && !storyDialogueRu.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .clickable { storyDispatchVisible = false }
                                .testTag("story_wave1_dispatch")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = storySpeakerRu ?: "Хроника Врат",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MoltenAmber
                                )
                                Text(
                                    text = storyDialogueRu.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentIvory.copy(alpha = 0.94f)
                                )
                            }
                        }
                    }

                    // Wave Banner
                    AnimatedVisibility(
                        visible = sim.waveBannerTimer > 0f,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, MoltenAmber.copy(alpha = 0.72f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("ВОЛНА ${sim.currentWave} / ${sector.wavesCount}", style = MaterialTheme.typography.headlineLarge, color = MoltenAmber)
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

                    // Auto-Dismissing Wave 1 Hint (3 seconds, shown max 3 expeditions)
                    AnimatedVisibility(
                        visible = abilityHintVisible && sim.currentWave == 1 && !isPaused && summary == null && inspectedSentryId == null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.48f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .testTag("wave1_ability_hint_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("УПРАВЛЕНИЕ СПОСОБНОСТЯМИ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MoltenAmber)
                                    Text(
                                        text = "• Рывок: два быстрых свайпа.\n• Сверхнова: двойное нажатие по полю.\n• Удерживайте любую башню или навык для описания.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentIvory.copy(alpha = 0.92f)
                                    )
                                }
                                Button(
                                    onClick = { abilityHintVisible = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SpectralCyan.copy(alpha = 0.78f),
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

                    // Floating Long-Press Card/Item/Ability Tooltip
                    val tooltip = activeAbilityTooltip
                    if (tooltip != null) {
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.50f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ChronoViolet.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .widthIn(max = 440.dp)
                                .clickable { activeAbilityTooltip = null }
                                .testTag("ability_longpress_tooltip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tooltip, style = MaterialTheme.typography.labelSmall, color = ParchmentIvory.copy(alpha = 0.95f), modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть подсказку", tint = MistGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Sentry Upgrade Floating Card
                    val inspectedSentry = inspectedSentryId?.let { sim.sentryById(it) }
                    if (inspectedSentry != null && !placementActive) {
                        SentryUpgradeCard(
                            tick = tickCounter,
                            sim = sim,
                            sentry = inspectedSentry,
                            onUpgrade = { sim.upgradeSentry(inspectedSentry.id) },
                            onReclaim = {
                                if (sim.reclaimSentryById(inspectedSentry.id)) inspectedSentryId = null
                            },
                            onClose = { inspectedSentryId = null },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // Floating Virtual Joystick Overlay
                if (joystickAnchor != null && joystickKnob != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val anchor = joystickAnchor
                        val knob = joystickKnob
                        if (anchor != null && knob != null) {
                            drawCircle(color = ParchmentIvory.copy(alpha = 0.14f), radius = 95f, center = anchor)
                            drawCircle(color = SpectralCyan.copy(alpha = 0.45f), radius = 95f, center = anchor, style = Stroke(width = 2.5f))
                            drawCircle(color = MoltenAmber.copy(alpha = 0.85f), radius = 34f, center = knob)
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TopCombatHud(
                        tick = tickCounter,
                        sim = sim,
                        speedMultiplier = speedMultiplierState,
                        soundEnabled = soundEnabled,
                        isLandscape = true,
                        onToggleSpeed1or2 = {
                            sim.toggleSpeed1or2()
                            speedMultiplierState = sim.speedMultiplier
                            GameSoundEngine.play(SoundEvent.UI_CLICK)
                        },
                        onSelectSpeed = { mult ->
                            sim.selectSpeedMultiplier(mult)
                            speedMultiplierState = sim.speedMultiplier
                            GameSoundEngine.play(SoundEvent.UI_CLICK)
                        },
                        onToggleSound = onToggleSound,
                        onPauseClick = {
                            GameSoundEngine.play(SoundEvent.UI_CLICK)
                            isPaused = true
                        },
                        onExitMenuClick = {
                            GameSoundEngine.play(SoundEvent.UI_CLICK)
                            showExitConfirm = true
                        }
                    )
                    ArenaPlayfieldContainer(modifier = Modifier.weight(1f).fillMaxWidth())
                }

                RightVerticalTacticalDock(
                    tick = tickCounter,
                    sim = sim,
                    deckCardIds = deckCardIds,
                    autoFire = autoFireState,
                    selectedSentry = selectedSentry,
                    selectedItem = selectedItem,
                    selectedConveyorUid = selectedConveyorUid,
                    reclaimMode = reclaimMode,
                    onSelectCard = handleSelectDeckCard,
                    onSelectConveyorEntry = handleSelectConveyorEntry,
                    onToggleReclaim = {
                        inspectedSentryId = null
                        selectedSentry = null
                        selectedItem = null
                        selectedConveyorUid = null
                        reclaimMode = !reclaimMode
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onAttack = { sim.triggerPrimaryAttack() },
                    onSetAutoFire = { enabled ->
                        autoFireState = enabled
                        sim.autoFireEnabled = enabled
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onToggleChrono = { sim.toggleChrono() },
                    onShowTooltip = { msg -> activeAbilityTooltip = msg }
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TopCombatHud(
                    tick = tickCounter,
                    sim = sim,
                    speedMultiplier = speedMultiplierState,
                    soundEnabled = soundEnabled,
                    isLandscape = false,
                    onToggleSpeed1or2 = {
                        sim.toggleSpeed1or2()
                        speedMultiplierState = sim.speedMultiplier
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onSelectSpeed = { mult ->
                        sim.selectSpeedMultiplier(mult)
                        speedMultiplierState = sim.speedMultiplier
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onToggleSound = onToggleSound,
                    onPauseClick = {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        isPaused = true
                    },
                    onExitMenuClick = {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        showExitConfirm = true
                    }
                )

                ArenaPlayfieldContainer(modifier = Modifier.weight(1f).fillMaxWidth())

                BottomTacticalDock(
                    tick = tickCounter,
                    sim = sim,
                    deckCardIds = deckCardIds,
                    autoFire = autoFireState,
                    selectedSentry = selectedSentry,
                    selectedItem = selectedItem,
                    selectedConveyorUid = selectedConveyorUid,
                    reclaimMode = reclaimMode,
                    onSelectCard = handleSelectDeckCard,
                    onSelectConveyorEntry = handleSelectConveyorEntry,
                    onToggleReclaim = {
                        inspectedSentryId = null
                        selectedSentry = null
                        selectedItem = null
                        selectedConveyorUid = null
                        reclaimMode = !reclaimMode
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onAttack = { sim.triggerPrimaryAttack() },
                    onSetAutoFire = { enabled ->
                        autoFireState = enabled
                        sim.autoFireEnabled = enabled
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                    },
                    onToggleChrono = { sim.toggleChrono() },
                    onShowTooltip = { msg -> activeAbilityTooltip = msg }
                )
            }
        }

        // DIRECT EXIT CONFIRM OVERLAY (accessible via Home button in both Portrait & Landscape!)
        if (showExitConfirm && summary == null) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, BorderRune),
                    modifier = Modifier.padding(16.dp).widthIn(max = 380.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ВЫЙТИ В МЕНЮ?", style = MaterialTheme.typography.headlineSmall, color = MoltenAmber)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Текущий прогресс волны ${sim.currentWave}/${sector.wavesCount} будет прерван.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showExitConfirm = false },
                                border = BorderStroke(1.dp, BorderRune),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("НАЗАД", color = ParchmentIvory)
                            }
                            Button(
                                onClick = {
                                    GameSoundEngine.stopAllSounds()
                                    onAbandonRun()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonEmber, contentColor = ParchmentIvory),
                                shape = HudCrestShape,
                                modifier = Modifier.weight(1f).height(46.dp).testTag("confirm_exit_menu_button")
                            ) {
                                Text("В МЕНЮ", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // PAUSE OVERLAY (Scrollable so Landscape never clips!)
        if (isPaused && summary == null && !showExitConfirm) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = HudPanelShape,
                    border = BorderStroke(1.5.dp, BorderRune),
                    modifier = Modifier.padding(16.dp).widthIn(max = 380.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ПАУЗА", style = MaterialTheme.typography.headlineLarge, color = MoltenAmber)
                        Spacer(Modifier.height(4.dp))
                        Text("${sector.nameRu} • Волна ${sim.currentWave}/${sector.wavesCount}", style = MaterialTheme.typography.bodyMedium, color = MistGray)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { isPaused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = MoltenAmber, contentColor = ObsidianVoid),
                            shape = HudCrestShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_battle_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ПРОДОЛЖИТЬ БОЙ", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                GameSoundEngine.stopAllSounds()
                                onAbandonRun()
                            },
                            border = BorderStroke(1.dp, CrimsonEmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonEmber),
                            shape = HudCrestShape,
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("abandon_battle_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ВЫЙТИ В МЕНЮ (ЦИТАДЕЛЬ)")
                        }
                    }
                }
            }
        }

        // VICTORY / DEFEAT SUMMARY OVERLAY (Guaranteed visible + scrollable + adaptive Landscape!)
        if (summary != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.92f))
                    .testTag("battle_summary_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CharcoalStone,
                    shape = HudPanelShape,
                    border = BorderStroke(2.dp, if (summary.victory) MoltenAmber else CrimsonEmber),
                    modifier = Modifier
                        .padding(14.dp)
                        .widthIn(max = if (isLandscape) 640.dp else 440.dp)
                        .fillMaxWidth()
                ) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SummaryHeaderAndReward(summary = summary, sector = sector, simThemeTitle = sim.arenaTheme.titleRu)
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        GameSoundEngine.stopAllSounds()
                                        onAbandonRun()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (summary.victory) MoltenAmber else ParchmentIvory,
                                        contentColor = ObsidianVoid
                                    ),
                                    shape = HudCrestShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("finish_return_citadel_button")
                                ) {
                                    Icon(Icons.Filled.Home, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("В ЦИТАДЕЛЬ (МЕНЮ)", fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1.05f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SummaryStatsGrid(summary = summary, sector = sector)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SummaryHeaderAndReward(summary = summary, sector = sector, simThemeTitle = sim.arenaTheme.titleRu)
                            Spacer(Modifier.height(12.dp))
                            SummaryStatsGrid(summary = summary, sector = sector)
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    GameSoundEngine.stopAllSounds()
                                    onAbandonRun()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (summary.victory) MoltenAmber else ParchmentIvory,
                                    contentColor = ObsidianVoid
                                ),
                                shape = HudCrestShape,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("finish_return_citadel_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("В ЦИТАДЕЛЬ (МЕНЮ)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryHeaderAndReward(
    summary: RunSummary,
    sector: SectorConfig,
    simThemeTitle: String
) {
    Surface(
        color = (if (summary.victory) JadeSoul else CrimsonEmber).copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (summary.victory) JadeSoul.copy(alpha = 0.6f) else CrimsonEmber.copy(alpha = 0.6f))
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
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (summary.victory) "ПОБЕДА!" else "ПОРАЖЕНИЕ",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = if (summary.victory) MoltenAmber else CrimsonEmber,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(2.dp))
    Text(
        text = "${sector.nameRu} (${sector.difficultyLabelRu}) • ${summary.locationName.ifBlank { simThemeTitle }}",
        style = MaterialTheme.typography.bodySmall,
        color = MistGray,
        textAlign = TextAlign.Center
    )
    if (summary.victory && sector.unlockRewardSummaryRu.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Surface(
            color = SpectralCyan.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.7f))
        ) {
            Text(
                text = sector.unlockRewardSummaryRu,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SpectralCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
    if (summary.victory && summary.stageObjectiveCompleted && sector.stageMechanic != StoryStageMechanic.NONE) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = "✓ Особое задание выполнено (+15 осколков)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = JadeSoul,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SummaryStatsGrid(summary: RunSummary, sector: SectorConfig) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryStatBox("НАГРАДА (ОСКОЛКИ)", "+${summary.shardsEarned}", JadeSoul, Modifier.weight(1f))
        SummaryStatBox("ВРЕМЯ", formatBattleDuration(summary.durationSec), SpectralCyan, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryStatBox("СЧЁТ (x${sector.rewardMultiplier})", "${summary.score}", MoltenAmber, Modifier.weight(1f))
        SummaryStatBox("УБИТО ВРАГОВ", "${summary.kills} (Хроно: ${summary.chronoKills})", ParchmentIvory, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryStatBox("ВОЛНА", "${summary.waveReached}/${sector.wavesCount}", ParchmentIvory, Modifier.weight(1f))
        SummaryStatBox("БАШЕН ПОСТРОЕНО", "${summary.sentriesBuilt}", ChronoViolet, Modifier.weight(1f))
    }
}
