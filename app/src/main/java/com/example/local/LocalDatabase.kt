package com.example.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface GeofenceDao {
    @Query("SELECT * FROM geofence_zones WHERE userId = :userId ORDER BY id DESC")
    fun observeZones(userId: String): Flow<List<GeofenceZoneEntity>>

    @Query("SELECT * FROM location_events WHERE userId = :userId ORDER BY enteredAtMillis DESC LIMIT 30")
    fun observeLocationEvents(userId: String): Flow<List<LocationEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZone(zone: GeofenceZoneEntity): Long

    @Query("UPDATE geofence_zones SET enabled = :enabled WHERE id = :id AND userId = :userId")
    suspend fun setZoneEnabled(id: Long, userId: String, enabled: Boolean)

    @Query("UPDATE geofence_zones SET triggerCount = triggerCount + 1, lastTriggeredMillis = :timestamp WHERE id = :id AND userId = :userId")
    suspend fun markZoneTriggered(id: Long, userId: String, timestamp: Long)

    @Query("DELETE FROM geofence_zones WHERE id = :id AND userId = :userId")
    suspend fun deleteZone(id: Long, userId: String)

    @Insert
    suspend fun insertLocationEvent(event: LocationEventEntity)

    @Query("DELETE FROM geofence_zones WHERE userId = :userId")
    suspend fun deleteAllZones(userId: String)

    @Query("DELETE FROM location_events WHERE userId = :userId")
    suspend fun deleteAllEvents(userId: String)

    @Query("UPDATE geofence_zones SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateZones(fromUserId: String, toUserId: String)

    @Query("UPDATE location_events SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateEvents(fromUserId: String, toUserId: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM journal_entries WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeJournal(userId: String): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournal(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id AND userId = :userId")
    suspend fun deleteJournal(id: Long, userId: String)

    @Query("SELECT * FROM future_letters WHERE userId = :userId ORDER BY unlockAtMillis ASC")
    fun observeLetters(userId: String): Flow<List<FutureLetterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLetter(letter: FutureLetterEntity)

    @Query("UPDATE future_letters SET opened = 1 WHERE id = :id AND userId = :userId")
    suspend fun markLetterOpened(id: Long, userId: String)

    @Query("SELECT * FROM personal_photos WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observePhotos(userId: String): Flow<List<PersonalPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PersonalPhotoEntity)

    @Query("DELETE FROM personal_photos WHERE id = :id AND userId = :userId")
    suspend fun deletePhoto(id: Long, userId: String)

    @Query("DELETE FROM journal_entries WHERE userId = :userId")
    suspend fun deleteAllJournal(userId: String)

    @Query("DELETE FROM future_letters WHERE userId = :userId")
    suspend fun deleteAllLetters(userId: String)

    @Query("DELETE FROM personal_photos WHERE userId = :userId")
    suspend fun deleteAllPhotos(userId: String)

    @Query("UPDATE journal_entries SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateJournal(fromUserId: String, toUserId: String)

    @Query("UPDATE future_letters SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateLetters(fromUserId: String, toUserId: String)

    @Query("UPDATE personal_photos SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migratePhotos(fromUserId: String, toUserId: String)
}

@Dao
interface WellnessLocalDao {
    @Query("SELECT * FROM biometric_snapshots WHERE userId = :userId ORDER BY recordedAtMillis DESC LIMIT 30")
    fun observeBiometrics(userId: String): Flow<List<BiometricSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBiometric(snapshot: BiometricSnapshotEntity)

    @Query("SELECT * FROM craving_logs WHERE userId = :userId ORDER BY recordedAtMillis DESC LIMIT 100")
    fun observeCravings(userId: String): Flow<List<CravingLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCraving(log: CravingLogEntity)

    @Query("DELETE FROM biometric_snapshots WHERE userId = :userId")
    suspend fun deleteAllBiometrics(userId: String)

    @Query("DELETE FROM craving_logs WHERE userId = :userId")
    suspend fun deleteAllCravings(userId: String)

    @Query("UPDATE biometric_snapshots SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateBiometrics(fromUserId: String, toUserId: String)

    @Query("UPDATE craving_logs SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateCravings(fromUserId: String, toUserId: String)

    @Query("SELECT * FROM consumption_logs WHERE userId = :userId ORDER BY recordedAtMillis DESC LIMIT 200")
    fun observeConsumptions(userId: String): Flow<List<ConsumptionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsumption(log: ConsumptionLogEntity)

    @Query("DELETE FROM consumption_logs WHERE id = :id AND userId = :userId")
    suspend fun deleteConsumption(id: Long, userId: String)

    @Query("DELETE FROM consumption_logs WHERE userId = :userId")
    suspend fun deleteAllConsumptions(userId: String)

    @Query("UPDATE consumption_logs SET userId = :toUserId WHERE userId = :fromUserId")
    suspend fun migrateConsumptions(fromUserId: String, toUserId: String)
}

@Database(
    entities = [
        GeofenceZoneEntity::class,
        LocationEventEntity::class,
        JournalEntryEntity::class,
        FutureLetterEntity::class,
        PersonalPhotoEntity::class,
        BiometricSnapshotEntity::class,
        CravingLogEntity::class,
        ConsumptionLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class LocalDatabase : RoomDatabase() {
    abstract fun geofenceDao(): GeofenceDao
    abstract fun vaultDao(): VaultDao
    abstract fun wellnessLocalDao(): WellnessLocalDao

    suspend fun migrateGuestDataToUser(fromUserId: String, toUserId: String) {
        if (fromUserId == toUserId) return
        geofenceDao().migrateZones(fromUserId, toUserId)
        geofenceDao().migrateEvents(fromUserId, toUserId)
        vaultDao().migrateJournal(fromUserId, toUserId)
        vaultDao().migrateLetters(fromUserId, toUserId)
        vaultDao().migratePhotos(fromUserId, toUserId)
        wellnessLocalDao().migrateBiometrics(fromUserId, toUserId)
        wellnessLocalDao().migrateCravings(fromUserId, toUserId)
        wellnessLocalDao().migrateConsumptions(fromUserId, toUserId)
    }

    suspend fun wipeAllUserData(userId: String) {
        geofenceDao().deleteAllZones(userId)
        geofenceDao().deleteAllEvents(userId)
        vaultDao().deleteAllJournal(userId)
        vaultDao().deleteAllLetters(userId)
        vaultDao().deleteAllPhotos(userId)
        wellnessLocalDao().deleteAllBiometrics(userId)
        wellnessLocalDao().deleteAllCravings(userId)
        wellnessLocalDao().deleteAllConsumptions(userId)
    }

    companion object {
        @Volatile
        private var INSTANCE: LocalDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `consumption_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `addictionType` TEXT NOT NULL,
                        `unitsConsumed` INTEGER NOT NULL,
                        `triggerNote` TEXT NOT NULL,
                        `reductionMode` INTEGER NOT NULL,
                        `recordedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalDatabase::class.java,
                    "reborn_encrypted_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
