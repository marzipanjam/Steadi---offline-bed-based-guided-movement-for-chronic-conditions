package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BodyZone
import com.example.data.Difficulty
import com.example.data.ExerciseEntity
import com.example.data.Modality
import com.example.data.RoutineEntity
import com.example.data.RoutineOrigin
import com.example.data.RoutineStep
import com.example.data.SafetyFilters
import com.example.ui.components.DotSectionHeader
import com.example.ui.components.ExercisePoseDotCard
import com.example.ui.components.ExercisePoseThumbnail
import com.example.ui.components.SteadiCard
import com.example.ui.components.formatTimeSec
import com.example.ui.theme.LocalSteadiColors
import com.example.viewmodel.SteadiUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    state: SteadiUiState,
    onLaunchRoutine: (RoutineEntity) -> Unit,
    onPreviewNarration: (String) -> Unit,
    onToggleRoutineFavorite: (RoutineEntity) -> Unit,
    onPinRoutine: (RoutineEntity) -> Unit,
    onShareRoutineQr: (RoutineEntity) -> Unit = {},
    onOpenImportSheet: () -> Unit = {},
    onDeleteRoutine: (RoutineEntity) -> Unit,
    onDeleteExercise: (ExerciseEntity) -> Unit,
    onSavePtExercise: (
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
        isMigraineSafe: Boolean,
        defaultSeconds: Int,
        propTip: String,
        flareMod: String,
        narrationCue: String
    ) -> Unit,
    onSaveCustomRoutine: (String, String, Int, List<RoutineStep>) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val ext = LocalSteadiColors.current
    var showRoutinesTab by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedModality by remember { mutableStateOf<Modality?>(null) }
    var safetyFilters by remember { mutableStateOf(SafetyFilters()) }
    var showPtDialog by remember { mutableStateOf(false) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var expandedExerciseId by remember { mutableStateOf<Long?>(null) }

    val filteredExercises = remember(state.exercises, searchQuery, selectedModality, safetyFilters) {
        state.exercises.filter { ex ->
            val matchQuery = searchQuery.isBlank() ||
                ex.title.contains(searchQuery, ignoreCase = true) ||
                ex.targetZonesCsv.contains(searchQuery, ignoreCase = true) ||
                ex.propTip.contains(searchQuery, ignoreCase = true)
            val matchMod = selectedModality == null || ex.modalityEnum == selectedModality
            matchQuery && matchMod && ex.matchesSafety(safetyFilters)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("LIBRARY", style = MaterialTheme.typography.displaySmall)
                        Text(
                            text = "${state.exercises.size} bed moves · ${state.routines.size} routines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenImportSheet,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("library_import_button")
                        ) {
                            Icon(
                                Icons.Rounded.FileUpload,
                                contentDescription = "Import routine JSON or QR",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (showRoutinesTab) showBuilderDialog = true else showPtDialog = true
                                }
                                .testTag("library_add_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showRoutinesTab) "ROUTINE" else "PT MOVE",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Routines / Exercises switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(true to "Routines (${state.routines.size})", false to "Exercises (${state.exercises.size})").forEach { (isRout, label) ->
                        val active = showRoutinesTab == isRout
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showRoutinesTab = isRout }
                                .testTag(if (isRout) "library_tab_routines" else "library_tab_exercises"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.hairline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (showRoutinesTab) {
                items(state.routines, key = { "r_${it.id}" }) { routine ->
                    val isPinned = state.pinnedRoutine?.id == routine.id
                    SteadiCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val postureTag = when {
                                    routine.name.contains("Wheelchair", ignoreCase = true) -> "WHEELCHAIR"
                                    routine.name.contains("Seated", ignoreCase = true) || routine.name.contains("Chair", ignoreCase = true) -> "CHAIR"
                                    routine.name.contains("Floor", ignoreCase = true) -> "FLOOR MAT"
                                    else -> "BED"
                                }
                                Text(
                                    text = buildString {
                                        append("BATT ${routine.targetEnergy}/5 · $postureTag · ${formatTimeSec(routine.totalSeconds)} · ${routine.decodeSteps().size} STEPS")
                                        if (routine.originEnum != RoutineOrigin.LOCAL) {
                                            append(" · ${routine.originEnum.label.uppercase()}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (routine.originEnum == RoutineOrigin.PT_PRESCRIBED) ext.statusBreath
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { onPinRoutine(routine) },
                                modifier = Modifier.testTag("pin_routine_${routine.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (isPinned) "Pinned to Today" else "Pin to Today",
                                    tint = if (isPinned) ext.emergencyRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onToggleRoutineFavorite(routine) }) {
                                Icon(
                                    imageVector = if (routine.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite routine",
                                    tint = if (routine.isFavorite) ext.emergencyRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = routine.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (routine.prescriberHeader.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "PRESCRIBER · ${routine.prescriberHeader}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.statusBreath
                            )
                        }
                        if (routine.flareGuidanceNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "FLARE NOTE · ${routine.flareGuidanceNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.emergencyRed
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "PROPS · ${routine.propSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onLaunchRoutine(routine) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("start_lib_routine_${routine.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("START", style = MaterialTheme.typography.labelLarge)
                            }
                            IconButton(
                                onClick = { onShareRoutineQr(routine) },
                                modifier = Modifier.testTag("share_routine_qr_${routine.id}")
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = "Share or export QR for ${routine.name}")
                            }
                            if (!routine.isCurated) {
                                IconButton(
                                    onClick = { onDeleteRoutine(routine) },
                                    modifier = Modifier.testTag("delete_routine_${routine.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete custom routine")
                                }
                            }
                        }
                    }
                }
            } else {
                // Search + Modality + Safety Filters (E1)
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search bed exercises, zone, or prop…") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModalityFilterChip(
                            label = "All",
                            selected = selectedModality == null,
                            onClick = { selectedModality = null }
                        )
                        Modality.entries.forEach { m ->
                            ModalityFilterChip(
                                label = m.label,
                                selected = selectedModality == m,
                                onClick = { selectedModality = if (selectedModality == m) null else m }
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniSafetyChip("Supine", safetyFilters.supineOnly) {
                            safetyFilters = safetyFilters.copy(supineOnly = !safetyFilters.supineOnly)
                        }
                        MiniSafetyChip("Neck Safe", safetyFilters.neckSafe) {
                            safetyFilters = safetyFilters.copy(neckSafe = !safetyFilters.neckSafe)
                        }
                        MiniSafetyChip("Wrist Safe", safetyFilters.wristSafe) {
                            safetyFilters = safetyFilters.copy(wristSafe = !safetyFilters.wristSafe)
                        }
                        MiniSafetyChip("No Twist", safetyFilters.noTwist) {
                            safetyFilters = safetyFilters.copy(noTwist = !safetyFilters.noTwist)
                        }
                        MiniSafetyChip("Migraine Safe", safetyFilters.migraineSafe) {
                            safetyFilters = safetyFilters.copy(migraineSafe = !safetyFilters.migraineSafe)
                        }
                    }
                }

                items(filteredExercises, key = { "e_${it.id}" }) { ex ->
                    val expanded = expandedExerciseId == ex.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { expandedExerciseId = if (expanded) null else ex.id },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (ex.isUserCreated) ext.statusBreath else ext.hairline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!expanded) {
                                    ExercisePoseThumbnail(
                                        exercise = ex,
                                        accentColor = ext.emergencyRed
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append("${ex.modalityEnum.code} · ${ex.difficultyEnum.label.uppercase()} · BATT ${ex.minEnergy}+")
                                            if (ex.isUserCreated) append(" · PT CUSTOM")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ex.isUserCreated) ext.statusBreath else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = ex.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewNarration("${ex.title}. ${ex.prepCue} ${ex.coachingCue}") },
                                    modifier = Modifier.testTag("preview_narration_${ex.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear narration preview")
                                }
                            }
                            if (ex.isBilateral) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Auto L/R side-swap · ${ex.defaultSeconds}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (expanded) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ExercisePoseDotCard(
                                    exercise = ex,
                                    height = 152.dp,
                                    accentColor = ext.emergencyRed
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Setup: ${ex.prepCue}", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Cue: ${ex.coachingCue}", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Breath: ${ex.breathCue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Prop: ${ex.propTip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Flare mod: ${ex.flareMod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (ex.isUserCreated) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onDeleteExercise(ex) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.emergencyRed.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ext.emergencyRed, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Delete PT Exercise", style = MaterialTheme.typography.labelMedium, color = ext.emergencyRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPtDialog) {
        PtExerciseCreatorSheet(
            onSave = { title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, mig, sec, prop, flare, cue ->
                onSavePtExercise(title, mod, diff, minE, zones, sup, neck, wrist, noTw, bi, mig, sec, prop, flare, cue)
                showPtDialog = false
            },
            onDismiss = { showPtDialog = false }
        )
    }

    if (showBuilderDialog) {
        RoutineBuilderSheet(
            exercises = state.exercises,
            onSave = { name, desc, minE, steps ->
                onSaveCustomRoutine(name, desc, minE, steps)
                showBuilderDialog = false
            },
            onDismiss = { showBuilderDialog = false }
        )
    }
}

@Composable
private fun ModalityFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val ext = LocalSteadiColors.current
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.hairline)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MiniSafetyChip(label: String, checked: Boolean, onClick: () -> Unit) {
    val ext = LocalSteadiColors.current
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (checked) ext.statusBreath.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (checked) ext.statusBreath else ext.hairline)
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = if (checked) "✓ $label" else label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PtExerciseCreatorSheet(
    preselectedZones: List<BodyZone> = emptyList(),
    sourceVisitLabel: String? = null,
    onSave: (
        String, Modality, Difficulty, Int, List<BodyZone>,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean,
        Int, String, String, String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var modality by remember { mutableStateOf(Modality.MOBILITY) }
    var difficulty by remember { mutableStateOf(Difficulty.FEATHER) }
    var minEnergy by remember { mutableIntStateOf(1) }
    var defaultSec by remember { mutableIntStateOf(60) }
    var supine by remember { mutableStateOf(true) }
    var neckSafe by remember { mutableStateOf(true) }
    var wristSafe by remember { mutableStateOf(true) }
    var noTwist by remember { mutableStateOf(true) }
    var bilateral by remember { mutableStateOf(false) }
    var migraineSafe by remember { mutableStateOf(true) }
    var propTip by remember { mutableStateOf("") }
    var flareMod by remember { mutableStateOf("") }
    var narrationCue by remember { mutableStateOf("") }
    val selectedZones = remember(preselectedZones) {
        mutableStateListOf<BodyZone>().apply {
            addAll(preselectedZones.ifEmpty { listOf(BodyZone.GENERAL) })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotSectionHeader(title = "Add PT-Prescribed Exercise", modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
            if (!sourceVisitLabel.isNullOrBlank()) {
                Text(
                    text = "From PT visit: $sourceVisitLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Exercise name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("pt_title_input")
            )

            DotSectionHeader(title = "Modality")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Modality.entries.forEach { m ->
                    ModalityFilterChip(m.label, modality == m) { modality = m }
                }
            }

            DotSectionHeader(title = "Energy & Seconds", trailing = "BATT $minEnergy+ · ${defaultSec}s")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { lvl ->
                    ModalityFilterChip("$lvl", minEnergy == lvl) { minEnergy = lvl }
                }
                ModalityFilterChip("45s", defaultSec == 45) { defaultSec = 45 }
                ModalityFilterChip("60s", defaultSec == 60) { defaultSec = 60 }
                ModalityFilterChip("90s", defaultSec == 90) { defaultSec = 90 }
            }

            DotSectionHeader(title = "Clinical Safety & Side-Swap")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = supine, onCheckedChange = { supine = it })
                Text("Supine only")
                Spacer(modifier = Modifier.width(8.dp))
                Checkbox(checked = neckSafe, onCheckedChange = { neckSafe = it })
                Text("Neck safe")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = wristSafe, onCheckedChange = { wristSafe = it })
                Text("Wrist safe")
                Spacer(modifier = Modifier.width(8.dp))
                Checkbox(checked = noTwist, onCheckedChange = { noTwist = it })
                Text("No twist")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = bilateral, onCheckedChange = { bilateral = it })
                Text("Bilateral (L/R cue)")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = migraineSafe, onCheckedChange = { migraineSafe = it })
                Text("Migraine / Visual safe (no inversion)")
            }

            OutlinedTextField(
                value = narrationCue,
                onValueChange = { narrationCue = it },
                label = { Text("Spoken offline narration cue") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("pt_narration_input")
            )
            OutlinedTextField(
                value = propTip,
                onValueChange = { propTip = it },
                label = { Text("Pillow / prop tip (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = flareMod,
                onValueChange = { flareMod = it },
                label = { Text("Flare-day modification (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title, modality, difficulty, minEnergy,
                            selectedZones.toList(), supine, neckSafe, wristSafe, noTwist, bilateral, migraineSafe,
                            defaultSec, propTip, flareMod, narrationCue
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_pt_exercise_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("SAVE PT EXERCISE OFFLINE", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineBuilderSheet(
    exercises: List<ExerciseEntity>,
    onSave: (String, String, Int, List<RoutineStep>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSteadiColors.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var targetEnergy by remember { mutableIntStateOf(2) }
    val selectedIds = remember { mutableStateListOf<Long>() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotSectionHeader(title = "Build Custom Routine", trailing = "${selectedIds.size} SELECTED", modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Routine name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("builder_name_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Short note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ENERGY:", style = MaterialTheme.typography.labelSmall)
                (1..5).forEach { lvl ->
                    ModalityFilterChip("$lvl", targetEnergy == lvl) { targetEnergy = lvl }
                }
            }

            DotSectionHeader(title = "Tap Exercises to Include")
            exercises.forEach { ex ->
                val chosen = ex.id in selectedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (chosen) selectedIds.remove(ex.id) else selectedIds.add(ex.id)
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else ext.hairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ex.title,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (chosen) "ADDED" else "${ex.defaultSeconds}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val steps = selectedIds.mapNotNull { id ->
                        exercises.firstOrNull { it.id == id }?.let { RoutineStep(it.id, it.defaultSeconds) }
                    }
                    if (name.isNotBlank() && steps.isNotEmpty()) {
                        onSave(name, description, targetEnergy, steps)
                    }
                },
                enabled = name.isNotBlank() && selectedIds.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_custom_routine_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("SAVE ROUTINE", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
