package com.umutk.pulse.extras.maps

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Voice
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.util.Locale

/** What the teacher says: written at the foot of the picture and spoken by the phone, as loud as the street is set. */
internal object StreetLessonUi {
    @Composable fun BoxScope.Said(g: StreetPlay, set: StreetSet, l: SLesson) {
        val ctx = LocalContext.current; var at by remember { mutableIntStateOf(0) }; val voice = remember { arrayOfNulls<TextToSpeech>(1) }; val ready = remember { booleanArrayOf(false) }
        DisposableEffect(Unit) {
            runCatching { voice[0] = Voice.make(ctx) { ok -> if (ok == TextToSpeech.SUCCESS) voice[0]?.let { t -> Voice.prepare(ctx, t, if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.US); ready[0] = true } } }
            onDispose { runCatching { voice[0]?.stop(); voice[0]?.shutdown() }; voice[0] = null } }
        LaunchedEffect(Unit) {
            delay(900)
            while (true) { val line = l.says[at]; val before = g.tick; delay(350)
                // a game that stands still (the app left, the screen off) is not taught
                if (g.tick == before) { runCatching { voice[0]?.stop() }; delay(400); continue }
                val loud = set.sound; val spoken = ready[0] && loud > .02f && runCatching { voice[0]?.speak(line, TextToSpeech.QUEUE_FLUSH, android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, loud.coerceIn(.05f, 1f)) }, "street-lesson") == TextToSpeech.SUCCESS }.getOrDefault(false)
                delay(1600L + line.length * 38L); var n = 0; while (spoken && n++ < 60 && runCatching { voice[0]?.isSpeaking == true }.getOrDefault(false)) delay(150)
                delay(700); at = (at + 1) % l.says.size; if (at == 0) delay(6000) } }
        Text(l.says[at], color = Color.White, fontSize = 14.5.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 118.dp, start = 96.dp, end = 96.dp).widthIn(max = 460.dp).background(Color(0x99101216), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 7.dp))
    }
}
