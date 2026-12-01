package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.utils.SecurityUtil
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val walletBalance: Long = 0L,
    val totalScore: Long = 0L,
    val gamesPlayed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LobbyEntry(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val targetUrl: String = "",
    val category: String = "Portal",
    val playCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class PortalFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: error("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user write." }
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                }
            }

    fun observeLobbyEntries(userId: String): Flow<List<LobbyEntry>> =
        db.collection(COLLECTION_USERS)
            .document(userId)
            .collection(COLLECTION_LOBBY_ENTRIES)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LobbyEntry::class.java, ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            val userDocRef = db.collection(COLLECTION_USERS).document(uid)
            val snapshot = userDocRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().take(80).ifBlank { "CV666 Player" }
                val safeEmail = email.trim().take(160)
                val initialProfile = UserProfile(
                    userId = uid,
                    displayName = safeName,
                    email = safeEmail,
                    walletBalance = INITIAL_WELCOME_COINS,
                    totalScore = 0L,
                    gamesPlayed = 0L,
                    createdAt = null,
                    updatedAt = null
                )
                userDocRef.set(initialProfile).await()

                val lobbyCollection = userDocRef.collection(COLLECTION_LOBBY_ENTRIES)
                val existingEntries = lobbyCollection.limit(1).get().await()
                if (existingEntries.isEmpty) {
                    val starterEntries = listOf(
                        LobbyEntry(
                            title = "CV666 Game Arena",
                            subtitle = "Play all featured games on cv666-portal.vercel.app",
                            targetUrl = DEFAULT_LOBBY_URL,
                            category = "Arcade",
                            playCount = 0L
                        ),
                        LobbyEntry(
                            title = "CV666 Mobile Login",
                            subtitle = "Direct mobile login portal endpoint",
                            targetUrl = "https://www.cv666.net/m/login",
                            category = "Portal",
                            playCount = 0L
                        ),
                        LobbyEntry(
                            title = "CV666 VIP Hub",
                            subtitle = "Fast access lounge on cv666-bdt.firebaseapp.com",
                            targetUrl = "https://cv666-bdt.firebaseapp.com",
                            category = "VIP",
                            playCount = 0L
                        )
                    )
                    starterEntries.forEach { entry ->
                        lobbyCollection.document().set(entry).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_USERS/$userId")
            Result.failure(e)
        }

    suspend fun addLobbyEntry(
        userId: String,
        title: String,
        subtitle: String,
        targetUrl: String,
        category: String
    ): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanSubtitle = subtitle.trim()
            val cleanUrl = targetUrl.trim()
            val cleanCategory = category.trim().ifBlank { "Arcade" }

            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 60) {
                "Title must be between 1 and 60 characters."
            }
            require(cleanSubtitle.length <= 140) {
                "Subtitle must be 140 characters or fewer."
            }
            require(SecurityUtil.isValidHttpsUrl(cleanUrl) && cleanUrl.length in 10..300) {
                "Enter a valid https:// URL."
            }
            require(cleanCategory.length in 1..32) {
                "Category must be between 1 and 32 characters."
            }

            val entry = LobbyEntry(
                title = cleanTitle,
                subtitle = cleanSubtitle,
                targetUrl = cleanUrl,
                category = cleanCategory,
                playCount = 0L,
                createdAt = null,
                updatedAt = null
            )
            db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_LOBBY_ENTRIES)
                .document()
                .set(entry)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.CREATE,
                "$COLLECTION_USERS/$userId/$COLLECTION_LOBBY_ENTRIES"
            )
            Result.failure(e)
        }

    suspend fun deleteLobbyEntry(userId: String, entryId: String): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID must not be blank." }
            db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_LOBBY_ENTRIES)
                .document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.DELETE,
                "$COLLECTION_USERS/$userId/$COLLECTION_LOBBY_ENTRIES/$entryId"
            )
            Result.failure(e)
        }

    suspend fun recordPortalLaunch(
        userId: String,
        entryId: String? = null,
        scoreIncrement: Long = 25L,
        coinReward: Long = 10L
    ): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to FieldValue.increment(coinReward),
                    "totalScore" to FieldValue.increment(scoreIncrement),
                    "gamesPlayed" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!entryId.isNullOrBlank()) {
                val entryRef = userRef.collection(COLLECTION_LOBBY_ENTRIES).document(entryId)
                batch.update(
                    entryRef,
                    mapOf(
                        "playCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_USERS/$userId")
            Result.failure(e)
        }

    suspend fun claimDailyBonus(userId: String): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            db.collection(COLLECTION_USERS)
                .document(uid)
                .update(
                    mapOf(
                        "walletBalance" to FieldValue.increment(DAILY_BONUS_COINS),
                        "totalScore" to FieldValue.increment(DAILY_BONUS_SCORE),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_USERS/$userId")
            Result.failure(e)
        }

    suspend fun recordArcadeGameResult(
        userId: String,
        coinsWon: Long,
        scoreEarned: Long
    ): Result<Unit> =
        try {
            val uid = requireUserId(userId)
            require(coinsWon in 0L..500L) { "Invalid coin reward range." }
            require(scoreEarned in 0L..500L) { "Invalid score reward range." }
            db.collection(COLLECTION_USERS)
                .document(uid)
                .update(
                    mapOf(
                        "walletBalance" to FieldValue.increment(coinsWon),
                        "totalScore" to FieldValue.increment(scoreEarned),
                        "gamesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_USERS/$userId")
            Result.failure(e)
        }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_LOBBY_ENTRIES = "lobbyEntries"
        const val DEFAULT_LOBBY_URL = "https://cv666-portal.vercel.app/"
        const val INITIAL_WELCOME_COINS = 100L
        const val DAILY_BONUS_COINS = 50L
        const val DAILY_BONUS_SCORE = 50L
    }
}
