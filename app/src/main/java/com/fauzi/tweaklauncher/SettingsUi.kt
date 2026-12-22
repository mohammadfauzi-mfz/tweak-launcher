package com.fauzi.tweaklauncher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val PAGES = listOf(
    Triple("tampilan", "Tampilan", "Tema, warna, font, latar, sudut kartu"),
    Triple("beranda", "Beranda", "Susunan bagian, jam, kolom, dock, widget"),
    Triple("ikon", "Ikon dan daftar aplikasi", "Bentuk ikon, ukuran, label, gaya daftar"),
    Triple("gestur", "Gestur", "Geser atas/bawah, ketuk dua kali, tahan lama"),
    Triple("profil", "Profil performa", "Ubah, tambah, dan hapus profil"),
    Triple("otomasi", "Otomasi dan overlay", "Profil per aplikasi, jadwal, overlay monitor"),
    Triple("layar", "Layar (DPI dan resolusi)", "Atur DPI dan resolusi dengan konfirmasi"),
    Triple("alat", "Alat", "Bersihkan cache, optimasi, tidurkan aplikasi"),
    Triple("cadangan", "Cadangan", "Ekspor dan impor pengaturan"),
    Triple("game", "Folder Game", "Isi folder Game di menu Start Win95/XP"),
    Triple("kunci", "Layar kunci", "Lockscreen sesuai mode di atas kunci HP"),
    Triple("update", "Pembaruan", "Periksa dan pasang versi baru"),
    Triple("tentang", "Tentang", "Versi dan status")
)

