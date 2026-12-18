package com.fauzi.tweaklauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Segi enam untuk lencana tema Cyberpunk. */
val HexShape = GenericShape { s, _ ->
    moveTo(s.width * 0.25f, 0f)
    lineTo(s.width * 0.75f, 0f)
    lineTo(s.width, s.height / 2f)
    lineTo(s.width * 0.75f, s.height)
    lineTo(s.width * 0.25f, s.height)
    lineTo(0f, s.height / 2f)
    close()
}

fun cyberTitle(t: String): String = "// " + t.uppercase().replace(' ', '_')

/** Pendar neon di sekeliling bentuk bersudut miring (sudut kanan atas dan kiri bawah dipotong). */
fun Modifier.neonGlow(c1: Color, c2: Color, cut: Dp = 16.dp): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val k = cut.toPx()
    val p = Path().apply {
        moveTo(0f, 0f); lineTo(w - k, 0f); lineTo(w, k); lineTo(w, h); lineTo(k, h); lineTo(0f, h - k); close()
    }
    val b = Brush.linearGradient(listOf(c1, c2), Offset(0f, 0f), Offset(w, h))
    drawPath(p, b, alpha = 0.07f, style = Stroke(16.dp.toPx()))
    drawPath(p, b, alpha = 0.12f, style = Stroke(10.dp.toPx()))
    drawPath(p, b, alpha = 0.22f, style = Stroke(5.dp.toPx()))
}

/** Latar Cyberpunk: grid tipis, pendar warna di pojok, dan garis scanline. */
@Composable
fun CyberBackdrop() {
    val a = Pal.accent
    val a2 = Pal.accent2
    Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val g = 22.dp.toPx()
        var x = 0f
        while (x < w) { drawLine(a.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h), 1f); x += g }
        var y = 0f
        while (y < h) { drawLine(a.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), 1f); y += g }
        drawRect(Brush.radialGradient(listOf(a2.copy(alpha = 0.26f), Color.Transparent), Offset(w * 0.9f, 0f), w * 0.75f))
        drawRect(Brush.radialGradient(listOf(a.copy(alpha = 0.15f), Color.Transparent), Offset(0f, h * 0.6f), w * 0.7f))
        val s = 3.dp.toPx()
        var yy = 0f
        while (yy < h) { drawLine(Color.Black.copy(alpha = 0.16f), Offset(0f, yy), Offset(w, yy), 1f); yy += s }
    }
}
