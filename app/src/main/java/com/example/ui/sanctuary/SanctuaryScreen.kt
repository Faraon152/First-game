package com.example.ui.sanctuary

import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.auth.signOutUser
import com.example.data.CombatAspect
import com.example.data.DeckCodec
import com.example.data.ExpeditionRun
import com.example.data.GAME_SECTORS
import com.example.data.GameMode
import com.example.data.MAX_DECK_SIZE
import com.example.data.MINIGAME_SECTORS
import com.example.data.STORY_STAGES
import com.example.data.SectorConfig
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.ShopPersistenceState
import com.example.data.SkillTreeCodec
import com.example.data.StoryDeckPersistenceState
import com.example.data.StoryStageMechanic
import com.example.data.TacticalItemType
import com.example.data.WardenAvatarState
import com.example.data.WardenProfile
import com.example.data.isShopUnlocked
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
    DECK(R.string.tab_deck, Icons.Filled.Style, Icons.Outlined.Style),
    FORGE(R.string.tab_forge, Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    PROFILE(R.string.tab_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun SanctuaryScreen(
    viewModel: SanctuaryViewModel,
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onLaunchExpedition: (WardenProfile) -> Unit,
    onPickGalleryAvatar: (Uri) -> Unit = {},
    onExitOfflineMode: () -> Unit
) {
    val profileUiState by viewModel.profileState.collectAsStateWithLifecycle()
    val runsUiState by viewModel.runsState.collectAsStateWithLifecycle()
    val selectedSector by viewModel.selectedSector.collectAsStateWithLifecycle()
    val selectedSkin by viewModel.selectedSkin.collectAsStateWithLifecycle()
    val skillRanks by viewModel.skillRanks.collectAsStateWithLifecycle()
    val avatarState by viewModel.avatarState.collectAsStateWithLifecycle()
    val storyDeckState by viewModel.storyDeckState.collectAsStateWithLifecycle()
    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.actionStatusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(SanctuaryTab.CITADEL) }
    var openDeckOnShop by remember { mutableStateOf(false) }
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
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                                onClick = {
                                    GameSoundEngine.play(SoundEvent.UI_CLICK)
                                    if (tab == SanctuaryTab.DECK && currentTab != SanctuaryTab.DECK) {
                                        openDeckOnShop = false
                                    }
                                    currentTab = tab
                                },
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
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        SanctuaryTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    GameSoundEngine.play(SoundEvent.UI_CLICK)
                                    if (tab == SanctuaryTab.DECK && currentTab != SanctuaryTab.DECK) {
                                        openDeckOnShop = false
                                    }
                                    currentTab = tab
                                },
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
                        .fillMaxHeight(),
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
                                        soundEnabled = soundEnabled,
                                        onToggleSound = onToggleSound,
                                        onAvatarClick = { showAvatarDialog = true }
                                    )
                                    when (currentTab) {
                                        SanctuaryTab.CITADEL -> CitadelTabContent(
                                            profile = profile,
                                            storyDeckState = storyDeckState,
                                            shopState = shopState,
                                            selectedSector = selectedSector,
                                            selectedSkin = selectedSkin,
                                            onSelectGameMode = viewModel::selectGameMode,
                                            onSelectStoryStage = viewModel::selectStoryStage,
                                            onSelectMinigame = viewModel::selectMinigame,
                                            onSelectSector = viewModel::selectSector,
                                            onSelectAspect = viewModel::selectAspect,
                                            onSelectSkin = viewModel::selectSentrySkin,
                                            onOpenDeckBuilder = {
                                                GameSoundEngine.play(SoundEvent.UI_CLICK)
                                                openDeckOnShop = false
                                                currentTab = SanctuaryTab.DECK
                                            },
                                            onOpenShop = {
                                                GameSoundEngine.play(SoundEvent.UI_CLICK)
                                                openDeckOnShop = true
                                                currentTab = SanctuaryTab.DECK
                                            },
                                            onLaunchExpedition = { onLaunchExpedition(profile) }
                                        )
                                        SanctuaryTab.DECK -> DeckTabContent(
                                            profile = profile,
                                            storyDeckState = storyDeckState,
                                            selectedSkin = selectedSkin,
                                            shopState = shopState,
                                            showShopSection = openDeckOnShop,
                                            onSelectShopSection = { openDeckOnShop = it },
                                            onBuyShopItem = { item ->
                                                viewModel.purchaseShopItem(item, profile)
                                            },
                                            onToggleCard = viewModel::toggleDeckCard,
                                            onSelectAspect = viewModel::selectAspect,
                                            onSelectSkin = viewModel::selectSentrySkin
                                        )
                                        SanctuaryTab.FORGE -> SkillTreeTabContent(
                                            profile = profile,
                                            skillRanks = skillRanks,
                                            onUpgradeNode = { node ->
                                                viewModel.upgradeSkillNode(node, profile)
                                            }
                                        )
                                        SanctuaryTab.PROFILE -> ProfileTabContent(
                                            profile = profile,
                                            avatar = avatarState,
                                            totalPower = totalPower,
                                            isCloudBacked = viewModel.isCloudBacked,
                                            soundEnabled = soundEnabled,
                                            onToggleSound = onToggleSound,
                                            runsState = runsUiState,
                                            onDeleteRun = viewModel::deleteRun,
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
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("top_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (soundEnabled) "Звук вкл" else "Звук выкл",
                        tint = if (soundEnabled) SpectralCyan else MistGray,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Осколки пепла",
                            tint = MoltenAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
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
}

@Composable
private fun CitadelTabContent(
    profile: WardenProfile,
    storyDeckState: StoryDeckPersistenceState,
    shopState: ShopPersistenceState,
    selectedSector: SectorConfig,
    selectedSkin: SentrySkin,
    onSelectGameMode: (GameMode) -> Unit,
    onSelectStoryStage: (Int) -> Unit,
    onSelectMinigame: (String) -> Unit,
    onSelectSector: (SectorConfig) -> Unit,
    onSelectAspect: (CombatAspect) -> Unit,
    onSelectSkin: (SentrySkin) -> Unit,
    onOpenDeckBuilder: () -> Unit,
    onOpenShop: () -> Unit,
    onLaunchExpedition: () -> Unit
) {
    val isStory = storyDeckState.mode == GameMode.STORY
    val isMinigames = storyDeckState.mode == GameMode.MINIGAMES
    val currentStage = STORY_STAGES.firstOrNull { it.stageNumber == storyDeckState.selectedStoryStage }
        ?: STORY_STAGES.first()
    val currentMinigame = MINIGAME_SECTORS.firstOrNull { it.id == storyDeckState.selectedMinigameId }
        ?: MINIGAME_SECTORS.first()
    val displayedSector = when {
        isStory -> currentStage.sector
        isMinigames -> currentMinigame
        else -> selectedSector
    }
    val activeDeckIds = if (isStory) storyDeckState.storyDeckIds else storyDeckState.wavesDeckIds
    val shopUnlocked = isShopUnlocked(storyDeckState.completedStoryStages)
    val totalSupplies = shopState.supplyCharges.values.sum()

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
                    ModeSelectorBar(
                        activeMode = storyDeckState.mode,
                        onSelectMode = onSelectGameMode
                    )
                    CitadelHeroCard(
                        profile = profile,
                        selectedSector = displayedSector,
                        activeDeckCount = activeDeckIds.size,
                        shopUnlocked = shopUnlocked,
                        totalSupplies = totalSupplies,
                        compactBanner = true,
                        onOpenDeckBuilder = onOpenDeckBuilder,
                        onOpenShop = onOpenShop,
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
                    when {
                        isStory -> StoryStageProgressionCard(
                            storyDeckState = storyDeckState,
                            onSelectStoryStage = onSelectStoryStage
                        )
                        isMinigames -> MinigameSelectorCard(
                            selectedMinigameId = storyDeckState.selectedMinigameId,
                            onSelectMinigame = onSelectMinigame
                        )
                        else -> DifficultySliderCard(
                            selectedSector = selectedSector,
                            onSelectSector = onSelectSector
                        )
                    }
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
                ModeSelectorBar(
                    activeMode = storyDeckState.mode,
                    onSelectMode = onSelectGameMode
                )
                CitadelHeroCard(
                    profile = profile,
                    selectedSector = displayedSector,
                    activeDeckCount = activeDeckIds.size,
                    shopUnlocked = shopUnlocked,
                    totalSupplies = totalSupplies,
                    compactBanner = false,
                    onOpenDeckBuilder = onOpenDeckBuilder,
                    onOpenShop = onOpenShop,
                    onLaunchExpedition = onLaunchExpedition
                )
                when {
                    isStory -> StoryStageProgressionCard(
                        storyDeckState = storyDeckState,
                        onSelectStoryStage = onSelectStoryStage
                    )
                    isMinigames -> MinigameSelectorCard(
                        selectedMinigameId = storyDeckState.selectedMinigameId,
                        onSelectMinigame = onSelectMinigame
                    )
                    else -> DifficultySliderCard(
                        selectedSector = selectedSector,
                        onSelectSector = onSelectSector
                    )
                }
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
private fun ModeSelectorBar(
    activeMode: GameMode,
    onSelectMode: (GameMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GameMode.entries.forEach { mode ->
            val selected = activeMode == mode
            val accent = when (mode) {
                GameMode.STORY -> MoltenAmber
                GameMode.WAVES -> SpectralCyan
                GameMode.MINIGAMES -> ChronoViolet
            }
            val caption = when (mode) {
                GameMode.STORY -> "Кампания"
                GameMode.WAVES -> "Сложность"
                GameMode.MINIGAMES -> "Пазлы и лента"
            }
            Surface(
                color = if (selected) accent.copy(alpha = 0.22f) else ObsidianSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent else BorderRune
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_button_${mode.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = mode.titleRu.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) ParchmentIvory else MistGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) accent else MistGray.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CitadelHeroCard(
    profile: WardenProfile,
    selectedSector: SectorConfig,
    activeDeckCount: Int,
    shopUnlocked: Boolean,
    totalSupplies: Int,
    compactBanner: Boolean,
    onOpenDeckBuilder: () -> Unit,
    onOpenShop: () -> Unit,
    onLaunchExpedition: () -> Unit
) {
    val ctaGlowTransition = rememberInfiniteTransition(label = "cta_glow")
    val ctaGlowAlpha by ctaGlowTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_glow_alpha"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderRune),
        colors = CardDefaults.cardColors(containerColor = CharcoalStone),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactBanner) 92.dp else 100.dp)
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactMetricChip("ВОЛНЫ", "${selectedSector.wavesCount}", MoltenAmber, Modifier.weight(1f))
                CompactMetricChip("НАГРАДА", "x${selectedSector.rewardMultiplier}", JadeSoul, Modifier.weight(1f))
                CompactMetricChip(
                    label = "КОЛОДА",
                    value = "$activeDeckCount/$MAX_DECK_SIZE",
                    color = SpectralCyan,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenDeckBuilder)
                )
                CompactMetricChip(
                    label = "ЛАВКА",
                    value = when {
                        !shopUnlocked -> "ЭТ.2"
                        totalSupplies > 0 -> "$totalSupplies шт."
                        else -> "ОТКР."
                    },
                    color = if (shopUnlocked) MoltenAmber else MistGray,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenShop)
                        .testTag("citadel_shop_shortcut")
                )
            }
            if (selectedSector.unlockRewardSummaryRu.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = JadeSoul.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, JadeSoul.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedSector.unlockRewardSummaryRu,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = JadeSoul,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.5.dp, MoltenAmber.copy(alpha = ctaGlowAlpha)),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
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
}

@Composable
private fun StoryStageProgressionCard(
    storyDeckState: StoryDeckPersistenceState,
    onSelectStoryStage: (Int) -> Unit
) {
    val maxUnlockedStage = (storyDeckState.completedStoryStages + 1).coerceIn(1, STORY_STAGES.size)
    val selectedStage = STORY_STAGES.firstOrNull { it.stageNumber == storyDeckState.selectedStoryStage }
        ?: STORY_STAGES.first()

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
                    text = "СЮЖЕТНАЯ КАМПАНИЯ (${storyDeckState.completedStoryStages}/${STORY_STAGES.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MoltenAmber
                )
                Text(
                    text = "Этап ${selectedStage.stageNumber}: ${selectedStage.sector.difficultyLabelRu}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SpectralCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                STORY_STAGES.forEach { stage ->
                    val completed = stage.stageNumber <= storyDeckState.completedStoryStages
                    val unlocked = stage.stageNumber <= maxUnlockedStage
                    val selected = stage.stageNumber == storyDeckState.selectedStoryStage
                    val borderColor = when {
                        selected -> MoltenAmber
                        completed -> JadeSoul
                        unlocked -> SpectralCyan
                        else -> BorderRune.copy(alpha = 0.5f)
                    }
                    Surface(
                        color = when {
                            selected -> MoltenAmber.copy(alpha = 0.22f)
                            completed -> JadeSoul.copy(alpha = 0.14f)
                            unlocked -> CharcoalStone
                            else -> ObsidianVoid
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .width(68.dp)
                            .clickable(enabled = unlocked) { onSelectStoryStage(stage.stageNumber) }
                            .testTag("story_stage_${stage.stageNumber}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Э${stage.stageNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) ParchmentIvory else MistGray.copy(alpha = 0.45f)
                                )
                                if (completed) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = JadeSoul, modifier = Modifier.size(12.dp))
                                } else if (!unlocked) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MistGray.copy(alpha = 0.5f), modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = stage.sector.difficultyLabelRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) borderColor else MistGray.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = selectedStage.storyChapterRu.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MoltenAmber
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${selectedStage.sector.nameRu} • Босс: ${selectedStage.sector.bossTitleRu}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ParchmentIvory
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${selectedStage.storySpeakerRu}: ${selectedStage.storyDialogueRu}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentIvory.copy(alpha = 0.88f)
                    )
                    if (selectedStage.mechanic != StoryStageMechanic.NONE) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = SpectralCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SpectralCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(
                                    text = "ОСОБАЯ ЗАДАЧА: ${selectedStage.mechanic.titleRu.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SpectralCyan
                                )
                                Text(
                                    text = selectedStage.mechanic.objectiveHintRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentIvory
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Босс: ${selectedStage.sector.bossArchetype.mechanicSummaryRu}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonEmber
                    )
                }
            }
        }
    }
}

