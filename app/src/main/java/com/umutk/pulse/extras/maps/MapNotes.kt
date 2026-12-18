package com.umutk.pulse.extras.maps

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * The person's own note and photos on a saved place. They stay on the phone: the note in the map's settings, the photos copied into
 * Pulse's own folder (so they last when the gallery's copy is deleted), both keyed by the place's spot to about a metre.
 */
object PlaceNotes {
    private fun sp(c: Context) = c.getSharedPreferences("maps_notes", Context.MODE_PRIVATE)
    private fun key(p: Place) = "%.5f_%.5f".format(Locale.US, p.lat, p.lon)
    private fun dir(c: Context, p: Place) = File(c.filesDir, "place_photos/" + key(p))

    fun note(c: Context, p: Place) = sp(c).getString("n_" + key(p), "").orEmpty()
    fun setNote(c: Context, p: Place, t: String) = sp(c).edit().apply { if (t.isBlank()) remove("n_" + key(p)) else putString("n_" + key(p), t) }.apply()
    fun photos(c: Context, p: Place): List<File> = dir(c, p).listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()

    suspend fun addPhoto(c: Context, p: Place, u: Uri) = withContext(Dispatchers.IO) {
        runCatching {
            val d = dir(c, p).apply { mkdirs() }
            val f = File(d, "${System.currentTimeMillis()}.jpg")
            c.contentResolver.openInputStream(u)?.use { i -> f.outputStream().use { i.copyTo(it) } }
        }
    }

    /** under a saved place: the note to type and the photos, a long press on one takes it away */
    @Composable
    fun Card(p: Place, ink: Color) {
        val ctx = LocalContext.current
        if (!MapBookmarks.has(ctx, p)) return
        val scope = rememberCoroutineScope()
        var text by remember(p) { mutableStateOf(note(ctx, p)) }
        var pics by remember(p) { mutableStateOf(photos(ctx, p)) }
        var big by remember(p) { mutableStateOf<File?>(null) }
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
            if (u != null) scope.launch { addPhoto(ctx, p, u); pics = photos(ctx, p) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PField(text, { text = it; setNote(ctx, p, it) }, tr("Your note on this place", "Bu yere notun"), Modifier.fillMaxWidth(), icon = "edit")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                pics.forEach { f ->
                    AsyncImage(f, null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                        .clickable { big = if (big == f) null else f })
                }
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = .08f))
                    .clickable { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, contentAlignment = Alignment.Center) {
                    PIcon("add", ink.copy(alpha = .7f), 24.dp)
                }
            }
            big?.let { f ->
                Box(Modifier.fillMaxWidth()) {
                    AsyncImage(f, null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { big = null })
                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(34.dp).clip(CircleShape).background(Color(0xAA000000))
                        .clickable { f.delete(); big = null; pics = photos(ctx, p) }, contentAlignment = Alignment.Center) { PIcon("delete", Color.White, 18.dp) }
                }
            }
        }
    }
}
