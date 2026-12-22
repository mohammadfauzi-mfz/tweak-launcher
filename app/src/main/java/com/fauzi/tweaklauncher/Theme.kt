package com.fauzi.tweaklauncher

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Warna semantik yang tidak ikut berubah dengan tema. */
val Green = Color(0xFF4ADE80)
val Orange = Color(0xFFFF9F5A)
val Blue = Color(0xFF7DB8FF)
val Red = Color(0xFFFF6B6B)

data class Palette(
    val bg: Color,
    val card: Color,
    val inset: Color,
    val line: Color,
    val text: Color,
    val soft: Color,
    val sub: Color,
    val accent: Color,
    val onAccent: Color,
    val radius: Dp,
    val dark: Boolean,
    val wallpaper: Boolean,
    val accent2: Color = accent,
    val cyber: Boolean = false
)

fun parseColor(hex: String, fallback: Color = Color(0xFFC6F432)): Color = try {
    Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
} catch (e: Exception) {
    fallback
}

fun buildPalette(theme: String, accentHex: String, radius: Int, cardAlpha: Int, wallpaper: Boolean): Palette {
    val a = parseColor(accentHex)
    val onA = if (a.luminance() > 0.5f) Color(0xFF0A0B0F) else Color.White
    val alpha = cardAlpha.coerceIn(20, 100) / 100f
    val r = radius.coerceIn(6, 44).dp
    return when (theme) {
        "light" -> Palette(
            bg = Color(0xFFF4F5F8), card = Color.White.copy(alpha = alpha), inset = Color(0xFFEDEFF3),
            line = Color(0xFFDCE0E8), text = Color(0xFF12141A), soft = Color(0xFF3A4150), sub = Color(0xFF5C6577),
            accent = a, onAccent = onA, radius = r, dark = false, wallpaper = wallpaper
        )
        "terminal" -> Palette(
            bg = Color(0xFF000000), card = Color(0xFF040A05).copy(alpha = alpha), inset = Color(0xFF000000),
            line = Color(0xFF1F6B31), text = Color(0xFF33FF66), soft = Color(0xFF2BD65A), sub = Color(0xFF1E9E43),
            accent = Color(0xFF33FF66), onAccent = Color(0xFF000000), radius = 4.dp, dark = true, wallpaper = wallpaper
        )
        "paper" -> Palette(
            bg = Color(0xFFF3EBDD), card = Color(0xFFFBF6EA).copy(alpha = alpha), inset = Color(0xFFEFE5D2),
            line = Color(0xFFD8CBB0), text = Color(0xFF2B2118), soft = Color(0xFF4A3B2C), sub = Color(0xFF7A6A55),
            accent = a, onAccent = onA, radius = r, dark = false, wallpaper = wallpaper
        )
        "dark" -> Palette(
            bg = Color(0xFF14161B), card = Color(0xFF1F222A).copy(alpha = alpha), inset = Color(0xFF171A20),
            line = Color(0xFF2E323C), text = Color(0xFFF2F4F8), soft = Color(0xFFC7CDD8), sub = Color(0xFF9AA3B2),
            accent = a, onAccent = onA, radius = r, dark = true, wallpaper = wallpaper
        )
        else -> Palette(
            bg = Color(0xFF000000), card = Color(0xFF111318).copy(alpha = alpha), inset = Color(0xFF08090C),
            line = Color(0xFF22262F), text = Color(0xFFF2F4F8), soft = Color(0xFFC7CDD8), sub = Color(0xFF9AA3B2),
            accent = a, onAccent = onA, radius = r, dark = true, wallpaper = wallpaper
        )
    }
}

/** Palet layar LCD PDA (abu-hijau) dengan bar judul biru tua ala Pocket PC. */
fun pdaPalette() = Palette(
    bg = Color(0xFFC5CFA8), card = Color(0xFFB8C49A), inset = Color(0xFFABB88C),
    line = Color(0xFF3A4528), text = Color(0xFF1A2112), soft = Color(0xFF263019), sub = Color(0xFF47552F),
    accent = Color(0xFF1F2F6B), onAccent = Color(0xFFE6ECCB), radius = 3.dp, dark = false, wallpaper = false
)

/** Palet Windows 95: desktop teal, jendela abu-abu, bar judul biru tua. */
fun win95Palette() = Palette(
    bg = Color(0xFF008080), card = Color(0xFFC0C0C0), inset = Color(0xFFFFFFFF),
    line = Color(0xFF808080), text = Color(0xFF000000), soft = Color(0xFF1A1A1A), sub = Color(0xFF404040),
    accent = Color(0xFF000080), onAccent = Color(0xFFFFFFFF), radius = 0.dp, dark = false, wallpaper = false
)

