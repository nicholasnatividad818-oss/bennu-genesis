package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.MegasystemData
import com.example.model.SimulationOutputs
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

@Composable
fun ImpactScreen(
    outputs: SimulationOutputs,
    onShareBrief: () -> Unit,
    onExportPdfDossier: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "BENCHMARKS, BENEFITS & GOVERNANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "System Impact & Real-World Guardrails",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Live simulator values benchmarked against Phase-1 target ranges, economics, core benefits, and engineering realities.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Phase-1 Target vs Live Simulator Table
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
                        text = "Phase-1 Targets vs. Current Simulation",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    BenchmarkRow(
                        label = "Power (Inst. vs. Cap.)",
                        target = "200–800 MW Cap",
                        live = "${outputs.totalRenewableMw.roundToInt()} MW Inst. (${outputs.totalInstalledMw.roundToInt()} cap)",
                        accent = CyanPrimary,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "SWRO Desalination (All-In)",
                        target = "50–200 MGD • 2.40 target",
                        live = "${String.format("%.1f", outputs.actualDesalMgd)} MGD (3.50 kWh/m³)",
                        accent = EmeraldHydrogen,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "Green Hydrogen (54 kWh/kg)",
                        target = "10.0–50.0 t/d H₂",
                        live = "${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d (${outputs.hydrogenPowerMw.roundToInt()} MW)",
                        accent = EmeraldHydrogen,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "Gravity Hydro (Fuel-Free)",
                        target = "0.5–5.0 GWh • 78% RTE",
                        live = "${outputs.currentStoredMwh.roundToInt()} / ${outputs.storageCapacityMwh.roundToInt()} MWh (${String.format("%.1f", outputs.calmNightDesalCarryHours)}h)",
                        accent = HydroViolet,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "OTEC Net Baseload",
                        target = "50–200 MW net",
                        live = "${outputs.otecNetMw.roundToInt()} MW net (ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C)",
                        accent = OtecCoral,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "Est. CapEx / CO₂ Avoided",
                        target = "25-Yr Lifecycle Range",
                        live = "$${String.format("%.2f", outputs.estimatedCapexBillions)}B • ${String.format("%,d", (outputs.co2AvoidedTonnesYr / 1000f).roundToInt())} kt/yr",
                        accent = SolarAmber,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    BenchmarkRow(
                        label = "Cloud Tower [Research TRL 3–4]",
                        target = "0 MW / 0 MGD Credit",
                        live = if (outputs.cloudResearchMw > 0f) "${String.format("%.1f", outputs.cloudResearchMw)} MW draw (0 yield)" else "Standby (0 yield)",
                        accent = SolarAmber,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onShareBrief,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("impact_share_brief_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(text = "  Text Brief")
                        }
                        Button(
                            onClick = onExportPdfDossier,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("impact_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(text = "  PDF Dossier")
                        }
                    }
                }
            }
        }

        // 8 Key Benefits
        item {
            Text(
                text = "Key Ecosystem Benefits",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        items(MegasystemData.benefits, key = { it.id }) { benefit ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = benefitIcon(benefit.id),
                            contentDescription = benefit.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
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
                                text = benefit.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = benefit.metricHighlight,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHydrogen,
                            )
                        }
                        Text(
                            text = benefit.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Real-World Considerations
        item {
            Text(
                text = "Real-World Considerations",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        items(MegasystemData.considerations) { item ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Engineering,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = item.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmber,
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun BenchmarkRow(
    label: String,
    target: String,
    live: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Phase 1: $target",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = live,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
        )
    }
}

private fun benefitIcon(id: String): ImageVector = when (id) {
    "clean_energy" -> Icons.Filled.Bolt
    "fresh_water" -> Icons.Filled.WaterDrop
    "green_hydrogen" -> Icons.Filled.Science
    "grid_stability" -> Icons.Filled.BatteryChargingFull
    "marine_restoration" -> Icons.Filled.Eco
    "drought_resilience" -> Icons.Filled.Shield
    "climate_research" -> Icons.Filled.Cloud
    else -> Icons.Filled.Workspaces
}
