package com.example.data

enum class SkillBranch(
    val titleRu: String,
    val subtitleRu: String
) {
    CORE("Исток", "Основа мощи Хранителя"),
    BLADE("Клинок", "Урон, скорость и вампиризм"),
    CHRONO("Хроно", "Время, рывок и Сверхнова"),
    WARD("Стражи", "Башни, сферы и сбор эссенции"),
    BASTION("Оплот", "Живучесть Врат и награды")
}

data class SkillNodeDef(
    val id: String,
    val titleRu: String,
    val descriptionRu: String,
    val perRankBonusRu: String,
    val branch: SkillBranch,
    val maxRank: Int,
    val baseCost: Long,
    val costStep: Long,
    val parentIds: List<String>,
    val gridX: Float,
    val gridY: Float,
    val isKeystone: Boolean = false
) {
    fun costForNextRank(currentRank: Int): Long = baseCost + currentRank.toLong() * costStep
}

/**
 * 21-node branching Skill Tree radiating from the central Citadel Core into 4 specializations.
 */
val SKILL_TREE_NODES: List<SkillNodeDef> = listOf(
    // CENTER ROOT
    SkillNodeDef(
        id = "core_awakening",
        titleRu = "Сердце Хранителя",
        descriptionRu = "Пробуждает древнюю руну Врат. Открывает доступ ко всем четырём ветвям древа.",
        perRankBonusRu = "+8% общего урона и +10 стартовой эссенции за ранг",
        branch = SkillBranch.CORE,
        maxRank = 3,
        baseCost = 25L,
        costStep = 20L,
        parentIds = emptyList(),
        gridX = 0.50f,
        gridY = 0.50f,
        isKeystone = true
    ),

    // BRANCH 1: BLADE (Top-Left)
    SkillNodeDef(
        id = "blade_edge",
        titleRu = "Острота Пепла",
        descriptionRu = "Закаляет призрачный клинок и рунические залпы Хранителя.",
        perRankBonusRu = "+12% урона атак Хранителя за ранг",
        branch = SkillBranch.BLADE,
        maxRank = 5,
        baseCost = 35L,
        costStep = 25L,
        parentIds = listOf("core_awakening"),
        gridX = 0.36f,
        gridY = 0.37f
    ),
    SkillNodeDef(
        id = "blade_reach",
        titleRu = "Размах Тени",
        descriptionRu = "Увеличивает дугу рассечения и скорость полёта спектральных снарядов.",
        perRankBonusRu = "+10% радиус удара и +8% скорость снарядов за ранг",
        branch = SkillBranch.BLADE,
        maxRank = 3,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("blade_edge"),
        gridX = 0.21f,
        gridY = 0.37f
    ),
    SkillNodeDef(
        id = "blade_crit",
        titleRu = "Искры Казни",
        descriptionRu = "Критические удары пробивают броню врагов с сокрушительной силой.",
        perRankBonusRu = "+8% шанс критического удара (x1.75) за ранг",
        branch = SkillBranch.BLADE,
        maxRank = 4,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("blade_edge"),
        gridX = 0.36f,
        gridY = 0.22f
    ),
    SkillNodeDef(
        id = "blade_haste",
        titleRu = "Вихрь Клинков",
        descriptionRu = "Ускоряет серию ударов Хранителя в автоматическом и ручном режимах.",
        perRankBonusRu = "+8% скорость атаки Хранителя за ранг",
        branch = SkillBranch.BLADE,
        maxRank = 4,
        baseCost = 65L,
        costStep = 35L,
        parentIds = listOf("blade_reach", "blade_crit"),
        gridX = 0.21f,
        gridY = 0.22f
    ),
    SkillNodeDef(
        id = "blade_keystone",
        titleRu = "Кровавый Жнец",
        descriptionRu = "Ключевой талант: сокрушительные взрывы и похищение жизни в бою.",
        perRankBonusRu = "+15% урон Сверхновой и +2 HP за убийство вблизи",
        branch = SkillBranch.BLADE,
        maxRank = 3,
        baseCost = 100L,
        costStep = 55L,
        parentIds = listOf("blade_haste"),
        gridX = 0.09f,
        gridY = 0.11f,
        isKeystone = true
    ),

    // BRANCH 2: CHRONO (Top-Right)
    SkillNodeDef(
        id = "chrono_pool",
        titleRu = "Сосуд Времени",
        descriptionRu = "Расширяет резервуар Хроно-энергии и ускоряет её восполнение.",
        perRankBonusRu = "+15 макс. Хроно и +12% регенерации за ранг",
        branch = SkillBranch.CHRONO,
        maxRank = 5,
        baseCost = 35L,
        costStep = 25L,
        parentIds = listOf("core_awakening"),
        gridX = 0.64f,
        gridY = 0.37f
    ),
    SkillNodeDef(
        id = "chrono_slow",
        titleRu = "Застывший Миг",
        descriptionRu = "Уменьшает расход энергии во время действия Хроно-сдвига.",
        perRankBonusRu = "-11% затраты Хроно-энергии в секунду за ранг",
        branch = SkillBranch.CHRONO,
        maxRank = 3,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("chrono_pool"),
        gridX = 0.64f,
        gridY = 0.22f
    ),
    SkillNodeDef(
        id = "chrono_dash",
        titleRu = "Ртутный Шаг",
        descriptionRu = "Сокращает перезарядку и увеличивает скорость Рывка.",
        perRankBonusRu = "-10% откат Рывка и +10% скорость рывка за ранг",
        branch = SkillBranch.CHRONO,
        maxRank = 4,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("chrono_pool"),
        gridX = 0.79f,
        gridY = 0.37f
    ),
    SkillNodeDef(
        id = "chrono_nova",
        titleRu = "Пульсар Душ",
        descriptionRu = "Ускоряет накопление заряда Сверхновой и расширяет её волну.",
        perRankBonusRu = "+18% скорость заряда и +8% радиус Сверхновой",
        branch = SkillBranch.CHRONO,
        maxRank = 4,
        baseCost = 65L,
        costStep = 35L,
        parentIds = listOf("chrono_slow", "chrono_dash"),
        gridX = 0.79f,
        gridY = 0.22f
    ),
    SkillNodeDef(
        id = "chrono_keystone",
        titleRu = "Властелин Секунд",
        descriptionRu = "Ключевой талант: Рывок и Хроно-сдвиг испускают леденящую волну.",
        perRankBonusRu = "Замедление врагов рядом на 1.5с + доп. 20 урона за ранг",
        branch = SkillBranch.CHRONO,
        maxRank = 3,
        baseCost = 100L,
        costStep = 55L,
        parentIds = listOf("chrono_nova"),
        gridX = 0.91f,
        gridY = 0.11f,
        isKeystone = true
    ),

    // BRANCH 3: WARD / SENTRIES & MAGNET (Bottom-Right)
    SkillNodeDef(
        id = "ward_blueprint",
        titleRu = "Рунный Чертёж",
        descriptionRu = "Укрепляет конструкцию всех башен и повышает их боевую мощь.",
        perRankBonusRu = "+12% урон и +12% прочность стражей за ранг",
        branch = SkillBranch.WARD,
        maxRank = 5,
        baseCost = 35L,
        costStep = 25L,
        parentIds = listOf("core_awakening"),
        gridX = 0.64f,
        gridY = 0.63f
    ),
    SkillNodeDef(
        id = "ward_start",
        titleRu = "Запас Эссенции",
        descriptionRu = "Даёт дополнительную эссенцию в самом начале каждой экспедиции.",
        perRankBonusRu = "+18 стартовой эссенции за ранг",
        branch = SkillBranch.WARD,
        maxRank = 4,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("ward_blueprint"),
        gridX = 0.79f,
        gridY = 0.63f
    ),
    SkillNodeDef(
        id = "ward_magnet",
        titleRu = "Магнит Душ",
        descriptionRu = "Многократно расширяет радиус притяжения и сбора сфер денег и усилений.",
        perRankBonusRu = "+22% радиус сбора сфер и +18% скорость притяжения",
        branch = SkillBranch.WARD,
        maxRank = 4,
        baseCost = 40L,
        costStep = 25L,
        parentIds = listOf("ward_blueprint"),
        gridX = 0.64f,
        gridY = 0.78f
    ),
    SkillNodeDef(
        id = "ward_harvester",
        titleRu = "Алхимия Жнецов",
        descriptionRu = "Увеличивает добычу сфер от Жнецов Эссенции и ускоряет их цикл.",
        perRankBonusRu = "+16% ценности сфер Жнеца и -8% откат за ранг",
        branch = SkillBranch.WARD,
        maxRank = 3,
        baseCost = 65L,
        costStep = 35L,
        parentIds = listOf("ward_start", "ward_magnet"),
        gridX = 0.79f,
        gridY = 0.78f
    ),
    SkillNodeDef(
        id = "ward_keystone",
        titleRu = "Огненный Бастион",
        descriptionRu = "Ключевой талант: удешевляет улучшения башен и ускоряет их стрельбу.",
        perRankBonusRu = "-10% стоимость апгрейда башен и +12% темп стрельбы",
        branch = SkillBranch.WARD,
        maxRank = 3,
        baseCost = 100L,
        costStep = 55L,
        parentIds = listOf("ward_harvester"),
        gridX = 0.91f,
        gridY = 0.89f,
        isKeystone = true
    ),

    // BRANCH 4: BASTION / VITALITY & SHARDS (Bottom-Left)
    SkillNodeDef(
        id = "vit_gate",
        titleRu = "Адамант Врат",
        descriptionRu = "Усиливает броню Врат Цитадели и жизненную силу Хранителя.",
        perRankBonusRu = "+45 прочности Врат и +20 макс. HP Хранителя",
        branch = SkillBranch.BASTION,
        maxRank = 5,
        baseCost = 35L,
        costStep = 25L,
        parentIds = listOf("core_awakening"),
        gridX = 0.36f,
        gridY = 0.63f
    ),
    SkillNodeDef(
        id = "vit_armor",
        titleRu = "Каменная Кожа",
        descriptionRu = "Снижает любой входящий урон по Вратам и Хранителю.",
        perRankBonusRu = "-6% входящего урона за ранг",
        branch = SkillBranch.BASTION,
        maxRank = 4,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("vit_gate"),
        gridX = 0.36f,
        gridY = 0.78f
    ),
    SkillNodeDef(
        id = "vit_respawn",
        titleRu = "Зов Возрождения",
        descriptionRu = "Ускоряет возвращение Хранителя в строй после падения.",
        perRankBonusRu = "-1.5с времени возрождения (до 10.5с) за ранг",
        branch = SkillBranch.BASTION,
        maxRank = 3,
        baseCost = 45L,
        costStep = 30L,
        parentIds = listOf("vit_gate"),
        gridX = 0.21f,
        gridY = 0.63f
    ),
    SkillNodeDef(
        id = "vit_greed",
        titleRu = "Искатель Пепла",
        descriptionRu = "Повышает добычу Осколков Пепла после боя и шанс выпадения рун-усилений.",
        perRankBonusRu = "+8% награда осколками и +8% шанс бонусов в бою",
        branch = SkillBranch.BASTION,
        maxRank = 4,
        baseCost = 65L,
        costStep = 35L,
        parentIds = listOf("vit_armor", "vit_respawn"),
        gridX = 0.21f,
        gridY = 0.78f
    ),
    SkillNodeDef(
        id = "vit_keystone",
        titleRu = "Несокрушимый Страж",
        descriptionRu = "Ключевой талант: постоянное восстановление Врат и Хранителя в бою.",
        perRankBonusRu = "+1.5 HP/с регенерация Врат и Хранителя за ранг",
        branch = SkillBranch.BASTION,
        maxRank = 3,
        baseCost = 100L,
        costStep = 55L,
        parentIds = listOf("vit_greed"),
        gridX = 0.09f,
        gridY = 0.89f,
        isKeystone = true
    )
)

