package com.umutk.pulse.extras.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/*
 * Models from the internet for Pulse AI. Every provider here speaks the OpenAI chat protocol (/models, /chat/completions), so one client serves
 * them all, a server at home (Ollama, LM Studio) included. Pulse ships no key: the person's own key is kept on the phone, sealed with a key of the
 * Android Keystore, and is only ever sent to the provider it belongs to. The idea of choosing any provider is from Buddy (Apache-2.0).
 */

/** Where online models come from. [local]: a server on the person's own network, which needs no key. */
class AiProvider(val id: String, val name: String, val base: String, val keyPage: String, val local: Boolean = false)

/** A model of a provider. [sees]: it takes pictures; [free]: it costs nothing. */
class CloudModel(val provider: String, val id: String, val name: String, val sees: Boolean, val free: Boolean, val context: Int)

/** A tool the model asked for: [raw] goes back to the provider unchanged (some keep a signature in it). */
class ToolCall(val id: String, val name: String, val args: JSONObject, val raw: JSONObject)

/** One answer of the model: its text and the tools it wants. */
class CloudReply(val text: String, val thinking: String, val calls: List<ToolCall>, val message: JSONObject)

class CloudError(message: String) : Exception(message)

object AiCloud {
    val PROVIDERS = listOf(
        AiProvider("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "https://openrouter.ai/settings/keys"),
        AiProvider("gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "https://aistudio.google.com/apikey"),
        AiProvider("groq", "Groq", "https://api.groq.com/openai/v1", "https://console.groq.com/keys"),
        AiProvider("openai", "OpenAI", "https://api.openai.com/v1", "https://platform.openai.com/api-keys"),
        AiProvider("anthropic", "Anthropic", "https://api.anthropic.com/v1", "https://console.anthropic.com/settings/keys"),
        AiProvider("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "https://platform.deepseek.com/api_keys"),
        AiProvider("mistral", "Mistral", "https://api.mistral.ai/v1", "https://console.mistral.ai/api-keys"),
        AiProvider("xai", "xAI", "https://api.x.ai/v1", "https://console.x.ai"),
        AiProvider("cerebras", "Cerebras", "https://api.cerebras.ai/v1", "https://cloud.cerebras.ai"),
        AiProvider("ollama", "Ollama", "http://192.168.1.10:11434/v1", "https://ollama.com", local = true),
        AiProvider("lmstudio", "LM Studio", "http://192.168.1.10:1234/v1", "https://lmstudio.ai", local = true),
        AiProvider("custom", tr("Other server", "Başka sunucu"), "", "", local = true),
    )

    fun provider(id: String): AiProvider? = PROVIDERS.firstOrNull { it.id == id }

    /** Goes up when the model in use or a key changes, so the screens read again. */
    var tick by mutableIntStateOf(0)

    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("ai_cloud", Context.MODE_PRIVATE)

    // ---- keys and addresses

    private const val ALIAS = "pulse_ai_cloud"
    private fun secret(): SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return g.generateKey()
    }

    fun key(c: Context, p: String): String = runCatching {
        val s = sp(c).getString("key_$p", null) ?: return ""
        val (iv, body) = s.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
        val ci = Cipher.getInstance("AES/GCM/NoPadding"); ci.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, iv))
        String(ci.doFinal(body))
    }.getOrDefault("")

    fun setKey(c: Context, p: String, v: String): Boolean {
        val k = v.trim()
        if (k.isEmpty()) sp(c).edit().remove("key_$p").apply()
        else {
            val sealed = runCatching {
                val ci = Cipher.getInstance("AES/GCM/NoPadding"); ci.init(Cipher.ENCRYPT_MODE, secret())
                Base64.encodeToString(ci.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ci.doFinal(k.toByteArray()), Base64.NO_WRAP)
            }.getOrNull() ?: return false // never kept in the open
            sp(c).edit().putString("key_$p", sealed).apply()
        }
        tick++
        return true
    }

    fun base(c: Context, p: AiProvider): String = (sp(c).getString("base_${p.id}", null) ?: p.base).trim().trimEnd('/')
    fun setBase(c: Context, p: AiProvider, v: String) { sp(c).edit().putString("base_${p.id}", v.trim().trimEnd('/')).apply(); tick++ }

    /** The provider can be asked: it has a key, or it is a server of the person's own with an address. */
    fun ready(c: Context, p: AiProvider): Boolean = if (p.local) sp(c).contains("base_${p.id}") && base(c, p).startsWith("http") else sp(c).contains("key_${p.id}")

