package com.umutk.pulse

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One contact WhatsApp has a picture for: the picture waits in the cache as a ready contact photo ([file]) and a small one for the list ([thumb]). */
class CtWaPick(val id: Long, val name: String, val had: Boolean, val old: String?, val file: File, val thumb: File) {
    var on by mutableStateOf(true)
}

/**
 * The WhatsApp picture run: the pictures are looked for, then shown with a tick each, then the ticked ones are saved. It lives outside the screens, so the
 * window can be hidden while [CtWaService] goes on and shows how far it is.
 */
object CtWaJob {
    const val IDLE = 0; const val FIND = 1; const val PICK = 2; const val SAVE = 3; const val DONE = 4
    var phase by mutableIntStateOf(IDLE)
    var hidden by mutableStateOf(false)
    var step by mutableStateOf(CtWaStep(0, -1))
    var log by mutableStateOf(emptyList<Pair<String, Int>>())
    var res by mutableStateOf<CtWaResult?>(null)
    var picks by mutableStateOf(emptyList<CtWaPick>())
    /** Opened from the notice: the list comes up as soon as it has been read back. */
    var asked by mutableStateOf(false)
    @Volatile var stop = false
    val busy get() = phase == FIND || phase == SAVE

    fun dir(c: Context) = File(c.cacheDir, "wa_pick")
    private fun index(c: Context) = File(dir(c), "index.json")

    private fun go(c: Context, i: Intent) {
        val a = c.applicationContext
        stop = false; step = CtWaStep(0, -1); log = emptyList(); res = null; hidden = false
        runCatching { ContextCompat.startForegroundService(a, i.setClass(a, CtWaService::class.java)) }.onFailure { res = CtWaResult(error = "fail"); phase = DONE }
    }
    /** [who] 0: contacts without a photo, 1: those that have one, 2: all. */
    fun find(c: Context, who: Int) { if (busy) return; phase = FIND; picks = emptyList(); go(c, Intent().putExtra("who", who)) }
    fun save(c: Context) { if (phase != PICK) return; phase = SAVE; go(c, Intent().putExtra("save", true)) }
    fun drop(c: Context) {
        val d = dir(c); phase = IDLE; picks = emptyList(); res = null; hidden = false; asked = false
        Thread { runCatching { d.deleteRecursively() } }.start()
    }

    internal fun keep(c: Context) = runCatching {
        index(c).writeText(JSONArray(picks.map { JSONObject().put("id", it.id).put("n", it.name).put("h", it.had).put("o", it.old ?: "") }).toString())
    }
    /** The pictures found before Contacts was closed by the system. */
    internal fun back(c: Context): List<CtWaPick> = runCatching {
        val f = index(c)
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 86_400_000L) return emptyList()
        val a = JSONArray(f.readText())
        (0 until a.length()).map { a.getJSONObject(it) }.map { o -> val id = o.getLong("id")
            CtWaPick(id, o.getString("n"), o.getBoolean("h"), o.optString("o").ifEmpty { null }, File(dir(c), "$id.jpg"), File(dir(c), "${id}t.jpg")) }.filter { it.file.exists() }
    }.getOrDefault(emptyList())

    internal fun thumb(b: ByteArray, to: File) = runCatching {
        val bm = BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = 2 })
        to.writeBytes(ctJpeg(Bitmap.createScaledBitmap(bm, 180, 180, true)))
    }
    const val NOTE = 7461
}

