package com.umutk.pulse.extras.keyboard

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Toast
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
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
import java.util.Locale
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** What the floating pad has typed (for the games and the places with no field): copied out to the clipboard by its button. */
object AccessScratch {
    var text by mutableStateOf("")
}

/** The settings of the accessibility keyboard: its own switch, separate from the input method's floating mode. */
object AccessKeyboard {
    private const val PREFS = "pulse_access_kb"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun on(c: Context) = prefs(c).getBoolean("on", false)
    fun setOn(c: Context, v: Boolean) { prefs(c).edit().putBoolean("on", v).apply(); AccessKeyboardService.instance?.applyEvents(); if (v) com.umutk.pulse.features.ServiceJanitor.wake(c, "com.umutk.pulse.extras.keyboard.AccessKeyboardService") }
    /** The strip that opens by itself when a field is focused (it keeps the phone's own keyboard down): off, the phone's keyboard comes up as usual and the floating one is opened by its button. */
    fun auto(c: Context) = prefs(c).getBoolean("auto", false)
    /** With no field focused, the keys go to the app in front as key presses (Shizuku or root), not into the pad's box. */
    fun keysToApp(c: Context) = prefs(c).getBoolean("keysToApp", true)
    fun setKeysToApp(c: Context, v: Boolean) = prefs(c).edit().putBoolean("keysToApp", v).apply()
    fun keepButtonVisible(c: Context) = prefs(c).getBoolean("keepButtonVisible", false)
    fun setKeepButtonVisible(c: Context, visible: Boolean) = prefs(c).edit().putBoolean("keepButtonVisible", visible).apply()
    fun suppressButtonUntilChanged(c: Context) = prefs(c).edit().putBoolean("buttonSuppressed", true).apply()
    fun clearButtonSuppression(c: Context) = prefs(c).edit().remove("buttonSuppressed").apply()
    fun buttonSuppressed(c: Context) = prefs(c).getBoolean("buttonSuppressed", false)
    /** Where the floating keyboard was left (pixels from the left and the top of the screen); -1 before it was ever moved. */
    fun padX(c: Context) = prefs(c).getInt("padX", -1)
    fun padY(c: Context) = prefs(c).getInt("padY", -1)
    fun setPad(c: Context, x: Int, y: Int) = prefs(c).edit().putInt("padX", x).putInt("padY", y).apply()
    fun padWidthRatio(c: Context) = prefs(c).getFloat("padWidthRatio", -1f)
    fun setPadWidthRatio(c: Context, ratio: Float) = prefs(c).edit().putFloat("padWidthRatio", ratio.coerceIn(.52f, .98f)).apply()
    fun padHeightScale(c: Context) = prefs(c).getFloat("padHeightScale", 1f).coerceIn(.55f, 1.5f)
    fun setPadHeightScale(c: Context, scale: Float) = prefs(c).edit().putFloat("padHeightScale", scale.coerceIn(.55f, 1.5f)).apply()
    fun bubbleX(c: Context) = prefs(c).getInt("bubbleX", -1)
    fun bubbleY(c: Context) = prefs(c).getInt("bubbleY", -1)
    fun setBubble(c: Context, x: Int, y: Int) = prefs(c).edit().putInt("bubbleX", x).putInt("bubbleY", y).apply()

    /** Whether Pulse's accessibility keyboard is switched on in the phone's accessibility settings. */
    fun serviceEnabled(c: Context): Boolean {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(c, AccessKeyboardService::class.java)
        return s.split(':').any { it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true) }
    }
}

/** Keeps the Compose keyboard alive in a window of its own (no activity behind it). */
private class AccessOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
    fun start() { ctl.performRestore(Bundle()); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
}

/**
 * The floating keyboard of the accessibility service: when a text field is focused in any app, a keyboard window
 * is drawn over the screen (anywhere, dragged by its handle) and the keys write into the focused field.
 * It needs no overlay permission: the accessibility service draws it. Switched on by [AccessKeyboard].
 */
class AccessKeyboardService : AccessibilityService() {
    private var wm: WindowManager? = null
    private var view: ComposeView? = null
    private var owner: AccessOwner? = null
    // The optional button and the pad it opens (a text area with the keys when no field is focused).
    private var bubble: ComposeView? = null
    private var bubbleOwner: AccessOwner? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var pad: ComposeView? = null
    private var padOwner: AccessOwner? = null
    private var padParams: WindowManager.LayoutParams? = null

    override fun onServiceConnected() {
        KeyInject.apkPath = applicationInfo.sourceDir
        super.onServiceConnected()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        applyEvents()
        if (AccessKeyboard.on(this)) {
            refreshBubbleVisibility()
            if (KbAnywhere.consumePendingShow(this)) showPad()
        }
    }

