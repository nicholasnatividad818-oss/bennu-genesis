package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ScenarioRepository
import com.example.firebase.AccountDeletionResult
import com.example.firebase.deleteAccountAndData
import com.example.firebase.GoogleSignInButton
import com.example.firebase.signOutGoogle
import com.example.model.SavedScenario
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.ui.ScenarioVaultViewModel
import com.example.ui.VaultListUiState
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SolarAmber
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(
    activeSiteName: String,
    currentInputs: SimulationInputs,
    currentOutputs: SimulationOutputs,
    onLoadScenario: (SavedScenario) -> Unit,
    pinnedBaselineName: String? = null,
    onPinAsBaseline: (SavedScenario) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val firebaseAvailable = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }

    var currentUser by remember {
        mutableStateOf(
            if (firebaseAvailable) {
                runCatching { Firebase.auth.currentUser }.getOrNull()
            } else {
                null
            },
        )
    }
    var authError by remember { mutableStateOf<String?>(null) }

    if (firebaseAvailable) {
        DisposableEffect(Unit) {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose {
                auth.removeAuthStateListener(listener)
            }
        }
    }

    val user = currentUser
    if (user == null) {
        VaultAuthGateScreen(
            authError = authError,
            onAuthSuccess = {
                authError = null
                if (firebaseAvailable) {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                }
            },
            onAuthError = { msg -> authError = msg },
            modifier = modifier,
        )
    } else {
        key(user.uid) {
            AuthenticatedVaultContent(
                user = user,
                activeSiteName = activeSiteName,
                currentInputs = currentInputs,
                currentOutputs = currentOutputs,
                onLoadScenario = onLoadScenario,
                pinnedBaselineName = pinnedBaselineName,
                onPinAsBaseline = onPinAsBaseline,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun VaultAuthGateScreen(
    authError: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CLOUD SCENARIO VAULT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Save & Compare Coastal Designs",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Sign in with Google to sync Phase-1 engineering scenarios to Cloud Firestore and compare sites side-by-side.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "Private Engineering Workspace",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Saved scenarios are associated with your Google sign-in and stored in Cloud Firestore for side-by-side CapEx, LCOE, LCOW, LCOH, and 12-month uptime comparisons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GoogleSignInButton(
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                        )
                    }
                }
            }
        }
        item { VaultPrivacyControls() }
    }
}

