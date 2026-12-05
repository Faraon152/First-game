package com.example.ui.sanctuary

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.auth.signOutUser
import com.example.data.CombatAspect
import com.example.data.ExpeditionRun
import com.example.data.GAME_SECTORS
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.SkillTreeCodec
import com.example.data.WardenAvatarState
import com.example.data.WardenProfile
import com.example.game.EnemyKind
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class SanctuaryTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CITADEL(R.string.tab_citadel, Icons.Filled.Shield, Icons.Outlined.Shield),
    FORGE(R.string.tab_forge, Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    CHRONICLE(R.string.tab_chronicle, Icons.Filled.History, Icons.Outlined.History),
    PROFILE(R.string.tab_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun SanctuaryScreen(
    viewModel: SanctuaryViewModel,
    onLaunchExpedition: (SectorConfig, WardenProfile) -> Unit,
    onPickGalleryAvatar: (Uri) -> Unit = {},
    onExitOfflineMode: () -> Unit
) {
    val profileUiState by viewModel.profileState.collectAsStateWithLifecycle()
    val runsUiState by viewModel.runsState.collectAsStateWithLifecycle()
    val selectedSector by viewModel.selectedSector.collectAsStateWithLifecycle()
    val selectedSkin by viewModel.selectedSkin.collectAsStateWithLifecycle()
    val skillRanks by viewModel.skillRanks.collectAsStateWithLifecycle()
    val avatarState by viewModel.avatarState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.actionStatusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SanctuaryTab.CITADEL) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        SanctuaryTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MoltenAmber,
                                    selectedTextColor = MoltenAmber,
                                    indicatorColor = MoltenAmber.copy(alpha = 0.16f),
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        SanctuaryTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MoltenAmber,
                                    selectedTextColor = MoltenAmber,
                                    indicatorColor = MoltenAmber.copy(alpha = 0.16f),
                                    unselectedIconColor = MistGray,
                                    unselectedTextColor = MistGray
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = profileUiState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MoltenAmber)
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    color = CharcoalStone,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, CrimsonEmber)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("Ошибка связи с Цитаделью", style = MaterialTheme.typography.headlineMedium, color = CrimsonEmber)
                                        Spacer(Modifier.height(8.dp))
                                        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = ParchmentIvory)
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            val profile = state.data
                            if (profile == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = MoltenAmber)
                                }
                            } else {
                                val totalPower = profile.powerRating() + SkillTreeCodec.totalInvestedRanks(skillRanks)
                                if (showAvatarDialog) {
                                    AvatarPickerDialog(
                                        currentAvatar = avatarState,
                                        displayName = profile.displayName,
                                        onSelectPreset = viewModel::selectAvatarPreset,
                                        onPickGalleryUri = onPickGalleryAvatar,
                                        onDismiss = { showAvatarDialog = false }
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 720.dp)
                                        .fillMaxSize()
                                ) {
                                    TopCurrencyBar(
                                        profile = profile,
                                        avatar = avatarState,
                                        totalPower = totalPower,
                                        onAvatarClick = { showAvatarDialog = true }
                                    )
                                    when (currentTab) {
                                        SanctuaryTab.CITADEL -> CitadelTabContent(
                                            profile = profile,
                                            selectedSector = selectedSector,
                                            selectedSkin = selectedSkin,
                                            onSelectSector = viewModel::selectSector,
                                            onSelectAspect = viewModel::selectAspect,
                                            onSelectSkin = viewModel::selectSentrySkin,
                                            onLaunchExpedition = { onLaunchExpedition(selectedSector, profile) }
                                        )
                                        SanctuaryTab.FORGE -> SkillTreeTabContent(
                                            profile = profile,
                                            skillRanks = skillRanks,
                                            onUpgradeNode = { node ->
                                                viewModel.upgradeSkillNode(node, profile)
                                            }
                                        )
                                        SanctuaryTab.CHRONICLE -> ChronicleTabContent(
                                            runsState = runsUiState,
                                            onDeleteRun = viewModel::deleteRun
                                        )
                                        SanctuaryTab.PROFILE -> ProfileTabContent(
                                            profile = profile,
                                            avatar = avatarState,
                                            totalPower = totalPower,
                                            isCloudBacked = viewModel.isCloudBacked,
                                            onChangeAvatarClick = { showAvatarDialog = true },
                                            onRename = viewModel::updateDisplayName,
                                            onExitOfflineMode = onExitOfflineMode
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
private fun TopCurrencyBar(
    profile: WardenProfile,
    avatar: WardenAvatarState,
    totalPower: Int,
    onAvatarClick: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, BorderRune.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAvatarClick)
                    .testTag("top_avatar_button")
            ) {
                WardenAvatarImage(
                    avatar = avatar,
                    displayName = profile.displayName,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "МОЩЬ $totalPower • ${profile.aspectEnum().titleRu}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpectralCyan
                    )
                }
            }

            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Осколки пепла",
                        tint = MoltenAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${profile.ashShards}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MoltenAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun CitadelTabContent(
    profile: WardenProfile,
    selectedSector: SectorConfig,
    selectedSkin: SentrySkin,
    onSelectSector: (SectorConfig) -> Unit,
    onSelectAspect: (CombatAspect) -> Unit,
    onSelectSkin: (SentrySkin) -> Unit,
    onLaunchExpedition: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CitadelHeroCard(
                        profile = profile,
                        selectedSector = selectedSector,
                        compactBanner = true,
                        onLaunchExpedition = onLaunchExpedition
                    )
                    CompactSkinSelector(
                        selectedSkin = selectedSkin,
                        onSelectSkin = onSelectSkin
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DifficultySliderCard(
                        selectedSector = selectedSector,
                        onSelectSector = onSelectSector
                    )
                    CompactAspectSelector(
                        activeAspect = profile.aspectEnum(),
                        onSelectAspect = onSelectAspect
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CitadelHeroCard(
                    profile = profile,
                    selectedSector = selectedSector,
                    compactBanner = false,
                    onLaunchExpedition = onLaunchExpedition
                )
                DifficultySliderCard(
                    selectedSector = selectedSector,
                    onSelectSector = onSelectSector
                )
                CompactAspectSelector(
                    activeAspect = profile.aspectEnum(),
                    onSelectAspect = onSelectAspect
                )
                CompactSkinSelector(
                    selectedSkin = selectedSkin,
                    onSelectSkin = onSelectSkin
                )
            }
        }
    }
}

@Composable
private fun CitadelHeroCard(
    profile: WardenProfile,
    selectedSector: SectorConfig,
    compactBanner: Boolean,
    onLaunchExpedition: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderRune),
        colors = CardDefaults.cardColors(containerColor = CharcoalStone),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactBanner) 96.dp else 104.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_sanctuary_1796322516890),
                contentDescription = selectedSector.nameRu,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianVoid.copy(alpha = 0.25f),
                            0.55f to ObsidianVoid.copy(alpha = 0.72f),
                            1f to CharcoalStone
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(
                    color = CrimsonEmber.copy(alpha = 0.26f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${selectedSector.difficultyLabelRu} • БОСС: ${selectedSector.bossTitleRu.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = selectedSector.nameRu,
                    style = MaterialTheme.typography.titleLarge,
                    color = ParchmentIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactMetricChip("ВОЛНЫ", "${selectedSector.wavesCount}", MoltenAmber, Modifier.weight(1f))
                CompactMetricChip("НАГРАДА", "x${selectedSector.rewardMultiplier}", JadeSoul, Modifier.weight(1f))
                CompactMetricChip("РЕКОРД", "${profile.bestScore}", SpectralCyan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onLaunchExpedition,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoltenAmber,
                    contentColor = ObsidianVoid
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("launch_expedition_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.cta_enter_battle),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DifficultySliderCard(
    selectedSector: SectorConfig,
    onSelectSector: (SectorConfig) -> Unit
) {
    val selectedIndex = GAME_SECTORS.indexOfFirst { it.id == selectedSector.id }.coerceAtLeast(0)
    val shortStops = listOf("Лёгк.", "Сред.", "Тяж.", "Кошм.", "Легенд.")
    val diffColor = when (selectedIndex) {
        0 -> JadeSoul
        1 -> SpectralCyan
        2 -> MoltenAmber
        3 -> EmberGlow
        else -> CrimsonEmber
    }

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "СЛОЖНОСТЬ РУБЕЖА",
                    style = MaterialTheme.typography.labelLarge,
                    color = MistGray
                )
                Surface(
                    color = diffColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, diffColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${selectedSector.difficultyLabelRu} • ${selectedSector.wavesCount} ВОЛН",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Slider(
                value = selectedIndex.toFloat(),
                onValueChange = { raw ->
                    val idx = kotlin.math.round(raw).toInt().coerceIn(0, GAME_SECTORS.lastIndex)
                    onSelectSector(GAME_SECTORS[idx])
                },
                valueRange = 0f..(GAME_SECTORS.lastIndex.toFloat()),
                steps = (GAME_SECTORS.size - 2).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = diffColor,
                    activeTrackColor = diffColor,
                    inactiveTrackColor = CharcoalStone,
                    activeTickColor = ObsidianVoid,
                    inactiveTickColor = MistGray
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .testTag("difficulty_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GAME_SECTORS.forEachIndexed { idx, sector ->
                    val active = idx == selectedIndex
                    Text(
                        text = shortStops.getOrElse(idx) { sector.difficultyLabelRu },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) diffColor else MistGray,
                        modifier = Modifier
                            .clickable { onSelectSector(sector) }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                            .testTag("sector_card_${sector.id}")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, diffColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(
                        text = "${selectedSector.nameRu} • Мощь ${selectedSector.recommendedPower}+ • Босс: ${selectedSector.bossTitleRu}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = selectedSector.loreRu,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactAspectSelector(
    activeAspect: CombatAspect,
    onSelectAspect: (CombatAspect) -> Unit
) {
    val activeAccent = when (activeAspect) {
        CombatAspect.REAPER -> CrimsonEmber
        CombatAspect.CHRONO -> SpectralCyan
        CombatAspect.OBELISK -> MoltenAmber
    }
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "БОЕВОЙ АСПЕКТ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MistGray
                )
                Text(
                    text = activeAspect.bonusSummaryRu,
                    style = MaterialTheme.typography.labelSmall,
                    color = activeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CombatAspect.entries.forEach { aspect ->
                    val equipped = activeAspect == aspect
                    val accent = when (aspect) {
                        CombatAspect.REAPER -> CrimsonEmber
                        CombatAspect.CHRONO -> SpectralCyan
                        CombatAspect.OBELISK -> MoltenAmber
                    }
                    Surface(
                        color = if (equipped) accent.copy(alpha = 0.22f) else CharcoalStone,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (equipped) 1.5.dp else 1.dp,
                            color = if (equipped) accent else BorderRune
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clickable { onSelectAspect(aspect) }
                            .testTag("aspect_card_${aspect.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = when (aspect) {
                                    CombatAspect.REAPER -> Icons.Filled.LocalFireDepartment
                                    CombatAspect.CHRONO -> Icons.Filled.Timelapse
                                    CombatAspect.OBELISK -> Icons.Filled.Shield
                                },
                                contentDescription = aspect.titleRu,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = aspect.titleRu,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (equipped) FontWeight.Bold else FontWeight.Medium,
                                color = if (equipped) ParchmentIvory else MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSkinSelector(
    selectedSkin: SentrySkin,
    onSelectSkin: (SentrySkin) -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ОБЛИК БАШЕН",
                    style = MaterialTheme.typography.labelMedium,
                    color = MistGray
                )
                Text(
                    text = "${selectedSkin.titleRu} (${selectedSkin.subtitleRu})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenAmber
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SentrySkin.entries.forEach { skin ->
                    val active = selectedSkin == skin
                    val swatch = when (skin) {
                        SentrySkin.RUNIC -> MoltenAmber
                        SentrySkin.INFERNAL -> CrimsonEmber
                        SentrySkin.GLACIAL -> SpectralCyan
                        SentrySkin.VOID -> ChronoViolet
                    }
                    Surface(
                        color = if (active) swatch.copy(alpha = 0.22f) else CharcoalStone,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) swatch else BorderRune
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { onSelectSkin(skin) }
                            .testTag("skin_chip_${skin.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = skin.titleRu,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) ParchmentIvory else MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray, maxLines = 1)
            Spacer(Modifier.width(5.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        }
    }
}


@Composable
private fun ChronicleTabContent(
    runsState: UiState<List<ExpeditionRun>>,
    onDeleteRun: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Хроника Экспедиций",
                style = MaterialTheme.typography.headlineLarge,
                color = ParchmentIvory
            )
        }

        when (runsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MoltenAmber)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = CrimsonEmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonEmber)
                    ) {
                        Text(
                            text = runsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentIvory,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val runs = runsState.data
                if (runs.isEmpty()) {
                    item {
                        Surface(
                            color = CharcoalStone,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderRune),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MoltenAmber,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Летопись пока пуста",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentIvory
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Завершите первую экспедицию в Цитадели, чтобы сохранить отчёт о бое.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MistGray
                                )
                            }
                        }
                    }
                } else {
                    items(runs, key = { it.id }) { run ->
                        val win = run.victoryAchieved()
                        val badgeColor = if (win) JadeSoul else CrimsonEmber
                        Surface(
                            color = CharcoalStone,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderRune),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (win) "ПОБЕДА" else "ПОРАЖЕНИЕ",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = badgeColor
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "• ${run.sectorName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ParchmentIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Счёт ${run.score} • Волна ${run.waveReached} • Убийств ${run.kills} (Хроно: ${run.chronoKills})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGray
                                    )
                                    Text(
                                        text = "+${run.shardsEarned} осколков • Стражей: ${run.sentriesBuilt} • ${run.durationSec}с",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MoltenAmber
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteRun(run.id) },
                                    modifier = Modifier.testTag("delete_run_${run.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Удалить запись",
                                        tint = MistGray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tactical Field Manual (Sentries & Foes)
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ТАКТИЧЕСКИЙ КОДЕКС (СТРАЖИ И ВРАГИ)",
                style = MaterialTheme.typography.labelLarge,
                color = MistGray
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SentryType.entries.forEach { s ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderRune),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.titleRu} (${s.essenceCost} эсс.)", style = MaterialTheme.typography.titleMedium, color = ParchmentIvory)
                                Text(s.roleRu, style = MaterialTheme.typography.bodyMedium, color = MistGray)
                            }
                        }
                    }
                }
                EnemyKind.entries.forEach { e ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderRune),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(e.titleRu, style = MaterialTheme.typography.titleMedium, color = CrimsonEmber)
                            Text("HP ${e.baseHp.toInt()} • Очки ${e.scoreValue}", style = MaterialTheme.typography.labelSmall, color = MistGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    profile: WardenProfile,
    avatar: WardenAvatarState,
    totalPower: Int,
    isCloudBacked: Boolean,
    onChangeAvatarClick: () -> Unit,
    onRename: (String) -> Unit,
    onExitOfflineMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val userEmail = remember(isCloudBacked) {
        if (isCloudBacked) Firebase.auth.currentUser?.email else null
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = CharcoalStone,
            title = { Text("Титул Хранителя", color = ParchmentIvory) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 40) draftName = it },
                    singleLine = true,
                    label = { Text("Имя (до 40 символов)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_warden_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = draftName.trim()
                        if (trimmed.isNotEmpty()) {
                            onRename(trimmed)
                            showRenameDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_rename_button")
                ) {
                    Text("СОХРАНИТЬ", color = MoltenAmber)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("ОТМЕНА", color = MistGray)
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clickable(onClick = onChangeAvatarClick)
                                .testTag("profile_avatar_picker_trigger")
                        ) {
                            WardenAvatarImage(
                                avatar = avatar,
                                displayName = profile.displayName,
                                size = 72.dp,
                                shape = RoundedCornerShape(16.dp)
                            )
                            Surface(
                                color = MoltenAmber,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Сменить аватар",
                                        tint = ObsidianVoid,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = ParchmentIvory
                            )
                            Text(
                                text = if (!userEmail.isNullOrBlank()) userEmail else "Локальное сохранение (без Google)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Мощь Хранителя: $totalPower",
                                style = MaterialTheme.typography.labelLarge,
                                color = MoltenAmber
                            )
                        }
                        IconButton(
                            onClick = { showRenameDialog = true },
                            modifier = Modifier.testTag("edit_warden_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Изменить имя",
                                tint = MoltenAmber
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onChangeAvatarClick,
                        border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SpectralCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("change_avatar_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("СМЕНИТЬ АВАТАР / ИЗ ГАЛЕРЕИ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniMetric("ЛУЧШИЙ СЧЁТ", "${profile.bestScore}", MoltenAmber, Modifier.weight(1f))
                MiniMetric("МАКС. ВОЛНА", "${profile.bestWave}", SpectralCyan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniMetric("ВСЕГО УБИЙСТВ", "${profile.totalKills}", CrimsonEmber, Modifier.weight(1f))
                MiniMetric("ЭКСПЕДИЦИЙ", "${profile.totalRuns}", JadeSoul, Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (isCloudBacked) {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    } else {
                        onExitOfflineMode()
                    }
                },
                border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonEmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(id = if (isCloudBacked) R.string.sign_out else R.string.switch_entry_mode),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Врата Пепла • Версия ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray
                )
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderRune),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, maxLines = 1)
        }
    }
}
