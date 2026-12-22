package com.umutk.pulse.extras.aone

import android.content.AttributionSource
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper

/**
 * Root köprüsü. A'nın kendi APK'sı `app_process` ile uid 0 olarak çalıştırılır:
 *   CLASSPATH=<Pulse APK> app_process /system/bin com.umutk.pulse.extras.aone.AOneRootMain <command> ...
 *
 * Komutlar
 *   call <authority> <method> <arg|-> [as=<pkg>] [k:t:v ...]   → ContentProvider.call (t: i l s b f sl)
 *   sem  <class> <ctx|inst|new|static> <method> [t:v ...]      → Samsung framework sınıfı yansıma ile (t: i l b f s n ctx)
 *   key  <set|del> <press> <keycode> [service]                 → SemWindowManager tuş özelleştirme
 *
 * Çıktı: her satır "anahtar<TAB>tip<TAB>değer"; hata "ERR<TAB>mesaj".
 */
object AOneRootMain {
    private lateinit var ctx: Context

    @JvmStatic
    fun main(args: Array<String>) {
        try {
            runCatching { Looper.prepareMainLooper() }
            val at = Class.forName("android.app.ActivityThread")
            val thread = at.getMethod("systemMain").invoke(null)
            ctx = at.getMethod("getSystemContext").invoke(thread) as Context
            when (args.getOrNull(0)) {
                "call" -> call(args.drop(1))
                "sem" -> sem(args.drop(1))
                "key" -> key(args.drop(1))
                else -> println("ERR\tunknown command")
            }
        } catch (t: Throwable) {
            val c = (t as? java.lang.reflect.InvocationTargetException)?.targetException ?: t
            println("ERR\t${c.javaClass.simpleName}: ${c.message}")
        }
        System.out.flush()
        System.exit(0)
    }

    // ── ContentProvider.call (istenirse başka paket adına) ──
    private fun call(a: List<String>) {
        val auth = a[0]; val method = a[1]; val arg = a[2].takeIf { it != "-" }
        var asPkg: String? = null
        val extras = Bundle()
        a.drop(3).forEach { p ->
            if (p.startsWith("as=")) asPkg = p.substring(3) else putTyped(extras, p)
        }
        val res: Bundle? = if (asPkg != null && Build.VERSION.SDK_INT >= 31) spoofCall(auth, method, arg, extras, asPkg!!)
        else ctx.contentResolver.call(auth, method, arg, extras)
        dump(res)
    }

