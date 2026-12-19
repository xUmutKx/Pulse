package com.umutk.pulse

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Point
import android.net.Uri
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException

/**
 * The phone's storage as Android documents, read through Pulse's all-files access. Pulse's picker hands other apps addresses of this
 * provider, the same kind the phone's own picker hands out: an app can keep them (persistable), write a new file into them, and
 * a folder it is given (open document tree) can be browsed and written below, like a folder picked in the phone's own picker.
 * It also shows Pulse's storage in the side panel of the phone's own picker.
 *
 * A document id is "raw:" and the file's full path. The root opens on a picker's first page ("home:"): Recent, Pictures, Videos, Audio, Documents and Downloads,
 * then the storage itself, so choosing Pulse Files in the phone's own picker no longer drops straight into the bare storage. The groups ("cat:...") list real files.
 */
class PulseDocsProvider : DocumentsProvider() {

    override fun onCreate(): Boolean = true

    /** A provider that throws takes the system's picker down with it (it showed as "Files has stopped" next to a Secure Folder copy): anything but a missing file answers with an empty list instead. */
    private inline fun guarded(projection: Array<out String>?, block: () -> Cursor): Cursor = try { block() }
        catch (e: FileNotFoundException) { throw e }
        catch (e: Throwable) { MatrixCursor(projection ?: DOC_COLS) }


    private fun fileOf(id: String): File {
        if (!id.startsWith(PREFIX)) throw FileNotFoundException(id)
        val f = File(id.removePrefix(PREFIX))
        // nothing outside the shared storage (no "..", no app data folders)
        val path = runCatching { f.canonicalPath }.getOrElse { throw FileNotFoundException(id) }
        if (PulseDocs.volumes().none { path == it.path || path.startsWith(it.path + "/") }) throw FileNotFoundException(id)
        return f
    }

