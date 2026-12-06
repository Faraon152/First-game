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
    val bonusShards: Long,
    val storyChapterRu: String,
    val storySpeakerRu: String,
    val storyDialogueRu: String,
    val mechanic: StoryStageMechanic = StoryStageMechanic.NONE
)

val STORY_STAGES: List<StoryStage> = listOf(
    StoryStage(
        stageNumber = 1,
        storyChapterRu = "Акт I • Тень у Внешних Врат",
        storySpeakerRu = "Наставник Варен",
        storyDialogueRu = "«Первый разлом дрогнул на рассвете. Ставь Обелиски Хлада, собирай небесную эссенцию и не подпускай тени к Вратам.»",
        mechanic = StoryStageMechanic.NONE,
        sector = SectorConfig(
            id = "story_1",
            nameRu = "Этап 1: Внешний Двор",
            difficultyLabelRu = "ЛЁГКАЯ",
            loreRu = "Первое испытание Хранителя. В строю только Обелиск Хлада — научитесь держать линии.",
            wavesCount = 4,
            difficultyMultiplier = 0.90f,
            recommendedPower = 1,
            rewardMultiplier = 0.90f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 1,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "Награда: башня «Жнец Эссенции»",
            stageMechanic = StoryStageMechanic.NONE
        ),
        rewardCardIds = listOf("S:${SentryType.HARVESTER.name}"),
        bonusShards = 20L
    ),
    StoryStage(
        stageNumber = 2,
        storyChapterRu = "Акт I • Тень у Внешних Врат",
        storySpeakerRu = "Наставник Варен",
        storyDialogueRu = "«Небесных искр больше не хватит. Разверни двух Жнецов Эссенции — тогда за спиной откроется путь в Лавку Пепла!»",
        mechanic = StoryStageMechanic.BUILD_HARVESTERS,
        sector = SectorConfig(
            id = "story_2",
            nameRu = "Этап 2: Сумеречный Мост",
            difficultyLabelRu = "СРЕДНЯЯ",
            loreRu = "Особое задание: возведите 2 Жнецов Эссенции для усиления Врат и отбейте прорыв.",
            wavesCount = 5,
            difficultyMultiplier = 1.15f,
            recommendedPower = 2,
            rewardMultiplier = 1.05f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 2,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "Награда: «Бастионный Щит» + доступ в Лавку Пепла",
            stageMechanic = StoryStageMechanic.BUILD_HARVESTERS
        ),
        rewardCardIds = listOf("S:${SentryType.BASTION_WALL.name}"),
        bonusShards = 28L
    ),
    StoryStage(
        stageNumber = 3,
        storyChapterRu = "Акт I • Тень у Внешних Врат",
        storySpeakerRu = "Наставник Варен",
        storyDialogueRu = "«Двор заставлен древними урнами! Разбивай их касанием — внутри прячутся как союзные стражи, так и засады!»",
        mechanic = StoryStageMechanic.VASEBREAKER_PUZZLE,
        sector = SectorConfig(
            id = "story_3",
            nameRu = "Этап 3: Зал Тайных Урн",
            difficultyLabelRu = "ПАЗЛ • ТЯЖ.",
            loreRu = "Головоломка «Урны Пепла»: вскройте 12 запечатанных урн на поле и добейте финальную Гидру.",
            wavesCount = 3,
            difficultyMultiplier = 1.25f,
            recommendedPower = 3,
            rewardMultiplier = 1.25f,
            bossTitleRu = "Гидра Деления",
            bossArchetype = BossArchetype.SPLITTER,
            storyStageNumber = 3,
            preferredTheme = ArenaTheme.CRIMSON_RIFT,
            unlockRewardSummaryRu = "Награда: предмет «Руническая Мина»",
            stageMechanic = StoryStageMechanic.VASEBREAKER_PUZZLE
        ),
        rewardCardIds = listOf("I:${TacticalItemType.ASH_MINE.name}"),
        bonusShards = 36L
    ),
    StoryStage(
        stageNumber = 4,
        storyChapterRu = "Акт II • Разлом Хроно-Склепа",
        storySpeakerRu = "Архивариус Лира",
        storyDialogueRu = "«В Хроно-Склепе проросли живые ледяные кристаллы. Касайся их на арене и рази 8 врагов под замедлением времени!»",
        mechanic = StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS,
        sector = SectorConfig(
            id = "story_4",
            nameRu = "Этап 4: Хроно-Склеп",
            difficultyLabelRu = "СРЕДНЯЯ+",
            loreRu = "На арене появляются Хроно-Кристаллы: касайтесь их для ледяной волны и убейте 8 врагов в Хроно.",
            wavesCount = 6,
            difficultyMultiplier = 1.30f,
            recommendedPower = 4,
            rewardMultiplier = 1.25f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 4,
            preferredTheme = ArenaTheme.CHRONO_CRYPT,
            unlockRewardSummaryRu = "Награда: башня «Пепельная Баллиста»",
            stageMechanic = StoryStageMechanic.CHRONO_CRYSTALS_AND_KILLS
        ),
        rewardCardIds = listOf("S:${SentryType.EMBER_BALLISTA.name}"),
        bonusShards = 34L
    ),
    StoryStage(
        stageNumber = 5,
        storyChapterRu = "Акт II • Разлом Хроно-Склепа",
        storySpeakerRu = "Архивариус Лира",
        storyDialogueRu = "«Потоки эссенции сорвало! Но древний Конвейер Цитадели подаёт стражей и мины прямо в руки — абсолютно бесплатно!»",
        mechanic = StoryStageMechanic.CONVEYOR_BELT,
        sector = SectorConfig(
            id = "story_5",
            nameRu = "Этап 5: Рунический Конвейер",
            difficultyLabelRu = "МИНИ-ИГРА",
            loreRu = "Конвейерная оборона: получайте случайные башни и свитки бесплатно с движущейся ленты.",
            wavesCount = 6,
            difficultyMultiplier = 1.42f,
            recommendedPower = 6,
            rewardMultiplier = 1.40f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 5,
            preferredTheme = ArenaTheme.CHRONO_CRYPT,
            unlockRewardSummaryRu = "Награда: «Хроно-Капкан» и «Фляга Эссенции»",
            stageMechanic = StoryStageMechanic.CONVEYOR_BELT
        ),
        rewardCardIds = listOf(
            "I:${TacticalItemType.CHRONO_TRAP.name}",
            "I:${TacticalItemType.ESSENCE_VIAL.name}"
        ),
        bonusShards = 40L
    ),
    StoryStage(
        stageNumber = 6,
        storyChapterRu = "Акт II • Разлом Хроно-Склепа",
        storySpeakerRu = "Архивариус Лира",
        storyDialogueRu = "«Архитектор расставил по залу три Маяка Разлома! Запечатай их рукой или нажатием, чтобы сорвать его заклинания.»",
        mechanic = StoryStageMechanic.SEAL_BEACONS,
        sector = SectorConfig(
            id = "story_6",
            nameRu = "Этап 6: Башня Времени",
            difficultyLabelRu = "ТЯЖЁЛАЯ",
            loreRu = "Запечатайте 3 Маяка Разлома на поле (касанием или нажатием) — каждый маяк бьёт по врагам и даёт эссенцию.",
            wavesCount = 7,
            difficultyMultiplier = 1.65f,
            recommendedPower = 8,
            rewardMultiplier = 1.60f,
            bossTitleRu = "Архитектор Разлома",
            bossArchetype = BossArchetype.CHRONO_ARCHITECT,
            storyStageNumber = 6,
            preferredTheme = ArenaTheme.VOID_SANCTUM,
            unlockRewardSummaryRu = "Награда: башня «Грозовой Шпиль»",
            stageMechanic = StoryStageMechanic.SEAL_BEACONS
        ),
        rewardCardIds = listOf("S:${SentryType.LIGHTNING_SPIRE.name}"),
        bonusShards = 46L
    ),
    StoryStage(
        stageNumber = 7,
        storyChapterRu = "Акт III • Переправа и Тени",
        storySpeakerRu = "Голос Цитадели",
        storyDialogueRu = "«Линии забиты роем Скарабеев! Запускай катящиеся Бастионные Щиты — они сносят ряды и отскакивают между линиями!»",
        mechanic = StoryStageMechanic.RUNE_BOWLING,
        sector = SectorConfig(
            id = "story_7",
            nameRu = "Этап 7: Таран Бастиона",
            difficultyLabelRu = "БОЛИНГ • СРЕД.",
            loreRu = "Мини-игра «Таран»: бесплатные катящиеся щиты и огненные сферы отскакивают от врагов по диагонали.",
            wavesCount = 7,
            difficultyMultiplier = 1.72f,
            recommendedPower = 10,
            rewardMultiplier = 1.78f,
            bossTitleRu = "Повелитель Врат",
            bossArchetype = BossArchetype.REAPER_OVERLORD,
            storyStageNumber = 7,
            preferredTheme = ArenaTheme.FROST_KEEP,
            unlockRewardSummaryRu = "Награда: «Алтарь Ярости» и «Печать Починки»",
            stageMechanic = StoryStageMechanic.RUNE_BOWLING
        ),
        rewardCardIds = listOf(
            "S:${SentryType.SUN_ALTAR.name}",
            "I:${TacticalItemType.GATE_REPAIR_SEAL.name}"
        ),
        bonusShards = 52L
    ),
    StoryStage(
        stageNumber = 8,
        storyChapterRu = "Акт III • Переправа и Тени",
        storySpeakerRu = "Голос Цитадели",
        storyDialogueRu = "«Повелитель Врат вбил в камень два Кровавых Тотема — пока они стоят, орда несётся на +22% быстрее. Сокруши их!»",
        mechanic = StoryStageMechanic.DESTROY_BLOOD_TOTEMS,
        sector = SectorConfig(
            id = "story_8",
            nameRu = "Этап 8: Трон Жнеца",
            difficultyLabelRu = "ТЯЖЁЛАЯ+",
            loreRu = "Разрушьте 2 Кровавых Тотема на арене (касанием или нажатием), чтобы остановить ярость орды.",
            wavesCount = 9,
            difficultyMultiplier = 1.98f,
            recommendedPower = 13,
            rewardMultiplier = 2.05f,
            bossTitleRu = "Повелитель Врат",
            bossArchetype = BossArchetype.REAPER_OVERLORD,
            storyStageNumber = 8,
            preferredTheme = ArenaTheme.CRIMSON_RIFT,
            unlockRewardSummaryRu = "Награда: «Монолит Бездны» и «Боевой Горн»",
            stageMechanic = StoryStageMechanic.DESTROY_BLOOD_TOTEMS
        ),
        rewardCardIds = listOf(
            "S:${SentryType.VOID_MONOLITH.name}",
            "I:${TacticalItemType.WAR_HORN.name}"
        ),
        bonusShards = 64L
    ),
    StoryStage(
        stageNumber = 9,
        storyChapterRu = "Акт III • Переправа и Тени",
        storySpeakerRu = "Наставник Варен",
        storyDialogueRu = "«Мгла Затмения накрыла восточный рубеж! Ставь Алтари Ярости и двигай Хранителя вперёд — свет рассеет тень!»",
        mechanic = StoryStageMechanic.ECLIPSE_FOG,
        sector = SectorConfig(
            id = "story_9",
            nameRu = "Этап 9: Мгла Затмения",
            difficultyLabelRu = "ТУМАН • КОШМ.",
            loreRu = "Пелена затмения скрывает правые клетки. Хранитель и Алтари Ярости прорезают обзор в тумане.",
            wavesCount = 10,
            difficultyMultiplier = 2.18f,
            recommendedPower = 15,
            rewardMultiplier = 2.28f,
            bossTitleRu = "Владыка Пепла",
            bossArchetype = BossArchetype.ASH_EMPEROR,
            storyStageNumber = 9,
            preferredTheme = ArenaTheme.VOID_SANCTUM,
            unlockRewardSummaryRu = "Награда: «Пепельная Мортира» и «Свиток Метеора»",
            stageMechanic = StoryStageMechanic.ECLIPSE_FOG
        ),
        rewardCardIds = listOf(
            "S:${SentryType.ASH_MORTAR.name}",
            "I:${TacticalItemType.METEOR_SCROLL.name}"
        ),
        bonusShards = 72L
    ),
    StoryStage(
        stageNumber = 10,
        storyChapterRu = "Акт IV • Сердце Пепельной Кузницы",
        storySpeakerRu = "Наставник Варен",
        storyDialogueRu = "«Кузница пылает, с неба сыплются метеоры и золотые искры. Удержи Врата выше 60% прочности — и Владыка дрогнет!»",
        mechanic = StoryStageMechanic.ASH_STORM_SURVIVE_GATE,
        sector = SectorConfig(
            id = "story_10",
            nameRu = "Этап 10: Кузница Пепла",
            difficultyLabelRu = "КОШМАР+",
            loreRu = "Пепельная буря осыпает поле искрами! Удержите Врата выше 60% HP ради награды стойкости.",
            wavesCount = 11,
            difficultyMultiplier = 2.38f,
            recommendedPower = 17,
            rewardMultiplier = 2.55f,
            bossTitleRu = "Владыка Пепла",
            bossArchetype = BossArchetype.ASH_EMPEROR,
            storyStageNumber = 10,
            preferredTheme = ArenaTheme.ASH_BASTION,
            unlockRewardSummaryRu = "+82 Осколка Пепла и путь в Порталы",
            stageMechanic = StoryStageMechanic.ASH_STORM_SURVIVE_GATE
        ),
        rewardCardIds = emptyList(),
        bonusShards = 82L
    ),
    StoryStage(
        stageNumber = 11,
        storyChapterRu = "Акт IV • Сердце Пепельной Кузницы",
        storySpeakerRu = "Архивариус Лира",
        storyDialogueRu = "«Пространство трещит: на поле открылись парные Порталы! Снаряды в один портал вылетают на другую линию!»",
        mechanic = StoryStageMechanic.PORTAL_COMBAT,
        sector = SectorConfig(
            id = "story_11",
            nameRu = "Этап 11: Порталы Разлома",
            difficultyLabelRu = "ПАЗЛ • ЛЕГ.",
            loreRu = "Бирюзовые и астральные порталы связывают разные линии: перенаправляйте залпы башен во фланг орды.",
            wavesCount = 12,
            difficultyMultiplier = 2.55f,
            recommendedPower = 19,
            rewardMultiplier = 2.85f,
            bossTitleRu = "Абсолют Хроно-Врат",
            bossArchetype = BossArchetype.GATE_ABSOLUTE,
            storyStageNumber = 11,
            preferredTheme = ArenaTheme.CHRONO_CRYPT,
            unlockRewardSummaryRu = "+95 Осколков Пепла",
            stageMechanic = StoryStageMechanic.PORTAL_COMBAT
        ),
        rewardCardIds = emptyList(),
        bonusShards = 95L
    ),
    StoryStage(
        stageNumber = 12,
        storyChapterRu = "Акт IV • Сердце Пепельной Кузницы",
        storySpeakerRu = "Голос Цитадели",
        storyDialogueRu = "«Абсолют Хроно-Врат у порога. Зажги три Якоря Реальности на поле битвы, чтобы расколоть его вечный щит!»",
        mechanic = StoryStageMechanic.ACTIVATE_REALITY_PYLONS,
        sector = SectorConfig(
            id = "story_12",
            nameRu = "Этап 12: Финал Абсолюта",
            difficultyLabelRu = "ЛЕГЕНДА",
            loreRu = "Активируйте 3 Якоря Реальности (касанием или нажатием), чтобы разбить щит Абсолюта Хроно-Врат!",
            wavesCount = 14,
            difficultyMultiplier = 2.80f,
            recommendedPower = 22,
            rewardMultiplier = 3.40f,
            bossTitleRu = "Абсолют Хроно-Врат",
            bossArchetype = BossArchetype.GATE_ABSOLUTE,
            storyStageNumber = 12,
            preferredTheme = ArenaTheme.VOID_SANCTUM,
            unlockRewardSummaryRu = "Титул Легенды Цитадели и +140 Осколков",
            stageMechanic = StoryStageMechanic.ACTIVATE_REALITY_PYLONS
        ),
        rewardCardIds = emptyList(),
        bonusShards = 140L
    )
)

