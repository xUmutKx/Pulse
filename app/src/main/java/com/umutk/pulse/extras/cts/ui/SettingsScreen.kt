/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import com.umutk.pulse.R
import com.umutk.pulse.extras.cts.data.SearchEngine
import com.umutk.pulse.extras.cts.utils.UIPreferences
import com.umutk.pulse.extras.cts.ui.components.UnifiedSearchMethodSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiPreferences: UIPreferences,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    
    val initialOrderString = uiPreferences.getSearchEngineOrder()
    val allEngines = SearchEngine.values()
    
    // Parse order from preferences or use default
    val engineOrder = remember {
        val preferredNames = initialOrderString?.split(",") ?: emptyList()
        val ordered = mutableListOf<SearchEngine>()
        
        // Add existing engines in preferred order
        preferredNames.forEach { name ->
            allEngines.find { it.name == name }?.let { ordered.add(it) }
        }
        
        // Add any remaining engines
        allEngines.forEach { engine ->
            if (!ordered.contains(engine)) ordered.add(engine)
        }
        mutableStateListOf(*ordered.toTypedArray())
    }


    LaunchedEffect(engineOrder.toList()) {
        uiPreferences.setSearchEngineOrder(engineOrder.joinToString(",") { it.name })
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.cts_settings),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            // General Section
            SettingsSectionHeader(title = stringResource(R.string.cts_general))
            
            Spacer(modifier = Modifier.height(16.dp))

            UnifiedSearchMethodSelector(uiPreferences = uiPreferences)

            Spacer(modifier = Modifier.height(24.dp))
            
            // Explanatory Note
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.cts_info_lens_mode_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Handwriting: a better line reader, downloaded on request (about 8 MB)
            run {
                val hwScope = rememberCoroutineScope()
                var hwHave by remember { mutableStateOf(com.umutk.pulse.extras.cts.utils.HandwritingOcr.installed(context)) }
                var hwOn by remember { mutableStateOf(com.umutk.pulse.extras.cts.utils.HandwritingOcr.enabled(context)) }
                var hwProg by remember { mutableStateOf<Float?>(null) }
                var hwFail by remember { mutableStateOf(false) }
                SettingsSectionHeader(title = com.umutk.pulse.tr("Handwriting", "El yazısı"))
                if (hwHave) {
                    SettingsToggleItem(
                        title = com.umutk.pulse.tr("Handwriting reader", "El yazısı okuyucu"),
                        subtitle = "PP-OCRv5 · 26 MB",
                        icon = Icons.Default.Edit,
                        checked = hwOn,
                    ) { hwOn = it; com.umutk.pulse.extras.cts.utils.HandwritingOcr.setEnabled(context, it) }
                    Text(
                        com.umutk.pulse.tr("Remove the model", "Modeli sil"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { com.umutk.pulse.extras.cts.utils.HandwritingOcr.delete(context); hwHave = false }.padding(start = 56.dp, bottom = 8.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = hwProg == null) {
                            hwFail = false; hwProg = 0f
                            hwScope.launch {
                                val ok = com.umutk.pulse.extras.cts.utils.HandwritingOcr.download(context) { hwProg = it }
                                hwProg = null; hwHave = ok; hwFail = !ok
                                if (ok) { hwOn = true; com.umutk.pulse.extras.cts.utils.HandwritingOcr.setEnabled(context, true) }
                            }
                        }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(com.umutk.pulse.tr("Handwriting model", "El yazısı modeli"), style = MaterialTheme.typography.bodyLarge)
                            val pr = hwProg
                            if (pr != null) LinearProgressIndicator(progress = { pr }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                            else Text(
                                if (hwFail) com.umutk.pulse.tr("Failed, try again", "Olmadı, tekrar dene") else "36 MB",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            AlphabetSettings(context)

            Spacer(modifier = Modifier.height(24.dp))

            // Opening: the bottom edge stays the phone's own unless Pulse's hold strip is switched on; the hold time is set here
            val overlayCfg = remember { com.umutk.pulse.extras.cts.data.OverlayConfigurationManager(context) }
            var bottomHold by remember { mutableStateOf(overlayCfg.bottomHold) }
            var holdMs by remember { mutableStateOf(overlayCfg.holdMs.toFloat()) }
            SettingsSectionHeader(title = com.umutk.pulse.tr("Opening", "Açılış"))
            SettingsToggleItem(
                title = com.umutk.pulse.tr("Hold the bottom edge", "Alt kenarı basılı tut"),
                subtitle = com.umutk.pulse.tr("Off: the phone's own bottom edge", "Kapalı: telefonun kendi alt kenarı"),
                icon = Icons.Default.TouchApp,
                checked = bottomHold,
            ) { bottomHold = it; overlayCfg.bottomHold = it }
            Text(
                com.umutk.pulse.tr("Hold time", "Basılı tutma süresi") + ": " + "%.1f".format(holdMs / 1000f) + " s",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
            Slider(
                value = holdMs, onValueChange = { holdMs = it }, valueRange = 200f..3000f, steps = 13,
                onValueChangeFinished = { overlayCfg.holdMs = holdMs.toLong() },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            // the searches are kept to look back at (on by default)
            var histOn by remember { mutableStateOf(com.umutk.pulse.extras.cts.ui.CtsHistory.on(context)) }
            SettingsToggleItem(
                title = com.umutk.pulse.tr("Keep search history", "Arama geçmişini tut"),
                subtitle = com.umutk.pulse.tr("${com.umutk.pulse.extras.cts.ui.CtsHistory.all(context).size} searches", "${com.umutk.pulse.extras.cts.ui.CtsHistory.all(context).size} arama"),
                icon = androidx.compose.material.icons.Icons.Default.History,
                checked = histOn,
            ) { histOn = it; com.umutk.pulse.extras.cts.ui.CtsHistory.setOn(context, it) }

            Spacer(modifier = Modifier.height(24.dp))

            // Search Engines Section
            SettingsSectionHeader(title = stringResource(R.string.cts_section_search_engines))
            Text(
                text = stringResource(R.string.cts_hint_tab_sequence),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            EngineOrderChipsRow(
                engineOrder,
                { it.getDisplayName(context) },
                { it.iconRes },
            )
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun SettingsToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Compact engine-order editor: favicon chips laid out as a grid (4 per row; a single
 *  row when there are ≤4 engines), left→right, top→bottom = tab order. Long-press a
 *  chip and drag freely — the target cell follows the drag and the item is re-inserted
 *  there live. ALL chips live in ONE Box keyed by item and are placed by offset, so
 *  the gesture node never reparents and survives moves across rows (separate Row
 *  containers would dispose the dragged node and kill the gesture). Keep the grid
 *  outside any clipping container or the dragged chip is cut off at its edges. */
@Composable
fun <T> EngineOrderChipsRow(
    items: MutableList<T>,
    label: (T) -> String,
    iconRes: (T) -> Int,
) {
    val density = LocalDensity.current
    val gapDp = 8.dp
    val cellHeightDp = 68.dp
    val rowGapDp = 8.dp
    val columns = if (items.size <= 4) items.size.coerceAtLeast(1) else 4
    val rowCount = if (items.isEmpty()) 0 else (items.size + columns - 1) / columns
    var dragging by remember { mutableStateOf<Any?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val slotWidthDp = if (items.isEmpty()) {
            0.dp
        } else {
            (maxWidth - gapDp * (columns - 1)) / columns
        }
        val slotPitchDp = slotWidthDp + gapDp
        val rowPitchDp = cellHeightDp + rowGapDp
        val gridHeightDp = if (rowCount == 0) 0.dp else rowPitchDp * rowCount - rowGapDp

        Box(modifier = Modifier.fillMaxWidth().height(gridHeightDp)) {
            items.forEach { item ->
                key(item) {
                    val isDragging = dragging == item
                    val i = items.indexOf(item)
                    val col = i % columns
                    val row = i / columns
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (col * slotPitchDp.toPx()).roundToInt(),
                                    (row * rowPitchDp.toPx()).roundToInt(),
                                )
                            }
                            .width(slotWidthDp)
                            .height(cellHeightDp)
                            .pointerInput(item) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragging = item
                                        dragOffset = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                        val from = items.indexOf(item)
                                        if (from < 0 || slotPitchDp <= 0.dp) return@detectDragGesturesAfterLongPress
                                        val fromCol = from % columns
                                        val fromRow = from / columns
                                        val slotPitchPx = slotPitchDp.toPx()
                                        val rowPitchPx = rowPitchDp.toPx()
                                        val maxRow = (items.size - 1) / columns
                                        val targetCol = (fromCol + (dragOffset.x / slotPitchPx).roundToInt())
                                            .coerceIn(0, columns - 1)
                                        val targetRow = (fromRow + (dragOffset.y / rowPitchPx).roundToInt())
                                            .coerceIn(0, maxRow)
                                        var target = targetRow * columns + targetCol
                                        if (target >= items.size) target = items.size - 1
                                        if (target != from) {
                                            val moved = items.removeAt(from)
                                            items.add(target, moved)
                                            // Re-anchor the drag so the chip stays under the
                                            // finger: its cell moved, the remainder of the drag
                                            // is measured from the new cell.
                                            val newI = items.indexOf(item)
                                            dragOffset = Offset(
                                                dragOffset.x - ((newI % columns) - fromCol) * slotPitchPx,
                                                dragOffset.y - ((newI / columns) - fromRow) * rowPitchPx,
                                            )
                                        }
                                    },
                                    onDragEnd = {
                                        dragging = null
                                        dragOffset = Offset.Zero
                                    },
                                    onDragCancel = {
                                        dragging = null
                                        dragOffset = Offset.Zero
                                    },
                                )
                            }
                            .graphicsLayer {
                                translationX = if (isDragging) dragOffset.x else 0f
                                translationY = if (isDragging) dragOffset.y else 0f
                                val scale = if (isDragging) 1.15f else 1f
                                scaleX = scale
                                scaleY = scale
                            }
                            .zIndex(if (isDragging) 1f else 0f),
                    ) {
                        // Bare favicon + name — no clip, no background, no shadow frames.
                        // Drag feedback = the chip lifts, scales up and its name turns primary.
                        Image(
                            painter = painterResource(iconRes(item)),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label(item),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** The alphabets the phone's reader does not know, each fetched and removed on its own. */
@Composable
private fun AlphabetSettings(context: android.content.Context) {
    val scope = rememberCoroutineScope(); val world = com.umutk.pulse.extras.cts.utils.WorldOcr
    var open by remember { mutableStateOf(false) }; var have by remember { mutableStateOf(world.ALL.filter { world.has(context, it.id) }.map { it.id }.toSet()) }
    var busy by remember { mutableStateOf<String?>(null) }; var prog by remember { mutableStateOf(0f) }; var failed by remember { mutableStateOf<String?>(null) }
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        com.umutk.pulse.PIcon("globe", soft, 24.dp); Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(com.umutk.pulse.tr("Other alphabets", "Başka alfabeler"), style = MaterialTheme.typography.bodyLarge)
            Text(world.ALL.filter { it.id in have }.joinToString(" · ") { com.umutk.pulse.tr(it.en, it.tr) }.ifEmpty { "Кириллица · العربية · 日本語 · 한국어" }, style = MaterialTheme.typography.bodyMedium, color = soft)
        }
        com.umutk.pulse.PIcon(if (open) "up" else "down", soft, 18.dp)
    }
    if (open) for (s in world.ALL) {
        val on = s.id in have; val now = busy == s.id
        Row(Modifier.fillMaxWidth().clickable(enabled = busy == null) {
            if (on) { have = have - s.id; scope.launch(kotlinx.coroutines.Dispatchers.IO) { world.delete(context, s.id) } } else { failed = null; busy = s.id; prog = 0f
                scope.launch { val ok = world.download(context, s) { prog = it }; busy = null; if (ok) have = have + s.id else failed = s.id } }
        }.padding(start = 56.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(com.umutk.pulse.tr(s.en, s.tr), style = MaterialTheme.typography.bodyLarge)
                if (now) LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                else Text(if (failed == s.id) com.umutk.pulse.tr("Failed, try again", "Olmadı, tekrar dene") else s.sample + " · " + s.mb + " MB", style = MaterialTheme.typography.bodyMedium, color = soft)
            }
            Spacer(Modifier.width(12.dp)); com.umutk.pulse.PIcon(if (on) "trash" else "download", soft, 20.dp)
        }
    }
}
