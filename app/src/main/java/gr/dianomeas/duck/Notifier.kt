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

    fun updateChannelSound(ctx: Context, uri: android.net.Uri?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.deleteNotificationChannel(CHANNEL_ID)
            val ch = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Υπενθυμίσεις για παραλαβές και παραδόσεις"
            if (uri != null) {
                val attrs = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ch.setSound(uri, attrs)
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun schedule(ctx: Context, order: Order, minutesBefore: Int = 0) {
        val time = order.scheduledTime.trim()
        if (time.length < 4 || !time.contains(":")) return
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -minutesBefore)
        }
        // Μόνο αν η ώρα είναι στο μέλλον (ίδια μέρα)
        if (cal.timeInMillis <= System.currentTimeMillis()) return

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
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: Exception) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }

    fun testNotification(ctx: Context) {
        ensureChannel(ctx)
        // Άμεση ειδοποίηση
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = androidx.core.app.NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Δοκιμή ειδοποίησης")
            .setContentText("Η ειδοποίηση λειτουργεί! Ήχος και καμπανάκι ενεργά.")
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        nm.notify(9999, builder.build())

        // Και προγραμματισμένη σε 8 δευτερόλεπτα για δοκιμή του Alarm
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("title", "Δοκιμή Alarm")
            putExtra("body", "Αυτή η ειδοποίηση ήρθε από το AlarmManager")
            putExtra("id", 9998)
        }
        val pi = PendingIntent.getBroadcast(
            ctx, 9998, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val whenTime = System.currentTimeMillis() + 8000
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenTime, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenTime, pi)
            }
        } catch (_: Exception) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenTime, pi)
        }
    }
}
