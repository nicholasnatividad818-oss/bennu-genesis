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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiReportRepository
import com.example.domain.MegasystemData
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.ui.AdvisorUiState
import com.example.ui.AdvisorViewModel
import com.example.ui.components.ReportAnswerDialog
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SolarAmber

private val quickAdvisorPrompts = listOf(
    "Optimize LCOW & LCOE" to "Review my current Phase-1 capacities, LCOE, LCOW, and LCOH. Suggest concrete sizing adjustments to lower water and hydrogen unit cost while maintaining >97% annual uptime.",
    "OTEC ΔT & Pipe Viability" to "Evaluate OTEC thermodynamic feasibility and 800 m cold-water pipe risks for my active site telemetry, including brine dilution synergy.",
    "Permitting & EIA Memo" to "Draft a concise multi-agency marine permitting & environmental impact mitigation checklist covering subsea fish screens, brine plume limits, seawater hydro basin lining, and Cloud Tower governance.",
    "12-Month Stress Audit" to "Inspect my 12-month stress-test reliability, curtailment, and minimum pumped-hydro reservoir SoC. Identify single-point failure risks and mitigation steps.",
)

@Composable
fun AdvisorScreen(
    advisorViewModel: AdvisorViewModel,
    activeSiteName: String,
    inputs: SimulationInputs,
    outputs: SimulationOutputs,
    feasibilityInputs: FeasibilityInputs,
    feasibilityReport: FeasibilityReport,
    onOpenImpactBenchmarks: () -> Unit,
    onExportPdfDossier: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by advisorViewModel.uiState.collectAsStateWithLifecycle()
    val messages by advisorViewModel.messages.collectAsStateWithLifecycle()
    var questionInput by remember { mutableStateOf("") }
    var reportedAnswer by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    reportedAnswer?.let { answer ->
        ReportAnswerDialog(
            onSubmit = { reason -> AiReportRepository(context.applicationContext).submit(answer, reason) },
            onDismiss = { reportedAnswer = null },
        )
    }

    val sendQuestion: (String) -> Unit = { q ->
        advisorViewModel.askEngineeringAdvisor(
            question = q,
            siteName = activeSiteName,
            inputs = inputs,
            outputs = outputs,
            feasibilityInputs = feasibilityInputs,
            report = feasibilityReport,
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI ENGINEERING & PERMITTING COPILOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                    Text(
                        text = "Bennu Technical Advisor",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { advisorViewModel.clearHistory() },
                        modifier = Modifier.testTag("advisor_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear advisor conversation",
                        )
                    }
                }
            }
        }

        // Context strip + Quick Actions for Benchmarks & PDF
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Uses your current model: $activeSiteName (${feasibilityReport.overallScore}/100) • ${String.format("%.1f", outputs.seasonalStress.annualReliabilityPct)}% 12-mo uptime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onExportPdfDossier,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("advisor_export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Dossier")
                        }
                        FilledTonalButton(
                            onClick = onOpenImpactBenchmarks,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("advisor_open_impact_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impact & Guardrails")
                        }
                    }
                }
            }
        }

        // Quick-prompt engineering chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Engineering & Permitting Audits",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickAdvisorPrompts.forEachIndexed { idx, (label, prompt) ->
                        AssistChip(
                            onClick = { sendQuestion(prompt) },
                            enabled = uiState !is AdvisorUiState.Loading && uiState !is AdvisorUiState.Streaming,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("advisor_chip_$idx"),
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Answers come from Google Gemini and can be wrong. Check them before you rely on them, and " +
                    "don't enter personal or confidential information.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Prompt input box
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = questionInput,
                    onValueChange = { questionInput = it },
                    placeholder = { Text("Ask about OTEC, brine dilution, LCOE, or permitting…") },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advisor_input_field"),
                )
                Button(
                    onClick = {
                        val q = questionInput
                        questionInput = ""
                        sendQuestion(q)
                    },
                    enabled = questionInput.isNotBlank() &&
                        uiState !is AdvisorUiState.Loading &&
                        uiState !is AdvisorUiState.Streaming,
                    modifier = Modifier.testTag("advisor_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Ask Gemini engineering advisor",
                    )
                }
            }
        }

        // Conversation history
        items(messages) { msg ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (msg.isUser) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (msg.isUser) CyanPrimary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (msg.isUser) "ENGINEER QUERY" else "GEMINI ADVISOR BRIEF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.isUser) CyanPrimary else EmeraldHydrogen,
                    )
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!msg.isUser) {
                        TextButton(
                            onClick = { reportedAnswer = msg.text },
                            modifier = Modifier.testTag("advisor_report_button"),
                        ) {
                            Text("Report this answer")
                        }
                    }
                }
            }
        }

        // Active streaming / loading / error state
        when (val state = uiState) {
            is AdvisorUiState.Loading -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CyanPrimary,
                            )
                            Text("Analyzing telemetry and coastal permitting constraints…")
                        }
                    }
                }
            }

            is AdvisorUiState.Streaming -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, EmeraldHydrogen.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "STREAMING ENGINEERING ANALYSIS…",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber,
                            )
                            Text(
                                text = state.text,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            is AdvisorUiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ErrorRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            else -> Unit
        }

        // Phase-1 Phased CapEx Ranges Card (Page 7: ranges with basis, no invented precision)
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("advisor_capex_ranges_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "PHASE-1 CAPEX & UNIT COST BASIS",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber,
                            )
                            Text(
                                text = "Modeled Ranges (Pending Pilot Data)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    MegasystemData.phase1CapexBreakdown.forEachIndexed { idx, slice ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.category,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = slice.basis,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = slice.rangeBillions,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SolarAmber,
                            )
                        }
                    }
                }
            }
        }

        // 6 Funder Due-Diligence Questions & Evidence Map (Page 7)
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("advisor_funder_qa_card"),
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
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "FUNDER DUE DILIGENCE MATRIX",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary,
                            )
                            Text(
                                text = "Modeled, Measured, Target & Deferred Items",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    MegasystemData.funderQaMatrix.forEachIndexed { idx, qa ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = qa.question,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Evidence: ${qa.destination}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldHydrogen,
                            )
                            Text(
                                text = qa.answer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
