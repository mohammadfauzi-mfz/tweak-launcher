package com.fauzi.tweaklauncher

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Ubin Pengaturan Cepat: menyalakan/mematikan layanan Aksesibilitas Tweak Launcher. Warna ubin menunjukkan status. */
object AccessToggle {
    private fun me(ctx: Context) = ComponentName(ctx, TweakAccess::class.java)

    private fun entries(ctx: Context): List<String> =
        (Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "")
            .split(':').filter { it.isNotBlank() }

    fun isOn(ctx: Context): Boolean = entries(ctx).any { ComponentName.unflattenFromString(it) == me(ctx) }

    /** True bila berhasil. Butuh izin WRITE_SECURE_SETTINGS (Mode mandiri). */
    fun set(ctx: Context, on: Boolean): Boolean {
        if (ctx.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        return try {
            val rest = entries(ctx).filter { ComponentName.unflattenFromString(it) != me(ctx) }
            val list = if (on) rest + me(ctx).flattenToString() else rest
            Settings.Secure.putString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, list.joinToString(":"))
            if (on) Settings.Secure.putInt(ctx.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        } catch (e: Exception) {
            false
        }
    }
}

class AccessTile : TileService() {
    override fun onStartListening() {
        refresh()
    }

    override fun onClick() {
        val ctx = applicationContext
        if (!AccessToggle.set(ctx, !AccessToggle.isOn(ctx))) {
            // Belum ada izin Mode mandiri: buka pengaturan Aksesibilitas.
            val i = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
                else @Suppress("DEPRECATION") startActivityAndCollapse(i)
            } catch (e: Exception) {
            }
        }
        refresh()
    }

    private fun refresh() {
        val t = qsTile ?: return
        val on = try { AccessToggle.isOn(applicationContext) } catch (e: Exception) { false }
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = "Aksesibilitas Tweak"
        t.icon = Icon.createWithResource(this, R.drawable.ic_tile_lock)
        if (Build.VERSION.SDK_INT >= 29) t.subtitle = if (on) "Aktif" else "Mati"
        t.updateTile()
    }
}
