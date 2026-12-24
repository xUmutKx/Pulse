package com.umutk.pulse.extras.ytx

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch







@Composable
private fun AnonHomeBanner(onSignIn: () -> Unit, onSearch: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surfaceContainerLow)
            .clickable(onClick = onSignIn)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(32.dp))
        Column(Modifier.weight(1f)) {
            Text("Sign in for recommendations", fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text("Showing popular videos · Tap to personalise", color = c.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

enum class HomeFilter(val raw: String) {
    All("All"),
    Today("Today"),
    Videos("Videos"),
    Subscribed("Subscribed"),
    Live("Live");

    val label: String get() = when (this) {
        All -> I18n.t("filter_all", "All")
        Today -> I18n.t("filter_today", "Today")
        Videos -> I18n.t("filter_videos", "Videos")
        Subscribed -> I18n.t("filter_subscribed", "Subscribed")
        Live -> I18n.t("filter_live", "Live")
    }
}

@Composable
fun HomeFilterChips(
    selected: HomeFilter,
    onSelect: (HomeFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkTheme()
    val isAmoled = ThemeSettings.mode == "amoled"
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(HomeFilter.entries) { filter ->
            val isSelected = filter == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            isSelected -> if (isDark || isAmoled) Color.White else Color.Black
                            isAmoled -> Color(0xFF161616)
                            isDark -> Color(0xFF272727)
                            else -> Color(0xFFE5E5E5)
                        }
                    )
                    .pressable(pressedScale = 0.94f) { onSelect(filter) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    filter.label,
                    color = when {
                        isSelected -> if (isDark || isAmoled) Color.Black else Color.White
                        isDark || isAmoled -> Color.White
                        else -> Color(0xFF0F0F0F)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

/** The Home filters (not "All"), with what was given up left out. Plain list work: run off the main thread. */
private fun homeFilter(videos: List<VideoItem>, chosen: HomeFilter, channels: List<ChannelRef>): List<VideoItem> {
    val picked = when (chosen) {
        HomeFilter.All -> videos
        HomeFilter.Today -> videos.filter {
            val up = it.uploaded?.lowercase().orEmpty()
            up.contains("hour") || up.contains("minute") || up.contains("second") || up.contains("just now") || up.contains("1 day") || up == "today"
        }
        HomeFilter.Videos -> videos.filter { !it.isLive }
        HomeFilter.Subscribed -> {
            val channelNames = channels.map { it.name.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
            val channelIds = channels.map { it.id.trim() }.filter { it.isNotBlank() }.toSet()
            // the quick id / name sets first; the slower channel match only for what they missed
            videos.filter { video ->
                val vidId = video.channelId()
                (vidId != null && channelIds.contains(vidId)) ||
                    channelNames.contains(video.channel.trim().lowercase()) ||
                    channels.any { video.fromChannel(it) }
            }
        }
        HomeFilter.Live -> videos.filter { it.isLive }
    }
    return picked.filter(Taste::ok)
}

@Composable
fun HomeScreen(
    lib: LibraryData,
    contentPadding: PaddingValues,
    onOpen: (VideoItem) -> Unit,
    onSearch: () -> Unit,
    onSignIn: () -> Unit,
    onAccount: () -> Unit,
    scrollToTop: Int = 0,
) {
    val signedIn = Account.signedIn
    var activeFilter by remember { mutableStateOf(HomeFilter.All) }
    LaunchedEffect(signedIn) {
        if (lib.home.videos.isEmpty()) lib.home.ensureLoaded()
        if (signedIn && lib.channels.isEmpty()) lib.loadChannels()
    }
    LaunchedEffect(activeFilter) {
        if (activeFilter == HomeFilter.Subscribed && lib.channels.isEmpty()) {
            lib.loadChannels()
        }
    }
    // the filters run on a worker thread when the feed, the filter or the channels change (the channel match was a loop inside a loop on the
    // main thread, redone at every new page); "All" is the feed itself, with no copy
    val homeVideos = lib.home.videos
    val channels = lib.channels
    val chosen = activeFilter
    val filteredVideos = androidx.compose.runtime.produceState<List<VideoItem>?>(null, homeVideos, chosen, channels) {
        value = if (chosen == HomeFilter.All) null
        else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { homeFilter(homeVideos, chosen, channels) }
    }.value
    CollapsingHeaderLayout(
        resetKey = scrollToTop to (lib.home.generation to activeFilter),
        header = {
            Column(Modifier.fillMaxWidth()) {
                ScreenHeader(title = "YTXTube", brandMark = true) { HeaderActions(onSearch, onAccount) }
                HomeFilterChips(selected = activeFilter, onSelect = { activeFilter = it })
            }
        },
    ) { top ->
        when {
            filteredVideos != null && filteredVideos.isEmpty() && !lib.home.loading -> {
                Box(Modifier.fillMaxSize().padding(contentPadding.withTop(top))) {
                    EmptyState(
                        icon = if (activeFilter == HomeFilter.Subscribed) Icons.Rounded.Subscriptions else Icons.Rounded.TravelExplore,
                        title = "No ${activeFilter.label.lowercase()} videos",
                        body = if (activeFilter == HomeFilter.Subscribed)
                            "No videos from your subscribed channels were found in the current home feed."
                        else
                            "There are no ${activeFilter.label.lowercase()} videos in your home feed right now.",
                        action = { PillButton(I18n.t("show_all", "Show all"), { activeFilter = HomeFilter.All }) },
                    )
                }
            }
            else -> FeedList(
                feed = lib.home,
                contentPadding = contentPadding.withTop(top),
                onOpen = onOpen,
                scrollToTop = scrollToTop,
                indicatorTop = top,
                videos = filteredVideos,
                filterScrollKey = activeFilter,
                preview = true,
                header = {
                    if (!signedIn) {
                        item(key = "anon_banner") {
                            if (com.umutk.pulse.BuildConfig.YT_SIGNIN) AnonHomeBanner(onSignIn = onSignIn, onSearch = onSearch)
                        }
                    }
                },
            )
        }
    }
}

enum class SubFilter(val label: String) {
    Videos("Videos"),
    Live("Live"),
    Community("Community"),
}

@Composable
fun SubFilterChips(
    selected: SubFilter,
    onSelect: (SubFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkTheme()
    val isAmoled = ThemeSettings.mode == "amoled"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SubFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            isSelected -> if (isDark || isAmoled) Color.White else Color.Black
                            isAmoled -> Color(0xFF161616)
                            isDark -> Color(0xFF272727)
                            else -> Color(0xFFE5E5E5)
                        }
                    )
                    .pressable(pressedScale = 0.94f) { onSelect(filter) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    filter.label,
                    color = when {
                        isSelected -> if (isDark || isAmoled) Color.Black else Color.White
                        isDark || isAmoled -> Color.White
                        else -> Color(0xFF0F0F0F)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
fun SubscriptionsScreen(
    lib: LibraryData,
    contentPadding: PaddingValues,
    onOpen: (VideoItem) -> Unit,
    onSearch: () -> Unit,
    onSignIn: () -> Unit,
    onAccount: () -> Unit,
    scrollToTop: Int = 0,
    onOpenAllSubscriptions: () -> Unit = {},
) {
    val signedIn = Account.signedIn
    val c = MaterialTheme.colorScheme
    var selectedChannelId by remember { mutableStateOf<String?>(null) }
    var activeSubFilter by remember { mutableStateOf(SubFilter.Videos) }
    var channelCommunityPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var loadingCommunity by remember { mutableStateOf(false) }

    LaunchedEffect(signedIn) {
        if (signedIn) {
            lib.subscriptions.ensureLoaded()
            if (lib.channels.isEmpty()) lib.loadChannels()
        } else {
            selectedChannelId = null
        }
    }
    LaunchedEffect(scrollToTop) { selectedChannelId = null }
    var refreshedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lib.subscriptions.generation) { refreshedAt = System.currentTimeMillis() }
    LaunchedEffect(selectedChannelId) {
        activeSubFilter = SubFilter.Videos
        channelCommunityPosts = emptyList()
    }
    val selectedChannel = remember(selectedChannelId, lib.channels) {
        selectedChannelId?.let { id -> lib.channels.find { it.id == id } }
    }
    LaunchedEffect(activeSubFilter, selectedChannelId) {
        if (activeSubFilter == SubFilter.Community && selectedChannel != null && channelCommunityPosts.isEmpty()) {
            loadingCommunity = true
            channelCommunityPosts = runCatching { InnerTube.channelCommunity(selectedChannel.id).posts }.getOrDefault(emptyList())
            loadingCommunity = false
        }
    }
    val channelFiltered = remember(lib.subscriptions.videos, selectedChannel) {
        val ch = selectedChannel ?: return@remember null
        lib.subscriptions.videos.filter { it.fromChannel(ch) }
    }
    val filteredVideos = remember(channelFiltered, lib.subscriptions.videos, activeSubFilter) {
        val base = channelFiltered ?: lib.subscriptions.videos
        when (activeSubFilter) {
            SubFilter.Videos -> if (channelFiltered != null) channelFiltered else null
            SubFilter.Live -> base.filter { it.isLive }
            SubFilter.Community -> null
        }
    }

    CollapsingHeaderLayout(
        resetKey = scrollToTop to listOf(lib.subscriptions.generation, selectedChannelId, lib.channels.size, activeSubFilter),
        header = {
            Column(Modifier.fillMaxWidth()) {
                ScreenHeader(title = I18n.t("subscriptions", "Subscriptions")) { HeaderActions(onSearch, onAccount) }
                if (signedIn && lib.channels.isNotEmpty()) {
                    Text("Quick access", color = c.onSurface, fontSize = 17.sp, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 4.dp))
                    SubscriptionsChannelStrip(
                        channels = lib.channels,
                        selectedId = selectedChannelId,
                        onSelect = { id -> selectedChannelId = id },
                        onAll = onOpenAllSubscriptions,
                    )
                    SubFilterChips(
                        selected = activeSubFilter,
                        onSelect = { activeSubFilter = it },
                    )
                    // when the feed was last fetched
                    val mins = ((System.currentTimeMillis() - refreshedAt) / 60_000L).toInt()
                    Text("Last refreshed " + (if (mins < 1) "now" else if (mins < 60) "$mins min ago" else "${mins / 60} hr ago"), color = c.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 4.dp))
                }
            }
        },
    ) { top ->
            if (signedIn) {
                when {
                    activeSubFilter == SubFilter.Community -> {
                        when {
                            selectedChannel == null -> {
                                Box(Modifier.fillMaxSize().padding(contentPadding.withTop(top))) {
                                    EmptyState(
                                        icon = Icons.Rounded.Subscriptions,
                                        title = "Community posts",
                                        body = "Select a channel above to read its community posts and updates.",
                                    )
                                }
                            }
                            loadingCommunity -> {
                                Box(Modifier.fillMaxWidth().padding(top = top + 60.dp), Alignment.Center) {
                                    CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(36.dp))
                                }
                            }
                            channelCommunityPosts.isEmpty() -> {
                                Box(Modifier.fillMaxSize().padding(contentPadding.withTop(top))) {
                                    EmptyState(
                                        icon = Icons.Rounded.CloudOff,
                                        title = "No community posts",
                                        body = "No community posts found for ${selectedChannel.name}.",
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(contentPadding = contentPadding.withTop(top)) {
                                    items(channelCommunityPosts, key = { it.id }) { post ->
                                        CommunityCard(post)
                                    }
                                }
                            }
                        }
                    }
                    activeSubFilter == SubFilter.Live && filteredVideos.isNullOrEmpty() && !lib.subscriptions.loading -> {
                        Box(Modifier.fillMaxSize().padding(contentPadding.withTop(top))) {
                            EmptyState(
                                icon = Icons.Rounded.Subscriptions,
                                title = "No live streams",
                                body = if (selectedChannel != null) "${selectedChannel.name} isn't live right now."
                                else "None of your subscribed channels are live right now.",
                            )
                        }
                    }
                    selectedChannel != null && filteredVideos.isNullOrEmpty() && !lib.subscriptions.loading -> {
                        Box(Modifier.fillMaxSize().padding(contentPadding.withTop(top))) {
                            EmptyState(
                                icon = Icons.Rounded.Subscriptions,
                                title = "Nothing recent",
                                body = "No new uploads from ${selectedChannel.name} in this feed yet.",
                            )
                        }
                    }
                    else -> FeedList(
                        lib.subscriptions,
                        contentPadding.withTop(top),
                        onOpen,
                        scrollToTop = scrollToTop,
                        indicatorTop = top,
                        videos = filteredVideos,
                        filterScrollKey = selectedChannelId to activeSubFilter,
                    )
                }
            } else {
                LazyColumn(contentPadding = contentPadding.withTop(top)) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.Subscriptions,
                            title = "Your subscriptions",
                            body = "Sign in with Google to see new videos from the channels you follow.",
                            action = { PillButton("Sign in with Google", onSignIn) },
                        )
                    }
                }
            }
        }
}

@Composable
private fun SubscriptionsChannelStrip(
    channels: List<ChannelRef>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onAll: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
    ) {
        items(channels, key = { it.id }) { ch ->
            val selected = ch.id == selectedId
            Column(
                Modifier
                    .width(68.dp)
                    .pressable { onSelect(if (selected) null else ch.id) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChannelAvatar(ch.avatar, ch.name, size = 56, selected = selected, ringSlot = true)
                Spacer(Modifier.height(6.dp))
                Text(
                    ch.name,
                    fontSize = 12.sp,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item(key = "all_channels_action") {
            Column(
                Modifier
                    .width(68.dp)
                    .pressable(onClick = onAll),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Subscriptions,
                        contentDescription = "All channels",
                        tint = c.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "All",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun AllSubscriptionsScreen(
    channels: List<ChannelRef>,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenLocalSubs: () -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    val openChannel = LocalChannelOpener.current
    var query by remember { mutableStateOf("") }
    val word = query.trim()
    val shown = remember(channels, word) { if (word.isEmpty()) channels else channels.filter { it.name.contains(word, true) } }
    // the channels followed without the account, under the account's own
    val local = if (LocalSubs.enabled) LocalSubs.channels().filter { word.isEmpty() || it.name.contains(word, true) } else emptyList()
    Box(Modifier.fillMaxSize().background(c.surface)) {
        Column(Modifier.fillMaxSize()) {
            BackScreenHeader(onBack = onBack) {
                Text(
                    "All subscriptions",
                    modifier = Modifier.weight(1f),
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.8).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                query, { query = it }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.onSurface, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(c.surfaceVariant.copy(alpha = .6f)).padding(horizontal = 16.dp, vertical = 12.dp),
                decorationBox = { inner -> if (query.isEmpty()) Text(I18n.t("search", "Search"), color = c.onSurfaceVariant, fontSize = 16.sp); inner() },
            )
            LazyColumn(contentPadding = contentPadding) {
                items(shown, key = { it.id }) { ch ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressable(onClick = { openChannel(ch.url) })
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChannelAvatar(ch.avatar, ch.name, size = 48)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            ch.name,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (LocalSubs.enabled) {
                    item(key = "localRow") { LocalSubsRow(onOpenLocalSubs) }
                    items(local, key = { "local-" + it.id }) { ch ->
                        Row(Modifier.fillMaxWidth().pressable(onClick = { openChannel(ch.url) }).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ChannelAvatar(ch.avatar, ch.name, size = 48)
                            Spacer(Modifier.width(14.dp))
                            Text(ch.name.ifBlank { ch.id }, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/** The whole history as a page of its own, with a search box (the title or the channel): the row on the Library page shows only the first ones. */
@Composable
fun HistoryScreen(lib: LibraryData, contentPadding: PaddingValues, onBack: () -> Unit, onOpen: (VideoItem) -> Unit) {
    val c = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { lib.history.ensureLoaded() }
    val all = lib.history.videos
    val shown = remember(all.size, query) { if (query.isBlank()) all else all.filter { it.title.contains(query.trim(), true) || it.channel.contains(query.trim(), true) } }
    Box(Modifier.fillMaxSize().background(c.surface)) {
        Column(Modifier.fillMaxSize()) {
            BackScreenHeader(onBack = onBack) {
                Text(I18n.t("history", "History"), modifier = Modifier.weight(1f), fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.8).sp, maxLines = 1)
            }
            BasicTextField(
                query, { query = it }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.onSurface, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(c.surfaceVariant.copy(alpha = .6f)).padding(horizontal = 16.dp, vertical = 12.dp),
                decorationBox = { inner -> if (query.isEmpty()) Text(I18n.t("search", "Search"), color = c.onSurfaceVariant, fontSize = 16.sp); inner() },
            )
            LazyColumn(contentPadding = contentPadding) {
                items(shown, key = { it.id }) { v -> VideoRow(v, onClick = { onOpen(v) }) }
                // the account's history comes in pages: the end of the list asks for the next one (while a word is searched too)
                if (lib.history.hasMore) item(key = "more") { LaunchedEffect(shown.size) { lib.history.loadMore() }; Spacer(Modifier.height(48.dp)) }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    lib: LibraryData,
    contentPadding: PaddingValues,
    onOpen: (VideoItem) -> Unit,
    onOpenPlaylist: (PlaylistRef) -> Unit,
    onOpenChannel: (String) -> Unit = {},
    onOpenAllSubscriptions: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenLocalSubs: () -> Unit = {},
    onSearch: () -> Unit,
    onSignIn: () -> Unit,
    onAccount: () -> Unit,
    scrollToTop: Int = 0,
) {
    val signedIn = Account.signedIn
    // signed out the History row shows what was watched on this phone; after signing in it is loaded again from the account
    var wasSignedOut by remember { mutableStateOf(!signedIn) }
    LaunchedEffect(signedIn) {
        if (!signedIn) {
            val justSignedOut = !wasSignedOut
            wasSignedOut = true
            if (justSignedOut) lib.history.refresh() else lib.history.ensureLoaded()
        }
        if (signedIn) {
            if (wasSignedOut) { wasSignedOut = false; lib.history.refresh() } else lib.history.ensureLoaded()
            if (lib.playlists.isEmpty()) lib.loadPlaylists()
            if (lib.channels.isEmpty()) lib.loadChannels()
        }
    }
    CollapsingHeaderLayout(
        resetKey = scrollToTop to lib.history.generation,
        header = { ScreenHeader(title = I18n.t("tab_library", "Library")) { HeaderActions(onSearch, onAccount) } },
    ) { top ->
        PullToRefresh(
            enabled = signedIn,
            refreshing = lib.history.refreshing,
            onRefresh = { lib.history.refresh(); lib.loadPlaylists(); lib.loadChannels() },
            topPadding = top,
        ) {
        LazyColumn(state = rememberScrollToTop(scrollToTop), contentPadding = contentPadding.withTop(top)) {
            // with an account the subscriptions below are the ones that count; without one the row stands only when there is something in it
            if (LocalSubs.enabled && !signedIn && LocalSubs.channels().isNotEmpty()) item(key = "localSubs") { LocalSubsRow(onOpenLocalSubs) }
            if (!signedIn) {
                if (lib.history.videos.isNotEmpty()) {
                    item(key = "historyTitleLocal") {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            SectionTitle(I18n.t("history", "History"), modifier = Modifier.padding(0.dp))
                            Text("All", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenHistory() }.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    item(key = "historyLocal") {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(lib.history.videos.take(20), key = { "h-" + it.id }) { video -> HistoryCard(video) { onOpen(video) } }
                        }
                    }
                }
                item {
                    EmptyState(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Your library",
                        body = "Sign in with Google for your history, Watch later, liked videos and playlists.",
                        action = { PillButton("Sign in with Google", onSignIn) },
                    )
                }
                return@LazyColumn
            }
            item(key = "historyTitle") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    SectionTitle(I18n.t("history", "History"), modifier = Modifier.padding(0.dp))
                    Text("All", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenHistory() }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            item(key = "history") {
                val history = lib.history.videos
                when {
                    history.isNotEmpty() -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(history.take(20), key = { "h-" + it.id }) { video -> HistoryCard(video) { onOpen(video) } }
                    }
                    lib.history.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp, modifier = Modifier.size(28.dp))
                    }
                    else -> Text(
                        lib.history.error ?: "Nothing watched yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            if (lib.channels.isNotEmpty()) {
                item(key = "subscriptionsTitle") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionTitle(I18n.t("subscriptions", "Subscriptions"), modifier = Modifier.padding(0.dp))
                        Text(
                            "All",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenAllSubscriptions() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                item(key = "subscriptions") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(lib.channels, key = { "sub-" + it.id }) { ch ->
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .clickable { ch.url?.let(onOpenChannel) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ChannelAvatar(ch.avatar, ch.name, size = 56)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    ch.name,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "playlistsTitle") { SectionTitle("Playlists") }
            val pinned = listOf(
                PlaylistRef("WL", "Watch later", null, null),
                PlaylistRef("MDL", "YTX Music Downloads", null, null),
                PlaylistRef("LL", "Liked videos", null, null),
            )
            items((pinned + lib.playlists).chunked(2), key = { row -> row.joinToString { it.id } }) { row ->
                Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { pl -> PlaylistTile(pl, Modifier.weight(1f)) { onOpenPlaylist(pl) } }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        }
    }
}

@Composable
private fun HistoryCard(video: VideoItem, onClick: () -> Unit) {
    val menu = LocalVideoMenu.current
    Column(Modifier.width(168.dp).prefetchOnPress(video.id).pressable(pressedScale = 0.97f, onLongClick = { menu(video) }, onClick = onClick)) {
        Box {
            Thumbnail(video.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 12)
            DurationPill(video.durationSec, Modifier.align(Alignment.BottomEnd).padding(6.dp), small = true)
        }
        Spacer(Modifier.height(7.dp))
        Text(DeArrow.title(video.id, video.title), fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaylistTile(playlist: PlaylistRef, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    val (icon, tone) = when (playlist.id) {
        "WL" -> Icons.Rounded.WatchLater to c.primaryContainer
        "MDL" -> Icons.Rounded.MusicNote to c.tertiaryContainer
        "LL" -> Icons.Rounded.ThumbUp to c.secondaryContainer
        "DL" -> Icons.Rounded.Download to c.secondaryContainer
        else -> Icons.AutoMirrored.Rounded.PlaylistPlay to c.secondaryContainer
    }
    Column(
        modifier = modifier
            .height(132.dp)
            .pressable(pressedScale = 0.97f, onClick = onClick)
            .clip(shape)
            .background(c.surfaceContainerLow)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (playlist.thumbnail != null) {
            Thumbnail(playlist.thumbnail, Modifier.size(width = 72.dp, height = 44.dp), radius = 12, dearrow = false)
        } else {
            Box(Modifier.size(52.dp).clip(CookieShape).background(tone), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = contentColorFor(tone))
            }
        }
        Column {
            Text(playlist.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            playlist.subtitle?.let { Text(it, color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        }
    }
}


@Composable
fun PlaylistScreen(
    playlist: PlaylistRef,
    feed: FeedState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (VideoItem) -> Unit,
    channelAvatarSeed: Map<String, String?> = emptyMap(),
    onPlayAll: (List<VideoItem>, Boolean) -> Unit = { _, _ -> },
) {
    LaunchedEffect(playlist.id) { feed.ensureLoaded() }
    val avatarSeed = remember(channelAvatarSeed) { channelAvatarSeed }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    CollapsingHeaderLayout(
        resetKey = feed.generation,
        header = {
        BackScreenHeader(onBack = onBack) {
            Text(
                playlist.title,
                modifier = Modifier.weight(1f),
                fontFamily = RoundedHeavy, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.8).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        },
    ) { top ->
        if (feed.videos.isEmpty() && !feed.loading && feed.error == null && !feed.hasMore) {
            val icon = if (playlist.id == "DL") Icons.Rounded.Download else Icons.Rounded.VideoLibrary
            val title = if (playlist.id == "DL") "No downloads yet" else "Nothing here yet"
            val body = if (playlist.id == "DL") "Downloaded videos will appear here." else "Videos you add to this playlist will show up here."
            Box(Modifier.padding(top = top)) { EmptyState(icon, title, body) }
        } else {
            FeedList(feed, contentPadding.withTop(top), onOpen, indicatorTop = top, channelAvatarSeed = avatarSeed, compact = true, header = {
                // the playlist's cover on top, its title and size, play all / shuffle, and the share button
                if (feed.videos.isNotEmpty()) item(key = "pl_head") {
                    val c = MaterialTheme.colorScheme
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val total = feed.videos.sumOf { it.durationSec }
                    val len = (total / 3600).let { h -> val m = (total % 3600) / 60; if (h > 0) "$h hr $m min" else "$m min" }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        coil.compose.AsyncImage(feed.videos.first().thumbnail, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(28.dp)).background(c.surfaceContainerHighest), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Text(playlist.title, fontWeight = FontWeight.Medium, fontSize = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 18.dp))
                        Text(
                            listOfNotNull(feed.videos.first().channel.ifBlank { null }, "${feed.videos.size}${if (feed.hasMore) "+" else ""} videos", if (total > 0) len else null).joinToString(" · "),
                            fontSize = 15.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp)).background(c.onSurface).pressable { onPlayAll(feed.videos, false) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = c.surface)
                                Text("  Play all", color = c.surface, fontSize = 17.sp)
                            }
                            Row(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp)).background(c.surfaceContainerHighest).pressable { onPlayAll(feed.videos, true) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shuffle, null, tint = c.onSurface)
                                Text("  Shuffle", color = c.onSurface, fontSize = 17.sp)
                            }
                        }
                        if (playlist.id != "DL") Row(Modifier.padding(top = 10.dp)) {
                            Box(Modifier.size(48.dp).clip(CircleShape).pressable {
                                runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "https://www.youtube.com/playlist?list=${playlist.id}"), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Share, "Share", tint = c.onSurface) }
                        }
                    }
                }
            })
        }
    }
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        modifier = Modifier.pressable(onClick = onClick).padding(8.dp),
    )
}




@Stable
class SearchState(private val scope: CoroutineScope) {
    var query by mutableStateOf("")
        private set
    var submitted by mutableStateOf("")
        private set
    var results by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var suggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var suggestionsLoading by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var generation by mutableStateOf(0)
        private set
    /** Playlists instead of videos (the playlist button in the search bar). */
    var playlistsMode by mutableStateOf(false)
        private set
    var playlists by mutableStateOf<List<PlaylistRef>>(emptyList())
        private set
    /** YouTube's "Did you mean" for the last search (null when it offered none). */
    var hint by mutableStateOf<YouTube.SearchHint?>(null)
        private set
    fun togglePlaylists() { playlistsMode = !playlistsMode; if (submitted.isNotEmpty()) { query = submitted; submit() } }
    private var job: Job? = null
    private var suggestJob: Job? = null

    fun reset() {
        job?.cancel()
        suggestJob?.cancel()
        query = ""
        submitted = ""
        results = emptyList()
        suggestions = emptyList()
        suggestionsLoading = false
        loading = false
        error = null
    }

    fun updateQuery(text: String) {
        YtxQuiet.touched()
        query = text
        suggestJob?.cancel()
        if (text.isBlank()) {
            suggestions = emptyList()
            suggestionsLoading = false
            if (submitted.isNotEmpty() || results.isNotEmpty() || error != null || loading) {
                submitted = ""
                results = emptyList()
                error = null
                loading = false
                job?.cancel()
            }
            return
        }
        suggestJob = scope.launch {
            delay(220)
            suggestionsLoading = true
            runCatching { YouTube.searchSuggestions(text) }
                .onSuccess { suggestions = it }
                .onFailure { suggestions = emptyList() }
            suggestionsLoading = false
        }
    }

    fun submit() {
        val q = query.trim()
        if (q.isEmpty()) return
        SearchHistory.add(q)
        suggestJob?.cancel()
        suggestions = emptyList()
        suggestionsLoading = false
        submitted = q
        loading = true
        error = null
        hint = null
        job?.cancel()
        job = scope.launch {
            if (playlistsMode) runCatching { InnerTube.searchPlaylists(q) }
                .onSuccess { playlists = it; generation++ }
                .onFailure { error = YouTube.friendlyError(it) }
            else runCatching { YouTube.searchWithHint(q) }
                .onSuccess { results = it.first.filterNot(BlockWords::hides); hint = it.second; generation++ }
                .onFailure { error = YouTube.friendlyError(it) }
            loading = false
        }
    }
}

@Composable
fun SearchScreen(
    state: SearchState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (VideoItem) -> Unit,
    scrollToTop: Int = 0,
) {
    val c = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val view = LocalView.current
    val searchFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) { SearchHistory.init(context) }
    fun showSearchKeyboard() {
        scope.launch {
            delay(80)
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        }
    }
    LaunchedEffect(Unit) { showSearchKeyboard() }



    fun submit() {
        focus.clearFocus(force = true)
        keyboard?.hide()
        view.postDelayed({
            view.context.getSystemService(InputMethodManager::class.java)
                ?.hideSoftInputFromWindow(view.windowToken, 0)
        }, 120)
        state.submit()
    }
    Box(Modifier.fillMaxSize().background(c.surface).overlayTouchBlock()) {

    CollapsingHeaderLayout(
        resetKey = scrollToTop to state.generation,
        header = {
            BackScreenHeader(onBack = onBack) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainerHigh)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = c.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (state.query.isEmpty()) {
                            Text(
                                "Search YouTube",
                                color = c.onSurfaceVariant,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = state::updateQuery,
                            singleLine = true,
                            textStyle = TextStyle(color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(c.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submit() }, onDone = { submit() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocus)
                                .onPreviewKeyEvent { e ->
                                    if (e.key == Key.Enter || e.key == Key.NumPadEnter) {
                                        if (e.type == KeyEventType.KeyDown) submit()
                                        true
                                    } else false
                                },
                        )
                    }
                    // playlists instead of videos: the button is filled while it is on
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                            .background(if (state.playlistsMode) c.primary.copy(alpha = 0.18f) else Color.Transparent)
                            .pressable { state.togglePlaylists() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, "Playlists", tint = if (state.playlistsMode) c.primary else c.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
                    if (state.query.isNotEmpty()) {
                        Box(
                            modifier = Modifier.size(40.dp).pressable {
                                state.updateQuery("")
                                showSearchKeyboard()
                            },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Close, "Clear", tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                    }
                }
            }
        },
    ) { top ->
        val draft = state.query.isNotBlank() &&
            (state.submitted.isEmpty() || state.query.trim() != state.submitted.trim())
        Box(Modifier.fillMaxSize()) {
        Box(Modifier.padding(top = if (!draft && state.results.isNotEmpty() && state.error == null && !state.playlistsMode) 0.dp else top)) {
        when {
            !draft && state.playlistsMode && state.submitted.isNotEmpty() && state.error == null -> {
                val openPl = LocalPlaylistOpener.current
                if (state.loading && state.playlists.isEmpty()) Box(Modifier.fillMaxWidth().padding(top = 32.dp), Alignment.Center) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(32.dp))
                } else if (state.playlists.isEmpty()) EmptyState(icon = Icons.Rounded.Search, title = "No playlists", body = "Nothing found for this search.")
                else LazyColumn(contentPadding = contentPadding) {
                    items(state.playlists, key = { "pl-" + it.id }) { pl -> PlaylistRow(pl) { openPl(pl) } }
                }
            }
            draft -> {
                val matchingHistory = SearchHistory.queries.filter {
                    it.contains(state.query.trim(), ignoreCase = true)
                }
                val nonHistorySuggestions = state.suggestions.filterNot { s ->
                    matchingHistory.any { it.equals(s, ignoreCase = true) }
                }

                if (state.suggestionsLoading && state.suggestions.isEmpty() && matchingHistory.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(top = 32.dp), Alignment.Center) {
                        CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(32.dp))
                    }
                } else if (state.suggestions.isEmpty() && matchingHistory.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Keep typing",
                        body = "Suggestions appear as you enter a search.",
                    )
                } else {
                    LazyColumn(contentPadding = contentPadding) {
                        itemsIndexed(matchingHistory, key = { i, it -> "hist-$i-$it" }) { _, query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressable {
                                        state.updateQuery(query)
                                        submit()
                                    }
                                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    "Recent search",
                                    tint = c.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    query,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .pressable { SearchHistory.remove(query) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = c.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        itemsIndexed(nonHistorySuggestions, key = { i, it -> "sug-$i-$it" }) { _, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressable {
                                        state.updateQuery(suggestion)
                                        submit()
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    null,
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    suggestion,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            state.loading && state.results.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), Alignment.Center) {
                CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(36.dp))
            }
            state.error != null -> EmptyState(
                icon = Icons.Rounded.CloudOff,
                title = "Search didn't load",
                body = state.error.orEmpty(),
                action = { PillButton("Try again", { state.submit() }) },
            )
            state.submitted.isEmpty() -> {
                val history = SearchHistory.queries
                if (history.isNotEmpty()) {
                    LazyColumn(contentPadding = contentPadding) {
                        item(key = "historyHeader") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Recent searches",
                                    fontFamily = RoundedHeavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = c.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .pressable { SearchHistory.clear() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        "Clear all",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = c.primary,
                                    )
                                }
                            }
                        }
                        itemsIndexed(history, key = { i, it -> "hist-$i-$it" }) { _, query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressable {
                                        state.updateQuery(query)
                                        submit()
                                    }
                                    .padding(start = 20.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    null,
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    query,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .pressable { SearchHistory.remove(query) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, "Remove", tint = c.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                } else {
                    EmptyState(
                        icon = Icons.Rounded.TravelExplore,
                        title = "Search YouTube",
                        body = "Results play straight away, with no ads and no sign-in.",
                    )
                }
            }
            state.results.isEmpty() -> EmptyState(
                icon = Icons.Rounded.History,
                title = "Nothing found",
                body = "No videos matched “${state.submitted}”.",
            )
            else -> {
                val list = rememberScrollToTop(scrollToTop)
                LaunchedEffect(state.generation) { list.scrollToItem(0) }
                LazyColumn(state = list, contentPadding = contentPadding.withTop(top)) {
                state.hint?.let { h ->
                    item(key = "didYouMean") {
                        Row(
                            modifier = Modifier.fillMaxWidth().pressable(enabled = !h.corrected) { state.updateQuery(h.suggestion); submit() }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (h.corrected) com.umutk.pulse.tr("Showing results for ", "Şunun sonuçları gösteriliyor: ") else com.umutk.pulse.tr("Did you mean ", "Bunu mu demek istediniz: "),
                                fontSize = 14.sp, color = c.onSurfaceVariant,
                            )
                            Text(h.suggestion, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                items(state.results, key = { it.id }) { video ->
                    VideoCard(video, onClick = {
                        val currentQuery = state.submitted.trim().ifEmpty { state.query.trim() }
                        if (currentQuery.isNotEmpty()) {
                            SearchHistory.add(currentQuery)
                        }
                        onOpen(video)
                    })
                }
            }
            }
        }
        }
        }
    }
    }
}
