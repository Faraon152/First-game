package com.example.data

import android.content.SharedPreferences

const val SHOP_UNLOCK_COMPLETED_STAGES = 2

fun isShopUnlocked(completedStoryStages: Int): Boolean =
    completedStoryStages >= SHOP_UNLOCK_COMPLETED_STAGES

enum class ShopItemCategory(val titleRu: String) {
    PERMANENT_ARTIFACT("Постоянные реликвии"),
    BATTLE_SUPPLY("Боевые припасы (на 1 вылазку)")
}

enum class ShopItemId(
    val titleRu: String,
    val shortTitleRu: String,
    val category: ShopItemCategory,
    val baseCostShards: Long,
    val maxLevelOrStock: Int,
    val descriptionRu: String
) {
    EMBER_CORE(
        titleRu = "Угольное Лезвие",
        shortTitleRu = "Лезвие+",
        category = ShopItemCategory.PERMANENT_ARTIFACT,
        baseCostShards = 45L,
        maxLevelOrStock = 3,
        descriptionRu = "+10% урона клинка и зарядов Хранителя за ранг (до +30%)"
    ),
    BASTION_HEART(
        titleRu = "Сердце Бастиона",
        shortTitleRu = "Бастион+",
        category = ShopItemCategory.PERMANENT_ARTIFACT,
        baseCostShards = 40L,
        maxLevelOrStock = 3,
        descriptionRu = "+35 макс. прочности Врат Цитадели за ранг (до +105 HP)"
    ),
    ALCHEMIST_POUCH(
        titleRu = "Кошель Алхимика",
        shortTitleRu = "Кошель+",
        category = ShopItemCategory.PERMANENT_ARTIFACT,
        baseCostShards = 50L,
        maxLevelOrStock = 3,
        descriptionRu = "+20 стартовой эссенции в каждом бою за ранг (до +60)"
    ),
    CHRONO_GLASS(
        titleRu = "Стекло Времени",
        shortTitleRu = "Хроно+",
        category = ShopItemCategory.PERMANENT_ARTIFACT,
        baseCostShards = 55L,
        maxLevelOrStock = 3,
        descriptionRu = "+14% запаса и скорости восстановления Хроно-энергии за ранг"
    ),
    BATTLE_RATION(
        titleRu = "Боевой Паёк",
        shortTitleRu = "Паёк",
        category = ShopItemCategory.BATTLE_SUPPLY,
        baseCostShards = 25L,
        maxLevelOrStock = 5,
        descriptionRu = "Расходуется при старте боя: +50 эссенции и +10% темпа атаки"
    ),
    AEGIS_SIGIL(
        titleRu = "Эгида Врат",
        shortTitleRu = "Эгида",
        category = ShopItemCategory.BATTLE_SUPPLY,
        baseCostShards = 30L,
        maxLevelOrStock = 5,
        descriptionRu = "Расходуется при старте боя: +100 HP Вратам и +35 HP Хранителю"
    )
}

data class ShopPersistenceState(
    val artifactRanks: Map<String, Int> = emptyMap(),
    val supplyCharges: Map<String, Int> = emptyMap()
) {
    fun rankOf(id: ShopItemId): Int =
        if (id.category == ShopItemCategory.PERMANENT_ARTIFACT) {
            (artifactRanks[id.name] ?: 0).coerceIn(0, id.maxLevelOrStock)
        } else {
            0
        }

    fun stockOf(id: ShopItemId): Int =
        if (id.category == ShopItemCategory.BATTLE_SUPPLY) {
            (supplyCharges[id.name] ?: 0).coerceIn(0, id.maxLevelOrStock)
        } else {
            0
        }

    fun currentCount(id: ShopItemId): Int =
        if (id.category == ShopItemCategory.PERMANENT_ARTIFACT) rankOf(id) else stockOf(id)

    fun costForNextPurchase(id: ShopItemId): Long? {
        val current = currentCount(id)
        if (current >= id.maxLevelOrStock) return null
        return if (id.category == ShopItemCategory.PERMANENT_ARTIFACT) {
            id.baseCostShards + current * 25L
        } else {
            id.baseCostShards
        }
    }

    fun withPurchased(id: ShopItemId): ShopPersistenceState {
        val current = currentCount(id)
        if (current >= id.maxLevelOrStock) return this
        return if (id.category == ShopItemCategory.PERMANENT_ARTIFACT) {
            copy(artifactRanks = artifactRanks.toMutableMap().apply { put(id.name, current + 1) })
        } else {
            copy(supplyCharges = supplyCharges.toMutableMap().apply { put(id.name, current + 1) })
        }
    }

    fun consumeBattleSupplies(): Pair<ShopPersistenceState, List<ShopItemId>> {
        val activeSupplies = mutableListOf<ShopItemId>()
        val nextCharges = supplyCharges.toMutableMap()
        ShopItemId.entries
            .filter { it.category == ShopItemCategory.BATTLE_SUPPLY }
            .forEach { item ->
                val count = (nextCharges[item.name] ?: 0).coerceAtLeast(0)
                if (count > 0) {
                    activeSupplies.add(item)
                    nextCharges[item.name] = count - 1
                }
            }
        return copy(supplyCharges = nextCharges) to activeSupplies
    }
}

object ShopStorage {
    private fun sanitize(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun load(prefs: SharedPreferences, sessionKey: String): ShopPersistenceState {
        val key = sanitize(sessionKey)
        val rawArtifacts = prefs.getString("shop_art_$key", null)
        val rawSupplies = prefs.getString("shop_sup_$key", null)
        return ShopPersistenceState(
            artifactRanks = decodeMap(rawArtifacts),
            supplyCharges = decodeMap(rawSupplies)
        )
    }

    fun save(prefs: SharedPreferences, sessionKey: String, state: ShopPersistenceState) {
        val key = sanitize(sessionKey)
        prefs.edit()
            .putString("shop_art_$key", encodeMap(state.artifactRanks))
            .putString("shop_sup_$key", encodeMap(state.supplyCharges))
            .apply()
    }

    private fun decodeMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        raw.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = ShopItemId.entries.firstOrNull { it.name == parts[0].trim() }
                val value = parts[1].trim().toIntOrNull()
                if (id != null && value != null && value > 0) {
                    result[id.name] = value.coerceIn(0, id.maxLevelOrStock)
                }
            }
        }
        return result
    }

    private fun encodeMap(map: Map<String, Int>): String =
        map.entries
            .filter { it.value > 0 }
            .joinToString(";") { "${it.key}:${it.value}" }
}
