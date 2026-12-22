package com.fauzi.tweaklauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class EcoEv(val time: Long, val title: String, val high: Boolean, val forecast: String, val previous: String)
class NewsItem(val title: String, val src: String, val link: String, val time: Long, val tag: String, val en: Boolean = false, val tr: String = "")

/** Kalender ekonomi USD (Forex Factory, feed mingguan) dan berita Bitcoin/Emas (Google News RSS, Inggris + Indonesia). */
object Mkt {
    private val WITA = TimeZone.getTimeZone("Asia/Makassar")
    private const val ECO_EVERY = 30 * 60_000L
    private const val NEWS_EVERY = 15 * 60_000L

    fun prefs(ctx: Context) = ctx.getSharedPreferences("mktcache", Context.MODE_PRIVATE)

    private fun http(url: String): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 10000
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) TweakLauncher")
        try {
            if (c.responseCode != 200) null else c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    // ---------------------------------------------------------------- kalender
    suspend fun refreshEco(ctx: Context): Boolean = withContext(Dispatchers.IO) {
        val p = prefs(ctx)
        p.edit().putLong("ecoTry", System.currentTimeMillis()).apply()
        val out = JSONArray()
        var ok = false
        val df = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        for (u in listOf("https://nfs.faireconomy.media/ff_calendar_thisweek.json", "https://nfs.faireconomy.media/ff_calendar_nextweek.json")) {
            val txt = http(u) ?: continue
            try {
                val a = JSONArray(txt)
                ok = true
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    if (o.optString("country") != "USD") continue
                    val im = o.optString("impact")
                    if (im != "High" && im != "Medium") continue
                    val t = df.parse(o.optString("date"))?.time ?: continue
                    val e = JSONObject()
                    e.put("t", t)
                    e.put("ti", o.optString("title"))
                    e.put("h", im == "High")
                    e.put("f", o.optString("forecast"))
                    e.put("p", o.optString("previous"))
                    out.put(e)
                }
            } catch (e: Exception) {
            }
        }
        if (ok) p.edit().putString("eco", out.toString()).putLong("ecoAt", System.currentTimeMillis()).apply()
        ok
    }

    fun loadEco(ctx: Context): List<EcoEv> {
        val s = prefs(ctx).getString("eco", null) ?: return emptyList()
        return try {
            val a = JSONArray(s)
            val l = ArrayList<EcoEv>()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                l.add(EcoEv(o.getLong("t"), o.optString("ti"), o.optBoolean("h"), o.optString("f"), o.optString("p")))
            }
            l.sortedBy { it.time }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ---------------------------------------------------------------- berita
    private val FEEDS = listOf(
        Triple("https://news.google.com/rss/search?q=bitcoin&hl=en-US&gl=US&ceid=US:en", "BTC", true),
        Triple("https://news.google.com/rss/search?q=gold+price&hl=en-US&gl=US&ceid=US:en", "XAU", true),
        Triple("https://news.google.com/rss/search?q=bitcoin&hl=id&gl=ID&ceid=ID:id", "BTC", false),
        Triple("https://news.google.com/rss/search?q=harga+emas&hl=id&gl=ID&ceid=ID:id", "XAU", false),
        Triple("https://news.google.com/rss/search?q=bitcoin+site:bloombergtechnoz.com&hl=id&gl=ID&ceid=ID:id", "BTC", false),
        Triple("https://news.google.com/rss/search?q=emas+site:bloombergtechnoz.com&hl=id&gl=ID&ceid=ID:id", "XAU", false)
    )

    private fun parseRss(xml: String, tag: String, en: Boolean): List<NewsItem> {
        val out = ArrayList<NewsItem>()
        val df = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
        try {
            val p = android.util.Xml.newPullParser()
            p.setInput(StringReader(xml))
            var ev = p.eventType
            var inItem = false
            var t = ""
            var l = ""
            var d = ""
            var s = ""
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    when (p.name) {
                        "item" -> { inItem = true; t = ""; l = ""; d = ""; s = "" }
                        "title" -> if (inItem) t = p.nextText()
                        "link" -> if (inItem) l = p.nextText()
                        "pubDate" -> if (inItem) d = p.nextText()
                        "source" -> if (inItem) s = p.nextText()
                    }
                } else if (ev == XmlPullParser.END_TAG && p.name == "item") {
                    inItem = false
                    if (s.isNotEmpty() && t.endsWith(" - $s")) t = t.removeSuffix(" - $s")
                    val tm = try { df.parse(d)?.time ?: 0L } catch (e: Exception) { 0L }
                    if (t.isNotEmpty() && l.isNotEmpty()) out.add(NewsItem(t.trim(), s, l.trim(), tm, tag, en))
                }
                ev = p.next()
            }
        } catch (e: Exception) {
        }
        return out
    }

    suspend fun refreshNews(ctx: Context): Boolean = withContext(Dispatchers.IO) {
        val p = prefs(ctx)
        p.edit().putLong("newsTry", System.currentTimeMillis()).apply()
        val all = ArrayList<NewsItem>()
        for ((u, tag, en) in FEEDS) {
            val x = http(u) ?: continue
            all.addAll(parseRss(x, tag, en).take(15))
        }
        if (all.isEmpty()) return@withContext false
        val min = System.currentTimeMillis() - 7 * 86_400_000L
        val seen = HashSet<String>()
        val list = all.filter { it.time == 0L || it.time >= min }.sortedByDescending { it.time }.filter { seen.add(it.title) }.take(40)
        val a = JSONArray()
        for (n in list) {
            val o = JSONObject()
            o.put("ti", n.title); o.put("s", n.src); o.put("l", n.link); o.put("t", n.time); o.put("g", n.tag); o.put("e", n.en)
            a.put(o)
        }
        p.edit().putString("news", a.toString()).putLong("newsAt", System.currentTimeMillis()).apply()
        true
    }

    private fun trMap(ctx: Context): JSONObject = try {
        JSONObject(prefs(ctx).getString("tr", "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    private fun gtx(text: String): String? = try {
        val u = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=id&dt=t&q=" + URLEncoder.encode(text, "UTF-8")
        val body = http(u)
        if (body == null) null else {
            val a = JSONArray(body).getJSONArray(0)
            val sb = StringBuilder()
            for (i in 0 until a.length()) sb.append(a.getJSONArray(i).optString(0))
            sb.toString().trim().ifEmpty { null }
        }
    } catch (e: Exception) {
        null
    }

    /** Terjemahkan judul berita Inggris yang belum diterjemahkan (hasil disimpan). True bila ada yang baru. */
    suspend fun translateNews(ctx: Context): Boolean = withContext(Dispatchers.IO) {
        val map = trMap(ctx)
        val todo = loadNews(ctx).filter { it.en && !map.has(it.title) }.take(40)
        if (todo.isEmpty()) return@withContext false
        var fails = 0
        var done = 0
        for (n in todo) {
            val t = gtx(n.title)
            if (t == null) {
                if (++fails >= 3) break
                continue
            }
            map.put(n.title, t)
            done++
        }
        if (done == 0) return@withContext false
        if (map.length() > 400) {
            val keys = map.keys().asSequence().toList()
            keys.take(map.length() - 400).forEach { map.remove(it) }
        }
        prefs(ctx).edit().putString("tr", map.toString()).apply()
        true
    }

    fun loadNews(ctx: Context): List<NewsItem> {
        val s = prefs(ctx).getString("news", null) ?: return emptyList()
        val map = trMap(ctx)
        return try {
            val a = JSONArray(s)
            List(a.length()) {
                val o = a.getJSONObject(it)
                val ti = o.optString("ti")
                NewsItem(ti, o.optString("s"), o.optString("l"), o.optLong("t"), o.optString("g"), o.optBoolean("e"), map.optString(ti))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun due(ctx: Context): Pair<Boolean, Boolean> {
        val p = prefs(ctx)
        val n = System.currentTimeMillis()
        val eco = n - p.getLong("ecoAt", 0) > ECO_EVERY && n - p.getLong("ecoTry", 0) > 120_000
        val news = n - p.getLong("newsAt", 0) > NEWS_EVERY && n - p.getLong("newsTry", 0) > 120_000
        return eco to news
    }

    private fun num(t: String): Double? {
        val m = Regex("-?[0-9][0-9,]*\\.?[0-9]*").find(t.replace(" ", "")) ?: return null
        var v = m.value.replace(",", "").toDoubleOrNull() ?: return null
        val rest = t.substring(t.indexOf(m.value) + m.value.length).trim().uppercase()
        v *= when {
            rest.startsWith("K") -> 1e3
            rest.startsWith("M") -> 1e6
            rest.startsWith("B") -> 1e9
            rest.startsWith("T") -> 1e12
            else -> 1.0
        }
        return v
    }

    /**
     * Perkiraan kasar arah XAUUSD dan BTCUSD dari prakiraan versus data sebelumnya.
     * +1 = prakiraan menunjukkan data USD lebih lemah (dolar cenderung turun, emas dan BTC cenderung naik),
     * -1 = lebih kuat, 0 = tidak ada tebakan (tanpa angka, pidato, keputusan suku bunga, dan sejenisnya).
     */
    fun bias(title: String, forecast: String, previous: String): Int {
        val t = title.lowercase()
        val skip = listOf("speaks", "testif", "fomc", "rate decision", "statement", "minutes", "press conference", "auction",
            "beige book", "projections", "trade balance", "budget", "current account", "president", "chair")
        if (skip.any { t.contains(it) }) return 0
        val f = num(forecast) ?: return 0
        val p = num(previous) ?: return 0
        if (f == p) return 0
        val inverse = t.contains("unemployment") || t.contains("jobless") || t.contains("claims")
        val weaker = if (inverse) f > p else f < p
        return if (weaker) 1 else -1
    }

    fun witaFmt(pattern: String) = SimpleDateFormat(pattern, Locale("id", "ID")).apply { timeZone = WITA }

    fun startOfTodayWita(): Long {
        val c = Calendar.getInstance(WITA)
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun ago(t: Long): String {
        if (t <= 0) return ""
        val m = (System.currentTimeMillis() - t) / 60_000
        return when {
            m < 1 -> "baru saja"
            m < 60 -> "$m mnt lalu"
            m < 1440 -> "${m / 60} jam lalu"
            else -> "${m / 1440} hari lalu"
        }
    }
}

private val HIGH = Color(0xFFE5707E)
private val MED = Color(0xFFE0A030)

/** Halaman kedua Beranda (geser kiri): kalender ekonomi USD dan berita Bitcoin/Emas. */
@Composable
fun MarketPage(vm: MainVm, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val eco = remember { mutableStateOf(Mkt.loadEco(ctx)) }
    val news = remember { mutableStateOf(Mkt.loadNews(ctx)) }
    val tab = remember { mutableStateOf("all") }
    val busy = remember { mutableStateOf(false) }

    suspend fun refresh(force: Boolean) {
        val (e, n) = if (force) true to true else Mkt.due(ctx)
        if (e && Mkt.refreshEco(ctx)) { eco.value = Mkt.loadEco(ctx); Alerts.reschedule(ctx) }
        if (n && Mkt.refreshNews(ctx)) news.value = Mkt.loadNews(ctx)
    }
    LaunchedEffect(vm.cfg.mktTr, news.value) {
        if (vm.cfg.mktTr && Mkt.translateNews(ctx)) news.value = Mkt.loadNews(ctx)
    }
    LaunchedEffect(Unit) {
        while (true) {
            refresh(false)
            delay(60_000)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("< Beranda", color = Pal.accent, fontSize = 14.sp, modifier = Modifier.clickable { onBack() }.padding(vertical = 6.dp))
            Spacer(Modifier.weight(1f))
            Text(
                if (busy.value) "memuat..." else "Segarkan",
                color = Pal.accent, fontSize = 14.sp,
                modifier = Modifier.clickable(enabled = !busy.value) {
                    scope.launch { busy.value = true; refresh(true); busy.value = false }
                }.padding(vertical = 6.dp)
            )
        }

        val box = Modifier
            .fillMaxWidth()
            .clip(Pal.shape)
            .background(Pal.card)
            .border(1.dp, Pal.line, Pal.shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)

        SessionCard()

        // ---- kalender ekonomi
        Column(box, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Kalender Ekonomi USD (WITA)", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            val start = Mkt.startOfTodayWita()
            val list = eco.value.filter { it.time >= start }.take(6)
            val fmt = Mkt.witaFmt("EEE dd/MM HH:mm")
            val now = System.currentTimeMillis()
            if (list.isEmpty()) {
                Text("Belum ada data. Ketuk Segarkan saat ada sinyal.", color = Pal.sub, fontSize = 12.sp)
            }
            list.forEach { e ->
                Row(Modifier.fillMaxWidth().alpha(if (e.time < now) 0.5f else 1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (e.high) HIGH else MED))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val bias = Mkt.bias(e.title, e.forecast, e.previous)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(e.title, color = Pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (bias != 0) Text(
                                if (bias > 0) "  (+)" else "  (-)",
                                color = if (bias > 0) Color(0xFF34C759) else Color(0xFFFF453A),
                                fontSize = 13.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        val fp = buildString {
                            if (e.forecast.isNotEmpty()) append("  Prakiraan ${e.forecast}")
                            if (e.previous.isNotEmpty()) append("  Sebelumnya ${e.previous}")
                        }
                        Text(fmt.format(Date(e.time)) + fp, color = Pal.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(if (e.high) "Tinggi" else "Sedang", color = if (e.high) HIGH else MED, fontSize = 11.sp)
                }
            }
            Text("Dampak sedang dan tinggi. Emas dan BTC sensitif terhadap data USD (NFP, CPI, FOMC, suku bunga). (+) = prakiraan lebih lemah dari data sebelumnya, emas dan BTC cenderung naik; (-) = lebih kuat, cenderung turun. Perkiraan kasar, bukan sinyal trading: pasar bereaksi pada angka aktual.", color = Pal.sub, fontSize = 10.sp)
        }

        // ---- berita
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Berita", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 4.dp))
            listOf("all" to "Semua", "BTC" to "Bitcoin", "XAU" to "Emas").forEach { (k, label) ->
                val on = tab.value == k
                Box(
                    Modifier.height(30.dp).clip(Pal.pill)
                        .background(if (on) Pal.accent else Pal.inset)
                        .border(1.dp, if (on) Pal.accent else Pal.line, Pal.pill)
                        .clickable { tab.value = k }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) { Text(label, color = if (on) Pal.onAccent else Pal.text, fontSize = 12.sp) }
            }
        }
        val shown = news.value.filter { tab.value == "all" || it.tag == tab.value }
        if (shown.isEmpty()) Text("Belum ada berita. Ketuk Segarkan saat ada sinyal.", color = Pal.sub, fontSize = 12.sp)
        shown.forEach { n ->
            Column(
                box.clickable {
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(n.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) {
                    }
                },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(if (vm.cfg.mktTr && n.tr.isNotEmpty()) n.tr else n.title, color = Pal.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (n.tag == "BTC") "BTC" else "EMAS") + (if (n.src.isNotEmpty()) " - ${n.src}" else "") + (if (n.time > 0) " - ${Mkt.ago(n.time)}" else ""),
                    color = Pal.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
