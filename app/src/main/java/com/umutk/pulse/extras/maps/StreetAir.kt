package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.extras.radio.RadioDirectory
import com.umutk.pulse.extras.radio.Station
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * What is on the air: public broadcasters' own live channels on every television of the game, and internet radio (the favourites of the music player first, then what the
 * country listens to most) on radios and in cars. One player for both; it is only fetched while somebody can hear it.
 */
internal class StreetAir(private val app: Context) : StreetAirs {
    private class Channel(val name: String, val url: String)
    private val main = Handler(Looper.getMainLooper()); private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    /** The broadcasters' own streams, as their sites play them. */
    private fun channels(): List<Channel> { fun trt(n: String, id: String) = Channel(n, "https://tv-$id.medya.trt.com.tr/master.m3u8")
        val own = listOf(trt("TRT 1", "trt1"), trt("TRT Haber", "trthaber"), trt("TRT Müzik", "trtmuzik"), trt("TRT Çocuk", "trtcocuk"), trt("TRT Avaz", "trtavaz"), trt("TRT Türk", "trtturk"))
        val wide = listOf(trt("TRT World", "trtworld"), Channel("DW", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8"), Channel("France 24", "https://live.france24.com/hls/live/2037218/F24_EN_HI_HLS/master_5000.m3u8"))
        return if (StreetCulture.land == StreetCulture.Land.TURKEY) own + wide else wide + own }

    /** What was switched to, for a moment on the screen. */ var name by mutableStateOf(""); private set
    var turns by mutableStateOf(0); private set
    @Volatile override var tv = false; private set
    @Volatile override var radio = false; private set
    private var at = -1; private var station = -1; private var stations: List<Station>? = null; private var asking = false; private var failed = 0
    private var player: ExoPlayer? = null; private var closed = false

    private fun say(s: String) { name = s; turns++ }
    override fun tvNext() { main.post { if (closed) return@post; val l = channels(); if (radio) radio = false; if (!tv) { tv = true; if (at < 0) at = 0 } else at++; failed = 0; if (at >= l.size) { at = -1; tv = false; halt(); say(tr("Off", "Kapalı")) } else tune(l[at].name, l[at].url) } }
    override fun radioNext() { main.post { if (closed) return@post; val l = stations; if (l == null) { say("…"); find(); return@post }; if (l.isEmpty()) { stations = null; say(tr("No station", "İstasyon yok")); return@post }; tv = false; failed = 0; radio = true; station++
        if (station >= l.size) { station = -1; radio = false; halt(); say(tr("Off", "Kapalı")) } else tune(l[station].name, l[station].url) } }
    private fun find() { if (asking) return; asking = true; scope.launch { val mine = RadioDirectory.favourites(app); val land = when (StreetCulture.land) { StreetCulture.Land.TURKEY -> "TR"; StreetCulture.Land.FRANCE -> "FR"; StreetCulture.Land.GERMAN -> "DE"; StreetCulture.Land.BRITAIN -> "GB"; StreetCulture.Land.JAPAN -> "JP"; StreetCulture.Land.ITALY -> "IT"; StreetCulture.Land.AMERICA -> "US"; else -> "" }
        val theirs = runCatching { RadioDirectory.search("", land) }.getOrDefault(emptyList()).filter { it.url.startsWith("https") }.take(14); stations = (mine + theirs).distinctBy { it.url }; asking = false; radioNext() } }

    private fun tune(n: String, url: String) { say(n); val p = player ?: ExoPlayer.Builder(app).build().also { q -> player = q
            // a wall of small televisions needs no more dots than this, and the phone stays cool
            q.trackSelectionParameters = q.trackSelectionParameters.buildUpon().setMaxVideoSize(854, 480).setMaxVideoFrameRate(30).build()
            q.addListener(object : Player.Listener { override fun onPlayerError(e: PlaybackException) { if (closed || !tv && !radio) return; if (++failed > 5) { tv = false; radio = false; say(tr("No signal", "Yayın yok")); return }; if (tv) { val l = channels(); at = (at + 1) % l.size; tune(l[at].name, l[at].url) } else stations?.let { l -> station = (station + 1) % l.size; tune(l[station].name, l[station].url) } } }) }
        p.setVideoSurface(if (tv) surface else null); p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !tv).build()
        p.volume = 0f; p.setMediaItem(MediaItem.fromUri(url)); p.prepare(); p.playWhenReady = true; heard = System.currentTimeMillis() + 4000; main.removeCallbacks(watch); main.postDelayed(watch, 500) }
    private fun halt() { player?.stop(); player?.clearMediaItems(); fresh = false }

    // the game says how loud it is ten times a second; when it falls silent, or stops telling, the player stops fetching
    @Volatile private var loud = 0f; @Volatile private var heard = 0L; private var away = 0L
    override fun loud(v: Float) { loud = v; if (v > .004f) heard = System.currentTimeMillis() }
    private val watch = object : Runnable { override fun run() { val p = player ?: return; if (closed || !tv && !radio) return; val now = System.currentTimeMillis(); val on = now - heard < 1200
        p.volume = if (on) (loud * StreetSound.volume * 1.5f).coerceIn(0f, 1f) else 0f; if (on) { away = 0L; if (!p.playWhenReady) { p.seekToDefaultPosition(); p.prepare(); p.playWhenReady = true } } else { if (away == 0L) away = now; if (now - away > 800 && p.playWhenReady) { p.playWhenReady = false; p.stop() } }
        main.postDelayed(this, 120) } }

    // ---- the picture, on the thread that draws
    private var tex = 0; private var prog = 0; private var film: SurfaceTexture? = null; @Volatile private var surface: Surface? = null; @Volatile private var fresh = false; private val turn = FloatArray(16); private var uM = 0; private var uT = 0; private var uX = 0; private var seen = false
    private val box = ByteBuffer.allocateDirect(4 * 5 * 6).order(ByteOrder.nativeOrder()).asFloatBuffer()
    override fun lost() { tex = 0; prog = 0; val f = film; val s = surface; film = null; surface = null; fresh = false; seen = false; main.post { player?.clearVideoSurface(); s?.release(); f?.release() } }
    private fun make() { val id = IntArray(1); GLES20.glGenTextures(1, id, 0); tex = id[0]; GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex); for ((k, v) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE)) GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, k, v)
        val f = SurfaceTexture(tex); f.setDefaultBufferSize(854, 480); f.setOnFrameAvailableListener({ fresh = true }, main); film = f; val s = Surface(f); surface = s; main.post { if (tv) player?.setVideoSurface(s) }
        prog = GLES20.glCreateProgram(); for ((t, src) in listOf(GLES20.GL_VERTEX_SHADER to VS, GLES20.GL_FRAGMENT_SHADER to FS)) { val h = GLES20.glCreateShader(t); GLES20.glShaderSource(h, src); GLES20.glCompileShader(h); GLES20.glAttachShader(prog, h); GLES20.glDeleteShader(h) }
        GLES20.glBindAttribLocation(prog, 0, "aP"); GLES20.glBindAttribLocation(prog, 1, "aT"); GLES20.glLinkProgram(prog); uM = GLES20.glGetUniformLocation(prog, "uM"); uT = GLES20.glGetUniformLocation(prog, "uT"); uX = GLES20.glGetUniformLocation(prog, "uX") }
    /** On each of [screens] (the lower left corner, the lower right one, from which to which height), seen with [m]. Leaves no buffer and another program behind. */
    override fun draw(m: FloatArray, screens: List<FloatArray>) { if (!tv) return; GLES20.glActiveTexture(GLES20.GL_TEXTURE0); if (tex == 0) make(); val f = film ?: return; if (fresh) { fresh = false; runCatching { f.updateTexImage(); f.getTransformMatrix(turn); seen = true } }; if (!seen) return
        GLES20.glUseProgram(prog); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex); GLES20.glUniform1i(uX, 0); GLES20.glUniformMatrix4fv(uM, 1, false, m, 0); GLES20.glUniformMatrix4fv(uT, 1, false, turn, 0); GLES20.glDisable(GLES20.GL_BLEND); GLES20.glDisable(GLES20.GL_CULL_FACE); GLES20.glEnable(GLES20.GL_POLYGON_OFFSET_FILL); GLES20.glPolygonOffset(-1f, -4f)
        for (i in 2..3) GLES20.glDisableVertexAttribArray(i)
        for (s in screens) { box.clear(); fun v(u: Float, t: Float) { box.put(s[0] + (s[2] - s[0]) * u); box.put(s[1] + (s[3] - s[1]) * u); box.put(s[4] + (s[5] - s[4]) * t); box.put(u); box.put(t) }; v(0f, 0f); v(1f, 0f); v(1f, 1f); v(0f, 0f); v(1f, 1f); v(0f, 1f)
            box.position(0); GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, 20, box); box.position(3); GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, 20, box); GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6) }
        for (i in 2..3) GLES20.glEnableVertexAttribArray(i); GLES20.glDisable(GLES20.GL_POLYGON_OFFSET_FILL); GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0) }

    fun close() { closed = true; tv = false; radio = false; main.removeCallbacks(watch); scope.cancel(); player?.release(); player = null; surface?.release(); film?.release(); surface = null; film = null }

    private companion object {
        const val VS = "attribute vec3 aP; attribute vec2 aT; uniform mat4 uM; uniform mat4 uT; varying vec2 vT; void main(){ vT=(uT*vec4(aT,0.0,1.0)).xy; gl_Position=uM*vec4(aP,1.0); }"
        const val FS = "#extension GL_OES_EGL_image_external : require\nprecision mediump float; varying vec2 vT; uniform samplerExternalOES uX; void main(){ gl_FragColor=vec4(texture2D(uX,vT).rgb*0.96,0.0); }"
    }
}
