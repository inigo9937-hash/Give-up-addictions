package com.example.local

import android.content.Context
import android.net.Uri
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

data class DecryptedJournalItem(
    val id: Long,
    val title: String,
    val body: String,
    val mood: String,
    val triggerTag: String,
    val cravingIntensity: Int,
    val createdAtMillis: Long,
)

data class DecryptedFutureLetter(
    val id: Long,
    val title: String,
    val body: String,
    val unlockAtMillis: Long,
    val milestoneDays: Int,
    val createdAtMillis: Long,
    val opened: Boolean,
)

data class DecryptedPhotoItem(
    val id: Long,
    val localPath: String,
    val caption: String,
    val createdAtMillis: Long,
)

class LocalVaultRepository(private val appContext: Context) {
    private val db = LocalDatabase.getInstance(appContext)
    val prefs = LocalPreferences(appContext)

    fun observeGeofences(userId: String): Flow<List<GeofenceZoneEntity>> =
        db.geofenceDao().observeZones(userId)

    fun observeLocationEvents(userId: String): Flow<List<LocationEventEntity>> =
        db.geofenceDao().observeLocationEvents(userId)

    fun observeJournal(userId: String): Flow<List<DecryptedJournalItem>> =
        db.vaultDao().observeJournal(userId).map { list ->
            list.map {
                DecryptedJournalItem(
                    id = it.id,
                    title = CryptoVault.decryptLocal(it.encryptedTitle),
                    body = CryptoVault.decryptLocal(it.encryptedBody),
                    mood = it.mood,
                    triggerTag = it.triggerTag,
                    cravingIntensity = it.cravingIntensity,
                    createdAtMillis = it.createdAtMillis,
                )
            }
        }

    fun observeLetters(userId: String): Flow<List<DecryptedFutureLetter>> =
        db.vaultDao().observeLetters(userId).map { list ->
            list.map {
                DecryptedFutureLetter(
                    id = it.id,
                    title = CryptoVault.decryptLocal(it.encryptedTitle),
                    body = CryptoVault.decryptLocal(it.encryptedBody),
                    unlockAtMillis = it.unlockAtMillis,
                    milestoneDays = it.milestoneDays,
                    createdAtMillis = it.createdAtMillis,
                    opened = it.opened,
                )
            }
        }

    fun observePhotos(userId: String): Flow<List<DecryptedPhotoItem>> =
        db.vaultDao().observePhotos(userId).map { list ->
            list.map {
                DecryptedPhotoItem(
                    id = it.id,
                    localPath = it.localPath,
                    caption = CryptoVault.decryptLocal(it.encryptedCaption),
                    createdAtMillis = it.createdAtMillis,
                )
            }
        }

    fun observeBiometrics(userId: String): Flow<List<BiometricSnapshotEntity>> =
        db.wellnessLocalDao().observeBiometrics(userId)

    fun observeCravings(userId: String): Flow<List<CravingLogEntity>> =
        db.wellnessLocalDao().observeCravings(userId)

    fun observeConsumptions(userId: String): Flow<List<ConsumptionLogEntity>> =
        db.wellnessLocalDao().observeConsumptions(userId)

    suspend fun addGeofence(userId: String, label: String, lat: Double, lon: Double, radius: Float): Boolean {
        val zone = GeofenceZoneEntity(
            userId = userId,
            label = label.trim(),
            latitude = lat,
            longitude = lon,
            radiusMeters = radius.coerceIn(100f, 2000f),
        )
        db.geofenceDao().insertZone(zone)
        return GeofenceManager.registerZone(appContext, zone)
    }

    suspend fun toggleGeofence(userId: String, id: Long, enabled: Boolean) {
        db.geofenceDao().setZoneEnabled(id, userId, enabled)
    }

    suspend fun deleteGeofence(userId: String, id: Long) {
        db.geofenceDao().deleteZone(id, userId)
    }

    suspend fun recordZoneEntryAndNotify(userId: String, zone: GeofenceZoneEntity) {
        val now = System.currentTimeMillis()
        db.geofenceDao().markZoneTriggered(zone.id, userId, now)
        db.geofenceDao().insertLocationEvent(
            LocationEventEntity(
                userId = userId,
                zoneLabel = zone.label,
                latitude = zone.latitude,
                longitude = zone.longitude,
                enteredAtMillis = now,
                shieldActivated = true,
            )
        )
        prefs.setShieldActive(true)
        NotificationHelper.showShieldAlert(appContext, zone.label)
    }

