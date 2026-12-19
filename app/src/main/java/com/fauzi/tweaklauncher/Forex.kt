package com.fauzi.tweaklauncher

import androidx.compose.animation.animateContentSize
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Satu simbol: harga terakhir, perubahan ~24 jam (24 candle H1), dan deretan close untuk grafik. */
class FxQuote(val code: String, val price: Double, val first: Double, val series: List<Double>, val time: Long, val live: Boolean) {
    val delta: Double get() = price - first
    val pct: Double get() = if (first != 0.0) (price - first) / first * 100 else 0.0
}

object Fx {
    @Volatile var lastErr: String = ""
    const val DEFAULT = "XAUUSD,BTCUSD,EURUSD,USDIDR"
    val TFS = listOf("15m" to "M15", "1h" to "H1", "4h" to "H4", "1d" to "D1")
    fun tfLabel(tf: String) = TFS.firstOrNull { it.first == tf }?.second ?: "H1"
    private fun gran(tf: String) = when (tf) { "15m" -> 900; "4h" -> 14400; "1d" -> 86400; else -> 3600 }
    private fun span(tf: String) = when (tf) { "15m" -> "6 jam"; "4h" -> "4 hari"; "1d" -> "24 hari"; else -> "24 jam" }
    fun spanLabel(tf: String) = span(tf)

    fun name(code: String): String = when (code) {
        "XAUUSD" -> "Gold"
        "XAGUSD" -> "Silver"
        "BTCUSD" -> "Bitcoin USD"
        "ETHUSD" -> "Ethereum USD"
        "US30" -> "Dow Jones"
        else -> if (code.length == 6) code.substring(0, 3) + "/" + code.substring(3) else code
    }

    fun parse(s: String): List<String> =
        s.split(',', ' ', ';').map { it.trim().uppercase() }.filter { it.isNotEmpty() }.distinct().take(6)

