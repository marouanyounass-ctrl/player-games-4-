package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.firebase.CloudHighScore
import com.example.firebase.CloudUiState
import com.example.firebase.MatchRecord
import com.example.firebase.UserCloudProfile
import com.example.model.GameType
import com.example.model.LocalStrings
import com.example.ui.theme.ArcadeGold
import java.text.DateFormat
import java.util.Date

@Composable
fun CloudHistoryDialog(
    userEmail: String?,
    userDisplayName: String?,
    profileState: CloudUiState<UserCloudProfile?>,
    highScoresState: CloudUiState<List<CloudHighScore>>,
    matchHistoryState: CloudUiState<List<MatchRecord>>,
    onDeleteMatch: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val profile = (profileState as? CloudUiState.Success)?.data

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(2.dp, cs.primary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = s.cloudHistoryTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cloud_history_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.closeLabel,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Account Summary Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cs.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { null }
                                    ?: userDisplayName?.ifBlank { null }
                                    ?: "Player",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Stats Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CloudStatTile(
                        label = s.cloudStatsMatches,
                        value = (profile?.totalMatchesPlayed ?: 0L).toString(),
                        accent = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    CloudStatTile(
                        label = s.cloudStatsWins,
                        value = (profile?.totalWins ?: 0L).toString(),
                        accent = Color(0xFF00E676),
                        modifier = Modifier.weight(1f)
                    )
                    CloudStatTile(
                        label = s.cloudStatsCups,
                        value = (profile?.totalTournamentsWon ?: 0L).toString(),
                        accent = ArcadeGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Cloud High Scores Row
                if (highScoresState is CloudUiState.Success && highScoresState.data.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.cloudHighScoresTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurfaceVariant
                            )
                        }
                        val sorted = highScoresState.data.sortedByDescending { it.score }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            sorted.take(3).forEach { entry ->
                                val gameTitle = GameType.entries
                                    .firstOrNull { it.storageKey == entry.gameKey }
                                    ?.let { s.gameTitles[it] }
                                    ?: entry.gameKey
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.surfaceVariant.copy(alpha = 0.7f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = gameTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "★ ${entry.score}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ArcadeGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Match History List
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.cloudRecentMatchesTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                }

                when (matchHistoryState) {
                    is CloudUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = s.cloudLoading,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is CloudUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = matchHistoryState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is CloudUiState.Success -> {
                        if (matchHistoryState.data.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.cloudEmptyHistory,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(matchHistoryState.data, key = { it.id }) { record ->
                                    MatchHistoryRow(
                                        record = record,
                                        onDelete = { onDeleteMatch(record.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MatchHistoryRow(
    record: MatchRecord,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val title = if (record.tournamentMatch || record.gameKey == "tournament") {
        "${s.cloudTournamentBadge} (${record.totalRounds})"
    } else {
        GameType.entries.firstOrNull { it.storageKey == record.gameKey }
            ?.let { s.gameTitles[it] } ?: record.gameKey
    }
    val dateLabel = record.createdAt?.toDate()?.let { date: Date ->
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(date)
    }.orEmpty()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (record.tournamentMatch) Icons.Rounded.EmojiEvents else Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = if (record.tournamentMatch) ArcadeGold else cs.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$title • ${record.playerCount}P",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.winnerLabel} (${record.topScore})" + if (dateLabel.isNotBlank()) " • $dateLabel" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_match_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = s.cdDeleteMatch,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