    // ---- the model in use

    /** The online model the chat uses, or null when it uses one on the phone. */
    fun active(c: Context): CloudModel? = sp(c).getString("active", null)?.let { s -> runCatching { modelOf(JSONObject(s)) }.getOrNull() }
        ?.takeIf { m -> provider(m.provider)?.let { ready(c, it) } == true }

    fun use(c: Context, m: CloudModel?) {
        val e = sp(c).edit()
        if (m == null) e.remove("active") else {
            val o = toJson(m)
            e.putString("active", o.toString())
            // the last ones used come first in the chat's own model list
            val old = recent(c).filter { it.id != m.id || it.provider != m.provider }
            e.putString("recent", JSONArray().apply { put(o); old.take(7).forEach { put(toJson(it)) } }.toString())
        }
        e.apply(); tick++
    }

    fun recent(c: Context): List<CloudModel> = runCatching {
        val a = JSONArray(sp(c).getString("recent", "[]")); (0 until a.length()).map { modelOf(a.getJSONObject(it)) }
    }.getOrDefault(emptyList()).filter { m -> provider(m.provider)?.let { ready(c, it) } == true }

    private fun toJson(m: CloudModel) = JSONObject().put("p", m.provider).put("id", m.id).put("n", m.name).put("see", m.sees).put("free", m.free).put("ctx", m.context)
    private fun modelOf(o: JSONObject) = CloudModel(o.getString("p"), o.getString("id"), o.optString("n", o.getString("id")), o.optBoolean("see"), o.optBoolean("free"), o.optInt("ctx"))

    // ---- requests

