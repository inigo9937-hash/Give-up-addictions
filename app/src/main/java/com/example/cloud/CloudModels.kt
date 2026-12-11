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

enum class ChatChannel(
    val firestoreId: String,
    val labelEs: String,
    val labelEn: String,
    val weeklyChallengeEs: String,
    val weeklyChallengeEn: String,
    val welcomeRuleEs: String,
    val welcomeRuleEn: String,
) {
    GENERAL(
        firestoreId = "general",
        labelEs = "General 24/7",
        labelEn = "General 24/7",
        weeklyChallengeEs = "Reto semanal: cuenta un pequeño éxito o momento difícil que superaste esta semana.",
        weeklyChallengeEn = "Weekly challenge: share one small win or tough craving you overcame this week.",
        welcomeRuleEs = "Bot Moderador activo · Sin PII (emails/teléfonos) · No sustituye consejo médico ni urgencias (112/024).",
        welcomeRuleEn = "Moderator Bot active · Zero PII (emails/phones) · Not medical or emergency care.",
    ),
    TABACO(
        firestoreId = "tabaco",
        labelEs = "Sin Tabaco",
        labelEn = "Smoke-Free",
        weeklyChallengeEs = "Reto Tabaco: describe qué hiciste en lugar de fumar tu cigarrillo más difícil del día.",
        weeklyChallengeEn = "Tobacco Challenge: share what replaced your hardest cigarette trigger today.",
        welcomeRuleEs = "Sala de apoyo entre pares para dejar de fumar. Respeto mutuo y cero glorificación del tabaco.",
        welcomeRuleEn = "Peer smoke-free room. Mutual respect and zero smoking glorification.",
    ),
    VAPER(
        firestoreId = "vaper",
        labelEs = "Sin Váper",
        labelEn = "Vape-Free",
        weeklyChallengeEs = "Reto Váper: comparte cuántos días llevas sin caladas y qué te ayuda a desconectar el hábito mano-boca.",
        weeklyChallengeEn = "Vape Challenge: share your vape-free streak and how you break the hand-to-mouth loop.",
        welcomeRuleEs = "Sala libre de nicotina inhalada y pods. Bot Moderador presente para sugerir técnicas 4-7-8.",
        welcomeRuleEn = "Nicotine vape-free support room. Moderator Bot ready with 4-7-8 coping prompts.",
    ),
    ALCOHOL(
        firestoreId = "alcohol",
        labelEs = "Sin Alcohol",
        labelEn = "Alcohol-Free",
        weeklyChallengeEs = "Reto Alcohol: cuéntanos tu plan seguro para el próximo evento social o fin de semana.",
        weeklyChallengeEn = "Alcohol Challenge: share your safe plan for the next social gathering or weekend.",
        welcomeRuleEs = "Espacio seguro y anónimo. Si sientes urgencia intensa de beber, activa el Modo Escudo.",
        welcomeRuleEn = "Safe anonymous space. If an intense urge hits, activate Shield Mode anytime.",
    ),
    OTRO(
        firestoreId = "otro",
        labelEs = "Otros Hábitos",
        labelEn = "Other Habits",
        weeklyChallengeEs = "Reto semanal: nombra un disparador emocional que identificaste hoy y cómo lo transitaste.",
        weeklyChallengeEn = "Weekly challenge: name one emotional trigger you noticed today and how you navigated it.",
        welcomeRuleEs = "Comunidad de recuperación diversa. Mantén tus mensajes breves, honestos y constructivos.",
        welcomeRuleEn = "Diverse recovery room. Keep messages honest, supportive, and respectful.",
    ),
    TEEN(
        firestoreId = "teen",
        labelEs = "Sala Joven",
        labelEn = "Teen Room",
        weeklyChallengeEs = "Reto Joven: comparte un plan sano con amigos o deporte que te ayude a decir no.",
        weeklyChallengeEn = "Teen Challenge: share a healthy activity with friends that helps you say no.",
        welcomeRuleEs = "Sala Joven separada (Modo Adolescente). Protección de menores activa · No compartas colegio, edad ni teléfono.",
        welcomeRuleEn = "Separated Teen Room (Teen Mode). Youth protection active · Never share school, age, or phone.",
    );

    companion object {
        fun fromFirestoreId(id: String): ChatChannel =
            entries.firstOrNull { it.firestoreId == id } ?: GENERAL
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

@Keep
@IgnoreExtraProperties
data class ChatChannelMeta(
    @DocumentId val id: String = "",
    val channelId: String = "general",
    val weeklyChallengeEs: String = ChatChannel.GENERAL.weeklyChallengeEs,
    val weeklyChallengeEn: String = ChatChannel.GENERAL.weeklyChallengeEn,
    val welcomeRuleEs: String = ChatChannel.GENERAL.welcomeRuleEs,
    val welcomeRuleEn: String = ChatChannel.GENERAL.welcomeRuleEn,
    val pollQuestionEs: String = "¿Hoy te sentiste acompañado en la tribu?",
    val pollQuestionEn: String = "Did you feel supported by the tribe today?",
    val pollHappyCount: Long = 0L,
    val pollNeutralCount: Long = 0L,
    val pollLowCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val channelId: String = "general",
    val authorId: String = "",
    val authorAlias: String = "",
    val senderRole: String = "user",
    val botMessage: Boolean = false,
    val content: String = "",
    val relapseSensitive: Boolean = false,
    val crisisFlag: Boolean = false,
    val moderationStatus: String = "OK",
    val moderationNote: String? = null,
    val replyToAlias: String? = null,
    val supportCount: Long = 0L,
    val visibility: String = "public",
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRateLimit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayBucket: String = "",
    val messagesTodayCount: Long = 0L,
    val mutedUntilMillis: Long = 0L,
    @ServerTimestamp val lastSentAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BotPrivateFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "general",
    val originalExcerpt: String = "",
    val classification: String = "ADVERTENCIA",
    val feedbackMessage: String = "",
    val suggestedRewrite: String = "",
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CrisisEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "general",
    val alias: String = "",
    val severity: String = "high",
    val botActionTaken: String = "",
    val helplineShown: Boolean = true,
    val shieldSuggested: Boolean = true,
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
