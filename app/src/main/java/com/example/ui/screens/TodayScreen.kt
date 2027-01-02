package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Accessible
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BodyZone
import com.example.data.MovementPosture
import com.example.data.RoutineEntity
import com.example.data.SafetyFilters
import com.example.data.SessionStatus
import com.example.pacing.EnergyScalingEngine
import com.example.ui.components.DotSectionHeader
import com.example.ui.components.InteractiveBodyAreaSelector
import com.example.ui.components.RetroBatteryMeter
import com.example.ui.components.SteadiCard
import com.example.ui.components.SteadiHeroTurtleTrack
import com.example.ui.components.formatTimeSec
import com.example.ui.theme.LocalSteadiColors
import com.example.viewmodel.SteadiUiState
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    state: SteadiUiState,
    onSelectBattery: (Int) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectEnergyGear: (EnergyScalingEngine.EnergyGear?) -> Unit = {},
    onSelectMovementPosture: (MovementPosture) -> Unit = {},
    onCycleZone: (BodyZone) -> Unit,
    onToggleSafety: ((SafetyFilters) -> SafetyFilters) -> Unit,
    onTogglePinPt: (Boolean) -> Unit = {},
    onStartGenerated: () -> Unit,
    onStartMicroReset: () -> Unit,
    onLaunchRoutine: (RoutineEntity) -> Unit,
    onOpenBreather: () -> Unit,
    onLogRestDay: () -> Unit,
    onOpenOutsideActivity: () -> Unit,
    onOpenPtVisit: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val ext = LocalSteadiColors.current

    val todayStartMs = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val loggedTodayCount = state.sessions.count { it.timestampMs >= todayStartMs }

    val safePropHint = when {
        state.checkIn.movementPosture == MovementPosture.WHEELCHAIR -> "Wheelchair with armrests · wheel locks engaged"
        state.checkIn.movementPosture == MovementPosture.CHAIR_SEATED -> "Firm sturdy chair with back support"
        state.checkIn.movementPosture == MovementPosture.FLOOR_MAT -> "Yoga mat or soft carpet · bolster/pillows nearby"
        state.checkIn.safetyFilters.supineOnly -> "Flat pillow · stay fully supine on your back"
        state.checkIn.batteryLevel <= 2 -> "1–2 pillows under knees · blanket optional"
        else -> "Soft pillow & robe belt/towel nearby optional"
    }

    val matchingExerciseCount = state.exercises.count { ex ->
        ex.supportsPosture(state.checkIn.movementPosture) &&
            ex.matchesSafety(state.checkIn.safetyFilters) &&
            ex.minEnergy <= state.checkIn.batteryLevel
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==================== BRAND HERO BANNER (LARGER TURTLE + FULL-WIDTH ANIMATED TRACK) ====================
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, ext.hairline),
                    color = Color(0xFF0E0E10)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "STEADIPACE",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color(0xFFF4F3EF)
                                )
                                Text(
                                    text = if (loggedTodayCount > 0) "BED MOVEMENT · $loggedTodayCount LOGGED TODAY"
                                    else "BED MOVEMENT · MOVE ONLY WITHIN TODAY'S ENERGY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFAEACA3)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "\"It does not matter how slow you go, as long as you do not stop.\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD4D2CA)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "— Confucius",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFAEACA3)
                                    )
                                    Text(
                                        text = "(modern attribution · cf. Analects 9.19)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                                        color = Color(0xFF7D7B74),
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                        }

                        // Full-width infinite turtle snack simulation
                        SteadiHeroTurtleTrack(
                            themeFamily = state.preferences.themeFamily,
                            dotColor = Color(0xFFF4F3EF),
                            trackDotColor = Color(0xFF3E3E44),
                            accentColor = ext.emergencyRed,
                            reducedMotion = state.preferences.reducedMotion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        )
                    }
                }
            }

            // ==================== 48H RECOVERY STEP-BACK GUARD ====================
            if (state.recoveryGuard.isActive) {
                item {
                    SteadiCard(borderColor = ext.statusBreath.copy(alpha = 0.65f)) {
                        DotSectionHeader(
                            title = "48h Recovery Step-Back",
                            trailing = "${state.recoveryGuard.hoursRemaining}H LEFT · −20%",
                            dotColor = ext.statusBreath
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You honored an early stop recently (${state.recoveryGuard.lastStoppedTitle ?: "session"}). Pacing is gently softened by 20% with zero streak penalty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ==================== OPT-IN PINNED PT ROUTINES ====================
            if (state.ptPinnedRoutines.isNotEmpty()) {
                item {
                    SteadiCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) {
                        DotSectionHeader(
                            title = "Pinned PT Prescribed",
                            trailing = "PIN PT ON",
                            dotColor = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.ptPinnedRoutines.forEach { ptRoutine ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onLaunchRoutine(ptRoutine) }
                                        .testTag("pinned_pt_routine_${ptRoutine.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ptRoutine.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            if (ptRoutine.prescriberHeader.isNotBlank()) {
                                                Text(
                                                    text = ptRoutine.prescriberHeader,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Start ${ptRoutine.name}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== QUICK ACCESS: PINNED FAVORITE (E2) & 60s RESET (E3) ====================
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // E3: 60s Zero-Spoon Micro-Reset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 78.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onStartMicroReset() }
                            .testTag("micro_reset_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "60S RESET",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Zero-Spoon Micro",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    // E2: Pinned Bedside Emergency Favorite
                    state.pinnedRoutine?.let { pinned ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 78.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onLaunchRoutine(pinned) }
                                .testTag("pinned_favorite_card"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.hairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "PINNED · ${formatTimeSec(pinned.totalSeconds)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pinned.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // ==================== 5-POINT RETRO BATTERY CHECK-IN & 3-GEAR SCALING ====================
            item {
                SteadiCard {
                    RetroBatteryMeter(
                        selectedLevel = state.checkIn.batteryLevel,
                        onSelectLevel = onSelectBattery
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EnergyScalingEngine.EnergyGear.entries.forEach { gear ->
                            val selected = state.activeEnergyGear == gear
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectEnergyGear(if (state.energyGearOverride == gear) null else gear)
                                    }
                                    .testTag("energy_gear_${gear.level}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = gear.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==================== SOMATIC POSTURE & FLOOR CHECK-IN ====================
            item {
                SteadiCard {
                    DotSectionHeader(
                        title = "Where is your body moving from today?",
                        trailing = state.checkIn.movementPosture.shortLabel,
                        dotColor = ext.statusBreath
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Are you able to reach the floor and rise without great pain?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MovementPosture.entries.forEach { posture ->
                            val selected = state.checkIn.movementPosture == posture
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectMovementPosture(posture) }
                                    .testTag("posture_${posture.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = when (posture) {
                                            MovementPosture.BED_SUPINE -> Icons.Rounded.Bed
                                            MovementPosture.WHEELCHAIR -> Icons.AutoMirrored.Rounded.Accessible
                                            MovementPosture.CHAIR_SEATED -> Icons.Rounded.Chair
                                            MovementPosture.FLOOR_MAT -> Icons.Rounded.SelfImprovement
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = posture.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, ext.hairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.checkIn.movementPosture.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ==================== INTERACTIVE BODY AREA MAP ====================
            item {
                SteadiCard {
                    InteractiveBodyAreaSelector(
                        zoneStates = state.checkIn.zoneStates,
                        isGeneralStretch = state.checkIn.isGeneralStretch,
                        onCycleZone = onCycleZone,
                        hiddenZones = state.preferences.hiddenBodyZones
                    )
                }
            }

            // ==================== E1: CLINICAL SAFETY QUICK-FILTERS ====================
            item {
                SteadiCard {
                    DotSectionHeader(
                        title = "Clinical Safety Filters",
                        trailing = "${matchingExerciseCount} MOVES SAFE",
                        dotColor = if (state.checkIn.safetyFilters.activeCount > 0) ext.statusBreath
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SafetyToggleChip(
                            label = "Supine Only",
                            checked = state.checkIn.safetyFilters.supineOnly,
                            tag = "safety_supine",
                            onClick = { onToggleSafety { it.copy(supineOnly = !it.supineOnly) } }
                        )
                        SafetyToggleChip(
                            label = "Zero Neck Strain",
                            checked = state.checkIn.safetyFilters.neckSafe,
                            tag = "safety_neck",
                            onClick = { onToggleSafety { it.copy(neckSafe = !it.neckSafe) } }
                        )
                        SafetyToggleChip(
                            label = "Zero Wrist Load",
                            checked = state.checkIn.safetyFilters.wristSafe,
                            tag = "safety_wrist",
                            onClick = { onToggleSafety { it.copy(wristSafe = !it.wristSafe) } }
                        )
                        SafetyToggleChip(
                            label = "No Twisting",
                            checked = state.checkIn.safetyFilters.noTwist,
                            tag = "safety_twist",
                            onClick = { onToggleSafety { it.copy(noTwist = !it.noTwist) } }
                        )
                        SafetyToggleChip(
                            label = "Migraine / Visual",
                            checked = state.checkIn.safetyFilters.migraineSafe,
                            tag = "safety_migraine",
                            onClick = { onToggleSafety { it.copy(migraineSafe = !it.migraineSafe) } }
                        )
                        SafetyToggleChip(
                            label = if (state.preferences.pinPtRoutinesOnHome) "Pin PT: ON" else "Pin PT",
                            checked = state.preferences.pinPtRoutinesOnHome,
                            tag = "toggle_pin_pt_today",
                            onClick = { onTogglePinPt(!state.preferences.pinPtRoutinesOnHome) }
                        )
                    }
                }
            }

            // ==================== DURATION, E5 PROP STRIP & PRIMARY CTA ====================
            item {
                SteadiCard {
                    DotSectionHeader(
                        title = "Time Budget",
                        trailing = "${state.checkIn.targetMinutes} MIN"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 5, 10, 15, 20).forEach { min ->
                            val selected = state.checkIn.targetMinutes == min
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDuration(min) }
                                    .testTag("duration_${min}m"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${min}m",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // E5: Pre-Start Pillow & Prop Quick-Check Strip
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, ext.hairline.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PROPS · $safePropHint",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onStartGenerated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_routine_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.checkIn.movementPosture == MovementPosture.BED_SUPINE) "FILTER, & BEGIN"
                            else "FILTER, & BEGIN · ${state.checkIn.movementPosture.shortLabel}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBreather,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("open_breather_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.hairline)
                        ) {
                            Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BREATH", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onLogRestDay,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("log_rest_day_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.hairline)
                        ) {
                            Icon(Icons.Rounded.Hotel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("REST DAY", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenOutsideActivity,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("today_log_outside_activity_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.statusExternal.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "WALK · SWIM · SPORT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.statusExternal,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenPtVisit,
                            modifier = Modifier
                                .weight(0.75f)
                                .heightIn(min = 48.dp)
                                .testTag("today_log_pt_visit_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.statusBreath.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "+ PT VISIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.statusBreath,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // ==================== QUICK-RESUME CURATED TEMPLATES ====================
            item {
                DotSectionHeader(
                    title = "Quick-Resume Templates",
                    trailing = "ENERGY ≤ ${state.checkIn.batteryLevel}",
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                val matching = state.routines
                    .filter { it.targetEnergy <= state.checkIn.batteryLevel }
                val recommended = (if (matching.isNotEmpty()) matching else state.routines)
                    .sortedBy { kotlin.math.abs(it.targetEnergy - state.checkIn.batteryLevel) }
                    .take(4)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recommended.forEach { routine ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onLaunchRoutine(routine) }
                                .testTag("quick_template_${routine.id}"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.hairline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "BATT ${routine.targetEnergy}/5 · ${formatTimeSec(routine.totalSeconds)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = routine.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = routine.propSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Start ${routine.name}",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Rest/Session reassuring footer
            state.sessions.firstOrNull()?.let { latest ->
                item {
                    val statusTint = when (latest.statusEnum) {
                        SessionStatus.REST_DAY -> ext.statusRest
                        SessionStatus.BREATH_ONLY -> ext.statusBreath
                        SessionStatus.EMERGENCY_STOPPED -> ext.statusStopped
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, ext.hairline.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusTint)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Latest: ${latest.routineName} · ${latest.statusEnum.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyToggleChip(
    label: String,
    checked: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSteadiColors.current
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (checked) ext.statusBreath.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (checked) ext.statusBreath else ext.hairline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (checked) ext.statusBreath else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
