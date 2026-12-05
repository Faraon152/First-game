package com.example.data

import android.content.SharedPreferences

sealed class DeckCard(
    val id: String,
    val titleRu: String,
    val shortTitleRu: String,
    val essenceCost: Int,
    val roleRu: String
) {
    data class SentryCard(val sentry: SentryType) : DeckCard(
        id = "S:${sentry.name}",
        titleRu = sentry.titleRu,
        shortTitleRu = sentry.shortTitleRu,
        essenceCost = sentry.essenceCost,
        roleRu = sentry.roleRu
    )

    data class ItemCard(val item: TacticalItemType) : DeckCard(
        id = "I:${item.name}",
        titleRu = item.titleRu,
        shortTitleRu = item.shortTitleRu,
        essenceCost = item.essenceCost,
        roleRu = item.roleRu
    )
}

const val MAX_DECK_SIZE = 6

val ALL_DECK_CARDS: List<DeckCard> =
    SentryType.entries.map { DeckCard.SentryCard(it) } +
        TacticalItemType.entries.map { DeckCard.ItemCard(it) }

val DEFAULT_WAVES_DECK_IDS: List<String> = listOf(
    "S:${SentryType.HARVESTER.name}",
    "S:${SentryType.FROST_OBELISK.name}",
    "S:${SentryType.BASTION_WALL.name}",
    "S:${SentryType.EMBER_BALLISTA.name}",
    "S:${SentryType.LIGHTNING_SPIRE.name}",
    "I:${TacticalItemType.METEOR_SCROLL.name}"
)

data class StoryStage(
    val stageNumber: Int,
    val sector: SectorConfig,
    val rewardCardIds: List<String>,
    val bonusShards: Long
)

