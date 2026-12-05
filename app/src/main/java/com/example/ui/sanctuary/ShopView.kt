package com.example.ui.sanctuary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SHOP_UNLOCK_COMPLETED_STAGES
import com.example.data.ShopItemCategory
import com.example.data.ShopItemId
import com.example.data.ShopPersistenceState
import com.example.data.WardenProfile
import com.example.data.isShopUnlocked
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
internal fun ShopCatalogContent(
    profile: WardenProfile,
    completedStoryStages: Int,
    shopState: ShopPersistenceState,
    onBuyItem: (ShopItemId) -> Unit
) {
    val unlocked = isShopUnlocked(completedStoryStages)
    val artifacts = ShopItemId.entries.filter { it.category == ShopItemCategory.PERMANENT_ARTIFACT }
    val supplies = ShopItemId.entries.filter { it.category == ShopItemCategory.BATTLE_SUPPLY }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("shop_catalog_list")
    ) {
        if (!unlocked) {
            item {
                Surface(
                    color = CharcoalStone,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MoltenAmber.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_locked_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Лавка закрыта",
                            tint = MoltenAmber,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "ЛАВКА ПЕПЛА ЗАКРЫТА",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MoltenAmber
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Пройдите Этап 2 сюжетной кампании («Сумеречный Мост»), чтобы торговец Цитадели открыл доступ к реликвиям и боевым припасам.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentIvory
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Прогресс открытия",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray
                            )
                            Text(
                                text = "$completedStoryStages / $SHOP_UNLOCK_COMPLETED_STAGES этапа",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SpectralCyan
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (completedStoryStages.toFloat() / SHOP_UNLOCK_COMPLETED_STAGES).coerceIn(0f, 1f) },
                            color = MoltenAmber,
                            trackColor = AshSlate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = MoltenAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Лавка Пепла",
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentIvory
                            )
                            Text(
                                text = "Трофейные реликвии и припасы за Осколки",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGray
                            )
                        }
                    }
                    Surface(
                        color = CharcoalStone,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${profile.ashShards} ОСК.",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MoltenAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = ShopItemCategory.PERMANENT_ARTIFACT.titleRu.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = SpectralCyan
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                artifacts.forEach { item ->
                    ShopItemCard(
                        item = item,
                        currentCount = shopState.currentCount(item),
                        cost = shopState.costForNextPurchase(item),
                        ashShards = profile.ashShards,
                        onBuy = { onBuyItem(item) }
                    )
                }
            }
        }

        item {
            Text(
                text = ShopItemCategory.BATTLE_SUPPLY.titleRu.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MoltenAmber
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                supplies.forEach { item ->
                    ShopItemCard(
                        item = item,
                        currentCount = shopState.currentCount(item),
                        cost = shopState.costForNextPurchase(item),
                        ashShards = profile.ashShards,
                        onBuy = { onBuyItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    item: ShopItemId,
    currentCount: Int,
    cost: Long?,
    ashShards: Long,
    onBuy: () -> Unit
) {
    val accent = shopItemAccent(item)
    val isArtifact = item.category == ShopItemCategory.PERMANENT_ARTIFACT
    val isMaxed = cost == null
    val canAfford = cost != null && ashShards >= cost

    Surface(
        color = CharcoalStone,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (currentCount > 0) accent.copy(alpha = 0.7f) else BorderRune),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shop_item_${item.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = shopItemIcon(item),
                    contentDescription = item.titleRu,
                    tint = accent,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.titleRu,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ParchmentIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isArtifact) "Ранг $currentCount/${item.maxLevelOrStock}" else "Запас: $currentCount/${item.maxLevelOrStock}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (currentCount > 0) JadeSoul else MistGray
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.descriptionRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isMaxed) {
                Surface(
                    color = JadeSoul.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, JadeSoul.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = JadeSoul, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("МАКС", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = JadeSoul)
                    }
                }
            } else {
                Button(
                    onClick = onBuy,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = AshSlate,
                        disabledContentColor = MistGray
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("shop_buy_${item.name.lowercase()}")
                ) {
                    Text(
                        text = "$cost ОСК.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun shopItemAccent(item: ShopItemId): Color = when (item) {
    ShopItemId.EMBER_CORE -> CrimsonEmber
    ShopItemId.BASTION_HEART -> JadeSoul
    ShopItemId.ALCHEMIST_POUCH -> MoltenAmber
    ShopItemId.CHRONO_GLASS -> SpectralCyan
    ShopItemId.BATTLE_RATION -> EmberGlow
    ShopItemId.AEGIS_SIGIL -> ChronoViolet
}

private fun shopItemIcon(item: ShopItemId): ImageVector = when (item) {
    ShopItemId.EMBER_CORE -> Icons.Filled.LocalFireDepartment
    ShopItemId.BASTION_HEART -> Icons.Filled.Shield
    ShopItemId.ALCHEMIST_POUCH -> Icons.Filled.AutoAwesome
    ShopItemId.CHRONO_GLASS -> Icons.Filled.Timelapse
    ShopItemId.BATTLE_RATION -> Icons.Filled.Bolt
    ShopItemId.AEGIS_SIGIL -> Icons.Filled.Shield
}
