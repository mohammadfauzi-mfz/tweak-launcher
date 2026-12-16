package com.fauzi.tweaklauncher

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Asisten suara Jarvis: dengar (id-ID, utamakan offline), pahami perintah, jawab dengan suara. */
object Jarvis {
    /** idle, listen, think */
    var state by mutableStateOf("idle")
    var heard by mutableStateOf("")
    var reply by mutableStateOf("")
    var alert by mutableStateOf("")

    private val id = Locale("id", "ID")
    private val scope = CoroutineScope(Dispatchers.Main)
    private var sr: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private fun ensureTts(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { st ->
            if (st == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(id)
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    fun say(ctx: Context, vm: MainVm, text: String) {
        reply = text
        if (!vm.cfg.jvSpeak) return
        ensureTts(ctx)
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jv")
    }

    fun stop() {
        wd?.cancel()
        try {
            sr?.cancel()
            sr?.destroy()
        } catch (e: Exception) {
        }
        sr = null
        state = "idle"
    }

    private var wd: kotlinx.coroutines.Job? = null

    /** Mulai mendengar. Izin mikrofon harus sudah diberikan. [forceOnline]: coba ulang tanpa pengenal on-device (kode 11). */
    fun listen(ctx0: Context, vm: MainVm, forceOnline: Boolean = false) {
        val ctx = ctx0.applicationContext
        if (state == "listen" && !forceOnline) {
            stop()
            return
        }
        tts?.stop()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            say(ctx, vm, "Layanan pengenal suara tidak tersedia di HP ini.")
            return
        }
        stop()
        heard = ""
        reply = ""
        alert = ""
        val rec = try {
            if (!forceOnline && Build.VERSION.SDK_INT >= 33 && vm.cfg.jvOffline && SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx))
                SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
            else SpeechRecognizer.createSpeechRecognizer(ctx)
        } catch (e: Exception) {
            null
        }
        if (rec == null) {
            say(ctx, vm, "Pengenal suara gagal dibuat.")
            return
        }
        sr = rec
        var done = false
        var lastPartial = ""
        fun finishWith(t: String) {
            if (done) return
            done = true
            wd?.cancel()
            state = "idle"
            heard = t
            if (t.isBlank()) say(ctx, vm, "Saya tidak mendengar apa pun. Coba lagi.")
            else scope.launch { say(ctx, vm, JarvisBrain.handle(ctx, vm, t)) }
            try {
                rec.cancel()
                rec.destroy()
            } catch (e: Exception) {
            }
            if (sr === rec) sr = null
        }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                state = "listen"
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (!done) state = "think"
            }

            override fun onError(error: Int) {
                if (done) return
                if (error == 11 && !forceOnline) {
                    // Layanan on-device terputus: ulangi dengan pengenal biasa.
                    done = true
                    wd?.cancel()
                    scope.launch { listen(ctx, vm, true) }
                    return
                }
                if (lastPartial.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == 11 || error == SpeechRecognizer.ERROR_CLIENT)) {
                    finishWith(lastPartial)
                    return
                }
                done = true
                wd?.cancel()
                state = "idle"
                val m = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Saya tidak mendengar apa pun. Coba lagi."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan."
                    12, 13 -> "Bahasa Indonesia belum tersedia offline. Unduh paket suara Indonesia di pengaturan HP, atau matikan opsi offline."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Butuh internet untuk mengenali suara. Unduh paket offline Indonesia."
                    else -> "Pengenalan suara gagal (kode $error)."
                }
                say(ctx, vm, m)
            }

            override fun onResults(results: Bundle?) {
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                finishWith(t.ifBlank { lastPartial })
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
                if (p.isBlank() || done) return
                lastPartial = p
                heard = p
                // Pengenal kadang berhenti tanpa hasil akhir: bila tidak ada kata baru, paksa selesai lalu pakai hasil sementara.
                wd?.cancel()
                wd = scope.launch {
                    delay(2200)
                    if (!done) {
                        try {
                            rec.stopListening()
                        } catch (e: Exception) {
                        }
                        delay(1800)
                        finishWith(lastPartial)
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, vm.cfg.jvOffline && !forceOnline)
        }
        state = "listen"
        try {
            rec.startListening(i)
        } catch (e: Exception) {
            state = "idle"
            say(ctx, vm, "Gagal mulai mendengar.")
        }
    }
}

