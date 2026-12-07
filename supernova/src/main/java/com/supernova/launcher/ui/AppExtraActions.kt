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
            t.startsWith("intent:") || t.startsWith("#Intent") -> Intent.parseUri(t, Intent.URI_INTENT_SCHEME)
            t.contains("://") || t.startsWith("tel:") || t.startsWith("mailto:") || t.startsWith("geo:") -> Intent(Intent.ACTION_VIEW, Uri.parse(t))
            t.contains('/') -> ComponentName.unflattenFromString(t)?.let { Intent().setComponent(it) }
            else -> null
        }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }.getOrNull()

    fun run(c: Context, a: Action) {
        val i = intentFor(a.target) ?: return
        runCatching { c.startActivity(i) }.onFailure { android.widget.Toast.makeText(c, a.name, android.widget.Toast.LENGTH_SHORT).show() }
    }

    /** Adds the app's extra rows to a long-press menu. */
    fun addRows(c: Context, menu: SupernovaPopupMenu, pkg: String) {
        of(c, pkg).forEach { a -> menu.addRow(a.name.ifBlank { a.target }, R.drawable.ic_menu_edit) { run(c, a) } }
    }

    fun summary(c: Context, pkg: String): String = of(c, pkg).let { l -> if (l.isEmpty()) c.getString(R.string.extra_actions_off) else l.joinToString(", ") { it.name.ifBlank { it.target } } }

    /** The editor: the rows as name / target pairs; an empty target removes a row. */
    fun edit(c: Context, pkg: String, onDone: () -> Unit) {
        val d = c.resources.displayMetrics.density
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding((20 * d).toInt(), (8 * d).toInt(), (20 * d).toInt(), 0) }
        val fields = mutableListOf<Pair<EditText, EditText>>()
        fun addPair(a: Action?) {
            val n = EditText(c).apply { hint = c.getString(R.string.extra_action_name); setText(a?.name.orEmpty()); isSingleLine = true }
            val t = EditText(c).apply { hint = c.getString(R.string.extra_action_target); setText(a?.target.orEmpty()); isSingleLine = true; textSize = 13f }
            box.addView(n); box.addView(t); fields += n to t
        }
        of(c, pkg).forEach(::addPair); addPair(null)
        val scroll = android.widget.ScrollView(c).apply { addView(box) }
        android.app.AlertDialog.Builder(c)
            .setTitle(R.string.extra_actions)
            .setView(scroll)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                set(c, pkg, fields.map { (n, t) -> Action(n.text.toString().trim(), t.text.toString().trim()) })
                onDone()
            }
            .setNeutralButton("+") { _, _ -> set(c, pkg, fields.map { (n, t) -> Action(n.text.toString().trim(), t.text.toString().trim()) }); edit(c, pkg, onDone) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
