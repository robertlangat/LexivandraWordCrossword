package com.mobitech.lexivandrawordcrossword.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Circular letter wheel.
 *
 * - Drag across tiles in one gesture to build a word; the word is submitted on release.
 *   Sliding back onto the previous tile undoes the last letter.
 * - Tapping a tile (no drag) adds it to a tap selection; the caller shows a Submit button.
 *
 * Tiles are addressed by index into the level's letter list, so repeated letters are
 * separate tiles and each can only be used once per word.
 */
@Composable
fun LetterWheel(
    letters: List<Char>,
    order: List<Int>,
    selected: List<Int>,
    onGestureStart: (tile: Int) -> Unit,
    onGestureEnter: (tile: Int) -> Unit,
    onGestureEnd: (moved: Boolean, firstTile: Int) -> Unit,
    onAccessibilityTap: (tile: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val start by rememberUpdatedState(onGestureStart)
    val enter by rememberUpdatedState(onGestureEnter)
    val end by rememberUpdatedState(onGestureEnd)
    val selection by rememberUpdatedState(selected)
    var finger by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val sidePx = with(density) { min(maxWidth.toPx(), maxHeight.toPx()) }
        val n = order.size
        val ringRadius = sidePx * (if (n <= 3) 0.28f else 0.34f)
        val tileRadius = min(sidePx * 0.14f, (PI * ringRadius / n).toFloat() * 0.82f)
        val center = Offset(with(density) { maxWidth.toPx() } / 2f, with(density) { maxHeight.toPx() } / 2f)
        // Slot position for each tile index.
        val positions: Map<Int, Offset> = remember(order, sidePx, center) {
            order.mapIndexed { slot, tile ->
                val angle = -PI / 2 + slot * 2 * PI / n
                tile to Offset(center.x + (ringRadius * cos(angle)).toFloat(), center.y + (ringRadius * sin(angle)).toFloat())
            }.toMap()
        }
        val hitRadius = tileRadius * 1.05f

        fun hit(p: Offset): Int? = positions.entries.firstOrNull { (_, c) -> (c - p).getDistance() <= hitRadius }?.key

        // Wheel background
        Box(
            Modifier
                .size(with(density) { (ringRadius * 2 + tileRadius * 2.6f).toDp() })
                .background(Palette.Paper.copy(alpha = 0.85f), CircleShape)
                .border(2.dp, Palette.Indigo.copy(alpha = 0.15f), CircleShape),
        )

        // Connecting line
        Canvas(Modifier.fillMaxSize()) {
            val pts = selection.mapNotNull { positions[it] }
            for (i in 0 until pts.size - 1) {
                drawLine(Palette.Teal, pts[i], pts[i + 1], strokeWidth = tileRadius * 0.28f, cap = StrokeCap.Round)
            }
            val f = finger
            if (f != null && pts.isNotEmpty()) {
                drawLine(Palette.Teal.copy(alpha = 0.6f), pts.last(), f, strokeWidth = tileRadius * 0.22f, cap = StrokeCap.Round)
            }
        }

        // Tiles
        val tileDp = with(density) { (tileRadius * 2).toDp() }
        for (tile in order) {
            val p = positions[tile] ?: continue
            val isSelected = tile in selected
            val letter = letters[tile]
            Box(
                modifier = Modifier
                    .offset { IntOffset((p.x - tileRadius).roundToInt(), (p.y - tileRadius).roundToInt()) }
                    .size(tileDp)
                    .align(Alignment.TopStart)
                    .background(if (isSelected) Palette.Teal else Palette.Indigo, CircleShape)
                    .clearAndSetSemantics {
                        contentDescription = "Letter $letter"
                        role = Role.Button
                        this.selected = isSelected
                        onClick(label = "Select $letter") { onAccessibilityTap(tile); true }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter.toString(),
                    color = Palette.Parchment,
                    fontWeight = FontWeight.Bold,
                    fontSize = with(density) { (tileRadius * 0.95f).toSp() },
                )
            }
        }

        // Gesture layer on top of everything.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(positions, hitRadius) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val first = hit(down.position) ?: return@awaitEachGesture
                        down.consume()
                        start(first)
                        finger = down.position
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if ((change.position - down.position).getDistance() > slop) moved = true
                            finger = change.position
                            hit(change.position)?.let { enter(it) }
                            change.consume()
                        }
                        finger = null
                        end(moved, first)
                    }
                },
        )
    }
}
