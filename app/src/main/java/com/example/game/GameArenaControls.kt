package com.example.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.DeckCard
import com.example.data.DeckCodec
import com.example.data.SentryType
import com.example.data.StoryStageMechanic
import com.example.data.TacticalItemType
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

internal val HudPanelShape = CutCornerShape(8.dp)
internal val HudCardShape = CutCornerShape(topStart = 9.dp, bottomEnd = 9.dp, topEnd = 3.dp, bottomStart = 3.dp)
internal val HudCrestShape = CutCornerShape(6.dp)

@Composable
internal fun ActiveBuffBadge(text: String, color: Color) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.88f),
        shape = HudCrestShape,
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.85f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

internal fun formatBattleDuration(totalSec: Int): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format("%02d:%02d", mins, secs)
}

@Composable
internal fun SummaryStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianSurface,
        shape = HudPanelShape,
        border = BorderStroke(1.dp, BorderRune),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        }
    }
}

internal fun sentryIcon(type: SentryType): ImageVector = when (type) {
    SentryType.HARVESTER -> Icons.Filled.Bolt
    SentryType.FROST_OBELISK -> Icons.Filled.AcUnit
    SentryType.BASTION_WALL -> Icons.Filled.Security
    SentryType.EMBER_BALLISTA -> Icons.Filled.LocalFireDepartment
    SentryType.LIGHTNING_SPIRE -> Icons.Filled.FlashOn
    SentryType.VOID_MONOLITH -> Icons.Filled.Shield
    SentryType.SUN_ALTAR -> Icons.Filled.WbSunny
    SentryType.ASH_MORTAR -> Icons.Filled.Whatshot
}

internal fun sentryAccent(type: SentryType): Color = when (type) {
    SentryType.HARVESTER -> JadeSoul
    SentryType.FROST_OBELISK -> SpectralCyan
    SentryType.BASTION_WALL -> Color(0xFF9DB5C8)
    SentryType.EMBER_BALLISTA -> MoltenAmber
    SentryType.LIGHTNING_SPIRE -> Color(0xFF63E6FF)
    SentryType.VOID_MONOLITH -> ChronoViolet
    SentryType.SUN_ALTAR -> Color(0xFFFFD166)
    SentryType.ASH_MORTAR -> EmberGlow
}

internal fun itemIcon(type: TacticalItemType): ImageVector = when (type) {
    TacticalItemType.ASH_MINE -> Icons.Filled.Whatshot
    TacticalItemType.CHRONO_TRAP -> Icons.Filled.HourglassTop
    TacticalItemType.ESSENCE_VIAL -> Icons.Filled.AutoAwesome
    TacticalItemType.GATE_REPAIR_SEAL -> Icons.Filled.Healing
    TacticalItemType.WAR_HORN -> Icons.Filled.Campaign
    TacticalItemType.METEOR_SCROLL -> Icons.Filled.LocalFireDepartment
}

internal fun itemAccent(type: TacticalItemType): Color = when (type) {
    TacticalItemType.ASH_MINE -> CrimsonEmber
    TacticalItemType.CHRONO_TRAP -> SpectralCyan
    TacticalItemType.ESSENCE_VIAL -> JadeSoul
    TacticalItemType.GATE_REPAIR_SEAL -> JadeSoul
    TacticalItemType.WAR_HORN -> MoltenAmber
    TacticalItemType.METEOR_SCROLL -> EmberGlow
}

@Composable
internal fun BossHealthBanner(
    bossTitle: String,
    activeBosses: List<EnemyUnit>,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val totalHp = activeBosses.sumOf { it.hp.toDouble() }.toFloat().coerceAtLeast(0f)
    val totalMax = activeBosses.sumOf { it.maxHp.toDouble() }.toFloat().coerceAtLeast(1f)
    val totalShield = activeBosses.sumOf { it.shieldHp.toDouble() }.toFloat()
    val totalMaxShield = activeBosses.sumOf { it.maxShieldHp.toDouble() }.toFloat()
    val phaseTag = if (activeBosses.size > 1) " • x${activeBosses.size}" else ""

    Surface(
        color = ObsidianVoid.copy(alpha = 0.72f),
        shape = HudPanelShape,
        border = BorderStroke(1.3.dp, CrimsonEmber.copy(alpha = 0.80f)),
        modifier = modifier
            .widthIn(max = if (compact) 285.dp else 330.dp)
            .fillMaxWidth(if (compact) 0.56f else 0.78f)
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
                    text = "БОСС: $bossTitle$phaseTag",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MoltenAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${totalHp.toInt()}/${totalMax.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentIvory
                )
            }
            Spacer(Modifier.height(3.dp))
            val animatedBossHp by animateFloatAsState(
                targetValue = (totalHp / totalMax).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 150),
                label = "bossHpBar"
            )
            RunicSegmentedBar(
                progress = animatedBossHp,
                color = CrimsonEmber,
                heightDp = 6
            )
            if (totalMaxShield > 0f && totalShield > 0f) {
                Spacer(Modifier.height(2.dp))
                RunicSegmentedBar(
                    progress = (totalShield / totalMaxShield).coerceIn(0f, 1f),
                    color = SpectralCyan,
                    heightDp = 4
                )
            }
        }
    }
}