    /** The button at the screen's bottom right: always there while the keyboard is on, so it works in games too. */
    private fun showBubble() {
        if (bubble != null) return
        val w = wm ?: return
        val d = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = AccessKeyboard.bubbleX(this@AccessKeyboardService).takeIf { it >= 0 }
                ?.coerceIn(0, d.widthPixels - (40 * d.density).toInt())
                ?: (d.widthPixels - (40 * d.density).toInt()).coerceAtLeast(0)
            y = AccessKeyboard.bubbleY(this@AccessKeyboardService).takeIf { it >= 0 }
                ?.coerceIn(0, d.heightPixels - (40 * d.density).toInt())
                ?: (d.heightPixels * .72f).toInt()
        }
        bubbleParams = params
        val o = AccessOwner().also { it.start() }
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setContent {
                Box(
                    Modifier.size(36.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(onDragEnd = {
                                AccessKeyboard.setBubble(this@AccessKeyboardService, params.x, params.y)
                            }) { _, drag ->
                                val m = resources.displayMetrics
                                params.x = (params.x + drag.x.toInt()).coerceIn(0, (m.widthPixels - size.width).coerceAtLeast(0))
                                params.y = (params.y + drag.y.toInt()).coerceIn(0, (m.heightPixels - size.height).coerceAtLeast(0))
                                runCatching { w.updateViewLayout(this@apply, params) }
                            }
                        }
                        .clickable { togglePad() },
                    contentAlignment = Alignment.Center,
                ) {
                    PIcon("keyboard", Color.White.copy(alpha = .8f), 20.dp)
                }
            }
        }
        bubble = v; bubbleOwner = o
        runCatching { w.addView(v, params) }.onFailure { bubble = null; bubbleParams = null; o.stop(); bubbleOwner = null }
    }

    private fun hideBubble() {
        val v = bubble ?: return
        runCatching { wm?.removeView(v) }
        bubbleOwner?.stop(); bubbleOwner = null; bubble = null; bubbleParams = null
    }

    private fun togglePad() {
        if (pad != null) hidePad() else showPad()
        refreshBubbleVisibility()
    }

    fun refreshBubbleVisibility() {
        if (pad == null && AccessKeyboard.on(this) && AccessKeyboard.keepButtonVisible(this) && !AccessKeyboard.buttonSuppressed(this)) showBubble() else hideBubble()
    }

    fun hideFloatingButton() = hideBubble()

    /** A field of the app in front has the focus: the keys write into it; otherwise into the box of the floating keyboard. */
    private var hasField by mutableStateOf(false)
    private var padState: KbState? = null

    /**
     * The floating keyboard: the whole Pulse keyboard (its look, languages, emoji, clipboard and menu) in a window of its own that stays open on top of any app or game,
     * moved by its handle. It writes into the field that has the focus, and into a box of its own where there is none. It never takes focus; while open, it keeps the phone's keyboard hidden.
     */
    /**
     * What the system sends this service: nothing while the floating keyboard is off (it used to get every screen change of every app and asked for the focused field
     * each time, the processor cost of an idle phone); focus and window changes while it is on; every content change only while the pad is open.
     */
    fun applyEvents() {
        runCatching {
            val i = serviceInfo ?: return
            val want = if (!AccessKeyboard.on(this)) 0
                else AccessibilityEvent.TYPE_VIEW_FOCUSED or AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or (if (pad != null) AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED else 0)
            if (i.eventTypes != want) { i.eventTypes = want; serviceInfo = i }
        }
    }

    private fun showPad() {
        if (pad != null) return
        val w = wm ?: return
        KeyboardPrefs.load(this)
        val d = resources.displayMetrics
        val land = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val params = WindowManager.LayoutParams(
            (d.widthPixels * AccessKeyboard.padWidthRatio(this).takeIf { it > 0f }?.coerceIn(.52f, .98f).let { it ?: if (land) .62f else .94f }).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val sx = AccessKeyboard.padX(this@AccessKeyboardService); val sy = AccessKeyboard.padY(this@AccessKeyboardService)
            x = if (sx >= 0) sx.coerceIn(0, (d.widthPixels - width).coerceAtLeast(0)) else ((d.widthPixels - width) / 2)
            y = if (sy >= 0) sy.coerceIn(0, (d.heightPixels * 0.8f).toInt()) else (d.heightPixels * 0.45f).toInt()
        }
        padParams = params
        val st = KbState().apply {
            dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
            lang = KeyboardPrefs.langList().first()
            suggestionQuery = this@AccessKeyboardService.suggestionWord()
            overlayScaleY = AccessKeyboard.padHeightScale(this@AccessKeyboardService)
        }
        padState = st
        val act = OverlayActions(this, st)
        val o = AccessOwner().also { it.start() }
        var queued = false
        val v = ComposeView(this).apply {
            // a drag moves or sizes the window many times a frame: the moves are gathered and the window laid out once, on the next frame
            fun relayout() { if (!queued) { queued = true; postOnAnimation { queued = false; runCatching { w.updateViewLayout(this, params) } } } }
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setContent {
                val keyTheme = KeyboardThemes.of(KeyboardPrefs.theme, st.dark).tuned()
                var resizing by remember { mutableStateOf(false) }
                Box(Modifier.clip(RoundedCornerShape(16.dp)).background(keyTheme.bg)) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.weight(1f).fillMaxSize().pointerInput(Unit) {
                                    detectDragGestures(onDragEnd = { AccessKeyboard.setPad(this@AccessKeyboardService, params.x, params.y) }) { _, drag ->
                                        val m = resources.displayMetrics
                                        params.x = (params.x + drag.x.toInt()).coerceIn(0, (m.widthPixels - params.width).coerceAtLeast(0))
                                        params.y = (params.y + drag.y.toInt()).coerceIn(0, (m.heightPixels * 0.9f).toInt())
                                        relayout()
                                    }
                                },
                                contentAlignment = Alignment.Center,
                            ) { Box(Modifier.width(64.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(keyTheme.sub.copy(alpha = .7f))) }
                            Text("×", color = keyTheme.text, fontSize = 20.sp, modifier = Modifier.clickable { hidePad() }.padding(horizontal = 14.dp))
                        }
                        CompositionLocalProvider(LocalOverlayKb provides true, LocalOverlayScaleY provides st.overlayScaleY) { KeyboardView(st, act) }
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(28.dp).pointerInput(Unit) {
                            var startWidth = 0f
                            var startHeightScale = 1f
                            var startWidthRatio = 1f
                            var dragX = 0f
                            var dragY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    val m = resources.displayMetrics
                                    startWidth = params.width.toFloat()
                                    startWidthRatio = startWidth / m.widthPixels.coerceAtLeast(1)
                                    startHeightScale = st.overlayScaleY
                                    dragX = 0f
                                    dragY = 0f
                                    resizing = true
                                },
                                onDragEnd = {
                                    AccessKeyboard.setPadWidthRatio(this@AccessKeyboardService, params.width.toFloat() / resources.displayMetrics.widthPixels.coerceAtLeast(1))
                                    AccessKeyboard.setPadHeightScale(this@AccessKeyboardService, st.overlayScaleY)
                                    resizing = false
                                },
                                onDragCancel = { resizing = false },
                            ) { change, drag ->
                                change.consume()
                                dragX += drag.x
                                dragY += drag.y
                                val m = resources.displayMetrics
                                val normalizedDrag = (dragX / startWidth.coerceAtLeast(1f) +
                                    dragY / (m.heightPixels * startHeightScale).coerceAtLeast(1f)) / 2f
                                val factor = (1f + normalizedDrag).coerceIn(
                                    maxOf(.52f / startWidthRatio, .55f / startHeightScale),
                                    minOf(.98f / startWidthRatio, 1.5f / startHeightScale),
                                )
                                params.width = (startWidth * factor).toInt()
                                st.overlayScaleY = startHeightScale * factor
                                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                                // smooth: the size is saved once when the finger lifts (not on every move), and the window is laid out at most once a frame
                                relayout()
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (resizing) PIcon("resize", keyTheme.text.copy(alpha = .8f), 17.dp)
                    }
                }
            }
        }
        pad = v; padOwner = o
        hasField = focusedField()?.also { runCatching { it.recycle() } } != null
        runCatching { w.addView(v, params) }.onFailure { pad = null; padParams = null; o.stop(); padOwner = null; padState = null }
        applyEvents()
        if (pad != null) {
            systemKeyboard(hidden = true)
            Thread({
                KeyboardDictionary.load(this@AccessKeyboardService, st.lang)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (padState === st) refreshSuggestions(st)
                }
            }, "pulse-floating-dictionary").start()
        }
    }

    // what the keys of the floating keyboard do (called by [OverlayActions])
    /** A key typed: into the focused field, or into the box of the pad when there is none. */
    // no field focused (a game, a remote desktop): with Shizuku or root the keys reach the app as real key presses, otherwise the pad's own box
    private fun toApp() = AccessKeyboard.keysToApp(this) && KeyInject.can()
    fun focusedFieldOpen(): Boolean = focusedField()?.also { runCatching { it.recycle() } } != null
    fun typeText(s: String) { if (focusedField()?.also { runCatching { it.recycle() } } != null) commitText(s) else if (toApp()) KeyInject.type(s) else AccessScratch.text += s }
    fun backspaceKey() { if (focusedField()?.also { runCatching { it.recycle() } } != null) deleteBefore() else if (toApp()) KeyInject.key(67) else AccessScratch.text = AccessScratch.text.dropLast(1) }
    fun enterKey() { if (focusedField()?.also { runCatching { it.recycle() } } != null) enter() else if (toApp()) KeyInject.key(66) else AccessScratch.text += "\n" }
    fun globalAction(action: Int) = performGlobalAction(action)
    fun focusNext(reverse: Boolean = false): Boolean {
        val root = rootInActiveWindow ?: return false
        val next = try { root.focusSearch(if (reverse) View.FOCUS_BACKWARD else View.FOCUS_FORWARD) } finally { runCatching { root.recycle() } } ?: return false
        return try { next.performAction(AccessibilityNodeInfo.ACTION_FOCUS) } finally { runCatching { next.recycle() } }
    }
    fun deleteForward() {
        if (focusedField()?.also { runCatching { it.recycle() } } != null) edit { cur, lo, hi ->
            when {
                lo != hi -> cur.removeRange(lo, hi) to lo
                hi < cur.length -> cur.removeRange(hi, hi + 1) to hi
                else -> null
            }
        } else AccessScratch.text = AccessScratch.text.dropLast(1)
    }
    fun deleteWord() {
        if (focusedField()?.also { runCatching { it.recycle() } } != null) edit { cur, lo, hi ->
            if (lo != hi) cur.removeRange(lo, hi) to lo
            else {
                var start = lo
                while (start > 0 && cur[start - 1].isWhitespace()) start--
                while (start > 0 && cur[start - 1].isLetterOrDigit()) start--
                if (start == lo && start > 0) start--
                cur.removeRange(start, hi) to start
            }
        } else {
            val text = AccessScratch.text
            val end = text.length
            var start = end
            while (start > 0 && text[start - 1].isWhitespace()) start--
            while (start > 0 && text[start - 1].isLetterOrDigit()) start--
            if (start == end && start > 0) start--
            AccessScratch.text = text.removeRange(start, end)
        }
    }
    fun insertEmailDomain() {
        val node = focusedField()
        val before = try {
            val text = node?.text?.toString().orEmpty()
            val cursor = node?.textSelectionStart?.takeIf { it >= 0 }?.coerceIn(0, text.length) ?: text.length
            text.getOrNull(cursor - 1)
        } finally { node?.let { runCatching { it.recycle() } } }
        val domain = KeyboardPrefs.emailDomain.trim().removePrefix("@").ifEmpty { "gmail.com" }
        typeText(if (before == '@' || (node == null && AccessScratch.text.endsWith("@"))) domain else "@$domain")
    }
    fun applySuggestion(word: String) {
        val node = focusedField()
        if (node == null) {
            val text = AccessScratch.text
            val start = text.indexOfLast { !it.isLetter() } + 1
            AccessScratch.text = text.substring(0, start) + word + " "
            return
        }
        try {
            val text = node.text?.toString().orEmpty()
            val a = node.textSelectionStart.let { if (it < 0) text.length else it.coerceIn(0, text.length) }
            val b = node.textSelectionEnd.let { if (it < 0) a else it.coerceIn(0, text.length) }
            var start = minOf(a, b)
            var end = maxOf(a, b)
            if (start == end) {
                while (start > 0 && text[start - 1].isLetter()) start--
                while (end < text.length && text[end].isLetter()) end++
            }
            val suffix = if (end == text.length || !text[end].isWhitespace()) " " else ""
            val updated = text.substring(0, start) + word + suffix + text.substring(end)
            node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
            })
            val cursor = start + word.length + suffix.length
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
            })
        } finally { runCatching { node.recycle() } }
    }
    fun refreshSuggestions(st: KbState) {
        val node = focusedField()
        val text: String
        val cursor: Int
        try {
            val inputType = if (Build.VERSION.SDK_INT >= 26) node?.inputType ?: 0 else 0
            val inputClass = inputType and android.text.InputType.TYPE_MASK_CLASS
            val variation = inputType and android.text.InputType.TYPE_MASK_VARIATION
            val noSuggestions = node?.isPassword == true || (inputType != 0 && (
                inputClass != android.text.InputType.TYPE_CLASS_TEXT ||
                    variation in setOf(
                        android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                        android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                        android.text.InputType.TYPE_TEXT_VARIATION_URI,
                        android.text.InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT,
                        android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD,
                        android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                        android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                    )
                ))
            if (noSuggestions) {
                st.plain = true
                st.suggestionQuery = ""
                st.slots = listOf("", "", "")
                return
            }
            st.plain = false
            text = node?.text?.toString() ?: AccessScratch.text
            cursor = node?.textSelectionStart?.takeIf { it >= 0 }?.coerceIn(0, text.length) ?: text.length
        } finally { node?.let { runCatching { it.recycle() } } }
        val before = text.substring(0, cursor)
        val prefix = before.takeLastWhile(Char::isLetter)
        st.suggestionQuery = prefix
        if (!KeyboardPrefs.suggestions) {
            st.slots = listOf("", "", "")
            return
        }
        val locale = Locale.forLanguageTag(st.lang)
        val previous = before.dropLast(prefix.length).trimEnd().takeLastWhile(Char::isLetter).ifEmpty { null }
        val candidates = if (prefix.isNotEmpty()) {
            KeyboardDictionary.complete(st.lang, prefix.lowercase(locale), 8)
                .map { it.word }
                .filterNot { it.equals(prefix, ignoreCase = true) }
                .take(3)
                .ifEmpty { listOf(prefix) }
        } else KeyboardDictionary.next(st.lang, previous, 3)
        val shown = candidates.map { candidate ->
            if (prefix.firstOrNull()?.isUpperCase() == true) candidate.replaceFirstChar { it.titlecase(locale) } else candidate
        }
        st.slots = (shown + listOf("", "", "")).take(3)
    }
    fun suggestionWord(): String {
        val node = focusedField() ?: return AccessScratch.text.trimEnd().takeLastWhile(Char::isLetter)
        return try {
            val text = node.text?.toString().orEmpty()
            val cursor = node.textSelectionStart.takeIf { it >= 0 }?.coerceIn(0, text.length) ?: text.length
            text.substring(0, cursor).trimEnd().takeLastWhile(Char::isLetter)
        } finally {
            runCatching { node.recycle() }
        }
    }

    /** The cursor of the focused field moves by [delta] characters. */
    fun moveCursor(delta: Int) {
        val node = focusedField() ?: return
        try {
            val len = node.text?.length ?: 0
            val a = node.textSelectionStart.let { if (it < 0) len else it.coerceAtMost(len) }
            val b = node.textSelectionEnd.let { if (it < 0) a else it.coerceIn(0, len) }
            selectOnly(((if (delta < 0) minOf(a, b) else maxOf(a, b)) + delta).coerceIn(0, len), node)
        } finally { runCatching { node.recycle() } }
    }

    /** Whether the focused field's text has a line above the cursor ([down] false) or below it. */
    fun hasLine(down: Boolean): Boolean {
        val node = focusedField() ?: return false
        try {
            val cur = node.text?.toString().orEmpty()
            val a = node.textSelectionStart.let { if (it < 0) cur.length else it.coerceAtMost(cur.length) }
            val b = node.textSelectionEnd.let { if (it < 0) a else it.coerceIn(0, cur.length) }
            return if (down) cur.indexOf('\n', maxOf(a, b)) >= 0 else cur.lastIndexOf('\n', (minOf(a, b) - 1).coerceAtLeast(0)) >= 0 && minOf(a, b) > 0
        } finally { runCatching { node.recycle() } }
    }

    /** Left and right (and the start and end of the line) of the arrows. */
    fun arrowKey(code: Int) {
        val node = focusedField() ?: return
        try {
            val cur = node.text?.toString().orEmpty()
            val a = node.textSelectionStart.let { if (it < 0) cur.length else it.coerceAtMost(cur.length) }
            val b = node.textSelectionEnd.let { if (it < 0) a else it.coerceIn(0, cur.length) }
            val lo = minOf(a, b); val hi = maxOf(a, b)
            val pos = when (code) {
                21 -> if (lo != hi) lo else (lo - 1).coerceAtLeast(0)
                22 -> if (lo != hi) hi else (hi + 1).coerceAtMost(cur.length)
                122 -> cur.lastIndexOf('\n', (lo - 1).coerceAtLeast(0)).let { if (lo == 0) 0 else it + 1 }
                123 -> cur.indexOf('\n', hi).let { if (it < 0) cur.length else it }
                19 -> { val ls = cur.lastIndexOf('\n', (lo - 1).coerceAtLeast(0)).let { if (lo == 0) -1 else it }; if (ls < 0) 0 else { val col = lo - (ls + 1); val ps = cur.lastIndexOf('\n', (ls - 1).coerceAtLeast(0)).let { if (ls == 0) -1 else it }; (ps + 1 + col).coerceAtMost(ls) } }
                20 -> { val nl = cur.indexOf('\n', hi); if (nl < 0) cur.length else { val ls = cur.lastIndexOf('\n', (hi - 1).coerceAtLeast(0)).let { if (hi == 0) -1 else it }; val col = hi - (ls + 1); val ne = cur.indexOf('\n', nl + 1).let { if (it < 0) cur.length else it }; (nl + 1 + col).coerceAtMost(ne) } }
                else -> return
            }
            selectOnly(pos, node)
        } finally { runCatching { node.recycle() } }
    }

    private fun selectOnly(pos: Int, given: AccessibilityNodeInfo? = null) {
        val node = given ?: focusedField() ?: return
        val sel = Bundle().apply { putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, pos); putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, pos) }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
        if (given == null) runCatching { node.recycle() }
    }

    /** Select all, copy, cut, paste of the keyboard's edit row. */
    fun editAction(id: String) {
        val node = focusedField() ?: return
        try {
            when (id) {
                "selectAll" -> {
                    val len = node.text?.length ?: 0
                    val sel = Bundle().apply { putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, 0); putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, len) }
                    node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
                }
                "copy" -> node.performAction(AccessibilityNodeInfo.ACTION_COPY)
                "cut" -> node.performAction(AccessibilityNodeInfo.ACTION_CUT)
                "paste" -> node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
            }
        } finally { runCatching { node.recycle() } }
    }

    fun closePad() = hidePad()
    fun showAnywhere() {
        AccessKeyboard.setOn(this, true)
        refreshBubbleVisibility()
        showPad()
    }
    fun toggleAnywhere() {
        if (pad != null || bubble != null) {
            AccessKeyboard.setOn(this, false)
            hideKeys()
            hidePad()
            hideBubble()
        } else {
            showAnywhere()
        }
    }
    fun padOpen() = pad != null

    private fun hidePad() {
        val v = pad ?: return
        runCatching { wm?.removeView(v) }
        padOwner?.stop(); padOwner = null; pad = null; padParams = null; padState = null
        applyEvents()
        AccessScratch.text = ""
        systemKeyboard(hidden = false)
        refreshBubbleVisibility()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!AccessKeyboard.on(this)) { hideKeys(); hidePad(); hideBubble(); applyEvents(); return }
        // with the pad closed and the strip not opening by itself, nothing here needs the focused field (an IPC to the app in front)
        if (pad == null && !AccessKeyboard.auto(this)) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_FOCUSED, AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val f = focusedField()
                val has = f != null
                if (f != null) runCatching { f.recycle() }
                if (pad != null) {
                    hasField = has
                    systemKeyboard(hidden = true)
                    padState?.let { refreshSuggestions(it) }
                }
                // the strip of the earlier version (it opens by itself in every field and keeps the phone's keyboard down) is only there when it is asked for
                else if (AccessKeyboard.auto(this)) { if (has) showKeys() else if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) hideKeys() }
            }
        }
    }

    override fun onInterrupt() = hideKeys()

    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; hideKeys(); hidePad(); hideBubble(); return super.onUnbind(intent) }

    override fun onDestroy() { instance = null; hideKeys(); hidePad(); hideBubble(); super.onDestroy() }

    /** The keyboard's window, kept so a turn of the phone can place it again. */
    private var kbParams: WindowManager.LayoutParams? = null

    /** Where the keyboard sits for the current screen: a full-width strip when upright, a narrower one low on the screen when turned sideways. */
    private fun placeKeys(p: WindowManager.LayoutParams) {
        val d = resources.displayMetrics
        val land = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (land) {
            p.width = (d.widthPixels * 0.62f).toInt()
            p.x = (d.widthPixels * 0.19f).toInt()
            p.y = (d.heightPixels * 0.22f).toInt()
        } else {
            p.width = (d.widthPixels * 0.94f).toInt()
            p.x = (d.widthPixels * 0.03f).toInt()
            p.y = (d.heightPixels * 0.55f).toInt()
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        val d = resources.displayMetrics
        padParams?.let { p ->
            val v = pad ?: return@let
            val land = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            p.width = (d.widthPixels * AccessKeyboard.padWidthRatio(this).takeIf { it > 0f }?.coerceIn(.52f, .98f).let { it ?: if (land) .62f else .94f }).toInt()
            p.x = p.x.coerceIn(0, (d.widthPixels - p.width).coerceAtLeast(0))
            p.y = p.y.coerceIn(0, (d.heightPixels * .9f).toInt())
            runCatching { wm?.updateViewLayout(v, p) }
        }
        bubbleParams?.let { p ->
            val v = bubble ?: return@let
            p.x = p.x.coerceIn(0, (d.widthPixels - (40 * d.density).toInt()).coerceAtLeast(0))
            p.y = p.y.coerceIn(0, (d.heightPixels - (40 * d.density).toInt()).coerceAtLeast(0))
            runCatching { wm?.updateViewLayout(v, p) }
        }
        val p = kbParams ?: return
        val v = view ?: return
        placeKeys(p)
        runCatching { wm?.updateViewLayout(v, p) }
    }

    private fun showKeys() {
        if (view != null) return
        val w = wm ?: return
        val d = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            (d.widthPixels * 0.94f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // never takes the focus (the field keeps it), and touches outside the keyboard go to the app below
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            placeKeys(this)
        }
        kbParams = params
        val o = AccessOwner().also { it.start() }
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setContent {
                AccessKeys(
                    onKey = { commitText(it) },
                    onBackspace = { deleteBefore() },
                    onEnter = { enter() },
                    onDrag = { dx, dy -> params.x += dx.toInt(); params.y += dy.toInt(); runCatching { w.updateViewLayout(this, params) } },
                    onClose = { hideKeys() },
                )
            }
        }
        view = v; owner = o
        runCatching { w.addView(v, params) }.onFailure { view = null; o.stop(); owner = null }
        // the field is written by this keyboard: the phone's own keyboard stays down, so the screen keeps its size and can be used
        if (view != null) systemKeyboard(hidden = true)
    }

    private fun hideKeys() {
        val v = view ?: return
        runCatching { wm?.removeView(v) }
        owner?.stop()
        owner = null; view = null
        systemKeyboard(hidden = false)
    }

    /** The phone's own on-screen keyboard: kept down while this one writes into a field, back to normal when it goes. */
    private fun systemKeyboard(hidden: Boolean) {
        if (Build.VERSION.SDK_INT < 24) return
        runCatching { softKeyboardController.setShowMode(if (hidden) AccessibilityService.SHOW_MODE_HIDDEN else AccessibilityService.SHOW_MODE_AUTO) }
    }

    /** The focused text field of the window in front, or null when the focus is not on a field. */
    private fun focusedField(): AccessibilityNodeInfo? =
        rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }

    /** Replaces the selection of the focused field with [s] (typing a key). */
    fun commitText(s: String) = edit { cur, lo, hi -> (cur.substring(0, lo) + s + cur.substring(hi)) to (lo + s.length) }

    fun typeEmoji(s: String) {
        if (focusedField()?.also { runCatching { it.recycle() } } == null) {
            AccessScratch.text += s
            return
        }
        edit { cur, lo, hi -> insertEmojiAtCursor(cur, lo, hi, s) }
    }

    private fun deleteBefore() = edit { cur, lo, hi ->
        when {
            lo != hi -> (cur.removeRange(lo, hi)) to lo
            lo > 0 -> (cur.removeRange(lo - 1, lo)) to (lo - 1)
            else -> null
        }
    }

    private fun enter() {
        val node = focusedField() ?: return
        val done = Build.VERSION.SDK_INT >= 30 && node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        runCatching { node.recycle() }
        if (!done) commitText("\n")
    }

    private fun edit(change: (String, Int, Int) -> Pair<String, Int>?) {
        val node = focusedField() ?: return
        try {
            val cur = if (Build.VERSION.SDK_INT >= 26 && node.isShowingHintText) "" else node.text?.toString().orEmpty()
            val a = node.textSelectionStart.let { if (it < 0) cur.length else it.coerceAtMost(cur.length) }
            val b = node.textSelectionEnd.let { if (it < 0) a else it.coerceIn(a, cur.length) }
            val (text, pos) = change(cur, minOf(a, b), maxOf(a, b)) ?: return
            val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
            node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            val sel = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, pos)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, pos)
            }
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
        } finally {
            runCatching { node.recycle() }
        }
    }

    companion object {
        /** The running service, while the accessibility service is on (the keys write through it). */
        @Volatile var instance: AccessKeyboardService? = null
    }
}

