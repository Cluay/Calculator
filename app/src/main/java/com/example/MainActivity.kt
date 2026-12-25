package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.analytics.FirebaseAnalyticsHelper
import com.example.data.CalcHistoryEntry
import com.example.data.CurrencyRepository
import com.example.data.PreferencesRepository
import com.example.service.FloatingCalculatorService
import com.google.firebase.analytics.FirebaseAnalytics
import com.example.ui.about.AboutCalculatorScreen
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorUiState
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.calculator.MiniFloatingCalculatorWindow
import com.example.ui.calculator.PipCalculatorView
import com.example.ui.components.TopNavigationShell
import com.example.ui.components.TopTab
import com.example.ui.converters.AgeCalculatorScreen
import com.example.ui.converters.BmiCalculatorScreen
import com.example.ui.converters.ConverterTool
import com.example.ui.converters.ConvertersHubScreen
import com.example.ui.converters.DateCalculatorScreen
import com.example.ui.converters.DiscountCalculatorScreen
import com.example.ui.converters.NumeralSystemScreen
import com.example.ui.converters.UnitConverterScreen
import com.example.ui.finance.CagrCalculatorScreen
import com.example.ui.finance.CurrencyConverterScreen
import com.example.ui.finance.FinanceHubScreen
import com.example.ui.finance.FinanceTool
import com.example.ui.finance.GstCalculatorScreen
import com.example.ui.finance.InvestmentCalculatorScreen
import com.example.ui.finance.LoanCalculatorScreen
import com.example.ui.splash.CluaySplashScreen
import com.example.ui.theme.MiCalcTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

object MiCalcRoutes {
    const val CALCULATOR = "calculator"
    const val CONVERTERS_HUB = "converters_hub"
    const val FINANCE_HUB = "finance_hub"
    const val CONVERTER_DETAIL = "converter_detail/{toolId}"
    const val FINANCE_CURRENCY = "finance_currency"
    const val FINANCE_GST = "finance_gst"
    const val FINANCE_INVESTMENT = "finance_investment"
    const val FINANCE_LOAN = "finance_loan"
    const val FINANCE_CAGR = "finance_cagr"
    const val ABOUT = "about"

    fun converterDetail(tool: ConverterTool): String = "converter_detail/${tool.routeId}"
}

data class FloatingSyncPayload(
    val expression: String,
    val mainDisplay: String,
    val justEvaluated: Boolean,
    val token: Long
)

class MainActivity : ComponentActivity() {
    private val isInPipMode = mutableStateOf(false)
    private val floatingSync = mutableStateOf<FloatingSyncPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        addOnPictureInPictureModeChangedListener { info ->
            isInPipMode.value = info.isInPictureInPictureMode
        }

        handleFloatingSyncIntent(intent)

        val preferencesRepository = PreferencesRepository(applicationContext)
        val currencyRepository = CurrencyRepository.create(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            val themeMode by preferencesRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM
            )
            val privacyConsentEnabled by preferencesRepository.privacyConsentEnabled.collectAsStateWithLifecycle(
                initialValue = true
            )
            val hasSeenSplash by preferencesRepository.hasSeenSplash.collectAsStateWithLifecycle(
                initialValue = null
            )
            val pipActive = isInPipMode.value
            val currentSync = floatingSync.value

            var showSplash by remember { mutableStateOf(true) }

            MiCalcTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MiCalcApp(
                        preferencesRepository = preferencesRepository,
                        currencyRepository = currencyRepository,
                        themeMode = themeMode,
                        privacyConsentEnabled = privacyConsentEnabled,
                        isInPipMode = pipActive,
                        floatingSync = currentSync,
                        onMinimizeOverApps = ::launchFloatingOverApps,
                        onOpenOverlaySettings = ::buildOverlayPermissionIntent
                    )

                    if (hasSeenSplash == false && !pipActive) {
                        AnimatedVisibility(
                            visible = showSplash,
                            enter = EnterTransition.None,
                            exit = fadeOut(animationSpec = tween(durationMillis = 240))
                        ) {
                            CluaySplashScreen(
                                onFinished = {
                                    showSplash = false
                                    scope.launch {
                                        preferencesRepository.setHasSeenSplash(true)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleFloatingSyncIntent(intent)
    }

    private fun handleFloatingSyncIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(FloatingCalculatorService.EXTRA_SYNC_BACK, false) == true) {
            floatingSync.value = FloatingSyncPayload(
                expression = intent.getStringExtra(FloatingCalculatorService.EXTRA_EXPRESSION).orEmpty(),
                mainDisplay = intent.getStringExtra(FloatingCalculatorService.EXTRA_DISPLAY).orEmpty().ifBlank { "0" },
                justEvaluated = intent.getBooleanExtra(FloatingCalculatorService.EXTRA_JUST_EVALUATED, false),
                token = System.nanoTime()
            )
            intent.removeExtra(FloatingCalculatorService.EXTRA_SYNC_BACK)
            FloatingCalculatorService.stop(this)
        }
    }

    private fun buildOverlayPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
        }
    }