@Composable
fun SettingsScreen(vm: MainVm) {
    val page = vm.settingsPage
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (page.isEmpty()) {
            if (LocalCfg.current.uiMode != "wp") Text("Setelan", color = Pal.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            PAGES.forEach { (key, title, sub) ->
                SCard(Modifier.clickable { vm.settingsPage = key }) {
                    Text(title, color = Pal.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(sub, color = Pal.sub, fontSize = 12.sp)
                }
            }
        } else {
            Text(
                "‹ Setelan",
                color = Pal.accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { vm.settingsPage = "" }.padding(vertical = 4.dp)
            )
            Text(
                PAGES.firstOrNull { it.first == page }?.second ?: "",
                color = Pal.text, fontSize = 30.sp, fontWeight = FontWeight.Bold
            )
            when (page) {
                "tampilan" -> AppearancePage(vm)
                "beranda" -> HomePage(vm)
                "ikon" -> IconsPage(vm)
                "gestur" -> GesturePage(vm)
                "profil" -> ProfilesPage(vm)
                "otomasi" -> AutomationPage(vm)
                "layar" -> DisplayPage(vm)
                "alat" -> ToolsPage(vm)
                "cadangan" -> BackupPage(vm)
                "game" -> GamePage(vm)
                "kunci" -> LockPage(vm)
                "update" -> UpdatePage(vm)
                "tentang" -> AboutPage(vm)
            }
        }
    }
}

@Composable
internal fun IntSlider(title: String, unit: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    SliderRow(
        title, "$value$unit", value.toFloat(), min.toFloat()..max.toFloat(),
        (max - min - 1).coerceAtLeast(0)
    ) { onChange(it.roundToInt()) }
}

private fun fmtTime(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

// ---------------------------------------------------------------- Tampilan

private fun applyPreset(cfg: Cfg, key: String) {
    when (key) {
        "lime" -> {
            cfg.theme = "amoled"; cfg.accent = "#C6F432"; cfg.radius = 28; cfg.cardAlpha = 100; cfg.background = "solid"
        }
        "cyan" -> {
            cfg.theme = "dark"; cfg.accent = "#38E1FF"; cfg.radius = 24; cfg.cardAlpha = 90; cfg.background = "solid"
        }
        "sunset" -> {
            cfg.theme = "amoled"; cfg.accent = "#FF7A45"; cfg.radius = 32; cfg.cardAlpha = 100; cfg.background = "solid"
        }
        "violet" -> {
            cfg.theme = "amoled"; cfg.accent = "#B58CFF"; cfg.radius = 28; cfg.cardAlpha = 60; cfg.background = "wallpaper"
        }
        "light" -> {
            cfg.theme = "light"; cfg.accent = "#5B8CFF"; cfg.radius = 20; cfg.cardAlpha = 100; cfg.background = "solid"
        }
    }
}

private val SWATCHES = listOf("#C6F432", "#38E1FF", "#FF7A45", "#B58CFF", "#FF5DA2", "#4ADE80", "#FFD60A", "#5B8CFF")

@Composable
private fun AppearancePage(vm: MainVm) {
    val cfg = vm.cfg
    FoldCard("set_mode", "Mode tampilan", cfg.uiMode) {
        ChoiceRow(
            "Mode tampilan",
            listOf("modern" to "Modern", "pda" to "PDA (Palm + Pocket PC)", "win95" to "Windows 95", "xp" to "Windows XP", "dos" to "DOS (terminal)", "mac" to "Mac OS klasik", "wp" to "Windows Phone", "sym" to "Symbian (Nokia S60)"),
            cfg.uiMode
        ) {
            cfg.uiMode = it
            vm.pdaStart = false
        }
        if (cfg.uiMode == "pda") {
            SwitchRow("Ikon monokrom LCD", "Ikon aplikasi jadi hijau-abu seperti layar PDA", cfg.pdaMono) { cfg.pdaMono = it }
        }
        if (cfg.uiMode == "dos") {
            ChoiceRow("Warna layar DOS", listOf("green" to "Hijau", "gray" to "Abu-abu", "amber" to "Amber"), cfg.dosColor) { cfg.dosColor = it }
        }
        if (cfg.uiMode != "modern") {
            Hint("Di mode ini, tema warna, aksen, font, dan latar diabaikan. Kembali ke Modern untuk memakainya lagi.")
        }
    }
    WallpaperCard(vm)
    WpAccentCard(vm)
    if (cfg.uiMode == "modern") {
        FoldCard("set_cyber", "Tema Cyberpunk", if (cfg.cyber) "Aktif" else "Mati", defaultOpen = false) {
            SwitchRow("Tema Cyberpunk", "Sudut miring, garis neon, huruf monospace. Menggantikan warna tema bila aktif.", cfg.cyber) { cfg.cyber = it }
            SwitchRow("Efek neon", "Grid, pendar warna, scanline, dan glow di kartu serta ikon. Matikan bila boros baterai.", cfg.cyberFx) { cfg.cyberFx = it }
            ChoiceRow("Palet warna", CYBER_PALS, cfg.cyberPal) { cfg.cyberPal = it }
            Hint("Pilihan \"Ikut warna aksen\" memakai warna di bagian Warna aksen sebagai warna utama, dan menghitung warna pendampingnya otomatis. Ubah aksen lewat color picker.")
        }
        FoldCard("set_hud", "Jarvis (tampilan HUD)", if (cfg.hud) "Aktif" else "Mati", defaultOpen = false) {
            SwitchRow("Tampilan HUD Jarvis", "Beranda bergaya HUD: cincin jam, indikator, dan status", cfg.hud) { cfg.hud = it }
            Text("Nama panggilan di sapaan (boleh kosong)", color = Pal.sub, fontSize = 12.sp)
            InputBox(cfg.hudName, { cfg.hudName = it }, "mis. Pak Fauzi", Modifier.fillMaxWidth())
            SwitchRow("Perintah suara", "Ketuk cincin HUD lalu bicara: buka aplikasi, ganti mode, tanya status", cfg.jvOn) { cfg.jvOn = it }
            SwitchRow("Jawab dengan suara", "Jarvis membacakan jawabannya", cfg.jvSpeak) { cfg.jvSpeak = it }
            SwitchRow("Utamakan offline", "Pakai pengenal suara di HP. Perlu paket bahasa Indonesia offline", cfg.jvOffline) { cfg.jvOffline = it }
            SwitchRow("Peringatan proaktif", "Jarvis memberi tahu saat baterai rendah, suhu tinggi, atau memori penuh (saat launcher terbuka)", cfg.jvAlert) { cfg.jvAlert = it }
            SwitchRow("Ringkasan pagi", "Sapaan dan ringkasan kondisi HP sekali sehari, pukul 05.00 sampai 11.00", cfg.jvBrief) { cfg.jvBrief = it }
            SwitchRow("Jawaban AI (Gemini)", "Kalimat bebas atau yang tidak dikenali dijawab Gemini. Butuh internet dan kunci API sendiri.", cfg.jvAi) { cfg.jvAi = it }
            if (cfg.jvAi) {
                Text("Kunci API Gemini (dapatkan gratis di aistudio.google.com/apikey)", color = Pal.sub, fontSize = 12.sp)
                InputBox(cfg.jvKey, { cfg.jvKey = it.trim() }, "AIza...", Modifier.fillMaxWidth())
                Text("Model", color = Pal.sub, fontSize = 12.sp)
                InputBox(cfg.jvModel, { cfg.jvModel = it.trim() }, "gemini-2.5-flash", Modifier.fillMaxWidth())
                Hint("Teks yang Anda ucapkan dikirim ke Google. Kunci hanya disimpan di HP ini dan tidak ikut ekspor cadangan. Jika AI gagal, Jarvis memakai perintah kata kunci.")
            }
            Hint("Unduh paket offline: Setelan HP > Aplikasi > Layanan Suara Google > Pengenalan ucapan offline > Bahasa Indonesia. Contoh perintah: \"buka WhatsApp\", \"status baterai\", \"mode hemat\", \"bersihkan cache\", \"kunci layar\".")
        }
    }
    FoldCard("set_preset", "Tema siap pakai", defaultOpen = false) {
        ChoiceRow(
            "Tema siap pakai",
            listOf("lime" to "Lime Noir", "cyan" to "Cyan Night", "sunset" to "Sunset", "violet" to "Violet Kaca", "light" to "Terang Bersih"),
            ""
        ) { applyPreset(cfg, it) }
    }
    val themeLoadL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri)
    }
    FoldCard("set_themefile", "Bagikan atau muat tema", defaultOpen = false) {
        Hint("Tema berisi warna, mode tema, aksen, gaya ikon, dan pengaturan Cyberpunk. Kirim berkasnya lewat WhatsApp atau lainnya, lalu muat di HP lain.")
        ActionButton("Bagikan tema saya (berkas)", Modifier.fillMaxWidth(), primary = true) { vm.shareTheme() }
        ActionButton("Muat tema dari berkas", Modifier.fillMaxWidth()) { themeLoadL.launch(arrayOf("application/json", "text/plain", "*/*")) }
    }
    FoldCard("set_color", "Warna dan font", "Aksen ${cfg.accent}", defaultOpen = false) {
        ChoiceRow("Mode tema", listOf("amoled" to "AMOLED", "dark" to "Gelap", "light" to "Terang", "terminal" to "Retro Terminal", "paper" to "Kertas"), cfg.theme) { cfg.theme = it }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Warna aksen", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SWATCHES.forEach { c ->
                    val on = cfg.accent.equals(c, ignoreCase = true)
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(parseColor(c))
                            .border(if (on) 3.dp else 1.dp, if (on) Pal.text else Pal.line, CircleShape)
                            .clickable { cfg.accent = c }
                    )
                }
            }
            var hex by remember { mutableStateOf(cfg.accent) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InputBox(hex, { hex = it }, "#RRGGBB", Modifier.weight(1f))
                ActionButton("Terapkan") {
                    if (Regex("#?[0-9A-Fa-f]{6}").matches(hex)) cfg.accent = if (hex.startsWith("#")) hex else "#$hex"
                }
            }
            var picker by remember { mutableStateOf(false) }
            ActionButton(if (picker) "Tutup pemilih warna" else "Pilih warna (color picker)", Modifier.fillMaxWidth()) { picker = !picker }
            if (picker) ColorPickerPanel(cfg.accent) { cfg.accent = it; hex = it }
        }
        ChoiceRow(
            "Font",
            listOf("sans" to "Standar", "serif" to "Serif", "mono" to "Mono", "cursive" to "Tulisan"),
            cfg.font
        ) { cfg.font = it }
    }
    FoldCard("set_bg", "Latar dan kartu", defaultOpen = false) {
        ChoiceRow("Latar", listOf("solid" to "Warna polos", "wallpaper" to "Wallpaper sistem"), cfg.background) { cfg.background = it }
        if (cfg.background == "wallpaper") {
            IntSlider("Redupkan latar", "%", cfg.dim, 0, 90) { cfg.dim = it }
        }
        IntSlider("Sudut kartu", " dp", cfg.radius, 8, 40) { cfg.radius = it }
        IntSlider("Kepekatan kartu", "%", cfg.cardAlpha, 30, 100) { cfg.cardAlpha = it }
    }
}

