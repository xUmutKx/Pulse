package com.umutk.pulse.extras.cts.ui

import android.content.Context

/**
 * Translation on the phone with ML Kit's language packs (about 30 MB each, downloaded once, then offline). Reached by reflection: the builds
 * that carry ML Kit Translate use it, the others say it is not available and translate online.
 */
internal object CtsLocalTr {
    private fun cls(n: String): Class<*>? = runCatching { Class.forName(n) }.getOrNull()
    val available: Boolean by lazy { cls("com.google.mlkit.nl.translate.Translation") != null && cls("com.google.android.gms.tasks.Tasks") != null }
    /** The languages packs exist for (ML Kit's codes), the common ones first. */
    val LANGS = listOf("en", "tr", "de", "fr", "es", "it", "pt", "nl", "ru", "uk", "pl", "ar", "fa", "he", "hi", "ja", "ko", "zh", "el", "ro", "hu", "cs", "sv", "da", "no", "fi", "id", "vi", "th", "az", "bg", "ka")

    private fun <T> await(task: Any, secs: Long = 60): T? = runCatching {
        @Suppress("UNCHECKED_CAST")
        cls("com.google.android.gms.tasks.Tasks")!!.getMethod("await", cls("com.google.android.gms.tasks.Task"), Long::class.javaPrimitiveType, java.util.concurrent.TimeUnit::class.java)
            .invoke(null, task, secs, java.util.concurrent.TimeUnit.SECONDS) as T
    }.getOrNull()

    private fun model(lang: String): Any? = runCatching {
        val b = cls("com.google.mlkit.nl.translate.TranslateRemoteModel\$Builder")!!.getConstructor(String::class.java).newInstance(lang)
        b.javaClass.getMethod("build").invoke(b)
    }.getOrNull()
    private fun manager(): Any? = runCatching { cls("com.google.mlkit.common.model.RemoteModelManager")!!.getMethod("getInstance").invoke(null) }.getOrNull()
    private fun conditions(wifiOnly: Boolean): Any? = runCatching {
        val b = cls("com.google.mlkit.common.model.DownloadConditions\$Builder")!!.getConstructor().newInstance()
        if (wifiOnly) b.javaClass.getMethod("requireWifi").invoke(b)
        b.javaClass.getMethod("build").invoke(b)
    }.getOrNull()

    /** The packs on the phone. Runs on a worker thread. */
    fun downloaded(): Set<String> {
        if (!available) return emptySet()
        val m = manager() ?: return emptySet()
        val t = runCatching { m.javaClass.getMethod("getDownloadedModels", Class::class.java).invoke(m, cls("com.google.mlkit.nl.translate.TranslateRemoteModel")) }.getOrNull() ?: return emptySet()
        val set: Set<*> = await(t) ?: return emptySet()
        return set.mapNotNull { runCatching { it!!.javaClass.getMethod("getLanguage").invoke(it) as String }.getOrNull() }.toSet()
    }
    /** Downloads one pack (true when it is on the phone). Runs on a worker thread. */
    fun download(lang: String, wifiOnly: Boolean = false): Boolean {
        if (!Native.ensure()) return false
        val m = manager() ?: return false; val md = model(lang) ?: return false; val dc = conditions(wifiOnly) ?: return false
        val t = runCatching { m.javaClass.methods.first { it.name == "download" && it.parameterCount == 2 }.invoke(m, md, dc) }.getOrNull() ?: return false
        return runCatching { await<Any?>(t, 600); true }.getOrDefault(false) && lang in downloaded()
    }
    fun delete(lang: String) {
        val m = manager() ?: return; val md = model(lang) ?: return
        runCatching { m.javaClass.methods.first { it.name == "deleteDownloadedModel" }.invoke(m, md)?.let { await<Any?>(it, 30) } }
    }

    /** The language of [text] on the phone (ML Kit's language identification), null when it cannot tell or is not built in. */
    fun identify(text: String): String? = runCatching {
        val c = cls("com.google.mlkit.nl.languageid.LanguageIdentification")!!.getMethod("getClient").invoke(null)!!
        val t = c.javaClass.getMethod("identifyLanguage", String::class.java).invoke(c, text.take(600))!!
        await<String>(t, 10)?.takeIf { it != "und" }
    }.getOrNull()

    /** [lines] from [from] into [to] with the downloaded packs; null when a pack is missing (nothing is downloaded here). */
    fun translate(lines: List<String>, from: String, to: String): List<String>? = runCatching {
        if (from == to) return lines
        val have = downloaded()
        if (from !in have || to !in have) return null
        if (!Native.ensure()) return null
        val ob = cls("com.google.mlkit.nl.translate.TranslatorOptions\$Builder")!!.getConstructor().newInstance()
        ob.javaClass.getMethod("setSourceLanguage", String::class.java).invoke(ob, from)
        ob.javaClass.getMethod("setTargetLanguage", String::class.java).invoke(ob, to)
        val opts = ob.javaClass.getMethod("build").invoke(ob)
        val tr = cls("com.google.mlkit.nl.translate.Translation")!!.methods.first { it.name == "getClient" }.invoke(null, opts)!!
        try {
            val m = tr.javaClass.methods.first { it.name == "translate" && it.parameterCount == 1 && it.parameterTypes[0] == String::class.java }
            lines.map { l -> await<String>(m.invoke(tr, l)!!, 20) ?: l }
        } finally { runCatching { tr.javaClass.getMethod("close").invoke(tr) } }
    }.getOrNull()