    suspend fun fetchCurrentCoordinates(): Pair<Double, Double>? =
        GeofenceManager.getCurrentCoordinates(appContext)

    suspend fun checkProximityAndTrigger(userId: String, zones: List<GeofenceZoneEntity>): GeofenceZoneEntity? {
        val coords = GeofenceManager.getCurrentCoordinates(appContext) ?: return null
        val hit = zones.firstOrNull { z ->
            z.enabled && GeofenceManager.distanceMeters(coords.first, coords.second, z.latitude, z.longitude) <= z.radiusMeters
        }
        if (hit != null) {
            recordZoneEntryAndNotify(userId, hit)
        }
        return hit
    }

    suspend fun addJournal(userId: String, title: String, body: String, mood: String, triggerTag: String, intensity: Int) {
        db.vaultDao().insertJournal(
            JournalEntryEntity(
                userId = userId,
                encryptedTitle = CryptoVault.encryptLocal(title.trim()),
                encryptedBody = CryptoVault.encryptLocal(body.trim()),
                mood = mood,
                triggerTag = triggerTag,
                cravingIntensity = intensity.coerceIn(1, 10),
            )
        )
    }

    suspend fun deleteJournal(userId: String, id: Long) {
        db.vaultDao().deleteJournal(id, userId)
    }

    suspend fun addFutureLetter(userId: String, title: String, body: String, unlockDays: Int) {
        val now = System.currentTimeMillis()
        db.vaultDao().insertLetter(
            FutureLetterEntity(
                userId = userId,
                encryptedTitle = CryptoVault.encryptLocal(title.trim()),
                encryptedBody = CryptoVault.encryptLocal(body.trim()),
                unlockAtMillis = now + unlockDays.coerceAtLeast(1) * 86_400_000L,
                milestoneDays = unlockDays.coerceAtLeast(1),
                createdAtMillis = now,
                opened = false,
            )
        )
    }

    suspend fun markLetterOpened(userId: String, id: Long) {
        db.vaultDao().markLetterOpened(id, userId)
    }

    suspend fun importPhoto(userId: String, uri: Uri, caption: String): Boolean {
        val path = PhotoVaultStorage.copyUriToPrivateVault(appContext, userId, uri) ?: return false
        db.vaultDao().insertPhoto(
            PersonalPhotoEntity(
                userId = userId,
                localPath = path,
                encryptedCaption = CryptoVault.encryptLocal(caption.trim().ifEmpty { "Recuerdo privado" }),
            )
        )
        return true
    }

    suspend fun deletePhoto(userId: String, photo: DecryptedPhotoItem) {
        java.io.File(photo.localPath).delete()
        db.vaultDao().deletePhoto(photo.id, userId)
    }

    suspend fun addBiometric(userId: String, hr: Int, hrv: Int, stress: Int, sleep: Float, source: String) {
        db.wellnessLocalDao().insertBiometric(
            BiometricSnapshotEntity(
                userId = userId,
                heartRateBpm = hr.coerceIn(40, 200),
                hrvMs = hrv.coerceIn(10, 180),
                stressLevel = stress.coerceIn(0, 100),
                sleepHours = sleep.coerceIn(0f, 16f),
                sourceLabel = source,
            )
        )
    }

    suspend fun logCraving(userId: String, triggerCategory: String, intensity: Int, nrtTherapy: String, resisted: Boolean) {
        db.wellnessLocalDao().insertCraving(
            CravingLogEntity(
                userId = userId,
                triggerCategory = triggerCategory,
                intensity = intensity.coerceIn(1, 10),
                nrtTherapyUsed = nrtTherapy,
                resisted = resisted,
            )
        )
    }

    suspend fun logConsumption(
        userId: String,
        addictionType: String,
        unitsConsumed: Int,
        triggerNote: String,
        reductionMode: Boolean,
    ) {
        db.wellnessLocalDao().insertConsumption(
            ConsumptionLogEntity(
                userId = userId,
                addictionType = addictionType,
                unitsConsumed = unitsConsumed.coerceIn(1, 500),
                triggerNote = triggerNote.trim(),
                reductionMode = reductionMode,
            )
        )
    }

