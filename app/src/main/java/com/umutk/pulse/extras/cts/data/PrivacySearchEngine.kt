/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts.data

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.umutk.pulse.R
import java.net.URLEncoder

/**
 * Privacy-focused web search engines for the text-selection "Web search" action. Unlike
 * [SearchEngine] (visual/reverse image search), these run inside the app's web-search bottom
 * sheet: one tab per engine, results loaded lazily in an in-app WebView.
 */
sealed class PrivacySearchEngine(
    @StringRes val displayNameRes: Int,
    @DrawableRes val iconRes: Int,
) {
    /** Google web results (with its AI answer at the top): the first source for a Turkish text. */
    object Google : PrivacySearchEngine(R.string.cts_engine_google, R.drawable.cts_ic_engine_google)
    object DuckDuckGo : PrivacySearchEngine(R.string.cts_engine_duckduckgo, R.drawable.cts_ic_engine_ddg)
    object Brave : PrivacySearchEngine(R.string.cts_engine_brave, R.drawable.cts_ic_engine_brave)
    object Startpage : PrivacySearchEngine(R.string.cts_engine_startpage, R.drawable.cts_ic_engine_startpage)
    object Mojeek : PrivacySearchEngine(R.string.cts_engine_mojeek, R.drawable.cts_ic_engine_mojeek)
    object Yandex : PrivacySearchEngine(R.string.cts_engine_yandex, R.drawable.cts_ic_engine_yandex)

    /** DuckDuckGo's AI chat. Duck.ai blocks programmatic prompting (abuse prevention), so the
     *  query is pre-filled via the ?q= deep link and the user sends it themselves. */
    object DuckAI : PrivacySearchEngine(R.string.cts_engine_duckai, R.drawable.cts_ic_engine_duckai)

    /** Brave's AI mode ("Ask Brave" at search.brave.com/ai). */
    object BraveAI : PrivacySearchEngine(R.string.cts_engine_braveai, R.drawable.cts_ic_engine_brave)

    /** ChatGPT, signed out: the question is sent with the ?q= link. */
    object ChatGPT : PrivacySearchEngine(R.string.cts_engine_chatgpt, R.drawable.cts_ic_engine_chatgpt)

    companion object {
        fun values(): List<PrivacySearchEngine> = listOf(Google, DuckDuckGo, Brave, Startpage, Mojeek, Yandex, DuckAI, BraveAI, ChatGPT)
    }

    val name: String
        get() = when (this) {
            is Google -> "Google"
            is DuckDuckGo -> "DuckDuckGo"
            is Brave -> "Brave Search"
            is Startpage -> "Startpage"
            is Mojeek -> "Mojeek"
            is Yandex -> "Yandex"
            is DuckAI -> "Duck.ai"
            is BraveAI -> "Brave AI"
            is ChatGPT -> "ChatGPT"
        }

    fun getDisplayName(context: Context): String = context.getString(displayNameRes)

    /** The engine's web-results URL for [query] (form-encoded). Duck.ai accepts the prompt
     *  via `?q=` only when opening a FRESH chat — the loader clears duck.ai cookies before
     *  loading so prefill works every time. */
    fun searchUrl(query: String): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return when (this) {
            // the answer comes in the language of the question
            is Google -> "https://www.google.com/search?q=$q&hl=" + (if (looksTurkish(query)) "tr" else "en")
            // DuckDuckGo's own AI answer (Search Assist) is asked for with the results
            is DuckDuckGo -> "https://duckduckgo.com/?q=$q&assist=true"
            is Brave -> "https://search.brave.com/search?q=$q"
            is Startpage -> "https://www.startpage.com/sp/search?query=$q"
            is Mojeek -> "https://www.mojeek.com/search?q=$q"
            is Yandex -> "https://yandex.com/search/?text=$q"
            is DuckAI -> "https://duck.ai/?q=$q"
            is BraveAI -> "https://search.brave.com/ai?q=$q"
            is ChatGPT -> "https://chatgpt.com/?q=$q"
        }
    }
}

/** The source a text is searched with first: Google for a Turkish text, DuckDuckGo for anything else. */
// Pulse: Google first for any text (its AI answer on top); the other sources stay as tabs
fun privacyEngineForText(@Suppress("UNUSED_PARAMETER") text: String): PrivacySearchEngine = PrivacySearchEngine.Google

private val TR_WORDS = setOf("ve", "bir", "bu", "ne", "için", "ile", "da", "de", "mi", "çok", "nasıl", "nedir", "neden", "var", "yok", "gibi", "ama", "daha", "olan", "en")
fun looksTurkish(text: String): Boolean =
    text.any { it in "çğıöşüÇĞİÖŞÜ" } || text.lowercase(java.util.Locale.ROOT).split(Regex("\\W+")).count { it in TR_WORDS } >= 1
