package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.databinding.ActivityLauncherBinding
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pulse: edit mode's Select. Over the real home screen (the dock in view), a tap picks or drops an icon, a widget or a
 * dock app; a drag on a picked one moves every picked item on the page together, cell by cell. The bar at the top
 * moves them a cell or a page over, and makes them bigger or smaller together (icons large or normal, widgets a cell
 * more or less, the dock's icons a step). A swipe on an empty spot turns the page.
 */
class HomeSelection(
    private val activity: Activity,
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: Host
) {
    interface Host {
        fun currentPage(): Int
        fun pageCount(): Int
        fun showPage(page: Int)
    }

    private val picked = LinkedHashSet<String>()
    private val pickedDock = LinkedHashSet<String>()
    private var layer: Layer? = null

    val isOpen: Boolean get() = layer != null

    fun open() {
        if (isOpen) return
        if (DesktopLock.refused(activity, viewModel)) return
        picked.clear()
        pickedDock.clear()
        val l = Layer()
        layer = l
        binding.root.addView(l, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        l.elevation = 100f * activity.resources.displayMetrics.density
        // the home is still easing back from edit mode's zoom: draw again once it has settled
        l.postDelayed({ l.refresh() }, SETTLE_MS)
    }

    fun close() {
        val l = layer ?: return
        layer = null
        l.clearOffsets()
        binding.root.removeView(l)
    }

    private fun dp(v: Int) = (v * activity.resources.displayMetrics.density).toInt()

    private fun gridSize(): Pair<Int, Int> = viewModel.state.value.prefs.let { it.gridCols.coerceAtLeast(1) to it.gridRows.coerceAtLeast(1) }

    private fun pageItems(): List<LauncherItem> {
        val (cols, rows) = gridSize()
        val page = host.currentPage()
        return WorkspaceGeometry.fitted(viewModel.state.value.model, cols, rows).items
            .filter { it.container == ContainerType.WORKSPACE && it.page == page }
    }

    private fun toast(text: Int) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    // the picked items a cell or a page over; done refreshes the marks
    private fun moveBy(dx: Int, dy: Int, page: Int? = null) {
        if (picked.isEmpty()) {
            if (pickedDock.isNotEmpty() && dy == 0 && dx != 0 && page == null) moveDock(dx)
            return
        }
        viewModel.moveGroup(picked.toSet(), dx, dy, page) { ok ->
            if (!ok) toast(R.string.hsel_no_room) else if (page != null) host.showPage(page)
            layer?.refreshSoon()
        }
    }

    private fun moveDock(dx: Int) {
        val dock = viewModel.dockItems().sortedBy { it.rank }
        val order = if (dx > 0) dock.asReversed() else dock
        for (item in order) {
            if (item.id !in pickedDock) continue
            val rank = item.rank + dx
            if (rank < 0 || rank >= viewModel.state.value.prefs.dockCount) continue
            viewModel.moveItemToDock(item.id, rank)
        }
        layer?.refreshSoon()
    }

    private fun resize(grow: Boolean) {
        if (pickedDock.isNotEmpty()) {
            val now = viewModel.state.value.prefs.dockIconScale
            val next = ((now + if (grow) SCALE_STEP else -SCALE_STEP) * 100f).roundToInt() / 100f
            viewModel.set(Pref.dockIconScale, next.coerceIn(0.7f, 2f))
        }
        if (picked.isNotEmpty()) {
            viewModel.resizeGroup(picked.toSet(), grow) { ok ->
                if (!ok) toast(R.string.hsel_no_size)
                layer?.refreshSoon()
            }
        } else {
            layer?.refreshSoon()
        }
    }

    @SuppressLint("ViewConstructor")
    private inner class Layer : FrameLayout(activity) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 80, 160, 255) }
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            color = Color.WHITE
        }
        private val lines = Paint().apply { color = Color.argb(45, 255, 255, 255); strokeWidth = 1f }
        private val status = TextView(activity)
        private val bar = LinearLayout(activity)
        private val slop = ViewConfiguration.get(activity).scaledTouchSlop
        private val own = IntArray(2)
        private val at = IntArray(2)
        private val box = RectF()

        // a press: where it went down, what was under it, and the cells a drag has moved so far
        private var downX = 0f
        private var downY = 0f
        private var downItem: String? = null
        private var downDock: String? = null
        private var dragging = false
        private var dragX = 0
        private var dragY = 0
        private var barAtTop = true

        init {
            setWillNotDraw(false)
            bar.orientation = LinearLayout.VERTICAL
            bar.isClickable = true
            bar.setPadding(dp(10), dp(8), dp(10), dp(10))
            status.setTextColor(Color.WHITE)
            status.textSize = 13f
            status.gravity = Gravity.CENTER
            bar.addView(status, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            bar.addView(buttons(
                R.string.hsel_all to { pickAll() },
                R.string.hsel_page_prev to { pageOver(-1) },
                R.string.hsel_page_next to { pageOver(1) },
                R.string.hsel_done to { close() }
            ))
            bar.addView(buttons(
                R.string.hsel_left to { moveBy(-1, 0) },
                R.string.hsel_up to { moveBy(0, -1) },
                R.string.hsel_down to { moveBy(0, 1) },
                R.string.hsel_right to { moveBy(1, 0) },
                R.string.hsel_smaller to { resize(false) },
                R.string.hsel_bigger to { resize(true) }
            ))
            addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP))
            // a tap on the line at its head moves the bar to the other end of the screen, off the rows it covers
            status.setOnClickListener {
                barAtTop = !barAtTop
                placeBar()
            }
            placeBar()
            sayCount()
        }

        private fun placeBar() {
            val insets = androidx.core.view.ViewCompat.getRootWindowInsets(binding.root)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            val top = insets?.top ?: 0
            val bottom = insets?.bottom ?: 0
            val r = dp(18).toFloat()
            bar.background = GradientDrawable().apply {
                setColor(Color.argb(225, 0, 0, 0))
                cornerRadii = if (barAtTop) floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r) else floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            bar.setPadding(dp(10), dp(8) + if (barAtTop) top else 0, dp(10), dp(10) + if (barAtTop) 0 else bottom)
            (bar.layoutParams as? LayoutParams)?.let {
                it.gravity = if (barAtTop) Gravity.TOP else Gravity.BOTTOM
                bar.layoutParams = it
            }
        }

        private fun buttons(vararg list: Pair<Int, () -> Unit>): LinearLayout {
            val row = LinearLayout(activity)
            row.orientation = LinearLayout.HORIZONTAL
            for ((label, action) in list) {
                row.addView(TextView(activity).apply {
                    text = activity.getString(label)
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    gravity = Gravity.CENTER
                    maxLines = 1
                    background = GradientDrawable().apply { setColor(Color.argb(55, 255, 255, 255)); cornerRadius = dp(16).toFloat() }
                    setOnClickListener {
                        it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        action()
                    }
                }, LinearLayout.LayoutParams(0, dp(36), 1f).apply { setMargins(dp(3), dp(6), dp(3), 0) })
            }
            return row
        }

        fun refresh() {
            sayCount()
            invalidate()
        }

        fun refreshSoon() {
            refresh()
            postDelayed({ refresh() }, REFRESH_MS)
            postDelayed({ refresh() }, SETTLE_MS)
        }

        private fun sayCount() {
            val n = picked.size + pickedDock.size
            status.text = (if (n == 0) activity.getString(R.string.hsel_hint) else activity.getString(R.string.hsel_count, n)) + "  ⇅"
        }

        private fun pickAll() {
            val all = pageItems().map { it.id }
            if (all.isNotEmpty() && picked.containsAll(all)) picked.clear() else picked.addAll(all)
            refresh()
        }

        private fun pageOver(step: Int) {
            val target = host.currentPage() + step
            if (target < 0 || target >= host.pageCount()) return
            if (picked.isEmpty()) {
                host.showPage(target)
                refreshSoon()
            } else {
                moveBy(0, 0, target)
            }
        }

        // the current page's grid on this layer: left, top, cell width and height
        private fun grid(): FloatArray? {
            val canvas = binding.workspacePager.currentWorkspaceCanvas() ?: return null
            val (cols, rows) = gridSize()
            canvas.getLocationOnScreen(at)
            getLocationOnScreen(own)
            val scale = canvas.screenScale()
            return floatArrayOf(
                (at[0] - own[0]).toFloat(), (at[1] - own[1]).toFloat(),
                canvas.width * scale.x / cols, canvas.height * scale.y / rows
            )
        }

        private fun itemAt(x: Float, y: Float): String? {
            val g = grid() ?: return null
            val (cols, rows) = gridSize()
            val cx = (x - g[0]) / g[2]
            val cy = (y - g[1]) / g[3]
            // icons over widgets: a widget under an icon is picked from its own free part
            return pageItems().sortedBy { if (it.itemType == ItemType.WIDGET) 0 else 1 }.lastOrNull { item ->
                val r = WorkspaceGeometry.itemRect(item, cols, rows)
                cx >= r.left && cx < r.right && cy >= r.top && cy < r.bottom
            }?.id
        }

        private fun dockViews(): List<Pair<String, View>> {
            val out = mutableListOf<Pair<String, View>>()
            for (i in 0 until binding.dockBar.childCount) {
                val slot = binding.dockBar.getChildAt(i)
                val id = slot.getTag(R.id.tag_item_id) as? String
                if (id != null) {
                    out += id to slot
                    continue
                }
                val group = slot as? ViewGroup ?: continue
                for (c in 0 until group.childCount) {
                    val child = group.getChildAt(c)
                    (child.getTag(R.id.tag_item_id) as? String)?.let { out += it to child }
                }
            }
            return out
        }

        private fun boxOf(view: View): RectF {
            view.getLocationOnScreen(at)
            getLocationOnScreen(own)
            val scale = view.screenScale()
            val left = (at[0] - own[0]).toFloat()
            val top = (at[1] - own[1]).toFloat()
            return RectF(left, top, left + view.width * scale.x, top + view.height * scale.y)
        }

        private fun dockAt(x: Float, y: Float): String? =
            dockViews().firstOrNull { (_, v) -> v.isShown && boxOf(v).contains(x, y) }?.first

        // the picked items' views on the page follow a drag before it lands
        private fun offsetViews(dx: Int, dy: Int) {
            val canvas = binding.workspacePager.currentWorkspaceCanvas() ?: return
            val (cols, rows) = gridSize()
            val w = canvas.width / cols.toFloat()
            val h = canvas.height / rows.toFloat()
            for (i in 0 until canvas.childCount) {
                val child = canvas.getChildAt(i)
                if (child.getTag(R.id.tag_item_id) in picked) {
                    child.translationX = dx * w
                    child.translationY = dy * h
                }
            }
        }

        fun clearOffsets() = offsetViews(0, 0)

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(ev: MotionEvent): Boolean {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.x
                    downY = ev.y
                    dragging = false
                    dragX = 0
                    dragY = 0
                    downDock = dockAt(ev.x, ev.y)
                    downItem = if (downDock == null) itemAt(ev.x, ev.y) else null
                }
                MotionEvent.ACTION_MOVE -> {
                    val item = downItem
                    if (!dragging && item != null && (abs(ev.x - downX) > slop || abs(ev.y - downY) > slop)) {
                        dragging = true
                        if (picked.add(item)) sayCount()
                    }
                    if (dragging) {
                        val g = grid() ?: return true
                        val dx = ((ev.x - downX) / g[2]).roundToInt()
                        val dy = ((ev.y - downY) / g[3]).roundToInt()
                        if (dx != dragX || dy != dragY) {
                            dragX = dx
                            dragY = dy
                            offsetViews(dx, dy)
                            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            invalidate()
                        }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(ev.x - downX) > slop || abs(ev.y - downY) > slop
                    when {
                        dragging -> {
                            val dx = dragX
                            val dy = dragY
                            offsetViews(0, 0)
                            dragX = 0
                            dragY = 0
                            dragging = false
                            if (dx != 0 || dy != 0) moveBy(dx, dy) else invalidate()
                        }
                        !moved && downDock != null -> {
                            toggle(pickedDock, downDock!!)
                        }
                        !moved && downItem != null -> {
                            toggle(picked, downItem!!)
                        }
                        // a sideways swipe on an empty spot turns the page
                        moved && downItem == null && downDock == null && abs(ev.x - downX) > abs(ev.y - downY) * 2 -> {
                            val target = host.currentPage() + if (ev.x < downX) 1 else -1
                            if (target in 0 until host.pageCount()) {
                                host.showPage(target)
                                refreshSoon()
                            }
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    offsetViews(0, 0)
                    dragging = false
                    dragX = 0
                    dragY = 0
                    invalidate()
                }
            }
            return true
        }

        private fun toggle(set: MutableSet<String>, id: String) {
            if (!set.remove(id)) set.add(id)
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            refresh()
        }

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val g = grid()
            val (cols, rows) = gridSize()
            if (g != null) {
                // the cells, so a drag shows where things will land
                for (i in 0..cols) c.drawLine(g[0] + i * g[2], g[1], g[0] + i * g[2], g[1] + rows * g[3], lines)
                for (j in 0..rows) c.drawLine(g[0], g[1] + j * g[3], g[0] + cols * g[2], g[1] + j * g[3], lines)
                val radius = dp(12).toFloat()
                for (item in pageItems()) {
                    if (item.id !in picked) continue
                    val r = WorkspaceGeometry.itemRect(item, cols, rows)
                    box.set(
                        g[0] + (r.left + dragX) * g[2], g[1] + (r.top + dragY) * g[3],
                        g[0] + (r.right + dragX) * g[2], g[1] + (r.bottom + dragY) * g[3]
                    )
                    box.inset(dp(2).toFloat(), dp(2).toFloat())
                    c.drawRoundRect(box, radius, radius, fill)
                    c.drawRoundRect(box, radius, radius, edge)
                }
            }
            val radius = dp(12).toFloat()
            for ((id, view) in dockViews()) {
                if (id !in pickedDock || !view.isShown) continue
                val r = boxOf(view)
                c.drawRoundRect(r, radius, radius, fill)
                c.drawRoundRect(r, radius, radius, edge)
            }
        }
    }

    private companion object {
        const val SETTLE_MS = 400L
        const val REFRESH_MS = 150L
        const val SCALE_STEP = 0.1f
    }
}
