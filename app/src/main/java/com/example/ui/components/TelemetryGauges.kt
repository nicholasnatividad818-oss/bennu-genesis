package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.WaveIndigo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animated radial arc gauge with graduated tick marks, progress sweep, and glowing tip marker.
 */
@Composable
fun RadialTelemetryGauge(
    fraction: Float,
    accent: Color,
    secondaryAccent: Color = accent,
    centerValue: String,
    centerUnit: String,
    centerSublabel: String,
    gaugeDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    strokeWidth: Dp = 12.dp,
    tickCount: Int = 12,
) {
    val clampedTarget = fraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gauge_sweep",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickInactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = gaugeDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 6.dp.toPx()
            val arcSize = Size(
                width = this.size.width - inset * 2f,
                height = this.size.height - inset * 2f,
            )
            val topLeft = Offset(inset, inset)
            val startAngle = 145f
            val totalSweep = 250f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerTickRadius = (arcSize.width / 2f) + strokePx * 0.52f
            val innerTickRadius = outerTickRadius - 4.dp.toPx()

            // Graduated tick marks around the perimeter
            for (i in 0..tickCount) {
                val frac = i / tickCount.toFloat()
                val angleDeg = startAngle + totalSweep * frac
                val angleRad = angleDeg * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                val tickColor = if (frac <= animatedFraction) accent.copy(alpha = 0.85f) else tickInactiveColor
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + innerTickRadius * cosA, center.y + innerTickRadius * sinA),
                    end = Offset(center.x + outerTickRadius * cosA, center.y + outerTickRadius * sinA),
                    strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Background track arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active sweep arc
            val activeSweep = totalSweep * animatedFraction
            if (activeSweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(secondaryAccent, accent, secondaryAccent),
                        center = center,
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )

                // Glowing tip indicator dot
                val tipAngleRad = (startAngle + activeSweep) * (PI / 180.0)
                val arcRadius = arcSize.width / 2f
                val tipCenter = Offset(
                    x = center.x + arcRadius * cos(tipAngleRad).toFloat(),
                    y = center.y + arcRadius * sin(tipAngleRad).toFloat(),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.35f),
                    radius = strokePx * 0.72f,
                    center = tipCenter,
                )
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.28f,
                    center = tipCenter,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                text = centerUnit,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerSublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Full-width hero telemetry gauge card for total Renewable Output (Wind + Solar + Wave + OTEC).
 */
