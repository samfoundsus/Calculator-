package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.currency.CurrencyRateRepository
import com.example.data.history.CalculatorDatabase
import com.example.data.history.HistoryRepository
import com.example.data.settings.SettingsRepository
import com.example.ui.CalculatorViewModel
import com.example.ui.components.InstallPermissionExplanationDialog
import com.example.ui.components.ModeSwitcherBottomSheet
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.navigation.AppMode
import com.example.ui.screens.AgeCalculatorScreen
import com.example.ui.screens.BmiScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ComplexCalculatorScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.ConverterViewModel
import com.example.ui.screens.DateCalculatorScreen
import com.example.ui.screens.PercentageScreen
import com.example.ui.screens.ProgrammerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.AppMotion
import com.example.ui.theme.CalculatorTheme
import com.example.ui.util.rememberSystemAnimationsEnabled
import com.example.updater.ApkInstallManager
import com.example.updater.InstallEvent
import com.example.updater.UpdateInstallEvents

private const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CalculatorDatabase.getInstance(applicationContext)
        val historyRepository = HistoryRepository(database.historyDao())
        val currencyRepository = CurrencyRateRepository(database.currencyRateDao())
        val settingsRepository = SettingsRepository(applicationContext)

        val calculatorFactory = CalculatorViewModel.Factory(historyRepository, settingsRepository)
        val converterFactory = ConverterViewModel.Factory(currencyRepository, settingsRepository)

        setContent {
            val calculatorViewModel: CalculatorViewModel = viewModel(factory = calculatorFactory)
            val converterViewModel: ConverterViewModel = viewModel(factory = converterFactory)
            CalculatorApp(
                calculatorViewModel = calculatorViewModel,
                converterViewModel = converterViewModel
            )
        }
    }
}

