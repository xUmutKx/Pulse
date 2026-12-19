package com.umutk.pulse

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.ContactsContract as CC
import android.provider.ContactsContract.CommonDataKinds.Phone
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.Locale

// Pulse Contacts: WhatsApp profile pictures as contact photos (root). WhatsApp keeps the pictures it has seen in its own data folder,
// one file per chat id (files/Avatars/<number>@s.whatsapp.net.j, older builds cache/Profile Pictures/...). They are read as root,
// matched to contacts by phone number (and by WhatsApp's own link to the phone's contact where wa.db has it) and written as the photo.

class CtWaResult(
    val found: Int = 0,          // pictures read from WhatsApp
    val added: Int = 0,          // contacts that had no photo and got one
    val replaced: Int = 0,       // contacts whose photo was replaced
    val kept: Int = 0,           // matched contacts left alone because they already had a photo
    val failed: Int = 0,         // matched, but the picture did not decode or the write was refused
    val unmatched: Int = 0,      // pictures of numbers that are not in the contacts
    val error: String? = null,   // "root", "whatsapp", "none" or a short reason
    val names: List<Pair<String, Int>> = emptyList(), // contact name -> 0 added, 1 replaced, 2 kept, 3 failed
)

/** Where the WhatsApp run is: reading the pictures ([total] < 0, [done] pictures read) or writing ([done] of [total]); [name] the last contact. */
class CtWaStep(val done: Int, val total: Int, val name: String = "", val state: Int = -1)

private class WaPic(val user: String, val bytes: ByteArray)

private val waJid = Regex("^([0-9]{5,20})@(s\\.whatsapp\\.net|c\\.us|lid)")
private val waApps = listOf("com.whatsapp", "com.whatsapp.w4b")
/** Accounts that are other apps' copies of a contact, never the place for a photo. */
private val ctMessengerAccounts = listOf("whatsapp", "telegram", "signal", "thoughtcrime", "viber", "beeper", "tachyon", "skype")

private fun digits(s: String?): String = s?.filter { it in '0'..'9' } ?: ""

/** International form without + or 00; a national number keeps its leading 0 (matched by ending later). */
private fun ctIntl(n: String): String { val d = digits(n); return if (d.startsWith("00")) d.drop(2) else d }

/**
 * Streams every chat picture file of [dirs] out of su in one run: "F <size> <name>\n" + bytes, then "END".
 * Each file is read whole, groups (@g.us) and anything over 4 MB are skipped.
 */
private fun waReadDir(mode: Int, dirs: List<String>, into: HashMap<String, WaPic>, lids: HashMap<String, WaPic>, onRead: () -> Unit = {}) {
    val q = dirs.joinToString(" ") { "'" + it.replace("'", "'\\''") + "'" }
    val script = "exec 2>/dev/null; for d in $q; do [ -d \"\$d\" ] || continue; cd \"\$d\" || continue; for f in *@*; do [ -f \"\$f\" ] || continue; " +
        "s=\$(stat -c %s \"\$f\" || wc -c < \"\$f\"); [ \"\$s\" -gt 0 ] && [ \"\$s\" -lt 4000000 ] || continue; echo \"F \$s \$f\"; cat \"\$f\"; done; done; echo END"
    val p = runCatching { ProcessBuilder(Shell.rootArgs(script, mode)).start() }.getOrNull() ?: return
    runCatching { p.outputStream.close() }
    try {
        val inp = BufferedInputStream(p.inputStream, 1 shl 16)
        while (true) {
            val head = readLine(inp) ?: break
            if (head == "END") break
            if (!head.startsWith("F ")) continue
            val size = head.substring(2).substringBefore(' ').toIntOrNull() ?: break
            val name = head.substring(2).substringAfter(' ')
            val buf = ByteArray(size); var got = 0
            while (got < size) { val r = inp.read(buf, got, size - got); if (r < 0) break; got += r }
            if (got < size) break
            onRead()
            val m = waJid.find(name.lowercase(Locale.ROOT)) ?: continue
            val user = m.groupValues[1]
            val map = if (m.groupValues[2] == "lid") lids else into
            // the bigger file of one chat is the full picture (.j), the smaller one its thumbnail
            if ((map[user]?.bytes?.size ?: -1) < size) map[user] = WaPic(user, buf)
        }
    } finally { runCatching { p.destroy() } }
}

private fun readLine(inp: InputStream): String? {
    val sb = StringBuilder()
    while (true) {
        val c = inp.read()
        if (c < 0) return if (sb.isEmpty()) null else sb.toString()
        if (c == '\n'.code) return sb.toString()
        sb.append(c.toChar())
        if (sb.length > 512) return sb.toString()
    }
}

/** Copies one file out of WhatsApp's folder through su into [to] (written by this app, so it is ours to open). */
private fun waCopy(mode: Int, from: String, to: File): Boolean = runCatching {
    val p = ProcessBuilder(Shell.rootArgs("exec 2>/dev/null; [ -f '$from' ] && cat '$from'", mode)).start()
    runCatching { p.outputStream.close() }
    to.outputStream().use { p.inputStream.copyTo(it) }
    p.waitFor()
    to.length() > 0
}.getOrDefault(false)

