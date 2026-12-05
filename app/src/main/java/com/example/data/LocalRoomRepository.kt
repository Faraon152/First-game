package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalRoomRepository(
    private val dao: LocalGameDao
) : GameProgressRepository {

    override val isCloudBacked: Boolean = false

    override fun observeProfile(): Flow<WardenProfile?> =
        dao.observeProfile().map { it?.toDomain() }

    override fun observeRuns(): Flow<List<ExpeditionRun>> =
        dao.observeRuns().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureProfile(defaultDisplayName: String): Result<Unit> =
        try {
            val existing = dao.getProfileOnce()
            if (existing == null) {
                val now = System.currentTimeMillis()
                dao.upsertProfile(
                    LocalProfileEntity(
                        uid = LocalProfileEntity.LOCAL_WARDEN_ID,
                        displayName = defaultDisplayName.trim().ifBlank { "Хранитель Врат" }.take(40),
                        ashShards = 60L,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun upgradeTalent(
        talent: TalentType,
        currentProfile: WardenProfile
    ): Result<Unit> =
        try {
            val currentLvl = currentProfile.talentLevel(talent)
            require(currentLvl < talent.maxLevel) { "Талант уже максимального уровня." }
            val cost = talent.upgradeCost(currentLvl)
            require(currentProfile.ashShards >= cost) { "Недостаточно осколков пепла." }
            val entity = dao.getProfileOnce() ?: LocalProfileEntity()
            val nextLevel = (currentLvl + 1L).coerceIn(1L, 10L)
            val newShards = (currentProfile.ashShards - cost).coerceAtLeast(0L)
            val updated = when (talent) {
                TalentType.BLADE -> entity.copy(bladeLevel = nextLevel, ashShards = newShards, updatedAtMillis = System.currentTimeMillis())
                TalentType.CHRONO -> entity.copy(chronoLevel = nextLevel, ashShards = newShards, updatedAtMillis = System.currentTimeMillis())
                TalentType.WARD -> entity.copy(wardLevel = nextLevel, ashShards = newShards, updatedAtMillis = System.currentTimeMillis())
                TalentType.VITALITY -> entity.copy(vitalityLevel = nextLevel, ashShards = newShards, updatedAtMillis = System.currentTimeMillis())
            }
            dao.upsertProfile(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun spendShards(amount: Long, currentProfile: WardenProfile): Result<Unit> =
        try {
            require(amount > 0L) { "Некорректная стоимость." }
            require(currentProfile.ashShards >= amount) { "Недостаточно осколков пепла." }
            val entity = dao.getProfileOnce() ?: LocalProfileEntity()
            val newShards = (entity.ashShards - amount).coerceAtLeast(0L)
            dao.upsertProfile(
                entity.copy(
                    ashShards = newShards,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun setAspect(aspect: CombatAspect): Result<Unit> =
        try {
            val entity = dao.getProfileOnce() ?: LocalProfileEntity()
            dao.upsertProfile(
                entity.copy(
                    activeAspect = aspect.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun updateDisplayName(newName: String): Result<Unit> =
        try {
            val cleaned = newName.trim()
            require(cleaned.isNotEmpty() && cleaned.length <= 40) {
                "Имя должно быть от 1 до 40 символов."
            }
            val entity = dao.getProfileOnce() ?: LocalProfileEntity()
            dao.upsertProfile(
                entity.copy(
                    displayName = cleaned,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun recordExpeditionResult(
        currentProfile: WardenProfile,
        sectorName: String,
        aspectUsed: CombatAspect,
        victory: Boolean,
        waveReached: Int,
        score: Int,
        kills: Int,
        chronoKills: Int,
        sentriesBuilt: Int,
        shardsEarned: Int,
        durationSec: Int
    ): Result<Unit> =
        try {
            val now = System.currentTimeMillis()
            val runId = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val safeSector = sectorName.trim().ifBlank { "Бастион Пепла" }.take(60)
            val safeOutcome = if (victory) "VICTORY" else "DEFEAT"
            val safeWave = waveReached.coerceIn(1, 9999).toLong()
            val safeScore = score.coerceIn(0, 100_000_000).toLong()
            val safeKills = kills.coerceIn(0, 1_000_000).toLong()
            val safeChronoKills = chronoKills.coerceIn(0, 1_000_000).toLong()
            val safeSentries = sentriesBuilt.coerceIn(0, 10_000).toLong()
            val safeShards = shardsEarned.coerceIn(0, 10_000_000).toLong()
            val safeDuration = durationSec.coerceIn(0, 86_400).toLong()

            val runEntity = LocalRunEntity(
                id = runId,
                sectorName = safeSector,
                aspectUsed = aspectUsed.name,
                outcome = safeOutcome,
                waveReached = safeWave,
                score = safeScore,
                kills = safeKills,
                chronoKills = safeChronoKills,
                sentriesBuilt = safeSentries,
                shardsEarned = safeShards,
                durationSec = safeDuration,
                createdAtMillis = now
            )

            val existing = dao.getProfileOnce() ?: LocalProfileEntity()
            val updatedProfile = existing.copy(
                ashShards = (existing.ashShards + safeShards).coerceAtMost(100_000_000L),
                bestWave = maxOf(existing.bestWave, safeWave).coerceAtMost(9999L),
                bestScore = maxOf(existing.bestScore, safeScore).coerceAtMost(100_000_000L),
                totalKills = (existing.totalKills + safeKills).coerceAtMost(100_000_000L),
                totalRuns = (existing.totalRuns + 1L).coerceAtMost(1_000_000L),
                updatedAtMillis = now
            )

            dao.insertRunAndUpdateProfile(runEntity, updatedProfile)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun deleteRun(runId: String): Result<Unit> =
        try {
            dao.deleteRunById(runId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
