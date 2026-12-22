package com.umutk.pulse.extras.aone

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.umutk.pulse.extras.blackout.Hook
import com.umutk.pulse.extras.blackout.HookParam
import com.umutk.pulse.extras.blackout.Hooks
import de.robv.android.xposed.XSharedPreferences
import java.lang.reflect.Field
import java.lang.reflect.Method

/*
 * What A's hooks are written with: a thin layer over Pulse's own hook entry (extras/blackout/Hooks.kt) and the reflection the hooks need.
 * This file and the three hook files run inside other apps: they must not touch Compose, resources or any other class of Pulse.
 */

/** What a callback sees; [self] is the object the method was called on. */
internal class HP(private val p: HookParam) {
    val self: Any get() = p.thisObject!!
    val args: Array<Any?> get() = p.args
    var result: Any?
        get() = p.result
        set(v) { p.result = v }
}

/** One callback. Setting [HP.result] in [before] skips the original method. */
internal open class AHook : Hook() {
    open fun before(p: HP) {}
    open fun after(p: HP) {}
    final override fun beforeHookedMethod(param: HookParam) = before(HP(param))
    final override fun afterHookedMethod(param: HookParam) = after(HP(param))
}

/** The method does nothing any more and answers [v]. */
internal fun fixed(v: Any?): AHook = object : AHook() { override fun before(p: HP) { p.result = v } }
internal val NOTHING: AHook get() = fixed(null)

internal inline fun guarded(name: String, block: () -> Unit) {
    try { block() } catch (t: Throwable) { Hooks.log("AOne[$name]: ${t.javaClass.simpleName}: ${t.message}") }
}

internal fun SharedPreferences.fresh(): SharedPreferences { ((this as Any) as? XSharedPreferences)?.reload(); return this }

/** The app of this process; null until it has been made. */
internal fun currentApp(): Application? = try {
    Class.forName("android.app.ActivityThread").getDeclaredMethod("currentApplication").apply { isAccessible = true }.invoke(null) as? Application
} catch (_: Throwable) { null }

@Suppress("DEPRECATION")
internal fun versionOf(c: Context): Long = c.packageManager.getPackageInfo(c.packageName, 0).let { if (android.os.Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong() }

/** Runs [block] once with the app: now, or as soon as it is attached (a package is loaded before its app object exists). */
internal fun whenApp(name: String, block: (Application) -> Unit) {
    currentApp()?.let { a -> guarded(name) { block(a) }; return }
    var done = false
    Hooks.one(Application::class.java, "attach", Context::class.java, object : AHook() {
        override fun after(p: HP) {
            if (done) return
            done = true
            guarded(name) { block(p.self as Application) }
        }
    })
}

/** The reflection helpers of the hooks. Every one throws when the target is not there; the callers are inside [guarded] or runCatching. */
internal object X {
    fun cls(name: String, cl: ClassLoader?): Class<*> = Class.forName(name, false, cl)

    /** Hooks every method of that name and says how many there were. */
    fun all(c: Class<*>, name: String, h: AHook): Int { Hooks.all(c, name, h); return c.declaredMethods.count { it.name == name } }
    fun ctors(c: Class<*>, h: AHook): Int { Hooks.ctors(c, h); return c.declaredConstructors.size }
    fun one(c: Class<*>, name: String, vararg rest: Any) = Hooks.one(c, name, *rest)
    fun one(c: String, cl: ClassLoader?, name: String, vararg rest: Any) = Hooks.one(cls(c, cl), name, *rest)
    fun method(m: Method, h: AHook) = Hooks.one(m.declaringClass, m.name, *(m.parameterTypes.toList<Any>() + h).toTypedArray())

    private fun field(c: Class<*>, name: String): Field {
        var k: Class<*>? = c
        while (k != null) {
            try { return k.getDeclaredField(name).apply { isAccessible = true } } catch (_: NoSuchFieldException) { k = k.superclass }
        }
        throw NoSuchFieldException("${c.name}.$name")
    }
    fun get(o: Any?, name: String): Any? = field(o!!.javaClass, name).get(o)
    fun getInt(o: Any?, name: String): Int = field(o!!.javaClass, name).getInt(o)
    fun set(o: Any?, name: String, v: Any?) = field(o!!.javaClass, name).set(o, v)
    fun getStatic(c: Class<*>, name: String): Any? = field(c, name).get(null)
    fun setStatic(c: Class<*>, name: String, v: Any?) = field(c, name).set(null, v)

    private val boxes = mapOf<Class<*>, Class<*>>(
        java.lang.Integer.TYPE to Int::class.javaObjectType, java.lang.Long.TYPE to Long::class.javaObjectType, java.lang.Boolean.TYPE to Boolean::class.javaObjectType,
        java.lang.Float.TYPE to Float::class.javaObjectType, java.lang.Double.TYPE to Double::class.javaObjectType, java.lang.Short.TYPE to Short::class.javaObjectType,
        java.lang.Byte.TYPE to Byte::class.javaObjectType, java.lang.Character.TYPE to Char::class.javaObjectType,
    )
    private fun fits(types: Array<Class<*>>, a: Array<out Any?>) = types.size == a.size && types.indices.all { i ->
        val v = a[i]; if (v == null) !types[i].isPrimitive else (boxes[types[i]] ?: types[i]).isInstance(v)
    }

    /** Calls the method that takes these arguments: the class itself first, then up its parents and their interfaces. */
    fun call(o: Any?, name: String, vararg a: Any?): Any? {
        val start: Class<*> = o!!.javaClass
        var k: Class<*>? = start
        while (k != null) {
            k.declaredMethods.firstOrNull { it.name == name && fits(it.parameterTypes, a) }?.let { it.isAccessible = true; return it.invoke(o, *a) }
            k = k.superclass
        }
        start.methods.firstOrNull { it.name == name && fits(it.parameterTypes, a) }?.let { return it.invoke(o, *a) }
        throw NoSuchMethodException("${start.name}.$name")
    }

    fun new(c: Class<*>): Any = c.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
}
