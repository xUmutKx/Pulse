// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import com.umutk.pulse.R

import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File

/*
 * Three widgets in the look of the Steam client, each also in Material:
 * - Steam sales: the wishlist games on sale first, then Steam's own specials, with the cut and the price;
 * - play time: the hours of the Steam games (the list from SteamDB) and of the games on the phone (from Android's usage data), most played first;
 * - my games: the phone's games, last played first, one tap starts the game; the count of the Steam library beside the title;
 * - wishlist: the wishlist as the Steam app shows it, with the price and the cut, one tap opens the page;
 * - recent: the library's "recent" shelf, the apps opened from the store last, one tap starts the app.
 */
class SalesWidget : PunkWidget("sales", false)
class SalesMaterialWidget : PunkWidget("sales", true)
class PlaytimeWidget : PunkWidget("playtime", false)
class PlaytimeMaterialWidget : PunkWidget("playtime", true)
class GamesWidget : PunkWidget("games", false)
class GamesMaterialWidget : PunkWidget("games", true)
class WishlistWidget : PunkWidget("wishlist", false)
class WishlistMaterialWidget : PunkWidget("wishlist", true)
class RecentWidget : PunkWidget("recent", false)
class RecentMaterialWidget : PunkWidget("recent", true)

object SteamWidgets {
    private fun p(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)
    private fun capDir(c: Context) = File(c.filesDir, "wcap").apply { mkdirs() }
    private fun capFile(c: Context, id: Long) = File(capDir(c), "$id.jpg")

    /** One sale row: the game, its cut, the price now and before, and whether it is on the wishlist. */
    class Sale(val id: Long, val name: String, val cut: Int, val now: String, val was: String, val wished: Boolean)

