package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportHelper {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    fun shareSessionsJson(
        context: Context,
        sessions: List<WorkoutSessionEntity>,
        ptVisits: List<PtVisitEntity> = emptyList()
    ) {
        val root = JSONObject().apply {
            put("app", "SteadiPace")
            put("schema", "steadipace.history.v1")
            put("exportedAt", isoFormat.format(Date()))
            put("totalEntries", sessions.size)
            val arr = JSONArray()
            sessions.forEach { s ->
                arr.put(JSONObject().apply {
                    put("sessionUuid", s.sessionUuid)
                    put("date", isoFormat.format(Date(s.timestampMs)))
                    put("routine", s.routineName)
                    put("status", s.statusEnum.label)
                    put("batteryBefore", s.batteryBefore)
                    put("batteryAfter", s.batteryAfter ?: JSONObject.NULL)
                    put("batteryDelta", s.batteryDelta ?: JSONObject.NULL)
                    put("durationSec", s.durationSec)
                    put("completedSteps", s.completedSteps)
                    put("totalSteps", s.totalSteps)
                    put("stoppedExercise", s.stoppedExerciseTitle ?: JSONObject.NULL)
                    put("externalCategory", s.externalCategory ?: JSONObject.NULL)
                    put("stairFlights", s.stairFlights ?: JSONObject.NULL)
                    put("approxStairs", s.stairFlights?.let { it * 10 } ?: JSONObject.NULL)
                    put("tags", JSONArray(s.tags))
                    put("note", s.note)
                    put("favorite", s.isFavorite)
                })
            }
            put("sessions", arr)
            val ptArr = JSONArray()
            ptVisits.forEach { v ->
                ptArr.put(JSONObject().apply {
                    put("date", isoFormat.format(Date(v.timestampMs)))
                    put("provider", v.providerName)
                    put("workedOn", v.workedOnSummary)
                    put("zones", JSONArray(v.workedOnZones.map { it.label }))
                    put("notes", v.notes)
                    put("batteryBefore", v.batteryBefore)
                    put("batteryAfter", v.batteryAfter ?: JSONObject.NULL)
                    put("exercisesAddedToBank", v.exercisesAddedCount)
                })
            }
            put("ptVisits", ptArr)
        }
        writeAndShare(
            context = context,
            fileName = "steadipace_history_export.json",
            mimeType = "application/json",
            content = root.toString(2),
            chooserTitle = "Export SteadiPace JSON Summary"
        )
    }

    fun shareSessionsCsv(context: Context, sessions: List<WorkoutSessionEntity>) {
        val sb = StringBuilder()
        sb.appendLine("Date,Routine,Status,ExternalActivity,StairFlights,ApproxStairs,BatteryBefore,BatteryAfter,Delta,DurationSec,Steps,StoppedExercise,Tags,Note,Favorite")
        sessions.forEach { s ->
            fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
            sb.appendLine(
                listOf(
                    esc(isoFormat.format(Date(s.timestampMs))),
                    esc(s.routineName),
                    esc(s.statusEnum.label),
                    esc(s.externalCategory ?: ""),
                    s.stairFlights?.toString() ?: "",
                    s.stairFlights?.let { (it * 10).toString() } ?: "",
                    s.batteryBefore.toString(),
                    s.batteryAfter?.toString() ?: "",
                    s.batteryDelta?.toString() ?: "",
                    s.durationSec.toString(),
                    "${s.completedSteps}/${s.totalSteps}",
                    esc(s.stoppedExerciseTitle ?: ""),
                    esc(s.tags.joinToString("; ")),
                    esc(s.note),
                    s.isFavorite.toString()
                ).joinToString(",")
            )
        }
        writeAndShare(
            context = context,
            fileName = "steadipace_history_export.csv",
            mimeType = "text/csv",
            content = sb.toString(),
            chooserTitle = "Export SteadiPace CSV Summary"
        )
    }

    fun writeAndShare(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.writeText(content)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SteadiPace Movement & Symptom Summary")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
