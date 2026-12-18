package com.example.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.CyclePreferencesRepository
import com.example.domain.engine.CycleEngine
import com.example.domain.model.SimpleDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Builds today's check-in notification and re-arms tomorrow's alarm.
 */
class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsRepo = CyclePreferencesRepository(appContext)
                val reminder = prefsRepo.dailyReminderFlow.first()
                if (!reminder.enabled) return@launch

                // Chain the next alarm before any other work so a failure can't silence it.
                DailyReminderScheduler.schedule(appContext, reminder.hour, reminder.minute)

                val config = prefsRepo.configurationFlow.first()
                val insight = CycleEngine.getDailyInsight(
                    lastPeriodStartDate = config.lastPeriodStartDate,
                    averageCycleLength = config.averageCycleLength,
                    averageLutealLength = config.averageLutealLength,
                    targetDate = SimpleDate.today(),
                    typicalPeriodDuration = config.typicalPeriodDuration,
                    primaryGoal = config.primaryGoal,
                    onHormonalBirthControl = config.onHormonalBirthControl
                )
                DailyReminderNotifier.show(appContext, insight, config.userName)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
