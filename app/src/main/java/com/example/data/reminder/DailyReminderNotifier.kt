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

object DailyReminderNotifier {
    const val CHANNEL_ID = "daily_cycle_reminder"
    const val EXTRA_DESTINATION = "destination"
    private const val NOTIFICATION_ID = 7301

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
                    description = "A gentle daily note about your cycle phase"
                }
            )
        }

        val phaseName = insight.phase.name
        val commonFeelings = insight.phase.commonSymptoms.take(3).map { it.symptom }
        val feelingLine = if (commonFeelings.isNotEmpty()) {
            "How are you feeling? Maybe ${commonFeelings.joinToString(", ")}? These are common this phase."
        } else {
            "How are you feeling right now?"
        }

        val title = if (userName.isNotBlank()) {
            val greeting = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..20 -> "Good evening"
                else -> "Hello"
            }
            "$greeting, ${userName.trim()}"
        } else {
            "Day ${insight.cycleDay} · $phaseName"
        }
        val shortText = "${insight.daysUntilNextPeriod} days until your next period. $feelingLine Tap to log it."
        val longText = buildString {
            append("You're in your ${phaseName.lowercase()}, day ${insight.cycleDay} of ${insight.cycleLength}.")
            append("\n\n")
            append(feelingLine)
            append(" Tap to log what you notice in seconds.")
            append("\n\n")
            append("Whatever it is, it's likely just your hormones doing their normal wave. It's going to be okay. Your body knows what it's doing.")
        }

        val openPendingIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val logSymptomsPendingIntent = PendingIntent.getActivity(
            context,
            11,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_DESTINATION, "SYMPTOMS")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(longText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .addAction(0, "Log symptoms", logSymptomsPendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