/** What the keys of the floating keyboard do: they write through the accessibility service into the field that has the focus (or the pad's own box). */
private class OverlayActions(private val svc: AccessKeyboardService, private val st: KbState) : KbActions by NoKbActions {
    private val heldMods = HashMap<String, Pair<Long, Int>>()
    private val heldUsed = HashSet<String>()

    private fun refreshQuery() = svc.refreshSuggestions(st)
    private fun modifier(id: String) = when (id) { "ctrl" -> st.ctrl; "alt" -> st.alt; "win" -> st.win; else -> st.shiftMod }
    private fun modifier(id: String, value: Int) { when (id) { "ctrl" -> st.ctrl = value; "alt" -> st.alt = value; "win" -> st.win = value; else -> st.shiftMod = value } }
    private fun useModifiers() {
        heldUsed.addAll(heldMods.keys)
        listOf("ctrl", "alt", "win", "shiftm").forEach { id ->
            if (modifier(id) == 1 && id !in heldMods) modifier(id, 0)
        }
    }

    private fun sendChord(ch: Char): Boolean {
        val c = ch.lowercaseChar()
        if (st.win > 0 && st.ctrl == 0 && st.alt == 0) {
            val action = when (c) {
                'd' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
                'l' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
                'a' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
                'n' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                else -> null
            }
            if (action != null) {
                val done = svc.globalAction(action)
                if (!done && c == 'd') svc.startActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                useModifiers()
                return true
            }
        }
        if (st.ctrl > 0 && st.alt == 0 && st.win == 0) {
            val action = when (c) { 'a' -> "selectAll"; 'c' -> "copy"; 'x' -> "cut"; 'v' -> "paste"; 'z' -> "undo"; 'y' -> "redo"; else -> null }
            if (action != null) svc.editAction(action)
            useModifiers()
            return true
        }
        if (st.alt > 0 && st.ctrl == 0 && st.win == 0) {
            val map = android.view.KeyCharacterMap.load(android.view.KeyCharacterMap.VIRTUAL_KEYBOARD)
            val code = map.getEvents(charArrayOf(c))?.firstOrNull { it.action == android.view.KeyEvent.ACTION_DOWN }?.keyCode
            val alt = code?.let { map.get(it, android.view.KeyEvent.META_ALT_ON) } ?: 0
            if (alt > 32 && alt.toChar() != c) svc.typeText(alt.toChar().toString())
            else svc.typeText(ch.toString())
            useModifiers()
            refreshQuery()
            return true
        }
        return false
    }

