package com.keyboard.tkm

import android.content.ClipboardManager
import android.content.res.Configuration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalConfiguration
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import kotlin.math.abs
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.ContextThemeWrapper
import android.view.HapticFeedbackConstants
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.roundToInt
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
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
    Lang("QWERTY", listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")),
    Lang("TÜRKMEN", listOf("äwertyuiopň", "asdfghjklşö", "zýçžbnmü")),
    Lang("РУССКИЙ", listOf("йцукенгшщзхъ", "фывапролджэ", "ячсмитьбюё"))
)
// Sazlamalarda diller sanawy üçin (bit maskasy: 1 shl indeks)
internal val langTitles = langs.map { it.name }
private val symbols = listOf("1234567890", "@#\$_&-+()/", "*\"':;!?")
private val symbols2 = listOf("~`|•√π÷×§Δ", "£¢€¥^°={}\\", "%©®™✓[]")
private val kaomoji = listOf(
    listOf(":-)", ":-(", ";-)", ":-D"), listOf(":-P", ":-O", ":'(", "<3"),
    listOf("^_^", "-_-", "T_T", "o_O"), listOf("(^o^)", "(>_<)", "(*^^*)", "¯\\_(ツ)_/¯")
)

private val H_KEY = HapticFeedbackConstants.KEYBOARD_TAP
private val H_SPECIAL = HapticFeedbackConstants.CONTEXT_CLICK
private val H_TICK = HapticFeedbackConstants.CLOCK_TICK
private val H_LONG = HapticFeedbackConstants.LONG_PRESS
private val H_OK = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.KEYBOARD_TAP

private class Preview(val text: String, val x: Float, val top: Float)
private class Alt(val items: List<String>, val sel: Int, val cols: Int, val x: Float, val top: Float)
private val variants = mapOf(
    'a' to "äáàâãåā", 'c' to "çćč", 'd' to "ďđ", 'e' to "äéèêëēě", 'g' to "ğ", 'i' to "íìîïīı",
    'l' to "łľ", 'n' to "ŋňŉņñń", 'o' to "öóòôõøō", 'r' to "ř", 's' to "şšś", 't' to "ťţ",
    'u' to "üũúùûūů", 'y' to "ýÿ", 'z' to "žźż", 'е' to "ё", 'ь' to "ъ"
)

internal class Palette(
    val bg: Color, val key: Color, val special: Color, val text: Color,
    val milli: Boolean = false,
    val edge: Color = Color.White.copy(alpha = 0.22f)
)

internal val themeNames = listOf("Goňur", "Gök", "Gara", "Milli", "Ak")