    override fun queryRoots(projection: Array<out String>?): Cursor = guarded(projection) { rawQueryRoots(projection) }
    private fun rawQueryRoots(projection: Array<out String>?): Cursor {
        val c = MatrixCursor(projection ?: ROOT_COLS)
        val ctx = context ?: return c
        val vols = PulseDocs.volumes()
        c.newRow().apply {
            add(Root.COLUMN_ROOT_ID, "primary")
            add(Root.COLUMN_DOCUMENT_ID, HOME)
            add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE or Root.FLAG_SUPPORTS_IS_CHILD or Root.FLAG_SUPPORTS_SEARCH or Root.FLAG_SUPPORTS_RECENTS or Root.FLAG_LOCAL_ONLY)
            // "Pulse Files": the phone has a Files of its own in the same list
            add(Root.COLUMN_TITLE, ctx.getString(R.string.files_pick_name))
            add(Root.COLUMN_SUMMARY, tr("Recent, pictures, documents and storage", "Son, resimler, belgeler ve depolama"))
            add(Root.COLUMN_ICON, R.drawable.launch_files)
            add(Root.COLUMN_AVAILABLE_BYTES, runCatching { vols.firstOrNull()?.usableSpace ?: 0L }.getOrDefault(0L))
            add(Root.COLUMN_MIME_TYPES, "*/*")
        }
        return c
    }

    /** The picker's first page and its groups: name and, for a group, which files it holds. */
    private fun virtualName(id: String): String? = when (id) {
        HOME -> context?.getString(R.string.files_pick_name) ?: "Pulse Files"
        "cat:recent" -> tr("Recent", "Son")
        "cat:images" -> tr("Pictures", "Resimler")
        "cat:videos" -> tr("Videos", "Videolar")
        "cat:audio" -> tr("Audio", "Sesler")
        "cat:docs" -> tr("Documents", "Belgeler")
        else -> null
    }

    private fun virtualRow(c: MatrixCursor, id: String, name: String) {
        c.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, id)
            add(Document.COLUMN_DISPLAY_NAME, name)
            add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
            add(Document.COLUMN_SIZE, null)
            add(Document.COLUMN_LAST_MODIFIED, null)
            add(Document.COLUMN_FLAGS, 0)
        }
    }

    /** The newest files of a kind, through the media index (quick, no walk of the storage). */
    private fun mediaFiles(kind: String, limit: Int, since: Long = 0L): List<File> {
        val ctx = context ?: return emptyList()
        val F = android.provider.MediaStore.Files.FileColumns.MEDIA_TYPE
        val (sel, args) = when (kind) {
            "images" -> "$F=?" to arrayOf(android.provider.MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString())
            "videos" -> "$F=?" to arrayOf(android.provider.MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
            "audio" -> "$F=?" to arrayOf(android.provider.MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO.toString())
            "docs" -> "(${android.provider.MediaStore.MediaColumns.MIME_TYPE} LIKE 'application/%' OR ${android.provider.MediaStore.MediaColumns.MIME_TYPE} LIKE 'text/%')" to emptyArray<String>()
            else -> "$F!=? AND ${android.provider.MediaStore.MediaColumns.DATE_MODIFIED}>=?" to arrayOf(android.provider.MediaStore.Files.FileColumns.MEDIA_TYPE_NONE.toString(), (since / 1000).toString())
        }
        val out = ArrayList<File>()
        runCatching {
            @Suppress("DEPRECATION")
            ctx.contentResolver.query(android.provider.MediaStore.Files.getContentUri("external"), arrayOf(android.provider.MediaStore.MediaColumns.DATA), sel, args,
                "${android.provider.MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { cur ->
                while (cur.moveToNext() && out.size < limit) {
                    val path = cur.getString(0) ?: continue
                    val f = File(path)
                    if (f.isFile && !f.name.startsWith(".") && !path.contains("/.")) out += f
                }
            }
        }
        return out
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor = guarded(projection) { rawQueryDocument(documentId, projection) }
    private fun rawQueryDocument(documentId: String, projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: DOC_COLS).also { c -> virtualName(documentId)?.let { virtualRow(c, documentId, it) } ?: row(c, fileOf(documentId)) }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor = guarded(projection) { rawQueryChildDocuments(parentDocumentId, projection, sortOrder) }
    private fun rawQueryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
        val c = MatrixCursor(projection ?: DOC_COLS)
        when {
            parentDocumentId == HOME -> {
                listOf("cat:recent", "cat:images", "cat:videos", "cat:audio", "cat:docs").forEach { virtualRow(c, it, virtualName(it)!!) }
                val vols = PulseDocs.volumes()
                vols.firstOrNull()?.let { File(it, Environment.DIRECTORY_DOWNLOADS).takeIf { d -> d.isDirectory }?.let { d -> row(c, d) } }
                // the storage itself, each volume under its own name
                vols.forEachIndexed { i, v -> rowNamed(c, v, if (i == 0) tr("Internal storage", "Dahili depolama") else tr("Memory card", "Hafıza kartı") + " " + v.name) }
            }
            parentDocumentId == "cat:recent" -> mediaFiles("recent", 120, System.currentTimeMillis() - 30L * 86_400_000L).forEach { row(c, it) }
            parentDocumentId.startsWith("cat:") -> mediaFiles(parentDocumentId.removePrefix("cat:"), 600).forEach { row(c, it) }
            else -> fileOf(parentDocumentId).listFiles().orEmpty().filter { !it.name.startsWith(".") }.forEach { row(c, it) }
        }
        return c
    }

    override fun queryRecentDocuments(rootId: String, projection: Array<out String>?): Cursor = guarded(projection) { rawQueryRecentDocuments(rootId, projection) }
    private fun rawQueryRecentDocuments(rootId: String, projection: Array<out String>?): Cursor {
        val c = MatrixCursor(projection ?: DOC_COLS)
        mediaFiles("recent", 64, System.currentTimeMillis() - 30L * 86_400_000L).forEach { row(c, it) }
        return c
    }

    override fun querySearchDocuments(rootId: String, query: String, projection: Array<out String>?): Cursor = guarded(projection) { rawQuerySearchDocuments(rootId, query, projection) }
    private fun rawQuerySearchDocuments(rootId: String, query: String, projection: Array<out String>?): Cursor {
        val c = MatrixCursor(projection ?: DOC_COLS)
        val vols = PulseDocs.volumes()
        val base = if (rootId == "primary") vols.firstOrNull() else vols.firstOrNull { it.name == rootId }
        val want = PulsePick.fold(query)
        if (base == null || want.isEmpty()) return c
        val todo = ArrayDeque<File>().apply { add(base) }
        var n = 0; var seen = 0
        while (todo.isNotEmpty() && n < 200 && seen < 40_000) {
            val dir = todo.removeFirst()
            for (f in dir.listFiles().orEmpty()) {
                seen++
                if (f.name.startsWith(".")) continue
                if (PulsePick.fold(f.name).contains(want)) { row(c, f); n++ }
                if (f.isDirectory && !(dir.name == "Android" && (f.name == "data" || f.name == "obb"))) todo.add(f)
            }
        }
        return c
    }

    override fun getDocumentType(documentId: String): String = if (virtualName(documentId) != null) Document.MIME_TYPE_DIR else PulseDocs.mimeOf(fileOf(documentId))

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean = runCatching {
        // the first page holds everything in the storage; a group holds only itself (it is a list, not a folder to be given away)
        if (parentDocumentId == HOME) return@runCatching documentId == HOME || documentId.startsWith("cat:") || fileOf(documentId).let { true }
        if (parentDocumentId.startsWith("cat:")) return@runCatching documentId == parentDocumentId
        val p = fileOf(parentDocumentId).canonicalPath; val d = fileOf(documentId).canonicalPath
        d == p || d.startsWith("$p/")
    }.getOrDefault(false)

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        val f = fileOf(documentId)
        val m = ParcelFileDescriptor.parseMode(mode)
        if (m and ParcelFileDescriptor.MODE_CREATE != 0 || mode.contains('w')) f.parentFile?.mkdirs()
        return ParcelFileDescriptor.open(f, m)
    }

    override fun openDocumentThumbnail(documentId: String, sizeHint: Point?, signal: CancellationSignal?): android.content.res.AssetFileDescriptor {
        val f = fileOf(documentId)
        val ctx = context ?: throw FileNotFoundException(documentId)
        val px = (sizeHint?.let { maxOf(it.x, it.y) } ?: 256).coerceIn(64, 512)
        val out = File(ctx.cacheDir, "docthumbs").apply { mkdirs() }.let { File(it, Integer.toHexString("${f.path}|${f.lastModified()}|${f.length()}".hashCode()) + ".jpg") }
        if (!out.exists()) {
            // a picture: itself, made small; every other kind Pulse Files shows a picture of (video frame, album cover, PDF and Office page, app icon, book cover): the same picture as in Files
            val bmp = (if (PulseDocs.mimeOf(f).startsWith("image/")) picture(f, px) else null)
                ?: com.umutk.pulse.features.FilePreviews.loadNow(ctx, f)
                ?: throw FileNotFoundException(documentId)
            val flat = if (bmp.hasAlpha()) android.graphics.Bitmap.createBitmap(bmp.width, bmp.height, android.graphics.Bitmap.Config.ARGB_8888).also { b ->
                // an app icon has see-through corners: on white, not black, once it is a JPEG
                android.graphics.Canvas(b).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
            } else bmp
            out.outputStream().use { flat.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
        }
        val pfd = ParcelFileDescriptor.open(out, ParcelFileDescriptor.MODE_READ_ONLY)
        return android.content.res.AssetFileDescriptor(pfd, 0, android.content.res.AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    private fun picture(f: File, px: Int): android.graphics.Bitmap? {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (o.outWidth / (s * 2) >= px && o.outHeight / (s * 2) >= px) s *= 2
        return android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        // saved on the first page or in a group: it goes to Downloads (or the storage's top)
        val dir = if (virtualName(parentDocumentId) != null) PulseDocs.volumes().first().let { v -> File(v, Environment.DIRECTORY_DOWNLOADS).takeIf { it.isDirectory } ?: v } else fileOf(parentDocumentId)
        val clean = displayName.replace('/', '_').trim().ifEmpty { "file" }
        if (mimeType == Document.MIME_TYPE_DIR) {
            val d = freeName(File(dir, clean))
            if (!d.mkdirs()) throw FileNotFoundException(d.path)
            return PulseDocs.idOf(d)
        }
        // "report" asked as a PDF becomes "report.pdf", the way the phone's own picker names it
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        val named = if (ext != null && !clean.lowercase(java.util.Locale.ROOT).endsWith(".$ext") && PulseDocs.mimeOf(File(clean)) != mimeType) "$clean.$ext" else clean
        val f = freeName(File(dir, named))
        if (!f.createNewFile()) throw FileNotFoundException(f.path)
        return PulseDocs.idOf(f)
    }

    override fun deleteDocument(documentId: String) {
        val f = fileOf(documentId)
        if (!(if (f.isDirectory) f.deleteRecursively() else f.delete())) throw FileNotFoundException(documentId)
        revokeDocumentPermission(documentId)
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val f = fileOf(documentId)
        val to = File(f.parentFile, displayName.replace('/', '_').trim())
        if (to.exists() || !f.renameTo(to)) throw FileNotFoundException(to.path)
        revokeDocumentPermission(documentId)
        return PulseDocs.idOf(to)
    }

    private fun rowNamed(c: MatrixCursor, f: File, name: String) {
        c.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, PulseDocs.idOf(f))
            add(Document.COLUMN_DISPLAY_NAME, name)
            add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
            add(Document.COLUMN_SIZE, null)
            add(Document.COLUMN_LAST_MODIFIED, f.lastModified())
            add(Document.COLUMN_FLAGS, if (f.canWrite()) Document.FLAG_DIR_SUPPORTS_CREATE else 0)
        }
    }

    private fun row(c: MatrixCursor, f: File) {
        val dir = f.isDirectory
        val w = f.canWrite()
        var flags = 0
        if (dir) { if (w) flags = flags or Document.FLAG_DIR_SUPPORTS_CREATE }
        else if (w) flags = flags or Document.FLAG_SUPPORTS_WRITE
        if (w) flags = flags or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
        val mime = PulseDocs.mimeOf(f)
        if (!dir && (mime.startsWith("image/") || com.umutk.pulse.features.FilePreviews.supports(f.extension.lowercase(java.util.Locale.ROOT)))) flags = flags or Document.FLAG_SUPPORTS_THUMBNAIL
        c.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, PulseDocs.idOf(f))
            add(Document.COLUMN_DISPLAY_NAME, f.name)
            add(Document.COLUMN_MIME_TYPE, mime)
            add(Document.COLUMN_SIZE, if (dir) null else f.length())
            add(Document.COLUMN_LAST_MODIFIED, f.lastModified())
            add(Document.COLUMN_FLAGS, flags)
            // older apps ask for the file's path ("_data") to read it directly
            add("_data", f.path)
        }
    }

    companion object {
        const val PREFIX = "raw:"
        const val HOME = "home:"
        private val ROOT_COLS = arrayOf(Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_FLAGS, Root.COLUMN_TITLE, Root.COLUMN_SUMMARY, Root.COLUMN_ICON, Root.COLUMN_AVAILABLE_BYTES, Root.COLUMN_MIME_TYPES)
        private val DOC_COLS = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS)
    }
}