/** Palet Windows XP (Luna): jendela krem, aksen biru XP. */
fun xpPalette() = Palette(
    bg = Color(0xFF2B6FDC), card = Color(0xFFECE9D8), inset = Color(0xFFFFFFFF),
    line = Color(0xFF7F9DB9), text = Color(0xFF000000), soft = Color(0xFF1A1A1A), sub = Color(0xFF404040),
    accent = Color(0xFF0A5FE0), onAccent = Color(0xFFFFFFFF), radius = 4.dp, dark = false, wallpaper = false
)

/** Palet terminal DOS: latar hitam, teks satu warna (hijau, abu-abu, atau amber). */
fun dosPalette(color: String): Palette {
    val fg = when (color) {
        "amber" -> Color(0xFFFFB000)
        "gray" -> Color(0xFFC8C8C8)
        else -> Color(0xFF33FF66)
    }
    return Palette(
        bg = Color(0xFF000000), card = Color(0xFF0A0A0A), inset = Color(0xFF000000),
        line = fg.copy(alpha = 0.45f), text = fg, soft = fg, sub = fg.copy(alpha = 0.65f),
        accent = fg, onAccent = Color(0xFF000000), radius = 0.dp, dark = true, wallpaper = false
    )
}

/** Palet Mac OS klasik (System 7 / Mac OS 8): abu-abu platinum, hitam putih. */
fun macPalette() = Palette(
    bg = Color(0xFFA6A6A6), card = Color(0xFFDDDDDD), inset = Color(0xFFFFFFFF),
    line = Color(0xFF000000), text = Color(0xFF000000), soft = Color(0xFF1A1A1A), sub = Color(0xFF4D4D4D),
    accent = Color(0xFF000000), onAccent = Color(0xFFFFFFFF), radius = 3.dp, dark = false, wallpaper = false
)

val CYBER_PALS = listOf(
    "accent" to "Ikut warna aksen",
    "classic" to "Klasik (cyan-magenta)",
    "matrix" to "Matrix (hijau)",
    "sunset" to "Sunset (oranye-pink)",
    "ice" to "Es (biru-ungu)",
    "blood" to "Darah (merah-oranye)",
    "gold" to "Emas (kuning-oranye)"
)

private fun hueShift(c: Color, deg: Float, s: Float = 1f, v: Float = 1f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()), hsv)
    hsv[0] = (hsv[0] + deg + 360f) % 360f
    hsv[1] = (hsv[1] * s).coerceIn(0f, 1f)
    hsv[2] = (hsv[2] * v).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** Palet Cyberpunk: latar gelap bernuansa rona utama, garis dan teks neon. Rona utama bisa mengikuti aksen. */
fun cyberPalette(accentHex: String, preset: String): Palette {
    val (a, a2) = when (preset) {
        "classic" -> Color(0xFF00F0FF) to Color(0xFFFF2BD6)
        "matrix" -> Color(0xFF39FF14) to Color(0xFF00B347)
        "sunset" -> Color(0xFFFF6B35) to Color(0xFFFF2E93)
        "ice" -> Color(0xFF00C8FF) to Color(0xFF7A5CFF)
        "blood" -> Color(0xFFFF1744) to Color(0xFFFF8A00)
        "gold" -> Color(0xFFFFC400) to Color(0xFFFF6D00)
        else -> {
            val p = parseColor(accentHex)
            p to hueShift(p, 150f)
        }
    }
    val bg = hueShift(a, 0f, 0.6f, 0.07f)
    return Palette(
        bg = bg, card = hueShift(a, 0f, 0.55f, 0.13f).copy(alpha = 0.92f), inset = hueShift(a, 0f, 0.6f, 0.09f),
        line = a.copy(alpha = 0.55f), text = hueShift(a, 0f, 0.12f, 1f), soft = hueShift(a, 0f, 0.15f, 0.85f), sub = hueShift(a, 0f, 0.3f, 0.65f),
        accent = a, onAccent = Color(0xFF07040F), radius = 14.dp, dark = true, wallpaper = false,
        accent2 = a2, cyber = true
    )
}

fun iconShape(name: String): Shape = when (name) {
    "circle" -> CircleShape
    "rounded" -> RoundedCornerShape(percent = 24)
    "square" -> RoundedCornerShape(percent = 8)
    "teardrop" -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 10)
    else -> RoundedCornerShape(percent = 36)
}

