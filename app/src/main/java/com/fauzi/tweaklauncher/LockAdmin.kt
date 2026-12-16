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

    fun request(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp(ctx))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Hanya untuk mengunci layar (ketuk dua kali). Tidak membaca layar dan tidak menghapus data.")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
        }
    }

    fun remove(ctx: Context) {
        try {
            dpm(ctx).removeActiveAdmin(comp(ctx))
        } catch (e: Exception) {
        }
    }
}
