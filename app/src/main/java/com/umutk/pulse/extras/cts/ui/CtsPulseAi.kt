package com.umutk.pulse.extras.cts.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.extras.ai.AiEngine
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pulse AI (the model on this phone) as CTS's answer source: a vision model looks at the picture itself; without one the text read from
 * the picture goes in words. It cannot browse, so what the picture search found (the visual matches' titles) is handed to it as what the
 * web says, and those pages are the answer's links.
 */
@Composable
internal fun rememberPulseAiAnswer(on: Boolean, prompt: String, bmp: Bitmap?, found: String, links: List<Pair<String, String>>, retry: Int): CtsAnswer {
    val ctx = LocalContext.current
    var text by remember(on, prompt, retry) { mutableStateOf("") }
    var failed by remember(on, prompt, retry) { mutableStateOf(false) }
    var done by remember(on, prompt, retry) { mutableStateOf(false) }
    LaunchedEffect(on, prompt, retry) {
        if (!on || prompt.isBlank()) return@LaunchedEffect
        val c = ctx.applicationContext
        val noModel = tr("Pulse AI has no model on this phone yet. Download one in Pulse AI > Models.", "Pulse AI için telefonda model yok. Pulse AI > Modeller'den bir model indir.")
        com.umutk.pulse.extras.ai.AiCloud.active(c)?.let { cloud ->
            // an online provider is chosen in Pulse AI: it answers, so this works without an engine on the phone (32-bit and lite builds too)
            try {
                val full = if (found.isBlank()) prompt else "$prompt\n\nYou cannot browse the web yourself; the lines below are what a web search for this picture found.\n\n$found"
                // the picture always goes (the list of models that see is a guess); big enough for a whole screen's text to be read
                val jpeg = if (bmp != null) withContext(Dispatchers.Default) {
                    java.io.ByteArrayOutputStream().also { com.umutk.pulse.extras.cts.utils.ImageUtils.resizeBitmap(bmp, 1600).compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
                } else null
                val msgs = org.json.JSONArray().put(org.json.JSONObject().put("role", "system").put("content", com.umutk.pulse.extras.ai.systemPrompt(c, cloud.name)))
                    .put(if (jpeg != null) com.umutk.pulse.extras.ai.AiCloud.userWithPictures(full, listOf(jpeg)) else org.json.JSONObject().put("role", "user").put("content", full))
                text = ctsDropEcho(com.umutk.pulse.extras.ai.AiCloud.chat(c, cloud, msgs, null, {}, { t -> text = ctsDropEcho(t, full) }).text.trim(), full)
                if (text.isEmpty()) failed = true
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) { if (text.isEmpty()) text = (if (bmp != null && !cloud.sees) tr("This model cannot see pictures.", "Bu model resim göremiyor.") + "\n\n" else "") + tr("Error: ", "Hata: ") + (e.message ?: e.javaClass.simpleName) }
            done = true; return@LaunchedEffect
        }
        if (!com.umutk.pulse.BuildConfig.LOCAL_AI) { text = tr("Pulse AI is not in this build (the lite APK). The full Pulse APK has it.", "Pulse AI bu sürümde yok (lite APK). Tam Pulse APK'sında var."); done = true; return@LaunchedEffect }
        if (!com.umutk.pulse.extras.ai.aiSupported) { text = noModel; done = true; return@LaunchedEffect }
        try {
            val eye = if (bmp != null) withContext(Dispatchers.IO) { AiEngine.visionModel(c) } else null
            if (eye == null && withContext(Dispatchers.IO) { AiEngine.chosenId(c) } == null) { text = noModel; done = true; return@LaunchedEffect }
            val sys = com.umutk.pulse.extras.ai.systemPrompt(c, eye?.name ?: AiEngine.modelName(c))
            val ok = withContext(Dispatchers.Default) { runCatching { AiEngine.start(c, sys, eye) }.getOrDefault(false) }
            if (!ok) { text = tr("Pulse AI could not open its model.", "Pulse AI modelini açamadı.") + (AiEngine.lastError?.let { "\n\n$it" } ?: ""); done = true; return@LaunchedEffect }
            val full = buildString {
                append(prompt)
                append("\n\nYou cannot browse the web yourself; the lines below are what a web search for this picture found.")
                if (found.isNotBlank()) append("\n\n").append(found)
            }
            val jpeg = if (bmp != null && AiEngine.vision) withContext(Dispatchers.Default) {
                val small = com.umutk.pulse.extras.cts.utils.ImageUtils.resizeBitmap(bmp, 1024)
                java.io.ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
            } else null
            val room = AiEngine.answerRoom(c).coerceAtMost(2048)
            val flow = if (jpeg != null) AiEngine.askPicture(c, full, jpeg, room) else AiEngine.ask(c, full, room)
            val sb = StringBuilder()
            var last = 0L
            try {
                flow.collect { t ->
                    sb.append(t)
                    // a small model going round in circles is stopped there
                    val loop = ctsLoopStart(sb)
                    if (loop >= 0) { sb.setLength(loop); throw PulseLoop() }
                    // the box is redrawn a few times a second, not on every word
                    val now = System.currentTimeMillis()
                    if (now - last > 120) { last = now; text = ctsDropEcho(sb.toString().trim(), full) }
                }
            } catch (_: PulseLoop) {}
            text = ctsDropEcho(sb.toString().trim(), full)
            if (text.isEmpty()) failed = true
        } catch (e: kotlinx.coroutines.CancellationException) { throw e
        } catch (e: Exception) {
            if (text.isEmpty()) text = tr("Error: ", "Hata: ") + (e.message ?: e.javaClass.simpleName)
        }
        done = true
    }
    return CtsAnswer(text, failed, if (on) links else emptyList(), done, "pulse")
}

private class PulseLoop : Exception()
