package gr.dianomeas.duck

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object Notifier {
    private const val CHANNEL_ID = "duck_orders"
    private const val CHANNEL_NAME = "Παραγγελίες D.U.C.K."

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Υπενθυμίσεις για παραλαβές και παραδόσεις"
            nm.createNotificationChannel(ch)
        }
    }

    fun schedule(ctx: Context, order: Order, minutesBefore: Int = 45) {
        val time = order.scheduledTime.trim()
        if (time.length < 4 || !time.contains(":")) return
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            add(Calendar.MINUTE, -minutesBefore)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) return // already passed

        ensureChannel(ctx)
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("title", if (order.type == "pickup") "Παραλαβή" else "Παράδοση")
            putExtra("body", "${order.name} — ${order.address} στις $time")
            putExtra("id", order.id.toInt())
        }
        val pi = PendingIntent.getBroadcast(
            ctx, order.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }
}