    private fun spoofCall(auth: String, method: String, arg: String?, extras: Bundle, pkg: String): Bundle? {
        val am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null)!!
        val token: IBinder = Binder()
        val holder = am.javaClass.getMethod(
            "getContentProviderExternal", String::class.java, Int::class.javaPrimitiveType, IBinder::class.java, String::class.java
        ).invoke(am, auth, 0, token, "A") ?: throw IllegalStateException("provider yok: $auth")
        val provider = holder.javaClass.getField("provider").get(holder)!!
        val uid = runCatching { ctx.packageManager.getPackageUid(pkg, 0) }.getOrDefault(0)
        val src = AttributionSource.Builder(uid).setPackageName(pkg).build()
        try {
            val m = provider.javaClass.getMethod(
                "call", AttributionSource::class.java, String::class.java, String::class.java, String::class.java, Bundle::class.java
            )
            return m.invoke(provider, src, auth, method, arg, extras) as Bundle?
        } finally {
            runCatching {
                am.javaClass.getMethod("removeContentProviderExternalAsUser", String::class.java, IBinder::class.java, Int::class.javaPrimitiveType)
                    .invoke(am, auth, token, 0)
            }
        }
    }

    // ── Samsung SEM sınıfları ──
    private fun sem(a: List<String>) {
        val cls = Class.forName(a[0])
        val target: Any? = when (a[1]) {
            "ctx" -> cls.getConstructor(Context::class.java).newInstance(ctx)
            "inst" -> cls.getMethod("getInstance").invoke(null)
            "new" -> cls.getConstructor().newInstance()
            else -> null
        }
        val name = a[2]
        val vals = a.drop(3).map { parseTyped(it) }
        val m = cls.methods.firstOrNull { it.name == name && it.parameterTypes.size == vals.size && matches(it.parameterTypes, vals) }
            ?: throw NoSuchMethodException("$name/${vals.size}")
        val r = m.invoke(target, *vals.map { it.second }.toTypedArray())
        println("result\t${r?.javaClass?.simpleName ?: "void"}\t${r ?: ""}")
    }

    // ── Yan tuş: press 4 = uzun bas, 8 = çift bas; keycode 26 = güç/yan tuş ──
    private fun key(a: List<String>) {
        val wmCls = Class.forName("com.samsung.android.view.SemWindowManager")
        val wm = wmCls.getMethod("getInstance").invoke(null)
        val press = a[1].toInt(); val code = a[2].toInt()
        runCatching { wmCls.getMethod("removeKeyCustomizationInfo", String::class.java, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(wm, PKG, press, code) }
        if (a[0] == "set") {
            val intent = Intent("$PKG.AONE_KEY").setClassName(PKG, "$CLS.AOneKeyService")
                .putExtra("press", press).putExtra("code", code)
            val b = Class.forName("com.samsung.android.view.SemWindowManager\$KeyCustomizationInfo\$Builder")
                .getConstructor(Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Intent::class.java, String::class.java)
                .newInstance(press, code, 3, intent, PKG)
            val info = b.javaClass.getMethod("build").invoke(b)
            wmCls.methods.first { it.name == "putKeyCustomizationInfo" && it.parameterTypes.size == 1 }.invoke(wm, info)
        }
        println("result\tok\t${a[0]}")
    }

    // ── yardımcılar ──
    private fun parseTyped(p: String): Pair<Class<*>, Any?> {
        val t = p.substringBefore(':'); val v = p.substringAfter(':')
        return when (t) {
            "i" -> Int::class.javaPrimitiveType!! to v.toInt()
            "l" -> Long::class.javaPrimitiveType!! to v.toLong()
            "b" -> Boolean::class.javaPrimitiveType!! to v.toBoolean()
            "f" -> Float::class.javaPrimitiveType!! to v.toFloat()
            "n" -> String::class.java to null
            "ctx" -> Context::class.java to ctx
            else -> String::class.java to v
        }
    }

    private fun matches(ps: Array<Class<*>>, vals: List<Pair<Class<*>, Any?>>) = ps.indices.all { i ->
        ps[i] == vals[i].first || (vals[i].first == String::class.java && !ps[i].isPrimitive) ||
            (vals[i].first == Context::class.java && ps[i].isAssignableFrom(Context::class.java))
    }

    private fun putTyped(b: Bundle, p: String) {
        val parts = p.split(':', limit = 3)
        if (parts.size < 3) return
        val (k, t, v) = parts
        when (t) {
            "i" -> b.putInt(k, v.toInt())
            "l" -> b.putLong(k, v.toLong())
            "b" -> b.putBoolean(k, v.toBoolean())
            "f" -> b.putFloat(k, v.toFloat())
            "sl" -> b.putSerializable(k, ArrayList(v.split(',').filter { it.isNotEmpty() }))
            else -> b.putString(k, v)
        }
    }

    @Suppress("DEPRECATION")
    private fun dump(b: Bundle?) {
        if (b == null) { println("result\tnull\t"); return }
        b.keySet().sorted().forEach { k ->
            val v = b.get(k)
            val s = when (v) {
                is Collection<*> -> v.joinToString(",")
                is Array<*> -> v.joinToString(",")
                is IntArray -> v.joinToString(",")
                else -> v.toString()
            }.replace('\n', ' ').replace('\t', ' ')
            println("$k\t${v?.javaClass?.simpleName ?: "null"}\t$s")
        }
    }
}

/** Uygulama tarafı: köprüyü root ile çağırır. */
object Bridge {
    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
    fun cmd(vararg args: String) =
        "CLASSPATH=\$(pm path $PKG | head -1 | cut -d: -f2) app_process /system/bin $CLS.AOneRootMain " + args.joinToString(" ") { q(it) }

    suspend fun run(vararg args: String): Map<String, String> {
        val r = Root.exec(cmd(*args))
        val out = linkedMapOf<String, String>()
        (r.out + "\n" + r.err).lineSequence().forEach { l ->
            val p = l.split('\t')
            if (p.size >= 3) out[p[0]] = p.drop(2).joinToString("\t")
            else if (p.size == 2 && p[0] == "ERR") out["ERR"] = p[1]
        }
        if (out.isEmpty() && !r.ok) out["ERR"] = r.err.ifBlank { r.out }.take(300)
        return out
    }

    const val SOUND = "com.samsung.android.media.SemSoundAssistantManager"
    const val CAM = "com.sec.android.app.camera.setting.CameraSettingProvider"
    const val CAM_ASSIST = "com.samsung.android.app.cameraassistant"
    const val HEALTH = "com.samsung.android.sdhms.SemDeviceHealthManager"
    const val SDHMS = "com.sec.android.sdhmssdk.SdhmsSDK"
}
