package com.example.data

import kotlinx.coroutines.flow.Flow

interface GameProgressRepository {
    val isCloudBacked: Boolean
    fun observeProfile(): Flow<WardenProfile?>
    fun observeRuns(): Flow<List<ExpeditionRun>>
    suspend fun ensureProfile(defaultDisplayName: String): Result<Unit>
    suspend fun upgradeTalent(talent: TalentType, currentProfile: WardenProfile): Result<Unit>
    suspend fun spendShards(amount: Long, currentProfile: WardenProfile): Result<Unit>
    suspend fun setAspect(aspect: CombatAspect): Result<Unit>
    suspend fun updateDisplayName(newName: String): Result<Unit>
    suspend fun recordExpeditionResult(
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
    ): Result<Unit>
    suspend fun deleteRun(runId: String): Result<Unit>
}
