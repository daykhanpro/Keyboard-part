package com.partsez.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colors = if (android.os.Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colors, content = content)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                var text by remember { mutableStateOf("") }
                val prefs = remember { getSharedPreferences("k", MODE_PRIVATE) }
                var haptic by remember { mutableStateOf(prefs.getBoolean("haptic", true)) }
                var sound by remember { mutableStateOf(prefs.getBoolean("sound", false)) }
                val focus = LocalFocusManager.current
                val keyboard = LocalSoftwareKeyboardController.current
                val scope = rememberCoroutineScope()
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Partsez Keyboard", style = MaterialTheme.typography.headlineMedium)
                        Button(
                            onClick = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("1. Klawiaturany işjeňleşdir") }
                        Button(
                            onClick = {
                                // ilki klawiaturany ýapýarys, sanawa ýer köp galsyn
                                keyboard?.hide()
                                focus.clearFocus()
                                scope.launch {
                                    delay(400)
                                    getSystemService(InputMethodManager::class.java).showInputMethodPicker()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("2. Klawiaturany saýla") }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Titreme (haptik)")
                            Switch(checked = haptic, onCheckedChange = { haptic = it; prefs.edit().putBoolean("haptic", it).apply() })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Düwme sesi")
                            Switch(checked = sound, onCheckedChange = { sound = it; prefs.edit().putBoolean("sound", it).apply() })
                        }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = { Text("3. Şu ýerde synap gör") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
