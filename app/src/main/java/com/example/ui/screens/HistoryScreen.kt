package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExportHelper
import com.example.data.PtVisitEntity
import com.example.data.SessionStatus
import com.example.data.WorkoutSessionEntity
import com.example.ui.components.DotSectionHeader
import com.example.ui.components.SteadiCard
import com.example.ui.components.SteadiStreakTrackerCard
import com.example.ui.components.formatTimeSec
import com.example.ui.theme.LocalSteadiColors
import com.example.viewmodel.SteadiUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    COMPLETED("Completed"),
    STOPPED("Stopped"),
    EXTERNAL("Outside"),
    REST("Rest / Breath")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    state: SteadiUiState,
    onToggleFavorite: (WorkoutSessionEntity) -> Unit,
    onDelete: (WorkoutSessionEntity) -> Unit,
    onRepeat: (WorkoutSessionEntity) -> Unit,
    onOpenOutsideActivity: () -> Unit,
    onOpenPtVisit: () -> Unit,
    onAddExerciseFromVisit: (PtVisitEntity) -> Unit,
    onDeletePtVisit: (PtVisitEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val ext = LocalSteadiColors.current
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var activeTagFilter by remember { mutableStateOf<String?>(null) }

    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    val (currentStreakDays, totalHonoredDays) = remember(state.sessions, state.ptVisits) {
        computeHonoredStreak(
            timestampsMs = state.sessions.map { it.timestampMs } + state.ptVisits.map { it.timestampMs }
        )
    }

    val outsideSessions = remember(state.sessions) {
        state.sessions.filter { it.statusEnum == SessionStatus.EXTERNAL_ACTIVITY }
    }

    val filtered = remember(state.sessions, filter, activeTagFilter) {
        state.sessions.filter { s ->
            val passFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.FAVORITES -> s.isFavorite
                HistoryFilter.COMPLETED -> s.statusEnum == SessionStatus.COMPLETED || s.statusEnum == SessionStatus.MICRO_RESET
                HistoryFilter.STOPPED -> s.statusEnum == SessionStatus.EMERGENCY_STOPPED
                HistoryFilter.EXTERNAL -> s.statusEnum == SessionStatus.EXTERNAL_ACTIVITY
                HistoryFilter.REST -> s.statusEnum == SessionStatus.REST_DAY || s.statusEnum == SessionStatus.BREATH_ONLY
            }
            val passTag = activeTagFilter == null || activeTagFilter in s.tags
            passFilter && passTag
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
                Column {
                    Text("HISTORY", style = MaterialTheme.typography.displaySmall)
                    Text(
                        text = "${state.sessions.size} entries · rest days honored",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // STEADI STREAK turtle line tracker with milestone clusters (Days 1, 3, 5, 7, 10, 14, 21)
            item {
                SteadiStreakTrackerCard(
                    currentStreakDays = currentStreakDays,
                    totalHonoredDays = totalHonoredDays
                )
            }

            // Monthly Rest-Day-Friendly Dot-Matrix Consistency Calendar
            item {
                MonthlyConsistencyCard(sessions = state.sessions)
            }

            // F4: Energy Before vs After Delta Insight + F5 Export Buttons
            item {
                SteadiCard {
                    val avgDelta = state.averageEnergyDelta
                    val totalFlights = state.sessions.sumOf { it.stairFlights ?: 0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AVG ENERGY DELTA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    avgDelta == null -> "—"
                                    avgDelta > 0 -> "+${"%.1f".format(avgDelta)}"
                                    else -> "%.1f".format(avgDelta)
                                },
                                style = MaterialTheme.typography.displaySmall,
                                color = when {
                                    avgDelta == null -> MaterialTheme.colorScheme.onSurface
                                    avgDelta >= 0 -> ext.statusBreath
                                    else -> ext.statusStopped
                                }
                            )
                        }
                        if (!state.preferences.hideStairCounter) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("STAIRS LOGGED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${totalFlights}f",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = ext.statusExternal
                                )
                                Text(
                                    text = "≈ ${totalFlights * 10} steps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // F5: Doctor / PT Summary Export (zero storage permission share sheet)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { ExportHelper.shareSessionsCsv(context, state.sessions) },
                            enabled = state.sessions.isNotEmpty(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_csv_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { ExportHelper.shareSessionsJson(context, state.sessions, state.ptVisits) },
                            enabled = state.sessions.isNotEmpty() || state.ptVisits.isNotEmpty(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_json_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Dedicated Outside Activity Section (mirrors PT Visits card)
            item {
                SteadiCard(borderColor = ext.statusExternal.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DotSectionHeader(
                            title = "Outside Activity",
                            trailing = "${outsideSessions.size}",
                            dotColor = ext.statusExternal,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenOutsideActivity() }
                                .testTag("history_log_outside_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = ext.statusExternal
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ACTIVITY", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }

                    if (outsideSessions.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Log walks, swimming, gentle sports, or stair flights to honor movement beyond bed routines.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            outsideSessions.take(5).forEach { activity ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, ext.hairline)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (!state.preferences.hideStairCounter && activity.stairFlights != null && activity.stairFlights > 0) Icons.Rounded.Stairs
                                                    else Icons.AutoMirrored.Rounded.DirectionsWalk,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                    tint = ext.statusExternal
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = dateFmt.format(Date(activity.timestampMs)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.statusExternal,
                                                    maxLines = 1
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDelete(activity) },
                                                modifier = Modifier.testTag("outside_card_delete_${activity.id}")
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete activity", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = activity.routineName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val deltaStr = activity.batteryDelta?.let {
                                            if (it > 0) " · Δ+$it" else " · Δ$it"
                                        } ?: ""
                                        val durationPart = if (activity.durationSec > 0) "${formatTimeSec(activity.durationSec)} · " else ""
                                        val flightsPart = if (!state.preferences.hideStairCounter) {
                                            activity.stairFlights?.takeIf { it > 0 }?.let { " · ${it}f (≈${it * 10})" } ?: ""
                                        } else ""
                                        Text(
                                            text = "${durationPart}Batt ${activity.batteryBefore}/5$deltaStr$flightsPart",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (activity.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = activity.note,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (outsideSessions.size > 5) {
                                Text(
                                    text = "Showing 5 most recent · filter OUTSIDE below to view all ${outsideSessions.size}.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated Physical Therapy Visits Section
            item {
                SteadiCard(borderColor = ext.statusBreath.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DotSectionHeader(
                            title = "Physical Therapy Visits",
                            trailing = "${state.ptVisits.size}",
                            dotColor = ext.statusBreath,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenPtVisit() }
                                .testTag("history_log_pt_visit_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = ext.statusBreath
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PT VISIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }

                    if (state.ptVisits.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Log PT visits to record what you worked on and quickly add prescribed exercises into your offline bank.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.ptVisits.forEach { visit ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, ext.hairline)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    Icons.Rounded.MedicalServices,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                    tint = ext.statusBreath
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = dateFmt.format(Date(visit.timestampMs)) +
                                                        if (visit.providerName.isNotBlank()) " · ${visit.providerName}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.statusBreath,
                                                    maxLines = 1
                                                )
                                            }
                                            IconButton(onClick = { onDeletePtVisit(visit) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete PT visit", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = visit.workedOnSummary.ifBlank { "General PT Session" },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (visit.workedOnZones.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Zones: ${visit.workedOnZones.joinToString(", ") { it.label }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (visit.notes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(visit.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Batt ${visit.batteryBefore}→${visit.batteryAfter ?: visit.batteryBefore} · ${visit.exercisesAddedCount} added",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedButton(
                                                onClick = { onAddExerciseFromVisit(visit) },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("add_ex_from_pt_${visit.id}"),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("ADD EXERCISE", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // E4: Flare Tag Pattern Insights
            if (state.flareTagInsights.isNotEmpty()) {
                item {
                    SteadiCard {
                        DotSectionHeader(
                            title = "Flare Tag Patterns",
                            trailing = if (activeTagFilter != null) "TAP TO CLEAR" else "TAP TO FILTER",
                            dotColor = ext.emergencyRed
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.flareTagInsights.forEach { insight ->
                                val selected = activeTagFilter == insight.tag
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeTagFilter = if (selected) null else insight.tag },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) ext.emergencyRed else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) ext.emergencyRed else ext.hairline)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text(
                                            text = "${insight.tag} · ${insight.count}×",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Avg batt ${"%.1f".format(insight.averageBattery)}" +
                                                (insight.mostStoppedExercise?.let { " · $it" } ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Filter bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { f ->
                        val active = filter == f
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { filter = f }
                                .testTag("history_filter_${f.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.hairline)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = f.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SteadiCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_empty_history_1798599894147),
                                contentDescription = stringResource(R.string.empty_history_cd),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No sessions here yet.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Even two calm breaths in bed or logging a rest day counts toward consistency.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    val statusTint = when (session.statusEnum) {
                        SessionStatus.REST_DAY -> ext.statusRest
                        SessionStatus.BREATH_ONLY -> ext.statusBreath
                        SessionStatus.EMERGENCY_STOPPED -> ext.statusStopped
                        SessionStatus.EXTERNAL_ACTIVITY -> ext.statusExternal
                        else -> MaterialTheme.colorScheme.primary
                    }

                    SteadiCard(borderColor = if (session.isFavorite) ext.emergencyRed.copy(alpha = 0.45f) else ext.hairline) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(statusTint)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${session.statusEnum.label.uppercase()} · ${dateFmt.format(Date(session.timestampMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusTint
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavorite(session) },
                                modifier = Modifier.testTag("fav_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = if (session.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite session",
                                    tint = if (session.isFavorite) ext.emergencyRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDelete(session) },
                                modifier = Modifier.testTag("delete_session_${session.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session")
                            }
                        }

                        Text(
                            text = session.routineName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (session.durationSec > 0) {
                                Text(
                                    text = formatTimeSec(session.durationSec),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val deltaStr = session.batteryDelta?.let {
                                if (it > 0) " · Δ+$it" else " · Δ$it"
                            } ?: ""
                            Text(
                                text = "Batt ${session.batteryBefore}/5$deltaStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!state.preferences.hideStairCounter) {
                                session.stairFlights?.let { flights ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Stairs, contentDescription = null, modifier = Modifier.size(13.dp), tint = ext.statusExternal)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${flights}f (≈${flights * 10})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.statusExternal
                                        )
                                    }
                                }
                            }
                        }

                        if (session.tags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                session.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.emergencyRed.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.emergencyRed,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (session.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = session.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (session.statusEnum != SessionStatus.REST_DAY && session.statusEnum != SessionStatus.EXTERNAL_ACTIVITY && session.statusEnum != SessionStatus.BREATH_ONLY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onRepeat(session) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REPEAT", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyConsistencyCard(sessions: List<WorkoutSessionEntity>) {
    val ext = LocalSteadiColors.current
    val cal = remember { Calendar.getInstance() }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthName = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }

    val dayStatusMap = remember(sessions, year, month) {
        val map = mutableMapOf<Int, SessionStatus>()
        val temp = Calendar.getInstance()
        sessions.forEach { s ->
            temp.timeInMillis = s.timestampMs
            if (temp.get(Calendar.YEAR) == year && temp.get(Calendar.MONTH) == month) {
                val d = temp.get(Calendar.DAY_OF_MONTH)
                // Prefer showing completed > external > breath > stopped > rest
                if (!map.containsKey(d)) map[d] = s.statusEnum
            }
        }
        map
    }

    val honoredDays = dayStatusMap.size

    SteadiCard {
        DotSectionHeader(
            title = monthName,
            trailing = "$honoredDays / $daysInMonth DAYS HONORED",
            dotColor = ext.statusBreath
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 7-column LED dot calendar grid
        val rows = (daysInMonth + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (c in 0 until 7) {
                        val day = r * 7 + c + 1
                        if (day <= daysInMonth) {
                            val st = dayStatusMap[day]
                            val dotColor = when (st) {
                                SessionStatus.COMPLETED, SessionStatus.MICRO_RESET -> MaterialTheme.colorScheme.primary
                                SessionStatus.BREATH_ONLY -> ext.statusBreath
                                SessionStatus.REST_DAY -> ext.statusRest
                                SessionStatus.EMERGENCY_STOPPED -> ext.statusStopped
                                SessionStatus.EXTERNAL_ACTIVITY -> ext.statusExternal
                                null -> ext.dotInactive.copy(alpha = 0.38f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (st != null) dotColor.copy(alpha = 0.22f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (st != null) 14.dp else 7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(34.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniDotLegend(MaterialTheme.colorScheme.primary, "Moved")
            MiniDotLegend(ext.statusExternal, "Outside")
            MiniDotLegend(ext.statusBreath, "Breath")
            MiniDotLegend(ext.statusRest, "Rest")
            MiniDotLegend(ext.statusStopped, "Stopped")
        }
    }
}

@Composable
private fun MiniDotLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun computeHonoredStreak(timestampsMs: List<Long>): Pair<Int, Int> {
    if (timestampsMs.isEmpty()) return 0 to 0
    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val honoredKeys = timestampsMs.map { dayFmt.format(Date(it)) }.toSet()
    val totalDays = honoredKeys.size

    val cal = Calendar.getInstance()
    val todayKey = dayFmt.format(cal.time)
    val startCal = Calendar.getInstance()
    if (todayKey !in honoredKeys) {
        // Still allow an active streak from yesterday until today's check-in is logged
        startCal.add(Calendar.DAY_OF_YEAR, -1)
        if (dayFmt.format(startCal.time) !in honoredKeys) {
            return 0 to totalDays
        }
    }

    var streak = 0
    while (dayFmt.format(startCal.time) in honoredKeys) {
        streak++
        startCal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak to totalDays
}
