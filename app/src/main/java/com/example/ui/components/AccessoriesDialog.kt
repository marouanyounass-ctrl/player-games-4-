package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.DodgeAccent
import com.example.ui.theme.GemAccent
import com.example.ui.theme.HockeyAccent
import com.example.ui.theme.SnakeAccent
import com.example.ui.theme.SumoAccent

private val CartoonOutline = Color(0xFF1A1633)
private val SelectedBadgeGreen = Color(0xFF00C853)

private data class VisualGridItem(
    val key: String,
    val label: String,
    val selected: Boolean,
    val locked: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit,
    val artwork: @Composable (Modifier) -> Unit
)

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
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val activeAccent = when (selectedTab) {
        0 -> SnakeAccent
        1 -> SumoAccent
        2 -> DodgeAccent
        3 -> GemAccent
        else -> HockeyAccent
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Cartoon outer frame with thick playful border
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surface,
            border = BorderStroke(width = 3.5.dp, color = activeAccent),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 880.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = 0.14f),
                                cs.surface,
                                cs.surface
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Playful Cartoon Header + Tab Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = activeAccent.copy(alpha = 0.22f),
                            border = BorderStroke(2.dp, CartoonOutline.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "🎭",
                                fontSize = 22.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = s.accessoriesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceVariant,
                        border = BorderStroke(2.dp, CartoonOutline.copy(alpha = 0.55f))
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("accessories_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.closeLabel,
                                tint = cs.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Cartoon 5-game pill tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CartoonTabPill("🐍", s.tabSnake, selectedTab == 0, SnakeAccent, Modifier.testTag("accessories_tab_snake")) { selectedTab = 0 }
                    CartoonTabPill("🥋", s.tabSumo, selectedTab == 1, SumoAccent, Modifier.testTag("accessories_tab_sumo")) { selectedTab = 1 }
                    CartoonTabPill("🏎️", s.tabRace, selectedTab == 2, DodgeAccent, Modifier.testTag("accessories_tab_race")) { selectedTab = 2 }
                    CartoonTabPill("🎨", s.tabPaint, selectedTab == 3, GemAccent, Modifier.testTag("accessories_tab_paint")) { selectedTab = 3 }
                    CartoonTabPill("🏒", s.tabHockey, selectedTab == 4, HockeyAccent, Modifier.testTag("accessories_tab_hockey")) { selectedTab = 4 }
                }

                // Scrollable player customization cards with visual cartoon grids
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> PlayerId.entries.forEach { id ->
                            val style = snakeStyles[id] ?: snakeDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(accentColor = style.color.color) {
                                PlayerCardHeader(
                                    title = playerName,
                                    subtitle = "${s.patternLabels[style.pattern].orEmpty()} • ${s.accessoryLabels[style.accessory].orEmpty()}",
                                    selectedColor = style.color,
                                    swatchTagPrefix = "acc_snake_color_p${id.index + 1}",
                                    onSelectColor = { onSelectSnakeColor(id, it) },
                                    preview = {
                                        SnakeHeadPreview(
                                            style = style,
                                            size = 62.dp,
                                            modifier = Modifier.testTag("acc_snake_preview_p${id.index + 1}")
                                        )
                                    }
                                )
                                SectionCaption(s.patternLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = SnakePattern.entries.map { pat ->
                                        VisualGridItem(
                                            key = pat.storageKey,
                                            label = s.patternLabels[pat].orEmpty(),
                                            selected = style.pattern == pat,
                                            testTag = "acc_snake_pat_p${id.index + 1}_${pat.storageKey}",
                                            onClick = { onSelectSnakePattern(id, pat) },
                                            artwork = { artMod ->
                                                SnakePatternArtwork(
                                                    pattern = pat,
                                                    colorOption = style.color,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
                                SectionCaption(s.accessoryLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = SnakeAccessory.entries.map { acc ->
                                        VisualGridItem(
                                            key = acc.storageKey,
                                            label = s.accessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            testTag = "acc_snake_acc_p${id.index + 1}_${acc.storageKey}",
                                            onClick = { onSelectSnakeAccessory(id, acc) },
                                            artwork = { artMod ->
                                                SnakeAccessoryArtwork(
                                                    accessory = acc,
                                                    accentColor = style.color.color,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
                            }
                        }

                        1 -> PlayerId.entries.forEach { id ->
                            val style = sumoStyles[id] ?: sumoDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(accentColor = style.color.color) {
                                PlayerCardHeader(
                                    title = playerName,
                                    subtitle = s.sumoAccessoryLabels[style.accessory].orEmpty(),
                                    selectedColor = style.color,
                                    swatchTagPrefix = "acc_sumo_color_p${id.index + 1}",
                                    onSelectColor = { onSelectSumoColor(id, it) },
                                    preview = {
                                        SumoWrestlerPreview(
                                            style = style,
                                            size = 64.dp,
                                            modifier = Modifier.testTag("acc_sumo_preview_p${id.index + 1}")
                                        )
                                    }
                                )
                                SectionCaption(s.sumoAccessoryLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = SumoAccessory.entries.map { acc ->
                                        VisualGridItem(
                                            key = acc.storageKey,
                                            label = s.sumoAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            testTag = "acc_sumo_acc_p${id.index + 1}_${acc.storageKey}",
                                            onClick = { onSelectSumoAccessory(id, acc) },
                                            artwork = { artMod ->
                                                SumoAccessoryArtwork(
                                                    accessory = acc,
                                                    accentColor = style.color.color,
                                                    accentDark = style.color.darkColor,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
                            }
                        }

                        2 -> PlayerId.entries.forEach { id ->
                            val style = raceStyles[id] ?: raceDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(accentColor = style.color.color) {
                                PlayerCardHeader(
                                    title = playerName,
                                    subtitle = s.raceVehicleLabels[style.vehicle].orEmpty(),
                                    selectedColor = style.color,
                                    swatchTagPrefix = "acc_race_color_p${id.index + 1}",
                                    onSelectColor = { onSelectRaceColor(id, it) },
                                    preview = {
                                        RaceVehiclePreview(
                                            style = style,
                                            modifier = Modifier.testTag("acc_race_preview_p${id.index + 1}")
                                        )
                                    }
                                )
                                SectionCaption(s.raceVehicleLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = RaceVehicleType.entries.map { veh ->
                                        VisualGridItem(
                                            key = veh.storageKey,
                                            label = s.raceVehicleLabels[veh].orEmpty(),
                                            selected = style.vehicle == veh,
                                            testTag = "acc_race_veh_p${id.index + 1}_${veh.storageKey}",
                                            onClick = { onSelectRaceVehicle(id, veh) },
                                            artwork = { artMod ->
                                                RaceVehicleArtwork(
                                                    vehicle = veh,
                                                    colorOption = style.color,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
                            }
                        }

                        3 -> PlayerId.entries.forEach { id ->
                            val style = paintStyles[id] ?: paintDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(accentColor = style.color.color) {
                                PlayerCardHeader(
                                    title = playerName,
                                    subtitle = s.paintAccessoryLabels[style.accessory].orEmpty(),
                                    selectedColor = style.color,
                                    swatchTagPrefix = "acc_paint_color_p${id.index + 1}",
                                    onSelectColor = { onSelectPaintColor(id, it) },
                                    preview = {
                                        PaintAvatarPreview(
                                            style = style,
                                            size = 62.dp,
                                            modifier = Modifier.testTag("acc_paint_preview_p${id.index + 1}")
                                        )
                                    }
                                )
                                SectionCaption(s.accessoryLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = PaintAccessory.entries.map { acc ->
                                        VisualGridItem(
                                            key = acc.storageKey,
                                            label = s.paintAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            testTag = "acc_paint_acc_p${id.index + 1}_${acc.storageKey}",
                                            onClick = { onSelectPaintAccessory(id, acc) },
                                            artwork = { artMod ->
                                                PaintAccessoryArtwork(
                                                    accessory = acc,
                                                    accentColor = style.color.color,
                                                    accentDark = style.color.darkColor,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
                            }
                        }

                        else -> PlayerId.entries.forEach { id ->
                            val style = hockeyStyles[id] ?: hockeyDefaults.getValue(id)
                            val playerName = s.playerDisplayName(id, customNames)
                            PlayerStyleCard(accentColor = style.color.color) {
                                PlayerCardHeader(
                                    title = playerName,
                                    subtitle = s.hockeyAccessoryLabels[style.accessory].orEmpty(),
                                    selectedColor = style.color,
                                    swatchTagPrefix = "acc_hockey_color_p${id.index + 1}",
                                    onSelectColor = { onSelectHockeyColor(id, it) },
                                    preview = {
                                        HockeyPlayerPreview(
                                            style = style,
                                            size = 62.dp,
                                            modifier = Modifier.testTag("acc_hockey_preview_p${id.index + 1}")
                                        )
                                    }
                                )
                                SectionCaption(s.accessoryLabel, style.color.color)
                                AccessoryVisualGrid(
                                    items = HockeyAccessory.entries.map { acc ->
                                        VisualGridItem(
                                            key = acc.storageKey,
                                            label = s.hockeyAccessoryLabels[acc].orEmpty(),
                                            selected = style.accessory == acc,
                                            testTag = "acc_hockey_acc_p${id.index + 1}_${acc.storageKey}",
                                            onClick = { onSelectHockeyAccessory(id, acc) },
                                            artwork = { artMod ->
                                                HockeyAccessoryArtwork(
                                                    accessory = acc,
                                                    accentColor = style.color.color,
                                                    accentDark = style.color.darkColor,
                                                    modifier = artMod
                                                )
                                            }
                                        )
                                    },
                                    accentColor = style.color.color,
                                    selectedLabel = s.selectedLabel,
                                    lockedLabel = s.lockedLabel
                                )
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
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(2.5.dp, accentColor.copy(alpha = 0.80f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun PlayerCardHeader(
    title: String,
    subtitle: String,
    selectedColor: SnakeColorOption,
    swatchTagPrefix: String,
    onSelectColor: (SnakeColorOption) -> Unit,
    preview: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compact = maxWidth < 500.dp
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    preview()
                    PlayerTitleBlock(title = title, subtitle = subtitle, accent = selectedColor.color, onSurface = cs.onSurface)
                }
                ColorSwatchRow(selectedColor, swatchTagPrefix, onSelectColor)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                preview()
                PlayerTitleBlock(
                    title = title,
                    subtitle = subtitle,
                    accent = selectedColor.color,
                    onSurface = cs.onSurface,
                    modifier = Modifier.widthIn(min = 120.dp, max = 200.dp)
                )
                ColorSwatchRow(
                    selected = selectedColor,
                    tagPrefix = swatchTagPrefix,
                    onSelect = onSelectColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PlayerTitleBlock(
    title: String,
    subtitle: String,
    accent: Color,
    onSurface: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = onSurface,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.22f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun AccessoryVisualGrid(
    items: List<VisualGridItem>,
    accentColor: Color,
    selectedLabel: String,
    lockedLabel: String
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 620.dp -> 4
            maxWidth >= 420.dp -> 3
            else -> 2
        }
        val rows = items.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        AccessoryGridTile(
                            item = item,
                            accentColor = accentColor,
                            selectedLabel = selectedLabel,
                            lockedLabel = lockedLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessoryGridTile(
    item: VisualGridItem,
    accentColor: Color,
    selectedLabel: String,
    lockedLabel: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (item.selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "tileScale"
    )

    val tileBg = when {
        item.locked -> cs.surface.copy(alpha = 0.52f)
        item.selected -> accentColor.copy(alpha = 0.24f)
        else -> cs.surface
    }
    val tileBorder = when {
        item.locked -> BorderStroke(1.8.dp, cs.outline.copy(alpha = 0.5f))
        item.selected -> BorderStroke(3.dp, accentColor)
        else -> BorderStroke(2.dp, CartoonOutline.copy(alpha = 0.26f))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tileBg,
        border = tileBorder,
        shadowElevation = if (item.selected) 5.dp else 1.dp,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !item.locked) { item.onClick() }
            .testTag(item.testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (item.locked) 0.42f else 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Soft cartoon pedestal behind each drawn item shape
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (item.selected) {
                                Color.White.copy(alpha = 0.78f)
                            } else {
                                cs.surfaceVariant.copy(alpha = 0.65f)
                            }
                        )
                        .border(
                            width = 1.4.dp,
                            color = if (item.selected) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                            shape = RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    item.artwork(
                        Modifier
                            .size(width = 74.dp, height = 44.dp)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurface,
                    fontWeight = if (item.selected) FontWeight.Black else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                // Clear status chip for Selected / Locked states
                when {
                    item.selected -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SelectedBadgeGreen,
                            border = BorderStroke(1.2.dp, CartoonOutline.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = selectedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }
                    item.locked -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CartoonOutline.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = lockedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }
                    else -> Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Corner badge: bold check mark for selected, lock for locked
            if (item.selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ArcadeGold)
                        .border(1.8.dp, CartoonOutline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = selectedLabel,
                        tint = CartoonOutline,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else if (item.locked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(CartoonOutline)
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = lockedLabel,
                        tint = ArcadeGold,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CartoonTabPill(
    emoji: String,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent else cs.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.5.dp,
            color = if (selected) CartoonOutline else cs.outline.copy(alpha = 0.6f)
        ),
        shadowElevation = if (selected) 4.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 18.sp)
            Text(
                text = " $label",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ArcadeBgDeep else cs.onSurface,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionCaption(text: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
                .border(1.2.dp, CartoonOutline.copy(alpha = 0.5f), CircleShape)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ColorSwatchRow(
    selected: SnakeColorOption,
    tagPrefix: String,
    onSelect: (SnakeColorOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SnakeColorOption.entries.forEach { colorOpt ->
            val isSelected = selected == colorOpt
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(if (isSelected) 34.dp else 28.dp)
                    .clip(CircleShape)
                    .background(colorOpt.color)
                    .border(
                        width = if (isSelected) 3.dp else 1.8.dp,
                        color = if (isSelected) CartoonOutline else cs.outline.copy(alpha = 0.65f),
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
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
