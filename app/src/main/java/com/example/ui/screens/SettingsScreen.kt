package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.audio.PiperStatus
import com.example.audio.PiperVoice
import com.example.data.BodyZone
import com.example.data.CustomTagEntity
import com.example.data.NoiseMode
import com.example.data.SafetyFilters
import com.example.entitlement.SteadiCapability
import com.example.entitlement.SteadiTier
import com.example.ui.components.DotSectionHeader
import com.example.ui.components.SteadiCard
import com.example.ui.components.TurtleDotGlyph
import com.example.ui.theme.LocalSteadiColors
import com.example.ui.theme.SteadiDarkMode
import com.example.ui.theme.SteadiThemeFamily
import com.example.viewmodel.SteadiUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SteadiUiState,
    onSelectTheme: (SteadiThemeFamily) -> Unit,
    onSelectDarkMode: (SteadiDarkMode) -> Unit,
    onTtsEnabled: (Boolean) -> Unit,
    onSelectPiperVoice: (PiperVoice) -> Unit,
    piperStatus: PiperStatus,
    onTtsRate: (Float) -> Unit,
    onTtsVolume: (Float) -> Unit,
    onPreviewVoice: (Float) -> Unit,
    onRetryVoice: () -> Unit,
    onChimesEnabled: (Boolean) -> Unit,
    onNoiseMode: (NoiseMode) -> Unit,
    onNoiseVolume: (Float) -> Unit,
    onEyesClosedAutoDim: (Boolean) -> Unit,
    onDarkroomRedFilter: (Boolean) -> Unit,
    onReducedMotion: (Boolean) -> Unit,
    onHapticsEnabled: (Boolean) -> Unit,
    onHideStairCounter: (Boolean) -> Unit,
    onToggleHiddenBodyZone: (BodyZone) -> Unit,
    onDefaultSafety: (SafetyFilters) -> Unit,
    onPinPtRoutinesOnHome: (Boolean) -> Unit = {},
    onAutoApplyRecoveryStepBack: (Boolean) -> Unit = {},
    onSomatrixAutoPrompt: (Boolean) -> Unit = {},
    onExportFullBackup: () -> Unit = {},
    onRestoreFullBackupJson: (String) -> Unit = {},
    onOpenImportSheet: () -> Unit = {},
    onSendLatestToSomatrix: () -> Unit = {},
    onApplyLicenseKey: (String) -> Unit = {},
    onSetSimulatedTier: (String?) -> Unit = {},
    onNudgeChange: (Boolean, Int, Int) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onAddCustomSport: (String) -> Unit,
    onDeleteTag: (CustomTagEntity) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val ext = LocalSteadiColors.current
    val prefs = state.preferences
    var newTagText by remember { mutableStateOf("") }
    var newSportText by remember { mutableStateOf("") }
    var licenseInput by remember(prefs.storedLicenseKey) { mutableStateOf(prefs.storedLicenseKey) }
    var versionTapCount by remember { mutableStateOf(0) }
    val showDevSimulator = BuildConfig.DEBUG || versionTapCount >= 5

    val restoreBackupPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!json.isNullOrBlank()) {
                onRestoreFullBackupJson(json)
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNudgeChange(true, prefs.nudgeHour, prefs.nudgeMinute)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TurtleDotGlyph(
                        modifier = Modifier.size(30.dp),
                        dotColor = MaterialTheme.colorScheme.primary,
                        accentColor = ext.emergencyRed
                    )
                    Column {
                        Text("SETTINGS", style = MaterialTheme.typography.displaySmall)
                        Text(
                            text = "SteadiPace · Bed Movement · 100% offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ==================== OFFLINE TTS, CHIMES & NOISE BED (F2) ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Offline Voice & Audio")
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow("Spoken narration (TTS)", prefs.ttsEnabled, "toggle_tts", onTtsEnabled)
                    Spacer(modifier = Modifier.height(6.dp))
                    val activePiper = PiperVoice.fromId(prefs.piperVoiceId)
                    Text(
                        text = "Bundled Voices · English (GB)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Alba and Eoin (VCTK p245) are licensed CC BY 4.0 and run 100% offline with zero fallback voice banks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PiperVoice.entries.forEach { voice ->
                            val selected = activePiper == voice
                            val statusLabel = when {
                                selected && piperStatus is PiperStatus.Loading && piperStatus.voice == voice -> "LOADING…"
                                selected && piperStatus is PiperStatus.Ready && piperStatus.voice == voice -> "READY"
                                selected && piperStatus is PiperStatus.Error && piperStatus.voice == voice -> "ERROR"
                                selected -> "ACTIVE"
                                else -> "BUNDLED"
                            }
                            val dotColor = when {
                                selected && piperStatus is PiperStatus.Ready && piperStatus.voice == voice -> ext.statusBreath
                                selected && piperStatus is PiperStatus.Error && piperStatus.voice == voice -> ext.emergencyRed
                                selected -> MaterialTheme.colorScheme.primary
                                else -> ext.dotInactive
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectPiperVoice(voice)
                                        onPreviewVoice(prefs.ttsRate)
                                    }
                                    .testTag("piper_voice_${voice.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = voice.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${voice.accent} · ${voice.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (piperStatus is PiperStatus.Error) {
                        Spacer(modifier = Modifier.height(8.dp))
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
                                    text = "Voice unavailable: ${piperStatus.message}. A gentle bell chime plays instead.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.emergencyRed,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onRetryVoice,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("retry_piper_voice_button"),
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
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Voice Volume · ${(prefs.ttsVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = prefs.ttsVolume,
                        onValueChange = onTtsVolume,
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("tts_volume_slider")
                    )
                    Text(
                        text = "Voice Speed · ${"%.2f".format(prefs.ttsRate)}×",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = prefs.ttsRate,
                        onValueChange = onTtsRate,
                        valueRange = 0.6f..1.4f
                    )
                    OutlinedButton(
                        onClick = { onPreviewVoice(prefs.ttsRate) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("preview_voice_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PREVIEW ${activePiper.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow("Transition chimes", prefs.chimesEnabled, "toggle_chimes", onChimesEnabled)

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Ambient Noise Bed (Offline)", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoiseMode.entries.forEach { mode ->
                            val selected = prefs.noiseMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onNoiseMode(mode) }
                                    .testTag("noise_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.label.replace(" Noise", "").uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (prefs.noiseMode != NoiseMode.OFF) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Noise Volume · ${(prefs.noiseVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = prefs.noiseVolume,
                            onValueChange = onNoiseVolume,
                            valueRange = 0.05f..0.8f
                        )
                    }
                }
            }

            // ==================== SENSORY & ACCESSIBILITY (A2, A3) ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Sensory & Accessibility")
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow("Start workouts in eyes-closed dim", prefs.eyesClosedAutoDim, "toggle_auto_dim", onEyesClosedAutoDim)
                    ToggleRow("2 AM Darkroom red filter", prefs.darkroomRedFilter, "toggle_darkroom", onDarkroomRedFilter)
                    ToggleRow("Subtle haptic dot ticks", prefs.hapticsEnabled, "toggle_haptics", onHapticsEnabled)
                    ToggleRow("Reduced motion (migraine safe)", prefs.reducedMotion, "toggle_reduced_motion", onReducedMotion)
                    ToggleRow("Hide stair flight counter in History", prefs.hideStairCounter, "toggle_hide_stairs", onHideStairCounter)

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Flare Map Limbs (Today Page)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap a limb to hide or show it on the body flare map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BodyZone.limbZones.forEach { limb ->
                            val isHidden = limb in prefs.hiddenBodyZones
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleHiddenBodyZone(limb) }
                                    .testTag("toggle_limb_${limb.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isHidden) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isHidden) ext.hairline else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isHidden) "HIDDEN · ${limb.label.uppercase()}" else "SHOWN · ${limb.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==================== THEME MATRIX (LIGHT/DARK/DYNAMIC) ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Aesthetic Theme")
                    Spacer(modifier = Modifier.height(10.dp))

                    // Light / Dark / System mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SteadiDarkMode.entries.forEach { mode ->
                            val selected = prefs.darkMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDarkMode(mode) }
                                    .testTag("dark_mode_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.hairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SteadiThemeFamily.entries.forEach { family ->
                            val selected = prefs.themeFamily == family
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectTheme(family) }
                                    .testTag("theme_${family.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ext.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(family.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(family.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) ext.emergencyRed else ext.dotInactive)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==================== DEFAULT CLINICAL SAFETY (E1) ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Default Safety Filters")
                    Spacer(modifier = Modifier.height(6.dp))
                    val f = prefs.defaultSafetyFilters
                    ToggleRow("Supine only (flat on back)", f.supineOnly, "def_supine") {
                        onDefaultSafety(f.copy(supineOnly = it))
                    }
                    ToggleRow("Zero neck strain", f.neckSafe, "def_neck") {
                        onDefaultSafety(f.copy(neckSafe = it))
                    }
                    ToggleRow("Zero wrist load", f.wristSafe, "def_wrist") {
                        onDefaultSafety(f.copy(wristSafe = it))
                    }
                    ToggleRow("No twisting", f.noTwist, "def_twist") {
                        onDefaultSafety(f.copy(noTwist = it))
                    }
                    ToggleRow("Migraine / Visual safe", f.migraineSafe, "def_migraine") {
                        onDefaultSafety(f.copy(migraineSafe = it))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow("Pin PT routines on Today", prefs.pinPtRoutinesOnHome, "toggle_pin_pt_settings", onPinPtRoutinesOnHome)
                    ToggleRow("Auto-apply 48h −20% recovery step-back", prefs.autoApplyRecoveryStepBack, "toggle_auto_recovery", onAutoApplyRecoveryStepBack)
                }
            }

            // ==================== F6: OPT-IN COMPASSIONATE DAILY NUDGE ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Quiet Daily Nudge", trailing = "%02d:%02d".format(prefs.nudgeHour, prefs.nudgeMinute))
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow(
                        label = "Opt-in gentle daily reminder",
                        checked = prefs.nudgeEnabled,
                        tag = "toggle_daily_nudge"
                    ) { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onNudgeChange(true, prefs.nudgeHour, prefs.nudgeMinute)
                            } else {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            onNudgeChange(enable, prefs.nudgeHour, prefs.nudgeMinute)
                        }
                    }
                    if (prefs.nudgeEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(8 to 30, 10 to 0, 14 to 0, 19 to 30).forEach { (h, m) ->
                                val selected = prefs.nudgeHour == h && prefs.nudgeMinute == m
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onNudgeChange(true, h, m) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "%02d:%02d".format(h, m),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== CUSTOM TAGS & SPORTS MANAGER ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Custom Stop Tags")
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.symptomTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, ext.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tag.label, style = MaterialTheme.typography.labelSmall)
                                    if (!tag.isPreset) {
                                        IconButton(onClick = { onDeleteTag(tag) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${tag.label}", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTagText,
                            onValueChange = { newTagText = it },
                            label = { Text("New stop tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newTagText.isNotBlank()) {
                                    onAddCustomTag(newTagText)
                                    newTagText = ""
                                }
                            },
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add tag", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    DotSectionHeader(title = "Outside Activity Sports", dotColor = ext.statusExternal)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.sportTags.forEach { sport ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.statusExternal.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ext.statusExternal.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(sport.label, style = MaterialTheme.typography.labelSmall)
                                    if (!sport.isPreset) {
                                        IconButton(onClick = { onDeleteTag(sport) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${sport.label}", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newSportText,
                            onValueChange = { newSportText = it },
                            label = { Text("Add custom sport") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newSportText.isNotBlank()) {
                                    onAddCustomSport(newSportText)
                                    newSportText = ""
                                }
                            },
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(ext.statusExternal)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add sport", tint = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }
            }

            // ==================== PORTABILITY, BACKUPS & SOMATRIX BRIDGE ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Portability, Backups & Bridge", trailing = "ZERO CLOUD")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Uncapped private local backups (steadipace_backup.json) and routine/QR imports remain free forever.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportFullBackup,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_full_backup_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("BACKUP JSON", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { restoreBackupPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_full_backup_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("RESTORE", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenImportSheet,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_import_routine_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("IMPORT ROUTINE / QR", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onSendLatestToSomatrix,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_send_somatrix_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("SOMATRIX HANDOFF", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow(
                        label = "Auto-prompt (Your) Somatrix handoff after logs",
                        checked = prefs.somatrixAutoPrompt,
                        tag = "toggle_somatrix_auto_prompt",
                        onToggle = onSomatrixAutoPrompt
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    DotSectionHeader(title = "Offline License Key (Optional)")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = licenseInput,
                            onValueChange = { licenseInput = it },
                            label = { Text("STDP-... or ECOB-...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("license_key_input")
                        )
                        OutlinedButton(
                            onClick = { onApplyLicenseKey(licenseInput) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("apply_license_key_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("VERIFY", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = if (state.entitlement.enforcementEnabled) {
                            "Active tier: ${state.entitlement.activeTier.label}"
                        } else {
                            "Sleeper mode: all features unlocked pre-launch (enforcement off)."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // ==================== OPEN SOURCE & OFFLINE LICENSES ====================
            item {
                SteadiCard {
                    DotSectionHeader(title = "Open Source & Licenses")
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "• SteadiPace & eSpeak-NG phoneme data: GPL-3.0-or-later",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Sherpa-ONNX, ZXing Core, AndroidX, Compose, Room, DataStore, Moshi: Apache-2.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Alba (en_GB-alba-medium) & Eoin (en_GB-vctk-medium p245): CC BY 4.0 (University of Edinburgh DataShare)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Fonts (Inter, Space Grotesk, Space Mono, DotGothic16): SIL OFL 1.1",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { versionTapCount += 1 }
                            .testTag("version_badge"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, ext.hairline)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "STEADIPACE v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.APPLICATION_ID}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showDevSimulator) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, ext.statusBreath.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("dev_tier_simulator_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DotSectionHeader(
                                    title = "Developer Tier Simulator",
                                    trailing = if (state.entitlement.enforcementEnabled) "ENFORCED" else "SLEEPER",
                                    dotColor = ext.statusBreath
                                )
                                Text(
                                    text = "Simulates export ceilings (${state.entitlement.displayExportCeiling} moves/export) while confirming all 5 safety guards, import, backup & Piper TTS stay unlocked.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SteadiTier.entries.forEach { tier ->
                                        val selected = state.entitlement.activeTier == tier
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onSetSimulatedTier(tier.name) }
                                                .testTag("sim_tier_${tier.name.lowercase()}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.hairline)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${tier.label.uppercase()} (${tier.priceHint} · ${tier.exportMoveCeiling})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                                val allSafetyFree = SteadiCapability.entries
                                    .filter { it.alwaysFreeSafetyCore }
                                    .all { state.entitlement.isUnlocked(it) }
                                Text(
                                    text = if (allSafetyFree) "✓ Safety invariant OK: all core/safety guards unlocked"
                                    else "⚠ Safety invariant violation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (allSafetyFree) ext.statusBreath else ext.emergencyRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onToggle(!checked) }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
