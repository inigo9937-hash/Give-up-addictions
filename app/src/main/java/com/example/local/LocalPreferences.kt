package com.example.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rebornDataStore by preferencesDataStore(name = "reborn_local_prefs")

enum class AppLanguage { ES, EN }
enum class VisualCompanionMode { TREE, JAR, AVATAR }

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
    }

    val prefsFlow: Flow<LocalSecurityPrefs> = context.rebornDataStore.data.map { p ->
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
        )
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

    suspend fun clearAll() {
        context.rebornDataStore.edit { it.clear() }
    }
}
