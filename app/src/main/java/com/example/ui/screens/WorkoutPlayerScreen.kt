package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PiperStatus
import com.example.data.CustomTagEntity
import com.example.data.SessionStatus
import com.example.data.WorkoutSessionEntity
import com.example.ui.components.DotSectionHeader
import com.example.ui.components.ExercisePoseDotCard
import com.example.ui.components.RetroBatteryMeter
import com.example.ui.components.SteadiCard
import com.example.ui.components.TurtleDotGlyph
import com.example.ui.components.TurtleProgressRail
import com.example.ui.components.formatTimeSec
import com.example.ui.theme.DarkroomInk
import com.example.ui.theme.DarkroomMuted
import com.example.ui.theme.DarkroomTint
import com.example.ui.theme.LocalSteadiColors
import com.example.viewmodel.WorkoutPhase
import com.example.viewmodel.WorkoutPlayerState

@Composable
fun WorkoutPlayerScreen(
    player: WorkoutPlayerState,
    availableTags: List<CustomTagEntity>,
    ttsEnabled: Boolean,
    ttsVolume: Float,
    reducedMotion: Boolean,
    piperStatus: PiperStatus,
    onTogglePlayPause: () -> Unit,
    onAdjustTime: (Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleTts: () -> Unit,
    onTtsVolumeChange: (Float) -> Unit,
    onSpeakFlareMod: (String) -> Unit,
    onRetryVoice: (String?) -> Unit,
    onToggleEyesClosed: () -> Unit,
    onToggleDarkroom: () -> Unit,
    onEmergencyStop: () -> Unit,
    onSubmitEmergencyStop: (List<String>, Int?, String) -> Unit,
    onSubmitComplete: (Int?, Boolean, String) -> Unit,
    onSendToSomatrix: (WorkoutSessionEntity) -> Unit = {},
    onDiscard: () -> Unit
) {
    BackHandler {
        when (player.phase) {
            WorkoutPhase.RUNNING, WorkoutPhase.PAUSED -> onEmergencyStop()
            else -> onDiscard()
        }
    }

    val ext = LocalSteadiColors.current
    val isDarkroom = player.eyesClosedMode && player.darkroomOverride
    val bgColor = when {
        isDarkroom -> DarkroomTint
        player.eyesClosedMode -> Color(0xFF040405)
        else -> MaterialTheme.colorScheme.background
    }
    val fgColor = when {
        isDarkroom -> DarkroomInk
        player.eyesClosedMode -> Color(0xFFB5B5BA)
        else -> MaterialTheme.colorScheme.onBackground
    }
    val mutedColor = when {
        isDarkroom -> DarkroomMuted
        player.eyesClosedMode -> Color(0xFF5D5D62)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (player.phase) {
            WorkoutPhase.EMERGENCY_STOP_SHEET -> {
                EmergencyStopLogView(
                    player = player,
                    availableTags = availableTags,
                    onSave = onSubmitEmergencyStop,
                    onSendToSomatrix = onSendToSomatrix,
                    onSkip = onDiscard
                )
            }
            WorkoutPhase.COMPLETION_SHEET -> {
                CompletionSummaryView(
                    player = player,
                    onSave = onSubmitComplete,
                    onSendToSomatrix = onSendToSomatrix,
                    onClose = onDiscard
                )
            }
            else -> {
                val step = player.currentStep
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // TOP BAR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = player.routineName.uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = fgColor,
                                maxLines = 1
                            )
                            Text(
                                text = buildString {
                                    append(if (player.phase == WorkoutPhase.PAUSED) "PAUSED" else "ACTIVE")
                                    if (player.energyGearLabel.isNotBlank()) append(" · ${player.energyGearLabel.uppercase()}")
                                    if (player.recoveryStepBackApplied) append(" · −20% RECOVERY")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedColor,
                                maxLines = 1
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onToggleTts,
                                modifier = Modifier.testTag("player_tts_toggle")
                            ) {
                                Icon(
                                    imageVector = if (ttsEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = if (ttsEnabled) "Mute voice narration" else "Enable voice narration",
                                    tint = fgColor
                                )
                            }
                            IconButton(
                                onClick = onToggleEyesClosed,
                                modifier = Modifier.testTag("player_eyes_closed_toggle")
                            ) {
                                Icon(
                                    imageVector = if (player.eyesClosedMode) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle eyes-closed dim mode",
                                    tint = fgColor
                                )
                            }
                            if (player.eyesClosedMode) {
                                IconButton(
                                    onClick = onToggleDarkroom,
                                    modifier = Modifier.testTag("player_darkroom_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Nightlight,
                                        contentDescription = "Toggle 2 AM darkroom red filter",
                                        tint = if (player.darkroomOverride) DarkroomInk else mutedColor
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDiscard,
                                modifier = Modifier.testTag("player_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close player",
                                    tint = mutedColor
                                )
                            }
                        }
                    }

                    // CENTER: Eyes-Closed minimal tap surface OR full player
                    if (player.eyesClosedMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable { onTogglePlayPause() }
                                .testTag("eyes_closed_tap_zone"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TurtleDotGlyph(
                                modifier = Modifier.size(48.dp),
                                dotColor = mutedColor,
                                accentColor = if (isDarkroom) DarkroomInk else ext.emergencyRed
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = formatTimeSec(player.remainingSec),
                                style = MaterialTheme.typography.displayLarge,
                                color = fgColor
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = step?.exercise?.title ?: "",
                                style = MaterialTheme.typography.headlineSmall,
                                color = mutedColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (isDarkroom) "2 AM DARKROOM · TAP ANYWHERE TO PAUSE"
                                else "EYES-CLOSED MODE · TAP ANYWHERE TO PAUSE",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // A1: Turtle Dot-Glyph Progress Rail
                            TurtleProgressRail(
                                progress = player.overallProgress,
                                totalSteps = player.steps.size,
                                currentStepIndex = player.currentStepIndex,
                                reducedMotion = reducedMotion
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            if (step != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, ext.hairline)
                                    ) {
                                        Text(
                                            text = "${step.exercise.modalityEnum.code} · ${step.exercise.difficultyEnum.label.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (step.exercise.isBilateral) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.SwapHoriz,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (player.switchedSideForCurrent) "SIDE 2" else "L / R AUTO-SWAP",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = step.exercise.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = fgColor,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Dot-matrix pose diagram (side-on, top-down, or front view)
                                ExercisePoseDotCard(
                                    exercise = step.exercise,
                                    height = 142.dp,
                                    dotColor = fgColor,
                                    accentColor = ext.emergencyRed
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Big Retro Dot-Matrix Timer
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.5.dp, ext.hairline)
                                ) {
                                    Text(
                                        text = formatTimeSec(player.remainingSec),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = fgColor,
                                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // -15s / +15s fine pacing controls
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onAdjustTime(-15) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("time_minus_15"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ext.hairline)
                                    ) {
                                        Text("-15s", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { onAdjustTime(15) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("time_plus_15"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ext.hairline)
                                    ) {
                                        Text("+15s", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Live Narration Caption Card
                                SteadiCard {
                                    DotSectionHeader(
                                        title = "Spoken Guidance",
                                        dotColor = if (player.phase == WorkoutPhase.RUNNING) ext.emergencyRed else mutedColor
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = player.currentCaption,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Flare mod: ${step.exercise.flareMod}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { onSpeakFlareMod("Flare modification: ${step.exercise.flareMod}") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("read_flare_mod_button")
                                                .semantics {
                                                    contentDescription = "Read flare modification aloud"
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ext.hairline)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("READ", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (ttsEnabled && ttsVolume > 0f) Icons.AutoMirrored.Rounded.VolumeUp
                                            else Icons.AutoMirrored.Rounded.VolumeOff,
                                            contentDescription = "Voice volume",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "VOICE ${(ttsVolume * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Slider(
                                            value = ttsVolume,
                                            onValueChange = onTtsVolumeChange,
                                            valueRange = 0f..1f,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("player_tts_volume_slider")
                                        )
                                    }
                                    if (piperStatus is PiperStatus.Error) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ext.emergencyRed.copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, ext.emergencyRed.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "${piperStatus.voice.displayName} unavailable · chime played",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ext.emergencyRed,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedButton(
                                                    onClick = { onRetryVoice(piperStatus.failedText ?: player.currentCaption) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("player_retry_voice_button"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, ext.emergencyRed.copy(alpha = 0.6f))
                                                ) {
                                                    Text(
                                                        text = "RETRY",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.emergencyRed
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (player.flareGuidanceNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "PT FLARE NOTE · ${player.flareGuidanceNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.emergencyRed,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "PROP · ${step.exercise.propTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor
                                )
                            }
                        }
                    }

                    // BOTTOM CONTROLS + ALWAYS-VISIBLE SIGNAL RED EMERGENCY STOP
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrev,
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(1.dp, if (isDarkroom) DarkroomMuted else ext.hairline, CircleShape)
                                    .testTag("player_prev_button")
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous exercise", tint = fgColor)
                            }
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkroom) DarkroomInk else MaterialTheme.colorScheme.primary)
                                    .clickable { onTogglePlayPause() }
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (player.phase == WorkoutPhase.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (player.phase == WorkoutPhase.RUNNING) "Pause workout" else "Resume workout",
                                    modifier = Modifier.size(34.dp),
                                    tint = if (isDarkroom) DarkroomTint else MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(1.dp, if (isDarkroom) DarkroomMuted else ext.hairline, CircleShape)
                                    .testTag("player_next_button")
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next exercise", tint = fgColor)
                            }
                        }

                        // Always-visible Signal-Red Emergency Stop Button
                        val stopCd = stringResource(R.string.emergency_stop_cd)
                        Button(
                            onClick = onEmergencyStop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("emergency_stop_button")
                                .semantics { contentDescription = stopCd },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkroom) Color(0xFF7D161A) else ext.emergencyRed,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.PanTool, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "EMERGENCY STOP · LOG & REST",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmergencyStopLogView(
    player: WorkoutPlayerState,
    availableTags: List<CustomTagEntity>,
    onSave: (List<String>, Int?, String) -> Unit,
    onSendToSomatrix: (WorkoutSessionEntity) -> Unit,
    onSkip: () -> Unit
) {
    val ext = LocalSteadiColors.current
    val selectedTags = remember { mutableStateListOf<String>() }
    var customTagInput by remember { mutableStateOf("") }
    var batteryAfter by remember { mutableIntStateOf(player.batteryBefore.coerceAtLeast(1)) }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotSectionHeader(
                title = "Session Stopped Safely",
                dotColor = ext.emergencyRed,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSkip, modifier = Modifier.testTag("stop_skip_button")) {
                Icon(Icons.Rounded.Close, contentDescription = "Close without logging")
            }
        }

        SteadiCard(borderColor = ext.emergencyRed.copy(alpha = 0.55f)) {
            Text(
                text = stringResource(R.string.stop_affirmation),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Stopped during ${player.currentStep?.exercise?.title ?: player.routineName} after ${formatTimeSec(player.totalElapsedSec)}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SteadiCard {
            DotSectionHeader(title = "What Happened? (Tags)")
            Spacer(modifier = Modifier.height(10.dp))
            val allTagNames = (availableTags.map { it.label } + selectedTags).distinct()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTagNames.forEach { tag ->
                    val chosen = tag in selectedTags
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (chosen) selectedTags.remove(tag) else selectedTags.add(tag)
                            }
                            .testTag("stop_tag_${tag.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) ext.emergencyRed else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (chosen) ext.emergencyRed else ext.hairline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    label = { Text("Add custom tag") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_tag_input")
                )
                IconButton(
                    onClick = {
                        val cleaned = customTagInput.trim()
                        if (cleaned.isNotEmpty()) {
                            if (cleaned !in selectedTags) selectedTags.add(cleaned)
                            customTagInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("add_custom_tag_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add custom tag", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        SteadiCard {
            RetroBatteryMeter(
                selectedLevel = batteryAfter,
                onSelectLevel = { batteryAfter = it },
                title = "Energy Right Now (After)",
                showDescriptions = false
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional gentle note") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stop_note_input")
            )
        }

        Button(
            onClick = {
                if (customTagInput.isNotBlank() && customTagInput.trim() !in selectedTags) {
                    selectedTags.add(customTagInput.trim())
                }
                onSave(selectedTags.toList(), batteryAfter, note)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_emergency_stop_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text("SAVE STOP LOG & REST", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = {
                val draft = WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = player.routineName,
                    routineId = player.routineId,
                    status = SessionStatus.EMERGENCY_STOPPED.name,
                    batteryBefore = player.batteryBefore,
                    batteryAfter = batteryAfter,
                    durationSec = player.totalElapsedSec,
                    stoppedExerciseTitle = player.currentStep?.exercise?.title,
                    tagsCsv = selectedTags.joinToString(","),
                    note = note.trim()
                )
                onSendToSomatrix(draft)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("stop_send_somatrix_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("SEND TO (YOUR) SOMATRIX", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun CompletionSummaryView(
    player: WorkoutPlayerState,
    onSave: (Int?, Boolean, String) -> Unit,
    onSendToSomatrix: (WorkoutSessionEntity) -> Unit,
    onClose: () -> Unit
) {
    val ext = LocalSteadiColors.current
    var batteryAfter by remember { mutableIntStateOf(player.batteryBefore) }
    var isFavorite by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        TurtleDotGlyph(
            modifier = Modifier.size(60.dp),
            dotColor = MaterialTheme.colorScheme.primary,
            accentColor = ext.emergencyRed
        )
        Text(
            text = "SESSION COMPLETE",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.complete_affirmation),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        SteadiCard {
            DotSectionHeader(
                title = player.routineName,
                trailing = formatTimeSec(player.totalElapsedSec.coerceAtLeast(player.totalRoutineSeconds))
            )
            Spacer(modifier = Modifier.height(14.dp))
            RetroBatteryMeter(
                selectedLevel = batteryAfter,
                onSelectLevel = { batteryAfter = it },
                title = "Energy After (Delta Tracking)",
                showDescriptions = false
            )
            val delta = batteryAfter - player.batteryBefore
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    delta > 0 -> "Energy delta: +$delta cell(s) calmer or steadier."
                    delta < 0 -> "Energy delta: $delta cell(s) — be sure to rest gently."
                    else -> "Energy delta: steady (0 change)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SteadiCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { isFavorite = !isFavorite }
                    .testTag("completion_favorite_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Favorite this workout", style = MaterialTheme.typography.titleMedium)
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite workout",
                    tint = if (isFavorite) ext.emergencyRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional reflection") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("completion_note_input")
            )
        }

        Button(
            onClick = { onSave(batteryAfter, isFavorite, note) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_completion_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("SAVE TO HISTORY", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
            onClick = {
                val draft = WorkoutSessionEntity(
                    timestampMs = System.currentTimeMillis(),
                    routineName = player.routineName,
                    routineId = player.routineId,
                    status = if (player.isMicroReset) SessionStatus.MICRO_RESET.name else SessionStatus.COMPLETED.name,
                    batteryBefore = player.batteryBefore,
                    batteryAfter = batteryAfter,
                    durationSec = player.totalElapsedSec.coerceAtLeast(player.totalRoutineSeconds),
                    note = note.trim(),
                    isFavorite = isFavorite
                )
                onSendToSomatrix(draft)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("complete_send_somatrix_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("SEND TO (YOUR) SOMATRIX", style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("DISMISS", style = MaterialTheme.typography.labelMedium)
        }
    }
}
