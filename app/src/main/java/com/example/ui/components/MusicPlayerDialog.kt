package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.audio.MusicTrackId
import com.example.model.LocalStrings
import com.example.ui.theme.ArcadeGold

@Composable
fun MusicPlayerDialog(
    isPlaying: Boolean,
    volume: Float,
    currentTrack: MusicTrackId,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (MusicTrackId) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(2.dp, ArcadeGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = s.musicTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.closeLabel,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Playback controls & live volume
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) ArcadeGold else cs.surface)
                                    .border(1.5.dp, ArcadeGold, CircleShape)
                                    .clickable { onTogglePlayPause() }
                                    .testTag("music_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = s.cdMusic,
                                    tint = if (isPlaying) cs.background else ArcadeGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${currentTrack.number}. ${s.trackTitle(currentTrack)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(volume * 100).toInt()}% · ${if (isPlaying) s.musicPlaying else s.musicPaused}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onSkipNext,
                                modifier = Modifier.testTag("music_next_track_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = s.actionNextGame,
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Slider(
                            value = volume,
                            onValueChange = onVolumeChange,
                            colors = SliderDefaults.colors(
                                thumbColor = ArcadeGold,
                                activeTrackColor = ArcadeGold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 3 Original Code-Generated Tracks (1 -> 2 -> 3 -> 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusicTrackId.entries.forEach { track ->
                        val isSelected = track == currentTrack
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) ArcadeGold.copy(alpha = 0.16f) else cs.surfaceVariant,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) ArcadeGold else cs.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTrack(track) }
                                .testTag("music_track_${track.number}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = if (isSelected) ArcadeGold else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "${track.number}. ${s.trackTitle(track)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.bpm} BPM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = s.musicLoopNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
