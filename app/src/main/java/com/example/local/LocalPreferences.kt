package com.example.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cloud.AddictionType
import com.example.cloud.TreeStage
import com.example.cloud.UserProfile
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rebornDataStore by preferencesDataStore(name = "reborn_local_prefs")

enum class AppLanguage { ES, EN }
enum class VisualCompanionMode { TREE, JAR, AVATAR }

data class LocalProfileSnapshot(
    val displayName: String = "Fénix",
    val addictionType: String = AddictionType.TABACO.name,
    val dailyUnits: Int = 10,
    val dailyCostEur: Double = 5.0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val cleanDays: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val unlockedBadges: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val onboardingCompleted: Boolean = false,
) {
    fun toUserProfile(userId: String): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        email = null,
        addictionType = addictionType,
        dailyUnits = dailyUnits.toLong(),
        dailyCostEur = dailyCostEur,
        startDateMillis = startDateMillis,
        cleanDays = cleanDays.toLong(),
        currentStreak = currentStreak.toLong(),
        bestStreak = bestStreak.toLong(),
        treeStage = TreeStage.forCleanDays(cleanDays).name,
        unlockedBadges = unlockedBadges,
        notificationsEnabled = notificationsEnabled,
        reminderHour = reminderHour.toLong(),
        onboardingCompleted = onboardingCompleted,
    )
}

data class LocalSecurityPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ES,
    val pinHash: String = "",
    val biometricLockEnabled: Boolean = false,
    val teenModeEnabled: Boolean = false,
    val guardianPinHash: String = "",
    val shieldActive: Boolean = false,
    val visualMode: VisualCompanionMode = VisualCompanionMode.TREE,
    val riskKeywordsCsv: String = "fiesta,bar,cena,celebración",
    val localGuestEnabled: Boolean = false,
    val goalTitle: String = "Viaje de recompensa",
    val goalTargetEur: Double = 1200.0,
    val lastCheckInDateKey: String = "",
    val localProfile: LocalProfileSnapshot = LocalProfileSnapshot(),
)

class LocalPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val TEEN_MODE = booleanPreferencesKey("teen_mode")
        val GUARDIAN_PIN_HASH = stringPreferencesKey("guardian_pin_hash")
        val SHIELD_ACTIVE = booleanPreferencesKey("shield_active")
        val VISUAL_MODE = stringPreferencesKey("visual_mode")
        val RISK_KEYWORDS = stringPreferencesKey("risk_keywords")
        val LOCAL_GUEST_ENABLED = booleanPreferencesKey("local_guest_enabled")
        val GOAL_TITLE = stringPreferencesKey("goal_title")
        val GOAL_TARGET_EUR = doublePreferencesKey("goal_target_eur")
        val LAST_CHECK_IN_DATE = stringPreferencesKey("last_check_in_date")

        val PROFILE_NAME = stringPreferencesKey("lp_name")
        val PROFILE_ADDICTION = stringPreferencesKey("lp_addiction")
        val PROFILE_UNITS = intPreferencesKey("lp_units")
        val PROFILE_COST = doublePreferencesKey("lp_cost")
        val PROFILE_START = longPreferencesKey("lp_start")
        val PROFILE_CLEAN_DAYS = intPreferencesKey("lp_clean_days")
        val PROFILE_STREAK = intPreferencesKey("lp_streak")
        val PROFILE_BEST = intPreferencesKey("lp_best")
        val PROFILE_BADGES = stringPreferencesKey("lp_badges")
        val PROFILE_NOTIFS = booleanPreferencesKey("lp_notifs")
        val PROFILE_HOUR = intPreferencesKey("lp_hour")
        val PROFILE_ONBOARDED = booleanPreferencesKey("lp_onboarded")
    }

    val prefsFlow: Flow<LocalSecurityPrefs> = context.rebornDataStore.data.map { p ->
        val badgesRaw = p[Keys.PROFILE_BADGES] ?: ""
        val badges = badgesRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        LocalSecurityPrefs(
            themeMode = ThemeMode.entries.firstOrNull { it.name == p[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            language = AppLanguage.entries.firstOrNull { it.name == p[Keys.LANGUAGE] } ?: AppLanguage.ES,
            pinHash = p[Keys.PIN_HASH] ?: "",
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
            teenModeEnabled = p[Keys.TEEN_MODE] ?: false,
            guardianPinHash = p[Keys.GUARDIAN_PIN_HASH] ?: "",
            shieldActive = p[Keys.SHIELD_ACTIVE] ?: false,
            visualMode = VisualCompanionMode.entries.firstOrNull { it.name == p[Keys.VISUAL_MODE] } ?: VisualCompanionMode.TREE,
            riskKeywordsCsv = p[Keys.RISK_KEYWORDS] ?: "fiesta,bar,cena,celebración",
            localGuestEnabled = p[Keys.LOCAL_GUEST_ENABLED] ?: false,
            goalTitle = p[Keys.GOAL_TITLE] ?: "Viaje de recompensa",
            goalTargetEur = p[Keys.GOAL_TARGET_EUR] ?: 1200.0,
            lastCheckInDateKey = p[Keys.LAST_CHECK_IN_DATE] ?: "",
            localProfile = LocalProfileSnapshot(
                displayName = p[Keys.PROFILE_NAME] ?: "Fénix",
                addictionType = p[Keys.PROFILE_ADDICTION] ?: AddictionType.TABACO.name,
                dailyUnits = p[Keys.PROFILE_UNITS] ?: 10,
                dailyCostEur = p[Keys.PROFILE_COST] ?: 5.0,
                startDateMillis = p[Keys.PROFILE_START] ?: System.currentTimeMillis(),
                cleanDays = p[Keys.PROFILE_CLEAN_DAYS] ?: 0,
                currentStreak = p[Keys.PROFILE_STREAK] ?: 0,
                bestStreak = p[Keys.PROFILE_BEST] ?: 0,
                unlockedBadges = badges,
                notificationsEnabled = p[Keys.PROFILE_NOTIFS] ?: true,
                reminderHour = p[Keys.PROFILE_HOUR] ?: 9,
                onboardingCompleted = p[Keys.PROFILE_ONBOARDED] ?: false,
            ),
        )
    }

    suspend fun setLocalGuestEnabled(enabled: Boolean) {
        context.rebornDataStore.edit { it[Keys.LOCAL_GUEST_ENABLED] = enabled }
    }

    suspend fun savePersonalGoal(title: String, targetEur: Double) {
        context.rebornDataStore.edit {
            it[Keys.GOAL_TITLE] = title.trim().ifEmpty { "Viaje de recompensa" }
            it[Keys.GOAL_TARGET_EUR] = targetEur.coerceIn(20.0, 250_000.0)
        }
    }

    suspend fun saveLocalProfile(profile: LocalProfileSnapshot) {
        context.rebornDataStore.edit {
            it[Keys.PROFILE_NAME] = profile.displayName
            it[Keys.PROFILE_ADDICTION] = profile.addictionType
            it[Keys.PROFILE_UNITS] = profile.dailyUnits
            it[Keys.PROFILE_COST] = profile.dailyCostEur
            it[Keys.PROFILE_START] = profile.startDateMillis
            it[Keys.PROFILE_CLEAN_DAYS] = profile.cleanDays
            it[Keys.PROFILE_STREAK] = profile.currentStreak
            it[Keys.PROFILE_BEST] = profile.bestStreak
            it[Keys.PROFILE_BADGES] = profile.unlockedBadges.joinToString(",")
            it[Keys.PROFILE_NOTIFS] = profile.notificationsEnabled
            it[Keys.PROFILE_HOUR] = profile.reminderHour
            it[Keys.PROFILE_ONBOARDED] = profile.onboardingCompleted
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rebornDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.rebornDataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setPinHash(hash: String) {
        context.rebornDataStore.edit { it[Keys.PIN_HASH] = hash }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.rebornDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setTeenMode(enabled: Boolean, guardianHash: String = "") {
        context.rebornDataStore.edit {
            it[Keys.TEEN_MODE] = enabled
            if (guardianHash.isNotEmpty()) it[Keys.GUARDIAN_PIN_HASH] = guardianHash
        }
    }

    suspend fun setShieldActive(active: Boolean) {
        context.rebornDataStore.edit { it[Keys.SHIELD_ACTIVE] = active }
    }

    suspend fun setVisualMode(mode: VisualCompanionMode) {
        context.rebornDataStore.edit { it[Keys.VISUAL_MODE] = mode.name }
    }

    suspend fun setRiskKeywords(csv: String) {
        context.rebornDataStore.edit { it[Keys.RISK_KEYWORDS] = csv }
    }

    suspend fun setLastCheckInDateKey(dateKey: String) {
        context.rebornDataStore.edit { it[Keys.LAST_CHECK_IN_DATE] = dateKey }
    }

    suspend fun clearAll() {
        context.rebornDataStore.edit { it.clear() }
    }
}
