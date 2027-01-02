package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticTickController
import com.example.audio.OfflineAudioEngine
import com.example.audio.PiperVoice
import com.example.data.BodyZone
import com.example.data.BreathCadence
import com.example.data.CustomTagEntity
import com.example.data.Difficulty
import com.example.data.ExerciseEntity
import com.example.data.Modality
import com.example.data.MovementPosture
import com.example.data.NoiseMode
import com.example.data.PreferencesRepository
import com.example.data.PtVisitEntity
import com.example.data.RoutineEntity
import com.example.data.RoutineStep
import com.example.data.SafetyFilters
import com.example.data.SessionStatus
import com.example.data.SteadiDatabase
import com.example.data.SteadiPreferences
import com.example.data.SteadiRepository
import com.example.data.SteadiNudgeReceiver
import com.example.data.WorkoutSessionEntity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.ExportHelper
import com.example.data.RoutineOrigin
import com.example.data.ZoneSelectionState
import com.example.entitlement.EntitlementSnapshot
import com.example.entitlement.LicenseVerificationResult
import com.example.entitlement.SteadiEntitlementRegistry
import com.example.pacing.EnergyScalingEngine
import com.example.pacing.RecoveryGuardEngine
import com.example.pacing.RecoveryGuardState
import com.example.portability.FullBackupBundle
import com.example.portability.PortableRoutinePayload
import com.example.portability.SomatrixBridgeEmitter
import com.example.portability.SteadiPortabilityEngine
import com.example.ui.theme.SteadiDarkMode
import com.example.ui.theme.SteadiThemeFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    TODAY("Today"),
    LIBRARY("Library"),
    HISTORY("History"),
    SETTINGS("Settings")
}

data class ActiveStep(
    val exercise: ExerciseEntity,
    val totalSeconds: Int
)

enum class WorkoutPhase {
    IDLE,
    RUNNING,
    PAUSED,
    EMERGENCY_STOP_SHEET,
    COMPLETION_SHEET
}

data class WorkoutPlayerState(
    val routineName: String = "",
    val routineId: Long? = null,
    val isMicroReset: Boolean = false,
    val batteryBefore: Int = 3,
    val focusedZonesCsv: String = "",
    val propSummary: String = "",
    val steps: List<ActiveStep> = emptyList(),
    val currentStepIndex: Int = 0,
    val remainingSec: Int = 0,
    val totalElapsedSec: Int = 0,
    val phase: WorkoutPhase = WorkoutPhase.IDLE,
    val currentCaption: String = "",
    val eyesClosedMode: Boolean = false,
    val darkroomOverride: Boolean = false,
    val showBreathOverlay: Boolean = false,
    val switchedSideForCurrent: Boolean = false,
    val prescriberHeader: String = "",
    val flareGuidanceNote: String = "",
    val recoveryStepBackApplied: Boolean = false,
    val energyGearLabel: String = "",
    val lastSavedSession: WorkoutSessionEntity? = null
) {
    val isActive: Boolean
        get() = phase != WorkoutPhase.IDLE

    val currentStep: ActiveStep?
        get() = steps.getOrNull(currentStepIndex)

    val totalRoutineSeconds: Int
        get() = steps.sumOf { it.totalSeconds }.coerceAtLeast(1)

    val overallProgress: Float
        get() {
            if (steps.isEmpty()) return 0f
            val completedBefore = steps.take(currentStepIndex).sumOf { it.totalSeconds }
            val currentElapsed = (currentStep?.totalSeconds ?: 0) - remainingSec
            return ((completedBefore + currentElapsed).toFloat() / totalRoutineSeconds).coerceIn(0f, 1f)
        }
}

enum class BreathPhaseLabel(val label: String) {
    READY("Ready"),
    INHALE("Inhale"),
    HOLD_IN("Hold"),
    EXHALE("Exhale"),
    HOLD_OUT("Rest")
}

data class BreathPacerState(
    val isOpen: Boolean = false,
    val isRunning: Boolean = false,
    val cadence: BreathCadence = BreathCadence.GENTLE_4_6,
    val phaseLabel: BreathPhaseLabel = BreathPhaseLabel.READY,
    val secondsLeftInPhase: Int = 0,
    val totalPhaseSeconds: Int = 4,
    val completedCycles: Int = 0,
    val totalElapsedSec: Int = 0
)

data class TodayCheckInState(
    val batteryLevel: Int = 3,
    val targetMinutes: Int = 5,
    val zoneStates: Map<BodyZone, ZoneSelectionState> = emptyMap(),
    val safetyFilters: SafetyFilters = SafetyFilters(),
    val movementPosture: MovementPosture = MovementPosture.BED_SUPINE
) {
    val isGeneralStretch: Boolean
        get() = zoneStates.values.none { it == ZoneSelectionState.FOCUS }
}

data class FlareTagInsight(
    val tag: String,
    val count: Int,
    val averageBattery: Float,
    val mostStoppedExercise: String?
)

