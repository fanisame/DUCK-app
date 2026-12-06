package gr.dianomeas.duck

import android.app.NotificationManager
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
        val builder = NotificationCompat.Builder(context, "duck_orders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        if (!sound) {
            builder.setSilent(true)
        } else if (soundUri.isNotBlank()) {
            builder.setSound(android.net.Uri.parse(soundUri))
        }
        nm.notify(id, builder.build())
    }
}
