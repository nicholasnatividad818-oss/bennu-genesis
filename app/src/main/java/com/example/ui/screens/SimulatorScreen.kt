package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Eco
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MarineTelemetryService
import com.example.model.CoastalBuoyStation
import com.example.model.LiveBuoyReading
import com.example.model.OptimizationRecommendation
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.model.SimulationPreset
import com.example.ui.BuoyUiState
import com.example.ui.components.DiurnalPowerChart
import com.example.ui.components.EnergyAllocationLedgerCard
import com.example.ui.components.GenerationMixBar
import com.example.ui.components.LabeledSlider
import com.example.ui.components.LiveBuoyTelemetryCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SeasonalStressCard
import com.example.ui.components.WaterAndHydrogenBalanceCard
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

@Composable
fun SimulatorScreen(
    inputs: SimulationInputs,
    outputs: SimulationOutputs,
    controlTab: Int,
    selectedBuoyStation: CoastalBuoyStation,
    buoyState: BuoyUiState,
    onSelectBuoyStation: (CoastalBuoyStation) -> Unit,
    onRefreshBuoy: () -> Unit,
    onApplyBuoyReading: (LiveBuoyReading) -> Unit,
    onControlTabChange: (Int) -> Unit,
    onApplyPreset: (SimulationPreset) -> Unit,
    onUpdateInputs: ((SimulationInputs) -> SimulationInputs) -> Unit,
    onShareBrief: () -> Unit,
    onExportPdfDossier: () -> Unit,
    lastOptimization: OptimizationRecommendation? = null,
    isProUnlocked: Boolean = false,
    onAutoOptimizeSizing: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onExportJson: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val controlTabs = listOf("Environment", "Phase-1 Sizing", "Dispatch")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PHYSICS-BASED CAPACITY MODEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Phase-1 Coupled System Simulator",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = inputs.preset.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Scenario Preset Selector
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SimulationPreset.entries
                    .filter { it != SimulationPreset.CUSTOM }
                    .forEach { preset ->
                        FilterChip(
                            selected = inputs.preset == preset,
                            onClick = { onApplyPreset(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.testTag("sim_preset_${preset.name.lowercase()}"),
                        )
                    }
            }
        }

        // Live Coastal Buoy Feed (Open-Meteo Marine & Weather)
        if (MarineTelemetryService.isAvailable) {
            item {
                LiveBuoyTelemetryCard(
                    selectedStation = selectedBuoyStation,
                    buoyState = buoyState,
                    onSelectStation = onSelectBuoyStation,
                    onRefresh = onRefreshBuoy,
                    onApplyToSimulator = onApplyBuoyReading,
                )
            }
        }

        // Top KPI Grid (2x2) with qualified MW units & no clipped labels
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = "Power (Inst.)",
                        value = "${outputs.totalRenewableMw.roundToInt()} MW",
                        subtext = "${outputs.totalInstalledMw.roundToInt()} MW cap • ${outputs.annualAverageGenMw.roundToInt()} MW avg (${outputs.annualCapacityFactorPct.roundToInt()}% CF)",
                        accent = if (outputs.gridDeficitMw > 1f) ErrorRed else CyanPrimary,
                        icon = Icons.Filled.Bolt,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Fresh Water",
                        value = "${String.format("%.1f", outputs.actualDesalMgd)} MGD",
                        subtext = "${String.format("%.1f", outputs.desalPowerMw)} MW all-in (3.50 kWh/m³) • ~${String.format("%,d", outputs.householdsWaterServed)} homes",
                        accent = EmeraldHydrogen,
                        icon = Icons.Filled.WaterDrop,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = "Green Hydrogen",
                        value = "${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d",
                        subtext = "${String.format("%.1f", outputs.hydrogenPowerMw)} MW draw (54 kWh/kg) • +${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/d O₂",
                        accent = EmeraldHydrogen,
                        icon = Icons.Filled.Science,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Gravity Storage",
                        value = "${outputs.currentStoredMwh.roundToInt()} MWh",
                        subtext = "${String.format("%.1f", outputs.hoursAtRatedDischarge)}h @ ${outputs.maxHydroRatedMw.roundToInt()} MW • ${String.format("%.1f", outputs.calmNightDesalCarryHours)}h night carry",
                        accent = HydroViolet,
                        icon = Icons.Filled.BatteryChargingFull,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // P0-1: Zero-Sum Energy Allocation Ledger
        item {
            EnergyAllocationLedgerCard(outputs = outputs)
        }

        // Generation Mix Bar + OTEC & Ecology Telemetry
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            text = "Generation Mix & OTEC Net Audit",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Firm ${outputs.firmBaseloadMw.roundToInt()} MW",
                            style = MaterialTheme.typography.labelMedium,
                            color = OtecCoral,
                        )
                    }
                    GenerationMixBar(outputs = outputs)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TelemetryRow(
                        "OTEC Rankine Loop (ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C)",
                        "${String.format("%.1f", outputs.otecNetMw)} MW net (${String.format("%.1f", outputs.otecGrossMw)} gross − ${String.format("%.1f", outputs.otecParasiticMw)} pump)",
                        OtecCoral,
                    )
                    TelemetryRow(
                        "OTEC Carnot Ceiling / Deep Flow",
                        "${String.format("%.1f", outputs.otecCarnotLimitPct)}% limit • ${outputs.otecColdFlowM3s.roundToInt()} m³/s @ 800 m",
                        CyanPrimary,
                    )
                    TelemetryRow(
                        "Nameplate vs. Annual Output",
                        "${outputs.totalInstalledMw.roundToInt()} MW Cap • ${outputs.annualAverageGenMw.roundToInt()} MW Avg • ${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh/yr",
                        MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // P0-2, P0-3, P1-8: Water Mass Balance, Homes Formula, ARPA-E Reconciliation & H2 Balance
        item {
            WaterAndHydrogenBalanceCard(outputs = outputs)
        }

        // 24-Hour Diurnal Cycle Chart
        item {
            DiurnalPowerChart(hourlyPoints = outputs.hourlyCycle)
        }

        // 12-Month (8,760-Hr) Seasonal Stress-Test Card
        item {
            SeasonalStressCard(report = outputs.seasonalStress)
        }

        // Phase-1 Economics & Carbon Avoidance Card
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
                        text = "Phase-1 Economics & Carbon Avoidance",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TelemetryRow(
                        "Est. Integrated CapEx (25-yr asset life)",
                        "$${String.format("%.2f", outputs.estimatedCapexBillions)} Billion",
                        SolarAmber,
                    )
                    TelemetryRow(
                        "Annual Clean Generation",
                        "${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh/yr",
                        CyanPrimary,
                    )
                    TelemetryRow(
                        "Levelized Cost of Power (LCOE)",
                        "$${outputs.lcoeUsdPerMwh.roundToInt()} / MWh",
                        CyanPrimary,
                    )
                    TelemetryRow(
                        "Levelized Water / Green H₂",
                        "$${String.format("%.2f", outputs.lcowUsdPerM3)}/m³ • $${String.format("%.2f", outputs.lcohUsdPerKg)}/kg H₂",
                        EmeraldHydrogen,
                    )
                    TelemetryRow(
                        "Annual CO₂ Displaced (vs. Gas + SMR)",
                        "${String.format("%,d", (outputs.co2AvoidedTonnesYr / 1000f).roundToInt())} kt CO₂/yr",
                        EmeraldHydrogen,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onShareBrief,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sim_share_brief_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share engineering brief",
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(text = "Share Brief")
                        }
                        Button(
                            onClick = onExportPdfDossier,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sim_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.PictureAsPdf else Icons.Filled.Lock,
                                contentDescription = if (isProUnlocked) "Export PDF investor dossier" else "Unlock Bennu Pro to export PDF dossier",
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(text = if (isProUnlocked) "PDF Dossier" else "Pro PDF")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sim_export_csv_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.TableChart else Icons.Filled.Lock,
                                contentDescription = if (isProUnlocked) "Export telemetry CSV" else "Unlock Bennu Pro to export CSV",
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(text = if (isProUnlocked) "Export CSV" else "Pro CSV")
                        }
                        OutlinedButton(
                            onClick = onExportJson,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sim_export_json_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.DataObject else Icons.Filled.Lock,
                                contentDescription = if (isProUnlocked) "Export telemetry JSON" else "Unlock Bennu Pro to export JSON",
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(text = if (isProUnlocked) "Export JSON" else "Pro JSON")
                        }
                    }
                }
            }
        }

        // Interactive Controls Card + Auto-Optimize Solver
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tune System Parameters",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FilledTonalButton(
                            onClick = onAutoOptimizeSizing,
                            modifier = Modifier.testTag("sim_auto_optimize_button"),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) Icons.Filled.AutoFixHigh else Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(text = if (isProUnlocked) "Auto-Optimize" else "Pro Optimize")
                        }
                    }
                    lastOptimization?.let { opt ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = EmeraldHydrogen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, EmeraldHydrogen.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("sim_optimization_result"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "OPTIMIZED FOR >=99.5% WATER & MIN LCOE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldHydrogen,
                                )
                                Text(
                                    text = opt.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "LCOE: $${opt.beforeLcoeUsdMwh.roundToInt()} -> $${opt.afterLcoeUsdMwh.roundToInt()}/MWh • Water Uptime: ${String.format("%.1f", opt.beforeWaterUptimePct)}% -> ${String.format("%.1f", opt.afterWaterUptimePct)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary,
                                )
                            }
                        }
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        controlTabs.forEachIndexed { index, title ->
                            SegmentedButton(
                                selected = controlTab == index,
                                onClick = { onControlTabChange(index) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = controlTabs.size,
                                ),
                                modifier = Modifier.testTag("sim_tab_$index"),
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    when (controlTab) {
                        0 -> {
                            LabeledSlider(
                                label = "Offshore Wind Speed",
                                valueText = "${String.format("%.1f", inputs.windSpeedMs)} m/s",
                                value = inputs.windSpeedMs,
                                valueRange = 0f..25f,
                                onValueChange = { v -> onUpdateInputs { it.copy(windSpeedMs = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_wind_speed",
                            )
                            LabeledSlider(
                                label = "Solar Irradiance",
                                valueText = "${inputs.solarIrradianceWm2.roundToInt()} W/m²",
                                value = inputs.solarIrradianceWm2,
                                valueRange = 0f..1000f,
                                onValueChange = { v -> onUpdateInputs { it.copy(solarIrradianceWm2 = v) } },
                                accent = SolarAmber,
                                testTag = "slider_solar_irradiance",
                            )
                            LabeledSlider(
                                label = "Significant Wave Height (Hs)",
                                valueText = "${String.format("%.1f", inputs.waveHeightM)} m",
                                value = inputs.waveHeightM,
                                valueRange = 0.3f..5.5f,
                                onValueChange = { v -> onUpdateInputs { it.copy(waveHeightM = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_wave_height",
                            )
                            LabeledSlider(
                                label = "Surface Water Temp (50–100 m)",
                                valueText = "${String.format("%.1f", inputs.surfaceTempC)} °C",
                                value = inputs.surfaceTempC,
                                valueRange = 18f..30f,
                                onValueChange = { v -> onUpdateInputs { it.copy(surfaceTempC = v) } },
                                accent = OtecCoral,
                                testTag = "slider_surface_temp",
                            )
                            LabeledSlider(
                                label = "Deep Intake Temp (600–1,000 m)",
                                valueText = "${String.format("%.1f", inputs.deepTempC)} °C",
                                value = inputs.deepTempC,
                                valueRange = 4f..10f,
                                onValueChange = { v -> onUpdateInputs { it.copy(deepTempC = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_deep_temp",
                            )
                            LabeledSlider(
                                label = "Gravity Reservoir Head",
                                valueText = "${inputs.reservoirHeadM.roundToInt()} m",
                                value = inputs.reservoirHeadM,
                                valueRange = 100f..500f,
                                onValueChange = { v -> onUpdateInputs { it.copy(reservoirHeadM = v) } },
                                accent = HydroViolet,
                                testTag = "slider_head",
                            )
                        }

                        1 -> {
                            LabeledSlider(
                                label = "Installed Offshore Wind",
                                valueText = "${inputs.windInstalledMw.roundToInt()} MW",
                                value = inputs.windInstalledMw,
                                valueRange = 100f..500f,
                                onValueChange = { v -> onUpdateInputs { it.copy(windInstalledMw = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_wind_cap",
                            )
                            LabeledSlider(
                                label = "Installed Floating Solar",
                                valueText = "${inputs.solarInstalledMw.roundToInt()} MW",
                                value = inputs.solarInstalledMw,
                                valueRange = 100f..300f,
                                onValueChange = { v -> onUpdateInputs { it.copy(solarInstalledMw = v) } },
                                accent = SolarAmber,
                                testTag = "slider_solar_cap",
                            )
                            LabeledSlider(
                                label = "Installed Wave Energy",
                                valueText = "${inputs.waveInstalledMw.roundToInt()} MW",
                                value = inputs.waveInstalledMw,
                                valueRange = 10f..50f,
                                onValueChange = { v -> onUpdateInputs { it.copy(waveInstalledMw = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_wave_cap",
                            )
                            LabeledSlider(
                                label = "Installed OTEC Baseload",
                                valueText = "${inputs.otecInstalledMw.roundToInt()} MW",
                                value = inputs.otecInstalledMw,
                                valueRange = 50f..200f,
                                onValueChange = { v -> onUpdateInputs { it.copy(otecInstalledMw = v) } },
                                accent = OtecCoral,
                                testTag = "slider_otec_cap",
                            )
                            LabeledSlider(
                                label = "Gravity Storage Capacity",
                                valueText = "${String.format("%.1f", inputs.storageCapacityMwh / 1000f)} GWh",
                                value = inputs.storageCapacityMwh,
                                valueRange = 500f..5000f,
                                onValueChange = { v -> onUpdateInputs { it.copy(storageCapacityMwh = v) } },
                                accent = HydroViolet,
                                testTag = "slider_storage_cap",
                            )
                        }

                        else -> {
                            LabeledSlider(
                                label = "Coastal Grid Baseload Demand",
                                valueText = "${inputs.gridDemandMw.roundToInt()} MW",
                                value = inputs.gridDemandMw,
                                valueRange = 50f..450f,
                                onValueChange = { v -> onUpdateInputs { it.copy(gridDemandMw = v) } },
                                accent = CyanPrimary,
                                testTag = "slider_grid_demand",
                            )
                            LabeledSlider(
                                label = "Target SWRO Desalination",
                                valueText = "${inputs.targetDesalMgd.roundToInt()} MGD",
                                value = inputs.targetDesalMgd,
                                valueRange = 50f..200f,
                                onValueChange = { v -> onUpdateInputs { it.copy(targetDesalMgd = v) } },
                                accent = EmeraldHydrogen,
                                testTag = "slider_target_desal",
                            )
                            LabeledSlider(
                                label = "Target Green Hydrogen",
                                valueText = "${String.format("%,d", inputs.targetHydrogenKgDay.roundToInt())} kg/day",
                                value = inputs.targetHydrogenKgDay,
                                valueRange = 10000f..50000f,
                                onValueChange = { v -> onUpdateInputs { it.copy(targetHydrogenKgDay = v) } },
                                accent = EmeraldHydrogen,
                                testTag = "slider_target_h2",
                            )
                            LabeledSlider(
                                label = "Initial Reservoir Charge",
                                valueText = "${inputs.initialStoragePct.roundToInt()}%",
                                value = inputs.initialStoragePct,
                                valueRange = 10f..95f,
                                onValueChange = { v -> onUpdateInputs { it.copy(initialStoragePct = v) } },
                                accent = HydroViolet,
                                testTag = "slider_initial_soc",
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cloud Tower Research Pilot",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "Allocates 2.0 MW to atmospheric aerosol & telemetry study",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = inputs.cloudResearchEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateInputs { it.copy(cloudResearchEnabled = enabled) }
                                    },
                                    modifier = Modifier.testTag("switch_cloud_research"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ecological & Engineering Transparency Footer
        item {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Eco,
                        contentDescription = null,
                        tint = EmeraldHydrogen,
                    )
                    Text(
                        text = "Modeled at 3.50 kWh/m³ all-in SWRO (vs. 2.40 kWh/m³ ARPA-E target), 54 kWh/kg green H₂ incl. 350-bar compression, 78% fuel-free pumped-hydro RTE, ~28% OTEC pumping load, and 3.5% plant aux losses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TelemetryRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
        )
    }
}
