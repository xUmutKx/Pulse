package com.umutk.pulse.extras.cts.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri

/**
 * The question (and the picture) handed to another AI: its app when it is on the phone, else its web page signed in through
 * Pulse's browser (the sign-in is kept there). Pages that take no question in the address get it on the clipboard.
 */
internal object CtsAiExport {
    class Target(val id: String, val name: String, val pkg: String, val web: String, val q: Boolean)
    val targets = listOf(
        Target("chatgpt", "ChatGPT", "com.openai.chatgpt", "https://chatgpt.com/?q=", true),
        Target("deepseek", "DeepSeek", "com.deepseek.chat", "https://chat.deepseek.com/", false),
        Target("gemini", "Gemini", "com.google.android.apps.bard", "https://gemini.google.com/app", false),
    )
    /** Sign-in pages, opened from the settings. */
    fun loginUrl(t: Target) = when (t.id) { "chatgpt" -> "https://chatgpt.com/auth/login"; "deepseek" -> "https://chat.deepseek.com/sign_in"; else -> "https://accounts.google.com/ServiceLogin?continue=https://gemini.google.com/app" }

    fun send(c: Context, t: Target, text: String, pic: Bitmap? = null) {
        val pm = c.packageManager
        val has = runCatching { pm.getPackageInfo(t.pkg, 0) }.isSuccess
        val uri = pic?.let { b ->
            runCatching {
                val f = java.io.File(c.cacheDir, "cts_share.jpg"); f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)
            }.getOrNull()
        }
        if (has) {
            val i = Intent(Intent.ACTION_SEND).setPackage(t.pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .putExtra(Intent.EXTRA_TEXT, text)
            if (uri != null) { i.type = "image/jpeg"; i.putExtra(Intent.EXTRA_STREAM, uri); i.clipData = ClipData.newRawUri("", uri) } else i.type = "text/plain"
            if (runCatching { c.startActivity(i) }.isSuccess) return
        }
        // the web page: the question goes in the address where the site takes it, else on the clipboard to paste
        if (!t.q || pic != null) runCatching { c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("AI", text)) }
        val url = if (t.q) t.web + Uri.encode(text) else t.web
        ctsOpenInBrowser(c, url)
    }
}
