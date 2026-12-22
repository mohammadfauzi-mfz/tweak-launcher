package com.fauzi.tweaklauncher

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import kotlin.reflect.KProperty

/** Satu pengaturan yang tersimpan di SharedPreferences dan bisa diamati Compose. */
class Setting<T : Any>(
    private val sp: SharedPreferences,
    private val key: String,
    private val def: T
) {
    private var state by mutableStateOf(load())

    operator fun getValue(thisRef: Any?, property: KProperty<*>): T = state

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        state = value
        save(value)
    }

    fun reload() {
        state = load()
    }

    @Suppress("UNCHECKED_CAST")
    private fun load(): T = try {
        when (def) {
            is Boolean -> sp.getBoolean(key, def)
            is Int -> sp.getInt(key, def)
            is Float -> sp.getFloat(key, def)
            is String -> sp.getString(key, def) ?: def
            else -> def
        } as T
    } catch (e: Exception) {
        def
    }

    private fun save(v: T) {
        val e = sp.edit()
        when (v) {
            is Boolean -> e.putBoolean(key, v)
            is Int -> e.putInt(key, v)
            is Float -> e.putFloat(key, v)
            is String -> e.putString(key, v)
        }
        e.apply()
    }
}

/** Seluruh pengaturan launcher. Dipakai bersama oleh UI dan layanan latar. */
class Cfg(ctx: Context) {
    init {
        Sec.init(ctx)
    }

    val sp: SharedPreferences = ctx.getSharedPreferences("tweak", Context.MODE_PRIVATE)
    private val all = mutableListOf<Setting<*>>()

    private fun <T : Any> s(key: String, def: T): Setting<T> = Setting(sp, key, def).also { all += it }

    private var aiKey = "\u0000"
    private var aiMap: Map<String, String> = emptyMap()
    private var siKey = "\u0000"
    private var siMap: Map<String, String> = emptyMap()

    /** Ikon paket yang dipilih untuk satu aplikasi, atau null jika memakai ikon asli. */
    fun appIcon(pkg: String): String? {
        val j = appIconsJson
        if (j != aiKey) {
            aiKey = j
            aiMap = Store.map(j)
        }
        return aiMap[pkg]
    }

    /** Ikon paket untuk satu ikon sistem launcher, atau null jika memakai gambar bawaan. */
    fun sysIcon(slot: String): String? {
        val j = sysIconsJson
        if (j != siKey) {
            siKey = j
            siMap = Store.map(j)
        }
        return siMap[slot]
    }

    fun reload() {
        all.forEach { it.reload() }
    }

    // ---- Tampilan ----
    var uiMode by s("uiMode", "modern")
    var pdaMono by s("pdaMono", true)
    var appIconsJson by s("appIconsJ", "{}")
    var sysIconsJson by s("sysIconsJ", "{}")
    var packGray by s("packGray", false)
    var iconNeon by s("iconNeon", false)
    var statStyle by s("statStyle", "bar")
    var iconTile by s("iconTile", false)
    var tileTint by s("tileTint", 22)
    var tileShape by s("tileShape", "round")
    var neonThick by s("neonThick", 2)
    var neonGlow by s("neonGlow", 60)
    var neonColor by s("neonColor", "auto")
    var adsDnsOn by s("adsDnsOn", false)
    var adsProvider by s("adsProv", "adguard")
    var adsCustom by s("adsCustom", "")
    var careFold by s("careFold", "")
    var lockOn by s("lockOn", false)
    var lockMethod by s("lockMethod", "auto")
    var gameApps by s("gameApps", "")
    var hud by s("hud", false)
    var cyber by s("cyber", false)
    var cyberFx by s("cyberFx", true)
    var cyberPal by s("cyberPal", "accent")
    var musicWidget by s("musicWidget", true)
    var fxOn by s("fxOn", true)
    var fxSrc by s("fxSrc", "biquote")
    var fxTf by s("fxTf", "1h")
    var mktOn by s("mktOn", true)
    var ecoAlert by s("ecoAlert", false)
    var sessAlert by s("sessAlert", false)
    var mktTr by s("mktTr", true)
    var fxSyms by s("fxSyms", Fx.DEFAULT)
    var hudName by s("hudName", "")
    var jvOn by s("jvOn", true)
    var jvAi by s("jvAi", false)
    var jvKey by s("jvKey", "")
    var jvModel by s("jvModel", "gemini-2.5-flash")
    var jvSpeak by s("jvSpeak", true)
    var jvOffline by s("jvOffline", true)
    var jvAlert by s("jvAlert", true)
    var jvBrief by s("jvBrief", true)
    var jvBriefDay by s("jvBriefDay", "")
    var adsPrevMode by s("adsPrevMode", "")
    var adsPrevHost by s("adsPrevHost", "")
    var fwOn by s("fwOn", false)
    var fwEngine by s("fwEngine", "vpn")
    var fwAppliedCsv by s("fwApplied", "")
    var fwJson by s("fwJ", "{}")
    var wpAccent by s("wpAccent", "1BA1E2")
    var wpLight by s("wpLight", false)
    var wpLine by s("wpLine", "off")
    var wpOrder by s("wpOrder", "")
    var wpSizes by s("wpSizes", "{}")
    var wpSym by s("wpSym", "")
    var wp95 by s("wp95", "")
    var deskOrder by s("deskOrder", "")
    var wpXp by s("wpXp", "")
    var dosColor by s("dosColor", "green")
    var theme by s("theme", "amoled")
    var accent by s("accent", "#C6F432")
    var iconShape by s("iconShape", "squircle")
    var iconSize by s("iconSize", 56)
    var radius by s("radius", 28)
    var cardAlpha by s("cardAlpha", 100)
    var font by s("font", "sans")
    var background by s("bg", "solid")
    var dim by s("dim", 40)