/**
 * WhatsApp's contact table: chat id user -> phone digits (for @lid ids, which carry no number) and -> the phone's raw contact id it linked.
 * Read from a copy of wa.db; columns are looked up by name, so a missing one only drops that link.
 */
private fun waLinks(ctx: Context, mode: Int, base: String): Pair<Map<String, String>, Map<String, Long>> {
    val dir = File(ctx.cacheDir, "wa_links").apply { deleteRecursively(); mkdirs() }
    val numbers = HashMap<String, String>(); val raws = HashMap<String, Long>()
    try {
        val db = File(dir, "wa.db")
        if (!waCopy(mode, "$base/databases/wa.db", db)) return numbers to raws
        waCopy(mode, "$base/databases/wa.db-wal", File(dir, "wa.db-wal"))
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
            val cols = d.rawQuery("PRAGMA table_info(wa_contacts)", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(1).lowercase(Locale.ROOT)) } }
            if ("jid" !in cols) return numbers to raws
            val sel = listOf("jid", if ("number" in cols) "number" else "NULL", if ("raw_contact_id" in cols) "raw_contact_id" else "NULL").joinToString(",")
            d.rawQuery("SELECT $sel FROM wa_contacts", null).use { c ->
                while (c.moveToNext()) {
                    val m = waJid.find((c.getString(0) ?: continue).lowercase(Locale.ROOT)) ?: continue
                    val u = m.groupValues[1]
                    val num = ctIntl(c.getString(1) ?: "")
                    if (m.groupValues[2] == "lid" && num.length >= 7) numbers[u] = num
                    val rid = if (c.isNull(2)) 0L else c.getLong(2)
                    if (rid > 0) raws[u + "@" + m.groupValues[2]] = rid
                }
            }
        }
    } catch (_: Throwable) {
    } finally { dir.deleteRecursively() }
    return numbers to raws
}

/** Square, longest edge 720 px, JPEG; null when the bytes are not a picture. */
private fun waPhotoJpeg(b: ByteArray): ByteArray? = runCatching {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(b, 0, b.size, o)
    if (o.outWidth <= 0) return@runCatching null
    var s = 1; while (minOf(o.outWidth, o.outHeight) / s > 1440) s *= 2
    val bm = BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s }) ?: return@runCatching null
    val sq = ctSquare(bm)
    val out = if (sq.width > 720) Bitmap.createScaledBitmap(sq, 720, 720, true) else sq
    ctJpeg(out)
}.getOrNull()

/** Is WhatsApp (or WhatsApp Business) on the phone. */
internal fun ctWaInstalled(ctx: Context): Boolean = waApps.any { runCatching { ctx.packageManager.getPackageInfo(it, 0) }.isSuccess }

/**
 * Puts WhatsApp profile pictures on the matching contacts. [replace] false: only contacts without a photo get one;
 * true: matched contacts get WhatsApp's picture even when they had a photo. [progress] gets (done, total) while writing.
 */
/** A query that fails on some phone must show an error, not close the app. */
internal fun ctWaPhotos(ctx: Context, replace: Boolean, progress: (CtWaStep) -> Unit = {}): CtWaResult =
    try { ctWaPhotosRun(ctx, replace, progress) } catch (e: Throwable) { CtWaResult(error = "fail") }

