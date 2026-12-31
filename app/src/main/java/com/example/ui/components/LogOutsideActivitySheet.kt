package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CustomTagEntity
import com.example.ui.theme.LocalSteadiColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogOutsideActivitySheet(
    defaultBattery: Int,
    sportTags: List<CustomTagEntity>,
    symptomTags: List<CustomTagEntity>,
    onAddCustomSport: (String) -> Unit,
    onSave: (
        activityName: String,
        durationMinutes: Int,
        stairFlights: Int?,
        batteryBefore: Int,
        batteryAfter: Int,
        tags: List<String>,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSteadiColors.current

    val presetNames = listOf("Walking", "Swimming", "Walking Up Stairs", "Lifting Weight", "Sex / Intimacy")
    val allSports = remember(sportTags) {
        (presetNames + sportTags.map { it.label }).distinct()
    }

    var selectedActivity by remember { mutableStateOf("Walking") }
    var customSportInput by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(10) }
    var stairFlights by remember { mutableIntStateOf(2) }
    var batteryBefore by remember { mutableIntStateOf(defaultBattery) }
    var batteryAfter by remember { mutableIntStateOf(defaultBattery) }
    val selectedTags = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }

    val isStairs = selectedActivity.contains("stair", ignoreCase = true)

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotSectionHeader(
                    title = "Log Outside Activity",
                    dotColor = ext.statusExternal,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_outside_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close outside activity sheet")
                }
            }

            Text(
                text = "Track movement outside Steadi so your daily pacing stays honest and visible.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Sport / Activity picker chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allSports.forEach { sport ->
                    val selected = sport.equals(selectedActivity, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedActivity = sport }
                            .testTag("sport_chip_${sport.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ext.statusExternal else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ext.statusExternal else ext.hairline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = sportIconFor(sport),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = sport,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Add your own sport
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customSportInput,
                    onValueChange = { customSportInput = it },
                    label = { Text("Add your own sport or activity") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_sport_input")
                )
                IconButton(
                    onClick = {
                        val cleaned = customSportInput.trim()
                        if (cleaned.isNotEmpty()) {
                            onAddCustomSport(cleaned)
                            selectedActivity = cleaned
                            customSportInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("add_custom_sport_button")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Add custom sport",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            // Dedicated stair flights stepper (flights of ~10 stairs)
            if (isStairs) {
                SteadiCard(borderColor = ext.statusExternal.copy(alpha = 0.5f)) {
                    DotSectionHeader(
                        title = "Flights of Stairs",
                        trailing = "≈ ${stairFlights * 10} STAIRS",
                        dotColor = ext.statusExternal
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Each flight is estimated at ~10 stairs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { stairFlights = (stairFlights - 1).coerceAtLeast(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("stairs_minus_button")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease flights")
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$stairFlights",
                                style = MaterialTheme.typography.displayMedium,
                                color = ext.statusExternal
                            )
                            Text(
                                text = if (stairFlights == 1) "FLIGHT" else "FLIGHTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                        IconButton(
                            onClick = { stairFlights = (stairFlights + 1).coerceAtMost(100) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("stairs_plus_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase flights")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 3, 5, 10).forEach { quick ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { stairFlights = quick },
                                shape = RoundedCornerShape(10.dp),
                                color = if (stairFlights == quick) ext.statusExternal else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${quick}f",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (stairFlights == quick) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Duration picker
            SteadiCard {
                DotSectionHeader(title = "Duration", trailing = "$durationMinutes MIN")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5, 10, 15, 20, 30, 45).forEach { min ->
                        val selected = durationMinutes == min
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { durationMinutes = min }
                                .testTag("outside_duration_$min"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${min}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Energy before / after (powers F4 Delta insights!)
            SteadiCard {
                RetroBatteryMeter(
                    selectedLevel = batteryBefore,
                    onSelectLevel = { batteryBefore = it },
                    title = "Energy Before",
                    showDescriptions = false
                )
                Spacer(modifier = Modifier.height(14.dp))
                RetroBatteryMeter(
                    selectedLevel = batteryAfter,
                    onSelectLevel = { batteryAfter = it },
                    title = "Energy After",
                    showDescriptions = false
                )
            }

            // Optional symptom tags
            if (symptomTags.isNotEmpty()) {
                DotSectionHeader(title = "Optional Symptom Tags")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    symptomTags.take(10).forEach { tag ->
                        val chosen = tag.label in selectedTags
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (chosen) selectedTags.remove(tag.label) else selectedTags.add(tag.label)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (chosen) ext.emergencyRed else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (chosen) ext.emergencyRed else ext.hairline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional note (pace, rest breaks, weights)") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("outside_note_input")
            )

            Button(
                onClick = {
                    val finalActivity = customSportInput.trim().ifEmpty { selectedActivity }
                    onSave(
                        finalActivity,
                        durationMinutes,
                        if (finalActivity.contains("stair", ignoreCase = true)) stairFlights else null,
                        batteryBefore,
                        batteryAfter,
                        selectedTags.toList(),
                        note
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_outside_activity_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("LOG ACTIVITY TO HISTORY", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun sportIconFor(label: String): ImageVector = when {
    label.contains("swim", ignoreCase = true) || label.contains("pool", ignoreCase = true) -> Icons.Rounded.Pool
    label.contains("walk", ignoreCase = true) && !label.contains("stair", ignoreCase = true) -> Icons.AutoMirrored.Rounded.DirectionsWalk
    label.contains("stair", ignoreCase = true) -> Icons.Rounded.Stairs
    label.contains("lift", ignoreCase = true) || label.contains("weight", ignoreCase = true) -> Icons.Rounded.FitnessCenter
    label.contains("sex", ignoreCase = true) || label.contains("intim", ignoreCase = true) -> Icons.Rounded.Favorite
    else -> Icons.Rounded.SportsScore
}
