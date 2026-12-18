package com.umutk.pulse.extras.ytx

/*
 * Why a slow scroll stuttered and a fast one did not: the list builds the next card ahead of time only when the time left in a frame is longer than
 * a card took to build on average; at 120 Hz a frame has about 8 ms, so that wait seldom ended and the card was built "urgently" only when the next
 * frame was going to show it. A fast fling reaches that point several frames early (its step is large); a slow finger reaches it in the very frame the
 * card comes in, so that frame was late: one small jump each time a new card slid in. This strategy builds the next two cards in scroll direction as
 * soon as the scroll goes that way, urgently for the first one, so the work is done in the quiet time of earlier frames, never in the frame that shows them.
 */

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListPrefetchScope
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.layout.LazyLayoutPrefetchState
import androidx.compose.foundation.lazy.layout.NestedPrefetchScope

@OptIn(ExperimentalFoundationApi::class)
internal class FeedAheadPrefetch(private val ahead: Int = 2) : LazyListPrefetchStrategy {
    private val handles = LinkedHashMap<Int, LazyLayoutPrefetchState.PrefetchHandle>()
    private var forward = true

    override fun LazyListPrefetchScope.onScroll(delta: Float, layoutInfo: LazyListLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return
        // the list's own convention: a negative step moves on through the list
        val fwd = delta < 0
        if (fwd != forward) { cancelAll(); forward = fwd }
        val edge = if (fwd) visible.last().index else visible.first().index
        for (i in 1..ahead) {
            val index = if (fwd) edge + i else edge - i
            if (index !in 0 until layoutInfo.totalItemsCount) break
            val h = handles[index] ?: schedulePrefetch(index).also { handles[index] = it }
            if (i == 1) h.markAsUrgent()
        }
    }

    override fun LazyListPrefetchScope.onVisibleItemsUpdated(layoutInfo: LazyListLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) { cancelAll(); return }
        val first = visible.first().index
        val last = visible.last().index
        // a card now on screen took its prepared build (nothing to cancel); one left behind or too far ahead is let go
        val iter = handles.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            val index = entry.key
            val keep = if (forward) index in (last + 1)..(last + ahead) else index in (first - ahead)..(first - 1)
            if (index in first..last) iter.remove()
            else if (!keep) { entry.value.cancel(); iter.remove() }
        }
    }

    override fun NestedPrefetchScope.onNestedPrefetch(firstVisibleItemIndex: Int) {
        repeat(2) { i -> schedulePrefetch(firstVisibleItemIndex + i) }
    }

    private fun cancelAll() {
        handles.values.forEach { it.cancel() }
        handles.clear()
    }
}
