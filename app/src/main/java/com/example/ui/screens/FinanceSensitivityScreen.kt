package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FinanceInputs
import com.example.model.FinancialAnalysisReport
import com.example.model.SensitivityBar
import com.example.ui.components.LabeledSlider
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HydroViolet
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FinanceSensitivityScreen(
    financeInputs: FinanceInputs,
    report: FinancialAnalysisReport,
    isProUnlocked: Boolean = false,
    onOpenProUpgrade: () -> Unit = {},
    onUpdateFinanceInputs: ((FinanceInputs) -> FinanceInputs) -> Unit,
    modifier: Modifier = Modifier,
) {
    val irrColor = when {
        report.projectIrrPct >= financeInputs.waccPct + 2.5f -> EmeraldHydrogen
        report.projectIrrPct >= financeInputs.waccPct -> SolarAmber
        else -> ErrorRed
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PROJECT FINANCE & POLICY STACK",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                )
                Text(
                    text = "Bankability & Tornado Studio",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Model 25-year unlevered IRR, NPV, 45V H₂ PTC, 30% ITC, and multi-factor sensitivity across power, water, and hydrogen offtake.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Top Financial Metrics Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, irrColor.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FinKpi("Project IRR", "${String.format("%.1f", report.projectIrrPct)}%", irrColor)
                        FinKpi(
                            "25-Yr NPV",
                            "${if (report.npvBillions >= 0f) "+" else ""}$${String.format("%.2f", report.npvBillions)}B",
                            if (report.npvBillions >= 0f) EmeraldHydrogen else ErrorRed,
                        )
                        FinKpi("Payback", "${String.format("%.1f", report.paybackYears)} yrs", CyanPrimary)
                        FinKpi("Net CapEx", "$${String.format("%.2f", report.netCapexAfterItcBillions)}B", SolarAmber)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FinKpi("Gross Rev", "$${report.annualRevenueMillions.roundToInt()}M/yr", CyanPrimary)
                        FinKpi("45V Credits", "$${report.annualCreditsMillions.roundToInt()}M/yr", EmeraldHydrogen)
                        FinKpi("OpEx", "$${report.annualOpexMillions.roundToInt()}M/yr", OtecCoral)
                        FinKpi("EBITDA", "$${report.annualEbitdaMillions.roundToInt()}M/yr", HydroViolet)
                    }
                }
            }
        }

        if (!isProUnlocked) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("finance_paywall_card"),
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
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked behind Bennu Pro paywall",
                                tint = SolarAmber,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "BENNU PRO REQUIRED • BANKABILITY & TORNADO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SolarAmber,
                            )
                        }
                        Text(
                            text = "IRR Tornado Sensitivity charts, 45V H₂ tax credit toggles, 30% ITC modeling, WACC stress testing, and custom offtake tariffs are gated behind Bennu Pro & Enterprise Site Licenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenProUpgrade,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("finance_unlock_pro_button"),
                        ) {
                            Text("Unlock Tornado & Financial Modeling")
                        }
                    }
                }
            }
        } else {
            // Tornado Sensitivity Chart Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("finance_tornado_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "IRR Tornado Sensitivity (Base ${String.format("%.1f", report.projectIrrPct)}%)",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        report.sensitivityBars.forEach { bar ->
                            TornadoRow(bar = bar)
                        }
                    }
                }
            }

            // Policy Incentives & Tariffs Sliders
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
                        Text(
                            text = "Offtake Tariffs & Policy Credits",
                            style = MaterialTheme.typography.titleMedium,
                        )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("IRA 45V Green H₂ PTC ($3.00/kg)", style = MaterialTheme.typography.bodyMedium)
                            Text("10-year production credit on electrolytic H₂", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = financeInputs.apply45vH2Credit,
                            onCheckedChange = { enabled ->
                                onUpdateFinanceInputs { it.copy(apply45vH2Credit = enabled) }
                            },
                            modifier = Modifier.testTag("switch_45v_ptc"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("30% Clean Energy ITC", style = MaterialTheme.typography.bodyMedium)
                            Text("Upfront investment tax credit reducing net CapEx", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = financeInputs.apply30PctItc,
                            onCheckedChange = { enabled ->
                                onUpdateFinanceInputs { it.copy(apply30PctItc = enabled) }
                            },
                            modifier = Modifier.testTag("switch_30pct_itc"),
                        )
                    }

                    LabeledSlider(
                        label = "Weighted Avg Cost of Capital (WACC)",
                        valueText = "${String.format("%.1f", financeInputs.waccPct)}%",
                        value = financeInputs.waccPct,
                        valueRange = 4.0f..11.0f,
                        onValueChange = { v -> onUpdateFinanceInputs { it.copy(waccPct = v) } },
                        accent = HydroViolet,
                        testTag = "slider_fin_wacc",
                    )
                    LabeledSlider(
                        label = "Coastal Grid PPA Tariff",
                        valueText = "$${financeInputs.electricityTariffUsdMwh.roundToInt()}/MWh",
                        value = financeInputs.electricityTariffUsdMwh,
                        valueRange = 35f..150f,
                        onValueChange = { v -> onUpdateFinanceInputs { it.copy(electricityTariffUsdMwh = v) } },
                        accent = CyanPrimary,
                        testTag = "slider_fin_ppa",
                    )
                    LabeledSlider(
                        label = "Desalinated Water Offtake",
                        valueText = "$${String.format("%.2f", financeInputs.waterTariffUsdM3)}/m³",
                        value = financeInputs.waterTariffUsdM3,
                        valueRange = 0.80f..3.00f,
                        onValueChange = { v -> onUpdateFinanceInputs { it.copy(waterTariffUsdM3 = v) } },
                        accent = EmeraldHydrogen,
                        testTag = "slider_fin_water",
                    )
                    LabeledSlider(
                        label = "Green H₂ Offtake Price",
                        valueText = "$${String.format("%.2f", financeInputs.h2OfftakeUsdKg)}/kg",
                        value = financeInputs.h2OfftakeUsdKg,
                        valueRange = 2.0f..8.0f,
                        onValueChange = { v -> onUpdateFinanceInputs { it.copy(h2OfftakeUsdKg = v) } },
                        accent = SolarAmber,
                        testTag = "slider_fin_h2",
                    )
                }
            }
        }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun TornadoRow(bar: SensitivityBar) {
    val minVal = 0f
    val maxVal = 24f
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val baseLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(bar.factorLabel, style = MaterialTheme.typography.labelMedium)
            Text(
                text = "${String.format("%.1f", min(bar.lowIrrPct, bar.highIrrPct))}% – ${String.format("%.1f", max(bar.lowIrrPct, bar.highIrrPct))}%",
                style = MaterialTheme.typography.labelSmall,
                color = CyanPrimary,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val w = size.width
            val h = size.height
            fun xFor(irr: Float): Float = ((irr.coerceIn(minVal, maxVal) - minVal) / (maxVal - minVal)) * w

            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            val baseX = xFor(bar.baseIrrPct)
            val loX = xFor(min(bar.lowIrrPct, bar.highIrrPct))
            val hiX = xFor(max(bar.lowIrrPct, bar.highIrrPct))

            if (baseX > loX) {
                drawRect(
                    color = OtecCoral.copy(alpha = 0.85f),
                    topLeft = Offset(loX, 2.dp.toPx()),
                    size = Size(baseX - loX, h - 4.dp.toPx()),
                )
            }
            if (hiX > baseX) {
                drawRect(
                    color = EmeraldHydrogen.copy(alpha = 0.85f),
                    topLeft = Offset(baseX, 2.dp.toPx()),
                    size = Size(hiX - baseX, h - 4.dp.toPx()),
                )
            }
            drawLine(
                color = baseLineColor,
                start = Offset(baseX, 0f),
                end = Offset(baseX, h),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}

@Composable
private fun FinKpi(label: String, value: String, accent: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
        )
    }
}
