package com.example.cloud

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun todayBucket(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun thirtyDaysFromNowMillis(): Long =
        System.currentTimeMillis() + 30L * 86_400_000L

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile stream." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeBackups(userId: String): Flow<List<EncryptedBackup>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/backups"
        emitAll(
            db.collection("users").document(uid).collection("backups")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EncryptedBackup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAppointments(userId: String): Flow<List<TelemedAppointment>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/appointments"
        emitAll(
            db.collection("users").document(uid).collection("appointments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TelemedAppointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledAtMillis }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.cleanDays }
                }
                .logFirestoreErrors(OperationType.LIST, path)
        )
    }

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        requireUserId()
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path)
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        requireUserId()
        val path = "community_posts/$postId/comments"
        emitAll(
            db.collection("community_posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path)
        )
    }

    fun observeChannelMeta(channelId: String): Flow<ChatChannelMeta?> = flow {
        requireUserId()
        val path = "chats/$channelId"
        emitAll(
            db.collection("chats").document(channelId)
                .snapshots()
                .map { snap -> snap.toObject(ChatChannelMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path)
        )
    }

    fun observeChatMessages(channelId: String): Flow<List<ChatMessage>> = flow {
        requireUserId()
        val path = "chats/$channelId/messages"
        emitAll(
            db.collection("chats").document(channelId).collection("messages")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMillis == 0L || it.expiresAtMillis >= now }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path)
        )
    }

    fun observeBotDms(userId: String): Flow<List<BotPrivateFeedback>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/bot_dms"
        emitAll(
            db.collection("users").document(uid).collection("bot_dms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BotPrivateFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.acknowledged }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeRateLimit(userId: String): Flow<ChatRateLimit?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "chat_ratios/$uid"
        emitAll(
            db.collection("chat_ratios").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(ChatRateLimit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun ensureChannelSeeded(channel: ChatChannel): Result<Unit> {
        val path = "chats/${channel.firestoreId}"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("chats").document(channel.firestoreId)
            val snap = chatRef.get().await()
            if (!snap.exists()) {
                val meta = mapOf(
                    "channelId" to channel.firestoreId,
                    "weeklyChallengeEs" to channel.weeklyChallengeEs,
                    "weeklyChallengeEn" to channel.weeklyChallengeEn,
                    "welcomeRuleEs" to channel.welcomeRuleEs,
                    "welcomeRuleEn" to channel.welcomeRuleEn,
                    "pollQuestionEs" to "¿Hoy te sentiste acompañado en la tribu?",
                    "pollQuestionEn" to "Did you feel supported by the tribe today?",
                    "pollHappyCount" to 0L,
                    "pollNeutralCount" to 0L,
                    "pollLowCount" to 0L,
                    "visibility" to "public",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                chatRef.set(meta).await()
            }
            val existingMessages = chatRef.collection("messages")
                .whereEqualTo("visibility", "public")
                .limit(1)
                .get()
                .await()
            if (existingMessages.isEmpty) {
                val welcomeId = "welcome_${channel.firestoreId}"
                val welcomeRef = chatRef.collection("messages").document(welcomeId)
                if (!welcomeRef.get().await().exists()) {
                    val welcomeMsg = mapOf(
                        "channelId" to channel.firestoreId,
                        "authorId" to uid,
                        "authorAlias" to "Bot Moderador",
                        "senderRole" to "bot",
                        "botMessage" to true,
                        "content" to "${channel.welcomeRuleEs}\n\n${channel.weeklyChallengeEs}",
                        "relapseSensitive" to false,
                        "crisisFlag" to false,
                        "moderationStatus" to "BOT_INFO",
                        "supportCount" to 0L,
                        "visibility" to "public",
                        "expiresAtMillis" to thirtyDaysFromNowMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    welcomeRef.set(welcomeMsg).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessageWithRateLimit(
        channel: ChatChannel,
        alias: String,
        content: String,
        relapseSensitive: Boolean,
        crisisFlag: Boolean,
        moderationStatus: ModerationClassification,
        replyToAlias: String? = null,
        muteMinutesOnAbuse: Int = 0,
    ): Result<String> {
        val path = "chats/${channel.firestoreId}/messages"
        return try {
            val uid = requireUserId()
            val safeAlias = alias.trim().ifEmpty { "Fénix" }.take(30).let { if (it.length < 2) "${it}_1" else it }
            val safeContent = content.trim().take(500)
            require(safeContent.isNotEmpty()) { "Mensaje vacío." }

            val ratioRef = db.collection("chat_ratios").document(uid)
            val ratioSnap = ratioRef.get().await()
            val bucket = todayBucket()
            val nowMs = System.currentTimeMillis()
            val muteUntil = if (muteMinutesOnAbuse > 0) nowMs + muteMinutesOnAbuse * 60_000L else 0L

            if (ratioSnap.exists()) {
                val existingMutedUntil = ratioSnap.getLong("mutedUntilMillis") ?: 0L
                if (existingMutedUntil > nowMs) {
                    val mins = ((existingMutedUntil - nowMs) / 60_000L).coerceAtLeast(1L)
                    return Result.failure(IllegalStateException("Sala en pausa temporal ($mins min) para cuidar la convivencia."))
                }
                val existingBucket = ratioSnap.getString("dayBucket") ?: ""
                val existingCount = ratioSnap.getLong("messagesTodayCount") ?: 0L
                if (existingBucket == bucket && existingCount >= 50L) {
                    return Result.failure(IllegalStateException("Has alcanzado el límite diario de 50 mensajes en la sala."))
                }
            }

            val msgRef = db.collection("chats").document(channel.firestoreId).collection("messages").document()
            val msgMap = mutableMapOf<String, Any>(
                "channelId" to channel.firestoreId,
                "authorId" to uid,
                "authorAlias" to safeAlias,
                "senderRole" to "user",
                "botMessage" to false,
                "content" to safeContent,
                "relapseSensitive" to relapseSensitive,
                "crisisFlag" to crisisFlag,
                "moderationStatus" to moderationStatus.name,
                "supportCount" to 0L,
                "visibility" to "public",
                "expiresAtMillis" to thirtyDaysFromNowMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            replyToAlias?.trim()?.take(30)?.takeIf { it.isNotEmpty() }?.let {
                msgMap["replyToAlias"] = it
            }

            db.runBatch { batch ->
                if (!ratioSnap.exists()) {
                    batch.set(
                        ratioRef,
                        mapOf(
                            "userId" to uid,
                            "dayBucket" to bucket,
                            "messagesTodayCount" to 1L,
                            "mutedUntilMillis" to muteUntil,
                            "lastSentAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    val existingBucket = ratioSnap.getString("dayBucket") ?: ""
                    val nextCount = if (existingBucket == bucket) {
                        (ratioSnap.getLong("messagesTodayCount") ?: 0L) + 1L
                    } else {
                        1L
                    }
                    batch.update(
                        ratioRef,
                        mapOf(
                            "dayBucket" to bucket,
                            "messagesTodayCount" to nextCount,
                            "mutedUntilMillis" to muteUntil,
                            "lastSentAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.set(msgRef, msgMap)
            }.await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postBotMessage(
        channel: ChatChannel,
        content: String,
        crisisFlag: Boolean,
        moderationStatus: String = if (crisisFlag) "CRISIS_ALERT" else "BOT_INFO",
    ): Result<Unit> {
        val path = "chats/${channel.firestoreId}/messages"
        return try {
            val uid = requireUserId()
            val safeContent = content.trim().take(500)
            if (safeContent.isEmpty()) return Result.success(Unit)
            val botRef = db.collection("chats").document(channel.firestoreId).collection("messages").document()
            val payload = mapOf(
                "channelId" to channel.firestoreId,
                "authorId" to uid,
                "authorAlias" to "Bot Moderador",
                "senderRole" to "bot",
                "botMessage" to true,
                "content" to safeContent,
                "relapseSensitive" to false,
                "crisisFlag" to crisisFlag,
                "moderationStatus" to moderationStatus,
                "supportCount" to 0L,
                "visibility" to "public",
                "expiresAtMillis" to thirtyDaysFromNowMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            botRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendBotPrivateFeedback(
        channel: ChatChannel,
        originalExcerpt: String,
        classification: ModerationClassification,
        feedbackMessage: String,
        suggestedRewrite: String,
    ): Result<Unit> {
        val path = "users/bot_dms"
        return try {
            val uid = requireUserId()
            val dmRef = db.collection("users").document(uid).collection("bot_dms").document()
            val payload = mapOf(
                "userId" to uid,
                "channelId" to channel.firestoreId,
                "originalExcerpt" to originalExcerpt.trim().take(200).ifEmpty { "-" },
                "classification" to classification.name.let { if (it in listOf("ADVERTENCIA", "SPAM", "AMBIGUO", "OK")) it else "ADVERTENCIA" },
                "feedbackMessage" to feedbackMessage.trim().take(400).ifEmpty { "Revisa tu mensaje para que sea más constructivo." },
                "suggestedRewrite" to suggestedRewrite.trim().take(400).ifEmpty { "Estoy pasando un momento difícil y me vendría bien apoyo." },
                "acknowledged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            dmRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeBotDm(dmId: String): Result<Unit> {
        val path = "users/bot_dms/$dmId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("bot_dms").document(dmId)
                .update("acknowledged", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun flagMessageForReview(
        channelId: String,
        messageId: String,
        authorId: String,
        reason: String,
        excerpt: String,
    ): Result<Unit> {
        val path = "moderation_queue"
        return try {
            val uid = requireUserId()
            val safeReason = if (reason in listOf("ADVERTENCIA", "SPAM", "AMBIGUO", "USER_REPORT")) reason else "USER_REPORT"
            val docRef = db.collection("moderation_queue").document()
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "authorId" to authorId.take(128).ifEmpty { uid },
                    "channelId" to channelId,
                    "messageId" to messageId,
                    "reason" to safeReason,
                    "excerpt" to excerpt.trim().take(300).ifEmpty { "-" },
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCrisisEvent(
        channelId: String,
        alias: String,
        severity: String,
        botActionTaken: String,
    ): Result<String> {
        val path = "crisis_events"
        return try {
            val uid = requireUserId()
            val safeAlias = alias.trim().ifEmpty { "Fénix" }.take(30).let { if (it.length < 2) "${it}_1" else it }
            val safeSeverity = if (severity in listOf("high", "critical")) severity else "high"
            val docRef = db.collection("crisis_events").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "channelId" to channelId,
                    "alias" to safeAlias,
                    "severity" to safeSeverity,
                    "botActionTaken" to botActionTaken.trim().take(300).ifEmpty { "Protocolo 024/112 + Escudo SOS" },
                    "helplineShown" to true,
                    "shieldSuggested" to true,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun supportChatMessage(channelId: String, messageId: String): Result<Boolean> {
        val path = "chats/$channelId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val msgRef = db.collection("chats").document(channelId).collection("messages").document(messageId)
            val supportRef = msgRef.collection("supports").document(uid)
            if (supportRef.get().await().exists()) {
                return Result.success(false)
            }
            db.runBatch { batch ->
                batch.set(
                    supportRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    msgRef,
                    mapOf(
                        "supportCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun voteChannelPoll(channelId: String, choice: String): Result<Boolean> {
        val path = "chats/$channelId"
        return try {
            val uid = requireUserId()
            require(choice in listOf("happy", "neutral", "low"))
            val chatRef = db.collection("chats").document(channelId)
            val voteRef = chatRef.collection("poll_votes").document(uid)
            if (voteRef.get().await().exists()) {
                return Result.success(false)
            }
            val fieldToInc = when (choice) {
                "happy" -> "pollHappyCount"
                "neutral" -> "pollNeutralCount"
                else -> "pollLowCount"
            }
            db.runBatch { batch ->
                batch.set(
                    voteRef,
                    mapOf(
                        "userId" to uid,
                        "choice" to choice,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    chatRef,
                    mapOf(
                        fieldToInc to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(
        displayName: String,
        email: String?,
        addictionType: AddictionType,
        dailyUnits: Int,
        dailyCostEur: Double,
        startDateMillis: Long,
        cleanDays: Int,
        currentStreak: Int,
        bestStreak: Int,
        unlockedBadges: List<String>,
        notificationsEnabled: Boolean,
        reminderHour: Int,
        onboardingCompleted: Boolean,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifEmpty { "Fénix" }.take(50).let {
                if (it.length < 2) "${it}_1" else it
            }
            val safeAlias = safeName.take(30)
            val safeUnits = dailyUnits.coerceIn(0, 200).toLong()
            val safeCost = dailyCostEur.coerceIn(0.0, 500.0)
            val safeStart = startDateMillis.coerceAtLeast(1L)
            val safeClean = cleanDays.coerceIn(0, 36500).toLong()
            val safeStreak = currentStreak.coerceIn(0, 36500).toLong()
            val safeBest = bestStreak.coerceIn(safeStreak.toInt(), 36500).toLong()
            val stage = TreeStage.forCleanDays(safeClean.toInt()).name
            val safeBadges = unlockedBadges.take(20)
            val safeHour = reminderHour.coerceIn(0, 23).toLong()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existing = userRef.get().await()

            if (!existing.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(120),
                    "addictionType" to addictionType.name,
                    "dailyUnits" to safeUnits,
                    "dailyCostEur" to safeCost,
                    "startDateMillis" to safeStart,
                    "cleanDays" to safeClean,
                    "currentStreak" to safeStreak,
                    "bestStreak" to safeBest,
                    "treeStage" to stage,
                    "unlockedBadges" to safeBadges,
                    "notificationsEnabled" to notificationsEnabled,
                    "reminderHour" to safeHour,
                    "onboardingCompleted" to onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                userRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to safeName,
                    "email" to email?.take(120),
                    "addictionType" to addictionType.name,
                    "dailyUnits" to safeUnits,
                    "dailyCostEur" to safeCost,
                    "startDateMillis" to safeStart,
                    "cleanDays" to safeClean,
                    "currentStreak" to safeStreak,
                    "bestStreak" to safeBest,
                    "treeStage" to stage,
                    "unlockedBadges" to safeBadges,
                    "notificationsEnabled" to notificationsEnabled,
                    "reminderHour" to safeHour,
                    "onboardingCompleted" to onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                userRef.update(updateMap).await()
            }

            val lbRef = db.collection("leaderboard").document(uid)
            val lbMap = mapOf(
                "userId" to uid,
                "alias" to safeAlias,
                "addictionType" to addictionType.name,
                "cleanDays" to safeClean,
                "currentStreak" to safeStreak,
                "treeStage" to stage,
                "badgesCount" to safeBadges.size.toLong(),
                "visibility" to "public",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            lbRef.set(lbMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadEncryptedBackup(
        encryptedPayload: String,
        ivBase64: String,
        entryCount: Int,
    ): Result<Unit> {
        var path = "users/backups"
        return try {
            val uid = requireUserId()
            require(encryptedPayload.isNotEmpty() && encryptedPayload.length <= 50000) { "Backup size invalid" }
            val docRef = db.collection("users").document(uid).collection("backups").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "encryptedPayload" to encryptedPayload,
                "ivBase64" to ivBase64.take(120),
                "entryCount" to entryCount.coerceIn(0, 10000).toLong(),
                "deviceLabel" to "${Build.MANUFACTURER} ${Build.MODEL}".take(80).ifBlank { "Android" },
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun scheduleAppointment(
        specialistName: String,
        specialty: String,
        scheduledAtMillis: Long,
        durationMinutes: Int = 30,
    ): Result<Unit> {
        var path = "users/appointments"
        return try {
            val uid = requireUserId()
            val safeName = specialistName.trim().take(80)
            val safeSpec = specialty.trim().take(80)
            require(safeName.length >= 2 && safeSpec.length >= 2) { "Specialist info invalid" }
            val channel = "reborn-${UUID.randomUUID().toString().take(8)}"
            val docRef = db.collection("users").document(uid).collection("appointments").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "specialistName" to safeName,
                "specialty" to safeSpec,
                "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(1L),
                "durationMinutes" to durationMinutes.coerceIn(10, 120).toLong(),
                "channelName" to channel,
                "e2eeEnabled" to true,
                "status" to "scheduled",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(appointmentId: String, status: String): Result<Unit> {
        var path = "users/appointments"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank())
            require(status in listOf("completed", "cancelled"))
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCommunityPost(
        alias: String,
        category: PostCategory,
        title: String,
        content: String,
    ): Result<Unit> {
        var path = "community_posts"
        return try {
            val uid = requireUserId()
            val safeAlias = alias.trim().ifEmpty { "Fénix" }.take(30).let { if (it.length < 2) "${it}_1" else it }
            val safeTitle = title.trim().take(100)
            val safeContent = content.trim().take(1000)
            require(safeTitle.length >= 3 && safeContent.length >= 3) { "Título y contenido deben tener al menos 3 caracteres" }
            val docRef = db.collection("community_posts").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorAlias" to safeAlias,
                "category" to category.name,
                "title" to safeTitle,
                "content" to safeContent,
                "visibility" to "public",
                "supportCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // Bug #14 fix: atomic single-vote dedup via community_posts/{postId}/supports/{uid}
    suspend fun supportPost(postId: String): Result<Boolean> {
        var path = "community_posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank())
            val docRef = db.collection("community_posts").document(postId)
            val supportRef = docRef.collection("supports").document(uid)
            path = docRef.path
            if (supportRef.get().await().exists()) {
                return Result.success(false)
            }
            db.runBatch { batch ->
                batch.set(
                    supportRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    docRef,
                    mapOf(
                        "supportCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, alias: String, content: String): Result<Unit> {
        var path = "community_posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val safeAlias = alias.trim().ifEmpty { "Fénix" }.take(30).let { if (it.length < 2) "${it}_1" else it }
            val safeContent = content.trim().take(500)
            require(postId.isNotBlank() && safeContent.isNotEmpty())
            val postRef = db.collection("community_posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path
            val commentPayload = mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorAlias" to safeAlias,
                "content" to safeContent,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.runBatch { batch ->
                batch.set(commentRef, commentPayload)
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudData(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val backups = userRef.collection("backups").get().await()
            for (doc in backups.documents) doc.reference.delete().await()
            val appts = userRef.collection("appointments").get().await()
            for (doc in appts.documents) doc.reference.delete().await()
            val botDms = userRef.collection("bot_dms").get().await()
            for (doc in botDms.documents) doc.reference.delete().await()
            runCatching { db.collection("chat_ratios").document(uid).delete().await() }
            db.collection("leaderboard").document(uid).delete().await()
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
