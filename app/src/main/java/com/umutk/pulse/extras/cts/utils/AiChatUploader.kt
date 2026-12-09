/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts.utils

import com.umutk.pulse.extras.cts.data.SearchEngine
import org.json.JSONObject

/**
 * Generates the injected automation script for AI-chat engine tabs (Phase 1:
 * Duck.ai). The tab loads the real chat site and the script drives the page's
 * own UI — hidden file input, composer, send button — so the site's own code
 * performs the upload with its own tokens. No private APIs, no synthetic HTTP.
 *
 * Golden rules (see guide.md §0):
 *  - fail-open: any missing element stops the script and the tab stays usable;
 *  - console logs (`AIPOST[<Engine>] <step>`) are the ONLY feedback channel —
 *    evaluateJavascript does not await the returned Promise;
 *  - the script never sends the prompt without its image: "send button became
 *    enabled by the attachment alone" is the attach-confirmation signal.
 */
object AiChatUploader {

    /**
     * Builds the one-shot autopost script for [engine]. [image] is the encoded
     * circle crop, [prompt] the composer text sent alongside it. The script is
     * idempotent per document (`window.__stAutopost`), so repeated injections
     * across redirects/reloads are safe; the screen consumes the pending payload
     * only when the console reports `sent`.
     */
    fun autopostScript(engine: SearchEngine, image: EncodedImage, prompt: String): String {
        // Base64 needs no escaping; prompt and selectors may contain quotes —
        // both go in JSON-quoted.
        val quotedPrompt = JSONObject.quote(prompt)
        // Send-button selector per engine (guide §5: selectors drift — re-verify
        // at 360×740 before rewriting):
        //  - duck.ai: the only button[type=submit]; aria-label "Ask" on desktop,
        //    "Send" at phone width.
        //  - Brave Leo (search.brave.com/ask): button[aria-label="Ask"] with
        //    type="button" — the page's only type=submit is a sidebar "Close",
        //    so duck.ai's submit-based selector would miss it.
        val sendSelector = when (engine) {
            is SearchEngine.DuckAI ->
                "button[type=submit][aria-label=\"Ask\"], button[type=submit][aria-label=\"Send\"], button[type=submit]"
            is SearchEngine.BraveLeo ->
                "button[aria-label=\"Ask\"]"
            is SearchEngine.ChatGPT ->
                "button[data-testid=\"send-button\"], #composer-submit-button"
            else -> return ""
        }
        val quotedSendSelector = JSONObject.quote(sendSelector)
        return """
            (function () {
              // Stage guard: 'sent' (this document already delivered the chat) and
              // 'running' (another instance of this script is mid-flow — a second
              // concurrent instance would re-attach after the first one sent and
              // duplicate the upload) both block re-runs. Only a FAILED attempt
              // allows a re-injection to retry the whole flow, and the Kotlin side
              // only re-injects while the payload is still pending.
              if (window.__stAutopostStage === 'sent' || window.__stAutopostStage === 'running') return;
              window.__stAutopostStage = 'running';
              var ENGINE = ${JSONObject.quote(engine.name)};
              var B64 = "${image.base64}";
              var PROMPT = $quotedPrompt;
              var SEND_SEL = $quotedSendSelector;
              function log(m) { try { console.warn('AIPOST[' + ENGINE + '] ' + m); } catch (e) {} }
              function fail(m) { window.__stAutopostStage = 'failed'; log(m); return m; }
              function q(sel) { try { return document.querySelector(sel); } catch (e) { return null; } }
              function waitFor(fn, ms) {
                return new Promise(function (res) {
                  var t0 = Date.now();
                  var h = setInterval(function () {
                    var v = null;
                    try { v = fn(); } catch (e) {}
                    if (v) { clearInterval(h); res(v); }
                    else if (Date.now() - t0 > ms) { clearInterval(h); res(null); }
                  }, 300);
                });
              }
              function attach(input) {
                var bin = atob(B64), bytes = new Uint8Array(bin.length);
                for (var k = 0; k < bin.length; k++) bytes[k] = bin.charCodeAt(k);
                var dt = new DataTransfer();
                dt.items.add(new File([bytes], 'image.jpg', { type: 'image/jpeg' }));
                try { input.files = dt.files; } catch (e) { log('files-error ' + e); }
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new Event('change', { bubbles: true }));
              }
              function fillTextarea(ta, text) {
                if (ta.tagName !== 'TEXTAREA') { ta.focus(); document.execCommand('selectAll', false, null); document.execCommand('insertText', false, text); return; }
                var set = Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype, 'value').set;
                set.call(ta, text);
                ta.dispatchEvent(new Event('input', { bubbles: true }));
              }
              function composerEl() { return q('#prompt-textarea') || q('textarea'); }
              function composerText(el) { return el ? (el.tagName === 'TEXTAREA' ? el.value : (el.innerText || '').trim()) : ''; }
              function fileObj() {
                var bin = atob(B64), bytes = new Uint8Array(bin.length);
                for (var k = 0; k < bin.length; k++) bytes[k] = bin.charCodeAt(k);
                return new File([bytes], 'image.jpg', { type: 'image/jpeg' });
              }
              // a site that opens its file picker itself (input.click() / showPicker) gets the picture instead of a picker
              try {
                if (!window.__stPickHook) {
                  window.__stPickHook = true;
                  var oc = HTMLInputElement.prototype.click, osp = HTMLInputElement.prototype.showPicker;
                  HTMLInputElement.prototype.click = function () {
                    if (this.type === 'file' && window.__stAutopostStage === 'running') { attach(this); log('picker-hooked'); return; }
                    return oc.apply(this, arguments);
                  };
                  if (osp) HTMLInputElement.prototype.showPicker = function () {
                    if (this.type === 'file' && window.__stAutopostStage === 'running') { attach(this); log('picker-hooked'); return; }
                    return osp.apply(this, arguments);
                  };
                }
              } catch (e) {}
              // the attach button of the composer (+, paperclip, "Attach", "Upload", "Add photos") — its own label in any language
              function attachButton() {
                var bs = document.querySelectorAll('button,[role=button],label');
                for (var i = 0; i < bs.length; i++) {
                  var b = bs[i], t = ((b.getAttribute('aria-label') || '') + ' ' + (b.getAttribute('title') || '') + ' ' + (b.getAttribute('data-testid') || '')).toLowerCase();
                  if (/attach|upload|image|photo|file|plus|add|ekle|yükle|görsel|resim|dosya/.test(t) && b.offsetParent !== null) return b;
                }
                return null;
              }
              // a picture shown in the composer (a blob: / data: thumbnail) counts as attached
              function hasThumb() {
                var im = document.querySelectorAll('img');
                for (var i = 0; i < im.length; i++) { var s = im[i].src || ''; if ((s.indexOf('blob:') === 0 || s.indexOf('data:image') === 0) && im[i].offsetParent !== null) return im[i]; }
                return null;
              }
              // the last way in: the picture pasted (and dropped) on the composer, as a copied image is
              function pasteInto(el) {
                try {
                  var dt = new DataTransfer(); dt.items.add(fileObj());
                  el.focus();
                  el.dispatchEvent(new ClipboardEvent('paste', { clipboardData: dt, bubbles: true, cancelable: true }));
                } catch (e) { log('paste-error ' + e); }
                try {
                  var dt2 = new DataTransfer(); dt2.items.add(fileObj());
                  ['dragenter', 'dragover', 'drop'].forEach(function (n) { el.dispatchEvent(new DragEvent(n, { dataTransfer: dt2, bubbles: true, cancelable: true })); });
                } catch (e) {}
              }
              function firstEnabled(sel) {
                var list = document.querySelectorAll(sel);
                for (var i = 0; i < list.length; i++) if (!list[i].disabled) return list[i];
                return null;
              }
              async function run() {
                var input = await waitFor(function () { return q('input[type=file]'); }, 6000);
                if (!input) {
                  // no file field yet: the attach button makes it (its picker is answered with the picture by the hook above)
                  var ab = await waitFor(attachButton, 6000);
                  if (ab) { log('attach-button'); ab.click(); input = await waitFor(function () { return q('input[type=file]'); }, 4000); }
                }
                if (!input) {
                  var c0 = await waitFor(function () { return composerEl() || q('[contenteditable=true]'); }, 8000);
                  if (!c0) return fail('no-file-input');
                  log('paste');
                  pasteInto(c0);
                  if (!(await waitFor(function () { return hasThumb() || firstEnabled(SEND_SEL); }, 6000))) return fail('no-file-input');
                  input = null;
                }
                // The page can still be hydrating when this script first runs: the
                // change event may fire before the site's own listener is bound,
                // and the attachment never registers. Re-attach until the send
                // button enables (attachment registered) or the window ends — the
                // site replaces the input's file per change, so re-dispatching the
                // same single file cannot stack duplicates.
                var send = null;
                for (var attempt = 0; attempt < 6 && !send; attempt++) {
                  if (attempt > 0) log('attach-retry ' + attempt);
                  if (input) attach(input);
                  send = await waitFor(function () { return firstEnabled(SEND_SEL) || hasThumb(); }, 4500);
                  if (!send && attempt === 2) { var ce = composerEl() || q('[contenteditable=true]'); if (ce) { log('paste'); pasteInto(ce); } }
                }
                // Attachment-confirmed == send button became enabled by the
                // attachment alone (empty composer keeps it disabled). This is the
                // signal that the image was registered; it also prevents ever
                // sending a prompt without its image.
                if (!send) return fail('attach-failed');
              var composer = await waitFor(function () { return composerEl(); }, 10000);
              if (!composer) return fail('no-composer');
              fillTextarea(composerEl() || composer, PROMPT);
              await new Promise(function (r) { setTimeout(r, 400); });
              // The keyboard opening or a viewport relayout can recreate the
              // composer node mid-flow — verify the text landed and re-fill
              // against the fresh node before sending.
              var check = composerEl();
              if (!check || composerText(check) !== PROMPT) {
                fillTextarea(check || composer, PROMPT);
                await new Promise(function (r) { setTimeout(r, 300); });
              }
              send = await waitFor(function () { return firstEnabled(SEND_SEL); }, 8000);
              if (!send) return fail('send-failed');
              send.click();
              window.__stAutopostStage = 'sent';
              log('sent');
              return 'sent';
              }
              run();
            })()
        """.trimIndent()
    }
}
