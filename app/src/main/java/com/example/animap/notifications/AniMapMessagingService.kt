package com.example.animap.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.animap.MainActivity
import com.example.animap.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.tasks.await

class AniMapMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        persistToken(uid, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "AniMap Alert"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "There is an update on an animal report."
        val reportId = message.data["reportId"]
        val notifId = message.data["notificationId"] ?: message.messageId ?: System.currentTimeMillis().toString()

        showSystemNotification(
            context = applicationContext,
            notificationKey = notifId,
            title = title,
            body = body,
            reportId = reportId,
        )
    }

    companion object {
        const val CHANNEL_ID = "animap_alerts"
        const val EXTRA_REPORT_ID = "extra_report_id"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "AniMap Rescue Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Claim updates, resolution outcomes, and nearby critical animal alerts"
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        suspend fun registerCurrentFcmToken(uid: String) {
            if (uid.isBlank()) return
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                if (token.isNotBlank()) {
                    persistToken(uid, token)
                }
            }
        }

        private fun persistToken(uid: String, token: String) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .set(
                    mapOf(
                        "fcmToken" to token,
                        "fcmTokenUpdatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge()
                )
        }

        @SuppressLint("MissingPermission")
        fun showSystemNotification(
            context: Context,
            notificationKey: String,
            title: String,
            body: String,
            reportId: String?,
        ) {
            ensureChannel(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (!reportId.isNullOrBlank()) {
                    putExtra(EXTRA_REPORT_ID, reportId)
                }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationKey.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notificationKey.hashCode(), notification)
        }
    }
}