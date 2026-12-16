package com.fauzi.tweaklauncher

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Penerima admin perangkat. Hanya kebijakan force-lock: dipakai untuk DevicePolicyManager.lockNow(). Tidak membaca layar. */
class LockAdminReceiver : DeviceAdminReceiver()

object LockAdmin {
    private fun comp(ctx: Context) = ComponentName(ctx, LockAdminReceiver::class.java)
    private fun dpm(ctx: Context) = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun active(ctx: Context): Boolean = try {
        dpm(ctx).isAdminActive(comp(ctx))
    } catch (e: Exception) {
        false
    }

    fun lock(ctx: Context): Boolean = try {
        if (!active(ctx)) false else {
            dpm(ctx).lockNow()
            true
        }
    } catch (e: Exception) {
        false
    }

    /** Buka layar persetujuan sistem. Mengembalikan pesan bila gagal atau perlu langkah manual. */
    fun request(ctx: Context): String {
        val err = try {
            ctx.startActivity(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp(ctx))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Hanya untuk mengunci layar (ketuk dua kali). Tidak membaca layar dan tidak menghapus data.")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return "Jika layar persetujuan tidak muncul, pakai tombol \"Aktifkan Admin lewat Shizuku\" atau buka Setelan > Keamanan > Aplikasi admin perangkat."
        } catch (e: Throwable) {
            e.javaClass.simpleName + " " + (e.message ?: "").take(60)
        }
        return try {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "Layar persetujuan gagal dibuka ($err). Di Keamanan, cari Aplikasi admin perangkat lalu nyalakan Tweak Launcher."
        } catch (e: Throwable) {
            "Gagal membuka pengaturan ($err). Pakai tombol Aktifkan Admin lewat Shizuku."
        }
    }

    /** Aktifkan admin lewat shell (Shizuku), tanpa layar persetujuan. */
    fun activateViaShell(ctx: Context): String {
        if (Shell.state() != ShizukuState.READY) return "Shizuku belum siap. Jalankan Shizuku dan beri izin dulu."
        val r = Shell.run("dpm set-active-admin --user 0 ${ctx.packageName}/com.fauzi.tweaklauncher.LockAdminReceiver")
        return if (active(ctx)) "Admin perangkat aktif." else "Gagal: " + r.second.take(120)
    }

    fun remove(ctx: Context) {
        try {
            dpm(ctx).removeActiveAdmin(comp(ctx))
        } catch (e: Exception) {
        }
    }
}
