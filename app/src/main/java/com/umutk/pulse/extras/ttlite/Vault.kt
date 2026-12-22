package com.umutk.pulse.extras.ttlite

import android.content.Context
import android.os.Build
import com.umutk.pulse.extras.ytx.SecureStore
import java.util.concurrent.ConcurrentHashMap

/**
 * What belongs to an account (tokens, name, number, the last figures): encrypted with a key of the Android Keystore.
 * Android 5 has no such key and a phone's Keystore can fail; the values then stay in memory only and the user signs in again next time.
 * Shared by TT Lite and TC mini, each with its own [file].
 */
internal class Vault(c: Context, file: String) {
    private val mem = MEM.getOrPut(file) { ConcurrentHashMap() }
    private val disk = if (Build.VERSION.SDK_INT >= 23) SecureStore(c.applicationContext, file) else null

    fun get(k: String): String = mem[k] ?: synchronized(LOCK) {
        mem[k] ?: runCatching { disk?.get(k) }.getOrNull().orEmpty().also { mem[k] = it }
    }

    fun put(k: String, v: String) = synchronized(LOCK) {
        mem[k] = v
        // an old value never stays behind a new one that could not be written
        if (v.isEmpty() || runCatching { disk?.put(k, v) }.isFailure) runCatching { disk?.put(k, null) }
        Unit
    }

    private companion object {
        val MEM = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()
        val LOCK = Any()
    }
}
