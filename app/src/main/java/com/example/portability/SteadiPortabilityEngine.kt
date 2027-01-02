package com.example.portability

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.example.data.CustomTagEntity
import com.example.data.ExerciseEntity
import com.example.data.PtVisitEntity
import com.example.data.RoutineEntity
import com.example.data.RoutineOrigin
import com.example.data.WorkoutSessionEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.Inflater

data class PortableRoutinePayload(
    val schema: String = SteadiPortabilityEngine.ROUTINE_SCHEMA_V1,
    val id: String = UUID.randomUUID().toString(),
    val localeTag: String = "en",
    val origin: RoutineOrigin = RoutineOrigin.COMMUNITY_SHARED,
    val title: String,
    val description: String = "",
    val prescriberHeader: String = "",
    val prescriberFooter: String = "",
    val flareGuidanceNote: String = "",
    val targetEnergy: Int = 2,
    val moves: List<PortableMove>
)

data class PortableMove(
    val id: String,
    val title: String,
    val modality: String = "STRETCH",
    val difficulty: String = "GENTLE",
    val minEnergy: Int = 1,
    val targetZonesCsv: String = "general",
    val isSupineOnly: Boolean = true,
    val isNeckSafe: Boolean = true,
    val isWristSafe: Boolean = true,
    val isNoTwist: Boolean = true,
    val isMigraineSafe: Boolean = true,
    val isBilateral: Boolean = false,
    val durationSec: Int = 45,
    val energy1SwapTitle: String = "",
    val energy1DurationSec: Int = 0,
    val energy3DurationSec: Int = 0,
    val energy5DurationSec: Int = 0,
    val propTip: String = "Optional pillow support",
    val flareMod: String = "Pause or reduce range on flare days.",
    val coachingCue: String = "Move slowly and comfortably.",
    val inhaleCue: String = "",
    val holdCue: String = "",
    val exhaleCue: String = ""
)

data class FullBackupBundle(
    val exercises: List<ExerciseEntity>,
    val routines: List<RoutineEntity>,
    val sessions: List<WorkoutSessionEntity>,
    val tags: List<CustomTagEntity>,
    val ptVisits: List<PtVisitEntity>
)

object SteadiPortabilityEngine {
    const val ROUTINE_SCHEMA_V1 = "steadipace.routine.v1"
    const val BACKUP_SCHEMA_V1 = "steadipace.backup.v1"
    const val DEEP_LINK_PREFIX = "steadipace://import?v=1&z="

    // ==================== ROUTINE EXPORT / IMPORT (.steadipace.json) ====================

    fun exportRoutineToPayload(
        routine: RoutineEntity,
        exercises: List<ExerciseEntity>,
        localeTag: String = "en",
        originOverride: RoutineOrigin? = null
    ): PortableRoutinePayload {
        val exMap = exercises.associateBy { it.id }
        val moves = routine.decodeSteps().mapNotNull { step ->
            val ex = exMap[step.exerciseId] ?: return@mapNotNull null
            PortableMove(
                id = "ex_${ex.id}",
                title = ex.title,
                modality = ex.modality,
                difficulty = ex.difficulty,
                minEnergy = ex.minEnergy,
                targetZonesCsv = ex.targetZonesCsv,
                isSupineOnly = ex.isSupineOnly,
                isNeckSafe = ex.isNeckSafe,
                isWristSafe = ex.isWristSafe,
                isNoTwist = ex.isNoTwist,
                isMigraineSafe = ex.isMigraineSafe,
                isBilateral = ex.isBilateral,
                durationSec = step.durationSec,
                energy1SwapTitle = ex.energy1SwapTitle,
                energy1DurationSec = ex.energy1DurationSec,
                energy3DurationSec = ex.energy3DurationSec,
                energy5DurationSec = ex.energy5DurationSec,
                propTip = ex.propTip,
                flareMod = ex.flareMod,
                coachingCue = ex.coachingCue,
                inhaleCue = ex.inhaleCue,
                holdCue = ex.holdCue,
                exhaleCue = ex.exhaleCue
            )
        }
        return PortableRoutinePayload(
            id = routine.externalImportId.ifBlank { UUID.randomUUID().toString() },
            localeTag = localeTag.ifBlank { "en" },
            origin = originOverride ?: routine.originEnum.takeIf { it != RoutineOrigin.LOCAL }
                ?: RoutineOrigin.COMMUNITY_SHARED,
            title = routine.name,
            description = routine.description,
            prescriberHeader = routine.prescriberHeader,
            prescriberFooter = routine.prescriberFooter,
            flareGuidanceNote = routine.flareGuidanceNote,
            targetEnergy = routine.targetEnergy,
            moves = moves
        )
    }