@Composable
private fun CalculatorApp(
    calculatorViewModel: CalculatorViewModel,
    converterViewModel: ConverterViewModel
) {
    val settings by calculatorViewModel.settings.collectAsStateWithLifecycle()
    val updaterState by calculatorViewModel.updaterState.collectAsStateWithLifecycle()
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val effectiveAppAnimations = settings.appAnimations && systemAnimationsEnabled
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val context = LocalContext.current

    var showModeSwitcher by remember { mutableStateOf(false) }

    val currentMode = remember(backStackEntry?.destination?.route) {
        val route = backStackEntry?.destination?.route
        AppMode.entries.firstOrNull { it.route == route } ?: AppMode.CALCULATOR
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        calculatorViewModel.onInstallPermissionReturned(context)
    }

    val globalSnackbarHostState = remember { SnackbarHostState() }

    // Trigger throttled auto-check (at most once per 24h) on launch
    LaunchedEffect(calculatorViewModel) {
        calculatorViewModel.checkForUpdatesOnLaunch()
    }

    // Show a single calm snackbar when automatic update check finds a newer release
    LaunchedEffect(calculatorViewModel, context) {
        calculatorViewModel.autoUpdatePrompt.collect { release ->
            val result = globalSnackbarHostState.showSnackbar(
                message = context.getString(R.string.update_snackbar_available),
                actionLabel = context.getString(R.string.update_action_update),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(release.apkUrl))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    // Observe PackageInstaller status callbacks and launch user confirmation sheets safely
    LaunchedEffect(calculatorViewModel, context) {
        UpdateInstallEvents.events.collect { event ->
            if (event is InstallEvent.PendingUserAction) {
                try {
                    val confirmIntent = Intent(event.confirmIntent).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(confirmIntent)
                } catch (_: Exception) {
                    calculatorViewModel.onInstallEvent(
                        InstallEvent.Failure("Unable to launch installer")
                    )
                }
            } else {
                calculatorViewModel.onInstallEvent(event)
            }
        }
    }

    val navigateToMode: (AppMode) -> Unit = { targetMode ->
        showModeSwitcher = false
        val currentRoute = navController.currentDestination?.route
        if (currentRoute != targetMode.route) {
            if (targetMode == AppMode.CALCULATOR) {
                navController.popBackStack(AppMode.CALCULATOR.route, inclusive = false)
            } else {
                navController.navigate(targetMode.route) {
                    // Keep Calculator as the single home destination beneath any mode
                    popUpTo(AppMode.CALCULATOR.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    val returnToCalculator: () -> Unit = {
        if (navController.currentDestination?.route != AppMode.CALCULATOR.route) {
            navController.popBackStack(AppMode.CALCULATOR.route, inclusive = false)
        }
    }

    CalculatorTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor,
        contrastLevel = settings.contrastLevel,
        appFont = settings.appFont,
        appAnimationsEnabled = effectiveAppAnimations
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = AppMode.CALCULATOR.route,
            enterTransition = {
                if (targetState.destination.route == ROUTE_SETTINGS) {
                    AppMotion.sharedAxisEnter(effectiveAppAnimations)
                } else {
                    AppMotion.fadeThroughEnter(effectiveAppAnimations)
                }
            },
            exitTransition = {
                if (targetState.destination.route == ROUTE_SETTINGS) {
                    AppMotion.sharedAxisExit(effectiveAppAnimations)
                } else {
                    AppMotion.fadeThroughExit(effectiveAppAnimations)
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == ROUTE_SETTINGS) {
                    AppMotion.sharedAxisPopEnter(effectiveAppAnimations)
                } else {
                    AppMotion.fadeThroughEnter(effectiveAppAnimations)
                }
            },
            popExitTransition = {
                if (initialState.destination.route == ROUTE_SETTINGS) {
                    AppMotion.sharedAxisPopExit(effectiveAppAnimations)
                } else {
                    AppMotion.sharedAxisPopExit(effectiveAppAnimations)
                }
            }
        ) {
            composable(AppMode.CALCULATOR.route) {
                CalculatorScreen(
                    viewModel = calculatorViewModel,
                    onOpenModeSwitcher = { showModeSwitcher = true },
                    onOpenSettings = {
                        if (navController.currentDestination?.route != ROUTE_SETTINGS) {
                            navController.navigate(ROUTE_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
            composable(AppMode.CONVERTER.route) {
                ConverterScreen(
                    viewModel = converterViewModel,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.BMI.route) {
                BmiScreen(
                    defaultUnitSystem = settings.defaultUnitSystem,
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.DATE.route) {
                DateCalculatorScreen(
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.AGE.route) {
                AgeCalculatorScreen(
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.PERCENTAGE.route) {
                PercentageScreen(
                    decimalPrecision = settings.decimalPrecision,
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.PROGRAMMER.route) {
                ProgrammerScreen(
                    keyAnimations = settings.keyAnimations,
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.STATISTICS.route) {
                StatisticsScreen(
                    decimalPrecision = settings.decimalPrecision,
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(AppMode.COMPLEX.route) {
                ComplexCalculatorScreen(
                    defaultAngleUnit = settings.angleUnit,
                    decimalPrecision = settings.decimalPrecision,
                    keyAnimations = settings.keyAnimations,
                    hapticsEnabled = settings.hapticsEnabled,
                    onNavigateBack = returnToCalculator,
                    onOpenModeSwitcher = { showModeSwitcher = true }
                )
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    viewModel = calculatorViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        if (showModeSwitcher) {
            ModeSwitcherBottomSheet(
                currentMode = currentMode,
                hapticsEnabled = settings.hapticsEnabled,
                onSelectMode = navigateToMode,
                onDismiss = { showModeSwitcher = false }
            )
        }

        // Global update dialog & install permission explanation screen
        val release = updaterState.availableRelease
        if (updaterState.showPermissionRationale) {
            InstallPermissionExplanationDialog(
                onOpenPermissionSettings = {
                    installPermissionLauncher.launch(
                        ApkInstallManager.createInstallPermissionIntent(context)
                    )
                },
                onDismiss = calculatorViewModel::dismissPermissionRationale
            )
        } else if (updaterState.showUpdateDialog && release != null) {
            UpdateAvailableDialog(
                release = release,
                downloadState = updaterState.downloadState,
                onDownloadAndInstall = { calculatorViewModel.startUpdateDownloadAndInstall(context) },
                onDismiss = calculatorViewModel::dismissUpdateDialog
            )
        }

        SnackbarHost(
            hostState = globalSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
        }
    }
}
