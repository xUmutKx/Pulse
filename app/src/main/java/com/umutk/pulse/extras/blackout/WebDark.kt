package com.umutk.pulse.extras.blackout

import android.graphics.Color
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.WeakHashMap

/**
 * Dark web pages inside other apps (in-app browsers, mail bodies, help pages), like Dark Reader as a userscript.
 *
 * - Every WebView of the app starts black: its own background is set black as it is made, and a white the app asks for later becomes black,
 *   so there is no white flash before the page draws.
 * - A script goes into each page as early as the app's page callbacks allow (page started, first paint, finished) and again while the view is
 *   on screen: dynamic mode turns light backgrounds dark (white is pure black), dark text and icons light, and light borders dark, the way
 *   Dark Reader's dynamic mode does; filter mode inverts the whole page and turns pictures and videos back. Pages that are already dark are left alone.
 *
 * Only this app's process changes, nothing is written to the system, and the switch in BlackOut (or the per-app switch) undoes it on the app's next start.
 */
object WebDark {
    const val KEY = "web_dark"
    const val OFF = "wd_off"
    const val FILTER = "wd_filter"

    private val ticking = WeakHashMap<WebView, Boolean>()
    private val hookedClients = HashSet<String>()

    private fun hook(f: () -> Unit) { try { f() } catch (t: Throwable) { Hooks.log("BlackOut: web dark $t") } }

    private fun light(c: Int): Boolean {
        if (((c ushr 24) and 255) < 200) return false
        return Recolor.lum(c) > .5f
    }

    @Suppress("DEPRECATION")
    private fun prep(w: WebView) {
        try { w.setBackgroundColor(Color.BLACK) } catch (_: Throwable) { }
        try {
            val s = w.settings
            if (android.os.Build.VERSION.SDK_INT >= 33) s.isAlgorithmicDarkeningAllowed = true
            else if (android.os.Build.VERSION.SDK_INT >= 29) s.forceDark = WebSettings.FORCE_DARK_ON
        } catch (_: Throwable) { }
    }

    private fun inject(w: WebView, js: String) {
        try { w.evaluateJavascript(js, null) } catch (_: Throwable) { }
    }

    /** The app's own page callbacks (its WebViewClient subclass and every parent up to WebViewClient) run the script for each new page. */
    private fun hookClient(cls: Class<*>, js: String) {
        val names = listOf("onPageStarted", "onPageCommitVisible", "onPageFinished")
        var k: Class<*>? = cls
        while (k != null && k != Any::class.java) {
            val kk = k
            for (n in names) {
                val key = kk.name + "#" + n
                val fresh = synchronized(hookedClients) { hookedClients.add(key) }
                if (!fresh) continue
                val declares = try { kk.declaredMethods.any { it.name == n } } catch (_: Throwable) { false }
                if (!declares) continue
                hook {
                    Hooks.all(kk, n, object : Hook() {
                        override fun beforeHookedMethod(param: HookParam) {
                            if (n == "onPageStarted") (param.args.firstOrNull() as? WebView)?.let { prep(it) }
                        }
                        override fun afterHookedMethod(param: HookParam) {
                            (param.args.firstOrNull() as? WebView)?.let { inject(it, js) }
                        }
                    })
                }
            }
            if (kk == WebViewClient::class.java) break
            k = kk.superclass
        }
    }

    fun install(filter: Boolean) {
        val js = SCRIPT.replace("@MODE@", if (filter) "filter" else "dynamic")
        // black from the first frame
        hook {
            Hooks.ctors(WebView::class.java, object : Hook() {
                override fun afterHookedMethod(param: HookParam) { (param.thisObject as? WebView)?.let { prep(it) } }
            })
        }
        // an app that paints its WebView white gets black instead (transparent and dark colours stay as asked)
        hook {
            Hooks.one(WebView::class.java, "setBackgroundColor", Integer.TYPE, object : Hook() {
                override fun beforeHookedMethod(param: HookParam) {
                    val c = param.args[0] as? Int ?: return
                    if (light(c)) param.args[0] = Color.BLACK
                }
            })
        }
        // page callbacks: the default client and every client the app sets
        hook { hookClient(WebViewClient::class.java, js) }
        hook {
            Hooks.one(WebView::class.java, "setWebViewClient", WebViewClient::class.java, object : Hook() {
                override fun beforeHookedMethod(param: HookParam) {
                    val c = param.args[0] ?: return
                    try { hookClient(c.javaClass, js) } catch (t: Throwable) { Hooks.log("BlackOut: web dark client $t") }
                }
            })
        }
        // while the view is on screen the script is offered again (a page that loads without callbacks, a script wiped by navigation); it does nothing when it is already there
        hook {
            Hooks.all(WebView::class.java, "onAttachedToWindow", object : Hook() {
                override fun afterHookedMethod(param: HookParam) {
                    val w = param.thisObject as? WebView ?: return
                    synchronized(ticking) { if (ticking[w] == true) return; ticking[w] = true }
                    val tick = object : Runnable {
                        override fun run() {
                            if (!w.isAttachedToWindow) { synchronized(ticking) { ticking.remove(w) }; return }
                            inject(w, js)
                            w.postDelayed(this, 1000)
                        }
                    }
                    w.post(tick)
                }
            })
        }
    }

