package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BodyZone
import com.example.data.ExerciseEntity
import com.example.ui.theme.LocalSteadiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class PoseViewAngle(val badge: String) {
    SIDE_ON("SIDE VIEW"),
    TOP_DOWN("TOP-DOWN"),
    FRONT("FRONT VIEW")
}

data class ExercisePoseSpec(
    val poseId: String,
    val viewAngle: PoseViewAngle,
    val caption: String
)

fun resolveExercisePose(exercise: ExerciseEntity): ExercisePoseSpec {
    val t = exercise.title.lowercase()
    return when {
        // BREATHWORK
        "belly hand" in t -> ExercisePoseSpec("belly_breath", PoseViewAngle.SIDE_ON, "Hand on chest & belly")
        "4-6 extended" in t -> ExercisePoseSpec("extended_exhale", PoseViewAngle.SIDE_ON, "Slow extended exhale")
        "ribcage side" in t -> ExercisePoseSpec("rib_expansion", PoseViewAngle.TOP_DOWN, "Ribs widen outward")
        "sigh of relief" in t -> ExercisePoseSpec("sigh_relief", PoseViewAngle.SIDE_ON, "Soft double sigh out")
        "neck-back softening" in t -> ExercisePoseSpec("neck_breath", PoseViewAngle.SIDE_ON, "Towel under neck")
        "coherent 5-5" in t -> ExercisePoseSpec("coherent_breath", PoseViewAngle.SIDE_ON, "Bolster under knees")

        // BED YOGA
        "butterfly" in t -> ExercisePoseSpec("butterfly", PoseViewAngle.TOP_DOWN, "Pillows support knees")
        "constructive rest" in t -> ExercisePoseSpec("constructive_rest", PoseViewAngle.SIDE_ON, "Knees bent resting")
        "knee to chest" in t -> ExercisePoseSpec("knee_to_chest", PoseViewAngle.SIDE_ON, "Hug one knee lightly")
        "banana" in t -> ExercisePoseSpec("banana_bend", PoseViewAngle.TOP_DOWN, "Soft crescent side bend")
        "figure-4" in t -> ExercisePoseSpec("figure_4", PoseViewAngle.TOP_DOWN, "Ankle over bent knee")
        "easy twist" in t -> ExercisePoseSpec("supine_twist", PoseViewAngle.TOP_DOWN, "Knees drift to pillow")
        "legs up pillow" in t -> ExercisePoseSpec("legs_up_pillow", PoseViewAngle.SIDE_ON, "Calves on pillows")
        "child's rest" in t -> ExercisePoseSpec("childs_rest", PoseViewAngle.SIDE_ON, "Chest over pillow")
        "cat-cow" in t -> ExercisePoseSpec("cat_cow", PoseViewAngle.SIDE_ON, "Gentle seated spine curve")
        "fish chest" in t -> ExercisePoseSpec("supported_fish", PoseViewAngle.SIDE_ON, "Rolled towel under spine")
        "happy baby" in t -> ExercisePoseSpec("half_happy_baby", PoseViewAngle.TOP_DOWN, "Knee wide outside ribs")

        // BED PILATES
        "pelvic tilt" in t -> ExercisePoseSpec("pelvic_tilt", PoseViewAngle.SIDE_ON, "Tiny lower-back rock")
        "heel slide" in t -> ExercisePoseSpec("heel_slides", PoseViewAngle.SIDE_ON, "Glide heel along sheets")
        "fall-out" in t -> ExercisePoseSpec("knee_fall_out", PoseViewAngle.TOP_DOWN, "Knee drifts gently out")
        "bridge" in t -> ExercisePoseSpec("bridge_hover", PoseViewAngle.SIDE_ON, "Hover hips slightly")
        "dead bug" in t -> ExercisePoseSpec("dead_bug_tap", PoseViewAngle.SIDE_ON, "Float one foot softly")
        "scapula" in t -> ExercisePoseSpec("scapula_glides", PoseViewAngle.SIDE_ON, "Arms reach & sink back")
        "clamshell" in t -> ExercisePoseSpec("clamshell", PoseViewAngle.SIDE_ON, "Top knee opens softly")
        "spine lengthening" in t -> ExercisePoseSpec("seated_tall", PoseViewAngle.SIDE_ON, "Crown floats taller")
        "pelvic clock" in t -> ExercisePoseSpec("pelvic_clock", PoseViewAngle.TOP_DOWN, "Tiny circle under pelvis")

        // MOBILITY
        "ankle circle" in t -> ExercisePoseSpec("ankle_circles", PoseViewAngle.SIDE_ON, "Slow toe circle")
        "ankle pump" in t -> ExercisePoseSpec("ankle_pumps", PoseViewAngle.SIDE_ON, "Flex & point feet")
        "wrist & finger" in t -> ExercisePoseSpec("wrist_blossom", PoseViewAngle.TOP_DOWN, "Open fingers & rotate")
        "windshield" in t -> ExercisePoseSpec("windshield_wipers", PoseViewAngle.TOP_DOWN, "Sway knees left & right")
        "chin nod" in t -> ExercisePoseSpec("chin_nod", PoseViewAngle.SIDE_ON, "Tiny lengthening yes-nod")
        "head rock" in t -> ExercisePoseSpec("head_rock", PoseViewAngle.TOP_DOWN, "Roll head on pillow")
        "shoulder roll" in t -> ExercisePoseSpec("shoulder_rolls", PoseViewAngle.TOP_DOWN, "Soft shoulder orbits")
        "snow angel" in t || "elbow arc" in t -> ExercisePoseSpec("snow_angel", PoseViewAngle.TOP_DOWN, "Glide arms in soft V")

        // STRETCHES
        "morning yawn" in t -> ExercisePoseSpec("morning_yawn", PoseViewAngle.TOP_DOWN, "Full-body gentle reach")
        "calf & heel" in t -> ExercisePoseSpec("calf_heel_reach", PoseViewAngle.SIDE_ON, "Press heel long")
        "shoulder hug" in t -> ExercisePoseSpec("shoulder_hug", PoseViewAngle.TOP_DOWN, "Wrap arms across chest")
        "hamstring" in t -> ExercisePoseSpec("hamstring_reach", PoseViewAngle.SIDE_ON, "Strap/hold behind leg")
        "ear-to-shoulder" in t -> ExercisePoseSpec("ear_to_shoulder", PoseViewAngle.FRONT, "Soft side neck tilt")
        "wrist flexor" in t -> ExercisePoseSpec("wrist_flexor", PoseViewAngle.SIDE_ON, "Gentle palm stretch")
        "quad rest" in t -> ExercisePoseSpec("quad_rest", PoseViewAngle.SIDE_ON, "Side-lying heel draw")
        "body melt" in t -> ExercisePoseSpec("body_melt", PoseViewAngle.TOP_DOWN, "Soft full-body rest")

        // Smart fallback for custom PT moves
        else -> {
            val zones = exercise.targetZones
            when {
                BodyZone.JAW in zones || BodyZone.HEAD in zones ->
                    ExercisePoseSpec("head_rock", PoseViewAngle.TOP_DOWN, "Supported head/jaw rest")
                BodyZone.ANKLES_FEET in zones ->
                    ExercisePoseSpec("ankle_pumps", PoseViewAngle.SIDE_ON, "Gentle ankle motion")
                BodyZone.ARMS_WRISTS in zones ->
                    ExercisePoseSpec("wrist_blossom", PoseViewAngle.TOP_DOWN, "Gentle arm & wrist work")
                BodyZone.HIPS_GLUTES in zones ->
                    ExercisePoseSpec("butterfly", PoseViewAngle.TOP_DOWN, "Supported hip opening")
                BodyZone.NECK_SHOULDERS in zones ->
                    ExercisePoseSpec("shoulder_rolls", PoseViewAngle.TOP_DOWN, "Neck & shoulder ease")
                BodyZone.LOWER_BACK in zones ->
                    ExercisePoseSpec("knee_to_chest", PoseViewAngle.SIDE_ON, "Lower-back ease")
                else ->
                    ExercisePoseSpec("constructive_rest", PoseViewAngle.SIDE_ON, "Supported bed position")
            }
        }
    }
}

