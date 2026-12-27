package com.umutk.pulse.extras.panels

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

/** Lifecycle for the Compose windows of the service (the panel, the recent apps). */
internal class PanelsOwner : LifecycleOwner, SavedStateRegistryOwner, androidx.activity.OnBackPressedDispatcherOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
    override val onBackPressedDispatcher = androidx.activity.OnBackPressedDispatcher()
    fun start() { ctl.performRestore(Bundle()); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
}

/**
 * The Panels service: the handles on the edges, the gesture bar at the bottom (Pulse's own gesture navigation, for a phone without One UI Home),
 * the panel window and the recent apps window. An accessibility service, because only that can go home, back and to the notifications,
 * draw above every app and the bars, see which app is in front, and take the pictures of the recent apps (kept in memory only).
 */
class PanelsService : AccessibilityService() {
    companion object {
        @Volatile var instance: PanelsService? = null
        const val CLS = "com.umutk.pulse.extras.panels.PanelsService"
        /** Apps closed from the recent list: left out until they are opened again. */
        val dismissed: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
        /** A small picture of each app, taken while it was in front. */
        val thumbs: MutableMap<String, Bitmap> = java.util.Collections.synchronizedMap(object : LinkedHashMap<String, Bitmap>(32, 0.75f, false) {
            // only the last ones are kept: the oldest picture goes first
            override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Bitmap>?) = size > 24
        })
        fun live() = instance
    }

    /** The app in front (its package). */
    @Volatile var front: String? = null
    /** Bumped when a switch changes, so the tools panel shows it. */
    var stateTick by mutableIntStateOf(0)

    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private val handleViews = HashMap<String, HandleView>()
    private var navView: NavView? = null
    private var dotView: PanelDot? = null
    private var overlay: ComposeView? = null
    private var overlayOwner: PanelsOwner? = null
    private var overlayKind = ""
    private var keyboard = false
    private var locked = false
    private var lastShot = 0L
    private var shotRun: Runnable? = null

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            locked = (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
            // the panel never outlives the screen going off or the phone being unlocked: a blurred window left behind took every touch
            if (i.action == Intent.ACTION_SCREEN_OFF) { locked = true; removeOverlay() }
            if (i.action == Intent.ACTION_SCREEN_ON || i.action == Intent.ACTION_USER_PRESENT) removeOverlay()
            refreshVisibility()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        PanelsCfg.load(this)
        if (com.umutk.pulse.Shell.root == null) Thread { runCatching { com.umutk.pulse.Shell.detectRoot() } }.start()
        locked = runCatching { (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked }.getOrDefault(false)
        runCatching {
            val f = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT) }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, f, Context.RECEIVER_EXPORTED) else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(screen, f)
        }
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope = it }
        // every change of the settings places the windows again
        s.launch { snapshotFlow { PanelsCfg.rev }.collectLatest { applyKeyFilter(); rebuild() } }
    }

    /** The recents button of the 3-button bar reaches Pulse only while key filtering is on; it is only on while that option is. */
    private fun applyKeyFilter() = runCatching {
        val info = serviceInfo ?: return@runCatching
        val want = PanelsCfg.navKeyRecents
        val has = info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS != 0
        if (want != has) { info.flags = if (want) info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS else info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv(); serviceInfo = info }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (PanelsCfg.navKeyRecents && PanelsCfg.enabled && event.keyCode == KeyEvent.KEYCODE_APP_SWITCH) {
            if (event.action == KeyEvent.ACTION_UP) main.post { if (overlayKind == "recents") closeOverlay(true) else openRecents() }
            return true
        }
        return false
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        e ?: return
        when (e.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val p = e.packageName?.toString() ?: return
                if (p == "com.android.systemui" || isIme(p)) return
                if (overlay != null && p == packageName) return
                if (p != front) {
                    front = p
                    dismissed.remove(p)
                    refreshVisibility()
                    scheduleShot(p)
                }
            }
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                val k = runCatching { windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } }.getOrDefault(false)
                if (k != keyboard) { keyboard = k; refreshVisibility() }
            }
        }
    }

    private var imes: Set<String>? = null
    private fun isIme(p: String): Boolean {
        val s = imes ?: runCatching {
            (getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).inputMethodList.map { it.packageName }.toSet()
        }.getOrDefault(emptySet()).also { imes = it }
        return p in s
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        main.post { rebuild() }
    }

    override fun onUnbind(intent: Intent?): Boolean { teardown(); return super.onUnbind(intent) }
    override fun onDestroy() { teardown(); super.onDestroy() }

    /** When the phone runs short of memory, the pictures of the recent apps go (they come back as each app is opened again). */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if ((level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE || level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) && overlay == null) thumbs.clear()
    }

    private fun teardown() {
        if (instance == null) return
        runCatching { unregisterReceiver(screen) }
        scope?.cancel(); scope = null
        closeOverlay(false)
        handleViews.values.forEach { v -> runCatching { wm.removeView(v) } }; handleViews.clear()
        navView?.let { v -> runCatching { wm.removeView(v) } }; navView = null
        dotView?.let { v -> runCatching { wm.removeView(v) } }; dotView = null
        thumbs.clear()
        instance = null
    }

    // ---- placing the windows ----

    private fun dp(v: Number) = (v.toFloat() * resources.displayMetrics.density)
    private fun screenSize(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= 30) wm.maximumWindowMetrics.bounds.let { it.width() to it.height() }
        else android.util.DisplayMetrics().also { @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(it) }.let { it.widthPixels to it.heightPixels }
    private fun landscape() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun baseLp(w: Int, h: Int, focus: Boolean = false) = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        (if (focus) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 30) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        else if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    /** Takes every handle and the bar down and puts the ones that are on back, with the current settings. */
    fun rebuild() {
        if (instance == null) return
        handleViews.values.forEach { v -> runCatching { wm.removeView(v) } }; handleViews.clear()
        navView?.let { v -> runCatching { wm.removeView(v) } }; navView = null
        dotView?.let { v -> runCatching { wm.removeView(v) } }; dotView = null
        if (!PanelsCfg.enabled) return
        if (PanelsCfg.dotOn) {
            val v = PanelDot(this, wm, ::screenSize) { view, action, side -> fire(view, action, side) }
            if (runCatching { wm.addView(v, v.place(baseLp(v.box, v.box))) }.isSuccess) dotView = v
        }
        val (sw, sh) = screenSize()
        val lies = landscape(); val small = lies && PanelsCfg.landOwn
        for (up in PanelsCfg.handles) { val h = if (lies) PanelsCfg.lying(up) else up
            if (!h.on || (PanelsCfg.dotOn && PanelsCfg.dotOnly)) continue
            // a strip narrower than the phone's back-gesture edge lost the pulls that landed just inside it (the back arrow came): with the guard on it is at least 24 dp
            val len = dp(h.length).toInt(); val touch = dp(if (!small && PanelsCfg.edgeGuard && h.side != "bottom") h.touch.coerceAtLeast(24) else h.touch).toInt()
            val lp = when (h.side) {
                "left" -> baseLp(touch, len).apply { x = 0; y = (h.pos * sh - len / 2f).toInt().coerceIn(0, (sh - len).coerceAtLeast(0)) }
                "bottom" -> baseLp(len, touch).apply { gravity = Gravity.BOTTOM or Gravity.START; x = (h.pos * sw - len / 2f).toInt().coerceIn(0, (sw - len).coerceAtLeast(0)); y = 0 }
                else -> baseLp(touch, len).apply { gravity = Gravity.TOP or Gravity.END; x = 0; y = (h.pos * sh - len / 2f).toInt().coerceIn(0, (sh - len).coerceAtLeast(0)) }
            }
            val v = HandleView(h)
            if (runCatching { wm.addView(v, lp) }.isSuccess) handleViews[h.side] = v
        }
        if (PanelsCfg.navOn) {
            val lp = baseLp(WindowManager.LayoutParams.MATCH_PARENT, dp(PanelsCfg.navHeight).toInt()).apply { gravity = Gravity.BOTTOM or Gravity.START }
            val v = NavView()
            if (runCatching { wm.addView(v, lp) }.isSuccess) navView = v
        }
        refreshVisibility()
    }

    /** Hides the handles where they are not wanted (landscape, keyboard, lock screen, the apps on the list); a hidden one lets touches through. */
    fun refreshVisibility() {
        if (instance == null) return
        main.post {
            val blocked = front != null && front in PanelsCfg.blacklist
            val hide = (PanelsCfg.hideLandscape && landscape()) || (PanelsCfg.hideKeyboard && keyboard) || (PanelsCfg.hideLock && locked) || blocked || overlay != null
            handleViews.values.forEach { v -> if ((v as? HandleView)?.following == true) return@forEach; setShown(v, !hide) }
            dotView?.let { setShown(it, !hide) }
            navView?.let { setShown(it, !(locked || (!PanelsCfg.navLandscape && landscape()) || overlay != null || blocked)) }
        }
    }

    private fun setShown(v: View, on: Boolean) {
        val lp = v.layoutParams as? WindowManager.LayoutParams ?: return
        val f = if (on) lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv() else lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        v.visibility = if (on) View.VISIBLE else View.INVISIBLE
        if (f != lp.flags) { lp.flags = f; runCatching { wm.updateViewLayout(v, lp) } }
    }

    fun stateChanged() { main.postDelayed({ stateTick++ }, 400) }

    /** After a clip is chosen in the clipboard panel: once the panel is gone, the field that has the cursor gets it pasted (none: it stays on the clipboard). */
    fun pasteSoon() {
        main.postDelayed({
            runCatching {
                val n = rootInActiveWindow?.findFocus(android.view.accessibility.AccessibilityNodeInfo.FOCUS_INPUT)
                if (n != null && n.isEditable) n.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_PASTE)
            }
        }, 420)
    }

    /**
     * A plain tap on a handle is given to the app under it: the strip lets touches through for a moment and the same tap is made again
     * where the finger was. The handle opens only by a swipe and no longer swallows taps at the edge of the screen.
     */
    private fun passTap(v: View, x: Float, y: Float, long: Boolean) {
        if (Build.VERSION.SDK_INT < 24) return
        val lp = v.layoutParams as? WindowManager.LayoutParams ?: return
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { wm.updateViewLayout(v, lp) }
        val back = Runnable {
            val l = v.layoutParams as? WindowManager.LayoutParams ?: return@Runnable
            if (v.visibility == View.VISIBLE && overlay == null) { l.flags = l.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv(); runCatching { wm.updateViewLayout(v, l) } }
        }
        main.postDelayed({
            val path = android.graphics.Path().apply { moveTo(x.coerceAtLeast(0f), y.coerceAtLeast(0f)) }
            val g = android.accessibilityservice.GestureDescription.Builder()
                .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, if (long) 600 else 40)).build()
            val ok = runCatching {
                dispatchGesture(g, object : GestureResultCallback() {
                    override fun onCompleted(d: android.accessibilityservice.GestureDescription?) { main.postDelayed(back, 60) }
                    override fun onCancelled(d: android.accessibilityservice.GestureDescription?) { main.postDelayed(back, 60) }
                }, main)
            }.getOrDefault(false)
            if (!ok) main.post(back)
        }, 30)
        // whatever happens, the strip takes touches again
        main.postDelayed(back, 1500)
    }

    // ---- the panel and the recent apps ----

    fun openPanel(side: String = "right") = main.post { showOverlay("panel", side) }
    fun openRecents() {
        // a fresh picture of the app that is in front, then the list
        val f = front
        if (f != null && PanelsCfg.recThumbs && f != packageName) shot(f) { main.post { showOverlay("recents", "bottom") } }
        else main.post { showOverlay("recents", "bottom") }
    }

    /** The keyboard is on screen: the panel then opens over it without taking the focus, so the keyboard stays and the panel can be shut with a tap beside it. */
    private fun keyboardUp() = keyboard || runCatching { windows.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } }.getOrDefault(false)

    private fun showOverlay(kind: String, side: String) {
        if (overlay != null) { if (overlayKind == kind) return; closeOverlay(false) }
        val (sw, sh) = screenSize()
        // the whole screen, bars included: nothing under the open panel can be tapped (a size from the metrics could leave a strip uncovered)
        val lp = baseLp(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, focus = !keyboardUp()).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            val st = panelStyle(this@PanelsService)
            if (Build.VERSION.SDK_INT >= 31 && (st.blur || kind == "recents") && wm.isCrossWindowBlurEnabled) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = PanelsCfg.blur.coerceIn(1, 150)
            }
        }
        val o = PanelsOwner().also { it.start() }
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(o); setViewTreeSavedStateRegistryOwner(o)
            isFocusable = true; isFocusableInTouchMode = true
            // a touch outside the window closes it at once
            // a touch on the panel while it still waits for the handle's finger (that touch was lost, e.g. on unlock) frees it at once: it closes
            setOnTouchListener { _, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_OUTSIDE -> closeOverlay(false)
                    MotionEvent.ACTION_DOWN -> if (PanelsDrag.following) { PanelsDrag.release(false); closeOverlay(false); return@setOnTouchListener true }
                }
                false
            }
            setOnKeyListener { _, code, ev -> if (code == KeyEvent.KEYCODE_BACK) { if (ev.action == KeyEvent.ACTION_UP) closeOverlay(true); true } else false }
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(androidx.activity.compose.LocalOnBackPressedDispatcherOwner provides o) {
                    // only this window: a late "gone" from an old window must not take away the one opened after it
                    if (kind == "recents") RecentsUi(this@PanelsService, closing) { if (this@PanelsService.overlay === this@apply) removeOverlay() }
                    else PanelsUi(this@PanelsService, side, closing) { if (this@PanelsService.overlay === this@apply) removeOverlay() }
                }
            }
        }
        closing.value = false
        overlay = v; overlayOwner = o; overlayKind = kind
        if (runCatching { wm.addView(v, lp) }.isFailure) { overlay = null; o.stop(); overlayOwner = null; overlayKind = ""; return }
        v.post { v.requestFocus() }
        if (PanelsCfg.haptic) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        refreshVisibility()
    }

    /** Asks the open window to play its closing animation ([animate]) or takes it away at once. */
    internal val closing = androidx.compose.runtime.mutableStateOf(false)
    fun closeOverlay(animate: Boolean) {
        if (overlay == null) return
        if (animate && PanelsCfg.anim != "none") {
            closing.value = true
            // if the closing animation never ends (no frames while the screen is off or the window is stuck), take it away anyway
            val v = overlay
            main.postDelayed({ if (overlay === v) removeOverlay() }, 700)
        } else removeOverlay()
    }

    private fun removeOverlay() {
        if (PanelsDrag.following) PanelsDrag.release(false)
        val v = overlay ?: return
        runCatching { wm.removeView(v) }
        overlayOwner?.stop(); overlayOwner = null; overlay = null; overlayKind = ""; closing.value = false
        refreshVisibility()
    }

    // ---- pictures of the recent apps ----

    private fun scheduleShot(p: String) {
        if (!PanelsCfg.recThumbs || Build.VERSION.SDK_INT < 30 || p == packageName) return
        shotRun?.let { main.removeCallbacks(it) }
        val r = Runnable { if (front == p && overlay == null) shot(p, null) }
        shotRun = r
        main.postDelayed(r, 1200)
    }

    /** A screenshot of the screen, made small, kept as the picture of [p]; [then] runs after it either way. */
    @SuppressLint("NewApi")
    private fun shot(p: String, then: (() -> Unit)?) {
        if (Build.VERSION.SDK_INT < 30 || overlay != null) { then?.invoke(); return }
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastShot < 400) { then?.invoke(); return }
        lastShot = now
        runCatching {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    runCatching {
                        val hw = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)
                        if (hw != null) {
                            val w = 360; val h = (hw.height * w / hw.width.toFloat()).toInt().coerceAtLeast(1)
                            val sw = hw.copy(Bitmap.Config.ARGB_8888, false)
                            val small = Bitmap.createScaledBitmap(sw, w, h, true)
                            thumbs.remove(p); thumbs[p] = small
                            if (sw != small) sw.recycle()
                            hw.recycle()
                        }
                        r.hardwareBuffer.close()
                    }
                    then?.invoke()
                }
                override fun onFailure(errorCode: Int) { then?.invoke() }
            })
        }.onFailure { then?.invoke() }
    }

    // ---- gestures ----

    private fun fire(v: View, action: String, side: String) {
        if (action == "none" || action.isEmpty()) return
        if (PanelsCfg.haptic) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        if (action == "panel") openPanel(side) else PanelsActions.run(this, action, this)
    }

    /** One handle: a thin line drawn at the screen's edge, a wider strip that takes the touches. */
    @SuppressLint("ViewConstructor", "ClickableViewAccessibility")
    private inner class HandleView(val h: Handle) : View(this@PanelsService) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = h.color; alpha = (h.alpha * 255).toInt().coerceIn(0, 255) }
        private var x0 = 0f; private var y0 = 0f
        private var moved = false; private var done = false
        private var lastTap = 0L
        // the panel follows the finger after it opened from this swipe: how far in, and whether the last move went in
        var following = false; private var lastIn = 0f; private var over = 0f
        // the finger's speed (screen coordinates), so a flick opens or shuts the panel and it settles on at that speed
        private var vt: android.view.VelocityTracker? = null
        private fun track(e: MotionEvent) {
            val t = vt ?: android.view.VelocityTracker.obtain().also { vt = it }
            val c = MotionEvent.obtain(e); c.setLocation(e.rawX, e.rawY); t.addMovement(c); c.recycle()
        }
        // how far the panel slides from shut to open: as the panel last laid itself out, else from the settings
        private fun span() = if (h.side == "bottom") dp(390) else PanelsDrag.span.takeIf { it > 0f } ?: dp(PanelsCfg.panelWidth.coerceAtLeast(80) + 30)
        private val holdRun = Runnable { if (!moved && !done) { done = true; fire(this, h.hold, h.side) } }
        // long press with no hold action: the handle comes loose and follows the finger along its edge
        private var dragging = false
        private val dragRun = Runnable { if (!moved && !done) { dragging = true; done = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); paint.alpha = 160; invalidate() } }

        private fun moveTo(e: MotionEvent) {
            val (sw, sh) = screenSize()
            val lp = layoutParams as? WindowManager.LayoutParams ?: return
            val len = dp(h.length)
            if (h.side == "bottom") lp.x = (e.rawX - len / 2f).toInt().coerceIn(0, (sw - len.toInt()).coerceAtLeast(0))
            else lp.y = (e.rawY - len / 2f).toInt().coerceIn(0, (sh - len.toInt()).coerceAtLeast(0))
            runCatching { wm.updateViewLayout(this, lp) }
        }

        private fun dropAt(e: MotionEvent) {
            dragging = false; paint.alpha = (h.alpha * 255).toInt().coerceIn(0, 255); invalidate()
            val (sw, sh) = screenSize()
            val p = if (h.side == "bottom") e.rawX / sw else e.rawY / sh
            val ctx = this@PanelsService
            if (h.side != "bottom" && landscape() && PanelsCfg.landOwn) PanelsCfg.landPos = p.coerceIn(.05f, .95f)
            else PanelsCfg.handles = PanelsCfg.handles.map { if (it.side == h.side) it.copy(pos = p.coerceIn(.05f, .95f)) else it }
            PanelsCfg.save(ctx)
        }

        override fun onDetachedFromWindow() { super.onDetachedFromWindow(); vt?.recycle(); vt = null }

        // the phone's own back gesture shares the edge: kept off the handle, so a pull opens the panel and never shows the back arrow
        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            super.onLayout(changed, l, t, r, b)
            // the phone honours at most 200 dp of an edge: a longer handle asked for all of it and got none on some phones, so it asks for its middle 200 dp
            if (Build.VERSION.SDK_INT >= 29) systemGestureExclusionRects = if (!PanelsCfg.edgeGuard) emptyList() else if (h.side == "bottom") listOf(android.graphics.Rect(0, 0, width, height)) else {
                val cap = dp(199).toInt().coerceAtMost(height); val top = (height - cap) / 2
                listOf(android.graphics.Rect(0, top, width, top + cap))
            }
        }

        override fun onDraw(c: Canvas) {
            val w = dp(h.width); val r = w / 2f
            val rect = when (h.side) {
                "left" -> RectF(0f, 0f, w, height.toFloat())
                "bottom" -> RectF(0f, height - w, width.toFloat(), height.toFloat())
                else -> RectF(width - w, 0f, width.toFloat(), height.toFloat())
            }
            if (paint.alpha > 0 && w > 0) c.drawRoundRect(rect, r, r, paint)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val small = PanelsCfg.landOwn && landscape(); val min = dp(if (small) PanelsCfg.landSwipe else PanelsCfg.minSwipe)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { x0 = e.rawX; y0 = e.rawY; moved = false; done = false; dragging = false; vt?.clear(); track(e)
                    if (h.hold != "none") postDelayed(holdRun, PanelsCfg.holdMs.toLong()) else if (PanelsCfg.holdMove && h.alpha > .05f) postDelayed(dragRun, 900) }
                    // an unseen handle never comes loose under a resting finger (it lit up as a white strip and moved); its place is set in the settings
                MotionEvent.ACTION_MOVE -> {
                    if (dragging) { moveTo(e); return true }
                    track(e)
                    val dx = e.rawX - x0; val dy = e.rawY - y0
                    if (hypot(dx, dy) > dp(8)) { moved = true; removeCallbacks(holdRun); removeCallbacks(dragRun) }
                    val inwardNow = when (h.side) { "left" -> dx; "bottom" -> -dy; else -> -dx }
                    val alongNow = if (h.side == "bottom") abs(dx) else abs(dy)
                    // like One UI: a pull straight in starts moving the panel almost at once (8 dp), a pull along the edge still needs the full swipe
                    // 12 dp: a resting finger's wobble (about 8 dp) no longer opens the panel and shuts it again on lift
                    val early = !small && PanelsCfg.instantPull && h.inward == "panel" && inwardNow >= dp(12) && inwardNow * 1.8f >= alongNow
                    if (!done && (hypot(dx, dy) >= min || early)) {
                        done = true
                        val a = when (h.side) {
                            // a slanted pull inward still counts as inward (it used to fall to the along-the-edge action, often none, and nothing opened)
                            "left" -> if (dx > 0 && abs(dx) * 1.8f >= abs(dy)) h.inward else if (abs(dx) >= abs(dy)) "none" else if (dy < 0) h.along1 else h.along2
                            "bottom" -> if (dy < 0 && abs(dy) * 1.8f >= abs(dx)) h.inward else if (abs(dy) >= abs(dx)) "none" else if (dx < 0) h.along1 else h.along2
                            else -> if (dx < 0 && abs(dx) * 1.8f >= abs(dy)) h.inward else if (abs(dx) >= abs(dy)) "none" else if (dy < 0) h.along1 else h.along2
                        }
                        if (a == "panel" && PanelsCfg.anim != "none" && overlay == null) { following = true; lastIn = 0f; over = 0f; PanelsDrag.start() }
                        fire(this, a, h.side)
                    }
                    if (following) {
                        val inward = when (h.side) { "left" -> dx; "bottom" -> -dy; else -> -dx }
                        // the panel's inner edge stays under the finger, in and back out (the panel slides its own width plus its 30 dp gap)
                        // pulled past the full width, the panel's edge stays under the finger: pushing back shuts it at once, no need to lift first
                        over = maxOf(over, inward + dp(30) - span())
                        PanelsDrag.progress = ((inward - over + dp(30)) / span()).coerceIn(0f, 1f)
                        lastIn = inward - over
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    removeCallbacks(holdRun); removeCallbacks(dragRun)
                    if (dragging) { dropAt(e); return true }
                    // let go: a flick in opens it and a flick back out shuts it; a slow finger leaves it open from a third of the way. Either way the panel
                    // goes on from where the finger left it, at the finger's speed: no slide played over from the start
                    if (following) {
                        following = false
                        val up = e.actionMasked == MotionEvent.ACTION_UP
                        val inward = if (up) (when (h.side) { "left" -> e.rawX - x0; "bottom" -> y0 - e.rawY; else -> x0 - e.rawX }) - over else lastIn
                        var vIn = 0f
                        if (up) vt?.let { t ->
                            track(e); t.computeCurrentVelocity(1000)
                            vIn = when (h.side) { "left" -> t.xVelocity; "bottom" -> -t.yVelocity; else -> -t.xVelocity }
                        }
                        val sp = span()
                        val prog = ((inward + dp(30)) / sp).coerceIn(0f, 1f)
                        val vel = vIn / sp
                        PanelsDrag.progress = prog
                        // a short quick flick in opens it (it shut again before: the panel only peeked out and slid back)
                        PanelsDrag.release(when { vel > .8f -> true; vel < -1.2f -> false; !up -> prog >= .2f; else -> prog >= .3f }, vel)
                        // the handle stayed under the finger while the panel was pulled (hiding it cancelled the touch and the panel could not be pushed back); now it hides as usual
                        refreshVisibility()
                    }
                    if (e.actionMasked == MotionEvent.ACTION_UP && !moved && !done) {
                        val now = android.os.SystemClock.uptimeMillis()
                        if (h.dbl != "none" && now - lastTap < 320) { lastTap = 0; fire(this, h.dbl, h.side) }
                        else {
                            lastTap = now
                            // with no double-tap action the tap was never the handle's: it goes to the app under it at once
                            if (h.dbl == "none") passTap(this, e.rawX, e.rawY, e.eventTime - e.downTime > 450 && h.hold == "none")
                        }
                    }
                }
            }
            return true
        }
    }

    /**
     * The gesture bar: a strip along the bottom in three parts. A swipe up from a part runs its action (back / home / recent apps by default),
     * a swipe up that stops and holds runs the hold action, a swipe along the bar goes to the previous app. A short line shows where it is.
     */
    @SuppressLint("ViewConstructor", "ClickableViewAccessibility")
    private inner class NavView : View(this@PanelsService) {
        private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PanelsCfg.navPillColor; alpha = (PanelsCfg.navPillAlpha * 255).toInt().coerceIn(0, 255) }
        private var x0 = 0f; private var y0 = 0f
        private var armed = false; private var done = false; private var zone = "centre"
        private val holdRun = Runnable { if (armed && !done) { done = true; fire(this, PanelsCfg.navHold, "bottom") } }

        override fun onDraw(c: Canvas) {
            if (!PanelsCfg.navPill) return
            val w = dp(112); val t = dp(4)
            val l = (width - w) / 2f; val top = height - dp(8) - t
            c.drawRoundRect(RectF(l, top, l + w, top + t), t / 2, t / 2, pill)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val min = dp(PanelsCfg.minSwipe)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x0 = e.rawX; y0 = e.rawY; armed = false; done = false
                    zone = when { e.x < width / 3f -> "left"; e.x > width * 2 / 3f -> "right"; else -> "centre" }
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - x0; val dy = e.rawY - y0
                    if (!armed && !done && -dy >= min && abs(dy) > abs(dx)) {
                        armed = true
                        if (PanelsCfg.navHold != "none") postDelayed(holdRun, 320)
                    }
                    // the finger keeps going: it is a swipe, not a hold
                    if (armed && -dy > min * 4) removeCallbacks(holdRun)
                }
                MotionEvent.ACTION_UP -> {
                    removeCallbacks(holdRun)
                    val dx = e.rawX - x0; val dy = e.rawY - y0
                    if (!done) {
                        if (armed) {
                            done = true
                            fire(this, when (zone) { "left" -> PanelsCfg.navLeft; "right" -> PanelsCfg.navRight; else -> PanelsCfg.navCentre }, "bottom")
                        } else if (abs(dx) >= min * 2 && abs(dx) > abs(dy) * 1.5f) { done = true; fire(this, PanelsCfg.navSide, "bottom") }
                    }
                }
                MotionEvent.ACTION_CANCEL -> removeCallbacks(holdRun)
            }
            return true
        }
    }
}
