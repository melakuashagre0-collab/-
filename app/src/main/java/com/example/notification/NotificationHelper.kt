package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import java.util.concurrent.atomic.AtomicInteger

object NotificationHelper {

    private val notificationIdCounter = AtomicInteger(2000)
    fun nextNotificationId(): Int = notificationIdCounter.getAndIncrement()

    const val CHANNEL_ID = "wag_sium_school_channel"
    const val CHANNEL_NAME = "የትምህርት ቤት ማስታወቂያዎች (School Announcements)"
    const val CHANNEL_DESC = "የ Wag Seyum Admasu Wosen (ዋግ ሰዩም አድማሱ ወሰን) ትምህርት ቤት አዳዲስ ማስታወቂያዎች"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = Color.BLUE
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendAnnouncementNotification(
        context: Context,
        title: String,
        message: String,
        targetGrade: String = "all",
        targetSection: String = "all"
    ): Boolean {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) {
            return false
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "announcements")
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val targetLabel = when {
            targetGrade == "all" -> "ለሁሉም ተማሪዎች"
            targetSection == "all" -> "ለ${targetGrade}ኛ ክፍል ተማሪዎች"
            else -> "ለ${targetGrade}ኛ ክፍል (${targetSection}) ተማሪዎች"
        }

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📢 $title")
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$message\n\n🎯 የታለመለት፦ $targetLabel\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultSoundUri)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendStudentAddedNotification(
        context: Context,
        studentName: String,
        grade: String,
        section: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "students")
            putExtra("grade", grade)
            putExtra("section", section)
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("👨‍🎓 አዲስ ተማሪ ተመዝግቧል")
            .setContentText("$studentName በGrade $grade - Section $section ተመዝግቧል።")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("የተማሪ ስም፦ $studentName\nክፍል፦ Grade $grade, Section $section\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendRuleNotification(
        context: Context,
        title: String,
        text: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "rules")
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📜 አዲስ የትምህርት ቤት ደንብ/ህግ")
            .setContentText(title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("ርዕስ፦ $title\n\n$text\n\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendWelcomeNotification(context: Context): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("🎓 እንኳን ወደ Wag Seyum Admasu Wosen ት/ቤት በደህና መጡ!")
            .setContentText("የትምህርት ቤት ማስታወቂያዎች፣ የተማሪዎች ዝርዝርና ደንቦች ዝግጁ ናቸው።")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("እንኳን ወደ Wag Seyum Admasu Wosen General Secondary and Preparatory School (ዋግ ሰዩም አድማሱ ወሰን አጠቃላይ ሁለተኛ ደረጃ እና መሰናዶ ትምህርት ቤት) መተግበሪያ በደህና መጡ!\n\n@app developer bereket melaku")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(1001, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendUsefulLinkNotification(
        context: Context,
        title: String,
        url: String,
        category: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "links")
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("🔗 አዲስ ጠቃሚ ሊንክ ተለቋል")
            .setContentText("$title ($category)")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("ርዕስ፦ $title\nዘርፍ፦ $category\nአድራሻ፦ $url\n\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት\n@app developer bereket melaku")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendTextbookNotification(
        context: Context,
        title: String,
        subject: String,
        grade: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "books")
            putExtra("grade", grade)
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📚 አዲስ የመማሪያ መጽሐፍ ተለቋል!")
            .setContentText("ለ${grade}ኛ ክፍል '$title' ($subject) መጽሐፍ ተለቋል")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("ለ${grade}ኛ ክፍል: '$title' ($subject) መጽሐፍ አሁን ተለቋል! በ'የተማሪዎች መጽሐፍት' ገጽ ገብተው አውርደው በኦፍላይን ያንብቡ።\n\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት\n@app developer bereket melaku")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendResultPublishedNotification(
        context: Context,
        grade: String,
        section: String
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "results")
            putExtra("grade", grade)
            putExtra("section", section)
        }

        val notifId = nextNotificationId()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📊 የ${grade}ኛ ክፍል ($section) ውጤት ተለቋል!")
            .setContentText("የተሰጥዎትን የተማሪ ኮድ በማስገባት ውጤትዎን አሁኑኑ ይመልከቱ።")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("ለGrade $grade - Section $section ተማሪዎች የትምህርት ውጤት ተለቋል! በ'ውጤት እይ' ገጽ ገብተው ኮድዎን በማስገባት ስምዎን እና ውጤትዎን ይመልከቱ።\n\n🏫 Wag Seyum Admasu Wosen School / ዋግ ሰዩም አድማሱ ወሰን ት/ቤት")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSubText("Wag Seyum Admasu Wosen School")

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        return sendAnnouncementNotification(
            context = context,
            title = "የትምህርት ቤት ኖቲፊኬሽን ተፈትኗል",
            message = "የ Wag Seyum Admasu Wosen (ዋግ ሰዩም አድማሱ ወሰን) ትምህርት ቤት ማሳወቂያ በተሳካ ሁኔታ ይሰራል! አዳዲስ ማስታወቂያዎች፣ መጽሐፍት፣ ጠቃሚ ሊንኮችና ህጎች ሲጨመሩ እዚህ ይደርስዎታል።",
            targetGrade = "all",
            targetSection = "all"
        )
    }
}

