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

            // Sync pseudonymous ranking entry (never stores email)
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

    suspend fun supportPost(postId: String): Result<Unit> {
        var path = "community_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            val docRef = db.collection("community_posts").document(postId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "supportCount" to FieldValue.increment(1L),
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
            commentRef.set(commentPayload).await()
            postRef.update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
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
