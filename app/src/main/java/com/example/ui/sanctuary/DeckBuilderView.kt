package com.example.ui.sanctuary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.data.ALL_DECK_CARDS
import com.example.data.CombatAspect
import com.example.data.DeckCard
import com.example.data.DeckCodec
import com.example.data.GameMode
import com.example.data.MAX_DECK_SIZE
import com.example.data.STORY_STAGES
import com.example.data.SentrySkin
import com.example.data.SentryType
import com.example.data.ShopItemId
import com.example.data.ShopPersistenceState
import com.example.data.StoryDeckPersistenceState
import com.example.data.TacticalItemType
import com.example.data.WardenProfile
import com.example.data.isShopUnlocked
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
internal fun DeckTabContent(
    profile: WardenProfile,
    storyDeckState: StoryDeckPersistenceState,
    selectedSkin: SentrySkin,
    shopState: ShopPersistenceState = ShopPersistenceState(),
    showShopSection: Boolean = false,
    onSelectShopSection: (Boolean) -> Unit = {},
    onBuyShopItem: (ShopItemId) -> Unit = {},
    onToggleCard: (String) -> Unit,
    onSelectAspect: (CombatAspect) -> Unit,
    onSelectSkin: (SentrySkin) -> Unit
) {
    val isStory = storyDeckState.mode == GameMode.STORY
    val shopUnlocked = isShopUnlocked(storyDeckState.completedStoryStages)
    val unlockedIds = remember(storyDeckState.mode, storyDeckState.completedStoryStages) {
        if (isStory) {
            DeckCodec.unlockedStoryCardIds(storyDeckState.completedStoryStages)
        } else {
            ALL_DECK_CARDS.map { it.id }.toSet()
        }
    }
    val activeDeckIds = if (isStory) storyDeckState.storyDeckIds else storyDeckState.wavesDeckIds
    var inspectedCard by remember { mutableStateOf<DeckCard?>(null) }

    val towerCards = remember { ALL_DECK_CARDS.filterIsInstance<DeckCard.SentryCard>() }
    val itemCards = remember { ALL_DECK_CARDS.filterIsInstance<DeckCard.ItemCard>() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val deckActive = !showShopSection
            Surface(
                color = if (deckActive) SpectralCyan.copy(alpha = 0.2f) else ObsidianSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (deckActive) 1.5.dp else 1.dp, if (deckActive) SpectralCyan else BorderRune),
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        onSelectShopSection(false)
                    }
                    .testTag("deck_subtab_cards")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Style,
                        contentDescription = null,
                        tint = if (deckActive) SpectralCyan else MistGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "КОЛОДА (${activeDeckIds.size}/$MAX_DECK_SIZE)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (deckActive) ParchmentIvory else MistGray
                    )
                }
            }

            val shopAccent = if (shopUnlocked) MoltenAmber else MistGray
            Surface(
                color = if (showShopSection) shopAccent.copy(alpha = 0.22f) else ObsidianSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (showShopSection) 1.5.dp else 1.dp,
                    color = if (showShopSection) shopAccent else BorderRune
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                        onSelectShopSection(true)
                    }
                    .testTag("deck_subtab_shop")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (shopUnlocked) Icons.Filled.ShoppingBag else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (showShopSection) shopAccent else if (shopUnlocked) MoltenAmber else MistGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (shopUnlocked) "ЛАВКА ПЕПЛА" else "ЛАВКА (ЭТ. 2)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (showShopSection) ParchmentIvory else if (shopUnlocked) MoltenAmber else MistGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showShopSection) {
            ShopCatalogContent(
                profile = profile,
                completedStoryStages = storyDeckState.completedStoryStages,
                shopState = shopState,
                onBuyItem = onBuyShopItem
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
        // Header + Mode Summary
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Сбор Боевой Колоды",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ParchmentIvory
                        )
                        Text(
                            text = if (isStory) {
                                "Сюжет: открыто ${unlockedIds.size}/${ALL_DECK_CARDS.size} карт • удерживайте карту для описания"
                            } else {
                                "${storyDeckState.mode.titleRu}: весь арсенал открыт (${ALL_DECK_CARDS.size}/${ALL_DECK_CARDS.size}) • выберите до $MAX_DECK_SIZE карт"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MistGray
                        )
                    }
                    Surface(
                        color = CharcoalStone,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${activeDeckIds.size}/$MAX_DECK_SIZE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MoltenAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Active 6-slot Battle Deck Strip
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_deck_strip")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "АКТИВНАЯ КОЛОДА (${storyDeckState.mode.titleRu.uppercase()})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MoltenAmber
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (slotIdx in 0 until MAX_DECK_SIZE) {
                                val cardId = activeDeckIds.getOrNull(slotIdx)
                                val card = cardId?.let { DeckCodec.cardById(it) }
                                if (card != null) {
                                    val accent = cardAccentColor(card)
                                    Surface(
                                        color = accent.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.2.dp, accent),
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable { onToggleCard(card.id) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = cardIcon(card),
                                                contentDescription = card.titleRu,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = card.shortTitleRu,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ParchmentIvory,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (card is DeckCard.ItemCard && card.item.isPassive) "ПАССИВ" else "${card.essenceCost} эсс.",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                color = accent
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = CharcoalStone.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, BorderRune.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .width(84.dp)
                                            .height(58.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Слот ${slotIdx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                color = MistGray.copy(alpha = 0.5f)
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

        // Inspected Card Banner (shown on long-press or locked tap)
        inspectedCard?.let { card ->
            item {
                val accent = cardAccentColor(card)
                val unlockStage = unlockStageForCard(card.id)
                val unlocked = card.id in unlockedIds
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = cardIcon(card),
                            contentDescription = card.titleRu,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.titleRu,
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentIvory
                            )
                            Text(
                                text = card.roleRu,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGray
                            )
                            if (!unlocked && unlockStage != null) {
                                Text(
                                    text = "Откроется на Этапе $unlockStage Сюжета",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MoltenAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sentries Section
        item {
            Text(
                text = "БАШНИ-СТРАЖИ (${towerCards.count { it.id in unlockedIds }}/${towerCards.size})",
                style = MaterialTheme.typography.labelLarge,
                color = SpectralCyan
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                towerCards.chunked(2).forEach { rowCards ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCards.forEach { card ->
                            DeckCatalogCardItem(
                                card = card,
                                equipped = card.id in activeDeckIds,
                                unlocked = card.id in unlockedIds,
                                unlockStage = unlockStageForCard(card.id),
                                onClick = {
                                    if (card.id in unlockedIds) {
                                        onToggleCard(card.id)
                                    } else {
                                        inspectedCard = card
                                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                                    }
                                },
                                onLongClick = {
                                    inspectedCard = card
                                    GameSoundEngine.play(SoundEvent.UI_CLICK)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowCards.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Tactical Items & Relics Section
        item {
            Text(
                text = "ТАКТИЧЕСКИЕ ПРЕДМЕТЫ И РЕЛИКВИИ (${itemCards.count { it.id in unlockedIds }}/${itemCards.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MoltenAmber
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemCards.chunked(2).forEach { rowCards ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCards.forEach { card ->
                            DeckCatalogCardItem(
                                card = card,
                                equipped = card.id in activeDeckIds,
                                unlocked = card.id in unlockedIds,
                                unlockStage = unlockStageForCard(card.id),
                                onClick = {
                                    if (card.id in unlockedIds) {
                                        onToggleCard(card.id)
                                    } else {
                                        inspectedCard = card
                                        GameSoundEngine.play(SoundEvent.UI_CLICK)
                                    }
                                },
                                onLongClick = {
                                    inspectedCard = card
                                    GameSoundEngine.play(SoundEvent.UI_CLICK)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowCards.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Aspect & Tower Skins
        item {
            CompactAspectSelector(
                activeAspect = profile.aspectEnum(),
                onSelectAspect = onSelectAspect
            )
            Spacer(Modifier.height(10.dp))
            CompactSkinSelector(
                selectedSkin = selectedSkin,
                onSelectSkin = onSelectSkin
            )
        }
    }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeckCatalogCardItem(
    card: DeckCard,
    equipped: Boolean,
    unlocked: Boolean,
    unlockStage: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = cardAccentColor(card)
    val bgColor = when {
        !unlocked -> ObsidianVoid.copy(alpha = 0.85f)
        equipped -> accent.copy(alpha = 0.20f)
        else -> CharcoalStone
    }
    val borderColor = when {
        !unlocked -> BorderRune.copy(alpha = 0.45f)
        equipped -> accent
        else -> BorderRune
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (equipped) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("deck_card_${card.id.replace(':', '_').lowercase()}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (unlocked) cardIcon(card) else Icons.Filled.Lock,
                        contentDescription = card.titleRu,
                        tint = if (unlocked) accent else MistGray.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = card.titleRu,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (unlocked) ParchmentIvory else MistGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (equipped && unlocked) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "В колоде",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = card.roleRu,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = if (unlocked) MistGray else MistGray.copy(alpha = 0.6f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val costText = when {
                    !unlocked && unlockStage != null -> "Этап $unlockStage"
                    card is DeckCard.ItemCard && card.item.isPassive -> "ПАССИВ"
                    else -> "${card.essenceCost} эсс."
                }
                Text(
                    text = costText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) accent else MoltenAmber
                )
                Text(
                    text = when {
                        !unlocked -> "ЗАКРЫТО"
                        equipped -> "В КОЛОДЕ"
                        else -> "+ ДОБАВИТЬ"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = if (equipped) JadeSoul else MistGray
                )
            }
        }
    }
}

private fun unlockStageForCard(cardId: String): Int? =
    STORY_STAGES.firstOrNull { cardId in it.rewardCardIds }?.stageNumber

private fun cardAccentColor(card: DeckCard): Color = when (card) {
    is DeckCard.SentryCard -> when (card.sentry) {
        SentryType.FROST_OBELISK -> SpectralCyan
        SentryType.HARVESTER -> JadeSoul
        SentryType.BASTION_WALL -> MoltenAmber
        SentryType.EMBER_BALLISTA -> CrimsonEmber
        SentryType.LIGHTNING_SPIRE -> SpectralCyan
        SentryType.VOID_MONOLITH -> ChronoViolet
        SentryType.SUN_ALTAR -> EmberGlow
        SentryType.ASH_MORTAR -> CrimsonEmber
    }
    is DeckCard.ItemCard -> when (card.item) {
        TacticalItemType.ASH_MINE -> EmberGlow
        TacticalItemType.CHRONO_TRAP -> SpectralCyan
        TacticalItemType.ESSENCE_VIAL -> JadeSoul
        TacticalItemType.GATE_REPAIR_SEAL -> JadeSoul
        TacticalItemType.WAR_HORN -> MoltenAmber
        TacticalItemType.METEOR_SCROLL -> CrimsonEmber
    }
}

private fun cardIcon(card: DeckCard): ImageVector = when (card) {
    is DeckCard.SentryCard -> when (card.sentry) {
        SentryType.FROST_OBELISK -> Icons.Filled.AcUnit
        SentryType.HARVESTER -> Icons.Filled.AutoAwesome
        SentryType.BASTION_WALL -> Icons.Filled.Shield
        SentryType.EMBER_BALLISTA -> Icons.Filled.LocalFireDepartment
        SentryType.LIGHTNING_SPIRE -> Icons.Filled.FlashOn
        SentryType.VOID_MONOLITH -> Icons.Filled.Bolt
        SentryType.SUN_ALTAR -> Icons.Filled.WbSunny
        SentryType.ASH_MORTAR -> Icons.Filled.Security
    }
    is DeckCard.ItemCard -> when (card.item) {
        TacticalItemType.ASH_MINE -> Icons.Filled.LocalFireDepartment
        TacticalItemType.CHRONO_TRAP -> Icons.Filled.Timelapse
        TacticalItemType.ESSENCE_VIAL -> Icons.Filled.AutoAwesome
        TacticalItemType.GATE_REPAIR_SEAL -> Icons.Filled.Favorite
        TacticalItemType.WAR_HORN -> Icons.Filled.FlashOn
        TacticalItemType.METEOR_SCROLL -> Icons.Filled.Bolt
    }
}
