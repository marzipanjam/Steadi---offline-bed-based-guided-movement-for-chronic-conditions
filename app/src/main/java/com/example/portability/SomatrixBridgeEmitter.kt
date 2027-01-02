package com.example.portability

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.ExportHelper
import com.example.data.SafetyFilters
import com.example.data.SessionStatus
import com.example.data.WorkoutSessionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

data class IncomingLaunchParams(
    val energyLevel: Int? = null,
    val safetyFilters: SafetyFilters? = null
)

/**
 * Zero-network offline bridge to (Your) Somatrix via steadipace.somatrix.v1 JSON payloads
 * and steadipace://launch deep-link intent parsing.
 */
object SomatrixBridgeEmitter {
    const val SCHEMA_V1 = "steadipace.somatrix.v1"

    fun buildSessionPayloadJson(session: WorkoutSessionEntity): String {
        val isoUtc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val statusCode = when (session.statusEnum) {
            SessionStatus.EMERGENCY_STOPPED -> "EMERGENCY_STOPPED"
            SessionStatus.COMPLETED -> "COMPLETED"
            SessionStatus.MICRO_RESET -> "MICRO_RESET"
            SessionStatus.BREATH_ONLY -> "BREATH_ONLY"
            SessionStatus.REST_DAY -> "REST_DAY"
            SessionStatus.EXTERNAL_ACTIVITY -> "EXTERNAL_ACTIVITY"
        }
        val onsetMinute = if (session.statusEnum == SessionStatus.EMERGENCY_STOPPED && session.durationSec > 0) {
            ceil(session.durationSec / 60.0).toInt()
        } else null

        val root = JSONObject().apply {
            put("schema", SCHEMA_V1)
            put("externalSessionId", session.sessionUuid.ifBlank { "legacy_${session.id}_${session.timestampMs}" })
            put("timestampIso", isoUtc.format(Date(session.timestampMs)))
            put("status", statusCode)
            put("energyBand", session.batteryBefore.coerceIn(1, 5))
            put("durationSec", session.durationSec)
            put("onsetMinute", onsetMinute ?: JSONObject.NULL)
            put("flareTags", JSONArray(session.tags))
            put("routineTitle", session.routineName)
            put("energyAfter", session.batteryAfter ?: JSONObject.NULL)
            put("stoppedExercise", session.stoppedExerciseTitle ?: JSONObject.NULL)
            put("note", session.note)
        }
        return root.toString(2)
    }

    fun emitSession(context: Context, session: WorkoutSessionEntity): Boolean {
        val json = buildSessionPayloadJson(session)
        // Prefer direct somatrix://ingest handoff if installed; otherwise fall back cleanly to JSON share chooser
        val deepLink = Intent(Intent.ACTION_VIEW, Uri.parse("somatrix://ingest?schema=$SCHEMA_V1")).apply {
            putExtra(Intent.EXTRA_TEXT, json)
            putExtra("payload", json)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = deepLink.resolveActivity(context.packageManager)
        return if (resolved != null) {
            runCatching { context.startActivity(deepLink) }.isSuccess
        } else {
            runCatching {
                ExportHelper.writeAndShare(
                    context = context,
                    fileName = "steadipace_somatrix_${session.sessionUuid.take(8)}.json",
                    mimeType = "application/json",
                    content = json,
                    chooserTitle = "Send to (Your) Somatrix"
                )
            }.isSuccess
        }
    }

    /**
     * Parses incoming steadipace://launch?energy=1..5&flags=supine,neck,wrist,no_twist,migraine
     */
    fun parseLaunchUri(uri: Uri): IncomingLaunchParams? {
        if (uri.scheme != "steadipace" || uri.host != "launch") return null
        val energy = uri.getQueryParameter("energy")?.toIntOrNull()?.coerceIn(1, 5)
        val flagsRaw = uri.getQueryParameter("flags")
        val safety = flagsRaw?.takeIf { it.isNotBlank() }?.let { raw ->
            val set = raw.split(",").map { it.trim().lowercase() }.toSet()
            SafetyFilters(
                supineOnly = "supine" in set || "supine_only" in set,
                neckSafe = "neck" in set || "neck_safe" in set,
                wristSafe = "wrist" in set || "wrist_safe" in set,
                noTwist = "no_twist" in set || "notwist" in set,
                migraineSafe = "migraine" in set || "visual" in set || "migraine_safe" in set
            )
        }
        return IncomingLaunchParams(energyLevel = energy, safetyFilters = safety)
    }
}
