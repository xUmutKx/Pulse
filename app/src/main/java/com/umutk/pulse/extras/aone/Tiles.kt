package com.umutk.pulse.extras.aone

import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlin.concurrent.thread
import kotlin.math.roundToInt

/** Yenileme hızını 60 Hz ↔ en yüksek arasında değiştirir. */
class AOneHzTile : TileService() {
    private fun maxHz(): Int {
        val d = (getSystemService(DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY)
        return d?.supportedModes?.maxOfOrNull { it.refreshRate.roundToInt() } ?: 120
    }
    private fun cur(): Int = Settings.System.getString(contentResolver, "peak_refresh_rate")?.toFloatOrNull()?.roundToInt() ?: maxHz()

    override fun onStartListening() = refresh(cur())

    private fun refresh(hz: Int) {
        qsTile?.apply {
            label = "$hz Hz"
            state = if (hz > 60) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        val next = if (cur() > 60) 60 else maxHz()
        refresh(next)
        thread {
            Root.execBlocking("settings put system peak_refresh_rate $next.0; settings put system min_refresh_rate $next.0")
        }
    }
}

class AOneUiTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() }
    }
    override fun onClick() { thread { Root.execBlocking("pkill -f com.android.systemui") } }
}

/** Acil durum: gezinme çubuğu, çözünürlük, DPI ve gizli ikonları geri getirir. */
class AOneFixTile : TileService() {
    override fun onStartListening() { qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() } }
    override fun onClick() { thread { Root.execBlocking(PANIC_CMD) } }
}
