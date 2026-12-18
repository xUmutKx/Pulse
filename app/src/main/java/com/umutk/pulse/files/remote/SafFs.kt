package com.umutk.pulse.files.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.io.OutputStream

/**
 * A folder that a cloud app (Google Drive, OneDrive, Dropbox, Nextcloud, Proton Drive …) shares with Android's document picker.
 * [Conn.path] is the tree address the user picked; paths here are document ids. No account or key of ours is needed.
 */
class SafFs(private val ctx: Context, c: Conn) : RemoteFs {
    private val tree: Uri = Uri.parse(c.path)
    private val cr = ctx.contentResolver
    override val home: String = DocumentsContract.getTreeDocumentId(tree)
    private val parents = HashMap<String, String>()

    private fun doc(id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    override fun list(path: String): List<REntry> {
        val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, path)
        val out = ArrayList<REntry>()
        cr.query(kids, arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE,
            Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS), null, null, null)?.use { q ->
            while (q.moveToNext()) {
                val id = q.getString(0) ?: continue
                val mime = q.getString(2).orEmpty()
                val name = q.getString(1) ?: id
                val flags = q.getInt(5)
                parents[id] = path
                out += REntry(name, id, mime == Document.MIME_TYPE_DIR, if (q.isNull(3)) -1 else q.getLong(3), if (q.isNull(4)) 0 else q.getLong(4),
                    thumb = if (flags and Document.FLAG_SUPPORTS_THUMBNAIL != 0) "t" else "", video = mime.startsWith("video/"))
            }
        } ?: throw IOException(com.umutk.pulse.tr("The cloud app didn't answer. Open it once, then try again.", "Bulut uygulaması yanıt vermedi. Bir kez açıp yeniden dene."))
        return out
    }

    override fun parent(path: String): String? = if (path == home) null else parents[path] ?: home

    override fun read(e: REntry, out: OutputStream) { (cr.openInputStream(doc(e.path)) ?: throw IOException("open")).use { it.copyTo(out) } }

    override fun write(dir: String, up: Upload) {
        val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(up.name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
        val u = DocumentsContract.createDocument(cr, doc(dir), mime, up.name) ?: throw IOException(com.umutk.pulse.tr("The cloud app refused the file", "Bulut uygulaması dosyayı kabul etmedi"))
        (cr.openOutputStream(u, "w") ?: throw IOException("write")).use { o -> up.open().use { it.copyTo(o) } }
    }

    override fun delete(e: REntry) { if (!DocumentsContract.deleteDocument(cr, doc(e.path))) throw IOException("delete") }
    override fun mkdir(dir: String, name: String) { DocumentsContract.createDocument(cr, doc(dir), Document.MIME_TYPE_DIR, name) ?: throw IOException("mkdir") }
    override fun rename(e: REntry, name: String) { DocumentsContract.renameDocument(cr, doc(e.path), name) ?: throw IOException("rename") }

    override fun thumb(e: REntry, px: Int): Bitmap? =
        if (e.thumb.isEmpty()) null else runCatching { DocumentsContract.getDocumentThumbnail(cr, doc(e.path), Point(px, px), null) }.getOrNull()
}
