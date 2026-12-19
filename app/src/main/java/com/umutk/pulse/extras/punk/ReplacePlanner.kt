package com.umutk.pulse.extras.punk

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The replacement planner: the installed apps are looked at, and for each one that has a free and open-source stand-in the store suggests it
 * (one tap opens that app's page here, where it is installed from F-Droid or its own release page).
 */
internal object ReplacePlanner {
    class Alt(val pkg: String, val name: String)
    class Match(val pkg: String, val label: String, val alts: List<Alt>, val trackers: Int = 0, val monthly: Double = 0.0)

    private fun a(pkg: String, name: String) = Alt(pkg, name)
    private val fossify = { n: String, p: String -> a("org.fossify.$p", "Fossify $n") }

    /** an installed package -> its free alternatives, best first */
    private val MAP: Map<List<String>, List<Alt>> = mapOf(
        listOf("com.google.android.gm") to listOf(a("eu.faircode.email", "FairEmail"), a("net.thunderbird.android", "Thunderbird")),
        listOf("com.google.android.apps.maps", "com.here.app.maps") to listOf(a("app.organicmaps", "Organic Maps"), a("net.osmand.plus", "OsmAnd")),
        listOf("com.android.chrome", "com.sec.android.app.sbrowser", "com.microsoft.emmx", "com.opera.browser") to listOf(a("org.mozilla.fennec_fdroid", "Fennec"), a("us.spotco.fennec_dir", "Mull")),
        listOf("com.google.android.youtube", "app.revanced.android.youtube") to listOf(a("org.schabi.newpipe", "NewPipe"), a("com.github.libretube", "LibreTube")),
        listOf("com.google.android.apps.youtube.music", "com.spotify.music", "com.samsung.android.app.music", "com.google.android.music") to listOf(a("org.oxycblt.auxio", "Auxio"), a("org.schabi.newpipe", "NewPipe")),
        listOf("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery") to listOf(fossify("Gallery", "gallery"), a("deckers.thibault.aves.libre", "Aves")),
        listOf("com.google.android.keep", "com.samsung.android.app.notes", "com.evernote") to listOf(fossify("Notes", "notes"), a("net.gsantner.markor", "Markor")),
        listOf("com.google.android.calendar", "com.samsung.android.calendar") to listOf(fossify("Calendar", "calendar")),
        listOf("com.google.android.contacts", "com.samsung.android.app.contacts") to listOf(fossify("Contacts", "contacts")),
        listOf("com.google.android.dialer", "com.samsung.android.dialer") to listOf(fossify("Phone", "phone")),
        listOf("com.google.android.apps.messaging", "com.samsung.android.messaging") to listOf(fossify("Messages", "messages"), a("im.molly.app", "Molly")),
        listOf("com.whatsapp", "org.telegram.messenger", "com.facebook.orca") to listOf(a("im.molly.app", "Molly"), a("eu.siacs.conversations", "Conversations")),
        listOf("com.google.android.deskclock", "com.sec.android.app.clockpackage") to listOf(fossify("Clock", "clock")),
        listOf("com.google.android.calculator", "com.sec.android.app.popupcalculator") to listOf(fossify("Calculator", "calculator")),
        listOf("com.google.android.apps.nbu.files", "com.sec.android.app.myfiles") to listOf(fossify("File Manager", "filemanager"), a("me.zhanghai.android.files", "Material Files")),
        listOf("com.google.android.apps.authenticator2", "com.microsoft.msa.authenticator") to listOf(a("com.beemdevelopment.aegis", "Aegis")),
        listOf("com.google.android.inputmethod.latin", "com.samsung.android.honeyboard", "com.touchtype.swiftkey") to listOf(a("dev.patrickgold.florisboard", "FlorisBoard"), a("com.menny.android.anysoftkeyboard", "AnySoftKeyboard")),
        listOf("com.google.android.apps.tachyon", "us.zoom.videomeetings", "com.microsoft.teams") to listOf(a("org.jitsi.meet", "Jitsi Meet")),
        listOf("com.google.android.apps.podcasts") to listOf(a("de.danoeh.antennapod", "AntennaPod")),
        listOf("com.google.android.apps.docs", "com.dropbox.android", "com.microsoft.skydrive") to listOf(a("com.nextcloud.client", "Nextcloud")),
        listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera", "com.android.camera") to listOf(a("net.sourceforge.opencamera", "Open Camera")),
        listOf("com.google.android.apps.weather", "com.google.android.googlequicksearchbox.weather", "com.samsung.android.weather", "com.weather.Weather") to listOf(a("org.breezyweather", "Breezy Weather")),
        listOf("com.adobe.reader", "com.google.android.apps.pdfviewer") to listOf(a("com.foobnix.pro.pdf.reader", "Librera"), a("org.fossify.filemanager", "Fossify File Manager")),
        listOf("com.reddit.frontpage") to listOf(a("org.quantumbadger.redreader", "RedReader")),
        listOf("com.lastpass.lpandroid", "com.google.android.gms.passwords", "com.agilebits.onepassword") to listOf(a("com.beemdevelopment.aegis", "Aegis"), a("org.keepassdroid", "KeePassDroid"), a("com.kunzisoft.keepass.libre", "KeePassDX")),
    )

    /** a rough monthly price (USD) of the paid or subscription apps, for the savings receipt */
    private val PRICE = mapOf("com.spotify.music" to 11.99, "com.dropbox.android" to 11.99, "com.evernote" to 14.99, "com.lastpass.lpandroid" to 3.0, "com.agilebits.onepassword" to 2.99,
        "us.zoom.videomeetings" to 13.33, "com.microsoft.teams" to 4.0, "com.adobe.reader" to 12.99, "com.touchtype.swiftkey" to 0.0, "com.microsoft.skydrive" to 1.99, "com.google.android.apps.docs" to 1.99,
        "com.google.android.apps.youtube.music" to 10.99, "com.google.android.youtube" to 13.99)

    private fun runBlockingTrackers(c: Context, pkg: String): Int = runCatching {
        val ai = c.packageManager.getApplicationInfo(pkg, 0)
        Privacy.scan(listOfNotNull(ai.sourceDir?.let(::File)) + ai.splitSourceDirs.orEmpty().map(::File)).size
    }.getOrDefault(0)

    /** The savings receipt as a picture: what the swaps would cost less, and how many trackers they would drop. */
    fun receipt(c: Context, picked: List<Match>): android.graphics.Bitmap {
        val w = 1080; val rowH = 96; val h = 420 + rowH * picked.size.coerceAtLeast(1) + 200
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp); cv.drawColor(android.graphics.Color.WHITE)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = android.graphics.Typeface.MONOSPACE; color = android.graphics.Color.BLACK }
        fun line(txt: String, y: Float, size: Float, bold: Boolean = false, right: String? = null) {
            p.textSize = size; p.isFakeBoldText = bold; cv.drawText(txt, 60f, y, p)
            if (right != null) { p.textAlign = android.graphics.Paint.Align.RIGHT; cv.drawText(right, w - 60f, y, p); p.textAlign = android.graphics.Paint.Align.LEFT }
        }
        line("PUNK STORE", 120f, 64f, true); line(t("Tasarruf fişi", "Savings receipt"), 180f, 40f)
        line(java.text.DateFormat.getDateTimeInstance().format(java.util.Date()), 230f, 28f)
        line("-".repeat(46), 290f, 30f)
        var y = 350f
        picked.forEach { m ->
            line(m.label.take(24), y, 34f, right = (if (m.monthly > 0) "$%.2f/mo".format(m.monthly) else "") )
            line("  -> " + (m.alts.firstOrNull()?.name ?: "").take(24) + (if (m.trackers > 0) "  (-${m.trackers} trackers)" else ""), y + 40f, 26f)
            y += rowH
        }
        line("-".repeat(46), y, 30f); y += 60f
        val month = picked.sumOf { it.monthly }
        line(t("Aylık", "Monthly"), y, 34f, right = "$%.2f".format(month)); y += 50f
        line(t("Yıllık", "Yearly"), y, 40f, true, right = "$%.2f".format(month * 12)); y += 50f
        line(t("Kapanan izleyici", "Trackers dropped"), y, 34f, right = picked.sumOf { it.trackers }.toString()); y += 70f
        line(t("Teşekkürler!", "Thank you!"), y, 30f)
        return bmp
    }

    /** Saves the receipt in Pictures/PunkStore; returns whether it was written. */
    fun saveReceipt(c: Context, bmp: android.graphics.Bitmap): Boolean = runCatching {
        val v = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "punk-receipt-" + System.currentTimeMillis() + ".png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PunkStore")
        }
        val uri = c.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("insert")
        c.contentResolver.openOutputStream(uri)!!.use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        true
    }.getOrDefault(false)

    suspend fun scan(c: Context): List<Match> = withContext(Dispatchers.IO) {
        val pm = c.packageManager
        val installed = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList()).associate { it.packageName to it }
        MAP.entries.toList().mapNotNull { (pkgs, alts) ->
            val have = pkgs.firstOrNull { it in installed } ?: return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(installed.getValue(have)).toString() }.getOrDefault(have)
            // an alternative that is already installed is not offered again
            Match(have, label, alts.filter { it.pkg !in installed }, runBlockingTrackers(c, have), PRICE[have] ?: 0.0)
        }.filter { it.alts.isNotEmpty() }.sortedBy { it.label.lowercase() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReplacePlannerPage(s: Store, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<ReplacePlanner.Match>?>(null) }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { list = ReplacePlanner.scan(ctx) }
    val l = list
    if (l == null) { Text(t("Taranıyor…", "Scanning…"), Modifier.padding(16.dp), color = Steam.dim); return }
    LazyColumn {
        item { Text(if (l.isEmpty()) t("Değiştirilecek bir şey bulunamadı.", "Nothing to replace was found.") else t("${l.size} uygulamanın açık kaynak karşılığı var", "${l.size} of your apps have an open-source stand-in"),
            Modifier.padding(16.dp, 12.dp), color = Steam.btn, fontSize = 13.sp, letterSpacing = 1.sp) }
        if (l.isNotEmpty()) item {
            Text(t("Fişi PNG olarak kaydet", "Save the receipt as PNG"), Modifier.padding(16.dp, 4.dp).clickable {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { ReplacePlanner.saveReceipt(ctx, ReplacePlanner.receipt(ctx, l)) }
                    msg = if (ok) t("Fiş Resimler/PunkStore'a kaydedildi", "Receipt saved to Pictures/PunkStore") else t("Fiş kaydedilemedi", "Could not save the receipt")
                }
            }.skinBg().padding(16.dp, 12.dp), color = Color.White, fontWeight = FontWeight.Bold)
        }
        if (msg.isNotBlank()) item { Text(msg, Modifier.padding(16.dp, 0.dp), color = Steam.dim, fontSize = 12.sp) }
        items(l, key = { it.pkg }) { m ->
            Column(Modifier.fillMaxWidth().padding(12.dp, 4.dp).skinBg().padding(12.dp)) {
                Text(m.label, color = Color.White, fontWeight = FontWeight.Bold)
                Text(m.pkg + (if (m.trackers > 0) "  ·  ${m.trackers} " + t("izleyici", "trackers") else "") + (if (m.monthly > 0) "  ·  $%.2f/".format(m.monthly) + t("ay", "mo") else ""), color = Steam.dim, fontSize = 11.sp, maxLines = 1)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    m.alts.forEach { alt ->
                        Text(alt.name, Modifier.clickable {
                            scope.launch {
                                val r = s.openByPackage(alt.pkg)
                                if (r != null) onOpen(r) else msg = t("${alt.name} bulunamadı", "${alt.name} was not found")
                            }
                        }.skinBg().padding(12.dp, 8.dp), color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
