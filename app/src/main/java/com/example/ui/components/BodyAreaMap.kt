package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.BodyZone
import com.example.data.ZoneSelectionState
import com.example.ui.theme.LocalSteadiColors
import kotlin.math.roundToInt

private data class BodyNodePos(
    val zone: BodyZone,
    val xFrac: Float,
    val yFrac: Float
)

private val BODY_NODES = listOf(
    BodyNodePos(BodyZone.HEAD, 0.50f, 0.085f),
    BodyNodePos(BodyZone.JAW, 0.50f, 0.188f),
    BodyNodePos(BodyZone.NECK_SHOULDERS, 0.50f, 0.292f),
    BodyNodePos(BodyZone.UPPER_BACK, 0.50f, 0.398f),
    BodyNodePos(BodyZone.ARMS_WRISTS, 0.17f, 0.485f),
    BodyNodePos(BodyZone.CORE, 0.50f, 0.504f),
    BodyNodePos(BodyZone.LOWER_BACK, 0.83f, 0.504f),
    BodyNodePos(BodyZone.HIPS_GLUTES, 0.50f, 0.612f),
    BodyNodePos(BodyZone.LEGS_KNEES, 0.36f, 0.765f),
    BodyNodePos(BodyZone.ANKLES_FEET, 0.64f, 0.900f)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveBodyAreaSelector(
    zoneStates: Map<BodyZone, ZoneSelectionState>,
    isGeneralStretch: Boolean,
    onCycleZone: (BodyZone) -> Unit,
    hiddenZones: Set<BodyZone> = emptySet(),
    modifier: Modifier = Modifier
) {
    val ext = LocalSteadiColors.current
    val primary = MaterialTheme.colorScheme.primary
    val avoidColor = ext.emergencyRed

    Column(modifier = modifier.fillMaxWidth()) {
        DotSectionHeader(
            title = "Body Focus & Flare Map",
            dotColor = if (zoneStates.values.any { it == ZoneSelectionState.AVOID }) avoidColor else primary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // One-tap General Stretch reset pill
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onCycleZone(BodyZone.GENERAL) }
                .testTag("general_stretch_button"),
            shape = RoundedCornerShape(12.dp),
            color = if (isGeneralStretch) primary else MaterialTheme.colorScheme.surfaceVariant,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isGeneralStretch) primary else ext.hairline
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isGeneralStretch) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isGeneralStretch) "GENERAL STRETCH ACTIVE" else "SWITCH TO GENERAL STRETCH",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isGeneralStretch) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Minimalist dot-silhouette interactive map
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .border(1.dp, ext.hairline, RoundedCornerShape(16.dp))
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val strokeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
            val dotBg = ext.dotInactive.copy(alpha = 0.25f)

            Canvas(modifier = Modifier.matchParentSize()) {
                // Subtle background dot grid
                val gridStep = 18.dp.toPx()
                var gx = gridStep / 2f
                while (gx < size.width) {
                    var gy = gridStep / 2f
                    while (gy < size.height) {
                        drawCircle(color = dotBg, radius = 1.dp.toPx(), center = Offset(gx, gy))
                        gy += gridStep
                    }
                    gx += gridStep
                }

                // Expanded minimalist geometric bed-rest silhouette (larger head + longer trunk)
                val cx = size.width * 0.50f
                val headR = size.height * 0.088f
                val headCenterY = size.height * 0.125f
                drawCircle(
                    color = strokeColor,
                    radius = headR,
                    center = Offset(cx, headCenterY),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Neck connector
                drawLine(
                    color = strokeColor,
                    start = Offset(cx - size.width * 0.04f, headCenterY + headR - 2.dp.toPx()),
                    end = Offset(cx - size.width * 0.04f, size.height * 0.255f),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(cx + size.width * 0.04f, headCenterY + headR - 2.dp.toPx()),
                    end = Offset(cx + size.width * 0.04f, size.height * 0.255f),
                    strokeWidth = 1.5.dp.toPx()
                )
                // Longer torso / trunk for clear label spacing
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(cx - size.width * 0.135f, size.height * 0.255f),
                    size = Size(size.width * 0.27f, size.height * 0.39f),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Arms (hidden when ARMS_WRISTS is turned off in Accessibility settings)
                if (BodyZone.ARMS_WRISTS !in hiddenZones) {
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx - size.width * 0.135f, size.height * 0.295f),
                        end = Offset(size.width * 0.17f, size.height * 0.485f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx + size.width * 0.135f, size.height * 0.295f),
                        end = Offset(size.width * 0.83f, size.height * 0.485f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                // Legs (adapts gracefully when LEGS_KNEES and/or ANKLES_FEET are hidden)
                val hideLegs = BodyZone.LEGS_KNEES in hiddenZones
                val hideAnkles = BodyZone.ANKLES_FEET in hiddenZones
                if (!(hideLegs && hideAnkles)) {
                    val legColor = if (hideLegs) strokeColor.copy(alpha = 0.25f) else strokeColor
                    val legEndYFrac = if (hideAnkles) 0.815f else 0.900f
                    val leftEndXFrac = if (hideAnkles) 0.388f else 0.36f
                    val rightEndXFrac = if (hideAnkles) 0.612f else 0.64f
                    drawLine(
                        color = legColor,
                        start = Offset(cx - size.width * 0.08f, size.height * 0.645f),
                        end = Offset(size.width * leftEndXFrac, size.height * legEndYFrac),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = legColor,
                        start = Offset(cx + size.width * 0.08f, size.height * 0.645f),
                        end = Offset(size.width * rightEndXFrac, size.height * legEndYFrac),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Split tap hints at the top of the body map frame
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("body_map_hint_avoid")
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(avoidColor)
                    )
                    Text(
                        text = "1 TAP AVOID",
                        style = MaterialTheme.typography.labelSmall,
                        color = avoidColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("body_map_hint_focus")
                ) {
                    Text(
                        text = "2 TAP FOCUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }
            }

            // 48dp+ tappable glyph nodes on top of the silhouette
            BODY_NODES.filter { it.zone !in hiddenZones }.forEach { node ->
                val state = zoneStates[node.zone] ?: ZoneSelectionState.NEUTRAL
                val nodeFill = when (state) {
                    ZoneSelectionState.FOCUS -> primary
                    ZoneSelectionState.AVOID -> avoidColor
                    ZoneSelectionState.NEUTRAL -> MaterialTheme.colorScheme.surface
                }
                val nodeText = when (state) {
                    ZoneSelectionState.FOCUS -> MaterialTheme.colorScheme.onPrimary
                    ZoneSelectionState.AVOID -> Color.White
                    ZoneSelectionState.NEUTRAL -> MaterialTheme.colorScheme.onSurface
                }
                val nodeBorder = when (state) {
                    ZoneSelectionState.FOCUS -> primary
                    ZoneSelectionState.AVOID -> avoidColor
                    ZoneSelectionState.NEUTRAL -> ext.hairline
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (wPx * node.xFrac).roundToInt() - 28.dp.roundToPx(),
                                y = (hPx * node.yFrac).roundToInt() - 24.dp.roundToPx()
                            )
                        }
                        .size(width = 56.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onCycleZone(node.zone) }
                        .testTag("body_node_${node.zone.id}")
                        .semantics {
                            contentDescription = "${node.zone.label}, ${state.name.lowercase()}. Tap once to avoid, twice to focus, or again to clear."
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(nodeFill)
                            .border(1.2.dp, nodeBorder, RoundedCornerShape(15.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (state) {
                                ZoneSelectionState.AVOID -> "×${node.zone.shortLabel}"
                                ZoneSelectionState.FOCUS -> "●${node.zone.shortLabel}"
                                ZoneSelectionState.NEUTRAL -> node.zone.shortLabel
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = nodeText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Legend + accessible chip list for brain-fog clarity
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = avoidColor, label = "Avoid (flare)")
            LegendDot(color = primary, label = "Focus")
            LegendDot(color = ext.dotInactive, label = "Neutral")
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BodyZone.entries.filter { it != BodyZone.GENERAL && it !in hiddenZones }.forEach { zone ->
                val state = zoneStates[zone] ?: ZoneSelectionState.NEUTRAL
                val bg = when (state) {
                    ZoneSelectionState.FOCUS -> primary
                    ZoneSelectionState.AVOID -> avoidColor
                    ZoneSelectionState.NEUTRAL -> MaterialTheme.colorScheme.surface
                }
                val fg = when (state) {
                    ZoneSelectionState.FOCUS -> MaterialTheme.colorScheme.onPrimary
                    ZoneSelectionState.AVOID -> Color.White
                    ZoneSelectionState.NEUTRAL -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCycleZone(zone) }
                        .testTag("zone_chip_${zone.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        when (state) {
                            ZoneSelectionState.FOCUS -> primary
                            ZoneSelectionState.AVOID -> avoidColor
                            ZoneSelectionState.NEUTRAL -> ext.hairline
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (state) {
                                ZoneSelectionState.FOCUS -> "● ${zone.label}"
                                ZoneSelectionState.AVOID -> "× ${zone.label}"
                                ZoneSelectionState.NEUTRAL -> zone.label
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
