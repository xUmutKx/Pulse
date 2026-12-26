package com.umutk.pulse.extras.cts

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import com.umutk.pulse.ai.Ocr
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Translate in Pulse's Circle to Search. The original app ships an offline translator (a 39 MB native library); Pulse keeps
 * its size by reading the screen's text on the phone (Ocr) and handing it to the translator app that is installed
 * (Google Translate, DeepL, any app that takes PROCESS_TEXT), else to Google Translate in the browser.
 */
object CtsTranslate {
    private const val GOOGLE_TRANSLATE = "com.google.android.apps.translate"

    fun screen(context: Context, bmp: Bitmap, scope: CoroutineScope) {
        scope.launch {
            val text = withContext(Dispatchers.Default) { runCatching { com.umutk.pulse.extras.cts.utils.WorldOcr.text(context.applicationContext, bmp) }.getOrNull() }?.trim()
            if (text.isNullOrEmpty()) {
                Toast.makeText(context, tr("No text found to translate", "Çevrilecek yazı bulunamadı"), Toast.LENGTH_SHORT).show()
                return@launch
            }
            text(context, text)
        }
    }

    /** The language translations go to (Circle to Search's settings); the phone's language at first. */
    fun target(c: Context): String = c.getSharedPreferences("cts_prefs", Context.MODE_PRIVATE).getString("cts_tr_lang", null) ?: Locale.getDefault().language.ifEmpty { "en" }
    fun setTarget(c: Context, lang: String) { c.getSharedPreferences("cts_prefs", Context.MODE_PRIVATE).edit().putString("cts_tr_lang", lang).apply() }
    val LANGS = listOf("en" to "English", "tr" to "Türkçe", "de" to "Deutsch", "fr" to "Français", "es" to "Español", "it" to "Italiano", "pt" to "Português", "ru" to "Русский",
        "ar" to "العربية", "ja" to "日本語", "ko" to "한국어", "zh-CN" to "中文", "nl" to "Nederlands", "pl" to "Polski", "uk" to "Українська", "hi" to "हिन्दी", "az" to "Azərbaycan", "el" to "Ελληνικά")

    /** Translated on the spot into [target] (Google's public translate endpoint, no key); null when offline or refused. */
    fun auto(text: String, to: String): String? = runCatching {
        val u = java.net.URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=" + Uri.encode(to) + "&q=" + Uri.encode(text.take(4500)))
        val con = (u.openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 8000; setRequestProperty("User-Agent", "Mozilla/5.0") }
        val body = con.inputStream.bufferedReader().use { it.readText() }
        val parts = org.json.JSONArray(body).getJSONArray(0)
        buildString { for (i in 0 until parts.length()) parts.optJSONArray(i)?.optString(0)?.let { append(it) } }.ifBlank { null }
    }.getOrNull()

    fun text(context: Context, text: String) {
        // translated at once into the chosen language, in a card over the screen (Copy / open in the translator); the translator app only when that fails
        val act = context as? android.app.Activity
        if (act != null && !act.isFinishing) {
            val to = target(context)
            Thread {
                val out = auto(text, to)
                act.runOnUiThread {
                    if (out == null || act.isFinishing) { handOff(context, text); return@runOnUiThread }
                    runCatching {
                        android.app.AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                            .setTitle(LANGS.firstOrNull { it.first == to }?.second ?: to).setMessage(out)
                            .setPositiveButton(tr("Copy", "Kopyala")) { _, _ ->
                                (act.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("translation", out))
                            }
                            .setNeutralButton(tr("Translator", "Çevirmen")) { _, _ -> handOff(context, text) }
                            .setNegativeButton(android.R.string.cancel, null).show()
                    }.onFailure { handOff(context, text) }
                }
            }.start()
            return
        }
        handOff(context, text)
    }

    private fun handOff(context: Context, text: String) {
        val pm = context.packageManager
        // Google Translate's own text screen
        val gt = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true).setPackage(GOOGLE_TRANSLATE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (gt.resolveActivity(pm) != null && runCatching { context.startActivity(gt) }.isSuccess) return
        // any other app that offers "Translate" on selected text
        val any = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val translator = pm.queryIntentActivities(any, 0).firstOrNull { it.loadLabel(pm).toString().contains("ransl", true) || it.loadLabel(pm).toString().contains("çevir", true) }
        if (translator != null && runCatching { context.startActivity(any.setComponent(ComponentName(translator.activityInfo.packageName, translator.activityInfo.name))) }.isSuccess) return
        val lang = target(context)
        val url = "https://translate.google.com/?sl=auto&tl=$lang&op=translate&text=" + Uri.encode(text.take(4500))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(context, tr("No translator found", "Çevirmen bulunamadı"), Toast.LENGTH_SHORT).show() }
    }
}
