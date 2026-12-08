package com.umutk.pulse.extras.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** A person of the contacts that the start menu's search found: the name and the number a tap calls. */
class ContactHit(val name: String, val number: String)

/** The people of the contacts whose name has [q] (at most six), when the setting is on and the contacts may be read; empty otherwise. Blocking. */
fun findContacts(c: android.content.Context, q: String): List<ContactHit> {
    if (!LauncherPrefs.searchContacts || q.trim().length < 2) return emptyList()
    if (ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val out = LinkedHashMap<String, ContactHit>()
    runCatching {
        c.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?", arrayOf("%" + q.trim() + "%"), ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { cur ->
            while (cur.moveToNext() && out.size < 6) {
                val n = cur.getString(0).orEmpty(); val num = cur.getString(1).orEmpty()
                if (n.isNotBlank() && num.isNotBlank() && n !in out) out[n] = ContactHit(n, num)
            }
        }
    }
    return out.values.toList()
}

/** Calls [number] at once when the phone permission is given, else opens the dialer with it. */
fun callNow(c: android.content.Context, number: String) {
    val can = ContextCompat.checkSelfPermission(c, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    runCatching { c.startActivity(Intent(if (can) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** The contacts that match the start menu's search, each a row with its name, its number and a call button (nothing when the setting is off). */
@Composable
fun ContactResults(query: String, fg: Color, sub: Color, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val hits by produceState(emptyList<ContactHit>(), query, LauncherPrefs.searchContacts) {
        delay(150)
        value = withContext(Dispatchers.IO) { findContacts(ctx, query) }
    }
    // Pulse's own 3D games by name (VoxelCraft with its grass block)
    val games = androidx.compose.runtime.remember(query) { com.umutk.pulse.extras.gamehub.MegaGames.searchBig(query) }
    if (games.isNotEmpty()) Column(modifier.fillMaxWidth()) {
        games.forEach { g ->
            Row(Modifier.fillMaxWidth().clickable { com.umutk.pulse.extras.gamehub.MegaGames.open(ctx, com.umutk.pulse.extras.gamehub.MegaGames.PREFIX + g.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (g.id == "voxel") GrassBlockIcon(Modifier.size(38.dp))
                else {
                    val bmp = androidx.compose.runtime.remember(g.id) { runCatching { com.umutk.pulse.extras.gamehub.MegaGames.cover(ctx, g.id) }.getOrNull() }
                    if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), g.name, Modifier.size(38.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    else Box(Modifier.size(38.dp).clip(CircleShape).background(Look.accent.copy(alpha = .22f)), contentAlignment = Alignment.Center) { Text(g.name.take(1), color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(g.name, color = fg, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(com.umutk.pulse.tr("Game", "Oyun"), color = sub, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
    if (hits.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        hits.forEach { h ->
            Row(Modifier.fillMaxWidth().clickable { callNow(ctx, h.number) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(Look.accent.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
                    Text(h.name.take(1).uppercase(), color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(h.name, color = fg, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(h.number, color = sub, fontSize = 12.sp, maxLines = 1)
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2E7D32)).clickable { callNow(ctx, h.number) }, contentAlignment = Alignment.Center) { PIcon("phone", Color.White, 20.dp) }
            }
        }
    }
}


/** VoxelCraft's icon: a grass block seen from a corner, grass on top, dirt on the sides with the grass hanging over their top edge, in pixels. */
@Composable
fun GrassBlockIcon(modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        val cx = w / 2f; val top = h * .06f; val mid = h * .3f; val bot = h * .94f; val l = w * .08f; val r = w * .92f
        fun poly(c: Color, vararg p: Float) {
            val path = androidx.compose.ui.graphics.Path().apply { moveTo(p[0], p[1]); var i = 2; while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }; close() }
            drawPath(path, c)
        }
        val my = mid + (mid - top); val lb = bot - (my - mid)
        // top (grass), left (dirt, lit), right (dirt, shaded)
        poly(Color(0xFF7CBF4E), cx, top, r, mid, cx, my, l, mid)
        poly(Color(0xFF8B5A2B), l, mid, cx, my, cx, bot, l, lb)
        poly(Color(0xFF6B4420), cx, my, r, mid, r, lb, cx, bot)
        // the grass over the sides' top edge, ragged
        val g1 = Color(0xFF6AAE3E); val g2 = Color(0xFF5A9634); val n = 6
        for (i in 0 until n) {
            val t0 = i / n.toFloat(); val t1 = (i + 1) / n.toFloat(); val d = h * (if (i % 2 == 0) .09f else .14f)
            poly(g1, l + (cx - l) * t0, mid + (my - mid) * t0, l + (cx - l) * t1, mid + (my - mid) * t1, l + (cx - l) * t1, mid + (my - mid) * t1 + d, l + (cx - l) * t0, mid + (my - mid) * t0 + d)
            poly(g2, cx + (r - cx) * t0, my + (mid - my) * t0, cx + (r - cx) * t1, my + (mid - my) * t1, cx + (r - cx) * t1, my + (mid - my) * t1 + d, cx + (r - cx) * t0, my + (mid - my) * t0 + d)
        }
        // a few pixels of colour on the top and the dirt
        val px = w * .07f
        listOf(.42f to .18f, .6f to .26f, .34f to .3f).forEach { (x, y) -> drawRect(Color(0xFF94D165), androidx.compose.ui.geometry.Offset(w * x, h * y), androidx.compose.ui.geometry.Size(px, px * .6f)) }
        listOf(.2f to .62f, .32f to .78f, .66f to .7f, .78f to .58f).forEach { (x, y) -> drawRect(Color(0xFF5E3A18), androidx.compose.ui.geometry.Offset(w * x, h * y), androidx.compose.ui.geometry.Size(px, px)) }
    }
}
