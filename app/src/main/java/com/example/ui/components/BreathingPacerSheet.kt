package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BreathCadence
import com.example.ui.theme.LocalSteadiColors
import com.example.viewmodel.BreathPacerState
import com.example.viewmodel.BreathPhaseLabel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BreathingPacerSheet(
    state: BreathPacerState,
    reducedMotion: Boolean,
    onSelectCadence: (BreathCadence) -> Unit,
    onToggleRunning: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSteadiColors.current

    val targetScale = when (state.phaseLabel) {
        BreathPhaseLabel.INHALE -> 1.0f
        BreathPhaseLabel.HOLD_IN -> 1.0f
        BreathPhaseLabel.EXHALE -> 0.56f
        BreathPhaseLabel.HOLD_OUT -> 0.56f
        BreathPhaseLabel.READY -> 0.72f
    }

    val animDuration = if (reducedMotion) 120 else (state.totalPhaseSeconds.coerceAtLeast(1) * 900)
    val ringScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDuration),
        label = "breath_ring_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(ext.hairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotSectionHeader(
                    title = "Guided Breath Pacer",
                    trailing = "${state.completedCycles} CYCLES",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_breather_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close breathing pacer")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Cadence chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathCadence.entries.forEach { cadence ->
                    val selected = cadence == state.cadence
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCadence(cadence) }
                            .testTag("breath_cadence_${cadence.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cadence.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = state.cadence.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Dotted concentric breathing orb with turtle glyph centerpiece (A1)
            val dotActive = MaterialTheme.colorScheme.primary
            val dotInactive = ext.dotInactive
            val accent = ext.emergencyRed

            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(230.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.46f

                    // Outer fixed guide ring
                    val guideCount = 32
                    for (i in 0 until guideCount) {
                        val a = 2.0 * PI * i / guideCount
                        drawCircle(
                            color = dotInactive,
                            radius = 2.dp.toPx(),
                            center = Offset(
                                x = cx + (maxR * cos(a)).toFloat(),
                                y = cy + (maxR * sin(a)).toFloat()
                            )
                        )
                    }

                    // Dynamic expanding dot ring
                    val dynR = maxR * ringScale
                    val dynCount = 24
                    for (i in 0 until dynCount) {
                        val a = 2.0 * PI * i / dynCount
                        drawCircle(
                            color = if (i % 6 == 0) accent else dotActive,
                            radius = if (i % 6 == 0) 4.2.dp.toPx() else 3.2.dp.toPx(),
                            center = Offset(
                                x = cx + (dynR * cos(a)).toFloat(),
                                y = cy + (dynR * sin(a)).toFloat()
                            )
                        )
                    }

                    // Inner soft halo ring
                    val innerR = dynR * 0.72f
                    for (i in 0 until 16) {
                        val a = 2.0 * PI * i / 16
                        drawCircle(
                            color = dotActive.copy(alpha = 0.4f),
                            radius = 2.dp.toPx(),
                            center = Offset(
                                x = cx + (innerR * cos(a)).toFloat(),
                                y = cy + (innerR * sin(a)).toFloat()
                            )
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TurtleDotGlyph(
                        modifier = Modifier.size(34.dp),
                        dotColor = dotActive,
                        accentColor = accent,
                        contentDescription = "Steadi breathing turtle companion"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.phaseLabel.label.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.isRunning) {
                        Text(
                            text = "${state.secondsLeftInPhase}",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onToggleRunning,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("breather_play_pause"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isRunning) "PAUSE" else "BEGIN BREATHING",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (state.completedCycles >= 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Closing saves these ${state.completedCycles} calm cycles to your consistency grid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
