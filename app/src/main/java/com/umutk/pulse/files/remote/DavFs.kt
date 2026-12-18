package com.umutk.pulse.files.remote

import android.util.Xml
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.OutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** WebDAV (Nextcloud, ownCloud, a NAS, Apache …) over OkHttp: PROPFIND, GET, PUT, DELETE, MKCOL, MOVE. [Conn.host] is the base address. */
class DavFs(private val c: Conn) : RemoteFs {
    private val base: String = c.host.trim().let { if (it.startsWith("http")) it else "https://$it" }.trimEnd('/')
    private val root: String = java.net.URI(base).rawPath.orEmpty().trimEnd('/')
    private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true).build()
    override val home: String = c.path.ifBlank { "/" }

    private fun url(path: String) = base + path.split('/').joinToString("/") { if (it.isEmpty()) it else URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
    private fun req(path: String) = Request.Builder().url(url(path)).apply {
        if (c.user.isNotBlank()) header("Authorization", Credentials.basic(c.user, c.secret, Charsets.UTF_8))
    }
    private fun run(r: Request): okhttp3.Response {
        val res = http.newCall(r).execute()
        if (!res.isSuccessful) { res.close(); throw IOException("HTTP ${res.code}" + if (res.code == 401) " · " + com.umutk.pulse.tr("sign-in refused, check the login details", "giriş reddedildi, giriş bilgilerini kontrol edin") else "") }
        return res
    }

    override fun list(path: String): List<REntry> {
        val body = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:getcontentlength/><d:getlastmodified/></d:prop></d:propfind>"""
            .toRequestBody("application/xml; charset=utf-8".toMediaType())
        val dir = if (path.endsWith("/")) path else "$path/"
        val xml = run(req(dir).method("PROPFIND", body).header("Depth", "1").build()).use { it.body!!.string() }
        val p = Xml.newPullParser(); p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true); p.setInput(xml.reader())
        val out = ArrayList<REntry>()
        var href = ""; var isDir = false; var size = -1L; var mod = 0L; var tag = ""
        val fmt = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
        val self = URLDecoder.decode(root + dir, "UTF-8").trimEnd('/')
        while (p.eventType != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> { tag = p.name; if (tag == "response") { href = ""; isDir = false; size = -1; mod = 0 } else if (tag == "collection") isDir = true }
                XmlPullParser.TEXT -> when (tag) {
                    "href" -> href += p.text.trim()
                    "getcontentlength" -> size = p.text.trim().toLongOrNull() ?: -1
                    "getlastmodified" -> mod = runCatching { fmt.parse(p.text.trim())!!.time }.getOrDefault(0L)
                }
                XmlPullParser.END_TAG -> {
                    if (p.name == "response" && href.isNotEmpty()) {
                        val hp = URLDecoder.decode(runCatching { java.net.URI(href).rawPath }.getOrNull() ?: href, "UTF-8").trimEnd('/')
                        if (hp != self) {
                            val rel = if (root.isNotEmpty() && hp.startsWith(root)) hp.removePrefix(root) else hp
                            val name = rel.substringAfterLast('/')
                            if (name.isNotEmpty()) out += REntry(name, rel.ifEmpty { "/" }, isDir, size, mod)
                        }
                    }
                    tag = ""
                }
            }
            p.next()
        }
        return out
    }

    override fun read(e: REntry, out: OutputStream) { run(req(e.path).get().build()).use { it.body!!.byteStream().copyTo(out) } }

    override fun write(dir: String, up: Upload) {
        val b = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = up.size
            override fun writeTo(sink: BufferedSink) { up.open().source().use { sink.writeAll(it) } }
        }
        run(req(joinPath(dir, up.name)).put(b).build()).close()
    }

    override fun delete(e: REntry) { run(req(e.path).delete().build()).close() }
    override fun mkdir(dir: String, name: String) { run(req(joinPath(dir, name)).method("MKCOL", null).build()).close() }
    override fun rename(e: REntry, name: String) {
        run(req(e.path).method("MOVE", null).header("Destination", url(joinPath(parent(e.path) ?: "/", name))).header("Overwrite", "F").build()).close()
    }
}