val MINIGAME_SECTORS: List<SectorConfig> = listOf(
    SectorConfig(
        id = "mini_vasebreaker",
        nameRu = "Урны Пепла (Пазл)",
        difficultyLabelRu = "ПАЗЛ",
        loreRu = "Разбивайте 12 запечатанных урн по всей арене: внутри спрятаны бесплатные башни, сфера или враги!",
        wavesCount = 3,
        difficultyMultiplier = 1.25f,
        recommendedPower = 2,
        rewardMultiplier = 1.35f,
        bossTitleRu = "Гидра Деления",
        bossArchetype = BossArchetype.SPLITTER,
        preferredTheme = ArenaTheme.CRIMSON_RIFT,
        unlockRewardSummaryRu = "Режим-головоломка по мотивам PvZ",
        stageMechanic = StoryStageMechanic.VASEBREAKER_PUZZLE
    ),
    SectorConfig(
        id = "mini_conveyor",
        nameRu = "Рунический Конвейер",
        difficultyLabelRu = "КОНВЕЙЕР",
        loreRu = "Без эссенции! Бесплатные стражи и заклинания непрерывно подъезжают по ленте.",
        wavesCount = 6,
        difficultyMultiplier = 1.45f,
        recommendedPower = 4,
        rewardMultiplier = 1.50f,
        bossTitleRu = "Архитектор Разлома",
        bossArchetype = BossArchetype.CHRONO_ARCHITECT,
        preferredTheme = ArenaTheme.CHRONO_CRYPT,
        unlockRewardSummaryRu = "Случайные бесплатные карты с ленты",
        stageMechanic = StoryStageMechanic.CONVEYOR_BELT
    ),
    SectorConfig(
        id = "mini_bowling",
        nameRu = "Таран Бастиона",
        difficultyLabelRu = "БОЛИНГ",
        loreRu = "Катящиеся щиты и взрывные сферы рикошетят по диагонали, сметая орды скарабеев!",
        wavesCount = 6,
        difficultyMultiplier = 1.55f,
        recommendedPower = 5,
        rewardMultiplier = 1.65f,
        bossTitleRu = "Повелитель Врат",
        bossArchetype = BossArchetype.REAPER_OVERLORD,
        preferredTheme = ArenaTheme.FROST_KEEP,
        unlockRewardSummaryRu = "Рикошетящие щиты и бомбы",
        stageMechanic = StoryStageMechanic.RUNE_BOWLING
    ),
    SectorConfig(
        id = "mini_fog",
        nameRu = "Мгла Затмения",
        difficultyLabelRu = "ТУМАН",
        loreRu = "Ночная оборона в плотном тумане. Освещайте правый фланг Хранителем и Алтарями Ярости.",
        wavesCount = 8,
        difficultyMultiplier = 1.85f,
        recommendedPower = 9,
        rewardMultiplier = 1.95f,
        bossTitleRu = "Владыка Пепла",
        bossArchetype = BossArchetype.ASH_EMPEROR,
        preferredTheme = ArenaTheme.VOID_SANCTUM,
        unlockRewardSummaryRu = "Ночная битва с живым туманом",
        stageMechanic = StoryStageMechanic.ECLIPSE_FOG
    ),
    SectorConfig(
        id = "mini_portals",
        nameRu = "Порталы Разлома",
        difficultyLabelRu = "ПОРТАЛЫ",
        loreRu = "Связки бирюзовых и фиолетовых порталов перебрасывают выстрелы башен на соседние линии.",
        wavesCount = 8,
        difficultyMultiplier = 2.00f,
        recommendedPower = 11,
        rewardMultiplier = 2.15f,
        bossTitleRu = "Абсолют Хроно-Врат",
        bossArchetype = BossArchetype.GATE_ABSOLUTE,
        preferredTheme = ArenaTheme.CHRONO_CRYPT,
        unlockRewardSummaryRu = "Тактические порталы между линиями",
        stageMechanic = StoryStageMechanic.PORTAL_COMBAT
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
    val selectedMinigameId: String = MINIGAME_SECTORS.first().id,
    val storyDeckIds: List<String> = listOf("S:${SentryType.FROST_OBELISK.name}"),
    val wavesDeckIds: List<String> = DEFAULT_WAVES_DECK_IDS
)

object StoryDeckStorage {
    private fun sanitize(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun load(prefs: SharedPreferences, sessionKey: String): StoryDeckPersistenceState {
        val key = sanitize(sessionKey)
        val rawMode = prefs.getString("mode_$key", GameMode.STORY.name)
        val mode = GameMode.entries.firstOrNull { it.name == rawMode } ?: GameMode.STORY
        val completed = prefs.getInt("story_done_$key", 0).coerceIn(0, STORY_STAGES.size)
        val maxStage = (completed + 1).coerceIn(1, STORY_STAGES.size)
        val selectedStage = prefs.getInt("story_sel_$key", maxStage).coerceIn(1, maxStage)
        val savedMinigame = prefs.getString("minigame_sel_$key", MINIGAME_SECTORS.first().id)
            ?.takeIf { id -> MINIGAME_SECTORS.any { it.id == id } }
            ?: MINIGAME_SECTORS.first().id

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
            selectedMinigameId = savedMinigame,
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
            .putString("minigame_sel_$key", state.selectedMinigameId)
            .putString("deck_story_$key", DeckCodec.encodeList(state.storyDeckIds))
            .putString("deck_waves_$key", DeckCodec.encodeList(state.wavesDeckIds))
            .apply()
    }
}
