package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    val userId: String = "",
    val displayName: String = "",
    val language: String = "ar",
    val darkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val tabletopMode: Boolean = true,
    val aiDifficulty: String = "medium",
    val totalWins: Long = 0L,
    val totalTournamentsWon: Long = 0L,
    val totalMatchesPlayed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHighScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameKey: String = "",
    val score: Long = 0L,
    val difficulty: String = "medium",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameKey: String = "",
    val playerCount: Long = 1L,
    val tournamentMatch: Boolean = false,
    val totalRounds: Long = 1L,
    val winnerLabel: String = "",
    val topScore: Long = 0L,
    val aiDifficulty: String = "medium",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}