// ---------------------------------------------------------------- Beranda

@Composable
private fun HomePage(vm: MainVm) {
    val cfg = vm.cfg
    val secs = Layout.parse(cfg.homeSections)
    SwitchRow("Pemutar musik di Beranda", "Widget minimalis dengan spektrum di atas kolom aplikasi (mode Modern). Tampil saat ada musik dari aplikasi pemutar. Butuh akses notifikasi.", cfg.musicWidget) { cfg.musicWidget = it }
    ChoiceRow("Gaya kartu Status HP", STAT_STYLES, cfg.statStyle) { cfg.statStyle = it }
    SwitchRow("Grafik forex di Beranda", "Kartu harga dan grafik mini (emas, BTC, forex, dan lainnya) di atas kolom aplikasi (mode Modern). Butuh internet; data terakhir disimpan untuk saat offline.", cfg.fxOn) { cfg.fxOn = it }
    SwitchRow("Halaman Pasar (geser kanan)", "Geser Beranda ke kanan (mode Modern) untuk kalender ekonomi USD dan berita Bitcoin/Emas. Butuh internet; data terakhir disimpan.", cfg.mktOn) { cfg.mktOn = it }
    val alertCtx = androidx.compose.ui.platform.LocalContext.current
    SwitchRow("Pengingat berita USD berdampak tinggi", "Notifikasi 15 menit sebelum rilis berita USD berdampak tinggi (NFP, CPI, FOMC, dan sejenisnya). Butuh izin notifikasi; jadwal diperbarui tiap launcher dibuka.", cfg.ecoAlert) { cfg.ecoAlert = it; Alerts.reschedule(alertCtx) }
    SwitchRow("Pengingat sesi London dan New York", "Notifikasi 10 menit sebelum sesi London dan New York buka.", cfg.sessAlert) { cfg.sessAlert = it; Alerts.reschedule(alertCtx) }
    SwitchRow("Terjemahkan berita ke Indonesia", "Judul berita berbahasa Inggris diterjemahkan otomatis (Google Translate, butuh internet, hasil disimpan).", cfg.mktTr) { cfg.mktTr = it }
    if (cfg.fxOn) {
        ChoiceRow("Sumber data forex", listOf("biquote" to "Biquote", "deriv" to "Deriv"), cfg.fxSrc) { cfg.fxSrc = it }
        ChoiceRow("Timeframe grafik (24 candle terakhir)", Fx.TFS.map { it.first to it.second }, cfg.fxTf) { cfg.fxTf = it }
        Text("Simbol, pisahkan koma, maksimal 6 (contoh: XAUUSD,BTCUSD,EURUSD). Deriv: tanpa USDIDR; ada ETHUSD dan US30.", color = Pal.sub, fontSize = 12.sp)
        val fxT = remember { mutableStateOf(cfg.fxSyms) }
        InputBox(fxT.value, { fxT.value = it.uppercase(); cfg.fxSyms = it.uppercase() }, "XAUUSD,BTCUSD,EURUSD,USDIDR")
    }
    FoldCard("set_secs", "Bagian Beranda (urutan dan tampil)", defaultOpen = false) {
        secs.forEachIndexed { i, (k, on) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(Layout.NAMES[k] ?: k, color = Pal.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                ActionButton("↑", Modifier.size(width = 44.dp, height = 38.dp), enabled = i > 0) {
                    val l = secs.toMutableList()
                    val t = l[i]; l[i] = l[i - 1]; l[i - 1] = t
                    cfg.homeSections = Layout.join(l)
                }
                Spacer(Modifier.size(6.dp))
                ActionButton("↓", Modifier.size(width = 44.dp, height = 38.dp), enabled = i < secs.size - 1) {
                    val l = secs.toMutableList()
                    val t = l[i]; l[i] = l[i + 1]; l[i + 1] = t
                    cfg.homeSections = Layout.join(l)
                }
                Spacer(Modifier.size(8.dp))
                Switch(
                    checked = on,
                    onCheckedChange = { v ->
                        cfg.homeSections = Layout.join(secs.map { if (it.first == k) Pair(k, v) else it })
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Pal.accent, checkedThumbColor = Pal.onAccent,
                        uncheckedTrackColor = Pal.inset, uncheckedThumbColor = Pal.sub, uncheckedBorderColor = Pal.line
                    )
                )
            }
        }
    }
    FoldCard("set_clock", "Jam dan susunan", defaultOpen = false) {
        ChoiceRow(
            "Gaya jam",
            listOf("large" to "Besar", "small" to "Kecil", "hidden" to "Sembunyi"),
            cfg.clockStyle
        ) { cfg.clockStyle = it }
        SwitchRow("Format 24 jam", null, cfg.clock24) { cfg.clock24 = it }
        SwitchRow("Tampilkan tanggal", null, cfg.showDate) { cfg.showDate = it }
        IntSlider("Kolom aplikasi di Beranda", "", cfg.homeCols, 3, 6) { cfg.homeCols = it }
        SwitchRow("Dock di bawah", "Tahan lama aplikasi lalu pilih Taruh di dock (maks 5)", cfg.dockOn) { cfg.dockOn = it }
    }
    FoldCard("set_widget", "Widget", "${vm.widgetIds.size} widget", defaultOpen = false) {
        val ctx = LocalContext.current
        val ids = vm.widgetIds
        if (ids.isEmpty()) Text("Belum ada widget.", color = Pal.sub, fontSize = 13.sp)
        ids.forEach { id ->
            val label = try {
                WidgetHost.mgr.getAppWidgetInfo(id)?.loadLabel(ctx.packageManager) ?: "Widget $id"
            } catch (e: Exception) {
                "Widget $id"
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = Pal.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                ActionButton("Hapus") { vm.removeWidget(id) }
            }
        }
        ActionButton("Tambah widget", Modifier.fillMaxWidth(), primary = true) { vm.showWidgetPicker = true }
    }
}

