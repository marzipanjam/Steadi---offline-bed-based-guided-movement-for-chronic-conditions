package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSteadiColors
import com.example.ui.theme.SteadiThemeFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class TurtleSimState {
    IDLE,
    WALKING,
    TURNING,
    EATING
}

private data class EdibleItem(
    val xFrac: Float,
    val dropProgress: Float = 0f,
    val spawnedByUser: Boolean = false
)

// ==================== THEME-MATCHED DOT-GLYPH EDIBLES ====================

private val STRAWBERRY_GRID = listOf(
    "..##.##..",
    "..#####..",
    ".#######.",
    ".#######.",
    "..#####..",
    "..#####..",
    "...###...",
    "....#...."
)

private val FLOWER_GRID = listOf(
    "...###...",
    "..#####..",
    ".##...##.",
    "###.*.###",
    ".##...##.",
    "..#####..",
    "...###...",
    "....#...."
)

private val BANANA_GRID = listOf(
    "......#..",
    ".....##..",
    "....###..",
    "...###...",
    "..###....",
    ".####....",
    ".###.....",
    "..#......"
)

private val THREE_LEAVES_GRID = listOf(
    "...###...",
    "..#####..",
    "#..###..#",
    "##..#..##",
    "###.#.###",
    ".##.#.##.",
    "..#####..",
    "....#...."
)

private val BLUEBERRY_GRID = listOf(
    "...###...",
    "..#####..",
    ".##*####.",
    ".##*####.",
    ".#######.",
    "..#####..",
    "...###..."
)

// Tiny dot-glyph heart shown above the turtle's heart after eating a user-dropped snack
private val TINY_HEART_GRID = listOf(
    ".#.#.",
    "#####",
    ".###.",
    "..#.."
)

@Composable
private fun EdibleDotGlyph(
    themeFamily: SteadiThemeFamily,
    accentColor: Color,
    leafColor: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    val grid = when (themeFamily) {
        SteadiThemeFamily.MONOCHROME -> STRAWBERRY_GRID
        SteadiThemeFamily.DYNAMIC -> FLOWER_GRID
        SteadiThemeFamily.AMBER -> BANANA_GRID
        SteadiThemeFamily.SAGE -> THREE_LEAVES_GRID
        SteadiThemeFamily.BLUEPRINT -> BLUEBERRY_GRID
    }

    Canvas(modifier = modifier) {
        val rows = grid.size
        val cols = grid.first().length
        val stepX = size.width / (cols + 1f)
        val stepY = size.height / (rows + 1f)
        val radius = minOf(stepX, stepY) * 0.40f

        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val ch = rowStr[c]
                if (ch == ' ') continue
                val color = when {
                    ch == '*' -> Color(0xFFF4F3EF).copy(alpha = alpha)
                    ch == '#' && themeFamily == SteadiThemeFamily.MONOCHROME && r == 0 ->
                        leafColor.copy(alpha = alpha)
                    ch == '#' -> accentColor.copy(alpha = alpha)
                    else -> Color.Transparent
                }
                if (color != Color.Transparent) {
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = Offset(stepX * (c + 1f), stepY * (r + 1f))
                    )
                }
            }
        }
    }
}

@Composable
private fun HeartDotGlyph(
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val rows = TINY_HEART_GRID.size
        val cols = TINY_HEART_GRID.first().length
        val stepX = size.width / (cols + 1f)
        val stepY = size.height / (rows + 1f)
        val radius = minOf(stepX, stepY) * 0.42f
        val drawColor = color.copy(alpha = alpha.coerceIn(0f, 1f))
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (TINY_HEART_GRID[r][c] == '#') {
                    drawCircle(
                        color = drawColor,
                        radius = radius,
                        center = Offset(stepX * (c + 1f), stepY * (r + 1f))
                    )
                }
            }
        }
    }
}

/**
 * Cozy turtle snack simulation:
 * - Two states: IDLE (resting quietly) and WALKING (1..5 full width-and-back loops).
 * - Movement & shuffle-to-turn speeds are 20% slower (7.6s per full width, 2.4s per 180° turn).
 * - Random theme-matched edible drops at least every 2 minutes.
 * - Players can also TAP anywhere along the line to spawn a snack; when the turtle eats a
 *   player-spawned snack, a small dot-glyph heart rises gently over the turtle's heart.
 */