    fun price(p: Double): String = when {
        p >= 1000 -> String.format(Locale.US, "%,.2f", p)
        p >= 10 -> String.format(Locale.US, "%.3f", p)
        else -> String.format(Locale.US, "%.5f", p)
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("fxcache", Context.MODE_PRIVATE)

    fun cached(ctx: Context, src: String, tf: String, code: String): FxQuote? {
        val j = prefs(ctx).getString("$src|$tf|$code", null) ?: return null
        return try {
            val o = JSONObject(j)
            val a = o.getJSONArray("s")
            val l = List(a.length()) { a.getDouble(it) }
            if (l.size < 2) null else FxQuote(code, l.last(), l.first(), l, o.optLong("t"), false)
        } catch (e: Exception) {
            null
        }
    }

    private fun save(ctx: Context, src: String, tf: String, code: String, closes: List<Double>) {
        val o = JSONObject()
        o.put("t", System.currentTimeMillis())
        o.put("s", org.json.JSONArray(closes))
        prefs(ctx).edit().putString("$src|$tf|$code", o.toString()).apply()
    }

    /** Muat semua simbol. Yang gagal diambil memakai cache terakhir (live = false); tanpa cache = null. */
    suspend fun loadAll(ctx: Context, src: String, tf: String, codes: List<String>): Map<String, FxQuote?> = withContext(Dispatchers.IO) {
        val got: Map<String, List<Double>> = try {
            if (src == "deriv") deriv(codes, tf) else codes.associateWith { biquote(it, tf) }
        } catch (e: Exception) {
            emptyMap()
        }
        val out = LinkedHashMap<String, FxQuote?>()
        for (c in codes) {
            val l = got[c]
            if (l != null && l.size >= 2) {
                save(ctx, src, tf, c, l)
                out[c] = FxQuote(c, l.last(), l.first(), l, System.currentTimeMillis(), true)
            } else {
                out[c] = cached(ctx, src, tf, c)
            }
        }
        out
    }

    private fun biquote(code: String, tf: String): List<Double> {
        return try {
            val u = "https://biquote.io/api/${URLEncoder.encode(code, "UTF-8")}/ohlc?interval=$tf&limit=30"
            val c = URL(u).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("Accept", "application/json")
            try {
                if (c.responseCode != 200) return emptyList()
                val j = JSONObject(c.inputStream.bufferedReader().readText())
                val bars = j.optJSONArray("bars") ?: return emptyList()
                val list = ArrayList<Pair<String, Double>>()
                for (i in 0 until bars.length()) {
                    val b = bars.optJSONObject(i) ?: continue
                    val t = b.optString("openTime")
                    val cl = b.optDouble("close", Double.NaN)
                    if (t.isNotEmpty() && !cl.isNaN()) list.add(t to cl)
                }
                list.sortBy { it.first } // API menaruh candle berjalan di depan; ISO-8601 urut leksikografis
                list.map { it.second }.takeLast(24)
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun dSym(c: String): String? = when {
        c == "BTCUSD" -> "cryBTCUSD"
        c == "ETHUSD" -> "cryETHUSD"
        c == "US30" -> "OTC_DJI"
        c.length == 6 && c.all { it in 'A'..'Z' } -> "frx$c"
        else -> null
    }

    private fun deriv(codes: List<String>, tf: String): Map<String, List<Double>> {
        val out = ConcurrentHashMap<String, List<Double>>()
        val map = codes.mapNotNull { c -> dSym(c)?.let { c to it } }.toMap()
        if (map.isEmpty()) return out
        val latch = CountDownLatch(map.size)
        val ids = ConcurrentHashMap<Int, String>()
        lastErr = ""
        val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).build()
        val req = Request.Builder().url("wss://api.derivws.com/trading/v1/options/ws/public").build()
        val ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                for ((c, s) in map) {
                    val id = ids.size + 1
                    ids[id] = c
                    webSocket.send("""{"ticks_history":"$s","adjust_start_time":1,"count":25,"end":"latest","start":1,"granularity":${gran(tf)},"style":"candles","req_id":$id}""")
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val j = JSONObject(text)
                    val c = ids[j.optInt("req_id", -1)]
                    j.optJSONObject("error")?.let { lastErr = "${c ?: ""}: ${it.optString("message")}".take(60) }
                    val cs = j.optJSONArray("candles")
                    if (c != null && cs != null) out[c] = List(cs.length()) { cs.getJSONObject(it).getDouble("close") }.takeLast(24)
                    if (c != null) latch.countDown()
                } catch (e: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                lastErr = "Koneksi Deriv gagal: ${t.javaClass.simpleName} ${t.message ?: ""}".take(80)
                while (latch.count > 0) latch.countDown()
            }
        })
        latch.await(10, TimeUnit.SECONDS)
        ws.close(1000, null)
        client.dispatcher.executorService.shutdown()
        return out
    }
}

private val UP = Color(0xFF2ECC8F)
private val DOWN = Color(0xFFE5707E)
private val ICONS = listOf(Color(0xFF3B6FB6), Color(0xFFF7931A), Color(0xFF627EEA), Color(0xFF8E5BD0), Color(0xFF16A394), Color(0xFFD9822B))

@Composable
fun FxWidget(vm: MainVm) {
    val ctx = LocalContext.current
    val cfg = vm.cfg
    val codes = Fx.parse(cfg.fxSyms)
    val src = cfg.fxSrc
    val tf = cfg.fxTf
    val data = remember { mutableStateOf<Map<String, FxQuote?>>(emptyMap()) }
    val loaded = remember { mutableStateOf(false) }
    val detail = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(src, tf, cfg.fxSyms) {
        loaded.value = false
        data.value = codes.associateWith { Fx.cached(ctx, src, tf, it) }
        while (true) {
            data.value = Fx.loadAll(ctx, src, tf, codes)
            loaded.value = true
            delay(60_000)
        }
    }
    if (codes.isEmpty()) return
    val stale = loaded.value && data.value.values.any { it != null && !it.live }
    val newest = data.value.values.filterNotNull().maxOfOrNull { it.time } ?: 0L

    val (fxOpen, fxToggle) = rememberFold("home_fx", true)
    val fxSummary = codes.firstOrNull()?.let { c -> data.value[c]?.let { Fx.name(c) + " " + Fx.price(it.price) } } ?: ""
    SCard(Modifier.animateContentSize()) {
    FoldHeader("Pasar forex", fxSummary, fxOpen, fxToggle)
    if (fxOpen) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (stale && newest > 0) {
            val hm = SimpleDateFormat("HH:mm", Locale.US).format(Date(newest))
            Text("Offline - data terakhir $hm", color = Pal.sub, fontSize = 10.sp)
        }
        codes.forEachIndexed { i, code ->
            val q = data.value[code]
            val name = Fx.name(code)
            val up = (q?.delta ?: 0.0) >= 0
            val col = if (up) UP else DOWN
            Row(
                Modifier.fillMaxWidth().clickable { if (q != null) detail.value = code },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(24.dp).clip(if (Pal.cyber) HexShape else CircleShape).background(ICONS[i % ICONS.size]), contentAlignment = Alignment.Center) {
                    Text(name.take(1), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (q != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(Fx.price(q.price), color = Pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                "  " + (if (up) "+" else "-") + Fx.price(Math.abs(q.delta)) + String.format(Locale.US, " (%+.2f%%)", q.pct),
                                color = col, fontSize = 10.sp, maxLines = 1
                            )
                        }
                    } else {
                        Text(if (loaded.value) "tidak tersedia" + (if (Fx.lastErr.isNotEmpty() && src == "deriv") " (${Fx.lastErr})" else "") else "memuat...", color = Pal.sub, fontSize = 11.sp, maxLines = 2)
                    }
                }
                if (q != null) Spark(q.series, col, Modifier.width(76.dp).height(32.dp))
            }
        }
    }
    }

    val dc = detail.value
    val dq = if (dc != null) data.value[dc] else null
    if (dc != null && dq != null) {
        val col = if (dq.delta >= 0) UP else DOWN
        TweakDialog(
            onDismissRequest = { detail.value = null },
            containerColor = Pal.card,
            title = { Text(Fx.name(dc) + " (" + dc + ")", color = Pal.text, fontSize = 17.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Fx.price(dq.price), color = Pal.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%+.2f%% dalam ${Fx.spanLabel(tf)}", dq.pct), color = col, fontSize = 13.sp)
                    Spark(dq.series, col, Modifier.fillMaxWidth().height(150.dp))
                    Text(
                        "Tertinggi ${Fx.price(dq.series.max())}   Terendah ${Fx.price(dq.series.min())}",
                        color = Pal.sub, fontSize = 12.sp
                    )
                    Text("Candle ${Fx.tfLabel(tf)}, sumber ${if (src == "deriv") "Deriv" else "Biquote"}", color = Pal.sub, fontSize = 11.sp)
                }
            },
            confirmButton = { ActionButton("Tutup", primary = true) { detail.value = null } }
        )
    }
}

/** Grafik area: garis + isian gradien, skala otomatis min-max. */
@Composable
private fun Spark(series: List<Double>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        if (series.size < 2) return@Canvas
        val mn = series.min()
        val mx = series.max()
        val rng = if (mx - mn < 1e-12) 1.0 else mx - mn
        val pad = size.height * 0.08f
        val h = size.height - pad * 2
        val stepX = size.width / (series.size - 1)
        val line = Path()
        series.forEachIndexed { i, v ->
            val x = i * stepX
            val y = pad + h * (1f - ((v - mn) / rng).toFloat())
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val area = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.45f), color.copy(alpha = 0f)), startY = 0f, endY = size.height))
        drawPath(line, color, style = Stroke(width = 2.dp.toPx()))
    }
}