@Composable
private fun RunicSegmentedBar(
    progress: Float,
    color: Color,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(ObsidianVoid)
            .drawBehind {
                // Engraved border highlight
                drawRect(color = BorderRune.copy(alpha = 0.65f))
                drawRect(
                    color = ObsidianVoid,
                    topLeft = Offset(1f, 1f),
                    size = androidx.compose.ui.geometry.Size(
                        (size.width - 2f).coerceAtLeast(0f),
                        (size.height - 2f).coerceAtLeast(0f)
                    )
                )
                if (clamped > 0.01f) {
                    val fillW = (size.width - 2f) * clamped
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.68f))
                        ),
                        topLeft = Offset(1f, 1f),
                        size = androidx.compose.ui.geometry.Size(fillW.coerceAtLeast(0f), (size.height - 2f).coerceAtLeast(0f))
                    )
                }
                // Subtle rune notches dividing gauge into 4 quarters
                for (q in 1..3) {
                    val nx = size.width * (q / 4f)
                    drawLine(
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        start = Offset(nx, 0f),
                        end = Offset(nx, size.height),
                        strokeWidth = 1.5f
                    )
                }
            }
    )
}

@Composable
internal fun TopCombatHud(
    tick: Int,
    sim: GameSimulation,
    speedMultiplier: Int,
    soundEnabled: Boolean,
    isLandscape: Boolean,
    onToggleSpeed1or2: () -> Unit,
    onSelectSpeed: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onPauseClick: () -> Unit,
    onExitMenuClick: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    val wardenDead = sim.isWardenDead
    val respawnSecLeft = (sim.playerRespawnTimer.toInt() + 1).coerceIn(1, 15)

    Surface(
        color = Color(0xFF0E1018),
        border = BorderStroke(1.dp, BorderRune.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = MoltenAmber.copy(alpha = 0.42f),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1.5f
                )
            }
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HudCounterBadge("В ${sim.currentWave}/${sim.sector.wavesCount}", MoltenAmber)
                    HudCounterBadge("ЭСС ${sim.essence}", SpectralCyan)
                    HudCounterBadge("${sim.score}", ParchmentIvory)
                    if (sim.comboCount >= 2) {
                        HudCounterBadge("x${sim.comboCount}", EmberGlow)
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudBar(
                        label = "ВР ${sim.gateHp.toInt()}",
                        progress = (sim.gateHp / sim.gateMaxHp).coerceIn(0f, 1f),
                        color = MoltenAmber,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (wardenDead) "ВОЗР ${respawnSecLeft}с" else "ХР ${sim.playerHp.toInt()}",
                        progress = if (wardenDead) (1f - sim.playerRespawnTimer / sim.wardenRespawnDuration).coerceIn(0f, 1f)
                        else (sim.playerHp / sim.playerMaxHp).coerceIn(0f, 1f),
                        color = if (wardenDead) CrimsonEmber else JadeSoul,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (sim.chronoActive) "ХРО!" else "ХРО ${sim.chronoEnergy.toInt()}%",
                        progress = (sim.chronoEnergy / sim.chronoMaxEnergy).coerceIn(0f, 1f),
                        color = SpectralCyan,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                SpeedToggleChip(
                    speedMultiplier = speedMultiplier,
                    compact = true,
                    onTap = onToggleSpeed1or2,
                    onSelectSpeed = onSelectSpeed
                )

                HudSquareIconButton(
                    icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (soundEnabled) "Выключить звук" else "Включить звук",
                    tint = if (soundEnabled) SpectralCyan else MistGray,
                    sizeDp = 32,
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("hud_sound_toggle_button")
                )

                HudSquareIconButton(
                    icon = Icons.Filled.Home,
                    contentDescription = "Выйти в меню",
                    tint = MoltenAmber,
                    sizeDp = 32,
                    onClick = onExitMenuClick,
                    modifier = Modifier.testTag("hud_exit_menu_button")
                )

                HudSquareIconButton(
                    icon = Icons.Filled.Pause,
                    contentDescription = "Пауза",
                    tint = ParchmentIvory,
                    sizeDp = 32,
                    onClick = onPauseClick,
                    modifier = Modifier.testTag("pause_battle_button")
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HudCounterBadge("В ${sim.currentWave}/${sim.sector.wavesCount}", MoltenAmber)
                        HudCounterBadge("ЭСС ${sim.essence}", SpectralCyan)
                        HudCounterBadge("${sim.score}", ParchmentIvory)
                        if (sim.comboCount >= 2) {
                            HudCounterBadge("x${sim.comboCount}", EmberGlow)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SpeedToggleChip(
                            speedMultiplier = speedMultiplier,
                            compact = false,
                            onTap = onToggleSpeed1or2,
                            onSelectSpeed = onSelectSpeed
                        )
                        HudSquareIconButton(
                            icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (soundEnabled) "Выключить звук" else "Включить звук",
                            tint = if (soundEnabled) SpectralCyan else MistGray,
                            sizeDp = 36,
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("hud_sound_toggle_button")
                        )
                        HudSquareIconButton(
                            icon = Icons.Filled.Home,
                            contentDescription = "Выйти в меню",
                            tint = MoltenAmber,
                            sizeDp = 36,
                            onClick = onExitMenuClick,
                            modifier = Modifier.testTag("hud_exit_menu_button")
                        )
                        HudSquareIconButton(
                            icon = Icons.Filled.Pause,
                            contentDescription = "Пауза",
                            tint = ParchmentIvory,
                            sizeDp = 36,
                            onClick = onPauseClick,
                            modifier = Modifier.testTag("pause_battle_button")
                        )
                    }
                }

                Spacer(Modifier.height(5.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudBar(
                        label = "ВРАТА ${sim.gateHp.toInt()}",
                        progress = (sim.gateHp / sim.gateMaxHp).coerceIn(0f, 1f),
                        color = MoltenAmber,
                        compact = false,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (wardenDead) "ВОЗР. ${respawnSecLeft}с" else "ХРАНИТЕЛЬ ${sim.playerHp.toInt()}",
                        progress = if (wardenDead) (1f - sim.playerRespawnTimer / sim.wardenRespawnDuration).coerceIn(0f, 1f)
                        else (sim.playerHp / sim.playerMaxHp).coerceIn(0f, 1f),
                        color = if (wardenDead) CrimsonEmber else JadeSoul,
                        compact = false,
                        modifier = Modifier.weight(1f)
                    )
                    HudBar(
                        label = if (sim.chronoActive) "ХРОНО АКТИВ" else "ХРОНО ${sim.chronoEnergy.toInt()}%",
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
private fun HudCounterBadge(text: String, accent: Color) {
    Surface(
        color = CharcoalStone,
        shape = HudCrestShape,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HudSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    sizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CharcoalStone,
        shape = HudCrestShape,
        border = BorderStroke(1.dp, BorderRune),
        modifier = modifier
            .size(sizeDp.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size((sizeDp * 0.54f).dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedToggleChip(
    speedMultiplier: Int,
    compact: Boolean,
    onTap: () -> Unit,
    onSelectSpeed: (Int) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val boosted = speedMultiplier > 1
    val chipColor = when {
        speedMultiplier >= 4 -> EmberGlow
        speedMultiplier >= 2 -> MoltenAmber
        else -> CharcoalStone
    }

    Box {
        Surface(
            color = chipColor,
            shape = HudCrestShape,
            border = BorderStroke(1.2.dp, if (boosted) MoltenAmber else BorderRune),
            modifier = Modifier
                .height(if (compact) 32.dp else 36.dp)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = { menuExpanded = true }
                )
                .testTag("speed_toggle_button")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Скорость x$speedMultiplier (удерживайте для x3-x5)",
                        tint = if (boosted) ObsidianVoid else MistGray,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "x$speedMultiplier",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (boosted) ObsidianVoid else ParchmentIvory
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = if (boosted) ObsidianVoid.copy(alpha = 0.8f) else MistGray,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (dot in 1..3) {
                        Box(
                            modifier = Modifier
                                .size(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (boosted) ObsidianVoid.copy(alpha = 0.55f) else MoltenAmber.copy(alpha = 0.65f)
                                )
                        )
                    }
                }
            }
        }

        if (menuExpanded) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, if (compact) 84 else 96),
                onDismissRequest = { menuExpanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.96f),
                    shape = HudPanelShape,
                    border = BorderStroke(1.5.dp, MoltenAmber)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ТЕМП БОЯ",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MistGray
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1, 2, 3, 4, 5).forEach { mult ->
                                val isCurr = speedMultiplier == mult
                                Surface(
                                    color = if (isCurr) MoltenAmber else CharcoalStone,
                                    shape = HudCrestShape,
                                    border = BorderStroke(1.dp, if (isCurr) ParchmentIvory else BorderRune),
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 34.dp)
                                        .clickable {
                                            onSelectSpeed(mult)
                                            menuExpanded = false
                                        }
                                        .testTag("speed_option_$mult")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "x$mult",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurr) ObsidianVoid else ParchmentIvory
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 150),
        label = "hudBar_$color"
    )
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = if (compact) 10.sp else 11.sp,
            color = if (color == CrimsonEmber) CrimsonEmber else ParchmentIvory.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
        RunicSegmentedBar(
            progress = animatedProgress,
            color = color,
            heightDp = if (compact) 5 else 6
        )
    }
}

@Composable
internal fun RightVerticalTacticalDock(
    tick: Int,
    sim: GameSimulation,
    deckCardIds: List<String>,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    selectedItem: TacticalItemType?,
    selectedConveyorUid: Int?,
    reclaimMode: Boolean,
    onSelectCard: (DeckCard) -> Unit,
    onSelectConveyorEntry: (ConveyorCardEntry) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowTooltip: (String) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cards = deckCardIds.mapNotNull { DeckCodec.cardById(it) }
    val currentEssence = sim.essence
    val isConveyorMode = sim.usesConveyorBelt

    Surface(
        color = Color(0xFF0E1018),
        border = BorderStroke(1.2.dp, BorderRune),
        modifier = Modifier
            .width(168.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StrikeAutoToggleButton(
                autoFire = autoFire,
                compact = true,
                onAttack = onAttack,
                onSetAutoFire = onSetAutoFire,
                onLongPress = {
                    onShowTooltip("УДАР / АВТО: нажмите «УДАР» для ручной атаки или «АВТО» для непрерывной стрельбы Хранителя.")
                },
                modifier = Modifier.fillMaxWidth()
            )

            ActionAbilityButton(
                label = if (sim.chronoActive) "СТОП ХРОНО" else "ХРОНО-СДВИГ",
                icon = Icons.Filled.Timelapse,
                accent = SpectralCyan,
                active = sim.chronoActive,
                enabled = sim.chronoActive || sim.chronoEnergy >= 22f,
                compact = true,
                onClick = onToggleChrono,
                onLongPress = {
                    onShowTooltip("ХРОНО-СДВИГ: замедляет время для врагов на 74%, усиливает урон Хранителя и ускоряет выстрелы башен.")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chrono_shift_button")
            )

            val novaReady = sim.novaCharge >= sim.novaMaxCharge
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AbilityTimerChip(
                    title = "РЫВОК",
                    status = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "ГОТОВ",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    ready = sim.dashCooldown <= 0f && !sim.isWardenDead,
                    compact = true,
                    onLongPress = {
                        onShowTooltip("РЫВОК: сделайте два быстрых свайпа джойстиком (даже за границами поля). Даёт неуязвимость во время броска.")
                    },
                    modifier = Modifier.weight(1f).testTag("dash_timer_chip")
                )
                AbilityTimerChip(
                    title = "СВЕРХНОВА",
                    status = if (novaReady) "ГОТОВА" else "${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    ready = novaReady && !sim.isWardenDead,
                    compact = true,
                    onLongPress = {
                        onShowTooltip("СВЕРХНОВА: при 100% заряда дважды быстро нажмите по полю для мощного взрыва вокруг Хранителя.")
                    },
                    modifier = Modifier.weight(1f).testTag("nova_timer_chip")
                )
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BorderRune))

            if (isConveyorMode) {
                Text(
                    text = if (sim.stageMechanic == StoryStageMechanic.RUNE_BOWLING) "ЛЕНТА ТАРАНОВ" else "КОНВЕЙЕР",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenAmber,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                if (sim.conveyorQueue.isEmpty()) {
                    Text(
                        text = "Ожидание...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)
                    )
                } else {
                    sim.conveyorQueue.chunked(2).forEach { rowEntries ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            rowEntries.forEach { entry ->
                                ConveyorEntryButton(
                                    entry = entry,
                                    isBowling = sim.stageMechanic == StoryStageMechanic.RUNE_BOWLING,
                                    selected = selectedConveyorUid == entry.uid,
                                    compact = true,
                                    onClick = { onSelectConveyorEntry(entry) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowEntries.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                cards.chunked(2).forEach { rowCards ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        rowCards.forEach { card ->
                            val cdLeft = when (card) {
                                is DeckCard.SentryCard -> sim.sentryCooldownRemaining(card.sentry)
                                is DeckCard.ItemCard -> sim.itemCooldownRemaining(card.item)
                            }
                            val cdMax = when (card) {
                                is DeckCard.SentryCard -> card.sentry.placementCooldownSec
                                is DeckCard.ItemCard -> card.item.cooldownSec
                            }
                            val isPassive = (card as? DeckCard.ItemCard)?.item?.isPassive == true
                            DeckCardButton(
                                card = card,
                                essence = currentEssence,
                                cooldownLeft = cdLeft,
                                cooldownMax = cdMax,
                                isPassive = isPassive,
                                selected = when (card) {
                                    is DeckCard.SentryCard -> selectedSentry == card.sentry
                                    is DeckCard.ItemCard -> selectedItem == card.item
                                },
                                compact = true,
                                onClick = { onSelectCard(card) },
                                onLongPress = { onShowTooltip("${card.titleRu}: ${card.roleRu}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowCards.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (sim.stageMechanic != StoryStageMechanic.RUNE_BOWLING) {
                ReclaimButton(reclaimMode = reclaimMode, compact = true, onToggleReclaim = onToggleReclaim, onLongPress = {
                    onShowTooltip("СНЯТЬ СТРАЖА: позволяет разобрать установленную башню и вернуть 60% её эссенции.")
                })
            }
        }
    }
}

@Composable
internal fun BottomTacticalDock(
    tick: Int,
    sim: GameSimulation,
    deckCardIds: List<String>,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    selectedItem: TacticalItemType?,
    selectedConveyorUid: Int?,
    reclaimMode: Boolean,
    onSelectCard: (DeckCard) -> Unit,
    onSelectConveyorEntry: (ConveyorCardEntry) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowTooltip: (String) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cards = deckCardIds.mapNotNull { DeckCodec.cardById(it) }
    val currentEssence = sim.essence
    val isConveyorMode = sim.usesConveyorBelt

    Surface(
        color = Color(0xFF0E1018),
        border = BorderStroke(1.2.dp, BorderRune),
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = MoltenAmber.copy(alpha = 0.45f),
                    start = Offset(0f, 1f),
                    end = Offset(size.width, 1f),
                    strokeWidth = 1.5f
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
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
                    onLongPress = {
                        onShowTooltip("ХРОНО-СДВИГ: замедляет время для врагов на 74%, усиливает урон Хранителя и ускоряет выстрелы башен.")
                    },
                    modifier = Modifier.weight(0.90f).testTag("chrono_shift_button")
                )
                AbilityTimerChip(
                    title = "РЫВОК",
                    status = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "ГОТОВ",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    ready = sim.dashCooldown <= 0f && !sim.isWardenDead,
                    compact = false,
                    onLongPress = {
                        onShowTooltip("РЫВОК: сделайте два быстрых свайпа джойстиком в нужном направлении.")
                    },
                    modifier = Modifier.weight(0.90f).testTag("dash_timer_chip")
                )
                val novaReady = sim.novaCharge >= sim.novaMaxCharge
                AbilityTimerChip(
                    title = "СВЕРХНОВА",
                    status = if (novaReady) "ГОТОВА" else "${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    ready = novaReady && !sim.isWardenDead,
                    compact = false,
                    onLongPress = {
                        onShowTooltip("СВЕРХНОВА: при 100% заряда дважды быстро нажмите по полю джойстика.")
                    },
                    modifier = Modifier.weight(1.12f).testTag("nova_timer_chip")
                )
                StrikeAutoToggleButton(
                    autoFire = autoFire,
                    compact = false,
                    onAttack = onAttack,
                    onSetAutoFire = onSetAutoFire,
                    onLongPress = {
                        onShowTooltip("УДАР / АВТО: ручная атака или автоматический огонь Хранителя.")
                    },
                    modifier = Modifier.weight(1.40f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isConveyorMode) {
                        if (sim.conveyorQueue.isEmpty()) {
                            Text(
                                text = "Лента подаёт карты...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp)
                            )
                        } else {
                            sim.conveyorQueue.forEach { entry ->
                                ConveyorEntryButton(
                                    entry = entry,
                                    isBowling = sim.stageMechanic == StoryStageMechanic.RUNE_BOWLING,
                                    selected = selectedConveyorUid == entry.uid,
                                    compact = false,
                                    onClick = { onSelectConveyorEntry(entry) },
                                    modifier = Modifier.width(68.dp)
                                )
                            }
                        }
                    } else {
                        cards.forEach { card ->
                            val cdLeft = when (card) {
                                is DeckCard.SentryCard -> sim.sentryCooldownRemaining(card.sentry)
                                is DeckCard.ItemCard -> sim.itemCooldownRemaining(card.item)
                            }
                            val cdMax = when (card) {
                                is DeckCard.SentryCard -> card.sentry.placementCooldownSec
                                is DeckCard.ItemCard -> card.item.cooldownSec
                            }
                            val isPassive = (card as? DeckCard.ItemCard)?.item?.isPassive == true
                            DeckCardButton(
                                card = card,
                                essence = currentEssence,
                                cooldownLeft = cdLeft,
                                cooldownMax = cdMax,
                                isPassive = isPassive,
                                selected = when (card) {
                                    is DeckCard.SentryCard -> selectedSentry == card.sentry
                                    is DeckCard.ItemCard -> selectedItem == card.item
                                },
                                compact = false,
                                onClick = { onSelectCard(card) },
                                onLongPress = { onShowTooltip("${card.titleRu}: ${card.roleRu}") },
                                modifier = Modifier.width(68.dp)
                            )
                        }
                    }
                }
                if (sim.stageMechanic != StoryStageMechanic.RUNE_BOWLING) {
                    ReclaimButton(
                        reclaimMode = reclaimMode,
                        compact = false,
                        onToggleReclaim = onToggleReclaim,
                        onLongPress = {
                            onShowTooltip("СНЯТЬ СТРАЖА: разберите башню на поле и верните 60% эссенции.")
                        },
                        modifier = Modifier.width(44.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConveyorEntryButton(
    entry: ConveyorCardEntry,
    isBowling: Boolean,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = DeckCodec.cardById(entry.cardId)
    val accent = when {
        isBowling && entry.isExplosiveBoulder -> CrimsonEmber
        isBowling -> MoltenAmber
        card is DeckCard.SentryCard -> sentryAccent(card.sentry)
        card is DeckCard.ItemCard -> itemAccent(card.item)
        else -> MoltenAmber
    }
    val icon = when {
        isBowling && entry.isExplosiveBoulder -> Icons.Filled.Whatshot
        isBowling -> Icons.Filled.Security
        card is DeckCard.SentryCard -> sentryIcon(card.sentry)
        card is DeckCard.ItemCard -> itemIcon(card.item)
        else -> Icons.Filled.Bolt
    }
    val title = when {
        isBowling && entry.isExplosiveBoulder -> "БОМБА"
        isBowling -> "ЩИТ"
        else -> card?.shortTitleRu ?: "ДАР"
    }

    Surface(
        color = if (selected) accent.copy(alpha = 0.30f) else Color(0xFF1A1E2A),
        shape = HudCardShape,
        border = BorderStroke(if (selected) 1.8.dp else 1.1.dp, if (selected) ParchmentIvory else accent.copy(alpha = 0.85f)),
        modifier = modifier
            .height(if (compact) 46.dp else 52.dp)
            .clickable(onClick = onClick)
            .testTag("conveyor_entry_${entry.uid}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(2.dp))
                Text("ДАР", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = JadeSoul, fontWeight = FontWeight.Bold)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = ParchmentIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReclaimButton(
    reclaimMode: Boolean,
    compact: Boolean,
    onToggleReclaim: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (reclaimMode) CrimsonEmber.copy(alpha = 0.28f) else CharcoalStone,
        shape = HudCrestShape,
        border = BorderStroke(1.2.dp, if (reclaimMode) CrimsonEmber else BorderRune),
        modifier = modifier
            .then(if (compact) Modifier.fillMaxWidth().height(38.dp) else Modifier.height(52.dp))
            .combinedClickable(onClick = onToggleReclaim, onLongClick = onLongPress)
            .testTag("reclaim_sentry_button")
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = "Снять стража",
                tint = if (reclaimMode) CrimsonEmber else MistGray,
                modifier = Modifier.size(if (compact) 15.dp else 19.dp)
            )
            if (compact) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (reclaimMode) "ОТМЕНА" else "СНЯТЬ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (reclaimMode) CrimsonEmber else MistGray
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AbilityTimerChip(
    title: String,
    status: String,
    icon: ImageVector,
    accent: Color,
    ready: Boolean,
    compact: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (ready) accent.copy(alpha = 0.22f) else ObsidianVoid,
        shape = HudCrestShape,
        border = BorderStroke(if (ready) 1.4.dp else 1.dp, if (ready) accent.copy(alpha = 0.85f) else BorderRune),
        modifier = modifier
            .height(if (compact) 44.dp else 48.dp)
            .combinedClickable(onClick = {}, onLongClick = onLongPress)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(icon, contentDescription = title, tint = if (ready) accent else MistGray.copy(alpha = 0.6f), modifier = Modifier.size(if (compact) 10.dp else 11.dp))
                Spacer(Modifier.width(2.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, fontSize = if (compact) 8.sp else 9.sp, color = if (ready) ParchmentIvory else MistGray, maxLines = 1, softWrap = false)
            }
            Text(status, style = MaterialTheme.typography.labelMedium, fontSize = if (compact) 10.sp else 11.sp, fontWeight = FontWeight.Bold, color = if (ready) accent else MistGray.copy(alpha = 0.7f), maxLines = 1, softWrap = false)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActionAbilityButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    enabled: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = when {
            active -> accent.copy(alpha = 0.28f)
            enabled -> CharcoalStone
            else -> ObsidianVoid
        },
        shape = HudCrestShape,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) accent else if (enabled) accent.copy(alpha = 0.65f) else BorderRune),
        modifier = modifier
            .height(if (compact) 40.dp else 48.dp)
            .combinedClickable(
                enabled = true,
                onClick = { if (enabled) onClick() },
                onLongClick = onLongPress
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (enabled) accent else MistGray.copy(alpha = 0.45f), modifier = Modifier.size(if (compact) 14.dp else 16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = if (compact) 10.sp else 11.sp, fontWeight = FontWeight.Bold, color = if (enabled) ParchmentIvory else MistGray.copy(alpha = 0.45f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StrikeAutoToggleButton(
    autoFire: Boolean,
    compact: Boolean,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strikeBg by animateColorAsState(targetValue = if (!autoFire) MoltenAmber else CharcoalStone, label = "strikeBg")
    val autoBg by animateColorAsState(targetValue = if (autoFire) SpectralCyan else CharcoalStone, label = "autoBg")
    val borderColor by animateColorAsState(targetValue = if (autoFire) SpectralCyan else MoltenAmber, label = "strikeAutoBorder")

    Surface(
        color = CharcoalStone,
        shape = HudCrestShape,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier.height(if (compact) 42.dp else 48.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .background(strikeBg)
                    .combinedClickable(
                        onClick = {
                            if (autoFire) onSetAutoFire(false)
                            onAttack()
                        },
                        onLongClick = onLongPress
                    )
                    .padding(horizontal = 4.dp)
                    .testTag("strike_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.FlashOn, contentDescription = "Удар", tint = if (!autoFire) ObsidianVoid else MoltenAmber, modifier = Modifier.size(if (compact) 13.dp else 15.dp))
                Spacer(Modifier.width(2.dp))
                Text("УДАР", style = MaterialTheme.typography.labelSmall, fontSize = if (compact) 10.sp else 11.sp, fontWeight = FontWeight.Bold, color = if (!autoFire) ObsidianVoid else ParchmentIvory, maxLines = 1, softWrap = false)
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(BorderRune))

            Row(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight()
                    .background(autoBg)
                    .combinedClickable(
                        onClick = { onSetAutoFire(!autoFire) },
                        onLongClick = onLongPress
                    )
                    .padding(horizontal = 4.dp)
                    .testTag("toggle_autofire_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(modifier = Modifier.size(if (compact) 5.dp else 6.dp).clip(CircleShape).background(if (autoFire) ObsidianVoid else MistGray.copy(alpha = 0.45f)))
                Spacer(Modifier.width(3.dp))
                Text("АВТО", style = MaterialTheme.typography.labelSmall, fontSize = if (compact) 10.sp else 11.sp, fontWeight = FontWeight.Bold, color = if (autoFire) ObsidianVoid else MistGray, maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeckCardButton(
    card: DeckCard,
    essence: Int,
    cooldownLeft: Float,
    cooldownMax: Float,
    isPassive: Boolean,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector
    val accent: Color
    when (card) {
        is DeckCard.SentryCard -> {
            icon = sentryIcon(card.sentry)
            accent = sentryAccent(card.sentry)
        }
        is DeckCard.ItemCard -> {
            icon = itemIcon(card.item)
            accent = itemAccent(card.item)
        }
    }

    val canAfford = essence >= card.essenceCost
    val onCooldown = cooldownLeft > 0.05f
    val activeReady = isPassive || (canAfford && !onCooldown)
    val cdFraction = if (onCooldown && cooldownMax > 0f) (cooldownLeft / cooldownMax).coerceIn(0f, 1f) else 0f

    val costText = when {
        isPassive -> "ПАСС"
        onCooldown -> "${cooldownLeft.toInt() + 1}с"
        else -> "${card.essenceCost}"
    }

    val bgColor = when {
        selected -> accent.copy(alpha = 0.30f)
        isPassive -> accent.copy(alpha = 0.16f)
        activeReady -> Color(0xFF1D2230)
        else -> Color(0xFF0A0B10)
    }
    val borderColor = when {
        selected -> ParchmentIvory
        activeReady -> accent.copy(alpha = 0.85f)
        else -> BorderRune.copy(alpha = 0.32f)
    }

    Surface(
        color = bgColor,
        shape = HudCardShape,
        border = BorderStroke(
            width = if (selected) 1.8.dp else if (activeReady) 1.2.dp else 0.9.dp,
            color = borderColor
        ),
        modifier = modifier
            .height(if (compact) 46.dp else 52.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .testTag("deck_card_btn_${card.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle illuminated top rim when card is ready & affordable
            if (activeReady) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(accent.copy(alpha = 0.85f))
                        .align(Alignment.TopCenter)
                )
            }

            // Cooldown wipe curtain covering remaining cooldown ratio
            if (cdFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(cdFraction)
                        .background(ObsidianVoid.copy(alpha = 0.72f))
                        .align(Alignment.BottomCenter)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 3.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = card.titleRu,
                        tint = if (activeReady) accent else MistGray.copy(alpha = 0.35f),
                        modifier = Modifier.size(if (compact) 12.dp else 13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = costText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 9.sp else 10.sp,
                        color = when {
                            isPassive -> JadeSoul
                            onCooldown -> MoltenAmber
                            canAfford -> accent
                            else -> CrimsonEmber.copy(alpha = 0.65f)
                        }
                    )
                }
                Text(
                    text = card.shortTitleRu,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (activeReady) FontWeight.Bold else FontWeight.Normal,
                    fontSize = if (compact) 9.sp else 10.sp,
                    color = if (activeReady) ParchmentIvory else MistGray.copy(alpha = 0.42f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SentryUpgradeCard(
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
    val accent = sentryAccent(sentry.type)

    Surface(
        color = ObsidianVoid.copy(alpha = 0.76f),
        shape = HudPanelShape,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("sentry_upgrade_panel")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
                        text = sentry.type.roleRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = SpectralCyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (upgradeCost != null) {
                            "Улучшение: ${sim.sentryUpgradePreview(sentry)} • HP ${sentry.hp.toInt()}/${sentry.maxHp.toInt()}"
                        } else {
                            "Максимальный уровень • HP ${sentry.hp.toInt()}/${sentry.maxHp.toInt()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = MistGray, modifier = Modifier.size(18.dp))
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
                        shape = HudCrestShape,
                        modifier = Modifier.weight(1.4f).height(44.dp).testTag("upgrade_sentry_button")
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("УЛУЧШИТЬ • $upgradeCost", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = HudCrestShape,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1.4f).height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("МАКС. УРОВЕНЬ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onReclaim,
                    border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonEmber),
                    shape = HudCrestShape,
                    modifier = Modifier.weight(0.9f).height(44.dp).testTag("sell_sentry_button")
                ) {
                    Text("СНЯТЬ +$refund", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
