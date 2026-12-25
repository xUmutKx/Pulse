package com.umutk.pulse.extras.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon

/**
 * A menu whose entries can be put away: holding an entry turns editing on, every entry then carries an eye, a tap closes or opens it.
 * A closed entry leaves the menu; it waits at the bottom, behind a small crossed eye, where it still works and can be brought back.
 */
internal class MenuEdit(private val c: Context, private val menu: String) {
    private fun sp() = c.getSharedPreferences("pulse_menus", Context.MODE_PRIVATE)
    var hidden by mutableStateOf(first())
        private set
    var editing by mutableStateOf(false)
    var showHidden by mutableStateOf(false)

    /** What is put away; the entries few people need are put away once, and stay as they are set from then on. */
    private fun first(): Set<String> {
        val kept = sp().getStringSet(menu, emptySet()).orEmpty().toSet()
        val rare = RARE[menu] ?: return kept
        if (sp().getBoolean(menu + "_rare", false)) return kept
        val all = kept + rare
        sp().edit().putStringSet(menu, HashSet(all)).putBoolean(menu + "_rare", true).apply()
        return all
    }

    fun toggle(key: String) {
        hidden = if (key in hidden) hidden - key else hidden + key
        sp().edit().putStringSet(menu, HashSet(hidden)).apply()
    }

    fun <T> shown(all: List<T>, key: (T) -> String): List<T> = all.filter { key(it) !in hidden }
    fun <T> putAway(all: List<T>, key: (T) -> String): List<T> = all.filter { key(it) in hidden }

    private companion object { val RARE = mapOf("music" to setOf("ab", "marks", "split", "ring", "cast")) }
}

@Composable
internal fun rememberMenuEdit(menu: String): MenuEdit {
    val c = LocalContext.current
    return remember(menu) { MenuEdit(c.applicationContext, menu) }
}

/** The line under a menu: "done" while editing, else the crossed eye with the number of closed entries. Nothing when there is neither. */
@Composable
internal fun MenuEditBar(edit: MenuEdit, count: Int, ink: Color) {
    if (!edit.editing && count == 0) return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { if (edit.editing) edit.editing = false else edit.showHidden = !edit.showHidden }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (edit.editing) PIcon("check", ink, 22.dp)
        else {
            PIcon("eyeOff", ink.copy(alpha = .6f), 18.dp)
            Text("  $count", color = ink.copy(alpha = .6f), fontSize = 12.sp)
        }
    }
}

/** The eye of an entry while editing. */
@Composable
internal fun MenuEye(closed: Boolean, ink: Color) {
    Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(ink.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
        PIcon(if (closed) "eyeOff" else "eyeOn", ink, 16.dp)
    }
}
