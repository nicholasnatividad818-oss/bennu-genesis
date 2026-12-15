package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PermittingMilestone
import com.example.model.PlumeDispersionPoint
import com.example.model.SimulationOutputs
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun EcologyPlumeScreen(
    outputs: SimulationOutputs,
    plumePoints: List<PlumeDispersionPoint>,
    milestones: List<PermittingMilestone>,
    onToggleMilestone: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clearedCount = milestones.count { it.completed }
    val fiftyMeterPoint = plumePoints.find { it.distanceMeters == 50 }
    val compliant50m = (fiftyMeterPoint?.salinityDeltaPpt ?: 0f) <= 1.0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "OCEAN DIFFUSER & REGULATORY CLEARANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldHydrogen,
                )
                Text(
                    text = "Plume Dispersion & Permitting",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Track OTEC cold-water + SWRO brine plume mixing downstream and manage marine agency permitting milestones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Plume Dilution Summary Card
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (compliant50m) EmeraldHydrogen.copy(alpha = 0.5f) else SolarAmber.copy(alpha = 0.6f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Subsea Diffuser Mixing Zone (0–500 m)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (compliant50m) "EPA +1.0 ppt OK" else "Tune Dilution",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (compliant50m) EmeraldHydrogen else SolarAmber,
                        )
                    }

                    PlumeDispersionChart(points = plumePoints)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PlumeMetric(
                            "Diffuser Exit ΔS",
                            "+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt",
                            SolarAmber,
                        )
                        PlumeMetric(
                            "@ 50 m Zone",
                            "+${String.format("%.2f", fiftyMeterPoint?.salinityDeltaPpt ?: 0f)} ppt",
                            if (compliant50m) EmeraldHydrogen else OtecCoral,
                        )
                        PlumeMetric(
                            "Blended Temp",
                            "${String.format("%.1f", outputs.blendedOutflowTempC)} °C",
                            CyanPrimary,
                        )
                        PlumeMetric(
                            "Deep Flow",
                            "${outputs.otecColdFlowM3s.roundToInt()} m³/s",
                            EmeraldHydrogen,
                        )
                    }
                }
            }
        }

        // Plume Table Breakdown
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Downstream Dilution & Nutrient Upwelling",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    plumePoints.forEach { pt ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${pt.distanceMeters} m",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPrimary,
                                modifier = Modifier.weight(0.8f),
                            )
                            Text(
                                text = "+${String.format("%.3f", pt.salinityDeltaPpt)} ppt",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1.1f),
                            )
                            Text(
                                text = "${String.format("%+.2f", pt.tempDeltaC)} °C",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${String.format("%.1f", pt.nitrateUmolL)} µmol NO₃",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldHydrogen,
                                modifier = Modifier.weight(1.2f),
                            )
                        }
                    }
                }
            }
        }

        // Permitting Progress Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Coastal & Marine Permitting Tracker",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$clearedCount / ${milestones.size} Cleared",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldHydrogen,
                    )
                }
                LinearProgressIndicator(
                    progress = { clearedCount / max(milestones.size, 1).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EmeraldHydrogen,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }

        items(milestones, key = { it.id }) { item ->
            val accent = if (item.completed) EmeraldHydrogen else CyanPrimary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleMilestone(item.id) }
                    .testTag("permit_milestone_${item.id}"),
                shape = MaterialTheme.shapes.medium,
                color = if (item.completed) EmeraldHydrogen.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (item.completed) EmeraldHydrogen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = if (item.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (item.completed) "Milestone cleared" else "Mark milestone cleared",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = item.agency,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                            Text(
                                text = item.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = item.requirement,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun PlumeDispersionChart(points: List<PlumeDispersionPoint>) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val maxSalinity = max(points.maxOfOrNull { it.salinityDeltaPpt } ?: 2f, 1.5f) * 1.15f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(SolarAmber))
                Text("Brine ΔS (ppt)", style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(EmeraldHydrogen))
                Text("Nitrate Upwelling", style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(OtecCoral))
                Text("+1.0 ppt Limit", style = MaterialTheme.typography.labelSmall)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            if (points.size < 2) return@Canvas
            val w = size.width
            val h = size.height
            val stepX = w / (points.size - 1).toFloat()

            // Grid lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // EPA +1.0 ppt threshold line
            val limitY = h - (1.0f / maxSalinity) * h
            if (limitY in 0f..h) {
                drawLine(
                    color = OtecCoral,
                    start = Offset(0f, limitY),
                    end = Offset(w, limitY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                )
            }

            // Salinity curve
            val salPath = Path().apply {
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = h - (pt.salinityDeltaPpt / maxSalinity) * h
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = salPath,
                color = SolarAmber,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            // Nitrate upwelling normalized curve
            val maxNitrate = max(points.maxOfOrNull { it.nitrateUmolL } ?: 26f, 5f)
            val nitPath = Path().apply {
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = h - (pt.nitrateUmolL / maxNitrate) * h * 0.85f
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = nitPath,
                color = EmeraldHydrogen,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Text(
                    text = "${pt.distanceMeters}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlumeMetric(label: String, value: String, accent: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = accent)
    }
}
