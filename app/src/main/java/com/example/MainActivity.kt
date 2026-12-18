package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.reminder.DailyReminderNotifier
import com.example.ui.CycleWiseApp
import com.example.ui.theme.CycleWiseTheme
import com.example.ui.viewmodel.AppDestination

class MainActivity : ComponentActivity() {

    private var launchDestination by mutableStateOf<AppDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        launchDestination = intent.toDestination()
        setContent {
            CycleWiseTheme(darkTheme = false) {
                CycleWiseApp(
                    launchDestination = launchDestination,
                    onLaunchDestinationHandled = { launchDestination = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchDestination = intent.toDestination()
    }

    private fun Intent.toDestination(): AppDestination? {
        val name = getStringExtra(DailyReminderNotifier.EXTRA_DESTINATION) ?: return null
        return AppDestination.entries.firstOrNull { it.name == name }
    }
}
