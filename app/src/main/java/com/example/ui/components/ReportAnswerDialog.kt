package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.example.data.AiReportReason
import kotlinx.coroutines.launch

private enum class ReportStep { CHOOSING, SENDING, SENT, FAILED }

/** Lets someone report an AI answer without leaving the app. */
@Composable
fun ReportAnswerDialog(
    onSubmit: suspend (AiReportReason) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf(AiReportReason.OFFENSIVE) }
    var step by remember { mutableStateOf(ReportStep.CHOOSING) }

    AlertDialog(
        modifier = Modifier.testTag("report_answer_dialog"),
        onDismissRequest = onDismiss,
        title = { Text(if (step == ReportStep.SENT) "Thanks for the report" else "Report this answer") },
        text = {
            if (step == ReportStep.SENT) {
                Text("We'll review the answer.")
            } else {
                Column {
                    AiReportReason.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = option == reason,
                                    enabled = step != ReportStep.SENDING,
                                    role = Role.RadioButton,
                                    onClick = { reason = option },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option == reason, onClick = { reason = option })
                            Text(option.label)
                        }
                    }
                    Text(
                        text = "The answer is sent to the developer with your report. Your name and account aren't.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (step == ReportStep.FAILED) {
                        Text("Couldn't send the report. Please try again.", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            if (step == ReportStep.SENT) {
                TextButton(onClick = onDismiss) { Text("Close") }
            } else {
                TextButton(
                    onClick = {
                        step = ReportStep.SENDING
                        scope.launch { step = if (onSubmit(reason)) ReportStep.SENT else ReportStep.FAILED }
                    },
                    enabled = step != ReportStep.SENDING,
                    modifier = Modifier.testTag("report_answer_send"),
                ) {
                    Text(if (step == ReportStep.SENDING) "Sending…" else "Send report")
                }
            }
        },
        dismissButton = {
            if (step != ReportStep.SENT) TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
