package com.umutk.pulse.extras.blackout

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Resources
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.callbacks.XC_LoadPackage

/** Read by the BlackOut screen: the LSPosed module flips this to true inside BlackOut's own process, so the app can tell the module is active. */
object Status {
    @JvmStatic fun isActive(): Boolean = false
    /** Which entry runs the module here: "legacy", "modern" or "none" (set by the hook, like [isActive]). */
    @JvmStatic fun api(): String = "none"
    /** The framework that runs the module here, as it names itself with its version (e.g. "LSPosed 1.9.2" or "Vector ..."); "" if unknown. */
    @JvmStatic fun framework(): String = ""
}

/**
 * The module's work, shared by both entry classes: the legacy LSPosed entry ([XposedInit]) and the modern libxposed entry ([ModernEntry]).
 * Every dark neutral grey an enabled app asks for (resources, theme attributes, color state lists, plain color drawables) is answered as black.
 * Settings come from BlackOut's own preferences (grey limit, how much of the brightness stays). Nothing is sent anywhere.
 */
object ModuleCore {
    @Volatile private var started = false

    /** Makes BlackOut's own status check answer "active" and name the API ("legacy" or "modern") inside its own process. */
    fun statusActive(loader: ClassLoader?, api: String, framework: String) {
        try {
            Hooks.oneIn(loader, "com.umutk.pulse.extras.blackout.Status", "isActive", object : Hook() {
                override fun beforeHookedMethod(param: HookParam) { param.result = true }
            })
            Hooks.oneIn(loader, "com.umutk.pulse.extras.blackout.Status", "api", object : Hook() {
                override fun beforeHookedMethod(param: HookParam) { param.result = api }
            })
            Hooks.oneIn(loader, "com.umutk.pulse.extras.blackout.Status", "framework", object : Hook() {
                override fun beforeHookedMethod(param: HookParam) { param.result = framework }
            })
        } catch (_: Throwable) { }
    }

