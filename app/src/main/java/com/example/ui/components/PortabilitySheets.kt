package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.RoutineEntity
import com.example.entitlement.EntitlementSnapshot
import com.example.portability.PortableRoutinePayload
import com.example.ui.theme.LocalSteadiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrRoutineExportSheet(
    routine: RoutineEntity,
    qrBitmap: Bitmap?,
    deepLink: String,
    moveCount: Int,
    entitlement: EntitlementSnapshot,
    onShareJsonFile: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val ext = LocalSteadiColors.current
    val blockedByCeiling = !entitlement.canExportMoves(moveCount)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotSectionHeader(
                    title = "Share / QR Export",
                    trailing = "$moveCount MOVES",
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close share dialog")
                }
            }

            Text(
                text = routine.name,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ext.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (entitlement.enforcementEnabled) {
                        "Tier ${entitlement.activeTier.label}: export ceiling is ${entitlement.displayExportCeiling} moves per share (unlimited exports)."
                    } else {
                        "Pre-launch unlocked: $moveCount moves · Simulated ${entitlement.activeTier.label} ceiling is ${entitlement.displayExportCeiling} moves/export."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (blockedByCeiling) ext.emergencyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (blockedByCeiling) {
                Text(
                    text = "This routine exceeds the simulated ${entitlement.activeTier.label} export limit (${entitlement.displayExportCeiling} moves). Importing and private full-app backups remain free forever.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.emergencyRed,
                    textAlign = TextAlign.Center
                )
            } else if (qrBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ext.hairline)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Offline QR code for ${routine.name}",
                        modifier = Modifier
                            .size(220.dp)
                            .padding(12.dp)
                    )
                }
                Text(
                    text = "Offline QR (steadipace.routine.v1) — no cloud or account required.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onShareJsonFile,
                enabled = !blockedByCeiling,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("export_routine_json_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("SHARE .STEADIPACE.JSON", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("SteadiPace Deep Link", deepLink))
                    onCopyMessage("Copied steadipace://import link.")
                },
                enabled = !blockedByCeiling,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("copy_routine_link_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("COPY DEEP LINK", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineImportSheet(
    preview: PortableRoutinePayload?,
    onDecodeRaw: (String) -> Unit,
    onDecodeQrUri: (android.net.Uri) -> Unit,
    onConfirmImport: (PortableRoutinePayload) -> Unit,
    onClearPreview: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val ext = LocalSteadiColors.current
    var pastedText by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker for QR screenshots/images
    val qrPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onDecodeQrUri(uri)
    }

    // Zero-permission SAF picker for .steadipace.json / .json files
    val jsonFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                pastedText = content
                onDecodeRaw(content)
            }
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
                DotSectionHeader(title = "Import Routine (Always Free)", modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close import dialog")
                }
            }

            if (preview != null) {
                SteadiCard(borderColor = ext.statusBreath) {
                    Text(
                        text = preview.origin.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.statusBreath
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = preview.title, style = MaterialTheme.typography.titleLarge)
                    if (preview.prescriberHeader.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Prescriber: ${preview.prescriberHeader}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (preview.flareGuidanceNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Flare guidance: ${preview.flareGuidanceNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.emergencyRed
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${preview.moves.size} moves · Energy ${preview.targetEnergy}/5 · Locale ${preview.localeTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { onConfirmImport(preview) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_import_routine_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("IMPORT INTO LIBRARY", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onClearPreview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("PICK ANOTHER", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Text(
                    text = "Import .steadipace.json files, offline QR screenshots, or steadipace://import links. Zero permissions or accounts required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { jsonFilePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("import_json_file_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON FILE", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            qrPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("import_qr_image_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("QR IMAGE", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text("Paste .steadipace.json or steadipace://import link") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_raw_text_input")
                )

                Button(
                    onClick = { onDecodeRaw(pastedText) },
                    enabled = pastedText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("preview_import_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("PREVIEW ROUTINE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
