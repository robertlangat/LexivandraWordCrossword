package com.mobitech.lexivandrawordcrossword.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.mobitech.lexivandrawordcrossword.core.Theme

fun Long.toColor(): Color = Color(this.toInt())

/**
 * Original, code-drawn scenery for each destination (no external image assets).
 * Shapes are simple and stylised to match the travel-journal look.
 */
@Composable
fun DestinationArt(destinationId: String, theme: Theme, modifier: Modifier = Modifier, description: String = "") {
    val sky = theme.sky.toColor()
    val ground = theme.ground.toColor()
    val accent = theme.accent.toColor()
    val ink = theme.ink.toColor()
    Canvas(modifier = modifier.semantics { if (description.isNotEmpty()) contentDescription = description }) {
        drawRect(Brush.verticalGradient(listOf(lighten(sky, 0.35f), sky)))
        when (destinationId) {
            "kenya" -> drawKenya(ground, accent, ink)
            "petra" -> drawPetra(ground, ink)
            "kyoto" -> drawKyoto(ground, accent, ink)
            "cappadocia" -> drawCappadocia(ground, accent, ink)
            "andes" -> drawAndes(ground, accent, ink)
            "reef" -> drawReef(ground, accent)
            else -> drawRect(ground, topLeft = Offset(0f, size.height * 0.7f), size = Size(size.width, size.height * 0.3f))
        }
    }
}

private fun lighten(c: Color, amount: Float) = Color(
    red = c.red + (1f - c.red) * amount,
    green = c.green + (1f - c.green) * amount,
    blue = c.blue + (1f - c.blue) * amount,
    alpha = 1f,
)

private fun darken(c: Color, amount: Float) = Color(c.red * (1 - amount), c.green * (1 - amount), c.blue * (1 - amount), 1f)

private fun DrawScope.hills(color: Color, baseY: Float, amp: Float, phase: Float = 0f) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(0f, h)
        lineTo(0f, baseY)
        cubicTo(w * (0.25f + phase), baseY - amp, w * (0.45f + phase), baseY + amp * 0.6f, w * 0.65f, baseY - amp * 0.2f)
        cubicTo(w * 0.8f, baseY - amp * 0.7f, w * 0.92f, baseY + amp * 0.2f, w, baseY - amp * 0.3f)
        lineTo(w, h)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawKenya(ground: Color, accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    drawCircle(Color(0xFFFFE2A8), radius = h * 0.16f, center = Offset(w * 0.72f, h * 0.38f))
    // Distant mountain with a snow cap
    val m = Path().apply {
        moveTo(w * 0.05f, h * 0.68f); lineTo(w * 0.28f, h * 0.30f); lineTo(w * 0.52f, h * 0.68f); close()
    }
    drawPath(m, lighten(ground, 0.35f))
    val cap = Path().apply {
        moveTo(w * 0.235f, h * 0.375f); lineTo(w * 0.28f, h * 0.30f); lineTo(w * 0.325f, h * 0.375f)
        lineTo(w * 0.29f, h * 0.36f); lineTo(w * 0.27f, h * 0.38f); close()
    }
    drawPath(cap, Color(0xFFFFF8EC))
    hills(ground, h * 0.72f, h * 0.06f)
    // Acacia tree
    val tx = w * 0.82f
    drawLine(ink, Offset(tx, h * 0.86f), Offset(tx - w * 0.01f, h * 0.6f), strokeWidth = h * 0.025f)
    drawLine(ink, Offset(tx - w * 0.01f, h * 0.66f), Offset(tx - w * 0.06f, h * 0.58f), strokeWidth = h * 0.015f)
    drawLine(ink, Offset(tx - w * 0.005f, h * 0.65f), Offset(tx + w * 0.05f, h * 0.57f), strokeWidth = h * 0.015f)
    drawOval(darken(accent, 0.25f), topLeft = Offset(tx - w * 0.13f, h * 0.49f), size = Size(w * 0.25f, h * 0.1f))
    // Giraffe silhouette, simplified
    val gx = w * 0.42f
    val gy = h * 0.8f
    drawLine(ink, Offset(gx, gy), Offset(gx + w * 0.035f, gy - h * 0.2f), strokeWidth = h * 0.02f)
    drawOval(ink, topLeft = Offset(gx - w * 0.04f, gy - h * 0.035f), size = Size(w * 0.07f, h * 0.06f))
    drawOval(ink, topLeft = Offset(gx + w * 0.025f, gy - h * 0.225f), size = Size(w * 0.03f, h * 0.03f))
    for (dx in listOf(-0.03f, -0.005f, 0.015f, 0.025f)) {
        drawLine(ink, Offset(gx + w * dx, gy), Offset(gx + w * dx, gy + h * 0.08f), strokeWidth = h * 0.012f)
    }
}

