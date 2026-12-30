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

/** Where the WhatsApp run is: reading the pictures ([total] < 0, [done] pictures read), fetching the full ones in WhatsApp ([full]) or writing ([done] of [total]); [name] the last contact. */
class CtWaStep(val done: Int, val total: Int, val name: String = "", val state: Int = -1, val full: Boolean = false)

private class WaPic(val user: String, val bytes: ByteArray) {
    /** The shorter side in pixels: what tells the full picture (640) from the small one of the chat list (96). */
    val edge: Int by lazy {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o) }; minOf(o.outWidth, o.outHeight).coerceAtLeast(0)
    }
}
private const val WA_FULL = 400

private val waJid = Regex("^([0-9]{5,20})@(s\\.whatsapp\\.net|c\\.us|lid)")
/** The full pictures are kept under the plain number (905...jpg). */
private val waPlain = Regex("^([0-9]{7,16})\\.(jpe?g|j|webp|png)$")
internal val waApps = listOf("com.whatsapp", "com.whatsapp.w4b")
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
    val script = "exec 2>/dev/null; for d in $q; do [ -d \"\$d\" ] || continue; cd \"\$d\" || continue; for f in *; do [ -f \"\$f\" ] || continue; " +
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
            val low = name.lowercase(Locale.ROOT)
            val m = waJid.find(low); val user = m?.groupValues?.get(1) ?: waPlain.find(low)?.groupValues?.get(1) ?: continue
            val map = if (m?.groupValues?.get(2) == "lid") lids else into
            // of one chat's files the one with more pixels is the full picture, the other its thumbnail
            val p = WaPic(user, buf)
            if ((map[user]?.edge ?: -1) < p.edge) map[user] = p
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
internal fun waCopy(mode: Int, from: String, to: File): Boolean = runCatching {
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
internal fun waLinks(ctx: Context, mode: Int, base: String, people: MutableSet<String>): Pair<Map<String, String>, Map<String, Long>> {
    val dir = File(ctx.cacheDir, "wa_links").apply { deleteRecursively(); mkdirs() }
    val numbers = HashMap<String, String>(); val raws = HashMap<String, Long>()
    try {
        val db = File(dir, "wa.db")
        if (!waCopy(mode, "$base/databases/wa.db", db)) return numbers to raws
        waCopy(mode, "$base/databases/wa.db-wal", File(dir, "wa.db-wal"))
        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
            val cols = d.rawQuery("PRAGMA table_info(wa_contacts)", null).use { c -> buildSet { while (c.moveToNext()) add(c.getString(1).lowercase(Locale.ROOT)) } }
            if ("jid" !in cols) return numbers to raws
            val sel = listOf("jid", if ("number" in cols) "number" else "NULL", if ("raw_contact_id" in cols) "raw_contact_id" else "NULL", if ("is_whatsapp_user" in cols) "is_whatsapp_user" else "1").joinToString(",")
            d.rawQuery("SELECT $sel FROM wa_contacts", null).use { c ->
                while (c.moveToNext()) {
                    val m = waJid.find((c.getString(0) ?: continue).lowercase(Locale.ROOT)) ?: continue
                    val u = m.groupValues[1]
                    val num = ctIntl(c.getString(1) ?: "")
                    if (m.groupValues[2] == "lid" && num.length >= 7) numbers[u] = num
                    val rid = if (c.isNull(2)) 0L else c.getLong(2)
                    if (c.getInt(3) == 1 && m.groupValues[2] == "s.whatsapp.net") people += u
                    if (rid > 0) raws[u + "@" + m.groupValues[2]] = rid
                }
            }
        }
    } catch (_: Throwable) {
    } finally { dir.deleteRecursively() }
    return numbers to raws
}

/**
 * The full pictures. WhatsApp only fetches one when its owner's picture is opened, so the picture page of every person in [want] is opened
 * in turn as root, on a screen of its own that is never shown (on the real one where a phone does not allow that), and the file WhatsApp
 * then writes is taken as soon as it is whole. [got] gets each picture; the ones that never come (hidden or none) time out.
 */
