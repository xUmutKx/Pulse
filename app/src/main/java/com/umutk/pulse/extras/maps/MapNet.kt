package com.umutk.pulse.extras.maps

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.module.http.HttpRequestUtil
import java.util.concurrent.TimeUnit

/**
 * The map's own line to the tile servers. MapLibre's plain one shares a single connection for all tiles and never asks whether it is still alive: after a change
 * from Wi-Fi to mobile data every tile waited on the dead one, and the map stayed at the rough shapes of a far zoom level. Here a silent connection is dropped
 * after some seconds, and what failed is asked for again at once instead of after MapLibre's ever longer pauses.
 */
object MapNet {
    private var client: OkHttpClient? = null

    /** Before the first map view. */
    @Synchronized fun install() {
        if (client != null) return
        val c = OkHttpClient.Builder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 20 })
            .connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS).callTimeout(40, TimeUnit.SECONDS).pingInterval(5, TimeUnit.SECONDS).build()
        client = c; runCatching { HttpRequestUtil.setOkHttpClient(c) }
    }

    /** What failed goes out again now. On the main thread. */
    // MapLibre.setConnected(true/null) made the engine ask Java from its own worker threads; a Java error there ends the process with
    // "jni::PendingJavaException" (Maps closed twice at 17:44 on 2.8.55). The pool is emptied instead: the next tile opens a new connection.
    private fun again() { client?.connectionPool?.let { p -> Thread { runCatching { p.evictAll() } }.start() } }

    /** Watches [view] while it is open: a new network, or a picture still not whole after a while, asks again. Returns what ends it. */
    fun watch(c: Context, view: MapView): () -> Unit {
        val h = Handler(Looper.getMainLooper()); var whole = false; var tries = 0; var on = true
        val done = MapView.OnDidFinishRenderingMapListener { fully -> whole = fully; if (fully) tries = 0 }
        val moved = MapView.OnCameraDidChangeListener { whole = false; tries = 0 }
        val tick = object : Runnable { override fun run() { if (!on) return; if (!whole && tries < 20 && view.isShown) { tries++; again() }; h.postDelayed(this, 10_000) } }
        view.addOnDidFinishRenderingMapListener(done); view.addOnCameraDidChangeListener(moved); h.postDelayed(tick, 10_000)
        val cm = c.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() { override fun onAvailable(network: Network) { client?.connectionPool?.let { p -> Thread { runCatching { p.evictAll() } }.start() }; h.postDelayed({ if (on) again() }, 600) } }
        val asked = android.os.Build.VERSION.SDK_INT >= 24 && runCatching { cm!!.registerDefaultNetworkCallback(cb) }.isSuccess
        return { on = false; h.removeCallbacks(tick); if (asked) runCatching { cm?.unregisterNetworkCallback(cb) }
            runCatching { view.removeOnDidFinishRenderingMapListener(done); view.removeOnCameraDidChangeListener(moved) } }
    }
}
