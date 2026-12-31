package com.example.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val allowedGameKeys = setOf(
        "snake",
        "sumo",
        "territory_paint",
        "tap_race",
        "table_hockey",
        "chicken_steal"
    )
    private val allowedDifficulties = setOf("easy", "medium", "hard")
    private val allowedLanguages = setOf("ar", "en")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserCloudProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserCloudProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeHighScores(userId: String): Flow<List<CloudHighScore>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/highScores"
        emitAll(
            db.collection("users").document(userId).collection("highScores")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudHighScore::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/matchHistory"
        emitAll(
            db.collection("users").document(userId).collection("matchHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        language: String,
        darkTheme: Boolean,
        soundEnabled: Boolean,
        tabletopMode: Boolean,
        aiDifficulty: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifEmpty { "Player" }.take(60)
                val safeLang = if (language in allowedLanguages) language else "ar"
                val safeDiff = if (aiDifficulty in allowedDifficulties) aiDifficulty else "medium"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "language" to safeLang,
                    "darkTheme" to darkTheme,
                    "soundEnabled" to soundEnabled,
                    "tabletopMode" to tabletopMode,
                    "aiDifficulty" to safeDiff,
                    "totalWins" to 0L,
                    "totalTournamentsWon" to 0L,
                    "totalMatchesPlayed" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existingName = existing.getString("displayName").orEmpty().trim()
                val incomingName = displayName.trim().take(60)
                if ((existingName.isBlank() || existingName == "Player") &&
                    incomingName.isNotBlank() && incomingName != "Player"
                ) {
                    docRef.update(
                        mapOf(
                            "displayName" to incomingName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        language: String? = null,
        darkTheme: Boolean? = null,
        soundEnabled: Boolean? = null,
        tabletopMode: Boolean? = null,
        aiDifficulty: String? = null,
        displayName: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (language != null && language in allowedLanguages) {
                updates["language"] = language
            }
            if (darkTheme != null) {
                updates["darkTheme"] = darkTheme
            }
            if (soundEnabled != null) {
                updates["soundEnabled"] = soundEnabled
            }
            if (tabletopMode != null) {
                updates["tabletopMode"] = tabletopMode
            }
            if (aiDifficulty != null && aiDifficulty in allowedDifficulties) {
                updates["aiDifficulty"] = aiDifficulty
            }
            if (displayName != null && displayName.trim().isNotEmpty()) {
                updates["displayName"] = displayName.trim().take(60)
            }
            if (updates.size > 1) {
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncHighScoreIfBetter(
        gameKey: String,
        score: Long,
        difficulty: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/highScores/$gameKey"
        return try {
            val uid = requireUserId()
            require(gameKey in allowedGameKeys) { "Invalid game key: $gameKey" }
            val safeScore = score.coerceIn(0L, 1_000_000L)
            val safeDiff = if (difficulty in allowedDifficulties) difficulty else "medium"
            val docRef = db.collection("users").document(uid)
                .collection("highScores").document(gameKey)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "gameKey" to gameKey,
                    "score" to safeScore,
                    "difficulty" to safeDiff,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val currentBest = existing.getLong("score") ?: 0L
                if (safeScore > currentBest) {
                    docRef.update(
                        mapOf(
                            "score" to safeScore,
                            "difficulty" to safeDiff,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatch(
        gameKey: String,
        playerCount: Int,
        tournamentMatch: Boolean,
        totalRounds: Int,
        winnerLabel: String,
        topScore: Long,
        aiDifficulty: String,
        incrementWins: Boolean,
        incrementTournamentWins: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matchHistory"
        return try {
            val uid = requireUserId()
            require(gameKey in allowedGameKeys || gameKey == "tournament") {
                "Invalid match game key: $gameKey"
            }
            val safeRounds = if (totalRounds in listOf(1, 3, 5)) totalRounds.toLong() else 1L
            val safePlayers = playerCount.coerceIn(1, 4).toLong()
            val safeWinner = winnerLabel.trim().ifEmpty { "Draw" }.take(40)
            val safeScore = topScore.coerceIn(0L, 1_000_000L)
            val safeDiff = if (aiDifficulty in allowedDifficulties) aiDifficulty else "medium"

            val docRef = db.collection("users").document(uid)
                .collection("matchHistory").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "gameKey" to gameKey,
                "playerCount" to safePlayers,
                "tournamentMatch" to tournamentMatch,
                "totalRounds" to safeRounds,
                "winnerLabel" to safeWinner,
                "topScore" to safeScore,
                "aiDifficulty" to safeDiff,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            val userRef = db.collection("users").document(uid)
            val statUpdates = mutableMapOf<String, Any>(
                "totalMatchesPlayed" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementWins) {
                statUpdates["totalWins"] = FieldValue.increment(1L)
            }
            if (incrementTournamentWins) {
                statUpdates["totalTournamentsWon"] = FieldValue.increment(1L)
            }
            userRef.update(statUpdates).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMatchRecord(matchId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matchHistory/$matchId"
        return try {
            val uid = requireUserId()
            require(matchId.isNotBlank()) { "Match ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("matchHistory").document(matchId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
