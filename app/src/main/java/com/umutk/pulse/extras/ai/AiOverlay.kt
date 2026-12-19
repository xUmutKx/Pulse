package com.umutk.pulse.extras.ai

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.umutk.pulse.AiLook
import com.umutk.pulse.BubbleCloseButton
import com.umutk.pulse.LookHost

private class OvOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
    fun start() { ctl.performRestore(Bundle()); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
}

/**
 * Pulse AI's chat in a window of its own over every app (the top right button of the chat): the whole chat, with its keyboard, in a panel you can
 * drag by its top edge; the app under it stays in reach beside it. Its X closes it.
 */
object AiOverlayChat {
    private var view: ComposeView? = null
    private var owner: OvOwner? = null
    val open: Boolean get() = view != null

    /** Opens the window; false when "display over other apps" is off (its settings page opens then). */
    fun show(ctx: Context): Boolean {
        val app = ctx.applicationContext
        if (view != null) return true
        if (!com.umutk.pulse.Compat.canOverlay(app)) {
            runCatching { app.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return false
        }
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = app.resources.displayMetrics
        val w = (d.widthPixels * .94f).toInt(); val h = (d.heightPixels * .6f).toInt()
        val lp = WindowManager.LayoutParams(
            w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // it takes the keyboard (the chat is typed in) and lets touches outside it go to the app under
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START; x = (d.widthPixels - w) / 2; y = (d.heightPixels * .3f).toInt()
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        val o = OvOwner().also { it.start() }
        val v = ComposeView(app).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            // no activity behind this window: file pickers have nothing to launch from, and Back is its own
            val back = object : androidx.activity.OnBackPressedDispatcherOwner {
                override val lifecycle: Lifecycle get() = o.lifecycle
                override val onBackPressedDispatcher = androidx.activity.OnBackPressedDispatcher()
            }
            val reg = object : ActivityResultRegistryOwner {
                override val activityResultRegistry = object : ActivityResultRegistry() {
                    override fun <I : Any?, O : Any?> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {}
                }
            }
            setContent {
                CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides back, LocalActivityResultRegistryOwner provides reg) {
                    LookHost(transparent = true, lookId = AiLook.get(app)) { _ ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(AiBg)) {
                            Box(Modifier.fillMaxSize().padding(top = 22.dp).imePadding()) { AiHub(onBack = { hide() }) }
                            // the top edge moves the window
                            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(26.dp).pointerInput(Unit) {
                                detectDragGestures { _, drag ->
                                    lp.x += drag.x.toInt(); lp.y += drag.y.toInt()
                                    runCatching { wm.updateViewLayout(this@apply, lp) }
                                }
                            }) {
                                Box(Modifier.align(Alignment.Center).height(4.dp).fillMaxWidth(.14f).clip(RoundedCornerShape(2.dp)).background(AiInk.copy(alpha = .35f)))
                            }
                            BubbleCloseButton(AiInk, Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)) { hide() }
                        }
                    }
                }
            }
        }
        return runCatching { wm.addView(v, lp); view = v; owner = o; true }.getOrDefault(false)
    }

    fun hide() {
        val v = view ?: return
        val app = v.context
        runCatching { (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) }
        owner?.stop(); owner = null; view = null
    }
}