    suspend fun deleteConsumption(userId: String, id: Long) {
        db.wellnessLocalDao().deleteConsumption(id, userId)
    }

    fun scanCalendarRisks(keywordsCsv: String): List<CalendarRiskEvent> =
        CalendarRiskScanner.scanUpcomingRisks(appContext, keywordsCsv)

    fun analyzeEventTitle(title: String, keywordsCsv: String): String? =
        CalendarRiskScanner.analyzeManualTitle(title, keywordsCsv)

    fun sendImmediateReminder(message: String) {
        NotificationHelper.showReminder(appContext, message)
    }

    fun scheduleDailyReminder(hour: Int, message: String) {
        NotificationHelper.scheduleDailyReminder(appContext, hour, message)
    }

    fun buildEncryptedBackupBlob(
        userId: String,
        passphrase: String,
        addictionType: String,
        dailyUnits: Int,
        dailyCostEur: Double,
        cleanDays: Int,
        bestStreak: Int,
        goalTitle: String,
        goalTargetEur: Double,
        journalCount: Int,
        lettersCount: Int,
        cravingsCount: Int,
        zonesCount: Int,
    ): Pair<String, String> {
        val json = JSONObject().apply {
            put("addictionType", addictionType)
            put("dailyUnits", dailyUnits)
            put("dailyCostEur", dailyCostEur)
            put("cleanDays", cleanDays)
            put("bestStreak", bestStreak)
            put("goalTitle", goalTitle)
            put("goalTargetEur", goalTargetEur)
            put("journalCount", journalCount)
            put("lettersCount", lettersCount)
            put("cravingsCount", cravingsCount)
            put("zonesCount", zonesCount)
            put("timestamp", System.currentTimeMillis())
        }.toString()
        return CryptoVault.encryptForCloudBackup(json, userId, passphrase)
    }

    fun decryptBackupPayload(
        encryptedPayload: String,
        ivB64: String,
        userId: String,
        passphrase: String,
    ): JSONObject {
        val plain = CryptoVault.decryptFromCloudBackup(encryptedPayload, ivB64, userId, passphrase)
        return JSONObject(plain)
    }

    suspend fun setLastCheckInDateKey(dateKey: String) = prefs.setLastCheckInDateKey(dateKey)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setLanguage(lang: AppLanguage) = prefs.setLanguage(lang)
    suspend fun setShieldActive(active: Boolean) = prefs.setShieldActive(active)
    suspend fun setVisualMode(mode: VisualCompanionMode) = prefs.setVisualMode(mode)
    suspend fun setPin(pin: String) = prefs.setPinHash(if (pin.isEmpty()) "" else CryptoVault.hashPin(pin))
    suspend fun setBiometricLock(enabled: Boolean) = prefs.setBiometricLock(enabled)
    suspend fun setTeenMode(enabled: Boolean, guardianPin: String) =
        prefs.setTeenMode(enabled, if (guardianPin.isEmpty()) "" else CryptoVault.hashPin(guardianPin))
    suspend fun setRiskKeywords(csv: String) = prefs.setRiskKeywords(csv)
    suspend fun setLocalGuestEnabled(enabled: Boolean) = prefs.setLocalGuestEnabled(enabled)
    suspend fun savePersonalGoal(title: String, targetEur: Double) = prefs.savePersonalGoal(title, targetEur)
    suspend fun saveLocalProfile(profile: LocalProfileSnapshot) = prefs.saveLocalProfile(profile)
    suspend fun migrateGuestToUser(targetUid: String) {
        db.migrateGuestDataToUser(LOCAL_GUEST_UID, targetUid)
    }

    suspend fun wipeLocalVault(userId: String) {
        db.wipeAllUserData(userId)
        db.wipeAllUserData(LOCAL_GUEST_UID)
        PhotoVaultStorage.wipeUserPhotos(appContext, userId)
        PhotoVaultStorage.wipeUserPhotos(appContext, LOCAL_GUEST_UID)
        prefs.clearAll()
    }

    companion object {
        const val LOCAL_GUEST_UID = "local_guest"
    }
}
