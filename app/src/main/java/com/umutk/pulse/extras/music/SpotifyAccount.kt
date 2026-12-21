package com.umutk.pulse.extras.music

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/** Copies a secret: marked sensitive, so the keyboard's clipboard strip and Android's copy preview do not show it. */
fun copySecret(c: Context, label: String, v: String) {
    runCatching {
        val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, v)
        if (Build.VERSION.SDK_INT >= 24) clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        cm.setPrimaryClip(clip)
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(c, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
    }
}

/**
 * The Spotify account in the music settings: signed out, a sign-in row and a paste row; signed in, the person's own token
 * (hidden until the eye is pressed, with a copy button) and a sign-out that really ends the session in Pulse.
 * Redraws on [ArtCanvas.version], so signing in or out shows at once.
 */
@Composable
fun SpotifyAccountBox(c: Context) {
    val ver = ArtCanvas.version.intValue
    val dc = remember(ver) { ArtCanvas.spDc(c) }
    // signed in either way: the sp_dc cookie, or the official login (whose sign-out was missing from these settings)
    remember(ver) { com.umutk.pulse.extras.spotify.SpotifyAuth.restore(c) }
    val official = com.umutk.pulse.extras.spotify.SpotifyAuth.loggedIn
    val signedIn = dc.isNotBlank() || official
    val access = remember(ver, official) { ArtCanvas.accessToken(c) ?: com.umutk.pulse.extras.spotify.SpotifyAuth.storedAccess(c) }
    var login by remember { mutableStateOf(false) }
    var paste by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    var show by remember(ver) { mutableStateOf(false) }
    val green = Color(0xFF1DB954)

    Text(tr("Spotify account", "Spotify hesabı"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    if (!signedIn) {
        Row(Modifier.fillMaxWidth().clickable { login = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("person", T.sub, 22.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(tr("Sign in to Spotify", "Spotify'a giriş yap"), color = T.text, fontSize = 15.sp)
                Text(tr("Canvas, lyrics and your lists", "Canvas, sözler ve listelerin"), color = T.sub, fontSize = 12.sp)
            }
            PIcon("chevron", T.sub, 16.dp)
        }
        Row(Modifier.fillMaxWidth().clickable { paste = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("key", T.sub, 22.dp)
            Text(tr("Paste a token (sp_dc)", "Jeton yapıştır (sp_dc)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("person", green, 22.dp)
            Text(tr("Signed in to Spotify", "Spotify'a giriş yapıldı"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
            Box(Modifier.size(40.dp).clickable { show = !show }, contentAlignment = Alignment.Center) { PIcon(if (show) "eyeOff" else "eyeOn", T.sub, 20.dp) }
        }
        if (dc.isNotBlank()) TokenRow(c, "sp_dc", dc, show)
        if (access != null) TokenRow(c, tr("Access token (1 hour)", "Erişim jetonu (1 saat)"), access, show)
        Row(Modifier.fillMaxWidth().clickable { paste = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("key", T.sub, 22.dp)
            Text(tr("Change token", "Jetonu değiştir"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
        }
        PButton(tr("Sign out of Spotify", "Spotify'dan çık"), Modifier.padding(vertical = 6.dp), danger = true) { ask = true }
    }

    if (login) SpotifyLoginDialog { v -> login = false; if (!v.isNullOrBlank()) ArtCanvas.setSpDc(c, v) }
    if (paste) {
        var t by remember { mutableStateOf("") }
        WinAlert({ paste = false }, title = { Text(tr("Spotify token", "Spotify jetonu")) },
            confirmButton = { Text(tr("OK", "Tamam"), Modifier.clickable { if (t.isNotBlank()) ArtCanvas.setSpDc(c, t.trim()); paste = false }) },
            dismissButton = { Text(tr("Cancel", "İptal"), Modifier.clickable { paste = false }) }, text = { Column {
                Text(tr("The sp_dc cookie of open.spotify.com", "open.spotify.com'un sp_dc çerezi"), color = T.sub, fontSize = 12.sp)
                BasicTextField(t, { t = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 14.sp), cursorBrush = SolidColor(T.text),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
                Row(Modifier.clickable { paste = false; login = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("person", T.sub, 20.dp); Text(tr("Sign in to Spotify", "Spotify'a giriş yap"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
            } })
    }
    if (ask) WinAlert({ ask = false }, title = { Text(tr("Sign out of Spotify?", "Spotify'dan çıkılsın mı?")) },
        confirmButton = { Text(tr("Sign out", "Çık"), Modifier.clickable { ask = false; ArtCanvas.signOut(c) }) },
        dismissButton = { Text(tr("Cancel", "İptal"), Modifier.clickable { ask = false }) },
        text = { Text(tr("The token and Spotify's sign-in in Pulse's web pages are removed.", "Jeton ve Pulse'taki web sayfalarının Spotify girişi silinir."), color = T.sub, fontSize = 13.sp) })
}

/** One token: hidden as dots with its last four characters, or in full (selectable); the copy button copies it either way. */
@Composable
private fun TokenRow(c: Context, label: String, value: String, show: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(start = 32.dp)) {
            Text(label, color = T.sub, fontSize = 12.sp)
            if (show) SelectionContainer { Text(value, color = T.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
            else Text("•".repeat(12) + value.takeLast(4), color = T.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
        Box(Modifier.size(40.dp).clickable { copySecret(c, label, value) }, contentAlignment = Alignment.Center) { PIcon("copy", T.sub, 20.dp) }
    }
}
