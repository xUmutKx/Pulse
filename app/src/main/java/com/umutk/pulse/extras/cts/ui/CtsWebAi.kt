package com.umutk.pulse.extras.cts.ui

import android.content.Context
import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * ChatGPT, DeepSeek and Gemini asked in the background: their site opens unseen (signed in through the cookies kept from the earlier
 * sign-in), the question is typed into its box and sent, and the reply is read as it grows and shown in CTS's own answer box.
 */
internal object CtsWebAi {
    fun isWeb(src: String) = CtsAiExport.targets.any { it.id == src }
    fun target(src: String) = CtsAiExport.targets.firstOrNull { it.id == src }
    fun title(src: String) = target(src)?.name ?: if (src == "pulse") "Pulse AI" else "Google AI"
    fun startUrl(src: String) = when (src) { "chatgpt" -> "https://chatgpt.com/"; "deepseek" -> "https://chat.deepseek.com/"; else -> "https://gemini.google.com/app" }

    /** One step of the flow, run again and again on the page: types the question once, sends it, then reports the newest reply. */
    fun script(src: String, prompt: String): String {
        val p = org.json.JSONObject.quote(prompt)
        val t = org.json.JSONObject.quote(src)
        return "(function(){var P=$p,T=$t;var S=window.__ctsAi||(window.__ctsAi={sent:false,base:-1,at:0});" +
            "var C={chatgpt:{box:'#prompt-textarea,div[contenteditable=true],textarea',send:'button[data-testid=\"send-button\"],#composer-submit-button',ans:'[data-message-author-role=\"assistant\"]',busy:'button[data-testid=\"stop-button\"],button[aria-label*=\"Stop\"]'}," +
            "deepseek:{box:'textarea#chat-input,textarea',send:'div[role=button][aria-disabled=\"false\"],button[type=submit]',ans:'.ds-markdown',busy:''}," +
            "gemini:{box:'rich-textarea .ql-editor,div[contenteditable=true],textarea',send:'button.send-button,button[aria-label*=\"Send\"],button[aria-label*=\"Gönder\"]',ans:'message-content,.model-response-text',busy:'button[aria-label*=\"Stop\"],button[aria-label*=\"Durdur\"]'}}[T];" +
            "function q(s){try{return document.querySelector(s)}catch(e){return null}}function qa(s){try{return Array.prototype.slice.call(document.querySelectorAll(s))}catch(e){return []}}" +
            "var u=location.href;if(/\\/auth\\/(login|signin)|sign_in|\\/login|accounts\\.google\\.com\\/(v3\\/)?signin|ServiceLogin/i.test(u))return JSON.stringify({s:'login'});" +
            "if(!S.sent){var b=q(C.box);if(!b)return JSON.stringify({s:'wait'});if(S.base<0)S.base=qa(C.ans).length;" +
            "if(!S.typed){b.focus();if(b.tagName=='TEXTAREA'){var d=Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value');d.set.call(b,P);b.dispatchEvent(new Event('input',{bubbles:true}))}" +
            "else{document.execCommand('selectAll',false,null);document.execCommand('insertText',false,P);b.dispatchEvent(new InputEvent('input',{bubbles:true,data:P,inputType:'insertText'}))}S.typed=Date.now();return JSON.stringify({s:'typed'})}" +
            "if(Date.now()-S.typed<700)return JSON.stringify({s:'typed'});" +
            "var sb=qa(C.send).filter(function(x){return !x.disabled&&x.getAttribute('aria-disabled')!='true'})[0];" +
            "if(sb){sb.click()}else{var o={key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true,cancelable:true};b.dispatchEvent(new KeyboardEvent('keydown',o));b.dispatchEvent(new KeyboardEvent('keypress',o));b.dispatchEvent(new KeyboardEvent('keyup',o))}" +
            "S.sent=true;S.at=Date.now();return JSON.stringify({s:'sent'})}" +
            "var a=qa(C.ans);if(a.length<=S.base){if(Date.now()-S.at>12000&&S.retry!=1){S.retry=1;var b2=q(C.box),sb2=qa(C.send).filter(function(x){return !x.disabled})[0];if(sb2)sb2.click()}return JSON.stringify({s:'sent'})}" +
            "var l=a[a.length-1];return JSON.stringify({s:'read',t:(l.innerText||'').trim(),busy:C.busy?!!q(C.busy):false})})()"
    }
}

/** The reply of [src] to [prompt], read from its page opened unseen; emits that hidden page. Empty until the reply starts to come. */
@Composable
internal fun rememberWebAiAnswer(src: String, prompt: String, retry: Int, makeWeb: (Context) -> WebView): CtsAnswer {
    var text by remember(src, prompt, retry) { mutableStateOf("") }
    var failed by remember(src, prompt, retry) { mutableStateOf(false) }
    var done by remember(src, prompt, retry) { mutableStateOf(false) }
    var view by remember(src, prompt, retry) { mutableStateOf<WebView?>(null) }
    val on = CtsWebAi.isWeb(src) && prompt.isNotBlank()
    if (on) Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
        AndroidView(factory = { c -> makeWeb(c).also { w -> w.settings.blockNetworkImage = true; w.settings.javaScriptEnabled = true; w.settings.domStorageEnabled = true
            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(w, true); w.loadUrl(CtsWebAi.startUrl(src)); view = w } },
            onRelease = { w -> runCatching { w.stopLoading(); w.destroy() } },
            modifier = Modifier.fillMaxWidth().requiredHeight(760.dp).graphicsLayer { alpha = 0f })
    }
    LaunchedEffect(view, src, prompt, retry) {
        val w = view ?: return@LaunchedEffect
        if (!on) return@LaunchedEffect
        runCatching { w.onResume() }
        val js = CtsWebAi.script(src, prompt)
        var same = 0; var last = ""; var seenAny = false
        repeat(150) { n ->
            delay(if (n == 0) 2500 else 1000)
            val got = suspendCancellableCoroutine<String> { cont ->
                runCatching { w.evaluateJavascript(js) { raw -> cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault(""))) } }
                    .onFailure { cont.resumeWith(Result.success("")) }
            }
            val o = runCatching { org.json.JSONObject(got) }.getOrNull() ?: return@repeat
            when (o.optString("s")) {
                "login" -> { failed = true; done = true; runCatching { w.stopLoading(); w.onPause() }; return@LaunchedEffect }
                "read" -> {
                    val t = o.optString("t")
                    if (t.isNotEmpty()) { seenAny = true; if (t != text) text = t; if (t == last && !o.optBoolean("busy")) same++ else same = 0; last = t }
                    if (same >= 3) { done = true; runCatching { w.stopLoading(); w.onPause() }; return@LaunchedEffect }
                }
            }
            if (n >= 45 && !seenAny) { failed = true; done = true; runCatching { w.stopLoading(); w.onPause() }; return@LaunchedEffect }
        }
        if (text.isEmpty()) failed = true
        done = true
    }
    return CtsAnswer(text, failed, emptyList(), done)
}
