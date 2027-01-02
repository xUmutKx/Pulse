/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.cts.data.BitmapRepository
import com.umutk.pulse.extras.cts.ui.CircleToSearchScreen
import com.umutk.pulse.extras.cts.ui.theme.CircleToSearchTheme

class OverlayActivity : ComponentActivity() {
    
    private val screenshotBitmap = androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null)
    private val searchModeOverride = androidx.compose.runtime.mutableStateOf<Boolean?>(null)
    /** A new search over an open one (Circle to Search started from inside itself): the whole screen starts again, so the new capture is on top, not under the old results. */
    private val session = androidx.compose.runtime.mutableIntStateOf(0)

    // Full-kill close: closeOverlay parks this task instead of finishing it
    // (finishing while front-most is what surfaced the launcher). But the parked
    // instance keeps its last rendered frame, so the next trigger resumed the
    // OLD capture for a frame before onNewIntent swapped it — a visible flash.
    // Once the close has fully hidden us (onStop), finish for real so the next
    // trigger starts from a fresh onCreate, whose first frame already carries
    // the new capture. Cancelled if we are re-triggered before it fires.
    private var killWhenHidden = false
    private val killHandler = android.os.Handler(android.os.Looper.getMainLooper())
    // closed: the search goes for good (its task too), nothing of it waits behind the app
    private val finishWhenHidden = Runnable { runCatching { finishAndRemoveTask() }.onFailure { finish() } }
    /** Swiped away (home, another app) and not covered by something it opened itself (the photo picker, the camera): it closes for good, so its pages stop working unseen. */
    private val closeIfLeft = Runnable {
        if (isFinishing || isChangingConfigurations || shownNow) return@Runnable
        // the photo picker, the camera or a share sheet it opened itself is on top: it waits for them
        if (System.currentTimeMillis() - ownAwayAt < 10 * 60_000L) return@Runnable
        val top = runCatching {
            (getSystemService(android.app.ActivityManager::class.java)).appTasks.firstOrNull { it.taskInfo.taskId == taskId }?.taskInfo?.topActivity
        }.getOrNull()
        if (top == null || top.className == javaClass.name) runCatching { finishAndRemoveTask() }.onFailure { finish() }
    }
    private var shownNow = false

    override fun onCreate(savedInstanceState: Bundle?) {
        alive = true
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        // the bars are always dark with light icons (the capture and the results are dark), whatever the phone's theme: the clock and battery were sometimes dark on dark
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        holdRotation(intent)
        android.util.Log.d("CircleToSearch", "OverlayActivity onCreate")
        if (relaunchIfWindowed()) return
        
        // Allow chrome://inspect attachment for diagnosing engine tabs (debug builds only)
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            android.webkit.WebView.setWebContentsDebuggingEnabled(true)
        }

        // The result pages' cookies are kept between searches (an answered cookie banner or "verify you are human" check is not asked again);
        // only Google's own session cookies are dropped (a trust-flagged Google jar broke Lens) and Google's consent is set.
        // off the main thread: the capture shows at once, the jar is ready long before a result page loads
        kotlin.concurrent.thread(name = "cts-cookies") { com.umutk.pulse.extras.cts.ui.CtsOpt.load(applicationContext); val o = com.umutk.pulse.extras.cts.ui.CtsOpt
            // signed in to YTXTube: the same Google account here too, without a second sign-in
            val ytx = o.ytxLogin && !o.googleSignedIn && runCatching { com.umutk.pulse.extras.ytx.SecureStore(applicationContext, "google_session", multiProcess = true).get("cookies") }.getOrNull()?.isNotBlank() == true
            CtsCookies.prepare(o.googleSignedIn || ytx)
            if (ytx) CtsCookies.importYtx(applicationContext) }

        // Ensure the activity can receive touches and focus properly
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        
        com.umutk.pulse.extras.cts.AssistSessionService.registerOverlayActivity(this)

        loadScreenshot()
        updateOverride(intent)

        // the search's own dark mode (on by default) or the app's AMOLED: the sheets and the bars are black, never Material white
        CtsPrefs.load(this); com.umutk.pulse.extras.cts.ui.CtsOpt.load(this)
        val darkUi = CtsPrefs.amoled || runCatching { com.umutk.pulse.extras.cts.utils.UIPreferences(this).isDarkMode() }.getOrDefault(true)
        setContent {
            CircleToSearchTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    androidx.compose.runtime.key(session.intValue) { CircleToSearchScreen(
                        capturedScreenshot = screenshotBitmap.value,
                        searchModeOverride = searchModeOverride.value,
                        onClose = {
                            BitmapRepository.clear()
                            com.umutk.pulse.extras.cts.utils.InstantOcrStore.clear()
                            killWhenHidden = true
                            // Kill only the overlay: park this task behind the
                            // app in use (instant reveal, no launch animation),
                            // then verify what surfaced and repair to the seeded
                            // app if the stack beneath was wrong (see
                            // closeOverlay). Never finish — the parked task is
                            // reused via onNewIntent on the next trigger.
                            val svc = com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance
                            if (svc != null) {
                                svc.closeOverlay(this@OverlayActivity)
                            } else {
                                // Accessibility service not running: we have no
                                // seeded target — park only, never finish.
                                moveTaskToBack(true)
                            }
                        }
                    ) }
                }
            }
        }

    }


    /** Keeps the screen as the app under the search had it (also 180°), so the shot is never shown turned. */
    private fun holdRotation(i: android.content.Intent?) {
        // no turn sent (the assistant's own start): the screen's turn as it is now, before this window changes it
        requestedOrientation = when (i?.getIntExtra("EXTRA_ROTATION", -1)?.takeIf { it >= 0 } ?: screenTurn()) {
            android.view.Surface.ROTATION_0 -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            android.view.Surface.ROTATION_90 -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            android.view.Surface.ROTATION_180 -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
            android.view.Surface.ROTATION_270 -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun screenTurn(): Int = runCatching { (getSystemService(android.content.Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY).rotation }.getOrDefault(-1)

    /** A shot of the whole screen is shown the way it was taken: a wide one in landscape, a tall one in portrait. Other pictures are left alone. */
    private fun holdShot(b: android.graphics.Bitmap) {
        val m = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        runCatching { (getSystemService(android.content.Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealMetrics(m) }.getOrElse { return }
        if (maxOf(b.width, b.height) != maxOf(m.widthPixels, m.heightPixels) || minOf(b.width, b.height) != minOf(m.widthPixels, m.heightPixels)) return
        val wide = b.width > b.height
        if (wide == (m.widthPixels > m.heightPixels)) return
        requestedOrientation = when {
            !wide -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            screenTurn() == android.view.Surface.ROTATION_270 -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        holdRotation(intent)
        android.util.Log.d("CircleToSearch", "OverlayActivity onNewIntent - Resetting state")
        setIntent(intent)
        if (relaunchIfWindowed()) return

        // Re-triggered before the pending kill fired: this instance stays.
        killWhenHidden = false
        killHandler.removeCallbacks(finishWhenHidden)
        
        // IMMEDIATE NULLING to prevent flash of previous screen
        screenshotBitmap.value = null
        searchModeOverride.value = null
        session.intValue++
        
        loadScreenshot()
        updateOverride(intent)
    }

    /**
     * Opened as a pop-up or split window (Samsung did this for a picture searched from inside the app): finish and start again full screen once,
     * by reflection, else by root or Shizuku; the picture is kept for the new start. True when it restarted.
     */
    private fun relaunchIfWindowed(): Boolean {
        if (!isInMultiWindowMode || isInPictureInPictureMode || intent.getBooleanExtra("cts_full", false)) return false
        val again = android.content.Intent(intent).putExtra("cts_full", true)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION)
        relaunching = true
        alive = false
        finish()
        overridePendingTransition(0, 0)
        val app = applicationContext
        val h = android.os.Handler(android.os.Looper.getMainLooper())
        h.postDelayed({
            start(app, again)
            h.postDelayed({
                if (!alive && CtsSystem.privileged()) kotlin.concurrent.thread {
                    runCatching { com.umutk.pulse.extras.blackout.Privilege.run("am start --windowingMode 1 -n ${app.packageName}/${OverlayActivity::class.java.name} --ez cts_full true --es triggered_by app -f 0x10010000") }
                }
            }, 700L)
        }, 150L)
        return true
    }

    private fun updateOverride(intent: android.content.Intent) {
        if (intent.hasExtra("EXTRA_SEARCH_MODE_OVERRIDE")) {
            searchModeOverride.value = intent.getBooleanExtra("EXTRA_SEARCH_MODE_OVERRIDE", false)
        } else {
            searchModeOverride.value = null
        }
    }

    private fun loadScreenshot() {
        val bitmap = BitmapRepository.getScreenshot()
        if (bitmap != null) {
            android.util.Log.d("CircleToSearch", "Bitmap loaded from Repository. Size: ${bitmap.width}x${bitmap.height}")
            screenshotBitmap.value = bitmap
            holdShot(bitmap)
        } else {
            android.util.Log.e("CircleToSearch", "No bitmap in Repository")
            // no picture (a protected app): the window stays clear and the app shows under the search, never an older capture
            screenshotBitmap.value = null
        }
    }
    
    override fun onStart() {
        super.onStart()
        // While Circle to Search is in front, park the bottom-edge long-press
        // triggers: they are TYPE_ACCESSIBILITY_OVERLAY windows that float above
        // this activity and their corner arcs overlap the bottom bar's outer
        // buttons, swallowing taps (the trigger is pointless while CTS is open).
        com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance
            ?.setBottomEdgeHidden(true)
    }

    override fun onStop() {
        super.onStop()
        CtsCookies.flush()
        // Overlay left the foreground (closed or backgrounded): bring the triggers
        // back so they work again over regular apps.
        com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance
            ?.setBottomEdgeHidden(false)

        // The close has fully hidden us: nobody can see the task end, so kill
        // the parked instance (a beat past the task transition) instead of
        // keeping it around — the next trigger then starts fresh instead of
        // flashing this session's capture. Removing a background task cannot
        // surface the launcher over the app just brought to front.
        if (killWhenHidden) {
            killWhenHidden = false
            killHandler.postDelayed(finishWhenHidden, KILL_AFTER_HIDE_DELAY_MS)
        }
        else if (!isChangingConfigurations) killHandler.postDelayed(closeIfLeft, 600L)
    }

    override fun onResume() {
        super.onResume()
        // Belt-and-braces alongside onNewIntent: if we are visible again the
        // parked kill must never fire.
        killWhenHidden = false
        killHandler.removeCallbacks(finishWhenHidden)
        killHandler.removeCallbacks(closeIfLeft)
        ownAwayAt = 0L
        shownNow = true
    }

    override fun onPause() {
        super.onPause()
        shownNow = false
    }

    override fun onDestroy() {
        super.onDestroy()
        alive = false
        // the search is closed: YTXTube may go to picture-in-picture again
        com.umutk.pulse.extras.ytx.YtxPipGate.release()
        killHandler.removeCallbacks(finishWhenHidden)
        killHandler.removeCallbacks(closeIfLeft)
        if (relaunching) { relaunching = false; return }
        if (isFinishing) {
             com.umutk.pulse.extras.cts.data.BitmapRepository.clear()
             com.umutk.pulse.extras.cts.utils.InstantOcrStore.clear()
             com.umutk.pulse.extras.cts.utils.StorageUtils.clearAppCache(this)
             // the pictures of the results go too, so nothing of the search stays in memory (the keyboard and the next app get it back)
             runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
        }
    }

    companion object {
        /** When the search opened a screen of its own (photo picker, camera, share) that covers it: leaving to it does not close the search. */
        @Volatile @JvmStatic var ownAwayAt = 0L
        @JvmStatic fun goingAway() { ownAwayAt = System.currentTimeMillis() }
        /** The search screen is up (the assistant's root fallback starts it only when nothing else did). */
        @Volatile @JvmStatic var alive = false
        /** Finishing only to start again full screen: the picture and the caches stay. */
        @Volatile private var relaunching = false
        /**
         * Options that ask for a full-screen window: on Samsung phones a search started from inside the app (a picked picture) was opened
         * as a pop-up window over half the screen, which then slid back and stayed there. The windowing mode is set by reflection (no public API); where that is
         * refused, nothing changes.
         */
        @JvmStatic fun fullOptions(): android.os.Bundle? = runCatching {
            val o = android.app.ActivityOptions.makeBasic()
            android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, 1)
            o.toBundle()
        }.getOrNull()

        /** Starts the search full screen. */
        @JvmStatic fun start(ctx: android.content.Context, i: android.content.Intent) {
            runCatching { ctx.startActivity(i, fullOptions()) }.onFailure { runCatching { ctx.startActivity(i) } }
        }
        /** Grace after being hidden before the parked task is finished, so the
         *  kill never lands mid task-transition. */
        private const val KILL_AFTER_HIDE_DELAY_MS = 500L
    }
}