/** Pemahaman perintah berbasis aturan (bahasa Indonesia). */
object JarvisBrain {
    private fun norm(s: String) = s.lowercase(Locale("id", "ID")).replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun has(t: String, vararg w: String) = w.any { t.contains(it) }

    /** Perintah pendek dicoba lewat kata kunci dulu; kalimat panjang atau yang tidak dipahami diteruskan ke AI bila aktif. */
    suspend fun handle(ctx: Context, vm: MainVm, raw: String): String {
        val ai = vm.cfg.jvAi && vm.cfg.jvKey.isNotBlank()
        if (ai && norm(raw).split(" ").size > 4) JarvisAi.ask(vm, raw)?.let { return it }
        val r = handleLocal(ctx, vm, raw)
        if (ai && r.startsWith("Maaf, saya belum paham")) {
            JarvisAi.ask(vm, raw)?.let { return it }
            if (JarvisAi.err.isNotEmpty()) return "AI tidak bisa dijangkau. ${JarvisAi.err}"
        }
        return r
    }

    private suspend fun handleLocal(ctx: Context, vm: MainVm, raw: String): String {
        val t = norm(raw)
        val st = vm.stats
        val loc = Locale("id", "ID")

        // ---- Tanya status ----
        if (has(t, "baterai", "batre", "baterei")) return "Baterai ${st.battery} persen."
        if (has(t, "suhu", "panas")) return "Suhu perangkat ${st.tempText}."
        if (has(t, "penyimpanan", "storage", "memori internal")) return "Penyimpanan terpakai ${(st.storagePct * 100).toInt()} persen."
        if (has(t, "ram", "memori")) return "RAM terpakai ${st.ramText}, sekitar ${(st.ramPct * 100).toInt()} persen."
        if (has(t, "jam berapa", "pukul", "waktu")) return "Sekarang pukul " + SimpleDateFormat("HH.mm", loc).format(Date()) + "."
        if (has(t, "tanggal", "hari apa", "hari ini")) return "Hari ini " + SimpleDateFormat("EEEE, d MMMM yyyy", loc).format(Date()) + "."
        if (has(t, "internet", "jaringan", "sinyal", "koneksi")) return netText(ctx)
        if (t == "status" || has(t, "status hp", "kondisi", "laporan")) {
            return hudStatus(st) + " Baterai ${st.battery} persen, RAM ${(st.ramPct * 100).toInt()} persen, suhu ${st.tempText}."
        }

        // ---- Aktifkan fitur ----
        if (has(t, "cache", "sampah")) {
            vm.runTool("Membersihkan cache") { Tweaks.trimCaches() }
            return "Membersihkan cache."
        }
        if (has(t, "optimasi", "optimalkan", "dexopt")) {
            vm.runTool("Mengoptimalkan semua aplikasi") { Tweaks.dexoptAll() }
            return "Mengoptimalkan aplikasi. Ini butuh beberapa menit."
        }
        if (has(t, "kunci", "matikan layar")) {
            vm.runGesture("lock")
            return "Mengunci layar."
        }
        if (has(t, "wifi", "wi fi")) {
            val on = !has(t, "mati", "matikan", "nonaktif")
            if (Shell.state() != ShizukuState.READY) {
                try {
                    ctx.startActivity(Intent(android.provider.Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                }
                return "Tanpa Shizuku saya hanya bisa membuka panel Wi-Fi. Ketuk sendiri sakelarnya."
            }
            withContext(Dispatchers.IO) { Shell.run("svc wifi " + if (on) "enable" else "disable") }
            return if (on) "Wi-Fi dinyalakan." else "Wi-Fi dimatikan."
        }
        if (has(t, "mode", "profil", "aktifkan")) {
            val p = vm.profiles.firstOrNull { t.contains(norm(it.label)) || t.contains(norm(it.id)) }
                ?: when {
                    has(t, "performa", "game", "kencang") -> vm.profiles.firstOrNull { it.id == "game" || it.id == "boost" }
                    has(t, "hemat") -> vm.profiles.firstOrNull { it.id == "hemat" }
                    has(t, "normal", "biasa") -> vm.profiles.firstOrNull { it.id == "normal" }
                    else -> null
                }
            if (p != null) {
                vm.setProfile(p.id)
                return "Mode ${p.label} diaktifkan."
            }
        }
        if (has(t, "perawatan", "rawat")) {
            vm.runGesture("care")
            return "Membuka perawatan."
        }
        if (has(t, "pengaturan", "setelan", "setting")) {
            vm.runGesture("settings")
            return "Membuka pengaturan."
        }
        if (has(t, "daftar aplikasi", "semua aplikasi")) {
            vm.runGesture("drawer")
            return "Membuka daftar aplikasi."
        }

        // ---- Buka aplikasi ----
        val m = Regex("^(?:tolong |coba )?(?:buka|bukakan|jalankan|nyalakan|open|launch|mulai)(?: aplikasi| app)? (.+)$").find(t)
        val q = (m?.groupValues?.get(1) ?: t).trim()
        val app = findApp(vm, q)
        if (app != null) {
            vm.launchApp(app.pkg)
            return "Membuka ${app.label}."
        }
        return if (m != null) "Aplikasi $q tidak ditemukan." else "Maaf, saya belum paham. Coba: buka WhatsApp, status baterai, atau mode hemat."
    }

    private fun findApp(vm: MainVm, q: String): AppItem? {
        if (q.isBlank()) return null
        val list = vm.visibleApps.map { it to norm(it.label) }.filter { it.second.isNotBlank() }
        list.firstOrNull { it.second == q }?.let { return it.first }
        list.filter { q.contains(it.second) || it.second.contains(q) }.maxByOrNull { it.second.length }?.let { return it.first }
        // Cocokkan kata pertama (mis. "youtube music" -> "YT Music" tidak cocok, tapi "kamera" cocok).
        val words = q.split(" ").filter { it.length > 2 }
        return list.filter { (_, l) -> words.any { w -> l.contains(w) } }
            .maxByOrNull { (_, l) -> words.count { l.contains(it) } }?.first
    }

    private fun netText(ctx: Context): String = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> "Tidak ada koneksi internet."
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Terhubung lewat Wi-Fi."
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Terhubung lewat data seluler."
            else -> "Terhubung ke jaringan."
        }
    } catch (e: Exception) {
        "Status jaringan tidak diketahui."
    }
}

