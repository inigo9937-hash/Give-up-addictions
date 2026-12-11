package com.example.cloud

import android.util.Log
import com.example.local.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ChatModeratorAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ModerationClassification {
    OK,
    ADVERTENCIA,
    CRISIS,
    SPAM,
    AMBIGUO;

    companion object {
        fun fromRaw(raw: String): ModerationClassification =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OK
    }
}

data class ClientPreFilterResult(
    val allowedToSend: Boolean,
    val blockedReason: String? = null,
    val immediateCrisisDetected: Boolean = false,
    val crisisKeywordHint: String? = null,
    val relapseSensitiveHint: Boolean = false,
)

data class AiModerationDecision(
    val status: ModerationClassification,
    val relapseSensitive: Boolean,
    val crisisFlag: Boolean,
    val botPublicReply: String,
    val privateCoachFeedback: String,
    val suggestedRewrite: String,
)

object ClientModerationFilter {
    private val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
    private val phoneRegex = Regex("(?:\\+?\\d[\\s\\-().]?){8,}")
    private val linkRegex = Regex("(?:https?://|www\\.|t\\.me/|wa\\.me/|bit\\.ly/)", RegexOption.IGNORE_CASE)

    private val severeAbuseTerms = listOf(
        "imbecil", "imbécil", "idiota", "subnormal", "hijoputa", "hijo de puta",
        "puto", "puta", "gilipollas", "malnacido", "matate", "mátate",
        "suicidate", "suicídate", "kill yourself", "kys",
    )

    private val crisisTerms = listOf(
        "suicid", "quitarme la vida", "no quiero vivir", "matarme",
        "autolesion", "autolesión", "hacerme daño", "cortarme", "sobredosis",
        "kill myself", "end my life", "want to die", "self harm", "voy a recaer ya",
        "no aguanto mas", "no aguanto más", "tengo el paquete en la mano",
    )

    private val relapseSensitiveTerms = listOf(
        "recaí", "recai", "recaída", "recaida", "me fumé", "me fume", "encendí", "encendi",
        "vapeé", "vapee", "bebí", "bebi", "borrach", "copas", "cigarro", "calada",
        "antojo fuerte", "craving", "relapse", "smoked", "drank",
    )

    fun evaluateLocal(text: String, language: AppLanguage): ClientPreFilterResult {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return ClientPreFilterResult(
                allowedToSend = false,
                blockedReason = if (language == AppLanguage.ES) "Escribe un mensaje antes de enviar." else "Write a message first."
            )
        }
        if (emailRegex.containsMatchIn(clean) || phoneRegex.containsMatchIn(clean)) {
            return ClientPreFilterResult(
                allowedToSend = false,
                blockedReason = if (language == AppLanguage.ES)
                    "Protege tu anonimato: nunca compartas correos ni números de teléfono en el chat."
                else
                    "Protect your anonymity: never share email addresses or phone numbers in chat."
            )
        }
        if (linkRegex.containsMatchIn(clean)) {
            return ClientPreFilterResult(
                allowedToSend = false,
                blockedReason = if (language == AppLanguage.ES)
                    "No se permiten enlaces externos en la sala para evitar spam o estafas."
                else
                    "External links are blocked to prevent spam or scams."
            )
        }
        val lower = clean.lowercase()
        if (severeAbuseTerms.any { it in lower }) {
            return ClientPreFilterResult(
                allowedToSend = false,
                blockedReason = if (language == AppLanguage.ES)
                    "Mensaje retenido por lenguaje ofensivo. Expresa cómo te sientes sin atacar a nadie."
                else
                    "Message held due to offensive language. Share how you feel respectfully."
            )
        }
        val matchedCrisis = crisisTerms.firstOrNull { it in lower }
        val relapseHint = relapseSensitiveTerms.any { it in lower }
        return ClientPreFilterResult(
            allowedToSend = true,
            immediateCrisisDetected = matchedCrisis != null,
            crisisKeywordHint = matchedCrisis,
            relapseSensitiveHint = relapseHint,
        )
    }
}