    /** Called after the sale alarm read the wishlist prices: adds Steam's specials and keeps the list and the pictures for the widget. */
    fun saveSales(c: Context, wished: List<Sale>, cc: String) {
        val specials = runCatching {
            val body = http.newCall(okhttp3.Request.Builder().url("https://store.steampowered.com/api/featuredcategories?cc=$cc&l=${if (I18n.isTr) "turkish" else "english"}").build())
                .execute().use { r -> if (r.isSuccessful) r.body?.string() else null } ?: return@runCatching emptyList()
            json.parseToJsonElement(body).jsonObject["specials"]?.jsonObject?.get("items")?.jsonArray.orEmpty().mapNotNull { e ->
                val o = e.jsonObject
                val id = o["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                val cur = o["currency"]?.jsonPrimitive?.contentOrNull ?: "USD"
                val fin = o["final_price"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val ori = o["original_price"]?.jsonPrimitive?.intOrNull ?: fin
                Sale(id, o["name"]?.jsonPrimitive?.contentOrNull ?: "Steam", o["discount_percent"]?.jsonPrimitive?.intOrNull ?: 0, moneyOf(cur, fin), moneyOf(cur, ori), false)
            }.filter { it.cut > 0 }
        }.getOrDefault(emptyList())
        val all = (wished.filter { it.cut > 0 }.sortedByDescending { it.cut } + specials).distinctBy { it.id }.take(8)
        if (all.isEmpty()) return
        p(c).edit().putString("w_sales", all.joinToString("\n") { listOf(it.id, it.name.replace('\t', ' ').replace('\n', ' '), it.cut, it.now, it.was, if (it.wished) 1 else 0).joinToString("\t") })
            .putLong("w_sales_at", System.currentTimeMillis()).apply()
        all.forEach { fetchCapsule(c, it.id) }
        steamGames(c).sortedByDescending { it.minutes }.take(4).forEach { fetchCapsule(c, it.appId) }
        PunkWidgets.refresh(c)
    }

    /** Keeps the wishlist for its widget (the store calls it when the list changes or the catalog is read) and fetches its pictures. */
    fun saveWish(c: Context, items: List<AppItem>) {
        val rows = items.take(8)
        p(c).edit().putString("w_wish", rows.joinToString("\n") { a ->
            listOf(a.pkg, a.name, a.icon.orEmpty(), a.price, a.origPrice, a.discount).joinToString("\t") { it.toString().replace('\t', ' ').replace('\n', ' ') }
        }).putInt("w_wish_n", items.size).apply()
        Thread {
            runCatching { PunkWidgets.refresh(c) }
            rows.forEach { a -> a.pkg.removePrefix("steam:").toLongOrNull()?.takeIf { a.pkg.startsWith("steam:") }?.let { fetchCapsule(c, it) } ?: a.icon?.let { fetchIcon(c, it) } }
            runCatching { PunkWidgets.refresh(c) }
        }.start()
    }

    private class Wish(val pkg: String, val name: String, val icon: String, val price: String, val was: String, val cut: Int)
    private fun wishes(c: Context): List<Wish> = (p(c).getString("w_wish", "") ?: "").lines().mapNotNull { l ->
        val f = l.split('\t').takeIf { it.size == 6 } ?: return@mapNotNull null
        Wish(f[0], f[1], f[2], f[3], f[4], f[5].toIntOrNull() ?: 0)
    }

    private fun iconFile(c: Context, url: String) = File(capDir(c), "i" + Integer.toHexString(url.hashCode()) + ".png")
    /** An app's icon from its list, kept a week (the widget cannot load pictures itself). */
    private fun fetchIcon(c: Context, url: String) = runCatching {
        if (!url.startsWith("https://")) return@runCatching
        val f = iconFile(c, url)
        if (f.isFile && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) return@runCatching
        http.newCall(okhttp3.Request.Builder().url(url).build()).execute().use { r ->
            if (r.isSuccessful) r.body?.bytes()?.takeIf { it.size in 100..400_000 }?.let { f.writeBytes(it) }
        }
    }
    private fun iconPic(c: Context, url: String): Bitmap? = runCatching { iconFile(c, url).takeIf { url.isNotBlank() && it.isFile }?.let { BitmapFactory.decodeFile(it.path) } }.getOrNull()

    /** A square icon set in the middle of the wide tile, so it is not cut to a strip. */
    private fun fit(b: Bitmap?): Bitmap? {
        if (b == null) return null
        val out = Bitmap.createBitmap(192, 72, Bitmap.Config.ARGB_8888)
        val side = 60
        android.graphics.Canvas(out).drawBitmap(b, null, android.graphics.Rect((192 - side) / 2, 6, (192 + side) / 2, 6 + side), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** The real package of a store entry (a GitHub entry names its repository). */
    private fun realPkg(c: Context, pkg: String): String =
        if (pkg.startsWith("gh:")) GitHubRepo.knownReal(pkg.removePrefix("gh:")) ?: p(c).getString("ghreal_$pkg", null) ?: pkg else pkg

    private fun sales(c: Context): List<Sale> = (p(c).getString("w_sales", "") ?: "").lines().mapNotNull { l ->
        val f = l.split('\t').takeIf { it.size == 6 } ?: return@mapNotNull null
        Sale(f[0].toLongOrNull() ?: return@mapNotNull null, f[1], f[2].toIntOrNull() ?: 0, f[3], f[4], f[5] == "1")
    }

    /** The small capsule picture of a Steam game (231×87), kept a week. */
    private fun fetchCapsule(c: Context, id: Long) = runCatching {
        val f = capFile(c, id)
        if (f.isFile && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) return@runCatching
        http.newCall(okhttp3.Request.Builder().url("https://cdn.cloudflare.steamstatic.com/steam/apps/$id/capsule_231x87.jpg").build()).execute().use { r ->
            if (r.isSuccessful) r.body?.bytes()?.takeIf { it.size in 1000..400_000 }?.let { f.writeBytes(it) }
        }
    }

    private fun capsule(c: Context, id: Long): Bitmap? = runCatching { capFile(c, id).takeIf { it.isFile }?.let { BitmapFactory.decodeFile(it.path) } }.getOrNull()

    private fun steamGames(c: Context): List<SteamLink.Game> = runCatching {
        File(c.filesDir, "steam_games.tsv").takeIf { it.isFile }?.readLines()?.mapNotNull { ln ->
            ln.split('\t', limit = 3).takeIf { it.size == 3 }?.let { SteamLink.Game(it[0].toLongOrNull() ?: return@mapNotNull null, it[2], it[1].toIntOrNull() ?: 0) }
        }.orEmpty()
    }.getOrDefault(emptyList())

    /** The phone's games (apps Android files as games), with how long each was played this past year and when last. Empty without usage access. */
    private class PhoneGame(val pkg: String, val name: String, val ms: Long, val last: Long)
    private fun phoneGames(c: Context): List<PhoneGame> {
        val pm = c.packageManager
        val games = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
            .filter { (it.category == ApplicationInfo.CATEGORY_GAME || it.flags and ApplicationInfo.FLAG_IS_GAME != 0) && pm.getLaunchIntentForPackage(it.packageName) != null }
        val use = runCatching {
            val um = c.getSystemService(UsageStatsManager::class.java)
            val now = System.currentTimeMillis()
            um.queryAndAggregateUsageStats(now - 365L * 86_400_000L, now)
        }.getOrNull().orEmpty()
        return games.map { a -> PhoneGame(a.packageName, pm.getApplicationLabel(a).toString(), use[a.packageName]?.totalTimeInForeground ?: 0L, use[a.packageName]?.lastTimeUsed ?: 0L) }
    }

    private fun appIcon(c: Context, pkg: String): Bitmap? = runCatching {
        c.packageManager.getApplicationIcon(pkg).let { d ->
            val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b); d.setBounds(0, 0, 64, 64); d.draw(cv); b
        }
    }.getOrNull()

    private fun hours(min: Long) = if (min < 60) t("$min dk", "$min min") else java.text.NumberFormat.getInstance().format(min / 60) + t(" sa", " h")

    private fun ago(ms: Long): String {
        if (ms <= 0) return ""
        val d = ((System.currentTimeMillis() - ms) / 86_400_000L).toInt()
        return when { d <= 0 -> t("bugün", "today"); d == 1 -> t("dün", "yesterday"); d < 7 -> t("$d gün önce", "$d days ago"); d < 60 -> t("${d / 7} hafta önce", "${d / 7} weeks ago"); else -> t("${d / 30} ay önce", "${d / 30} months ago") }
    }

    private fun openStore(c: Context, code: Int, data: String?): PendingIntent {
        val i = Intent(c, PunkActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (data != null) i.setAction(Intent.ACTION_VIEW).setData(Uri.parse(data))
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private val R_ROW = intArrayOf(R.id.punk_wl_r1, R.id.punk_wl_r2, R.id.punk_wl_r3, R.id.punk_wl_r4)
    private val R_IMG = intArrayOf(R.id.punk_wl_i1, R.id.punk_wl_i2, R.id.punk_wl_i3, R.id.punk_wl_i4)
    private val R_NAME = intArrayOf(R.id.punk_wl_n1, R.id.punk_wl_n2, R.id.punk_wl_n3, R.id.punk_wl_n4)
    private val R_SUB = intArrayOf(R.id.punk_wl_d1, R.id.punk_wl_d2, R.id.punk_wl_d3, R.id.punk_wl_d4)
    private val R_BADGE = intArrayOf(R.id.punk_wl_b1, R.id.punk_wl_b2, R.id.punk_wl_b3, R.id.punk_wl_b4)

    private class Row(val img: Bitmap?, val name: String, val sub: String, val badge: String, val badgeBg: Int, val wide: Boolean, val click: PendingIntent)

    fun views(c: Context, kind: String, material: Boolean): RemoteViews {
        val v = RemoteViews(c.packageName, R.layout.punk_widget_list)
        val text = if (material) c.getColor(R.color.punk_wm_text) else Color.WHITE
        val sub = if (material) c.getColor(R.color.punk_wm_sub) else 0xFF8F98A0.toInt()
        val accent = if (material) c.getColor(R.color.punk_wm_accent) else 0xFF66C0F4.toInt()
        val green = if (material) accent else 0xFF4C6B22.toInt()
        v.setInt(R.id.punk_wl_root, "setBackgroundResource", if (material) R.drawable.punk_widget_bg_material else R.drawable.punk_widget_bg_steam)
        v.setInt(R.id.punk_wl_head, "setBackgroundResource", if (material) R.drawable.punk_widget_head_material else R.drawable.punk_widget_head_steam)
        v.setTextColor(R.id.punk_wl_title, accent); v.setTextColor(R.id.punk_wl_right, sub); v.setTextColor(R.id.punk_wl_count, text); v.setTextColor(R.id.punk_wl_count_sub, sub)
        v.setViewVisibility(R.id.punk_wl_big, View.GONE)
        v.setTextViewText(R.id.punk_wl_right, "")
        val rows: List<Row>
        var empty = ""
        when (kind) {
            "sales" -> {
                v.setTextViewText(R.id.punk_wl_title, t("STEAM İNDİRİMLERİ", "STEAM SALES"))
                val at = p(c).getLong("w_sales_at", 0L)
                if (at > 0) v.setTextViewText(R.id.punk_wl_right, java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(at)))
                rows = sales(c).take(4).mapIndexed { i, s ->
                    Row(capsule(c, s.id), s.name, if (s.wished) t("İstek listende · ", "On your wishlist · ") + s.now else "${s.was} → ${s.now}", "-${s.cut}%", green, true,
                        openStore(c, 300 + i, "punkstore://app/steam:${s.id}"))
                }
                empty = t("İndirimler Punk Store'un bir sonraki kontrolünde gelir", "Sales come with Punk Store's next check")
            }
            "playtime" -> {
                v.setTextViewText(R.id.punk_wl_title, t("OYNAMA SÜRESİ", "PLAY TIME"))
                val steam = steamGames(c).map { Triple(it as Any, it.name, it.minutes.toLong()) }
                val phone = phoneGames(c).filter { it.ms > 0 }.map { Triple(it as Any, it.name, it.ms / 60_000L) }
                val all = (steam + phone).filter { it.third > 0 }.sortedByDescending { it.third }
                if (all.isNotEmpty()) {
                    v.setViewVisibility(R.id.punk_wl_big, View.VISIBLE)
                    v.setTextViewText(R.id.punk_wl_count, hours(all.sumOf { it.third }))
                    v.setTextViewText(R.id.punk_wl_count_sub, t("toplam · ${all.size} oyun", "in all · ${all.size} games"))
                }
                rows = all.take(4).mapIndexed { i, (g, name, min) ->
                    if (g is SteamLink.Game) Row(capsule(c, g.appId), name, "Steam", hours(min), Color.TRANSPARENT, true, openStore(c, 400 + i, "punkstore://app/steam:${g.appId}"))
                    else { val pg = g as PhoneGame
                        Row(fit(appIcon(c, pg.pkg)), name, t("Telefon", "Phone"), hours(min), Color.TRANSPARENT, false, launch(c, 400 + i, pg.pkg)) }
                }
                empty = t("Steam hesabını bağla ya da kullanım erişimi ver", "Link Steam or allow usage access")
            }
            "wishlist" -> {
                v.setTextViewText(R.id.punk_wl_title, t("İSTEK LİSTESİ", "WISHLIST"))
                val n = p(c).getInt("w_wish_n", 0)
                if (n > 0) v.setTextViewText(R.id.punk_wl_right, t("$n öğe", "$n items"))
                rows = wishes(c).take(4).mapIndexed { i, w ->
                    val steamId = w.pkg.removePrefix("steam:").toLongOrNull()?.takeIf { w.pkg.startsWith("steam:") }
                    val img = steamId?.let { capsule(c, it) } ?: fit(iconPic(c, w.icon) ?: appIcon(c, realPkg(c, w.pkg)))
                    val price = when { w.cut > 0 && w.was.isNotBlank() -> "${w.was} → ${w.price}"; w.price.isNotBlank() -> w.price; steamId != null -> "Steam"; else -> t("Ücretsiz", "Free") }
                    Row(img, w.name, price, if (w.cut > 0) "-${w.cut}%" else "", if (w.cut > 0) green else Color.TRANSPARENT, steamId != null,
                        openStore(c, 600 + i, "punkstore://app/${w.pkg}".takeIf { w.pkg.matches(Regex("[A-Za-z0-9_.:]+")) }))
                }
                empty = t("İstek listen boş", "Your wishlist is empty")
            }
            "recent" -> {
                v.setTextViewText(R.id.punk_wl_title, t("SON OYNANANLAR", "RECENT"))
                val pm = c.packageManager
                val seen = HashSet<String>()
                val recent = (p(c).getString("lastPlayed", "") ?: "").split(',').filter { it.contains(':') }
                    .map { it.substringBeforeLast(':') to (it.substringAfterLast(':').toLongOrNull() ?: 0L) }.sortedByDescending { it.second }
                    .mapNotNull { (pkg, at) -> realPkg(c, pkg).takeIf { r -> seen.add(r) && pm.getLaunchIntentForPackage(r) != null }?.let { it to at } }
                rows = recent.take(4).mapIndexed { i, (pkg, at) ->
                    val game = runCatching { pm.getApplicationInfo(pkg, 0).let { it.category == ApplicationInfo.CATEGORY_GAME || it.flags and ApplicationInfo.FLAG_IS_GAME != 0 } }.getOrDefault(false)
                    Row(fit(appIcon(c, pkg)), runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg), ago(at),
                        if (game) t("OYNA", "PLAY") else t("AÇ", "OPEN"), if (material) accent else 0xFF1A9FFF.toInt(), false, launch(c, 700 + i, pkg))
                }
                empty = t("Punk Store'dan açtığın uygulamalar burada", "Apps you open from Punk Store show here")
            }
            else -> {
                v.setTextViewText(R.id.punk_wl_title, t("OYUNLARIM", "MY GAMES"))
                val n = steamGames(c).size
                if (n > 0) v.setTextViewText(R.id.punk_wl_right, "+ $n Steam")
                rows = phoneGames(c).sortedWith(compareByDescending<PhoneGame> { it.last }.thenBy { it.name.lowercase() }).take(4).mapIndexed { i, g ->
                    Row(fit(appIcon(c, g.pkg)), g.name, ago(g.last).ifBlank { t("telefonda", "on the phone") }, t("OYNA", "PLAY"), if (material) accent else 0xFF1A9FFF.toInt(), false, launch(c, 500 + i, g.pkg))
                }
                empty = t("Telefonda oyun bulunamadı", "No games on the phone")
            }
        }
        R_ROW.indices.forEach { i ->
            val r = rows.getOrNull(i)
            v.setViewVisibility(R_ROW[i], if (r != null || i == 0) View.VISIBLE else View.GONE)
            v.setTextColor(R_NAME[i], text); v.setTextColor(R_SUB[i], sub); v.setTextColor(R_BADGE[i], if (r?.badgeBg == Color.TRANSPARENT) accent else Color.WHITE)
            if (r == null) {
                v.setViewVisibility(R_IMG[i], View.GONE); v.setTextViewText(R_NAME[i], if (i == 0) empty else ""); v.setTextViewText(R_SUB[i], ""); v.setTextViewText(R_BADGE[i], "")
                v.setInt(R_BADGE[i], "setBackgroundColor", Color.TRANSPARENT)
                return@forEach
            }
            v.setViewVisibility(R_IMG[i], View.VISIBLE)
            if (r.img != null) v.setImageViewBitmap(R_IMG[i], r.img) else v.setImageViewResource(R_IMG[i], R.drawable.launch_punk)
            v.setInt(R_IMG[i], "setBackgroundResource", if (material) R.drawable.punk_widget_tile_material else R.drawable.punk_widget_tile_steam)
            v.setTextViewText(R_NAME[i], r.name); v.setTextViewText(R_SUB[i], r.sub); v.setTextViewText(R_BADGE[i], r.badge)
            v.setInt(R_BADGE[i], "setBackgroundColor", r.badgeBg)
            v.setOnClickPendingIntent(R_ROW[i], r.click)
        }
        v.setOnClickPendingIntent(R.id.punk_wl_head, openStore(c, 299, null))
        return v
    }

    private fun launch(c: Context, code: Int, pkg: String): PendingIntent =
        c.packageManager.getLaunchIntentForPackage(pkg)?.let { PendingIntent.getActivity(c, code, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
            ?: openStore(c, code, null)

    val kinds = listOf(SalesWidget::class.java to ("sales" to false), SalesMaterialWidget::class.java to ("sales" to true),
        PlaytimeWidget::class.java to ("playtime" to false), PlaytimeMaterialWidget::class.java to ("playtime" to true),
        GamesWidget::class.java to ("games" to false), GamesMaterialWidget::class.java to ("games" to true),
        WishlistWidget::class.java to ("wishlist" to false), WishlistMaterialWidget::class.java to ("wishlist" to true),
        RecentWidget::class.java to ("recent" to false), RecentMaterialWidget::class.java to ("recent" to true))
    val kindNames = setOf("sales", "playtime", "games", "wishlist", "recent")
}