@Composable
private fun VaultPrivacyControls() {
    val uriHandler = LocalUriHandler.current
    var unavailableUrl by remember { mutableStateOf<String?>(null) }
    fun open(url: String) {
        unavailableUrl = null
        runCatching { uriHandler.openUri(url) }.onFailure { unavailableUrl = url }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Privacy and account", style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { open("https://bennu-genesis-privacy.vercel.app/privacy-policy.html") }) {
            Text("Privacy policy")
        }
        TextButton(onClick = { open("https://bennu-genesis-privacy.vercel.app/account-deletion.html") }) {
            Text("Account deletion instructions")
        }
        unavailableUrl?.let { url ->
            SelectionContainer {
                Text("Couldn't open the browser. Copy and open this address: $url", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AuthenticatedVaultContent(
    user: FirebaseUser,
    activeSiteName: String,
    currentInputs: SimulationInputs,
    currentOutputs: SimulationOutputs,
    onLoadScenario: (SavedScenario) -> Unit,
    pinnedBaselineName: String?,
    onPinAsBaseline: (SavedScenario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(context) { ScenarioRepository(context.applicationContext) }
    val vaultViewModel: ScenarioVaultViewModel = viewModel(
        key = user.uid,
        factory = ScenarioVaultViewModel.Factory(user.uid, repository),
    )

    val listState by vaultViewModel.scenariosState.collectAsStateWithLifecycle()
    val actionState by vaultViewModel.actionState.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var editingScenario by remember { mutableStateOf<SavedScenario?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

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
                        text = "CLOUD SCENARIO VAULT",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                    Text(
                        text = user.displayName ?: user.email ?: "Engineer Workspace",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                IconButton(
                    onClick = {
                        signOutGoogle(credentialManager, scope)
                    },
                    modifier = Modifier.testTag("vault_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out of Cloud Vault",
                    )
                }
            }
        }

        // Save current simulator snapshot card
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Current Simulation Snapshot",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$activeSiteName • ${currentOutputs.totalRenewableMw.roundToInt()} MW • ${String.format("%.1f", currentOutputs.actualDesalMgd)} MGD • $${String.format("%.2f", currentOutputs.estimatedCapexBillions)}B CapEx",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showSaveDialog = true },
                        enabled = !actionState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_open_save_dialog_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Snapshot to Cloud Vault")
                    }
                    actionState.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldHydrogen,
                        )
                    }
                    actionState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                        )
                    }
                }
            }
        }

        when (val state = listState) {
            is VaultListUiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Loading synced scenarios…")
                    }
                }
            }

            is VaultListUiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ErrorRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is VaultListUiState.Success -> {
                val scenarios = state.scenarios
                val left = scenarios.find { it.id == actionState.comparePrimaryId }
                val right = scenarios.find { it.id == actionState.compareSecondaryId }

                if (left != null) {
                    item {
                        SideBySideComparisonCard(
                            leftLabel = left.name,
                            leftMw = left.totalRenewableMw,
                            leftDesal = left.actualDesalMgd,
                            leftH2 = left.actualHydrogenKgDay,
                            leftCapex = left.estimatedCapexBillions,
                            leftLcoe = left.lcoeUsdPerMwh,
                            leftLcow = left.lcowUsdPerM3,
                            leftLcoh = left.lcohUsdPerKg,
                            leftReliability = left.annualReliabilityPct,
                            rightLabel = right?.name ?: "Live Simulator",
                            rightMw = right?.totalRenewableMw ?: currentOutputs.totalRenewableMw.toDouble(),
                            rightDesal = right?.actualDesalMgd ?: currentOutputs.actualDesalMgd.toDouble(),
                            rightH2 = right?.actualHydrogenKgDay ?: currentOutputs.actualHydrogenKgDay.toDouble(),
                            rightCapex = right?.estimatedCapexBillions ?: currentOutputs.estimatedCapexBillions.toDouble(),
                            rightLcoe = right?.lcoeUsdPerMwh ?: currentOutputs.lcoeUsdPerMwh.toDouble(),
                            rightLcow = right?.lcowUsdPerM3 ?: currentOutputs.lcowUsdPerM3.toDouble(),
                            rightLcoh = right?.lcohUsdPerKg ?: currentOutputs.lcohUsdPerKg.toDouble(),
                            rightReliability = right?.annualReliabilityPct ?: currentOutputs.seasonalStress.annualReliabilityPct.toDouble(),
                        )
                    }
                }

                item {
                    Text(
                        text = "Saved Scenarios (${scenarios.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (scenarios.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ) {
                            Text(
                                text = "No saved scenarios yet. Tune parameters in Simulate and tap Save Snapshot above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(scenarios, key = { it.id }) { scenario ->
                        val isSelectedCompare = scenario.id == actionState.comparePrimaryId ||
                            scenario.id == actionState.compareSecondaryId
                        SavedScenarioCard(
                            scenario = scenario,
                            isSelectedCompare = isSelectedCompare,
                            isPinnedBaseline = pinnedBaselineName == scenario.name,
                            onLoad = { onLoadScenario(scenario) },
                            onToggleCompare = { vaultViewModel.toggleCompareSelection(scenario.id) },
                            onPinBaseline = { onPinAsBaseline(scenario) },
                            onEdit = { editingScenario = scenario },
                            onDelete = { vaultViewModel.deleteScenario(scenario.id) },
                        )
                    }
                }
            }
        }

        // Account deletion (required by Google Play for apps that let people create accounts).
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedButton(
                    onClick = {
                        deleteAccountError = null
                        showDeleteAccountDialog = true
                    },
                    enabled = !deletingAccount,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_delete_account_button"),
                ) {
                    if (deletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ErrorRed,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (deletingAccount) "Deleting account…" else "Delete account")
                }
                deleteAccountError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                    )
                }
            }
        }

        item { VaultPrivacyControls() }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete your account?") },
            text = {
                Text(
                    "This permanently deletes your Bennu Genesis account and every scenario saved in " +
                        "your Cloud Vault. It can't be undone. You'll be asked to confirm with Google first.\n\n" +
                        "Deleting your account doesn't cancel a Bennu Pro subscription. To stop future " +
                        "charges, cancel it in the Google Play Store under Payments & subscriptions.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        deletingAccount = true
                        scope.launch {
                            when (val result = deleteAccountAndData(context, credentialManager)) {
                                AccountDeletionResult.Deleted -> Unit // Auth listener returns to the sign-in gate.
                                AccountDeletionResult.Cancelled -> Unit
                                is AccountDeletionResult.Failed -> deleteAccountError = result.message
                            }
                            deletingAccount = false
                        }
                    },
                    modifier = Modifier.testTag("vault_confirm_delete_account_button"),
                ) {
                    Text("Delete account", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showSaveDialog) {
        SaveScenarioDialog(
            defaultName = "$activeSiteName (${currentInputs.preset.label})",
            defaultSite = activeSiteName,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, site, notes ->
                showSaveDialog = false
                vaultViewModel.saveScenario(name, site, notes, currentInputs, currentOutputs)
            },
        )
    }

    editingScenario?.let { target ->
        EditScenarioDialog(
            scenario = target,
            onDismiss = { editingScenario = null },
            onConfirm = { name, notes ->
                editingScenario = null
                vaultViewModel.updateScenarioMeta(target.id, name, notes)
            },
        )
    }
}