@Composable
fun SteadiHeroTurtleTrack(
    themeFamily: SteadiThemeFamily,
    modifier: Modifier = Modifier,
    dotColor: Color = Color(0xFFF4F3EF),
    trackDotColor: Color = Color(0xFF3E3E44),
    accentColor: Color = LocalSteadiColors.current.emergencyRed,
    reducedMotion: Boolean = false
) {
    val treatAccent = when (themeFamily) {
        SteadiThemeFamily.MONOCHROME -> LocalSteadiColors.current.emergencyRed
        SteadiThemeFamily.DYNAMIC -> MaterialTheme.colorScheme.secondary
        SteadiThemeFamily.AMBER -> Color(0xFFF09A36)
        SteadiThemeFamily.SAGE -> Color(0xFF4CC381)
        SteadiThemeFamily.BLUEPRINT -> Color(0xFF5DA9FF)
    }

    val walkSpeedPerSec = 1f / 7.6f
    val turnDurationSec = 2.4f

    var turtleX by remember { mutableFloatStateOf(0.10f) }
    var facingRight by remember { mutableStateOf(true) }
    var baseRotation by remember { mutableFloatStateOf(90f) }
    var displayRotation by remember { mutableFloatStateOf(90f) }
    var wiggleShift by remember { mutableFloatStateOf(0f) }
    var bobY by remember { mutableFloatStateOf(0f) }
    var simState by remember { mutableStateOf(TurtleSimState.WALKING) }

    var remainingHalfLegs by remember { mutableIntStateOf(Random.nextInt(1, 6) * 2) }
    var stateTimerSec by remember { mutableFloatStateOf(0f) }
    var idleTargetSec by remember { mutableFloatStateOf(6f) }
    var animClockSec by remember { mutableFloatStateOf(0f) }

    var turnStartRot by remember { mutableFloatStateOf(90f) }
    var turnTargetFacingRight by remember { mutableStateOf(false) }

    var edible by remember { mutableStateOf<EdibleItem?>(null) }
    var nextDropCountdownSec by remember { mutableFloatStateOf(Random.nextInt(10, 23).toFloat()) }
    var puffAlpha by remember { mutableFloatStateOf(0f) }
    var puffX by remember { mutableFloatStateOf(0.5f) }

    // Floating heart above turtle's heart after eating a user-spawned snack
    var heartTimerSec by remember { mutableFloatStateOf(0f) }
    var heartX by remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos
            animClockSec += dt

            if (puffAlpha > 0f) {
                puffAlpha = (puffAlpha - dt * 1.4f).coerceAtLeast(0f)
            }
            if (heartTimerSec > 0f) {
                heartTimerSec = (heartTimerSec - dt).coerceAtLeast(0f)
            }

            if (edible == null) {
                nextDropCountdownSec -= dt
                if (nextDropCountdownSec <= 0f) {
                    var spawnX = Random.nextFloat() * 0.78f + 0.11f
                    if (abs(spawnX - turtleX) < 0.16f) {
                        spawnX = if (turtleX > 0.5f) 0.16f else 0.84f
                    }
                    edible = EdibleItem(xFrac = spawnX, dropProgress = 0f, spawnedByUser = false)
                    nextDropCountdownSec = Random.nextInt(25, 118).toFloat()
                }
            } else {
                val cur = edible!!
                if (cur.dropProgress < 1f) {
                    edible = cur.copy(dropProgress = (cur.dropProgress + dt * 2.2f).coerceAtMost(1f))
                }
            }

            val currentEdible = edible

            fun beginTurn(targetRight: Boolean) {
                turnStartRot = baseRotation
                turnTargetFacingRight = targetRight
                stateTimerSec = 0f
                simState = TurtleSimState.TURNING
            }

            when (simState) {
                TurtleSimState.IDLE -> {
                    stateTimerSec += dt
                    wiggleShift = sin(animClockSec * 1.1f) * 0.08f
                    bobY = 0f
                    displayRotation = baseRotation

                    if (currentEdible != null) {
                        val wantsRight = currentEdible.xFrac >= turtleX
                        if (wantsRight != facingRight) {
                            beginTurn(wantsRight)
                        } else {
                            simState = TurtleSimState.WALKING
                        }
                    } else if (stateTimerSec >= idleTargetSec) {
                        remainingHalfLegs = Random.nextInt(1, 6) * 2
                        stateTimerSec = 0f
                        simState = TurtleSimState.WALKING
                    }
                }

                TurtleSimState.TURNING -> {
                    stateTimerSec += dt
                    val u = (stateTimerSec / turnDurationSec).coerceIn(0f, 1f)
                    val wobble = (sin(u * 2.0 * PI * 5.0) * 11.0 * (1f - u * 0.35f)).toFloat()
                    displayRotation = turnStartRot + (u * 180f) + wobble
                    wiggleShift = (sin(u * 2.0 * PI * 7.0) * 1.25f).toFloat()
                    bobY = (sin(u * 2.0 * PI * 5.0) * 2.6f).toFloat()

                    if (u >= 1f) {
                        facingRight = turnTargetFacingRight
                        baseRotation = if (facingRight) 90f else 270f
                        displayRotation = baseRotation
                        bobY = 0f
                        stateTimerSec = 0f
                        simState = TurtleSimState.WALKING
                    }
                }

                TurtleSimState.WALKING -> {
                    wiggleShift = sin(animClockSec * 5.2f)
                    bobY = sin(animClockSec * 10.4f) * 1.2f
                    displayRotation = baseRotation + sin(animClockSec * 4.2f) * 4.5f

                    if (currentEdible != null) {
                        val dx = currentEdible.xFrac - turtleX
                        if (abs(dx) < 0.035f && currentEdible.dropProgress >= 0.8f) {
                            simState = TurtleSimState.EATING
                            stateTimerSec = 0f
                        } else if ((dx > 0f && !facingRight) || (dx < 0f && facingRight)) {
                            beginTurn(dx > 0f)
                        } else {
                            val dir = if (facingRight) 1f else -1f
                            turtleX = (turtleX + dir * walkSpeedPerSec * dt).coerceIn(0f, 1f)
                        }
                    } else {
                        val dir = if (facingRight) 1f else -1f
                        val nextX = turtleX + dir * walkSpeedPerSec * dt
                        if (facingRight && nextX >= 1f) {
                            turtleX = 1f
                            remainingHalfLegs--
                            if (remainingHalfLegs <= 0) {
                                simState = TurtleSimState.IDLE
                                stateTimerSec = 0f
                                idleTargetSec = Random.nextInt(5, 13).toFloat()
                            } else {
                                beginTurn(false)
                            }
                        } else if (!facingRight && nextX <= 0f) {
                            turtleX = 0f
                            remainingHalfLegs--
                            if (remainingHalfLegs <= 0) {
                                simState = TurtleSimState.IDLE
                                stateTimerSec = 0f
                                idleTargetSec = Random.nextInt(5, 13).toFloat()
                            } else {
                                beginTurn(true)
                            }
                        } else {
                            turtleX = nextX
                        }
                    }
                }

                TurtleSimState.EATING -> {
                    stateTimerSec += dt
                    wiggleShift = sin(stateTimerSec * 12f) * 0.7f
                    bobY = sin(stateTimerSec * 14f) * 1.8f
                    displayRotation = baseRotation + sin(stateTimerSec * 10f) * 5f

                    if (stateTimerSec >= 1.4f) {
                        val wasUserSpawned = currentEdible?.spawnedByUser == true
                        puffX = currentEdible?.xFrac ?: turtleX
                        puffAlpha = 0.9f
                        if (wasUserSpawned) {
                            heartX = turtleX
                            heartTimerSec = 2.6f
                        }
                        edible = null
                        stateTimerSec = 0f
                        if (remainingHalfLegs > 0) {
                            simState = TurtleSimState.WALKING
                        } else {
                            simState = TurtleSimState.IDLE
                            idleTargetSec = Random.nextInt(5, 11).toFloat()
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .semantics {
                contentDescription = "Turtle companion track. Tap anywhere along the line to drop a snack for the turtle."
            }
            .pointerInput(reducedMotion) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                    if (reducedMotion) {
                        heartX = 0.28f
                        heartTimerSec = 2.2f
                    } else {
                        edible = EdibleItem(xFrac = frac, dropProgress = 0f, spawnedByUser = true)
                        nextDropCountdownSec = Random.nextInt(30, 118).toFloat()
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val turtleSize = 52.dp
        val edibleSize = 34.dp
        val heartSize = 18.dp
        val maxTurtleOffset = (maxWidth - turtleSize).coerceAtLeast(0.dp)
        val maxEdibleOffset = (maxWidth - edibleSize).coerceAtLeast(0.dp)
        val maxHeartOffset = (maxWidth - heartSize).coerceAtLeast(0.dp)

        // Subtle dotted horizon rail
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val count = 34
            val step = size.width / (count - 1).coerceAtLeast(1)
            val cy = size.height / 2f
            for (i in 0 until count) {
                val frac = i.toFloat() / (count - 1)
                val nearTurtle = abs(frac - turtleX) < 0.09f
                drawCircle(
                    color = if (nearTurtle) dotColor.copy(alpha = 0.65f) else trackDotColor,
                    radius = if (nearTurtle) 2.5.dp.toPx() else 1.8.dp.toPx(),
                    center = Offset(i * step, cy)
                )
            }

            if (puffAlpha > 0f) {
                val px = size.width * puffX
                val spread = (1f - puffAlpha) * 16.dp.toPx()
                val c = treatAccent.copy(alpha = puffAlpha)
                drawCircle(c, 2.2.dp.toPx(), Offset(px - spread, cy - spread * 0.6f))
                drawCircle(c, 2.2.dp.toPx(), Offset(px + spread, cy - spread * 0.6f))
                drawCircle(c, 1.8.dp.toPx(), Offset(px, cy - spread * 1.1f))
            }
        }

        // Theme-matched edible dot-glyph icon
        val showEdible = if (reducedMotion) EdibleItem(xFrac = 0.72f, dropProgress = 1f) else edible
        showEdible?.let { item ->
            val dropOffsetY = (-(1f - item.dropProgress) * 26f).dp
            EdibleDotGlyph(
                themeFamily = themeFamily,
                accentColor = treatAccent,
                leafColor = Color(0xFF4CC381),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (maxEdibleOffset * item.xFrac).roundToPx(),
                            y = dropOffsetY.roundToPx()
                        )
                    }
                    .size(edibleSize)
            )
        }

        // Animated dot-glyph turtle
        val finalX = if (reducedMotion) 0.28f else turtleX
        TurtleDotGlyph(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (maxTurtleOffset * finalX).roundToPx(),
                        y = (if (reducedMotion) 0f else bobY).dp.roundToPx()
                    )
                }
                .size(turtleSize),
            dotColor = dotColor,
            accentColor = accentColor,
            rotationDegrees = if (reducedMotion) 90f else displayRotation,
            wiggleShift = if (reducedMotion) 0f else wiggleShift,
            contentDescription = "Steadi turtle companion moving softly along the track"
        )

        // Small dot-glyph heart floating right above the turtle's heart after eating a user-dropped snack
        if (heartTimerSec > 0f) {
            val totalLife = 2.6f
            val progress = 1f - (heartTimerSec / totalLife).coerceIn(0f, 1f)
            val heartAlpha = when {
                progress < 0.2f -> progress / 0.2f
                progress > 0.65f -> (1f - progress) / 0.35f
                else -> 1f
            }
            val riseY = (-10f - (progress * 18f)).dp
            HeartDotGlyph(
                color = accentColor,
                alpha = heartAlpha,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (maxHeartOffset * (if (reducedMotion) 0.28f else heartX)).roundToPx(),
                            y = riseY.roundToPx()
                        )
                    }
                    .size(heartSize)
            )
        }
    }
}
