package com.example.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.DailyInsight

/**
 * Daily check-in notification. Deliberately curious and personal: it never
 * names symptoms, phases or hormone details, so opening the app is the
 * discovery. Copy rotates with the cycle day so it isn't the same every day.
 */
object DailyReminderNotifier {
    const val CHANNEL_ID = "daily_cycle_reminder"
    const val EXTRA_DESTINATION = "destination"
    private const val NOTIFICATION_ID = 7301

    private val TEASER_BODIES = listOf(
        "Today's page is ready. Open and see what it says about you.",
        "A small discovery is waiting for you inside.",
        "Your day has a little story today. Curious?",
        "One tap and you'll know something new about your day.",
        "Something gentle is waiting for you in the app.",
        "Today's note might surprise you. Take a look?",
        "There's a fresh note with your name on it.",
        "Open CycleWise to read today's page."
    )

    private fun teaserTitle(userName: String, cycleDay: Int): String {
        val name = userName.trim()
        if (name.isBlank()) return "A little note for today"
        val titles = listOf(
            "Hi $name",
            "$name, a small thing for today",
            "For you, $name",
            "$name, curious?",
            "A quiet nudge, $name",
            "Something for your day, $name"
        )
        return titles[cycleDay.mod(titles.size)]
    }

    fun show(context: Context, insight: DailyInsight, userName: String = "") {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Daily check-in",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "A curious daily nudge to open CycleWise"
                }
            )
        }

        val title = teaserTitle(userName, insight.cycleDay)
        val body = TEASER_BODIES[insight.cycleDay.mod(TEASER_BODIES.size)]

        val openPendingIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
