package com.mobitech.lexivandrawordcrossword.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.mobitech.lexivandrawordcrossword.core.Board
import com.mobitech.lexivandrawordcrossword.core.Cell
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

/**
 * The crossword grid. Cells are sized to fit the available space (capped so
 * small grids do not look bloated) and letters scale with the cells.
 */
@Composable
fun CrosswordGrid(
    board: Board,
    highlight: Set<Cell>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val level = board.level
    val visible = board.visibleCells
    val solvedCount = level.words.count { board.isSolved(it) }
    BoxWithConstraints(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "Crossword grid, $solvedCount of ${level.words.size} words solved. " +
                level.words.filter { board.isSolved(it) }.joinToString(", ") { it.word }
        },
        contentAlignment = Alignment.Center,
    ) {
        val gap = 3.dp
        val byWidth = (maxWidth - gap * (level.cols - 1)) / level.cols
        val byHeight = (maxHeight - gap * (level.rows - 1)) / level.rows
        val cell: Dp = min(min(byWidth, byHeight), 52.dp)
        Column {
            for (r in 0 until level.rows) {
                Row {
                    for (c in 0 until level.cols) {
                        val pos = Cell(r, c)
                        val letter = level.solution[pos]
                        if (letter == null) {
                            Spacer(Modifier.size(cell))
                        } else {
                            GridCell(
                                letter = letter,
                                shown = pos in visible,
                                hinted = pos in board.progress.revealed && !board.level.words.any { it.word in board.progress.found && pos in it.cells },
                                fresh = pos in highlight,
                                size = cell,
                                reduceMotion = reduceMotion,
                            )
                        }
                        if (c < level.cols - 1) Spacer(Modifier.size(gap))
                    }
                }
                if (r < level.rows - 1) Spacer(Modifier.size(gap))
            }
        }
    }
}

@Composable
private fun GridCell(letter: Char, shown: Boolean, hinted: Boolean, fresh: Boolean, size: Dp, reduceMotion: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (fresh && !reduceMotion) 1.08f else 1f,
        animationSpec = tween(durationMillis = 260),
        label = "cellScale",
    )
    val bg = when {
        fresh -> Palette.TealLight
        shown -> Palette.Paper
        else -> Palette.ParchmentDark
    }
    val shape = RoundedCornerShape(size * 0.18f)
    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .background(bg, shape)
            .border(1.dp, if (shown) Palette.Indigo.copy(alpha = 0.35f) else Palette.InkSoft.copy(alpha = 0.2f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (shown) {
            Text(
                text = letter.toString(),
                color = if (hinted) Palette.Teal else Palette.Indigo,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.55f).sp,
            )
        }
    }
}
