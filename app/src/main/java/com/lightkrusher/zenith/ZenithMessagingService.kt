package com.lightkrusher.zenith

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class ZenithMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val prefs = Prefs(this)
        prefs.fcmToken = token
        prefs.log("FCM token updated")
        try {
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_UPDATES)
        } catch (t: Throwable) {
            // Firebase unavailable.
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: getString(R.string.update_available_title)
        val body = message.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: return
        val tag = data["tag"] ?: "zenith_push"
        showVantaNotification(this, title, body, tag)
    }

    companion object {
        const val CHANNEL_ID = "zenith_updates"
        const val TOPIC_UPDATES = "updates"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.fcm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.fcm_channel_desc)
                enableLights(true)
                lightColor = context.vantaColor(R.color.zenith_accent_purple)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        fun showVantaNotification(context: Context, title: String, body: String, tag: String) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val launch = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            var flags = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags = flags or PendingIntent.FLAG_IMMUTABLE
            }
            val pending = PendingIntent.getActivity(context, tag.hashCode(), launch, flags)
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(context.vantaColor(R.color.zenith_accent_purple))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(tag, 2001, notification)
            } catch (t: Throwable) {
                // Notification permission or channel unavailable.
            }
        }
    }
}
