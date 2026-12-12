package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.BennuPreferencesRepository
import com.example.export.PdfDossierGenerator
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.ui.AdvisorViewModel
import com.example.ui.MegasystemViewModel
import com.example.ui.components.SubsystemDetailSheet
import com.example.ui.screens.AdvisorScreen
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.FeasibilityScreen
import com.example.ui.screens.ImpactScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.liveOutputForSubsystem
import com.example.ui.theme.BennuGenesisTheme
import com.google.firebase.FirebaseApp

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavDestinationItem("blueprint", R.string.nav_blueprint, Icons.Filled.Map, Icons.Outlined.Map),
    NavDestinationItem("simulator", R.string.nav_simulator, Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavDestinationItem("feasibility", R.string.nav_feasibility, Icons.Filled.Terrain, Icons.Outlined.Terrain),
    NavDestinationItem("vault", R.string.nav_vault, Icons.Filled.Cloud, Icons.Outlined.Cloud),
    NavDestinationItem("advisor", R.string.nav_advisor, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val repository = remember(context) { BennuPreferencesRepository(context.applicationContext) }
            val viewModel: MegasystemViewModel = viewModel(
                factory = MegasystemViewModel.Factory(repository),
            )
            val advisorViewModel: AdvisorViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                if (FirebaseApp.getApps(context).isNotEmpty()) {
                    val credentialManager = CredentialManager.create(context)
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = this,
                    )
                }
            }

            BennuGenesisTheme(darkTheme = uiState.isDarkTheme) {
                BennuGenesisApp(
                    viewModel = viewModel,
                    advisorViewModel = advisorViewModel,
                    isDarkTheme = uiState.isDarkTheme,
                    onShareBrief = { shareTextBrief(context, viewModel.buildShareBrief()) },
                    onExportPdfDossier = {
                        val current = viewModel.uiState.value
                        PdfDossierGenerator.sharePdfDossier(
                            context = context,
                            siteName = current.activeSiteName,
                            inputs = current.simulationInputs,
                            outputs = current.simulationOutputs,
                            feasibilityInputs = current.feasibilityInputs,
                            report = current.feasibilityReport,
                        )
                    },
                )
            }
        }
    }
}

private fun shareTextBrief(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Bennu Ocean Genesis — Engineering Brief")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, "Share Engineering Brief")
    context.startActivity(chooser)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BennuGenesisApp(
    viewModel: MegasystemViewModel,
    advisorViewModel: AdvisorViewModel = viewModel(),
    isDarkTheme: Boolean,
    onShareBrief: () -> Unit = {},
    onExportPdfDossier: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "BENNU OCEAN GENESIS",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onExportPdfDossier,
                            modifier = Modifier.testTag("export_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = "Export PDF investor dossier",
                            )
                        }
                        IconButton(
                            onClick = onShareBrief,
                            modifier = Modifier.testTag("share_brief_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share engineering brief",
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("toggle_theme_button"),
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to daylight theme" else "Switch to ocean dark theme",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${item.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("rail_${item.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = "blueprint",
                    ) {
                        composable("blueprint") {
                            BlueprintScreen(
                                outputs = uiState.simulationOutputs,
                                activeFlowStage = uiState.activeFlowStage,
                                onSelectSubsystem = { viewModel.selectSubsystem(it) },
                                onSelectFlowStage = { viewModel.selectFlowStage(it) },
                            )
                        }
                        composable("simulator") {
                            SimulatorScreen(
                                inputs = uiState.simulationInputs,
                                outputs = uiState.simulationOutputs,
                                controlTab = uiState.simulatorControlTab,
                                selectedBuoyStation = uiState.selectedBuoyStation,
                                buoyState = uiState.buoyState,
                                onSelectBuoyStation = { viewModel.selectBuoyStation(it) },
                                onRefreshBuoy = { viewModel.fetchLiveBuoyTelemetry() },
                                onApplyBuoyReading = { viewModel.applyLiveBuoyToSimulator(it) },
                                onControlTabChange = { viewModel.setSimulatorControlTab(it) },
                                onApplyPreset = { viewModel.applySimulationPreset(it) },
                                onUpdateInputs = { viewModel.updateSimulationInputs(it) },
                                onShareBrief = onShareBrief,
                                onExportPdfDossier = onExportPdfDossier,
                            )
                        }
                        composable("feasibility") {
                            FeasibilityScreen(
                                inputs = uiState.feasibilityInputs,
                                report = uiState.feasibilityReport,
                                onApplySitePreset = { viewModel.applySitePreset(it) },
                                onUpdateInputs = { viewModel.updateFeasibilityInputs(it) },
                            )
                        }
                        composable("vault") {
                            VaultScreen(
                                activeSiteName = uiState.activeSiteName,
                                currentInputs = uiState.simulationInputs,
                                currentOutputs = uiState.simulationOutputs,
                                onLoadScenario = { saved ->
                                    viewModel.loadScenarioIntoSimulator(
                                        inputs = saved.toSimulationInputs(),
                                        siteName = saved.siteName,
                                    )
                                    navigateTo("simulator")
                                },
                            )
                        }
                        composable("advisor") {
                            AdvisorScreen(
                                advisorViewModel = advisorViewModel,
                                activeSiteName = uiState.activeSiteName,
                                inputs = uiState.simulationInputs,
                                outputs = uiState.simulationOutputs,
                                feasibilityInputs = uiState.feasibilityInputs,
                                feasibilityReport = uiState.feasibilityReport,
                                onOpenImpactBenchmarks = { navController.navigate("impact") },
                                onExportPdfDossier = onExportPdfDossier,
                            )
                        }
                        composable("impact") {
                            ImpactScreen(
                                outputs = uiState.simulationOutputs,
                                onShareBrief = onShareBrief,
                                onExportPdfDossier = onExportPdfDossier,
                            )
                        }
                    }
                }
            }
        }

        uiState.selectedSubsystem?.let { spec ->
            SubsystemDetailSheet(
                subsystem = spec,
                liveTelemetrySummary = liveOutputForSubsystem(spec.id, uiState.simulationOutputs),
                onTuneInSimulator = {
                    val tabIdx = viewModel.recommendedSimulatorTabForSubsystem(spec.id)
                    viewModel.setSimulatorControlTab(tabIdx)
                    viewModel.selectSubsystem(null)
                    navigateTo("simulator")
                },
                onDismiss = { viewModel.selectSubsystem(null) },
            )
        }
    }
}
