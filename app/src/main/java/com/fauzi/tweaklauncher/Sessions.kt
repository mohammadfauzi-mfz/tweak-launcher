package com.fauzi.tweaklauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Jam sesi trading di zona waktu kota masing-masing (menyesuaikan jam musim panas otomatis). */
private class Sess(val name: String, val zone: String, val open: Int, val close: Int, val color: Color)

private val SESSIONS = listOf(
    Sess("Sydney", "Australia/Sydney", 8, 17, Color(0xFFFFC000)),
    Sess("Tokyo", "Asia/Tokyo", 9, 18, Color(0xFF45B1E1)),
    Sess("London", "Europe/London", 8, 17, Color(0xFF92D050)),
    Sess("New York", "America/New_York", 8, 17, Color(0xFFD96CC8))
)

private val WITA: ZoneId = ZoneId.of("Asia/Makassar")
private const val DAY_MS = 86_400_000L

/** Segmen sesi pada hari ini (WITA) sebagai pecahan 0..1 dari 24 jam; sesi lewat tengah malam terbelah dua. */
private fun segments(s: Sess, now: Long): List<Pair<Float, Float>> {
    val day = Instant.ofEpochMilli(now).atZone(WITA).toLocalDate()
    val d0 = day.atStartOfDay(WITA).toInstant().toEpochMilli()
    val d1 = d0 + DAY_MS
    val cz = ZoneId.of(s.zone)
    val out = ArrayList<Pair<Float, Float>>()
    for (off in -1L..1L) {
        val base = day.plusDays(off)
        val a = base.atTime(s.open, 0).atZone(cz).toInstant().toEpochMilli()
        val b = base.atTime(s.close, 0).atZone(cz).toInstant().toEpochMilli()
        val from = maxOf(a, d0)
        val to = minOf(b, d1)
        if (to > from) out.add(((from - d0).toFloat() / DAY_MS) to ((to - d0).toFloat() / DAY_MS))
    }
    return out
}

/** Jam yang biasanya paling bergejolak: London buka (1 jam), New York buka (1 jam), dan London tumpang tindih New York. */
private fun hotSegments(now: Long): List<Pair<Float, Float>> {
    val day = Instant.ofEpochMilli(now).atZone(WITA).toLocalDate()
    val d0 = day.atStartOfDay(WITA).toInstant().toEpochMilli()
    val d1 = d0 + DAY_MS
    val ldn = SESSIONS.first { it.name == "London" }
    val ny = SESSIONS.first { it.name == "New York" }
    val out = ArrayList<Pair<Float, Float>>()
    fun add(a: Long, b: Long) {
        val from = maxOf(a, d0)
        val to = minOf(b, d1)
        if (to > from) out.add(((from - d0).toFloat() / DAY_MS) to ((to - d0).toFloat() / DAY_MS))
    }
    for (off in -1L..1L) {
        val base = day.plusDays(off)
        val la = base.atTime(ldn.open, 0).atZone(ZoneId.of(ldn.zone)).toInstant().toEpochMilli()
        val lb = base.atTime(ldn.close, 0).atZone(ZoneId.of(ldn.zone)).toInstant().toEpochMilli()
        val na = base.atTime(ny.open, 0).atZone(ZoneId.of(ny.zone)).toInstant().toEpochMilli()
        val nb = base.atTime(ny.close, 0).atZone(ZoneId.of(ny.zone)).toInstant().toEpochMilli()
        add(la, la + 3_600_000L)
        add(na, na + 3_600_000L)
        add(maxOf(la, na), minOf(lb, nb))
    }
    return out
}

/** Semua kejadian buka (true) dan tutup (false) sesi di sekitar sekarang, dalam waktu epoch. */
private fun sessionEvents(now: Long, backDays: Long, fwdDays: Long): List<Triple<String, Boolean, Long>> {
    val day = Instant.ofEpochMilli(now).atZone(WITA).toLocalDate()
    val out = ArrayList<Triple<String, Boolean, Long>>()
    for (s in SESSIONS) {
        val cz = ZoneId.of(s.zone)
        for (off in -backDays..fwdDays) {
            val base = day.plusDays(off)
            out.add(Triple(s.name, true, base.atTime(s.open, 0).atZone(cz).toInstant().toEpochMilli()))
            out.add(Triple(s.name, false, base.atTime(s.close, 0).atZone(cz).toInstant().toEpochMilli()))
        }
    }
    return out
}

