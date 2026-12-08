package com.supernova.launcher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.EditText
import android.widget.LinearLayout
import com.supernova.launcher.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pulse: an app's own extra rows in its long-press menu: each a name and a target (a link, an "intent:" address, or "package/activity").
 * Off for every app until rows are added to it in the app's Edit sheet.
 */
object AppExtraActions {
    class Action(val name: String, val target: String)

    private fun sp(c: Context) = c.getSharedPreferences("pulse_app_actions", Context.MODE_PRIVATE)

    fun of(c: Context, pkg: String): List<Action> = runCatching {
        val a = JSONArray(sp(c).getString(pkg, "[]"))
        List(a.length()) { a.getJSONObject(it).let { o -> Action(o.optString("n"), o.optString("t")) } }.filter { it.target.isNotBlank() }
    }.getOrDefault(emptyList())

    fun set(c: Context, pkg: String, list: List<Action>) {
        val a = JSONArray(); list.filter { it.target.isNotBlank() }.forEach { a.put(JSONObject().put("n", it.name).put("t", it.target)) }
        sp(c).edit().apply { if (a.length() == 0) remove(pkg) else putString(pkg, a.toString()) }.apply()
    }

    fun intentFor(target: String): Intent? = runCatching {
        val t = target.trim()
        when {
            t.startsWith("shortcut:") -> null
            t.startsWith("intent:") || t.startsWith("#Intent") -> Intent.parseUri(t, Intent.URI_INTENT_SCHEME)
            t.contains("://") || t.startsWith("tel:") || t.startsWith("mailto:") || t.startsWith("geo:") -> Intent(Intent.ACTION_VIEW, Uri.parse(t))
            t.contains('/') -> ComponentName.unflattenFromString(t)?.let { Intent().setComponent(it) }
            else -> null
        }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }.getOrNull()

    /** An app's own shortcut, kept as "shortcut:pkg|id@serial". */
    private fun startShortcut(c: Context, t: String): Boolean = runCatching {
        val body = t.removePrefix("shortcut:")
        val pkg = body.substringBefore('|'); val id = body.substringAfter('|').substringBefore('@')
        val serial = body.substringAfterLast('@', "").toLongOrNull()
        val um = c.getSystemService(android.os.UserManager::class.java)
        val user = serial?.let { um.getUserForSerialNumber(it) } ?: android.os.Process.myUserHandle()
        c.getSystemService(android.content.pm.LauncherApps::class.java).startShortcut(pkg, id, null, null, user)
        true
    }.getOrDefault(false)

    fun run(c: Context, a: Action) {
        if (a.target.startsWith("shortcut:")) { if (!startShortcut(c, a.target)) android.widget.Toast.makeText(c, a.name, android.widget.Toast.LENGTH_SHORT).show(); return }
        val i = intentFor(a.target) ?: return
        runCatching { c.startActivity(i) }.onFailure { android.widget.Toast.makeText(c, a.name, android.widget.Toast.LENGTH_SHORT).show() }
    }

    /** Adds the app's extra rows to a long-press menu. */
    fun addRows(c: Context, menu: SupernovaPopupMenu, pkg: String) {
        of(c, pkg).forEach { a -> menu.addRow(a.name.ifBlank { a.target }, R.drawable.ic_menu_edit) { run(c, a) } }
    }

    fun summary(c: Context, pkg: String): String = of(c, pkg).let { l -> if (l.isEmpty()) c.getString(R.string.extra_actions_off) else l.joinToString(", ") { it.name.ifBlank { it.target } } }

    /** The picture of an action: the activity's or shortcut's own icon, else the app's, else a link mark. */
    fun iconFor(c: Context, viewModel: LauncherViewModel, target: String): android.graphics.drawable.Drawable? {
        val pm = c.packageManager
        val t = target.trim()
        return runCatching {
            when {
                t.startsWith("shortcut:") -> CustomCardEditorSheet.iconForTarget(viewModel, t.removePrefix("shortcut:"))
                !t.contains(':') && t.contains('/') -> ComponentName.unflattenFromString(t)?.let { pm.getActivityIcon(it) }
                else -> intentFor(t)?.let { pm.resolveActivity(it, 0)?.loadIcon(pm) }
            }
        }.getOrNull() ?: androidx.appcompat.content.res.AppCompatResources.getDrawable(c, R.drawable.ic_menu_edit)
    }