    private fun launchFloatingOverApps(state: CalculatorUiState, isDark: Boolean): Boolean {
        val canDraw = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
        if (!canDraw) return false

        val serviceIntent = Intent(this, FloatingCalculatorService::class.java).apply {
            putExtra(FloatingCalculatorService.EXTRA_EXPRESSION, state.expression)
            putExtra(FloatingCalculatorService.EXTRA_DISPLAY, state.mainDisplay)
            putExtra(FloatingCalculatorService.EXTRA_JUST_EVALUATED, state.justEvaluated)
            putExtra(FloatingCalculatorService.EXTRA_IS_DARK, isDark)
            putExtra(FloatingCalculatorService.EXTRA_IS_DEGREE, state.isDegreeMode)
        }
        return try {
            ContextCompat.startForegroundService(this, serviceIntent)
            moveTaskToBack(true)
            true
        } catch (_: Exception) {
            Toast.makeText(
                this,
                getString(R.string.mini_pip_unavailable),
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    @Suppress("unused")
    private fun enterMiniPiP() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(4, 3))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: IllegalStateException) {
                Toast.makeText(
                    this,
                    getString(R.string.mini_pip_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiCalcApp(
    preferencesRepository: PreferencesRepository,
    currencyRepository: CurrencyRepository,
    themeMode: ThemeMode,
    privacyConsentEnabled: Boolean,
    isInPipMode: Boolean = false,
    floatingSync: FloatingSyncPayload? = null,
    onMinimizeOverApps: (CalculatorUiState, Boolean) -> Boolean = { _, _ -> false },
    onOpenOverlaySettings: () -> Intent = { Intent() }
) {
    val hapticsEnabled = false
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val navController = rememberNavController()
    val calculatorViewModel: CalculatorViewModel = viewModel(
        factory = CalculatorViewModel.Factory(preferencesRepository)
    )
    val calcUiState by calculatorViewModel.uiState.collectAsStateWithLifecycle()
    val history by calculatorViewModel.history.collectAsStateWithLifecycle()

    LaunchedEffect(floatingSync?.token) {
        if (floatingSync != null) {
            calculatorViewModel.syncFromFloating(
                expression = floatingSync.expression,
                mainDisplay = floatingSync.mainDisplay,
                justEvaluated = floatingSync.justEvaluated
            )
        }
    }

    var showHistorySheet by remember { mutableStateOf(false) }
    var isMiniFloating by rememberSaveable { mutableStateOf(false) }
    var showOverlayPermDialog by remember { mutableStateOf(false) }

    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (onMinimizeOverApps(calcUiState, isDark)) {
            isMiniFloating = false
        }
    }

    fun tryMinimizeOverApps() {
        if (onMinimizeOverApps(calcUiState, isDark)) {
            isMiniFloating = false
        } else {
            showOverlayPermDialog = true
        }
    }

    if (isInPipMode) {
        PipCalculatorView(uiState = calcUiState)
        return
    }

    var selectedTab by rememberSaveable { mutableStateOf(TopTab.CALCULATOR) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MiCalcRoutes.CALCULATOR
    val isHome = currentRoute == MiCalcRoutes.CALCULATOR

    val analyticsScreenName = when {
        currentRoute == MiCalcRoutes.CALCULATOR -> when (selectedTab) {
            TopTab.CALCULATOR -> "Calculator"
            TopTab.CONVERTERS -> "Converters"
            TopTab.FINANCE -> "Finance"
        }
        currentRoute == MiCalcRoutes.CONVERTER_DETAIL ->
            "Converter_${backStackEntry?.arguments?.getString("toolId") ?: "unknown"}"
        currentRoute == MiCalcRoutes.FINANCE_CURRENCY -> "Currency_Converter"
        currentRoute == MiCalcRoutes.FINANCE_GST -> "GST_Calculator"
        currentRoute == MiCalcRoutes.FINANCE_INVESTMENT -> "Investment_Calculator"
        currentRoute == MiCalcRoutes.FINANCE_LOAN -> "Loan_Calculator"
        currentRoute == MiCalcRoutes.FINANCE_CAGR -> "CAGR_Calculator"
        currentRoute == MiCalcRoutes.ABOUT -> "About"
        else -> currentRoute
    }

    LaunchedEffect(privacyConsentEnabled) {
        FirebaseAnalytics.getInstance(context)
            .setAnalyticsCollectionEnabled(privacyConsentEnabled)
    }

    LaunchedEffect(analyticsScreenName, privacyConsentEnabled) {
        if (privacyConsentEnabled) {
            FirebaseAnalyticsHelper.logScreenView(context, analyticsScreenName)
        }
    }

    BackHandler(enabled = isHome && !isMiniFloating && selectedTab != TopTab.CALCULATOR) {
        selectedTab = TopTab.CALCULATOR
    }

    BackHandler(enabled = isMiniFloating) {
        isMiniFloating = false
    }

    fun navigateTopTab(tab: TopTab) {
        if (selectedTab != tab) {
            FirebaseAnalyticsHelper.logTabSelected(context, tab.name.lowercase())
        }
        selectedTab = tab
        if (currentRoute != MiCalcRoutes.CALCULATOR) {
            navController.popBackStack(MiCalcRoutes.CALCULATOR, inclusive = false)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = MiCalcRoutes.CALCULATOR,
                    enterTransition = { fadeIn(animationSpec = tween(160)) },
                    exitTransition = { fadeOut(animationSpec = tween(160)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(160)) },
                    popExitTransition = { fadeOut(animationSpec = tween(160)) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(MiCalcRoutes.CALCULATOR) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TopNavigationShell(
                                activeTab = selectedTab,
                                onSelectTab = ::navigateTopTab,
                                showExpandButton = false,
                                isExpanded = isMiniFloating,
                                onToggleExpand = {
                                    if (isMiniFloating) {
                                        isMiniFloating = false
                                    } else {
                                        tryMinimizeOverApps()
                                    }
                                },
                                themeMode = themeMode,
                                onSelectTheme = { mode ->
                                    scope.launch { preferencesRepository.setThemeMode(mode) }
                                },
                                onOpenHistory = {
                                    if (privacyConsentEnabled) {
                                        FirebaseAnalyticsHelper.logCustomEvent(
                                            context,
                                            "history_opened"
                                        )
                                    }
                                    showHistorySheet = true
                                },
                                onOpenAbout = {
                                    navController.navigate(MiCalcRoutes.ABOUT)
                                }
                            )

                            val activeIndex = when (selectedTab) {
                                TopTab.CALCULATOR -> 0
                                TopTab.FINANCE -> 1
                                TopTab.CONVERTERS -> 2
                            }
                            KeepAliveTabHost(
                                activeIndex = activeIndex,
                                modifier = Modifier.weight(1f),
                                contents = listOf(
                                {
                                    CalculatorScreen(
                                        uiState = calcUiState,
                                        hapticsEnabled = hapticsEnabled,
                                        onDigit = calculatorViewModel::onDigit,
                                        onOperator = calculatorViewModel::onOperator,
                                        onParenthesis = calculatorViewModel::onParenthesis,
                                        onConstant = calculatorViewModel::onConstant,
                                        onFunction = calculatorViewModel::onFunction,
                                        onClear = {
                                            if (privacyConsentEnabled) {
                                                FirebaseAnalyticsHelper.logCustomEvent(context, "calculation_cleared")
                                            }
                                            calculatorViewModel.onClear()
                                        },
                                        onBackspace = calculatorViewModel::onBackspace,
                                        onEquals = {
                                            val success = calculatorViewModel.onEquals()
                                            if (success && privacyConsentEnabled) {
                                                FirebaseAnalyticsHelper.logCustomEvent(context, "calculation_performed")
                                            }
                                        },
                                        onToggleFullScientific = calculatorViewModel::toggleFullScientific,
                                        onToggleDegree = calculatorViewModel::toggleDegreeMode,
                                        onToggleSecond = calculatorViewModel::toggleSecondMode
                                    )
                                },
                                {
                                    FinanceHubScreen(
                                        onSelectTool = { tool ->
                                            val route = when (tool) {
                                                FinanceTool.CURRENCY -> MiCalcRoutes.FINANCE_CURRENCY
                                                FinanceTool.GST -> MiCalcRoutes.FINANCE_GST
                                                FinanceTool.INVESTMENT -> MiCalcRoutes.FINANCE_INVESTMENT
                                                FinanceTool.LOAN -> MiCalcRoutes.FINANCE_LOAN
                                                FinanceTool.CAGR -> MiCalcRoutes.FINANCE_CAGR
                                            }
                                            if (privacyConsentEnabled) {
                                                FirebaseAnalyticsHelper.logCustomEvent(
                                                    context,
                                                    "finance_tool_used",
                                                    "tool_name",
                                                    tool.name.lowercase()
                                                )

                                                if (tool == FinanceTool.CURRENCY) {
                                                    FirebaseAnalyticsHelper.logCustomEvent(
                                                        context,
                                                        "converter_opened"
                                                    )
                                                }
                                            }
                                            navController.navigate(route)
                                        }
                                    )
                                },
                                {
                                    ConvertersHubScreen(
                                        onSelectConverter = { tool ->
                                            navController.navigate(MiCalcRoutes.converterDetail(tool))
                                        }
                                    )
                                }
                            )
                        )
                    }
                }

                    composable(
                        route = MiCalcRoutes.CONVERTER_DETAIL,
                        arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                    ) { entry ->
                        val toolId = entry.arguments?.getString("toolId").orEmpty()
                        val tool = ConverterTool.fromRouteId(toolId)
                        when (tool) {
                            ConverterTool.AGE -> AgeCalculatorScreen(onBack = { navController.popBackStack() })
                            ConverterTool.DATE -> DateCalculatorScreen(onBack = { navController.popBackStack() })
                            ConverterTool.BMI -> BmiCalculatorScreen(
                                hapticsEnabled = hapticsEnabled,
                                onBack = { navController.popBackStack() }
                            )
                            ConverterTool.DISCOUNT -> DiscountCalculatorScreen(
                                hapticsEnabled = hapticsEnabled,
                                onBack = { navController.popBackStack() }
                            )
                            ConverterTool.NUMERAL -> NumeralSystemScreen(
                                hapticsEnabled = hapticsEnabled,
                                onBack = { navController.popBackStack() }
                            )
                            else -> UnitConverterScreen(
                                tool = tool,
                                hapticsEnabled = hapticsEnabled,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(MiCalcRoutes.FINANCE_CURRENCY) {
                        CurrencyConverterScreen(
                            currencyRepository = currencyRepository,
                            hapticsEnabled = hapticsEnabled,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MiCalcRoutes.FINANCE_GST) {
                        GstCalculatorScreen(
                            hapticsEnabled = hapticsEnabled,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MiCalcRoutes.FINANCE_INVESTMENT) {
                        InvestmentCalculatorScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MiCalcRoutes.FINANCE_LOAN) {
                        LoanCalculatorScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MiCalcRoutes.FINANCE_CAGR) {
                        CagrCalculatorScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MiCalcRoutes.ABOUT) {
                        AboutCalculatorScreen(
                            consentEnabled = privacyConsentEnabled,
                            onSetConsent = { enabled ->
                                scope.launch {
                                    preferencesRepository.setPrivacyConsentEnabled(enabled)
                                }
                            },
                            onWithdrawConsent = {
                                scope.launch {
                                    preferencesRepository.setPrivacyConsentEnabled(false)
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isMiniFloating,
                enter = fadeIn(animationSpec = tween(180)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = tween(180)
                ),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(
                    targetScale = 0.85f,
                    animationSpec = tween(150)
                )
            ) {
                MiniFloatingCalculatorWindow(
                    uiState = calcUiState,
                    onDigit = calculatorViewModel::onDigit,
                    onOperator = calculatorViewModel::onOperator,
                    onClear = {
                                            if (privacyConsentEnabled) {
                                                FirebaseAnalyticsHelper.logCustomEvent(context, "calculation_cleared")
                                            }
                                            calculatorViewModel.onClear()
                                        },
                    onBackspace = calculatorViewModel::onBackspace,
                    onEquals = {
                                            val success = calculatorViewModel.onEquals()
                                            if (success && privacyConsentEnabled) {
                                                FirebaseAnalyticsHelper.logCustomEvent(context, "calculation_performed")
                                            }
                                        },
                    onMaximize = { isMiniFloating = false },
                    onEnterPip = ::tryMinimizeOverApps
                )
            }
        }
    }

    if (showOverlayPermDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.overlay_perm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.overlay_perm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverlayPermDialog = false
                        overlayPermissionLauncher.launch(onOpenOverlaySettings())
                    }
                ) {
                    Text(stringResource(R.string.overlay_perm_allow))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOverlayPermDialog = false
                        isMiniFloating = true
                    }
                ) {
                    Text(stringResource(R.string.overlay_perm_in_app))
                }
            }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            HistorySheetContent(
                history = history,
                onSelectEntry = { entry ->
                    calculatorViewModel.applyHistoryResult(entry.result)
                    showHistorySheet = false
                    navigateTopTab(TopTab.CALCULATOR)
                },
                onClearHistory = calculatorViewModel::clearHistory
            )
        }
    }
}

@Composable
private fun HistorySheetContent(
    history: List<CalcHistoryEntry>,
    onSelectEntry: (CalcHistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text(stringResource(R.string.history_clear))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (history.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.history_empty_tip),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(history) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectEntry(item) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = item.expression,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "= ${item.result}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun KeepAliveTabHost(
    activeIndex: Int,
    contents: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            contents.forEach { content ->
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.getOrNull(activeIndex)?.place(0, 0)
        }
    }
}