/** Addresses of [PulseDocsProvider] for the picker's answers. Null when this app is built without the provider (the apps on their own): the caller falls back to FileProvider. */
object PulseDocs {
    fun authority(c: Context) = c.packageName + ".docs"

    fun available(c: Context): Boolean = runCatching { c.packageManager.resolveContentProvider(authority(c), 0) != null }.getOrDefault(false)

    /** The phone's storage and any memory card (the folders the provider serves). */
    fun volumes(): List<File> {
        val out = ArrayList<File>()
        out += File(runCatching { Environment.getExternalStorageDirectory().canonicalPath }.getOrDefault("/storage/emulated/0"))
        runCatching {
            File("/storage").listFiles().orEmpty().filter { it.isDirectory && it.name != "emulated" && it.name != "self" && it.canRead() }
                .forEach { out += File(it.canonicalPath) }
        }
        return out
    }

    fun idOf(f: File): String = PulseDocsProvider.PREFIX + runCatching { f.canonicalPath }.getOrDefault(f.absolutePath)

    fun mimeOf(f: File): String = if (f.isDirectory) Document.MIME_TYPE_DIR
        else MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase(java.util.Locale.ROOT)) ?: "application/octet-stream"

    fun uriOf(c: Context, f: File): Uri? = if (available(c)) DocumentsContract.buildDocumentUri(authority(c), idOf(f)) else null

    fun treeOf(c: Context, dir: File): Uri? = if (available(c)) DocumentsContract.buildTreeDocumentUri(authority(c), idOf(dir)) else null
}
