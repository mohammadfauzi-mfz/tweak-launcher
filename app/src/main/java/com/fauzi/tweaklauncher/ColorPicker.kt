package com.fauzi.tweaklauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pemilih warna: kotak kejenuhan/kecerahan + bilah hue. Warna diterapkan saat jari dilepas. */
@Composable
fun ColorPickerPanel(initial: String, onApply: (String) -> Unit) {
    val start = remember {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(runCatching { android.graphics.Color.parseColor(initial) }.getOrDefault(0xFFC6F432.toInt()), it)
        }
    }
    val h = remember { mutableStateOf(start[0]) }
    val s = remember { mutableStateOf(start[1]) }
    val v = remember { mutableStateOf(start[2]) }
    fun hex(): String = String.format("#%06X", 0xFFFFFF and android.graphics.Color.HSVToColor(floatArrayOf(h.value, s.value, v.value)))
    fun cur(): Color = Color(android.graphics.Color.HSVToColor(floatArrayOf(h.value, s.value, v.value)))
    val hueColors = remember { List(7) { Color.hsv(it * 60f, 1f, 1f) } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Kotak kejenuhan (kiri-kanan) dan kecerahan (atas-bawah)
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        s.value = (p.x / size.width).coerceIn(0f, 1f)
                        v.value = 1f - (p.y / size.height).coerceIn(0f, 1f)
                        onApply(hex())
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { p ->
                            s.value = (p.x / size.width).coerceIn(0f, 1f)
                            v.value = 1f - (p.y / size.height).coerceIn(0f, 1f)
                        },
                        onDrag = { c, _ ->
                            s.value = (c.position.x / size.width).coerceIn(0f, 1f)
                            v.value = 1f - (c.position.y / size.height).coerceIn(0f, 1f)
                        },
                        onDragEnd = { onApply(hex()) }
                    )
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(h.value, 1f, 1f))))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val c = Offset(s.value * size.width, (1f - v.value) * size.height)
                drawCircle(Color.Black, 11.dp.toPx(), c, style = Stroke(3.dp.toPx()))
                drawCircle(Color.White, 9.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            }
        }
        // Bilah hue
        Box(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        h.value = (p.x / size.width).coerceIn(0f, 1f) * 360f
                        onApply(hex())
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { p -> h.value = (p.x / size.width).coerceIn(0f, 1f) * 360f },
                        onDrag = { c, _ -> h.value = (c.position.x / size.width).coerceIn(0f, 1f) * 360f },
                        onDragEnd = { onApply(hex()) }
                    )
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.horizontalGradient(hueColors))
                val x = h.value / 360f * size.width
                drawRect(Color.White, Offset(x - 3.dp.toPx(), 0f), Size(6.dp.toPx(), size.height), style = Stroke(2.dp.toPx()))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(cur()).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
            Text(hex(), color = Pal.text, fontSize = 15.sp)
        }
    }
}
