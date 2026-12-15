package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoastalStationsCatalog
import com.example.model.CoastalBuoyStation
import com.example.model.LiveBuoyReading
import com.example.model.SeasonalStressReport
import com.example.ui.BuoyUiState
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun LiveBuoyTelemetryCard(
    selectedStation: CoastalBuoyStation,
    buoyState: BuoyUiState,
    onSelectStation: (CoastalBuoyStation) -> Unit,
    onRefresh: () -> Unit,
    onApplyToSimulator: (LiveBuoyReading) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = buoyState is BuoyUiState.Success
    val statusBadgeText = when (buoyState) {
        is BuoyUiState.Idle -> "SCENARIO DEFAULTS (NOT LIVE)"
        is BuoyUiState.Loading -> "FETCHING TELEMETRY…"
        is BuoyUiState.Error -> "OFFLINE / STALE — DEFAULTS ACTIVE"
        is BuoyUiState.Success -> {
            val ageMin = ((System.currentTimeMillis() - buoyState.reading.fetchedAtEpochMs) / 60_000L).coerceAtLeast(0L)
            if (ageMin >= 30L) "STALE BUOY FEED (${ageMin}m OLD)" else "LIVE BUOY • STATION ${buoyState.reading.stationId.uppercase()}"
        }
    }
    val statusColor = when (buoyState) {
        is BuoyUiState.Idle -> SolarAmber
        is BuoyUiState.Loading -> CyanPrimary
        is BuoyUiState.Error -> ErrorRed
        is BuoyUiState.Success -> {
            val ageMin = ((System.currentTimeMillis() - buoyState.reading.fetchedAtEpochMs) / 60_000L).coerceAtLeast(0L)
            if (ageMin >= 30L) SolarAmber else EmeraldHydrogen
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isLive) statusColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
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
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = statusBadgeText,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                        )
                        Text(
                            text = "${selectedStation.name} (${selectedStation.id.uppercase()})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("buoy_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Fetch live marine buoy telemetry",
                        tint = CyanPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoastalStationsCatalog.stations.forEach { station ->
                    FilterChip(
                        selected = station.id == selectedStation.id,
                        onClick = { onSelectStation(station) },
                        label = { Text(station.name.substringBefore(",")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier.testTag("buoy_station_${station.id}"),
                    )
                }
            }

            Text(
                text = "${selectedStation.note} • Refresh cadence: ${selectedStation.refreshCadenceLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (buoyState) {
                is BuoyUiState.Idle -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = SolarAmber.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "Currently showing modeled Scenario Defaults (not live telemetry). Press below to query Open-Meteo buoy coordinates with timestamped verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buoy_fetch_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Live Ocean & Weather Conditions")
                    }
                }

                is BuoyUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = CyanPrimary,
                        )
                        Text(
                            text = "Querying Open-Meteo marine & weather feeds (${selectedStation.id.uppercase()})…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is BuoyUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = ErrorRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "STALE / OFFLINE FALLBACK: Live buoy feed unavailable (${buoyState.message}). Active numbers remain modeled Scenario Defaults.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed,
                            )
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("buoy_retry_button"),
                            ) {
                                Text("Retry Live Buoy Feed")
                            }
                        }
                    }
                }

                is BuoyUiState.Success -> {
                    val r = buoyState.reading
                    val ageMin = ((System.currentTimeMillis() - r.fetchedAtEpochMs) / 60_000L).coerceAtLeast(0L)
                    val isStale = ageMin >= 30L
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BuoyChip("Wind (10m)", "${String.format("%.1f", r.windSpeedMs)} m/s", CyanPrimary, Modifier.weight(1f))
                            BuoyChip("Solar", "${r.solarIrradianceWm2.roundToInt()} W/m²", SolarAmber, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BuoyChip("Wave Hs", "${String.format("%.1f", r.waveHeightM)} m", HydroViolet, Modifier.weight(1f))
                            BuoyChip(
                                label = if (r.sstEstimated) "SST (Est.)" else "SST (Sat/Buoy)",
                                value = "${String.format("%.1f", r.seaSurfaceTempC)}°C",
                                accent = OtecCoral,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = (if (isStale) SolarAmber else EmeraldHydrogen).copy(alpha = 0.10f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Source: ${r.dataProvider} • Station ${r.stationId.uppercase()} (${String.format("%.2f", r.latitude)}, ${String.format("%.2f", r.longitude)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Observed ISO: ${r.observedAtIso} • Fetched ${ageMin}m ago • Cadence: ${r.refreshCadenceLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isStale) SolarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isStale) {
                                Text(
                                    text = "WARNING: Feed older than 30 min — tap refresh before citing live field conditions.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber,
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onApplyToSimulator(r) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_buoy_button"),
                    ) {
                        Text("Apply Live Buoy Data to Simulator")
                    }
                }
            }
        }
    }
}

@Composable
private fun BuoyChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}

@Composable
fun SeasonalStressCard(
    report: SeasonalStressReport,
    modifier: Modifier = Modifier,
) {
    val reliabilityColor = when {
        report.annualReliabilityPct >= 97f -> EmeraldHydrogen
        report.annualReliabilityPct >= 90f -> SolarAmber
        else -> ErrorRed
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "8,760-HR ANNUAL STRESS TEST",
                        style = MaterialTheme.typography.labelSmall,
                        color = reliabilityColor,
                    )
                    Text(
                        text = "12-Month Seasonal Dispatch & Drought Lulls",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = reliabilityColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "${String.format("%.1f", report.annualReliabilityPct)}% Uptime",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = reliabilityColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuoyChip(
                        label = "Water Uptime",
                        value = "${String.format("%.1f", report.waterReliabilityPct)}%",
                        accent = EmeraldHydrogen,
                        modifier = Modifier.weight(1f),
                    )
                    BuoyChip(
                        label = "Min Hydro SoC",
                        value = "${report.minStorageSocPct.roundToInt()}%",
                        accent = HydroViolet,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuoyChip(
                        label = "Curtailed",
                        value = "${report.annualCurtailedGwh.roundToInt()} GWh/yr",
                        accent = SolarAmber,
                        modifier = Modifier.weight(1f),
                    )
                    BuoyChip(
                        label = "Deficit Hrs",
                        value = "${report.annualGridDeficitHours} h/yr",
                        accent = if (report.annualGridDeficitHours == 0) EmeraldHydrogen else OtecCoral,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val maxGwh = max(
                report.monthlyPoints.maxOfOrNull { max(it.totalGenGwh, it.totalLoadGwh) } ?: 300f,
                50f,
            ) * 1.1f

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            ) {
                val points = report.monthlyPoints
                if (points.isEmpty()) return@Canvas
                val w = size.width
                val h = size.height
                val slotW = w / points.size.toFloat()
                val barW = slotW * 0.54f

                points.forEachIndexed { idx, pt ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    val genH = (pt.totalGenGwh / maxGwh) * h
                    val barColor = if (pt.reliabilityPct >= 97f) {
                        CyanPrimary
                    } else if (pt.reliabilityPct >= 90f) {
                        SolarAmber
                    } else {
                        OtecCoral
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, h - genH),
                        size = Size(barW, genH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )

                    val loadY = h - (pt.totalLoadGwh / maxGwh) * h
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f),
                        start = Offset(left - 2.dp.toPx(), loadY),
                        end = Offset(left + barW + 2.dp.toPx(), loadY),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                report.monthlyPoints.forEach { pt ->
                    Text(
                        text = pt.monthLabel.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "Bars show monthly clean generation (GWh) vs. horizontal target demand markers across 3-day synoptic wind/wave lulls.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
