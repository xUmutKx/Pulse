// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Hızlı açılış (~1.3 sn): katalog görsellerinden çapraz akan kolaj (cihazdaki ikon paketi kullanılmaz) + patlayarak oturan logo. */
@Composable
fun SplashOverlay(s: Store, onDone: () -> Unit) {
    val ctx = LocalContext.current
    // yalnızca önceden indirilmiş (önbellekteki) görseller; ilk açılışta boş, sonraki açılışlarda tam dolu
    val covers = remember { s.splashUrls.shuffled().take(45) }
    val drift by rememberInfiniteTransition(label = "d").animateFloat(0f, 1f, infiniteRepeatable(tween(2500, easing = LinearEasing)), label = "dr")
    val logo = remember { Animatable(0f) }
    val boom = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val spin by rememberInfiniteTransition(label = "s").animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "sp")
    LaunchedEffect(Unit) {
        logo.animateTo(1.15f, spring(dampingRatio = .45f, stiffness = 500f))
        // only as long as the first list needs: gone as soon as apps (and their pictures) are there, never more than 2.5 s
        kotlinx.coroutines.withTimeoutOrNull(2500) { androidx.compose.runtime.snapshotFlow { s.apps.isNotEmpty() }.first { it } }
        boom.animateTo(1f, tween(200)); delay(120)
        fade.animateTo(0f, tween(220)); onDone()
    }
    Box(Modifier.fillMaxSize().alpha(fade.value).background(Brush.verticalGradient(listOf(Color(0xFF1B6E9E), Color(0xFF1D2C5A), Color(0xFF0B1020)))).clickable { onDone() }) {
        Row(Modifier.fillMaxSize().graphicsLayer { rotationZ = -18f; scaleX = 1.8f; scaleY = 1.8f }.alpha(.75f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(5) { col ->
                Column(Modifier.weight(1f).offset(y = ((if (col % 2 == 0) -1 else 1) * drift * 140f - 70f).dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(9) { r ->
                        val idx = col * 9 + r
                        val catalog = covers.getOrNull(idx % maxOf(covers.size, 1))
                        val bm: ImageBitmap? = null
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFF1D3F66), Color(0xFF0B1A33))))) {
                            bm?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            catalog?.let { coil.compose.AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x00000000), Color(0xB0050914)))))
        Box(Modifier.align(Alignment.Center).size(260.dp).scale(.3f + boom.value * 3f).alpha(1f - boom.value).background(Color(0x66FFFFFF), CircleShape))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(150.dp).scale(logo.value).alpha(logo.value.coerceIn(0f, 1f)).background(Brush.verticalGradient(listOf(Color(0xFF2F86C6), Color(0xFF1B3E7A))), CircleShape).border(3.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                PunkEmblem(124, Modifier, true, 5, hole = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            PunkLogo(52f, Modifier.scale(logo.value).alpha(logo.value.coerceIn(0f, 1f)), align = Alignment.CenterHorizontally)
        }
    }
}
