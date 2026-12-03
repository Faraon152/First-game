package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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

enum class SentryType(
    val titleRu: String,
    val shortTitleRu: String,
    val essenceCost: Int,
    val roleRu: String,
    val maxHp: Float
) {
    HARVESTER(
        titleRu = "Жнец Эссенции",
        shortTitleRu = "Жнец",
        essenceCost = 45,
        roleRu = "Генерирует сферы эссенции каждые 6 сек",
        maxHp = 110f
    ),
    FROST_OBELISK(
        titleRu = "Обелиск Хлада",
        shortTitleRu = "Хлад",
        essenceCost = 65,
        roleRu = "Замедляет и ранит врагов на линии",
        maxHp = 150f
    ),
    EMBER_BALLISTA(
        titleRu = "Пепельная Баллиста",
        shortTitleRu = "Баллиста",
        essenceCost = 85,
        roleRu = "Пронзает линию огненными болтами",
        maxHp = 135f
    ),
    VOID_MONOLITH(
        titleRu = "Монолит Бездны",
        shortTitleRu = "Монолит",
        essenceCost = 120,
        roleRu = "Мощная импульсная волна по области",
        maxHp = 210f
    )
}

data class SectorConfig(
    val id: String,
    val nameRu: String,
    val loreRu: String,
    val wavesCount: Int,
    val difficultyMultiplier: Float,
    val recommendedPower: Int,
    val rewardMultiplier: Float
)

val GAME_SECTORS = listOf(
    SectorConfig(
        id = "bastion_ash",
        nameRu = "Бастион Пепла",
        loreRu = "Внешний двор разрушенной цитадели. Идеально для калибровки клинка и рун.",
        wavesCount = 5,
        difficultyMultiplier = 1.0f,
        recommendedPower = 1,
        rewardMultiplier = 1.0f
    ),
    SectorConfig(
        id = "chrono_hall",
        nameRu = "Зал Хроноса",
        loreRu = "Разлом времени, где элитные стрелки открывают огонь сквозь туман.",
        wavesCount = 7,
        difficultyMultiplier = 1.35f,
        recommendedPower = 4,
        rewardMultiplier = 1.45f
    ),
    SectorConfig(
        id = "reaper_abyss",
        nameRu = "Бездна Жнеца",
        loreRu = "Глубокий рубеж. Бронированные колоссы и Повелитель Врат идут на штурм.",
        wavesCount = 10,
        difficultyMultiplier = 1.75f,
        recommendedPower = 8,
        rewardMultiplier = 2.0f
    )
)

@Keep
@IgnoreExtraProperties
data class WardenProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Хранитель Врат",
    val ashShards: Long = 80L,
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