// ---------------------------------------------------------------- Ikon

@Composable
private fun IconsPage(vm: MainVm) {
    val cfg = vm.cfg
    FoldCard("set_icon", "Bentuk dan ukuran ikon", cfg.iconShape) {
        ChoiceRow(
            "Bentuk ikon",
            listOf("squircle" to "Squircle", "circle" to "Bulat", "rounded" to "Kotak membulat", "square" to "Kotak", "teardrop" to "Tetesan"),
            cfg.iconShape
        ) { cfg.iconShape = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            vm.apps.take(6).forEach { AppIcon(it, 44.dp, badge = false) }
        }
        IntSlider("Ukuran ikon", " dp", cfg.iconSize, 40, 72) { cfg.iconSize = it }
        SwitchRow("Ikon ubin berwarna", "Ikon jadi ubin gelap berpendar warna aplikasi dengan simbol satu warna (mode Modern). Simbol dari ikon monokrom aplikasi (Android 13+) atau garis neon. Ikon dari paket tidak diubah. Mengalahkan opsi garis neon.", cfg.iconTile) { cfg.iconTile = it }
        if (cfg.iconTile) {
            IntSlider("Warna latar ubin", "%", cfg.tileTint, 5, 50) { cfg.tileTint = it }
            ChoiceRow("Bentuk ubin", listOf("round" to "Kotak membulat", "circle" to "Lingkaran"), cfg.tileShape) { cfg.tileShape = it }
        }
        SwitchRow("Ikon garis neon", "Ubah semua ikon asli jadi garis neon berwarna (mode Modern, cocok di tema gelap). Ikon dari paket tidak diubah. Hasil otomatis, ikon yang penuh detail bisa terlihat ramai.", cfg.iconNeon) { cfg.iconNeon = it }
        if (cfg.iconNeon) {
            IntSlider("Tebal garis", "", cfg.neonThick, 1, 3) { cfg.neonThick = it }
            IntSlider("Cahaya", "%", cfg.neonGlow, 0, 100) { cfg.neonGlow = it }
            ChoiceRow("Warna garis", listOf("auto" to "Warna ikon", "accent" to "Warna aksen"), cfg.neonColor) { cfg.neonColor = it }
        }
        SwitchRow("Tampilkan nama aplikasi", null, cfg.showLabels) { cfg.showLabels = it }
        if (cfg.showLabels) IntSlider("Ukuran teks nama", " sp", cfg.labelSize, 10, 15) { cfg.labelSize = it }
    }
    FoldCard("set_badge", "Badge notifikasi", if (cfg.badgeOn) "Aktif" else "Mati", defaultOpen = false) {
        SwitchRow("Badge notifikasi", "Titik atau angka di ikon aplikasi yang punya notifikasi", cfg.badgeOn) {
            cfg.badgeOn = it
            if (it && !vm.notifAccess) vm.openNotifAccess()
        }
        if (cfg.badgeOn) {
            if (!vm.notifAccess) {
                Text(
                    "Akses notifikasi belum diberikan. Pilih Tweak Launcher di daftar, lalu nyalakan. Jika Android menolak, buka Info aplikasi > menu titik tiga > Izinkan setelan terbatas.",
                    color = Orange, fontSize = 12.sp
                )
                ActionButton("Beri akses notifikasi", Modifier.fillMaxWidth(), primary = true) { vm.openNotifAccess() }
            }
            ChoiceRow("Gaya badge", listOf("count" to "Angka", "dot" to "Titik"), cfg.badgeStyle) { cfg.badgeStyle = it }
            ChoiceRow(
                "Warna badge",
                listOf("FF5252" to "Merah", "accent" to "Aksen", "FFB300" to "Kuning", "4ADE80" to "Hijau", "7DB8FF" to "Biru"),
                cfg.badgeColor
            ) { cfg.badgeColor = it }
            Text("Untuk mematikan badge satu aplikasi, tahan lama aplikasinya lalu pilih Badge.", color = Pal.sub, fontSize = 12.sp)
        }
    }
    FoldCard("set_drawer", "Daftar aplikasi", defaultOpen = false) {
        ChoiceRow("Gaya daftar aplikasi", listOf("list" to "Daftar", "grid" to "Kotak"), cfg.drawerStyle) { cfg.drawerStyle = it }
        if (cfg.drawerStyle == "grid") IntSlider("Kolom daftar", "", cfg.drawerCols, 3, 6) { cfg.drawerCols = it }
        SwitchRow("Tampilkan aplikasi tersembunyi", "Di tab Semua", cfg.showHidden) { cfg.showHidden = it }
    }
    IconPackCard(vm)
    ImportPackCard(vm)
}

// ---------------------------------------------------------------- Gestur