private fun waFull(ctx: Context, mode: Int, pkg: String, base: String, want: List<Pair<String, Boolean>>, onStep: (Int) -> Unit, got: (String, ByteArray) -> Unit) {
    if (want.isEmpty()) return
    val acts = runCatching { ctx.packageManager.getPackageInfo(pkg, android.content.pm.PackageManager.GET_ACTIVITIES).activities }.getOrNull()?.map { it.name }.orEmpty()
    val page = acts.firstOrNull { it.endsWith(".ViewProfilePhoto") } ?: acts.firstOrNull { it.endsWith(".QuickContactActivity") } ?: return
    val reader = android.media.ImageReader.newInstance(720, 1280, android.graphics.PixelFormat.RGBA_8888, 2)
    val thread = android.os.HandlerThread("wa-pictures").apply { start() }
    reader.setOnImageAvailableListener({ r -> runCatching { r.acquireLatestImage()?.close() } }, android.os.Handler(thread.looper))
    val screen = if (android.os.Build.VERSION.SDK_INT < 26) null else runCatching {
        (ctx.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).createVirtualDisplay("Pulse", 720, 1280, 320, reader.surface, 0)
    }.getOrNull()
    var onMain = screen == null
    try {
        var at = 0
        while (at < want.size) {
            val side = if (onMain) "" else "--display ${screen!!.display.displayId}"
            // a few with a picture for sure come first: when none of them arrives on the hidden screen, the real one is used
            val part = if (onMain) want.drop(at) else if (at == 0) want.take(3) else want.drop(at)
            var came = 0
            val list = part.joinToString(" ") { (j, has) -> "$j/${if (has) 32 else 16}" }
            val am = if (android.os.Build.VERSION.SDK_INT >= 28) "cmd activity start-activity" else "am start"
            val script = "exec 2>/dev/null; B='$base'; M=/data/local/tmp/.pulse_wa; for e in $list; do j=\${e%/*}; n=\${e#*/}; u=\${j%@*}; touch \$M; sleep 0.05; " +
                "$am $side -f 0x10018000 -n '$pkg/$page' --es jid \"\$j\" >/dev/null; i=0; f=; while [ \$i -lt \$n ]; do sleep 0.25; i=\$((i+1)); " +
                "f=\$(find \"\$B/cache/Profile Pictures\" \"\$B/files/Profile Pictures\" -type f -size +0 -newer \$M | grep -v tmp | head -n 1); [ -n \"\$f\" ] && break; " +
                "if [ \$i -gt 7 ]; then f=\$(find \"\$B/files/Avatars\" -type f -size +12 -name \"\$u@*\" -newer \$M | head -n 1); [ -n \"\$f\" ] && break; fi; done; " +
                "if [ -n \"\$f\" ]; then s=0; k=0; while [ \$k -lt 12 ]; do t=\$(stat -c %s \"\$f\"); [ \"\$t\" = \"\$s\" ] && break; s=\$t; k=\$((k+1)); sleep 0.12; done; echo \"F \$s \$j\"; head -c \$s \"\$f\"; else echo \"N 0 \$j\"; fi; done; rm -f \$M; echo END"
            val p = runCatching { ProcessBuilder(Shell.rootArgs(script, mode)).start() }.getOrNull() ?: return
            runCatching { p.outputStream.close() }
            try {
                val inp = BufferedInputStream(p.inputStream, 1 shl 16); var n = 0
                while (true) {
                    val head = readLine(inp) ?: break
                    if (head == "END") break
                    val size = head.drop(2).substringBefore(' ').toIntOrNull() ?: break
                    val jid = head.drop(2).substringAfter(' ')
                    if (head.startsWith("F ")) {
                        val buf = ByteArray(size); var have = 0
                        while (have < size) { val r = inp.read(buf, have, size - have); if (r < 0) break; have += r }
                        if (have < size) break
                        came++; got(jid, buf)
                    }
                    onStep(at + ++n)
                }
            } finally { runCatching { p.destroy() } }
            if (!onMain && at == 0 && came == 0 && part.any { it.second }) { onMain = true; continue }
            at += part.size
        }
    } finally {
        runCatching { screen?.release() }; runCatching { reader.close() }; thread.quitSafely()
        // back from WhatsApp's page when the real screen was used
        if (onMain) runCatching { Shell.runRoot("am start -f 0x20000 -n '${ctx.packageName}/com.umutk.pulse.ContactsActivity'", mode) }
    }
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
 * Looks up WhatsApp's profile pictures for the contacts and puts them ready in the cache, without touching a contact yet. [who] 0: only contacts without a photo,
 * 1: only those that have one, 2: all. [progress] throwing stops the run. A query that fails on some phone must show an error, not close the app.
 */
internal fun ctWaFind(ctx: Context, who: Int, progress: (CtWaStep) -> Unit = {}): Pair<CtWaResult, List<CtWaPick>> =
    try { ctWaFindRun(ctx, who, progress) } catch (e: Throwable) { CtWaResult(error = "fail") to emptyList() }

/** Writes the chosen pictures onto their contacts; stopped half way, what was written stays and is counted. */
internal fun ctWaSave(ctx: Context, picks: List<CtWaPick>, progress: (CtWaStep) -> Unit = {}): CtWaResult {
    var added = 0; var replaced = 0; var failed = 0
    val log = ArrayList<Pair<String, Int>>()
    try {
        progress(CtWaStep(0, picks.size))
        val raws = ctWaRaws(ctx).first
        for (p in picks) {
            val to = raws[p.id].orEmpty()
            val ok = to.isNotEmpty() && runCatching { ctSetPhoto(ctx, to, p.file.readBytes()) }.getOrDefault(false)
            val st = if (!ok) 3 else if (p.had) 1 else 0
            when (st) { 0 -> added++; 1 -> replaced++; else -> failed++ }
            log += p.name to st
            progress(CtWaStep(log.size, picks.size, p.name, st))
        }
    } catch (e: Throwable) { if (log.isEmpty()) return CtWaResult(error = if (CtWaJob.stop) null else "fail") }
    return CtWaResult(picks.size, added, replaced, 0, failed, 0, names = log)
}

/** Contact -> the raw contacts a photo may go into (not another app's copy; the phone's own account first, a SIM last), and raw contact -> contact. */
private fun ctWaRaws(ctx: Context): Pair<Map<Long, List<Long>>, Map<Long, Long>> {
    class Raw(val id: Long, val type: String)
    val raws = HashMap<Long, MutableList<Raw>>(); val rawToContact = HashMap<Long, Long>()
    ctx.contentResolver.query(CC.RawContacts.CONTENT_URI, arrayOf(CC.RawContacts._ID, CC.RawContacts.CONTACT_ID, CC.RawContacts.ACCOUNT_TYPE),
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
    return raws.mapValues { (_, l) -> l.sortedBy { rank(it.type) }.map { it.id } } to rawToContact
}

private fun ctWaFindRun(ctx: Context, who: Int, progress: (CtWaStep) -> Unit): Pair<CtWaResult, List<CtWaPick>> {
    fun err(e: String) = CtWaResult(error = e) to emptyList<CtWaPick>()
    val apps = waApps.filter { runCatching { ctx.packageManager.getPackageInfo(it, 0) }.isSuccess }
    if (apps.isEmpty()) return err("whatsapp")
    if (Shell.root != true && !Shell.detectRoot()) return err("root")

    val pics = HashMap<String, WaPic>(); val lidPics = HashMap<String, WaPic>()
    val lidNumbers = HashMap<String, String>(); val waRaw = HashMap<String, Long>()
    val people = HashSet<String>(); class Where(val pkg: String, val mode: Int, val base: String, val people: Set<String>); val places = ArrayList<Where>()
    for (pkg in apps) {
        val (mode, base) = Shell.rootSee(Shell.dataPaths(pkg)) ?: continue
        var read = 0
        waReadDir(mode, listOf("$base/files/Avatars", "$base/cache/Profile Pictures", "$base/files/Profile Pictures"), pics, lidPics) { read++; if (read % 5 == 0) progress(CtWaStep(read, -1)) }
        val own = HashSet<String>()
        val (n, r) = waLinks(ctx, mode, base, own); people += own; places += Where(pkg, mode, base, own)
        lidNumbers.putAll(n); waRaw.putAll(r)
    }
    // @lid chats carry no number: wa.db's number for them, when it has one
    for ((lid, p) in lidPics) { val num = lidNumbers[lid] ?: continue; if ((pics[num]?.edge ?: -1) < p.edge) pics[num] = WaPic(num, p.bytes) }
    val lidRawPics = lidPics.filterKeys { it !in lidNumbers }.mapNotNull { (u, p) -> waRaw["$u@lid"]?.let { it to p } }.toMap()
    val found = pics.size + lidPics.size
    if (found == 0 && people.isEmpty()) return err("none")

    // numbers keyed by their last 9 digits; a match must also end the same way (national 0... numbers against 90...)
    val byTail = HashMap<String, MutableList<String>>()
    for (u in pics.keys + people) byTail.getOrPut(u.takeLast(9)) { ArrayList() }.add(u)
    fun match(number: String): String? {
        val d = ctIntl(number); if (d.length < 7) return null
        val bare = d.trimStart('0')
        return byTail[d.takeLast(9)]?.firstOrNull { it == d || it.endsWith(bare) || bare.endsWith(it) }
    }

    val r = ctx.contentResolver
    val hasPhoto = HashMap<Long, Boolean>(); val oldPhoto = HashMap<Long, String>()
    r.query(CC.Contacts.CONTENT_URI, arrayOf(CC.Contacts._ID, CC.Contacts.PHOTO_ID, CC.Contacts.PHOTO_THUMBNAIL_URI), null, null, null)?.use { c ->
        while (c.moveToNext()) { val id = c.getLong(0); val had = !c.isNull(1) && c.getLong(1) > 0; hasPhoto[id] = had; if (had) c.getString(2)?.let { oldPhoto[id] = it } }
    }
    val rawToContact = ctWaRaws(ctx).second

    // contact -> picture: phone numbers first, then WhatsApp's own link to the contact
    val plan = LinkedHashMap<Long, WaPic>(); val used = HashSet<String>()
    r.query(Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.NORMALIZED_NUMBER, Phone.NUMBER), null, null, "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC")?.use { c ->
        while (c.moveToNext()) {
            val cid = c.getLong(0); if (cid in plan) continue
            val u = match(c.getString(1) ?: "") ?: match(c.getString(2) ?: "") ?: continue
            plan[cid] = pics[u] ?: WaPic(u, ByteArray(0)); used += u
        }
    }
    for ((jid, rid) in waRaw) {
        val cid = rawToContact[rid] ?: continue; if (cid in plan) continue
        val p = if (jid.endsWith("@lid")) lidPics[jid.substringBefore('@')] else pics[jid.substringBefore('@')]
        if (p != null) { plan[cid] = p; used += p.user }
    }
    for ((rid, p) in lidRawPics) { val cid = rawToContact[rid] ?: continue; if (cid !in plan) { plan[cid] = p; used += p.user } }
    fun wanted(cid: Long) = when (who) { 0 -> hasPhoto[cid] != true; 1 -> hasPhoto[cid] == true; else -> true }
    val unmatched = (pics.keys + lidPics.keys.filter { it !in lidNumbers }).count { it !in used }

    val names = HashMap<Long, String>()
    r.query(CC.Contacts.CONTENT_URI, arrayOf(CC.Contacts._ID, CC.Contacts.DISPLAY_NAME_PRIMARY), null, null, null)?.use { c ->
        while (c.moveToNext()) names[c.getLong(0)] = c.getString(1) ?: ""
    }
    // the small pictures (and the people WhatsApp has no picture of yet) are fetched in full, only for contacts that will get one
    for (w in places) {
        val need = plan.filter { (cid, p) -> p.edge < WA_FULL && wanted(cid) }.values.distinctBy { it.user }
            .mapNotNull { p -> (if (p.user in w.people || p.user in pics) p.user + "@s.whatsapp.net" else if (p.user in lidPics) p.user + "@lid" else null)?.let { it to (p.edge > 0) } }.sortedByDescending { it.second }
        if (need.isEmpty()) continue
        progress(CtWaStep(0, need.size, full = true))
        waFull(ctx, w.mode, w.pkg, w.base, need, { progress(CtWaStep(it, need.size, full = true)) }) { jid, b ->
            val np = WaPic(jid.substringBefore('@'), b)
            for ((cid, o) in plan.entries.map { it.key to it.value }) if (o.user == np.user && np.edge > o.edge) plan[cid] = np
        }
    }
    val kept = if (who == 0) plan.keys.count { hasPhoto[it] == true } else 0
    val todo = plan.filter { (cid, p) -> wanted(cid) && p.edge > 0 }
    val dir = CtWaJob.dir(ctx).apply { deleteRecursively(); mkdirs() }
    val out = ArrayList<CtWaPick>(); var failed = 0
    progress(CtWaStep(0, todo.size))
    for ((cid, pic) in todo) {
        val jpeg = waPhotoJpeg(pic.bytes)
        if (jpeg == null) failed++ else {
            val f = File(dir, "$cid.jpg").apply { writeBytes(jpeg) }; val small = File(dir, "${cid}t.jpg"); CtWaJob.thumb(jpeg, small)
            out += CtWaPick(cid, names[cid].orEmpty().ifBlank { "+" + pic.user }, hasPhoto[cid] == true, oldPhoto[cid], f, small)
        }
        progress(CtWaStep(out.size + failed, todo.size))
    }
    return CtWaResult(found, 0, 0, kept, failed, unmatched) to out.sortedBy { it.name.lowercase() }
}
