package com.umutk.pulse

import android.app.PendingIntent
import android.os.Build
import com.umutk.pulse.features.SongHistory
import com.umutk.pulse.features.SongId

/**
 * Song search in the quick panel: a tap hands the listening to Shazam (else Google's song search) and the tile says "Searching…";
 * with neither on the phone Pulse's own page opens and listens. A long press opens the page with the found songs.
 */
@androidx.annotation.RequiresApi(24)
class SongTile : ToolkitTile() {
    override val start: String get() = "toolkit:song"
    override val trName: String get() = "Şarkı bul"
    override val picture: Int? get() = R.drawable.ic_notif_music
    override fun active(): Boolean = searching
    override fun subtitleFor(values: FloatArray?): String? =
        if (searching) tr("Searching…", "Aranıyor…")
        else SongHistory.all(this).firstOrNull()?.let { listOf(it.title, it.artist).filter { s -> s.isNotBlank() }.joinToString(" · ") }

    override fun act(): Boolean {
        val h = if (SongId.ownFirst(this)) null else SongId.fallback(this)
        if (h == null) { SongId.autoListen = true; openPulse(start); return false }
        searching = true; paint()
        main.postDelayed({ searching = false; paint() }, 6000)
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 7301, h.second, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            else @Suppress("DEPRECATION") startActivityAndCollapse(h.second)
        }.onFailure { searching = false; SongId.autoListen = true; openPulse(start) }
        return false
    }

    private companion object { @Volatile var searching = false }
}