@Composable
private fun GesturePage(vm: MainVm) {
    val cfg = vm.cfg
    SCard {
        Text(
            "Gestur bekerja di area kosong Beranda. Kunci layar dan panel notifikasi butuh Shizuku aktif.",
            color = Pal.sub, fontSize = 12.sp
        )
        ChoiceRow("Geser ke atas", GESTURE_ACTIONS, cfg.gSwipeUp) { cfg.gSwipeUp = it }
        ChoiceRow("Geser ke bawah", GESTURE_ACTIONS, cfg.gSwipeDown) { cfg.gSwipeDown = it }
        ChoiceRow("Geser ke kiri", GESTURE_SIDE, cfg.gSwipeLeft) { cfg.gSwipeLeft = it }
        ChoiceRow("Geser ke kanan", GESTURE_SIDE, cfg.gSwipeRight) { cfg.gSwipeRight = it }
        Hint("Geser kiri dan kanan di Beranda. Tab berikutnya = Perawatan lalu Aplikasi. Kalau arahnya terasa terbalik, tukar pilihan kiri dan kanan. Aksi selain pindah tab hanya berlaku di Beranda; di tab lain geser tetap pindah tab.")
        ChoiceRow("Ketuk dua kali", GESTURE_ACTIONS, cfg.gDouble) { cfg.gDouble = it }
        ChoiceRow("Tahan lama", GESTURE_ACTIONS, cfg.gLong) { cfg.gLong = it }
    }
}

// ---------------------------------------------------------------- Profil

@Composable
private fun ProfilesPage(vm: MainVm) {
    val cfg = vm.cfg
    val profiles = vm.profiles
    profiles.forEachIndexed { i, p ->
        FoldCard("set_prof_${p.id}", p.label.ifBlank { "Profil ${i + 1}" }, "Animasi ${p.anim}x · refresh ${p.refresh}", defaultOpen = false) {
            InputBox(p.label, { v ->
                vm.saveProfiles(profiles.mapIndexed { j, x -> if (j == i) p.copy(label = v) else x })
            }, "Nama profil")
            ChoiceRow(
                "Skala animasi",
                listOf("0" to "Mati", "0.5" to "0.5x", "1" to "1x", "1.5" to "1.5x"),
                p.anim
            ) { k -> vm.saveProfiles(profiles.mapIndexed { j, x -> if (j == i) p.copy(anim = k) else x }) }
            ChoiceRow(
                "Refresh rate",
                listOf("0" to "Bawaan", "60" to "60 Hz", "90" to "90 Hz", "120" to "120 Hz"),
                p.refresh.toString()
            ) { k -> vm.saveProfiles(profiles.mapIndexed { j, x -> if (j == i) p.copy(refresh = k.toInt()) else x }) }
            SwitchRow("Mode hemat daya", null, p.saver) { v ->
                vm.saveProfiles(profiles.mapIndexed { j, x -> if (j == i) p.copy(saver = v) else x })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Terapkan sekarang", Modifier.weight(1f), primary = true) { vm.setProfile(p.id) }
                if (profiles.size > 1) {
                    ActionButton("Hapus") {
                        val rest = profiles.filterIndexed { j, _ -> j != i }
                        vm.saveProfiles(rest)
                        if (cfg.baseProfile == p.id) cfg.baseProfile = rest.first().id
                    }
                }
            }
        }
    }
    if (profiles.size < 6) {
        ActionButton("Tambah profil", Modifier.fillMaxWidth()) {
            vm.saveProfiles(
                profiles + Profile("p" + System.currentTimeMillis(), "Profil ${profiles.size + 1}", "1", 0, false)
            )
        }
    }
    ActionButton("Kembalikan profil bawaan", Modifier.fillMaxWidth()) {
        vm.saveProfiles(ProfileStore.DEFAULT)
        cfg.baseProfile = "normal"
    }
}

// ---------------------------------------------------------------- Otomasi