private fun DrawScope.drawPetra(ground: Color, ink: Color) {
    val w = size.width
    val h = size.height
    // Canyon walls
    val left = Path().apply {
        moveTo(0f, 0f); lineTo(w * 0.22f, 0f); cubicTo(w * 0.18f, h * 0.3f, w * 0.26f, h * 0.6f, w * 0.2f, h)
        lineTo(0f, h); close()
    }
    val right = Path().apply {
        moveTo(w, 0f); lineTo(w * 0.78f, 0f); cubicTo(w * 0.83f, h * 0.35f, w * 0.75f, h * 0.65f, w * 0.8f, h)
        lineTo(w, h); close()
    }
    drawPath(left, darken(ground, 0.15f))
    drawPath(right, darken(ground, 0.15f))
    // Treasury-like carved facade (original simplification)
    val fx = w * 0.32f
    val fw = w * 0.36f
    drawRect(ground, topLeft = Offset(fx, h * 0.18f), size = Size(fw, h * 0.72f))
    val pediment = Path().apply {
        moveTo(fx - w * 0.02f, h * 0.5f); lineTo(fx + fw / 2, h * 0.4f); lineTo(fx + fw + w * 0.02f, h * 0.5f); close()
    }
    drawPath(pediment, lighten(ground, 0.15f))
    drawRect(lighten(ground, 0.2f), topLeft = Offset(fx + fw * 0.4f, h * 0.2f), size = Size(fw * 0.2f, h * 0.18f))
    for (i in 0..5) {
        val cx = fx + fw * (0.08f + i * 0.168f)
        drawRect(lighten(ground, 0.25f), topLeft = Offset(cx, h * 0.52f), size = Size(fw * 0.05f, h * 0.38f))
    }
    drawRect(darken(ink, 0.1f), topLeft = Offset(fx + fw * 0.42f, h * 0.68f), size = Size(fw * 0.16f, h * 0.22f))
    drawRect(darken(ground, 0.3f), topLeft = Offset(0f, h * 0.9f), size = Size(w, h * 0.1f))
}

private fun DrawScope.drawKyoto(ground: Color, accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    hills(lighten(accent, 0.5f), h * 0.62f, h * 0.08f, 0.05f)
    // Pagoda
    val px = w * 0.24f
    for (i in 0 until 4) {
        val y = h * (0.78f - i * 0.12f)
        val half = w * (0.11f - i * 0.018f)
        val roof = Path().apply {
            moveTo(px - half - w * 0.03f, y); lineTo(px - half * 0.6f, y - h * 0.05f)
            lineTo(px + half * 0.6f, y - h * 0.05f); lineTo(px + half + w * 0.03f, y); close()
        }
        drawPath(roof, ink)
        drawRect(darken(ground, 0.1f), topLeft = Offset(px - half * 0.55f, y), size = Size(half * 1.1f, h * 0.07f))
    }
    drawLine(ink, Offset(px, h * 0.36f), Offset(px, h * 0.26f), strokeWidth = h * 0.012f)
    // Torii gates receding
    for (i in 0 until 3) {
        val s = 1f - i * 0.25f
        val cx = w * (0.62f + i * 0.1f)
        val top = h * (0.42f + i * 0.08f)
        val gw = w * 0.22f * s
        val gh = h * 0.45f * s
        val c = if (i == 0) ground else lighten(ground, 0.25f * i)
        drawRect(c, topLeft = Offset(cx - gw / 2 - gw * 0.08f, top), size = Size(gw * 1.16f, gh * 0.08f))
        drawRect(c, topLeft = Offset(cx - gw / 2, top + gh * 0.16f), size = Size(gw, gh * 0.05f))
        drawRect(c, topLeft = Offset(cx - gw * 0.38f, top), size = Size(gw * 0.08f, gh))
        drawRect(c, topLeft = Offset(cx + gw * 0.3f, top), size = Size(gw * 0.08f, gh))
    }
    drawRect(lighten(ink, 0.6f), topLeft = Offset(0f, h * 0.9f), size = Size(w, h * 0.1f))
    // Falling maple/cherry petals
    val petal = Color(0xFFE9A0A6)
    listOf(0.1f to 0.2f, 0.45f to 0.15f, 0.88f to 0.25f, 0.5f to 0.35f, 0.35f to 0.1f).forEach { (x, y) ->
        drawOval(petal, topLeft = Offset(w * x, h * y), size = Size(h * 0.035f, h * 0.022f))
    }
}

