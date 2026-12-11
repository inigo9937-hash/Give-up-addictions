package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.AddictionType
import com.example.cloud.CloudRepository
import com.example.cloud.CommunityPost
import com.example.cloud.EncryptedBackup
import com.example.cloud.LeaderboardEntry
import com.example.cloud.PostCategory
import com.example.cloud.PostComment
import com.example.cloud.TelemedAppointment
import com.example.cloud.TreeStage
import com.example.cloud.UiState
import com.example.cloud.UserProfile
import com.example.local.AppLanguage
import com.example.local.BiometricSnapshotEntity
import com.example.local.CalendarRiskEvent
import com.example.local.CravingLogEntity
import com.example.local.CryptoVault
import com.example.local.DecryptedFutureLetter
import com.example.local.DecryptedJournalItem
import com.example.local.DecryptedPhotoItem
import com.example.local.GeofenceZoneEntity
import com.example.local.LocalSecurityPrefs
import com.example.local.LocalVaultRepository
import com.example.local.LocationEventEntity
import com.example.local.VisualCompanionMode
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PatternSummary(
    val totalCravings: Int = 0,
    val resistedPercent: Int = 100,
    val topTrigger: String = "Sin datos",
    val topTherapy: String = "Respiración 4-7-8",
    val avgIntensity: Float = 0f,
    val recentIntensities: List<Int> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class RebornViewModel(
    private val currentUserId: String,
    private val userDisplayNameHint: String,
    private val userEmailHint: String?,
    private val cloudRepo: CloudRepository,
    private val localRepo: LocalVaultRepository,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("RebornVM", "Stream error", rootError)
                emit(UiState.Error(rootError.message ?: "Error al sincronizar datos"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val profileState: StateFlow<UiState<UserProfile?>> =
        cloudRepo.observeUserProfile(currentUserId).toUiStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        cloudRepo.observeLeaderboard().toUiStateFlow()

    val postsState: StateFlow<UiState<List<CommunityPost>>> =
        cloudRepo.observeCommunityPosts().toUiStateFlow()

    val appointmentsState: StateFlow<UiState<List<TelemedAppointment>>> =
        cloudRepo.observeAppointments(currentUserId).toUiStateFlow()

    val backupsState: StateFlow<UiState<List<EncryptedBackup>>> =
        cloudRepo.observeBackups(currentUserId).toUiStateFlow()

    private val _selectedPostId = MutableStateFlow<String?>(null)
    val selectedPostId: StateFlow<String?> = _selectedPostId.asStateFlow()

    val selectedPostCommentsState: StateFlow<UiState<List<PostComment>>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                cloudRepo.observeComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).message ?: "Error cargando comentarios"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    // Local encrypted flows (never leave device)
    val prefs: StateFlow<LocalSecurityPrefs> = localRepo.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSecurityPrefs())

    val geofences: StateFlow<List<GeofenceZoneEntity>> = localRepo.observeGeofences(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val locationEvents: StateFlow<List<LocationEventEntity>> = localRepo.observeLocationEvents(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val journalEntries: StateFlow<List<DecryptedJournalItem>> = localRepo.observeJournal(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val futureLetters: StateFlow<List<DecryptedFutureLetter>> = localRepo.observeLetters(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val personalPhotos: StateFlow<List<DecryptedPhotoItem>> = localRepo.observePhotos(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val biometrics: StateFlow<List<BiometricSnapshotEntity>> = localRepo.observeBiometrics(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cravings: StateFlow<List<CravingLogEntity>> = localRepo.observeCravings(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val patternSummary: StateFlow<PatternSummary> = cravings.map { logs ->
        if (logs.isEmpty()) PatternSummary()
        else {
            val resistedCount = logs.count { it.resisted }
            val topTrig = logs.groupingBy { it.triggerCategory }.eachCount().maxByOrNull { it.value }?.key ?: "Rutina"
            val topTher = logs.filter { it.resisted && it.nrtTherapyUsed != "Ninguna" }
                .groupingBy { it.nrtTherapyUsed }.eachCount().maxByOrNull { it.value }?.key ?: "Respiración 4-7-8"
            val avg = logs.map { it.intensity }.average().toFloat()
            PatternSummary(
                totalCravings = logs.size,
                resistedPercent = (resistedCount * 100) / logs.size,
                topTrigger = topTrig,
                topTherapy = topTher,
                avgIntensity = avg,
                recentIntensities = logs.take(7).reversed().map { it.intensity },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PatternSummary())

    private val _calendarRisks = MutableStateFlow<List<CalendarRiskEvent>>(emptyList())
    val calendarRisks: StateFlow<List<CalendarRiskEvent>> = _calendarRisks.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(true)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _activeVideoChannel = MutableStateFlow<TelemedAppointment?>(null)
    val activeVideoChannel: StateFlow<TelemedAppointment?> = _activeVideoChannel.asStateFlow()

    fun clearBanner() { _statusBanner.value = null }
    fun postBanner(msg: String) { _statusBanner.value = msg }

    fun lockVaultIfPinSet() {
        if (prefs.value.pinHash.isNotEmpty()) {
            _isVaultUnlocked.value = false
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = CryptoVault.hashPin(pin) == prefs.value.pinHash
        if (ok) _isVaultUnlocked.value = true
        return ok
    }

    fun unlockFromBiometric() {
        _isVaultUnlocked.value = true
    }

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun saveOnboarding(
        alias: String,
        addictionType: AddictionType,
        dailyUnits: Int,
        dailyCostEur: Double,
        initialCleanDays: Int,
        teenMode: Boolean,
        guardianPin: String,
        reminderHour: Int,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val startMillis = now - initialCleanDays.coerceAtLeast(0) * 86_400_000L
            val badges = computeBadges(initialCleanDays, prefs.value.shieldActive)
            if (teenMode) {
                localRepo.setTeenMode(true, guardianPin)
            }
            val result = cloudRepo.saveUserProfile(
                displayName = alias.ifBlank { userDisplayNameHint },
                email = userEmailHint,
                addictionType = addictionType,
                dailyUnits = dailyUnits,
                dailyCostEur = dailyCostEur,
                startDateMillis = startMillis,
                cleanDays = initialCleanDays,
                currentStreak = initialCleanDays,
                bestStreak = initialCleanDays,
                unlockedBadges = badges,
                notificationsEnabled = true,
                reminderHour = reminderHour,
                onboardingCompleted = true,
            )
            localRepo.scheduleDailyReminder(reminderHour, "Tu progreso en Reborn sigue creciendo. ¡Un día más!")
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar perfil"
            }
        }
    }

    fun logCleanDay(current: UserProfile) {
        viewModelScope.launch {
            val newDays = current.cleanDays.toInt() + 1
            val newStreak = current.currentStreak.toInt() + 1
            val newBest = maxOf(current.bestStreak.toInt(), newStreak)
            val badges = computeBadges(newDays, prefs.value.shieldActive)
            val res = cloudRepo.saveUserProfile(
                displayName = current.displayName,
                email = current.email ?: userEmailHint,
                addictionType = AddictionType.fromRaw(current.addictionType),
                dailyUnits = current.dailyUnits.toInt(),
                dailyCostEur = current.dailyCostEur,
                startDateMillis = current.startDateMillis,
                cleanDays = newDays,
                currentStreak = newStreak,
                bestStreak = newBest,
                unlockedBadges = badges,
                notificationsEnabled = current.notificationsEnabled,
                reminderHour = current.reminderHour.toInt(),
                onboardingCompleted = true,
            )
            if (res.isSuccess) {
                _statusBanner.value = "¡+1 día limpio sincronizado! Etapa: ${TreeStage.forCleanDays(newDays).labelEs}"
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun resetStreak(current: UserProfile) {
        viewModelScope.launch {
            val res = cloudRepo.saveUserProfile(
                displayName = current.displayName,
                email = current.email ?: userEmailHint,
                addictionType = AddictionType.fromRaw(current.addictionType),
                dailyUnits = current.dailyUnits.toInt(),
                dailyCostEur = current.dailyCostEur,
                startDateMillis = System.currentTimeMillis(),
                cleanDays = 0,
                currentStreak = 0,
                bestStreak = current.bestStreak.toInt(),
                unlockedBadges = current.unlockedBadges,
                notificationsEnabled = current.notificationsEnabled,
                reminderHour = current.reminderHour.toInt(),
                onboardingCompleted = true,
            )
            if (res.isSuccess) {
                _statusBanner.value = "Racha reiniciada sin culpa. Cada nuevo comienzo cuenta."
            }
        }
    }

    fun setShieldMode(active: Boolean) {
        viewModelScope.launch {
            localRepo.setShieldActive(active)
        }
    }

    fun setVisualMode(mode: VisualCompanionMode) {
        viewModelScope.launch { localRepo.setVisualMode(mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { localRepo.setThemeMode(mode) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { localRepo.setLanguage(lang) }
    }

    fun addGeofenceAtCurrentOrManual(label: String, lat: Double?, lon: Double?, radius: Float) {
        viewModelScope.launch {
            val coords = if (lat != null && lon != null) lat to lon
            else localRepo.fetchCurrentCoordinates() ?: (40.4168 to -3.7038)
            val registered = localRepo.addGeofence(currentUserId, label, coords.first, coords.second, radius)
            _statusBanner.value = if (registered) {
                "Geovalla '$label' activa localmente en Android Geofencing API."
            } else {
                "Geovalla '$label' guardada localmente (activa permiso de ubicación para detección en vivo)."
            }
        }
    }

    fun checkCurrentLocationGeofences() {
        viewModelScope.launch {
            val hit = localRepo.checkProximityAndTrigger(currentUserId, geofences.value)
            _statusBanner.value = if (hit != null) {
                "⚠️ Zona de riesgo detectada: ${hit.label}. Modo Escudo activado."
            } else {
                "Ubicación verificada localmente: fuera de zonas de riesgo."
            }
        }
    }

    fun triggerGeofenceTest(zone: GeofenceZoneEntity) {
        viewModelScope.launch {
            localRepo.recordZoneEntryAndNotify(currentUserId, zone)
            _statusBanner.value = "⚠️ Zona de riesgo detectada (${zone.label}) · Modo Escudo activado."
        }
    }

    fun toggleGeofence(zone: GeofenceZoneEntity) {
        viewModelScope.launch { localRepo.toggleGeofence(currentUserId, zone.id, !zone.enabled) }
    }

    fun deleteGeofence(zone: GeofenceZoneEntity) {
        viewModelScope.launch { localRepo.deleteGeofence(currentUserId, zone.id) }
    }

    fun scanDeviceCalendar() {
        val risks = localRepo.scanCalendarRisks(prefs.value.riskKeywordsCsv)
        _calendarRisks.value = risks
        _statusBanner.value = if (risks.isEmpty()) {
            "Escaneo local completado: sin eventos de riesgo en los próximos 14 días."
        } else {
            "Detectados ${risks.size} eventos con posibles triggers en tu calendario."
        }
    }

    fun testManualCalendarEvent(title: String) {
        val match = localRepo.analyzeEventTitle(title, prefs.value.riskKeywordsCsv)
        if (match != null) {
            val synthetic = CalendarRiskEvent(
                id = System.currentTimeMillis(),
                title = title,
                startMillis = System.currentTimeMillis() + 7_200_000L,
                matchedKeyword = match,
            )
            _calendarRisks.value = listOf(synthetic) + _calendarRisks.value
            _statusBanner.value = "Riesgo detectado localmente por palabra clave '$match'."
        } else {
            _statusBanner.value = "Evento '$title' sin palabras clave de riesgo."
        }
    }

    fun addJournal(title: String, body: String, mood: String, triggerTag: String, intensity: Int) {
        viewModelScope.launch {
            localRepo.addJournal(currentUserId, title, body, mood, triggerTag, intensity)
            _statusBanner.value = "Nota cifrada con AES-256 y guardada solo en el dispositivo."
        }
    }

    fun deleteJournal(id: Long) {
        viewModelScope.launch { localRepo.deleteJournal(currentUserId, id) }
    }

    fun addFutureLetter(title: String, body: String, unlockDays: Int) {
        viewModelScope.launch {
            localRepo.addFutureLetter(currentUserId, title, body, unlockDays)
            _statusBanner.value = "Carta sellada con AES-256 para dentro de $unlockDays días."
        }
    }

    fun openFutureLetter(id: Long) {
        viewModelScope.launch { localRepo.markLetterOpened(currentUserId, id) }
    }

    fun importPrivatePhoto(uri: Uri, caption: String) {
        viewModelScope.launch {
            val ok = localRepo.importPhoto(currentUserId, uri, caption)
            _statusBanner.value = if (ok) "Foto guardada en bóveda privada local." else "No se pudo importar la foto."
        }
    }

    fun deletePrivatePhoto(photo: DecryptedPhotoItem) {
        viewModelScope.launch { localRepo.deletePhoto(currentUserId, photo) }
    }

    fun addBiometricSnapshot(hr: Int, hrv: Int, stress: Int, sleep: Float, source: String) {
        viewModelScope.launch {
            localRepo.addBiometric(currentUserId, hr, hrv, stress, sleep, source)
            _statusBanner.value = "Lectura biométrica guardada solo en el dispositivo."
        }
    }

    fun logCravingAndTherapy(trigger: String, intensity: Int, therapy: String, resisted: Boolean) {
        viewModelScope.launch {
            localRepo.logCraving(currentUserId, trigger, intensity, therapy, resisted)
            _statusBanner.value = "Patrón local actualizado ($therapy)."
        }
    }

    fun createCloudBackup(cleanDays: Int) {
        viewModelScope.launch {
            val count = journalEntries.value.size + futureLetters.value.size + cravings.value.size + geofences.value.size
            val (cipherB64, ivB64) = localRepo.buildEncryptedBackupBlob(
                userId = currentUserId,
                cleanDays = cleanDays,
                journalCount = journalEntries.value.size,
                lettersCount = futureLetters.value.size,
                cravingsCount = cravings.value.size,
                zonesCount = geofences.value.size,
            )
            val res = cloudRepo.uploadEncryptedBackup(cipherB64, ivB64, count)
            _statusBanner.value = if (res.isSuccess) {
                "Backup cifrado AES-256 subido a la nube."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al subir backup"
            }
        }
    }

    fun createPost(alias: String, category: PostCategory, title: String, content: String) {
        viewModelScope.launch {
            val res = cloudRepo.createCommunityPost(alias, category, title, content)
            _statusBanner.value = if (res.isSuccess) "Publicación compartida con tu seudónimo." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun supportPost(postId: String) {
        viewModelScope.launch { cloudRepo.supportPost(postId) }
    }

    fun addComment(postId: String, alias: String, content: String) {
        viewModelScope.launch {
            val res = cloudRepo.addComment(postId, alias, content)
            if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun scheduleAppointment(specialist: String, specialty: String, hoursFromNow: Int) {
        viewModelScope.launch {
            val whenMillis = System.currentTimeMillis() + hoursFromNow.coerceAtLeast(1) * 3_600_000L
            val res = cloudRepo.scheduleAppointment(specialist, specialty, whenMillis)
            _statusBanner.value = if (res.isSuccess) {
                "Cita de telemedicina agendada (solo metadata en servidor)."
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun startTelemedCall(appt: TelemedAppointment) {
        _activeVideoChannel.value = appt
    }

    fun endTelemedCall(markCompleted: Boolean) {
        val appt = _activeVideoChannel.value
        _activeVideoChannel.value = null
        if (markCompleted && appt != null && appt.status == "scheduled") {
            viewModelScope.launch {
                cloudRepo.updateAppointmentStatus(appt.id, "completed")
                _statusBanner.value = "Sesión E2E finalizada. Contenido no almacenado."
            }
        }
    }

    fun cancelAppointment(apptId: String) {
        viewModelScope.launch { cloudRepo.updateAppointmentStatus(apptId, "cancelled") }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            localRepo.setPin(pin)
            _statusBanner.value = if (pin.isEmpty()) "PIN desactivado." else "PIN local guardado con SHA-256."
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { localRepo.setBiometricLock(enabled) }
    }

    fun setTeenMode(enabled: Boolean, guardianPin: String) {
        viewModelScope.launch {
            localRepo.setTeenMode(enabled, guardianPin)
            _statusBanner.value = if (enabled) "Modo adolescente con supervisión parental activado." else "Modo adolescente desactivado."
        }
    }

    fun testLocalNotification() {
        localRepo.sendImmediateReminder("¡Sigue cuidando tu progreso en Reborn!")
        _statusBanner.value = "Recordatorio local enviado."
    }

    fun executeRightToBeForgotten(onWiped: () -> Unit) {
        viewModelScope.launch {
            localRepo.wipeLocalVault(currentUserId)
            val res = cloudRepo.deleteAllCloudData()
            if (res.isSuccess) {
                _statusBanner.value = "Todos tus datos locales y en la nube han sido eliminados."
                onWiped()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Error al borrar datos en la nube"
            }
        }
    }

    private fun computeBadges(days: Int, shieldUsed: Boolean): List<String> {
        val out = mutableListOf<String>()
        if (days >= 1) out.add("24H")
        if (days >= 7) out.add("7D")
        if (days >= 30) out.add("30D")
        if (days >= 90) out.add("90D")
        if (shieldUsed) out.add("ESCUDO")
        return out
    }
}