    /**
     * The editor: the actions as rows with their icons; + App picks an app, then the app itself, one of its screens (activities) or one of
     * its shortcuts; + Link takes an address, an intent: or package/activity by hand. A tap on a row renames it, the cross removes it.
     */
    fun edit(c: Context, viewModel: LauncherViewModel, pkg: String, onDone: () -> Unit) {
        val d = c.resources.displayMetrics.density
        val list = of(c, pkg).toMutableList()
        val sheet = Sheets.open(c)
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, (12 * d).toInt()) }
        android.view.LayoutInflater.from(c).inflate(R.layout.sheet_handle, root, true)
        root.addView(android.widget.TextView(c, null, 0, R.style.SheetTitle).apply { setText(R.string.extra_actions) })
        val rows = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(android.widget.ScrollView(c).apply { addView(rows) }, LinearLayout.LayoutParams(-1, -2))
        fun save() { set(c, pkg, list); onDone() }
        fun render() {
            rows.removeAllViews()
            list.forEachIndexed { i, a ->
                val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL; setPadding((20 * d).toInt(), (8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt()); minimumHeight = (56 * d).toInt(); isClickable = true; background = android.util.TypedValue().let { v -> c.theme.resolveAttribute(android.R.attr.selectableItemBackground, v, true); c.getDrawable(v.resourceId) } }
                row.addView(android.widget.ImageView(c).apply { setImageDrawable(iconFor(c, viewModel, a.target)) }, LinearLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt()))
                row.addView(android.widget.TextView(c, null, 0, R.style.SheetRowTitle).apply { text = a.name.ifBlank { a.target }; setPadding((16 * d).toInt(), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(android.widget.ImageView(c).apply { setImageResource(R.drawable.ic_menu_remove_item); setPadding((12 * d).toInt(), (12 * d).toInt(), (12 * d).toInt(), (12 * d).toInt()); setOnClickListener { list.removeAt(i); save(); render() } }, LinearLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt()))
                row.setOnClickListener {
                    val f = EditText(c).apply { setText(a.name); isSingleLine = true }
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(c).setTitle(R.string.extra_action_name).setView(LinearLayout(c).apply { setPadding((20 * d).toInt(), 0, (20 * d).toInt(), 0); addView(f, LinearLayout.LayoutParams(-1, -2)) })
                        .setPositiveButton(android.R.string.ok) { _, _ -> list[i] = Action(f.text.toString().trim(), a.target); save(); render() }
                        .setNegativeButton(android.R.string.cancel, null).show()
                }
                rows.addView(row)
            }
        }
        fun add(name: String, target: String) { list += Action(name, target); save(); render() }
        fun pickActivity(app: com.supernova.launcher.data.LaunchableApp) {
            // the app itself, then its other screens that can be opened from outside
            val pm = c.packageManager
            val acts = runCatching { pm.getPackageInfo(app.packageName, android.content.pm.PackageManager.GET_ACTIVITIES).activities.orEmpty().toList() }.getOrDefault(emptyList())
                .filter { it.exported && it.enabled && it.name != app.className && it.permission == null }
            if (acts.isEmpty()) { add(app.label, "${app.packageName}/${app.className}"); return }
            val names = listOf(app.label) + acts.map { a -> (a.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() && it != app.label } ?: a.name.substringAfterLast('.')) }
            com.google.android.material.dialog.MaterialAlertDialogBuilder(c).setTitle(app.label)
                .setItems(names.toTypedArray()) { _, w ->
                    if (w == 0) add(app.label, "${app.packageName}/${app.className}")
                    else add("${app.label}: ${names[w]}", "${app.packageName}/${acts[w - 1].name}")
                }.setNegativeButton(android.R.string.cancel, null).show()
        }
        val bar = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.END; setPadding((12 * d).toInt(), (4 * d).toInt(), (12 * d).toInt(), 0) }
        bar.addView(com.google.android.material.button.MaterialButton(c, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "+ " + c.getString(R.string.extra_action_link)
            setOnClickListener {
                val n = EditText(c).apply { hint = c.getString(R.string.extra_action_name); isSingleLine = true }
                val t = EditText(c).apply { hint = c.getString(R.string.extra_action_target); isSingleLine = true; textSize = 13f }
                com.google.android.material.dialog.MaterialAlertDialogBuilder(c).setTitle(R.string.extra_action_link)
                    .setView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding((20 * d).toInt(), 0, (20 * d).toInt(), 0); addView(n); addView(t) })
                    .setPositiveButton(android.R.string.ok) { _, _ -> t.text.toString().trim().takeIf { it.isNotEmpty() }?.let { add(n.text.toString().trim(), it) } }
                    .setNegativeButton(android.R.string.cancel, null).show()
            }
        })
        bar.addView(com.google.android.material.button.MaterialButton(c).apply {
            text = "+ " + c.getString(R.string.extra_action_app)
            setOnClickListener {
                ActionPickerSheet.showApps(c, viewModel, c.getString(R.string.extra_actions)) { p ->
                    when (p) {
                        is ActionPick.App -> pickActivity(p.app)
                        is ActionPick.Shortcut -> add(p.label, "shortcut:${p.app.packageName}|${p.shortcutId}@${p.app.userSerial}")
                        else -> {}
                    }
                }
            }
        })
        root.addView(bar)
        render()
        sheet.setContentView(root)
        sheet.show()
    }
}
