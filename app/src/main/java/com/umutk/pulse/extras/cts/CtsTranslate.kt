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
            val text = withContext(Dispatchers.Default) { runCatching { Ocr.read(context.applicationContext, bmp) }.getOrNull() }?.trim()
            if (text.isNullOrEmpty()) {
                Toast.makeText(context, tr("No text found to translate", "Çevrilecek yazı bulunamadı"), Toast.LENGTH_SHORT).show()
                return@launch
            }
            text(context, text)
        }
    }

    fun text(context: Context, text: String) {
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
        val lang = Locale.getDefault().language.ifEmpty { "en" }
        val url = "https://translate.google.com/?sl=auto&tl=$lang&op=translate&text=" + Uri.encode(text.take(4500))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(context, tr("No translator found", "Çevirmen bulunamadı"), Toast.LENGTH_SHORT).show() }
    }
}
