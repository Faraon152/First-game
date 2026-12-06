package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(val titleRu: String, val subtitleRu: String) {
    STORY("Сюжет", "Поэтапная кампания с открытием башен и предметов"),
    WAVES("Волны", "Весь арсенал открыт сразу • выбор сложности"),
    MINIGAMES("Мини-игры", "Пазлы и особые режимы с конвейером и урнами")
}

enum class CombatAspect(
    val titleRu: String,
    val subtitleRu: String,
    val bonusSummaryRu: String
) {
    REAPER(
        titleRu = "Жнец Врат",
        subtitleRu = "Школа Ворона и Пепла",
        bonusSummaryRu = "+30% урон клинка • Рывок ранит врагов"
    ),
    CHRONO(
        titleRu = "Хроно-Тень",
        subtitleRu = "Протокол Отдачи Времени",
        bonusSummaryRu = "+45% длительность Хроно • Крит в замедлении"
    ),
    OBELISK(
        titleRu = "Зодчий Рун",
        subtitleRu = "Мастер Бастиона",
        bonusSummaryRu = "+35 старт. эссенции • +25% мощь стражей"
    );

    companion object {
        fun fromRaw(raw: String?): CombatAspect =
            entries.firstOrNull { it.name == raw } ?: REAPER
    }
}

enum class TalentType(
    val titleRu: String,
    val subtitleRu: String,
    val maxLevel: Int = 10
) {
    BLADE("Призрачный Клинок", "Урон атак и дальность рассечения"),
    CHRONO("Хроно-Сдвиг", "Ёмкость фокуса и усиление замедления"),
    WARD("Рунические Стражи", "Сила турелей и стартовая эссенция"),
    VITALITY("Оплот Врат", "Прочность Врат и здоровье Хранителя");

    fun upgradeCost(currentLevel: Long): Long = 45L + (currentLevel * 35L)
}

enum class SentrySkin(
    val titleRu: String,
    val subtitleRu: String
) {
    RUNIC("Рунический", "Золото и бирюза"),
    INFERNAL("Пепельный", "Багровое пламя"),
    GLACIAL("Ледяной", "Кристалл мороза"),
    VOID("Астральный", "Энергия Бездны");

    companion object {
        fun fromRaw(raw: String?): SentrySkin =
            entries.firstOrNull { it.name == raw } ?: RUNIC
    }
}

enum class ArenaTheme(
    val titleRu: String,
    val subtitleRu: String
) {
    ASH_BASTION("Пепельный Мост", "Раскалённые плиты цитадели"),
    CHRONO_CRYPT("Хроно-Склеп", "Сияющие контуры застывшего времени"),
    CRIMSON_RIFT("Багровый Разлом", "Треснувший базальт у Врат"),
    FROST_KEEP("Ледяной Рубеж", "Заиндевевшие бастионы севера"),
    VOID_SANCTUM("Астральный Алтарь", "Средоточие теневых рун")
}

enum class BossArchetype(
    val titleRu: String,
    val mechanicSummaryRu: String
) {
    SPLITTER(
        titleRu = "Гидра Деления",
        mechanicSummaryRu = "При гибели делится на 2 эха, а затем на 5 фантомов по всем линиям"
    ),
    CHRONO_ARCHITECT(
        titleRu = "Архитектор Разлома",
        mechanicSummaryRu = "Смещает время, замораживает случайную башню и вызывает исказителей"
    ),
    REAPER_OVERLORD(
        titleRu = "Повелитель Врат",
        mechanicSummaryRu = "Кровавые волны на 66% и 33% HP, веерные залпы и призыв налётчиков"
    ),
    ASH_EMPEROR(
        titleRu = "Владыка Пепла",
        mechanicSummaryRu = "Обрушивает метеоры на башни и ведёт бронированный авангард"
    ),
    GATE_ABSOLUTE(
        titleRu = "Абсолют Хроно-Врат",
        mechanicSummaryRu = "Создаёт теневого двойника на 50% HP, телепортируется и бьёт залпами"
    )
}

