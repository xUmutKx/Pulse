package com.umutk.pulse.extras.ytx

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.umutk.pulse.extras.music.SpotiHome
import com.umutk.pulse.extras.music.SpotiItem
import com.umutk.pulse.extras.music.SpotiShelfData
import com.umutk.pulse.tr

/** The YT home in the Spotify look: the chips are the home filters, the tiles the first videos, the shelves the channels and the rest. */
@Composable
internal fun SpotiYtHome(
    videos: List<VideoItem>, filter: HomeFilter, onFilter: (HomeFilter) -> Unit, onOpen: (VideoItem) -> Unit, contentPadding: PaddingValues,
) {
    fun item(v: VideoItem) = SpotiItem(v.id, v.title, v.channel, { onOpen(v) }) { m ->
        AsyncImage(v.thumbnail, null, m.background(Color(0xFF333333)), contentScale = ContentScale.Crop)
    }
    val quick = remember(videos) { videos.take(8).map { item(it) } }
    val shelves = remember(videos) {
        val rest = videos.drop(8)
        val byChannel = rest.groupBy { it.channel }.filter { it.key.isNotBlank() && it.value.size >= 2 }.entries.take(5)
        val used = byChannel.flatMap { it.value }.toSet()
        buildList {
            byChannel.forEach { (ch, l) -> add(SpotiShelfData(ch, l.map { item(it) })) }
            val others = rest.filter { it !in used }
            others.chunked(12).take(4).forEachIndexed { i, l -> add(SpotiShelfData(if (i == 0) tr("Made for you", "Senin için") else tr("More like this", "Daha fazlası"), l.map { item(it) })) }
        }
    }
    val entries = HomeFilter.entries
    SpotiHome(entries.map { it.label }, entries.indexOf(filter), { onFilter(entries[it]) }, quick, shelves, Modifier.fillMaxSize().padding(contentPadding))
}