// Milli tema: halyçylyk gülleri ýuka we ýalpyldawuk däl, diňe boş ýerlerde görünýär;
// düwmeleriň ýüzi tekiz galýar, şonuň üçin ýazuw hemişe aýdyň okalýar
internal fun Modifier.milliBackground(): Modifier = drawWithCache {
    val gold = Color(0xFFD4AF5A)
    val u = 40.dp.toPx()
    val c = u / 2f
    val r = u * 0.40f
    val gul = Path().apply {
        for (k in 0..1) {
            for (i in 0 until 4) {
                val a = (45.0 + k * 45.0 + i * 90.0) * PI / 180.0
                val x = c + (r * cos(a)).toFloat()
                val y = c + (r * sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val ri = u * 0.16f
        moveTo(c, c - ri); lineTo(c + ri, c); lineTo(c, c + ri); lineTo(c - ri, c); close()
    }
    val d = 2.5.dp.toPx()
    val dia = Path().apply {
        moveTo(0f, -d); lineTo(d, 0f); lineTo(0f, d); lineTo(-d, 0f); close()
    }
    val thin = Stroke(1.dp.toPx())
    onDrawBehind {
        val cols = ceil(size.width / u).toInt() + 1
        val rows = ceil(size.height / u).toInt() + 1
        for (ry in 0 until rows) {
            val ox = if (ry % 2 == 1) u / 2f else 0f
            for (cx in 0 until cols) {
                translate(cx * u - ox, ry * u) { drawPath(gul, gold.copy(alpha = 0.09f), style = thin) }
            }
        }
        // ýokarda ýuka altyn çäk we kiçijik romblar
        drawRect(gold.copy(alpha = 0.5f), Offset.Zero, Size(size.width, 1.dp.toPx()))
        var x = d * 2f
        while (x < size.width) {
            translate(x, 5.dp.toPx()) { drawPath(dia, gold.copy(alpha = 0.4f)) }
            x += d * 5f
        }
    }
}

internal val themes = listOf(
    Palette(Color(0xFF271E1A), Color(0xFF433634), Color(0xFF5C4037), Color(0xFFF3DED8)),
    Palette(Color(0xFF151C26), Color(0xFF2B3544), Color(0xFF344A66), Color(0xFFDCE6F5)),
    Palette(Color(0xFF000000), Color(0xFF222222), Color(0xFF383838), Color(0xFFFFFFFF)),
    // 4-nji: Milli (gyzyl halyň reňkleri, krem ýazuw, inçe altyn gyra)
    Palette(Color(0xFF2B0E0F), Color(0xFF4A1B1C), Color(0xFF6A2A20), Color(0xFFF8E9C9),
        milli = true, edge = Color(0x80D4AF5A)),
    // 5-nji: Ak (ýagty tema, awto-tema ýagty ulgam rejiminde ulanylýar)
    Palette(Color(0xFFE9EDF2), Color(0xFFFFFFFF), Color(0xFFCBD3DD), Color(0xFF1B1F24),
        edge = Color.Black.copy(alpha = 0.18f))
)

private const val GRID = "M3,3h7v7H3z M14,3h7v7h-7z M3,14h7v7H3z M14,14h7v7h-7z"
private const val STICKER = "M3,3h18v11l-7,7H3z M21,14h-7v7 M8,8v1 M15,8v1 M8,13q3,3 6,0"
private const val CLIP = "M8,4H5v17h14V4h-3 M8,2h8v5H8z"
private const val GEAR = "M9,12a3,3 0,1 0,6 0a3,3 0,1 0,-6 0 M5,12a7,7 0,1 0,14 0a7,7 0,1 0,-14 0 M12,2v3 M12,19v3 M2,12h3 M19,12h3 M5,5l2,2 M17,17l2,2 M19,5l-2,2 M7,17l-2,2"
private const val PAINT = "M12,3a9,9 0,0 0,0 18c3,0 0,-4 3,-5s6,1 6,-4c0,-5 -4,-9 -9,-9z M7,11v0.1 M10,7v0.1 M15,7v0.1"
private const val ARROW_L = "M15,5l-7,7l7,7"
private const val ARROW_R = "M9,5l7,7l-7,7"
private const val SMILE = "M3,12a9,9 0,1 0,18 0a9,9 0,1 0,-18 0 M8,14q4,4 8,0 M9,9v0.1 M15,9v0.1"
private const val SHIFT = "M12,3L3,12h5v8h8v-8h5z"
private const val DEL = "M8,5h14v14H8l-6,-7z M11,9l6,6 M17,9l-6,6"
private const val GLOBE = "M3,12a9,9 0,1 0,18 0a9,9 0,1 0,-18 0 M3,12h18 M12,3c-5,5 -5,13 0,18c5,-5 5,-13 0,-18"
private const val ENTER = "M20,6v7H5 M9,9l-4,4l4,4"
private const val ENTER_SEARCH = "M4,11a7,7 0,1 0,14 0a7,7 0,1 0,-14 0 M16,16l5,5"
private const val ENTER_GO = "M4,12h16 M14,6l6,6l-6,6"
private const val ENTER_DONE = "M5,13l4,4L19,7"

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
        cm.addPrimaryClipChangedListener(clipListener)
    }

    override fun onCreateInputView(): View {
        window.window!!.decorView.apply {
            setViewTreeLifecycleOwner(this@Keyboard)
            setViewTreeSavedStateRegistryOwner(this@Keyboard)
        }
        return ComposeView(this).apply { setContent { Board() } }
    }

    // app-da saýlanan tema klawiatura açylanda täzelenýär
    private val themeState = mutableIntStateOf(0)
    // bufer taryhy: diňe ýadyň içinde saklanýar (diske ýazylmaýar), servis ýapylanda arassalanýar
    private val clips = mutableStateListOf<String>()
    private val cm by lazy { getSystemService(ClipboardManager::class.java) }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { grabClip() }

    private fun grabClip() {
        val c = try { cm.primaryClip } catch (_: Exception) { null } ?: return
        if (c.itemCount == 0) return
        // parol dolandyryjylar "sensitive" diýip bellän nusgalary taryha goşmaýarys
        if (c.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) return
        val t = c.getItemAt(0).coerceToText(this).toString()
        if (t.isBlank() || t.length > 2000) return
        clips.remove(t)
        clips.add(0, t)
        while (clips.size > 20) clips.removeAt(clips.lastIndex)
    }

    private val autoTheme = mutableStateOf(false) // ulgam dark/ýagty rejimine görä tema
    private val keyH = mutableIntStateOf(52)       // düwme beýikligi (dp), sazlamalardan
    private val handState = mutableIntStateOf(0)   // 0 adaty, 1 çep el, 2 sag el
    private val langMask = mutableIntStateOf(7)    // işjeň diller (bit maskasy), sazlamalardan

    // meýdanyň görnüşine görä klawiatura özüni sazlaýar
    private val startTick = mutableIntStateOf(0)   // täze meýdana geçilende artýar
    private val capsTick = mutableIntStateOf(0)    // kursor/tekst üýtgände artýar
    private val kind = mutableIntStateOf(0)        // 0 tekst, 1 san/sene, 2 telefon
    private val leftKey = mutableStateOf(",")      // e-poçtada "@", salgyda "/"
    private val secure = mutableStateOf(false)     // parol: basylan harp ulaldylyp görkezilmeýär
    private val enterKind = mutableIntStateOf(0)   // 0 täze setir, 1 gözleg, 2 indiki/iber/git, 3 taýýar

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        themeState.intValue = prefs.getInt("theme", 0)
        langMask.intValue = prefs.getInt("langs", 7)
        keyH.intValue = prefs.getInt("keyh", 52).coerceIn(40, 64)
        handState.intValue = prefs.getInt("hand", 0).coerceIn(0, 2)
        grabClip()
        autoTheme.value = prefs.getBoolean("autotheme", false)
        registry.currentState = Lifecycle.State.RESUMED

        val t = info?.inputType ?: 0
        val cls = t and InputType.TYPE_MASK_CLASS
        val v = t and InputType.TYPE_MASK_VARIATION
        kind.intValue = when (cls) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_DATETIME -> 1
            InputType.TYPE_CLASS_PHONE -> 2
            else -> 0
        }
        leftKey.value = when {
            cls != InputType.TYPE_CLASS_TEXT -> ","
            v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> "@"
            v == InputType.TYPE_TEXT_VARIATION_URI -> "/"
            else -> ","
        }
        secure.value = when (cls) {
            InputType.TYPE_CLASS_TEXT -> v == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> v == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
        val opts = info?.imeOptions ?: 0
        val noAction = (opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        enterKind.intValue = if (noAction) 0 else when (opts and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEARCH -> 1
            EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_PREVIOUS -> 2
            EditorInfo.IME_ACTION_DONE -> 3
            else -> 0
        }
        if (!restarting) startTick.intValue++
        capsTick.intValue++
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        capsTick.intValue++
    }

    // sözlemiň başynda (ýa-da programmanyň soran ýerinde) Shift awtomatiki açylsyn
    private fun wantsCap(): Boolean {
        if (!prefs.getBoolean("autocap", true)) return false
        val t = currentInputEditorInfo?.inputType ?: return false
        if ((t and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        val mode = currentInputConnection?.getCursorCapsMode(t) ?: return false
        return mode != 0
    }

    // Enter: meýdanyň hereketini (gözleg, iber, git, indiki, taýýar) ýerine ýetirýär, ýogsam täze setir
    private fun enter() {
        val ic = currentInputConnection ?: return
        val ei = currentInputEditorInfo
        if (ei != null && (ei.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            if (ei.actionLabel != null) { ic.performEditorAction(ei.actionId); return }
            val a = ei.imeOptions and EditorInfo.IME_MASK_ACTION
            if (a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(a); return
            }
        }
        sendKeyChar('\n')
    }

    // landşaftda ulgamyň doly ekran giriş görnüşi açylmasyn
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onDestroy() {
        cm.removePrimaryClipChangedListener(clipListener)
        clips.clear()
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    private val prefs by lazy { getSharedPreferences("k", MODE_PRIVATE) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }

    // titreme we ses: sazlamalardan acyk/yapyk edilyar
    private fun feel(view: View, h: Int, fx: Int = -1) {
        if (prefs.getBoolean("haptic", true)) {
            val lvl = prefs.getInt("vib", 0).coerceIn(0, 3)
            if (lvl == 0) view.performHapticFeedback(h) else buzz(lvl)
        }
        if (fx >= 0 && prefs.getBoolean("sound", false)) audio?.playSoundEffect(fx, -1f)
    }

    // başga klawiaturalaryň sanawyny açýar (globe düwmesine uzak basylanda)
    private fun pickKeyboard() {
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    // titreme güýji: 1 gowşak, 2 orta, 3 güýçli (ulgamyň "touch vibration" sazlamasyna garaşly däl)
    private fun buzz(lvl: Int) {
        val v = getSystemService(Vibrator::class.java) ?: return
        val ms = longArrayOf(0, 8, 13, 20)[lvl]
        val amp = intArrayOf(0, 70, 140, 255)[lvl]
        v.vibrate(VibrationEffect.createOneShot(ms, if (v.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE))
    }

    // iki gezek boşluk: "söz " -> "söz. "
    private var lastSpace = 0L
    private fun space() {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        if (prefs.getBoolean("dblspace", true) && kind.intValue == 0 && !secure.value && now - lastSpace < 450) {
            val b = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (b.length == 2 && b[1] == ' ' && (b[0].isLetterOrDigit() || b[0] in ")]}\"'")) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpace = 0L
                return
            }
        }
        lastSpace = now
        ic.commitText(" ", 1)
    }

    private fun moveCursor(d: Int) {
        sendDownUpKeyEvents(if (d > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT)
    }

    private fun type(s: String) {
        currentInputConnection?.commitText(s, 1)
    }

    private fun paste() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip ?: return
        if (clip.itemCount > 0) type(clip.getItemAt(0).coerceToText(this).toString())
    }

    @Composable
    private fun effThemeIdx(): Int {
        if (!autoTheme.value) return themeState.intValue
        val night = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return if (night) (themeState.intValue.takeIf { it != 4 } ?: 0) else 4
    }

    @Composable
    private fun Board() {
        val view = LocalView.current
        var theme by themeState
        var lang by remember { mutableIntStateOf(prefs.getInt("lang", 1).coerceIn(0, langs.lastIndex)) }
        val enabledLangs = langs.indices.filter { langMask.intValue and (1 shl it) != 0 }.ifEmpty { listOf(0) }
        val cur = if (lang in enabledLangs) lang else enabledLangs[0]
        var shift by remember { mutableStateOf(false) }
        var caps by remember { mutableStateOf(false) }
        var lastShift by remember { mutableLongStateOf(0L) }
        var page by remember { mutableIntStateOf(0) } // 0 harplar, 1 ?123, 2 =\<, 3 1234
        var emoji by remember { mutableStateOf(false) }
        var quick by remember { mutableStateOf(false) } // çalt sazlamalar paneli
        var clipMode by remember { mutableStateOf(false) } // panel açyk bolanda: false emoji, true bufer
        var popup by remember { mutableStateOf<Alt?>(null) }
        var preview by remember { mutableStateOf<Preview?>(null) }
        LaunchedEffect(page, emoji, lang) { preview = null }
        val startId = startTick.intValue
        // täze meýdana geçilende: sahypany, Shift-i we emoji panelini täzeden sazla
        LaunchedEffect(startId) {
            caps = false; emoji = false; popup = null
            page = when (kind.intValue) { 1 -> 3; 2 -> 4; else -> 0 }
            shift = page == 0 && wantsCap()
        }
        // ýazylanda, öçürilende ýa-da kursor süýşende awtomatik uly harp
        // capsTick Board-yň içinde okalmaýar: her ýazylanda ähli düwmeler täzeden gurulmasyn
        LaunchedEffect(page) { if (page == 0 && !caps) shift = wantsCap() }
        LaunchedEffect(Unit) { snapshotFlow { capsTick.intValue }.collect { if (page == 0 && !caps) shift = wantsCap() } }
        val tp = themes[effThemeIdx()]
        val cBg by animateColorAsState(tp.bg, tween(350), label = "tBg")
        val cKey by animateColorAsState(tp.key, tween(350), label = "tKey")
        val cSpecial by animateColorAsState(tp.special, tween(350), label = "tSpecial")
        val cText by animateColorAsState(tp.text, tween(350), label = "tText")
        val p = Palette(cBg, cKey, cSpecial, cText)
        val round = RoundedCornerShape(7.dp)
        val land = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val strip = (LocalConfiguration.current.screenWidthDp * 0.2f).dp
        val hd = handState.intValue

        Box {
        Column(Modifier.fillMaxWidth().background(p.bg)
            .then(if (tp.milli) Modifier.milliBackground() else Modifier)
            .navigationBarsPadding()
            .padding(start = if (hd == 2) strip else 2.dp, end = if (hd == 1) strip else 2.dp)) {
            AnimatedContent(
                targetState = emoji,
                transitionSpec = {
                    (slideInVertically(tween(280)) { it / 4 } + fadeIn(tween(240))) togetherWith
                        (slideOutVertically(tween(200)) { it / 6 } + fadeOut(tween(160)))
                },
                label = "emoji"
            ) { em ->
            if (em) Column { if (quick) QuickPanel(p) { emoji = false } else if (clipMode) ClipPanel(p) { emoji = false } else EmojiPanel(p) { emoji = false } }
            else Column {
            Row(Modifier.fillMaxWidth().height(if (land) 40.dp else 48.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                Tool(GRID, p.text) { page = if (page == 0) 1 else 0; emoji = false }
                Tool(SMILE, p.text) { quick = false; clipMode = false; emoji = true }
                Tool(CLIP, p.text) { quick = false; clipMode = true; emoji = true }
                // uzak basylanda bir el rejimi çalyşýar: adaty -> çep -> sag
                Tool(GEAR, p.text, onLong = {
                    handState.intValue = (handState.intValue + 1) % 3
                    prefs.edit().putInt("hand", handState.intValue).apply()
                    feel(view, H_LONG)
                }) { quick = true; clipMode = false; emoji = true }
                Tool(PAINT, p.text) {
                    theme = (theme + 1) % themes.size
                    prefs.edit().putInt("theme", theme).apply()
                }
            }

            AnimatedContent(
                targetState = page,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    val d = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(260)) { it * d / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { -it * d / 5 } + fadeOut(tween(140)))
                },
                label = "page"
            ) { pg ->
            Column {
            if (pg == 3 || pg == 4) (if (pg == 4) listOf("123+-", "456#;", "789*") else listOf("123-+", "456/=", "789*")).forEachIndexed { i, row ->
                Row {
                    row.forEach { c -> Key(1f, p.key, round, onTap = { type("$c") }) { Text("$c", color = p.text, fontSize = 23.sp) } }
                    if (i == 2) Key(1f, p.special, round, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
                }
            } else {
            val rows = when (pg) { 1 -> symbols; 2 -> symbols2; else -> langs[cur].rows }
            val n = rows[0].length
            rows.forEachIndexed { i, row ->
                val side = maxOf((n - row.length) / 2f, if (i == 2) 1f else 0f)
                Row {
                    if (i == 2) Key(side, p.special, round, haptic = H_SPECIAL, onTap = {
                        if (page == 0) {
                            val now = System.currentTimeMillis()
                            if (caps) { caps = false; shift = false }
                            else if (now - lastShift < 400) { caps = true; shift = true; feel(view, H_LONG) }
                            else shift = !shift
                            lastShift = now
                        } else page = 3 - page
                    }) {
                        if (pg == 0) {
                            Crossfade(targetState = shift, animationSpec = tween(160), label = "sh") { Icon(SHIFT, p.text, it) }
                            val capA by animateFloatAsState(if (caps) 1f else 0f, tween(180), label = "capsBar")
                            Box(
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(14.dp, 3.dp)
                                    .graphicsLayer { alpha = capA; scaleX = capA; scaleY = capA }
                                    .background(p.text)
                            )
                        }
                        else Text(if (pg == 1) "=\\<" else "?123", color = p.text, fontSize = 16.sp)
                    }
                    else if (side > 0f) Spacer(Modifier.weight(side))
                    row.forEachIndexed { x, c ->
                        val s = if (shift && pg == 0) c.uppercase() else "$c"
                        val digit = if (i == 0 && pg == 0 && x < 10) "${(x + 1) % 10}" else null
                        var extra = variants[c].orEmpty().map { ch -> val u = ch.uppercase(); if (shift && u.length == 1) u else "$ch" }
                        if (digit != null) extra = if (c in "euioy") extra + digit else listOf(digit) + extra
                        Key(
                            1f, p.key, round,
                            alts = extra.ifEmpty { null },
                            preview = s,
                            onPreview = { if (!secure.value && prefs.getBoolean("popup", true)) preview = it },
                            onPreviewEnd = { if (preview === it) preview = null },
                            onAlt = { popup = it },
                            onPick = { type(it); shift = caps },
                            onTap = { type(s); shift = caps }
                        ) {
                            if (digit != null) Text(digit, Modifier.align(Alignment.TopEnd).padding(end = 3.dp), p.text, fontSize = 10.sp)
                            Text(s, color = p.text, fontSize = 23.sp)
                        }
                    }
                    if (i == 2) Key(side, p.special, round, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
                    else if (side > 0f) Spacer(Modifier.weight(side))
                }
            }
            }
            }
            }

            Row {
                val letters = page == 0 && !em
                Key(1.6f, p.special, CircleShape, haptic = H_SPECIAL, onTap = { page = if (letters) 1 else 0; emoji = false }) {
                    Crossfade(targetState = letters, animationSpec = tween(150), label = "abc") { l -> Text(if (l) "?123" else "ABC", color = p.text, fontSize = 16.sp) }
                }
                val left = when (page) { 2 -> "<"; 0 -> leftKey.value; else -> "," }
                val emojiKey = letters && left == ","
                Key(1f, p.special, round, long = if (emojiKey) { { quick = false; clipMode = false; emoji = true } } else null, onTap = { type(left) }) {
                    if (emojiKey) Canvas(Modifier.align(Alignment.TopCenter).padding(top = 5.dp).size(15.dp)) {
                        val w = size.width
                        drawCircle(p.text)
                        drawCircle(p.special, w * 0.09f, Offset(w * 0.34f, w * 0.38f))
                        drawCircle(p.special, w * 0.09f, Offset(w * 0.66f, w * 0.38f))
                        drawArc(p.special, 20f, 140f, false, Offset(w * 0.25f, w * 0.25f), Size(w * 0.5f, w * 0.5f), style = Stroke(w * 0.1f, cap = StrokeCap.Round))
                    }
                    Text(left, Modifier.align(if (emojiKey) Alignment.BottomCenter else Alignment.Center), p.text, fontSize = 20.sp)
                }
                Key(1f, p.key, round, haptic = H_SPECIAL, long = if (letters) { { pickKeyboard() } } else null, onTap = {
                    emoji = false
                    when {
                        letters -> if (enabledLangs.size > 1) {
                            lang = enabledLangs[(enabledLangs.indexOf(cur) + 1) % enabledLangs.size]
                            prefs.edit().putInt("lang", lang).apply()
                        } else this@Keyboard.switchToNextInputMethod(false)
                        page == 3 || page == 4 -> page = 1
                        else -> page = 3
                    }
                }) {
                    Crossfade(targetState = letters, animationSpec = tween(150), label = "globe") { l ->
                        if (l) Icon(GLOBE, p.text)
                        else Text(if (page == 3 || page == 4) "?123" else "12\n34", color = p.text, fontSize = 12.sp, lineHeight = 13.sp)
                    }
                }
                val numeric = page == 3 || page == 4
                Key(4.2f, p.key, round, swipe = if (numeric) null else ({ d: Int -> moveCursor(d) }), sound = AudioManager.FX_KEYPRESS_SPACEBAR, onTap = { if (numeric) type("0") else space() }) {
                    AnimatedContent(
                        targetState = if (numeric) "0" else langs[cur].name,
                        transitionSpec = {
                            (slideInVertically(tween(200)) { it / 2 } + fadeIn(tween(200))) togetherWith
                                (slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(120)))
                        },
                        contentAlignment = Alignment.Center,
                        label = "lang"
                    ) { t -> Text(t, color = p.text, fontSize = if (t == "0") 23.sp else 14.sp) }
                }
                val right = if (page == 2) ">" else "."
                Key(
                    1f, p.special, round,
                    alts = if (letters && right == ".") listOf("!", "?", ",", ":", ";", "'", "\"", "-") else null,
                    onAlt = { popup = it }, onPick = { type(it) },
                    onTap = { type(right) }
                ) { Text(right, color = p.text, fontSize = 23.sp) }
                Key(1.6f, p.special, CircleShape, haptic = H_OK, sound = AudioManager.FX_KEYPRESS_RETURN, onTap = { enter() }) {
                    Icon(when (enterKind.intValue) { 1 -> ENTER_SEARCH; 2 -> ENTER_GO; 3 -> ENTER_DONE; else -> ENTER }, p.text)
                }
            }
            }
            }
            Spacer(Modifier.height(6.dp))
        }
        popup?.let { Variants(it, p) }
        PreviewCard(preview, p)
        if (hd != 0) Box(
            Modifier.align(if (hd == 1) Alignment.CenterEnd else Alignment.CenterStart).width(strip).fillMaxHeight()
                .clickable { handState.intValue = 0; prefs.edit().putInt("hand", 0).apply() },
            Alignment.Center
        ) { Icon(if (hd == 1) ARROW_R else ARROW_L, p.text) }
        }
    }

    @Composable
    private fun EmojiPanel(p: Palette, onAbc: () -> Unit) {
        var faces by remember { mutableStateOf(false) }
        val round = RoundedCornerShape(7.dp)
        val height = Modifier.fillMaxWidth().height(panelHeight())
        if (faces) Column(height, Arrangement.Center) {
            kaomoji.forEach { line ->
                Row { line.forEach { k -> Key(1f, p.key, round, onTap = { type(k) }) { Text(k, color = p.text, fontSize = 16.sp, maxLines = 1) } } }
            }
        } else AndroidView(
            factory = { context ->
                EmojiPickerView(ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault)).apply {
                    emojiGridColumns = 8
                    setOnEmojiPickedListener { type(it.emoji) }
                }
            },
            modifier = height
        )
        Row {
            Key(1.4f, p.bg, CircleShape, haptic = H_SPECIAL, onTap = onAbc) { Text("ABC", color = p.text, fontSize = 16.sp) }
            Key(1.6f, if (faces) p.key else p.special, CircleShape, onTap = { faces = false }) { Text("☺", color = p.text, fontSize = 22.sp) }
            Key(1.6f, if (faces) p.special else p.key, CircleShape, onTap = { faces = true }) { Text(":-)", color = p.text, fontSize = 16.sp) }
            Key(1.4f, p.bg, CircleShape, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
        }
    }

    private fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).putExtra("settings", true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    @Composable
    private fun RowScope.Flag(p: Palette, label: String, key: String, def: Boolean, tick: Int, bump: () -> Unit) {
        val on = prefs.getBoolean(key, def)
        Key(1f, if (on) p.special else p.key, RoundedCornerShape(7.dp), onTap = {
            prefs.edit().putBoolean(key, !on).apply()
            autoTheme.value = prefs.getBoolean("autotheme", false)
            bump()
        }) {
            Text(if (on) "✓ $label" else label, color = p.text.copy(alpha = if (on) 1f else 0.6f), fontSize = 13.sp, maxLines = 1)
        }
    }

    // gear düwmesi: programmadan çykmazdan klawiaturanyň içinde çalt sazlamalar
    @Composable
    private fun QuickPanel(p: Palette, onAbc: () -> Unit) {
        val round = RoundedCornerShape(7.dp)
        val view = LocalView.current
        var tick by remember { mutableIntStateOf(0) }
        val vib = prefs.getInt("vib", 0).coerceIn(0, 3)
        Column(Modifier.fillMaxWidth().height(panelHeight())) {
            Row {
                Flag(p, "Titreme", "haptic", true, tick) { tick++ }
                Flag(p, "Ses", "sound", false, tick) { tick++ }
                Key(1f, p.key, round, onTap = { prefs.edit().putInt("vib", (vib + 1) % 4).apply(); tick++; feel(view, H_KEY) }) {
                    Text("Güýç: " + listOf("Ulgam", "Gowşak", "Orta", "Güýçli")[vib], color = p.text, fontSize = 13.sp, maxLines = 1)
                }
            }
            Row {
                Flag(p, "Uly harp", "autocap", true, tick) { tick++ }
                Flag(p, "Nokat", "dblspace", true, tick) { tick++ }
                Flag(p, "Önizleme", "popup", true, tick) { tick++ }
            }
            Row {
                Flag(p, "Awto tema", "autotheme", false, tick) { tick++ }
                Key(1f, p.key, round, onTap = {
                    handState.intValue = (handState.intValue + 1) % 3
                    prefs.edit().putInt("hand", handState.intValue).apply()
                }) { Text("El: " + listOf("Adaty", "Çep", "Sag")[handState.intValue], color = p.text, fontSize = 13.sp, maxLines = 1) }
                Key(1f, p.key, round, onTap = { openSettings() }) { Text("Sazlamalar ↗", color = p.text, fontSize = 13.sp, maxLines = 1) }
            }
        }
        Row {
            Key(1.4f, p.bg, CircleShape, haptic = H_SPECIAL, onTap = onAbc) { Text("ABC", color = p.text, fontSize = 16.sp) }
            Key(1.4f, p.bg, CircleShape, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
        }
    }

    // emoji/bufer panelinen jemi beýikligi esasy klawiatura bilen deň bolsun (ýokarky panel + 3 hatar + aşaky hatar)
    @Composable
    private fun panelHeight(): Dp {
        val land = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val kh = (keyH.intValue * (if (land) 0.78f else 1f)).dp
        return (if (land) 40.dp else 48.dp) + kh * 3
    }

    @Composable
    private fun ClipPanel(p: Palette, onAbc: () -> Unit) {
        val round = RoundedCornerShape(7.dp)
        fun act(id: Int) { currentInputConnection?.performContextMenuAction(id) }
        Column(Modifier.fillMaxWidth().height(panelHeight())) {
            Row {
                Key(1f, p.special, round, onTap = { act(android.R.id.selectAll) }) { Text("Hemmesi", color = p.text, fontSize = 14.sp, maxLines = 1) }
                Key(1f, p.special, round, onTap = { act(android.R.id.cut) }) { Text("Kes", color = p.text, fontSize = 14.sp, maxLines = 1) }
                Key(1f, p.special, round, onTap = { act(android.R.id.copy) }) { Text("Göçür", color = p.text, fontSize = 14.sp, maxLines = 1) }
                Key(1f, p.special, round, onTap = { act(android.R.id.paste) }) { Text("Ýelme", color = p.text, fontSize = 14.sp, maxLines = 1) }
            }
            Row {
                listOf("◀" to KeyEvent.KEYCODE_DPAD_LEFT, "▲" to KeyEvent.KEYCODE_DPAD_UP,
                    "▼" to KeyEvent.KEYCODE_DPAD_DOWN, "▶" to KeyEvent.KEYCODE_DPAD_RIGHT).forEach { (t, code) ->
                    Key(1f, p.key, round, repeat = true, onTap = { sendDownUpKeyEvents(code) }) { Text(t, color = p.text, fontSize = 16.sp) }
                }
                Key(1f, p.key, round, onTap = { act(android.R.id.undo) }) { Text("↶", color = p.text, fontSize = 20.sp) }
                Key(1f, p.key, round, onTap = { act(android.R.id.redo) }) { Text("↷", color = p.text, fontSize = 20.sp) }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 4.dp)) {
                if (clips.isEmpty()) Text("Bufer taryhy boş", color = p.text.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(12.dp))
                clips.toList().forEach { c ->
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp).clip(round).background(p.key)
                            .border(1.dp, themes[effThemeIdx()].edge, round)
                            .clickable { type(c) }.padding(12.dp, 10.dp)
                    ) { Text(c, color = p.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        Row {
            Key(1.4f, p.bg, CircleShape, haptic = H_SPECIAL, onTap = onAbc) { Text("ABC", color = p.text, fontSize = 16.sp) }
            Key(2f, p.special, CircleShape, onTap = { clips.clear() }) { Text("Arassala", color = p.text, fontSize = 15.sp) }
            Key(1.4f, p.bg, CircleShape, repeat = true, onTap = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }) { Icon(DEL, p.text) }
        }
    }

    @Composable
    private fun BoxScope.Variants(a: Alt, p: Palette) {
        Box(Modifier.matchParentSize().background(p.bg.copy(alpha = 0.55f)))
        val rows = a.items.chunked(a.cols)
        val width = 46.dp * a.cols + 16.dp
        val height = 48.dp * rows.size + 16.dp
        val screen = LocalView.current.width
        Column(
            Modifier.offset {
                IntOffset(
                    (a.x - width.toPx() / 2).roundToInt().coerceIn(0, maxOf(0, screen - width.roundToPx())),
                    (a.top - height.toPx()).roundToInt().coerceAtLeast(0)
                )
            }.width(width).clip(RoundedCornerShape(30.dp)).background(p.key).padding(8.dp)
        ) {
            rows.forEachIndexed { r, line ->
                Row {
                    line.forEachIndexed { c, v ->
                        val on = r * a.cols + c == a.sel
                        Box(
                            Modifier.size(46.dp, 48.dp).padding(horizontal = 1.dp, vertical = 2.dp)
                                .clip(CircleShape).background(if (on) Color(0xFFFFB593) else Color.Transparent),
                            Alignment.Center
                        ) { Text(v, color = if (on) Color(0xFF5A1C00) else p.text, fontSize = 24.sp) }
                    }
                }
            }
        }
    }

    @Composable
    private fun BoxScope.PreviewCard(cur: Preview?, p: Palette) {
        val holder = remember { arrayOfNulls<Preview>(1) }
        if (cur != null) holder[0] = cur
        val a = holder[0] ?: return
        val w = 52.dp
        val h = 46.dp
        val shape = RoundedCornerShape(18.dp)
        val screen = LocalView.current.width
        AnimatedVisibility(
            visible = cur != null,
            modifier = Modifier.offset {
                IntOffset(
                    (a.x - w.toPx() / 2).roundToInt().coerceIn(0, maxOf(0, screen - w.roundToPx())),
                    (a.top - h.toPx() - 2.dp.toPx()).roundToInt().coerceAtLeast(0)
                )
            },
            enter = scaleIn(
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                0.55f, TransformOrigin(0.5f, 1f)
            ) + fadeIn(tween(70)),
            exit = scaleOut(tween(150), 0.8f, TransformOrigin(0.5f, 1f)) + fadeOut(tween(150))
        ) {
            Box(
                Modifier.size(w, h).shadow(8.dp, shape).clip(shape).background(p.special)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
                Alignment.Center
            ) { Text(a.text, color = p.text, fontSize = 26.sp) }
        }
    }

    @Composable
    private fun Tool(icon: String, color: Color, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).pointerInput(onLong != null) {
                detectTapGestures(onTap = { onClick() }, onLongPress = if (onLong != null) { _ -> onLong() } else null)
            },
            Alignment.Center
        ) { Icon(icon, color) }
    }

    @Composable
    private fun RowScope.Key(
        weight: Float,
        color: Color,
        shape: Shape,
        repeat: Boolean = false,
        long: (() -> Unit)? = null,
        alts: List<String>? = null,
        preview: String? = null,
        onPreview: (Preview) -> Unit = {},
        onPreviewEnd: (Preview) -> Unit = {},
        onAlt: (Alt?) -> Unit = {},
        onPick: (String) -> Unit = {},
        swipe: ((Int) -> Unit)? = null,
        haptic: Int = H_KEY,
        sound: Int = AudioManager.FX_KEYPRESS_STANDARD,
        onTap: () -> Unit,
        content: @Composable BoxScope.() -> Unit
    ) {
        val tap by rememberUpdatedState(onTap)
        val keyHeight = (keyH.intValue * (if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) 0.78f else 1f)).dp
        val edge = themes[effThemeIdx()].edge
        val hold by rememberUpdatedState(long)
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val hasLong = long != null
        val pick by rememberUpdatedState(onPick)
        val show by rememberUpdatedState(onAlt)
        val pvText by rememberUpdatedState(preview)
        val pvShow by rememberUpdatedState(onPreview)
        val pvEnd by rememberUpdatedState(onPreviewEnd)
        val swp by rememberUpdatedState(swipe)
        var center by remember { mutableFloatStateOf(0f) }
        var top by remember { mutableFloatStateOf(0f) }
        var pressed by remember { mutableStateOf(false) }
        // basylanda duwme yagtylyar, gradient bilen uytgeyar, azajyk kicelyar, goyberilende yuwas gaydyar
        val amt = animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 40 else 260), label = "keyAmt")
        val sc by animateFloatAsState(
            if (pressed) 0.93f else 1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "keyScale"
        )
        // ripple: basylan nokatdan yayrayan tolkun
        val rr = remember { Animatable(0f) }
        val ra = remember { Animatable(0f) }
        var origin by remember { mutableStateOf(Offset.Zero) }
        val fade = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
        fun rippleStart(at: Offset) {
            fade[0]?.cancel()
            origin = at
            scope.launch {
                rr.snapTo(0f); ra.snapTo(1f)
                rr.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
        }
        fun rippleEnd() {
            fade[0]?.cancel()
            fade[0] = scope.launch { delay(60); ra.animateTo(0f, tween(300)) }
        }
        fun downFeel() {
            if (repeat) feel(view, H_SPECIAL, AudioManager.FX_KEYPRESS_DELETE) else feel(view, haptic, sound)
        }
        fun begin(): Preview? = pvText?.let { Preview(it, center, top).also { p -> pvShow(p) } }
        fun end(p: Preview?, wait: Long) {
            if (p == null) return
            if (wait == 0L) pvEnd(p) else scope.launch { delay(wait); pvEnd(p) }
        }
        Box(
            Modifier.weight(weight).height(keyHeight)
                .onGloballyPositioned { center = it.positionInRoot().x + it.size.width / 2; top = it.positionInRoot().y }
                .then(if (alts != null) Modifier.pointerInput(alts) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pressed = true
                        rippleStart(down.position)
                        val pv = begin()
                        downFeel()
                        try {
                            val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() != null }
                            if (up == true) { tap(); end(pv, 90) }
                            else if (up == null) {
                                end(pv, 0)
                                val cols = if (alts.size <= 3) alts.size else if (alts.size <= 6) 3 else 4
                                val first = alts.indexOfFirst { it == "\u0148" || it == "\u0147" }.coerceAtLeast(0)
                                // sag tarapdaky duwmelerde tertip tersine owrulyar, ekrandan cykmaz yaly
                                val items = if (first == 0 && center > view.width / 2) alts.chunked(cols).flatMap { it.reversed() } else alts
                                val start = items.indexOf(alts[first])
                                var sel = start
                                var lastSel = start
                                show(Alt(items, sel, cols, center, top))
                                feel(view, H_LONG)
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    val move = change.position - down.position
                                    val col = (start % cols + (move.x / 46.dp.toPx()).roundToInt()).coerceIn(0, cols - 1)
                                    val row = (start / cols + (move.y / 48.dp.toPx()).roundToInt()).coerceIn(0, (items.size - 1) / cols)
                                    sel = (row * cols + col).coerceAtMost(items.lastIndex)
                                    if (sel != lastSel) { lastSel = sel; feel(view, H_TICK) }
                                    show(Alt(items, sel, cols, center, top))
                                    change.consume()
                                    if (!change.pressed) { pick(items[sel]); break }
                                }
                                show(null)
                            } else end(pv, 0)
                        } finally {
                            pressed = false
                            rippleEnd()
                        }
                    }
                } else if (swipe != null) Modifier.pointerInput(true) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pressed = true
                        rippleStart(down.position)
                        downFeel()
                        var moved = false
                        var acc = 0f
                        val step = 12.dp.toPx()
                        try {
                            while (true) {
                                val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) { if (!moved) tap(); break }
                                if (!moved && abs(ch.position.x - down.position.x) > viewConfiguration.touchSlop) moved = true
                                if (moved) {
                                    acc += ch.position.x - ch.previousPosition.x
                                    while (acc >= step) { swp?.invoke(1); acc -= step; feel(view, H_TICK) }
                                    while (acc <= -step) { swp?.invoke(-1); acc += step; feel(view, H_TICK) }
                                    ch.consume()
                                }
                            }
                        } finally {
                            pressed = false
                            rippleEnd()
                        }
                    }
                } else Modifier.pointerInput(repeat, hasLong) {
                    detectTapGestures(
                        onPress = { at ->
                            pressed = true
                            rippleStart(at)
                            val pv = begin()
                            downFeel()
                            var job: kotlinx.coroutines.Job? = null
                            if (!hasLong) {
                                tap()
                                job = if (repeat) scope.launch {
                                    delay(380)
                                    var wait = 120L
                                    var n = 0
                                    while (true) {
                                        tap()
                                        n++
                                        if (wait >= 50L || n % 3 == 0) feel(view, H_TICK, AudioManager.FX_KEYPRESS_DELETE)
                                        delay(wait)
                                        if (n % 3 == 0 && wait > 28L) wait = maxOf(28L, (wait * 0.82f).toLong())
                                    }
                                } else null
                            }
                            tryAwaitRelease()
                            job?.cancel()
                            pressed = false
                            rippleEnd()
                            end(pv, 90)
                        },
                        onTap = if (hasLong) { _ -> tap() } else null,
                        onLongPress = if (hasLong) { _ -> hold?.invoke() } else null
                    )
                })
                // padding pointerInput-den son: duwmelerin arasyndaky bosluga basylsa-da yazyar
                .padding(horizontal = 2.dp, vertical = 5.dp)
                .graphicsLayer { scaleX = sc; scaleY = sc }
                .clip(shape)
                .drawBehind {
                    val a = amt.value
                    val topC = lerp(color, Color.White, 0.05f + 0.25f * a)
                    val botC = lerp(lerp(color, Color.Black, 0.08f), lerp(color, Color.White, 0.12f), a)
                    drawRect(Brush.verticalGradient(listOf(topC, botC)))
                    if (ra.value > 0.01f) {
                        val c = Offset(origin.x - 2.dp.toPx(), origin.y - 5.dp.toPx())
                        drawCircle(
                            Color.White.copy(alpha = 0.26f * ra.value * (1f - 0.6f * rr.value)),
                            radius = rr.value * size.maxDimension,
                            center = c
                        )
                    }
                }
                .border(1.dp, edge, shape),
            Alignment.Center,
            content = content
        )
    }
}
