package com.umutk.pulse.extras.ytx

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit

private val LINK = Regex("""(?i)\b(?:https?://|www\.|youtu\.be/|(?:m\.)?youtube\.com/)[^\s<>"']+""")
private val TIME = Regex("""(?<![\d:.])(?:(\d{1,2}):)?([0-5]?\d):([0-5]\d)(?![\d:])""")
private val CHANNEL = Regex("""(?i)^https?://(?:www\.|m\.)?youtube\.com/(?:@|channel/|c/|user/)[^?#]+""")
private val START = Regex("""[?&#](?:t|start)=(?:(\d+)h)?(?:(\d+)m)?(?:(\d+)s?)?""")

/** The place an address asks for ("t=90", "t=1m30s"), in milliseconds; 0 when it asks for none. */
internal fun linkStart(url: String): Long { val m = START.find(url) ?: return 0L; fun n(i: Int): Long { return m.groupValues[i].toLongOrNull() ?: 0L }; return (n(1) * 3600 + n(2) * 60 + n(3)) * 1000 }

/**
 * A text whose web addresses are marked (underlined, in [linkColor]) and open when tapped: a YouTube address opens in YTXTube itself, any other in the browser.
 * With [onTime] the times in it ("1:05") are marked too and give their place in the video, in milliseconds.
 */
@Composable
fun LinkText(text: String, color: Color, linkColor: Color, modifier: Modifier = Modifier, fontSize: TextUnit = TextUnit.Unspecified, lineHeight: TextUnit = TextUnit.Unspecified, maxLines: Int = Int.MAX_VALUE, onTime: ((Long) -> Unit)? = null) {
    val ctx = LocalContext.current; val channel = LocalChannelOpener.current; val times = onTime != null
    val styled = remember(text, linkColor, times) {
        buildAnnotatedString {
            var at = 0
            fun plain(s: String) {
                var a = 0
                if (times) for (m in TIME.findAll(s)) {
                    append(s.substring(a, m.range.first)); val (h, min, sec) = m.destructured
                    pushStringAnnotation("time", (((h.toLongOrNull() ?: 0L) * 3600 + min.toLong() * 60 + sec.toLong()) * 1000).toString()); pushStyle(SpanStyle(color = linkColor)); append(m.value); pop(); pop(); a = m.range.last + 1
                }
                append(s.substring(a))
            }
            for (m in LINK.findAll(text)) {
                plain(text.substring(at, m.range.first))
                // a sentence's last mark is not part of the address
                val raw = m.value.trimEnd('.', ',', ';', ':', ')', '!', '?')
                pushStringAnnotation("url", if (raw.startsWith("http", true)) raw else "https://$raw")
                pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)); append(raw); pop(); pop()
                append(m.value.substring(raw.length))
                at = m.range.last + 1
            }
            plain(text.substring(at))
        }
    }
    ClickableText(styled, modifier = modifier, style = androidx.compose.material3.LocalTextStyle.current + TextStyle(color = color, fontSize = fontSize, lineHeight = lineHeight), maxLines = maxLines) { off ->
        styled.getStringAnnotations("url", off, off).firstOrNull()?.let { a ->
            // a video or a channel stays in the app, whichever app the phone opens YouTube addresses with
            if (parseYouTubeLink(a.item) != null) { ytx(ctx)?.intentHandler?.let { it(Intent(Intent.ACTION_VIEW, Uri.parse(a.item))); return@ClickableText } }
            CHANNEL.find(a.item)?.let { channel(it.value); return@ClickableText }
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.item)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return@ClickableText
        }
        styled.getStringAnnotations("time", off, off).firstOrNull()?.let { onTime?.invoke(it.item.toLong()) }
    }
}

private fun ytx(c: android.content.Context): YtxActivity? { var x: android.content.Context? = c; while (x is android.content.ContextWrapper) { if (x is YtxActivity) return x; x = x.baseContext }; return null }
