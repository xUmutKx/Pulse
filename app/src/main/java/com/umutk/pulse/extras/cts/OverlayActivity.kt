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

    // Full-kill close: closeOverlay parks this task instead of finishing it
    // (finishing while front-most is what surfaced the launcher). But the parked
    // instance keeps its last rendered frame, so the next trigger resumed the
    // OLD capture for a frame before onNewIntent swapped it — a visible flash.
    // Once the close has fully hidden us (onStop), finish for real so the next
    // trigger starts from a fresh onCreate, whose first frame already carries
    // the new capture. Cancelled if we are re-triggered before it fires.
    private var killWhenHidden = false
    private val killHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val finishWhenHidden = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        alive = true
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        // the bars are always dark with light icons (the capture and the results are dark), whatever the phone's theme: the clock and battery were sometimes dark on dark
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        android.util.Log.d("CircleToSearch", "OverlayActivity onCreate")
        
        // Allow chrome://inspect attachment for diagnosing engine tabs (debug builds only)
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            android.webkit.WebView.setWebContentsDebuggingEnabled(true)
        }

        // The result pages' cookies are kept between searches (an answered cookie banner or "verify you are human" check is not asked again);
        // only Google's own session cookies are dropped (a trust-flagged Google jar broke Lens) and Google's consent is set.
        // off the main thread: the capture shows at once, the jar is ready long before a result page loads
        kotlin.concurrent.thread(name = "cts-cookies") { CtsCookies.prepare() }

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
                    CircleToSearchScreen(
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
                    )
                }
            }
        }

    }


    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        android.util.Log.d("CircleToSearch", "OverlayActivity onNewIntent - Resetting state")
        setIntent(intent)

        // Re-triggered before the pending kill fired: this instance stays.
        killWhenHidden = false
        killHandler.removeCallbacks(finishWhenHidden)
        
        // IMMEDIATE NULLING to prevent flash of previous screen
        screenshotBitmap.value = null
        searchModeOverride.value = null
        
        loadScreenshot()
        updateOverride(intent)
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
        } else {
            android.util.Log.e("CircleToSearch", "No bitmap in Repository")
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
    }

    override fun onResume() {
        super.onResume()
        // Belt-and-braces alongside onNewIntent: if we are visible again the
        // parked kill must never fire.
        killWhenHidden = false
        killHandler.removeCallbacks(finishWhenHidden)
    }

    override fun onDestroy() {
        super.onDestroy()
        alive = false
        killHandler.removeCallbacks(finishWhenHidden)
        if (isFinishing) {
             com.umutk.pulse.extras.cts.data.BitmapRepository.clear()
             com.umutk.pulse.extras.cts.utils.InstantOcrStore.clear()
             com.umutk.pulse.extras.cts.utils.StorageUtils.clearAppCache(this)
             // the pictures of the results go too, so nothing of the search stays in memory (the keyboard and the next app get it back)
             runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
        }
    }

    companion object {
        /** The search screen is up (the assistant's root fallback starts it only when nothing else did). */
        @Volatile @JvmStatic var alive = false
        /** Grace after being hidden before the parked task is finished, so the
         *  kill never lands mid task-transition. */
        private const val KILL_AFTER_HIDE_DELAY_MS = 500L
    }
}
