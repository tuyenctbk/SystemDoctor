package com.example

import com.example.review.InAppReviewAndShareManager

import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BillingFeedbackEvent
import com.example.data.DonationPromptTrigger
import com.example.data.findActivity
import com.example.model.formatByteSize
import com.example.ui.components.DonationDialog
import com.example.ui.components.HeaderWidget
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.SystemDoctorBottomBar
import com.example.ui.components.SystemDoctorNavigationRail
import com.example.ui.screens.AppManagerScreen
import com.example.ui.screens.ColorCycleOverlay
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeadPixelTestOverlay
import com.example.ui.screens.DiagnosticsLabScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StorageHunterScreen
import com.example.ui.screens.StrobeRepairOverlay
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.SystemViewModel
import kotlinx.coroutines.launch

enum class DocTab {
    DASHBOARD,
    STORAGE_HUNTER,
    APP_MANAGER,
    DIAGNOSTICS
}

private enum class AppLaunchStage {
    SPLASH,
    ONBOARDING,
    MAIN
}

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }

    private val viewModel: SystemViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

            val isDark = viewModel.isDarkMode
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }
            MyApplicationTheme(darkTheme = isDark) {
                SystemDoctorRoot(viewModel = viewModel, activity = this@MainActivity)
            }
        
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }
}

@Composable
fun SystemDoctorRoot(viewModel: SystemViewModel, activity: Activity? = null) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE) }
    var launchStage by rememberSaveable { mutableStateOf(AppLaunchStage.SPLASH) }

    AnimatedContent(
        targetState = launchStage,
        transitionSpec = {
            fadeIn(tween(380)) togetherWith fadeOut(tween(260))
        },
        label = "AppLaunchStageTransition"
    ) { stage ->
        when (stage) {
            AppLaunchStage.SPLASH -> {
                SplashScreen(
                    onSplashFinished = {
                        val completed = prefs.getBoolean("onboarding_completed", false)
                        launchStage = if (completed) AppLaunchStage.MAIN else AppLaunchStage.ONBOARDING
                    }
                )
            }
            AppLaunchStage.ONBOARDING -> {
                OnboardingScreen(
                    onFinished = {
                        prefs.edit { putBoolean("onboarding_completed", true) }
                        launchStage = AppLaunchStage.MAIN
                    }
                )
            }
            AppLaunchStage.MAIN -> {
                SystemDoctorApp(viewModel = viewModel, activity = activity)
            }
        }
    }
}