class ChatModeratorAi {

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "status" to Schema.enumeration(
                values = listOf("OK", "ADVERTENCIA", "CRISIS", "SPAM", "AMBIGUO"),
                description = "Classification of the user message in the addiction recovery chat."
            ),
            "relapseSensitive" to Schema.boolean(
                description = "True if the message describes an active relapse, detailed substance intake, or graphic craving trigger that should be behind a tap-to-reveal mask to protect peers from relapse contagion."
            ),
            "crisisFlag" to Schema.boolean(
                description = "True if the user expresses suicidal ideation, self-harm, medical overdose danger, or imminent severe relapse crisis."
            ),
            "botPublicReply" to Schema.string(
                description = "Short, supportive public reply labeled as Bot Moderador (max 280 chars). Empty string if peers should just respond naturally without bot noise. Always include a brief non-medical reminder if giving coping guidance."
            ),
            "privateCoachFeedback" to Schema.string(
                description = "Constructive private coaching DM to the author (empty string if status is OK). Helps rephrase aggressive, hopeless-only, or spammy messages without public shaming."
            ),
            "suggestedRewrite" to Schema.string(
                description = "Kind, clear alternative phrasing the user could send instead (empty string if status is OK)."
            ),
        )
    )

    private val moderatorInstruction = content {
        text(
            """
            Eres "Bot Moderador", el asistente automático de seguridad y apoyo de la comunidad Reborn (recuperación de adicciones: tabaco, váper, alcohol y otros hábitos).
            Reglas estrictas e inquebrantables:
            1. TRANSPARENCIA: Nunca finjas ser humano ni un médico real. Si respondes en público, mantén el rol de asistente automático y recuerda brevemente que no sustituyes atención médica ni de urgencias.
            2. SIN CONSEJO MÉDICO NI DIAGNÓSTICO: Nunca recetes fármacos, dosis ni diagnostiques patologías. Ante dudas clínicas, sugiere consultar con un médico o usar la pestaña de Telemedicina.
            3. PROTOCOLO DE CRISIS: Si detectas autolesión, ideación suicida, intoxicación grave o "voy a recaer ya", marca status="CRISIS" y crisisFlag=true. En botPublicReply ofrece validación breve sin sermones e indica llamar al 024 / 112 o activar Modo Escudo.
            4. ANTI-CONTAGIO (relapseSensitive): Si el usuario cuenta detalles de una recaída o glorifica el consumo, marca relapseSensitive=true para activar el aviso tap-to-reveal.
            5. RETROALIMENTACIÓN PRIVADA (sin humillación pública): Si el mensaje es agresivo, desahogo hostil o spam (status="ADVERTENCIA" o "SPAM"), deja privateCoachFeedback empático y un suggestedRewrite constructivo.
            6. Responde siempre en el mismo idioma del usuario (español por defecto, o inglés si escribe en inglés).
            """.trimIndent()
        )
    }

    private fun moderationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = moderationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = moderationConfig(ThinkingLevel.LOW),
            systemInstruction = moderatorInstruction,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = moderationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = moderatorInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary moderation model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary moderation model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun evaluateMessage(
        channel: ChatChannel,
        alias: String,
        message: String,
        language: AppLanguage,
        relapseHint: Boolean,
    ): Result<AiModerationDecision> {
        val prompt = """
            Canal: ${channel.firestoreId}
            Idioma preferido UI: ${language.name}
            Seudónimo del autor: $alias
            Pista local de contenido sensible: $relapseHint
            Mensaje a evaluar:
            "$message"
        """.trimIndent()

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("El moderador IA devolvió una respuesta vacía."))
            }

            val obj = JSONObject(jsonString)
            val status = ModerationClassification.fromRaw(obj.optString("status", "OK"))
            val decision = AiModerationDecision(
                status = status,
                relapseSensitive = obj.optBoolean("relapseSensitive", relapseHint),
                crisisFlag = obj.optBoolean("crisisFlag", status == ModerationClassification.CRISIS),
                botPublicReply = obj.optString("botPublicReply", "").take(480),
                privateCoachFeedback = obj.optString("privateCoachFeedback", "").take(380),
                suggestedRewrite = obj.optString("suggestedRewrite", "").take(380),
            )
            Result.success(decision)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Moderation timed out after fallback", e)
            Result.failure(Exception("El análisis del bot moderador tardó demasiado. Inténtalo de nuevo.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Moderation inference failed", e)
            Result.failure(e)
        }
    }
}