val STORY_STAGES: List<StoryStage> = listOf(
    StoryStage(
        stageNumber = 1,
        sector = SectorConfig(
            id = "story_1",
            nameRu = "Этап 1: Внешний Двор",
            difficultyLabelRu = "ЛЁГКАЯ",
            loreRu = "Первое испытание Хранителя. В строю только Обелиск Хлада — научитесь держать линии.",
            wavesCount = 4,
            difficultyMultiplier = 0.90f,
            recommendedPower = 1,
            rewardMultiplier = 0.85f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 1,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "Награда: башня «Жнец Эссенции»"
        ),
        rewardCardIds = listOf("S:${SentryType.HARVESTER.name}"),
        bonusShards = 20L
    ),
    StoryStage(
        stageNumber = 2,
        sector = SectorConfig(
            id = "story_2",
            nameRu = "Этап 2: Сумеречный Мост",
            difficultyLabelRu = "СРЕДНЯЯ",
            loreRu = "Соберите эссенцию со Жнецов и отразите натиск Стрелков и Подрывников.",
            wavesCount = 5,
            difficultyMultiplier = 1.18f,
            recommendedPower = 2,
            rewardMultiplier = 1.0f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 2,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "Награда: башня «Бастионный Щит»"
        ),
        rewardCardIds = listOf("S:${SentryType.BASTION_WALL.name}"),
        bonusShards = 25L
    ),
    StoryStage(
        stageNumber = 3,
        sector = SectorConfig(
            id = "story_3",
            nameRu = "Этап 3: Рубеж Дробления",
            difficultyLabelRu = "ТЯЖЁЛАЯ",
            loreRu = "Первый босс кампании! После гибели Гидра делится на 2 эха, а затем на 5 фантомов.",
            wavesCount = 6,
            difficultyMultiplier = 1.42f,
            recommendedPower = 3,
            rewardMultiplier = 1.25f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 3,
            preferredTheme = ArenaTheme.CRIMSON_RIFT,
            unlockRewardSummaryRu = "Награда: предмет «Руническая Мина»"
        ),
        rewardCardIds = listOf("I:${TacticalItemType.ASH_MINE.name}"),
        bonusShards = 35L
    ),
    StoryStage(
        stageNumber = 4,
        sector = SectorConfig(
            id = "story_4",
            nameRu = "Этап 4: Хроно-Склеп",
            difficultyLabelRu = "ЛЁГКАЯ",
            loreRu = "Новая глава! Застывшие галереи склепа скрывают Исказителей Времени и Жрецов.",
            wavesCount = 6,
            difficultyMultiplier = 1.25f,
            recommendedPower = 4,
            rewardMultiplier = 1.15f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 4,
            preferredTheme = ArenaTheme.CHRONO_CRYPT,
            unlockRewardSummaryRu = "Награда: башня «Пепельная Баллиста»"
        ),
        rewardCardIds = listOf("S:${SentryType.EMBER_BALLISTA.name}"),
        bonusShards = 30L
    ),
    StoryStage(
        stageNumber = 5,
        sector = SectorConfig(
            id = "story_5",
            nameRu = "Этап 5: Коридор Бездны",
            difficultyLabelRu = "СРЕДНЯЯ",
            loreRu = "Пробивайте строй Щитоносцев и Чумных Носителей сквозными залпами Баллист.",
            wavesCount = 7,
            difficultyMultiplier = 1.52f,
            recommendedPower = 6,
            rewardMultiplier = 1.35f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 5,
            preferredTheme = ArenaTheme.CHRONO_CRYPT,
            unlockRewardSummaryRu = "Награда: «Хроно-Капкан» и «Фляга Эссенции»"
        ),
        rewardCardIds = listOf(
            "I:${TacticalItemType.CHRONO_TRAP.name}",
            "I:${TacticalItemType.ESSENCE_VIAL.name}"
        ),
        bonusShards = 35L
    ),
    StoryStage(
        stageNumber = 6,
        sector = SectorConfig(
            id = "story_6",
            nameRu = "Этап 6: Башня Времени",
            difficultyLabelRu = "ТЯЖЁЛАЯ",
            loreRu = "Архитектор Разлома замораживает башни и меняет линии. Соберите сильную колоду!",
            wavesCount = 8,
            difficultyMultiplier = 1.75f,
            recommendedPower = 8,
            rewardMultiplier = 1.6f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 6,
            preferredTheme = ArenaTheme.VOID_SANCTUM,
            unlockRewardSummaryRu = "Награда: башня «Грозовой Шпиль»"
        ),
        rewardCardIds = listOf("S:${SentryType.LIGHTNING_SPIRE.name}"),
        bonusShards = 45L
    ),
    StoryStage(
        stageNumber = 7,
        sector = SectorConfig(
            id = "story_7",
            nameRu = "Этап 7: Ледяной Рубеж",
            difficultyLabelRu = "КОШМАР",
            loreRu = "Морозные Ткачи и Берсерки прорывают защиту. Пора использовать цепные молнии!",
            wavesCount = 9,
            difficultyMultiplier = 1.95f,
            recommendedPower = 11,
            rewardMultiplier = 1.85f,
            bossTitleRu = "Повелитель Врат",
            bossArchetype = BossArchetype.REAPER_OVERLORD,
            storyStageNumber = 7,
            preferredTheme = ArenaTheme.FROST_KEEP,
            unlockRewardSummaryRu = "Награда: «Алтарь Ярости» и «Печать Починки»"
        ),
        rewardCardIds = listOf(
            "S:${SentryType.SUN_ALTAR.name}",
            "I:${TacticalItemType.GATE_REPAIR_SEAL.name}"
        ),
        bonusShards = 50L
    ),
    StoryStage(
        stageNumber = 8,
        sector = SectorConfig(
            id = "story_8",
            nameRu = "Этап 8: Трон Жнеца",
            difficultyLabelRu = "ТЯЖЁЛАЯ+",
            loreRu = "Повелитель Врат обрушивает кровавые новы на 66% и 33% здоровья и зовёт подмогу.",
            wavesCount = 10,
            difficultyMultiplier = 2.18f,
            recommendedPower = 14,
            rewardMultiplier = 2.15f,
            bossTitleRu = "Повелитель Врат",
            bossArchetype = BossArchetype.REAPER_OVERLORD,
            storyStageNumber = 8,
            preferredTheme = ArenaTheme.CRIMSON_RIFT,
            unlockRewardSummaryRu = "Награда: «Монолит Бездны» и «Боевой Горн»"
        ),
        rewardCardIds = listOf(
            "S:${SentryType.VOID_MONOLITH.name}",
            "I:${TacticalItemType.WAR_HORN.name}"
        ),
        bonusShards = 60L
    ),
    StoryStage(
        stageNumber = 9,
        sector = SectorConfig(
            id = "story_9",
            nameRu = "Этап 9: Кузница Пепла",
            difficultyLabelRu = "КОШМАР+",
            loreRu = "Владыка Пепла бьёт метеорами по клеткам башен. Укрывайте ключевых стражей!",
            wavesCount = 12,
            difficultyMultiplier = 2.45f,
            recommendedPower = 17,
            rewardMultiplier = 2.5f,
            bossTitleRu = "Владыка Пепла",
            bossArchetype = BossArchetype.ASH_EMPEROR,
            storyStageNumber = 9,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "Награда: «Пепельная Мортира» и «Свиток Метеора»"
        ),
        rewardCardIds = listOf(
            "S:${SentryType.ASH_MORTAR.name}",
            "I:${TacticalItemType.METEOR_SCROLL.name}"
        ),
        bonusShards = 75L
    ),
    StoryStage(
        stageNumber = 10,
        sector = SectorConfig(
            id = "story_10",
            nameRu = "Этап 10: Финал Абсолюта",
            difficultyLabelRu = "ЛЕГЕНДА",
            loreRu = "Последняя битва кампании против Абсолюта Хроно-Врат и его теневого двойника!",
            wavesCount = 14,
            difficultyMultiplier = 2.80f,
            recommendedPower = 21,
            rewardMultiplier = 3.2f,
            bossTitleRu = "Абсолют Хроно-Врат",
            bossArchetype = BossArchetype.GATE_ABSOLUTE,
            storyStageNumber = 10,
            preferredTheme = ArenaTheme.VOID_SANCTUM,
            unlockRewardSummaryRu = "Титул Легенды Цитадели и +120 Осколков"
        ),
        rewardCardIds = emptyList(),
        bonusShards = 120L
    )
)