    // ---- Beranda ----
    var clockStyle by s("clockStyle", "large")
    var clock24 by s("clock24", true)
    var showDate by s("showDate", true)
    var homeCols by s("homeCols", 4)
    var badgeOn by s("badgeOn", false)
    var badgeStyle by s("badgeStyle", "count")
    var badgeColor by s("badgeColor", "FF5252")
    var badgeOffCsv by s("badgeOff", "")
    var showLabels by s("showLabels", true)
    var labelSize by s("labelSize", 12)
    var homeSections by s("homeSections", "clock,profile,stats,apps,widgets")
    var dockOn by s("dockOn", true)

    // ---- Daftar aplikasi ----
    var drawerStyle by s("drawerStyle", "list")
    var drawerCols by s("drawerCols", 4)
    var showHidden by s("showHidden", false)

    // ---- Gestur ----
    var gSwipeUp by s("gSwipeUp", "drawer")
    var gSwipeDown by s("gSwipeDown", "notif")
    var gDouble by s("gDouble", "lock")
    var gLong by s("gLong", "settings")
    var gSwipeLeft by s("gSwipeLeft", "tabnext")
    var gSwipeRight by s("gSwipeRight", "tabprev")

    // ---- Otomasi dan overlay ----
    var autoApp by s("autoApp", false)
    var autoSched by s("autoSched", false)
    var schedStart by s("schedStart", 22 * 60)
    var schedEnd by s("schedEnd", 6 * 60)
    var schedProfile by s("schedProfile", "hemat")
    var overlayOn by s("overlayOn", false)
    var overlayPos by s("overlayPos", "topright")
    var overlayAlpha by s("overlayAlpha", 80)
    var overlayNet by s("overlayNet", true)
    var wifiLow by s("wifiLow", false)
    var overlayItems by s("overlayItems", "hz,ram,temp,bat,net")
    var chgOn by s("chgOn", false)
    var chgStart by s("chgStart", true)
    var chgLevels by s("chgLevels", "60,80,100")
    var chgMsgStart by s("chgMsgStart", "Pengisian daya dimulai")
    var chgMsgLevel by s("chgMsgLevel", "Baterai {n} persen")
    var chgMsgFull by s("chgMsgFull", "Baterai penuh, silakan cabut charger")
    var chgLang by s("chgLang", "id")
    var chgStream by s("chgStream", "notif")

    // ---- Pembaruan ----
    var autoUpdate by s("autoUpdate", true)
    var lastUpdateCheck by s("lastUpdateCheck", "0")
    var askedNotif by s("askedNotif", false)

    // ---- Data (daftar disimpan sebagai teks) ----
    var baseProfile by s("profile", "normal")
    private val appliedS = s("applied", "normal")
    var applied by appliedS
    var lastGame by s("lastGame", "")
    var gamesInit by s("gamesInit", false)
    var gamesCsv by s("gamesL", "")
    var boostOffCsv by s("boostOffL", "")
    var pinnedCsv by s("pinned", "")
    var dockCsv by s("dockL", "")
    var hiddenCsv by s("hiddenL", "")
    var sleepingCsv by s("sleepingL", "")
    var widgetsCsv by s("widgetsL", "")
    var foldersJson by s("foldersJ", "{}")
    var groupsJson by s("groupsJ", "{}")
    var tabOrderCsv by s("tabOrder", "")
    var tabHiddenCsv by s("tabHidden", "")
    var appProfilesJson by s("appProfilesJ", "{}")
    var profilesJson by s("profilesJ", "")

