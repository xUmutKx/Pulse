package com.umutk.pulse.features

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.umutk.pulse.Cfg
import com.umutk.pulse.LocalOpenTool
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/**
 * A Toolkit tool in a small window over whatever is on screen: the edge panel's tools open here, so Pulse itself never comes to the front.
 * Its own task (not in the recent apps); a second tool replaces the first. A tool with a one-shot action (the QR reader) just runs it.
 */
class ToolPopActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra("tool").orEmpty()
        ToolkitCatalog.action(key)?.let { a -> runCatching { a(this) }; finish(); return }
        val body = ToolkitCatalog.body(key) ?: run { ToolkitCatalog.open(this, key); finish(); return }
        val e = ToolkitCatalog.find(key)
        Cfg.load(this); Opt.load(this)
        ToolkitAction.label = ""; ToolkitAction.run = null
        setContent {
            LookHost(transparent = true) {
                Box(Modifier.fillMaxSize()) {
                    // the window turns in like a card flipping over
                    val flip = remember { Animatable(90f) }
                    LaunchedEffect(Unit) { flip.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) }
                    val h = (LocalConfiguration.current.screenHeightDp * .7f).dp
                    CompositionLocalProvider(LocalOpenTool provides { id -> if (id.isNotEmpty()) ToolkitCatalog.open(this@ToolPopActivity, id); finish() }) {
                        WinAlert(
                            onDismissRequest = { finish() },
                            title = { Text(e?.let { tr(it.label, it.trLabel) } ?: key, Modifier.graphicsLayer { rotationX = flip.value; cameraDistance = 12f * density }) },
                            text = {
                                Column(Modifier.graphicsLayer { rotationX = flip.value; cameraDistance = 12f * density; alpha = 1f - flip.value / 90f }
                                    .heightIn(max = h).verticalScroll(rememberScrollState())) {
                                    Column((if (ToolkitCatalog.flow(key)) Modifier else Modifier.heightIn(max = h)), verticalArrangement = Arrangement.spacedBy(10.dp)) { body() }
                                }
                            },
                            confirmButton = { TextButton({ finish() }) { Text(tr("Close", "Kapat")) } },
                            dismissButton = if (ToolkitAction.label.isNotEmpty()) ({ TextButton({ ToolkitAction.run?.invoke() }) { Text(ToolkitAction.label) } }) else null,
                        )
                    }
                }
            }
        }
    }

    // another tool asked for while one is open: the window shows the new one
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); recreate() }

    override fun onDestroy() { super.onDestroy(); if (isFinishing) { ToolkitAction.label = ""; ToolkitAction.run = null } }
}