object SkillTreeCodec {
    private val nodeMap: Map<String, SkillNodeDef> = SKILL_TREE_NODES.associateBy { it.id }

    fun nodeById(id: String): SkillNodeDef? = nodeMap[id]

    fun decode(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<String, Int>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val def = nodeMap[parts[0].trim()]
                val rank = parts[1].trim().toIntOrNull()
                if (def != null && rank != null && rank > 0) {
                    result[def.id] = rank.coerceIn(0, def.maxRank)
                }
            }
        }
        return result
    }

    fun encode(ranks: Map<String, Int>): String =
        ranks.entries
            .filter { (id, rank) -> nodeMap.containsKey(id) && rank > 0 }
            .sortedBy { it.key }
            .joinToString(";") { "${it.key}=${it.value}" }

    fun isNodeUnlocked(node: SkillNodeDef, ranks: Map<String, Int>): Boolean {
        if (node.parentIds.isEmpty()) return true
        return node.parentIds.any { parentId -> (ranks[parentId] ?: 0) >= 1 }
    }

    fun totalInvestedRanks(ranks: Map<String, Int>): Int =
        ranks.entries.sumOf { (id, r) ->
            val def = nodeMap[id]
            if (def != null) r.coerceIn(0, def.maxRank) else 0
        }

    fun totalMaxRanks(): Int = SKILL_TREE_NODES.sumOf { it.maxRank }
}

object SkillTreeStorage {
    private const val PREF_PREFIX = "skill_tree_"

    private fun keyFor(sessionKey: String): String =
        "$PREF_PREFIX${sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }}"

    fun load(prefs: android.content.SharedPreferences, sessionKey: String): Map<String, Int> =
        SkillTreeCodec.decode(prefs.getString(keyFor(sessionKey), null))

    fun save(prefs: android.content.SharedPreferences, sessionKey: String, ranks: Map<String, Int>) {
        prefs.edit().putString(keyFor(sessionKey), SkillTreeCodec.encode(ranks)).apply()
    }
}

