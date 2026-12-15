package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MegasystemData
import com.example.model.SimulationOutputs
import com.example.model.SubsystemCategory
import com.example.model.SubsystemSpec
import com.example.ui.components.TechnologyMaturityBadge
import com.example.ui.components.categoryColor
import com.example.ui.components.subsystemIcon
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlueprintScreen(
    outputs: SimulationOutputs,
    activeFlowStage: Int?,
    onSelectSubsystem: (String) -> Unit,
    onSelectFlowStage: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<SubsystemCategory?>(null) }

    BackHandler(enabled = activeFlowStage != null) {
        onSelectFlowStage(null)
    }

    val activeStageSubsystems = remember(activeFlowStage) {
        activeFlowStage?.let { stageNum ->
            MegasystemData.flowStages.find { it.stepNumber == stageNum }?.subsystemIds?.toSet()
        }
    }

    val filteredSubsystems = remember(selectedCategory, activeStageSubsystems) {
        MegasystemData.subsystems.filter { spec ->
            val catMatch = selectedCategory == null || spec.category == selectedCategory
            val stageMatch = activeStageSubsystems == null || spec.id in activeStageSubsystems
            catMatch && stageMatch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "COASTAL MEGASYSTEM ARCHITECTURE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Bennu Ocean Genesis Blueprint",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Pinch to zoom the engineering diagram or inspect the numbered subsystem list (1–11) below for maturity tags & modeled outputs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Interactive Blueprint Diagram with Zoom/Pan + Hotspots
        item {
            InteractiveBlueprintCard(
                subsystems = MegasystemData.subsystems,
                highlightedIds = activeStageSubsystems ?: filteredSubsystems.map { it.id }.toSet(),
                onHotspotClick = onSelectSubsystem,
            )
        }

        // Wrapped KPI Summary Ribbon (P0-4 & P1-11: no clipped 4th card, explicit MW Inst. / Cap labels)
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickStatPill("Power (Inst.)", "${outputs.totalRenewableMw.roundToInt()} MW Inst.", CyanPrimary)
                QuickStatPill("Nameplate / Avg", "${outputs.totalInstalledMw.roundToInt()} / ${outputs.annualAverageGenMw.roundToInt()} MW", CyanPrimary)
                QuickStatPill("Fresh Water", "${String.format("%.1f", outputs.actualDesalMgd)} MGD", EmeraldHydrogen)
                QuickStatPill("Green H₂", "${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/day", EmeraldHydrogen)
                QuickStatPill("OTEC Net", "${outputs.otecNetMw.roundToInt()} MW net", SolarAmber)
                QuickStatPill("Hydro Store", "${outputs.currentStoredMwh.roundToInt()} MWh", CyanPrimary)
            }
        }

        // 5-Stage System Flow Stepper
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "5-Stage System Flow",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (activeFlowStage != null) {
                        Text(
                            text = "Clear Filter",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { onSelectFlowStage(null) }
                                .padding(4.dp)
                                .testTag("clear_stage_filter"),
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(MegasystemData.flowStages, key = { it.stepNumber }) { stage ->
                        val isSelected = activeFlowStage == stage.stepNumber
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            label = "stage_bg",
                        )
                        Surface(
                            modifier = Modifier
                                .width(230.dp)
                                .clickable { onSelectFlowStage(stage.stepNumber) }
                                .testTag("flow_stage_${stage.stepNumber}"),
                            shape = MaterialTheme.shapes.medium,
                            color = bgColor,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stage.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Chips + Subsystem Directory Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subsystems (${filteredSubsystems.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                    SubsystemCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }
        }

        items(filteredSubsystems, key = { it.id }) { spec ->
            val nodeIndex = remember(spec.id) { MegasystemData.subsystems.indexOfFirst { it.id == spec.id } + 1 }
            SubsystemCard(
                nodeIndex = nodeIndex,
                spec = spec,
                liveText = liveOutputForSubsystem(spec.id, outputs),
                onClick = { onSelectSubsystem(spec.id) },
            )
        }
    }
}

@Composable
private fun InteractiveBlueprintCard(
    subsystems: List<SubsystemSpec>,
    highlightedIds: Set<String>,
    onHotspotClick: (String) -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 4.dp,
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.5f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(Color(0xFF06111D))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                            val maxPanX = (size.width * (newScale - 1f)) / 2f
                            val maxPanY = (size.height * (newScale - 1f)) / 2f
                            val newOffset = if (newScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (offset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                )
                            }
                            scale = newScale
                            offset = newOffset
                        }
                    },
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.bennu_megasystem_blueprint),
                        contentDescription = stringResource(R.string.blueprint_content_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )

                    subsystems.forEachIndexed { index, spec ->
                        val isHighlighted = spec.id in highlightedIds
                        val pinColor = categoryColor(spec.category)
                        val pinX = (spec.hotspotX * widthPx).roundToInt()
                        val pinY = (spec.hotspotY * heightPx).roundToInt()

                        Box(
                            modifier = Modifier
                                .offset {
                                    val halfTouchPx = 24.dp.roundToPx()
                                    IntOffset(pinX - halfTouchPx, pinY - halfTouchPx)
                                }
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onHotspotClick(spec.id) }
                                .semantics { contentDescription = "Inspect ${spec.title}" }
                                .testTag("hotspot_${spec.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isHighlighted) pinColor.copy(alpha = 0.88f)
                                        else Color(0xAA0C1A2A),
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isHighlighted) Color.White else pinColor.copy(alpha = 0.7f),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isHighlighted) Color(0xFF060E18) else Color.White,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tap numbered nodes 1–11 • Double-tap to reset",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            scale = (scale + 0.5f).coerceAtMost(3.2f)
                        },
                        modifier = Modifier.testTag("blueprint_zoom_in"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "Zoom in blueprint",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        },
                        modifier = Modifier.testTag("blueprint_reset_zoom"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CenterFocusStrong,
                            contentDescription = "Reset blueprint zoom",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatPill(
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
    }
}

