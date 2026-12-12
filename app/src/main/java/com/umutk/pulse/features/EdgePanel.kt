package com.umutk.pulse.features

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * Pulse's own edge panel, in place of One UI Home's: a thin handle at the screen's side (drawn by the accessibility helper that is already on, so no
 * "display over other apps" permission and nothing for the system to kill); a swipe in from it, or a tap, slides out a column of chosen apps.
 * The panel's apps: the ones picked in Toolkit > Edge panel, else the phone's own camera, browser, messages, settings and Pulse.
 */
object EdgePanel {
    private const val PREFS = "edge_panel"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    // off for good: Panels is the edge panel now, so this older one never draws its handle
    @Suppress("UNUSED_PARAMETER") fun on(c: Context) = false
    fun right(c: Context) = p(c).getBoolean("right", true)
    fun apps(c: Context): List<String> = p(c).getString("apps", null)?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
    fun setApps(c: Context, l: List<String>) = p(c).edit().putString("apps", l.joinToString("\n")).apply()
    fun set(c: Context, on: Boolean? = null, right: Boolean? = null) {
        p(c).edit().apply { on?.let { putBoolean("on", it) }; right?.let { putBoolean("right", it) } }.apply()
        CoverAccessibilityService.instance?.let { s -> hide(s); if (on(c)) show(s) }
    }

    private var handle: View? = null
    private var panel: View? = null

    private fun wm(c: Context) = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    /** The apps the panel shows: the chosen ones, else a few the phone surely has. */
    private fun shown(c: Context): List<String> {
        val pm = c.packageManager
        val picked = apps(c).filter { runCatching { pm.getLaunchIntentForPackage(it) != null }.getOrDefault(false) }
        if (picked.isNotEmpty()) return picked
        fun of(i: Intent) = runCatching { pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }.getOrNull()?.takeIf { it != "android" }
        return listOfNotNull(
            of(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)),
            of(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com"))),
            of(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:"))),
            of(Intent(Intent.ACTION_DIAL)),
            of(Intent(android.provider.Settings.ACTION_SETTINGS)),
            c.packageName,
        ).distinct()
    }

    /** The handle at the side; called by the accessibility helper when it starts, and when the setting changes. */
    @SuppressLint("ClickableViewAccessibility")
    fun show(s: AccessibilityService) {
        if (!on(s) || handle != null) return
        val right = right(s)
        val v = View(s).apply {
            background = GradientDrawable().apply { cornerRadius = dp(s, 3).toFloat(); setColor(Color.argb(150, 255, 255, 255)) }
        }
        val box = FrameLayout(s).apply {
            addView(v, FrameLayout.LayoutParams(dp(s, 5), FrameLayout.LayoutParams.MATCH_PARENT, if (right) Gravity.END else Gravity.START).apply { setMargins(dp(s, 3), 0, dp(s, 3), 0) })
            var x0 = 0f
            setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { x0 = e.rawX; true }
                    // a swipe in from the edge, or a tap on the handle, opens the panel
                    MotionEvent.ACTION_UP -> { val dx = e.rawX - x0; if (kotlin.math.abs(dx) < dp(s, 8) || (right && dx < 0) || (!right && dx > 0)) open(s); true }
                    else -> true
                }
            }
        }
        val lp = WindowManager.LayoutParams(dp(s, 18), dp(s, 140), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
            gravity = (if (right) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
            y = -dp(s, 80)
        }
        if (runCatching { wm(s).addView(box, lp) }.isSuccess) handle = box
    }

    fun hide(s: Context) {
        handle?.let { h -> runCatching { wm(s).removeView(h) } }; handle = null
        close(s)
    }

    private fun close(s: Context) { panel?.let { v -> runCatching { wm(s).removeView(v) } }; panel = null }

