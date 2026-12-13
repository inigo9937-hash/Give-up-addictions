package com.example.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "geofence_zones")
data class GeofenceZoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float = 150f,
    val enabled: Boolean = true,
    val triggerCount: Int = 0,
    val lastTriggeredMillis: Long? = null,
)

@Entity(tableName = "location_events")
data class LocationEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val zoneLabel: String,
    val latitude: Double,
    val longitude: Double,
    val enteredAtMillis: Long = System.currentTimeMillis(),
    val shieldActivated: Boolean = true,
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val encryptedTitle: String,
    val encryptedBody: String,
    val mood: String,
    val triggerTag: String,
    val cravingIntensity: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "future_letters")
data class FutureLetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val encryptedTitle: String,
    val encryptedBody: String,
    val unlockAtMillis: Long,
    val milestoneDays: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val opened: Boolean = false,
)

@Entity(tableName = "personal_photos")
data class PersonalPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val localPath: String,
    val encryptedCaption: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "biometric_snapshots")
data class BiometricSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val heartRateBpm: Int,
    val hrvMs: Int,
    val stressLevel: Int, // 0..100
    val sleepHours: Float,
    val sourceLabel: String = "Wearable Local",
    val recordedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "craving_logs")
data class CravingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val triggerCategory: String, // Social, Estrés, Rutina, Ubicación, Aburrimiento
    val intensity: Int, // 1..10
    val nrtTherapyUsed: String, // Ninguna, Respiración 4-7-8, Chicle NRT, Parche NRT, Agua fría, Caminata
    val resisted: Boolean = true,
    val recordedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "consumption_logs")
data class ConsumptionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val addictionType: String,
    val unitsConsumed: Int,
    val triggerNote: String = "",
    val reductionMode: Boolean = true,
    val recordedAtMillis: Long = System.currentTimeMillis(),
)
