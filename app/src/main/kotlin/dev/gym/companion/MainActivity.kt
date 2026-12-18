package dev.gym.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.gym.companion.ui.GymCompanion
import dev.gym.companion.ui.GymTheme
import dev.gym.companion.ui.Ink
import dev.gym.companion.ui.Theme

class MainActivity : ComponentActivity() {
    private val vm: GymViewModel by viewModels()

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        val prefs = getSharedPreferences("appearance", MODE_PRIVATE)
        setContent {
            var theme by remember {
                mutableStateOf(Theme.entries.find { it.name == prefs.getString("theme", null) } ?: Theme.LIME)
            }
            GymTheme(theme) {
                Box(Modifier.fillMaxSize().background(Ink)
                    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.navigationBarsIgnoringVisibility)),
                    contentAlignment = Alignment.TopCenter) {
                    val book = vm.book
                    if (book == null) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    else GymCompanion(vm, book, theme) {
                        theme = it
                        prefs.edit().putString("theme", it.name).apply()
                    }
                    vm.error?.let { message ->
                        AlertDialog(onDismissRequest = {}, title = { Text("Storage error") },
                            text = { Text(message) }, confirmButton = {
                                TextButton(onClick = {
                                    vm.error = null
                                    if (book == null) vm.load()
                                }) { Text(if (book == null) "Try again" else "OK") }
                            })
                    }
                }
            }
        }
    }
}
