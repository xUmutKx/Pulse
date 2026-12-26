package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.umutk.pulse.features.KaliRoot
import com.umutk.pulse.features.LinuxX
import com.umutk.pulse.features.PtyTerm
import com.umutk.pulse.tr

/** A menu of Kali's menu: [depth] 0 for the numbered ones, 1 for the ones inside them. */
internal class KaliShelf(val depth: Int, val id: String, val num: String, val en: String, val trName: String, val top: String) { val label get() = (if (num.isEmpty()) "" else "$num - ") + tr(en, trName) }

/** An entry of Kali's menu. [kind]: t runs in a terminal, g has windows, w is a web page. */
internal class KaliEntry(val name: String, val note: String, val pkg: String, val kind: Char, val icon: Int, val shelves: List<String>, val cmd: String)

/**
 * Kali's whole menu, taken from its kali-menu package (GPL-3): the 17 numbered groups with the menus inside them, and every tool with the picture, the
 * package and the command Kali gives it (assets/kali/tools.txt and tools.webp).
 */
internal object KaliBook {
    @Volatile private var read = false
    private var shelfList: List<KaliShelf> = emptyList(); private var entryList: List<KaliEntry> = emptyList(); private var byShelf: Map<String, List<KaliEntry>> = emptyMap()
    private var sheet: Bitmap? = null; private val cut = HashMap<Int, ImageBitmap>()

    @Synchronized private fun load(c: Context) {
        if (read) return
        val s = ArrayList<KaliShelf>(); val e = ArrayList<KaliEntry>(); var top = ""
        runCatching { com.umutk.pulse.extras.store.PackAssets.open(c, com.umutk.pulse.extras.store.PackAssets.LINUX, "kali/tools.txt").bufferedReader().useLines { all -> all.forEach { l -> val f = l.split('\t')
            if (f[0] == "#" && f.size >= 6) { val d = f[1].toInt(); if (d == 0) top = f[2]; s += KaliShelf(d, f[2], f[3], f[4], f[5], top) }
            else if (f.size >= 7) e += KaliEntry(f[0], f[1], f[2], f[3].first(), f[4].toIntOrNull() ?: -1, f[5].split(','), f.drop(6).joinToString("\t")) } } }
        shelfList = s; entryList = e; byShelf = s.map { it.id }.distinct().associateWith { id -> e.filter { id in it.shelves } }; read = e.isNotEmpty()
    }
    fun shelves(c: Context): List<KaliShelf> { load(c); return shelfList }
    fun tops(c: Context) = shelves(c).filter { it.depth == 0 }
    fun inside(c: Context, top: String) = shelves(c).filter { it.depth > 0 && it.top == top }
    fun of(c: Context, id: String): List<KaliEntry> { load(c); return byShelf[id].orEmpty() }
    fun find(c: Context, q: String): List<KaliEntry> { load(c); val w = q.trim(); return if (w.length < 2) emptyList() else entryList.filter { it.name.contains(w, true) }.ifEmpty { entryList.filter { it.note.contains(w, true) } }.take(40) }

    fun picture(c: Context, i: Int): ImageBitmap? { if (i < 0) return null
        return synchronized(cut) { cut.getOrPut(i) { val b = sheet ?: runCatching { com.umutk.pulse.extras.store.PackAssets.open(c, com.umutk.pulse.extras.store.PackAssets.LINUX, "kali/tools.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull()?.also { sheet = it } ?: return null
            val n = b.width / 48; if (i / n * 48 + 48 > b.height) return null; Bitmap.createBitmap(b, i % n * 48, i / n * 48, 48, 48).asImageBitmap() } } }

    /**
     * Opens [e] as Kali does. In a terminal of Kali itself; before Kali is set up, a tool Termux has too runs in the small Linux environment. One with
     * windows opens on the X screen once it is installed.
     */
    fun open(c: Context, e: KaliEntry) {
        if (e.kind == 'w') { openWebWindow(c, e.cmd); return }
        val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali"
        if (!KaliRoot.ready(c) && e.kind == 't') KALI_MENU.firstNotNullOfOrNull { g -> g.tools.firstOrNull { it.name.equals(e.name, true) } }?.let { openKaliTool(c, it); return }
        if (e.kind == 'g' && KaliRoot.ready(c) && KaliRoot.has(c, e.pkg)) {
            val run = KaliRoot.MARK + e.cmd
            if (LinuxX.running()) Thread { runCatching { LinuxX.launch(c.applicationContext, run) } }.start() else com.umutk.pulse.features.pendingLaunch = run
            openDesktopItem(c, "pulse:x:linux:x", look); return
        }
        kali(c, KaliRoot.script(e.name, e.pkg, e.cmd, e.kind == 'g'))
    }
    /** A terminal of Kali itself, running [script] when there is one. */
    fun kali(c: Context, script: String? = null) { PtyTerm.pendingKali = script ?: ""; openDesktopItem(c, "pulse:x:page:terminal", LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali") }
}

/** The picture of [e] in Kali's menu, or that of its group. */
@Composable
internal fun KaliEntryPicture(e: KaliEntry, group: String, size: Dp, d: Distro) {
    val c = LocalContext.current; val b = remember(e.icon) { KaliBook.picture(c, e.icon) }
    if (b != null) Image(b, null, Modifier.size(size), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) else WhiskerPicture("@menu/$group", size, d)
}