@Composable
private fun SubsystemCard(
    nodeIndex: Int,
    spec: SubsystemSpec,
    liveText: String,
    onClick: () -> Unit,
) {
    val accent = categoryColor(spec.category)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("subsystem_card_${spec.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = subsystemIcon(spec.id),
                    contentDescription = "Node $nodeIndex ${spec.title}",
                    tint = accent,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$nodeIndex. ${spec.title}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = liveText,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
                TechnologyMaturityBadge(maturity = spec.maturity)
                Text(
                    text = spec.phase1Capacity,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = spec.honestyNote ?: spec.blueprintSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

fun liveOutputForSubsystem(id: String, outputs: SimulationOutputs): String = when (id) {
    "offshore_wind" -> "${outputs.windMw.roundToInt()} MW Inst."
    "solar_array" -> "${outputs.solarMw.roundToInt()} MW Inst."
    "wave_energy" -> "${String.format("%.1f", outputs.waveMw)} MW Inst."
    "otec" -> "${outputs.otecNetMw.roundToInt()} MW Net"
    "cloud_tower" -> if (outputs.cloudResearchMw > 0f) "${String.format("%.1f", outputs.cloudResearchMw)} MW draw (0 yield)" else "Standby (0 yield)"
    "desalination" -> "${String.format("%.1f", outputs.actualDesalMgd)} MGD"
    "hydrogen" -> "${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d H₂"
    "upper_reservoir" -> "${outputs.currentStoredMwh.roundToInt()} MWh"
    "powerhouse" -> when {
        outputs.hydroChargeMw > 1f -> "Pump +${outputs.hydroChargeMw.roundToInt()} MW"
        outputs.hydroDischargeMw > 1f -> "Gen ${outputs.hydroDischargeMw.roundToInt()} MW"
        else -> "Standby (${outputs.maxHydroRatedMw.roundToInt()} MW max)"
    }
    "lower_reservoir" -> "${String.format("%.2f", outputs.reservoirVolumeMillionM3)}M m³"
    "nutrient_outflow" -> "+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt ΔS"
    else -> ""
}

fun liveFlowStageMetric(stepNumber: Int, outputs: SimulationOutputs): String = when (stepNumber) {
    1 -> "${outputs.totalRenewableMw.roundToInt()} MW Harvested"
    2 -> "${outputs.totalDemandMw.roundToInt()} MW Dispatched"
    3 -> "${String.format("%.1f", outputs.actualDesalMgd)} MGD Fresh Water"
    4 -> "${String.format("%.2f", outputs.currentStoredMwh / 1000f)} GWh • ${(outputs.actualHydrogenKgDay / 1000f).let { String.format("%.1f", it) }} t/d H₂"
    5 -> "${outputs.gridExportMw.roundToInt()} MW Export • +${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt"
    else -> ""
}
