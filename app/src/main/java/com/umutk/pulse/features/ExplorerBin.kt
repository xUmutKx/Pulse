package com.umutk.pulse.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** What a program or library file holds, read without running it: header facts, the libraries it needs, the names it gives and asks for, the text inside, the hex. */
internal class BinData(
    val kind: String, val facts: List<Pair<String, String>>, val needed: List<String>,
    val exports: List<String>, val imports: List<String>, val strings: List<String>, val hex: List<String>, val classes: List<String>)

private fun machineName(m: Int) = when (m) {
    3 -> "x86 (32-bit)"; 40 -> "ARM (32-bit, armeabi-v7a)"; 62 -> "x86-64"; 183 -> "AArch64 (arm64-v8a)"; 243 -> "RISC-V"; 8 -> "MIPS"; 20 -> "PowerPC"; 21 -> "PowerPC 64"; 94 -> "Xtensa"
    else -> "machine $m"
}

/** An ELF file (.so, programs): the class, the CPU, the type, the entry, the libraries it needs, the names it exports and imports. Null when it is not one. */
private fun parseElf(b: ByteArray): BinData? {
    if (b.size < 64 || b[0] != 0x7f.toByte() || b[1] != 'E'.code.toByte() || b[2] != 'L'.code.toByte() || b[3] != 'F'.code.toByte()) return null
    val is64 = b[4].toInt() == 2
    val bb = ByteBuffer.wrap(b).order(if (b[5].toInt() == 2) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN)
    fun u16(o: Int) = if (o + 2 <= b.size) bb.getShort(o).toInt() and 0xffff else 0
    fun u32(o: Int) = if (o + 4 <= b.size) bb.getInt(o).toLong() and 0xffffffffL else 0L
    fun u64(o: Int) = if (o + 8 <= b.size) bb.getLong(o) else 0L
    fun word(o: Int) = if (is64) u64(o) else u32(o)
    val type = u16(16); val machine = u16(18)
    val entry = word(24)
    val shoff = if (is64) u64(40) else u32(32)
    val shentsize = if (is64) u16(58) else u16(46)
    val shnum = if (is64) u16(60) else u16(48)
    val facts = ArrayList<Pair<String, String>>()
    facts += tr("Class", "Sınıf") to (if (is64) "ELF64" else "ELF32") + (if (b[5].toInt() == 2) " big-endian" else "")
    facts += tr("CPU", "İşlemci") to machineName(machine)
    facts += tr("Type", "Tür") to when (type) { 1 -> tr("Object file", "Nesne dosyası"); 2 -> tr("Program", "Program"); 3 -> tr("Shared library / PIE program", "Paylaşılan kütüphane / PIE program"); 4 -> "Core"; else -> "$type" }
    facts += tr("Entry point", "Giriş noktası") to "0x" + java.lang.Long.toHexString(entry)
    val needed = ArrayList<String>(); val exports = ArrayList<String>(); val imports = ArrayList<String>()
    var soname = ""; var rpath = ""
    runCatching {
        if (shoff > 0 && shentsize >= 40 && shnum in 1..4096 && shoff + shnum.toLong() * shentsize <= b.size) {
            class Sec(val type: Long, val off: Long, val size: Long, val link: Int, val entsize: Long)
            val secs = (0 until shnum).map { i ->
                val h = (shoff + i.toLong() * shentsize).toInt()
                if (is64) Sec(u32(h + 4), u64(h + 24), u64(h + 32), u32(h + 40).toInt(), u64(h + 56))
                else Sec(u32(h + 4), u32(h + 16), u32(h + 20), u32(h + 24).toInt(), u32(h + 36))
            }
            fun cstr(strOff: Long, at: Long): String {
                var p = (strOff + at).toInt(); val s = p
                if (p < 0 || p >= b.size) return ""
                while (p < b.size && b[p].toInt() != 0 && p - s < 600) p++
                return String(b, s, p - s, Charsets.UTF_8)
            }
            for (s in secs) {
                if (s.off + s.size > b.size) continue
                if (s.type == 6L) {   // SHT_DYNAMIC
                    val str = secs.getOrNull(s.link) ?: continue
                    val step = if (is64) 16 else 8
                    var o = s.off
                    while (o + step <= s.off + s.size) {
                        val tag = word(o.toInt()); val v = word(o.toInt() + (if (is64) 8 else 4))
                        if (tag == 0L) break
                        when (tag) { 1L -> needed += cstr(str.off, v); 14L -> soname = cstr(str.off, v); 15L, 29L -> rpath = cstr(str.off, v) }
                        o += step
                    }
                } else if (s.type == 11L) {   // SHT_DYNSYM
                    val str = secs.getOrNull(s.link) ?: continue
                    val step = if (is64) 24 else 16
                    var o = s.off + step
                    while (o + step <= s.off + s.size && exports.size + imports.size < 20000) {
                        val oi = o.toInt()
                        val nameIdx = u32(oi)
                        val info = if (is64) b[oi + 4].toInt() and 0xff else b[oi + 12].toInt() and 0xff
                        val shndx = if (is64) u16(oi + 6) else u16(oi + 14)
                        val nm = cstr(str.off, nameIdx)
                        if (nm.isNotEmpty()) {
                            val kind = when (info and 0xf) { 1 -> "obj"; 2 -> "func"; 6 -> "tls"; else -> "" }
                            val line = if (kind.isEmpty()) nm else "$nm  [$kind]"
                            if (shndx == 0) imports += line else if ((info shr 4) in 1..2) exports += line
                        }
                        o += step
                    }
                }
            }
        }
    }
    if (soname.isNotEmpty()) facts += "SONAME" to soname
    if (rpath.isNotEmpty()) facts += "RUNPATH" to rpath
    return BinData("elf", facts, needed, exports, imports, emptyList(), emptyList(), emptyList())
}

