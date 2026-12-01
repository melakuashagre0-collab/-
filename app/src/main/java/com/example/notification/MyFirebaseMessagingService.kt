package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.local.SchoolDatabase
import com.example.data.model.AnnouncementEntity
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.UsefulLinkEntity
import com.example.data.remote.SupabaseSyncService
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FCM_Service"
        const val FCM_CHANNEL_ID = "school_fcm_channel"
        const val FCM_CHANNEL_NAME = "የትምህርት ቤት የክላውድ ማሳወቂያዎች (Cloud Push)"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Device Token: $token")
        // Re-subscribe to all_students on token refresh
        FcmHelper.subscribeToTopics(this)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "Message received from: ${remoteMessage.from}")

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "📢 አዲስ የትምህርት ቤት ማስታወቂያ"

        val message = remoteMessage.notification?.body
            ?: remoteMessage.data["message"]
            ?: remoteMessage.data["text"]
            ?: "አዲስ መልዕክት ደርሶዎታል፤ ገብተው ይመልከቱ።"

        val targetGrade = remoteMessage.data["grade"] ?: "all"
        val targetSection = remoteMessage.data["section"] ?: "all"
        val type = remoteMessage.data["type"] ?: "announcements"
        val linkUrl = remoteMessage.data["url"] ?: ""
        val linkCategory = remoteMessage.data["category"] ?: "አጠቃላይ"

        // Auto-save incoming payload into Room database and sync with cloud for offline availability
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SchoolDatabase.getInstance(applicationContext)
                val dao = db.schoolDao()
                val now = System.currentTimeMillis()
                val recordId = remoteMessage.data["id"]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                when (type) {
                    "announcements" -> dao.insertAnnouncement(
                        AnnouncementEntity(
                            id = recordId,
                            title = title,
                            text = message,
                            targetGrade = targetGrade,
                            targetSection = targetSection,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    "rules" -> dao.insertRule(
                        SchoolRuleEntity(
                            id = recordId,
                            title = title,
                            text = message,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    "links" -> if (linkUrl.isNotBlank()) {
                        dao.insertUsefulLink(
                            UsefulLinkEntity(
                                id = recordId,
                                title = title,
                                url = linkUrl,
                                description = message,
                                category = linkCategory,
                                createdAt = now
                            )
                        )
                    }
                }
                SupabaseSyncService.syncWithRemote(dao, applicationContext, syncStudents = false)
            } catch (e: Exception) {
                Log.e(TAG, "Error saving received FCM message to Room", e)
            }
        }

        showNotification(title, message, type, targetGrade)
    }

    private fun showNotification(
        title: String,
        message: String,
        navigateTo: String = "announcements",
        grade: String = "all"
    ) {
        if (!NotificationHelper.hasNotificationPermission(this)) {
            return
        }

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FCM_CHANNEL_ID,
                FCM_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ከ Wag Seyum Admasu Wosen (ዋግ ሰዩም አድማሱ ወሰን) ትምህርት ቤት የሚላኩ አዳዲስ ማስታወቂያዎች"
                enableLights(true)
                lightColor = Color.BLUE
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 250, 400)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", navigateTo)
            if (grade != "all") {
                putExtra("grade", grade)
            }
        }

        val notificationId = NotificationHelper.nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(this, FCM_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$message\n\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት\n@app developer bereket melaku")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        try {
            notificationManager.notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing notification permission", e)
        }
    }
}
