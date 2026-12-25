package com.umutk.pulse.extras.ytx

import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap










object PlayerFallback {
    private const val TAG = "PlayerFallback"
    private const val CACHE_MS = 3 * 60 * 1000L


    private class Cached(val at: Long, val answer: JSONObject)

    private val cache = ConcurrentHashMap<String, Cached>()

    fun handles(url: String) = "/youtubei/v1/reel/reel_item_watch" in url ||
        // the extractor's second question, for the date and the pictures only, has no streams and needs none
        ("/youtubei/v1/player" in url && "fields=microformat" !in url) ||
        "/watch" in url

    /** The rescued player response, used for caption tracks when the extractor returns none. */
    internal fun playerResponse(videoId: String): JSONObject? {
        val cached = cache[videoId]
        if (cached != null && System.currentTimeMillis() - cached.at < CACHE_MS) return cached.answer
        return fetchFallback(videoId)
    }

    



    fun substitute(url: String, requestBody: ByteArray?, responseText: String?): String? {
        if (responseText == null) return responseText
        val videoId = videoIdFrom(requestBody) ?: videoIdFromUrl(url) ?: return responseText
        // a video that did not start the usual way takes the other clients' answer even when YouTube said OK (SourceFallback)
        if (!isBlocked(responseText) && !SourceFallback.usesOtherClients(videoId)) return responseText

        val cached = cache[videoId]
        val answer = if (cached != null && System.currentTimeMillis() - cached.at < CACHE_MS) {
            cached.answer
        } else {
            fetchFallback(videoId) ?: return responseText
        }

        return when {
            "/reel" in url -> JSONObject().put("playerResponse", answer).toString()
            "/watch" in url -> {
                if ("ytInitialPlayerResponse" in responseText) {
                    responseText.replace(
                        Regex("""(var\s+ytInitialPlayerResponse\s*=\s*|\bwindow\["ytInitialPlayerResponse"]\s*=\s*|\bytInitialPlayerResponse\s*=\s*)(\{.+?\});""", RegexOption.DOT_MATCHES_ALL),
                    ) { "var ytInitialPlayerResponse = $answer;" }
                } else {
                    "<!DOCTYPE html><html><head><script>var ytInitialPlayerResponse = $answer;</script></head><body></body></html>"
                }
            }
            else -> answer.toString()
        }
    }

    /** YouTube answers an anonymous app only when it brings the visitor id YouTube itself gave to that kind of app; without one every video asks to sign in "to confirm you're not a bot". */
    private val visitors = ConcurrentHashMap<String, String>()

    private fun visitor(cfg: ClientConfig, fresh: Boolean): String? {
        if (!fresh) visitors[cfg.name]?.let { return it }
        val got = runCatching { post("visitor_id", JSONObject().put("context", JSONObject().put("client", client(cfg, null))), cfg) }
            .onFailure { Log.w(TAG, "No visitor id for ${cfg.name}", it) }.getOrNull()
            ?.optJSONObject("responseContext")?.optString("visitorData").orEmpty()
        if (got.isBlank()) return null
        visitors[cfg.name] = got
        return got
    }

    // what still hands out plain stream addresses (tried 2026-12-25): the iPhone and TV apps give none any more, and the VR one is refused on some lines, so it is last
    private val CLIENTS = listOf(
        ClientConfig("VISIONOS", "101", "1.04", "Mozilla/5.0 (Macintosh; Intel Mac OS X 26_6_0) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15", "visionOS", "26.6.0.23O770", "Apple", "RealityDevice17,1"),
        ClientConfig("IOS_PRODUCER", "92", "0.147.945", "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)", "iPhone", "18.3.2.22D82", "Apple", "iPhone16,2"),
        ClientConfig("ANDROID_VR", "28", "1.65.10", "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip", "Android", "12L", "Oculus", "Quest 3"),
    )

    private fun fetchFallback(videoId: String): JSONObject? {
        openAnswer(videoId)?.let { return it }
        // age-restricted and members' videos need the account
        if (Account.signedIn) {
            runCatching { InnerTube.playerResponse(videoId) }
                .onFailure { Log.w(TAG, "Signed-in WEB fallback failed for $videoId", it) }
                .getOrNull()
                ?.takeIf(::isPlayable)
                ?.let {
                    Log.i(TAG, "Rescued $videoId with signed-in WEB")
                    cache[videoId] = Cached(System.currentTimeMillis(), it)
                    return it
                }
        }
        return null
    }

