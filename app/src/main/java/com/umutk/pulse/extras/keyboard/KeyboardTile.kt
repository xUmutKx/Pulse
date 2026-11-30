package com.umutk.pulse.extras.keyboard

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.umutk.pulse.features.collapsePanel

/** Quick settings tile: show or hide the accessibility keyboard over the app in front, with or without a text box. */
@androidx.annotation.RequiresApi(24)
class KeyboardTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = if (AccessKeyboardService.instance?.padOpen() == true) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        AccessKeyboard.suppressButtonUntilChanged(this)
        AccessKeyboardService.instance?.hideFloatingButton()
        KbAnywhere.show(this)
        val open = AccessKeyboardService.instance?.padOpen() == true
        qsTile?.apply { state = if (open) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; updateTile() }
        collapsePanel()
    }
}
