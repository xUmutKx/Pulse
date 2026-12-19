package com.umutk.pulse.extras.maps

import android.content.Context

/**
 * The language of the navigation voice, apart from the app's: Turkish unless the person picks English (the ⋮ menu).
 * The banner keeps the app's own language; only what is spoken follows this.
 */
object NavVoice {
    @Volatile var lang: String = "tr"

    fun load(c: Context) { lang = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getString("voice_lang", "tr") ?: "tr" }
    fun set(c: Context, l: String) { lang = l; c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putString("voice_lang", l).apply() }

    /** A spoken sentence in the voice's language. */
    fun t(en: String, tr: String) = if (lang == "en") en else tr
    fun time(sec: Double): String { val min = Math.round(sec / 60.0).toInt(); return if (min >= 60) t("${min / 60} h ${min % 60} min", "${min / 60} sa ${min % 60} dk") else t("$min min", "$min dk") }
    fun kind(k: String): String = when (k) {
        "bus" -> t("bus", "otobüs"); "minibus", "share_taxi" -> t("minibus", "minibüs"); "tram" -> t("tram", "tramvay"); "train" -> t("train", "tren")
        "ferry" -> t("ferry", "vapur"); "subway", "light_rail", "monorail" -> "metro"; else -> t("bus", "otobüs")
    }
    val locale: java.util.Locale get() = if (lang == "en") java.util.Locale.US else java.util.Locale("tr", "TR")
}