@Composable
private fun AutomationPage(vm: MainVm) {
    val cfg = vm.cfg
    val profiles = vm.profiles
    val ctxM = LocalContext.current
    val scopeM = rememberCoroutineScope()
    var rev by remember { mutableIntStateOf(0) }
    var secMsg by remember { mutableStateOf("") }
    val secOn = rev >= 0 && Sec.canWriteSecure()
    val sysOn = rev >= 0 && Sec.canWriteSystem()
    val accOn = rev >= 0 && TweakAccess.inst != null
    val admOn = rev >= 0 && LockAdmin.active(ctxM)
    val usageOn = rev >= 0 && Sys.hasUsageAccess(ctxM)
    FoldCard("set_secure", "Mode mandiri (tanpa Shizuku)", if (secOn) "Aktif" else "Belum aktif", defaultOpen = false) {
        Text(if (secOn) "✓ Izin tulis pengaturan sistem: aktif" else "✗ Izin tulis pengaturan sistem: belum", color = if (secOn) Green else Pal.text, fontSize = 13.sp)
        Text(if (sysOn) "✓ Ubah setelan sistem (refresh rate): aktif" else "✗ Ubah setelan sistem (refresh rate): belum", color = if (sysOn) Green else Pal.text, fontSize = 13.sp)
        Text(if (accOn) "✓ Layanan Aksesibilitas: aktif" else "✗ Layanan Aksesibilitas: belum", color = if (accOn) Green else Pal.text, fontSize = 13.sp)
        Text(if (admOn) "✓ Admin perangkat (kunci layar): aktif" else "✗ Admin perangkat (kunci layar): belum", color = if (admOn) Green else Pal.text, fontSize = 13.sp)
        Text(if (usageOn) "✓ Akses penggunaan: aktif" else "✗ Akses penggunaan: belum", color = if (usageOn) Green else Pal.text, fontSize = 13.sp)
        Hint("Mode mandiri membuat sebagian fitur tetap jalan setelah HP restart tanpa menyalakan Shizuku lagi: profil performa (animasi, refresh rate, hemat daya), profil otomatis, dan blok iklan DNS. Izinnya diberikan sekali dan bertahan setelah restart. Yang tetap butuh Shizuku: tidurkan aplikasi, bersihkan cache, optimasi, nyalakan/matikan data, hemat data sistem, resolusi/DPI.")
        ActionButton("Aktifkan lewat Shizuku", Modifier.fillMaxWidth(), primary = true, enabled = !secOn) {
            scopeM.launch {
                secMsg = withContext(Dispatchers.IO) { Sec.grant() }
                rev++
            }
        }
        Text("Atau dari komputer (adb):", color = Pal.sub, fontSize = 12.sp)
        Text("adb shell pm grant ${ctxM.packageName} android.permission.WRITE_SECURE_SETTINGS", color = Pal.text, fontSize = 12.sp)
        ActionButton("Izin ubah setelan sistem", Modifier.fillMaxWidth(), enabled = !sysOn) {
            try {
                ctxM.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${ctxM.packageName}"))
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
            }
        }
        ActionButton("Buka pengaturan Aksesibilitas", Modifier.fillMaxWidth(), enabled = !accOn) {
            try {
                ctxM.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
            }
        }
        Hint("Aksesibilitas hanya dipakai untuk mengunci layar dan membuka panel notifikasi tanpa Shizuku, tidak membaca isi layar. Cari \"Tweak Launcher\" di daftar layanan lalu nyalakan.")
        ActionButton(if (admOn) "Nonaktifkan Admin perangkat" else "Aktifkan Admin perangkat (kunci layar)", Modifier.fillMaxWidth()) {
            if (admOn) {
                LockAdmin.remove(ctxM)
                secMsg = ""
            } else {
                secMsg = LockAdmin.request(ctxM)
            }
            rev++
        }
        if (!admOn) ActionButton("Aktifkan Admin lewat Shizuku", Modifier.fillMaxWidth()) {
            scopeM.launch {
                secMsg = withContext(Dispatchers.IO) { LockAdmin.activateViaShell(ctxM) }
                rev++
            }
        }
        Hint("Admin perangkat hanya memakai kebijakan kunci layar (DevicePolicyManager.lockNow, API resmi Android). Tidak membaca layar. Aplikasi baru bisa dihapus setelah izin ini dinonaktifkan. Bila aplikasi bank bermasalah, pilih metode Shizuku atau matikan izin ini.")
        ChoiceRow("Metode kunci layar (ketuk dua kali)", listOf("auto" to "Otomatis", "admin" to "Admin perangkat", "shizuku" to "Shizuku", "acc" to "Aksesibilitas"), cfg.lockMethod) { cfg.lockMethod = it }
        ActionButton("Periksa ulang", Modifier.fillMaxWidth()) { rev++ }
        if (secMsg.isNotEmpty()) Text(secMsg, color = Pal.sub, fontSize = 12.sp)
    }
    FoldCard("set_autoapp", "Profil otomatis", if (cfg.autoApp) "Aktif" else "Mati", defaultOpen = false) {
        SwitchRow(
            "Profil otomatis per aplikasi",
            "Memantau aplikasi di layar lewat layanan latar. Butuh izin Akses penggunaan dan Shizuku.",
            cfg.autoApp
        ) { vm.setAutoApp(it) }
        Hint("Atur profil tiap aplikasi lewat tahan lama aplikasi, lalu Profil khusus. Aplikasi Boost aktif otomatis memakai profil Boost.")
    }
    FoldCard("set_sched", "Jadwal profil", if (cfg.autoSched) "Aktif" else "Mati", defaultOpen = false) {
        SwitchRow("Jadwal profil", "Contoh: mode Hemat tiap malam. Jadwal menimpa profil manual.", cfg.autoSched) { vm.setAutoSched(it) }
        StepRow(
            "Mulai", fmtTime(cfg.schedStart),
            { cfg.schedStart = (cfg.schedStart - 15).mod(1440) },
            { cfg.schedStart = (cfg.schedStart + 15).mod(1440) }
        )
        StepRow(
            "Selesai", fmtTime(cfg.schedEnd),
            { cfg.schedEnd = (cfg.schedEnd - 15).mod(1440) },
            { cfg.schedEnd = (cfg.schedEnd + 15).mod(1440) }
        )
        ChoiceRow("Profil saat jadwal", profiles.map { it.id to it.label }, cfg.schedProfile) { cfg.schedProfile = it }
    }
    FoldCard("set_overlay", "Overlay monitor", if (cfg.overlayOn) "Aktif" else "Mati", defaultOpen = false) {
        SwitchRow(
            "Overlay monitor",
            "Layar (Hz), RAM, suhu, baterai di atas aplikasi lain. Butuh izin Tampil di atas aplikasi lain.",
            cfg.overlayOn
        ) { vm.setOverlay(it) }
        ChoiceRow(
            "Posisi overlay",
            listOf("topleft" to "Kiri atas", "topright" to "Kanan atas", "botleft" to "Kiri bawah", "botright" to "Kanan bawah"),
            cfg.overlayPos
        ) { cfg.overlayPos = it }
        Text("Isi overlay", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Text("Pilih yang ingin ditampilkan. Kecepatan internet tampil di baris kedua.", color = Pal.sub, fontSize = 12.sp)
        val on = cfg.overlayItems.split(",").filter { it.isNotBlank() }.toSet()
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OVERLAY_ITEMS.forEach { (k, label) ->
                Pill(label, k in on) {
                    val n = if (k in on) on - k else on + k
                    cfg.overlayItems = OVERLAY_ITEMS.keys.filter { it in n }.joinToString(",")
                }
            }
        }
        IntSlider("Kepekatan overlay", "%", cfg.overlayAlpha, 20, 100) { cfg.overlayAlpha = it }
    }
    val ctxC = LocalContext.current
    FoldCard("set_chgvoice", "Suara pengisian daya", if (cfg.chgOn) "Aktif" else "Mati", defaultOpen = false) {
        SwitchRow(
            "Pemberitahuan suara saat mengisi daya",
            "HP berbicara saat charger dipasang dan saat baterai mencapai level pilihan. Berjalan lewat layanan latar.",
            cfg.chgOn
        ) {
            cfg.chgOn = it
            vm.syncService()
        }
        SwitchRow("Saat mulai mengisi", "Ucapkan pesan saat charger dipasang", cfg.chgStart) { cfg.chgStart = it }
        Text("Level baterai yang diumumkan", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        val lv = cfg.chgLevels.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(20, 30, 40, 50, 60, 70, 80, 90, 100).forEach { n ->
                Pill("$n%", n in lv) {
                    val m = if (n in lv) lv - n else lv + n
                    cfg.chgLevels = m.sorted().joinToString(",")
                }
            }
        }
        Text("Pesan saat mulai mengisi", color = Pal.sub, fontSize = 12.sp)
        InputBox(cfg.chgMsgStart, { cfg.chgMsgStart = it }, "mis. Charging started", Modifier.fillMaxWidth())
        Text("Pesan tiap level ({n} diganti angka persen)", color = Pal.sub, fontSize = 12.sp)
        InputBox(cfg.chgMsgLevel, { cfg.chgMsgLevel = it }, "mis. Baterai {n} persen", Modifier.fillMaxWidth())
        Text("Pesan saat 100%", color = Pal.sub, fontSize = 12.sp)
        InputBox(cfg.chgMsgFull, { cfg.chgMsgFull = it }, "mis. Baterai penuh", Modifier.fillMaxWidth())
        ChoiceRow("Bahasa suara", listOf("id" to "Indonesia", "en" to "Inggris"), cfg.chgLang) { cfg.chgLang = it }
        ChoiceRow("Saluran suara", listOf("notif" to "Notifikasi", "media" to "Media"), cfg.chgStream) { cfg.chgStream = it }
        ActionButton("Coba suara", Modifier.fillMaxWidth()) {
            ChargeVoice.speak(ctxC, cfg.chgMsgLevel.replace("{n}", "60"), cfg.chgLang, cfg.chgStream == "notif")
        }
        Hint("Pilih bahasa Inggris untuk pesan berbahasa Inggris seperti \"Charging started\". Saluran Notifikasi mengikuti volume notifikasi dan mode senyap, saluran Media mengikuti volume media. Suara memakai mesin suara HP; pastikan paket suara bahasa itu terpasang. Level hanya diumumkan saat sedang mengisi dan saat angka naik.")
    }
    val rules = Store.map(cfg.appProfilesJson)
    FoldCard("set_rules", "Aplikasi dengan profil khusus", "${rules.size} aplikasi", defaultOpen = false) {
        if (rules.isEmpty()) Text("Belum ada.", color = Pal.sub, fontSize = 13.sp)
        rules.forEach { (pkg, pid) ->
            val name = vm.apps.firstOrNull { it.pkg == pkg }?.label ?: pkg
            val pn = profiles.firstOrNull { it.id == pid }?.label ?: pid
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, color = Pal.text, fontSize = 15.sp)
                    Text(pn, color = Pal.sub, fontSize = 12.sp)
                }
                ActionButton("Hapus") { vm.setAppProfile(pkg, null) }
            }
        }
    }
}