/**
 * Full-width Nothing OS dot-matrix exercise diagram card for WorkoutPlayerScreen
 * and expanded LibraryScreen cards.
 */
@Composable
fun ExercisePoseDotCard(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = LocalSteadiColors.current.emergencyRed,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    borderColor: Color = LocalSteadiColors.current.hairline
) {
    val pose = remember(exercise.id, exercise.title, exercise.targetZonesCsv) {
        resolveExercisePose(exercise)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${exercise.title} dot-glyph diagram, ${pose.viewAngle.badge.lowercase()}: ${pose.caption}"
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pose.viewAngle.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                Text(
                    text = pose.caption.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            ExercisePoseCanvas(
                pose = pose,
                dotColor = dotColor,
                accentColor = accentColor,
                mutedColor = LocalSteadiColors.current.dotInactive,
                compact = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height - 38.dp)
            )
        }
    }
}

/**
 * Compact dot-glyph thumbnail shown beside every exercise in the Library list.
 */
@Composable
fun ExercisePoseThumbnail(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = LocalSteadiColors.current.emergencyRed
) {
    val ext = LocalSteadiColors.current
    val pose = remember(exercise.id, exercise.title, exercise.targetZonesCsv) {
        resolveExercisePose(exercise)
    }
    Surface(
        modifier = modifier
            .size(width = 76.dp, height = 56.dp)
            .semantics {
                contentDescription = "${pose.viewAngle.badge.lowercase()} pose diagram"
            },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, ext.hairline)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            ExercisePoseCanvas(
                pose = pose,
                dotColor = dotColor,
                accentColor = accentColor,
                mutedColor = ext.dotInactive.copy(alpha = 0.7f),
                compact = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ExercisePoseCanvas(
    pose: ExercisePoseSpec,
    dotColor: Color,
    accentColor: Color,
    mutedColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rMain = if (compact) 1.55.dp.toPx() else 2.5.dp.toPx()
        val rBed = if (compact) 1.0.dp.toPx() else 1.55.dp.toPx()
        val rAccent = if (compact) 1.8.dp.toPx() else 2.9.dp.toPx()
        val spacing = if (compact) 4.4.dp.toPx() else 7.0.dp.toPx()

        fun pt(fx: Float, fy: Float) = Offset(w * fx, h * fy)

        fun dottedLine(a: Offset, b: Offset, color: Color, radius: Float = rMain, step: Float = spacing) {
            val dist = hypot(b.x - a.x, b.y - a.y)
            val count = max(1, (dist / step).toInt())
            for (i in 0..count) {
                val t = i.toFloat() / count
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                )
            }
        }

        fun dottedCircle(center: Offset, rx: Float, ry: Float = rx, dots: Int = 10, color: Color = dotColor, radius: Float = rMain) {
            for (i in 0 until dots) {
                val ang = (2.0 * PI * i / dots).toFloat()
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(center.x + cos(ang) * rx, center.y + sin(ang) * ry)
                )
            }
        }

        fun dottedArc(center: Offset, rx: Float, ry: Float, startDeg: Float, sweepDeg: Float, dots: Int, color: Color, radius: Float = rAccent) {
            for (i in 0 until dots) {
                val t = if (dots <= 1) 0f else i.toFloat() / (dots - 1)
                val ang = ((startDeg + sweepDeg * t) * PI / 180.0).toFloat()
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(center.x + cos(ang) * rx, center.y + sin(ang) * ry)
                )
            }
        }

        fun dotCluster(center: Offset, color: Color = accentColor, radius: Float = rAccent) {
            drawCircle(color = color, radius = radius, center = center)
            drawCircle(color = color.copy(alpha = 0.45f), radius = radius * 1.9f, center = center)
        }

        fun drawPillow(x1: Float, x2: Float, yBottom: Float, thickness: Float = 0.11f) {
            val top = yBottom - thickness
            dottedLine(pt(x1, top), pt(x2, top), mutedColor, rBed)
            dottedLine(pt(x1, yBottom), pt(x2, yBottom), mutedColor, rBed)
            drawCircle(mutedColor, rBed, pt(x1, (top + yBottom) / 2f))
            drawCircle(mutedColor, rBed, pt(x2, (top + yBottom) / 2f))
        }

        fun drawBedBase(yBed: Float = 0.80f) {
            dottedLine(pt(0.06f, yBed), pt(0.94f, yBed), mutedColor, rBed, spacing * 1.15f)
            if (!compact) {
                // subtle second sheet row
                dottedLine(pt(0.10f, yBed + 0.08f), pt(0.90f, yBed + 0.08f), mutedColor.copy(alpha = 0.35f), rBed * 0.8f, spacing * 1.4f)
            }
        }

        fun drawTopDownBedFrame() {
            val x1 = 0.07f; val x2 = 0.93f; val y1 = 0.08f; val y2 = 0.92f
            dottedLine(pt(x1, y1), pt(x2, y1), mutedColor.copy(alpha = 0.5f), rBed, spacing * 1.3f)
            dottedLine(pt(x1, y2), pt(x2, y2), mutedColor.copy(alpha = 0.5f), rBed, spacing * 1.3f)
            dottedLine(pt(x1, y1), pt(x1, y2), mutedColor.copy(alpha = 0.5f), rBed, spacing * 1.3f)
            dottedLine(pt(x2, y1), pt(x2, y2), mutedColor.copy(alpha = 0.5f), rBed, spacing * 1.3f)
            // Soft pillow on the left (head side)
            if (!compact) {
                dottedLine(pt(0.11f, 0.28f), pt(0.24f, 0.28f), mutedColor.copy(alpha = 0.65f), rBed, spacing * 1.2f)
                dottedLine(pt(0.11f, 0.72f), pt(0.24f, 0.72f), mutedColor.copy(alpha = 0.65f), rBed, spacing * 1.2f)
            }
        }

        fun drawSupineSideHeadAndTorso(headX: Float = 0.19f, shoulderX: Float = 0.28f, hipX: Float = 0.51f, yBed: Float = 0.78f, pillow: Boolean = true) {
            if (pillow) drawPillow(headX - 0.07f, headX + 0.06f, yBed, 0.10f)
            val headR = minOf(w, h) * (if (compact) 0.13f else 0.125f)
            dottedCircle(pt(headX, yBed - 0.20f), headR, dots = if (compact) 8 else 10)
            dottedLine(pt(shoulderX, yBed - 0.10f), pt(hipX, yBed - 0.08f), dotColor)
        }

        fun drawArrowUp(x: Float, yBottom: Float, yTop: Float, color: Color = accentColor) {
            dottedLine(pt(x, yBottom), pt(x, yTop), color, rAccent * 0.85f, spacing * 0.9f)
            drawCircle(color, rAccent * 0.85f, pt(x - 0.025f, yTop + 0.07f))
            drawCircle(color, rAccent * 0.85f, pt(x + 0.025f, yTop + 0.07f))
        }

        when (pose.poseId) {
            // ==================== BREATHWORK ====================
            "belly_breath", "extended_exhale", "coherent_breath", "sigh_relief", "neck_breath" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f, pillow = true)
                // Bent knees resting softly
                val hip = pt(0.51f, 0.70f)
                val knee = pt(0.65f, 0.42f)
                val foot = pt(0.79f, 0.75f)
                dottedLine(hip, knee, dotColor)
                dottedLine(knee, foot, dotColor)
                dottedLine(foot, pt(0.85f, 0.74f), dotColor)

                when (pose.poseId) {
                    "belly_breath" -> {
                        // Hands resting on belly + rising dots
                        dotCluster(pt(0.41f, 0.56f), accentColor)
                        dotCluster(pt(0.33f, 0.60f), accentColor)
                        drawArrowUp(0.41f, 0.48f, 0.24f, accentColor)
                    }
                    "extended_exhale" -> {
                        dottedArc(pt(0.22f, 0.34f), w * 0.09f, h * 0.14f, -135f, 120f, 6, accentColor)
                        dottedArc(pt(0.26f, 0.24f), w * 0.13f, h * 0.16f, -130f, 110f, 7, accentColor.copy(alpha = 0.6f))
                    }
                    "sigh_relief" -> {
                        dotCluster(pt(0.22f, 0.55f), accentColor)
                        dottedArc(pt(0.30f, 0.36f), w * 0.08f, h * 0.10f, -150f, 140f, 5, accentColor)
                        dottedArc(pt(0.42f, 0.28f), w * 0.10f, h * 0.12f, -150f, 140f, 6, accentColor.copy(alpha = 0.6f))
                    }
                    "neck_breath" -> {
                        // Highlighted towel roll under neck
                        dottedCircle(pt(0.25f, 0.72f), minOf(w, h) * 0.07f, dots = 6, color = accentColor, radius = rAccent)
                        dottedArc(pt(0.25f, 0.48f), w * 0.09f, h * 0.14f, -140f, 100f, 5, accentColor.copy(alpha = 0.75f))
                    }
                    "coherent_breath" -> {
                        // Bolster under knees + gentle rings over chest
                        drawPillow(0.58f, 0.72f, 0.79f, 0.16f)
                        dottedCircle(pt(0.39f, 0.48f), minOf(w, h) * 0.10f, dots = 8, color = accentColor, radius = rAccent * 0.8f)
                        dottedCircle(pt(0.39f, 0.48f), minOf(w, h) * 0.20f, dots = 12, color = accentColor.copy(alpha = 0.45f), radius = rBed)
                    }
                }
            }

            "rib_expansion" -> {
                drawTopDownBedFrame()
                // Horizontal overhead torso: head left -> feet right
                val headR = minOf(w, h) * 0.14f
                dottedCircle(pt(0.20f, 0.50f), headR, dots = 10)
                // Torso ellipse
                dottedLine(pt(0.32f, 0.34f), pt(0.54f, 0.37f), dotColor)
                dottedLine(pt(0.32f, 0.66f), pt(0.54f, 0.63f), dotColor)
                dottedLine(pt(0.54f, 0.37f), pt(0.54f, 0.63f), dotColor)
                // Legs straight right
                dottedLine(pt(0.54f, 0.43f), pt(0.84f, 0.43f), dotColor)
                dottedLine(pt(0.54f, 0.57f), pt(0.84f, 0.57f), dotColor)
                // Rib expansion outward arrows
                dotCluster(pt(0.41f, 0.34f), accentColor)
                dotCluster(pt(0.41f, 0.66f), accentColor)
                dottedLine(pt(0.41f, 0.27f), pt(0.41f, 0.15f), accentColor, rAccent * 0.85f)
                dottedLine(pt(0.41f, 0.73f), pt(0.41f, 0.85f), accentColor, rAccent * 0.85f)
            }

            // ==================== BED YOGA ====================
            "butterfly" -> {
                drawTopDownBedFrame()
                val headR = minOf(w, h) * 0.135f
                dottedCircle(pt(0.19f, 0.50f), headR, dots = 10)
                dottedLine(pt(0.30f, 0.50f), pt(0.54f, 0.50f), dotColor)
                // Diamond legs + feet touching
                dottedLine(pt(0.54f, 0.50f), pt(0.68f, 0.25f), accentColor, rAccent)
                dottedLine(pt(0.68f, 0.25f), pt(0.83f, 0.48f), dotColor)
                dottedLine(pt(0.54f, 0.50f), pt(0.68f, 0.75f), accentColor, rAccent)
                dottedLine(pt(0.68f, 0.75f), pt(0.83f, 0.52f), dotColor)
                // Pillows beneath outer knees
                dottedCircle(pt(0.68f, 0.18f), minOf(w, h) * 0.08f, dots = 6, color = mutedColor, radius = rBed)
                dottedCircle(pt(0.68f, 0.82f), minOf(w, h) * 0.08f, dots = 6, color = mutedColor, radius = rBed)
            }

            "constructive_rest" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                val hip = pt(0.51f, 0.70f)
                val knee = pt(0.65f, 0.36f)
                val foot = pt(0.79f, 0.76f)
                dottedLine(hip, knee, dotColor)
                dottedLine(knee, foot, dotColor)
                dottedLine(foot, pt(0.85f, 0.75f), dotColor)
                dotCluster(pt(0.45f, 0.72f), accentColor)
            }

            "knee_to_chest" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                // Resting leg flat/bent
                dottedLine(pt(0.51f, 0.71f), pt(0.84f, 0.75f), mutedColor, rBed * 1.15f)
                // Hugged knee drawn close toward chest
                val hip = pt(0.51f, 0.69f)
                val knee = pt(0.39f, 0.34f)
                val foot = pt(0.55f, 0.44f)
                dottedLine(hip, knee, accentColor, rAccent)
                dottedLine(knee, foot, accentColor, rAccent)
                // Arm hugging knee
                dottedLine(pt(0.30f, 0.65f), pt(0.39f, 0.40f), dotColor)
                dottedArc(pt(0.47f, 0.38f), w * 0.09f, h * 0.14f, 150f, 80f, 5, accentColor)
            }

            "banana_bend" -> {
                drawTopDownBedFrame()
                // Crescent-shaped overhead figure curving downward
                val headR = minOf(w, h) * 0.125f
                dottedCircle(pt(0.20f, 0.36f), headR, dots = 9)
                // Curved spine
                dottedArc(pt(0.50f, 0.90f), w * 0.35f, h * 0.56f, -138f, 92f, 13, accentColor, rAccent)
                // Arms overhead curving softly
                dottedLine(pt(0.14f, 0.25f), pt(0.27f, 0.31f), dotColor)
                // Side rib highlight
                dotCluster(pt(0.46f, 0.34f), accentColor)
            }

            "figure_4" -> {
                drawTopDownBedFrame()
                val headR = minOf(w, h) * 0.13f
                dottedCircle(pt(0.19f, 0.50f), headR, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.53f, 0.50f), dotColor)
                // Standing leg bent (knee dot at top)
                dottedLine(pt(0.53f, 0.56f), pt(0.75f, 0.58f), dotColor)
                // Crossed Figure-4 ankle across thigh
                dottedLine(pt(0.53f, 0.44f), pt(0.65f, 0.22f), accentColor, rAccent)
                dottedLine(pt(0.65f, 0.22f), pt(0.71f, 0.56f), accentColor, rAccent)
                dotCluster(pt(0.65f, 0.22f), accentColor)
            }

            "supine_twist" -> {
                drawTopDownBedFrame()
                val headR = minOf(w, h) * 0.13f
                dottedCircle(pt(0.19f, 0.50f), headR, dots = 9)
                // Shoulders flat with arms open in T
                dottedLine(pt(0.34f, 0.18f), pt(0.34f, 0.82f), dotColor)
                // Spine turning gently
                dottedLine(pt(0.34f, 0.50f), pt(0.54f, 0.54f), dotColor)
                // Both knees drifted right/down onto a pillow
                dottedLine(pt(0.54f, 0.54f), pt(0.67f, 0.78f), accentColor, rAccent)
                dottedLine(pt(0.67f, 0.78f), pt(0.84f, 0.70f), accentColor, rAccent)
                dottedCircle(pt(0.74f, 0.80f), minOf(w, h) * 0.08f, dots = 6, color = mutedColor, radius = rBed)
            }

            "legs_up_pillow" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(headX = 0.17f, shoulderX = 0.26f, hipX = 0.48f, yBed = 0.78f)
                // Stacked pillows under calves
                drawPillow(0.60f, 0.88f, 0.79f, 0.14f)
                drawPillow(0.63f, 0.85f, 0.65f, 0.13f)
                dottedLine(pt(0.48f, 0.70f), pt(0.64f, 0.50f), dotColor)
                dottedLine(pt(0.64f, 0.50f), pt(0.86f, 0.49f), accentColor, rAccent)
                dottedLine(pt(0.86f, 0.49f), pt(0.87f, 0.34f), dotColor)
                drawArrowUp(0.74f, 0.38f, 0.18f, accentColor)
            }

            "childs_rest" -> {
                drawBedBase(0.80f)
                // Big pillow bolster in front
                drawPillow(0.48f, 0.78f, 0.79f, 0.24f)
                // Kneeling hips left, torso draped forward onto bolster
                val hip = pt(0.26f, 0.58f)
                val knee = pt(0.32f, 0.76f)
                dottedLine(pt(0.18f, 0.76f), knee, dotColor)
                dottedLine(knee, hip, dotColor)
                dottedLine(hip, pt(0.55f, 0.46f), accentColor, rAccent)
                dottedCircle(pt(0.64f, 0.40f), minOf(w, h) * 0.12f, dots = 9)
                dottedLine(pt(0.56f, 0.48f), pt(0.78f, 0.56f), dotColor)
            }

            "cat_cow" -> {
                drawBedBase(0.80f)
                // Headboard pillow on left
                dottedLine(pt(0.18f, 0.22f), pt(0.18f, 0.76f), mutedColor, rBed)
                // Seated figure facing right with curved spine highlight
                dottedCircle(pt(0.34f, 0.22f), minOf(w, h) * 0.12f, dots = 9)
                dottedArc(pt(0.42f, 0.50f), w * 0.10f, h * 0.22f, 110f, 140f, 7, accentColor, rAccent)
                dottedLine(pt(0.34f, 0.70f), pt(0.66f, 0.74f), dotColor)
                dottedLine(pt(0.35f, 0.40f), pt(0.56f, 0.62f), dotColor)
                dotCluster(pt(0.30f, 0.48f), accentColor)
            }

            "supported_fish" -> {
                drawBedBase(0.80f)
                // Rolled towel under upper back highlighted
                dottedCircle(pt(0.36f, 0.73f), minOf(w, h) * 0.08f, dots = 7, color = accentColor, radius = rAccent)
                dottedCircle(pt(0.19f, 0.62f), minOf(w, h) * 0.12f, dots = 9)
                // Gently lifted chest arch
                dottedLine(pt(0.28f, 0.64f), pt(0.39f, 0.54f), accentColor, rAccent)
                dottedLine(pt(0.39f, 0.54f), pt(0.55f, 0.72f), dotColor)
                dottedLine(pt(0.55f, 0.72f), pt(0.84f, 0.75f), dotColor)
                drawArrowUp(0.39f, 0.46f, 0.24f, accentColor)
            }

            "half_happy_baby" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.19f, 0.50f), minOf(w, h) * 0.13f, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.54f, 0.50f), dotColor)
                // Bottom leg straight
                dottedLine(pt(0.54f, 0.57f), pt(0.84f, 0.57f), mutedColor, rBed * 1.2f)
                // Active leg bent wide outside ribs
                dottedLine(pt(0.54f, 0.43f), pt(0.46f, 0.22f), accentColor, rAccent)
                dottedLine(pt(0.46f, 0.22f), pt(0.62f, 0.22f), accentColor, rAccent)
                dottedLine(pt(0.34f, 0.42f), pt(0.52f, 0.24f), dotColor)
            }

            // ==================== BED PILATES ====================
            "pelvic_tilt" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                dottedLine(pt(0.51f, 0.70f), pt(0.65f, 0.38f), dotColor)
                dottedLine(pt(0.65f, 0.38f), pt(0.79f, 0.76f), dotColor)
                dotCluster(pt(0.48f, 0.69f), accentColor)
                dottedArc(pt(0.48f, 0.56f), w * 0.08f, h * 0.14f, 40f, 100f, 6, accentColor)
            }

            "heel_slides" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                // Bent stabilizing leg
                dottedLine(pt(0.51f, 0.70f), pt(0.64f, 0.39f), mutedColor, rBed * 1.2f)
                dottedLine(pt(0.64f, 0.39f), pt(0.76f, 0.75f), mutedColor, rBed * 1.2f)
                // Sliding straight leg + horizontal arrow
                dottedLine(pt(0.51f, 0.72f), pt(0.84f, 0.75f), accentColor, rAccent)
                dottedLine(pt(0.70f, 0.60f), pt(0.89f, 0.60f), accentColor, rAccent * 0.85f)
                drawCircle(accentColor, rAccent * 0.85f, pt(0.86f, 0.53f))
                drawCircle(accentColor, rAccent * 0.85f, pt(0.86f, 0.67f))
            }

            "knee_fall_out" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.19f, 0.50f), minOf(w, h) * 0.13f, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.53f, 0.50f), dotColor)
                // Stationary leg straight
                dottedLine(pt(0.53f, 0.56f), pt(0.82f, 0.56f), dotColor)
                // Drifting knee outward with arc
                dottedLine(pt(0.53f, 0.44f), pt(0.68f, 0.23f), accentColor, rAccent)
                dottedArc(pt(0.58f, 0.44f), w * 0.14f, h * 0.24f, -90f, 65f, 6, accentColor)
            }

            "bridge_hover" -> {
                drawBedBase(0.82f)
                dottedCircle(pt(0.19f, 0.66f), minOf(w, h) * 0.12f, dots = 9)
                // Lifted diagonal line from shoulders to knees
                dottedLine(pt(0.28f, 0.76f), pt(0.62f, 0.36f), accentColor, rAccent)
                dottedLine(pt(0.62f, 0.36f), pt(0.79f, 0.78f), dotColor)
                dottedLine(pt(0.79f, 0.78f), pt(0.85f, 0.76f), dotColor)
                drawArrowUp(0.49f, 0.78f, 0.55f, accentColor)
            }

            "dead_bug_tap" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                // Resting leg bent
                dottedLine(pt(0.51f, 0.70f), pt(0.64f, 0.40f), mutedColor, rBed * 1.2f)
                dottedLine(pt(0.64f, 0.40f), pt(0.78f, 0.75f), mutedColor, rBed * 1.2f)
                // Lifted tabletop leg hovering softly
                dottedLine(pt(0.51f, 0.70f), pt(0.52f, 0.36f), accentColor, rAccent)
                dottedLine(pt(0.52f, 0.36f), pt(0.72f, 0.36f), accentColor, rAccent)
                dottedLine(pt(0.72f, 0.42f), pt(0.72f, 0.66f), accentColor.copy(alpha = 0.6f), rBed)
            }

            "scapula_glides" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                dottedLine(pt(0.51f, 0.70f), pt(0.65f, 0.40f), dotColor)
                dottedLine(pt(0.65f, 0.40f), pt(0.79f, 0.75f), dotColor)
                // Arms reaching straight up to ceiling
                dottedLine(pt(0.30f, 0.68f), pt(0.30f, 0.22f), accentColor, rAccent)
                drawArrowUp(0.36f, 0.52f, 0.22f, accentColor)
            }

            "clamshell" -> {
                drawBedBase(0.80f)
                // Side-lying figure
                dottedCircle(pt(0.20f, 0.60f), minOf(w, h) * 0.12f, dots = 9)
                dottedLine(pt(0.29f, 0.64f), pt(0.52f, 0.66f), dotColor)
                // Bottom leg bent resting on mattress
                dottedLine(pt(0.52f, 0.68f), pt(0.67f, 0.64f), mutedColor, rBed * 1.2f)
                dottedLine(pt(0.67f, 0.64f), pt(0.79f, 0.75f), dotColor)
                // Top knee opening upward from stacked feet
                dottedLine(pt(0.52f, 0.65f), pt(0.66f, 0.31f), accentColor, rAccent)
                dottedLine(pt(0.66f, 0.31f), pt(0.79f, 0.74f), accentColor, rAccent)
                dottedArc(pt(0.65f, 0.50f), w * 0.08f, h * 0.22f, -110f, 80f, 5, accentColor)
            }

            "seated_tall" -> {
                drawBedBase(0.80f)
                // Support pillow behind lower back
                drawPillow(0.23f, 0.35f, 0.78f, 0.24f)
                dottedCircle(pt(0.41f, 0.24f), minOf(w, h) * 0.12f, dots = 9)
                dottedLine(pt(0.41f, 0.38f), pt(0.41f, 0.72f), accentColor, rAccent)
                dottedLine(pt(0.41f, 0.72f), pt(0.74f, 0.75f), dotColor)
                drawArrowUp(0.52f, 0.44f, 0.14f, accentColor)
            }

            "pelvic_clock" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.19f, 0.50f), minOf(w, h) * 0.125f, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.46f, 0.50f), dotColor)
                dottedLine(pt(0.62f, 0.50f), pt(0.84f, 0.43f), dotColor)
                dottedLine(pt(0.62f, 0.50f), pt(0.84f, 0.57f), dotColor)
                // Clock dial centered at pelvis
                val c = pt(0.54f, 0.50f)
                val r = minOf(w, h) * 0.23f
                dottedCircle(c, r, dots = 12, color = accentColor, radius = rBed * 1.15f)
                dotCluster(Offset(c.x, c.y - r), accentColor, rAccent * 0.8f)
                dotCluster(Offset(c.x, c.y + r), accentColor, rAccent * 0.8f)
            }

            // ==================== MOBILITY ====================
            "ankle_circles" -> {
                drawBedBase(0.80f)
                drawPillow(0.32f, 0.62f, 0.79f, 0.16f)
                // Leg resting on pillow with foot free
                dottedLine(pt(0.16f, 0.60f), pt(0.64f, 0.54f), dotColor)
                dottedLine(pt(0.64f, 0.54f), pt(0.69f, 0.34f), accentColor, rAccent)
                dottedCircle(pt(0.73f, 0.44f), minOf(w, h) * 0.20f, dots = 10, color = accentColor, radius = rBed * 1.2f)
            }

            "ankle_pumps" -> {
                drawBedBase(0.80f)
                dottedLine(pt(0.14f, 0.68f), pt(0.62f, 0.68f), dotColor)
                // Flexed foot position
                dottedLine(pt(0.62f, 0.68f), pt(0.60f, 0.40f), accentColor, rAccent)
                // Pointed foot position
                dottedLine(pt(0.62f, 0.68f), pt(0.83f, 0.56f), dotColor.copy(alpha = 0.6f), rBed * 1.2f)
                dottedArc(pt(0.62f, 0.68f), w * 0.20f, h * 0.34f, -92f, 65f, 7, accentColor)
            }

            "wrist_blossom" -> {
                drawTopDownBedFrame()
                // Two arms resting forward with blooming open dot fingers
                dottedLine(pt(0.14f, 0.50f), pt(0.45f, 0.50f), dotColor)
                dotCluster(pt(0.48f, 0.50f), accentColor)
                val center = pt(0.62f, 0.50f)
                val rays = 5
                for (i in 0 until rays) {
                    val ang = ((-58f + i * 29f) * PI / 180.0).toFloat()
                    dottedLine(
                        center,
                        Offset(center.x + cos(ang) * w * 0.16f, center.y + sin(ang) * h * 0.30f),
                        accentColor,
                        rAccent * 0.85f
                    )
                }
            }

            "windshield_wipers" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.19f, 0.50f), minOf(w, h) * 0.13f, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.54f, 0.50f), dotColor)
                // Knees swaying side to side
                dottedLine(pt(0.54f, 0.50f), pt(0.75f, 0.26f), accentColor, rAccent)
                dottedLine(pt(0.54f, 0.50f), pt(0.75f, 0.74f), dotColor.copy(alpha = 0.55f), rBed * 1.2f)
                dottedArc(pt(0.54f, 0.50f), w * 0.24f, h * 0.32f, -55f, 110f, 8, accentColor)
            }

            "chin_nod" -> {
                drawBedBase(0.80f)
                drawPillow(0.20f, 0.56f, 0.79f, 0.14f)
                // Larger side profile of head & neck
                val r = minOf(w, h) * 0.24f
                dottedCircle(pt(0.40f, 0.42f), r, dots = 12)
                dottedLine(pt(0.48f, 0.62f), pt(0.76f, 0.66f), dotColor)
                // Tiny yes-nod arc beside chin
                dottedArc(pt(0.58f, 0.42f), w * 0.08f, h * 0.20f, -60f, 120f, 6, accentColor)
                dotCluster(pt(0.52f, 0.56f), accentColor)
            }

            "head_rock" -> {
                drawTopDownBedFrame()
                // Large overhead head on pillow + left/right roll arc
                dottedCircle(pt(0.50f, 0.52f), minOf(w, h) * 0.25f, dots = 12)
                dottedLine(pt(0.32f, 0.80f), pt(0.68f, 0.80f), dotColor)
                dottedArc(pt(0.50f, 0.52f), w * 0.26f, h * 0.36f, -145f, 110f, 9, accentColor)
                dotCluster(pt(0.50f, 0.28f), accentColor)
            }

            "shoulder_rolls" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.21f, 0.50f), minOf(w, h) * 0.14f, dots = 10)
                dottedLine(pt(0.36f, 0.28f), pt(0.36f, 0.72f), dotColor)
                dottedLine(pt(0.36f, 0.50f), pt(0.78f, 0.50f), dotColor)
                dottedCircle(pt(0.36f, 0.25f), minOf(w, h) * 0.14f, dots = 8, color = accentColor, radius = rAccent * 0.8f)
                dottedCircle(pt(0.36f, 0.75f), minOf(w, h) * 0.14f, dots = 8, color = accentColor, radius = rAccent * 0.8f)
            }

            "snow_angel" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.19f, 0.50f), minOf(w, h) * 0.125f, dots = 9)
                dottedLine(pt(0.30f, 0.50f), pt(0.55f, 0.50f), dotColor)
                dottedLine(pt(0.55f, 0.45f), pt(0.84f, 0.43f), dotColor)
                dottedLine(pt(0.55f, 0.55f), pt(0.84f, 0.57f), dotColor)
                // Arms swept open in a soft V
                dottedLine(pt(0.34f, 0.45f), pt(0.24f, 0.16f), accentColor, rAccent)
                dottedLine(pt(0.34f, 0.55f), pt(0.24f, 0.84f), accentColor, rAccent)
                dottedArc(pt(0.34f, 0.50f), w * 0.18f, h * 0.36f, -155f, 60f, 5, accentColor.copy(alpha = 0.65f), rBed)
                dottedArc(pt(0.34f, 0.50f), w * 0.18f, h * 0.36f, 95f, 60f, 5, accentColor.copy(alpha = 0.65f), rBed)
            }

            // ==================== STRETCHES ====================
            "morning_yawn" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.28f, 0.50f), minOf(w, h) * 0.12f, dots = 9)
                dottedLine(pt(0.38f, 0.50f), pt(0.60f, 0.50f), dotColor)
                // Arms reaching overhead + legs reaching long
                dottedLine(pt(0.23f, 0.43f), pt(0.09f, 0.36f), accentColor, rAccent)
                dottedLine(pt(0.23f, 0.57f), pt(0.09f, 0.64f), accentColor, rAccent)
                dottedLine(pt(0.60f, 0.45f), pt(0.90f, 0.43f), accentColor, rAccent)
                dottedLine(pt(0.60f, 0.55f), pt(0.90f, 0.57f), accentColor, rAccent)
            }

            "calf_heel_reach" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                // Long active leg pressing heel out
                dottedLine(pt(0.51f, 0.71f), pt(0.82f, 0.71f), accentColor, rAccent)
                dottedLine(pt(0.82f, 0.71f), pt(0.80f, 0.46f), accentColor, rAccent)
                dottedLine(pt(0.84f, 0.58f), pt(0.92f, 0.58f), accentColor, rAccent * 0.85f)
            }

            "shoulder_hug" -> {
                drawTopDownBedFrame()
                dottedCircle(pt(0.21f, 0.50f), minOf(w, h) * 0.135f, dots = 10)
                dottedLine(pt(0.33f, 0.50f), pt(0.64f, 0.50f), dotColor)
                dottedLine(pt(0.64f, 0.44f), pt(0.86f, 0.44f), dotColor)
                dottedLine(pt(0.64f, 0.56f), pt(0.86f, 0.56f), dotColor)
                // Crossed self-hug arms
                dottedLine(pt(0.36f, 0.28f), pt(0.46f, 0.68f), accentColor, rAccent)
                dottedLine(pt(0.36f, 0.72f), pt(0.46f, 0.32f), accentColor, rAccent)
            }

            "hamstring_reach" -> {
                drawBedBase(0.80f)
                drawSupineSideHeadAndTorso(yBed = 0.78f)
                dottedLine(pt(0.51f, 0.72f), pt(0.84f, 0.76f), mutedColor, rBed * 1.2f)
                // Raised gently bent leg + strap to hands
                val knee = pt(0.62f, 0.42f)
                val foot = pt(0.67f, 0.18f)
                dottedLine(pt(0.51f, 0.70f), knee, accentColor, rAccent)
                dottedLine(knee, foot, accentColor, rAccent)
                dottedLine(pt(0.31f, 0.60f), foot, mutedColor, rBed, spacing * 1.0f)
            }

            "ear_to_shoulder" -> {
                // Clear front view of head gently tilted to shoulder
                val cx = 0.50f
                dottedLine(pt(0.26f, 0.78f), pt(0.74f, 0.78f), dotColor)
                dottedLine(pt(cx, 0.56f), pt(cx, 0.78f), dotColor)
                dottedCircle(pt(0.43f, 0.34f), minOf(w, h) * 0.20f, dots = 11, color = accentColor)
                dottedArc(pt(0.52f, 0.36f), w * 0.18f, h * 0.28f, -120f, 65f, 6, accentColor)
                dotCluster(pt(0.56f, 0.62f), accentColor)
            }

            "wrist_flexor" -> {
                drawBedBase(0.80f)
                // Forearm on bed, upright open palm guided back gently
                dottedLine(pt(0.18f, 0.72f), pt(0.56f, 0.72f), dotColor)
                dottedLine(pt(0.56f, 0.72f), pt(0.52f, 0.32f), accentColor, rAccent)
                dottedLine(pt(0.36f, 0.34f), pt(0.52f, 0.34f), dotColor)
                dotCluster(pt(0.56f, 0.72f), accentColor)
            }

            "quad_rest" -> {
                drawBedBase(0.80f)
                dottedCircle(pt(0.19f, 0.62f), minOf(w, h) * 0.12f, dots = 9)
                dottedLine(pt(0.28f, 0.66f), pt(0.51f, 0.68f), dotColor)
                // Bottom leg bent forward
                dottedLine(pt(0.51f, 0.68f), pt(0.67f, 0.64f), mutedColor, rBed * 1.2f)
                dottedLine(pt(0.67f, 0.64f), pt(0.80f, 0.76f), mutedColor, rBed * 1.2f)
                // Top leg heel drawn back behind hip
                dottedLine(pt(0.51f, 0.62f), pt(0.66f, 0.44f), accentColor, rAccent)
                dottedLine(pt(0.66f, 0.44f), pt(0.49f, 0.34f), accentColor, rAccent)
            }

            else -> { // body_melt
                drawTopDownBedFrame()
                dottedCircle(pt(0.20f, 0.50f), minOf(w, h) * 0.13f, dots = 9)
                dottedLine(pt(0.31f, 0.50f), pt(0.58f, 0.50f), dotColor)
                dottedLine(pt(0.36f, 0.34f), pt(0.48f, 0.22f), dotColor)
                dottedLine(pt(0.36f, 0.66f), pt(0.48f, 0.78f), dotColor)
                dottedLine(pt(0.58f, 0.44f), pt(0.84f, 0.40f), dotColor)
                dottedLine(pt(0.58f, 0.56f), pt(0.84f, 0.60f), dotColor)
                // Soft radiating melt halos
                dottedCircle(pt(0.20f, 0.50f), minOf(w, h) * 0.23f, dots = 10, color = accentColor.copy(alpha = 0.45f), radius = rBed)
                dottedCircle(pt(0.58f, 0.50f), minOf(w, h) * 0.22f, dots = 10, color = accentColor.copy(alpha = 0.45f), radius = rBed)
                dotCluster(pt(0.44f, 0.50f), accentColor, rAccent * 0.85f)
            }
        }
    }
}