val LocalPal = staticCompositionLocalOf { buildPalette("amoled", "#C6F432", 28, 100, false) }
val LocalCfg = staticCompositionLocalOf<Cfg> { error("Cfg belum disediakan") }

/** Akses warna tema dengan singkat: Pal.accent, Pal.card, dst. */
object Pal {
    val bg: Color @androidx.compose.runtime.Composable get() = LocalPal.current.bg
    val card: Color @androidx.compose.runtime.Composable get() = LocalPal.current.card
    val inset: Color @androidx.compose.runtime.Composable get() = LocalPal.current.inset
    val line: Color @androidx.compose.runtime.Composable get() = LocalPal.current.line
    val text: Color @androidx.compose.runtime.Composable get() = LocalPal.current.text
    val soft: Color @androidx.compose.runtime.Composable get() = LocalPal.current.soft
    val sub: Color @androidx.compose.runtime.Composable get() = LocalPal.current.sub
    val accent: Color @androidx.compose.runtime.Composable get() = LocalPal.current.accent
    val onAccent: Color @androidx.compose.runtime.Composable get() = LocalPal.current.onAccent
    val dark: Boolean @androidx.compose.runtime.Composable get() = LocalPal.current.dark
    val accent2: Color @androidx.compose.runtime.Composable get() = LocalPal.current.accent2
    val cyber: Boolean @androidx.compose.runtime.Composable get() = LocalPal.current.cyber
    val wallpaper: Boolean @androidx.compose.runtime.Composable get() = LocalPal.current.wallpaper
    val shape: Shape @androidx.compose.runtime.Composable get() = if (LocalPal.current.cyber) androidx.compose.foundation.shape.CutCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 16.dp) else RoundedCornerShape(LocalPal.current.radius)
    val pill: Shape @androidx.compose.runtime.Composable get() = if (LocalPal.current.cyber) androidx.compose.foundation.shape.CutCornerShape(8.dp) else when (LocalCfg.current.uiMode) {
        "pda" -> RoundedCornerShape(3.dp)
        "win95", "dos" -> androidx.compose.ui.graphics.RectangleShape
        "mac" -> RoundedCornerShape(6.dp)
        "xp" -> RoundedCornerShape(4.dp)
        "wp" -> androidx.compose.ui.graphics.RectangleShape
        "sym" -> RoundedCornerShape(6.dp)
        else -> CircleShape
    }
}

@Composable
fun TweakTheme(cfg: Cfg, content: @Composable () -> Unit) {
    val pda = cfg.uiMode == "pda"
    val pal = if (pda) pdaPalette() else if (cfg.uiMode == "win95") win95Palette().copy(wallpaper = cfg.wp95 == "system") else if (cfg.uiMode == "xp") xpPalette().copy(wallpaper = cfg.wpXp == "system") else if (cfg.uiMode == "dos") dosPalette(cfg.dosColor) else if (cfg.uiMode == "mac") macPalette() else if (cfg.uiMode == "wp") wpPalette(cfg.wpAccent, cfg.wpLight) else if (cfg.uiMode == "sym") symPalette().copy(wallpaper = cfg.wpSym == "system") else if (cfg.cyber && cfg.uiMode == "modern") cyberPalette(cfg.accent, cfg.cyberPal) else if (cfg.hud && cfg.uiMode == "modern") hudPalette() else buildPalette(cfg.theme, cfg.accent, cfg.radius, cfg.cardAlpha, cfg.background == "wallpaper")
    val ff = if (cfg.cyber && cfg.uiMode == "modern") FontFamily.Monospace else if (cfg.uiMode == "modern" && cfg.theme == "terminal") FontFamily.Monospace else if (cfg.uiMode == "modern" && cfg.theme == "paper") FontFamily.Serif else if (pda || cfg.uiMode == "dos") FontFamily.Monospace else if (cfg.uiMode == "win95" || cfg.uiMode == "xp" || cfg.uiMode == "mac" || cfg.uiMode == "wp" || cfg.uiMode == "sym") FontFamily.SansSerif else when (cfg.font) {
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        "cursive" -> FontFamily.Cursive
        else -> FontFamily.Default
    }
    val scheme = if (pal.dark) {
        darkColorScheme(primary = pal.accent, background = pal.bg, surface = pal.card, onSurface = pal.text)
    } else {
        lightColorScheme(primary = pal.accent, background = pal.bg, surface = pal.card, onSurface = pal.text)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalPal provides pal,
            LocalCfg provides cfg,
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = ff, color = pal.text)
        ) {
            content()
        }
    }
}
