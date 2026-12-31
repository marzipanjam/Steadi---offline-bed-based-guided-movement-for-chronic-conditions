package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSteadiColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatTimeSec(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun SteadiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalSteadiColors.current.hairline,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun DotSectionHeader(
    title: String,
    trailing: String? = null,
    dotColor: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * A1: Steadi's signature overhead turtle rendered in crisp Nothing OS dot glyphs.
 * Default orientation (0f) faces NORTH (head at top). Use 90f for EAST (right) or 270f for WEST (left).
 */
private val TURTLE_DOT_GRID = listOf(
    "....#....", // 0 head tip (north)
    "...###...", // 1 head
    "...###...", // 2 neck
    ".#..#..#.", // 3 front flippers outer
    "##.###.##", // 4 front flippers + shell top
    "..#####..", // 5 shell upper
    ".#######.", // 6 shell middle
    ".###*###.", // 7 shell center (* = signal red dot)
    ".#######.", // 8 shell lower
    "..#####..", // 9 shell bottom
    ".#..#..#.", // 10 rear flippers
    ".#..#..#."  // 11 rear tips + tail
)

@Composable
fun TurtleDotGlyph(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = LocalSteadiColors.current.emergencyRed,
    inactiveColor: Color = Color.Transparent,
    rotationDegrees: Float = 0f,
    wiggleShift: Float = 0f,
    contentDescription: String = "Steadi dot-glyph turtle icon"
) {
    Canvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription }
    ) {
        val rows = TURTLE_DOT_GRID.size
        val cols = TURTLE_DOT_GRID.first().length
        val stepX = size.width / (cols + 1f)
        val stepY = size.height / (rows + 1f)
        val radius = minOf(stepX, stepY) * 0.36f

        withTransform({
            rotate(degrees = rotationDegrees, pivot = center)
        }) {
            for (r in 0 until rows) {
                val rowStr = TURTLE_DOT_GRID[r]
                for (c in 0 until cols) {
                    val ch = rowStr[c]
                    val color = when (ch) {
                        '*' -> accentColor
                        '#' -> dotColor
                        else -> inactiveColor
                    }
                    if (color != Color.Transparent) {
                        // Subtle organic flipper/head wiggle shift during crawling
                        val isFrontLeft = (r in 3..4 && c <= 2)
                        val isFrontRight = (r in 3..4 && c >= 6)
                        val isRearLeft = (r >= 10 && c <= 2)
                        val isRearRight = (r >= 10 && c >= 6)
                        val isHead = r <= 1
                        val dy = when {
                            isFrontLeft || isRearRight -> wiggleShift * stepY * 0.42f
                            isFrontRight || isRearLeft -> -wiggleShift * stepY * 0.42f
                            else -> 0f
                        }
                        val dx = if (isHead) wiggleShift * stepX * 0.22f else 0f
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(stepX * (c + 1f) + dx, stepY * (r + 1f) + dy)
                        )
                    }
                }
            }
        }
    }
}

/**
 * A1: Dot-matrix workout progress rail featuring the gliding turtle glyph facing EAST along the line.
 */
