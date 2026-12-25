package com.umutk.pulse.extras.ytx

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.text.HtmlCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Description
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.SubtitlesStream
import org.schabi.newpipe.extractor.stream.VideoStream
import org.schabi.newpipe.extractor.localization.DateWrapper
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import kotlin.math.abs

@Immutable
data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val channelUrl: String?,
    val thumbnail: String?,
    val avatar: String?,
    val durationSec: Long,
    val views: Long,
    val uploaded: String?,

    val localUri: String? = null,
    val isLive: Boolean = false,
)


fun VideoItem.channelId(): String? =
    channelUrl?.substringAfter("/channel/", "")?.substringBefore('?')?.takeIf { it.startsWith("UC") && it.length > 2 }

fun VideoItem.fromChannel(ref: ChannelRef): Boolean =
    channelId() == ref.id || channel.equals(ref.name, ignoreCase = true)


private val RAW_CHANNEL_ID = Regex("^UC[0-9A-Za-z_-]{22}$")
private val RAW_HANDLE = Regex("^@[\\p{L}\\p{N}._·-]{2,}$")

/** A channel "name" that is really its id, its handle or its address: YouTube (or the extractor) sometimes leaves only that. */
fun isChannelCode(s: String): Boolean {
    val t = s.trim()
    return RAW_CHANNEL_ID.matches(t) || RAW_HANDLE.matches(t) || t.contains("youtube.com/") || t.startsWith("/channel/") || t.startsWith("/@")
}

/** The name as read from an answer, with an id or address left out (a handle is kept: it is shown only until the real name is found). */
fun cleanChannelName(s: String?): String {
    val t = s?.trim().orEmpty()
    if (t.isEmpty()) return ""
    return if (RAW_HANDLE.matches(t)) t else if (isChannelCode(t)) "" else t
}

/** The handle in the channel's address ("@name"), or null. */
fun VideoItem.channelHandle(): String? =
    channelUrl?.substringAfter("/@", "")?.substringBefore('/')?.substringBefore('?')?.takeIf { it.isNotBlank() }?.let { "@$it" }

/** What to look up when the card has no real channel name: the channel id, else its handle; null when the name is already there. */
fun VideoItem.channelNameKey(): String? {
    val c = channel.trim()
    if (c.isNotEmpty() && !isChannelCode(c)) return null
    return channelId() ?: c.takeIf { RAW_CHANNEL_ID.matches(it) } ?: channelHandle() ?: c.takeIf { RAW_HANDLE.matches(it) }
}

/**
 * The channel's name to show: never a raw UC… id. When the answer had only an id or a handle, the name found for it ([ChannelNames]) is used;
 * the map is read only on that path, so the cards that already have their name never redraw when a lookup ends.
 */
fun VideoItem.displayChannel(): String {
    val c = channel.trim()
    if (c.isNotEmpty() && !isChannelCode(c)) return c
    channelNameKey()?.let { k -> ChannelNames.known[k] }?.let { return it }
    return if (RAW_HANDLE.matches(c)) c else channelHandle().orEmpty()
}

fun VideoItem.feedAvatar(): String? =
    avatar?.let(::normalizeChannelAvatarUrl)
        ?: channelId()?.let { ChannelAvatars.known[it] }

@Immutable
data class CommunityPost(
    val id: String,
    val author: String,
    val avatar: String?,
    val text: String,
    val image: String?,
    val published: String?,
    val likes: String?,
)

@Immutable
data class CommunityPage(
    val posts: List<CommunityPost>,
    val next: String?,
)

@Immutable
data class VideoDetails(
    val item: VideoItem,
    val description: String,
    val likes: Long,
    val dislikes: Long = -1L,
    val subscribers: Long,
    val related: List<VideoItem>,
    val playable: Boolean,

    val quality: String?,

    val qualities: List<Int>,

    val hdrQualities: List<Int> = emptyList(),

    val aspect: Float? = null,

    val chapters: List<Chapter> = emptyList(),
)

@Immutable
data class ChannelDetails(
    val url: String,
    val id: String,
    val name: String,
    val avatar: String?,
    val banner: String?,
    val subscribers: Long,

    val videoCount: Long = -1,

    val handle: String? = null,
    val verified: Boolean = false,
    val description: String,
    val videosTab: ListLinkHandler?,
    val liveTab: ListLinkHandler? = null,
)

fun ChannelDetails.withHeader(header: ChannelHeaderMeta): ChannelDetails = copy(
    handle = header.handle ?: handle,
    subscribers = if (header.subscribers > 0) header.subscribers else subscribers,
    videoCount = if (header.videoCount > 0) header.videoCount else videoCount,
    verified = header.verified || verified,
)

@Immutable
data class Comment(
    val id: String,

    val author: String,

    val channelId: String?,

    val name: String? = null,
    val avatar: String?,
    val text: String,
    val likes: Int,
    val ago: String?,
    val pinned: Boolean,
    val hearted: Boolean,
    val replyCount: Int,

    val repliesToken: String?,

    val liked: Boolean = false,
)

@Immutable
data class CommentsPage(val comments: List<Comment>, val total: Int, val disabled: Boolean, val next: String?)


object YouTube {
    private val service get() = ServiceList.YouTube

    fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

    








    suspend fun trending(next: String? = null): FeedPage = withContext(Dispatchers.IO) {


        val extractor = service.kioskList.getExtractorById("Trending", null)
        val items: List<StreamInfoItem>
        val nextPage: String?
        if (next == null) {
            val info = KioskInfo.getInfo(service, extractor.url)
            items = info.relatedItems.filterIsInstance<StreamInfoItem>()
            nextPage = if (info.hasNextPage()) info.nextPage.url else null
        } else {
            val more = KioskInfo.getMoreItems(service, extractor.url, Page(next))
            items = more.items.filterIsInstance<StreamInfoItem>()
            nextPage = more.nextPage?.url
        }


        val videos = items.mapNotNull { it.toVideoItem() }.filter { !it.isLive }
        FeedPage(videos, nextPage)
    }