    /** The answer of the apps that need no account and no player script. */
    internal fun openAnswer(videoId: String): JSONObject? {
        cache[videoId]?.let { if (System.currentTimeMillis() - it.at < CACHE_MS) return it.answer }
        // the extractor asks as the first one itself: when its streams did not play, the others go first
        val order = if (SourceFallback.usesOtherClients(videoId)) CLIENTS.drop(1) + CLIENTS.first() else CLIENTS
        for (cfg in order) for (again in 0..1) {
            val id = visitor(cfg, again == 1) ?: break
            val answer = runCatching { ask(videoId, cfg, id) }
                .onFailure { Log.w(TAG, "Fallback ${cfg.name} request failed for $videoId", it) }
                .getOrNull() ?: break
            if (isPlayable(answer)) {
                Log.i(TAG, "Rescued $videoId with ${cfg.name}")
                cache[videoId] = Cached(System.currentTimeMillis(), answer)
                return answer
            }
            val status = answer.optJSONObject("playabilityStatus")?.optString("status")
            Log.w(TAG, "Fallback ${cfg.name} had no streams for $videoId (status=$status)")
            // a used-up visitor id is changed for a new one, once
            if (status != "LOGIN_REQUIRED") break
        }
        return null
    }

    /** The addresses were refused: the next asking gets new ones. */
    internal fun forget(videoId: String) { cache.remove(videoId) }

    private fun videoIdFrom(requestBody: ByteArray?): String? {
        if (requestBody == null) return null
        val root = runCatching { JSONObject(String(requestBody)) }.getOrNull() ?: return null
        val player = root.optJSONObject("playerRequest") ?: root
        return player.optString("videoId").takeIf { it.length >= 11 }
    }

    private fun videoIdFromUrl(url: String): String? {
        Regex("""[?&]v=([A-Za-z0-9_-]{11})""").find(url)?.groupValues?.get(1)?.let { return it }
        Regex("""/(?:shorts|embed|live)/([A-Za-z0-9_-]{11})""").find(url)?.groupValues?.get(1)?.let { return it }
        val raw = url.substringAfterLast('/', "").substringBefore("?").substringBefore("&").trim()
        return raw.takeIf { it.length == 11 && it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' } }
    }

    private data class ClientConfig(
        val name: String,
        val id: String,
        val version: String,
        val userAgent: String,
        val osName: String,
        val osVersion: String,
        val deviceMake: String,
        val deviceModel: String
    )


    private fun isPlayable(player: JSONObject): Boolean {
        val status = player.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        if (!status.equals("OK", ignoreCase = true)) return false
        val streaming = player.optJSONObject("streamingData") ?: return false
        if (streaming.optString("hlsManifestUrl").isNotBlank()) return true
        // some apps get a list of qualities without an address: nothing in it can be played
        return listOf("formats", "adaptiveFormats").any { k ->
            val l = streaming.optJSONArray(k)
            l != null && (0 until l.length()).any { i -> l.optJSONObject(i)?.let { it.optString("url").isNotBlank() || it.optString("signatureCipher").isNotBlank() || it.optString("cipher").isNotBlank() } == true }
        }
    }

    private fun isBlocked(body: String): Boolean {
        val root = runCatching { JSONObject(body) }.getOrNull()
        if (root != null) {
            val player = root.optJSONObject("playerResponse") ?: root
            val status = player.optJSONObject("playabilityStatus")
            val code = status?.optString("status").orEmpty()
            val reason = status?.optString("reason").orEmpty().lowercase()
            if (code.equals("OK", ignoreCase = true)) return false
            if (code.equals("LOGIN_REQUIRED", true) ||
                code.equals("UNPLAYABLE", true) ||
                code.equals("ERROR", true) ||
                code.equals("AGE_VERIFICATION_REQUIRED", true)
            ) return true
            if ("a bot" in reason || "not a bot" in reason || "confirm you" in reason) return true

            return player.optJSONObject("streamingData") == null
        }
        val lower = body.lowercase()
        return ("login_required" in lower || "unplayable" in lower) &&
            ("a bot" in lower || "not a bot" in lower || "confirm you" in lower || "error" in lower)
    }

    private fun client(cfg: ClientConfig, visitor: String?): JSONObject = JSONObject()
        .put("clientName", cfg.name)
        .put("clientVersion", cfg.version)
        .put("clientScreen", "WATCH")
        .put("platform", "MOBILE")
        .put("deviceMake", cfg.deviceMake)
        .put("deviceModel", cfg.deviceModel)
        .put("osName", cfg.osName)
        .put("osVersion", cfg.osVersion)
        .put("hl", "en")
        .put("gl", "US")
        .apply { if (visitor != null) put("visitorData", visitor) }

    private fun ask(videoId: String, cfg: ClientConfig, visitor: String): JSONObject = post("player", JSONObject()
        .put("context", JSONObject().put("client", client(cfg, visitor)))
        .put("videoId", videoId)
        .put("contentCheckOk", true)
        .put("racyCheckOk", true), cfg)

    private fun post(endpoint: String, body: JSONObject, cfg: ClientConfig): JSONObject {
        val request = okhttp3.Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", cfg.userAgent)
            .header("X-Goog-Api-Format-Version", "2")
            .header("X-YouTube-Client-Name", cfg.id)
            .header("X-YouTube-Client-Version", cfg.version)
            .build()
        Net.client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            return JSONObject(response.body!!.string())
        }
    }
}