    /** Runs once per process, whichever entry gets here first, so the hooks are never installed twice. */
    fun run(pkg: String, sp: SharedPreferences) {
        synchronized(this) { if (started) return; started = true }
        if (!sp.getBoolean("lsp_on", true)) return
        if (pkg in (sp.getStringSet("lsp_off", emptySet()) ?: emptySet())) return
        val limit = sp.getFloat("limit", 56f).toInt()
        val keep = sp.getFloat("keep", 0f) / 100f
        val tint = sp.getInt("tint", 0)
        val soft = sp.getBoolean("amo_soft", false)
        fun ticked(key: String) = pkg in (sp.getStringSet(key, emptySet()) ?: emptySet())
        val keys = try { sp.all?.size ?: -1 } catch (_: Throwable) { -1 }   // 0 = BlackOut's settings could not be read from inside this app
        Reporter.install(pkg, keys, ticked("fd_apps"), ticked("smart_apps"), ticked("pgmod_apps") || (sp.getStringSet("pgview_" + pkg, emptySet()) ?: emptySet()).isNotEmpty(), sp.getBoolean("hook_test", false))
        // the per-app colour switch (BlackOut > the app > Colours) turns every change off for this app: the grey, web, dark-page and recolour hooks below were still installed when it said "off"
        if (!RecolorRules.enabled(sp, pkg)) return
        if (sp.getBoolean("web_black", false)) WebBlack.install(limit)
        // dark web pages in this app (Dark Reader style): black from the first frame, light pages turned dark; off in BlackOut or per app
        if (sp.getBoolean(WebDark.KEY, false) && pkg !in (sp.getStringSet(WebDark.OFF, emptySet()) ?: emptySet()) && !pkg.contains("inputmethod", true) && !pkg.contains("keyboard", true))
            WebDark.install(sp.getBoolean(WebDark.FILTER, false))
        if (ticked("fd_apps")) ForceDarkHooks.install()
        if (ticked("smart_apps")) PageHooks.install(PageDark.Cfg(0x000000, 0xEBEBEB, true), smart = true)
        else if (ticked("pgmod_apps")) PageHooks.install(PageDark.from({ k, d -> sp.getFloat(k, d) }, sp.getBoolean("pg_hue", true)))
        (sp.getStringSet("pgview_" + pkg, emptySet()) ?: emptySet()).takeIf { it.isNotEmpty() }
            ?.let { ViewEffectHooks.install(PageDark.from({ k, d -> sp.getFloat(k, d) }, sp.getBoolean("pg_hue", true)), it) }

        // WhatsApp deep dark (the WaDeepDark engine, with the colours chosen in BlackOut > Module)
        if (pkg in SystemTweaks.waPkgs && sp.getBoolean(SystemTweaks.WA_BLACK, false)) WaDeep.install(WaDeep.cfg(sp))
        // the per-app switch turns every colour change of this app off (built-in ones too)
        val own = if (RecolorRules.enabled(sp, pkg)) Recolor.builtin(pkg) + Recolor.parse(sp.getString("rc_" + pkg, null)) else emptyList()
        // "every app automatically": whites turn black where the app has no rules of its own. Only the cheap colour lookups are hooked for it (never the drawing hooks below),
        // and never inside a keyboard: hooking every draw call of every app made the phone stutter
        val isKeyboard = pkg.contains("inputmethod", true) || pkg.contains("keyboard", true) || pkg.contains("latin", true)
        val auto = if (own.isEmpty() && RecolorRules.enabled(sp, pkg) && !isKeyboard && sp.getBoolean("lsp_auto", false) && pkg !in (sp.getStringSet("lsp_auto_off", emptySet()) ?: emptySet())) Recolor.auto() else emptyList()
        (own + auto).takeIf { it.isNotEmpty() }?.let { rules ->
            Recolor.install(rules, drawing = own.isNotEmpty())
            // a light color turned fully dark by the user's own rule: apps that paint their page as a picture (Samsung Notes, readers) are not reached by flat-fill rules, so big light pictures, fills and dark text follow the same target color
            val page = own.firstOrNull { Recolor.lum(it.from) > .5f && Recolor.lum(it.to) < .35f && it.strength == 100 }
            if (page != null && !ticked("smart_apps") && !ticked("pgmod_apps")) PageHooks.install(PageDark.Cfg(page.to and 0xFFFFFF, 0xEBEBEB, true))
        }

        fun fix(c: Int): Int { val o = Grey.fix(c, limit, keep, tint, soft); if (o != c) Counters.greys.incrementAndGet(); return o }
        val after = object : Hook() {
            override fun afterHookedMethod(param: HookParam) { (param.result as? Int)?.let { param.result = fix(it) } }
        }
        fun hook(f: () -> Unit) { try { f() } catch (t: Throwable) { Hooks.log("BlackOut: $t") } }
        val int = Integer.TYPE
        hook { Hooks.one(Resources::class.java, "getColor", int, Resources.Theme::class.java, after) }
        hook { Hooks.one(Resources::class.java, "getColor", int, after) }
        hook { Hooks.one(TypedArray::class.java, "getColor", int, int, after) }
        hook { Hooks.one(ColorStateList::class.java, "getDefaultColor", after) }
        hook { Hooks.one(ColorStateList::class.java, "getColorForState", IntArray::class.java, int, after) }
        hook {
            Hooks.one(ColorDrawable::class.java, "draw", Canvas::class.java, object : Hook() {
                override fun beforeHookedMethod(param: HookParam) {
                    val d = param.thisObject as ColorDrawable
                    val c = d.color; val f = fix(c)
                    if (f != c) d.color = f
                }
            })
        }
    }
}

/** Legacy LSPosed entry (xposed_init). Reads the settings with XSharedPreferences. */
class XposedInit : IXposedHookLoadPackage {
    override fun handleLoadPackage(p: XC_LoadPackage.LoadPackageParam) {
        if (p.packageName == "com.umutk.pulse") {
            // the legacy API has no framework name; it only gives its API number (LSPosed and Vector both answer it)
            val n = try { XposedBridge::class.java.getMethod("getXposedVersion").invoke(null) } catch (_: Throwable) { null }
            ModuleCore.statusActive(p.classLoader, "legacy", n?.let { "Xposed API $it" } ?: "")
            return
        }
        val sp = XSharedPreferences("com.umutk.pulse", "blackout")
        sp.reload()
        // the real XSharedPreferences implements SharedPreferences; the local compile-time stub does not, hence the cast
        try { SystemTweaks.run(p.packageName, p.classLoader, sp as android.content.SharedPreferences) } catch (_: Throwable) { }
        // A (extras/aone): its One UI hooks, each off until switched on there (some are in the system server, so before the line below); not in Pulse mini
        if (!com.umutk.pulse.BuildConfig.SAFE) try { com.umutk.pulse.extras.aone.AOneHooks.run(p.packageName, p.classLoader, (XSharedPreferences("com.umutk.pulse", "aone_hooks") as Any) as android.content.SharedPreferences) } catch (_: Throwable) { }
        if (p.packageName == "android") return
        ModuleCore.run(p.packageName, sp as android.content.SharedPreferences)
    }
}
