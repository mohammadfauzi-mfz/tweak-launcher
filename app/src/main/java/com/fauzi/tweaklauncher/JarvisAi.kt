package com.fauzi.tweaklauncher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Jawaban bebas Jarvis lewat Gemini API (kunci milik pengguna). Gagal/offline -> null, Jarvis kembali ke perintah kata kunci. */
object JarvisAi {
    @Volatile var err: String = ""
    private val hist = ArrayList<Pair<String, String>>() // role ("user"/"model") to teks

    suspend fun ask(vm: MainVm, q: String): String? = withContext(Dispatchers.IO) {
        val cfg = vm.cfg
        val key = cfg.jvKey.trim()
        if (key.isEmpty()) return@withContext null
        err = ""
        try {
            val st = vm.stats
            val sys = "Kamu Jarvis, asisten suara di HP Android pengguna. Jawab dalam bahasa Indonesia, singkat (maksimal 3 kalimat), " +
                "tanpa markdown, tanpa daftar, tanpa simbol, karena jawabanmu dibacakan lewat suara. " +
                "Kondisi HP sekarang: baterai ${st.battery} persen, suhu ${st.tempText}, RAM terpakai ${(st.ramPct * 100).toInt()} persen, " +
                "penyimpanan terpakai ${(st.storagePct * 100).toInt()} persen, pukul " + SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date()) + ". " +
                "Jika tidak yakin, katakan tidak yakin. Jangan memberi saran investasi pasti."
            val contents = JSONArray()
            for ((r, t) in hist.takeLast(6)) contents.put(JSONObject().put("role", r).put("parts", JSONArray().put(JSONObject().put("text", t))))
            contents.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", q))))
            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sys))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("maxOutputTokens", 600))
            val model = cfg.jvModel.trim().ifEmpty { "gemini-2.5-flash" }
            val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.connectTimeout = 8000
            c.readTimeout = 20000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key)
            try {
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = c.responseCode
                val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
                if (code !in 200..299) {
                    val m = try { JSONObject(txt).getJSONObject("error").optString("message") } catch (e: Exception) { "" }
                    err = "HTTP $code ${m.take(80)}".trim()
                    return@withContext null
                }
                val parts = JSONObject(txt).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                val sb = StringBuilder()
                for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
                val out = sb.toString().replace(Regex("[*#`_]"), "").trim()
                if (out.isEmpty()) {
                    err = "jawaban kosong"
                    return@withContext null
                }
                hist.add("user" to q)
                hist.add("model" to out)
                while (hist.size > 8) hist.removeAt(0)
                out
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            err = e.javaClass.simpleName + " " + (e.message ?: "").take(60)
            null
        }
    }
}