enum class SentryType(
    val titleRu: String,
    val shortTitleRu: String,
    val essenceCost: Int,
    val roleRu: String,
    val maxHp: Float,
    val placementCooldownSec: Float
) {
    FROST_OBELISK(
        titleRu = "Обелиск Хлада",
        shortTitleRu = "Хлад",
        essenceCost = 70,
        roleRu = "Стреляет по линии ледяными зарядами и замедляет врагов",
        maxHp = 155f,
        placementCooldownSec = 3.5f
    ),
    HARVESTER(
        titleRu = "Жнец Эссенции",
        shortTitleRu = "Жнец",
        essenceCost = 50,
        roleRu = "Создаёт сферы эссенции каждые 5.6с для постройки и улучшения башен",
        maxHp = 115f,
        placementCooldownSec = 3.5f
    ),
    BASTION_WALL(
        titleRu = "Бастионный Щит",
        shortTitleRu = "Щит",
        essenceCost = 60,
        roleRu = "Сверхпрочный заслон (460 HP), сдерживает орду и возвращает урон вблизи",
        maxHp = 460f,
        placementCooldownSec = 5.0f
    ),
    EMBER_BALLISTA(
        titleRu = "Пепельная Баллиста",
        shortTitleRu = "Баллиста",
        essenceCost = 100,
        roleRu = "Пробивает всю линию насквозь мощными огненными болтами",
        maxHp = 140f,
        placementCooldownSec = 4.5f
    ),
    LIGHTNING_SPIRE(
        titleRu = "Грозовой Шпиль",
        shortTitleRu = "Молния",
        essenceCost = 110,
        roleRu = "Бьёт цепной молнией сразу по 3 врагам на соседних линиях",
        maxHp = 150f,
        placementCooldownSec = 5.0f
    ),
    VOID_MONOLITH(
        titleRu = "Монолит Бездны",
        shortTitleRu = "Монолит",
        essenceCost = 130,
        roleRu = "Бьёт импульсной волной по области вокруг себя, сбивая броню",
        maxHp = 215f,
        placementCooldownSec = 5.5f
    ),
    SUN_ALTAR(
        titleRu = "Алтарь Ярости",
        shortTitleRu = "Алтарь",
        essenceCost = 120,
        roleRu = "Ускоряет атаку (+30%) и постепенно чинит соседних стражей",
        maxHp = 180f,
        placementCooldownSec = 5.5f
    ),
    ASH_MORTAR(
        titleRu = "Пепельная Мортира",
        shortTitleRu = "Мортира",
        essenceCost = 150,
        roleRu = "Накрывает скопления врагов разрывными снарядами на любой линии",
        maxHp = 165f,
        placementCooldownSec = 6.0f
    )
}

enum class TacticalItemType(
    val titleRu: String,
    val shortTitleRu: String,
    val essenceCost: Int,
    val roleRu: String,
    val cooldownSec: Float,
    val isPassive: Boolean = false
) {
    ASH_MINE(
        titleRu = "Руническая Мина",
        shortTitleRu = "Мина",
        essenceCost = 40,
        roleRu = "Ставится на клетку. Взрывается при контакте с врагом (240 урона по области)",
        cooldownSec = 5f
    ),
    CHRONO_TRAP(
        titleRu = "Хроно-Капкан",
        shortTitleRu = "Капкан",
        essenceCost = 50,
        roleRu = "Замораживает всех врагов на выбранной линии на 4.5 секунды",
        cooldownSec = 9f
    ),
    ESSENCE_VIAL(
        titleRu = "Фляга Эссенции",
        shortTitleRu = "Фляга",
        essenceCost = 0,
        roleRu = "Пассивно: +30 стартовой эссенции и +15% к радиусу сбора сфер",
        cooldownSec = 0f,
        isPassive = true
    ),
    GATE_REPAIR_SEAL(
        titleRu = "Печать Починки",
        shortTitleRu = "Починка",
        essenceCost = 50,
        roleRu = "Восстанавливает +85 HP Вратам Цитадели и лечит всех стражей на 45%",
        cooldownSec = 11f
    ),
    WAR_HORN(
        titleRu = "Боевой Горн",
        shortTitleRu = "Горн",
        essenceCost = 60,
        roleRu = "Ускоряет стрельбу всех башен на +55% и даёт Шквал Огня на 7 секунд",
        cooldownSec = 13f
    ),
    METEOR_SCROLL(
        titleRu = "Свиток Метеора",
        shortTitleRu = "Метеор",
        essenceCost = 70,
        roleRu = "Обрушивает огненный метеор на выбранную клетку (310 урона и оглушение)",
        cooldownSec = 10f
    )
}