    /** Apakah layanan latar perlu berjalan. */
    fun bgNeeded(): Boolean = overlayOn || autoApp || autoSched || chgOn || wifiLow

    /** Dipanggil VM untuk menyamakan profil yang sedang aktif jika diubah oleh layanan latar. */
    fun syncApplied() {
        appliedS.reload()
    }

    /** Profil yang harus dipakai untuk aplikasi ini, atau null jika tidak ada aturan khusus. */
    fun ruleFor(pkg: String): String? {
        Store.map(appProfilesJson)[pkg]?.let { return it }
        if (pkg in Sys.list(gamesCsv) && pkg !in Sys.list(boostOffCsv)) return "game"
        return null
    }
}

/** Pembantu baca-tulis JSON sederhana. */
object Store {
    fun map(json: String): LinkedHashMap<String, String> {
        val m = LinkedHashMap<String, String>()
        try {
            val o = JSONObject(if (json.isBlank()) "{}" else json)
            for (k in o.keys()) m[k] = o.getString(k)
        } catch (e: Exception) {
        }
        return m
    }

    fun mapJson(m: Map<String, String>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        return o.toString()
    }

    fun folders(json: String): LinkedHashMap<String, List<String>> {
        val m = LinkedHashMap<String, List<String>>()
        try {
            val o = JSONObject(if (json.isBlank()) "{}" else json)
            for (k in o.keys()) {
                val a = o.getJSONArray(k)
                m[k] = List(a.length()) { i -> a.getString(i) }
            }
        } catch (e: Exception) {
        }
        return m
    }

    fun foldersJson(m: Map<String, List<String>>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, JSONArray(v)) }
        return o.toString()
    }
}

/** Susunan bagian Beranda: urutan dan apakah aktif. Format teks: "clock,!stats,apps". */
object Layout {
    val NAMES = linkedMapOf(
        "clock" to "Jam dan tanggal",
        "profile" to "Kartu profil",
        "stats" to "Statistik",
        "fx" to "Grafik forex",
        "music" to "Pemutar musik",
        "apps" to "Aplikasi",
        "widgets" to "Widget"
    )

    fun parse(s: String): List<Pair<String, Boolean>> {
        val out = mutableListOf<Pair<String, Boolean>>()
        s.split(",").filter { it.isNotBlank() }.forEach { t ->
            val on = !t.startsWith("!")
            val k = t.removePrefix("!")
            if (k in NAMES && out.none { it.first == k }) out.add(Pair(k, on))
        }
        NAMES.keys.forEach { k ->
            if (out.none { it.first == k }) {
                // Bagian baru (forex, musik) muncul tepat di atas Aplikasi, seperti posisi sebelumnya.
                val at = if (k == "fx" || k == "music") out.indexOfFirst { it.first == "apps" } else -1
                if (at >= 0) out.add(at, Pair(k, true)) else out.add(Pair(k, true))
            }
        }
        return out
    }

    fun join(l: List<Pair<String, Boolean>>): String =
        l.joinToString(",") { (if (it.second) "" else "!") + it.first }
}

val GESTURE_ACTIONS = listOf(
    "none" to "Tidak ada",
    "drawer" to "Daftar aplikasi",
    "care" to "Perawatan",
    "notif" to "Panel notifikasi",
    "lock" to "Kunci layar",
    "settings" to "Setelan launcher",
    "cycle" to "Ganti profil berikutnya"
)

/** Pilihan untuk geser kiri dan kanan: ditambah pindah tab. */
val GESTURE_SIDE = listOf("tabnext" to "Tab berikutnya", "tabprev" to "Tab sebelumnya") + GESTURE_ACTIONS

/** Pilihan isi overlay monitor: kunci -> nama. */
val OVERLAY_ITEMS = linkedMapOf(
    "clock" to "Jam",
    "hz" to "Layar (Hz)",
    "ram" to "RAM",
    "temp" to "Suhu",
    "bat" to "Baterai",
    "storage" to "Penyimpanan",
    "net" to "Kecepatan internet"
)
