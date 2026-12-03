package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Entity(tableName = "local_profile")
data class LocalProfileEntity(
    @PrimaryKey val uid: String = LOCAL_WARDEN_ID,
    val displayName: String = "Хранитель Врат",
    val ashShards: Long = 90L,
    val bestWave: Long = 0L,
    val bestScore: Long = 0L,
    val totalKills: Long = 0L,
    val totalRuns: Long = 0L,
    val bladeLevel: Long = 1L,
    val chronoLevel: Long = 1L,
    val wardLevel: Long = 1L,
    val vitalityLevel: Long = 1L,
    val activeAspect: String = CombatAspect.REAPER.name,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): WardenProfile = WardenProfile(
        id = uid,
        userId = uid,
        displayName = displayName,
        ashShards = ashShards,
        bestWave = bestWave,
        bestScore = bestScore,
        totalKills = totalKills,
        totalRuns = totalRuns,
        bladeLevel = bladeLevel,
        chronoLevel = chronoLevel,
        wardLevel = wardLevel,
        vitalityLevel = vitalityLevel,
        activeAspect = activeAspect,
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )

    companion object {
        const val LOCAL_WARDEN_ID = "local_warden"
    }
}

@Entity(tableName = "local_runs")
data class LocalRunEntity(
    @PrimaryKey val id: String,
    val sectorName: String,
    val aspectUsed: String,
    val outcome: String,
    val waveReached: Long,
    val score: Long,
    val kills: Long,
    val chronoKills: Long,
    val sentriesBuilt: Long,
    val shardsEarned: Long,
    val durationSec: Long,
    val createdAtMillis: Long
) {
    fun toDomain(): ExpeditionRun = ExpeditionRun(
        id = id,
        userId = LocalProfileEntity.LOCAL_WARDEN_ID,
        sectorName = sectorName,
        aspectUsed = aspectUsed,
        outcome = outcome,
        waveReached = waveReached,
        score = score,
        kills = kills,
        chronoKills = chronoKills,
        sentriesBuilt = sentriesBuilt,
        shardsEarned = shardsEarned,
        durationSec = durationSec,
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(createdAtMillis))
    )
}

@Dao
interface LocalGameDao {
    @Query("SELECT * FROM local_profile WHERE uid = :uid LIMIT 1")
    fun observeProfile(uid: String = LocalProfileEntity.LOCAL_WARDEN_ID): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profile WHERE uid = :uid LIMIT 1")
    suspend fun getProfileOnce(uid: String = LocalProfileEntity.LOCAL_WARDEN_ID): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalProfileEntity)

    @Query("SELECT * FROM local_runs ORDER BY createdAtMillis DESC LIMIT 30")
    fun observeRuns(): Flow<List<LocalRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: LocalRunEntity)

    @Query("DELETE FROM local_runs WHERE id = :runId")
    suspend fun deleteRunById(runId: String)

    @Transaction
    suspend fun insertRunAndUpdateProfile(run: LocalRunEntity, updatedProfile: LocalProfileEntity) {
        insertRun(run)
        upsertProfile(updatedProfile)
    }
}

@Database(
    entities = [LocalProfileEntity::class, LocalRunEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WardenRoomDatabase : RoomDatabase() {
    abstract fun gameDao(): LocalGameDao

    companion object {
        @Volatile
        private var INSTANCE: WardenRoomDatabase? = null

        fun getInstance(context: Context): WardenRoomDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WardenRoomDatabase::class.java,
                    "vrata_pepla_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
