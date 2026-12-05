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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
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
import com.example.data.DeckCard
import com.example.data.DeckCodec
import com.example.data.SentryType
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
        color = ObsidianVoid.copy(alpha = 0.54f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.68f)),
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
            LinearProgressIndicator(
                progress = { animatedBossHp },
                color = CrimsonEmber,
                trackColor = AshSlate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            if (totalMaxShield > 0f && totalShield > 0f) {
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { (totalShield / totalMaxShield).coerceIn(0f, 1f) },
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
    soundEnabled: Boolean,
    isLandscape: Boolean,
    onToggleSpeed: () -> Unit,
    onToggleSound: () -> Unit,
    onPauseClick: () -> Unit,
    onExitMenuClick: () -> Unit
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("В ${sim.currentWave}/${sim.sector.wavesCount}", style = MaterialTheme.typography.labelMedium, color = MoltenAmber)
                    Text("ЭСС:${sim.essence}", style = MaterialTheme.typography.labelMedium, color = SpectralCyan)
                    Text("${sim.score}", style = MaterialTheme.typography.labelMedium, color = ParchmentIvory)
                    if (sim.comboCount >= 2) {
                        Text("x${sim.comboCount}", style = MaterialTheme.typography.labelMedium, color = EmberGlow)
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

                SpeedToggleChip(doubleSpeed = doubleSpeed, compact = true, onClick = onToggleSpeed)

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (soundEnabled) "Выключить звук" else "Включить звук",
                        tint = if (soundEnabled) SpectralCyan else MistGray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onExitMenuClick,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_exit_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = "Выйти в меню",
                        tint = MoltenAmber,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("pause_battle_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Пауза",
                        tint = ParchmentIvory,
                        modifier = Modifier.size(19.dp)
                    )
                }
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("В ${sim.currentWave}/${sim.sector.wavesCount}", style = MaterialTheme.typography.labelLarge, color = MoltenAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("ЭСС: ${sim.essence}", style = MaterialTheme.typography.labelLarge, color = SpectralCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("${sim.score}", style = MaterialTheme.typography.labelLarge, color = ParchmentIvory)
                        if (sim.comboCount >= 2) {
                            Spacer(Modifier.width(6.dp))
                            Text("x${sim.comboCount}", style = MaterialTheme.typography.labelLarge, color = EmberGlow)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SpeedToggleChip(doubleSpeed = doubleSpeed, compact = false, onClick = onToggleSpeed)
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("hud_sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (soundEnabled) "Выключить звук" else "Включить звук",
                                tint = if (soundEnabled) SpectralCyan else MistGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onExitMenuClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("hud_exit_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = "Выйти в меню",
                                tint = MoltenAmber,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = onPauseClick,
                            modifier = Modifier
                                .size(40.dp)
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
private fun SpeedToggleChip(doubleSpeed: Boolean, compact: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (doubleSpeed) MoltenAmber else AshSlate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (doubleSpeed) MoltenAmber else BorderRune),
        modifier = Modifier
            .height(if (compact) 32.dp else 36.dp)
            .clickable(onClick = onClick)
            .testTag("speed_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp),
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
            color = if (color == CrimsonEmber) CrimsonEmber else MistGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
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
internal fun RightVerticalTacticalDock(
    tick: Int,
    sim: GameSimulation,
    deckCardIds: List<String>,
    autoFire: Boolean,
    selectedSentry: SentryType?,
    selectedItem: TacticalItemType?,
    reclaimMode: Boolean,
    onSelectCard: (DeckCard) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowTooltip: (String) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cards = deckCardIds.mapNotNull { DeckCodec.cardById(it) }

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier
            .width(164.dp)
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

            // 2-column grid of Deck Cards (up to 6 slots)
            cards.chunked(2).forEach { rowCards ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    rowCards.forEach { card ->
                        DeckCardButton(
                            card = card,
                            sim = sim,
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

            ReclaimButton(reclaimMode = reclaimMode, compact = true, onToggleReclaim = onToggleReclaim, onLongPress = {
                onShowTooltip("СНЯТЬ СТРАЖА: позволяет разобрать установленную башню и вернуть 60% её эссенции.")
            })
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
    reclaimMode: Boolean,
    onSelectCard: (DeckCard) -> Unit,
    onToggleReclaim: () -> Unit,
    onAttack: () -> Unit,
    onSetAutoFire: (Boolean) -> Unit,
    onToggleChrono: () -> Unit,
    onShowTooltip: (String) -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cards = deckCardIds.mapNotNull { DeckCodec.cardById(it) }

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier.fillMaxWidth()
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
                    cards.forEach { card ->
                        DeckCardButton(
                            card = card,
                            sim = sim,
                            selected = when (card) {
                                is DeckCard.SentryCard -> selectedSentry == card.sentry
                                is DeckCard.ItemCard -> selectedItem == card.item
                            },
                            compact = false,
                            onClick = { onSelectCard(card) },
                            onLongPress = { onShowTooltip("${card.titleRu}: ${card.roleRu}") },
                            modifier = Modifier.width(66.dp)
                        )
                    }
                }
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
        color = if (reclaimMode) CrimsonEmber.copy(alpha = 0.25f) else CharcoalStone,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (reclaimMode) CrimsonEmber else BorderRune),
        modifier = modifier
            .then(if (compact) Modifier.fillMaxWidth().height(38.dp) else Modifier.height(50.dp))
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
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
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
            active -> accent.copy(alpha = 0.26f)
            enabled -> CharcoalStone
            else -> ObsidianVoid
        },
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) accent else if (enabled) accent.copy(alpha = 0.55f) else BorderRune),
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
    sim: GameSimulation,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector
    val accent: Color
    val cooldownLeft: Float
    val isPassive: Boolean

    when (card) {
        is DeckCard.SentryCard -> {
            icon = sentryIcon(card.sentry)
            accent = sentryAccent(card.sentry)
            cooldownLeft = 0f
            isPassive = false
        }
        is DeckCard.ItemCard -> {
            icon = itemIcon(card.item)
            accent = itemAccent(card.item)
            cooldownLeft = sim.itemCooldownRemaining(card.item)
            isPassive = card.item.isPassive
        }
    }

    val canAfford = sim.essence >= card.essenceCost
    val activeReady = isPassive || (canAfford && cooldownLeft <= 0f)
    val costText = when {
        isPassive -> "ПАСС"
        cooldownLeft > 0f -> "${cooldownLeft.toInt() + 1}с"
        else -> "${card.essenceCost}"
    }

    Surface(
        color = when {
            selected -> accent.copy(alpha = 0.28f)
            isPassive -> accent.copy(alpha = 0.14f)
            activeReady -> CharcoalStone
            else -> ObsidianVoid.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else if (activeReady) BorderRune else BorderRune.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .height(if (compact) 44.dp else 50.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .testTag("deck_card_btn_${card.id}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 3.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = card.titleRu, tint = if (activeReady) accent else MistGray.copy(alpha = 0.45f), modifier = Modifier.size(if (compact) 12.dp else 13.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    text = costText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (compact) 9.sp else 10.sp,
                    color = when {
                        isPassive -> JadeSoul
                        cooldownLeft > 0f -> MistGray
                        canAfford -> accent
                        else -> CrimsonEmber.copy(alpha = 0.7f)
                    }
                )
            }
            Text(
                text = card.shortTitleRu,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (compact) 9.sp else 10.sp,
                color = if (activeReady) ParchmentIvory else MistGray.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        color = ObsidianVoid.copy(alpha = 0.62f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f)),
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
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.4f).height(44.dp).testTag("upgrade_sentry_button")
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("УЛУЧШИТЬ • $upgradeCost", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.9f).height(44.dp).testTag("sell_sentry_button")
                ) {
                    Text("СНЯТЬ +$refund", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
