package com.example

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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Eco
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MegasystemViewModel
import com.example.ui.account.AccountScreen
import com.example.ui.account.AccountViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import com.google.firebase.analytics.FirebaseAnalytics
import com.example.ui.components.SubsystemDetailSheet
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.FeasibilityScreen
import com.example.ui.screens.ImpactScreen
import com.example.ui.screens.SimulatorScreen
import com.example.ui.screens.liveOutputForSubsystem
import com.example.ui.theme.BennuGenesisTheme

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
    NavDestinationItem("impact", R.string.nav_impact, Icons.Filled.Eco, Icons.Outlined.Eco),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MegasystemViewModel = viewModel()
            val authViewModel: AuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val user by authViewModel.user.collectAsStateWithLifecycle()

            val context = LocalContext.current
            val firebaseAnalytics = remember(context) { FirebaseAnalytics.getInstance(context) }

            // Log the sign-in gate as its own screen while no one is signed in.
            // https://firebase.google.com/docs/analytics/screenviews#kotlin
            LaunchedEffect(user == null) {
                if (user == null) firebaseAnalytics.logScreenView("sign_in")
            }

            BennuGenesisTheme(darkTheme = uiState.isDarkTheme) {
                if (user == null) {
                    AuthScreen(viewModel = authViewModel)
                } else {
                    BennuGenesisApp(
                        viewModel = viewModel,
                        authViewModel = authViewModel,
                        isDarkTheme = uiState.isDarkTheme,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BennuGenesisApp(
    viewModel: MegasystemViewModel,
    authViewModel: AuthViewModel,
    isDarkTheme: Boolean,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user by authViewModel.user.collectAsStateWithLifecycle()
    val accountViewModel: AccountViewModel = viewModel()
    val context = LocalContext.current
    LaunchedEffect(user?.uid) { accountViewModel.bind(user?.uid) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val firebaseAnalytics = remember(context) { FirebaseAnalytics.getInstance(context) }

    // Compose navigation isn't tracked automatically, so log each NavHost destination.
    // https://firebase.google.com/docs/analytics/screenviews#kotlin
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            firebaseAnalytics.logScreenView(destination.route ?: "unknown")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    // The subsystem detail sheet overlays the current screen; log it when it opens.
    // https://firebase.google.com/docs/analytics/screenviews#kotlin
    LaunchedEffect(uiState.selectedSubsystem?.id) {
        uiState.selectedSubsystem?.let { firebaseAnalytics.logScreenView("subsystem_detail") }
    }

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
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { navigateTo("account") },
                            modifier = Modifier.testTag("account_button"),
                        ) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Account and saved scenarios")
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
                                label = { Text(stringResource(item.labelRes)) },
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
                                label = { Text(stringResource(item.labelRes)) },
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
                                onApplyPreset = { viewModel.applySimulationPreset(it) },
                                onUpdateInputs = { viewModel.updateSimulationInputs(it) },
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
                        composable("impact") {
                            ImpactScreen(outputs = uiState.simulationOutputs)
                        }
                        composable("account") {
                            user?.let { signedIn ->
                                AccountScreen(
                                    user = signedIn,
                                    viewModel = accountViewModel,
                                    currentInputs = uiState.simulationInputs,
                                    onLoadScenario = { inputs ->
                                        viewModel.loadSimulationInputs(inputs)
                                        navigateTo("simulator")
                                    },
                                    onSignOut = { authViewModel.signOut(context) },
                                )
                            }
                        }
                    }
                }
            }
        }

        uiState.selectedSubsystem?.let { spec ->
            SubsystemDetailSheet(
                subsystem = spec,
                liveTelemetrySummary = liveOutputForSubsystem(spec.id, uiState.simulationOutputs),
                onDismiss = { viewModel.selectSubsystem(null) },
            )
        }
    }
}

/** Logs a Firebase Analytics screen_view for a Compose screen. */
private fun FirebaseAnalytics.logScreenView(screenName: String) {
    val bundle = Bundle().apply {
        putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
    }
    // https://firebase.google.com/docs/analytics/screenviews#kotlin
    logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
}
