package com.umutk.pulse.features

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** More kinds of file that open inside Files: fonts (a preview at several sizes), SQLite databases (tables and rows, read-only) and certificates. */
internal object ExMore {
    val FONT = setOf("ttf", "otf", "ttc", "otc")
    val DB = setOf("db", "sqlite", "sqlite3", "db3", "s3db", "sl3", "sqlitedb")
    val CERT = setOf("cer", "crt", "der", "pem", "p7b", "p7c", "spc")
    /** Sounds the phone plays that Files did not know (MIDI, ringtone formats, Matroska and WebM audio). */
    val AUDIO_MORE = setOf("mid", "midi", "xmf", "mxmf", "rtttl", "rtx", "ota", "imy", "mka", "weba", "3ga", "awb")
    val VIDEO_MORE = setOf("3g2", "mts", "m2t", "f4v", "vob", "divx", "mp4v")
    val IMAGE_MORE = setOf("jfif", "jpe", "pjpeg", "pjp", "ico", "cur", "wbmp")

    /** What [f] opens as here: "font", "db", "cert" or null. A .db file must really be SQLite (other apps use .db for their own formats). */
    fun kind(f: File): String? {
        val e = f.extension.lowercase()
        return when {
            e in FONT -> "font"
            e in DB && isSqlite(f) -> "db"
            e in CERT && (e != "pem" || runCatching { f.length() < 2_000_000 && f.readText().contains("-----BEGIN CERTIFICATE-----") }.getOrDefault(false)) -> "cert"
            else -> null
        }
    }

    fun isSqlite(f: File): Boolean = runCatching {
        f.inputStream().use { val b = ByteArray(16); it.read(b) == 16 && String(b, 0, 15, Charsets.US_ASCII) == "SQLite format 3" }
    }.getOrDefault(false)

    /** The lines of a certificate file (one block per certificate in a chain). */
    fun certLines(f: File): List<String> {
        val out = ArrayList<String>()
        val certs = f.inputStream().buffered().use { java.security.cert.CertificateFactory.getInstance("X.509").generateCertificates(it).toList() }
        if (certs.isEmpty()) return listOf(tr("No certificate in this file", "Bu dosyada sertifika yok"))
        val df = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
        fun hex(b: ByteArray) = b.joinToString(":") { "%02X".format(it) }
        certs.forEachIndexed { i, c0 ->
            val c = c0 as? java.security.cert.X509Certificate ?: return@forEachIndexed
            if (certs.size > 1) out += "# " + tr("Certificate", "Sertifika") + " ${i + 1} / ${certs.size}"
            out += "# " + tr("Issued to", "Verilen") ; out += c.subjectX500Principal.name
            out += "# " + tr("Issued by", "Veren"); out += c.issuerX500Principal.name
            out += "# " + tr("Valid", "Geçerlilik")
            out += df.format(c.notBefore) + "  →  " + df.format(c.notAfter)
            val now = java.util.Date()
            out += if (now.after(c.notAfter)) tr("Expired", "Süresi dolmuş") else if (now.before(c.notBefore)) tr("Not valid yet", "Henüz geçerli değil") else tr("Valid now", "Şu an geçerli")
            out += "# " + tr("Details", "Ayrıntılar")
            out += tr("Serial: ", "Seri: ") + c.serialNumber.toString(16).uppercase()
            out += tr("Signature: ", "İmza: ") + c.sigAlgName + "   v" + c.version
            val pk = c.publicKey
            val bits = (pk as? java.security.interfaces.RSAKey)?.modulus?.bitLength() ?: (pk as? java.security.interfaces.ECKey)?.params?.order?.bitLength()
            out += tr("Public key: ", "Açık anahtar: ") + pk.algorithm + (bits?.let { " $it bit" } ?: "")
            runCatching { c.subjectAlternativeNames?.mapNotNull { it.getOrNull(1)?.toString() }?.takeIf { it.isNotEmpty() }?.let { out += tr("Other names: ", "Diğer adlar: ") + it.joinToString(", ") } }
            if (c.basicConstraints >= 0) out += tr("Certificate authority (CA)", "Sertifika yetkilisi (CA)")
            out += "# SHA-256"; out += hex(java.security.MessageDigest.getInstance("SHA-256").digest(c.encoded))
            out += "# SHA-1"; out += hex(java.security.MessageDigest.getInstance("SHA-1").digest(c.encoded))
        }
        return out
    }