// ---------------------------------------------------------------- Layar

@Composable
private fun DisplayPage(vm: MainVm) {
    LaunchedEffect(Unit) { vm.refreshDisplay() }
    val d = vm.display
    val ok = vm.shizuku == ShizukuState.READY && d.curDpi > 0
    FoldCard("set_dstat", "Status layar", "${d.curDpi} dpi") {
        if (vm.shizuku != ShizukuState.READY) {
            Text("Butuh Shizuku aktif.", color = Orange, fontSize = 13.sp)
        }
        Text(
            "Saat ini: ${d.curSize.ifEmpty { "-" }}  •  ${d.curDpi} dpi",
            color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium
        )
        Hint("Setelah diubah, akan muncul konfirmasi 15 detik. Jika tidak dikonfirmasi, pengaturan kembali otomatis, jadi aman jika layar jadi sulit dipakai.")
    }
    FoldCard("set_dpi", "DPI", "${d.curDpi}", defaultOpen = false) {
        StepRow(
            "DPI", "${d.curDpi}",
            { if (ok) vm.setDensity(d.curDpi - 20) },
            { if (ok) vm.setDensity(d.curDpi + 20) }
        )
        ActionButton("Reset DPI", Modifier.fillMaxWidth(), enabled = ok) { vm.resetDensity() }
    }
    FoldCard("set_res", "Resolusi", defaultOpen = false) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(100, 85, 75, 60).forEach { pct ->
                ActionButton("$pct%", Modifier.weight(1f), enabled = ok && d.physSize.isNotEmpty()) { vm.setScale(pct) }
            }
        }
        Text("Resolusi lebih rendah membuat GPU lebih ringan.", color = Pal.sub, fontSize = 12.sp)
        ActionButton("Reset resolusi", Modifier.fillMaxWidth(), enabled = ok) { vm.resetSize() }
    }
}

// ---------------------------------------------------------------- Alat

@Composable
private fun ToolsPage(vm: MainVm) {
    val sleeping = vm.sleeping
    FoldCard("set_maint", "Pemeliharaan (butuh Shizuku)") {
        ActionButton("Bersihkan cache semua aplikasi", Modifier.fillMaxWidth()) {
            vm.runTool("Membersihkan cache") { Tweaks.trimCaches() }
        }
        ActionButton("Jalankan optimasi aplikasi (dexopt)", Modifier.fillMaxWidth()) {
            vm.runTool("Menjalankan optimasi") { Tweaks.dexoptAll() }
        }
    }
    FoldCard("set_sleep", "Tidurkan aplikasi jarang dipakai", "${sleeping.size} tertidur", defaultOpen = false) {
        Hint("Aplikasi yang ditidurkan dihentikan dan dilarang jalan di latar. Dibangunkan otomatis saat dibuka dari launcher. Aplikasi sistem tidak ikut.")
        ActionButton("Cari yang tidak dipakai 14 hari", Modifier.fillMaxWidth()) { vm.loadUnused(14) }
        if (vm.unused.isNotEmpty()) {
            Text(
                vm.unused.take(8).joinToString(", ") { it.label } + if (vm.unused.size > 8) ", ..." else "",
                color = Pal.soft, fontSize = 13.sp
            )
            ActionButton("Tidurkan semua (${vm.unused.size})", Modifier.fillMaxWidth(), primary = true) {
                vm.sleepAll(vm.unused)
            }
        }
        Text("Sedang tertidur: ${sleeping.size} aplikasi", color = Pal.soft, fontSize = 13.sp)
        ActionButton("Bangunkan semua", Modifier.fillMaxWidth(), enabled = sleeping.isNotEmpty()) { vm.wakeAll() }
    }
}