@Composable
fun TurtleProgressRail(
    progress: Float,
    totalSteps: Int,
    currentStepIndex: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = LocalSteadiColors.current.dotInactive,
    accentColor: Color = LocalSteadiColors.current.emergencyRed,
    reducedMotion: Boolean = false
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) spring(stiffness = 10000f) else spring(stiffness = 180f),
        label = "turtle_progress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val dotCount = 26
                val step = size.width / (dotCount - 1).coerceAtLeast(1)
                val cy = size.height / 2f
                for (i in 0 until dotCount) {
                    val frac = i.toFloat() / (dotCount - 1)
                    val filled = frac <= animatedProgress
                    drawCircle(
                        color = if (filled) activeColor else inactiveColor,
                        radius = if (filled) 3.4.dp.toPx() else 2.2.dp.toPx(),
                        center = Offset(i * step, cy)
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val markerSize = 28.dp
                val maxOffset = (maxWidth - markerSize).coerceAtLeast(0.dp)
                Box(
                    modifier = Modifier
                        .padding(start = maxOffset * animatedProgress)
                        .size(markerSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, activeColor.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    TurtleDotGlyph(
                        modifier = Modifier.size(20.dp),
                        dotColor = activeColor,
                        accentColor = accentColor,
                        rotationDegrees = 90f, // Facing along the progressing line
                        contentDescription = "Turtle progress marker at ${(animatedProgress * 100).toInt()} percent"
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "STEP ${currentStepIndex + 1} / ${totalSteps.coerceAtLeast(1)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = activeColor
            )
        }
    }
}

data class StreakMilestone(
    val day: Int,
    val title: String,
    val message: String,
    val scienceNote: String? = null
)

fun buildSteadiMilestones(currentStreakDays: Int): List<StreakMilestone> {
    val maxDay = maxOf(100, ((currentStreakDays / 10) + 2) * 10)
    val days = sortedSetOf(1, 3, 5, 7, 10, 14, 21)
    var w = 28
    while (w <= maxDay) {
        days.add(w)
        w += 7
    }
    var t = 30
    while (t <= maxDay) {
        days.add(t)
        t += 10
    }
    return days.map { day -> milestoneForDay(day) }
}

private fun milestoneForDay(day: Int): StreakMilestone = when (day) {
    1 -> StreakMilestone(
        day = 1,
        title = "First Step Taken",
        message = "You showed up today — and that is always the hardest part. Pause for one breath and notice how your body feels right now."
    )
    3 -> StreakMilestone(
        day = 3,
        title = "3 Days of Kindness",
        message = "Three days in a row of checking in with yourself. Notice if starting feels even a little easier than Day 1."
    )
    5 -> StreakMilestone(
        day = 5,
        title = "5-Day Rhythm",
        message = "Five consistent days — movement, breath, or honest rest. Briefly check in: any subtle shift in stiffness, tension, or mood?"
    )
    7 -> StreakMilestone(
        day = 7,
        title = "One Full Week",
        message = "Seven days of steady pacing! Compare today against where you began a week ago — even small gentleness counts."
    )
    10 -> StreakMilestone(
        day = 10,
        title = "10 Days Strong",
        message = "Double digits of consistent self-care. Notice what your energy patterns or favorite movements have taught you so far."
    )
    14 -> StreakMilestone(
        day = 14,
        title = "Two Weeks Steady",
        message = "Fourteen days of listening to your body consistently. Take a quiet moment to compare your baseline now versus Day 1."
    )
    21 -> StreakMilestone(
        day = 21,
        title = "21 Days — Solid Foundation",
        message = "Three full weeks of consistent logged care! Truly well done — pause and notice every small difference between now and when you started.",
        scienceNote = "Habit science check: You may have heard it takes '21 days to build a habit.' That figure actually traces back to plastic surgeon Dr. Maxwell Maltz (1960), who noted patients took ~21 days to adjust to a new self-image. A landmark University College London study (Lally et al., 2009) found real-world habits took anywhere from 18 to 254 days (averaging 66 days) to feel automatic — and crucially, missing a single day didn't undo progress. Your 21 days is a genuine, resilient baseline to build from."
    )
    28 -> StreakMilestone(
        day = 28,
        title = "Four Weeks Steady",
        message = "A full four-week cycle of listening to your body. Check in gently: how does your recovery or ease of movement compare to Day 1?"
    )
    30 -> StreakMilestone(
        day = 30,
        title = "30-Day Milestone",
        message = "Thirty consistent days of gentle care! Celebrate this quiet anchor and notice what your body has gained from showing up softly."
    )
    63 -> StreakMilestone(
        day = 63,
        title = "Nine Weeks — Near Habit Average",
        message = "Nine full weeks of consistent pacing! You are right around the 66-day average where habits begin feeling second nature.",
        scienceNote = "In Lally et al. (2009, UCL), 66 days was the average time for a daily behavior to start feeling automatic — and every rest day you honored kept you moving sustainably."
    )
    70 -> StreakMilestone(
        day = 70,
        title = "70 Days · 10 Weeks",
        message = "Ten full weeks and seventy days of Steadi care! Take a moment to look back at Day 1 and appreciate how far your baseline has come."
    )
    100 -> StreakMilestone(
        day = 100,
        title = "100 Days of Steadi",
        message = "One hundred consistent days — an extraordinary quiet commitment to your body. Pause, breathe, and honor every gentle step that brought you here."
    )
    else -> when {
        day % 7 == 0 && day % 10 == 0 -> StreakMilestone(
            day = day,
            title = "${day / 7} Weeks & $day Days",
            message = "A rare double milestone — ${day / 7} full weeks and $day days logged! Check in: what feels steadier than when you started?"
        )
        day % 7 == 0 -> StreakMilestone(
            day = day,
            title = "${day / 7} Weeks Steady",
            message = "${day / 7} full weeks of consistent care. Briefly pause and notice any small shift in comfort, breath, or confidence since last week."
        )
        else -> StreakMilestone(
            day = day,
            title = "$day-Day Milestone",
            message = "$day days of showing up with compassion. Take a gentle check-in: how does your body feel today compared to Day 1?"
        )
    }
}

/**
 * History STEADI STREAK tracker with turtle facing along the horizontally scrollable dot line
 * and white dot-cluster milestone markers at Days 1, 3, 5, 7, 10, 14, 21, plus every week
 * and every multiple of 10 beyond Day 21.
 */
@Composable
fun SteadiStreakTrackerCard(
    currentStreakDays: Int,
    totalHonoredDays: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalSteadiColors.current
    val density = LocalDensity.current
    val milestones = remember(currentStreakDays) { buildSteadiMilestones(currentStreakDays) }
    val highestAchieved = milestones.lastOrNull { currentStreakDays >= it.day }
    var inspectedDay by remember(highestAchieved?.day) {
        mutableIntStateOf(highestAchieved?.day ?: 1)
    }
    val inspectedMilestone = milestones.firstOrNull { it.day == inspectedDay } ?: milestones.first()

    // Piecewise linear fraction along evenly spaced milestone nodes so labels & clusters never crowd
    val turtleIndexFrac = remember(currentStreakDays, milestones) {
        if (milestones.size <= 1) return@remember 0f
        if (currentStreakDays <= milestones.first().day) {
            return@remember if (currentStreakDays <= 0) 0f else (currentStreakDays.toFloat() / milestones.first().day.toFloat()).coerceIn(0f, 1f) * 0f
        }
        val lastIdx = milestones.lastIndex
        if (currentStreakDays >= milestones[lastIdx].day) return@remember 1f
        for (i in 0 until lastIdx) {
            val a = milestones[i].day
            val b = milestones[i + 1].day
            if (currentStreakDays in a..b) {
                val seg = (currentStreakDays - a).toFloat() / (b - a).coerceAtLeast(1)
                return@remember (i + seg) / lastIdx.toFloat()
            }
        }
        0f
    }

    val slotWidth = 60.dp
    val sidePad = 24.dp
    val trackWidthDp = slotWidth * (milestones.size - 1).coerceAtLeast(1) + sidePad * 2
    val scrollState = rememberScrollState()

    LaunchedEffect(turtleIndexFrac, milestones.size) {
        val targetPx = with(density) { (trackWidthDp * turtleIndexFrac - 120.dp).toPx() }
            .roundToInt()
            .coerceAtLeast(0)
        scrollState.animateScrollTo(targetPx)
    }

    val dotClusterColor = if (ext.isDark) Color(0xFFF4F3EF) else Color(0xFFFFFFFF)
    val dotClusterRing = if (ext.isDark) Color(0xFFF4F3EF).copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)

    SteadiCard(modifier = modifier) {
        Text(
            text = "STEADI STREAK",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "$currentStreakDays-DAY CONSISTENT STREAK · $totalHonoredDays TOTAL DAYS HONORED",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Scroll right for weekly & 10-day milestones beyond Day 21",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Horizontally scrollable line tracker with milestone white dot clusters + right-facing turtle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            Box(
                modifier = Modifier
                    .width(trackWidthDp)
                    .height(72.dp)
            ) {
                val activePrimary = MaterialTheme.colorScheme.primary
                val inactiveDot = ext.dotInactive
                val dotCount = (milestones.size - 1) * 5 + 1

                // Base dotted progression rail
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .padding(horizontal = sidePad)
                        .align(Alignment.Center)
                ) {
                    val step = size.width / (dotCount - 1).coerceAtLeast(1)
                    val cy = size.height / 2f
                    for (i in 0 until dotCount) {
                        val frac = i.toFloat() / (dotCount - 1).coerceAtLeast(1)
                        val filled = frac <= turtleIndexFrac && currentStreakDays > 0
                        drawCircle(
                            color = if (filled) activePrimary else inactiveDot.copy(alpha = 0.55f),
                            radius = if (filled) 3.dp.toPx() else 2.dp.toPx(),
                            center = Offset(i * step, cy)
                        )
                    }
                }

                // Milestone white dot clusters
                milestones.forEachIndexed { idx, m ->
                    val centerX = sidePad + slotWidth * idx
                    val achieved = currentStreakDays >= m.day
                    val selected = inspectedDay == m.day
                    val isMajor = m.day == 21 || m.day % 10 == 0

                    Box(
                        modifier = Modifier
                            .offset(x = centerX - 24.dp)
                            .size(width = 48.dp, height = 72.dp)
                            .clickable { inspectedDay = m.day }
                            .testTag("milestone_day_${m.day}")
                            .semantics {
                                contentDescription = "Day ${m.day} milestone, ${if (achieved) "achieved" else "upcoming"}"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // White dot cluster (diamond of 4 crisp dots)
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val c = size.width / 2f
                            val r = if (isMajor) 4.8.dp.toPx() else 4.0.dp.toPx()
                            val dotR = if (achieved) 2.5.dp.toPx() else 1.8.dp.toPx()
                            val clusterFill = if (achieved) dotClusterColor else dotClusterColor.copy(alpha = 0.55f)

                            if (achieved || selected) {
                                drawCircle(
                                    color = if (selected) ext.emergencyRed.copy(alpha = 0.35f) else dotClusterRing,
                                    radius = if (isMajor) 10.dp.toPx() else 9.dp.toPx(),
                                    center = Offset(c, c)
                                )
                            }
                            drawCircle(color = clusterFill, radius = dotR, center = Offset(c, c - r))
                            drawCircle(color = clusterFill, radius = dotR, center = Offset(c, c + r))
                            drawCircle(color = clusterFill, radius = dotR, center = Offset(c - r, c))
                            drawCircle(color = clusterFill, radius = dotR, center = Offset(c + r, c))
                            if (selected) {
                                drawCircle(color = ext.emergencyRed, radius = 1.8.dp.toPx(), center = Offset(c, c))
                            }
                        }

                        Text(
                            text = if (m.day > 21 && m.day % 7 == 0) "W${m.day / 7}·${m.day}" else "${m.day}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 0.dp)
                        )
                    }
                }

                // Turtle dot-glyph facing right along the progressing line
                val turtleSize = 32.dp
                val usableWidth = (trackWidthDp - sidePad * 2).coerceAtLeast(0.dp)
                val turtleX = (sidePad + usableWidth * turtleIndexFrac - turtleSize / 2).coerceAtLeast(0.dp)
                Box(
                    modifier = Modifier
                        .offset(x = turtleX)
                        .size(turtleSize)
                        .align(Alignment.TopStart)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, activePrimary.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    TurtleDotGlyph(
                        modifier = Modifier.size(22.dp),
                        dotColor = activePrimary,
                        accentColor = ext.emergencyRed,
                        rotationDegrees = 90f, // Explicitly faces the horizontal line it is progressing along
                        contentDescription = "Steadi streak turtle at day $currentStreakDays facing forward"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Milestone Check-In & Celebration Callout
        val achievedInspected = currentStreakDays >= inspectedMilestone.day
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = if (achievedInspected) ext.statusBreath.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(
                1.dp,
                if (achievedInspected) ext.statusBreath.copy(alpha = 0.55f) else ext.hairline
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAY ${inspectedMilestone.day} · ${inspectedMilestone.title.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (achievedInspected) ext.statusBreath else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (achievedInspected) "UNLOCKED" else "UPCOMING",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (achievedInspected) ext.statusBreath else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = inspectedMilestone.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                inspectedMilestone.scienceNote?.let { note ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairline)
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5-Point Retro Segmented Dot-Matrix Battery Meter
 */
@Composable
fun RetroBatteryMeter(
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Energy Battery",
    showDescriptions: Boolean = true
) {
    val ext = LocalSteadiColors.current
    val labels = listOf(
        1 to "Rest",
        2 to "Very Low",
        3 to "Steady",
        4 to "Moderate",
        5 to "Good"
    )
    val descriptions = mapOf(
        1 to "Ultra-gentle supine rest, breathwork & pillow support only.",
        2 to "Very light stretches & circulation pumps with zero strain.",
        3 to "Balanced bed yoga, gentle mobility & supported pilates.",
        4 to "Steady mindful bed pilates & full-body lengthening.",
        5 to "Full gentle reserve — explore any bed routine safely."
    )

    Column(modifier = modifier.fillMaxWidth()) {
        DotSectionHeader(
            title = title,
            trailing = "$selectedLevel / 5 CELLS",
            dotColor = if (selectedLevel <= 1) ext.emergencyRed else MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEach { (level, label) ->
                val isFilled = level <= selectedLevel
                val isSelected = level == selectedLevel
                val fillColor by animateColorAsState(
                    targetValue = when {
                        isFilled && selectedLevel == 1 -> ext.emergencyRed
                        isFilled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    label = "battery_cell"
                )
                val borderColor = if (isSelected) {
                    if (selectedLevel == 1) ext.emergencyRed else MaterialTheme.colorScheme.primary
                } else {
                    ext.hairline
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 66.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(fillColor)
                        .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable { onSelectLevel(level) }
                        .testTag("battery_level_$level")
                        .semantics { contentDescription = "Energy level $level out of 5, $label" }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    val dotColor = if (isFilled) {
                        if (selectedLevel == 1) Color.White.copy(alpha = 0.9f)
                        else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    } else {
                        ext.dotInactive
                    }
                    Canvas(modifier = Modifier.size(width = 24.dp, height = 14.dp)) {
                        for (r in 0..1) {
                            for (c in 0..2) {
                                drawCircle(
                                    color = dotColor,
                                    radius = 2.dp.toPx(),
                                    center = Offset(
                                        x = size.width * (0.2f + c * 0.3f),
                                        y = size.height * (0.28f + r * 0.44f)
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        text = level.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            isFilled && selectedLevel == 1 -> Color.White
                            isFilled -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = label.split(" ").first().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isFilled && selectedLevel == 1 -> Color.White.copy(alpha = 0.85f)
                            isFilled -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(ext.hairline)
            )
        }

        if (showDescriptions) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = descriptions[selectedLevel] ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