    class Table(val cols: List<String>, val rows: List<List<String>>, val total: Long, val error: String?)

    fun tables(db: android.database.sqlite.SQLiteDatabase): List<Pair<String, Long>> =
        db.rawQuery("SELECT name, type FROM sqlite_master WHERE type IN ('table','view') AND name NOT LIKE 'sqlite_%' ORDER BY type, name", null).use { c ->
            val names = ArrayList<String>(); while (c.moveToNext()) names += c.getString(0)
            names.map { n -> n to (runCatching { android.database.DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM \"" + n.replace("\"", "\"\"") + "\"", null) }.getOrDefault(-1L)) }
        }

    fun query(db: android.database.sqlite.SQLiteDatabase, sql: String, limit: Int = 500): Table = try {
        db.rawQuery(sql, null).use { c ->
            val cols = c.columnNames.toList()
            val rows = ArrayList<List<String>>()
            while (rows.size < limit && c.moveToNext()) rows += cols.indices.map { i ->
                when (c.getType(i)) {
                    android.database.Cursor.FIELD_TYPE_NULL -> "NULL"
                    android.database.Cursor.FIELD_TYPE_BLOB -> "[BLOB " + exSize((c.getBlob(i)?.size ?: 0).toLong()) + "]"
                    else -> c.getString(i).orEmpty().let { if (it.length > 300) it.take(300) + "…" else it }
                }
            }
            Table(cols, rows, c.count.toLong(), null)
        }
    } catch (e: Throwable) { Table(emptyList(), emptyList(), 0, e.message ?: e.javaClass.simpleName) }
}

/** The top row of these viewers: close, the name and a line under it. */
@Composable
private fun ExViewerTop(title: String, sub: String, onClose: () -> Unit, extra: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(title, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        extra()
    }
}

/** A font file: its letters at several sizes and a line to type in. */
@Composable
internal fun ExFontViewer(f: File, onClose: () -> Unit) {
    val tf = remember(f) { runCatching { android.graphics.Typeface.createFromFile(f) }.getOrNull() }
    val fam = remember(tf) { tf?.let { FontFamily(it) } }
    var sample by remember(f) { mutableStateOf("") }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            ExViewerTop(f.nameWithoutExtension, f.extension.uppercase() + "  ·  " + exSize(f.length()), onClose)
            if (fam == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("This font could not be read", "Bu yazı tipi okunamadı"), color = T.sub) }; return@Column }
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(T.text.copy(alpha = .07f)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (sample.isEmpty()) Text(tr("Type here", "Buraya yazın"), color = T.sub, fontSize = 18.sp, fontFamily = fam)
                BasicTextField(sample, { sample = it }, Modifier.fillMaxWidth(), textStyle = TextStyle(color = T.text, fontSize = 18.sp, fontFamily = fam), cursorBrush = SolidColor(Look.accent))
            }
            val pangram = tr("The quick brown fox jumps over the lazy dog", "Pijamalı hasta yağız şoföre çabucak güvendi")
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item { Text("ABCÇDEFGĞHIİJKLMNOÖPQRSŞTUÜVWXYZ\nabcçdefgğhıijklmnoöpqrsştuüvwxyz\n0123456789 .,;:!?&@#%()[]{}+-=*/€₺\$", color = T.text, fontSize = 20.sp, fontFamily = fam, lineHeight = 30.sp) }
                items(listOf(12, 16, 20, 28, 36, 48, 64)) { s ->
                    Column {
                        Text("$s", color = T.sub, fontSize = 11.sp)
                        Text(sample.ifBlank { pangram }, color = T.text, fontSize = s.sp, fontFamily = fam, lineHeight = (s * 1.25f).sp)
                    }
                }
                item { Column(Modifier.padding(bottom = 24.dp)) {
                    Text(pangram, color = T.text, fontSize = 22.sp, fontFamily = fam, fontWeight = FontWeight.Bold)
                    Text(pangram, color = T.text, fontSize = 22.sp, fontFamily = fam, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                } }
            }
        }
    }
}

