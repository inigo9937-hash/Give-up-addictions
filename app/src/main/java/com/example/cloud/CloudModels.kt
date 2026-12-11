package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AddictionType(val labelEs: String, val labelEn: String, val unitNameEs: String, val unitNameEn: String) {
    TABACO("Tabaco", "Tobacco", "cigarrillos", "cigarettes"),
    VAPER("Váper", "Vaping", "caladas/pods", "puffs/pods"),
    ALCOHOL("Alcohol", "Alcohol", "bebidas", "drinks"),
    OTRO("Otro hábito", "Other habit", "episodios", "episodes");

    companion object {
        fun fromRaw(raw: String): AddictionType =
            entries.firstOrNull { it.name == raw } ?: TABACO
    }
}

enum class TreeStage(val labelEs: String, val labelEn: String) {
    SEMILLA("Semilla", "Seed"),
    BROTE("Brote", "Sprout"),
    ARBOL_JOVEN("Árbol joven", "Young Tree"),
    ARBOL_MADURO("Árbol maduro", "Mature Tree");

    companion object {
        fun forCleanDays(days: Int): TreeStage = when {
            days < 10 -> SEMILLA
            days < 30 -> BROTE
            days < 90 -> ARBOL_JOVEN
            else -> ARBOL_MADURO
        }

        fun fromRaw(raw: String): TreeStage =
            entries.firstOrNull { it.name == raw } ?: SEMILLA
    }
}

enum class PostCategory(val labelEs: String, val labelEn: String) {
    APOYO("Apoyo", "Support"),
    LOGROS("Logros", "Milestones"),
    ESTRATEGIAS("Estrategias", "Strategies");

    companion object {
        fun fromRaw(raw: String): PostCategory =
            entries.firstOrNull { it.name == raw } ?: APOYO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Fénix",
    val email: String? = null,
    val addictionType: String = AddictionType.TABACO.name,
    val dailyUnits: Long = 10L,
    val dailyCostEur: Double = 5.0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val cleanDays: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val treeStage: String = TreeStage.SEMILLA.name,
    val unlockedBadges: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val reminderHour: Long = 9L,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EncryptedBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val encryptedPayload: String = "",
    val ivBase64: String = "",
    val entryCount: Long = 0L,
    val deviceLabel: String = "Android",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TelemedAppointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val specialistName: String = "",
    val specialty: String = "",
    val scheduledAtMillis: Long = 0L,
    val durationMinutes: Long = 30L,
    val channelName: String = "",
    val e2eeEnabled: Boolean = true,
    val status: String = "scheduled",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val addictionType: String = AddictionType.TABACO.name,
    val cleanDays: Long = 0L,
    val currentStreak: Long = 0L,
    val treeStage: String = TreeStage.SEMILLA.name,
    val badgesCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorAlias: String = "",
    val category: String = PostCategory.APOYO.name,
    val title: String = "",
    val content: String = "",
    val visibility: String = "public",
    val supportCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorAlias: String = "",
    val content: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