    private fun open(c: Context, p: AiProvider, path: String): HttpURLConnection {
        val b = base(c, p)
        if (!b.startsWith("http://") && !b.startsWith("https://")) throw CloudError(tr("The server address is missing", "Sunucu adresi yok"))
        val k = key(c, p.id)
        // a key never travels unencrypted to the internet: plain http is for the home network
        if (b.startsWith("http://") && k.isNotEmpty() && !homeAddress(URL(b).host)) throw CloudError(tr("This address needs https", "Bu adres https olmalı"))
        return (URL(b + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 180_000
            instanceFollowRedirects = false // the key stays with the address it was given for
            if (k.isNotEmpty()) {
                setRequestProperty("Authorization", "Bearer $k")
                if (p.id == "anthropic") { setRequestProperty("x-api-key", k); setRequestProperty("anthropic-version", "2023-06-01") }
            }
        }
    }

    private fun homeAddress(h: String) = h == "localhost" || h.endsWith(".local") || h.startsWith("127.") || h.startsWith("10.") || h.startsWith("192.168.") ||
        Regex("172\\.(1[6-9]|2\\d|3[01])\\..*").matches(h) || Regex("100\\.(6[4-9]|[7-9]\\d|1[01]\\d|12[0-7])\\..*").matches(h)

    /** What went wrong, in words: the provider's own message where it gives one. */
    private fun failure(h: HttpURLConnection, code: Int): CloudError {
        val body = runCatching { h.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
        val said = runCatching {
            val o = if (body.trimStart().startsWith("[")) JSONArray(body).getJSONObject(0) else JSONObject(body)
            when (val e = o.opt("error")) { is JSONObject -> e.optString("message"); is String -> e; else -> o.optString("message") }
        }.getOrNull()?.takeIf { it.isNotBlank() }
        val head = when (code) {
            401, 403 -> tr("The key was refused", "Anahtar kabul edilmedi")
            402 -> tr("No credit left at the provider", "Sağlayıcıda bakiye kalmadı")
            404 -> tr("No such model or address", "Böyle bir model ya da adres yok")
            429 -> tr("The provider's limit is reached, try again in a while", "Sağlayıcının sınırı doldu, biraz sonra dene")
            in 500..599 -> tr("The provider has a problem now", "Sağlayıcıda şu an sorun var")
            else -> tr("The provider refused", "Sağlayıcı reddetti")
        }
        return CloudError("$head ($code)" + (said?.let { "\n" + it.take(400) } ?: ""))
    }

    private val NOT_CHAT = Regex("embed|whisper|tts|audio|speech|transcri|moderation|dall-e|image|imagen|veo|sora|rerank|guard|realtime|live|aqa|ocr|lyria|robotics", RegexOption.IGNORE_CASE)
    private val EYES = Regex("gpt-4o|gpt-4\\.1|gpt-[5-9]|\\bo[34]\\b|claude|gemini|gemma-?[34]|llava|vision|-vl|vl-|pixtral|llama-?4|grok-[4-9]|mistral-(small|medium|large)|minicpm-v|moondream", RegexOption.IGNORE_CASE)

    /** The chat models of a provider. Throws a [CloudError] with the reason. */
    suspend fun models(c: Context, p: AiProvider): List<CloudModel> = withContext(Dispatchers.IO) {
        val h = open(c, p, "/models" + if (p.id == "anthropic") "?limit=200" else "")
        try {
            h.connectTimeout = 10_000; h.readTimeout = 30_000
            val code = net { h.responseCode }
            if (code !in 200..299) throw failure(h, code)
            val o = JSONObject(net { h.inputStream.bufferedReader().use { it.readText() } })
            val a = o.optJSONArray("data") ?: o.optJSONArray("models") ?: JSONArray()
            (0 until a.length()).mapNotNull { i ->
                val m = a.optJSONObject(i) ?: return@mapNotNull null
                val id = m.optString("id").removePrefix("models/").ifEmpty { return@mapNotNull null }
                val inputs = m.optJSONObject("architecture")?.optJSONArray("input_modalities")
                val outputs = m.optJSONObject("architecture")?.optJSONArray("output_modalities")
                if (outputs != null && !outputs.toString().contains("text")) return@mapNotNull null
                if (outputs == null && NOT_CHAT.containsMatchIn(id)) return@mapNotNull null
                val price = m.optJSONObject("pricing")
                CloudModel(p.id, id, m.optString("display_name").ifEmpty { m.optString("name") }.removePrefix("models/").ifEmpty { id },
                    sees = inputs?.toString()?.contains("image") ?: EYES.containsMatchIn(id),
                    free = p.local || id.endsWith(":free") || (price != null && price.optString("prompt") == "0" && price.optString("completion") == "0"),
                    context = m.optInt("context_length", m.optInt("context_window", 0)))
            }.distinctBy { it.id }
        } finally { h.disconnect() }
    }

    /** Network trouble in words instead of a class name. */
    private inline fun <T> net(f: () -> T): T = try { f() } catch (e: java.io.IOException) {
        throw CloudError(when (e) {
            is java.net.UnknownHostException -> tr("No internet, or the address is wrong", "İnternet yok ya da adres yanlış")
            is java.net.SocketTimeoutException -> tr("The server did not answer in time", "Sunucu zamanında yanıt vermedi")
            is java.net.ConnectException -> tr("The server could not be reached", "Sunucuya ulaşılamadı")
            else -> tr("Connection lost", "Bağlantı koptu") + (e.message?.let { ": $it" } ?: "")
        })
    }

    /**
     * Sends the conversation and streams the answer: [onText] gets the whole text so far, [onThink] the thinking so far. Stopping the coroutine closes
     * the connection at once, so nothing more is generated (or paid for).
     */
    suspend fun chat(c: Context, m: CloudModel, messages: JSONArray, tools: JSONArray? = null, onThink: (String) -> Unit = {}, onText: (String) -> Unit = {}): CloudReply = coroutineScope {
        val p = provider(m.provider) ?: throw CloudError(tr("Unknown provider", "Bilinmeyen sağlayıcı"))
        val h = open(c, p, "/chat/completions")
        val cut = launch(Dispatchers.IO) { try { awaitCancellation() } finally { runCatching { h.disconnect() } } }
        try {
            withContext(Dispatchers.IO) {
                val body = JSONObject().put("model", m.id).put("messages", messages).put("stream", true)
                if (tools != null && tools.length() > 0) body.put("tools", tools)
                // only what the owner set: some services refuse a value they do not know, so "Auto" sends nothing
                AiTune.answer(c).takeIf { it > 0 }?.let { body.put("max_tokens", it) }
                AiTune.temperature(c).takeIf { it >= 0f }?.let { body.put("temperature", it.toDouble()) }
                AiTune.topP(c).takeIf { it >= 0f }?.let { body.put("top_p", it.toDouble()) }
                h.requestMethod = "POST"; h.doOutput = true
                h.setRequestProperty("Content-Type", "application/json"); h.setRequestProperty("Accept", "text/event-stream")
                val code = try { net { h.outputStream.use { it.write(body.toString().toByteArray()) }; h.responseCode } } catch (e: CloudError) { ensureActive(); throw e }
                if (code !in 200..299) throw failure(h, code)
                val text = StringBuilder(); val think = StringBuilder()
                val calls = java.util.TreeMap<Int, JSONObject>()
                fun part(ch: JSONObject) {
                    val d = ch.optJSONObject("delta") ?: ch.optJSONObject("message") ?: return
                    str(d, "reasoning_content").ifEmpty { str(d, "reasoning") }.let { if (it.isNotEmpty()) { think.append(it); onThink(think.toString()) } }
                    str(d, "content").let { if (it.isNotEmpty()) { text.append(it); onText(text.toString()) } }
                    val t = d.optJSONArray("tool_calls") ?: return
                    for (i in 0 until t.length()) {
                        val x = t.getJSONObject(i)
                        val f = x.optJSONObject("function") ?: JSONObject()
                        // some servers send whole calls with no index: a new id starts a new call
                        val at = if (x.has("index") && !x.isNull("index")) x.getInt("index")
                            else calls.entries.firstOrNull { it.value.optString("id") == x.optString("id") }?.key ?: ((calls.keys.maxOrNull() ?: -1) + 1)
                        val have = calls.getOrPut(at) { JSONObject().put("type", "function").put("function", JSONObject().put("name", "").put("arguments", "")) }
                        str(x, "id").let { if (it.isNotEmpty()) have.put("id", it) }
                        x.opt("extra_content")?.takeIf { it != JSONObject.NULL }?.let { have.put("extra_content", it) }
                        val hf = have.getJSONObject("function")
                        str(f, "name").let { if (it.isNotEmpty() && hf.getString("name") != it) hf.put("name", hf.getString("name") + it) }
                        when (val a = f.opt("arguments")) { is String -> hf.put("arguments", hf.getString("arguments") + a); is JSONObject -> hf.put("arguments", a.toString()) }
                    }
                }
                try {
                    net {
                        h.inputStream.bufferedReader().use { r ->
                            if (h.contentType.orEmpty().contains("event-stream")) {
                                while (true) {
                                    val line = r.readLine() ?: break
                                    ensureActive()
                                    if (!line.startsWith("data:")) continue
                                    val s = line.substring(5).trim()
                                    if (s == "[DONE]") break
                                    val o = runCatching { JSONObject(s) }.getOrNull() ?: continue
                                    (o.optJSONObject("error"))?.let { throw CloudError(it.optString("message").ifEmpty { tr("The provider stopped", "Sağlayıcı durdu") }) }
                                    o.optJSONArray("choices")?.optJSONObject(0)?.let(::part)
                                }
                            } else JSONObject(r.readText()).optJSONArray("choices")?.optJSONObject(0)?.let(::part)
                        }
                    }
                } catch (e: CloudError) { ensureActive(); if (text.isEmpty() || calls.isNotEmpty()) throw e }
                val list = calls.values.mapIndexed { i, o ->
                    if (o.optString("id").isEmpty()) o.put("id", "call_${System.nanoTime()}_$i")
                    val f = o.getJSONObject("function")
                    if (f.getString("arguments").isBlank()) f.put("arguments", "{}")
                    ToolCall(o.getString("id"), f.getString("name"), runCatching { JSONObject(f.getString("arguments")) }.getOrDefault(JSONObject()), o)
                }
                val msg = JSONObject().put("role", "assistant").put("content", if (text.isEmpty() && list.isNotEmpty()) JSONObject.NULL else text.toString())
                if (list.isNotEmpty()) msg.put("tool_calls", JSONArray().apply { list.forEach { put(it.raw) } })
                // DeepSeek asks for its thinking back while a turn with tools goes on
                if (p.id == "deepseek" && list.isNotEmpty() && think.isNotEmpty()) msg.put("reasoning_content", think.toString())
                CloudReply(text.toString(), think.toString(), list, msg)
            }
        } finally { cut.cancel() }
    }

    private fun str(o: JSONObject, k: String): String = if (o.isNull(k)) "" else (o.opt(k) as? String).orEmpty()

    /** A user message with pictures (JPEG). */
    fun userWithPictures(text: String, pics: List<ByteArray>): JSONObject = JSONObject().put("role", "user").put("content", JSONArray().apply {
        put(JSONObject().put("type", "text").put("text", text))
        pics.forEach { put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64," + Base64.encodeToString(it, Base64.NO_WRAP)))) }
    })
}
