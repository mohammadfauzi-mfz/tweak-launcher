package com.fauzi.tweaklauncher

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Date

/** Menampilkan notifikasi pengingat pasar saat alarm berbunyi. */
class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("t") ?: return
        Alerts.post(context, intent.getIntExtra("id", 1), title, intent.getStringExtra("x") ?: "")
    }
}

/**
 * Pengingat: 15 menit sebelum berita USD berdampak tinggi, dan 10 menit sebelum sesi London dan New York buka.
 * Alarm dijadwalkan ulang setiap launcher dibuka, data kalender diperbarui, atau HP dinyalakan ulang.
 */
object Alerts {
    private const val CH = "pasar_alert"
    private const val KEY = "ids"
    private const val ECO_LEAD = 15 * 60_000L
    private const val SESS_LEAD = 10 * 60_000L

    fun post(ctx: Context, id: Int, title: String, text: String) {
        try {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH, "Pengingat pasar", NotificationManager.IMPORTANCE_HIGH))
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(ctx, CH)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            nm.notify(id, n)
        } catch (e: Exception) {
        }
    }

    private fun pi(ctx: Context, id: Int, title: String?, text: String?, create: Boolean): PendingIntent? {
        val i = Intent(ctx, AlertReceiver::class.java)
        if (title != null) i.putExtra("t", title).putExtra("x", text ?: "").putExtra("id", id)
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(ctx, id, i, flags)
    }

    fun reschedule(ctx: Context) {
        try {
            val cfg = Cfg(ctx)
            val am = ctx.getSystemService(AlarmManager::class.java)
            val sp = ctx.getSharedPreferences("alerts", Context.MODE_PRIVATE)
            for (old in sp.getStringSet(KEY, emptySet()) ?: emptySet()) {
                val id = old.toIntOrNull() ?: continue
                pi(ctx, id, null, null, false)?.let { am.cancel(it) }
            }
            val now = System.currentTimeMillis()
            val ids = HashSet<String>()
            val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

            fun set(at: Long, id: Int, title: String, text: String) {
                if (at <= now) return
                val p = pi(ctx, id, title, text, true) ?: return
                try {
                    if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                } catch (e: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                }
                ids.add(id.toString())
            }

            if (cfg.ecoAlert) {
                val f = Mkt.witaFmt("HH:mm")
                Mkt.loadEco(ctx).filter { it.high && it.time - ECO_LEAD > now && it.time - now < 7 * 86_400_000L }.take(30).forEach { e ->
                    val extra = (if (e.forecast.isNotEmpty()) " Prakiraan ${e.forecast}." else "") + (if (e.previous.isNotEmpty()) " Sebelumnya ${e.previous}." else "")
                    set(e.time - ECO_LEAD, (e.time / 60_000L).toInt(), "Berita USD 15 menit lagi", "${e.title}, ${f.format(Date(e.time))} WITA.$extra")
                }
            }
            if (cfg.sessAlert) {
                val f = Mkt.witaFmt("HH:mm")
                sessionOpens(now, 3).forEach { (name, at) ->
                    set(at - SESS_LEAD, (at / 60_000L).toInt() xor 0x5E55, "Sesi $name buka 10 menit lagi", "Buka pukul ${f.format(Date(at))} WITA. Biasanya mulai ramai untuk XAUUSD.")
                }
            }
            sp.edit().putStringSet(KEY, ids).apply()
        } catch (e: Exception) {
        }
    }
}
