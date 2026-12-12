package com.example.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.SimulationInputs
import com.google.firebase.auth.FirebaseUser
import java.text.DateFormat

/**
 * Shows who is signed in, lets the user save the current simulator setup to Firestore,
 * reload or delete saved scenarios, and sign out.
 */
@Composable
fun AccountScreen(
    user: FirebaseUser,
    viewModel: AccountViewModel,
    currentInputs: SimulationInputs,
    onLoadScenario: (SimulationInputs) -> Unit,
    onSignOut: () -> Unit,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var scenarioName by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Signed in", style = MaterialTheme.typography.labelMedium)
                    Text(
                        user.displayName ?: user.email ?: user.phoneNumber ?: "Bennu explorer",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    user.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    user.phoneNumber?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    val providers = user.providerData.map { it.providerId }.filter { it != "firebase" }
                    if (providers.isNotEmpty()) {
                        Text(
                            "Sign-in: " + providers.joinToString { providerLabel(it) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (user.email != null && !user.isEmailVerified && providers.contains("password")) {
                        Text(
                            "Check your inbox to verify your email.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.padding(top = 8.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Text("  Sign out")
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save current simulation", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stores the Simulator's current inputs (${currentInputs.preset.label}) in your cloud account.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = scenarioName,
                        onValueChange = { if (it.length <= 80) scenarioName = it },
                        label = { Text("Scenario name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("scenario_name_field"),
                    )
                    Button(
                        onClick = { viewModel.save(scenarioName, currentInputs); scenarioName = "" },
                        enabled = !ui.saving,
                        modifier = Modifier.testTag("save_scenario_button"),
                    ) { Text(if (ui.saving) "Saving…" else "Save to cloud") }
                    ui.message?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = viewModel::clearMessage) { Text("OK") }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Saved scenarios (${ui.scenarios.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (ui.scenarios.isEmpty()) {
            item {
                Text(
                    "Nothing saved yet. Tune the Simulator, then save it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(ui.scenarios, key = { it.id }) { s ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            buildString {
                                append("Wind ${s.inputs.windSpeedMs} m/s · Grid ${s.inputs.gridDemandMw.toInt()} MW")
                                s.createdAt?.let {
                                    append(" · ")
                                    append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it.toDate()))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = { onLoadScenario(s.inputs) }) { Text("Load") }
                    IconButton(onClick = { viewModel.delete(s.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete ${s.name}")
                    }
                }
            }
        }
        item { Text("", Modifier.padding(bottom = 24.dp)) }
    }
}

private fun providerLabel(id: String) = when (id) {
    "password" -> "Email"
    "google.com" -> "Google"
    "phone" -> "Phone"
    else -> id
}
