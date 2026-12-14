package com.keyboard.tkm

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Bg = Color(0xFF1C1210)
private val Panel = Color(0xFF271C19)
private val Accent = Color(0xFFEC9468)
private val Peach = Color(0xFFFFB693)
private val Title = Color(0xFFF5DED6)
private val Sub = Color(0xFFD8C2BA)
private val Dark = Color(0xFF5A2305)

class MainActivity : ComponentActivity() {
    private var enabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Peach, onPrimary = Dark, surface = Panel,
                onSurface = Title, onSurfaceVariant = Sub, outline = Color(0xFFA08C85)
            )) { Screen() }
        }
    }

    override fun onResume() { super.onResume(); check() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); check() }

    private fun check() {
        enabled = getSystemService(InputMethodManager::class.java)
            .enabledInputMethodList.any { it.packageName == packageName }
    }

    @Composable
    private fun Screen() {
        val prefs = remember { getSharedPreferences("k", MODE_PRIVATE) }
        var haptic by remember { mutableStateOf(prefs.getBoolean("haptic", true)) }
        var sound by remember { mutableStateOf(prefs.getBoolean("sound", false)) }
        var themes by remember { mutableStateOf(false) }
        var text by remember { mutableStateOf("") }
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val scope = rememberCoroutineScope()

        Column(Modifier.fillMaxSize().background(Bg).imePadding()) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF261B18)).statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Keyboard, null, tint = Accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text("TKM Keyboard", color = Title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton({ themes = true }) { Icon(Icons.Outlined.Settings, "Sazlamalar", tint = Title) }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box1 {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val shape = RoundedCornerShape(20.dp)
                        Box(Modifier.size(80.dp).shadow(24.dp, shape, ambientColor = Accent, spotColor = Accent)
                            .background(Accent, shape).border(3.dp, Peach, shape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Keyboard, null, tint = Color.White, modifier = Modifier.size(52.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("TKM Keyboard", color = Title, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("Klawiatura sazlamalary we gurnaw", color = Sub, fontSize = 16.sp)
                    }
                }
                Box1 {
                    Item(Icons.Outlined.ToggleOn, "1. Klawiaturany işjeňleşdir", "Ulgam sazlamalarynda klawiaturany açyň") {
                        Button({ startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Dark)) {
                            Text(if (enabled) "Işjeň ✓" else "Işjeňleşdir")
                        }
                    }
                }
                Box1 {
                    Item(Icons.Outlined.Keyboard, "2. Klawiaturany saýla", "TKM klawiaturasyny esasy edip belläň", {
                        // ilki klawiaturany ýapýarys, sanawa ýer köp galsyn
                        keyboard?.hide()
                        focus.clearFocus()
                        scope.launch {
                            delay(400)
                            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
                        }
                    }) { Arrow() }
                }
                Box1 {
                    Head("Sazlamalar")
                    Item(Icons.Outlined.Vibration, "Titreme (haptik)", "Düwmä basylanda titreme") {
                        Switch(haptic, { haptic = it; prefs.edit().putBoolean("haptic", it).apply() })
                    }
                    Item(Icons.AutoMirrored.Outlined.VolumeUp, "Düwme sesi", "Düwmä basylanda ses çyksyn") {
                        Switch(sound, { sound = it; prefs.edit().putBoolean("sound", it).apply() })
                    }
                    Item(Icons.Outlined.Palette, "Klawiatura temalary", null, { themes = true }) { Arrow() }
                }
                Box1 {
                    Head("3. Şu ýerde synap gör")
                    OutlinedTextField(text, { text = it },
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        label = { Text("Şu ýerde synap gör") },
                        placeholder = { Text("Klawiaturany barlamak üçin ýazyň...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = { Icon(Icons.Outlined.Keyboard, null) })
                }
                Text("TKM Keyboard • Versiýa 1.0", color = Sub, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp))
            }
        }

        if (themes) {
            var selected by remember { mutableIntStateOf(prefs.getInt("theme", 0)) }
            AlertDialog(
                onDismissRequest = { themes = false },
                confirmButton = { TextButton({ themes = false }) { Text("Ýap") } },
                title = { Text("Klawiatura temalary") },
                text = {
                    Column {
                        listOf("Goňur", "Gök", "Gara").forEachIndexed { i, name ->
                            Row(Modifier.fillMaxWidth().clickable { selected = i; prefs.edit().putInt("theme", i).apply() }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected == i, null)
                                Spacer(Modifier.width(12.dp))
                                Text(name)
                            }
                        }
                    }
                })
        }
    }

    @Composable
    private fun Box1(content: @Composable ColumnScope.() -> Unit) =
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(vertical = 4.dp), content = content)

    @Composable
    private fun Head(title: String) =
        Text(title, color = Peach, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp, 14.dp, 16.dp, 6.dp))

    @Composable
    private fun Arrow() { Icon(Icons.Outlined.ChevronRight, null, tint = Title) }

    @Composable
    private fun Item(icon: ImageVector, title: String, sub: String?, onClick: (() -> Unit)? = null, end: @Composable () -> Unit) {
        Row((if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).fillMaxWidth().padding(16.dp, 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Peach)
            Spacer(Modifier.width(24.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (sub != null) Text(sub, color = Sub, fontSize = 14.sp)
            }
            Spacer(Modifier.width(8.dp))
            end()
        }
    }
}