    /** The page script (no outside code, nothing is fetched or sent). */
    private const val SCRIPT = """(function(){
var MODE='@MODE@';
function rgb(c){var m=/rgba?\(([\d.]+)[ ,]+([\d.]+)[ ,]+([\d.]+)(?:[ ,\/]+([\d.]+)(%)?)?/.exec(c||'');if(!m)return null;var a=m[4]===undefined?1:parseFloat(m[4]);if(m[5])a/=100;return [+m[1],+m[2],+m[3],a];}
function lum(c){return (.299*c[0]+.587*c[1]+.114*c[2])/255;}
function hsl(c){var r=c[0]/255,g=c[1]/255,b=c[2]/255,mx=Math.max(r,g,b),mn=Math.min(r,g,b),l=(mx+mn)/2,h=0,s=0;if(mx!==mn){var d=mx-mn;s=l>.5?d/(2-mx-mn):d/(mx+mn);h=mx===r?(g-b)/d+(g<b?6:0):mx===g?(b-r)/d+2:(r-g)/d+4;h/=6;}return [h,s,l];}
function hue(p,q,t){if(t<0)t+=1;if(t>1)t-=1;if(t<1/6)return p+(q-p)*6*t;if(t<1/2)return q;if(t<2/3)return p+(q-p)*(2/3-t)*6;return p;}
function css(h,s,l,a){var r,g,b;if(s===0){r=g=b=l;}else{var q=l<.5?l*(1+s):l+s-l*s,p=2*l-q;r=hue(p,q,h+1/3);g=hue(p,q,h);b=hue(p,q,h-1/3);}
return 'rgba('+Math.round(r*255)+','+Math.round(g*255)+','+Math.round(b*255)+','+a+')';}
function bgDark(c){var x=hsl(c);return css(x[0],Math.min(x[1],.6),(1-x[2])*.45,c[3]);}
function fgLight(c){var x=hsl(c);return css(x[0],Math.min(x[1],.8),.92-x[2]*.35,c[3]);}
function bdDark(c){var x=hsl(c);return css(x[0],Math.min(x[1],.5),.2+(1-x[2])*.3,c[3]);}
function isDarkPage(doc){var els=[doc.body,doc.documentElement];for(var i=0;i<els.length;i++){var e=els[i];if(!e)continue;var c=rgb(getComputedStyle(e).backgroundColor);if(c&&c[3]>.5)return lum(c)<.35;}return false;}
function init(doc){
if(!doc||!doc.documentElement||doc.__boDark)return;doc.__boDark=1;
var root=doc.documentElement,st=doc.createElement('style');st.id='__boDarkCss';
if(MODE==='filter'){
st.textContent='html{filter:invert(1) hue-rotate(180deg)!important;background:#fff!important}img,video,picture,canvas,iframe,embed,object,svg image,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important}';
(doc.head||root).appendChild(st);
var chk=function(){if(!st.parentNode)return;st.disabled=true;var dk=isDarkPage(doc);st.disabled=false;if(dk)st.remove();};
doc.addEventListener('DOMContentLoaded',chk);if(doc.defaultView)doc.defaultView.addEventListener('load',chk);if(doc.readyState!=='loading')chk();
return;}
st.textContent=':root{color-scheme:dark!important}html{background-color:#000!important}::placeholder{color:#8a8a8a!important}::selection{background:#264f78!important;color:#fff!important}';
(doc.head||root).appendChild(st);
var q=[];
function fix(e){try{
var s=getComputedStyle(e),isSvg=e.namespaceURI==='http://www.w3.org/2000/svg';
var b=rgb(s.backgroundColor);if(b&&b[3]>.05&&lum(b)>.45)e.style.setProperty('background-color',bgDark(b),'important');
var bi=s.backgroundImage;if(bi&&bi.indexOf('gradient')>=0&&bi.indexOf('url(')<0){var nb=bi.replace(/rgba?\([^)]*\)/g,function(m){var c=rgb(m);return c&&lum(c)>.45?bgDark(c):m;});if(nb!==bi)e.style.setProperty('background-image',nb,'important');}
var f=rgb(s.color);if(f&&f[3]>.05&&lum(f)<.5)e.style.setProperty('color',fgLight(f),'important');
var bd=rgb(s.borderTopColor);if(bd&&parseFloat(s.borderTopWidth)>0&&lum(bd)>.45)e.style.setProperty('border-color',bdDark(bd),'important');
if(isSvg){var fl=rgb(s.fill);if(fl&&lum(fl)<.35)e.style.setProperty('fill',fgLight(fl),'important');var sk=rgb(s.stroke);if(sk&&lum(sk)<.35)e.style.setProperty('stroke',fgLight(sk),'important');}
if(e.tagName==='IFRAME'){var go=function(){try{init(e.contentDocument);}catch(x){}};go();e.addEventListener('load',go);}
}catch(x){}}
function add(n){if(n.nodeType!==1||n.id==='__boDarkCss')return;q.push(n);var d=n.querySelectorAll?n.querySelectorAll('*'):[];for(var i=0;i<d.length;i++)q.push(d[i]);}
var busy=false;function work(){busy=true;var t=Date.now();while(q.length&&Date.now()-t<8)fix(q.pop());if(q.length)setTimeout(work,16);else busy=false;}
function kick(){if(!busy)work();}
add(root);kick();
doc.addEventListener('DOMContentLoaded',function(){add(root);kick();});
new MutationObserver(function(ms){for(var i=0;i<ms.length;i++){var m=ms[i];if(m.type==='childList'){for(var j=0;j<m.addedNodes.length;j++)add(m.addedNodes[j]);}else if(m.target.nodeType===1&&m.attributeName==='class')q.push(m.target);}kick();})
.observe(root,{childList:true,subtree:true,attributes:true,attributeFilter:['class']});
}
init(document);
})();"""
}