/** Waktu buka sesi London dan New York yang akan datang (untuk pengingat). */
fun sessionOpens(now: Long, days: Int): List<Pair<String, Long>> =
    sessionEvents(now, 0, days.toLong())
        .filter { it.second && it.third > now && (it.first == "London" || it.first == "New York") }
        .map { it.first to it.third }.sortedBy { it.second }

private fun leftText(ms: Long): String {
    val m = (ms / 60_000L).coerceAtLeast(0)
    return if (m < 60) "$m mnt" else if (m % 60 == 0L) "${m / 60} j" else "${m / 60} j ${m % 60} mnt"
}

private fun isOpen(s: Sess, now: Long): Boolean {
    val cz = ZoneId.of(s.zone)
    val local = Instant.ofEpochMilli(now).atZone(cz)
    val h = local.hour + local.minute / 60f
    return h >= s.open && h < s.close
}

@Composable
fun SessionCard() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val nextEv = sessionEvents(now, 0, 2).filter { it.third > now }.sortedBy { it.third }.take(2)
    val active = SESSIONS.filter { isOpen(it, now) }.joinToString(", ") { it.name }.ifEmpty { "sepi" }
    FoldCard("mkt_sess", "Sesi trading XAUUSD (WITA)", "Aktif: $active", defaultOpen = true) {
        val labelW = 62.dp
        val tickH = listOf(0, 4, 8, 12, 16, 20, 24)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val totalW = maxWidth
            val chartW = totalW - labelW
            val nowFrac = ((now - Instant.ofEpochMilli(now).atZone(WITA).toLocalDate().atStartOfDay(WITA).toInstant().toEpochMilli()).toFloat() / DAY_MS).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(14.dp)) {
                    tickH.forEach { h ->
                        val x = labelW + chartW * (h / 24f)
                        Box(Modifier.offset(x = x - 15.dp).width(30.dp), contentAlignment = Alignment.Center) {
                            Text(String.format(Locale.US, "%02d", h), color = Pal.sub, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
                Box {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SESSIONS.forEach { s ->
                            val open = isOpen(s, now)
                            Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, color = if (open) Pal.text else Pal.sub, fontSize = 11.sp, fontWeight = if (open) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.width(labelW), maxLines = 1)
                                Box(Modifier.width(chartW).height(20.dp).clip(RoundedCornerShape(3.dp)).background(Pal.inset)) {
                                    segments(s, now).forEach { (a, b) ->
                                        Box(
                                            Modifier
                                                .offset(x = chartW * a)
                                                .width(chartW * (b - a))
                                                .height(20.dp)
                                                .alpha(if (open) 1f else 0.55f)
                                                .background(s.color)
                                        )
                                    }
                                    tickH.drop(1).dropLast(1).forEach { h ->
                                        Box(Modifier.offset(x = chartW * (h / 24f)).width(1.dp).height(20.dp).background(Pal.line.copy(alpha = 0.5f)))
                                    }
                                }
                            }
                        }
                    }
                    val hot = hotSegments(now)
                    val hatch = Pal.text
                    Canvas(Modifier.offset(x = labelW).width(chartW).height(98.dp)) {
                        hot.forEach { (fa, fb) ->
                            val l = size.width * fa
                            val r = size.width * fb
                            val h = size.height
                            clipRect(l, 0f, r, h) {
                                var x = l - h
                                while (x < r) {
                                    drawLine(hatch.copy(alpha = 0.6f), Offset(x, h), Offset(x + h, 0f), 1.6f)
                                    x += 6.dp.toPx()
                                }
                            }
                        }
                    }
                    Box(
                        Modifier
                            .offset(x = labelW + chartW * nowFrac - 1.dp)
                            .width(2.dp)
                            .height(98.dp)
                            .background(Pal.accent)
                    )
                }
                nextEv.forEach { (name, isOpenEv, t) ->
                    Text(
                        "$name " + (if (isOpenEv) "buka" else "tutup") + " " + leftText(t - now) + " lagi",
                        color = Pal.text, fontSize = 12.sp
                    )
                }
                Text(
                    "Arsir = jam biasanya volatil (London buka, London dan New York tumpang tindih). Garis vertikal = sekarang (" + java.text.SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Makassar") }.format(java.util.Date(now)) +
                        " WITA). Jam sesi: Sydney, Tokyo, London, dan New York 08:00-17:00 atau 09:00-18:00 waktu setempat; jam musim panas ikut menyesuaikan.",
                    color = Pal.sub, fontSize = 10.sp
                )
            }
        }
    }
}