@Composable
fun RenewableOutputGaugeCard(
    inputs: SimulationInputs,
    outputs: SimulationOutputs,
    modifier: Modifier = Modifier,
) {
    val installedTotal = (
        inputs.windInstalledMw +
            inputs.solarInstalledMw +
            inputs.waveInstalledMw +
            inputs.otecInstalledMw
        ).coerceAtLeast(1f)
    val capacityFactor = (outputs.totalRenewableMw / installedTotal).coerceIn(0f, 1f)
    val hasDeficit = outputs.gridDeficitMw > 1f
    val primaryAccent = if (hasDeficit) ErrorRed else CyanPrimary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gauge_card_renewable"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.45f)),
        tonalElevation = 3.dp,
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
                        text = "POWER TELEMETRY (INST. vs CAP.)",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryAccent,
                    )
                    Text(
                        text = "Coupled Marine Generation",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                StatusChipPill(
                    text = when {
                        hasDeficit -> "-${outputs.gridDeficitMw.roundToInt()} MW Deficit"
                        outputs.gridExportMw > 1f -> "+${outputs.gridExportMw.roundToInt()} MW Export"
                        else -> "Balanced"
                    },
                    accent = if (hasDeficit) ErrorRed else EmeraldHydrogen,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RadialTelemetryGauge(
                    fraction = capacityFactor,
                    accent = primaryAccent,
                    secondaryAccent = EmeraldHydrogen,
                    centerValue = "${outputs.totalRenewableMw.roundToInt()}",
                    centerUnit = "MW INST.",
                    centerSublabel = "${installedTotal.roundToInt()} MW Cap • ${(capacityFactor * 100f).roundToInt()}%",
                    gaugeDescription = "Instantaneous power ${outputs.totalRenewableMw.roundToInt()} MW out of ${installedTotal.roundToInt()} MW nameplate capacity",
                    size = 152.dp,
                    strokeWidth = 13.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SourceTelemetryBar("Offshore Wind", outputs.windMw, inputs.windInstalledMw, CyanPrimary)
                    SourceTelemetryBar("Floating Solar", outputs.solarMw, inputs.solarInstalledMw, SolarAmber)
                    SourceTelemetryBar("Wave (Pilot)", outputs.waveMw, inputs.waveInstalledMw, WaveIndigo)
                    SourceTelemetryBar("OTEC Net", outputs.otecNetMw, inputs.otecInstalledMw, OtecCoral)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PowerClassPill(
                    label = "Nameplate",
                    value = "${outputs.totalInstalledMw.roundToInt()} MW",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                PowerClassPill(
                    label = "Ann. Avg",
                    value = "${outputs.annualAverageGenMw.roundToInt()} MW (${outputs.annualCapacityFactorPct.roundToInt()}% CF)",
                    accent = CyanPrimary,
                    modifier = Modifier.weight(1f),
                )
                PowerClassPill(
                    label = "Firm Baseload",
                    value = "${outputs.firmBaseloadMw.roundToInt()} MW Net",
                    accent = OtecCoral,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PowerClassPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}

@Composable
private fun SourceTelemetryBar(
    label: String,
    actualMw: Float,
    installedMw: Float,
    color: Color,
) {
    val ratio by animateFloatAsState(
        targetValue = (actualMw / max(installedMw, 1f)).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "source_bar",
    )
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${actualMw.roundToInt()} / ${installedMw.roundToInt()} MW",
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}

/**
 * Compact radial telemetry gauge card for Desalination, Hydrogen, or OTEC Efficiency.
 */
@Composable
fun CompactGaugeCard(
    title: String,
    subtitle: String,
    fraction: Float,
    centerValue: String,
    centerUnit: String,
    centerSublabel: String,
    footerPrimary: String,
    footerSecondary: String,
    accent: Color,
    secondaryAccent: Color = accent,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            RadialTelemetryGauge(
                fraction = fraction,
                accent = accent,
                secondaryAccent = secondaryAccent,
                centerValue = centerValue,
                centerUnit = centerUnit,
                centerSublabel = centerSublabel,
                gaugeDescription = "$title $centerValue $centerUnit, $centerSublabel",
                size = 128.dp,
                strokeWidth = 10.dp,
                tickCount = 10,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = footerPrimary,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = footerSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Gravity Pumped-Hydro Storage reservoir level & flow telemetry card with custom Canvas tank gauge.
 */
@Composable
fun GravityStorageGaugeCard(
    inputs: SimulationInputs,
    outputs: SimulationOutputs,
    modifier: Modifier = Modifier,
) {
    val socFraction = (outputs.currentStoredMwh / max(outputs.storageCapacityMwh, 1f)).coerceIn(0f, 1f)
    val animatedSoc by animateFloatAsState(
        targetValue = socFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hydro_soc",
    )

    val flowStatus = when {
        outputs.hydroChargeMw > 1f -> "Pumping +${outputs.hydroChargeMw.roundToInt()} MW"
        outputs.hydroDischargeMw > 1f -> "Generating ${outputs.hydroDischargeMw.roundToInt()} MW"
        else -> "Standby Reserve"
    }
    val flowAccent = when {
        outputs.hydroChargeMw > 1f -> EmeraldHydrogen
        outputs.hydroDischargeMw > 1f -> SolarAmber
        else -> HydroViolet
    }

    val tankBorderColor = MaterialTheme.colorScheme.outline
    val tankTrackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gauge_card_gravity_storage"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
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
                        text = "GRAVITY STORAGE RESERVOIR • ${outputs.storageRoundTripEffPct.roundToInt()}% RTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = HydroViolet,
                    )
                    Text(
                        text = "Fuel-Free Pumped Hydro (Not Free Energy)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                StatusChipPill(text = flowStatus, accent = flowAccent)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Custom Reservoir Column Gauge
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 128.dp)
                        .semantics {
                            contentDescription = "Gravity storage ${(socFraction * 100f).roundToInt()} percent charged"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        val tankPath = Path().apply {
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    left = 0f,
                                    top = 0f,
                                    right = size.width,
                                    bottom = size.height,
                                    cornerRadius = corner,
                                ),
                            )
                        }

                        drawRoundRect(
                            color = tankTrackColor,
                            cornerRadius = corner,
                        )

                        clipPath(tankPath) {
                            val waterHeight = size.height * animatedSoc
                            val waterTop = size.height - waterHeight
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(CyanPrimary.copy(alpha = 0.85f), HydroViolet),
                                    startY = waterTop,
                                    endY = size.height,
                                ),
                                topLeft = Offset(0f, waterTop),
                                size = Size(size.width, waterHeight),
                            )
                            // Waterline meniscus highlight
                            drawLine(
                                color = Color.White.copy(alpha = 0.75f),
                                start = Offset(0f, waterTop),
                                end = Offset(size.width, waterTop),
                                strokeWidth = 2.dp.toPx(),
                            )
                        }

                        // Level reference ticks (25%, 50%, 75%)
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            val y = size.height * frac
                            drawLine(
                                color = tankBorderColor.copy(alpha = 0.7f),
                                start = Offset(size.width - 12.dp.toPx(), y),
                                end = Offset(size.width - 2.dp.toPx(), y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        drawRoundRect(
                            color = HydroViolet.copy(alpha = 0.75f),
                            cornerRadius = corner,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(socFraction * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "SoC",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StorageStatRow(
                        label = "Stored Energy & Max Discharge",
                        value = "${outputs.currentStoredMwh.roundToInt()} / ${outputs.storageCapacityMwh.roundToInt()} MWh • Max ${outputs.maxHydroRatedMw.roundToInt()} MW",
                        accent = HydroViolet,
                    )
                    StorageStatRow(
                        label = "Discharge Duration",
                        value = "${String.format("%.1f", outputs.hoursAtRatedDischarge)}h @ max MW • ${String.format("%.1f", outputs.calmNightDesalCarryHours)}h calm-night carry",
                        accent = CyanPrimary,
                    )
                    StorageStatRow(
                        label = "Reservoir Volume & Head",
                        value = "${String.format("%.2f", outputs.reservoirVolumeMillionM3)}M m³ @ ${inputs.reservoirHeadM.roundToInt()} m head (78% RTE)",
                        accent = MaterialTheme.colorScheme.onSurface,
                    )
                    StorageStatRow(
                        label = "12-Mo Min SoC (Lull Audit)",
                        value = "${outputs.seasonalStress.minStorageSocPct.roundToInt()}% min reserve SoC",
                        accent = if (outputs.seasonalStress.minStorageSocPct >= 15f) EmeraldHydrogen else SolarAmber,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageStatRow(
    label: String,
    value: String,
    accent: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusChipPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
            )
        }
    }
}