    suspend fun search(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching { Neuro.searched(query) }
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        SearchInfo.getInfo(service, handler).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toVideoItem() }
    }

    /** YouTube's "Did you mean" for a search: the word it offers, and whether the results are already for that word (the search was corrected). */
    data class SearchHint(val suggestion: String, val corrected: Boolean)

    /** [search] with YouTube's spelling hint beside the results. */
    suspend fun searchWithHint(query: String): Pair<List<VideoItem>, SearchHint?> = withContext(Dispatchers.IO) {
        runCatching { Neuro.searched(query) }
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        val info = SearchInfo.getInfo(service, handler)
        val items = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }
        val sug = runCatching { info.searchSuggestion }.getOrNull()?.trim().orEmpty()
        items to (if (sug.isNotEmpty() && !sug.equals(query.trim(), true)) SearchHint(sug, runCatching { info.isCorrectedSearch }.getOrDefault(false)) else null)
    }

    suspend fun searchPage(query: String, pageUrl: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        if (pageUrl.isNullOrBlank()) {
            val info = SearchInfo.getInfo(service, handler)
            val items = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }.filter { !it.isLive }
            val next = if (info.hasNextPage()) info.nextPage?.url else null
            FeedPage(items, next)
        } else {
            val more = SearchInfo.getMoreItems(service, handler, Page(pageUrl))
            val items = more.items.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }.filter { !it.isLive }
            val next = more.nextPage?.url
            FeedPage(items, next)
        }
    }

    suspend fun searchMusic(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val musicQuery = if (q.contains("song", ignoreCase = true) || q.contains("music", ignoreCase = true) || q.contains("audio", ignoreCase = true) || q.contains("lyrics", ignoreCase = true)) {
            q
        } else {
            "$q official audio"
        }
        search(musicQuery).filter { video ->
            video.durationSec in 45..720 || video.durationSec == 0L
        }
    }

    /**
     * The songs to play after [track]: the same artist's other songs, never the remixes, covers or live takes of this one.
     * Uses the artist's own channel first; if there are too few, the rest of the search results by that artist, then other songs of the same search.
     */
    suspend fun sameArtistSongs(track: VideoItem, searched: List<VideoItem> = emptyList()): List<VideoItem> = withContext(Dispatchers.IO) {
        fun artist(v: VideoItem) = v.channel.replace(" - Topic", "", true).replace("VEVO", "", true).trim().lowercase()
        val noise = Regex("remix|mix\\b|cover|live|slowed|sped|nightcore|karaoke|instrumental|reverb|8d|bass boosted|edit\\b|mashup|version|acoustic|lyrics video|reaction|tutorial|playlist|full album|compilation", RegexOption.IGNORE_CASE)
        fun baseTitle(v: VideoItem) = v.title.lowercase().replace(Regex("\\(.*?\\)|\\[.*?\\]"), "").replace(Regex("official|audio|video|music|lyrics|\\bhd\\b|\\bmv\\b"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val me = artist(track)
        val myBase = baseTitle(track)
        val seen = HashSet<String>().apply { add(track.id); add(myBase) }
        fun clean(l: List<VideoItem>) = l.filter { v -> v.durationSec in 60..600 && (noise.containsMatchIn(track.title) || !noise.containsMatchIn(v.title)) && seen.add(baseTitle(v)) && v.id != track.id }
        val out = ArrayList<VideoItem>()
        val own = runCatching { searchMusic(track.channel.replace(" - Topic", "", true).trim()) }.getOrDefault(emptyList())
        out += clean(own.filter { artist(it) == me })
        if (out.size < 12) out += clean(searched.filter { artist(it) == me })
        if (out.size < 12) out += clean(runCatching { searchMusic(track.channel.replace(" - Topic", "", true).trim() + " songs") }.getOrDefault(emptyList()).filter { artist(it) == me })
        if (out.size < 6) out += clean(searched)
        out.take(30)
    }

    suspend fun searchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else service.suggestionExtractor.suggestionList(q)
    }

    suspend fun details(id: String): VideoDetails = withContext(Dispatchers.IO) {
        HdrFormats.prefetch(id)
        val info = StreamCache.getOrLoad(id)
        HdrFormats.install(id, info)
        val picked = StreamSelection.pick(info)
        val isLive = info.streamType == StreamType.LIVE_STREAM
        VideoDetails(
            item = VideoItem(
                id = id,
                title = info.name,
                channel = cleanChannelName(info.uploaderName),
                channelUrl = info.uploaderUrl,
                thumbnail = sharpenFeedThumbnail(info.thumbnails.bestUrl(), id),
                avatar = info.uploaderAvatars.bestUrl(targetWidth = 96),
                durationSec = if (isLive) 0L else info.duration,
                views = info.viewCount,
                uploaded = if (isLive) "Live" else uploadedText(info.textualUploadDate, info.uploadDate),
                isLive = isLive,
            ),
            description = info.description?.let { d ->
                if (d.type == Description.Type.HTML) HtmlCompat.fromHtml(d.content, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
                else d.content.trim()
            }.orEmpty(),
            likes = info.likeCount,
            subscribers = info.uploaderSubscriberCount,
            related = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }.let { list ->
                if (list.isNotEmpty()) list else fetchFallbackRelated(id, info.name)
            }.let { rel -> withSameChannel(id, info.uploaderUrl, cleanChannelName(info.uploaderName), rel) }.filterNot(BlockWords::hides),
            playable = picked.isPlayable,
            quality = picked.playedHeight?.let { "${it}p${if (picked.hdr) " HDR" else ""}" }
                ?: if (isLive) "Live" else null,
            qualities = StreamSelection.heights(info),
            hdrQualities = StreamSelection.hdrHeights(info),
            aspect = (if (picked.usesSeparate) picked.video else picked.muxed)
                ?.takeIf { it.width > 0 && it.height > 0 }?.let { it.width.toFloat() / it.height },
            chapters = runCatching { info.streamSegments.map { Chapter(it.title, it.startTimeSeconds * 1000L) }.sortedBy { it.startMs } }.getOrDefault(emptyList()),
        )
    }

    /**
     * The list under a video, with the channel's own other videos in it: one of the channel after each related one for the first places (the
     * related list alone wandered off to other subjects), then the rest of both. A slow or failed channel lookup leaves the related list as it was.
     */
    private suspend fun withSameChannel(id: String, channelUrl: String?, channelName: String, rel: List<VideoItem>): List<VideoItem> {
        val chId = channelUrl?.substringAfter("/channel/", "")?.substringBefore('/')?.substringBefore('?').orEmpty()
        if (chId.isBlank()) return rel
        val own = kotlinx.coroutines.withTimeoutOrNull(4000L) { runCatching { InnerTube.channelVideos(chId, null).videos }.getOrNull() }.orEmpty()
            .filter { it.id != id }.map { it.copy(channel = it.channel.ifBlank { channelName }, channelUrl = it.channelUrl ?: channelUrl) }
        if (own.isEmpty()) return rel
        val out = LinkedHashMap<String, VideoItem>()
        val a = rel.iterator(); val b = own.take(8).iterator()
        while (a.hasNext() || b.hasNext()) {
            if (a.hasNext()) a.next().let { out.putIfAbsent(it.id, it) }
            if (b.hasNext()) b.next().let { out.putIfAbsent(it.id, it) }
        }
        own.drop(8).forEach { out.putIfAbsent(it.id, it) }
        return out.values.toList()
    }

    /** Only the list under [v] (one small answer): not [details], which works out the streams of the video too (the player's script, its token page), seconds of a whole core. */
    suspend fun relatedOnly(v: VideoItem): List<VideoItem> = withContext(Dispatchers.IO) { fetchFallbackRelated(v.id, v.title) }

    private suspend fun fetchFallbackRelated(id: String, title: String): List<VideoItem> {
        val parsed = runCatching {
            val next = InnerTube.postAny("next", org.json.JSONObject().put("videoId", id))
            val list = mutableListOf<VideoItem>()
            next.walk { key, obj ->
                // YouTube's newer watch-next lists are "lockupViewModel" entries (the old compact renderers are gone from many answers): the id, title, channel, picture and length
                if (key == "lockupViewModel" && obj.optString("contentType").contains("VIDEO")) {
                    val vid = obj.optString("contentId")
                    val meta = obj.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel")
                    val videoTitle = meta?.optJSONObject("title")?.optString("content").orEmpty()
                    if (vid.length == 11 && vid != id && videoTitle.isNotBlank() && list.none { it.id == vid }) {
                        val thumbVm = obj.optJSONObject("contentImage")?.optJSONObject("thumbnailViewModel")
                        val thumb = thumbVm?.optJSONObject("image")?.optJSONArray("sources")?.let { a -> a.optJSONObject(a.length() - 1)?.optString("url") }
                        val (channel, chId) = lockupChannel(obj)
                        // the length is the badge text at the corner of the picture ("12:34")
                        var secs = 0L
                        val overlays = thumbVm?.optJSONArray("overlays")
                        if (overlays != null) for (i in 0 until overlays.length()) {
                            val badge = overlays.optJSONObject(i)?.optJSONObject("thumbnailBottomOverlayViewModel")?.optJSONArray("badges")?.optJSONObject(0)
                                ?.optJSONObject("thumbnailBadgeViewModel")?.optString("text").orEmpty()
                            if (Regex("^\\d{1,2}(:\\d{2}){1,2}$").matches(badge)) secs = badge.split(':').fold(0L) { acc, part -> acc * 60 + part.toLong() }
                        }
                        list.add(VideoItem(id = vid, title = videoTitle, channel = channel, channelUrl = chId?.let { "https://www.youtube.com/channel/$it" }, thumbnail = thumb, avatar = null, views = -1, durationSec = secs, uploaded = null))
                    }
                }
                if (key == "compactVideoRenderer" || key == "videoRenderer") {
                    val vid = obj.optString("videoId")
                    if (vid.isNotBlank() && vid != id && list.none { it.id == vid }) {
                        val videoTitle = obj.optJSONObject("title")?.let { t ->
                            t.optString("simpleText").ifBlank {
                                t.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                            }
                        }.orEmpty()
                        val channel = obj.optJSONObject("shortBylineText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                            ?: obj.optJSONObject("longBylineText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text").orEmpty()
                        val thumb = obj.optJSONObject("thumbnail")?.optJSONArray("thumbnails")?.let { arr ->
                            arr.optJSONObject(arr.length() - 1)?.optString("url")
                        }
                        if (videoTitle.isNotBlank()) {
                            list.add(
                                VideoItem(
                                    id = vid,
                                    title = videoTitle,
                                    channel = cleanChannelName(channel),
                                    channelUrl = obj.collectStrings("browseId").firstOrNull { it.startsWith("UC") }?.let { "https://www.youtube.com/channel/$it" },
                                    thumbnail = thumb,
                                    avatar = null,
                                    views = -1,
                                    durationSec = 0,
                                    uploaded = null,
                                )
                            )
                        }
                    }
                }
            }
            list
        }.getOrNull()

        if (!parsed.isNullOrEmpty()) return parsed

        // nothing in the answer: a search by the title, then by its first words (never an empty list under a video)
        return runCatching { search(title).filter { it.id != id } }.getOrDefault(emptyList()).ifEmpty {
            runCatching { search(title.split(' ').filter { it.isNotBlank() }.take(3).joinToString(" ")).filter { it.id != id } }.getOrDefault(emptyList())
        }
    }



    suspend fun channel(url: String): ChannelDetails = withContext(Dispatchers.IO) {
        val info = ChannelInfo.getInfo(service, url)
        val videosTab = info.tabs.firstOrNull { it.contentFilters.contains(ChannelTabs.VIDEOS) }
        val liveTab = info.tabs.firstOrNull { it.contentFilters.contains("streams") || it.contentFilters.contains("live") }
        ChannelDetails(
            url = url,
            id = info.id,
            name = info.name,
            avatar = info.avatars.bestUrl(targetWidth = 176),
            banner = info.banners.bestUrl(targetWidth = 1080),
            subscribers = info.subscriberCount,
            handle = handleFromChannelUrl(url),
            description = info.description.orEmpty(),
            videosTab = videosTab,
            liveTab = liveTab,
        )
    }

    private fun handleFromChannelUrl(url: String): String? {
        val path = url.substringAfter("youtube.com", url).trimStart('/')
        if (!path.startsWith("@")) return null
        return path.removePrefix("@").substringBefore('/').substringBefore('?').ifBlank { null }
    }

    



    suspend fun channelVideos(channel: ChannelDetails, token: String?): FeedPage {
        val page = InnerTube.channelVideos(channel.id, token)

        return page.copy(videos = page.videos.map {
            it.copy(channel = it.channel.ifBlank { channel.name }, avatar = it.avatar ?: channel.avatar, channelUrl = it.channelUrl ?: channel.url)
        }.filterNot(BlockWords::hides))
    }

    suspend fun channelLive(channel: ChannelDetails, token: String?): FeedPage {
        val page = InnerTube.channelLive(channel.id, token)
        return page.copy(videos = page.videos.map {
            it.copy(channel = it.channel.ifBlank { channel.name }, avatar = it.avatar ?: channel.avatar, channelUrl = it.channelUrl ?: channel.url)
        }.filterNot(BlockWords::hides))
    }

    suspend fun channelShorts(channel: ChannelDetails, token: String?): FeedPage {
        val page = InnerTube.channelShorts(channel.id, token)
        return page.copy(videos = page.videos.map {
            it.copy(channel = it.channel.ifBlank { channel.name }, avatar = it.avatar ?: channel.avatar, channelUrl = it.channelUrl ?: channel.url)
        }.filterNot(BlockWords::hides))
    }

    suspend fun channelCommunity(channel: ChannelDetails, token: String?): CommunityPage {
        return InnerTube.channelCommunity(channel.id, token)
    }

    private fun StreamInfoItem.toVideoItem(): VideoItem? {
        if (streamType != StreamType.VIDEO_STREAM && streamType != StreamType.LIVE_STREAM) return null
        val id = runCatching { service.streamLHFactory.getId(url) }.getOrNull() ?: return null
        val live = streamType == StreamType.LIVE_STREAM
        return VideoItem(
            id = id,
            title = name,
            channel = cleanChannelName(uploaderName),
            channelUrl = uploaderUrl,
            thumbnail = sharpenFeedThumbnail(thumbnails.bestUrl(), id),
            avatar = uploaderAvatars.bestUrl(targetWidth = 96),
            durationSec = if (live) 0L else duration,
            views = viewCount,
            uploaded = if (live) "Live" else uploadedText(textualUploadDate, uploadDate),
            isLive = live,
        )
    }


    private fun List<Image>.bestUrl(targetWidth: Int = 1080): String? =
        filter { it.width > 0 }.minByOrNull { abs(it.width - targetWidth) }?.url ?: firstOrNull()?.url

    



    private fun uploadedText(textual: String?, date: DateWrapper?): String? {
        val then = date?.offsetDateTime()?.toInstant()
        if (then != null) return relativeTime(then)
        if (textual != null) {
            if (ISO_DATE.containsMatchIn(textual)) return textual.substringBefore('T')
            return I18n.translateTimeAgo(textual)
        }
        return null
    }

    private val ISO_DATE = Regex("^\\d{4}-\\d{2}-\\d{2}T")

    fun relativeTime(then: Instant, now: Instant = Instant.now()): String {
        val s = Duration.between(then, now).seconds.coerceAtLeast(0)
        return when {
            s < 60 -> I18n.t("just_now", "just now")
            s < 3_600 -> I18n.timeAgo(s / 60, "minute")
            s < 86_400 -> I18n.timeAgo(s / 3_600, "hour")
            s < 7 * 86_400 -> I18n.timeAgo(s / 86_400, "day")
            s < 30 * 86_400 -> I18n.timeAgo(s / (7 * 86_400), "week")
            s < 365 * 86_400 -> I18n.timeAgo(s / (30 * 86_400), "month")
            else -> I18n.timeAgo(s / (365 * 86_400), "year")
        }
    }


    fun friendlyError(t: Throwable): String = when (t) {
        is AgeRestrictedContentException -> "This video is age-restricted and needs a YouTube account to watch."
        is GeographicRestrictionException -> "This video isn't available in your country."
        is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException ->


            "YouTube is blocking this video for a moment. Try again in a minute, or switch networks."
        is org.schabi.newpipe.extractor.exceptions.PrivateContentException -> "This video is private."


        is ContentNotAvailableException ->
            if (t.message.orEmpty().contains("member", ignoreCase = true) || t is org.schabi.newpipe.extractor.exceptions.PaidContentException)
                "This is a members-only video. YTXTube can't play members-only videos yet."
            else "This video isn't available."
        is ReCaptchaException -> "YouTube is rate-limiting requests right now. Try again in a minute."
        is IOException -> "Couldn't reach YouTube. Check your connection."
        else -> "Something went wrong loading this. Try again."
    }
}






object StreamCache {
    private const val MAX_AGE_MS = 4 * 60 * 60 * 1000L
    private class Entry(val info: StreamInfo, val loadedAt: Long)
    private val entries = ConcurrentHashMap<String, Entry>()

    



    fun invalidate(id: String) { entries.remove(id); PlayerFallback.forget(id) }


    fun invalidateAll() = entries.clear()

    fun get(id: String): StreamInfo? =
        entries[id]?.takeIf { System.currentTimeMillis() - it.loadedAt < MAX_AGE_MS }?.info

    



    private val inflight = ConcurrentHashMap<String, FutureTask<StreamInfo>>()
    private const val LOAD_TIMEOUT_MS = 20_000L
    private val loader = java.util.concurrent.Executors.newCachedThreadPool { r -> Thread(r, "ytx-extract").apply { isDaemon = true } }

    fun getOrLoad(id: String): StreamInfo {
        get(id)?.let { return it }
        val mine = FutureTask {
            try {
                StreamInfo.getInfo(ServiceList.YouTube, YouTube.watchUrl(id)).also {
                    entries[id] = Entry(it, System.currentTimeMillis())
                    Net.noteMediaHost(StreamSelection.pick(it).let { p -> (p.video ?: p.muxed)?.content })
                    CaptionTracks.put(id, CaptionTracks.fromStreamInfo(it))
                    if (it.subtitles.isEmpty()) runCatching { CaptionTracks.load(id) }
                }
            } catch (t: Throwable) {
                if (t is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException) {

                    entries.remove(id)
                    StreamInfo.getInfo(ServiceList.YouTube, YouTube.watchUrl(id)).also {
                        entries[id] = Entry(it, System.currentTimeMillis())
                        Net.noteMediaHost(StreamSelection.pick(it).let { p -> (p.video ?: p.muxed)?.content })
                        CaptionTracks.put(id, CaptionTracks.fromStreamInfo(it))
                        if (it.subtitles.isEmpty()) runCatching { CaptionTracks.load(id) }
                    }
                } else throw t
            }
        }
        val running = inflight.putIfAbsent(id, mine)
        // the extraction runs on its own thread and the caller waits a bounded time: a hung request used to leave the video on the spinner for good;
        // past the limit the caller gets a timeout (the next source is tried) while the slow one may still finish and fill the cache
        val task = running ?: mine.also { loader.execute(it) }
        try {
            return task.get(LOAD_TIMEOUT_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        } catch (e: java.util.concurrent.TimeoutException) {
            throw java.io.InterruptedIOException("loading $id took over ${LOAD_TIMEOUT_MS / 1000} s")
        } finally {
            if (running == null) inflight.remove(id, mine)
        }
    }


    /**
     * Shorts and the next-up queue can resolve several videos at once; a single prefetch thread
     * used to make the tapped video wait behind an unrelated prefetch. Four lanes keep the
     * critical one moving without hammering YouTube.
     */
    // a slow line: the guesses (next video, a pressed thumbnail, Shorts ahead) piled up in an endless queue, each fetching again and again, and the phone
    // crawled; now two run at most, eight wait (the oldest guess is dropped for a newer one), and a failed guess pauses guessing for 30 s
    private val prefetcher = java.util.concurrent.ThreadPoolExecutor(2, 2, 30L, java.util.concurrent.TimeUnit.SECONDS,
        java.util.concurrent.ArrayBlockingQueue(8), java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
    @Volatile private var pauseUntil = 0L

    fun prefetch(id: String) {
        if (get(id) != null || inflight.containsKey(id)) return
        if (System.currentTimeMillis() < pauseUntil || inflight.size >= 3) return
        prefetcher.execute {
            if (System.currentTimeMillis() < pauseUntil || get(id) != null) return@execute
            runCatching { getOrLoad(id) }.onFailure { pauseUntil = System.currentTimeMillis() + 30_000L }
        }
    }

    fun prefetchAll(ids: Iterable<String>) {
        ids.forEach(::prefetch)
    }
}





enum class PlaybackQualityMode(val label: String, val subtitle: String) {
    AUTO("Auto (Recommended)", "Optimal quality based on your network speed"),
    HIGH("High Quality", "Play in highest available quality"),
    DATA_SAVER("Data Saver", "Play in lowest quality to save data"),
    SPECIFIC("Specific Quality", "Play in chosen fixed resolution");

    val displayLabel: String get() = when (this) {
        AUTO -> I18n.t("quality_auto", "Auto (Recommended)")
        HIGH -> I18n.t("quality_high", "High Quality")
        DATA_SAVER -> I18n.t("quality_data_saver", "Data Saver")
        SPECIFIC -> I18n.t("quality_specific", "Specific Quality")
    }

    val displaySubtitle: String get() = when (this) {
        AUTO -> I18n.t("quality_auto_sub", "Optimal quality based on your network speed")
        HIGH -> I18n.t("quality_high_sub", "Play in highest available quality")
        DATA_SAVER -> I18n.t("quality_data_saver_sub", "Play in lowest quality to save data")
        SPECIFIC -> I18n.t("quality_specific_sub", "Play in chosen fixed resolution")
    }

    companion object {
        fun fromKey(key: String?): PlaybackQualityMode = when (key?.uppercase()) {
            "HIGH" -> HIGH
            "DATA_SAVER" -> DATA_SAVER
            "SPECIFIC" -> SPECIFIC
            else -> AUTO
        }
    }
}

object QualityPreference {
    private const val KEY = "quality_height"
    private const val KEY_HDR = "quality_hdr"
    private const val KEY_VIDEO_MODE = "video_quality_mode"
    private const val KEY_SHORTS_MODE = "shorts_quality_mode"
    private const val KEY_SPECIFIC_VIDEO = "specific_video_height"
    private const val KEY_SPECIFIC_SHORTS = "specific_shorts_height"
    private var prefs: SharedPreferences? = null

    @Volatile
    var height: Int? = null
        private set

    /** Prefer HDR when the screen and a decoder both support it. */
    var hdr by mutableStateOf(false)
        private set

    var videoQualityMode by mutableStateOf(PlaybackQualityMode.AUTO)
        private set

    var shortsQualityMode by mutableStateOf(PlaybackQualityMode.AUTO)
        private set

    var specificVideoHeight by mutableStateOf<Int?>(null)
        private set

    var specificShortsHeight by mutableStateOf<Int?>(null)
        private set

    /** Light playback: H.264 only, at most 1080p and 30 fps, so a weak phone plays without heating up or stalling the rest. */
    var light by mutableStateOf(true)
        private set

    fun updateLight(on: Boolean) {
        light = on
        prefs?.edit()?.putBoolean("light_playback2", on)?.apply()
    }

    val videoQualityDisplay: String
        get() = when (videoQualityMode) {
            PlaybackQualityMode.SPECIFIC -> specificVideoHeight?.let { "${it}p (${I18n.t("always", "Always")})" } ?: I18n.t("specific", "Specific")
            else -> videoQualityMode.displayLabel
        }

    val shortsQualityDisplay: String
        get() = when (shortsQualityMode) {
            PlaybackQualityMode.SPECIFIC -> specificShortsHeight?.let { "${it}p (${I18n.t("always", "Always")})" } ?: I18n.t("specific", "Specific")
            else -> shortsQualityMode.displayLabel
        }

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        height = prefs?.getInt(KEY, 0)?.takeIf { it > 0 }?.takeIf { it in QUALITY_LADDER }
        hdr = prefs?.getBoolean(KEY_HDR, HdrSupport.isSupported) ?: HdrSupport.isSupported
        videoQualityMode = PlaybackQualityMode.fromKey(prefs?.getString(KEY_VIDEO_MODE, "AUTO"))
        shortsQualityMode = PlaybackQualityMode.fromKey(prefs?.getString(KEY_SHORTS_MODE, "AUTO"))
        specificVideoHeight = prefs?.getInt(KEY_SPECIFIC_VIDEO, 0)?.takeIf { it > 0 }
        specificShortsHeight = prefs?.getInt(KEY_SPECIFIC_SHORTS, 0)?.takeIf { it > 0 }
        // on by default: H.264 (the lightest decode every phone has in hardware), so playback does not stutter; the newer codecs when it is turned off
        light = prefs?.getBoolean("light_playback2", true) ?: true
    }

    fun set(value: Int?, preferHdr: Boolean = hdr) {
        height = value
        hdr = preferHdr
        prefs?.edit()?.putInt(KEY, value ?: 0)?.putBoolean(KEY_HDR, preferHdr)?.apply()
    }

    fun updateVideoQualityMode(mode: PlaybackQualityMode) {
        videoQualityMode = mode
        prefs?.edit()?.putString(KEY_VIDEO_MODE, mode.name)?.apply()
    }

    fun updateShortsQualityMode(mode: PlaybackQualityMode) {
        shortsQualityMode = mode
        prefs?.edit()?.putString(KEY_SHORTS_MODE, mode.name)?.apply()
    }

    fun setSpecificVideoQuality(height: Int) {
        specificVideoHeight = height
        videoQualityMode = PlaybackQualityMode.SPECIFIC
        prefs?.edit()
            ?.putString(KEY_VIDEO_MODE, PlaybackQualityMode.SPECIFIC.name)
            ?.putInt(KEY_SPECIFIC_VIDEO, height)
            ?.apply()
    }

    fun setSpecificShortsQuality(height: Int) {
        specificShortsHeight = height
        shortsQualityMode = PlaybackQualityMode.SPECIFIC
        prefs?.edit()
            ?.putString(KEY_SHORTS_MODE, PlaybackQualityMode.SPECIFIC.name)
            ?.putInt(KEY_SPECIFIC_SHORTS, height)
            ?.apply()
    }
}


val QUALITY_LADDER = intArrayOf(144, 240, 360, 480, 720, 1080, 1440, 2160, 4320)





fun qualityTier(width: Int, height: Int): Int {
    if (height <= 0) return 0
    // Portrait video (Shorts) is sized by its short side: a 1080x1920 short is 1080p, not 2160p.
    val basis = when {
        width <= 0 -> height
        width < height -> width
        width.toFloat() / height > 16f / 9f + 0.02f -> width * 9 / 16
        else -> height
    }
    return QUALITY_LADDER.minByOrNull { kotlin.math.abs(it - basis) } ?: basis
}

private fun VideoStream.tier() = qualityTier(width, height)

/** Whether this rendition's real (or typical) bitrate fits the sustainable budget. */
private fun VideoStream.fitsKbps(budgetKbps: Int): Boolean {
    val bits = bitrate
    val needed = if (bits > 0) bits / 1000 else NetworkSpeed.typicalKbps(tier())
    return needed <= budgetKbps
}

private fun videoOrder(hdr: Boolean, formatRank: (MediaFormat?) -> Int): Comparator<VideoStream> =
    compareBy<VideoStream> { it.tier() }
        .thenBy { if (hdr && HdrSupport.isHdr(it)) 1 else 0 }
        .thenBy { it.fps }
        .thenBy { it.bitrate }
        .thenBy { -formatRank(it.format) }

private fun lowestFirst(formatRank: (MediaFormat?) -> Int): Comparator<VideoStream> =
    compareBy<VideoStream> { it.tier() }
        .thenBy { it.fps }
        .thenBy { it.bitrate }
        .thenBy { formatRank(it.format) }


/** Which video codecs the phone decodes in hardware (asked once per codec). */
object HwDecode {
    private val cache = HashMap<String, Boolean>()
    private fun hasHw(mime: String): Boolean = synchronized(cache) {
        cache.getOrPut(mime) {
            runCatching {
                android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.any { ci ->
                    !ci.isEncoder && ci.supportedTypes.any { it.equals(mime, true) } &&
                        (if (android.os.Build.VERSION.SDK_INT >= 29) ci.isHardwareAccelerated && !ci.isSoftwareOnly
                        else !ci.name.startsWith("OMX.google") && !ci.name.startsWith("c2.android"))
                }
            }.getOrDefault(true)
        }
    }
    fun ok(codec: String?): Boolean {
        val c = codec.orEmpty().lowercase()
        return when {
            c.startsWith("av01") -> hasHw("video/av01")
            c.startsWith("vp9") || c.startsWith("vp09") -> hasHw("video/x-vnd.on2.vp9")
            else -> true
        }
    }
}

object StreamSelection {

    private const val MAX_TIER = 2160

    data class Picked(val video: VideoStream?, val audio: AudioStream?, val muxed: VideoStream?, val hlsUrl: String? = null) {
        val isPlayable get() = (video != null && audio != null) || muxed != null || !hlsUrl.isNullOrBlank()

        val usesSeparate get() = video != null && audio != null

        val playedHeight: Int? get() = (if (usesSeparate) video?.tier() else muxed?.tier())?.takeIf { it > 0 }

        val hdr: Boolean get() = (if (usesSeparate) video else muxed)?.let(HdrSupport::isHdrCodec) == true
    }

    /**
     * HDR renditions are only used when the viewer asked for HDR and the device can show it.
     * If HDR is unavailable at the chosen height, the same height in SDR is the fallback.
     */
    private fun usableVideos(info: StreamInfo, allowHdr: Boolean): List<VideoStream> {
        val all = info.videoOnlyStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.height > 0 }
        // only what the phone decodes in hardware: AV1 or VP9 decoded in software keeps the processor busy (a phone without an AV1 chip played AV1 at three times
        // the CPU of the YouTube app, which picks H.264 or VP9 there)
        val hw0 = all.filter { HwDecode.ok(it.codec) }.ifEmpty { all }
        // light playback: the cheapest decode the phone has (H.264, up to 1080p30), the newer codecs only when nothing else is there
        val hw = if (QualityPreference.light) hw0.filter { it.codec.orEmpty().startsWith("avc") && it.height <= 1080 && it.fps <= 30 }
            .ifEmpty { hw0.filter { it.codec.orEmpty().startsWith("avc") } }.ifEmpty { hw0 } else hw0
        if (allowHdr && !QualityPreference.light) return hw
        val sdr = hw.filterNot(HdrSupport::isHdrCodec)
        return sdr.ifEmpty { hw }
    }

    fun pick(info: StreamInfo): Picked {
        val hls = info.hlsUrl?.ifBlank { null }

        fun formatRank(format: MediaFormat?) = when (format) {
            MediaFormat.MPEG_4 -> 0
            MediaFormat.WEBM -> 1
            else -> 2
        }
        val chosen = QualityPreference.height

        // Auto uses the measured throughput, not the link speed: a Wi-Fi link can report
        // hundreds of megabits while the connection behind it cannot feed 4K. A manual
        // choice still wins and is honoured as the closest rendition at or below it.
        val hdr = QualityPreference.hdr && HdrSupport.isSupported
        val videoMode = QualityPreference.videoQualityMode
        val candidates = usableVideos(info, hdr)
        val video = when {
            chosen != null -> {
                candidates
                    .filter { it.tier() <= chosen }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: candidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.SPECIFIC -> {
                val target = QualityPreference.specificVideoHeight ?: 1080
                candidates
                    .filter { it.tier() <= target }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: candidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: candidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.HIGH -> {
                candidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: candidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.DATA_SAVER -> {
                candidates.minWithOrNull(lowestFirst(::formatRank))
                    ?: candidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
            }
            else -> {
                val budget = NetworkSpeed.sustainableKbps()
                candidates
                    .filter { it.fitsKbps(budget) }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: candidates.minWithOrNull(lowestFirst(::formatRank))
            }
        }



        val audio = selectAudio(info)
        val muxedCandidates = info.videoStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        val muxed = when {
            chosen != null -> {
                muxedCandidates.filter { it.tier() <= chosen }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: muxedCandidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.SPECIFIC -> {
                val target = QualityPreference.specificVideoHeight ?: 1080
                muxedCandidates.filter { it.tier() <= target }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: muxedCandidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: muxedCandidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.HIGH -> {
                muxedCandidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: muxedCandidates.minWithOrNull(lowestFirst(::formatRank))
            }
            videoMode == PlaybackQualityMode.DATA_SAVER -> {
                muxedCandidates.minWithOrNull(lowestFirst(::formatRank))
                    ?: muxedCandidates.maxWithOrNull(videoOrder(hdr, ::formatRank))
            }
            else -> {
                val budget = NetworkSpeed.sustainableKbps()
                muxedCandidates.filter { it.fitsKbps(budget) }
                    .maxWithOrNull(videoOrder(hdr, ::formatRank))
                    ?: muxedCandidates.minWithOrNull(lowestFirst(::formatRank))
            }
        }
        return Picked(video, audio, muxed, hls)
    }

    /**
     * Every logical audio track the extractor can actually serve, Original first. One row per
     * track (highest bitrate encoding), never one per itag; untagged entries are dropped once the
     * response names real tracks, because that bucket is the same default audio arriving twice.
     */
    fun audioTracks(info: StreamInfo): List<AudioTrackOption> {
        val usable = info.audioStreams.filter {
            it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
        }
        if (usable.isEmpty()) return emptyList()
        val named = usable.any {
            !it.audioTrackId.isNullOrBlank() || !it.audioTrackName.isNullOrBlank() || it.audioLocale != null
        }
        val byKey = LinkedHashMap<String, AudioStream>()
        usable.sortedByDescending { it.averageBitrate }.forEach { stream ->
            val key = audioTrackKey(stream)
            if (named && key == "default") return@forEach
            byKey.putIfAbsent(key, stream)
        }
        return byKey.values
            .sortedWith(
                compareBy<AudioStream> { if (it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL) 0 else 1 }
                    .thenBy { if (it.format == MediaFormat.M4A) 0 else 1 }
                    .thenByDescending { it.averageBitrate },
            )
            .map { stream ->
                val original = stream.audioTrackType == null || stream.audioTrackType == AudioTrackType.ORIGINAL
                AudioTrackOption(
                    key = audioTrackKey(stream),
                    label = audioTrackLabel(stream, original),
                    detail = audioTrackDetail(stream, original),
                    stream = stream,
                )
            }
    }

    /** The alternate languages shown in the sheet; Original is its own fixed first row. */
    fun audioOptions(info: StreamInfo): List<AudioTrackOption> =
        audioTracks(info).filterNot { it.isOriginal }

    /**
     * Audio selection. Original is the default on a fresh install and stays selected until the
     * viewer explicitly chooses another track; a stale preference falls back to Original rather
     * than leaving the video silent.
     */
    fun selectAudio(info: StreamInfo): AudioStream? {
        val tracks = audioTracks(info)
        if (tracks.isEmpty()) return null
        val wanted = AudioTrackPreference.key
        if (wanted != null) {
            tracks.firstOrNull { it.key == wanted }?.let { return it.stream }
            // Preferences written by the old key format carried the itag as a suffix.
            tracks.firstOrNull { wanted.startsWith(it.key) }?.let { return it.stream }
        }
        return tracks.firstOrNull { it.isOriginal }?.stream ?: tracks.first().stream
    }

    /**
     * Shorts use the original audio and the best rendition the measured connection can
     * sustain. A muxed stream is only the fallback when the video has no separable
     * adaptive pair; it is usually capped at 360p/720p.
     */
    fun pickShorts(info: StreamInfo): Picked {
        val chosen = QualityPreference.height
        val hdr = QualityPreference.hdr && HdrSupport.isSupported
        fun order(): Comparator<VideoStream> =
            compareBy<VideoStream> { it.tier() }
                .thenBy { if (hdr && HdrSupport.isHdr(it)) 1 else 0 }
                .thenBy { it.fps }
                .thenBy { if (it.format == MediaFormat.WEBM) 1 else 0 }
                .thenBy { it.bitrate }

        fun lowest(): Comparator<VideoStream> =
            compareBy<VideoStream> { it.tier() }
                .thenBy { it.fps }
                .thenBy { it.bitrate }

        fun muxedOrder(): Comparator<VideoStream> =
            compareBy<VideoStream> { it.tier() }
                .thenBy { if (hdr && HdrSupport.isHdr(it)) 1 else 0 }
                .thenBy { it.fps }
                .thenBy { it.bitrate }

        val candidates = usableVideos(info, hdr).filter { it.tier() <= 2160 }
        val shortsMode = QualityPreference.shortsQualityMode
        val video = when {
            chosen != null -> {
                candidates.filter { it.tier() <= chosen }.maxWithOrNull(order())
                    ?: candidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.SPECIFIC -> {
                val target = QualityPreference.specificShortsHeight ?: 1080
                candidates.filter { it.tier() <= target }.maxWithOrNull(order())
                    ?: candidates.maxWithOrNull(order())
                    ?: candidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.HIGH -> {
                candidates.maxWithOrNull(order())
                    ?: candidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.DATA_SAVER -> {
                candidates.minWithOrNull(lowest())
                    ?: candidates.maxWithOrNull(order())
            }
            else -> {
                val budget = NetworkSpeed.sustainableKbps()
                candidates.filter { it.fitsKbps(budget) }.maxWithOrNull(order())
                    ?: candidates.minWithOrNull(lowest())
            }
        }
        val audio = audioTracks(info).firstOrNull { it.isOriginal }?.stream
            ?: info.audioStreams.filter { it.isUrl }
                .maxByOrNull { kotlin.math.max(it.averageBitrate, it.bitrate) }
        if (video != null && audio != null) return Picked(video, audio, null)

        val muxedCandidates = info.videoStreams.filter { it.isUrl && it.height > 0 }
        val muxed = when {
            chosen != null -> {
                muxedCandidates.filter { it.tier() <= chosen }.maxWithOrNull(muxedOrder())
                    ?: muxedCandidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.SPECIFIC -> {
                val target = QualityPreference.specificShortsHeight ?: 1080
                muxedCandidates.filter { it.tier() <= target }.maxWithOrNull(muxedOrder())
                    ?: muxedCandidates.maxWithOrNull(muxedOrder())
                    ?: muxedCandidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.HIGH -> {
                muxedCandidates.maxWithOrNull(muxedOrder())
                    ?: muxedCandidates.minWithOrNull(lowest())
            }
            shortsMode == PlaybackQualityMode.DATA_SAVER -> {
                muxedCandidates.minWithOrNull(lowest())
                    ?: muxedCandidates.maxWithOrNull(muxedOrder())
            }
            else -> {
                val budget = NetworkSpeed.sustainableKbps()
                muxedCandidates.filter { it.fitsKbps(budget) }.maxWithOrNull(muxedOrder())
                    ?: muxedCandidates.minWithOrNull(lowest())
            }
        }
        return Picked(null, null, muxed)
    }

    /** The best side-loadable caption track for the current caption language. */
    fun subtitleFor(info: StreamInfo): SubtitlesStream? {
        val usable = info.subtitles.filter {
            it.isUrl && it.content.isNotBlank() && subtitleMimeType(it) != null
        }
        if (usable.isEmpty()) return null
        val wanted = CaptionPreference.languageTag.lowercase(Locale.US)
        return usable.firstOrNull { it.languageTag.lowercase(Locale.US).startsWith(wanted) && !it.isAutoGenerated }
            ?: usable.firstOrNull { it.languageTag.lowercase(Locale.US).startsWith(wanted) }
            ?: usable.firstOrNull { !it.isAutoGenerated }
            ?: usable.first()
    }

    fun hasCaptions(info: StreamInfo): Boolean = info.subtitles.any {
        it.isUrl && it.content.isNotBlank() && subtitleMimeType(it) != null
    }

    





    fun autoLadder(info: StreamInfo, maxTier: Int = MAX_TIER): List<VideoStream> {
        val hdr = QualityPreference.hdr && HdrSupport.isSupported
        val usable = usableVideos(info, hdr).filter {
            it.tier() in 1..maxTier && it.itagItem != null
        }
        return usable.groupBy { it.tier() }
            .map { (_, sameTier) ->
                sameTier.maxWith(
                    compareBy<VideoStream> { if (hdr && HdrSupport.isHdr(it)) 2 else 0 }
                        .thenBy { it.fps * 100_000L + it.bitrate },
                )
            }
            .sortedBy { it.tier() }
    }

    fun hdrHeights(info: StreamInfo): List<Int> = HdrFormats.hdrHeights(info)

    fun heights(info: StreamInfo): List<Int> {
        val allProgressive = info.videoOnlyStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.height > 0 }
        // HDR has its own rows; these are the SDR renditions at the same heights.
        val progressive = allProgressive.filterNot(HdrSupport::isHdrCodec).map { it.tier() }
            .ifEmpty { allProgressive.map { it.tier() } }
        if (progressive.isNotEmpty()) {
            return progressive.distinct().sortedDescending()
        }
        val muxed = info.videoStreams
            .filter { it.isUrl && it.height > 0 }
            .map { it.tier() }
        if (muxed.isNotEmpty()) {
            return muxed.distinct().sortedDescending()
        }
        if (info.streamType == StreamType.LIVE_STREAM || !info.hlsUrl.isNullOrBlank()) {
            return listOf(1080, 720, 480, 360, 240, 144)
        }
        return emptyList()
    }
}





// built once: these run for every feed card as it scrolls in
private val RX_W_NUM = Regex("=w(\\d+)")
private val RX_S_NUM = Regex("=s(\\d+)")
private val RX_S_ANY = Regex("=s\\d+")
private val RX_WH_ANY = Regex("=w\\d+-h\\d+")

private val YT_VIDEO_ID_IN_THUMB = Regex("""i\.ytimg\.com/vi/([\w-]{11})/""")

fun ytVideoIdFromThumbUrl(url: String): String? = YT_VIDEO_ID_IN_THUMB.find(url)?.groupValues?.getOrNull(1)

fun isLowRungYtimgUrl(url: String): Boolean {
    val path = url.substringBefore('?')
    return "/hqdefault" in path || "/mqdefault" in path || "/default.jpg" in path
}

fun ytimgThumbnailWidth(url: String): Int {
    RX_W_NUM.find(url)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
    return when {
        "maxresdefault" in url -> 1280
        "sddefault" in url -> 640
        "hqdefault" in url -> 480
        "mqdefault" in url -> 320
        else -> 0
    }
}


fun feedThumbnailUrl(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hq720.jpg"


fun sharpenFeedThumbnail(apiUrl: String?, videoId: String): String {
    val api = apiUrl?.trim()?.ifBlank { null }

    if (api != null && isLowRungYtimgUrl(api)) return feedThumbnailUrl(videoId)
    if (api != null && ytimgThumbnailWidth(api) >= 720) return api
    if (api != null && ("googleusercontent.com" in api || "ggpht.com" in api)) {
        return upscaleGgphtThumbnail(api, 1280)
    }
    return feedThumbnailUrl(videoId)
}


fun channelAvatarEdgePx(url: String): Int =
    RX_S_NUM.find(url)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0


fun normalizeChannelAvatarUrl(url: String): String {
    if ("/ytc/" !in url || "googleusercontent.com" in url) return url
    val id = url.substringAfter("/ytc/").substringBefore("=").substringBefore("?").ifBlank { return url }
    return "https://yt3.googleusercontent.com/ytc/$id=s88-c-k-c0x00ffffff-no-rj"
}


fun sharpenChannelAvatarUrl(url: String, minEdgePx: Int): String {
    val normalized = normalizeChannelAvatarUrl(url)
    val m = RX_S_NUM.find(normalized) ?: return normalized
    val current = m.groupValues[1].toIntOrNull() ?: return normalized
    if ("/ytc/" in normalized && current > 96 && "googleusercontent.com" !in normalized) {
        return normalized.replace(RX_S_ANY, "=s96")
    }
    if (current >= minEdgePx) return normalized

    val ceiling = if ("/ytc/" in normalized && "googleusercontent.com" !in normalized) 96 else 800
    val edge = minOf(minEdgePx, ceiling).coerceAtLeast(current)
    return normalized.replace(RX_S_ANY, "=s$edge")
}

internal fun upscaleGgphtThumbnail(url: String, targetWidth: Int): String {
    val current = ytimgThumbnailWidth(url)
    if (current >= targetWidth) return url
    val height = targetWidth * 9 / 16
    return if ("=w" in url) {
        url.replace(RX_WH_ANY, "=w$targetWidth-h$height")
    } else {
        "$url=w$targetWidth-h$height"
    }
}







fun fetchDislikeCount(videoId: String): Long {
    return runCatching {
        val req = okhttp3.Request.Builder()
            .url("https://returnyoutubedislikeapi.com/votes?videoId=$videoId")
            .header("User-Agent", Net.USER_AGENT)
            .build()
        Net.client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) return@runCatching -1L
            org.json.JSONObject(r.body?.string().orEmpty()).optLong("dislikes", -1L)
        }
    }.getOrElse { -1L }
}

object SeenShorts {
    private const val PREFS_NAME = "seen_shorts_prefs"
    private const val KEY_SEEN = "seen_ids"
    private const val MAX_SEEN = 5000
    private val memorySeen = LinkedHashSet<String>()
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_SEEN, "") ?: ""
            if (saved.isNotEmpty()) {
                saved.split(",").filter { it.isNotBlank() }.forEach { memorySeen.add(it) }
            }
        }
    }

    fun markSeen(context: Context, videoId: String) {
        if (videoId.isBlank()) return
        init(context)
        synchronized(memorySeen) {
            memorySeen.remove(videoId)
            memorySeen.add(videoId)
            while (memorySeen.size > MAX_SEEN) {
                val oldest = memorySeen.firstOrNull() ?: break
                memorySeen.remove(oldest)
            }
            runCatching {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().putString(KEY_SEEN, memorySeen.joinToString(",")).apply()
            }
        }
    }

    fun isSeen(videoId: String): Boolean {
        synchronized(memorySeen) {
            return memorySeen.contains(videoId)
        }
    }

    fun allSeen(): Set<String> {
        synchronized(memorySeen) {
            return memorySeen.toSet()
        }
    }

    fun filterUnseen(videos: List<VideoItem>): List<VideoItem> {
        synchronized(memorySeen) {
            if (memorySeen.isEmpty()) return videos
            return videos.filter { it.id !in memorySeen }
        }
    }
}
