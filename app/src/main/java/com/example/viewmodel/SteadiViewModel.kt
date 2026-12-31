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
import com.example.data.ZoneSelectionState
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
    val switchedSideForCurrent: Boolean = false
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
    val safetyFilters: SafetyFilters = SafetyFilters()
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
    val ptExercisePromptVisit: PtVisitEntity? = null
) {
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
            _checkIn.update { it.copy(safetyFilters = prefs.defaultSafetyFilters) }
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

    val uiState: StateFlow<SteadiUiState> = combine(
        localData,
        uiSlice,
        modalSlice
    ) { local, ui, modal ->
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
            ptExercisePromptVisit = modal.ptPrompt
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
            targetMinutes = state.checkIn.targetMinutes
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
        val activeSteps = routine.decodeSteps().mapNotNull { step ->
            exMap[step.exerciseId]?.let { ActiveStep(it, step.durationSec) }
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
            darkroomOverride = state.preferences.darkroomRedFilter
        )

        audioEngine.updateNoiseBed(
            mode = state.preferences.noiseMode,
            volume = state.preferences.noiseVolume,
            isSessionActive = true
        )
        audioEngine.playStartChime()
        haptics.phaseShiftTick()
        audioEngine.speak("Starting ${first.exercise.title}. ${first.exercise.prepCue}")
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
                    isUserCreated = true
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