private fun binData(f: File): BinData {
    val full = f.length() <= 48L * 1024 * 1024
    val bytes = runCatching { f.inputStream().use { it.readNBytesCompat(if (full) f.length().toInt() else 8 * 1024 * 1024) } }.getOrDefault(ByteArray(0))
    fun le(o: Int): Long = if (o + 4 <= bytes.size) ((bytes[o].toLong() and 0xff) or ((bytes[o + 1].toLong() and 0xff) shl 8) or ((bytes[o + 2].toLong() and 0xff) shl 16) or ((bytes[o + 3].toLong() and 0xff) shl 24)) else 0L
    val base = parseElf(bytes)
    val facts = ArrayList<Pair<String, String>>(); facts += tr("File", "Dosya") to f.name; facts += tr("Size", "Boyut") to exSize(f.length())
    var kind = "bin"
    if (base != null) { facts += base.facts; kind = "elf" }
    else if (bytes.size >= 8 && String(bytes, 0, 4, Charsets.US_ASCII) == "dex\n") {
        kind = "dex"
        facts += "Dalvik (dex)" to String(bytes, 4, 3, Charsets.US_ASCII)
        facts += tr("Strings", "Metin") to le(56).toString(); facts += tr("Types", "Tür") to le(64).toString(); facts += tr("Prototypes", "Prototip") to le(72).toString()
        facts += tr("Fields", "Alan") to le(80).toString(); facts += tr("Methods", "Metot") to le(88).toString(); facts += tr("Classes", "Sınıf") to le(96).toString()
    } else if (bytes.size >= 8 && bytes[0] == 0xCA.toByte() && bytes[1] == 0xFE.toByte() && bytes[2] == 0xBA.toByte() && bytes[3] == 0xBE.toByte()) {
        kind = "class"
        val major = ((bytes[6].toInt() and 0xff) shl 8) or (bytes[7].toInt() and 0xff)
        facts += tr("Java class", "Java sınıfı") to "Java ${major - 44} (version $major)"
    }
    // the readable text inside (up to 4000 runs, each with its offset)
    val strings = ArrayList<String>(); val run = StringBuilder(); var start = 0
    for (i in bytes.indices) {
        val c = bytes[i].toInt() and 0xff
        if (c in 0x20..0x7e) { if (run.isEmpty()) start = i; run.append(c.toChar()) }
        else { if (run.length >= 4 && strings.size < 4000) strings += "%08x  %s".format(start, run.toString().take(300)); run.setLength(0) }
    }
    val hex = ArrayList<String>(); val n = minOf(bytes.size, 16 * 1024)
    var i = 0
    while (i < n) {
        val end = minOf(i + 16, n)
        val h = (i until end).joinToString(" ") { "%02x".format(bytes[it].toInt() and 0xff) }
        val a = (i until end).joinToString("") { val c = bytes[it].toInt() and 0xff; if (c in 0x20..0x7e) c.toChar().toString() else "." }
        hex += "%08x  %-47s  %s".format(i, h, a); i = end
    }
    // what is inside by name: classes and their members (DEX, .NET), or the exports of a Windows DLL
    val code = if (full && (kind == "dex" || (bytes.size > 2 && bytes[0] == 'M'.code.toByte() && bytes[1] == 'Z'.code.toByte()))) runCatching { CodeDump.read(f) }.getOrNull() else null
    val classes = ArrayList<String>()
    code?.types?.forEach { t ->
        classes += (if (t.space.isEmpty()) t.name else t.space + "." + t.name) + (if (t.base.isEmpty() || t.base == "Object") "" else " : " + t.base)
        t.members.forEach { classes += "    $it" }
    }
    if (code != null && kind == "bin") { kind = "dll"; facts += "DLL" to code.what }
    return BinData(kind, facts, base?.needed.orEmpty(), base?.exports ?: code?.exports.orEmpty(), base?.imports.orEmpty(), strings, hex, classes)
}

