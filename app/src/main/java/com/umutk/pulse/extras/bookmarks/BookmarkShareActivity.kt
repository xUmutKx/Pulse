package com.umutk.pulse.extras.bookmarks

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The share menu's "Pulse · Bookmarks": a link (or text with links, or an export file) is saved without opening a window. */
class BookmarkShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val i = intent ?: return finish()
        val texts = ArrayList<String>()
        val files = ArrayList<Uri>()
        i.getStringExtra(Intent.EXTRA_TEXT)?.let { texts += it }
        i.getStringArrayListExtra(Intent.EXTRA_TEXT)?.let { texts += it }
        @Suppress("DEPRECATION")
        when (i.action) {
            Intent.ACTION_SEND -> i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { files += it }
            Intent.ACTION_SEND_MULTIPLE -> i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { files += it }
        }
        val subject = i.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                runCatching {
                    texts.flatMap { BookmarkImport.fromSharedText(it, subject) } +
                        (if (texts.isEmpty() && files.isNotEmpty()) BookmarkImport.fromFiles(this@BookmarkShareActivity, files).items else emptyList())
                }.getOrDefault(emptyList())
            }
            val added = withContext(Dispatchers.IO) { runCatching { Bookmarks.addAll(this@BookmarkShareActivity, items) }.getOrDefault(0) }
            Toast.makeText(this@BookmarkShareActivity, when {
                items.isEmpty() -> tr("No link found", "Bağlantı bulunamadı")
                added == 0 -> tr("Already in Bookmarks", "Zaten yer imlerinde")
                items.size == 1 -> tr("Saved to Bookmarks", "Yer imlerine kaydedildi")
                else -> tr("$added links saved", "$added bağlantı kaydedildi")
            }, Toast.LENGTH_SHORT).show()
            if (added > 0 && BookmarkFetch.auto(this@BookmarkShareActivity)) {
                val app = applicationContext
                // the title and picture are looked up after the window is gone
                CoroutineScope(Dispatchers.IO).launch { runCatching { BookmarkFetch.fillMissing(app, null, 30) } }
            }
            finish()
        }
    }
}
