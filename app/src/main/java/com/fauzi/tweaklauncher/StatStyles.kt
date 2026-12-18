package com.fauzi.tweaklauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Riwayat singkat tiap ukuran (0..1) untuk gaya grafik garis; hidup selama aplikasi berjalan. */
private object StatHist {
    const val MAX = 40
    val data = List(4) { mutableStateListOf<Float>() }
    fun add(v: List<Float>) {
        v.forEachIndexed { i, x ->
            val l = data[i]
            l.add(x.coerceIn(0f, 1f))
            while (l.size > MAX) l.removeAt(0)
        }
    }
}

private fun DrawScope.drawLineSeries(vals: List<Float>, color: Color, sw: Float) {
    if (vals.size < 2) return
    val p = Path()
    val dx = size.width / (StatHist.MAX - 1)
    val x0 = size.width - dx * (vals.size - 1)
    vals.forEachIndexed { i, v ->
        val x = x0 + dx * i
        val y = size.height - v * size.height
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round))
}

private class StatItem(val label: String, val value: String, val pct: Float, val color: Color)

val STAT_STYLES = listOf(
    "bar" to "Batang",
    "ring" to "Cincin",
    "seg" to "Segmen LED",
    "big" to "Angka besar",
    "line" to "Ringkas",
    "graph" to "Grafik garis",
    "gauge" to "Speedometer"
)

/** Isi kartu Status HP dalam beberapa gaya tampilan. */
@Composable
fun StatsBody(st: Stats, style: String) {
    val items = listOf(
        StatItem("RAM", st.ramText, st.ramPct, Pal.accent),
        StatItem("Baterai", "${st.battery}%", st.battery / 100f, Green),
        StatItem("Suhu", st.tempText, st.tempPct, Orange),
        StatItem("Sinyal", st.sigText, st.sigPct, Blue)
    )
    val track = Pal.line
    when (style) {
        "ring" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEach { it ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(68.dp)) {
                            val w = 7.dp.toPx()
                            val d = Size(size.width - w, size.height - w)
                            val tl = Offset(w / 2, w / 2)
                            drawArc(track, 0f, 360f, false, tl, d, style = Stroke(w))
                            drawArc(it.color, -90f, 360f * it.pct.coerceIn(0.02f, 1f), false, tl, d, style = Stroke(w, cap = StrokeCap.Round))
                        }
                        Text(it.value, color = Pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(it.label, color = Pal.sub, fontSize = 11.sp)
                }
            }
        }
        "seg" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { it ->
                        val on = (it.pct.coerceIn(0f, 1f) * 10).roundToInt()
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(it.label, color = Pal.sub, fontSize = 12.sp)
                                Text(it.value, color = Pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(10) { i ->
                                    Box(
                                        Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(2.dp))
                                            .background(if (i < on) it.color else track)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        "big" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { it ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Pal.inset).padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(it.value, color = it.color, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text(it.label, color = Pal.sub, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        "gauge" -> {
            val txt = Pal.text
            val cy = Pal.cyber
            val ya = Pal.accent
            val yb = Pal.accent2
            val yel = Color(0xFFFCEE0A)
            val zones = if (cy) listOf(yb, androidx.compose.ui.graphics.lerp(yb, yel, 0.5f), yel, androidx.compose.ui.graphics.lerp(yel, ya, 0.5f), ya)
            else listOf(Color(0xFFFF3B30), Color(0xFFFF9F0A), Color(0xFFFFD60A), Color(0xFFA3E635), Color(0xFF34C759))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEachIndexed { i, it ->
                    val goodHigh = i == 1 || i == 3
                    val zc = if (goodHigh) zones else zones.reversed()
                    val p by animateFloatAsState(it.pct.coerceIn(0f, 1f), tween(700), label = "g$i")
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth().height(58.dp)) {
                            val stroke = size.width * 0.15f
                            val r = size.width / 2f - stroke / 2f
                            val c = Offset(size.width / 2f, size.height - stroke * 0.6f)
                            val seg = 180f / zc.size
                            val gap = 3f
                            zc.forEachIndexed { k, col ->
                                drawArc(if (cy && (k + 1f) / zc.size > p + 0.2f) col.copy(alpha = 0.3f) else col, 180f + k * seg + gap / 2, seg - gap, false,
                                    Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(stroke))
                            }
                            val a = Math.toRadians((180f + 180f * p).toDouble())
                            val dx = kotlin.math.cos(a).toFloat()
                            val dy = kotlin.math.sin(a).toFloat()
                            val tip = Offset(c.x + dx * (r + stroke * 0.25f), c.y + dy * (r + stroke * 0.25f))
                            drawLine(txt, c, tip, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(txt, stroke * 0.38f, c)
                            drawCircle(track, stroke * 0.16f, c)
                        }
                        Text(it.value, color = Pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(it.label, color = Pal.sub, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
        "graph" -> {
            LaunchedEffect(st) {
                StatHist.add(items.map { it.pct })
                if (StatHist.data[0].size == 1) StatHist.add(items.map { it.pct })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEachIndexed { i, it ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(it.color))
                            Text(it.label, color = Pal.sub, fontSize = 11.sp, maxLines = 1)
                        }
                        Text(it.value, color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        val vals = StatHist.data[i].toList()
                        val col = it.color
                        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                            if (vals.size < 2) return@Canvas
                            val mn = vals.min()
                            val mx = vals.max()
                            val rng = maxOf(mx - mn, 0.04f)
                            val mid = (mx + mn) / 2f
                            val lo = mid - rng / 2f
                            val pad = size.height * 0.1f
                            val h = size.height - pad * 2
                            val dx = size.width / (StatHist.MAX - 1)
                            val x0 = size.width - dx * (vals.size - 1)
                            val line = Path()
                            vals.forEachIndexed { k, v ->
                                val x = x0 + dx * k
                                val y = pad + h * (1f - (v - lo) / rng)
                                if (k == 0) line.moveTo(x, y) else line.lineTo(x, y)
                            }
                            val area = Path().apply {
                                addPath(line)
                                lineTo(size.width, size.height)
                                lineTo(x0, size.height)
                                close()
                            }
                            drawPath(area, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(col.copy(alpha = 0.45f), col.copy(alpha = 0f)), startY = 0f, endY = size.height))
                            drawPath(line, col, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
        "line" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            items.forEach { it ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(it.color))
                        Text(it.label, color = Pal.sub, fontSize = 11.sp)
                    }
                    Text(it.value, color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        else -> {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatBar("RAM", st.ramText, st.ramPct, Pal.accent, Modifier.weight(1f))
                StatBar("Baterai", "${st.battery}%", st.battery / 100f, Green, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatBar("Suhu", st.tempText, st.tempPct, Orange, Modifier.weight(1f))
                StatBar("Sinyal", st.sigText, st.sigPct, Blue, Modifier.weight(1f))
            }
        }
    }
}
