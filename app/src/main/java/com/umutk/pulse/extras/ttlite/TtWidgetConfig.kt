package com.umutk.pulse.extras.ttlite

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.umutk.pulse.AppLookGuard
import com.umutk.pulse.Cfg
import com.umutk.pulse.ExtraToolLook
import com.umutk.pulse.Look
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PCheck
import com.umutk.pulse.PTheme
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.PkSwitch
import com.umutk.pulse.tr

/** The settings of one widget, with a live preview: opens when the widget is placed, and again from the launcher. */
class TtWidgetConfig : ComponentActivity() {
    // the same care as ExtraToolActivity: the look this window resolved is its own, Pulse gets its own back
    private var ownResolved: PTheme? = null
    override fun onPause() { super.onPause(); ownResolved = Look.resolved }
    override fun onResume() { super.onResume(); Look.resolved = ownResolved }
    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val m = AppWidgetManager.getInstance(this)
        // only a widget of this app is drawn over: the launcher starts this window, so its number comes from outside
        val style = TtWidget.ALL.indexOfFirst { it.name == runCatching { m.getAppWidgetInfo(id)?.provider?.className }.getOrNull() }
        if (style < 0) { finish(); return }
        Cfg.load(this); Opt.load(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val s = TtStore(this)
        setContent {
            LookHost(lookId = ExtraToolLook.get(this)) { th ->
                var o by remember { mutableStateOf(WidgetOpt.load(s, id)) }
                var ask by remember { mutableStateOf(0) }
                val size = TtWidget.defSize(style)
                val pic = remember(o) { WidgetDraw.render(this, s, o, style, size.first + (if (style == TtWidget.MINI) 0 else 60), size.second) }
                Column(Modifier.fillMaxSize().background(th.bg.copy(alpha = 1f)).statusBarsPadding().navigationBarsPadding()) {
                    PkBar(tr("Widget settings", "Widget ayarları"), { finish() }, TtWidget.styleName(style))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // a piece of wallpaper behind the preview, so the see-through backgrounds can be judged
                        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF3A4A5C), Color(0xFF14181F), Color(0xFF6B5A7A))), RoundedCornerShape(T.radius)).padding(16.dp), contentAlignment = Alignment.Center) {
                            Image(pic.asImageBitmap(), null, if (style == TtWidget.MINI) Modifier.width(150.dp) else Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                        }
                        PCard {
                            PkRow("image", tr("Background", "Arka plan"), WidgetOpt.bgNames.getOrElse(o.bg) { "" }) { ask = 1 }
                            PkRow("palette", tr("Colour", "Renk"), WidgetOpt.accNames.getOrElse(o.acc) { "" }) { ask = 2 }
                            if (style == TtWidget.MINI) PkRow("eyeOn", tr("Shows", "Gösterilecek"), TtRow.label(o.one)) { ask = 3 }
                            else PkSwitch("clock", tr("Time of the update", "Güncelleme saati"), o.time) { o = o.copy(time = it) }
                        }
                        if (style != TtWidget.MINI) PCard {
                            PkHead(tr("Shows", "Gösterilecekler"))
                            for (i in 0..2) {
                                val on = o.mask and (1 shl i) != 0
                                // at least one line stays
                                fun flip() { val nm = o.mask xor (1 shl i); if (nm != 0) o = o.copy(mask = nm) }
                                Row(Modifier.fillMaxWidth().clickable { flip() }, verticalAlignment = Alignment.CenterVertically) {
                                    PCheck(on, { flip() })
                                    Text(TtRow.label(i), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                        PButton(tr("Save", "Kaydet"), Modifier.fillMaxWidth()) {
                            o.save(s, id)
                            TtWidget.draw(this@TtWidgetConfig, m, id, style)
                            TtCheck.now(this@TtWidgetConfig)
                            setResult(Activity.RESULT_OK, result)
                            finish()
                        }
                    }
                }
                when (ask) {
                    1 -> PkChoice(tr("Background", "Arka plan"), WidgetOpt.bgNames, o.bg, { ask = 0 }) { o = o.copy(bg = it) }
                    2 -> PkChoice(tr("Colour", "Renk"), WidgetOpt.accNames, o.acc, { ask = 0 }) { o = o.copy(acc = it) }
                    3 -> PkChoice(tr("Shows", "Gösterilecek"), (0..2).map { TtRow.label(it) }, o.one, { ask = 0 }) { o = o.copy(one = it) }
                }
            }
        }
    }
}
