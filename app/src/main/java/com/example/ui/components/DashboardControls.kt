package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlarmSeverity
import com.example.model.DispatchPriority
import com.example.model.FinancialAnalysisReport
import com.example.model.PermittingMilestone
import com.example.model.PinnedBaseline
import com.example.model.ScadaAlarm
import com.example.model.ScadaFaultMode
import com.example.model.SimulationOutputs
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SolarAmber
import kotlin.math.roundToInt

/**
 * Interactive 24-hour diurnal scrubber card with Play/Pause loop and Live snapshot reset.
 */
@Composable
fun DashboardScrubberCard(
    scrubberHour: Int?,
    isPlaying: Boolean,
    onSelectHour: (Int?) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeHour = scrubberHour ?: 12
    val timeLabel = if (scrubberHour == null) "Live Snapshot" else String.format("%02d:00 Hr", activeHour)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_scrubber_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("dashboard_scrubber_play"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause 24h cycle" else "Play 24h diurnal cycle",
                            tint = CyanPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = "24-Hour Diurnal Scrubber",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (scrubberHour == null) EmeraldHydrogen else SolarAmber,
                        )
                    }
                }
                if (scrubberHour != null) {
                    TextButton(
                        onClick = { onSelectHour(null) },
                        modifier = Modifier.testTag("dashboard_scrubber_live_reset"),
                    ) {
                        Text("Back to Live")
                    }
                }
            }
            Slider(
                value = activeHour.toFloat(),
                onValueChange = { onSelectHour(it.roundToInt().coerceIn(0, 23)) },
                valueRange = 0f..23f,
                steps = 22,
                colors = SliderDefaults.colors(
                    thumbColor = CyanPrimary,
                    activeTrackColor = CyanPrimary,
                ),
                modifier = Modifier.testTag("dashboard_hour_scrubber"),
            )
        }
    }
}

/**
 * Quick Dispatch Priority & Fault Injection controls right on the Dashboard.
 */
@Composable
fun DashboardDispatchFaultBar(
    dispatchPriority: DispatchPriority,
    faultMode: ScadaFaultMode,
    onSelectDispatch: (DispatchPriority) -> Unit,
    onSelectFault: (ScadaFaultMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DispatchPriority.entries.forEach { priority ->
                FilterChip(
                    selected = dispatchPriority == priority,
                    onClick = { onSelectDispatch(priority) },
                    label = { Text(priority.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    modifier = Modifier.testTag("dash_dispatch_${priority.name.lowercase()}"),
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScadaFaultMode.entries.forEach { mode ->
                val isSelected = faultMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFault(mode) },
                    label = { Text(mode.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (mode == ScadaFaultMode.NONE) {
                            EmeraldHydrogen.copy(alpha = 0.22f)
                        } else {
                            ErrorRed.copy(alpha = 0.22f)
                        },
                    ),
                    modifier = Modifier.testTag("dash_fault_${mode.name.lowercase()}"),
                )
            }
        }
    }
}

/**
 * Pinned Baseline comparison banner showing live +/- deltas across the 4 primary metrics.
 */
@Composable
fun DashboardBaselineBanner(
    baseline: PinnedBaseline?,
    currentOutputs: SimulationOutputs,
    onPinCurrent: () -> Unit,
    onClearBaseline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_baseline_banner"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (baseline != null) EmeraldHydrogen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        if (baseline == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reference Baseline", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Pin current state or any Vault scenario to track gauge deltas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onPinCurrent,
                    modifier = Modifier.testTag("dashboard_pin_baseline_button"),
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pin Baseline")
                }
            }
        } else {
            val dMw = currentOutputs.totalRenewableMw - baseline.outputs.totalRenewableMw
            val dMgd = currentOutputs.actualDesalMgd - baseline.outputs.actualDesalMgd
            val dH2t = (currentOutputs.actualHydrogenKgDay - baseline.outputs.actualHydrogenKgDay) / 1000f
            val dGwh = (currentOutputs.currentStoredMwh - baseline.outputs.currentStoredMwh) / 1000f
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BASELINE Δ • ${baseline.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHydrogen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onClearBaseline,
                        modifier = Modifier.size(28.dp).testTag("dashboard_clear_baseline_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear pinned baseline",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DeltaPill("Power", String.format("%+.0f MW", dMw), dMw >= 0f)
                    DeltaPill("Water", String.format("%+.1f MGD", dMgd), dMgd >= 0f)
                    DeltaPill("Green H₂", String.format("%+.1f t/d", dH2t), dH2t >= 0f)
                    DeltaPill("Hydro", String.format("%+.2f GWh", dGwh), dGwh >= 0f)
                }
            }
        }
    }
}

