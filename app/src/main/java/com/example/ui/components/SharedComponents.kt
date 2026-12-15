package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.HourlySimPoint
import com.example.model.SimulationOutputs
import com.example.model.SubsystemCategory
import com.example.model.SubsystemSpec
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.WaveIndigo
import kotlin.math.max
import kotlin.math.roundToInt

fun categoryColor(category: SubsystemCategory): Color = when (category) {
    SubsystemCategory.RENEWABLE -> CyanPrimary
    SubsystemCategory.STORAGE -> HydroViolet
    SubsystemCategory.WATER_HYDROGEN -> EmeraldHydrogen
    SubsystemCategory.RESEARCH_ECOLOGY -> SolarAmber
}

fun subsystemIcon(id: String): ImageVector = when (id) {
    "offshore_wind" -> Icons.Filled.Air
    "solar_array" -> Icons.Filled.WbSunny
    "wave_energy" -> Icons.Filled.Waves
    "otec" -> Icons.Filled.Bolt
    "cloud_tower" -> Icons.Filled.Cloud
    "desalination" -> Icons.Filled.WaterDrop
    "hydrogen" -> Icons.Filled.Science
    "nutrient_outflow" -> Icons.Filled.Eco
    else -> Icons.Filled.Bolt
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    subtext: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GenerationMixBar(
    outputs: SimulationOutputs,
    modifier: Modifier = Modifier,
) {
    val total = max(outputs.totalRenewableMw, 1f)
    val segments = listOf(
        Triple("Wind", outputs.windMw, CyanPrimary),
        Triple("Solar", outputs.solarMw, SolarAmber),
        Triple("Wave", outputs.waveMw, WaveIndigo),
        Triple("OTEC", outputs.otecNetMw, OtecCoral),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            segments.forEach { (_, mw, color) ->
                val weight = (mw / total).coerceAtLeast(0f)
                if (weight > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(14.dp)
                            .background(color),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            segments.forEach { (name, mw, color) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                    Text(
                        text = "$name ${mw.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun DiurnalPowerChart(
    hourlyPoints: List<HourlySimPoint>,
    modifier: Modifier = Modifier,
) {
    val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val genColor = CyanPrimary
    val solarColor = SolarAmber
    val loadColor = OtecCoral
    val socColor = EmeraldHydrogen

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "24-Hour Coastal Dispatch & Storage",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "MW / % SoC",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot("Total Gen", genColor)
                LegendDot("Solar", solarColor)
                LegendDot("Total Load", loadColor)
                LegendDot("Hydro %", socColor)
            }
            Spacer(modifier = Modifier.height(12.dp))

            val maxMw = max(
                hourlyPoints.maxOfOrNull { max(it.totalGenMw, it.totalLoadMw) } ?: 600f,
                100f,
            ) * 1.1f

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
            ) {
                if (hourlyPoints.size < 2) return@Canvas
                val w = size.width
                val h = size.height
                val stepX = w / (hourlyPoints.size - 1).toFloat()

                // Horizontal grid lines (25%, 50%, 75%)
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Solar area curve
                val solarPath = Path().apply {
                    hourlyPoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = h - (pt.solarMw / maxMw) * h
                        if (idx == 0) moveTo(x, h)
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path = solarPath, color = solarColor.copy(alpha = 0.18f))

                // Total Generation line
                val genPath = Path().apply {
                    hourlyPoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = h - (pt.totalGenMw / maxMw) * h
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = genPath,
                    color = genColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )

                // Total Load line
                val loadPath = Path().apply {
                    hourlyPoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = h - (pt.totalLoadMw / maxMw) * h
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = loadPath,
                    color = loadColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )

                // Gravity Storage SoC % curve (0..100%)
                val socPath = Path().apply {
                    hourlyPoints.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = h - (pt.storageSocPct / 100f) * h
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = socPath,
                    color = socColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("00:00", "06:00", "12:00", "18:00", "23:00").forEach { hr ->
                    Text(
                        text = hr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubsystemDetailSheet(
    subsystem: SubsystemSpec,
    liveTelemetrySummary: String?,
    onTuneInSimulator: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = categoryColor(subsystem.category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = subsystemIcon(subsystem.id),
                            contentDescription = subsystem.title,
                            tint = accent,
                        )
                    }
                    Column {
                        Text(
                            text = subsystem.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Text(
                            text = subsystem.title,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_subsystem_sheet"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close subsystem details",
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TechnologyMaturityBadge(maturity = subsystem.maturity)
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            text = "Phase 1: ${subsystem.phase1Capacity}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                )
            }

            subsystem.honestyNote?.let { note ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SolarAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (liveTelemetrySummary != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "MODELED SCENARIO OUTPUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Text(
                            text = liveTelemetrySummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Text(
                text = subsystem.blueprintSummary,
                style = MaterialTheme.typography.bodyLarge,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Realistic Engineering Reality",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            Text(
                text = subsystem.realisticEngineeringNotes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subsystem.metrics.forEach { metric ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = metric.value,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onTuneInSimulator,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tune_in_simulator_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Tune Parameters in Simulator")
            }
        }
    }
}
