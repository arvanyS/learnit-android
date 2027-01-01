package com.mctech.learnit

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mctech.learnit.data.AppSettings
import com.mctech.learnit.data.ThemeMode
import com.mctech.learnit.knowledges.ui.AppViewModel
import com.mctech.learnit.reminder.ReminderKind
import com.mctech.learnit.reminder.Reminders
import com.mctech.learnit.ui.AppNavHost
import com.mctech.learnit.ui.theme.LearnitTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val knowledges: AppViewModel by viewModels()

    /** Module opened from a notification. */
    private val openModule = mutableStateOf<ReminderKind?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        val container = (application as LearnitApp).container
        val settingsFlow = container.settings.settings
        container.appScope.launch { Reminders.scheduleAll(applicationContext) }

        setContent {
            val settings: AppSettings? by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            val s = settings ?: return@setContent
            val dark = when (s.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Readable system bar icons
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { dark },
                )
                onDispose {}
            }
            LearnitTheme(darkTheme = dark, dynamicColor = s.dynamicColor) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavHost(
                        knowledges = { knowledges },
                        openModule = openModule.value,
                        onModuleOpened = { openModule.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        knowledges.refreshToday()
    }

    private fun handle(intent: Intent?) {
        val name = intent?.getStringExtra(EXTRA_OPEN) ?: return
        openModule.value = ReminderKind.entries.firstOrNull { it.name == name }
    }

    companion object {
        const val EXTRA_OPEN = "open_module"
        private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
