package dev.gym.companion

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import dev.gym.companion.ui.GymCompanion
import dev.gym.companion.ui.GymTheme
import dev.gym.companion.ui.Theme

private const val THEME = "theme"

class MainActivity : ComponentActivity() {
    private val vm: GymViewModel by viewModels { GymViewModel.Factory }

    private val prefs by lazy { getSharedPreferences("appearance", MODE_PRIVATE) }

    private fun savedTheme(): Theme {
        val name = prefs.getString(THEME, null)
        return Theme.entries.find { it.name == name } ?: Theme.LIME
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        setContent {
            var theme by remember { mutableStateOf(savedTheme()) }
            GymTheme(theme) {
                GymCompanion(vm, theme) {
                    theme = it
                    prefs.edit { putString(THEME, it.name) }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) syncLauncherIcon(savedTheme())
    }
}
