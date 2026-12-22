package com.umutk.pulse.extras.aone

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File

/** A'nın uygulama başına ikon değişiklikleri. Dosyalar filesDir/aone_icons, liste "aone_hooks" tercihlerinde (LSPosed okur). */
object IconStore {
    const val KEY = "icon_over"
    val EFFECTS = listOf("none" to "Yok", "pulse" to "Nabız", "bounce" to "Zıplama", "shake" to "Titreme", "spin" to "Dönme", "float" to "Süzülme")

    data class Over(val pkg: String, val effect: String, val ext: String)

    private fun dir(ctx: Context) = File(ctx.filesDir, "aone_icons").apply { mkdirs() }

    fun list(ctx: Context): Map<String, Over> =
        (ctx.hookPrefs().getString(KEY, "") ?: "").split(',').mapNotNull {
            val p = it.split('|'); if (p.size == 3) Over(p[0], p[1], p[2]) else null
        }.associateBy { it.pkg }

    private fun write(ctx: Context, m: Map<String, Over>) {
        ctx.hookPrefs().edit().putString(KEY, m.values.joinToString(",") { "${it.pkg}|${it.effect}|${it.ext}" })
            .putLong("icon_stamp", System.currentTimeMillis()).apply()
    }

    fun save(ctx: Context, pkg: String, bytes: ByteArray, ext: String, effect: String) {
        dir(ctx).listFiles { f -> f.nameWithoutExtension == pkg }?.forEach { it.delete() }
        File(dir(ctx), "$pkg.$ext").writeBytes(bytes)
        write(ctx, list(ctx) + (pkg to Over(pkg, effect, ext)))
    }

    fun saveBitmap(ctx: Context, pkg: String, bmp: Bitmap, effect: String) {
        val o = java.io.ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o)
        save(ctx, pkg, o.toByteArray(), "png", effect)
    }

    fun setEffect(ctx: Context, pkg: String, effect: String) {
        val m = list(ctx); val o = m[pkg] ?: return
        write(ctx, m + (pkg to o.copy(effect = effect)))
    }

    fun clear(ctx: Context, pkg: String) {
        dir(ctx).listFiles { f -> f.nameWithoutExtension == pkg }?.forEach { it.delete() }
        write(ctx, list(ctx) - pkg)
    }

    fun clearAll(ctx: Context) {
        dir(ctx).listFiles()?.forEach { it.delete() }
        write(ctx, emptyMap())
    }

    fun bytes(ctx: Context, pkg: String): ByteArray? =
        dir(ctx).listFiles { f -> f.nameWithoutExtension == pkg }?.firstOrNull()?.readBytes()

    /** Launcher yeniden başlar; yeni ikonlar yüklenir. */
    suspend fun refreshLauncher() { Root.exec("am force-stop com.sec.android.app.launcher; true") }
}

/** LSPosed hook'unun (launcher / SystemUI süreci) ikon dosyalarını okuduğu salt-okunur sağlayıcı. */
class AOneIconProvider : ContentProvider() {
    override fun onCreate() = true
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: return null
        val pkg = uri.lastPathSegment ?: return null
        if (!callerOk(ctx)) return null
        if ('/' in pkg || ".." in pkg) return null
        val f = File(File(ctx.filesDir, "aone_icons"), "").listFiles { x -> x.nameWithoutExtension == pkg }?.firstOrNull() ?: return null
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }
    /** Only the processes the icons are drawn in may read them: the launcher in use, SystemUI, Settings and the system. */
    private fun callerOk(ctx: Context): Boolean {
        val uid = android.os.Binder.getCallingUid()
        if (uid == android.os.Process.myUid() || uid == 1000) return true
        val home = runCatching { ctx.packageManager.resolveActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName }.getOrNull()
        val ok = setOf("com.android.systemui", "com.android.settings", "com.sec.android.app.launcher", home)
        return ctx.packageManager.getPackagesForUid(uid)?.any { it in ok } == true
    }
    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null
    override fun getType(u: Uri): String? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}
