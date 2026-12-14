package com.partsez.keyboard

import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class Lang(val name: String, val rows: List<String>)
private val langs = listOf(
    Lang("TÜRKMEN", listOf("äwertyuiopň", "asdfghjklşö", "zýçžbnmü")),
    Lang("QWERTY", listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")),
    Lang("РУССКИЙ", listOf("йцукенгшщзхъ", "фывапролджэ", "ячсмитьбюё"))
)
private val symbols = listOf("1234567890", "@#№$%&-+()", "*\"':;!?")
private val emojis = listOf("😀😂🤣😊😍😘😎🤔", "😢😭😡😱😴🥳😇🙃", "👍👎👏🙏💪👌✌🤝", "❤💔🔥🎉🌹⭐✅❌")

private class Palette(val bg: Color, val key: Color, val special: Color, val text: Color)
private val themes = listOf(
    Palette(Color(0xFF271E1A), Color(0xFF433634), Color(0xFF5C4037), Color(0xFFF3DED8)),
    Palette(Color(0xFF151C26), Color(0xFF2B3544), Color(0xFF344A66), Color(0xFFDCE6F5)),
    Palette(Color(0xFF000000), Color(0xFF222222), Color(0xFF383838), Color(0xFFFFFFFF))
)

private const val GRID = "M3,3h7v7H3z M14,3h7v7h-7z M3,14h7v7H3z M14,14h7v7h-7z"
private const val STICKER = "M3,3h18v11l-7,7H3z M21,14h-7v7 M8,8v1 M15,8v1 M8,13q3,3 6,0"
private const val CLIP = "M8,4H5v17h14V4h-3 M8,2h8v5H8z"
private const val GEAR = "M9,12a3,3 0,1 0,6 0a3,3 0,1 0,-6 0 M5,12a7,7 0,1 0,14 0a7,7 0,1 0,-14 0 M12,2v3 M12,19v3 M2,12h3 M19,12h3 M5,5l2,2 M17,17l2,2 M19,5l-2,2 M7,17l-2,2"
private const val PAINT = "M12,3a9,9 0,0 0,0 18c3,0 0,-4 3,-5s6,1 6,-4c0,-5 -4,-9 -9,-9z M7,11v0.1 M10,7v0.1 M15,7v0.1"
private const val SHIFT = "M12,3L3,12h5v8h8v-8h5z"
private const val DEL = "M8,5h14v14H8l-6,-7z M11,9l6,6 M17,9l-6,6"
private const val GLOBE = "M3,12a9,9 0,1 0,18 0a9,9 0,1 0,-18 0 M3,12h18 M12,3c-5,5 -5,13 0,18c5,-5 5,-13 0,-18"
private const val ENTER = "M20,6v7H5 M9,9l-4,4l4,4"

@Composable
private fun Icon(data: String, color: Color, fill: Boolean = false) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, color, style = if (fill) Fill else Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

class Keyboard : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onCreateInputView(): View {
        window.window!!.decorView.apply {
            setViewTreeLifecycleOwner(this@Keyboard)
            setViewTreeSavedStateRegistryOwner(this@Keyboard)
        }
        return ComposeView(this).apply { setContent { Board() } }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        registry.currentState = Lifecycle.State.RESUMED
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onDestroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    private fun type(s: String) {
        currentInputConnection?.commitText(s, 1)
    }

    private fun paste() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip ?: return
        if (clip.itemCount > 0) type(clip.getItemAt(0).coerceToText(this).toString())
    }

    @Composable
    private fun Board() {
        val prefs = remember { getSharedPreferences("k", MODE_PRIVATE) }
        var theme by remember { mutableIntStateOf(prefs.getInt("theme", 0)) }
        var lang by remember { mutableIntStateOf(0) }
        var shift by remember { mutableStateOf(false) }
        var sym by remember { mutableStateOf(false) }
        var emoji by remember { mutableStateOf(false) }
        val p = themes[theme]
        val rows = if (sym) symbols else langs[lang].rows
        val n = rows[0].length
        val round = RoundedCornerShape(8.dp)

        Column(Modifier.fillMaxWidth().background(p.bg).navigationBarsPadding().padding(horizontal = 3.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                Tool(GRID, p.text) { sym = !sym; emoji = false }
                Tool(STICKER, p.text) { emoji = !emoji }
                Tool(CLIP, p.text) { paste() }
                Tool(GEAR, p.text) {
                    startActivity(Intent(this@Keyboard, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                Tool(PAINT, p.text) {
                    theme = (theme + 1) % themes.size
                    prefs.edit().putInt("theme", theme).apply()
                }
            }

            if (emoji) {
                emojis.forEach { line ->
                    Row {
                        line.codePoints().toArray().forEach { code ->
                            val s = String(Character.toChars(code))
                            Key(1f, p.bg, round, onTap = { type(s) }) { Text(s, fontSize = 26.sp) }
                        }
                    }
                }
            } else rows.forEachIndexed { i, row ->
                val side = maxOf((n - row.length) / 2f, if (i == 2) 1f else 0f)
                Row {
                    if (i == 2) Key(side, p.special, round, onTap = { shift = !shift }) { Icon(SHIFT, p.text, shift) }
                    else if (side > 0f) Spacer(Modifier.weight(side))
                    row.forEachIndexed { x, c ->
                        val s = if (shift && !sym) c.uppercase() else "$c"
                        val digit = if (i == 0 && !sym && x < 10) "${(x + 1) % 10}" else null
                        Key(1f, p.key, round, long = digit?.let { d -> { type(d) } }, onTap = { type(s); shift = false }) {
                            if (digit != null) Text(digit, Modifier.align(Alignment.TopEnd).padding(end = 3.dp), p.text, fontSize = 10.sp)
                            Text(s, color = p.text, fontSize = 23.sp)
                        }
                    }
                    if (i == 2) Key(side, p.special, round, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
                    else if (side > 0f) Spacer(Modifier.weight(side))
                }
            }

            Row {
                Key(1.6f, p.special, CircleShape, onTap = { sym = !sym && !emoji; emoji = false }) {
                    Text(if (sym || emoji) "ABC" else "?123", color = p.text, fontSize = 16.sp)
                }
                Key(1f, p.special, round, long = { emoji = true }, onTap = { type(",") }) {
                    Text("☺", Modifier.align(Alignment.TopCenter), p.text, fontSize = 14.sp)
                    Text(",", Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), p.text, fontSize = 20.sp)
                }
                Key(1f, p.key, round, onTap = { lang = (lang + 1) % langs.size; sym = false; emoji = false }) { Icon(GLOBE, p.text) }
                Key(4.2f, p.key, round, onTap = { type(" ") }) { Text(langs[lang].name, color = p.text, fontSize = 14.sp) }
                Key(1f, p.special, round, onTap = { type(".") }) { Text(".", color = p.text, fontSize = 23.sp) }
                Key(1.6f, p.special, CircleShape, onTap = { sendKeyChar('\n') }) { Icon(ENTER, p.text) }
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    @Composable
    private fun Tool(icon: String, color: Color, onClick: () -> Unit) {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), Alignment.Center) { Icon(icon, color) }
    }

    @Composable
    private fun RowScope.Key(
        weight: Float,
        color: Color,
        shape: Shape,
        repeat: Boolean = false,
        long: (() -> Unit)? = null,
        onTap: () -> Unit,
        content: @Composable BoxScope.() -> Unit
    ) {
        val tap by rememberUpdatedState(onTap)
        val hold by rememberUpdatedState(long)
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val hasLong = long != null
        Box(
            Modifier.weight(weight).height(56.dp).padding(horizontal = 3.dp, vertical = 4.dp)
                .clip(shape).background(color)
                .pointerInput(repeat, hasLong) {
                    detectTapGestures(
                        onPress = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            if (!hasLong) {
                                tap()
                                val job = if (repeat) scope.launch {
                                    delay(400)
                                    while (true) { tap(); delay(50) }
                                } else null
                                tryAwaitRelease()
                                job?.cancel()
                            }
                        },
                        onTap = if (hasLong) { _ -> tap() } else null,
                        onLongPress = if (hasLong) { _ -> hold?.invoke() } else null
                    )
                },
            Alignment.Center,
            content = content
        )
    }
}
