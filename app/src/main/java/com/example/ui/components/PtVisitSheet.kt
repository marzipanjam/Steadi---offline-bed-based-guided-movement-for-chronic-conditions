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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.example.data.PtVisitEntity
import com.example.ui.theme.LocalSteadiColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PtVisitSheet(
    defaultBattery: Int,
    onSaveVisit: (
        providerName: String,
        workedOnSummary: String,
        zones: List<BodyZone>,
        notes: String,
        batteryBefore: Int,
        batteryAfter: Int,
        onSaved: (PtVisitEntity) -> Unit
    ) -> Unit,
    onAddExerciseFromVisit: (PtVisitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSteadiColors.current

    var providerName by remember { mutableStateOf("") }
    var workedOnSummary by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var batteryBefore by remember { mutableIntStateOf(defaultBattery) }
    var batteryAfter by remember { mutableIntStateOf(defaultBattery) }
    val selectedZones = remember { mutableStateListOf<BodyZone>() }
    var savedVisitPrompt by remember { mutableStateOf<PtVisitEntity?>(null) }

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
        val saved = savedVisitPrompt
        if (saved != null) {
            // Explicit post-visit prompt to add exercises from the session to Steadi's offline bank
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ext.statusBreath.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MedicalServices,
                        contentDescription = null,
                        tint = ext.statusBreath,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "PT VISIT SAVED",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Would you like to add any exercises from this physical therapy session directly into your Steadi exercise bank so they're narrated offline?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onAddExerciseFromVisit(saved) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("prompt_add_exercise_from_pt"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ADD EXERCISE TO BANK", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prompt_skip_add_pt_exercise"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("MAYBE LATER", style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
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
                    DotSectionHeader(
                        title = "Log Physical Therapy Visit",
                        dotColor = ext.statusBreath,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_pt_visit_sheet")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close PT visit sheet")
                    }
                }

                OutlinedTextField(
                    value = providerName,
                    onValueChange = { providerName = it },
                    label = { Text("PT / Clinic name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pt_visit_provider_input")
                )

                OutlinedTextField(
                    value = workedOnSummary,
                    onValueChange = { workedOnSummary = it },
                    label = { Text("What did you work on? (e.g., SI joint stability)") },
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("pt_visit_worked_on_input")
                )

                DotSectionHeader(title = "Areas Worked On")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BodyZone.entries.filter { it != BodyZone.GENERAL }.forEach { zone ->
                        val chosen = zone in selectedZones
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (chosen) selectedZones.remove(zone) else selectedZones.add(zone)
                                }
                                .testTag("pt_zone_${zone.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (chosen) ext.statusBreath else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (chosen) ext.statusBreath else ext.hairline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = zone.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes, cues, homework, or soreness") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("pt_visit_notes_input")
                )

                SteadiCard {
                    RetroBatteryMeter(
                        selectedLevel = batteryBefore,
                        onSelectLevel = { batteryBefore = it },
                        title = "Energy Before Visit",
                        showDescriptions = false
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    RetroBatteryMeter(
                        selectedLevel = batteryAfter,
                        onSelectLevel = { batteryAfter = it },
                        title = "Energy After Visit",
                        showDescriptions = false
                    )
                }

                Button(
                    onClick = {
                        onSaveVisit(
                            providerName,
                            workedOnSummary,
                            selectedZones.toList(),
                            notes,
                            batteryBefore,
                            batteryAfter
                        ) { entity ->
                            savedVisitPrompt = entity
                        }
                    },
                    enabled = workedOnSummary.isNotBlank() || selectedZones.isNotEmpty() || notes.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_pt_visit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("SAVE VISIT & CONTINUE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
