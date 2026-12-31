package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.HockeyAccessory
import com.example.model.HockeyStyle
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.PaintAccessory
import com.example.model.PaintStyle
import com.example.model.PlayerId
import com.example.model.RaceStyle
import com.example.model.RaceVehicleType
import com.example.model.SnakeAccessory
import com.example.model.SnakeColorOption
import com.example.model.SnakePattern
import com.example.model.SnakeStyle
import com.example.model.SumoAccessory
import com.example.model.SumoStyle
import com.example.model.defaultHockeyStyles
import com.example.model.defaultPaintStyles
import com.example.model.defaultRaceStyles
import com.example.model.defaultSnakeStyles
import com.example.model.defaultSumoStyles
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.DodgeAccent
import com.example.ui.theme.GemAccent
import com.example.ui.theme.HockeyAccent
import com.example.ui.theme.SnakeAccent
import com.example.ui.theme.SumoAccent

@Composable
fun AccessoriesDialog(
    snakeStyles: Map<PlayerId, SnakeStyle>,
    sumoStyles: Map<PlayerId, SumoStyle>,
    raceStyles: Map<PlayerId, RaceStyle>,
    paintStyles: Map<PlayerId, PaintStyle>,
    hockeyStyles: Map<PlayerId, HockeyStyle>,
    onSelectSnakeColor: (PlayerId, SnakeColorOption) -> Unit,
    onSelectSnakePattern: (PlayerId, SnakePattern) -> Unit,
    onSelectSnakeAccessory: (PlayerId, SnakeAccessory) -> Unit,
    onSelectSumoColor: (PlayerId, SnakeColorOption) -> Unit,
    onSelectSumoAccessory: (PlayerId, SumoAccessory) -> Unit,
    onSelectRaceColor: (PlayerId, SnakeColorOption) -> Unit,
    onSelectRaceVehicle: (PlayerId, RaceVehicleType) -> Unit,
    onSelectPaintColor: (PlayerId, SnakeColorOption) -> Unit,
    onSelectPaintAccessory: (PlayerId, PaintAccessory) -> Unit,
    onSelectHockeyColor: (PlayerId, SnakeColorOption) -> Unit,
    onSelectHockeyAccessory: (PlayerId, HockeyAccessory) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val customNames = LocalPlayerNames.current
    val snakeDefaults = defaultSnakeStyles()
    val sumoDefaults = defaultSumoStyles()
    val raceDefaults = defaultRaceStyles()
    val paintDefaults = defaultPaintStyles()
    val hockeyDefaults = defaultHockeyStyles()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Snake, 1=Sumo, 2=Race, 3=Paint, 4=Hockey

    val activeAccent = when (selectedTab) {
        0 -> SnakeAccent
        1 -> SumoAccent
        2 -> DodgeAccent
        3 -> GemAccent
        else -> HockeyAccent
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(width = 2.dp, color = activeAccent.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Text(text = "🎭", fontSize = 24.sp)
                        Text(
                            text = s.accessoriesTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("accessories_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.closeLabel,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Scrollable 5-game tab bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TabPill("🐍", s.tabSnake, selectedTab == 0, SnakeAccent, Modifier.testTag("accessories_tab_snake")) { selectedTab = 0 }
                        TabPill("🥋", s.tabSumo, selectedTab == 1, SumoAccent, Modifier.testTag("accessories_tab_sumo")) { selectedTab = 1 }
                        TabPill("🏎️", s.tabRace, selectedTab == 2, DodgeAccent, Modifier.testTag("accessories_tab_race")) { selectedTab = 2 }
                        TabPill("🎨", s.tabPaint, selectedTab == 3, GemAccent, Modifier.testTag("accessories_tab_paint")) { selectedTab = 3 }
                        TabPill("🏒", s.tabHockey, selectedTab == 4, HockeyAccent, Modifier.testTag("accessories_tab_hockey")) { selectedTab = 4 }
                    }
                }

                // Scrollable per-player customization cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> PlayerId.entries.forEach { id ->
                            val style = snakeStyles[id] ?: snakeDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(borderColor = style.color.color) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SnakeHeadPreview(
                                        style = style,
                                        size = 58.dp,
                                        modifier = Modifier.testTag("acc_snake_preview_p${id.index + 1}")
                                    )
                                    CardHeaderText(
                                        title = playerName,
                                        subtitle = "${s.patternLabels[style.pattern].orEmpty()} • ${s.accessoryLabels[style.accessory].orEmpty()}"
                                    )
                                }
                                SectionCaption(s.colorLabel)
                                ColorSwatchRow(style.color, "acc_snake_color_p${id.index + 1}") { onSelectSnakeColor(id, it) }
                                SectionCaption(s.patternLabel)
                                ChipScrollRow {
                                    SnakePattern.entries.forEach { pat ->
                                        ChoiceChipPill(
                                            label = s.patternLabels[pat].orEmpty(),
                                            selected = style.pattern == pat,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_snake_pat_p${id.index + 1}_${pat.storageKey}"),
                                            onClick = { onSelectSnakePattern(id, pat) }
                                        )
                                    }
                                }
                                SectionCaption(s.accessoryLabel)
                                ChipScrollRow {
                                    SnakeAccessory.entries.forEach { acc ->
                                        ChoiceChipPill(
                                            label = s.accessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_snake_acc_p${id.index + 1}_${acc.storageKey}"),
                                            onClick = { onSelectSnakeAccessory(id, acc) }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> PlayerId.entries.forEach { id ->
                            val style = sumoStyles[id] ?: sumoDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(borderColor = style.color.color) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SumoWrestlerPreview(
                                        style = style,
                                        size = 62.dp,
                                        modifier = Modifier.testTag("acc_sumo_preview_p${id.index + 1}")
                                    )
                                    CardHeaderText(
                                        title = playerName,
                                        subtitle = s.sumoAccessoryLabels[style.accessory].orEmpty()
                                    )
                                }
                                SectionCaption(s.sumoColorLabel)
                                ColorSwatchRow(style.color, "acc_sumo_color_p${id.index + 1}") { onSelectSumoColor(id, it) }
                                SectionCaption(s.sumoAccessoryLabel)
                                ChipScrollRow {
                                    SumoAccessory.entries.forEach { acc ->
                                        ChoiceChipPill(
                                            label = s.sumoAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_sumo_acc_p${id.index + 1}_${acc.storageKey}"),
                                            onClick = { onSelectSumoAccessory(id, acc) }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> PlayerId.entries.forEach { id ->
                            val style = raceStyles[id] ?: raceDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(borderColor = style.color.color) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RaceVehiclePreview(
                                        style = style,
                                        modifier = Modifier.testTag("acc_race_preview_p${id.index + 1}")
                                    )
                                    CardHeaderText(
                                        title = playerName,
                                        subtitle = s.raceVehicleLabels[style.vehicle].orEmpty()
                                    )
                                }
                                SectionCaption(s.colorLabel)
                                ColorSwatchRow(style.color, "acc_race_color_p${id.index + 1}") { onSelectRaceColor(id, it) }
                                SectionCaption(s.raceVehicleLabel)
                                ChipScrollRow {
                                    RaceVehicleType.entries.forEach { veh ->
                                        ChoiceChipPill(
                                            label = s.raceVehicleLabels[veh].orEmpty(),
                                            selected = style.vehicle == veh,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_race_veh_p${id.index + 1}_${veh.storageKey}"),
                                            onClick = { onSelectRaceVehicle(id, veh) }
                                        )
                                    }
                                }
                            }
                        }

                        3 -> PlayerId.entries.forEach { id ->
                            val style = paintStyles[id] ?: paintDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(borderColor = style.color.color) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PaintAvatarPreview(
                                        style = style,
                                        size = 58.dp,
                                        modifier = Modifier.testTag("acc_paint_preview_p${id.index + 1}")
                                    )
                                    CardHeaderText(
                                        title = playerName,
                                        subtitle = s.paintAccessoryLabels[style.accessory].orEmpty()
                                    )
                                }
                                SectionCaption(s.colorLabel)
                                ColorSwatchRow(style.color, "acc_paint_color_p${id.index + 1}") { onSelectPaintColor(id, it) }
                                SectionCaption(s.accessoryLabel)
                                ChipScrollRow {
                                    PaintAccessory.entries.forEach { acc ->
                                        ChoiceChipPill(
                                            label = s.paintAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_paint_acc_p${id.index + 1}_${acc.storageKey}"),
                                            onClick = { onSelectPaintAccessory(id, acc) }
                                        )
                                    }
                                }
                            }
                        }

                        else -> PlayerId.entries.forEach { id ->
                            val style = hockeyStyles[id] ?: hockeyDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(borderColor = style.color.color) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HockeyPlayerPreview(
                                        style = style,
                                        size = 58.dp,
                                        modifier = Modifier.testTag("acc_hockey_preview_p${id.index + 1}")
                                    )
                                    CardHeaderText(
                                        title = playerName,
                                        subtitle = s.hockeyAccessoryLabels[style.accessory].orEmpty()
                                    )
                                }
                                SectionCaption(s.colorLabel)
                                ColorSwatchRow(style.color, "acc_hockey_color_p${id.index + 1}") { onSelectHockeyColor(id, it) }
                                SectionCaption(s.accessoryLabel)
                                ChipScrollRow {
                                    HockeyAccessory.entries.forEach { acc ->
                                        ChoiceChipPill(
                                            label = s.hockeyAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            selectedBg = style.color.color,
                                            modifier = Modifier.testTag("acc_hockey_acc_p${id.index + 1}_${acc.storageKey}"),
                                            onClick = { onSelectHockeyAccessory(id, acc) }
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
}

@Composable
private fun PlayerStyleCard(
    borderColor: Color,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.3.dp, borderColor.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun CardHeaderText(title: String, subtitle: String) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun ChipScrollRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        content()
    }
}

@Composable
private fun TabPill(
    emoji: String,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 17.sp)
            Text(
                text = " $label",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ArcadeBgDeep else cs.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun ColorSwatchRow(
    selected: SnakeColorOption,
    tagPrefix: String,
    onSelect: (SnakeColorOption) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SnakeColorOption.entries.forEach { colorOpt ->
            val isSelected = selected == colorOpt
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colorOpt.color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) Color.White else cs.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelect(colorOpt) }
                    .testTag("${tagPrefix}_${colorOpt.storageKey}"),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = ArcadeBgDeep,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) selectedBg else cs.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) Color.White.copy(alpha = 0.85f) else cs.outline
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 13.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ArcadeBgDeep else cs.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
