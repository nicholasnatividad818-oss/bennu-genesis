package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MegasystemData
import com.example.model.CoastalSitePreset
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.ui.components.LabeledSlider
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

@Composable
fun FeasibilityScreen(
    inputs: FeasibilityInputs,
    report: FeasibilityReport,
    onApplySitePreset: (CoastalSitePreset) -> Unit,
    onUpdateInputs: ((FeasibilityInputs) -> FeasibilityInputs) -> Unit,
    onSyncSiteToSimulator: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scoreColor = when {
        report.overallScore >= 75 -> EmeraldHydrogen
        report.overallScore >= 55 -> SolarAmber
        else -> OtecCoral
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "COASTAL ENGINEERING SCREENING",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Site Feasibility & Phased Rollout",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Compare real coastal bathymetries and thermal gradients to determine which Bennu subsystems fit a target coastline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Regional Site Presets
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoastalSitePreset.entries
                    .filter { it != CoastalSitePreset.CUSTOM }
                    .forEach { preset ->
                        FilterChip(
                            selected = inputs.sitePreset == preset,
                            onClick = { onApplySitePreset(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.testTag("site_preset_${preset.name.lowercase()}"),
                        )
                    }
            }
        }

        // Overall Viability Score Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(scoreColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${report.overallScore}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = scoreColor,
                            )
                            Text(
                                text = "/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "SITE FEASIBILITY INDEX",
                            style = MaterialTheme.typography.labelSmall,
                            color = scoreColor,
                        )
                        Text(
                            text = report.overallVerdict,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${inputs.sitePreset.label} • ΔT ${String.format("%.1f", inputs.annualMeanDeltaTC)}°C • ${String.format("%.1f", inputs.distanceTo800mDepthKm)} km shelf",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Physical Coupling Banner (P1-7)
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = CyanPrimary.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "COUPLED TO SIMULATOR PHYSICS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                    Text(
                        text = if (inputs.annualMeanDeltaTC >= 18f) {
                            "OTEC Active: ${String.format("%.1f", inputs.annualMeanDeltaTC)}°C thermal gradient across a ${String.format("%.1f", inputs.distanceTo800mDepthKm)} km shelf supports net-positive closed-loop OTEC baseload."
                        } else {
                            "OTEC Excluded: ${String.format("%.1f", inputs.annualMeanDeltaTC)}°C gradient and ${String.format("%.1f", inputs.distanceTo800mDepthKm)} km shelf eliminate net Phase-1 OTEC (0 MW); plant relies on Wind + Solar + Hydro + Multi-port Diffuser."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = onSyncSiteToSimulator,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_site_to_simulator_button"),
                    ) {
                        Text("Sync Custom Site Physics to Simulator")
                    }
                }
            }
        }

        // P1-7 & Page 4/7: Kailua-Kona vs. La Jolla Side-by-Side Comparison Matrix
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("site_comparison_matrix_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "SITE COMPARISON MATRIX",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                    Text(
                        text = "Kailua-Kona vs. La Jolla / SoCal Bight",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    MegasystemData.siteComparisonRows.forEachIndexed { index, row ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        val hasUnknown = row.konaValue.contains("Not yet surveyed", ignoreCase = true) ||
                            row.laJollaValue.contains("Not yet surveyed", ignoreCase = true)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = row.field,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hasUnknown) SolarAmber else MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kailua-Kona",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldHydrogen,
                                    )
                                    Text(
                                        text = row.konaValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "La Jolla / SoCal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtecCoral,
                                    )
                                    Text(
                                        text = row.laJollaValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4 Dimension Breakdown Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                report.dimensions.forEach { dim ->
                    val dimColor = when {
                        dim.score >= 70 -> EmeraldHydrogen
                        dim.score >= 45 -> SolarAmber
                        else -> ErrorRed
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dim.title,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${dim.score}/100 • ${dim.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dimColor,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { dim.score / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = dimColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Text(
                                text = dim.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Site Parameter Sliders
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Adjust Site Characteristics",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LabeledSlider(
                        label = "Distance to 800 m Cold-Water Depth",
                        valueText = "${String.format("%.1f", inputs.distanceTo800mDepthKm)} km",
                        value = inputs.distanceTo800mDepthKm,
                        valueRange = 1f..40f,
                        onValueChange = { v -> onUpdateInputs { it.copy(distanceTo800mDepthKm = v) } },
                        accent = CyanPrimary,
                        testTag = "slider_site_distance",
                    )
                    LabeledSlider(
                        label = "Annual Mean Ocean ΔT (Surface - Deep)",
                        valueText = "${String.format("%.1f", inputs.annualMeanDeltaTC)} °C",
                        value = inputs.annualMeanDeltaTC,
                        valueRange = 12f..25f,
                        onValueChange = { v -> onUpdateInputs { it.copy(annualMeanDeltaTC = v) } },
                        accent = OtecCoral,
                        testTag = "slider_site_deltat",
                    )
                    LabeledSlider(
                        label = "Coastal Cliff Elevation (Gravity Head)",
                        valueText = "${inputs.cliffElevationM.roundToInt()} m",
                        value = inputs.cliffElevationM,
                        valueRange = 50f..550f,
                        onValueChange = { v -> onUpdateInputs { it.copy(cliffElevationM = v) } },
                        accent = HydroViolet,
                        testTag = "slider_site_cliff",
                    )
                    LabeledSlider(
                        label = "Mean Offshore Wind Speed",
                        valueText = "${String.format("%.1f", inputs.meanOffshoreWindMs)} m/s",
                        value = inputs.meanOffshoreWindMs,
                        valueRange = 4f..12f,
                        onValueChange = { v -> onUpdateInputs { it.copy(meanOffshoreWindMs = v) } },
                        accent = CyanPrimary,
                        testTag = "slider_site_wind",
                    )
                    LabeledSlider(
                        label = "Local Water Stress Index",
                        valueText = "${inputs.localWaterStressScore.roundToInt()}/100",
                        value = inputs.localWaterStressScore,
                        valueRange = 10f..100f,
                        onValueChange = { v -> onUpdateInputs { it.copy(localWaterStressScore = v) } },
                        accent = EmeraldHydrogen,
                        testTag = "slider_site_water_stress",
                    )
                }
            }
        }

        // Recommended Phased Rollout
        item {
            Text(
                text = "Recommended Phased Deployment",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        items(report.recommendedBuildOrder) { step ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldHydrogen,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // Key Engineering Risks
        item {
            Text(
                text = "Site-Specific Engineering Constraints",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        items(report.keyEngineeringRisks) { risk ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = SolarAmber.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = risk,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