enum class StoryStageMechanic(
    val titleRu: String,
    val objectiveHintRu: String
) {
    NONE("Классическая оборона", ""),
    BUILD_HARVESTERS("Задача: 2 Жнеца", "Постройте 2 Жнецов Эссенции (+60 эсс. и +30 Вратам)"),
    VASEBREAKER_PUZZLE("Тайные Урны (Пазл)", "Разбивайте запечатанные урны тапом: внутри стражи, эссенция или засада!"),
    CHRONO_CRYSTALS_AND_KILLS("Хроно-Кристаллы", "Собирайте ледяные кристаллы и убейте 8 врагов в Хроно-сдвиге"),
    CONVEYOR_BELT("Рунический Конвейер", "Башни и заклинания приходят на конвейер бесплатно — успевайте ставить!"),
    SEAL_BEACONS("Маяки Разлома", "Запечатайте 3 Маяка Разлома на арене для удара Новы и +55 эсс."),
    RUNE_BOWLING("Таран Бастиона", "Запускайте катящиеся щиты по линиям — они рикошетят и сносят орду!"),
    DESTROY_BLOOD_TOTEMS("Тотемы Ярости", "Сломайте 2 Кровавых Тотема (касанием/тапом), сняв ускорение орды"),
    ECLIPSE_FOG("Мгла Затмения", "Туман скрывает правый фланг: Алтарь и Хранитель разгоняют тень!"),
    ASH_STORM_SURVIVE_GATE("Пепельная Буря", "Удержите прочность Врат выше 60% и ловите золотые искры бури"),
    PORTAL_COMBAT("Порталы Разлома", "Парные порталы переносят заряды и башни через линии разлома!"),
    ACTIVATE_REALITY_PYLONS("Якоря Реальности", "Включите 3 Якоря Реальности для прорыва барьера Абсолюта")
}

data class SectorConfig(
    val id: String,
    val nameRu: String,
    val difficultyLabelRu: String,
    val loreRu: String,
    val wavesCount: Int,
    val difficultyMultiplier: Float,
    val recommendedPower: Int,
    val rewardMultiplier: Float,
    val bossTitleRu: String,
    val bossArchetype: BossArchetype = BossArchetype.SPLITTER,
    val storyStageNumber: Int = 0,
    val preferredTheme: ArenaTheme? = null,
    val unlockRewardSummaryRu: String = "",
    val stageMechanic: StoryStageMechanic = StoryStageMechanic.NONE
)

