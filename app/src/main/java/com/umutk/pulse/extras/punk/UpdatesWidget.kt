// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import com.umutk.pulse.R

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.text.DateFormat
import java.util.Date

/**
 * The home-screen widgets of the store, in two looks each: Steam (dark blue, the colours of the store) and Material (the phone's own Material You colours).
 * Three kinds: updates waiting, a counter of the downloads of my apps, and the list of my GitHub apps that have an APK release.
 * The numbers come from what the store saved the last time it looked (see [PunkWidgets.save]).
 */
abstract class PunkWidget(private val kind: String, private val material: Boolean) : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { ids.forEach { m.updateAppWidget(it, PunkWidgets.views(c, kind, material)) } }
}

class UpdatesWidget : PunkWidget("updates", false)
class UpdatesMaterialWidget : PunkWidget("updates", true)
class DownloadsWidget : PunkWidget("downloads", false)
class DownloadsMaterialWidget : PunkWidget("downloads", true)
class ReposWidget : PunkWidget("repos", false)
class ReposMaterialWidget : PunkWidget("repos", true)

object PunkWidgets {
    private fun p(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)

    /** Keeps what the widgets show: how many downloads my GitHub apps have, and their names with the version of the latest release. */
    fun save(c: Context, mine: List<AppItem>) {
        val dl = mine.sumOf { a -> a.installs.filter { it.isDigit() }.toLongOrNull() ?: 0L }
        val pm = c.packageManager
        // "ok" installed and current, "update" installed and older, "not" a known app that is not installed, "" a repo whose package name is not known
        fun state(a: AppItem): String {
            val real = GitHubRepo.knownReal(a.pkg.removePrefix("gh:")) ?: p(c).getString("ghreal_${a.pkg}", null) ?: return ""
            val cur = runCatching { pm.getPackageInfo(real, 0).versionName }.getOrNull() ?: return "not"
            return if (Updater.isNewer(a.versionName, cur.orEmpty())) "update" else "ok"
        }
        fun real(a: AppItem) = GitHubRepo.knownReal(a.pkg.removePrefix("gh:")) ?: p(c).getString("ghreal_${a.pkg}", null) ?: ""
        p(c).edit().putLong("gh_downloads", dl).putInt("gh_apps", mine.size)
            .putString("gh_list", mine.sortedByDescending { it.updated }.joinToString("\n") { it.name + "\t" + it.versionName + "\t" + state(it) + "\t" + real(it) }).apply()
        refresh(c)
        // the picture of the apps (the owner's avatar, as the store itself shows them) is fetched once, then the widgets are drawn again with it
        Thread { if (ensureIcon(c)) refresh(c) }.start()
    }

    private fun iconFile(c: Context) = java.io.File(c.filesDir, "widget_icon.png")
    private fun ensureIcon(c: Context): Boolean = runCatching {
        val f = iconFile(c)
        if (f.isFile && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) return false
        http.newCall(okhttp3.Request.Builder().url("https://github.com/${GitHubRepo.OWNER}.png?size=96").build()).execute().use { r ->
            if (!r.isSuccessful) return false
            f.writeBytes(r.body!!.bytes()); true
        }
    }.getOrDefault(false)

    private fun icon(c: Context): android.graphics.Bitmap? = runCatching { iconFile(c).takeIf { it.isFile }?.let { android.graphics.BitmapFactory.decodeFile(it.path) } }.getOrNull()

    /** The icon an installed app shows on the phone, small enough for a widget. */
    private fun appIcon(c: Context, pkg: String): android.graphics.Bitmap? = runCatching {
        c.packageManager.getApplicationIcon(pkg).let { d ->
            val b = android.graphics.Bitmap.createBitmap(72, 72, android.graphics.Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b); d.setBounds(0, 0, 72, 72); d.draw(cv); b
        }
    }.getOrNull()

