package com.umutk.pulse.extras.convert

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.features.FileJob
import com.umutk.pulse.features.FileJobs
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The files of one converter page and the work on them. It lives outside the page: the conversion goes on when the page is closed or swiped away,
 * with its percent in a notification (and in the status line of Files), and the notification opens the page again as it is.
 */
class ConvRun(first: List<ConvItem>) {
    val items = mutableStateListOf<ConvItem>().apply { addAll(first) }
    val target = mutableStateMapOf<String, String>()
    var onePdf by mutableStateOf(false)
    var busy by mutableStateOf(false)
    /** How far all of it is, 0..1. */
    var part by mutableStateOf(0f)
    private var job: FileJob? = null

    fun cancel() { job?.cancelled = true }

    fun start(ctx: Context, goalOf: (String) -> String, merges: (String, Int) -> Boolean) {
        if (busy) return
        val c = ctx.applicationContext
        // what is to be done, in the order of the page: single files, or all pictures of a group at once
        val plan = items.groupBy { it.type }.flatMap { (type, list) -> val to = goalOf(type); if (merges(type, list.size)) listOf(list to to) else list.filter { it.state != "ok" }.map { listOf(it) to to } }
        if (plan.isEmpty()) return
        busy = true; part = 0f; last = this
        val files = plan.sumOf { it.first.size }
        val j = FileJobs.begin(c, if (files == 1) tr("Converting ${plan[0].first[0].name}", "${plan[0].first[0].name} dönüştürülüyor") else tr("Converting $files files", "$files dosya dönüştürülüyor"), plan.size * 1000L)
        j.canPause = false
        j.open = Intent(c, ConvertActivity::class.java).putExtra(ConvertActivity.RUN, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        job = j
        plan.forEach { (l, _) -> l.forEach { it.state = "wait"; it.why = ""; it.part = 0f; it.made = emptyList() } }
        FileJobs.scope.launch {
            var bad = 0
            try {
                // a file another app handed over can only be read while that app's permission lasts: it is copied before the page can go away
                withContext(Dispatchers.IO) { plan.flatMap { it.first }.filter { it.file == null && it.copy?.isFile != true }.forEach { i -> if (!j.cancelled) runCatching { fetch(c, i) } } }
                one.withLock {
                    plan.forEachIndexed { n, (list, to) ->
                        if (j.cancelled) return@forEachIndexed
                        list.forEach { it.state = "busy" }
                        val w = Work()
                        val watch = launch { while (true) {
                            if (j.cancelled) w.stop = true
                            list.forEach { it.part = w.part }; part = (n + w.part) / plan.size
                            j.done.set(((n + w.part) * 1000).toLong().coerceAtMost(plan.size * 1000L - 1))
                            delay(250)
                        } }
                        var made: List<File> = emptyList()
                        var err: Throwable? = null
                        val work = launch { try { made = if (to == "pdf" && list.size > 1) convertMerged(c, list, w) else convertItem(c, list[0], to, w) } catch (e: Throwable) { err = e } }
                        while (work.isActive) { if (j.cancelled) { w.stop = true; work.cancel() }; delay(100) }
                        work.join(); watch.cancel()
                        val e = err
                        list.forEachIndexed { k, it ->
                            it.part = 0f
                            it.mute = w.mute && e == null
                            it.made = if (k == 0) made else emptyList()
                            it.why = if (e == null || e is CancellationException) "" else e.message.orEmpty().take(80)
                            it.state = if (e == null) "ok" else if (j.cancelled) "" else "bad"
                        }
                        if (e != null && !j.cancelled) bad += list.size
                    }
                }
            } finally {
                items.filter { it.state == "wait" || it.state == "busy" }.forEach { it.state = "" }
                plan.flatMap { it.first }.filter { it.state == "ok" }.forEach { it.copy?.parentFile?.deleteRecursively(); it.copy = null }
                busy = false; part = 0f; job = null
                val name = plan[0].first[0].made.firstOrNull()?.name
                FileJobs.end(c, j, if (j.cancelled) tr("Cancelled", "İptal edildi") else if (bad > 0) tr("$bad could not be converted", "$bad dosya dönüştürülemedi") else if (files == 1 && name != null) name else tr("$files files converted", "$files dosya dönüştürüldü"), stay = !j.cancelled)
            }
        }
    }

    companion object {
        /** The run the notification belongs to. */
        var last: ConvRun? = null
        /** One conversion at a time: two films side by side would only slow each other down. */
        private val one = Mutex()
    }
}