@Composable
private fun SideBySideComparisonCard(
    leftLabel: String,
    leftMw: Double,
    leftDesal: Double,
    leftH2: Double,
    leftCapex: Double,
    leftLcoe: Double,
    leftLcow: Double,
    leftLcoh: Double,
    leftReliability: Double,
    rightLabel: String,
    rightMw: Double,
    rightDesal: Double,
    rightH2: Double,
    rightCapex: Double,
    rightLcoe: Double,
    rightLcow: Double,
    rightLcoh: Double,
    rightReliability: Double,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EmeraldHydrogen.copy(alpha = 0.5f)),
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
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = null,
                    tint = EmeraldHydrogen,
                )
                Text(
                    text = "Side-by-Side Comparison",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("Metric", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.1f))
                Text(leftLabel.take(16), style = MaterialTheme.typography.labelSmall, color = CyanPrimary, modifier = Modifier.weight(1f))
                Text(rightLabel.take(16), style = MaterialTheme.typography.labelSmall, color = EmeraldHydrogen, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CompareRow("Clean Power", "${leftMw.roundToInt()} MW", "${rightMw.roundToInt()} MW")
            CompareRow("Desal Water", "${String.format("%.1f", leftDesal)} MGD", "${String.format("%.1f", rightDesal)} MGD")
            CompareRow("Green H₂", "${(leftH2 / 1000.0).roundToInt()} t/d", "${(rightH2 / 1000.0).roundToInt()} t/d")
            CompareRow("Est. CapEx", "$${String.format("%.2f", leftCapex)}B", "$${String.format("%.2f", rightCapex)}B")
            CompareRow("LCOE", "$${leftLcoe.roundToInt()}/MWh", "$${rightLcoe.roundToInt()}/MWh")
            CompareRow("LCOW", "$${String.format("%.2f", leftLcow)}/m³", "$${String.format("%.2f", rightLcow)}/m³")
            CompareRow("LCOH", "$${String.format("%.2f", leftLcoh)}/kg", "$${String.format("%.2f", rightLcoh)}/kg")
            CompareRow("Annual Uptime", "${String.format("%.1f", leftReliability)}%", "${String.format("%.1f", rightReliability)}%")
        }
    }
}

@Composable
private fun CompareRow(label: String, leftVal: String, rightVal: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f),
        )
        Text(
            text = leftVal,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = rightVal,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldHydrogen,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SavedScenarioCard(
    scenario: SavedScenario,
    isSelectedCompare: Boolean,
    isPinnedBaseline: Boolean,
    onLoad: () -> Unit,
    onToggleCompare: () -> Unit,
    onPinBaseline: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelectedCompare) EmeraldHydrogen else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scenario.name,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = scenario.siteName,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                    )
                }
                IconButton(
                    onClick = onPinBaseline,
                    modifier = Modifier.testTag("pin_baseline_${scenario.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pin scenario as Dashboard baseline",
                        tint = if (isPinnedBaseline) EmeraldHydrogen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit scenario metadata",
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete scenario",
                        tint = SolarAmber,
                    )
                }
            }

            if (scenario.notes.isNotBlank()) {
                Text(
                    text = scenario.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "${scenario.totalRenewableMw.roundToInt()} MW • ${String.format("%.1f", scenario.actualDesalMgd)} MGD • $${String.format("%.2f", scenario.estimatedCapexBillions)}B CapEx • ${String.format("%.1f", scenario.annualReliabilityPct)}% uptime",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldHydrogen,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onLoad,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Load")
                }
                OutlinedButton(
                    onClick = onToggleCompare,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSelectedCompare) "Comparing" else "Compare")
                }
            }
        }
    }
}

@Composable
private fun SaveScenarioDialog(
    defaultName: String,
    defaultSite: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(defaultName.take(80)) }
    var site by remember { mutableStateOf(defaultSite.take(80)) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to Cloud Vault") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Scenario Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = site,
                    onValueChange = { if (it.length <= 80) site = it },
                    label = { Text("Coastal Site") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Engineering Notes (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, site, notes) },
                enabled = name.trim().isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun EditScenarioDialog(
    scenario: SavedScenario,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(scenario.name) }
    var notes by remember { mutableStateOf(scenario.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Scenario Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Scenario Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Engineering Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, notes) },
                enabled = name.trim().isNotEmpty(),
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