/** A certificate (.cer .crt .der .pem .p7b): who it is for and from, the dates, the key and the fingerprints. */
@Composable
internal fun ExCertViewer(f: File, onClose: () -> Unit) {
    val lines by produceState<List<String>?>(null, f) { value = withContext(Dispatchers.IO) { runCatching { ExMore.certLines(f) }.getOrElse { listOf(tr("Could not read the certificate: ", "Sertifika okunamadı: ") + (it.message ?: it.javaClass.simpleName)) } } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            ExViewerTop(f.name, tr("Certificate", "Sertifika") + "  ·  " + exSize(f.length()), onClose)
            val l = lines
            if (l == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Reading…", "Okunuyor…"), color = T.sub) }
            else SelectionContainer { LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                items(l) { s ->
                    if (s.startsWith("# ")) Text(s.removePrefix("# "), color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
                    else Text(s, color = T.text, fontSize = 14.sp, fontFamily = if (s.count { it == ':' } > 8) FontFamily.Monospace else null)
                }
            } }
        }
    }
}

/** A SQLite database, read-only: its tables with their row counts, a table's rows (the first 500), and a box for a SELECT of your own. */
@Composable
internal fun ExDbViewer(f: File, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val db = remember(f) { runCatching { android.database.sqlite.SQLiteDatabase.openDatabase(f.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY or android.database.sqlite.SQLiteDatabase.NO_LOCALIZED_COLLATORS) }.getOrNull() }
    DisposableEffect(db) { onDispose { runCatching { db?.close() } } }
    val tables by produceState<List<Pair<String, Long>>?>(null, db) { value = withContext(Dispatchers.IO) { db?.let { d -> runCatching { ExMore.tables(d) }.getOrNull() } ?: emptyList() } }
    var table by remember(f) { mutableStateOf<String?>(null) }
    var sql by remember(f) { mutableStateOf("") }
    var result by remember(f) { mutableStateOf<ExMore.Table?>(null) }
    fun run(q: String) { val d = db ?: return; scope.launch { result = null; result = withContext(Dispatchers.IO) { ExMore.query(d, q) } } }
    Dialog(onDismissRequest = { if (table != null) { table = null; result = null } else onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            val t = table
            ExViewerTop(t ?: f.name, if (t == null) "SQLite  ·  " + exSize(f.length()) + (tables?.let { "  ·  ${it.size} " + tr("tables", "tablo") } ?: "") else f.name, { if (t != null) { table = null; result = null } else onClose() })
            if (db == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("The database could not be opened", "Veritabanı açılamadı"), color = T.sub) }; return@Column }
            if (t == null) {
                // the tables, then a query of your own
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(T.text.copy(alpha = .07f)).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                        if (sql.isEmpty()) Text("SELECT …", color = T.sub, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                        BasicTextField(sql, { sql = it }, Modifier.fillMaxWidth(), textStyle = TextStyle(color = T.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace), cursorBrush = SolidColor(Look.accent))
                    }
                    Box(Modifier.size(44.dp).clickable { if (sql.isNotBlank()) { table = "SQL"; run(sql) } }, contentAlignment = Alignment.Center) { PIcon("play", Look.accent, 22.dp) }
                }
                val l = tables
                if (l == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Reading…", "Okunuyor…"), color = T.sub) }
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(l) { (name, n) ->
                        Row(Modifier.fillMaxWidth().clickable { table = name; run("SELECT * FROM \"" + name.replace("\"", "\"\"") + "\"") }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("table", T.sub, 20.dp)
                            Text(name, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n >= 0) Text("$n", color = T.sub, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                val r = result
                when {
                    r == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Reading…", "Okunuyor…"), color = T.sub) }
                    r.error != null -> Text(r.error, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    else -> {
                        Text("${r.total} " + tr("rows", "satır") + if (r.total > r.rows.size) "  ·  " + tr("first ${r.rows.size}", "ilk ${r.rows.size}") else "", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                        // each column as wide as its longest cell (within limits); the table scrolls sideways as one
                        val widths = remember(r) { r.cols.indices.map { i -> (maxOf(r.cols[i].length, r.rows.take(60).maxOfOrNull { it[i].length } ?: 0).coerceIn(4, 32) * 8 + 16).dp } }
                        Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState())) {
                            LazyColumn(Modifier.width(widths.fold(0.dp) { a, b -> a + b } + 24.dp)) {
                                item {
                                    Row(Modifier.background(T.text.copy(alpha = .07f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        r.cols.forEachIndexed { i, c -> Text(c, Modifier.width(widths[i]), color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                                items(r.rows) { row ->
                                    Row(Modifier.border(0.5.dp, T.text.copy(alpha = .06f)).padding(horizontal = 12.dp, vertical = 7.dp)) {
                                        row.forEachIndexed { i, v -> Text(v, Modifier.width(widths[i]), color = if (v == "NULL") T.sub else T.text, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
