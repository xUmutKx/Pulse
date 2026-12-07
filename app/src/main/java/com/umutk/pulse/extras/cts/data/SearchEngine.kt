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

sealed class SearchEngine(@StringRes val displayNameRes: Int, @DrawableRes val iconRes: Int) {
    object Google : SearchEngine(R.string.cts_engine_google, R.drawable.cts_ic_engine_google)
    object Bing : SearchEngine(R.string.cts_engine_bing, R.drawable.cts_ic_engine_bing)
    object Yandex : SearchEngine(R.string.cts_engine_yandex, R.drawable.cts_ic_engine_yandex)
    object TinEye : SearchEngine(R.string.cts_engine_tineye, R.drawable.cts_ic_engine_tineye)

    /** AI chat engines: receive the circled image DIRECTLY (no image host). The tab
     *  loads [aiChatUrl] and an injected script drives the site's own upload UI —
     *  see AiChatUploader. Tab order default: the AI engines lead, then the
     *  image-search engines. Saved order/enabled prefs match engines by name, so a
     *  saved arrangement always wins over this default. */
    object DuckAI : SearchEngine(R.string.cts_engine_duckai, R.drawable.cts_ic_engine_duckai)

    /** Brave's Leo-powered web chat ("Ask Brave" at search.brave.com/ask). Leo has
     *  no standalone web app (leo.brave.com doesn't resolve) — /ask is the web
     *  surface, anonymous, with image upload. */
    object BraveLeo : SearchEngine(R.string.cts_engine_braveleo, R.drawable.cts_ic_engine_brave)

    /** ChatGPT's web chat (chatgpt.com), signed out: it takes a picture too. */
    object ChatGPT : SearchEngine(R.string.cts_engine_chatgpt, R.drawable.cts_ic_engine_chatgpt)

    companion object {
        fun values(): List<SearchEngine> =
            listOf(DuckAI, BraveLeo, ChatGPT, Google, Bing, Yandex, TinEye)
    }

    fun getDisplayName(context: Context): String = context.getString(displayNameRes)

    val name: String get() = when (this) {
        is Google -> "Google"
        is Bing -> "Bing"
        is Yandex -> "Yandex"
        is TinEye -> "TinEye"
        is DuckAI -> "Duck.ai"
        is BraveLeo -> "Brave Leo"
        is ChatGPT -> "ChatGPT"
    }

    /** The chat page to load for AI engines, or null for the image-search
     *  engines. This is the "kind" switch: a non-null engine consumes the
     *  encoded image payload through an injected automation script, while
     *  image-search engines go through a generated same-origin upload page. */
    val aiChatUrl: String?
        get() = when (this) {
            is DuckAI -> "https://duck.ai/"
            is BraveLeo -> "https://search.brave.com/ask"
            is ChatGPT -> "https://chatgpt.com/"
            else -> null
        }
}