/** Peringatan proaktif dan ringkasan pagi. Berjalan saat HUD tampil di layar. */
object JarvisWatch {
    private val last = HashMap<String, Long>()

    private fun due(key: String, gapMin: Int): Boolean {
        val n = System.currentTimeMillis()
        if (n - (last[key] ?: 0L) < gapMin * 60_000L) return false
        last[key] = n
        return true
    }

    fun check(ctx: Context, vm: MainVm) {
        val cfg = vm.cfg
        if (!vm.hudOn) return
        val st = vm.stats
        val name = cfg.hudName.trim()
        val who = if (name.isBlank()) "" else ", $name"

        // Ringkasan pagi: sekali per hari, antara 05.00 dan 11.00.
        if (cfg.jvBrief && st.battery > 0) {
            val cal = java.util.Calendar.getInstance()
            val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            if (h in 5..10 && cfg.jvBriefDay != day) {
                cfg.jvBriefDay = day
                val d = SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(Date())
                val txt = "Selamat pagi$who. Hari ini $d. Baterai ${st.battery} persen, RAM ${(st.ramPct * 100).toInt()} persen. " + hudStatus(st)
                Jarvis.say(ctx, vm, txt)
                return
            }
        }

        if (!cfg.jvAlert || st.battery <= 0) return
        val msg = when {
            st.battery in 1..15 && due("bat", 30) -> "Baterai tinggal ${st.battery} persen$who. Sebaiknya colokkan charger."
            st.tempPct > 0.85f && due("temp", 20) -> "Suhu perangkat tinggi, ${st.tempText}$who. Hentikan aplikasi berat."
            st.ramPct > 0.9f && due("ram", 30) -> "Memori hampir penuh$who. Mau saya bersihkan? Katakan: bersihkan cache."
            st.storagePct > 0.93f && due("sto", 360) -> "Penyimpanan hampir penuh$who."
            else -> null
        }
        if (msg != null) {
            Jarvis.alert = msg
            Jarvis.say(ctx, vm, msg)
        }
    }
}
