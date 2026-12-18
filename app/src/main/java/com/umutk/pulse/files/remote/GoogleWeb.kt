package com.umutk.pulse.files.remote

import android.webkit.CookieManager
import org.json.JSONObject

/**
 * One Google sign-in for all of Pulse: the phone's web view keeps Google's cookies for the whole app, so a sign-in made anywhere in Pulse
 * (YTX, Google Photos, Drive …) is found here and used again without asking. Cookies are kept per site as JSON ({site: cookie line}).
 */
object GoogleWeb {
    const val UA = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    val SITES = listOf(
        "https://photos.google.com/", "https://drive.google.com/", "https://clients6.google.com/", "https://docs.google.com/",
        "https://drive.usercontent.google.com/", "https://accounts.google.com/", "https://lh3.googleusercontent.com/", "https://www.google.com/",
    )

    fun parse(secret: String): Map<String, String> =
        runCatching { JSONObject(secret).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } }.getOrDefault(emptyMap())

    /** the cookie line for a host from a saved set: its own site's, else drive's / photos' (the .google.com ones are the same) */
    fun cookieFor(ck: Map<String, String>, host: String): String {
        ck["https://$host/"]?.let { return it }
        return when {
            host.endsWith("googleusercontent.com") -> ck["https://lh3.googleusercontent.com/"] ?: ck["https://drive.google.com/"] ?: ck["https://photos.google.com/"]
            host.endsWith("google.com") -> ck["https://drive.google.com/"] ?: ck["https://photos.google.com/"] ?: ck["https://www.google.com/"]
            else -> null
        }.orEmpty()
    }

    fun sapisid(ck: Map<String, String>): String? = ck.values.asSequence().flatMap { it.split(';').asSequence() }.map { it.trim() }
        .firstOrNull { it.startsWith("SAPISID=") || it.startsWith("__Secure-3PAPISID=") }?.substringAfter('=')?.takeIf { it.isNotBlank() }

    /** the cookies the app's web view holds now, when someone is signed in to Google in Pulse; null when no one is */
    fun current(): String? = runCatching {
        val cm = CookieManager.getInstance()
        val o = JSONObject()
        SITES.forEach { u -> cm.getCookie(u)?.takeIf { it.isNotBlank() }?.let { o.put(u, it) } }
        val m = parse(o.toString())
        if (sapisid(m) == null) null else o.toString()
    }.getOrNull()

    /** the signed-in account's address, when the cookies or the page tell it */
    fun hasSession(): Boolean = current() != null

    /** a folder id from a Drive link (…/folders/<id>, ?id=<id>) or a bare id */
    fun folderId(s: String): String? {
        val t = s.trim(); if (t.isEmpty()) return null
        Regex("/folders/([A-Za-z0-9_\\-]{10,})").find(t)?.let { return it.groupValues[1] }
        Regex("[?&]id=([A-Za-z0-9_\\-]{10,})").find(t)?.let { return it.groupValues[1] }
        return t.takeIf { Regex("[A-Za-z0-9_\\-]{10,}").matches(it) }
    }
}