/** Runs [CtWaJob] in the background with a progress notice; when the pictures are found a second notice opens the list. */
class CtWaService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val ch = "contacts_wa"
    private var last = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    private fun open(): PendingIntent = PendingIntent.getActivity(this, 1, Intent(this, ContactsActivity::class.java).putExtra("wa", true)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun note(): Notification {
        val s = CtWaJob.step
        val b = NotificationCompat.Builder(this, ch).setSmallIcon(android.R.drawable.stat_notify_sync).setOnlyAlertOnce(true).setOngoing(true).setContentIntent(open())
            .setContentTitle(if (CtWaJob.phase == CtWaJob.SAVE) ctr("Saving photos", "Fotoğraflar kaydediliyor") else ctr("WhatsApp photos", "WhatsApp fotoğrafları"))
            .setContentText(if (s.total > 0) "${s.done} / ${s.total}" else if (s.done > 0) "${s.done}" else "…")
            .addAction(0, ctr("Stop", "Durdur"), PendingIntent.getService(this, 2, Intent(this, CtWaService::class.java).putExtra("stop", true), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        if (s.total > 0) b.setProgress(s.total, s.done, false) else b.setProgress(0, 0, true)
        return b.build()
    }

    private fun step(s: CtWaStep) {
        if (CtWaJob.stop) throw CancellationException()
        CtWaJob.step = s
        if (s.state >= 0) CtWaJob.log = listOf(s.name to s.state) + CtWaJob.log
        val now = SystemClock.elapsedRealtime()
        if (now - last > 500) { last = now; getSystemService(NotificationManager::class.java).notify(CtWaJob.NOTE, note()) }
    }

    private fun tell(nm: NotificationManager, title: String, text: String) = nm.notify(CtWaJob.NOTE + 1, NotificationCompat.Builder(this, ch)
        .setSmallIcon(android.R.drawable.stat_notify_sync).setAutoCancel(true).setContentIntent(open()).setContentTitle(title).setContentText(text).build())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.hasExtra("stop") == true) { CtWaJob.stop = true; if (job?.isActive != true) stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel(ch, ctr("WhatsApp photos", "WhatsApp fotoğrafları"), NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 34) startForeground(CtWaJob.NOTE, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(CtWaJob.NOTE, note())
        if (job?.isActive == true) return START_NOT_STICKY
        val save = intent?.getBooleanExtra("save", false) == true; val who = intent?.getIntExtra("who", 0) ?: 0
        val c = applicationContext
        job = scope.launch {
            try {
                if (save) {
                    val r = ctWaSave(c, CtWaJob.picks.filter { it.on }, ::step)
                    if (CtWaJob.hidden) tell(nm, ctr("Photos saved", "Fotoğraflar kaydedildi"), "${r.added + r.replaced}")
                    CtWaJob.dir(c).deleteRecursively()
                    CtWaJob.picks = emptyList(); CtWaJob.res = r; CtWaJob.phase = CtWaJob.DONE
                } else {
                    val (r, list) = ctWaFind(c, who, ::step)
                    if (CtWaJob.stop) CtWaJob.drop(c)
                    else if (list.isEmpty()) {
                        if (CtWaJob.hidden) tell(nm, ctr("WhatsApp photos", "WhatsApp fotoğrafları"), ctr("Nothing new found", "Yeni bir şey bulunamadı"))
                        CtWaJob.res = r; CtWaJob.phase = CtWaJob.DONE
                    } else {
                        CtWaJob.picks = list; CtWaJob.keep(c)
                        if (CtWaJob.hidden) tell(nm, ctr("Choose the photos", "Fotoğrafları seç"), ctr("${list.size} found", "${list.size} bulundu"))
                        CtWaJob.phase = CtWaJob.PICK
                    }
                }
                CtWaJob.hidden = false
            } finally { stopForeground(true); stopSelf() }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        if (CtWaJob.busy) { CtWaJob.stop = true; CtWaJob.phase = if (CtWaJob.picks.isEmpty()) CtWaJob.IDLE else CtWaJob.PICK }
        super.onDestroy()
    }
}

/** The windows of the run, over whatever page of Contacts is open. */
@Composable
internal fun CtWaHost(onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val phase = CtWaJob.phase
    LaunchedEffect(Unit) {
        if (CtWaJob.phase == CtWaJob.IDLE) {
            val l = withContext(Dispatchers.IO) { CtWaJob.back(ctx) }
            if (l.isNotEmpty() && CtWaJob.phase == CtWaJob.IDLE) { CtWaJob.picks = l; CtWaJob.hidden = !CtWaJob.asked; CtWaJob.phase = CtWaJob.PICK }
        }
    }
    LaunchedEffect(CtWaJob.asked) { if (CtWaJob.asked) { CtWaJob.hidden = false; CtWaJob.asked = false } }
    LaunchedEffect(phase, CtWaJob.hidden) {
        if (phase == CtWaJob.DONE && CtWaJob.res?.let { it.added + it.replaced > 0 } == true) onChanged()
        if (phase >= CtWaJob.PICK && !CtWaJob.hidden) runCatching { ctx.getSystemService(NotificationManager::class.java).cancel(CtWaJob.NOTE + 1) }
    }
    if (CtWaJob.hidden) return
    when (phase) {
        CtWaJob.PICK -> CtWaPickPage()
        CtWaJob.FIND, CtWaJob.SAVE, CtWaJob.DONE -> CtWaDialog(CtWaJob.busy, CtWaJob.step, CtWaJob.log, CtWaJob.res, onStop = { CtWaJob.stop = true }, onHide = { CtWaJob.hidden = true }) { CtWaJob.phase = CtWaJob.IDLE; CtWaJob.res = null }
    }
}

/** Every picture found, by contact name, with a tick; a contact that has a photo shows it beside the new one. */
@Composable
private fun CtWaPickPage() {
    val ctx = LocalContext.current
    val list = CtWaJob.picks
    val n = list.count { it.on }
    var big by remember { mutableStateOf<CtWaPick?>(null) }
    BackHandler { CtWaJob.hidden = true }
    Column(Modifier.fillMaxSize().background(ctPage).pointerInput(Unit) { detectTapGestures { } }) {
        CtTopBar(ctr("WhatsApp photos", "WhatsApp fotoğrafları"), { CtWaJob.hidden = true })
        val all = n == list.size
        Row(Modifier.fillMaxWidth().clickable { list.forEach { it.on = !all } }.heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(ctr("All", "Tümü"), color = T.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("$n / ${list.size}", color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
            PCheck(all, { v -> list.forEach { it.on = v } })
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(list, key = { it.id }) { p ->
                Row(Modifier.fillMaxWidth().clickable { p.on = !p.on }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clickable { big = p }) { CtAvatar("file://" + p.thumb.path, p.name, 56.dp) }
                    Text(p.name, color = T.text, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
                    if (p.old != null) { CtAvatar(p.old, p.name, 32.dp); Spacer(Modifier.width(10.dp)) }
                    PCheck(p.on, { p.on = it })
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            PButton(ctr("Discard", "Vazgeç"), danger = true) { CtWaJob.drop(ctx) }
            PButton(ctr("Save", "Kaydet") + " · $n") { if (n > 0) CtWaJob.save(ctx) }
        }
    }
    big?.let { p ->
        WinAlert({ big = null }, containerColor = T.panel, title = { Text(p.name, color = T.text) },
            text = { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) { CtAvatar("file://" + p.file.path, p.name, 200.dp); if (p.old != null) CtAvatar(p.old, p.name, 64.dp) } },
            confirmButton = { IconButton({ big = null }) { PIcon("check", T.text, 24.dp) } })
    }
}
