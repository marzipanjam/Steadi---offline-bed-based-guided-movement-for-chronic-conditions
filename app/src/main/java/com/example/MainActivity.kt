package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BreathingPacerSheet
import com.example.ui.components.LogOutsideActivitySheet
import com.example.ui.components.PtVisitSheet
import com.example.ui.components.QrRoutineExportSheet
import com.example.ui.components.RoutineImportSheet
import com.example.ui.components.TurtleDotGlyph
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PtExerciseCreatorSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WorkoutPlayerScreen
import com.example.ui.theme.LocalSteadiColors
import com.example.ui.theme.SteadiTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.SteadiViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SteadiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingDeepLink(intent?.data)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            SteadiTheme(
                themeFamily = state.preferences.themeFamily,
                darkMode = state.preferences.darkMode
            ) {
                SteadiAppRoot(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingDeepLink(intent.data)
    }
}

private data class NavItemSpec(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(MainTab.TODAY, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(MainTab.LIBRARY, Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NavItemSpec(MainTab.HISTORY, Icons.Rounded.History, Icons.Outlined.History),
    NavItemSpec(MainTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
private fun SteadiAppRoot(
    state: com.example.viewmodel.SteadiUiState,
    viewModel: SteadiViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val ext = LocalSteadiColors.current
    val context = LocalContext.current
    val piperStatus by viewModel.audioEngine.piperStatus.collectAsStateWithLifecycle()

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val isUndo = msg == "Entry deleted" && state.lastDeletedSession != null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (isUndo) "UNDO" else null,
            duration = if (isUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && isUndo) {
            viewModel.undoDeleteSession()
        }
        viewModel.clearSnackbar()
    }

    // Active Workout Player renders full-screen above tabs
    if (state.player.isActive) {
        WorkoutPlayerScreen(
            player = state.player,
            availableTags = state.symptomTags,
            ttsEnabled = state.preferences.ttsEnabled,
            ttsVolume = state.preferences.ttsVolume,
            reducedMotion = state.preferences.reducedMotion,
            piperStatus = piperStatus,
            onTogglePlayPause = viewModel::togglePlayPause,
            onAdjustTime = viewModel::adjustCurrentTime,
            onNext = viewModel::skipToNextStep,
            onPrev = viewModel::skipToPrevStep,
            onToggleTts = { viewModel.setTtsEnabled(!state.preferences.ttsEnabled) },
            onTtsVolumeChange = viewModel::setTtsVolume,
            onSpeakFlareMod = { text -> viewModel.audioEngine.speak(text, flush = true, ignoreTtsDisabled = true) },
            onRetryVoice = { text -> viewModel.retryPiperVoice(text) },
            onToggleEyesClosed = viewModel::toggleEyesClosedMode,
            onToggleDarkroom = viewModel::toggleDarkroomOverride,
            onEmergencyStop = viewModel::triggerEmergencyStop,
            onSubmitEmergencyStop = viewModel::submitEmergencyStopLog,
            onSubmitComplete = viewModel::submitCompletedSession,
            onSendToSomatrix = { session -> viewModel.emitSomatrixSnapshot(context, session) },
            onDiscard = viewModel::dismissPlayerWithoutSaving
        )
        return
    }

    if (state.activeTab != MainTab.TODAY) {
        BackHandler { viewModel.selectTab(MainTab.TODAY) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Box {
                        HorizontalDivider(color = ext.hairline, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.tab.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        TurtleDotGlyph(
                            modifier = Modifier.size(30.dp),
                            dotColor = MaterialTheme.colorScheme.primary,
                            accentColor = ext.emergencyRed
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.tab.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                    VerticalDivider(color = ext.hairline, thickness = 1.dp, modifier = Modifier.width(1.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.activeTab) {
                        MainTab.TODAY -> TodayScreen(
                            state = state,
                            onSelectBattery = viewModel::setBatteryLevel,
                            onSelectDuration = viewModel::setTargetMinutes,
                            onSelectEnergyGear = viewModel::setEnergyGearOverride,
                            onSelectMovementPosture = viewModel::selectMovementPosture,
                            onCycleZone = viewModel::cycleZoneState,
                            onToggleSafety = viewModel::toggleSafetyFilter,
                            onTogglePinPt = viewModel::setPinPtRoutinesOnHome,
                            onStartGenerated = viewModel::startGeneratedRoutine,
                            onStartMicroReset = viewModel::startMicroReset,
                            onLaunchRoutine = viewModel::launchRoutine,
                            onOpenBreather = viewModel::openBreather,
                            onLogRestDay = { viewModel.logRestDay() },
                            onOpenOutsideActivity = viewModel::openOutsideActivitySheet,
                            onOpenPtVisit = viewModel::openPtVisitSheet,
                            contentPadding = innerPadding
                        )
                        MainTab.LIBRARY -> LibraryScreen(
                            state = state,
                            onLaunchRoutine = viewModel::launchRoutine,
                            onPreviewNarration = { text -> viewModel.audioEngine.speak(text) },
                            onToggleRoutineFavorite = viewModel::toggleRoutineFavorite,
                            onPinRoutine = viewModel::pinBedsideRoutine,
                            onShareRoutineQr = viewModel::openRoutineQrExport,
                            onOpenImportSheet = viewModel::openImportSheet,
                            onDeleteRoutine = viewModel::deleteRoutine,
                            onDeleteExercise = viewModel::deleteExercise,
                            onSavePtExercise = { title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, mig, sec, prop, flare, cue ->
                                viewModel.savePtExercise(
                                    title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, sec, prop, flare, cue,
                                    isMigraineSafe = mig
                                )
                            },
                            onSaveCustomRoutine = viewModel::saveCustomRoutine,
                            contentPadding = innerPadding
                        )
                        MainTab.HISTORY -> HistoryScreen(
                            state = state,
                            onToggleFavorite = viewModel::toggleSessionFavorite,
                            onDelete = viewModel::deleteSession,
                            onRepeat = viewModel::repeatSession,
                            onOpenOutsideActivity = viewModel::openOutsideActivitySheet,
                            onOpenPtVisit = viewModel::openPtVisitSheet,
                            onAddExerciseFromVisit = viewModel::openAddExerciseForVisit,
                            onDeletePtVisit = viewModel::deletePtVisit,
                            contentPadding = innerPadding
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSelectTheme = viewModel::setThemeFamily,
                            onSelectDarkMode = viewModel::setDarkMode,
                            onTtsEnabled = viewModel::setTtsEnabled,
                            onSelectPiperVoice = viewModel::setPiperVoice,
                            piperStatus = piperStatus,
                            onTtsRate = viewModel::setTtsRate,
                            onTtsVolume = viewModel::setTtsVolume,
                            onPreviewVoice = { rate -> viewModel.audioEngine.previewVoice(rate) },
                            onRetryVoice = { viewModel.retryPiperVoice() },
                            onChimesEnabled = viewModel::setChimesEnabled,
                            onNoiseMode = viewModel::setNoiseMode,
                            onNoiseVolume = viewModel::setNoiseVolume,
                            onEyesClosedAutoDim = viewModel::setEyesClosedAutoDim,
                            onDarkroomRedFilter = viewModel::setDarkroomRedFilter,
                            onReducedMotion = viewModel::setReducedMotion,
                            onHapticsEnabled = viewModel::setHapticsEnabled,
                            onHideStairCounter = viewModel::setHideStairCounter,
                            onToggleHiddenBodyZone = viewModel::toggleHiddenBodyZone,
                            onDefaultSafety = viewModel::setDefaultSafety,
                            onPinPtRoutinesOnHome = viewModel::setPinPtRoutinesOnHome,
                            onAutoApplyRecoveryStepBack = viewModel::setAutoApplyRecoveryStepBack,
                            onSomatrixAutoPrompt = viewModel::setSomatrixAutoPrompt,
                            onExportFullBackup = { viewModel.exportFullBackup(context) },
                            onRestoreFullBackupJson = viewModel::restoreFullBackupJson,
                            onOpenImportSheet = viewModel::openImportSheet,
                            onSendLatestToSomatrix = { viewModel.emitLatestSessionToSomatrix(context) },
                            onApplyLicenseKey = viewModel::applyLicenseKey,
                            onSetSimulatedTier = viewModel::setSimulatedTierOverride,
                            onNudgeChange = viewModel::setNudgeSchedule,
                            onAddCustomTag = viewModel::addCustomTag,
                            onAddCustomSport = viewModel::addCustomSport,
                            onDeleteTag = viewModel::deleteTag,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }

        if (state.breather.isOpen) {
            BreathingPacerSheet(
                state = state.breather,
                reducedMotion = state.preferences.reducedMotion,
                onSelectCadence = viewModel::setBreathCadence,
                onToggleRunning = viewModel::toggleBreatherRunning,
                onDismiss = { viewModel.closeBreather(logIfMeaningful = true) }
            )
        }

        if (state.isOutsideActivitySheetOpen) {
            LogOutsideActivitySheet(
                defaultBattery = state.checkIn.batteryLevel,
                sportTags = state.sportTags,
                symptomTags = state.symptomTags,
                onAddCustomSport = viewModel::addCustomSport,
                onSave = viewModel::logExternalActivity,
                onDismiss = viewModel::closeOutsideActivitySheet
            )
        }

        if (state.isPtVisitSheetOpen) {
            PtVisitSheet(
                defaultBattery = state.checkIn.batteryLevel,
                onSaveVisit = viewModel::savePtVisit,
                onAddExerciseFromVisit = viewModel::openAddExerciseForVisit,
                onDismiss = viewModel::closePtVisitSheet
            )
        }

        state.ptExercisePromptVisit?.let { visit ->
            PtExerciseCreatorSheet(
                preselectedZones = visit.workedOnZones,
                sourceVisitLabel = visit.workedOnSummary.ifBlank { visit.providerName.ifBlank { "PT Session" } },
                onSave = { title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, mig, sec, prop, flare, cue ->
                    viewModel.savePtExercise(
                        title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, sec, prop, flare, cue,
                        isMigraineSafe = mig,
                        sourcePtVisitId = visit.id
                    )
                },
                onDismiss = viewModel::closePtExercisePrompt
            )
        }

        state.qrExportState?.let { qr ->
            QrRoutineExportSheet(
                routine = qr.routine,
                qrBitmap = qr.qrBitmap,
                deepLink = qr.deepLink,
                moveCount = qr.payload.moves.size,
                entitlement = state.entitlement,
                onShareJsonFile = { viewModel.shareRoutineJsonFile(context, qr.payload) },
                onCopyMessage = viewModel::showMessage,
                onDismiss = viewModel::closeRoutineQrExport
            )
        }

        if (state.isImportSheetOpen) {
            RoutineImportSheet(
                preview = state.importPreview,
                onDecodeRaw = viewModel::decodeImportRaw,
                onDecodeQrUri = { uri -> viewModel.decodeImportQrImage(context, uri) },
                onConfirmImport = viewModel::confirmImportRoutine,
                onClearPreview = viewModel::clearImportPreview,
                onDismiss = viewModel::closeImportSheet
            )
        }
    }
}