private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream(minOf(max, 1 shl 20)); val buf = ByteArray(64 * 1024); var left = max
    while (left > 0) { val r = read(buf, 0, minOf(buf.size, left)); if (r <= 0) break; out.write(buf, 0, r); left -= r }
    return out.toByteArray()
}

/** The viewer of a program, library or other binary file: tabs for what it is, what it needs and gives, the text inside, the hex. */
@Composable
internal fun ExBinViewer(f: File, onClose: () -> Unit) {
    val data by produceState<BinData?>(null, f) { value = withContext(Dispatchers.IO) { binData(f) } }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("back", T.text, 22.dp, Modifier.clickable { onClose() }.padding(4.dp))
                Text(f.name, Modifier.weight(1f).padding(start = 8.dp), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val d = data
            if (d == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Reading…", "Okunuyor…"), color = T.sub) }; return@Column }
            val tabs = buildList {
                add("info" to tr("Info", "Bilgi"))
                if (d.needed.isNotEmpty()) add("needed" to tr("Needs", "Gerekir") + " ${d.needed.size}")
                if (d.exports.isNotEmpty()) add("exports" to tr("Exports", "Verir") + " ${d.exports.size}")
                if (d.imports.isNotEmpty()) add("imports" to tr("Imports", "İster") + " ${d.imports.size}")
                if (d.classes.isNotEmpty()) add("classes" to tr("Classes", "Sınıflar") + " ${d.classes.count { !it.startsWith(' ') }}")
                add("strings" to tr("Text", "Metin") + " ${d.strings.size}")
                add("hex" to "Hex")
            }
            var tab by remember { mutableIntStateOf(0) }
            androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tabs.size) { i ->
                    val on = i == tab
                    Text(tabs[i].second, Modifier.clip(RoundedCornerShape(if (T.id == "win95") 0.dp else 8.dp)).background(if (on) Look.accent.copy(alpha = .22f) else T.panel).clickable { tab = i }.padding(horizontal = 12.dp, vertical = 7.dp),
                        color = if (on) Look.accent else T.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            val mono = FontFamily.Monospace
            val key = tabs.getOrNull(tab)?.first ?: "info"
            SelectionContainer {
                when (key) {
                    "info" -> LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(d.facts) { (k, v) ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.id == "win95") 0.dp else 10.dp)).background(T.panel).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(k, color = T.sub, fontSize = 11.sp)
                                Text(v, color = T.text, fontSize = 14.sp, fontFamily = mono)
                            }
                        }
                    }
                    else -> {
                        val lines = when (key) { "needed" -> d.needed; "exports" -> d.exports; "imports" -> d.imports; "classes" -> d.classes; "strings" -> d.strings; else -> d.hex }
                        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            items(lines) { l -> Text(l, color = T.text, fontSize = 12.sp, fontFamily = mono, maxLines = if (key == "hex") 1 else 3) }
                        }
                    }
                }
            }
        }
    }
}
