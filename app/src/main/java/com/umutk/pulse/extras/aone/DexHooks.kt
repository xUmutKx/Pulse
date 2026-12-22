package com.umutk.pulse.extras.aone

import android.content.Context
import com.umutk.pulse.extras.blackout.Hooks
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * Hooks for the Samsung apps whose code is obfuscated: the method is found by the fixed texts it uses ([DexFind]), not by its name.
 * What was found is remembered in the target app's own files, for that version of the app.
 */
internal object DexHooks {
    fun apply(pkg: String, on: (String) -> Boolean) {
        val keys = when (pkg) {
            "com.sec.android.app.camera" -> listOf("dex_cam_menus", "dex_cam_temp")
            "com.samsung.android.shealthmonitor" -> listOf("dex_healthmon")
            "com.sec.android.app.shealth" -> listOf("dex_shealth_discover")
            "com.sec.android.mimage.photoretouching" -> listOf("dex_retouch_wm")
            "com.samsung.android.sm_cn" -> listOf("dex_smcn_official")
            else -> return
        }.filter(on)
        if (keys.isNotEmpty()) whenApp("dex") { ctx -> install(pkg, ctx, keys) }
    }

    /** The signatures from the cache of this app version, or found now and kept. */
    private fun Context.cached(key: String, find: () -> List<Method>?): List<Method>? {
        val f = File(filesDir ?: return find(), "aone_dex_$key.txt")
        val ver = versionOf(this).toString()
        runCatching {
            val l = f.readLines()
            if (l.size == 2 && l[0] == ver && l[1] == "-") return null // looked for once in this version, not there
            if (l.size > 1 && l[0] == ver) l.drop(1).map { DexFind.method(classLoader, it)!! } else null
        }.getOrNull()?.let { return it }
        val r = find()
        if (r.isNullOrEmpty()) {
            Hooks.log("AOne[$key]: not found in this version")
            runCatching { f.writeText("$ver\n-") }
            return null
        }
        runCatching { f.writeText((listOf(ver) + r.map { DexFind.signature(it) }).joinToString("\n")) }
        return r
    }

    private fun install(pkg: String, ctx: Context, keys: List<String>) {
        val cl = ctx.classLoader
        fun find(vararg texts: String, exact: Boolean = false) = DexFind.search(ctx, texts.toList(), exact)
        fun load(name: String) = runCatching { Class.forName(name, false, cl) }.getOrNull()
        val static = Modifier.PUBLIC or Modifier.STATIC
        fun isPublicStatic(m: Method) = m.modifiers and static == static
        val bool = java.lang.Boolean.TYPE
        when (pkg) {
            "com.sec.android.app.camera" -> camera(ctx, "dex_cam_menus" in keys, "dex_cam_temp" in keys)
            "com.samsung.android.shealthmonitor" -> {
                val m = ctx.cached("hm") {
                    find("fake country not set").mapNotNull { it.method(cl) }.filter { isPublicStatic(it) && it.returnType.isEnum && it.returnType.enumConstants.orEmpty().any { c -> (c as Enum<*>).name == "ALL_SUPPORT" } }.takeIf { it.size == 1 }
                } ?: return
                val all = m[0].returnType.enumConstants.orEmpty().first { (it as Enum<*>).name == "ALL_SUPPORT" }
                X.method(m[0], fixed(all))
            }
            "com.sec.android.app.shealth" -> {
                val m = ctx.cached("sh") {
                    val a = find("isDiscoverPlusSupported()", exact = true).mapNotNull { it.method(cl) }.singleOrNull { it.returnType == bool && it.parameterTypes.isEmpty() } ?: return@cached null
                    val c = DexFind.classes(ctx, listOf("SHEALTH#PromotionManager", "restorePromotions started"), true).singleOrNull()?.let { load(it) } ?: return@cached null
                    val b = c.declaredMethods.singleOrNull { isPublicStatic(it) && it.returnType == bool && it.parameterTypes.isEmpty() } ?: return@cached null
                    listOf(a, b)
                } ?: return
                m.forEach { X.method(it, fixed(false)) }
            }
            "com.sec.android.mimage.photoretouching" -> {
                val types = arrayOf<Class<*>>(android.graphics.Canvas::class.java, Context::class.java)
                val m = ctx.cached("pr") {
                    find("getWatermarkBitmap : requiredSize = ", "saveWatermark : canvas shortAxis = ").mapNotNull { it.method(cl) }
                        .filter { it.returnType == java.lang.Void.TYPE && it.parameterTypes.contentEquals(types) }.takeIf { it.size == 1 }
                } ?: return
                X.method(m[0], NOTHING)
            }
            "com.samsung.android.sm_cn" -> {
                val skip = setOf("android", "androidx", "cleanwx", "clear", "com", "kotlin", "kotlinx", "mobilesmart", "okhttp3", "retrofit2")
                val m = ctx.cached("sm") {
                    find("ro.boot.flash.locked", "device status : ", "rooting:su located at : ").filter { it.cls.substringBefore('.') !in skip }.mapNotNull { it.method(cl) }
                        .filter { it.returnType == Integer.TYPE }.takeIf { it.size == 1 }
                } ?: return
                X.method(m[0], fixed(1))
            }
        }
    }

    private fun camera(ctx: Context, menus: Boolean, noTemp: Boolean) {
        val skip = setOf("androidx", "camera", "co", "com", "kotlin", "vizinsight")
        val m = ctx.cached("cam") {
            DexFind.search(ctx, listOf("initializeBooleanFeatureMap : Tag size = "), false).filter { it.cls.substringBefore('.') !in skip }.mapNotNull { it.method(ctx.classLoader) }
                .filter { it.returnType == java.lang.Void.TYPE && it.parameterTypes.isEmpty() }.takeIf { it.size == 1 }
        } ?: return
        val on = listOf("SUPPORT_SHUTTER_SOUND_MENU", "SUPPORT_AUTO_HDR_MENU", "SUPPORT_LOG_VIDEO", "SUPPORT_FRONT_LOG_VIDEO",
            "SUPPORT_MOTION_PHOTO_CAPTURE_MODE", "SUPPORT_MOTION_PHOTO_BEFORE_AND_AFTER_AS_DEFAULT_CAPTURE_MODE",
            "SUPPORT_FRAME_WATERMARK", "SUPPORT_WATERMARK_FONT_SAMSUNG_SHARP_SANS")
        X.method(m[0], object : AHook() {
            @Suppress("UNCHECKED_CAST")
            override fun after(p: HP) {
                val f = p.self.javaClass.declaredFields.firstOrNull { java.util.EnumMap::class.java.isAssignableFrom(it.type) } ?: return
                f.isAccessible = true
                val map = f.get(p.self) as? MutableMap<Any, Any?> ?: return
                val names = map.keys.firstOrNull()?.javaClass?.enumConstants?.filterIsInstance<Enum<*>>() ?: return
                fun set(n: String, v: Boolean) { names.firstOrNull { it.name == n }?.let { map[it] = v } }
                if (menus) on.forEach { set(it, true) }
                if (noTemp) set("SUPPORT_THERMISTOR_TEMPERATURE", false)
            }
        })
    }
}