    private fun open(c: Context) = PendingIntent.getActivity(c, 0, Intent(c, PunkActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun views(c: Context, kind: String, material: Boolean): RemoteViews {
        if (kind == "sales" || kind == "playtime" || kind == "games") return SteamWidgets.views(c, kind, material)
        val sp = p(c)
        val bg = if (material) R.drawable.punk_widget_bg_material else R.drawable.punk_widget_bg_steam
        val text = if (material) c.getColor(R.color.punk_wm_text) else Color.WHITE
        val sub = if (material) c.getColor(R.color.punk_wm_sub) else 0xFF8F98A0.toInt()
        val accent = if (material) c.getColor(R.color.punk_wm_accent) else 0xFF66C0F4.toInt()
        if (kind == "repos") {
            val v = RemoteViews(c.packageName, R.layout.punk_widget_repos)
            v.setInt(R.id.punk_wr_root, "setBackgroundResource", bg)
            v.setInt(R.id.punk_wr_head, "setBackgroundResource", if (material) R.drawable.punk_widget_head_material else R.drawable.punk_widget_head_steam)
            v.setTextColor(R.id.punk_wr_title, accent)
            v.setTextViewText(R.id.punk_wr_title, t("UYGULAMALARIM", "MY APPS"))
            val rows = (sp.getString("gh_list", "") ?: "").lines().filter { it.isNotBlank() }
            val pic = icon(c)
            val ok = if (material) accent else 0xFF5BA32B.toInt()
            val names = intArrayOf(R.id.punk_wr_n1, R.id.punk_wr_n2, R.id.punk_wr_n3, R.id.punk_wr_n4, R.id.punk_wr_n5)
            val icons = intArrayOf(R.id.punk_wr_i1, R.id.punk_wr_i2, R.id.punk_wr_i3, R.id.punk_wr_i4, R.id.punk_wr_i5)
            val states = intArrayOf(R.id.punk_wr_s1, R.id.punk_wr_s2, R.id.punk_wr_s3, R.id.punk_wr_s4, R.id.punk_wr_s5)
            names.indices.forEach { i ->
                val r = rows.getOrNull(i)?.split('\t')
                v.setTextColor(names[i], text)
                v.setTextViewText(names[i], if (r == null) (if (i == 0) t("Henüz bir şey yok", "Nothing yet") else "") else r[0] + "  " + r.getOrElse(1) { "" })
                // the app's own icon when it is on the phone, else the picture of its maker
                val own = r?.getOrNull(3)?.takeIf { it.isNotBlank() }?.let { appIcon(c, it) }
                val img = own ?: pic
                v.setViewVisibility(icons[i], if (r != null && img != null) android.view.View.VISIBLE else android.view.View.GONE)
                if (r != null && img != null) { v.setImageViewBitmap(icons[i], img); v.setInt(icons[i], "setBackgroundResource", if (material) R.drawable.punk_widget_tile_material else R.drawable.punk_widget_tile_steam) }
                val st = r?.getOrNull(2).orEmpty()
                v.setTextViewText(states[i], when (st) { "ok" -> "✓ " + t("kurulu", "installed"); "update" -> t("güncelle", "update"); "not" -> t("kurulu değil", "not installed"); else -> "" })
                v.setTextColor(states[i], when (st) { "ok" -> ok; "update" -> 0xFFE8A33D.toInt(); else -> sub })
            }
            v.setOnClickPendingIntent(R.id.punk_wr_root, open(c))
            return v
        }
        val v = RemoteViews(c.packageName, R.layout.punk_widget_updates)
        v.setInt(R.id.punk_wu_root, "setBackgroundResource", bg)
        v.setInt(R.id.punk_wu_head, "setBackgroundResource", if (material) R.drawable.punk_widget_head_material else R.drawable.punk_widget_head_steam)
        v.setTextColor(R.id.punk_wu_title, accent); v.setTextColor(R.id.punk_wu_count, text); v.setTextColor(R.id.punk_wu_sub, sub); v.setTextColor(R.id.punk_wu_time, sub)
        v.setInt(R.id.punk_wu_all, "setBackgroundResource", if (material) R.drawable.punk_widget_btn_material else R.drawable.punk_widget_btn_steam)
        v.setTextColor(R.id.punk_wu_all, if (material) c.getColor(R.color.punk_wm_surface) else Color.WHITE)
        val slots = intArrayOf(R.id.punk_wu_a1, R.id.punk_wu_a2, R.id.punk_wu_a3, R.id.punk_wu_a4, R.id.punk_wu_a5)
        // the icons of the apps that wait for an update (as the Steam client shows the games in its queue)
        val pkgs = if (kind == "downloads") emptyList() else (sp.getString("updates_pkgs", "") ?: "").split(',').filter { it.isNotBlank() }
        val pics = pkgs.mapNotNull { appIcon(c, it) }.take(slots.size)
        slots.forEachIndexed { i, id ->
            val b = pics.getOrNull(i)
            v.setViewVisibility(id, if (b != null) android.view.View.VISIBLE else android.view.View.GONE)
            if (b != null) { v.setImageViewBitmap(id, b); v.setInt(id, "setBackgroundResource", if (material) R.drawable.punk_widget_tile_material else R.drawable.punk_widget_tile_steam) }
        }
        v.setViewVisibility(R.id.punk_wu_apps, if (pics.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)
        v.setViewVisibility(R.id.punk_wu_all, android.view.View.GONE)
        v.setTextViewText(R.id.punk_wu_time, "")
        if (kind == "downloads") {
            v.setTextViewText(R.id.punk_wu_title, t("İNDİRMELER", "DOWNLOADS"))
            v.setTextViewText(R.id.punk_wu_count, java.text.NumberFormat.getInstance().format(sp.getLong("gh_downloads", 0L)))
            v.setTextViewText(R.id.punk_wu_sub, t("${sp.getInt("gh_apps", 0)} uygulamam", "across ${sp.getInt("gh_apps", 0)} apps"))
        } else {
            val n = sp.getInt("updates_n", 0)
            val last = sp.getLong("lastCheck", 0L)
            v.setTextViewText(R.id.punk_wu_title, "PUNK STORE")
            v.setTextViewText(R.id.punk_wu_count, n.toString())
            v.setTextViewText(R.id.punk_wu_sub, if (n == 0) t("her şey güncel", "all up to date") else if (n == 1) t("güncelleme bekliyor", "update waiting") else t("güncelleme bekliyor", "updates waiting"))
            if (last > 0) v.setTextViewText(R.id.punk_wu_time, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(last)))
            // "Update all": opens the store, which queues every waiting update
            if (n > 0) {
                v.setViewVisibility(R.id.punk_wu_all, android.view.View.VISIBLE)
                v.setTextViewText(R.id.punk_wu_all, if (material) t("Tümünü güncelle", "Update all") else t("TÜMÜNÜ GÜNCELLE", "UPDATE ALL"))
                v.setOnClickPendingIntent(R.id.punk_wu_all, PendingIntent.getActivity(c, 7, Intent(c, PunkActivity::class.java).setAction(PunkActivity.UPDATE_ALL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            }
        }
        v.setOnClickPendingIntent(R.id.punk_wu_root, open(c))
        return v
    }

    /** Draws every placed widget of every kind again (call after the numbers change). */
    fun refresh(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        listOf(UpdatesWidget::class.java to ("updates" to false), UpdatesMaterialWidget::class.java to ("updates" to true),
            DownloadsWidget::class.java to ("downloads" to false), DownloadsMaterialWidget::class.java to ("downloads" to true),
            ReposWidget::class.java to ("repos" to false), ReposMaterialWidget::class.java to ("repos" to true)).plus(SteamWidgets.kinds).forEach { (cls, k) ->
            m.getAppWidgetIds(ComponentName(c, cls)).forEach { m.updateAppWidget(it, views(c, k.first, k.second)) }
        }
    }
}