    fun encodeRoutineJson(payload: PortableRoutinePayload): String {
        val root = JSONObject().apply {
            put("schema", ROUTINE_SCHEMA_V1)
            put("id", payload.id)
            put("localeTag", payload.localeTag.ifBlank { "en" })
            put("title", payload.title)
            put("description", payload.description)
            put("originTag", payload.origin.label)
            put("origin", payload.origin.name)
            put("allowLandingPin", payload.origin == RoutineOrigin.PT_PRESCRIBED)
            put("defaultEnergyBand", payload.targetEnergy.coerceIn(1, 5))
            put("prescriber", JSONObject().apply {
                put("clinicName", payload.prescriberHeader)
                put("contact", payload.prescriberFooter)
                put("flareGuidance", payload.flareGuidanceNote)
            })
            put("energyScaling", JSONObject().apply {
                put("energy1", "Micro-holds (50% duration) · +20s rest buffers")
                put("energy3", "75% holds · gentle transition cue")
                put("energy5", "Full prescribed holds")
            })
            val stepsArr = JSONArray()
            val movesArr = JSONArray()
            payload.moves.forEach { m ->
                stepsArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("holdSec", m.durationSec)
                    put("energy1Sec", if (m.energy1DurationSec > 0) m.energy1DurationSec else (m.durationSec / 2).coerceAtLeast(20))
                })
                movesArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("modality", m.modality)
                    put("difficulty", m.difficulty)
                    put("minEnergy", m.minEnergy)
                    put("targetZonesCsv", m.targetZonesCsv)
                    put("isSupineOnly", m.isSupineOnly)
                    put("isNeckSafe", m.isNeckSafe)
                    put("isWristSafe", m.isWristSafe)
                    put("isNoTwist", m.isNoTwist)
                    put("isMigraineSafe", m.isMigraineSafe)
                    put("isBilateral", m.isBilateral)
                    put("durationSec", m.durationSec)
                    put("energy1SwapTitle", m.energy1SwapTitle)
                    put("energy1DurationSec", m.energy1DurationSec)
                    put("energy3DurationSec", m.energy3DurationSec)
                    put("energy5DurationSec", m.energy5DurationSec)
                    put("propTip", m.propTip)
                    put("flareMod", m.flareMod)
                    put("coachingCue", m.coachingCue)
                    put("inhaleCue", m.inhaleCue)
                    put("holdCue", m.holdCue)
                    put("exhaleCue", m.exhaleCue)
                })
            }
            put("steps", stepsArr)
            put("moves", movesArr)
        }
        return root.toString(2)
    }

    /**
     * Parses steadipace.routine.v1 JSON tolerantly:
     * - Unknown additive fields are ignored.
     * - Missing localeTag defaults to "en".
     * - Accepts either rich `moves` array or compact Pro `steps` array + `prescriber` object.
     */
    fun decodeRoutineJson(rawJson: String): PortableRoutinePayload? = runCatching {
        val obj = JSONObject(rawJson.trim())
        val schema = obj.optString("schema", ROUTINE_SCHEMA_V1)
        if (!schema.startsWith("steadipace.routine.")) return null

        val moves = mutableListOf<PortableMove>()
        val movesArr = obj.optJSONArray("moves")
        if (movesArr != null && movesArr.length() > 0) {
            for (i in 0 until movesArr.length()) {
                val m = movesArr.optJSONObject(i) ?: continue
                val title = m.optString("title", "").trim()
                if (title.isEmpty()) continue
                moves.add(
                    PortableMove(
                        id = m.optString("id", "move_$i"),
                        title = title,
                        modality = m.optString("modality", "STRETCH"),
                        difficulty = m.optString("difficulty", "GENTLE"),
                        minEnergy = m.optInt("minEnergy", 1).coerceIn(1, 5),
                        targetZonesCsv = m.optString("targetZonesCsv", "general"),
                        isSupineOnly = m.optBoolean("isSupineOnly", true),
                        isNeckSafe = m.optBoolean("isNeckSafe", true),
                        isWristSafe = m.optBoolean("isWristSafe", true),
                        isNoTwist = m.optBoolean("isNoTwist", true),
                        isMigraineSafe = m.optBoolean("isMigraineSafe", true),
                        isBilateral = m.optBoolean("isBilateral", false),
                        durationSec = m.optInt("durationSec", m.optInt("holdSec", 45)).coerceIn(15, 300),
                        energy1SwapTitle = m.optString("energy1SwapTitle", ""),
                        energy1DurationSec = m.optInt("energy1DurationSec", m.optInt("energy1Sec", 0)),
                        energy3DurationSec = m.optInt("energy3DurationSec", 0),
                        energy5DurationSec = m.optInt("energy5DurationSec", 0),
                        propTip = m.optString("propTip", "Optional pillow support"),
                        flareMod = m.optString("flareMod", "Pause or reduce range on flare days."),
                        coachingCue = m.optString("coachingCue", "Move slowly and comfortably."),
                        inhaleCue = m.optString("inhaleCue", ""),
                        holdCue = m.optString("holdCue", ""),
                        exhaleCue = m.optString("exhaleCue", "")
                    )
                )
            }
        } else {
            val stepsArr = obj.optJSONArray("steps") ?: return null
            for (i in 0 until stepsArr.length()) {
                val s = stepsArr.optJSONObject(i) ?: continue
                val stepId = s.optString("id", "step_$i").trim()
                val title = s.optString("title", "").trim().ifBlank {
                    stepId.replace("-", " ").replace("_", " ")
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                }
                if (title.isEmpty()) continue
                moves.add(
                    PortableMove(
                        id = stepId,
                        title = title,
                        durationSec = s.optInt("holdSec", s.optInt("durationSec", 45)).coerceIn(15, 300),
                        energy1DurationSec = s.optInt("energy1Sec", 0)
                    )
                )
            }
        }
        if (moves.isEmpty()) return null

        val originRaw = obj.optString("origin", "").ifBlank { obj.optString("originTag", "") }
        val origin = when {
            originRaw.contains("PT", ignoreCase = true) -> RoutineOrigin.PT_PRESCRIBED
            originRaw.equals(RoutineOrigin.LOCAL.name, ignoreCase = true) -> RoutineOrigin.LOCAL
            else -> RoutineOrigin.COMMUNITY_SHARED
        }
        val prescriber = obj.optJSONObject("prescriber")
        val header = prescriber?.optString("clinicName", "")?.ifBlank { null }
            ?: obj.optString("prescriberHeader", "")
        val footer = prescriber?.optString("contact", "")?.ifBlank { null }
            ?: obj.optString("prescriberFooter", "")
        val flareNote = prescriber?.optString("flareGuidance", "")?.ifBlank { null }
            ?: obj.optString("flareGuidanceNote", "")
        val energy = if (obj.has("defaultEnergyBand")) obj.optInt("defaultEnergyBand", 2)
            else obj.optInt("targetEnergy", 2)

        PortableRoutinePayload(
            schema = schema,
            id = obj.optString("id", UUID.randomUUID().toString()),
            localeTag = obj.optString("localeTag", "en").ifBlank { "en" },
            origin = origin,
            title = obj.optString("title", "Imported Routine").ifBlank { "Imported Routine" },
            description = obj.optString("description", ""),
            prescriberHeader = header,
            prescriberFooter = footer,
            flareGuidanceNote = flareNote,
            targetEnergy = energy.coerceIn(1, 5),
            moves = moves
        )
    }.getOrNull()

    // ==================== DEEP LINK CODEC (steadipace://import?v=1&z=...) ====================

    fun encodeDeepLink(payload: PortableRoutinePayload): String {
        val compact = JSONObject(encodeRoutineJson(payload)).toString().toByteArray(Charsets.UTF_8)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(compact)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            out.write(buf, 0, count)
        }
        deflater.end()
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$DEEP_LINK_PREFIX$b64"
    }

    fun decodeFromDeepLinkOrJson(raw: String): PortableRoutinePayload? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return decodeRoutineJson(trimmed)
        if (!trimmed.startsWith("steadipace://import")) return null
        val zParam = Uri.parse(trimmed).getQueryParameter("z")
            ?: trimmed.substringAfter("z=", "").substringBefore("&")
        if (zParam.isBlank()) return null
        return runCatching {
            val compressed = Base64.decode(zParam, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val inflater = Inflater()
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!inflater.finished() && !inflater.needsInput()) {
                val count = inflater.inflate(buf)
                if (count == 0) break
                out.write(buf, 0, count)
            }
            inflater.end()
            decodeRoutineJson(out.toString(Charsets.UTF_8.name()))
        }.getOrNull()
    }

    // ==================== OFFLINE QR ENCODE / DECODE (ZXing Core) ====================

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[y * sizePx + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()

    fun decodeQrFromUri(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bitmap = BitmapFactory.decodeStream(stream) ?: return null
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binaryBitmap).text
        }
    }.getOrNull()

    // ==================== UNCAPPED PRIVATE FULL-APP BACKUP ($0 FOREVER) ====================

    fun encodeFullBackup(bundle: FullBackupBundle): String {
        val root = JSONObject().apply {
            put("schema", BACKUP_SCHEMA_V1)
            put("exportedAtMs", System.currentTimeMillis())

            val exArr = JSONArray()
            bundle.exercises.forEach { ex ->
                exArr.put(JSONObject().apply {
                    put("id", ex.id)
                    put("title", ex.title)
                    put("modality", ex.modality)
                    put("difficulty", ex.difficulty)
                    put("minEnergy", ex.minEnergy)
                    put("targetZonesCsv", ex.targetZonesCsv)
                    put("avoidIfZonesCsv", ex.avoidIfZonesCsv)
                    put("isSupineOnly", ex.isSupineOnly)
                    put("isNeckSafe", ex.isNeckSafe)
                    put("isWristSafe", ex.isWristSafe)
                    put("isNoTwist", ex.isNoTwist)
                    put("isMigraineSafe", ex.isMigraineSafe)
                    put("isBilateral", ex.isBilateral)
                    put("defaultSeconds", ex.defaultSeconds)
                    put("propTip", ex.propTip)
                    put("flareMod", ex.flareMod)
                    put("prepCue", ex.prepCue)
                    put("coachingCue", ex.coachingCue)
                    put("breathCue", ex.breathCue)
                    put("midCue", ex.midCue)
                    put("exitCue", ex.exitCue)
                    put("isUserCreated", ex.isUserCreated)
                    put("energy1SwapTitle", ex.energy1SwapTitle)
                    put("energy1DurationSec", ex.energy1DurationSec)
                    put("energy3DurationSec", ex.energy3DurationSec)
                    put("energy5DurationSec", ex.energy5DurationSec)
                    put("inhaleCue", ex.inhaleCue)
                    put("holdCue", ex.holdCue)
                    put("exhaleCue", ex.exhaleCue)
                })
            }
            put("exercises", exArr)

            val rtArr = JSONArray()
            bundle.routines.forEach { r ->
                rtArr.put(JSONObject().apply {
                    put("name", r.name)
                    put("description", r.description)
                    put("targetEnergy", r.targetEnergy)
                    put("stepsEncoded", r.stepsEncoded)
                    put("propSummary", r.propSummary)
                    put("isCurated", r.isCurated)
                    put("isFavorite", r.isFavorite)
                    put("isMicroReset", r.isMicroReset)
                    put("originSource", r.originSource)
                    put("prescriberHeader", r.prescriberHeader)
                    put("prescriberFooter", r.prescriberFooter)
                    put("flareGuidanceNote", r.flareGuidanceNote)
                    put("externalImportId", r.externalImportId)
                })
            }
            put("routines", rtArr)

            val sArr = JSONArray()
            bundle.sessions.forEach { s ->
                sArr.put(JSONObject().apply {
                    put("sessionUuid", s.sessionUuid)
                    put("timestampMs", s.timestampMs)
                    put("routineName", s.routineName)
                    put("status", s.status)
                    put("batteryBefore", s.batteryBefore)
                    put("batteryAfter", s.batteryAfter ?: JSONObject.NULL)
                    put("focusedZonesCsv", s.focusedZonesCsv)
                    put("completedSteps", s.completedSteps)
                    put("totalSteps", s.totalSteps)
                    put("durationSec", s.durationSec)
                    put("stoppedExerciseTitle", s.stoppedExerciseTitle ?: JSONObject.NULL)
                    put("externalCategory", s.externalCategory ?: JSONObject.NULL)
                    put("stairFlights", s.stairFlights ?: JSONObject.NULL)
                    put("tagsCsv", s.tagsCsv)
                    put("note", s.note)
                    put("isFavorite", s.isFavorite)
                })
            }
            put("sessions", sArr)

            val tArr = JSONArray()
            bundle.tags.forEach { t ->
                tArr.put(JSONObject().apply {
                    put("label", t.label)
                    put("category", t.category)
                    put("isPreset", t.isPreset)
                    put("useCount", t.useCount)
                })
            }
            put("tags", tArr)

            val ptArr = JSONArray()
            bundle.ptVisits.forEach { v ->
                ptArr.put(JSONObject().apply {
                    put("timestampMs", v.timestampMs)
                    put("providerName", v.providerName)
                    put("workedOnSummary", v.workedOnSummary)
                    put("workedOnZonesCsv", v.workedOnZonesCsv)
                    put("notes", v.notes)
                    put("batteryBefore", v.batteryBefore)
                    put("batteryAfter", v.batteryAfter ?: JSONObject.NULL)
                    put("exercisesAddedCount", v.exercisesAddedCount)
                })
            }
            put("ptVisits", ptArr)
        }
        return root.toString(2)
    }

    fun decodeFullBackup(rawJson: String): FullBackupBundle? = runCatching {
        val root = JSONObject(rawJson.trim())
        if (!root.optString("schema").startsWith("steadipace.backup.")) return null

        val exercises = mutableListOf<ExerciseEntity>()
        val exArr = root.optJSONArray("exercises") ?: JSONArray()
        for (i in 0 until exArr.length()) {
            val e = exArr.optJSONObject(i) ?: continue
            exercises.add(
                ExerciseEntity(
                    title = e.optString("title", "Restored Exercise"),
                    modality = e.optString("modality", "STRETCH"),
                    difficulty = e.optString("difficulty", "GENTLE"),
                    minEnergy = e.optInt("minEnergy", 1),
                    targetZonesCsv = e.optString("targetZonesCsv", "general"),
                    avoidIfZonesCsv = e.optString("avoidIfZonesCsv", ""),
                    isSupineOnly = e.optBoolean("isSupineOnly", true),
                    isNeckSafe = e.optBoolean("isNeckSafe", true),
                    isWristSafe = e.optBoolean("isWristSafe", true),
                    isNoTwist = e.optBoolean("isNoTwist", true),
                    isBilateral = e.optBoolean("isBilateral", false),
                    defaultSeconds = e.optInt("defaultSeconds", 45),
                    propTip = e.optString("propTip", "No props required"),
                    flareMod = e.optString("flareMod", "Pause early on flare days."),
                    prepCue = e.optString("prepCue", ""),
                    coachingCue = e.optString("coachingCue", ""),
                    breathCue = e.optString("breathCue", ""),
                    midCue = e.optString("midCue", ""),
                    exitCue = e.optString("exitCue", ""),
                    isUserCreated = e.optBoolean("isUserCreated", false),
                    isMigraineSafe = e.optBoolean("isMigraineSafe", true),
                    energy1SwapTitle = e.optString("energy1SwapTitle", ""),
                    energy1DurationSec = e.optInt("energy1DurationSec", 0),
                    energy3DurationSec = e.optInt("energy3DurationSec", 0),
                    energy5DurationSec = e.optInt("energy5DurationSec", 0),
                    inhaleCue = e.optString("inhaleCue", ""),
                    holdCue = e.optString("holdCue", ""),
                    exhaleCue = e.optString("exhaleCue", "")
                )
            )
        }

        val routines = mutableListOf<RoutineEntity>()
        val rtArr = root.optJSONArray("routines") ?: JSONArray()
        for (i in 0 until rtArr.length()) {
            val r = rtArr.optJSONObject(i) ?: continue
            routines.add(
                RoutineEntity(
                    name = r.optString("name", "Restored Routine"),
                    description = r.optString("description", ""),
                    targetEnergy = r.optInt("targetEnergy", 2),
                    stepsEncoded = r.optString("stepsEncoded", ""),
                    propSummary = r.optString("propSummary", ""),
                    isCurated = r.optBoolean("isCurated", false),
                    isFavorite = r.optBoolean("isFavorite", false),
                    isMicroReset = r.optBoolean("isMicroReset", false),
                    originSource = r.optString("originSource", RoutineOrigin.LOCAL.name),
                    prescriberHeader = r.optString("prescriberHeader", ""),
                    prescriberFooter = r.optString("prescriberFooter", ""),
                    flareGuidanceNote = r.optString("flareGuidanceNote", ""),
                    externalImportId = r.optString("externalImportId", "")
                )
            )
        }

        val sessions = mutableListOf<WorkoutSessionEntity>()
        val sArr = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val s = sArr.optJSONObject(i) ?: continue
            sessions.add(
                WorkoutSessionEntity(
                    timestampMs = s.optLong("timestampMs", System.currentTimeMillis()),
                    routineName = s.optString("routineName", "Restored Session"),
                    status = s.optString("status", "COMPLETED"),
                    batteryBefore = s.optInt("batteryBefore", 3),
                    batteryAfter = if (s.isNull("batteryAfter")) null else s.optInt("batteryAfter"),
                    focusedZonesCsv = s.optString("focusedZonesCsv", ""),
                    completedSteps = s.optInt("completedSteps", 0),
                    totalSteps = s.optInt("totalSteps", 0),
                    durationSec = s.optInt("durationSec", 0),
                    stoppedExerciseTitle = if (s.isNull("stoppedExerciseTitle")) null else s.optString("stoppedExerciseTitle"),
                    externalCategory = if (s.isNull("externalCategory")) null else s.optString("externalCategory"),
                    stairFlights = if (s.isNull("stairFlights")) null else s.optInt("stairFlights"),
                    tagsCsv = s.optString("tagsCsv", ""),
                    note = s.optString("note", ""),
                    isFavorite = s.optBoolean("isFavorite", false),
                    sessionUuid = s.optString("sessionUuid", UUID.randomUUID().toString())
                )
            )
        }

        val tags = mutableListOf<CustomTagEntity>()
        val tArr = root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val t = tArr.optJSONObject(i) ?: continue
            tags.add(
                CustomTagEntity(
                    label = t.optString("label", ""),
                    category = t.optString("category", "Custom"),
                    isPreset = t.optBoolean("isPreset", false),
                    useCount = t.optInt("useCount", 0)
                )
            )
        }

        val ptVisits = mutableListOf<PtVisitEntity>()
        val ptArr = root.optJSONArray("ptVisits") ?: JSONArray()
        for (i in 0 until ptArr.length()) {
            val v = ptArr.optJSONObject(i) ?: continue
            ptVisits.add(
                PtVisitEntity(
                    timestampMs = v.optLong("timestampMs", System.currentTimeMillis()),
                    providerName = v.optString("providerName", ""),
                    workedOnSummary = v.optString("workedOnSummary", ""),
                    workedOnZonesCsv = v.optString("workedOnZonesCsv", ""),
                    notes = v.optString("notes", ""),
                    batteryBefore = v.optInt("batteryBefore", 3),
                    batteryAfter = if (v.isNull("batteryAfter")) null else v.optInt("batteryAfter"),
                    exercisesAddedCount = v.optInt("exercisesAddedCount", 0)
                )
            )
        }

        FullBackupBundle(exercises, routines, sessions, tags, ptVisits)
    }.getOrNull()
}
