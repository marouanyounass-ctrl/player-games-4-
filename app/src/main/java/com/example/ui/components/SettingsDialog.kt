package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AiDifficulty
import com.example.model.AppLanguage
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.ui.theme.ArcadeGold

@Composable
fun SettingsDialog(
    language: AppLanguage,
    isDarkTheme: Boolean,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    vibrationEnabled: Boolean,
    aiDifficulty: AiDifficulty,
    customPlayerNames: Map<PlayerId, String>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (Boolean) -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
    onPlayerNameChange: (PlayerId, String) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    userDisplayName: String? = null,
    userEmail: String? = null,
    isGuest: Boolean = false,
    onRequestSignIn: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(2.dp, cs.primary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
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
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = s.settingsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("settings_close_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.closeLabel,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Language selector (Arabic / English)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.languageLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsOptionPill(
                            label = s.arabicOption,
                            selected = language == AppLanguage.AR,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_ar"),
                            onClick = { onSelectLanguage(AppLanguage.AR) }
                        )
                        SettingsOptionPill(
                            label = s.englishOption,
                            selected = language == AppLanguage.EN,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_en"),
                            onClick = { onSelectLanguage(AppLanguage.EN) }
                        )
                    }
                }

                // Theme selector (Dark / Light)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = if (isDarkTheme) ArcadeGold else cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.themeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsOptionPill(
                            label = s.darkModeOption,
                            selected = isDarkTheme,
                            icon = Icons.Rounded.DarkMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_dark"),
                            onClick = { onSelectTheme(true) }
                        )
                        SettingsOptionPill(
                            label = s.lightModeOption,
                            selected = !isDarkTheme,
                            icon = Icons.Rounded.LightMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_light"),
                            onClick = { onSelectTheme(false) }
                        )
                    }
                }

                // AI Difficulty selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.aiDifficultyLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiDifficulty.entries.forEach { diff ->
                            val accent = when (diff) {
                                AiDifficulty.EASY -> Color(0xFF00E676)
                                AiDifficulty.MEDIUM -> Color(0xFFFFCA28)
                                AiDifficulty.HARD -> Color(0xFFFF4D6D)
                            }
                            SettingsOptionPill(
                                label = s.difficultyLabel(diff),
                                selected = aiDifficulty == diff,
                                selectedColor = accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_diff_${diff.storageKey}"),
                                onClick = { onSelectAiDifficulty(diff) }
                            )
                        }
                    }
                }

                // Clean Custom Player Names section (colors & hats moved to AccessoriesDialog!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.playerNamesLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }

                    PlayerId.entries.forEach { id ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(id.color)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            OutlinedTextField(
                                value = customPlayerNames[id].orEmpty(),
                                onValueChange = { onPlayerNameChange(id, it) },
                                placeholder = {
                                    Text(
                                        text = s.playerSlotPlaceholder[id].orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.Bold
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = id.color,
                                    unfocusedBorderColor = cs.outline,
                                    cursorColor = id.color
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_player_name_${id.index + 1}")
                            )
                        }
                    }
                }

                // Sound Effects toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleSound() }
                        .testTag("settings_sound_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                                else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = if (soundEnabled) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = s.soundLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        Text(
                            text = if (soundEnabled) s.soundOn else s.soundOff,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (soundEnabled) cs.primary else cs.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Background Music toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleMusic() }
                        .testTag("settings_music_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (musicEnabled) Icons.Rounded.MusicNote
                                else Icons.Rounded.MusicOff,
                                contentDescription = null,
                                tint = if (musicEnabled) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = s.musicLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        Text(
                            text = if (musicEnabled) s.musicOn else s.musicOff,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (musicEnabled) cs.primary else cs.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Vibration toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleVibration() }
                        .testTag("settings_vibration_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = null,
                                tint = if (vibrationEnabled) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = s.vibrationLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        Text(
                            text = if (vibrationEnabled) s.vibrationOn else s.vibrationOff,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (vibrationEnabled) cs.primary else cs.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Google Account & Sign Out (or Guest prompt to Sign In)
                if (isGuest && onRequestSignIn != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceVariant,
                        border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.guestModeLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = s.guestSignInPrompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ArcadeGold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRequestSignIn() }
                                    .testTag("settings_sign_in_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF070914),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = s.signInWithGoogle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF070914),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else if (onSignOut != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceVariant,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userDisplayName?.ifBlank { null } ?: s.accountSectionTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!userEmail.isNullOrBlank()) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = s.cloudSyncedLabel,
                                    tint = Color(0xFF00E676),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.errorContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, cs.error.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSignOut() }
                                    .testTag("settings_sign_out_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = cs.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = s.signOutLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onErrorContainer,
                                        fontWeight = FontWeight.Bold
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
private fun SettingsOptionPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fill = if (selected) (selectedColor ?: cs.primary) else cs.surfaceVariant
    val fg = if (selected) {
        if (selectedColor != null) Color(0xFF070914) else cs.onPrimary
    } else cs.onSurface

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(fill)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) fill else cs.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) fg else cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
