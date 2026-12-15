package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AlarmSeverity
import com.example.model.DispatchPriority
import com.example.model.EngineeringUnitSystem
import com.example.model.ScadaAlarm
import com.example.model.ScadaFaultMode
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

@Composable
fun FaultLabScreen(
    inputs: SimulationInputs,
    outputs: SimulationOutputs,
    alarms: List<ScadaAlarm>,
    unitSystem: EngineeringUnitSystem,
    onSelectFaultMode: (ScadaFaultMode) -> Unit,
    onSelectDispatchPriority: (DispatchPriority) -> Unit,
    modifier: Modifier = Modifier,
) {
    val waterLabel = if (unitSystem == EngineeringUnitSystem.SI_METRIC) {
        "${String.format("%,d", outputs.actualDesalM3Day.roundToInt())} m³/d"
    } else {
        "${String.format("%.1f", outputs.actualDesalMgd)} MGD"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "N-1 CONTINGENCY & SCADA THRESHOLDS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inputs.faultMode == ScadaFaultMode.NONE) CyanPrimary else ErrorRed,
                )
                Text(
                    text = "SCADA Fault Lab & Alarms",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Inject coastal hardware faults and re-order load-shedding priorities to verify municipal water and critical grid survival margins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // N-1 Survival Snapshot Strip
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (outputs.gridDeficitMw > 1f) ErrorRed.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SurvivalMetric("Active Gen", "${outputs.totalRenewableMw.roundToInt()} MW Inst.", CyanPrimary)
                    SurvivalMetric(
                        "Grid Served",
                        "${outputs.gridServedMw.roundToInt()} MW",
                        if (outputs.gridDeficitMw > 1f) ErrorRed else EmeraldHydrogen,
                    )
                    SurvivalMetric("RO Water", waterLabel, CyanPrimary)
                    SurvivalMetric("Hydro Reserve", "${String.format("%.1f", outputs.storageAutonomyHours)}h", HydroViolet)
                }
            }
        }

        // Dispatch Priority Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Load-Shedding Dispatch Priority",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DispatchPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = inputs.dispatchPriority == priority,
                            onClick = { onSelectDispatchPriority(priority) },
                            label = { Text(priority.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.testTag("fault_dispatch_${priority.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Fault Injection Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Inject Contingency Fault",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (inputs.faultMode != ScadaFaultMode.NONE) {
                    OutlinedButton(
                        onClick = { onSelectFaultMode(ScadaFaultMode.NONE) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldHydrogen),
                        modifier = Modifier.testTag("fault_clear_button"),
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Clear Fault")
                    }
                }
            }
        }

        items(ScadaFaultMode.entries, key = { it.name }) { mode ->
            val selected = inputs.faultMode == mode
            val accent = when {
                mode == ScadaFaultMode.NONE && selected -> EmeraldHydrogen
                selected -> ErrorRed
                else -> MaterialTheme.colorScheme.outline
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectFaultMode(mode) }
                    .testTag("fault_mode_${mode.name.lowercase()}"),
                shape = MaterialTheme.shapes.medium,
                color = if (selected) accent.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                        )
                        if (selected) {
                            Text(
                                text = if (mode == ScadaFaultMode.NONE) "NOMINAL" else "ACTIVE FAULT",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    }
                    Text(
                        text = mode.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Live SCADA Alarms Log
        item {
            Text(
                text = "Live SCADA Threshold Alarms (${alarms.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(alarms, key = { it.id }) { alarm ->
            val alarmColor = when (alarm.severity) {
                AlarmSeverity.CRITICAL -> ErrorRed
                AlarmSeverity.WARNING -> SolarAmber
                AlarmSeverity.NOMINAL -> EmeraldHydrogen
            }
            val icon = when (alarm.severity) {
                AlarmSeverity.CRITICAL -> Icons.Filled.Error
                AlarmSeverity.WARNING -> Icons.Filled.Warning
                AlarmSeverity.NOMINAL -> Icons.Filled.CheckCircle
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scada_alarm_${alarm.id}"),
                shape = MaterialTheme.shapes.medium,
                color = alarmColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, alarmColor.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(alarmColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = alarm.severity.name,
                            tint = alarmColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${alarm.severity.name} • ${alarm.subsystem.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = alarmColor,
                        )
                        Text(
                            text = alarm.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = alarm.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Protocol: ${alarm.mitigation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SurvivalMetric(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
