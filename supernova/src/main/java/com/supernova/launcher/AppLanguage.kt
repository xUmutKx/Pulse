package com.supernova.launcher

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

// Supernova's own language, apart from the phone's (#462): Settings >
// Language on Android 12 and older, where the phone has no per-app
// language. AppCompat stores the choice (autoStoreLocales in the manifest)
// and puts it into its activities; after an upgrade to 13 it hands it to
// Android, which keeps it from then on.
object AppLanguage {

    class Language(val tag: String, val name: String)

    // The languages Supernova ships, one per res/values-xx folder plus
    // res/values (en-US, res/resources.properties), with the tags the
    // generated locale config uses, so Android's own list and this one tick
    // the same entry. Each is named in itself, for someone who can't read
    // the language the app shows now. AppLanguageTest holds this to res.
    val LANGUAGES = listOf(
        Language("de", "Deutsch"),
        Language("en-US", "English"),
        Language("es", "Español"),
        Language("fr", "Français"),
        Language("it", "Italiano"),
        Language("pl", "Polski"),
        Language("pt-BR", "Português (Brasil)"),
        Language("ru", "Русский"),
        Language("zh-CN", "简体中文")
    )

    // The language picked, as a BCP 47 tag, or null to follow the phone.
    // On Android 12 and older it is known once an activity has started.
    fun current(): String? =
        AppCompatDelegate.getApplicationLocales().takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()

    // Which of `languages` is `tag`: the same tag, else the same language
    // (en-GB picked in the phone's settings is English); -1 for none.
    fun indexOf(tag: String?, languages: List<Language> = LANGUAGES): Int {
        if (tag.isNullOrEmpty()) return -1
        val language = Locale.forLanguageTag(tag).language
        return languages.indexOfFirst { it.tag.equals(tag, ignoreCase = true) }.takeIf { it >= 0 }
            ?: languages.indexOfFirst { Locale.forLanguageTag(it.tag).language == language }
    }

    // The name a tag is shown by: its own name when Supernova ships it,
    // else (set from outside the app) the name Java gives it in itself.
    fun nameOf(tag: String): String {
        LANGUAGES.getOrNull(indexOf(tag))?.let { return it.name }
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }

    // Pulse: Pulse sets the language for the whole app (English by default,
    // Turkish through its own setting), so Supernova's own picker is never
    // offered and the AppCompat per-app language is left untouched.
    val offered: Boolean get() = false

    // Puts Supernova in `tag`, or back on the phone's language for null.
    // Pulse: only reached if `offered` is turned back on.
    fun set(context: Context, tag: String?) {
        if (tag == current()) return
        val locales = tag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    // Supernova's own language, for what it formats itself (dates, numbers).
    fun locale(context: Context): Locale = context.resources.configuration.locales[0]

    // Upstream puts the phone's language back as the process default after
    // AppCompat changed it (#485). Pulse never sets an AppCompat language,
    // so there is nothing to put back.
    @Suppress("UNUSED_PARAMETER")
    fun keepPhoneDefault(context: Context) = Unit

    // Whether the process default has to go back to the phone's.
    internal fun needsReset(current: Locale, phone: Locale?): Boolean = phone != null && current != phone

    // The language alone, as AppCompat builds its override: every other
    // field undefined (fontScale 0 included), so the phone's theme, size
    // and density still come through.
    fun overrideFor(tags: String): Configuration = Configuration().apply {
        fontScale = 0f
        setLocales(LocaleList.forLanguageTags(tags))
    }
}
