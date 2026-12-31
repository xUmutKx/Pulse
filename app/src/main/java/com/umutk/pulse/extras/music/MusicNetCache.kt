package com.umutk.pulse.extras.music

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * The online songs' sound kept for a while (a few hundred MB, the oldest goes first). A long video cut into its songs plays each song from the same address:
 * the next one starts from what is already here instead of opening the stream and reading its index again, so there is no long wait between them.
 * Files of the phone and the person's servers are read as they are, never copied in.
 */
@androidx.annotation.OptIn(UnstableApi::class)
object MusicNetCache {
    private const val MAX_BYTES = 300L * 1024L * 1024L
    @Volatile private var cache: SimpleCache? = null

    @Synchronized
    private fun cache(c: Context): SimpleCache? = cache ?: runCatching {
        SimpleCache(File(c.cacheDir, "music_net"), LeastRecentlyUsedCacheEvictor(MAX_BYTES), StandaloneDatabaseProvider(c))
    }.getOrNull()?.also { cache = it }

    /** [upstream] for everything, with http(s) addresses read through the cache. */
    fun factory(c: Context, upstream: DataSource.Factory): DataSource.Factory {
        val app = c.applicationContext
        val store = cache(app) ?: return upstream
        val cached = CacheDataSource.Factory().setCache(store).setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return DataSource.Factory { Split(cached.createDataSource(), upstream.createDataSource()) }
    }

    /** Picks the cached reader for an internet address and the plain one for anything else, when the source is opened. */
    private class Split(private val net: DataSource, private val plain: DataSource) : DataSource {
        private var active: DataSource = plain
        override fun addTransferListener(transferListener: TransferListener) { net.addTransferListener(transferListener); plain.addTransferListener(transferListener) }
        override fun open(dataSpec: DataSpec): Long {
            val s = dataSpec.uri.scheme?.lowercase()
            active = if (s == "http" || s == "https") net else plain
            return active.open(dataSpec)
        }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = active.read(buffer, offset, length)
        override fun getUri() = active.uri
        override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders
        override fun close() = active.close()
    }
}