data class SteadiUiState(
    val isSeeded: Boolean = false,
    val activeTab: MainTab = MainTab.TODAY,
    val preferences: SteadiPreferences = SteadiPreferences(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val tags: List<CustomTagEntity> = emptyList(),
    val ptVisits: List<PtVisitEntity> = emptyList(),
    val checkIn: TodayCheckInState = TodayCheckInState(),
    val player: WorkoutPlayerState = WorkoutPlayerState(),
    val breather: BreathPacerState = BreathPacerState(),
    val snackbarMessage: String? = null,
    val lastDeletedSession: WorkoutSessionEntity? = null,
    val isOutsideActivitySheetOpen: Boolean = false,
    val isPtVisitSheetOpen: Boolean = false,
    val ptExercisePromptVisit: PtVisitEntity? = null,
    val entitlement: EntitlementSnapshot = SteadiEntitlementRegistry.resolve(""),
    val recoveryGuard: RecoveryGuardState = RecoveryGuardState(),
    val energyGearOverride: EnergyScalingEngine.EnergyGear? = null,
    val qrExportState: QrExportState? = null,
    val isImportSheetOpen: Boolean = false,
    val importPreview: PortableRoutinePayload? = null
) {
    val activeEnergyGear: EnergyScalingEngine.EnergyGear
        get() = energyGearOverride ?: EnergyScalingEngine.EnergyGear.fromBattery(checkIn.batteryLevel)

    val ptPinnedRoutines: List<RoutineEntity>
        get() = if (!preferences.pinPtRoutinesOnHome) emptyList()
        else routines.filter { it.originEnum == RoutineOrigin.PT_PRESCRIBED }

    val sportTags: List<CustomTagEntity>
        get() = tags.filter { it.category == "Sport" }

    val symptomTags: List<CustomTagEntity>
        get() = tags.filter { it.category != "Sport" }

    val pinnedRoutine: RoutineEntity?
        get() = routines.firstOrNull { it.id == preferences.pinnedRoutineId }
            ?: routines.firstOrNull { it.isMicroReset }
            ?: routines.firstOrNull()

    val microResetRoutine: RoutineEntity?
        get() = routines.firstOrNull { it.isMicroReset }

    val averageEnergyDelta: Float?
        get() {
            val deltas = sessions.mapNotNull { it.batteryDelta }
            if (deltas.isEmpty()) return null
            return deltas.average().toFloat()
        }

    val flareTagInsights: List<FlareTagInsight>
        get() {
            val stopped = sessions.filter { it.tags.isNotEmpty() }
            val byTag = mutableMapOf<String, MutableList<WorkoutSessionEntity>>()
            stopped.forEach { s ->
                s.tags.forEach { t -> byTag.getOrPut(t) { mutableListOf() }.add(s) }
            }
            return byTag.entries.map { (tag, list) ->
                val avgBat = list.map { it.batteryBefore }.average().toFloat()
                val topEx = list.mapNotNull { it.stoppedExerciseTitle }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }?.key
                FlareTagInsight(tag, list.size, avgBat, topEx)
            }.sortedByDescending { it.count }
        }
}

class SteadiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SteadiDatabase.getInstance(application)
    private val repository = SteadiRepository(db)
    private val prefsRepo = PreferencesRepository(application)
    val audioEngine = OfflineAudioEngine(application)
    private val haptics = HapticTickController(application)

    private val _isSeeded = MutableStateFlow(false)
    private val _activeTab = MutableStateFlow(MainTab.TODAY)
    private val _checkIn = MutableStateFlow(TodayCheckInState())
    private val _player = MutableStateFlow(WorkoutPlayerState())
    private val _breather = MutableStateFlow(BreathPacerState())
    private val _snackbar = MutableStateFlow<String?>(null)
    private val _outsideSheetOpen = MutableStateFlow(false)
    private val _ptVisitSheetOpen = MutableStateFlow(false)
    private val _ptExercisePromptVisit = MutableStateFlow<PtVisitEntity?>(null)
    private val _energyGearOverride = MutableStateFlow<EnergyScalingEngine.EnergyGear?>(null)
    private val _qrExportState = MutableStateFlow<QrExportState?>(null)
    private val _isImportSheetOpen = MutableStateFlow(false)
    private val _importPreview = MutableStateFlow<PortableRoutinePayload?>(null)
    private var lastDeletedSession: WorkoutSessionEntity? = null

    private var timerJob: Job? = null
    private var breatherJob: Job? = null
    private var safetyDefaultsApplied = false

    private val localData = combine(
        repository.exercises,
        repository.routines,
        repository.sessions,
        repository.tags,
        prefsRepo.preferences
    ) { exercises, routines, sessions, tags, prefs ->
        // Keep audio/haptics synced dynamically
        audioEngine.ttsEnabled = prefs.ttsEnabled
        audioEngine.piperVoice = PiperVoice.fromId(prefs.piperVoiceId)
        audioEngine.ttsRate = prefs.ttsRate
        audioEngine.ttsVolume = prefs.ttsVolume
        audioEngine.chimesEnabled = prefs.chimesEnabled
        haptics.enabled = prefs.hapticsEnabled

        if (!safetyDefaultsApplied) {
            safetyDefaultsApplied = true
            _checkIn.update {
                it.copy(
                    safetyFilters = prefs.defaultSafetyFilters,
                    movementPosture = prefs.movementPosture
                )
            }
        }

        LocalBundle(exercises, routines, sessions, tags, prefs)
    }

    private data class LocalBundle(
        val exercises: List<ExerciseEntity>,
        val routines: List<RoutineEntity>,
        val sessions: List<WorkoutSessionEntity>,
        val tags: List<CustomTagEntity>,
        val prefs: SteadiPreferences
    )

    private val uiSlice = combine(
        _isSeeded,
        _activeTab,
        _checkIn,
        _player,
        _breather
    ) { seeded, tab, checkIn, player, breather ->
        UiSlice(seeded, tab, checkIn, player, breather)
    }

    private data class UiSlice(
        val seeded: Boolean,
        val tab: MainTab,
        val checkIn: TodayCheckInState,
        val player: WorkoutPlayerState,
        val breather: BreathPacerState
    )

    private val modalSlice = combine(
        _outsideSheetOpen,
        _ptVisitSheetOpen,
        _ptExercisePromptVisit,
        repository.ptVisits,
        _snackbar
    ) { outsideOpen, ptOpen, ptPrompt, ptVisits, snack ->
        ModalSlice(outsideOpen, ptOpen, ptPrompt, ptVisits, snack)
    }

    private data class ModalSlice(
        val outsideOpen: Boolean,
        val ptOpen: Boolean,
        val ptPrompt: PtVisitEntity?,
        val ptVisits: List<PtVisitEntity>,
        val snack: String?
    )

    private val portabilitySlice = combine(
        _energyGearOverride,
        _qrExportState,
        _isImportSheetOpen,
        _importPreview
    ) { gear, qr, importOpen, preview ->
        PortabilitySlice(gear, qr, importOpen, preview)
    }

    private data class PortabilitySlice(
        val energyGearOverride: EnergyScalingEngine.EnergyGear?,
        val qrExportState: QrExportState?,
        val isImportSheetOpen: Boolean,
        val importPreview: PortableRoutinePayload?
    )

    val uiState: StateFlow<SteadiUiState> = combine(
        localData,
        uiSlice,
        modalSlice,
        portabilitySlice
    ) { local, ui, modal, port ->
        val entitlement = SteadiEntitlementRegistry.resolve(
            storedLicenseKey = local.prefs.storedLicenseKey,
            simulatedTierName = local.prefs.simulatedTierOverride
        )
        val recoveryGuard = RecoveryGuardEngine.evaluate(local.sessions)
        SteadiUiState(
            isSeeded = ui.seeded,
            activeTab = ui.tab,
            preferences = local.prefs,
            exercises = local.exercises,
            routines = local.routines,
            sessions = local.sessions,
            tags = local.tags,
            ptVisits = modal.ptVisits,
            checkIn = ui.checkIn,
            player = ui.player,
            breather = ui.breather,
            snackbarMessage = modal.snack,
            lastDeletedSession = lastDeletedSession,
            isOutsideActivitySheetOpen = modal.outsideOpen,
            isPtVisitSheetOpen = modal.ptOpen,
            ptExercisePromptVisit = modal.ptPrompt,
            entitlement = entitlement,
            recoveryGuard = recoveryGuard,
            energyGearOverride = port.energyGearOverride,
            qrExportState = port.qrExportState,
            isImportSheetOpen = port.isImportSheetOpen,
            importPreview = port.importPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SteadiUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isSeeded.value = true
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun clearSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    // ==================== TODAY CHECK-IN ====================

    fun setBatteryLevel(level: Int) {
        haptics.softDotTick()
        _checkIn.update { it.copy(batteryLevel = level.coerceIn(1, 5)) }
    }

    fun setTargetMinutes(minutes: Int) {
        haptics.softDotTick()
        _checkIn.update { it.copy(targetMinutes = minutes) }
    }

    fun cycleZoneState(zone: BodyZone) {
        haptics.softDotTick()
        if (zone == BodyZone.GENERAL) {
            _checkIn.update { it.copy(zoneStates = emptyMap()) }
            return
        }
        _checkIn.update { current ->
            val map = current.zoneStates.toMutableMap()
            val next = when (map[zone] ?: ZoneSelectionState.NEUTRAL) {
                ZoneSelectionState.NEUTRAL -> ZoneSelectionState.AVOID
                ZoneSelectionState.AVOID -> ZoneSelectionState.FOCUS
                ZoneSelectionState.FOCUS -> ZoneSelectionState.NEUTRAL
            }
            if (next == ZoneSelectionState.NEUTRAL) map.remove(zone) else map[zone] = next
            current.copy(zoneStates = map)
        }
    }

    fun toggleSafetyFilter(update: (SafetyFilters) -> SafetyFilters) {
        haptics.softDotTick()
        _checkIn.update { it.copy(safetyFilters = update(it.safetyFilters)) }
    }

    fun selectMovementPosture(posture: MovementPosture) {
        haptics.softDotTick()
        _checkIn.update { it.copy(movementPosture = posture) }
        viewModelScope.launch {
            prefsRepo.setMovementPosture(posture)
        }
    }

    fun logRestDay(note: String = "") {
        viewModelScope.launch {
            haptics.phaseShiftTick()
            repository.saveSession(
                WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = "Rest Day Honored",
                    status = SessionStatus.REST_DAY.name,
                    batteryBefore = _checkIn.value.batteryLevel,
                    batteryAfter = _checkIn.value.batteryLevel,
                    durationSec = 0,
                    note = note.trim()
                )
            )
            _snackbar.value = "Rest day logged. Your consistency dot is glowing."
        }
    }

    // ==================== OUTSIDE ACTIVITY REPORTING ====================

    fun openOutsideActivitySheet() {
        _outsideSheetOpen.value = true
    }

    fun closeOutsideActivitySheet() {
        _outsideSheetOpen.value = false
    }

    fun addCustomSport(label: String) {
        val cleaned = label.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            repository.addCustomTag(cleaned, category = "Sport")
            _snackbar.value = "Added \"$cleaned\" to your sports."
        }
    }

    fun logExternalActivity(
        activityName: String,
        durationMinutes: Int,
        stairFlights: Int?,
        batteryBefore: Int,
        batteryAfter: Int,
        tags: List<String>,
        note: String
    ) {
        val cleanName = activityName.trim().ifBlank { "Outside Activity" }
        val isStairs = cleanName.contains("stair", ignoreCase = true)
        val flights = if (isStairs) stairFlights?.coerceAtLeast(1) else null
        viewModelScope.launch {
            haptics.phaseShiftTick()
            // Ensure custom sport is remembered for future quick taps
            repository.addCustomTag(cleanName, category = "Sport")
            val displayTitle = if (flights != null) {
                "$cleanName ($flights flight${if (flights == 1) "" else "s"} · ≈${flights * 10} steps)"
            } else {
                cleanName
            }
            repository.saveSession(
                WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = displayTitle,
                    status = SessionStatus.EXTERNAL_ACTIVITY.name,
                    batteryBefore = batteryBefore.coerceIn(1, 5),
                    batteryAfter = batteryAfter.coerceIn(1, 5),
                    durationSec = durationMinutes.coerceIn(1, 480) * 60,
                    externalCategory = cleanName,
                    stairFlights = flights,
                    tagsCsv = tags.distinct().joinToString(","),
                    note = note.trim()
                )
            )
            _outsideSheetOpen.value = false
            _snackbar.value = "Logged \"$cleanName\" to History."
        }
    }

    // ==================== PHYSICAL THERAPY VISIT TRACKING ====================

    fun openPtVisitSheet() {
        _ptVisitSheetOpen.value = true
    }

    fun closePtVisitSheet() {
        _ptVisitSheetOpen.value = false
    }

    fun openAddExerciseForVisit(visit: PtVisitEntity) {
        _ptVisitSheetOpen.value = false
        _ptExercisePromptVisit.value = visit
    }

    fun closePtExercisePrompt() {
        _ptExercisePromptVisit.value = null
    }

    fun savePtVisit(
        providerName: String,
        workedOnSummary: String,
        zones: List<BodyZone>,
        notes: String,
        batteryBefore: Int,
        batteryAfter: Int,
        onSaved: (PtVisitEntity) -> Unit
    ) {
        viewModelScope.launch {
            haptics.phaseShiftTick()
            val draft = PtVisitEntity(
                timestampMs = System.currentTimeMillis(),
                providerName = providerName.trim(),
                workedOnSummary = workedOnSummary.trim().ifBlank { zones.joinToString(", ") { it.label } },
                workedOnZonesCsv = zones.joinToString(",") { it.id },
                notes = notes.trim(),
                batteryBefore = batteryBefore.coerceIn(1, 5),
                batteryAfter = batteryAfter.coerceIn(1, 5)
            )
            val id = repository.savePtVisit(draft)
            val persisted = draft.copy(id = id)
            _snackbar.value = "PT visit saved."
            onSaved(persisted)
        }
    }

    fun deletePtVisit(visit: PtVisitEntity) {
        viewModelScope.launch {
            repository.deletePtVisit(visit)
            _snackbar.value = "PT visit removed."
        }
    }

    // ==================== WORKOUT LAUNCH & PLAYER ====================

    fun startGeneratedRoutine() {
        val state = uiState.value
        val (routine, _) = repository.generateTailoredRoutine(
            allExercises = state.exercises,
            batteryLevel = state.checkIn.batteryLevel,
            zoneStates = state.checkIn.zoneStates,
            safetyFilters = state.checkIn.safetyFilters,
            targetMinutes = state.checkIn.targetMinutes,
            movementPosture = state.checkIn.movementPosture
        )
        launchRoutine(routine)
    }

    fun startMicroReset() {
        val state = uiState.value
        val micro = state.microResetRoutine ?: return
        launchRoutine(micro)
    }

    fun launchRoutine(routine: RoutineEntity) {
        val state = uiState.value
        val exMap = state.exercises.associateBy { it.id }
        val gear = state.activeEnergyGear
        val applyRecovery = state.recoveryGuard.isActive && state.preferences.autoApplyRecoveryStepBack
        val recoveryMult = if (applyRecovery) RecoveryGuardEngine.STEP_BACK_MULTIPLIER else 1.0f

        val activeSteps = routine.decodeSteps().mapNotNull { step ->
            exMap[step.exerciseId]?.let { ex ->
                if (routine.isMicroReset) {
                    ActiveStep(ex, step.durationSec)
                } else {
                    val scaled = EnergyScalingEngine.scaleStep(
                        exercise = ex,
                        baseDurationSec = step.durationSec,
                        gear = gear,
                        recoveryMultiplier = recoveryMult
                    )
                    ActiveStep(
                        exercise = if (scaled.usedMicroSwap) ex.copy(title = "${scaled.displayTitle} (micro)") else ex,
                        totalSeconds = scaled.durationSec
                    )
                }
            }
        }
        if (activeSteps.isEmpty()) {
            _snackbar.value = "This routine has no exercises yet."
            return
        }

        val focusedCsv = state.checkIn.zoneStates
            .filterValues { it == ZoneSelectionState.FOCUS }
            .keys.joinToString(",") { it.label }

        val first = activeSteps.first()
        _player.value = WorkoutPlayerState(
            routineName = routine.name,
            routineId = routine.id.takeIf { it > 0L },
            isMicroReset = routine.isMicroReset,
            batteryBefore = state.checkIn.batteryLevel,
            focusedZonesCsv = focusedCsv,
            propSummary = routine.propSummary,
            steps = activeSteps,
            currentStepIndex = 0,
            remainingSec = first.totalSeconds,
            totalElapsedSec = 0,
            phase = WorkoutPhase.RUNNING,
            currentCaption = "${first.exercise.prepCue} ${first.exercise.coachingCue}",
            eyesClosedMode = state.preferences.eyesClosedAutoDim,
            darkroomOverride = state.preferences.darkroomRedFilter,
            prescriberHeader = routine.prescriberHeader,
            flareGuidanceNote = routine.flareGuidanceNote,
            recoveryStepBackApplied = applyRecovery && !routine.isMicroReset,
            energyGearLabel = if (routine.isMicroReset) "60s Reset" else gear.label
        )

        audioEngine.updateNoiseBed(
            mode = state.preferences.noiseMode,
            volume = state.preferences.noiseVolume,
            isSessionActive = true
        )
        audioEngine.playStartChime()
        haptics.phaseShiftTick()
        audioEngine.speak(audioEngine.startCue(first.exercise))
        startTimerLoop()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val p = _player.value
                if (p.phase != WorkoutPhase.RUNNING) break
                val step = p.currentStep ?: break

                val nextRemaining = p.remainingSec - 1
                val nextElapsed = p.totalElapsedSec + 1

                if (nextRemaining <= 0) {
                    advanceOrComplete()
                    continue
                }

                // Dynamic narration beats + F3 Bilateral side swap cueing
                val halfPoint = step.totalSeconds / 2
                var caption = p.currentCaption
                var switched = p.switchedSideForCurrent

                when {
                    nextRemaining == step.totalSeconds - 10 && step.totalSeconds >= 28 -> {
                        caption = step.exercise.coachingCue
                        audioEngine.speak(caption)
                    }
                    nextRemaining == halfPoint && step.exercise.isBilateral && !switched -> {
                        switched = true
                        caption = "Take a soft breath, then slowly switch to the other side."
                        audioEngine.playSwitchSideChime()
                        haptics.phaseShiftTick()
                        audioEngine.speak(caption)
                    }
                    nextRemaining == halfPoint && !step.exercise.isBilateral -> {
                        caption = step.exercise.midCue
                        audioEngine.speak(caption)
                    }
                    nextRemaining == (step.totalSeconds / 4) && step.totalSeconds >= 40 -> {
                        caption = step.exercise.breathCue
                        audioEngine.speak(caption)
                    }
                    nextRemaining == 6 -> {
                        caption = step.exercise.exitCue
                        audioEngine.speak(caption)
                    }
                    nextRemaining in 1..3 -> {
                        audioEngine.playCountdownTick()
                        haptics.softDotTick()
                    }
                }

                _player.update {
                    it.copy(
                        remainingSec = nextRemaining,
                        totalElapsedSec = nextElapsed,
                        currentCaption = caption,
                        switchedSideForCurrent = switched
                    )
                }
            }
        }
    }

    private fun advanceOrComplete() {
        val p = _player.value
        val nextIndex = p.currentStepIndex + 1
        if (nextIndex >= p.steps.size) {
            timerJob?.cancel()
            audioEngine.stopNoiseBed()
            audioEngine.playCompleteChime()
            haptics.phaseShiftTick()
            audioEngine.speak("Session complete. Small steady steps add up.")
            _player.update { it.copy(remainingSec = 0, phase = WorkoutPhase.COMPLETION_SHEET) }
        } else {
            val nextStep = p.steps[nextIndex]
            audioEngine.playStartChime()
            haptics.phaseShiftTick()
            val caption = "${nextStep.exercise.prepCue} ${nextStep.exercise.coachingCue}"
            audioEngine.speak("Next: ${nextStep.exercise.title}. ${nextStep.exercise.prepCue}")
            _player.update {
                it.copy(
                    currentStepIndex = nextIndex,
                    remainingSec = nextStep.totalSeconds,
                    currentCaption = caption,
                    switchedSideForCurrent = false
                )
            }
        }
    }

    fun togglePlayPause() {
        val p = _player.value
        if (p.phase == WorkoutPhase.RUNNING) {
            timerJob?.cancel()
            audioEngine.stopSpeech()
            audioEngine.stopNoiseBed()
            _player.update { it.copy(phase = WorkoutPhase.PAUSED) }
        } else if (p.phase == WorkoutPhase.PAUSED) {
            val prefs = uiState.value.preferences
            audioEngine.updateNoiseBed(prefs.noiseMode, prefs.noiseVolume, true)
            _player.update { it.copy(phase = WorkoutPhase.RUNNING) }
            startTimerLoop()
        }
    }

    fun adjustCurrentTime(deltaSec: Int) {
        haptics.softDotTick()
        _player.update {
            it.copy(remainingSec = (it.remainingSec + deltaSec).coerceIn(5, 300))
        }
    }

    fun skipToNextStep() {
        haptics.softDotTick()
        advanceOrComplete()
    }

    fun skipToPrevStep() {
        val p = _player.value
        if (p.currentStepIndex <= 0) {
            _player.update { it.copy(remainingSec = it.currentStep?.totalSeconds ?: 30) }
            return
        }
        val prevIndex = p.currentStepIndex - 1
        val prevStep = p.steps[prevIndex]
        audioEngine.speak("Returning to ${prevStep.exercise.title}.")
        _player.update {
            it.copy(
                currentStepIndex = prevIndex,
                remainingSec = prevStep.totalSeconds,
                currentCaption = prevStep.exercise.prepCue,
                switchedSideForCurrent = false
            )
        }
    }

    fun toggleEyesClosedMode() {
        haptics.softDotTick()
        _player.update { it.copy(eyesClosedMode = !it.eyesClosedMode) }
    }

    fun toggleDarkroomOverride() {
        haptics.softDotTick()
        _player.update { it.copy(darkroomOverride = !it.darkroomOverride) }
    }

    fun triggerEmergencyStop() {
        timerJob?.cancel()
        audioEngine.stopAll()
        audioEngine.playGentleStopChime()
        haptics.stopConfirmTick()
        _player.update {
            it.copy(
                phase = WorkoutPhase.EMERGENCY_STOP_SHEET,
                eyesClosedMode = false
            )
        }
    }

    fun submitEmergencyStopLog(tags: List<String>, batteryAfter: Int?, note: String) {
        val p = _player.value
        val activeEx = p.currentStep?.exercise
        viewModelScope.launch {
            repository.saveSession(
                WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = p.routineName,
                    routineId = p.routineId,
                    status = SessionStatus.EMERGENCY_STOPPED.name,
                    batteryBefore = p.batteryBefore,
                    batteryAfter = batteryAfter,
                    focusedZonesCsv = p.focusedZonesCsv,
                    completedSteps = p.currentStepIndex,
                    totalSteps = p.steps.size,
                    durationSec = p.totalElapsedSec,
                    stoppedExerciseId = activeEx?.id,
                    stoppedExerciseTitle = activeEx?.title,
                    tagsCsv = tags.distinct().joinToString(","),
                    note = note.trim()
                )
            )
            _player.value = WorkoutPlayerState()
            _snackbar.value = "Logged gently. Listening to your body counts."
        }
    }

    fun submitCompletedSession(batteryAfter: Int?, isFavorite: Boolean, note: String) {
        val p = _player.value
        viewModelScope.launch {
            repository.saveSession(
                WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = p.routineName,
                    routineId = p.routineId,
                    status = if (p.isMicroReset) SessionStatus.MICRO_RESET.name else SessionStatus.COMPLETED.name,
                    batteryBefore = p.batteryBefore,
                    batteryAfter = batteryAfter,
                    focusedZonesCsv = p.focusedZonesCsv,
                    completedSteps = p.steps.size,
                    totalSteps = p.steps.size,
                    durationSec = p.totalElapsedSec.coerceAtLeast(p.totalRoutineSeconds),
                    note = note.trim(),
                    isFavorite = isFavorite
                )
            )
            _player.value = WorkoutPlayerState()
            _snackbar.value = "Saved to History. Small, steady progress."
        }
    }

    fun dismissPlayerWithoutSaving() {
        timerJob?.cancel()
        audioEngine.stopAll()
        _player.value = WorkoutPlayerState()
    }

    // ==================== GUIDED BREATHING PACER ====================

    fun openBreather() {
        _breather.update { it.copy(isOpen = true) }
    }

    fun closeBreather(logIfMeaningful: Boolean = true) {
        val b = _breather.value
        breatherJob?.cancel()
        audioEngine.stopNoiseBed()
        if (logIfMeaningful && b.completedCycles >= 1) {
            viewModelScope.launch {
                repository.saveSession(
                    WorkoutSessionEntity(
                        timestampMs = System.currentTimeMillis(),
                        routineName = "${b.cadence.label} Breath Pacer",
                        status = SessionStatus.BREATH_ONLY.name,
                        batteryBefore = _checkIn.value.batteryLevel,
                        durationSec = b.totalElapsedSec,
                        note = "${b.completedCycles} calm breath cycles."
                    )
                )
                _snackbar.value = "Breath session logged."
            }
        }
        _breather.value = BreathPacerState(cadence = b.cadence, isOpen = false)
    }

    fun setBreathCadence(cadence: BreathCadence) {
        haptics.softDotTick()
        breatherJob?.cancel()
        _breather.update {
            it.copy(
                cadence = cadence,
                isRunning = false,
                phaseLabel = BreathPhaseLabel.READY,
                secondsLeftInPhase = 0,
                totalPhaseSeconds = cadence.inhaleSec
            )
        }
    }

    fun toggleBreatherRunning() {
        val current = _breather.value
        if (current.isRunning) {
            breatherJob?.cancel()
            audioEngine.stopNoiseBed()
            _breather.update { it.copy(isRunning = false) }
            return
        }
        val prefs = uiState.value.preferences
        audioEngine.updateNoiseBed(prefs.noiseMode, prefs.noiseVolume, true)
        _breather.update { it.copy(isRunning = true) }
        breatherJob?.cancel()
        breatherJob = viewModelScope.launch {
            while (isActive && _breather.value.isRunning) {
                val c = _breather.value.cadence
                runBreathPhase(BreathPhaseLabel.INHALE, c.inhaleSec, isInhale = true)
                if (c.holdInSec > 0) runBreathPhase(BreathPhaseLabel.HOLD_IN, c.holdInSec, isInhale = null)
                runBreathPhase(BreathPhaseLabel.EXHALE, c.exhaleSec, isInhale = false)
                if (c.holdOutSec > 0) runBreathPhase(BreathPhaseLabel.HOLD_OUT, c.holdOutSec, isInhale = null)
                _breather.update { it.copy(completedCycles = it.completedCycles + 1) }
            }
        }
    }

    private suspend fun runBreathPhase(phase: BreathPhaseLabel, seconds: Int, isInhale: Boolean?) {
        if (!_breather.value.isRunning) return
        if (isInhale != null) {
            audioEngine.playBreathCue(isInhale)
            haptics.phaseShiftTick()
        } else {
            haptics.softDotTick()
        }
        for (sec in seconds downTo 1) {
            if (!_breather.value.isRunning) break
            _breather.update {
                it.copy(
                    phaseLabel = phase,
                    secondsLeftInPhase = sec,
                    totalPhaseSeconds = seconds,
                    totalElapsedSec = it.totalElapsedSec + 1
                )
            }
            delay(1000L)
        }
    }

    // ==================== LIBRARY, PT EXERCISE CREATOR (F1) & ROUTINES ====================

    fun savePtExercise(
        title: String,
        modality: Modality,
        difficulty: Difficulty,
        minEnergy: Int,
        targetZones: List<BodyZone>,
        isSupineOnly: Boolean,
        isNeckSafe: Boolean,
        isWristSafe: Boolean,
        isNoTwist: Boolean,
        isBilateral: Boolean,
        defaultSeconds: Int,
        propTip: String,
        flareMod: String,
        narrationCue: String,
        isMigraineSafe: Boolean = true,
        sourcePtVisitId: Long? = null
    ) {
        viewModelScope.launch {
            val cleanCue = narrationCue.trim().ifBlank { "Move slowly and comfortably within your range." }
            repository.saveExercise(
                ExerciseEntity(
                    title = title.trim(),
                    modality = modality.name,
                    difficulty = difficulty.name,
                    minEnergy = minEnergy.coerceIn(1, 5),
                    targetZonesCsv = targetZones.joinToString(",") { it.id }.ifBlank { "general" },
                    avoidIfZonesCsv = "",
                    isSupineOnly = isSupineOnly,
                    isNeckSafe = isNeckSafe,
                    isWristSafe = isWristSafe,
                    isNoTwist = isNoTwist,
                    isBilateral = isBilateral,
                    defaultSeconds = defaultSeconds.coerceIn(15, 300),
                    propTip = propTip.trim().ifBlank { "No props required" },
                    flareMod = flareMod.trim().ifBlank { "Stop early or reduce range on flare days." },
                    prepCue = "Settle comfortably in bed for ${title.trim()}.",
                    coachingCue = cleanCue,
                    breathCue = "Keep your breath soft and steady.",
                    midCue = "Notice any tension and soften your jaw.",
                    exitCue = "Slowly ease out and pause for a breath.",
                    isUserCreated = true,
                    isMigraineSafe = isMigraineSafe
                )
            )
            if (sourcePtVisitId != null) {
                repository.incrementPtVisitExercises(sourcePtVisitId)
            }
            _ptExercisePromptVisit.value = null
            _snackbar.value = "PT exercise added offline."
        }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.deleteExercise(exercise)
            _snackbar.value = "Removed ${exercise.title}."
        }
    }

    fun saveCustomRoutine(
        name: String,
        description: String,
        targetEnergy: Int,
        steps: List<RoutineStep>
    ) {
        viewModelScope.launch {
            val exMap = uiState.value.exercises.associateBy { it.id }
            val propSummary = steps.mapNotNull { exMap[it.exerciseId]?.propTip }
                .filter { !it.contains("No props", ignoreCase = true) }
                .distinct().take(2).joinToString(" · ")
                .ifBlank { "Optional pillow support" }
            repository.saveRoutine(
                RoutineEntity(
                    name = name.trim(),
                    description = description.trim().ifBlank { "Custom bedside routine" },
                    targetEnergy = targetEnergy.coerceIn(1, 5),
                    stepsEncoded = RoutineEntity.encodeSteps(steps),
                    propSummary = propSummary,
                    isCurated = false
                )
            )
            _snackbar.value = "Saved routine \"$name\"."
        }
    }

    fun toggleRoutineFavorite(routine: RoutineEntity) {
        viewModelScope.launch { repository.toggleRoutineFavorite(routine) }
    }

    fun pinBedsideRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            prefsRepo.setPinnedRoutineId(routine.id)
            _snackbar.value = "Pinned \"${routine.name}\" to Today."
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
            _snackbar.value = "Deleted \"${routine.name}\"."
        }
    }

    // ==================== HISTORY & TAGS ====================

    fun toggleSessionFavorite(session: WorkoutSessionEntity) {
        viewModelScope.launch { repository.toggleSessionFavorite(session) }
    }

    fun deleteSession(session: WorkoutSessionEntity) {
        viewModelScope.launch {
            lastDeletedSession = session
            repository.deleteSession(session)
            _snackbar.value = "Entry deleted"
        }
    }

    fun undoDeleteSession() {
        val toRestore = lastDeletedSession ?: return
        lastDeletedSession = null
        viewModelScope.launch {
            repository.restoreSession(toRestore)
            _snackbar.value = "Entry restored."
        }
    }

    fun addCustomTag(label: String) {
        viewModelScope.launch {
            repository.addCustomTag(label)
            _snackbar.value = "Tag \"$label\" added."
        }
    }

    fun deleteTag(tag: CustomTagEntity) {
        viewModelScope.launch { repository.deleteTag(tag) }
    }

    fun repeatSession(session: WorkoutSessionEntity) {
        val state = uiState.value
        val byId = session.routineId?.let { id -> state.routines.firstOrNull { it.id == id } }
        val byName = state.routines.firstOrNull { it.name.equals(session.routineName, ignoreCase = true) }
        val match = byId ?: byName
        if (match != null) {
            launchRoutine(match)
        } else {
            startGeneratedRoutine()
        }
    }

    // ==================== SETTINGS & PREFERENCES ====================

    fun setThemeFamily(family: SteadiThemeFamily) = viewModelScope.launch { prefsRepo.setThemeFamily(family) }
    fun setDarkMode(mode: SteadiDarkMode) = viewModelScope.launch { prefsRepo.setDarkMode(mode) }
    fun setTtsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setTtsEnabled(enabled) }
    fun setPiperVoice(voice: PiperVoice) = viewModelScope.launch {
        audioEngine.selectPiperVoice(voice)
        prefsRepo.setPiperVoiceId(voice.id)
    }
    fun setTtsRate(rate: Float) = viewModelScope.launch { prefsRepo.setTtsRate(rate) }
    fun setTtsVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        audioEngine.ttsVolume = clamped
        viewModelScope.launch { prefsRepo.setTtsVolume(clamped) }
    }
    fun retryPiperVoice(fallbackText: String? = null) = audioEngine.retryLastOrPreload(fallbackText)
    fun setChimesEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setChimesEnabled(enabled) }
    fun setNoiseMode(mode: NoiseMode) = viewModelScope.launch { prefsRepo.setNoiseMode(mode) }
    fun setNoiseVolume(vol: Float) = viewModelScope.launch { prefsRepo.setNoiseVolume(vol) }
    fun setEyesClosedAutoDim(enabled: Boolean) = viewModelScope.launch { prefsRepo.setEyesClosedAutoDim(enabled) }
    fun setDarkroomRedFilter(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDarkroomRedFilter(enabled) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    fun setHideStairCounter(hidden: Boolean) = viewModelScope.launch { prefsRepo.setHideStairCounter(hidden) }
    fun toggleHiddenBodyZone(zone: BodyZone) = viewModelScope.launch {
        if (zone !in BodyZone.limbZones) return@launch
        val current = uiState.value.preferences.hiddenBodyZones
        val updated = if (zone in current) current - zone else current + zone
        if (zone in updated) {
            _checkIn.update { ci ->
                ci.copy(zoneStates = ci.zoneStates - zone)
            }
        }
        prefsRepo.setHiddenBodyZones(updated)
    }
    fun setDefaultSafety(filters: SafetyFilters) = viewModelScope.launch { prefsRepo.setDefaultSafety(filters) }

    fun setPinPtRoutinesOnHome(pinned: Boolean) = viewModelScope.launch {
        prefsRepo.setPinPtRoutinesOnHome(pinned)
        _snackbar.value = if (pinned) "PT routines pinned to Today." else "PT pinning turned off."
    }

    fun setAutoApplyRecoveryStepBack(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAutoApplyRecoveryStepBack(enabled)
    }

    fun setSomatrixAutoPrompt(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setSomatrixAutoPrompt(enabled)
    }

    fun setEnergyGearOverride(gear: EnergyScalingEngine.EnergyGear?) {
        haptics.softDotTick()
        _energyGearOverride.value = gear
    }

    fun setSimulatedTierOverride(tierName: String?) = viewModelScope.launch {
        prefsRepo.setSimulatedTierOverride(tierName)
        _snackbar.value = if (tierName.isNullOrBlank()) {
            "Developer simulator reset."
        } else {
            "Simulating tier: $tierName"
        }
    }

    fun applyLicenseKey(rawKey: String) = viewModelScope.launch {
        val cleaned = rawKey.trim().uppercase()
        if (cleaned.isBlank()) {
            prefsRepo.setStoredLicenseKey("")
            _snackbar.value = "License key cleared."
            return@launch
        }
        when (val result = SteadiEntitlementRegistry.verifyLicenseKey(cleaned)) {
            is LicenseVerificationResult.Valid -> {
                prefsRepo.setStoredLicenseKey(cleaned)
                _snackbar.value = "Verified ${result.tier.label} key (${result.prefix})."
            }
            is LicenseVerificationResult.Invalid -> {
                prefsRepo.setStoredLicenseKey(cleaned)
                _snackbar.value = result.reason
            }
        }
    }

    // ==================== PORTABILITY, QR, DEEP LINKS & SOMATRIX BRIDGE ====================

    fun handleIncomingDeepLink(uri: Uri?) {
        if (uri == null || uri.scheme != "steadipace") return
        when (uri.host) {
            "launch" -> {
                val parsed = SomatrixBridgeEmitter.parseLaunchUri(uri) ?: return
                parsed.energyLevel?.let { lvl -> _checkIn.update { it.copy(batteryLevel = lvl) } }
                parsed.safetyFilters?.let { sf -> _checkIn.update { it.copy(safetyFilters = sf) } }
                _activeTab.value = MainTab.TODAY
                _snackbar.value = "Filtered safely from (Your) Somatrix link."
            }
            "import" -> {
                val decoded = SteadiPortabilityEngine.decodeFromDeepLinkOrJson(uri.toString())
                if (decoded != null) {
                    _importPreview.value = decoded
                    _isImportSheetOpen.value = true
                } else {
                    _snackbar.value = "Could not decode routine link."
                }
            }
        }
    }

    fun openRoutineQrExport(routine: RoutineEntity) {
        val state = uiState.value
        val payload = SteadiPortabilityEngine.exportRoutineToPayload(
            routine = routine,
            exercises = state.exercises,
            localeTag = state.preferences.preferredLocaleTag
        )
        val deepLink = SteadiPortabilityEngine.encodeDeepLink(payload)
        val qrBitmap = SteadiPortabilityEngine.generateQrBitmap(deepLink, 512)
        _qrExportState.value = QrExportState(
            routine = routine,
            payload = payload,
            deepLink = deepLink,
            qrBitmap = qrBitmap
        )
    }

    fun closeRoutineQrExport() {
        _qrExportState.value = null
    }

    fun shareRoutineJsonFile(context: Context, payload: PortableRoutinePayload) {
        val safeName = payload.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "routine" }
        val json = SteadiPortabilityEngine.encodeRoutineJson(payload)
        runCatching {
            ExportHelper.writeAndShare(
                context = context,
                fileName = "$safeName.steadipace.json",
                mimeType = "application/json",
                content = json,
                chooserTitle = "Share .steadipace.json Routine"
            )
        }.onFailure {
            _snackbar.value = "Could not open share sheet."
        }
    }

    fun openImportSheet() {
        _importPreview.value = null
        _isImportSheetOpen.value = true
    }

    fun closeImportSheet() {
        _importPreview.value = null
        _isImportSheetOpen.value = false
    }

    fun clearImportPreview() {
        _importPreview.value = null
    }

    fun decodeImportRaw(raw: String) {
        val payload = SteadiPortabilityEngine.decodeFromDeepLinkOrJson(raw)
        if (payload != null) {
            _importPreview.value = payload
        } else {
            _snackbar.value = "Unrecognized .steadipace.json or link format."
        }
    }

    fun decodeImportQrImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val text = SteadiPortabilityEngine.decodeQrFromUri(context, uri)
            if (text.isNullOrBlank()) {
                _snackbar.value = "No QR code found in selected image."
            } else {
                decodeImportRaw(text)
            }
        }
    }

    fun confirmImportRoutine(payload: PortableRoutinePayload) {
        viewModelScope.launch {
            val existingByImport = repository.findRoutineByImportId(payload.id)
            if (existingByImport != null) {
                _importPreview.value = null
                _isImportSheetOpen.value = false
                _snackbar.value = "\"${existingByImport.name}\" is already imported."
                return@launch
            }
            val steps = mutableListOf<RoutineStep>()
            for (m in payload.moves) {
                val existingEx = repository.findExerciseByTitle(m.title)
                val exId = if (existingEx != null) {
                    existingEx.id
                } else {
                    repository.saveExercise(
                        ExerciseEntity(
                            title = m.title,
                            modality = m.modality,
                            difficulty = m.difficulty,
                            minEnergy = m.minEnergy,
                            targetZonesCsv = m.targetZonesCsv,
                            avoidIfZonesCsv = "",
                            isSupineOnly = m.isSupineOnly,
                            isNeckSafe = m.isNeckSafe,
                            isWristSafe = m.isWristSafe,
                            isNoTwist = m.isNoTwist,
                            isBilateral = m.isBilateral,
                            defaultSeconds = m.durationSec,
                            propTip = m.propTip,
                            flareMod = m.flareMod,
                            prepCue = "Settle comfortably in bed for ${m.title}.",
                            coachingCue = m.coachingCue,
                            breathCue = "Keep your breath soft and steady.",
                            midCue = "Soften your jaw and shoulders.",
                            exitCue = "Slowly ease out and pause for a breath.",
                            isUserCreated = true,
                            isMigraineSafe = m.isMigraineSafe,
                            energy1SwapTitle = m.energy1SwapTitle,
                            energy1DurationSec = m.energy1DurationSec,
                            energy3DurationSec = m.energy3DurationSec,
                            energy5DurationSec = m.energy5DurationSec,
                            inhaleCue = m.inhaleCue,
                            holdCue = m.holdCue,
                            exhaleCue = m.exhaleCue
                        )
                    )
                }
                steps.add(RoutineStep(exId, m.durationSec))
            }
            repository.saveRoutine(
                RoutineEntity(
                    name = payload.title,
                    description = payload.description.ifBlank { "Imported (${payload.origin.label})" },
                    targetEnergy = payload.targetEnergy,
                    stepsEncoded = RoutineEntity.encodeSteps(steps),
                    propSummary = payload.moves.map { it.propTip }.distinct().take(2).joinToString(" · ")
                        .ifBlank { "Optional pillow support" },
                    isCurated = false,
                    originSource = payload.origin.name,
                    prescriberHeader = payload.prescriberHeader,
                    prescriberFooter = payload.prescriberFooter,
                    flareGuidanceNote = payload.flareGuidanceNote,
                    externalImportId = payload.id
                )
            )
            _importPreview.value = null
            _isImportSheetOpen.value = false
            _snackbar.value = "Imported \"${payload.title}\" into Library."
        }
    }

    fun exportFullBackup(context: Context) {
        viewModelScope.launch {
            val bundle = FullBackupBundle(
                exercises = repository.getAllExercisesOnce(),
                routines = repository.getAllRoutinesOnce(),
                sessions = repository.getAllSessionsOnce(),
                tags = repository.getAllTagsOnce(),
                ptVisits = repository.getAllPtVisitsOnce()
            )
            val json = SteadiPortabilityEngine.encodeFullBackup(bundle)
            runCatching {
                ExportHelper.writeAndShare(
                    context = context,
                    fileName = "steadipace_backup.json",
                    mimeType = "application/json",
                    content = json,
                    chooserTitle = "Save Private SteadiPace Backup"
                )
            }.onFailure {
                _snackbar.value = "Could not open share sheet for backup."
            }
        }
    }

    fun restoreFullBackupJson(rawJson: String) {
        viewModelScope.launch {
            val bundle = SteadiPortabilityEngine.decodeFullBackup(rawJson)
            if (bundle == null) {
                _snackbar.value = "Invalid steadipace_backup.json file."
                return@launch
            }
            bundle.tags.forEach { t ->
                if (t.label.isNotBlank()) repository.insertTagIgnore(t)
            }
            val existingExTitles = repository.getAllExercisesOnce().map { it.title.lowercase() }.toMutableSet()
            bundle.exercises.forEach { ex ->
                if (existingExTitles.add(ex.title.lowercase())) {
                    repository.saveExercise(ex.copy(id = 0))
                }
            }
            val existingRoutines = repository.getAllRoutinesOnce().map { it.name.lowercase() }.toMutableSet()
            bundle.routines.forEach { r ->
                if (existingRoutines.add(r.name.lowercase())) {
                    repository.saveRoutine(r.copy(id = 0))
                }
            }
            val existingUuids = repository.getAllSessionsOnce().map { it.sessionUuid }.toMutableSet()
            bundle.sessions.forEach { s ->
                if (s.sessionUuid.isBlank() || existingUuids.add(s.sessionUuid)) {
                    repository.saveSession(s.copy(id = 0))
                }
            }
            _snackbar.value = "Restored backup safely (deduplicated)."
        }
    }

    fun emitSomatrixSnapshot(context: Context, session: WorkoutSessionEntity) {
        val ok = SomatrixBridgeEmitter.emitSession(context, session)
        if (!ok) _snackbar.value = "Could not hand off to (Your) Somatrix."
    }

    fun emitLatestSessionToSomatrix(context: Context) {
        val latest = uiState.value.sessions.firstOrNull()
        if (latest == null) {
            _snackbar.value = "Log a session first to hand off to (Your) Somatrix."
            return
        }
        emitSomatrixSnapshot(context, latest)
    }

    fun setNudgeSchedule(enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch {
        prefsRepo.setNudgeSchedule(enabled, hour, minute)
        val ctx = getApplication<Application>()
        if (enabled) {
            SteadiNudgeReceiver.scheduleDailyNudge(ctx, hour, minute)
        } else {
            SteadiNudgeReceiver.cancelDailyNudge(ctx)
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        breatherJob?.cancel()
        audioEngine.shutdown()
        super.onCleared()
    }
}

data class QrExportState(
    val routine: RoutineEntity,
    val payload: PortableRoutinePayload,
    val deepLink: String,
    val qrBitmap: Bitmap?
)
