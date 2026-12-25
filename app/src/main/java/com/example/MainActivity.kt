package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.data.BennuPreferencesRepository
import com.example.data.MarineTelemetryService
import com.example.export.PdfDossierGenerator
import com.example.export.TelemetryExporter
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.model.DispatchPriority
import com.example.model.EngineeringUnitSystem
import com.example.model.LiveBuoyReading
import com.example.model.ScadaFaultMode
import com.example.model.SimulationPreset
import com.example.ui.AdvisorViewModel
import com.example.ui.BennuUiState
import com.example.ui.BuoyUiState
import com.example.ui.MegasystemViewModel
import com.example.ui.components.AboutModelDialog
import com.example.ui.components.CompactGaugeCard
import com.example.ui.components.DashboardBaselineBanner
import com.example.ui.components.DashboardDispatchFaultBar
import com.example.ui.components.DashboardScrubberCard
import com.example.ui.components.DashboardWorkbenchHub
import com.example.ui.components.GenerationMixBar
import com.example.ui.components.GravityStorageGaugeCard
import com.example.ui.components.ProPaywallDialog
import com.example.ui.components.RenewableOutputGaugeCard
import com.example.ui.components.SubsystemDetailSheet
import com.example.ui.screens.AdvisorScreen
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.EcologyPlumeScreen
import com.example.ui.screens.FaultLabScreen
import com.example.ui.screens.FeasibilityScreen
import com.example.ui.screens.FinanceSensitivityScreen
import com.example.ui.screens.ImpactScreen
import com.example.ui.screens.ProUpgradeScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.liveOutputForSubsystem
import com.example.ui.theme.BennuGenesisTheme
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.OtecCoral
import com.example.ui.theme.SolarAmber
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val bottomNavItems = listOf(
    NavDestinationItem("dashboard", R.string.nav_dashboard, Icons.Filled.Speed, Icons.Outlined.Speed),
    NavDestinationItem("blueprint", R.string.nav_blueprint, Icons.Filled.Map, Icons.Outlined.Map),
    NavDestinationItem("simulator", R.string.nav_simulator, Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavDestinationItem("vault", R.string.nav_vault, Icons.Filled.Cloud, Icons.Outlined.Cloud),
    NavDestinationItem("advisor", R.string.nav_advisor, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
)

private val railNavItems = listOf(
    NavDestinationItem("dashboard", R.string.nav_dashboard, Icons.Filled.Speed, Icons.Outlined.Speed),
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
            val billingManager = remember(context) {
                PlayBillingManager(context.applicationContext) { isPro, planId ->
                    viewModel.applyBillingEntitlement(isPro, planId)
                }
            }
            val billingState by billingManager.billingState.collectAsStateWithLifecycle()

            DisposableEffect(billingManager) {
                billingManager.startConnection()
                onDispose { billingManager.endConnection() }
            }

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
                    billingState = billingState,
                    onPurchasePlan = { productId ->
                        context.findActivity()?.let { act ->
                            billingManager.launchPurchase(act, productId)
                        }
                    },
                    onRestorePurchases = { billingManager.restorePurchases() },
                    onRequestConsulting = {
                        shareConsultingBrief(context, viewModel.buildConsultingInquiryBrief())
                    },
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
                            buoyState = current.buoyState,
                            isProUnlocked = current.isProUnlocked,
                            sponsorOrgName = current.proOrganizationName,
                        )
                    },
                    onExportCsv = {
                        val current = viewModel.uiState.value
                        TelemetryExporter.shareCsvExport(
                            context = context,
                            siteName = current.activeSiteName,
                            inputs = current.simulationInputs,
                            outputs = current.simulationOutputs,
                        )
                    },
                    onExportJson = {
                        val current = viewModel.uiState.value
                        TelemetryExporter.shareJsonExport(
                            context = context,
                            siteName = current.activeSiteName,
                            inputs = current.simulationInputs,
                            outputs = current.simulationOutputs,
                        )
                    },
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun FirebaseAnalytics.logScreenView(screenName: String) {
    logEvent(
        FirebaseAnalytics.Event.SCREEN_VIEW,
        Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
        },
    )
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

private fun shareConsultingBrief(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Bennu Ocean Genesis — B2B Site Feasibility & EPC Consulting Inquiry")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, "Send B2B Consulting Inquiry")
    context.startActivity(chooser)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BennuGenesisApp(
    viewModel: MegasystemViewModel,
    advisorViewModel: AdvisorViewModel = viewModel(),
    isDarkTheme: Boolean,
    billingState: BillingUiState = BillingUiState(),
    onPurchasePlan: (String) -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onRequestConsulting: () -> Unit = {},
    onShareBrief: () -> Unit = {},
    onExportPdfDossier: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onExportJson: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current
    val analytics = remember(context) {
        if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAnalytics.getInstance(context) else null
    }

    DisposableEffect(navController, analytics) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            analytics?.logScreenView(destination.route ?: "unknown")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    var showAboutDialog by remember { mutableStateOf(false) }
    var paywallFeatureName by remember { mutableStateOf<String?>(null) }
    val effectivePro = uiState.isProUnlocked || billingState.isProUnlocked

    val gatedExportPdf: () -> Unit = {
        if (effectivePro) onExportPdfDossier() else paywallFeatureName = "4-page PDF dossier export"
    }
    val gatedExportCsv: () -> Unit = {
        if (effectivePro) onExportCsv() else paywallFeatureName = "CSV data export"
    }
    val gatedExportJson: () -> Unit = {
        if (effectivePro) onExportJson() else paywallFeatureName = "JSON data export"
    }
    val gatedAutoOptimize: () -> Unit = {
        if (effectivePro) viewModel.runAutoOptimizeSizing() else paywallFeatureName = "Auto-Optimize sizing"
    }

    val navigateTo: (String) -> Unit = { route ->
        val home = navController.graph.findStartDestination()
        if (route == home.route) {
            // restoreState would reopen the page that was on top of Dashboard, so just go back to it.
            navController.popBackStack(home.id, inclusive = false, saveState = true)
        } else {
            navController.navigate(route) {
                popUpTo(home.id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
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
                            text = "BENNU GENESIS",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { navController.navigate("pro_upgrade") { launchSingleTop = true } },
                            modifier = Modifier.testTag("open_pro_upgrade_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Bennu Pro and commercial licensing",
                                tint = if (uiState.isProUnlocked || billingState.isProUnlocked) EmeraldHydrogen else SolarAmber,
                            )
                        }
                        IconButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier.testTag("about_model_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "About this model",
                            )
                        }
                        IconButton(
                            onClick = gatedExportPdf,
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
                        bottomNavItems.forEach { item ->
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
                                        fontSize = 10.sp,
                                        letterSpacing = 0.sp,
                                        maxLines = 1,
                                        softWrap = false,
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
                        railNavItems.forEach { item ->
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
                        startDestination = "dashboard",
                    ) {
                        composable("dashboard") {
                            MainDashboardScreen(
                                uiState = uiState,
                                onApplyPreset = { viewModel.applySimulationPreset(it) },
                                onToggleUnitSystem = { viewModel.toggleUnitSystem() },
                                onSelectScrubberHour = { viewModel.setScrubberHour(it) },
                                onSelectDispatchPriority = { viewModel.setDispatchPriority(it) },
                                onSelectFaultMode = { viewModel.setFaultMode(it) },
                                onPinCurrentBaseline = { viewModel.pinCurrentAsBaseline() },
                                onClearPinnedBaseline = { viewModel.clearPinnedBaseline() },
                                onRefreshBuoy = { viewModel.fetchLiveBuoyTelemetry() },
                                onApplyBuoyReading = { viewModel.applyLiveBuoyToSimulator(it) },
                                onOpenBlueprint = { navigateTo("blueprint") },
                                onOpenSimulator = { navigateTo("simulator") },
                                onOpenSiteCheck = { navigateTo("feasibility") },
                                onOpenImpact = { navController.navigate("impact") },
                                onOpenFaultLab = { navController.navigate("fault_lab") },
                                onOpenPlumePermitting = { navController.navigate("plume_permitting") },
                                onOpenFinanceTornado = { navController.navigate("finance_tornado") },
                                onOpenProUpgrade = { navController.navigate("pro_upgrade") { launchSingleTop = true } },
                                onExportPdfDossier = gatedExportPdf,
                            )
                        }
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
                                onExportPdfDossier = gatedExportPdf,
                                lastOptimization = uiState.lastOptimization,
                                isProUnlocked = effectivePro,
                                onAutoOptimizeSizing = gatedAutoOptimize,
                                onExportCsv = gatedExportCsv,
                                onExportJson = gatedExportJson,
                            )
                        }
                        composable("feasibility") {
                            FeasibilityScreen(
                                inputs = uiState.feasibilityInputs,
                                report = uiState.feasibilityReport,
                                onApplySitePreset = { viewModel.applySitePreset(it) },
                                onUpdateInputs = { viewModel.updateFeasibilityInputs(it) },
                                onSyncSiteToSimulator = {
                                    viewModel.syncActiveSiteToSimulator()
                                    navigateTo("simulator")
                                },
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
                                pinnedBaselineName = uiState.pinnedBaseline?.name,
                                onPinAsBaseline = { viewModel.pinSavedScenarioAsBaseline(it) },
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
                                onExportPdfDossier = gatedExportPdf,
                            )
                        }
                        composable("impact") {
                            ImpactScreen(
                                outputs = uiState.simulationOutputs,
                                onShareBrief = onShareBrief,
                                onExportPdfDossier = gatedExportPdf,
                            )
                        }
                        composable("fault_lab") {
                            FaultLabScreen(
                                inputs = uiState.simulationInputs,
                                outputs = uiState.dashboardOutputs,
                                alarms = uiState.scadaAlarms,
                                unitSystem = uiState.unitSystem,
                                onSelectFaultMode = { viewModel.setFaultMode(it) },
                                onSelectDispatchPriority = { viewModel.setDispatchPriority(it) },
                            )
                        }
                        composable("plume_permitting") {
                            EcologyPlumeScreen(
                                outputs = uiState.dashboardOutputs,
                                plumePoints = uiState.plumeProfile,
                                milestones = uiState.permittingMilestones,
                                onToggleMilestone = { viewModel.togglePermittingMilestone(it) },
                            )
                        }
                        composable("finance_tornado") {
                            FinanceSensitivityScreen(
                                financeInputs = uiState.financeInputs,
                                report = uiState.financialReport,
                                isProUnlocked = effectivePro,
                                onOpenProUpgrade = { navController.navigate("pro_upgrade") { launchSingleTop = true } },
                                onUpdateFinanceInputs = { viewModel.updateFinanceInputs(it) },
                            )
                        }
                        composable("pro_upgrade") {
                            ProUpgradeScreen(
                                billingState = billingState,
                                isProUnlocked = uiState.isProUnlocked,
                                activePlanId = uiState.activePlanId,
                                proOrganizationName = uiState.proOrganizationName,
                                onUpdateOrgName = { viewModel.setProOrganizationName(it) },
                                onPurchasePlan = onPurchasePlan,
                                onRestorePurchases = onRestorePurchases,
                                onExportPdfDossier = gatedExportPdf,
                                onRequestConsulting = onRequestConsulting,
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

        if (showAboutDialog) {
            AboutModelDialog(onDismiss = { showAboutDialog = false })
        }

        paywallFeatureName?.let { lockedFeature ->
            ProPaywallDialog(
                featureName = lockedFeature,
                billingState = billingState,
                onSelectPlanAndOpenStore = { productId ->
                    paywallFeatureName = null
                    onPurchasePlan(productId)
                    navController.navigate("pro_upgrade") { launchSingleTop = true }
                },
                onOpenPlansScreen = {
                    paywallFeatureName = null
                    navController.navigate("pro_upgrade") { launchSingleTop = true }
                },
                onRequestConsulting = {
                    paywallFeatureName = null
                    onRequestConsulting()
                },
                onRestorePurchases = {
                    onRestorePurchases()
                },
                onDismiss = { paywallFeatureName = null },
            )
        }
    }
}

@Composable
fun MainDashboardScreen(
    uiState: BennuUiState,
    onApplyPreset: (SimulationPreset) -> Unit,
    onToggleUnitSystem: () -> Unit,
    onSelectScrubberHour: (Int?) -> Unit,
    onSelectDispatchPriority: (DispatchPriority) -> Unit,
    onSelectFaultMode: (ScadaFaultMode) -> Unit,
    onPinCurrentBaseline: () -> Unit,
    onClearPinnedBaseline: () -> Unit,
    onRefreshBuoy: () -> Unit,
    onApplyBuoyReading: (LiveBuoyReading) -> Unit,
    onOpenBlueprint: () -> Unit,
    onOpenSimulator: () -> Unit,
    onOpenSiteCheck: () -> Unit,
    onOpenImpact: () -> Unit,
    onOpenFaultLab: () -> Unit,
    onOpenPlumePermitting: () -> Unit,
    onOpenFinanceTornado: () -> Unit,
    onOpenProUpgrade: () -> Unit = {},
    onExportPdfDossier: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputs = uiState.simulationInputs
    val outputs = uiState.dashboardOutputs
    val report = uiState.feasibilityReport
    val isSi = uiState.unitSystem == EngineeringUnitSystem.SI_METRIC

    var isPlayingScrubber by remember { mutableStateOf(false) }
    val latestHour by rememberUpdatedState(uiState.scrubberHour)

    LaunchedEffect(isPlayingScrubber) {
        if (isPlayingScrubber) {
            while (isPlayingScrubber) {
                val next = ((latestHour ?: -1) + 1) % 24
                onSelectScrubberHour(next)
                delay(900)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseDotColor by pulseTransition.animateColor(
        initialValue = EmeraldHydrogen,
        targetValue = EmeraldHydrogen.copy(alpha = 0.25f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_dot",
    )

    val desalFraction = (outputs.actualDesalMgd / max(inputs.targetDesalMgd, 1f)).coerceIn(0f, 1f)
    val h2Fraction = (outputs.actualHydrogenKgDay / max(inputs.targetHydrogenKgDay, 1f)).coerceIn(0f, 1f)
    val otecNetToGrossPct = if (outputs.otecGrossMw > 0.1f) {
        (outputs.otecNetMw / outputs.otecGrossMw) * 100f
    } else {
        0f
    }
    val otecEfficiencyFraction = (outputs.otecCarnotLimitPct / 9.0f).coerceIn(0f, 1f)

    val desalCenterValue = if (isSi) {
        String.format("%.0f", outputs.actualDesalM3Day / 1000f)
    } else {
        String.format("%.1f", outputs.actualDesalMgd)
    }
    val desalCenterUnit = if (isSi) "k m³/d" else "MGD"
    val h2CenterValue = if (isSi) {
        String.format("%,d", outputs.actualHydrogenKgDay.roundToInt())
    } else {
        String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)
    }
    val h2CenterUnit = if (isSi) "kg/d H₂" else "t/day H₂"

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live Telemetry Command Header Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 2.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        CyanPrimary.copy(alpha = 0.14f),
                                        EmeraldHydrogen.copy(alpha = 0.08f),
                                        Color.Transparent,
                                    ),
                                ),
                            )
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f, fill = false),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(pulseDotColor),
                                    )
                                    val headerStatus = when {
                                        uiState.scrubberHour != null ->
                                            "DIURNAL REPLAY • ${String.format("%02d:00", uiState.scrubberHour)} (MODELED)"
                                        uiState.buoyState is BuoyUiState.Success -> {
                                            val r = uiState.buoyState.reading
                                            val isStale = (System.currentTimeMillis() - r.fetchedAtEpochMs) > 30 * 60_000L
                                            if (isStale) {
                                                "STALE FEED (>30m) • ${r.stationId.uppercase()} (${r.observedAtIso})"
                                            } else {
                                                "LIVE FEED • ${r.stationId.uppercase()} (${r.observedAtIso})"
                                            }
                                        }
                                        uiState.buoyState is BuoyUiState.Error ->
                                            "OFFLINE FALLBACK • SCENARIO DEFAULTS"
                                        else -> "MODELED DATA"
                                    }
                                    val headerStatusColor = when {
                                        uiState.scrubberHour != null -> SolarAmber
                                        uiState.buoyState is BuoyUiState.Success && (System.currentTimeMillis() - uiState.buoyState.reading.fetchedAtEpochMs) <= 30 * 60_000L -> EmeraldHydrogen
                                        uiState.buoyState is BuoyUiState.Success || uiState.buoyState is BuoyUiState.Error -> SolarAmber
                                        else -> CyanPrimary
                                    }
                                    Text(
                                        text = headerStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = headerStatusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = isSi,
                                        onClick = onToggleUnitSystem,
                                        label = { Text(if (isSi) "SI Metric" else "US Coastal", maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("dashboard_units_toggle"),
                                    )
                                    Text(
                                        text = uiState.activeSiteName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Text(
                                text = "Megasystem Telemetry Console",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Text(
                                text = "Physics-based Phase-1 capacity model: coupled renewables, 3.50 kWh/m³ all-in SWRO (2.40 ARPA-E target), 54 kWh/kg H₂, net OTEC ΔT & gravity reserves.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                EnvBadge("Wind ${String.format("%.1f", inputs.windSpeedMs)} m/s")
                                EnvBadge("Solar ${inputs.solarIrradianceWm2.roundToInt()} W/m²")
                                EnvBadge("Wave ${String.format("%.1f", inputs.waveHeightM)} m Hs")
                                EnvBadge("OTEC ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C")
                            }

                            if (MarineTelemetryService.isAvailable) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilledTonalButton(
                                        onClick = onRefreshBuoy,
                                        enabled = uiState.buoyState !is BuoyUiState.Loading,
                                        modifier = Modifier.testTag("dashboard_buoy_sync_button"),
                                    ) {
                                        if (uiState.buoyState is BuoyUiState.Loading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = "Fetch live marine buoy conditions",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sync ${uiState.selectedBuoyStation.name.substringBefore(",")}")
                                    }
                                    when (val buoy = uiState.buoyState) {
                                        is BuoyUiState.Success -> {
                                            Button(
                                                onClick = { onApplyBuoyReading(buoy.reading) },
                                                modifier = Modifier.testTag("dashboard_apply_buoy_button"),
                                            ) {
                                                Text("Apply Live Data")
                                            }
                                        }
                                        is BuoyUiState.Error -> {
                                            Text(
                                                text = buoy.message,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Regime Preset Selector Chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SimulationPreset.entries
                        .filter { it != SimulationPreset.CUSTOM }
                        .forEach { preset ->
                            FilterChip(
                                selected = inputs.preset == preset,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("dash_preset_${preset.name.lowercase()}"),
                            )
                        }
                }
            }

            // Dispatch Priority & Fault Injection Quick Controls
            item {
                DashboardDispatchFaultBar(
                    dispatchPriority = inputs.dispatchPriority,
                    faultMode = inputs.faultMode,
                    onSelectDispatch = onSelectDispatchPriority,
                    onSelectFault = onSelectFaultMode,
                )
            }

            // 24-Hour Diurnal Scrubber
            item {
                DashboardScrubberCard(
                    scrubberHour = uiState.scrubberHour,
                    isPlaying = isPlayingScrubber,
                    onSelectHour = { h ->
                        if (h == null) isPlayingScrubber = false
                        onSelectScrubberHour(h)
                    },
                    onTogglePlay = { isPlayingScrubber = !isPlayingScrubber },
                )
            }

            // 1. Renewable Output Gauge (Full Width Hero)
            item {
                RenewableOutputGaugeCard(
                    inputs = inputs,
                    outputs = outputs,
                )
            }

            // 2, 3, 4. Desalination Rate, Green Hydrogen Yield & OTEC Efficiency Gauges
            item {
                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CompactGaugeCard(
                            title = "Desalination Rate",
                            subtitle = "3.50 kWh/m³ all-in (2.40 target)",
                            fraction = desalFraction,
                            centerValue = desalCenterValue,
                            centerUnit = desalCenterUnit,
                            centerSublabel = "${(desalFraction * 100f).roundToInt()}% target",
                            footerPrimary = "${String.format("%,d", outputs.householdsWaterServed)} homes (300 gpd)",
                            footerSecondary = "${String.format("%.1f", outputs.desalPowerMw)} MW Inst. • +${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt",
                            accent = CyanPrimary,
                            secondaryAccent = EmeraldHydrogen,
                            testTag = "gauge_card_desalination",
                            modifier = Modifier.weight(1f),
                        )
                        CompactGaugeCard(
                            title = "Green Hydrogen",
                            subtitle = "54 kWh/kg incl. 350 bar",
                            fraction = h2Fraction,
                            centerValue = h2CenterValue,
                            centerUnit = h2CenterUnit,
                            centerSublabel = "${(h2Fraction * 100f).roundToInt()}% target",
                            footerPrimary = "+${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/day O₂",
                            footerSecondary = "${String.format("%.1f", outputs.hydrogenPowerMw)} MW Inst. @ 54 kWh/kg",
                            accent = EmeraldHydrogen,
                            secondaryAccent = CyanPrimary,
                            testTag = "gauge_card_hydrogen",
                            modifier = Modifier.weight(1f),
                        )
                        CompactGaugeCard(
                            title = "OTEC Efficiency",
                            subtitle = "Carnot & Rankine ΔT",
                            fraction = otecEfficiencyFraction,
                            centerValue = "${String.format("%.1f", outputs.otecCarnotLimitPct)}%",
                            centerUnit = "CARNOT",
                            centerSublabel = "ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C",
                            footerPrimary = "${String.format("%.1f", outputs.otecNetMw)} MW net (${otecNetToGrossPct.roundToInt()}% net/gross)",
                            footerSecondary = "${outputs.otecColdFlowM3s.roundToInt()} m³/s @ 800 m",
                            accent = OtecCoral,
                            secondaryAccent = SolarAmber,
                            testTag = "gauge_card_otec",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CompactGaugeCard(
                                title = "Desalination Rate",
                                subtitle = "3.50 kWh/m³ all-in (2.40 target)",
                                fraction = desalFraction,
                                centerValue = desalCenterValue,
                                centerUnit = desalCenterUnit,
                                centerSublabel = "${(desalFraction * 100f).roundToInt()}% target",
                                footerPrimary = "${String.format("%,d", outputs.householdsWaterServed)} homes (300 gpd)",
                                footerSecondary = "${String.format("%.1f", outputs.desalPowerMw)} MW Inst. • +${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt",
                                accent = CyanPrimary,
                                secondaryAccent = EmeraldHydrogen,
                                testTag = "gauge_card_desalination",
                                modifier = Modifier.weight(1f),
                            )
                            CompactGaugeCard(
                                title = "Green Hydrogen",
                                subtitle = "54 kWh/kg incl. 350 bar",
                                fraction = h2Fraction,
                                centerValue = h2CenterValue,
                                centerUnit = h2CenterUnit,
                                centerSublabel = "${(h2Fraction * 100f).roundToInt()}% target",
                                footerPrimary = "+${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/day O₂",
                                footerSecondary = "${String.format("%.1f", outputs.hydrogenPowerMw)} MW Inst. @ 54 kWh/kg",
                                accent = EmeraldHydrogen,
                                secondaryAccent = CyanPrimary,
                                testTag = "gauge_card_hydrogen",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        CompactGaugeCard(
                            title = "OTEC Thermal Efficiency & Deep Intake",
                            subtitle = "Closed-Loop Rankine (${outputs.otecGrossMw.roundToInt()} MW gross − ${outputs.otecParasiticMw.roundToInt()} MW pump)",
                            fraction = otecEfficiencyFraction,
                            centerValue = "${String.format("%.1f", outputs.otecCarnotLimitPct)}%",
                            centerUnit = "CARNOT LIMIT",
                            centerSublabel = "ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C",
                            footerPrimary = "${String.format("%.1f", outputs.otecNetMw)} MW Inst. net • ${otecNetToGrossPct.roundToInt()}% net-to-gross",
                            footerSecondary = "Cold pipe intake: ${outputs.otecColdFlowM3s.roundToInt()} m³/s @ 800 m depth",
                            accent = OtecCoral,
                            secondaryAccent = SolarAmber,
                            testTag = "gauge_card_otec",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 5. Gravity Storage Reservoir Gauge
            item {
                GravityStorageGaugeCard(
                    inputs = inputs,
                    outputs = outputs,
                )
            }

            // Coupled Dispatch & Economic Snapshot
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Dispatch & Phase-1 Viability",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${outputs.totalAllocatedMw.roundToInt()} MW Alloc. (Δ ${String.format("%.2f", outputs.ledgerResidualMw)} MW)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        GenerationMixBar(outputs = outputs)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            DashboardStatCell(
                                label = "12-Mo Uptime",
                                value = "${String.format("%.1f", outputs.seasonalStress.annualReliabilityPct)}%",
                                accent = EmeraldHydrogen,
                            )
                            DashboardStatCell(
                                label = "LCOE",
                                value = "$${outputs.lcoeUsdPerMwh.roundToInt()}/MWh",
                                accent = CyanPrimary,
                            )
                            DashboardStatCell(
                                label = "CapEx",
                                value = "$${String.format("%.2f", outputs.estimatedCapexBillions)}B",
                                accent = SolarAmber,
                            )
                            DashboardStatCell(
                                label = "CO₂ Saved",
                                value = "${(outputs.co2AvoidedTonnesYr / 1000f).roundToInt()} kt/yr",
                                accent = EmeraldHydrogen,
                            )
                        }
                    }
                }
            }

            // Pinned Baseline Delta Banner
            item {
                DashboardBaselineBanner(
                    baseline = uiState.pinnedBaseline,
                    currentOutputs = outputs,
                    onPinCurrent = onPinCurrentBaseline,
                    onClearBaseline = onClearPinnedBaseline,
                )
            }

            // Next-Level Engineering & Finance Workbench Hub
            item {
                DashboardWorkbenchHub(
                    alarms = uiState.scadaAlarms,
                    milestones = uiState.permittingMilestones,
                    financialReport = uiState.financialReport,
                    isProUnlocked = uiState.isProUnlocked,
                    onOpenFaultLab = onOpenFaultLab,
                    onOpenPlumePermitting = onOpenPlumePermitting,
                    onOpenFinanceTornado = onOpenFinanceTornado,
                    onOpenProUpgrade = onOpenProUpgrade,
                )
            }

            // Site Feasibility Quick-Access Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSiteCheck)
                        .testTag("dashboard_open_site_check"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "SITE FEASIBILITY SCORE • ${report.overallScore}/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary,
                            )
                            Text(
                                text = report.overallVerdict,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Tap to inspect coastal shelf depth, ΔT & phased build order",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open site feasibility check",
                            tint = CyanPrimary,
                        )
                    }
                }
            }

            // Quick Actions Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenBlueprint,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_open_blueprint"),
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Blueprint", maxLines = 1)
                        }
                        Button(
                            onClick = onOpenSimulator,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_open_simulator"),
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simulator", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenImpact,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_open_impact"),
                        ) {
                            Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impact & Guardrails", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = onExportPdfDossier,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_export_pdf"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Dossier", maxLines = 1)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun EnvBadge(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun DashboardStatCell(
    label: String,
    value: String,
    accent: Color,
) {
    Column(horizontalAlignment = Alignment.Start) {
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
