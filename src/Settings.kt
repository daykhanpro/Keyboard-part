package com.keyboard.tkm

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import kotlin.math.roundToInt
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sazlamalar ekrany: header-däki sazlama düwmesine basylanda açylýar.
 * Bölümler: Klawiatura, Düwmeler (titreme/ses), Tema, Programma hakynda.
 */
@Composable
internal fun SettingsScreen(
    prefs: SharedPreferences,
    enabled: Boolean,
    onEnable: () -> Unit,
    onChoose: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var haptic by remember { mutableStateOf(prefs.getBoolean("haptic", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", false)) }
    var theme by remember { mutableIntStateOf(prefs.getInt("theme", 0)) }
    var keyH by remember { mutableIntStateOf(prefs.getInt("keyh", 52).coerceIn(40, 64)) }
    var hand by remember { mutableIntStateOf(prefs.getInt("hand", 0).coerceIn(0, 2)) }
    var mask by remember { mutableIntStateOf(prefs.getInt("langs", 7)) }
    var vib by remember { mutableIntStateOf(prefs.getInt("vib", 0).coerceIn(0, 3)) }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().background(HeaderBg).statusBarsPadding()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Yza", tint = Title) }
            Spacer(Modifier.width(4.dp))
            Text("Sazlamalar", color = Title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(14.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Section("Klawiatura") {
                SettingRow(Icons.Outlined.ToggleOn, "Klawiaturany işjeňleşdir",
                    "Ulgam sazlamalarynda TKM klawiaturasyny açyň", onEnable) { StatusChip(enabled) }
                Line()
                SettingRow(Icons.Outlined.Keyboard, "Esasy klawiatura saýla",
                    "Ýazanyňyzda ulanyljak klawiaturany belläň", onChoose) {
                    Icon(Icons.Outlined.ChevronRight, null, tint = Title)
                }
            }
            Section("Düwmeler") {
                SettingRow(Icons.Outlined.Vibration, "Titreme (haptik)", "Düwmä basylanda titreme") {
                    Switch(haptic, { haptic = it; prefs.edit().putBoolean("haptic", it).apply() })
                }
                Line()
                SettingRow(Icons.AutoMirrored.Outlined.VolumeUp, "Düwme sesi", "Düwmä basylanda ses çyksyn") {
                    Switch(sound, { sound = it; prefs.edit().putBoolean("sound", it).apply() })
                }
            }
            Section("Ýazmak") {
                PrefSwitch(prefs, "autocap", true, "Awtomatiki uly harp", "Sözlemiň başynda Shift awtomatiki açylýar")
                Line()
                PrefSwitch(prefs, "dblspace", true, "Iki gezek boşluk = nokat", "Boşluga iki gezek basylanda \". \" goýulýar")
                Line()
                PrefSwitch(prefs, "popup", true, "Harp önizlemesi", "Basylan harp ýokarda ulaldylyp görkezilýär")
                Line()
                PrefSwitch(prefs, "autotheme", false, "Awto tema", "Ulgam ýagty bolsa \"Ak\", dark bolsa saýlanan tema")
            }
            Section("Titreme güýji") {
                listOf("Ulgam adaty", "Gowşak", "Orta", "Güýçli").forEachIndexed { i, n ->
                    if (i > 0) Line()
                    SettingRow(Icons.Outlined.Vibration, n, null, onClick = { vib = i; prefs.edit().putInt("vib", i).apply() }) {
                        RadioButton(vib == i, null)
                    }
                }
            }
            Section("Ululyk we el") {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("Düwme beýikligi: $keyH dp", color = Title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Slider(keyH.toFloat(), { keyH = it.roundToInt() }, valueRange = 40f..64f, steps = 11,
                        onValueChangeFinished = { prefs.edit().putInt("keyh", keyH).apply() })
                }
                listOf("Adaty" to "Klawiatura doly giňlikde", "Çep el" to "Klawiatura çepe süýşýär", "Sag el" to "Klawiatura saga süýşýär")
                    .forEachIndexed { i, (n, sub) ->
                        Line()
                        SettingRow(Icons.Outlined.TouchApp, n, sub, onClick = { hand = i; prefs.edit().putInt("hand", i).apply() }) {
                            RadioButton(hand == i, null)
                        }
                    }
            }
            Section("Diller") {
                langTitles.forEachIndexed { i, name ->
                    if (i > 0) Line()
                    SettingRow(Icons.Outlined.Language, name, "Globe düwmesi bilen çalyşylýar") {
                        Switch(mask and (1 shl i) != 0, { on ->
                            val nm = if (on) mask or (1 shl i) else mask and (1 shl i).inv()
                            if (nm != 0) { mask = nm; prefs.edit().putInt("langs", nm).apply() }
                        })
                    }
                }
            }
            Section("Klawiatura temalary") {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    themes.indices.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { i ->
                                ThemeCard(themeNames[i], themes[i], theme == i, Modifier.weight(1f)) {
                                    theme = i
                                    prefs.edit().putInt("theme", i).apply()
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Section("Programma hakynda") {
                SettingRow(Icons.Outlined.Info, "TKM Keyboard", "Versiýa 1.0") {}
            }
        }
    }
}

@Composable
private fun PrefSwitch(prefs: SharedPreferences, key: String, def: Boolean, title: String, sub: String) {
    var on by remember { mutableStateOf(prefs.getBoolean(key, def)) }
    SettingRow(Icons.Outlined.Keyboard, title, sub) {
        Switch(on, { on = it; prefs.edit().putBoolean(key, it).apply() })
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, color = Peach, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel), content = content)
    }
}

@Composable
private fun Line() {
    HorizontalDivider(modifier = Modifier.padding(start = 60.dp), color = Color.White.copy(alpha = 0.07f))
}

@Composable
private fun SettingRow(
    icon: ImageVector, title: String, sub: String?,
    onClick: (() -> Unit)? = null, end: @Composable () -> Unit
) {
    Row(
        (if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .fillMaxWidth().padding(16.dp, 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Peach)
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (sub != null) Text(sub, color = Sub, fontSize = 13.sp)
        }
        Spacer(Modifier.width(8.dp))
        end()
    }
}

@Composable
private fun StatusChip(on: Boolean) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (on) Color(0xFF28402C) else Color(0xFF4A2E2A))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(if (on) "Işjeň" else "Işjeň däl", color = if (on) Color(0xFFB7E4BE) else Color(0xFFFFB4A8),
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ThemeCard(name: String, p: Palette, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) Peach else Color.White.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().height(76.dp).background(p.bg)
                .then(if (p.milli) Modifier.milliBackground() else Modifier)
        ) {
            // kiçi klawiatura nusgasy: 2 hatar düwme
            Canvas(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp)) {
                val gap = 4.dp.toPx()
                val cols = 5
                val rows = 2
                val kw = (size.width - gap * (cols - 1)) / cols
                val kh = (size.height - gap * (rows - 1)) / rows
                val rad = CornerRadius(4.dp.toPx())
                for (r in 0 until rows) for (c in 0 until cols) {
                    val special = r == 1 && (c == 0 || c == cols - 1)
                    val tl = Offset(c * (kw + gap), r * (kh + gap))
                    drawRoundRect(if (special) p.special else p.key, tl, Size(kw, kh), rad)
                    drawRoundRect(p.edge, tl, Size(kw, kh), rad, style = Stroke(1.dp.toPx()))
                    drawCircle(p.text, 2.dp.toPx(), Offset(tl.x + kw / 2f, tl.y + kh / 2f))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF211815)).padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Palette, null, tint = Sub, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(name, color = Title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = Peach, modifier = Modifier.size(18.dp))
        }
    }
}