    /**
     * The translator's native library: inside the Google Play build; the free builds leave it out of the APK (6.8 MB) and download it once from Pulse's own
     * release, check it and add it to the app's library path (the same way as the text reader's library, MlKitOcr).
     */
    private object Native {
        private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/tr-lib-17/"
        private val SHA = mapOf(
            "arm64-v8a" to "35b3d0366291347e3f25e80e809ee398d716aea49cd03278007fedd526a1496f",
            "armeabi-v7a" to "cdf803c7a17cadf5f53314365dd3c999746d98c510863c636de62c7acd8cb016",
            "x86_64" to "d7e1b7be14a5cd2c20331c9a511efb3e98b777347abf7eb9bce9166fcb246975",
        )
        @Volatile private var ready = false
        @Volatile private var failedAt = 0L

        private fun sha256(f: java.io.File): String {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n <= 0) break; md.update(b, 0, n) } }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        /** Blocking (worker thread): true when the library is loaded. */
        @Synchronized fun ensure(): Boolean {
            if (ready) return true
            if (runCatching { System.loadLibrary("translate_jni") }.isSuccess) { ready = true; return true }
            if (System.currentTimeMillis() - failedAt < 10 * 60_000L) return false
            val c = runCatching { Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as Context? }.getOrNull() ?: return false
            val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it in SHA } ?: return false
            val dir = com.umutk.pulse.BigFiles.dir(c, "trlib").apply { mkdirs() }
            val so = java.io.File(dir, "libtranslate_jni.so")
            return runCatching {
                if (!so.isFile || sha256(so) != SHA[abi]) {
                    val tmp = java.io.File(dir, "lib.part")
                    val conn = java.net.URL(BASE + "tr-$abi.so.gz").openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
                    try {
                        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                        java.util.zip.GZIPInputStream(conn.inputStream.buffered()).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                    } finally { conn.disconnect() }
                    if (sha256(tmp) != SHA[abi]) { tmp.delete(); error("not the expected library") }
                    so.delete(); if (!tmp.renameTo(so)) { tmp.copyTo(so, true); tmp.delete() }
                }
                so.setReadOnly()
                addLibraryDir(CtsLocalTr::class.java.classLoader!!, dir)
                System.load(so.absolutePath)
                ready = true
                true
            }.getOrElse { android.util.Log.w("CtsLocalTr", "translate library", it); failedAt = System.currentTimeMillis(); false }
        }

        /** Puts [dir] first in the class loader's library folders, so ML Kit's own System.loadLibrary finds the downloaded library. */
        private fun addLibraryDir(cl: ClassLoader, dir: java.io.File) {
            val pl = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }.get(cl)
            val cls = pl.javaClass
            val dirsF = cls.getDeclaredField("nativeLibraryDirectories").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val dirs = (dirsF.get(pl) as List<java.io.File>).toMutableList()
            if (dirs.none { it == dir }) dirs.add(0, dir)
            dirsF.set(pl, dirs)
            val sysF = cls.getDeclaredField("systemNativeLibraryDirectories").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val all = ArrayList(dirs).apply { addAll(sysF.get(pl) as List<java.io.File>) }
            val elements = if (android.os.Build.VERSION.SDK_INT >= 26) {
                cls.getDeclaredMethod("makePathElements", List::class.java).apply { isAccessible = true }.invoke(null, all)
            } else {
                cls.getDeclaredMethod("makePathElements", List::class.java, java.io.File::class.java, List::class.java).apply { isAccessible = true }.invoke(null, all, null, ArrayList<java.io.IOException>())
            }
            cls.getDeclaredField("nativeLibraryPathElements").apply { isAccessible = true }.set(pl, elements)
        }
    }

    private fun prefs(c: Context) = c.getSharedPreferences("cts_prefs", Context.MODE_PRIVATE)
    /** "online" (Google Translate), "local" (the packs; online for a language without a pack when [fallback]). */
    fun engine(c: Context): String = prefs(c).getString("tr_engine", "online") ?: "online"
    fun setEngine(c: Context, v: String) = prefs(c).edit().putString("tr_engine", v).apply()
    fun auto(c: Context): Boolean = prefs(c).getBoolean("tr_auto", true)
    fun setAuto(c: Context, v: Boolean) = prefs(c).edit().putBoolean("tr_auto", v).apply()
}
