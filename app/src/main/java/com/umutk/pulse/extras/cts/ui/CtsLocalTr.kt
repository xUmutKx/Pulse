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

    private fun prefs(c: Context) = c.getSharedPreferences("cts_prefs", Context.MODE_PRIVATE)
    /** "online" (Google Translate), "local" (the packs; online for a language without a pack when [fallback]). */
    fun engine(c: Context): String = prefs(c).getString("tr_engine", "online") ?: "online"
    fun setEngine(c: Context, v: String) = prefs(c).edit().putString("tr_engine", v).apply()
    fun auto(c: Context): Boolean = prefs(c).getBoolean("tr_auto", true)
    fun setAuto(c: Context, v: Boolean) = prefs(c).edit().putBoolean("tr_auto", v).apply()
}