private fun DrawScope.drawCappadocia(ground: Color, accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    // Hot-air balloons
    val balloons = listOf(Triple(0.2f, 0.22f, Color(0xFFE07A5F)), Triple(0.55f, 0.12f, accent), Triple(0.8f, 0.3f, Color(0xFF5A55A0)))
    balloons.forEachIndexed { i, (x, y, c) ->
        val r = h * (0.1f - i * 0.015f)
        val cx = w * x
        val cy = h * y + r
        drawCircle(c, radius = r, center = Offset(cx, cy))
        drawLine(lighten(c, 0.4f), Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = r * 0.12f)
        drawLine(ink, Offset(cx - r * 0.4f, cy + r * 0.8f), Offset(cx - r * 0.2f, cy + r * 1.4f), strokeWidth = 2f)
        drawLine(ink, Offset(cx + r * 0.4f, cy + r * 0.8f), Offset(cx + r * 0.2f, cy + r * 1.4f), strokeWidth = 2f)
        drawRect(darken(ground, 0.4f), topLeft = Offset(cx - r * 0.22f, cy + r * 1.4f), size = Size(r * 0.44f, r * 0.3f))
    }
    hills(lighten(ground, 0.2f), h * 0.74f, h * 0.05f)
    // Fairy chimneys: tall cones with darker caps
    listOf(0.1f to 0.32f, 0.3f to 0.42f, 0.62f to 0.36f, 0.86f to 0.46f).forEach { (x, hh) ->
        val cx = w * x
        val base = h * 0.95f
        val top = base - h * hh
        val bw = w * 0.07f
        val cone = Path().apply {
            moveTo(cx - bw, base); cubicTo(cx - bw * 0.6f, base - h * hh * 0.5f, cx - bw * 0.3f, top + h * 0.05f, cx - bw * 0.25f, top + h * 0.04f)
            lineTo(cx + bw * 0.25f, top + h * 0.04f)
            cubicTo(cx + bw * 0.3f, top + h * 0.05f, cx + bw * 0.6f, base - h * hh * 0.5f, cx + bw, base); close()
        }
        drawPath(cone, ground)
        drawOval(darken(ground, 0.35f), topLeft = Offset(cx - bw * 0.45f, top), size = Size(bw * 0.9f, h * 0.06f))
        drawCircle(darken(ground, 0.45f), radius = h * 0.012f, center = Offset(cx, top + h * hh * 0.45f))
    }
}

