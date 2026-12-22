package com.umutk.pulse.extras.blackout

import android.app.Activity
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.TypedArray
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.View

/**
 * WhatsApp "deep dark": the engine of WaDeepDark (MIT, Dhangofa, github.com/Dhangofa/WaDeepDark), written again in Kotlin for BlackOut's hooks. Instead of
 * listing WhatsApp's own colours it sorts every colour the app is about to draw by its RGB range: the deep greenish backgrounds become [Cfg.bg], the bars, menus
 * and incoming bubbles [Cfg.bar], the dark teal of outgoing bubbles [Cfg.bubble]. Transparency is kept. The three colours are the user's (BlackOut > Module), they
 * are not fixed in the code.
 */
object WaDeep {
    const val BG = "wa_deep_bg"; const val BAR = "wa_deep_bar"; const val BUBBLE = "wa_deep_bubble"
    const val BG_DEFAULT = 0x000000; const val BAR_DEFAULT = 0x151515; const val BUBBLE_DEFAULT = 0x151515

    class Cfg(val bg: Int, val bar: Int, val bubble: Int)

    fun cfg(sp: SharedPreferences) = Cfg(sp.getInt(BG, BG_DEFAULT) and 0xFFFFFF, sp.getInt(BAR, BAR_DEFAULT) and 0xFFFFFF, sp.getInt(BUBBLE, BUBBLE_DEFAULT) and 0xFFFFFF)

    /** The colour the engine draws instead of [c] (c itself when it is none of WhatsApp's dark greens). */
    fun map(c: Int, k: Cfg): Int {
        val a = c ushr 24
        if (a == 0) return c
        val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
        val to = when {
            r in 5..25 && g in 15..35 && b in 20..40 -> k.bg                       // #0b141a #111b21: the deep backgrounds
            r in 20..45 && g in 30..55 && b in 35..65 -> k.bar                      // #182229 #202c33 #233138: bars, menus, incoming bubbles
            r <= 20 && g in 70..110 && b in 60..90 -> k.bubble                      // #005c4b: outgoing bubbles
            else -> return c
        }
        return (a shl 24) or to
    }

    fun install(k: Cfg) {
        fun hook(f: () -> Unit) { try { f() } catch (t: Throwable) { Hooks.log("BlackOut WaDeep: $t") } }
        val before = object : Hook() {
            override fun beforeHookedMethod(param: HookParam) {
                val a = param.args
                if (a.isNotEmpty() && a[0] is Int) a[0] = map(a[0] as Int, k)
            }
        }
        val after = object : Hook() {
            override fun afterHookedMethod(param: HookParam) { (param.result as? Int)?.let { param.result = map(it, k) } }
        }
        val int = Integer.TYPE
        // every screen: the window itself black first, so a page that draws nothing is not grey
        hook {
            Hooks.one(Activity::class.java, "onCreate", Bundle::class.java, object : Hook() {
                override fun afterHookedMethod(param: HookParam) {
                    try { (param.thisObject as Activity).window.setBackgroundDrawable(ColorDrawable(0xFF000000.toInt() or k.bg)) } catch (_: Throwable) { }
                }
            })
        }
        hook { Hooks.one(Paint::class.java, "setColor", int, before) }
        hook { Hooks.one(Canvas::class.java, "drawColor", int, before) }
        hook { Hooks.one(View::class.java, "setBackgroundColor", int, before) }
        hook { Hooks.one(ColorDrawable::class.java, "setColor", int, before) }
        hook { Hooks.ctors(ColorDrawable::class.java, before) }
        hook { Hooks.one(TypedArray::class.java, "getColor", int, int, after) }
        hook { Hooks.one(ColorStateList::class.java, "getDefaultColor", after) }
        hook { Hooks.one(ColorStateList::class.java, "getColorForState", IntArray::class.java, int, after) }
        hook { Hooks.ctors(PorterDuffColorFilter::class.java, before) }
        if (Build.VERSION.SDK_INT >= 29) hook { Hooks.ctors(android.graphics.BlendModeColorFilter::class.java, before) }
    }
}