    override fun type(s: String) {
        st.keyTick++
        val q = st.emojiQuery
        if (st.panel == "emoji" && q != null) { st.emojiQuery = q + s; return }
        if (s.length == 1 && (st.ctrl > 0 || st.alt > 0 || st.win > 0) && sendChord(s[0])) return
        val typed = if (st.shiftMod > 0 && s.length == 1 && s[0].isLetter()) s.uppercase(Locale.forLanguageTag(st.lang)) else s
        svc.typeText(typed); useModifiers(); refreshQuery(); if (st.shift == 1) st.shift = 0
    }
    override fun backspace() { st.keyTick++; if (st.ctrl > 0) svc.deleteWord() else svc.backspaceKey(); useModifiers(); refreshQuery() }
    override fun enter() { svc.enterKey(); useModifiers(); refreshQuery() }
    override fun space() { st.keyTick++; svc.typeText(" "); useModifiers(); refreshQuery() }
    override fun shift() { st.shift = (st.shift + 1) % 3 }
    override fun page(p: Int) { st.page = p; st.panel = "keys" }
    override fun emojiPanel() { st.emojiQuery = null; st.panel = if (st.panel == "emoji") "keys" else "emoji" }
    override fun lang() {
        val l = KeyboardPrefs.langList()
        st.lang = l[(l.indexOf(st.lang) + 1).mod(l.size)]
        Thread({ KeyboardDictionary.load(svc, st.lang); android.os.Handler(android.os.Looper.getMainLooper()).post { refreshQuery() } }, "pulse-floating-dictionary").start()
    }
    override fun emoji(e: String) { svc.typeEmoji(e); refreshQuery() }
    override fun paste(s: String) { svc.typeText(s); refreshQuery() }
    override fun arrow(code: Int) = svc.arrowKey(code)
    override fun hasLine(down: Boolean) = svc.hasLine(down)
    override fun moveCursor(delta: Int) = svc.moveCursor(delta)
    override fun edit(id: String) { if (id == "capslock") st.shift = if (st.shift == 2) 0 else 2 else svc.editAction(id) }
    override fun slot(i: Int) {
        val suggestion = st.slots.getOrNull(i).orEmpty()
        if (suggestion.isNotBlank()) svc.applySuggestion(suggestion)
        refreshQuery()
    }
    override fun modHold(id: String, down: Boolean) {
        if (down) {
            heldMods[id] = android.os.SystemClock.uptimeMillis() to modifier(id)
            heldUsed.remove(id)
            if (modifier(id) == 0) modifier(id, 1)
        } else {
            val (started, previous) = heldMods.remove(id) ?: return
            val wasUsed = heldUsed.remove(id)
            modifier(id, if (!wasUsed && android.os.SystemClock.uptimeMillis() - started < 450L) (previous + 1) % 3 else previous)
        }
    }
    /** A Game layout key held down: with nothing focused and Shizuku/root, a real key down now and the key up when the finger lifts. */
    override fun gameHold(id: String, down: Boolean): Boolean {
        val d = ExtraKeys.byId(id) ?: return false
        if (d.code == 0 || svc.focusedFieldOpen() || !(AccessKeyboard.keysToApp(svc) && KeyInject.can())) return false
        if (down) KeyInject.down(d.code) else KeyInject.up(d.code)
        return true
    }
    override fun extraKey(id: String) {
        // a character key of the Termux rows (/ - | ~ _ \\): typed as a key of the board is
        ExtraKeys.byId(id)?.text?.takeIf { it.isNotEmpty() }?.let { type(it); return }
        if (id in setOf("ctrl", "alt", "win", "shiftm")) {
            modifier(id, (modifier(id) + 1) % 3)
            return
        }
        when (id) {
            "esc" -> svc.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            "tab" -> if (st.alt > 0) svc.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS) else svc.focusNext(st.shiftMod > 0)
            "left" -> svc.arrowKey(21)
            "right" -> svc.arrowKey(22)
            "up" -> svc.arrowKey(19)
            "down" -> svc.arrowKey(20)
            "home" -> svc.arrowKey(122)
            "end" -> svc.arrowKey(123)
            "pgup" -> repeat(5) { svc.arrowKey(19) }
            "pgdn" -> repeat(5) { svc.arrowKey(20) }
            "del" -> svc.deleteForward()
            "fn" -> st.fnOpen = !st.fnOpen
            "email" -> svc.insertEmailDomain()
            "selectAll", "copy", "cut", "paste", "undo", "redo" -> svc.editAction(id)
            "gSpace" -> svc.typeText(" ")
            "gEnter" -> svc.enterKey()
            "gShift" -> st.shift = (st.shift + 1) % 3
            "gCtrl" -> modifier("ctrl", (modifier("ctrl") + 1) % 3)
            else -> when {
                id.startsWith("g") && id.length == 2 -> svc.typeText(id.last().lowercaseChar().toString())
                id.startsWith("f") -> Unit
            }
        }
        useModifiers()
        refreshQuery()
    }
    override fun deleteWord() { svc.deleteWord(); refreshQuery() }
    override fun glide(letters: String) {
        val word = KeyboardDictionary.glide(st.lang, letters, 1).firstOrNull() ?: return
        svc.applySuggestion(word)
        refreshQuery()
    }
    override fun menu(id: String) {
        when (id) {
            "menu", "clip", "resize", "keyset", "layout" -> st.panel = if (st.panel == id) "keys" else id
            "emoji" -> st.panel = "emoji"
            "back" -> st.panel = "keys"
            "lang" -> lang()
            "theme" -> { val l = KeyboardThemes.ids; KeyboardPrefs.theme = l[(l.indexOf(KeyboardPrefs.theme) + 1).mod(l.size)] }
            "settings", "languages" -> svc.startActivity(android.content.Intent().setClassName(svc, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "keyboard").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    override fun hide() = svc.closePad()
}

/** The keys: letters with Shift, a symbols page, space, backspace and enter. The bar on top is dragged; × closes. */
@Composable
private fun AccessKeys(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit,
) {
    var symbols by remember { mutableStateOf(false) }
    var shift by remember { mutableStateOf(false) }
    val letters = listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç")
    val marks = listOf("1234567890", "@#\$_&-+()/", "*\"':;!?,.")
    val rows = if (symbols) marks else letters
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xF2181A20)).padding(6.dp)) {
        Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).fillMaxSize().pointerInput(Unit) {
                    detectDragGestures { _, drag -> onDrag(drag.x, drag.y) }
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(64.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF6B7080)))
            }
            Text("×", color = Color.White, fontSize = 20.sp, modifier = Modifier.clickable(onClick = onClose).padding(horizontal = 12.dp))
        }
        rows.forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (i == 2) KeyCap("⇧", Modifier.weight(1.5f), shift) { shift = !shift }
                r.forEach { ch ->
                    val s = if (shift && !symbols) ch.toString().uppercase(Locale("tr")) else ch.toString()
                    KeyCap(s, Modifier.weight(1f)) { onKey(s); if (shift) shift = false }
                }
                if (i == 2) KeyCap("⌫", Modifier.weight(1.5f)) { onBackspace() }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            KeyCap(if (symbols) "ABC" else "?123", Modifier.weight(1.4f)) { symbols = !symbols }
            KeyCap(",", Modifier.weight(1f)) { onKey(",") }
            KeyCap("space", Modifier.weight(4f)) { onKey(" ") }
            KeyCap(".", Modifier.weight(1f)) { onKey(".") }
            KeyCap("↵", Modifier.weight(1.6f), accent = true) { onEnter() }
        }
    }
}

@Composable
private fun KeyCap(label: String, modifier: Modifier, on: Boolean = false, accent: Boolean = false, onTap: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(8.dp))
            .background(if (accent) Color(0xFF3B82F6) else if (on) Color(0xFF5A6070) else Color(0xFF30333D))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
