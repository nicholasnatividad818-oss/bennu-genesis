package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MegasystemData
import com.example.model.EnergyLedgerLine
import com.example.model.SimulationOutputs
import com.example.model.TechnologyMaturity
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.WaveIndigo
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TechnologyMaturityBadge(
    maturity: TechnologyMaturity,
    modifier: Modifier = Modifier,
) {
    val badgeColor = when (maturity) {
        TechnologyMaturity.PROVEN -> EmeraldHydrogen
        TechnologyMaturity.INTEGRATED_PILOT -> CyanPrimary
        TechnologyMaturity.RESEARCH_PILOT -> SolarAmber
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = badgeColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
    ) {
        Text(
            text = maturity.badgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun EnergyAllocationLedgerCard(
    outputs: SimulationOutputs,
    modifier: Modifier = Modifier,
) {
    var expandedLineId by remember { mutableStateOf<String?>(null) }
    val isClosed = abs(outputs.ledgerResidualMw) < 0.05f
    val statusColor = if (isClosed) EmeraldHydrogen else ErrorRed

    val sources = remember(outputs.energyLedger) { outputs.energyLedger.filter { it.isSource } }
    val uses = remember(outputs.energyLedger) { outputs.energyLedger.filter { !it.isSource } }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_ledger_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "ZERO-SUM ENERGY LEDGER",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary,
                        )
                        Text(
                            text = "Every Megawatt Accounted For",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.15f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Δ ${String.format("%.2f", outputs.ledgerResidualMw)} MW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                    }
                }
            }

            // Stacked Allocation Proportional Bar across all uses, losses, storage, and export
            val totalAlloc = max(outputs.totalAllocatedMw, 1f)
            val barSegments = uses.map { line ->
                val color = when (line.id) {
                    "use_grid" -> CyanPrimary
                    "use_desal" -> EmeraldHydrogen
                    "use_h2" -> Color(0xFF38BDF8)
                    "use_hydro_charge" -> HydroViolet
                    "use_cloud" -> SolarAmber
                    "use_aux_losses" -> OtecCoral
                    else -> WaveIndigo
                }
                Triple(line.label, line.mw / totalAlloc, color)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                barSegments.forEach { (_, frac, color) ->
                    if (frac > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(frac)
                                .height(14.dp)
                                .background(color),
                        )
                    }
                }
            }

            Text(
                text = "Tap any line below to inspect the engineering assumption behind each MW.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "SOURCES (${String.format("%.1f", outputs.totalSupplyMw)} MW INST.)",
                style = MaterialTheme.typography.labelSmall,
                color = CyanPrimary,
            )
            sources.forEach { line ->
                LedgerRowItem(
                    line = line,
                    accent = if (line.id == "src_hydro_discharge") HydroViolet else CyanPrimary,
                    expanded = expandedLineId == line.id,
                    onClick = { expandedLineId = if (expandedLineId == line.id) null else line.id },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "USES, STORAGE, LOSSES & EXPORT (${String.format("%.1f", outputs.totalAllocatedMw)} MW)",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldHydrogen,
            )
            uses.forEach { line ->
                val accent = when (line.id) {
                    "use_grid" -> CyanPrimary
                    "use_desal", "use_h2" -> EmeraldHydrogen
                    "use_hydro_charge" -> HydroViolet
                    "use_cloud" -> SolarAmber
                    "use_aux_losses" -> OtecCoral
                    else -> WaveIndigo
                }
                LedgerRowItem(
                    line = line,
                    accent = accent,
                    expanded = expandedLineId == line.id,
                    onClick = { expandedLineId = if (expandedLineId == line.id) null else line.id },
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = statusColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            ) {
                Text(
                    text = "Ledger Check: Sources (${String.format("%.1f", outputs.totalSupplyMw)} MW) − Uses/Losses/Export (${String.format("%.1f", outputs.totalAllocatedMw)} MW) = ${String.format("%.2f", outputs.ledgerResidualMw)} MW residual",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun LedgerRowItem(
    line: EnergyLedgerLine,
    accent: Color,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("ledger_line_${line.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse assumption" else "Expand assumption",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = line.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "${String.format("%.1f", line.mw)} MW (${line.shareOfSupplyPct.roundToInt()}%)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = line.assumption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 22.dp, top = 4.dp),
            )
        }
    }
}

@Composable
fun WaterAndHydrogenBalanceCard(
    outputs: SimulationOutputs,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("water_h2_balance_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = EmeraldHydrogen,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "MASS BALANCE & ARPA-E RECONCILIATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHydrogen,
                    )
                    Text(
                        text = "Water, Brine & Green H₂ Audit",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            // P0-2: SWRO All-in vs ARPA-E Target
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Desalination Specific Energy (Modeled vs. ARPA-E Target)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyanPrimary,
                    )
                    BalanceRow(
                        label = "Modeled All-In Plant SEC (intake, pre, RO, ERD, brine, dist.)",
                        value = "${String.format("%.2f", outputs.desalSpecificEnergyKwhM3)} kWh/m³ (${String.format("%.1f", outputs.desalPowerMw)} MW Inst.)",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BalanceRow(
                        label = "ARPA-E Membrane Target (target, NOT measured baseline)",
                        value = "${String.format("%.2f", outputs.desalArpaETargetKwhM3)} kWh/m³ (~${String.format("%.1f", outputs.desalArpaETargetMw)} MW target)",
                        color = SolarAmber,
                    )
                }
            }

            // P0-3 & P1-8: Water Mass Balance & Homes basis
            BalanceRow(
                label = "Water Mass Balance (50% SWRO recovery)",
                value = "${String.format("%.1f", outputs.seawaterIntakeMgd)} MGD intake = ${String.format("%.1f", outputs.actualDesalMgd)} MGD product + ${String.format("%.1f", outputs.brineOutflowMgd)} MGD brine",
                color = EmeraldHydrogen,
            )
            BalanceRow(
                label = "Brine Discharge & Salinity Margin",
                value = if (outputs.otecColdFlowM3s > 1f) {
                    "70 ppt brine blended 1:12 in ${outputs.otecColdFlowM3s.roundToInt()} m³/s OTEC return (+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt)"
                } else {
                    "No OTEC flow -> Multi-port subsea diffuser mandatory to meet <= +1.0 ppt EPA zone"
                },
                color = if (outputs.brineSalinityDeltaPpt <= 1.0f) EmeraldHydrogen else SolarAmber,
            )
            BalanceRow(
                label = "Household Count Formula (~${String.format("%,d", outputs.householdsWaterServed)} homes)",
                value = "${String.format("%.1f", outputs.actualDesalMgd)} MGD ÷ 300 gal/home/d (100 gpcd × 2.8 persons + ~7% dist./comm.)",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // P1-8: Green Hydrogen Reconciliation
            BalanceRow(
                label = "PEM Electrolyzer (${String.format("%.1f", outputs.electrolyzerInstalledMw)} MW cap)",
                value = "${String.format("%.1f", outputs.hydrogenPowerMw)} MW draw -> ${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d H₂ + ${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/d O₂",
                color = CyanPrimary,
            )
            BalanceRow(
                label = "Electrolysis Energy Scope",
                value = "54 kWh/kg incl. 350-bar compression (liquefaction excluded); reconciles to H₂ line in P0-1 ledger",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BalanceRow(
                label = "Electrolyzer Water Consumed",
                value = "${String.format("%.3f", outputs.electrolyzerWaterMgd)} MGD stoich. (9 L/kg) • ~${String.format("%.3f", outputs.electrolyzerProcessWaterMgd)} MGD incl. DI polishing",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BalanceRow(
    label: String,
    value: String,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = color,
        )
    }
}

@Composable
fun AboutModelDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = CyanPrimary,
            )
        },
        title = {
            Text(text = "About This Model")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Version: ${MegasystemData.MODEL_VERSION}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanPrimary,
                )
                Text(
                    text = "Updated: ${MegasystemData.MODEL_DATE} • Author: ${MegasystemData.MODEL_AUTHOR}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SolarAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "MODELED vs. MEASURED: All capacities, LCOE/LCOW/LCOH, and mass flows are physics-based Phase-1 capacity estimates. Not engineering, financial or investment advice.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Text(
                    text = "Core Ledger & Conservation Rules",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "• Energy: Supply (Wind + Solar + Wave + Net OTEC + Hydro Discharge) = Grid + Desal + H₂ + Cloud Pilot + Hydro Charge + 3.5% Aux Losses + Export/Curtailment.\n• SWRO: 3.50 kWh/m³ all-in modeled vs. 2.40 kWh/m³ ARPA-E membrane target; 50% recovery (Intake = Product + Brine).\n• Hydro Storage: Fuel-free pumped seawater (78% RTE = 88% pump × 89% turbine), not free energy.\n• H₂: 54 kWh/kg incl. 350-bar compression (excl. liquefaction).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Changelog (${MegasystemData.MODEL_VERSION})",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = MegasystemData.MODEL_CHANGELOG,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = { PrivacyPolicyLink() },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