@Composable
private fun DeltaPill(label: String, deltaText: String, positive: Boolean) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            deltaText,
            style = MaterialTheme.typography.labelMedium,
            color = if (positive) EmeraldHydrogen else SolarAmber,
        )
    }
}

/**
 * Next-level Engineering Workbench quick-navigation cards linking to SCADA Fault Lab,
 * Marine Plume & Permitting, and Bankability & Tornado Studio.
 */
@Composable
fun DashboardWorkbenchHub(
    alarms: List<ScadaAlarm>,
    milestones: List<PermittingMilestone>,
    financialReport: FinancialAnalysisReport,
    isProUnlocked: Boolean = false,
    onOpenFaultLab: () -> Unit,
    onOpenPlumePermitting: () -> Unit,
    onOpenFinanceTornado: () -> Unit,
    onOpenProUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val criticalCount = alarms.count { it.severity == AlarmSeverity.CRITICAL }
    val warnCount = alarms.count { it.severity == AlarmSeverity.WARNING }
    val alarmSubtitle = when {
        criticalCount > 0 -> "$criticalCount CRITICAL • Tap to inspect N-1 contingency & mitigation"
        warnCount > 0 -> "$warnCount WARNING • Tap to inspect operational thresholds"
        else -> "ALL NOMINAL • Inject OTEC, storm, islanding, or SWRO faults"
    }
    val alarmColor = when {
        criticalCount > 0 -> ErrorRed
        warnCount > 0 -> SolarAmber
        else -> EmeraldHydrogen
    }
    val clearedPermits = milestones.count { it.completed }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Engineering & Finance Workbench",
            style = MaterialTheme.typography.titleMedium,
        )
        WorkbenchNavCard(
            eyebrow = "SCADA FAULT LAB & ALARMS",
            title = "Contingency Drills & Threshold Log",
            subtitle = alarmSubtitle,
            accent = alarmColor,
            icon = Icons.Filled.Warning,
            testTag = "dashboard_open_fault_lab",
            onClick = onOpenFaultLab,
        )
        WorkbenchNavCard(
            eyebrow = "ECOLOGY & REGULATORY • $clearedPermits/${milestones.size} CLEARED",
            title = "Subsea Plume Dispersion & Permitting",
            subtitle = "Inspect 0–500 m brine dilution curve & NEPA / NPDES / BOEM / FERC tracker",
            accent = CyanPrimary,
            icon = Icons.Filled.Water,
            testTag = "dashboard_open_plume_permitting",
            onClick = onOpenPlumePermitting,
        )
        WorkbenchNavCard(
            eyebrow = if (isProUnlocked) {
                "BANKABILITY [PRO] • ${String.format("%.1f", financialReport.projectIrrPct)}% IRR • ${if (financialReport.npvBillions >= 0f) "+" else ""}$${String.format("%.2f", financialReport.npvBillions)}B NPV"
            } else {
                "PRO PAYWALL • IRR ${String.format("%.1f", financialReport.projectIrrPct)}% PREVIEW"
            },
            title = "Project Finance & Tornado Studio",
            subtitle = if (isProUnlocked) {
                "Model 45V H₂ PTC, 30% ITC, WACC, PPA tariffs & IRR sensitivity tornado"
            } else {
                "Unlock Bennu Pro for 45V PTC, 30% ITC, WACC & full IRR sensitivity tornado"
            },
            accent = SolarAmber,
            icon = Icons.Filled.AttachMoney,
            testTag = "dashboard_open_finance_tornado",
            onClick = onOpenFinanceTornado,
        )
        WorkbenchNavCard(
            eyebrow = if (isProUnlocked) "BENNU PRO LICENSED • PLAY BILLING" else "MONETIZATION & LICENSING • PLAY BILLING",
            title = if (isProUnlocked) "Bennu Pro Active & Sponsor Branding" else "Unlock Bennu Pro & Enterprise Licensing",
            subtitle = "Manage Google Play subscriptions, one-time commercial licenses & sponsor-branded PDFs",
            accent = if (isProUnlocked) EmeraldHydrogen else SolarAmber,
            icon = Icons.Filled.WorkspacePremium,
            testTag = "dashboard_open_pro_upgrade",
            onClick = onOpenProUpgrade,
        )
    }
}

@Composable
private fun WorkbenchNavCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
            )
        }
    }
}