private fun DrawScope.drawAndes(ground: Color, accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    val peaks = listOf(
        Triple(0.0f, 0.38f, 0.28f), Triple(0.3f, 0.22f, 0.25f), Triple(0.62f, 0.3f, 0.3f),
    )
    peaks.forEach { (x, top, half) ->
        val cx = w * (x + half)
        val p = Path().apply { moveTo(cx - w * half, h * 0.8f); lineTo(cx, h * top); lineTo(cx + w * half, h * 0.8f); close() }
        drawPath(p, lighten(ink, 0.35f))
        val snow = Path().apply {
            moveTo(cx - w * half * 0.28f, h * (top + 0.12f)); lineTo(cx, h * top); lineTo(cx + w * half * 0.28f, h * (top + 0.12f))
            lineTo(cx + w * 0.02f, h * (top + 0.09f)); lineTo(cx - w * 0.01f, h * (top + 0.13f)); close()
        }
        drawPath(snow, Color(0xFFF7F9FB))
    }
    // Terraced green slopes
    for (i in 0 until 4) {
        hills(darken(ground, i * 0.08f), h * (0.7f + i * 0.07f), h * 0.03f, i * 0.03f)
    }
    // Condor
    val cx = w * 0.72f
    val cy = h * 0.2f
    val wing = Stroke(width = h * 0.018f)
    val bird = Path().apply {
        moveTo(cx - w * 0.09f, cy + h * 0.02f); cubicTo(cx - w * 0.05f, cy - h * 0.03f, cx - w * 0.02f, cy, cx, cy + h * 0.015f)
        cubicTo(cx + w * 0.02f, cy, cx + w * 0.05f, cy - h * 0.03f, cx + w * 0.09f, cy + h * 0.02f)
    }
    drawPath(bird, ink, style = wing)
    drawCircle(accent, radius = h * 0.02f, center = Offset(w * 0.12f, h * 0.15f))
}

private fun DrawScope.drawReef(ground: Color, accent: Color) {
    val w = size.width
    val h = size.height
    // Water surface bands
    drawRect(Brush.verticalGradient(listOf(lighten(ground, 0.4f), ground)), topLeft = Offset(0f, h * 0.3f), size = Size(w, h * 0.7f))
    for (i in 0 until 3) {
        val y = h * (0.3f + i * 0.05f)
        val p = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x < w) {
                cubicTo(x + w * 0.04f, y - h * 0.02f, x + w * 0.08f, y + h * 0.02f, x + w * 0.12f, y)
                x += w * 0.12f
            }
        }
        drawPath(p, lighten(ground, 0.6f), style = Stroke(width = 2f))
    }
    // Coral fans and branches
    val coralColors = listOf(accent, Color(0xFFF2C14E), Color(0xFFB980C9), lighten(accent, 0.3f))
    listOf(0.1f, 0.3f, 0.55f, 0.8f).forEachIndexed { i, x ->
        val c = coralColors[i % coralColors.size]
        val bx = w * x
        val by = h
        for (k in -2..2) {
            drawLine(c, Offset(bx, by), Offset(bx + k * w * 0.03f, by - h * (0.22f + (k % 2) * 0.05f)), strokeWidth = h * 0.025f)
        }
        drawCircle(c, radius = h * 0.04f, center = Offset(bx, by - h * 0.05f))
    }
    // Turtle
    val tx = w * 0.62f
    val ty = h * 0.55f
    val shell = Color(0xFF4E7D57)
    drawOval(shell, topLeft = Offset(tx - w * 0.07f, ty - h * 0.05f), size = Size(w * 0.14f, h * 0.1f))
    drawCircle(lighten(shell, 0.2f), radius = h * 0.025f, center = Offset(tx + w * 0.085f, ty))
    drawOval(lighten(shell, 0.2f), topLeft = Offset(tx - w * 0.05f, ty - h * 0.1f), size = Size(w * 0.05f, h * 0.06f))
    drawOval(lighten(shell, 0.2f), topLeft = Offset(tx - w * 0.05f, ty + h * 0.04f), size = Size(w * 0.05f, h * 0.06f))
    // Little fish
    listOf(0.2f to 0.5f, 0.27f to 0.58f, 0.85f to 0.45f).forEach { (x, y) ->
        val fx = w * x
        val fy = h * y
        drawOval(Color(0xFFF2C14E), topLeft = Offset(fx, fy), size = Size(w * 0.04f, h * 0.035f))
        val tail = Path().apply { moveTo(fx, fy + h * 0.017f); lineTo(fx - w * 0.015f, fy); lineTo(fx - w * 0.015f, fy + h * 0.035f); close() }
        drawPath(tail, Color(0xFFF2C14E))
    }
}

/** Full-bleed art used as a header background. */
@Composable
fun DestinationBanner(destinationId: String, theme: Theme, modifier: Modifier = Modifier) {
    DestinationArt(destinationId, theme, modifier.fillMaxSize())
}