@Composable
fun SystemDoctorApp(viewModel: SystemViewModel, activity: Activity? = null) {
    val context = LocalContext.current
    val resolvedActivity = remember(activity, context) { activity ?: context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showFeedback(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    // Request POST_NOTIFICATIONS cleanly once on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue whether granted or denied */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val prefs = context.getSharedPreferences("system_doctor_prefs", Context.MODE_PRIVATE)
                if (!prefs.getBoolean("notif_permission_prompted", false)) {
                    prefs.edit { putBoolean("notif_permission_prompted", true) }
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(DocTab.DASHBOARD) }

    // Collect ViewModel state flows
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()
    val storageAnalyzerState by viewModel.storageAnalyzerState.collectAsStateWithLifecycle()
    val memoryInfo by viewModel.memoryInfo.collectAsStateWithLifecycle()
    val cpuInfo by viewModel.cpuInfo.collectAsStateWithLifecycle()
    val connectionInfo by viewModel.connectionInfo.collectAsStateWithLifecycle()
    val cacheDirectories by viewModel.cacheDirectories.collectAsStateWithLifecycle()
    val optimizationResult by viewModel.optimizationResult.collectAsStateWithLifecycle()
    val largeFiles by viewModel.largeFiles.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val remoteBattery by viewModel.remoteBattery.collectAsStateWithLifecycle()
    val displayStats by viewModel.displayStats.collectAsStateWithLifecycle()
    val permissionAudits by viewModel.permissionAudits.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()
    val hardwareDiagnostic by viewModel.hardwareDiagnostic.collectAsStateWithLifecycle()
    val batteryHealth by viewModel.batteryHealth.collectAsStateWithLifecycle()
    val networkDiagnostic by viewModel.networkDiagnostic.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val donationEngagement by viewModel.donationEngagement.collectAsStateWithLifecycle()

    val isSupporter = billingState.isSupporter || donationEngagement.isSupporter
    var showDonationDialog by rememberSaveable { mutableStateOf(false) }

    // Fullscreen diagnostic overlays (saved across config changes & rendered over Scaffold to preserve scroll state)
    var activePixelTestIndex by rememberSaveable { mutableIntStateOf(-1) }
    var activeStrobeOverlay by rememberSaveable { mutableStateOf(false) }
    var activeColorCycle by rememberSaveable { mutableStateOf(false) }
    val hasFullscreenOverlay = activeColorCycle || activePixelTestIndex >= 0 || activeStrobeOverlay

    // Return to Dashboard on Back press from secondary tabs (only when no fullscreen overlay is active)
    BackHandler(enabled = currentTab != DocTab.DASHBOARD && !hasFullscreenOverlay) {
        currentTab = DocTab.DASHBOARD
    }

    DisposableEffect(resolvedActivity) {
        if (resolvedActivity != null) {
            viewModel.bindBillingActivity(resolvedActivity)
        }
        onDispose {
            if (resolvedActivity != null) {
                viewModel.unbindBillingActivity(resolvedActivity)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.billingEvents.collect { event ->
            when (event) {
                is BillingFeedbackEvent.Success -> {
                    showDonationDialog = false
                    showFeedback(event.message)
                }
                is BillingFeedbackEvent.Info -> {
                    showFeedback(event.message)
                }
            }
        }
    }

    // Sequential batch uninstall queue so multiple uninstall prompts run one-by-one reliably
    val pendingUninstallQueue = remember { ArrayDeque<Intent>() }
    var pendingUninstallTick by remember { mutableIntStateOf(0) }
    val sequentialUninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshAllMetrics()
        if (pendingUninstallQueue.isNotEmpty()) {
            pendingUninstallTick++
        }
    }
    LaunchedEffect(pendingUninstallTick) {
        if (pendingUninstallTick > 0) {
            while (pendingUninstallQueue.isNotEmpty()) {
                val next = pendingUninstallQueue.removeFirstOrNull() ?: break
                try {
                    sequentialUninstallLauncher.launch(next)
                    break
                } catch (_: Exception) {
                    // Continue draining remaining uninstall intents if one fails to launch
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(DeepBackground)) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DeepBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SurfaceElevated,
                        contentColor = TextPrimary,
                        actionColor = CyanPrimary,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    SystemDoctorBottomBar(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(DeepBackground)
            ) {
                if (useNavigationRail) {
                    SystemDoctorNavigationRail(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        HeaderWidget(
                            remoteInfo = remoteBattery,
                            isSupporter = isSupporter,
                            onOpenDonate = { showDonationDialog = true },
                            onRefresh = {
                                viewModel.refreshAllMetrics()
                                showFeedback(context.getString(R.string.toast_metrics_refreshed))
                            }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 28 }) togetherWith
                                    fadeOut(tween(150))
                            },
                            label = "TabContentTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                DocTab.DASHBOARD -> {
                                    DashboardScreen(
                                        storageInfo = storageInfo,
                                        memoryInfo = memoryInfo,
                                        cpuInfo = cpuInfo,
                                        networkInfo = connectionInfo,
                                        remoteInfo = remoteBattery,
                                        displayStats = displayStats,
                                        scanResult = scanResult,
                                        onStartScan = { viewModel.startQuickScan() },
                                        onResetScan = { viewModel.resetQuickScan() },
                                        onOpenStorageAnalyzer = {
                                            currentTab = DocTab.STORAGE_HUNTER
                                            if (!storageAnalyzerState.hasCompletedScan) {
                                                viewModel.runStorageAnalyzerScan()
                                            }
                                        },
                                        onQuickOptimize = {
                                            viewModel.runPerformanceOptimizer {
                                                showFeedback(context.getString(R.string.toast_memory_reclaimed))
                                            }
                                        },
                                        showSupportBanner = donationEngagement.showHomeBanner,
                                        showPostOpSupport = donationEngagement.showPostOperationCard,
                                        onOpenDonate = { showDonationDialog = true },
                                        onDismissSupportBanner = { viewModel.dismissHomeSupportBanner() }
                                    )
                                }

                                DocTab.STORAGE_HUNTER -> {
                                    StorageHunterScreen(
                                        storageInfo = storageInfo,
                                        analyzerState = storageAnalyzerState,
                                        cacheDirectories = cacheDirectories,
                                        largeFiles = largeFiles,
                                        onScanStorage = { viewModel.runStorageAnalyzerScan() },
                                        onPurgeCache = {
                                            viewModel.clearCacheAndGhostFiles { freed ->
                                                if (freed > 0L) {
                                                    showFeedback(
                                                        context.getString(
                                                            R.string.toast_reclaimed_format,
                                                            formatByteSize(freed)
                                                        )
                                                    )
                                                } else {
                                                    showFeedback(context.getString(R.string.storage_analyzer_nothing_to_clear))
                                                }
                                            }
                                        },
                                        onSelectFilter = { viewModel.setStorageFilter(it) },
                                        onDismissReclaimed = { viewModel.dismissReclaimedBanner() },
                                        onClearDirectory = { dir ->
                                            viewModel.clearCacheDirectory(dir) { freed ->
                                                if (freed > 0L) {
                                                    showFeedback(
                                                        context.getString(
                                                            R.string.toast_reclaimed_format,
                                                            formatByteSize(freed)
                                                        )
                                                    )
                                                } else {
                                                    showFeedback(context.getString(R.string.toast_dir_cleared))
                                                }
                                            }
                                        },
                                        onDeleteFile = { file ->
                                            viewModel.removeLargeFile(file) { deleted ->
                                                if (deleted) {
                                                    showFeedback(context.getString(R.string.toast_file_purged_format, file.fileName))
                                                }
                                            }
                                        },
                                        showPostOpSupport = donationEngagement.showPostOperationCard,
                                        onOpenDonate = { showDonationDialog = true }
                                    )
                                }

                                DocTab.APP_MANAGER -> {
                                    AppManagerScreen(
                                        installedApps = installedApps,
                                        selectedCount = viewModel.selectedAppCount,
                                        memoryInfo = memoryInfo,
                                        optimizationResult = optimizationResult,
                                        currentSortType = viewModel.currentSortType,
                                        onSortTypeChange = { viewModel.setSortType(it) },
                                        onOptimizeMemory = {
                                            viewModel.runPerformanceOptimizer {
                                                showFeedback(context.getString(R.string.toast_memory_reclaimed))
                                            }
                                        },
                                        onToggleApp = { app ->
                                            viewModel.toggleAppSelection(app) {
                                                showFeedback(context.getString(R.string.toast_select_app_limit))
                                            }
                                        },
                                        onHibernate = { app ->
                                            viewModel.hibernateApp(app.packageName)
                                            showFeedback(context.getString(R.string.toast_hibernated))
                                        },
                                        onUninstallBatch = {
                                            val intents = viewModel.getUninstallIntentsForSelected()
                                            if (intents.isEmpty()) {
                                                showFeedback(context.getString(R.string.toast_select_app_limit))
                                            } else {
                                                pendingUninstallQueue.clear()
                                                pendingUninstallQueue.addAll(intents)
                                                pendingUninstallTick++
                                            }
                                        }
                                    )
                                }

                                DocTab.DIAGNOSTICS -> {
                                    DiagnosticsLabScreen(
                                        hardwareReport = hardwareDiagnostic,
                                        batteryHealth = batteryHealth,
                                        networkReport = networkDiagnostic,
                                        displayStats = displayStats,
                                        permissionAudits = permissionAudits,
                                        autoOptimize = viewModel.autoOptimizeOnBoot,
                                        isDarkMode = viewModel.isDarkMode,
                                        isSupporter = isSupporter,
                                        onRunHardwareDiagnostic = {
                                            viewModel.runHardwareDiagnostic {
                                                showFeedback(context.getString(R.string.toast_hw_diag_complete))
                                            }
                                        },
                                        onRefreshBatteryHealth = {
                                            viewModel.refreshBatteryHealth {
                                                showFeedback(context.getString(R.string.toast_bat_health_refreshed))
                                            }
                                        },
                                        onRunNetworkDiagnostic = {
                                            viewModel.runNetworkDiagnostic {
                                                showFeedback(context.getString(R.string.toast_net_diag_complete))
                                            }
                                        },
                                        onOpenDonate = { showDonationDialog = true },
                                        onToggleAutoOptimize = { viewModel.toggleAutoOptimize() },
                                        onToggleDarkMode = { viewModel.toggleDarkMode() },
                                        onTriggerPixelTest = { colorIdx -> activePixelTestIndex = colorIdx },
                                        onTriggerStrobe = { activeStrobeOverlay = true },
                                        onTriggerColorCycle = { activeColorCycle = true },
                                        onRevokePermission = { pkg ->
                                            viewModel.hibernateApp(pkg)
                                            showFeedback(context.getString(R.string.toast_revoke_permission))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen diagnostic overlays rendered above Scaffold so Diagnostics scroll state is preserved
        if (activeColorCycle) {
            ColorCycleOverlay(onDismiss = { activeColorCycle = false })
        } else if (activePixelTestIndex >= 0) {
            DeadPixelTestOverlay(
                colorIndex = activePixelTestIndex,
                onDismiss = { activePixelTestIndex = -1 }
            )
        } else if (activeStrobeOverlay) {
            StrobeRepairOverlay(onDismiss = { activeStrobeOverlay = false })
        }

        // Multi-Channel Donation Dialog (Google Play Billing via verified MainActivity session, PayPal + QR, Ko-fi + QR)
        if (showDonationDialog) {
            DonationDialog(
                billingState = billingState.copy(isSupporter = isSupporter),
                onSelectPlayTier = { tier -> viewModel.launchPlayDonation(resolvedActivity ?: context, tier) },
                onFeedback = { msg -> showFeedback(msg) },
                onDismiss = { showDonationDialog = false }
            )
        }

        // Non-intrusive Milestone / Value Realization Celebration Dialog
        if (!showDonationDialog && donationEngagement.activePromptTrigger != DonationPromptTrigger.None) {
            MilestoneCelebrationDialog(
                trigger = donationEngagement.activePromptTrigger,
                onSupportNow = {
                    viewModel.dismissMilestonePrompt()
                    showDonationDialog = true
                },
                onDismiss = { viewModel.dismissMilestonePrompt() }
            )
        }
    }
}
