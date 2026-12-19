package com.umutk.pulse.extras.keyboard

import java.util.Locale
import kotlin.math.floor

enum class KeyKind { CHAR, SHIFT, DELETE, ENTER, SPACE, MODE, EMOJI, MENU, COMMA, PERIOD, LANG, SYMBOLS2, MULTI }

/** One key: its [label] (what it shows and types), the characters of its long press ([alts]) and its width ([weight]). */
class KbKey(val label: String, val kind: KeyKind = KeyKind.CHAR, val weight: Float = 1f, val alts: List<String> = emptyList())

object KeyboardLayouts {
    /** English and Turkish (QWERTY) only. Language code -> its name, rows of letters and the long-press characters. */
    class Lang(val code: String, val name: String, val rows: List<String>, val locale: Locale, val alts: Map<Char, String>)

    private const val DIGITS = "1234567890"

    private val en = Lang("en", "English", listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"), Locale.ENGLISH, mapOf(
        'q' to "@", 'a' to "àáâäãåāæąă", 'e' to "èéêëēęėě", 'i' to "ìíîïīįı", 'o' to "òóôöõøœōő", 'u' to "ùúûüūůűų", 'c' to "çćčĉ", 'n' to "ñńň", 's' to "śšßşŝ", 'y' to "ýÿŷ", 'z' to "žźż",
        'l' to "łľĺ", 'd' to "ðďđ", 'g' to "ğĝ", 't' to "ťþţ", 'r' to "řŕ", 'w' to "ŵ", 'h' to "ĥħ", 'j' to "ĵ"))
    private val tr = Lang("tr", "Türkçe", listOf("qwertyuıopğü", "asdfghjklşi", "zxcvbnmöç"), Locale("tr", "TR"), mapOf(
        'q' to "@", 'a' to "âáàäãåā", 'e' to "éêèëēę", 'i' to "îíìïī", 'ı' to "î", 'o' to "ôóòõøœ", 'u' to "ûúùūů", 'c' to "çćč", 'g' to "ğĝ", 's' to "şśšß", 'n' to "ñń", 't' to "ţť", 'z' to "žźż", 'y' to "ýÿ", 'l' to "ł", 'd' to "đð", 'r' to "ř"))
    // the Turkish F keyboard: the letters in the order of Turkish, the common ones under the fingers
    private val trf = Lang("trf", "Türkçe F", listOf("fgğıodrnhpqw", "uieaütkmlyş", "jövcçzsbx"), Locale("tr", "TR"), tr.alts)
    private val de = Lang("de", "Deutsch", listOf("qwertzuiop", "asdfghjkl", "yxcvbnm"), Locale.GERMAN, mapOf(
        'a' to "äàáâã", 'o' to "öòóôõ", 'u' to "üùúû", 's' to "ß", 'e' to "éèêë", 'i' to "íìîï", 'c' to "ç", 'n' to "ñ"))
    private val fr = Lang("fr", "Français", listOf("azertyuiop", "qsdfghjklm", "wxcvbn"), Locale.FRENCH, mapOf(
        'a' to "àâæáä", 'e' to "éèêë", 'i' to "îïíì", 'o' to "ôœòó", 'u' to "ùûüú", 'c' to "ç", 'y' to "ÿ", 'n' to "ñ"))
    private val es = Lang("es", "Español", listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm"), Locale("es", "ES"), mapOf(
        'a' to "áàäâ", 'e' to "éèëê", 'i' to "íìïî", 'o' to "óòöô", 'u' to "úùüû", 'n' to "ñ", 'c' to "ç"))

    val all = listOf(en, tr)
    val languages: Set<String> = all.map { it.code }.toSet()
    /** The word list a layout uses: both Turkish layouts share one. */
    fun dict(code: String) = if (code == "trf") "tr" else code

    fun lang(code: String): Lang {
        val b = all.firstOrNull { it.code == code } ?: en
        // a layout of the person's own, switched on for this language: its rows, the language's own long presses and capitals
        val rows = KbCustomLayouts.rowsFor(b.code)?.map { r -> r.filter { c -> !c.isWhitespace() } } ?: return b
        return Lang(b.code, b.name, rows, b.locale, b.alts)
    }

    /** Keeps a held popup on its first option until the finger deliberately slides horizontally. */
    internal fun longPressPopupIndex(deltaX: Float, threshold: Float, cellWidth: Float, count: Int): Int {
        if (count <= 1 || cellWidth <= 0f || deltaX <= threshold) return 0
        return (1 + floor((deltaX - threshold) / cellWidth).toInt()).coerceIn(0, count - 1)
    }

    /** The letter rows of [code] as keys; [upper] gives capital letters. Without the number row the top letters carry their digit on long press. */
    fun letterRows(code: String, upper: Boolean, digitsOnPress: Boolean, customAlts: Map<String, String> = emptyMap(), digitFirst: Boolean = false): List<List<KbKey>> {
        val l = lang(code)
        return l.rows.mapIndexed { r, row ->
            row.mapIndexed { i, ch ->
                val alts = buildList {
                    customAlts[ch.toString().lowercase(l.locale)]?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    // sideways the digit comes first on a hold (q gives 1, not @); upright the @ of q stays first
                    if (digitFirst && digitsOnPress && r == 0 && i < DIGITS.length) add(DIGITS[i].toString())
                    l.alts[ch]?.takeIf { '@' in it }?.forEach { add(it.toString()) }
                    if (!digitFirst && digitsOnPress && r == 0 && i < DIGITS.length) add(DIGITS[i].toString())
                    l.alts[ch]?.filterNot { it == '@' }?.forEach { add(it.toString()) }
                }
                KbKey(cap(ch.toString(), l, upper), KeyKind.CHAR, 1f, if (upper) alts.map { cap(it, l, true) } else alts)
            }
        }
    }

    /** Lower case by the language's own rules: in Turkish the capital I is the dotless ı, in English it is i (the device's language must not decide). */
    fun lower(s: String, code: String): String = s.lowercase(if (code.startsWith("tr")) Locale("tr", "TR") else lang(code).locale)

    fun cap(s: String, l: Lang, upper: Boolean) = if (upper) s.uppercase(l.locale) else s

    /** The symbol pages: the first with digits and the common signs, the second with the rest. Rows of single characters. */
    // the degree sign and the semicolon on the first page too (they were only on the second), the dollar beside the degree
    val symbols1 = listOf("1234567890", "@#°$&_-()=%", "\"*';:/!?+")
    val symbols2 = listOf("~`|•√π÷×¶∆", "£¢€¥^°={}\\", "%©®™✓[]<>")
    val symbols3 = listOf("←↑→↓↔≈≠≤≥±", "¼½¾‰µ§†‡¤¦", "«»‹›¿¡№∞∑")

    val popupPeriod = listOf(",", "?", "!", ":", ";", "-", "'", "\"", "@", "/", "…")
    val popupComma = listOf(";", ":", "'", "\"")
    val symbolAlts = mapOf(
        '-' to listOf("–", "—", "•"), '\'' to listOf("‘", "’"), '"' to listOf("“", "”", "«", "»"), '?' to listOf("¿"), '!' to listOf("¡"),
        '$' to listOf("€", "£", "¥", "₺"), '€' to listOf("$", "£", "¥"), '0' to listOf("°", "⁰", ")"), '(' to listOf("[", "{", "<"), ')' to listOf("]", "}", ">"),
        '1' to listOf("¹", "!", "½"), '2' to listOf("²", "@", "⅔"), '3' to listOf("³", "#", "¾"), '4' to listOf(".", "⁴", "$", "¼"), '5' to listOf(",", "⁵", "%"), '6' to listOf(",", ".", "⁶", "^"), '7' to listOf("⁷", "&"), '8' to listOf("⁸", "*"), '9' to listOf("⁹", "("),
        '&' to listOf("§"), '°' to listOf("℃", "℉", "′", "″"), '%' to listOf("‰", "€", "$", "£", "¥"), '=' to listOf("≠", "≈"), '+' to listOf("±"), '/' to listOf("\\"), '*' to listOf("†", "‡"),
    )

    /** Emoji panel groups: the first character group is the emoji of the group's tab. */
    val emoji: List<Pair<String, List<String>>> = listOf(
        "😀" to "😀 😃 😄 😁 😆 😅 😂 🤣 🥲 ☺️ 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥸 🤩 🥳 😏 😒 😞 😔 😟 😕 🙁 ☹️ 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 🤥 😶 😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕".split(' '),
        "👍" to "👍 👎 👌 🤌 🤏 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤝 🙏 ✍️ 💪 🦾 🙌 👏 🤲 🫶 👐 🤜 🤛 ✊ 👊".split(' '),
        "❤️" to "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❤️‍🔥 💕 💞 💓 💗 💖 💘 💝 💟 ♥️ 💋 💯 ✨ ⭐ 🌟 💫 🔥 💥 🎉 🎊".split(' '),
        "🐶" to "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🦋 🐌 🐞 🐢 🐍 🐙 🦀 🐠 🐬 🐳 🦈 🌸 🌹 🌻 🌲 🍀".split(' '),
        "🍕" to "🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🌽 🥕 🍞 🧀 🍗 🍖 🍔 🍟 🍕 🌭 🌮 🌯 🍝 🍜 🍣 🍤 🍩 🍪 🎂 🍰 🍫 🍬 🍭 ☕ 🍵 🍺 🍷 🥂".split(' '),
        "⚽" to "⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🥊 🎯 🎮 🎲 🎸 🎹 🎧 🎤 🎬 🚗 🚕 🚌 🚓 🚑 🚒 ✈️ 🚀 🚁 ⛵ 🚲 🏠 🏝️ 🌍 🌙 ☀️ ⛅ ☔ ⚡ ❄️".split(' '),
        "💡" to "📱 💻 ⌨️ 🖥️ 🖨️ 📷 🎥 📺 📻 ⏰ 💡 🔋 🔌 💰 💳 📦 📌 📎 ✂️ 🔒 🔑 🔨 🔧 ⚙️ 🧲 📚 ✏️ 📝 📅 ✅ ❌ ❓ ❗ ⚠️ 🚫 ♻️ 🏳️ 🏴".split(' '),
    )
}
