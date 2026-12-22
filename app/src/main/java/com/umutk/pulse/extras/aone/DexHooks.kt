package com.umutk.pulse.extras.aone

import android.content.Context
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.umutk.pulse.extras.blackout.Hooks
import java.io.File
import java.lang.reflect.Field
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
            "com.samsung.android.dialer" -> listOf("dex_call_geo")
            "com.samsung.android.video" -> listOf("dex_video_speed")
            "com.sec.android.app.samsungapps" -> listOf("dex_store_tabs", "dex_store_ads")
            "com.samsung.android.bixby.agent", "com.samsung.android.bixby.wakeup" -> listOf("dex_bixby_wake", "dex_bixby_bypass")
            else -> return
        }.filter(on)
        if (keys.isNotEmpty()) whenApp("dex") { ctx -> install(pkg, ctx, keys) }
    }

    /** The signatures from the cache of this app version, or found now and kept. */
    private fun Context.cached(key: String, find: () -> List<Method>?): List<Method>? =
        kept(key) { find()?.map { DexFind.signature(it) } }?.map { DexFind.method(classLoader, it) ?: return null }

    /** The same for any lines of text (names of fields and classes). */
    private fun Context.kept(key: String, find: () -> List<String>?): List<String>? {
        val f = File(filesDir ?: return find(), "aone_dex_$key.txt")
        val ver = versionOf(this).toString()
        runCatching {
            val l = f.readLines()
            if (l.size == 2 && l[0] == ver && l[1] == "-") return null // looked for once in this version, not there
            if (l.size > 1 && l[0] == ver) return l.drop(1)
        }
        val r = find()
        if (r.isNullOrEmpty()) {
            Hooks.log("AOne[$key]: not found in this version")
            runCatching { f.writeText("$ver\n-") }
            return null
        }
        runCatching { f.writeText((listOf(ver) + r).joinToString("\n")) }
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
            "com.samsung.android.dialer" -> guarded("dex_call_geo") { callGeo(ctx) }
            "com.samsung.android.video" -> guarded("dex_video_speed") { videoSpeeds(ctx) }
            "com.sec.android.app.samsungapps" -> {
                if ("dex_store_tabs" in keys) guarded("dex_store_tabs") { storeTabs(ctx) }
                if ("dex_store_ads" in keys) guarded("dex_store_ads") { storeAds(ctx) }
            }
            "com.samsung.android.bixby.agent", "com.samsung.android.bixby.wakeup" -> guarded("dex_bixby") { bixby(ctx, "dex_bixby_wake" in keys, "dex_bixby_bypass" in keys) }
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

    // ───────── Phone: the place of a number in the recent calls ─────────

    private fun alloc(c: Class<*>): Any {
        val u = Class.forName("sun.misc.Unsafe")
        val f = u.getDeclaredField("theUnsafe").apply { isAccessible = true }
        return u.getMethod("allocateInstance", Class::class.java).invoke(f.get(null), c)!!
    }

    /** The String field that [text] writes right after [key]. */
    private fun fieldFor(obj: Any, key: String, text: (Any) -> String): Field? {
        val tokens = obj.javaClass.declaredFields.filter { it.type == String::class.java && !Modifier.isStatic(it.modifiers) }.associateBy { f ->
            f.isAccessible = true; "TOKEN_${f.name}".also { f.set(obj, it) }
        }
        val after = text(obj).substringAfter(key, "")
        return tokens.entries.sortedByDescending { it.key.length }.firstOrNull { after.startsWith(it.key) }?.value
    }

    private fun callGeo(ctx: Context) {
        val cl = ctx.classLoader
        val skip = setOf("android", "androidx", "appfunctions_aggregated_deps", "com", "dagger", "kotlin", "kotlinx")
        val open = Modifier.PUBLIC or Modifier.FINAL
        val sig = ctx.kept("geo") {
            fun cls(t: String): Class<*>? = DexFind.classes(ctx, listOf(t), false).filter { it.substringBefore('.') !in skip }
                .mapNotNull { runCatching { X.cls(it, cl) }.getOrNull() }.singleOrNull { it.modifiers and open == open && it.superclass == Any::class.java }
            val geo = fieldFor(alloc(cls("BaseCallLog(id=") ?: return@kept null), "geoCodedLocation=") { it.toString() } ?: return@kept null
            val itemCls = cls("CallLogViewItem {id=") ?: return@kept null
            val m = DexFind.search(ctx, listOf("CallLogViewItem {id="), false).filter { it.cls == itemCls.name }.mapNotNull { it.method(cl) }.singleOrNull() ?: return@kept null
            val group = cls("CallLogGroup(isDateChanged=")
            val item = runCatching {
                val k = itemCls.declaredConstructors.first { it.parameterTypes.size == 1 && it.parameterTypes[0] == group }
                k.isAccessible = true; k.newInstance(alloc(group!!))
            }.getOrElse { alloc(itemCls) }
            val sub = fieldFor(item, "subText=") { o -> (if (m.parameterTypes.isEmpty()) m.invoke(o) else m.invoke(null, o)) as String } ?: return@kept null
            val set = DexFind.search(ctx, listOf("screencall;autopickupreply"), false).filter { it.cls.substringBefore('.') !in skip }.mapNotNull { it.method(cl) }
                .filter { it.parameterTypes.size == 2 && it.returnType == java.lang.Void.TYPE && (sub.declaringClass.name to sub.name) in DexFind.fieldsOf(ctx, it) }.singleOrNull() ?: return@kept null
            listOf(DexFind.signature(set), geo.declaringClass.name, geo.name, sub.declaringClass.name, sub.name)
        } ?: return
        fun field(c: String, n: String) = X.cls(c, cl).getDeclaredField(n).apply { isAccessible = true }
        val geo = field(sig[1], sig[2]); val sub = field(sig[3], sig[4])
        val target = DexFind.method(cl, sig[0]) ?: return
        val put = object : AHook() {
            override fun after(p: HP) {
                runCatching {
                    val place = geo.get(p.args[0]) as? String
                    if (place.isNullOrBlank()) return
                    val old = (sub.get(p.args[1]) as? String).orEmpty()
                    if (!old.endsWith(place)) sub.set(p.args[1], "$old $place".trim())
                }
            }
        }
        generateSequence<Class<*>>(target.declaringClass) { it.superclass }
            .mapNotNull { c -> c.declaredMethods.singleOrNull { it.name == target.name && it.parameterTypes.contentEquals(target.parameterTypes) && !Modifier.isAbstract(it.modifiers) } }
            .forEach { X.method(it, put) }
    }

    // ───────── Video: 3x and 4x ─────────

    private fun videoSpeeds(ctx: Context) {
        val cl = ctx.classLoader
        val sig = ctx.kept("vid") {
            fun refs(t: String) = DexFind.search(ctx, listOf(t), false).mapNotNull { it.method(cl) }
            val set = refs("setPlaySpeed() - service is not ready.").singleOrNull { it.returnType == java.lang.Void.TYPE && it.parameterTypes.contentEquals(arrayOf<Class<*>>(Integer.TYPE)) } ?: return@kept null
            val util = DexFind.holders(ctx, set.declaringClass.name).filter { (c, n) ->
                runCatching { X.cls(c, cl).getDeclaredField(n).let { Modifier.isStatic(it.modifiers) && Modifier.isFinal(it.modifiers) } }.getOrDefault(false)
            }.singleOrNull() ?: return@kept null
            val reset = refs("resetPlaySpeed E").singleOrNull { it.returnType == java.lang.Void.TYPE && it.parameterTypes.isEmpty() } ?: return@kept null
            val info = reset.declaringClass
            val inst = info.declaredFields.singleOrNull { Modifier.isStatic(it.modifiers) && it.type == info } ?: return@kept null
            val speed = DexFind.fieldsOf(ctx, reset).filter { (c, n) -> c == info.name && info.declaredFields.any { it.name == n && it.type == Integer.TYPE } }.singleOrNull() ?: return@kept null
            listOf(util.first, util.second, set.name, info.name, inst.name, speed.second)
        } ?: return
        fun single(c: String, n: String) = X.getStatic(X.cls(c, cl), n)
        val popup = X.cls("com.samsung.android.video.player.popup.PlaySpeedPopup", cl)
        val buttons = java.util.WeakHashMap<Any, List<TextView>>()
        fun plain(l: List<TextView>?) = l?.forEach { b -> b.background = null; b.text = b.text.toString().removeSuffix("x") }
        X.all(popup, "inflateView", object : AHook() {
            override fun after(p: HP) = guarded("dex_video_speed") {
                val self = p.self
                val root = X.get(self, "mAnimationLayout") as ViewGroup
                val row = root.getChildAt(1) as LinearLayout
                row.setPadding(0, 0, 0, 0)
                @Suppress("DiscouragedApi") val id = root.context.resources.getIdentifier("play_speed_select", "drawable", "com.samsung.android.video")
                val made = ArrayList<TextView>()
                for ((label, value) in listOf("3.0" to 12, "4.0" to 16)) {
                    val t = TextView(root.context)
                    t.text = label; t.setTextColor(android.graphics.Color.WHITE); t.gravity = android.view.Gravity.CENTER
                    t.setOnClickListener {
                        guarded("dex_video_speed") {
                            plain(made)
                            t.text = "${label}x"; if (id != 0) t.background = root.context.getDrawable(id)
                            X.set(single(sig[3], sig[4]), sig[5], value)
                            X.call(single(sig[0], sig[1]), sig[2], value)
                            X.call(self, "updateCurrentPlaySpeed", value)
                            X.call(self, "removeMessage", 1)
                            X.call(self, "sendMessage", 1, 3000L)
                        }
                    }
                    made.add(t); row.addView(t)
                }
                buttons[self] = made
            }
        })
        X.all(popup, "onClick", object : AHook() { override fun after(p: HP) { plain(buttons[p.self]) } })
    }

    // ───────── Galaxy Store ─────────

    private fun storeTabs(ctx: Context) {
        val m = ctx.cached("gst") {
            val c = X.cls("com.sec.android.app.commonlib.doc.GetCommonInfoResult", ctx.classLoader)
            val getters = c.declaredMethods.filter { it.parameterTypes.isEmpty() && it.returnType == String::class.java }.map { it to DexFind.fieldsOf(ctx, it) }
            listOf("discoverTabSupport", "benefitsTabSupport").map { f -> getters.singleOrNull { g -> (c.name to f) in g.second }?.first ?: return@cached null }
        } ?: return
        m.forEach { X.method(it, fixed("N")) }
    }

    private fun storeAds(ctx: Context) {
        val cl = ctx.classLoader
        val ads = "com.sec.android.app.samsungapps.curate.ad"
        val m = ctx.cached("gsa") {
            val none = java.lang.Void.TYPE; val bool = java.lang.Boolean.TYPE; val text = String::class.java
            fun find(vararg t: String) = DexFind.search(ctx, t.toList(), true)
            val popups = find("detail_game_download_count").filter { it.cls.startsWith("com.sec.android.app.samsungapps.detail.activity") }.mapNotNull { it.method(cl) }
                .filter { it.returnType == none && it.parameterTypes.isEmpty() }
            val hide = find("WEB_VIEW_POPUP_HIDE_DAY", "WEB_VIEW_POPUP_HIDE_DAY_CLOSEDPOPUP").mapNotNull { it.method(cl) }
                .singleOrNull { it.returnType == bool && it.parameterTypes.contentEquals(arrayOf<Class<*>>(text)) } ?: return@cached null
            val shell = DexFind.classes(ctx, listOf("IP20-SHELL", "Occurred NoSuchAlgorithmException. So will be return default value(yyyyMMddHH). GalaxyApps's hashValue : "), false)
                .filter { it.startsWith("com.samsung.android.game.cloudgame.sdk") }
            val imei = find("IMEI").mapNotNull { it.method(cl) }.toSet()
            val put = shell.flatMap { X.cls(it, cl).declaredMethods.toList() }
                .singleOrNull { it.returnType == none && it.parameterTypes.contentEquals(arrayOf<Class<*>>(text, text, bool)) && it !in imei } ?: return@cached null
            val group = DexFind.search(ctx, listOf("ListPortWithBanner", "ListLandSearchPage"), false).filter { it.cls == "$ads.AdInventoryGroup" }.mapNotNull { it.method(cl) }
                .singleOrNull { Modifier.isStatic(it.modifiers) && it.returnType.name == "$ads.AdDataGroupParent" && it.parameterTypes.contentEquals(arrayOf<Class<*>>(List::class.java)) } ?: return@cached null
            val avail = X.cls("com.sec.android.app.samsungapps.slotpage.GalaxyAppsMainActivity", cl).declaredMethods
                .singleOrNull { it.returnType == none && it.parameterTypes.size == 1 && it.parameterTypes[0].name == "$ads.AdInventoryManager\$PLATFORM" } ?: return@cached null
            listOf(hide, put, group, avail) + popups
        } ?: return
        X.method(m[0], fixed(true))
        X.method(m[1], object : AHook() {
            override fun before(p: HP) {
                when (p.args[0]) {
                    "pengtaiInfo", "tencentReportInfoSupport", "chinaInfo" -> p.result = null
                    "adInfoList" -> p.args[1] = "N"
                }
            }
        })
        X.method(m[2], object : AHook() { override fun before(p: HP) { p.result = X.new(X.cls("$ads.AdDataGroupParent", cl)) } })
        m.drop(3).forEach { X.method(it, NOTHING) }
    }

    // ───────── Bixby: a wake word of your own ─────────

    private fun bixby(ctx: Context, support: Boolean, bypass: Boolean) {
        val cl = ctx.classLoader
        val bool = java.lang.Boolean.TYPE; val text: Class<*> = String::class.java; val locale: Class<*> = java.util.Locale::class.java
        val agent = ctx.packageName == "com.samsung.android.bixby.agent"
        fun methods(c: String) = runCatching { X.cls(c, cl).declaredMethods.toList() }.getOrDefault(emptyList())
        if (support) methods("com.samsung.android.bixby.agent.common.util.datamanager.LabsFeatureManager").filter {
            it.returnType == bool && (it.name == "isLabsMenuSupported" && it.parameterTypes.isEmpty() ||
                it.name in listOf("isSupported", "isAvailable", "isEnabled", "isLabs") && it.parameterTypes.contentEquals(arrayOf(text)))
        }.forEach { X.method(it, object : AHook() { override fun before(p: HP) { if (p.args.isEmpty() || p.args[0] == "labs_custom_wakeup") p.result = true } }) }
        if (!bypass) return
        val checks = if (agent) methods("com.samsung.voicewakeup.wwv.WakeupWordValidator").filter { m ->
            val t = m.parameterTypes
            t.size in 4..5 && (m.returnType == bool && t.count { it == locale } == 1 && t.all { it == text || it == locale } ||
                m.returnType == Integer.TYPE && t.contentEquals(arrayOf(Context::class.java, text, locale, text)))
        } else ctx.cached("bx") {
            DexFind.search(ctx, listOf("WordTypeChecker locale: "), false).filter { it.cls.startsWith("com.samsung.voicewakeup.kwv") }.mapNotNull { it.method(cl) }
                .filter { it.returnType == bool && it.parameterTypes.contentEquals(arrayOf(text, locale)) }
        }.orEmpty()
        checks.forEach { X.method(it, fixed(if (it.returnType == bool) true else 0)) }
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
