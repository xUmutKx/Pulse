package com.umutk.pulse.extras.ytx

/*
 * The Home feed card, written again for scrolling: per card one click node (no composed modifiers, no pointer watcher), a picture request
 * made once per video and kept, the duration as a plain overlay, and every value that changes on its own (the channel picture found later,
 * the resume place, the muted preview) read in its own small part so a change redraws only that part, never the whole card or the list.
 */

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.roundToInt

/** Picture requests made once per address and size and kept: a card that scrolls back in finds its request (and Coil its memory entry) at once. */
private object FeedRequests {
    private val cache = object : android.util.LruCache<String, ImageRequest>(400) {}

    fun get(ctx: android.content.Context, url: String, w: Int, h: Int): ImageRequest {
        val key = "$w:$url"
        cache.get(key)?.let { return it }
        return ImageRequest.Builder(ctx.applicationContext).data(url).size(w, h).crossfade(false)
            .memoryCacheKey(key)
            .build().also { cache.put(key, it) }
    }
}

private fun thumbTries(url: String?, id: String): List<String> =
    listOfNotNull(sharpenFeedThumbnail(url, id), "https://i.ytimg.com/vi/$id/hqdefault.jpg", "https://i.ytimg.com/vi/$id/mqdefault.jpg", url).distinct()

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FastFeedCard(video: VideoItem, open: (VideoItem) -> Unit, preview: Boolean) {
    val c = MaterialTheme.colorScheme
    val menu = LocalVideoMenu.current
    val view = LocalView.current
    // the channel's name (its lookup is read only by the cards that came without one, so a name found later redraws just those)
    val channelName = video.displayChannel()
    val meta = remember(video, channelName) { metaLine(channelName, video.views, video.uploaded, video.isLive) }
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onLongClick = { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); menu(video) },
                onClick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); StreamCache.prefetch(video.id); open(video) },
            )
            .padding(bottom = 16.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(c.surfaceContainerHighest)) {
            FeedThumb(video)
            DurationPill(video.durationSec, Modifier.align(Alignment.BottomEnd).padding(8.dp), isLive = video.isLive)
            ResumeBar(video.id, Modifier.align(Alignment.BottomStart))
            if (preview) FeedPreviewLayer(video.id)
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
            FeedAvatar(video, channelName)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(DeArrow.title(video.id, video.title), fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(meta, color = c.onSurfaceVariant, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(40.dp).clickable(interactionSource = null, indication = null) { menu(video) }, contentAlignment = Alignment.Center) {
                com.umutk.pulse.PIcon("more", c.onSurfaceVariant, 20.dp)
            }
        }
    }
}

/** The video's picture at the size it is drawn; a missing one goes on to the plain pictures every video has. */
@Composable
private fun FeedThumb(video: VideoItem) {
    val ctx = LocalContext.current
    val w = feedPictureWidthPx()
    val other = if (video.isLive) emptyList() else DeArrow.pictures(video.id)
    val tries = remember(video.id, video.thumbnail, other) { other + thumbTries(video.thumbnail, video.id) }
    var attempt by remember(tries) { mutableIntStateOf(0) }
    val url = tries.getOrNull(attempt) ?: return
    AsyncImage(
        model = FeedRequests.get(ctx, url, w, w * 9 / 16),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onError = { if (attempt < tries.size - 1) attempt++ },
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
    )
}

/** The channel picture (found a moment later for many videos: only this part redraws then), tapping it opens the channel. */
@Composable
private fun FeedAvatar(video: VideoItem, channelName: String) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val openChannel = LocalChannelOpener.current
    val px = with(LocalDensity.current) { 72.dp.toPx().roundToInt() }
    val raw = video.feedAvatar()
    val url = remember(raw, px) { raw?.let { sharpenChannelAvatarUrl(normalizeChannelAvatarUrl(it), px.coerceIn(88, 240)) } }
    val letter = remember(channelName) { channelName.trim().trimStart('@').take(1).uppercase() }
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(c.tertiaryContainer)
            .clickable(enabled = video.channelUrl != null, interactionSource = null, indication = null) { video.channelUrl?.let(openChannel) },
        contentAlignment = Alignment.Center,
    ) {
        if (url == null) Text(letter, color = c.onTertiaryContainer, fontWeight = FontWeight.Black, fontSize = 14.sp)
        else AsyncImage(model = FeedRequests.get(ctx, url, px, px), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp))
    }
}

/** The muted preview over the picture, read here alone: the card that starts or stops playing is the only one drawn again. */
@Composable
private fun FeedPreviewLayer(id: String) {
    if (HomePreview.active != id) return
    HomePreviewSurface(id, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
}
