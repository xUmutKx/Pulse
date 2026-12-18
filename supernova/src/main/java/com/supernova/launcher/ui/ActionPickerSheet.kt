package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.withStyledAttributes
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.search.AppMatcher
import com.supernova.launcher.ui.settings.EnumLabels

// What the action picker hands back. A Legacy pick still has to run the
// app's own shortcut screen (ACTION_CREATE_SHORTCUT) for the intent it makes,
// which needs an activity result, so that part is the caller's.
sealed class ActionPick {
    data object None : ActionPick()
    data class Action(val action: GestureAction, val label: String) : ActionPick()
    data class Page(val index: Int, val label: String) : ActionPick()
    data class App(val app: LaunchableApp) : ActionPick()
    data class Shortcut(val app: LaunchableApp, val shortcutId: String, val label: String) : ActionPick()
    data class Legacy(val component: ComponentName, val label: String) : ActionPick()
    // A home-screen shortcut that fires an intent (a created or legacy shortcut): its target as stored.
    data class Target(val target: String, val label: String) : ActionPick()
}

// The action picker for gestures and icon swipes: three tabs, each a list
// with icons - the launcher's own actions, every app (hidden ones too; an app
// kept out of the drawer is exactly the one a gesture should reach), and the
// apps' shortcut screens (a direct dial, a Maps route, a Gmail label).
class ActionPickerSheet private constructor(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: List<GestureAction>,
    // Only the Apps list, with no tabs: a feed card's apps and shortcuts.
    private val appsOnly: Boolean,
    private val onPick: (ActionPick) -> Unit
) {

    // keys: what a search matches - the label, plus the app's name for a
    // shortcut screen.
    private class Row(
        val icon: Drawable?,
        val label: CharSequence,
        val keys: List<String> = listOf(label.toString()),
        // A remove button at the row's end (an added shortcut), or none.
        val onRemove: (() -> Unit)? = null,
        // When it was added or installed: rows from the last hour go first (RecentAdds).
        val addedAt: Long = 0L,
        val onClick: () -> Unit
    )

    private val sheet = Sheets.open(context)
    private val adapter = RowAdapter(context.getColor(R.color.textPrimary)).apply {
        material = viewModel.state.value.prefs.popupMaterialIcons
    }

    // The shortcuts put in the app list (the drawer's), kept here as the
    // sheet changes them, since the stored set catches up a moment later.
    private var added: Set<String> = viewModel.state.value.prefs.drawerShortcuts
    private val built = arrayOfNulls<List<Row>>(TAB_COUNT)
    private var reload: () -> Unit = {}

    private fun saveAdded(next: Set<String>) {
        added = next
        viewModel.set(com.supernova.launcher.data.Pref.drawerShortcuts, next)
        built[APPS_TAB] = null
        reload()
    }

    private fun picked(pick: ActionPick) {
        sheet.dismiss()
        onPick(pick)
    }

    private fun show(title: CharSequence) {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, context.dp(BOTTOM_PADDING_DP))
        }
        LayoutInflater.from(context).inflate(R.layout.sheet_handle, root, true)
        root.addView(TextView(context, null, 0, R.style.SheetTitle).apply { text = title })
        val list = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@ActionPickerSheet.adapter
        }
        val search = LayoutInflater.from(context).inflate(R.layout.sheet_picker_search, root, false) as EditText
        root.addView(search)
        if (appsOnly) {
            reload = showSearchable(root, search, list) { appRows() }
            return
        }
        // The search sits over the tabs and narrows whichever one is showing;
        // a tab switch keeps the query. Each tab's rows are built once.
        search.setHint(R.string.search_hint)
        val tabs = TabLayout(context).apply {
            tabMode = TabLayout.MODE_FIXED
            tabGravity = TabLayout.GRAVITY_FILL
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            setTabTextColors(context.getColor(R.color.textSecondary), context.getColor(R.color.textPrimary))
            setSelectedTabIndicatorColor(com.supernova.launcher.ui.theme.CustomAccent.of(this))
            addTab(newTab().setText(R.string.sn_app_name))
            addTab(newTab().setText(R.string.picker_tab_apps))
            addTab(newTab().setText(R.string.picker_tab_shortcuts))
        }
        root.addView(tabs)
        val refilter = showSearchable(root, search, list) {
            val tab = tabs.selectedTabPosition.coerceAtLeast(0)
            built[tab] ?: rowsFor(tab).also { built[tab] = it }
        }
        reload = refilter
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = refilter()

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    // Rows under a search field, as Select apps has: typing narrows the list
    // with the drawer's matching, clearing brings every row back. The
    // keyboard waits for a tap on the field, and the window shrinks over it
    // with the list, as the Activities picker's does. Returns the re-filter,
    // for when the rows themselves change (a tab switch).
    private fun showSearchable(
        root: LinearLayout,
        search: EditText,
        list: RecyclerView,
        rows: () -> List<Row>
    ): () -> Unit {
        val empty = TextView(context).apply {
            setTextColor(context.getColor(R.color.textSecondary))
            textSize = LABEL_SP
            gravity = Gravity.CENTER
            val gutter = context.dp(ROW_GUTTER_DP)
            setPadding(gutter, 0, gutter, 0)
            visibility = View.GONE
        }
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        val frame = FrameLayout(context).apply {
            addView(list, FrameLayout.LayoutParams(match, match))
            addView(empty, FrameLayout.LayoutParams(match, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        val listHeight = context.dp(LIST_HEIGHT_DP)
        root.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listHeight))
        val refilter = {
            val query = search.text?.toString()?.trim().orEmpty()
            val all = rows()
            adapter.rows = if (query.isEmpty()) all else AppMatcher.filterAny(all, query) { it.keys }
            list.scrollToPosition(0)
            empty.text = context.getString(R.string.widget_search_no_matches, query)
            empty.visibility = if (adapter.rows.isEmpty()) View.VISIBLE else View.GONE
        }
        search.doAfterTextChanged { refilter() }
        // The keyboard's Search key just puts it away: the list is the answer.
        search.setOnEditorActionListener { view, _, _ ->
            view.hideKeyboardForWindow()
            true
        }
        refilter()
        sheet.setContentView(root)
        fitAboveKeyboard(root, frame, listHeight)
        sheet.show()
        return refilter
    }

    private fun fitAboveKeyboard(root: View, frame: View, listHeight: Int) {
        sheet.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val parent = sheet.findViewById<View>(com.google.android.material.R.id.coordinator) ?: return
        parent.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top == oldBottom - oldTop) return@addOnLayoutChangeListener
            val chrome = root.height - frame.height
            val fits = (bottom - top - chrome - context.dp(KEYBOARD_GAP_DP))
                .coerceIn(context.dp(MIN_TYPING_LIST_DP), listHeight)
            if (frame.layoutParams.height != fits) frame.post { frame.updateLayoutParams { height = fits } }
        }
    }

    private fun rowsFor(tab: Int): List<Row> = when (tab) {
        0 -> launcherRows()
        1 -> appRows()
        else -> shortcutRows()
    }

    private fun launcherRows(): List<Row> {
        val none = Row(null, context.getString(R.string.swipe_none)) { picked(ActionPick.None) }
        val offered = com.supernova.launcher.gesture.ActionShortcut.offered(
            actions, viewModel.appCatalog().hasPrivateSpace()
        )
        return listOf(none) + offered.map { action ->
            val label = context.getString(EnumLabels.of(action))
            // The same shaped tile the action gets as a home icon.
            val tile = AppCompatResources.getDrawable(context, ActionIcons.of(action))
                ?.let { viewModel.appCatalog().renderActionTile(it) }
            Row(tile, label) {
                if (action == GestureAction.JUMP_TO_PAGE) {
                    pickPage { index, pageLabel -> picked(ActionPick.Page(index, pageLabel)) }
                } else {
                    picked(ActionPick.Action(action, label))
                }
            }
        }
    }

    // What was added or installed in the last hour first (newest on top), then the shortcuts on the
    // home screen and in the app list, each with its own icon, then every app.
    private fun appRows(): List<Row> {
        val recents = com.supernova.launcher.data.RecentAdds
        val drawer = com.supernova.launcher.data.DrawerShortcuts
        val catalog = viewModel.appCatalog()
        val apps = viewModel.appsForPicking()
        fun ownerOf(pkg: String, serial: Long) = apps.firstOrNull { it.packageName == pkg && it.userSerial == serial }
        val drawerApps = drawer.apps(added)
        val homeItems = viewModel.state.value.model.items.filter {
            it.itemType == com.supernova.launcher.data.ItemType.SHORTCUT &&
                (it.shortcutId != null || (!appsOnly && it.intentUri != null &&
                    com.supernova.launcher.gesture.ActionShortcut.decode(it.intentUri) == null))
        }
        val keys = drawerApps.map { recents.shortcutKey(it.userSerial, it.packageName, drawer.idOf(it)) } +
            homeItems.map { recents.itemKey(it.id) }
        val at = recents.addedAt(context, keys)
        val shortcuts = drawerApps.mapNotNull { sc ->
            val owner = ownerOf(sc.packageName, sc.userSerial) ?: return@mapNotNull null
            Row(
                catalog.iconFor(sc) ?: catalog.iconFor(owner), sc.label, listOf(sc.label, owner.label),
                onRemove = { saveAdded(drawer.without(added, sc)) },
                addedAt = at[recents.shortcutKey(sc.userSerial, sc.packageName, drawer.idOf(sc))] ?: 0L
            ) {
                picked(ActionPick.Shortcut(owner, drawer.idOf(sc), sc.label))
            }
        }
        val inDrawer = drawerApps.map { "${it.userSerial}/${it.packageName}/${drawer.idOf(it)}" }.toSet()
        val icons = ItemIcons(context, viewModel)
        val home = homeItems
            .filter { it.shortcutId == null || "${it.userSerial}/${it.packageName}/${it.shortcutId}" !in inDrawer }
            .distinctBy { it.shortcutId?.let { id -> "${it.userSerial}/${it.packageName}/$id" } ?: it.intentUri }
            .mapNotNull { item ->
                val label = item.label.ifBlank { return@mapNotNull null }
                val when0 = at[recents.itemKey(item.id)] ?: 0L
                val sid = item.shortcutId
                if (sid != null) {
                    val owner = ownerOf(item.packageName ?: return@mapNotNull null, item.userSerial) ?: return@mapNotNull null
                    val icon = runCatching { icons.intentItemIcon(item) }.getOrNull() ?: catalog.iconFor(owner)
                    Row(icon, label, listOf(label, owner.label), addedAt = when0) {
                        picked(ActionPick.Shortcut(owner, sid, label))
                    }
                } else {
                    val uri = item.intentUri ?: return@mapNotNull null
                    Row(runCatching { icons.intentItemIcon(item) }.getOrNull(), label, addedAt = when0) {
                        picked(ActionPick.Target(uri, label))
                    }
                }
            }
        val appList = com.supernova.launcher.data.LabelOrder.sorted(apps) { it.label }.map { app ->
            Row(catalog.iconFor(app), app.label, addedAt = app.installTime) { pickAppOrShortcut(app) }
        }
        val all = com.supernova.launcher.data.LabelOrder.sorted(home + shortcuts) { it.label.toString() } + appList
        val (fresh, rest) = all.partition { recents.isRecent(it.addedAt) }
        return fresh.sortedByDescending { it.addedAt } + rest
    }

    // Which of an app's own shortcuts sit in the app list: ticking adds one,
    // unticking takes it out (the app itself stays).
    private fun editAdded(app: LaunchableApp, shortcuts: List<android.content.pm.ShortcutInfo>, names: List<String>) {
        val drawer = com.supernova.launcher.data.DrawerShortcuts
        fun isAdded(id: String) = drawer.apps(added).any {
            it.packageName == app.packageName && it.userSerial == app.userSerial && drawer.idOf(it) == id
        }
        val checked = BooleanArray(shortcuts.size) { isAdded(shortcuts[it].id) }
        MaterialAlertDialogBuilder(context)
            .setTitle(app.label)
            .setMultiChoiceItems(names.toTypedArray(), checked) { _, which, on -> checked[which] = on }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                var next = added
                shortcuts.forEachIndexed { i, sc ->
                    val entry = drawer.apps(next).firstOrNull {
                        it.packageName == app.packageName && it.userSerial == app.userSerial && drawer.idOf(it) == sc.id
                    }
                    if (checked[i] && entry == null) {
                        next = next + drawer.encode(app.userSerial, app.packageName, sc.id, names[i])
                        com.supernova.launcher.data.RecentAdds.mark(context, com.supernova.launcher.data.RecentAdds.shortcutKey(app.userSerial, app.packageName, sc.id))
                    }
                    if (!checked[i] && entry != null) next = drawer.without(next, entry)
                }
                if (next != added) saveAdded(next)
            }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    // The app itself, or one of its own shortcuts when it has any.
    private fun pickAppOrShortcut(app: LaunchableApp) {
        val shortcuts = viewModel.appCatalog().appShortcuts(app.packageName, app.userSerial)
        if (shortcuts.isEmpty()) {
            picked(ActionPick.App(app))
            return
        }
        val names = shortcuts.map { (it.shortLabel ?: it.longLabel ?: it.id).toString() }
        MaterialAlertDialogBuilder(context)
            .setTitle(app.label)
            .setItems((listOf(app.label) + names).toTypedArray()) { _, which ->
                if (which == 0) {
                    picked(ActionPick.App(app))
                } else {
                    val label = "${app.label}: ${names[which - 1]}"
                    picked(ActionPick.Shortcut(app, shortcuts[which - 1].id, label))
                }
            }
            .setNeutralButton(R.string.picker_add_shortcuts) { _, _ -> editAdded(app, shortcuts, names) }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    private fun shortcutRows(): List<Row> {
        val pm = context.packageManager
        val screens = runCatching { pm.queryIntentActivities(Intent(Intent.ACTION_CREATE_SHORTCUT), 0) }
            .getOrDefault(emptyList())
            .filter { it.activityInfo.exported && it.activityInfo.packageName != context.packageName }
        return screens
            .map { info -> info to runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.activityInfo.name) }
            .let { labelled -> com.supernova.launcher.data.LabelOrder.sorted(labelled) { (_, label) -> label } }
            .map { (info, label) ->
                val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                val appName = runCatching { info.activityInfo.applicationInfo.loadLabel(pm).toString() }.getOrNull()
                Row(runCatching { info.loadIcon(pm) }.getOrNull(), label, listOfNotNull(label, appName)) {
                    picked(ActionPick.Legacy(component, label))
                }
            }
    }

    // Jump to page: one row per home page, 0-based.
    private fun pickPage(onPage: (Int, String) -> Unit) {
        val pageCount = viewModel.state.value.model.pageCount.coerceAtLeast(1)
        val labels = (1..pageCount).map { context.getString(R.string.page_number, it) }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.action_jump_to_page)
            .setItems(labels.toTypedArray()) { _, which -> onPage(which, labels[which]) }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    private class RowAdapter(private val textColor: Int) : RecyclerView.Adapter<RowAdapter.Holder>() {

        // Material Symbols or Fluent for the remove button, as the menus have.
        var material = true

        // A tab switch replaces every row at once.
        @SuppressLint("NotifyDataSetChanged")
        var rows: List<Row> = emptyList()
            set(value) {
                field = value
                notifyDataSetChanged()
            }

        class Holder(val root: LinearLayout, val icon: ImageView, val label: TextView, val remove: ImageView) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val context = parent.context
            val icon = ImageView(context).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            val label = TextView(context).apply {
                textSize = LABEL_SP
                setTextColor(textColor)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val remove = ImageView(context).apply {
                val pad = context.dp(REMOVE_PAD_DP)
                setPadding(pad, pad, pad, pad)
                setColorFilter(context.getColor(R.color.textSecondary))
                contentDescription = context.getString(R.string.remove)
                context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackgroundBorderless)) {
                    background = getDrawable(0)
                }
                visibility = View.GONE
            }
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                // An app icon's shadow falls outside it.
                clipChildren = false
                clipToPadding = false
                minimumHeight = context.dp(ROW_MIN_HEIGHT_DP)
                val gutter = context.dp(ROW_GUTTER_DP)
                val inset = context.dp(ROW_INSET_DP)
                setPadding(gutter, inset, gutter, inset)
                context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
                    background = getDrawable(0)
                }
                val side = context.dp(ICON_DP)
                addView(icon, LinearLayout.LayoutParams(side, side))
                addView(
                    label,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = context.dp(LABEL_GAP_DP)
                    }
                )
                val tap = context.dp(REMOVE_DP)
                addView(remove, LinearLayout.LayoutParams(tap, tap))
            }
            root.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return Holder(root, icon, label, remove)
        }

        override fun getItemCount(): Int = rows.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = rows[position]
            holder.label.text = row.label
            holder.icon.setImageDrawable(row.icon)
            holder.root.setOnClickListener { row.onClick() }
            val onRemove = row.onRemove
            holder.remove.visibility = if (onRemove != null) View.VISIBLE else View.GONE
            if (onRemove != null) {
                holder.remove.setImageResource(if (material) R.drawable.ic_menu_remove_m else R.drawable.ic_menu_remove)
                holder.remove.setOnClickListener { onRemove() }
            } else {
                holder.remove.setOnClickListener(null)
            }
        }
    }

    companion object {
        private const val LIST_HEIGHT_DP = 440
        private const val BOTTOM_PADDING_DP = 8
        private const val ROW_MIN_HEIGHT_DP = 56
        private const val ROW_GUTTER_DP = 24
        private const val ROW_INSET_DP = 6
        private const val ICON_DP = 40
        private const val LABEL_GAP_DP = 20
        private const val LABEL_SP = 16f
        private const val KEYBOARD_GAP_DP = 24
        private const val MIN_TYPING_LIST_DP = 120
        private const val TAB_COUNT = 3
        private const val APPS_TAB = 1
        private const val REMOVE_DP = 44
        private const val REMOVE_PAD_DP = 10

        fun show(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            actions: List<GestureAction>,
            onPick: (ActionPick) -> Unit
        ) = ActionPickerSheet(context, viewModel, actions, appsOnly = false, onPick).show(title)

        // Apps alone, with icons: tapping one offers it or one of its own
        // shortcuts, as the gesture picker's Apps tab does.
        fun showApps(
            context: Context,
            viewModel: LauncherViewModel,
            title: CharSequence,
            onPick: (ActionPick) -> Unit
        ) = ActionPickerSheet(context, viewModel, emptyList(), appsOnly = true, onPick).show(title)
    }
}
