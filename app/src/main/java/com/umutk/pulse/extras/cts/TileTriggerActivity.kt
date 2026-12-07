/*
 * Copyright (C) 2025 AKS-Labs
 */

package com.umutk.pulse.extras.cts

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.umutk.pulse.R

/**
 * A transparent activity launched from the Quick Settings tiles.
 * Launching an activity from TileService automatically collapses the notification shade.
 *
 * The [EXTRA_TILE_MODE] extra selects what the tile does:
 *  - "cts" (default): capture the current screen and open Circle to Search.
 *  - "translate": capture the current screen and run the translator overlay on it
 *    (the overlay bottom bar's Translate short-press behavior).
 *  - "screen_translate": capture the current screen and run the live screen
 *    translate over the interactive screen (tap-through, the long-press behavior).
 *  - "camera": deep-link straight into the module's live camera — the overlay
 *    bottom bar's Camera path (no accessibility required).
 */
class TileTriggerActivity : Activity() {

    private val tileMode: String
        get() = intent?.getStringExtra(EXTRA_TILE_MODE) ?: "cts"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // called after a force stop: the accessibility service the phone switched off comes back
        applicationContext.let { app -> kotlin.concurrent.thread(name = "cts-heal", isDaemon = true) { runCatching { CtsSystem.ensureA11y(app) } } }

        // Hide from recents and UI
        // Theme is set in manifest (Translucent/Transparent)

        // Disable window animations for this activity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }

        android.util.Log.d("CircleToSearchTile", "TileTriggerActivity started (mode=$tileMode)")

        // Wait 500ms for the quick settings panel to collapse cleanly across all Android OEM skins (OneUI, MIUI/HyperOS, ColorOS)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            when (tileMode) {
                MODE_TRANSLATE, MODE_SCREEN_TRANSLATE -> {
                    val service = CircleToSearchAccessibilityService.instance
                    if (service == null) {
                        Toast.makeText(this, getString(R.string.cts_toast_enable_accessibility_tile), Toast.LENGTH_LONG).show()
                    } else {
                        // Capture the current screen through the accessibility
                        // service, then hand it to the requested translate flow.
                        // BOTH flows go through the a11y service's translator
                        // bridge — the activity-hosted AssistantTranslateOverlay
                        // is only attached while the CTS overlay session is open,
                        // which is never the case for a tile.
                        // the screen's text is read on the phone and handed to the translator app (CtsTranslate)
                        val app = applicationContext
                        service.captureScreenThen { bmp ->
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).let { CtsTranslate.screen(app, bmp, it) }
                        }
                    }
                }
                MODE_CAMERA -> {
                    // the camera tile: Google Lens's camera when it is there, else the phone's camera
                    val lens = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("googleapp://lens")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { startActivity(lens) }.recoverCatching {
                        startActivity(android.content.Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        Toast.makeText(this, getString(R.string.cts_toast_lens_not_available), Toast.LENGTH_SHORT).show()
                    }
                }
                // the screenshot service when it is on, else the assistant session (asked on purpose: the Windows launcher's block does not apply)
                else -> if (!CtsSystem.open(this, force = true)) Toast.makeText(this, getString(R.string.cts_toast_enable_accessibility_tile), Toast.LENGTH_LONG).show()
            }
            finish()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
            } else {
                @Suppress("DEPRECATION")
                overridePendingTransition(0, 0)
            }
        }, if (intent?.getBooleanExtra(EXTRA_FAST, false) == true) 120L else 500L)
    }

    companion object {
        const val EXTRA_TILE_MODE = "tile_mode"
        /** Started from a button (the launcher's Cortana), not from the shade: no wait for the panel to close. */
        const val EXTRA_FAST = "fast"

        const val MODE_TRANSLATE = "translate"
        const val MODE_SCREEN_TRANSLATE = "screen_translate"
        const val MODE_CAMERA = "camera"
    }
}
