package com.example.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SentryType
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

@Composable
internal fun ActiveBuffBadge(text: String, color: Color) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.85f))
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
internal fun BossHealthBanner(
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
internal fun TopCombatHud(
    tick: Int,
    sim: GameSimulation,
    doubleSpeed: Boolean,
    isLandscape: Boolean,
    onToggleSpeed: () -> Unit,
    onPauseClick: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    val wardenDead = sim.isWardenDead
    val respawnSecLeft = (sim.playerRespawnTimer.toInt() + 1).coerceIn(1, 15)

    Surface(
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 3.dp),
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
                    doubleSpeed = doubleSpeed,
                    compact = true,
                    onClick = onToggleSpeed
                )

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(36.dp)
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
                        label = if (wardenDead) "ВОЗРОЖД. ${respawnSecLeft}с" else "ХРАНИТЕЛЬ ${sim.playerHp.toInt()}",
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
            color = if (color == CrimsonEmber) CrimsonEmber else MistGray,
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

/**
 * Right-side vertical tactical dock for landscape orientation so the arena expands to full width/height.
 */
@Composable
internal fun RightVerticalTacticalDock(
    tick: Int,
    sim: GameSimulation,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    reclaimMode: Boolean,
    onSelectSentry: (SentryType) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowDashHint: () -> Unit,
    onShowNovaHint: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier
            .width(160.dp)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chrono_shift_button")
            )

            // Passive Status / Timer Indicators (Dash & Nova) with Long-Press Hint
            val novaReady = sim.novaCharge >= sim.novaMaxCharge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AbilityTimerChip(
                    title = "РЫВОК",
                    status = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "ГОТОВ",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    ready = sim.dashCooldown <= 0f && !sim.isWardenDead,
                    compact = true,
                    onLongPress = onShowDashHint,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_timer_chip")
                )
                AbilityTimerChip(
                    title = "СВЕРХНОВА",
                    status = if (novaReady) "ГОТОВА" else "${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    ready = novaReady && !sim.isWardenDead,
                    compact = true,
                    onLongPress = onShowNovaHint,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nova_timer_chip")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderRune)
            )

            // 2x2 Sentry Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SentryCardButton(
                    type = SentryType.HARVESTER,
                    icon = Icons.Filled.Bolt,
                    accent = JadeSoul,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.HARVESTER,
                    compact = true,
                    showShortName = true,
                    onClick = { onSelectSentry(SentryType.HARVESTER) },
                    modifier = Modifier.weight(1f)
                )
                SentryCardButton(
                    type = SentryType.FROST_OBELISK,
                    icon = Icons.Filled.AcUnit,
                    accent = SpectralCyan,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.FROST_OBELISK,
                    compact = true,
                    showShortName = true,
                    onClick = { onSelectSentry(SentryType.FROST_OBELISK) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SentryCardButton(
                    type = SentryType.EMBER_BALLISTA,
                    icon = Icons.Filled.LocalFireDepartment,
                    accent = MoltenAmber,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.EMBER_BALLISTA,
                    compact = true,
                    showShortName = true,
                    onClick = { onSelectSentry(SentryType.EMBER_BALLISTA) },
                    modifier = Modifier.weight(1f)
                )
                SentryCardButton(
                    type = SentryType.VOID_MONOLITH,
                    icon = Icons.Filled.Shield,
                    accent = ChronoViolet,
                    essence = sim.essence,
                    selected = selectedSentry == SentryType.VOID_MONOLITH,
                    compact = true,
                    showShortName = true,
                    onClick = { onSelectSentry(SentryType.VOID_MONOLITH) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(1f, fill = false))

            Surface(
                color = if (reclaimMode) CrimsonEmber.copy(alpha = 0.25f) else CharcoalStone,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (reclaimMode) CrimsonEmber else BorderRune),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clickable(onClick = onToggleReclaim)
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
                        modifier = Modifier.size(16.dp)
                    )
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
}

@Composable
internal fun BottomTacticalDock(
    tick: Int,
    sim: GameSimulation,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    reclaimMode: Boolean,
    onSelectSentry: (SentryType) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowDashHint: () -> Unit,
    onShowNovaHint: () -> Unit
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
                        .weight(0.90f)
                        .testTag("chrono_shift_button")
                )
                AbilityTimerChip(
                    title = "РЫВОК",
                    status = if (sim.dashCooldown > 0f) String.format("%.1fс", sim.dashCooldown) else "ГОТОВ",
                    icon = Icons.Filled.FastForward,
                    accent = ChronoViolet,
                    ready = sim.dashCooldown <= 0f && !sim.isWardenDead,
                    compact = false,
                    onLongPress = onShowDashHint,
                    modifier = Modifier
                        .weight(0.90f)
                        .testTag("dash_timer_chip")
                )
                val novaReady = sim.novaCharge >= sim.novaMaxCharge
                AbilityTimerChip(
                    title = "СВЕРХНОВА",
                    status = if (novaReady) "ГОТОВА" else "${sim.novaCharge.toInt()}%",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmberGlow,
                    ready = novaReady && !sim.isWardenDead,
                    compact = false,
                    onLongPress = onShowNovaHint,
                    modifier = Modifier
                        .weight(1.12f)
                        .testTag("nova_timer_chip")
                )
                StrikeAutoToggleButton(
                    autoFire = autoFire,
                    compact = false,
                    onAttack = onAttack,
                    onSetAutoFire = onSetAutoFire,
                    modifier = Modifier.weight(1.40f)
                )
            }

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
                    showShortName = true,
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
                    showShortName = true,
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
                    showShortName = true,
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
                    showShortName = true,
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

/**
 * Passive timer/charge indicator for gesture abilities (Dash / Nova).
 * Does NOT trigger on click; holding (long press) opens a tooltip explaining the gesture.
 */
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
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        border = BorderStroke(
            width = if (ready) 1.4.dp else 1.dp,
            color = if (ready) accent.copy(alpha = 0.85f) else BorderRune
        ),
        modifier = modifier
            .height(if (compact) 44.dp else 48.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (ready) accent else MistGray.copy(alpha = 0.6f),
                    modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 8.sp else 9.sp,
                    color = if (ready) ParchmentIvory else MistGray,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (ready) accent else MistGray.copy(alpha = 0.7f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ActionAbilityButton(
    label: String,
    icon: ImageVector,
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
            .height(if (compact) 40.dp else 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else MistGray.copy(alpha = 0.45f),
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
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
                    softWrap = false
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(BorderRune)
            )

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
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SentryCardButton(
    type: SentryType,
    icon: ImageVector,
    accent: Color,
    essence: Int,
    selected: Boolean,
    compact: Boolean,
    showShortName: Boolean,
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
            .height(if (compact) 46.dp else 50.dp)
            .clickable(onClick = onClick)
            .testTag("sentry_card_${type.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 3.dp, horizontal = 3.dp),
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
            if (showShortName) {
                Text(
                    text = type.shortTitleRu,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 11.sp,
                    color = if (canAfford) ParchmentIvory else MistGray.copy(alpha = 0.5f),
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