// ---------------------------------------------------------------- Cadangan

@Composable
private fun BackupPage(vm: MainVm) {
    val exportL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportTo(uri)
    }
    val importL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri)
    }
    SCard {
        Hint("Cadangan berisi semua tampilan, profil, folder, game, dan aturan. Widget tidak ikut karena terikat pada HP ini.")
        ActionButton("Ekspor pengaturan", Modifier.fillMaxWidth(), primary = true) {
            exportL.launch("tweak-launcher-backup.json")
        }
        ActionButton("Impor pengaturan", Modifier.fillMaxWidth()) {
            importL.launch(arrayOf("application/json", "text/plain", "*/*"))
        }
    }
}

// ---------------------------------------------------------------- Folder Game

@Composable
private fun GamePage(vm: MainVm) {
    val cfg = vm.cfg
    val chosen = Sys.list(cfg.gameApps).toSet()
    val apps = remember(vm.apps) { vm.apps.sortedWith(compareByDescending<AppItem> { it.gameCat }.thenBy { it.label.lowercase() }) }
    FoldCard("set_gamebuiltin", "Game bawaan", "Minesweeper dan Solitaire") {
        Text("Minesweeper dan Solitaire selalu ada di folder Game (Start > Game) untuk mode Windows 95 dan XP. Jendelanya mengambang dan bisa digeser dengan menahan bar judul.", color = Pal.sub, fontSize = 12.sp)
    }
    FoldCard("set_gameapps", "Game Anda di folder Game", "${chosen.size} dipilih") {
        Hint("Centang aplikasi yang mau muncul di folder Game, di bawah Minesweeper dan Solitaire. Aplikasi yang terdeteksi sebagai game ada di urutan atas.")
        apps.forEach { a ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    val n = if (a.pkg in chosen) chosen - a.pkg else chosen + a.pkg
                    cfg.gameApps = Sys.join(n)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppIcon(a, 28.dp, badge = false)
                Text(a.label, color = Pal.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                androidx.compose.material3.Checkbox(
                    checked = a.pkg in chosen,
                    onCheckedChange = null
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Layar kunci

@Composable
private fun LockPage(vm: MainVm) {
    val cfg = vm.cfg
    val ctx = LocalContext.current
    val overlayOk = android.provider.Settings.canDrawOverlays(ctx)
    FoldCard("set_lock", "Layar kunci launcher", if (cfg.lockOn) "Aktif" else "Mati") {
        SwitchRow("Layar kunci launcher", "Gaya mengikuti mode: Windows 95, XP, PDA, Mac (mode lain memakai Windows 95)", cfg.lockOn) { vm.setLock(it) }
        Hint("Ini lapisan tampilan, bukan pengganti kunci HP. Setelah menekan OK, lockscreen asli (PIN, pola, sidik jari) tetap muncul, jadi keamanan tidak berkurang. Butuh izin tampil di atas aplikasi lain, atau Shizuku aktif. Matikan saklar ini kapan saja untuk kembali ke lockscreen biasa.")
        Text(
            if (overlayOk) "Izin tampil di atas aplikasi lain: aktif" else "Izin tampil di atas aplikasi lain: belum (Shizuku bisa menggantikan)",
            color = if (overlayOk) Pal.sub else Orange, fontSize = 12.sp
        )
        if (!overlayOk) {
            ActionButton("Beri izin", Modifier.fillMaxWidth()) {
                vm.openOverlayPermission()
            }
        }
        ActionButton("Coba sekarang", Modifier.fillMaxWidth(), primary = true) { LockLauncher.preview(ctx) }
    }
}

// ---------------------------------------------------------------- Pembaruan

@Composable
private fun UpdatePage(vm: MainVm) {
    val cfg = vm.cfg
    val u = vm.update
    SCard {
        Text("Versi terpasang: ${BuildConfig.VERSION_NAME}", color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        SwitchRow("Periksa otomatis", "Sekali tiap 12 jam saat launcher dibuka", cfg.autoUpdate) { cfg.autoUpdate = it }
        ActionButton("Periksa pembaruan", Modifier.fillMaxWidth(), primary = true, enabled = !vm.checking) {
            vm.checkUpdate(true)
        }
        if (vm.updateStatus.isNotEmpty()) Text(vm.updateStatus, color = Pal.soft, fontSize = 13.sp)
        if (u != null) {
            if (u.notes.isNotBlank()) Text(u.notes, color = Pal.sub, fontSize = 12.sp)
            if (vm.downloading) LinearProgressIndicator(progress = { vm.progress }, color = Pal.accent, trackColor = Pal.line)
            ActionButton(
                if (vm.downloaded != null) "Pasang sekarang" else "Unduh dan pasang",
                Modifier.fillMaxWidth(),
                primary = true,
                enabled = !vm.downloading
            ) { if (vm.downloaded != null) vm.installUpdate() else vm.downloadUpdate() }
        }
    }
    SCard {
        Hint("Pembaruan diambil dari GitHub Releases repo ${Updater.REPO}. Repo harus publik, dan APK baru dibuat otomatis setiap ada perubahan kode.")
    }
}

// ---------------------------------------------------------------- Tentang

@Composable
private fun AboutPage(vm: MainVm) {
    SCard {
        Text("Tweak Launcher", color = Pal.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Versi ${BuildConfig.VERSION_NAME}", color = Pal.soft, fontSize = 14.sp)
        Text("Dibuat oleh Mohammad Fauzi", color = Pal.soft, fontSize = 14.sp)
        Text(
            "Shizuku: " + when (vm.shizuku) {
                ShizukuState.READY -> "aktif"
                ShizukuState.NEED_PERM -> "belum diberi izin"
                ShizukuState.OFF -> "belum berjalan"
            },
            color = Pal.sub, fontSize = 13.sp
        )
    }
}
