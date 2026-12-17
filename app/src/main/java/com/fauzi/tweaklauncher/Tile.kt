package com.fauzi.tweaklauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Ikon "ubin berwarna": kotak gelap berpendar warna dominan ikon, dengan simbol aplikasi satu warna di tengah.
 * Simbol dari ikon monokrom bawaan aplikasi (Android 13+) bila ada, kalau tidak dari garis neon ikon asli.
 */
object Tile {
    private const val N = 128
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    @Composable
    fun rememberTile(app: AppItem, cfg: Cfg): ImageBitmap? {
        val ctx = LocalContext.current.applicationContext
        val key = "${app.pkg}|${cfg.tileTint}|${cfg.tileShape}|${cfg.accent}"
        val st = produceState<ImageBitmap?>(cache[key], key) {
            if (value == null) {
                value = withContext(Dispatchers.Default) {
                    try {
                        make(ctx, app, cfg).asImageBitmap().also { cache[key] = it }
                    } catch (e: Throwable) {
                        null
                    }
                }
            }
        }
        return st.value
    }

    /** Warna dominan: hue terbanyak di piksel yang cukup jenuh. Abu-abu/putih -> null. */
    private fun dominant(src: Bitmap): Int? {
        val b = Bitmap.createScaledBitmap(src, 48, 48, true)
        val px = IntArray(48 * 48)
        b.getPixels(px, 0, 48, 0, 0, 48, 48)
        val w = FloatArray(12)
        val r = FloatArray(12)
        val g = FloatArray(12)
        val bl = FloatArray(12)
        val hsv = FloatArray(3)
        for (p in px) {
            if (AColor.alpha(p) < 200) continue
            AColor.colorToHSV(p, hsv)
            if (hsv[1] < 0.28f || hsv[2] < 0.3f) continue
            val bin = (hsv[0] / 30f).toInt().coerceIn(0, 11)
            val wt = hsv[1] * hsv[2]
            w[bin] += wt
            r[bin] += AColor.red(p) * wt
            g[bin] += AColor.green(p) * wt
            bl[bin] += AColor.blue(p) * wt
        }
        var best = -1
        var bw = 0f
        for (i in 0 until 12) if (w[i] > bw) { bw = w[i]; best = i }
        if (best < 0 || bw < 1.5f) return null
        return AColor.rgb((r[best] / bw).toInt(), (g[best] / bw).toInt(), (bl[best] / bw).toInt())
    }

    private fun opaqueRatio(b: Bitmap): Float {
        val px = IntArray(b.width * b.height)
        b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        var n = 0
        for (p in px) if (AColor.alpha(p) > 40) n++
        return n.toFloat() / px.size
    }

    private fun mono(ctx: Context, pkg: String): Bitmap? {
        if (Build.VERSION.SDK_INT < 33) return null
        return try {
            val d = ctx.packageManager.getApplicationIcon(pkg) as? AdaptiveIconDrawable ?: return null
            val m = d.monochrome ?: return null
            val s = 432
            val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            m.setBounds(0, 0, s, s)
            m.draw(Canvas(bmp))
            val off = s * 18 / 108
            val sz = s * 72 / 108
            val crop = Bitmap.createBitmap(bmp, off, off, sz, sz)
            val ratio = opaqueRatio(crop)
            if (ratio < 0.03f || ratio > 0.85f) null else crop
        } catch (e: Throwable) {
            null
        }
    }

    private fun make(ctx: Context, app: AppItem, cfg: Cfg): Bitmap {
        val src0 = app.icon.asAndroidBitmap()
        val src = if (src0.config == Bitmap.Config.ARGB_8888) src0 else src0.copy(Bitmap.Config.ARGB_8888, false)
        val accent = runCatching { AColor.parseColor(cfg.accent) }.getOrDefault(0xFF4F8CFF.toInt())
        val dom = dominant(src) ?: accent
        val hsv = FloatArray(3)
        AColor.colorToHSV(dom, hsv)
        val glyphColor = AColor.HSVToColor(floatArrayOf(hsv[0], hsv[1].coerceIn(0.35f, 0.85f), 1f))
        val bgTint = AColor.HSVToColor(floatArrayOf(hsv[0], hsv[1].coerceIn(0.45f, 0.9f), 0.75f))
        val base = AColor.rgb(18, 20, 26)
        val t = (cfg.tileTint / 100f).coerceIn(0.05f, 0.6f)
        val bg = AColor.rgb(
            (AColor.red(base) * (1 - t) + AColor.red(bgTint) * t).toInt(),
            (AColor.green(base) * (1 - t) + AColor.green(bgTint) * t).toInt(),
            (AColor.blue(base) * (1 - t) + AColor.blue(bgTint) * t).toInt()
        )

        val out = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = bg
        val rect = RectF(2f, 2f, N - 2f, N - 2f)
        if (cfg.tileShape == "circle") c.drawOval(rect, p) else c.drawRoundRect(rect, N * 0.28f, N * 0.28f, p)

        // Simbol: ikon monokrom bawaan, kalau tidak ada pakai garis neon ikon asli, terakhir ikon asli diperkecil.
        val glyph: Bitmap = mono(ctx, app.pkg)
            ?: try {
                val line = Neon.make(Bitmap.createScaledBitmap(src, N, N, true), 2, 0, null)
                if (opaqueRatio(line) in 0.02f..0.9f) line else src
            } catch (e: Throwable) {
                src
            }
        val usedOriginal = glyph === src
        val gp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (!usedOriginal) gp.colorFilter = PorterDuffColorFilter(glyphColor, PorterDuff.Mode.SRC_IN) as ColorFilter
        val gs = N * 0.56f
        val dst = RectF((N - gs) / 2, (N - gs) / 2, (N + gs) / 2, (N + gs) / 2)
        c.drawBitmap(glyph, null, dst, gp)
        return out
    }
}