@Composable
private fun MinigameSelectorCard(
    selectedMinigameId: String,
    onSelectMinigame: (String) -> Unit
) {
    val selected = MINIGAME_SECTORS.firstOrNull { it.id == selectedMinigameId }
        ?: MINIGAME_SECTORS.first()

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ChronoViolet.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "МИНИ-ИГРЫ И ПАЗЛЫ ЦИТАДЕЛИ",
                    style = MaterialTheme.typography.labelLarge,
                    color = ChronoViolet
                )
                Text(
                    text = selected.difficultyLabelRu,
                    style = MaterialTheme.typography.labelSmall,
                    color = MoltenAmber,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MINIGAME_SECTORS.forEach { mg ->
                    val isSelected = mg.id == selected.id
                    Surface(
                        color = if (isSelected) ChronoViolet.copy(alpha = 0.24f) else CharcoalStone,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) ChronoViolet else BorderRune
                        ),
                        modifier = Modifier
                            .width(126.dp)
                            .clickable { onSelectMinigame(mg.id) }
                            .testTag("minigame_card_${mg.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = mg.difficultyLabelRu,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MoltenAmber else SpectralCyan
                            )
                            Text(
                                text = mg.nameRu,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) ParchmentIvory else MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "${selected.nameRu} • ${selected.wavesCount} волн • Босс: ${selected.bossTitleRu}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ParchmentIvory
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = selected.loreRu,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Особенность: ${selected.stageMechanic.objectiveHintRu}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpectralCyan
                    )
                }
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
                    text = "РЕЖИМ ВОЛН • СЛОЖНОСТЬ",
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
                        text = "${selectedSector.nameRu} • Босс: ${selectedSector.bossTitleRu}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = selectedSector.bossArchetype.mechanicSummaryRu,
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
internal fun CompactAspectSelector(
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
internal fun CompactSkinSelector(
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
private fun ProfileTabContent(
    profile: WardenProfile,
    avatar: WardenAvatarState,
    totalPower: Int,
    isCloudBacked: Boolean,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    runsState: UiState<List<ExpeditionRun>>,
    onDeleteRun: (String) -> Unit,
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
    var showCodex by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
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

        // Sound Toggle Card
        item {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleSound)
                    .testTag("profile_sound_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (soundEnabled) SpectralCyan else MistGray
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Звуковые эффекты", style = MaterialTheme.typography.titleMedium, color = ParchmentIvory)
                            Text("Удары, выстрелы, сферы и сигналы", style = MaterialTheme.typography.bodySmall, color = MistGray)
                        }
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = SpectralCyan
                        )
                    )
                }
            }
        }

        // Collapsible Battle Chronicle
        item {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        showHistory = !showHistory
                    }
                    .testTag("profile_chronicle_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MoltenAmber)
                        Spacer(Modifier.width(10.dp))
                        Text("Хроника последних боёв", style = MaterialTheme.typography.titleMedium, color = ParchmentIvory)
                    }
                    Icon(
                        imageVector = if (showHistory) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MistGray
                    )
                }
            }
        }

        if (showHistory) {
            when (runsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MoltenAmber, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(runsState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonEmber)
                    }
                }
                is UiState.Success -> {
                    val runs = runsState.data
                    if (runs.isEmpty()) {
                        item {
                            Text(
                                text = "Летопись пока пуста — завершите первую битву.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGray,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    } else {
                        items(runs, key = { it.id }) { run ->
                            val win = run.victoryAchieved()
                            Surface(
                                color = CharcoalStone,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderRune),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${if (win) "ПОБЕДА" else "ПОРАЖЕНИЕ"} • ${run.sectorName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (win) JadeSoul else CrimsonEmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Счёт ${run.score} • Волна ${run.waveReached} • +${run.shardsEarned} осколков • ${run.durationSec}с",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MistGray
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRun(run.id) },
                                        modifier = Modifier.testTag("delete_run_${run.id}")
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = MistGray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Tactical Codex
        item {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderRune),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        showCodex = !showCodex
                    }
                    .testTag("profile_codex_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = SpectralCyan)
                        Spacer(Modifier.width(10.dp))
                        Text("Кодекс врагов, башен и предметов", style = MaterialTheme.typography.titleMedium, color = ParchmentIvory)
                    }
                    Icon(
                        imageVector = if (showCodex) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MistGray
                    )
                }
            }
        }

        if (showCodex) {
            items(SentryType.entries.toList()) { s ->
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderRune),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${s.titleRu} • ${s.essenceCost} эсс.", style = MaterialTheme.typography.labelLarge, color = SpectralCyan)
                        Text(s.roleRu, style = MaterialTheme.typography.bodySmall, color = MistGray)
                    }
                }
            }
            items(TacticalItemType.entries.toList()) { itemDef ->
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderRune),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${itemDef.titleRu} • ${if (itemDef.isPassive) "Пассив" else "${itemDef.essenceCost} эсс."}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MoltenAmber
                        )
                        Text(itemDef.roleRu, style = MaterialTheme.typography.bodySmall, color = MistGray)
                    }
                }
            }
            items(EnemyKind.entries.toList()) { e ->
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderRune),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(e.titleRu, style = MaterialTheme.typography.labelLarge, color = CrimsonEmber)
                        Text("HP ${e.baseHp.toInt()} • Очки ${e.scoreValue}", style = MaterialTheme.typography.labelSmall, color = MistGray)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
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
            Spacer(Modifier.height(10.dp))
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
