package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.bookmarks.BookmarkNet
import java.io.File
import java.net.URL
import java.security.MessageDigest

/**
 * The small icons of the vault's sites and apps. An app's comes from the phone; a site's is asked once from the site itself (no icon service in between, so nobody is
 * told which sites the vault holds) and kept as a 48-pixel picture in Pulse's private files, under a name that does not say the site.
 */
internal object VaultIcons {
    private const val PX = 48
    private const val AGAIN = 14L * 24 * 3600 * 1000
    private val memo = android.util.LruCache<String, Bitmap>(200)
    private val busy = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pool by lazy { java.util.concurrent.ThreadPoolExecutor(3, 3, 20, java.util.concurrent.TimeUnit.SECONDS, java.util.concurrent.LinkedBlockingQueue()).apply { allowCoreThreadTimeOut(true) } }

    private fun file(c: Context, host: String): File =
        File(File(c.noBackupFilesDir, "vault_icons"), MessageDigest.getInstance("SHA-256").digest(host.toByteArray()).take(12).joinToString("") { "%02x".format(it) })

    private fun host(v: VItem) = v.uris.firstNotNullOfOrNull { VaultStore.hostOf(it)?.takeIf { h -> VaultLink.site(h) != null } }

    /** What is on the phone already: the kept icon of the site, else the icon of the app. Not for the main thread. */
    fun kept(c: Context, v: VItem): Bitmap? {
        host(v)?.let { h ->
            memo.get(h)?.let { return it }
            file(c, h).takeIf { it.length() > 0 }?.let { f -> BitmapFactory.decodeFile(f.path)?.let { memo.put(h, it); return it } }
        }
        for (u in v.uris) {
            val p = VaultStore.packageOf(u) ?: continue
            memo.get(p)?.let { return it }
            val d = runCatching { c.packageManager.getApplicationIcon(p) }.getOrNull() ?: continue
            return Bitmap.createBitmap(PX, PX, Bitmap.Config.ARGB_8888).also { b -> d.setBounds(0, 0, PX, PX); d.draw(Canvas(b)); memo.put(p, b) }
        }
        return null
    }

    /** Fetches the site's icon when it is not kept yet; [done] is called (on a worker thread) when a new one came. A site without one is asked again after two weeks. */
    fun fetch(c: Context, v: VItem, done: () -> Unit = {}) {
        val h = host(v) ?: return
        val app = c.applicationContext; val f = file(app, h)
        if (f.length() > 0 || (f.exists() && System.currentTimeMillis() - f.lastModified() < AGAIN) || !busy.add(h)) return
        pool.execute {
            try {
                val b = get(h) ?: VaultLink.site(h)?.takeIf { it != h }?.let { get(it) }
                f.parentFile?.mkdirs()
                if (b == null) { if (online(app)) { f.delete(); f.createNewFile() } }
                else { val t = File(f.path + ".t"); t.outputStream().use { o -> b.compress(Bitmap.CompressFormat.PNG, 100, o) }; if (t.renameTo(f)) { memo.put(h, b); done() } }
            } catch (_: Exception) { } finally { busy.remove(h) }
        }
    }

    /** Whether the icon of [v]'s site is being fetched right now. */
    fun coming(v: VItem): Boolean = host(v)?.let { it in busy } == true

    /** The first letter of the entry on a tile of its own colour: for a site that has no icon. */
    fun letter(v: VItem): Bitmap {
        val name = (host(v)?.removePrefix("www.") ?: v.name).ifBlank { v.user }.ifBlank { "?" }
        val b = Bitmap.createBitmap(PX, PX, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.HSVToColor(floatArrayOf((name.hashCode() and 0xffff) % 360f, .55f, .62f))
        c.drawRoundRect(0f, 0f, PX.toFloat(), PX.toFloat(), PX * .24f, PX * .24f, p)
        p.color = android.graphics.Color.WHITE; p.textSize = PX * .56f; p.textAlign = android.graphics.Paint.Align.CENTER; p.typeface = android.graphics.Typeface.DEFAULT_BOLD
        c.drawText(name.take(1).uppercase(), PX / 2f, PX / 2f - (p.ascent() + p.descent()) / 2f, p)
        return b
    }

    private fun online(c: Context) = runCatching { @Suppress("DEPRECATION") c.getSystemService(android.net.ConnectivityManager::class.java).activeNetworkInfo?.isConnected == true }.getOrDefault(false)

    private fun get(host: String): Bitmap? {
        picture("https://$host/apple-touch-icon.png")?.let { return it }
        // the icons the page itself names, the one nearest above our size first
        BookmarkNet.text("https://$host/", 200 * 1024)?.let { (page, html) ->
            Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html).map { it.value }.filter { attr(it, "rel")?.contains("icon", true) == true && attr(it, "rel")?.contains("mask", true) != true }
                .mapNotNull { l -> attr(l, "href")?.replace("&amp;", "&")?.takeIf { !it.startsWith("data:") && !it.substringBefore('?').endsWith(".svg", true) }?.let { h ->
                    runCatching { URL(URL(page), h).toString() }.getOrNull()?.takeIf { it.startsWith("https://") }?.let { it to (attr(l, "sizes")?.substringBefore('x')?.toIntOrNull() ?: 32) } } }
                .sortedBy { (_, s) -> if (s >= PX) s else 10_000 - s }.take(2).forEach { (u, _) -> picture(u)?.let { return it } }
        }
        return picture("https://$host/favicon.ico")
    }

    private fun attr(tag: String, n: String) = Regex("""\b$n\s*=\s*("([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE).find(tag)?.let { m -> m.groupValues.drop(2).firstOrNull { it.isNotEmpty() } }

    private fun picture(u: String): Bitmap? {
        val b = BookmarkNet.bytes(u, 512 * 1024, "image/*")?.second ?: return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        if (o.outWidth < 12 || o.outHeight < 12) return null
        o.inJustDecodeBounds = false; o.inSampleSize = 1; while (minOf(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= PX) o.inSampleSize *= 2
        val p = BitmapFactory.decodeByteArray(b, 0, b.size, o) ?: return null
        return if (p.width == PX && p.height == PX) p else Bitmap.createScaledBitmap(p, PX, PX, true)
    }
}

/** The icon of a vault entry: its site's or app's, else [other]. */
@Composable
internal fun VaultIcon(v: VItem, modifier: Modifier = Modifier, other: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val pic by produceState<Bitmap?>(null, v.id, v.uris) {
        val ch = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
        suspend fun read() { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { VaultIcons.kept(ctx, v) }.getOrNull() } }
        read()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { VaultIcons.fetch(ctx, v) { ch.trySend(Unit) } }
        for (x in ch) read()
    }
    pic?.let { Image(it.asImageBitmap(), null, modifier.size(22.dp).clip(RoundedCornerShape(4.dp))) } ?: other()
}