    @SuppressLint("ClickableViewAccessibility")
    private fun open(s: AccessibilityService) {
        if (panel != null) { close(s); return }
        val right = right(s)
        val dark = (s.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val pm = s.packageManager
        val col = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(s, 10), dp(s, 14), dp(s, 10), dp(s, 14))
            background = GradientDrawable().apply { cornerRadius = dp(s, 26).toFloat(); setColor(if (dark) Color.BLACK else Color.rgb(246, 246, 248)); if (dark) setStroke(dp(s, 1), Color.rgb(48, 48, 52)) }
            elevation = dp(s, 8).toFloat()
        }
        shown(s).forEach { pkg ->
            val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull() ?: return@forEach
            col.addView(ImageView(s).apply {
                setImageDrawable(icon)
                contentDescription = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                setPadding(dp(s, 4), dp(s, 4), dp(s, 4), dp(s, 4))
                setOnClickListener {
                    close(s)
                    runCatching { pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { s.startActivity(it) } }
                }
            }, LinearLayout.LayoutParams(dp(s, 54), dp(s, 54)).apply { setMargins(0, dp(s, 4), 0, dp(s, 4)) })
        }
        // the panel's own settings (the apps it holds, its side): Toolkit > Edge panel
        col.addView(ImageView(s).apply {
            setImageResource(com.umutk.pulse.R.drawable.ic_toolkit_tile)
            setColorFilter(if (dark) Color.WHITE else Color.DKGRAY)
            setPadding(dp(s, 12), dp(s, 12), dp(s, 12), dp(s, 12))
            setOnClickListener {
                close(s)
                runCatching { s.startActivity(Intent(s, com.umutk.pulse.MainActivity::class.java).putExtra("start", "toolkit:edgepanel").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
            }
        }, LinearLayout.LayoutParams(dp(s, 48), dp(s, 48)).apply { topMargin = dp(s, 6) })
        val scroll = ScrollView(s).apply { isVerticalScrollBarEnabled = false; addView(col) }
        // the rest of the screen: a touch outside closes the panel
        val root = FrameLayout(s).apply {
            setBackgroundColor(Color.argb(60, 0, 0, 0))
            setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_DOWN) close(s); true }
            addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, (if (right) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL).apply { setMargins(dp(s, 12), dp(s, 40), dp(s, 12), dp(s, 40)) })
            isFocusableInTouchMode = true
            setOnKeyListener { _, k, e -> if (k == android.view.KeyEvent.KEYCODE_BACK && e.action == android.view.KeyEvent.ACTION_UP) { close(s); true } else false }
        }
        scroll.translationX = (if (right) 1 else -1) * dp(s, 90).toFloat(); scroll.alpha = 0f
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
        if (runCatching { wm(s).addView(root, lp) }.isSuccess) {
            panel = root
            root.requestFocus()
            scroll.animate().translationX(0f).alpha(1f).setDuration(220).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        }
    }
}

/** Toolkit > Edge panel: on/off, the side, and the apps it holds (picked from the phone's apps). */
@Composable
internal fun EdgePanelTool() {
    val c = LocalContext.current
    var on by remember { mutableStateOf(EdgePanel.on(c)) }
    var right by remember { mutableStateOf(EdgePanel.right(c)) }
    var picked by remember { mutableStateOf(EdgePanel.apps(c)) }
    var choose by remember { mutableStateOf(false) }
    val helper = CoverAccessibilityService.instance != null
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("menu", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
            Text(tr("Edge panel", "Kenar paneli"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            PSwitch(on, { on = it; EdgePanel.set(c, on = it); if (it && !helper) runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("forward", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
            Text(tr("Right side", "Sağ kenar"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            PSwitch(right, { right = it; EdgePanel.set(c, right = it) })
        }
        Row(Modifier.fillMaxWidth().clickable { choose = !choose }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("apps", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
            Text(tr("Apps", "Uygulamalar"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text("${picked.size}", color = Look.accent, fontSize = 14.sp)
        }
        if (choose) {
            val pm = c.packageManager
            val all = remember {
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
            }
            all.forEach { (pkg, name) ->
                val sel = pkg in picked
                Row(Modifier.fillMaxWidth().clickable {
                    picked = if (sel) picked - pkg else (picked + pkg).take(12)
                    EdgePanel.setApps(c, picked)
                }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (sel) PIcon("check", Look.accent, 18.dp)
                }
            }
        }
    }
}