object DeckCodec {
    private val cardMap = ALL_DECK_CARDS.associateBy { it.id }

    fun cardById(id: String): DeckCard? = cardMap[id]

    fun unlockedStoryCardIds(completedStages: Int): Set<String> {
        val unlocked = linkedSetOf("S:${SentryType.FROST_OBELISK.name}")
        STORY_STAGES.forEach { stage ->
            if (completedStages >= stage.stageNumber) {
                unlocked.addAll(stage.rewardCardIds)
            }
        }
        return unlocked
    }

    fun normalizeDeck(rawIds: List<String>, allowedIds: Set<String>): List<String> {
        val filtered = rawIds.filter { it in allowedIds && cardMap.containsKey(it) }.distinct().take(MAX_DECK_SIZE)
        if (filtered.isNotEmpty()) return filtered
        return allowedIds.filter { cardMap.containsKey(it) }.take(MAX_DECK_SIZE)
    }

    fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { cardMap.containsKey(it) }.distinct()
    }

    fun encodeList(ids: List<String>): String = ids.distinct().joinToString(",")
}

data class StoryDeckPersistenceState(
    val mode: GameMode = GameMode.STORY,
    val completedStoryStages: Int = 0,
    val selectedStoryStage: Int = 1,
    val storyDeckIds: List<String> = listOf("S:${SentryType.FROST_OBELISK.name}"),
    val wavesDeckIds: List<String> = DEFAULT_WAVES_DECK_IDS
)

object StoryDeckStorage {
    private fun sanitize(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun load(prefs: SharedPreferences, sessionKey: String): StoryDeckPersistenceState {
        val key = sanitize(sessionKey)
        val mode = if (prefs.getString("mode_$key", GameMode.STORY.name) == GameMode.WAVES.name) {
            GameMode.WAVES
        } else {
            GameMode.STORY
        }
        val completed = prefs.getInt("story_done_$key", 0).coerceIn(0, STORY_STAGES.size)
        val maxStage = (completed + 1).coerceIn(1, STORY_STAGES.size)
        val selectedStage = prefs.getInt("story_sel_$key", maxStage).coerceIn(1, maxStage)

        val unlockedStory = DeckCodec.unlockedStoryCardIds(completed)
        val savedStoryDeck = DeckCodec.decodeList(prefs.getString("deck_story_$key", null))
        val storyDeck = DeckCodec.normalizeDeck(savedStoryDeck, unlockedStory)

        val allIds = ALL_DECK_CARDS.map { it.id }.toSet()
        val savedWavesDeck = DeckCodec.decodeList(prefs.getString("deck_waves_$key", null))
        val wavesDeck = if (savedWavesDeck.isEmpty()) DEFAULT_WAVES_DECK_IDS else DeckCodec.normalizeDeck(savedWavesDeck, allIds)

        return StoryDeckPersistenceState(
            mode = mode,
            completedStoryStages = completed,
            selectedStoryStage = selectedStage,
            storyDeckIds = storyDeck,
            wavesDeckIds = wavesDeck
        )
    }

    fun save(prefs: SharedPreferences, sessionKey: String, state: StoryDeckPersistenceState) {
        val key = sanitize(sessionKey)
        prefs.edit()
            .putString("mode_$key", state.mode.name)
            .putInt("story_done_$key", state.completedStoryStages)
            .putInt("story_sel_$key", state.selectedStoryStage)
            .putString("deck_story_$key", DeckCodec.encodeList(state.storyDeckIds))
            .putString("deck_waves_$key", DeckCodec.encodeList(state.wavesDeckIds))
            .apply()
    }
}