val GAME_SECTORS = listOf(
    SectorConfig(
        id = "bastion_ash",
        nameRu = "Бастион Пепла",
        difficultyLabelRu = "ЛЁГКАЯ",
        loreRu = "Внешний двор разрушенной цитадели. Противники идут с нарастающим натиском.",
        wavesCount = 6,
        difficultyMultiplier = 1.0f,
        recommendedPower = 1,
        rewardMultiplier = 1.0f,
        bossTitleRu = "Гидра Деления",
        bossArchetype = BossArchetype.SPLITTER
    ),
    SectorConfig(
        id = "chrono_hall",
        nameRu = "Зал Хроноса",
        difficultyLabelRu = "СРЕДНЯЯ",
        loreRu = "Разлом времени со стрелками, подрывниками и жрецами исцеления.",
        wavesCount = 8,
        difficultyMultiplier = 1.38f,
        recommendedPower = 4,
        rewardMultiplier = 1.45f,
        bossTitleRu = "Архитектор Разлома",
        bossArchetype = BossArchetype.CHRONO_ARCHITECT
    ),
    SectorConfig(
        id = "reaper_abyss",
        nameRu = "Бездна Жнеца",
        difficultyLabelRu = "ТЯЖЁЛАЯ",
        loreRu = "Глубокий рубеж. Чумные носители, берсерки и Повелитель Врат штурмуют Врата.",
        wavesCount = 11,
        difficultyMultiplier = 1.82f,
        recommendedPower = 8,
        rewardMultiplier = 2.0f,
        bossTitleRu = "Повелитель Врат",
        bossArchetype = BossArchetype.REAPER_OVERLORD
    ),
    SectorConfig(
        id = "ember_citadel",
        nameRu = "Пепельный Предел",
        difficultyLabelRu = "КОШМАР",
        loreRu = "Огненное сердце крепости. Морозные ткачи, колоссы и метеоритный Владыка.",
        wavesCount = 14,
        difficultyMultiplier = 2.30f,
        recommendedPower = 14,
        rewardMultiplier = 2.7f,
        bossTitleRu = "Владыка Пепла",
        bossArchetype = BossArchetype.ASH_EMPEROR
    ),
    SectorConfig(
        id = "eternal_rift",
        nameRu = "Вечный Разлом",
        difficultyLabelRu = "ЛЕГЕНДА",
        loreRu = "Предельная реальность за Вратами. Беспрерывный натиск всех элит и Абсолюта.",
        wavesCount = 18,
        difficultyMultiplier = 2.85f,
        recommendedPower = 20,
        rewardMultiplier = 3.6f,
        bossTitleRu = "Абсолют Хроно-Врат",
        bossArchetype = BossArchetype.GATE_ABSOLUTE
    )
)

@Keep
@IgnoreExtraProperties
data class WardenProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Хранитель Врат",
    val ashShards: Long = 60L,
    val bestWave: Long = 0L,
    val bestScore: Long = 0L,
    val totalKills: Long = 0L,
    val totalRuns: Long = 0L,
    val bladeLevel: Long = 1L,
    val chronoLevel: Long = 1L,
    val wardLevel: Long = 1L,
    val vitalityLevel: Long = 1L,
    val activeAspect: String = CombatAspect.REAPER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun aspectEnum(): CombatAspect = CombatAspect.fromRaw(activeAspect)

    fun talentLevel(talent: TalentType): Long = when (talent) {
        TalentType.BLADE -> bladeLevel.coerceIn(1L, 10L)
        TalentType.CHRONO -> chronoLevel.coerceIn(1L, 10L)
        TalentType.WARD -> wardLevel.coerceIn(1L, 10L)
        TalentType.VITALITY -> vitalityLevel.coerceIn(1L, 10L)
    }

    fun powerRating(): Int = (bladeLevel + chronoLevel + wardLevel + vitalityLevel).toInt()
}

@Keep
@IgnoreExtraProperties
data class ExpeditionRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sectorName: String = "",
    val aspectUsed: String = CombatAspect.REAPER.name,
    val outcome: String = "VICTORY",
    val waveReached: Long = 1L,
    val score: Long = 0L,
    val kills: Long = 0L,
    val chronoKills: Long = 0L,
    val sentriesBuilt: Long = 0L,
    val shardsEarned: Long = 0L,
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun aspectEnum(): CombatAspect = CombatAspect.fromRaw(aspectUsed)
    fun victoryAchieved(): Boolean = outcome == "VICTORY"
}
