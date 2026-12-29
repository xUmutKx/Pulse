package com.umutk.pulse.extras.gamehub

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceResponse
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * What the walk-in library behind the Games Room's door (extras/src/arcade/salon/library.js) asks of Pulse: the list of the web games and the built-in ones, their covers,
 * and to open one of them. The list and the covers come under the room's own address (/_lib/list.json, /_lib/cover?p=<package>), a game is opened by going to
 * lib.hgame.pulse.local/open?p=<package>, and /all there leads to Game Hub's own list.
 */
internal object GameLibrary {
    private const val ROOM = "arcsalon"
    const val HOST = "lib"

    fun serve(c: Context, url: Uri): WebResourceResponse? = runCatching {
        when (url.path) {
            "/_lib/list.json" -> WebResourceResponse("application/json", "utf-8", ByteArrayInputStream(list(c).toString().toByteArray()))
            "/_lib/cover" -> cover(c, url.getQueryParameter("p").orEmpty())
            else -> null
        }
    }.getOrNull()

    private fun list(c: Context): JSONObject {
        val games = JSONArray(); val minis = JSONArray()
        HtmlGames.list(c).filter { it.id != ROOM }.forEach { games.put(JSONObject().put("id", it.id.removePrefix("arc")).put("n", it.name).put("d", it.desc.take(160)).put("p", HtmlGames.PREFIX + it.id)) }
        if (MegaGames.enabled(c)) MegaGames.removed(c).let { gone -> MegaGames.LIST.filter { it.id !in gone } }.forEach { m ->
            val o = JSONObject().put("id", m.id).put("n", m.name).put("p", MegaGames.PREFIX + m.id)
            if (m.big) games.put(o) else minis.put(o.put("k", kind(MegaGames.PREFIX + m.id)))
        }
        return JSONObject().put("games", games).put("minis", minis)
    }

    private fun kind(pkg: String) = when (WebRacks.of(pkg)) {
        WebRacks.PUZZLE, WebRacks.WORDS, WebRacks.TABLE -> "PUZZLE"; WebRacks.ACTION, WebRacks.ADVENTURE -> "ACTION"; WebRacks.STRATEGY -> "STRATEGY"
        WebRacks.SPORT -> "SPORTS"; WebRacks.CALM -> "STRESS"; WebRacks.ARCADE -> "ARCADE"; else -> "" }

    private fun cover(c: Context, pkg: String): WebResourceResponse? {
        if (HtmlGames.isHtml(pkg)) {
            val id = HtmlGames.idOf(pkg); if (id.isEmpty() || !id.all { it.isLetterOrDigit() }) return null
            return HtmlGames.coverFile(c, id).takeIf { it.isFile }?.let { WebResourceResponse("image/jpeg", null, it.inputStream()) }
        }
        if (!MegaGames.isMega(pkg)) return null
        val id = pkg.removePrefix(MegaGames.PREFIX); if (!id.all { it.isLetterOrDigit() || it == '_' }) return null
        runCatching { c.assets.open("megacovers/$id.webp") }.getOrNull()?.let { return WebResourceResponse("image/webp", null, it) }
        val b = MegaGames.cover(c, id) ?: return null
        val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 86, o)
        return WebResourceResponse("image/jpeg", null, ByteArrayInputStream(o.toByteArray()))
    }

    /** One of our web games takes the room's place and comes back to its shelf; the others open over it. */
    fun go(a: Activity, url: Uri) {
        if (url.path == "/all") {
            runCatching { a.startActivity(Intent(a, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "gamehub").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            a.finish(); return
        }
        val pkg = url.getQueryParameter("p").orEmpty()
        if (MegaGames.isMega(pkg)) { MegaGames.open(a, pkg); return }
        if (!HtmlGames.isHtml(pkg) || HtmlGames.get(a, pkg) == null) return
        val id = HtmlGames.idOf(pkg)
        if (!ArcadePack.owns(id)) { HtmlGames.open(a, pkg); return }
        a.startActivity(Intent(a, HtmlGameActivity::class.java).putExtra("id", id).putExtra("say", url.getQueryParameter("q")?.takeIf { q -> Regex("deck=[0-4]").matches(q) }.orEmpty()).putExtra("room", true).putExtra("lib", url.getQueryParameter("r") != "desk"))
        a.finish(); runCatching { @Suppress("DEPRECATION") a.overridePendingTransition(0, 0) }
    }
}
