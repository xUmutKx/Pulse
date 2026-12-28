package com.umutk.pulse.extras.lucid.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.Opt
import com.umutk.pulse.extras.lucid.AlarmApplication
import com.umutk.pulse.extras.lucid.data.prefs.SettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

/**
 * The language of the clock: the one chosen in its settings, else Pulse's own Language setting, else the phone's. Lucid changes the whole process for it; here only the
 * clock's texts are read in that language, so the other pages of Pulse keep theirs.
 */
object LucidLang {
    private var chosen by mutableStateOf<String?>(null)
    @Volatile private var cache: Pair<Locale, Resources>? = null

    /** The chosen language's code ("" follows Pulse). */
    fun code(c: Context?): String = chosen ?: if (c == null) "" else
        runCatching { runBlocking { SettingsDataStore(c.applicationContext).appLanguageFlow.first() } }.getOrDefault("").also { chosen = it }

    fun set(code: String) { if (chosen != code) chosen = code }

    fun locale(c: Context? = AlarmApplication.contextOrNull): Locale {
        val code = code(c)
        return when {
            code.isNotBlank() && code != "system" -> Locale.forLanguageTag(code)
            Opt.lang == "tr" || Opt.lang == "en" -> if (Locale.getDefault().language == Opt.lang) Locale.getDefault() else Locale.forLanguageTag(Opt.lang)
            else -> Locale.getDefault()
        }
    }

    /** The parts of a date in the order of the language: "Monday, December 28", "28 Aralık Pazartesi". */
    fun dateOrder(parts: String, l: Locale = locale()): String = android.text.format.DateFormat.getBestDateTimePattern(l, parts)

    fun resources(c: Context): Resources {
        val want = locale(c); val own = c.resources
        @Suppress("DEPRECATION") val now = if (Build.VERSION.SDK_INT >= 24) own.configuration.locales[0] else own.configuration.locale
        if (now?.language == want.language) return own
        cache?.let { if (it.first == want) return it.second }
        return c.applicationContext.createConfigurationContext(Configuration(own.configuration).apply { setLocale(want); setLayoutDirection(want) }).resources.also { cache = want to it }
    }
}

/** A text of the clock in its own language; works in a pop-up window too, which starts again from the phone's language. */
@Composable
fun ls(@StringRes id: Int, vararg args: Any): String = LocalContext.current.ls(id, *args)

fun Context.ls(@StringRes id: Int, vararg args: Any): String = LucidLang.resources(this).let { if (args.isEmpty()) it.getString(id) else it.getString(id, *args) }

/** A text that only Pulse's additions to the clock have, in English and Turkish, in the language of the clock. */
fun lt(en: String, tr: String): String = if (LucidLang.locale().language == "tr") tr else en
