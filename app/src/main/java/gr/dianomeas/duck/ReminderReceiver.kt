package gr.dianomeas.duck

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "D.U.C.K."
        val body = intent.getStringExtra("body") ?: ""
        val id = intent.getIntExtra("id", 0)

        val sp = context.getSharedPreferences("duck", Context.MODE_PRIVATE)
        val sound = sp.getBoolean("notifSound", true)
        val soundUri = sp.getString("notifSoundUri", "") ?: ""

        Notifier.ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Snooze action
        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", id + 10000)
            putExtra("snooze", true)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context, id + 10000, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, "duck_orders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_menu_recent_history, "Snooze 10 λεπτά", snoozePi)
        if (!sound) {
            builder.setSilent(true)
        } else if (soundUri.isNotBlank()) {
            val uri = android.net.Uri.parse(soundUri)
            builder.setSound(uri)
            Notifier.updateChannelSound(context, uri)
        }
        nm.notify(id, builder.build())

        // Αν είναι snooze, προγραμμάτισε ξανά σε 10 λεπτά
        if (intent.getBooleanExtra("snooze", false)) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val whenTime = System.currentTimeMillis() + 10 * 60 * 1000
            val pi = PendingIntent.getBroadcast(
                context, id, Intent(context, ReminderReceiver::class.java).apply {
                    putExtra("title", title)
                    putExtra("body", body)
                    putExtra("id", id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, whenTime, pi)
        }
    }
}
