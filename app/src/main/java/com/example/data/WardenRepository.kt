package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WardenRepository(
    private val db: FirebaseFirestore,
    private val currentUserId: String,
    private val auth: FirebaseAuth = Firebase.auth
) : GameProgressRepository {

    override val isCloudBacked: Boolean = true

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется авторизация через Google.")
        check(uid == currentUserId) { "Идентификатор пользователя не совпадает." }
        return uid
    }

    override fun observeProfile(): Flow<WardenProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        WardenProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeRuns(): Flow<List<ExpeditionRun>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ExpeditionRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureProfile(defaultDisplayName: String): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "Хранитель Врат" }.take(40)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "ashShards" to 60L,
                    "bestWave" to 0L,
                    "bestScore" to 0L,
                    "totalKills" to 0L,
                    "totalRuns" to 0L,
                    "bladeLevel" to 1L,
                    "chronoLevel" to 1L,
                    "wardLevel" to 1L,
                    "vitalityLevel" to 1L,
                    "activeAspect" to CombatAspect.REAPER.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun upgradeTalent(
        talent: TalentType,
        currentProfile: WardenProfile
    ): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            val currentLvl = currentProfile.talentLevel(talent)
            require(currentLvl < talent.maxLevel) { "Талант уже максимального уровня." }
            val cost = talent.upgradeCost(currentLvl)
            require(currentProfile.ashShards >= cost) { "Недостаточно осколков пепла." }
            val nextLevel = (currentLvl + 1L).coerceIn(1L, 10L)
            val newShards = (currentProfile.ashShards - cost).coerceAtLeast(0L)
            val fieldKey = when (talent) {
                TalentType.BLADE -> "bladeLevel"
                TalentType.CHRONO -> "chronoLevel"
                TalentType.WARD -> "wardLevel"
                TalentType.VITALITY -> "vitalityLevel"
            }
            db.collection("users").document(uid).update(
                mapOf(
                    fieldKey to nextLevel,
                    "ashShards" to newShards,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun spendShards(amount: Long, currentProfile: WardenProfile): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            require(amount > 0L) { "Некорректная стоимость." }
            require(currentProfile.ashShards >= amount) { "Недостаточно осколков пепла." }
            val newShards = (currentProfile.ashShards - amount).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "ashShards" to newShards,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setAspect(aspect: CombatAspect): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "activeAspect" to aspect.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDisplayName(newName: String): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            val cleaned = newName.trim()
            require(cleaned.isNotEmpty() && cleaned.length <= 40) {
                "Имя должно быть от 1 до 40 символов."
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
    ): Result<Unit> {
        val runId = "run_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val runPath = "users/$currentUserId/runs/$runId"
        return try {
            val uid = requireUserId()
            val safeSector = sectorName.trim().ifBlank { "Бастион Пепла" }.take(60)
            val safeOutcome = if (victory) "VICTORY" else "DEFEAT"
            val safeWave = waveReached.coerceIn(1, 9999).toLong()
            val safeScore = score.coerceIn(0, 100_000_000).toLong()
            val safeKills = kills.coerceIn(0, 1_000_000).toLong()
            val safeChronoKills = chronoKills.coerceIn(0, 1_000_000).toLong()
            val safeSentries = sentriesBuilt.coerceIn(0, 10_000).toLong()
            val safeShards = shardsEarned.coerceIn(0, 10_000_000).toLong()
            val safeDuration = durationSec.coerceIn(0, 86_400).toLong()

            val batch = db.batch()
            val runRef = db.collection("users").document(uid).collection("runs").document(runId)
            val profileRef = db.collection("users").document(uid)

            val runPayload = mapOf(
                "userId" to uid,
                "sectorName" to safeSector,
                "aspectUsed" to aspectUsed.name,
                "outcome" to safeOutcome,
                "waveReached" to safeWave,
                "score" to safeScore,
                "kills" to safeKills,
                "chronoKills" to safeChronoKills,
                "sentriesBuilt" to safeSentries,
                "shardsEarned" to safeShards,
                "durationSec" to safeDuration,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(runRef, runPayload)

            val updatedShards = (currentProfile.ashShards + safeShards).coerceAtMost(100_000_000L)
            val updatedBestWave = maxOf(currentProfile.bestWave, safeWave).coerceAtMost(9999L)
            val updatedBestScore = maxOf(currentProfile.bestScore, safeScore).coerceAtMost(100_000_000L)
            val updatedKills = (currentProfile.totalKills + safeKills).coerceAtMost(100_000_000L)
            val updatedRuns = (currentProfile.totalRuns + 1L).coerceAtMost(1_000_000L)

            batch.update(
                profileRef,
                mapOf(
                    "ashShards" to updatedShards,
                    "bestWave" to updatedBestWave,
                    "bestScore" to updatedBestScore,
                    "totalKills" to updatedKills,
                    "totalRuns" to updatedRuns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, runPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteRun(runId: String): Result<Unit> {
        val path = "users/$currentUserId/runs/$runId"
        return try {
            val uid = requireUserId()
            require(runId.isNotBlank())
            db.collection("users").document(uid).collection("runs").document(runId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