private fun ctWaPhotosRun(ctx: Context, replace: Boolean, progress: (CtWaStep) -> Unit): CtWaResult {
    val apps = waApps.filter { runCatching { ctx.packageManager.getPackageInfo(it, 0) }.isSuccess }
    if (apps.isEmpty()) return CtWaResult(error = "whatsapp")
    if (Shell.root != true && !Shell.detectRoot()) return CtWaResult(error = "root")

    val pics = HashMap<String, WaPic>(); val lidPics = HashMap<String, WaPic>()
    val lidNumbers = HashMap<String, String>(); val waRaw = HashMap<String, Long>()
    for (pkg in apps) {
        val (mode, base) = Shell.rootSee(Shell.dataPaths(pkg)) ?: continue
        var read = 0
        waReadDir(mode, listOf("$base/files/Avatars", "$base/cache/Profile Pictures", "$base/files/Profile Pictures"), pics, lidPics) { read++; if (read % 5 == 0) progress(CtWaStep(read, -1)) }
        val (n, r) = waLinks(ctx, mode, base)
        lidNumbers.putAll(n); waRaw.putAll(r)
    }
    // @lid chats carry no number: wa.db's number for them, when it has one
    for ((lid, p) in lidPics) { val num = lidNumbers[lid] ?: continue; if ((pics[num]?.bytes?.size ?: -1) < p.bytes.size) pics[num] = WaPic(num, p.bytes) }
    val lidRawPics = lidPics.filterKeys { it !in lidNumbers }.mapNotNull { (u, p) -> waRaw["$u@lid"]?.let { it to p } }.toMap()
    val found = pics.size + lidPics.size
    if (found == 0) return CtWaResult(error = "none")

    // numbers keyed by their last 9 digits; a match must also end the same way (national 0... numbers against 90...)
    val byTail = HashMap<String, MutableList<String>>()
    for (u in pics.keys) byTail.getOrPut(u.takeLast(9)) { ArrayList() }.add(u)
    fun match(number: String): String? {
        val d = ctIntl(number); if (d.length < 7) return null
        val bare = d.trimStart('0')
        return byTail[d.takeLast(9)]?.firstOrNull { it == d || it.endsWith(bare) || bare.endsWith(it) }
    }

    val r = ctx.contentResolver
    val hasPhoto = HashMap<Long, Boolean>()
    r.query(CC.Contacts.CONTENT_URI, arrayOf(CC.Contacts._ID, CC.Contacts.PHOTO_ID), null, null, null)?.use { c ->
        while (c.moveToNext()) hasPhoto[c.getLong(0)] = !c.isNull(1) && c.getLong(1) > 0
    }
    // raw contacts a photo may go into: not another app's copy, not read-only; the phone's own account first, a SIM last
    class Raw(val id: Long, val type: String)
    val raws = HashMap<Long, MutableList<Raw>>(); val rawToContact = HashMap<Long, Long>()
    r.query(CC.RawContacts.CONTENT_URI, arrayOf(CC.RawContacts._ID, CC.RawContacts.CONTACT_ID, CC.RawContacts.ACCOUNT_TYPE),
        "${CC.RawContacts.DELETED}=0", null, null)?.use { c ->
        while (c.moveToNext()) {
            val id = c.getLong(0); val cid = c.getLong(1); val t = (c.getString(2) ?: "").lowercase(Locale.ROOT)
            rawToContact[id] = cid
            // (RAW_CONTACT_IS_READ_ONLY is a column of the data view, not of raw contacts: asking raw contacts for it crashed with "Invalid column")
            if (ctMessengerAccounts.any { t.contains(it) }) continue
            raws.getOrPut(cid) { ArrayList() }.add(Raw(id, t))
        }
    }
    val local = ctLocalAccount(ctx)?.first?.lowercase(Locale.ROOT)
    fun rank(t: String) = when { local != null && t == local -> 0; t.isEmpty() -> 1; t == "com.google" -> 2; t.contains("sim") -> 9; else -> 5 }

    // contact -> picture: phone numbers first, then WhatsApp's own link to the contact
    val plan = LinkedHashMap<Long, WaPic>(); val used = HashSet<String>()
    r.query(Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.NORMALIZED_NUMBER, Phone.NUMBER), null, null, "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC")?.use { c ->
        while (c.moveToNext()) {
            val cid = c.getLong(0); if (cid in plan) continue
            val u = match(c.getString(1) ?: "") ?: match(c.getString(2) ?: "") ?: continue
            plan[cid] = pics[u]!!; used += u
        }
    }
    for ((jid, rid) in waRaw) {
        val cid = rawToContact[rid] ?: continue; if (cid in plan) continue
        val p = if (jid.endsWith("@lid")) lidPics[jid.substringBefore('@')] else pics[jid.substringBefore('@')]
        if (p != null) { plan[cid] = p; used += p.user }
    }
    for ((rid, p) in lidRawPics) { val cid = rawToContact[rid] ?: continue; if (cid !in plan) { plan[cid] = p; used += p.user } }
    val unmatched = (pics.keys + lidPics.keys.filter { it !in lidNumbers }).count { it !in used }

    val names = HashMap<Long, String>()
    r.query(CC.Contacts.CONTENT_URI, arrayOf(CC.Contacts._ID, CC.Contacts.DISPLAY_NAME_PRIMARY), null, null, null)?.use { c ->
        while (c.moveToNext()) names[c.getLong(0)] = c.getString(1) ?: ""
    }
    var added = 0; var replaced = 0; var kept = 0; var failed = 0; var done = 0
    val log = ArrayList<Pair<String, Int>>()
    progress(CtWaStep(0, plan.size))
    for ((cid, pic) in plan) {
        val had = hasPhoto[cid] == true
        val st = when {
            had && !replace -> 2
            else -> {
                val targets = raws[cid]?.sortedBy { rank(it.type) }?.map { it.id }
                val jpeg = if (targets.isNullOrEmpty()) null else waPhotoJpeg(pic.bytes)
                if (jpeg == null || !runCatching { ctSetPhoto(ctx, targets!!, jpeg) }.getOrDefault(false)) 3 else if (had) 1 else 0
            }
        }
        when (st) { 0 -> added++; 1 -> replaced++; 2 -> kept++; else -> failed++ }
        val n = names[cid].orEmpty().ifBlank { "+" + pic.user }
        log += n to st
        progress(CtWaStep(++done, plan.size, n, st))
    }
    return CtWaResult(found, added, replaced, kept, failed, unmatched, names = log)
}
