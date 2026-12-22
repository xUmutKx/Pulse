package com.umutk.pulse.extras.aone

import android.content.Context
import java.lang.reflect.Method
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

/**
 * Finds methods by the texts their code loads (const-string), straight from the app's dex files. It replaces the native DexKit library of the original app,
 * which Pulse does not ship: only this one question is asked, and the answer is remembered by the caller.
 */
internal object DexFind {
    /** A method as the dex file names it: [cls] with dots, [desc] = "(params)return" in dex form. */
    class Ref(val cls: String, val name: String, val desc: String) {
        fun method(cl: ClassLoader): Method? = method(cl, "$cls $name $desc")
    }

    fun signature(m: Method) = m.declaringClass.name + " " + m.name + " " + descOf(m)

    /** The method behind a [signature]; null when the class or the method is not there. */
    fun method(cl: ClassLoader, sig: String): Method? = try {
        val (c, n, d) = sig.split(' ')
        Class.forName(c, false, cl).declaredMethods.firstOrNull { it.name == n && descOf(it) == d }?.apply { isAccessible = true }
    } catch (_: Throwable) { null }

    /** Every method whose code uses all of [texts]; [exact] = the whole text, otherwise a part of it. */
    fun search(ctx: Context, texts: List<String>, exact: Boolean): List<Ref> {
        val all = (1 shl texts.size) - 1
        val out = ArrayList<Ref>()
        each(ctx) { d -> d.scan(texts, exact) { idx, _, mask -> if (mask == all) out += d.ref(idx) } }
        return out
    }

    /** Every class whose methods together use all of [texts]. */
    fun classes(ctx: Context, texts: List<String>, exact: Boolean): List<String> {
        val all = (1 shl texts.size) - 1
        val out = ArrayList<String>()
        each(ctx) { d ->
            val masks = HashMap<Int, Int>()
            d.scan(texts, exact) { _, cls, mask -> masks[cls] = (masks[cls] ?: 0) or mask }
            masks.forEach { (c, m) -> if (m == all) out += dots(d.type(c)) }
        }
        return out
    }

    /** The fields the code of [m] reads or writes, as (class, name). */
    fun fieldsOf(ctx: Context, m: Method): Set<Pair<String, String>> {
        val out = LinkedHashSet<Pair<String, String>>()
        val name = m.declaringClass.name; val desc = descOf(m)
        each(ctx) { d -> d.code(name) { id, code -> d.ref(id).let { if (it.name == m.name && it.desc == desc) d.fieldsIn(code, out) } } }
        return out
    }

    /** The classes that declare a field of type [type], as (class, field name). */
    fun holders(ctx: Context, type: String): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        each(ctx) { d -> d.holders(type, out) }
        return out
    }

    private fun each(ctx: Context, block: (Dex) -> Unit) {
        val ai = ctx.applicationInfo
        for (apk in listOf(ai.sourceDir) + ai.splitSourceDirs.orEmpty()) runCatching {
            ZipFile(apk).use { zip ->
                for (e in zip.entries()) if (e.name.startsWith("classes") && e.name.endsWith(".dex")) block(Dex(zip.getInputStream(e).use { it.readBytes() }))
            }
        }
    }

    private fun dots(t: String) = if (t.startsWith("L")) t.substring(1, t.length - 1).replace('/', '.') else t

    private fun descOf(m: Method) = m.parameterTypes.joinToString("", "(", ")") { type(it) } + type(m.returnType)
    private fun type(c: Class<*>): String = when {
        c.isArray -> "[" + type(c.componentType!!)
        !c.isPrimitive -> "L" + c.name.replace('.', '/') + ";"
        c == Integer.TYPE -> "I"
        c == java.lang.Boolean.TYPE -> "Z"
        c == java.lang.Long.TYPE -> "J"
        c == java.lang.Float.TYPE -> "F"
        c == java.lang.Double.TYPE -> "D"
        c == java.lang.Byte.TYPE -> "B"
        c == java.lang.Short.TYPE -> "S"
        c == Character.TYPE -> "C"
        else -> "V"
    }

    private class Dex(private val b: ByteArray) {
        private val d = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        private var pos = 0
        private val strings = d.getInt(0x38); private val stringOff = d.getInt(0x3C)
        private val typeOff = d.getInt(0x44); private val protoOff = d.getInt(0x4C); private val methodOff = d.getInt(0x5C)
        private val fieldCount = d.getInt(0x50); private val fieldOff = d.getInt(0x54)
        private val classes = d.getInt(0x60); private val classOff = d.getInt(0x64)

        private fun u16(at: Int) = d.getShort(at).toInt() and 0xffff
        private fun uleb(): Int {
            var r = 0; var s = 0
            while (true) { val x = b[pos++].toInt(); r = r or ((x and 0x7f) shl s); if (x and 0x80 == 0) return r; s += 7 }
        }
        /** Start of a string's bytes; its end is the next 0. */
        private fun textAt(i: Int): Int { pos = d.getInt(stringOff + 4 * i); uleb(); return pos }
        private fun string(i: Int): String { val s = textAt(i); var e = s; while (b[e].toInt() != 0) e++; return String(b, s, e - s, Charsets.UTF_8) }
        fun type(i: Int) = string(d.getInt(typeOff + 4 * i))

        fun ref(m: Int): Ref {
            val at = methodOff + 8 * m
            val proto = protoOff + 12 * u16(at + 2)
            val params = d.getInt(proto + 8)
            val p = StringBuilder("(")
            if (params != 0) for (i in 0 until d.getInt(params)) p.append(type(u16(params + 4 + 2 * i)))
            p.append(")").append(type(d.getInt(proto + 4)))
            return Ref(dots(type(u16(at))), string(d.getInt(at + 4)), p.toString())
        }

        fun holders(type: String, out: MutableList<Pair<String, String>>) {
            for (i in 0 until fieldCount) {
                val at = fieldOff + 8 * i
                if (dots(type(u16(at + 2))) == type) out += dots(type(u16(at))) to string(d.getInt(at + 4))
            }
        }

        /** Calls [hit] with (method id, code offset) for every method of the class [name] that has code. */
        fun code(name: String, hit: (Int, Int) -> Unit) {
            for (c in 0 until classes) {
                val def = classOff + 32 * c
                val data = d.getInt(def + 24)
                if (data == 0 || dots(type(d.getInt(def))) != name) continue
                pos = data
                val fields = uleb() + uleb(); val direct = uleb(); val virtual = uleb()
                repeat(fields) { uleb(); uleb() }
                for (n in listOf(direct, virtual)) {
                    var id = 0
                    repeat(n) { id += uleb(); uleb(); val code = uleb(); if (code != 0) { val next = pos; hit(id, code); pos = next } }
                }
            }
        }

        /** The operands of iget…iput (0x52-0x5f) and sget…sput (0x60-0x6d); read at every code unit, so the caller compares with what it expects. */
        fun fieldsIn(code: Int, out: MutableSet<Pair<String, String>>) {
            for (i in 0 until d.getInt(code + 12) - 1) {
                val at = code + 16 + 2 * i
                if (b[at].toInt() !in 0x52..0x6d) continue
                val f = u16(at + 2)
                if (f < fieldCount) { val o = fieldOff + 8 * f; out += dots(type(u16(o))) to string(d.getInt(o + 4)) }
            }
        }

        /** The string ids that match, as id -> bit of the text. */
        private fun ids(texts: List<String>, exact: Boolean): Map<Int, Int> {
            val want = texts.map { it.toByteArray() }
            val out = HashMap<Int, Int>()
            for (i in 0 until strings) {
                val s = textAt(i)
                var e = s; while (b[e].toInt() != 0) e++
                want.forEachIndexed { k, w ->
                    val last = if (exact) s else e - w.size
                    if ((exact && e - s == w.size) || (!exact && e - s >= w.size)) {
                        var at = s
                        while (at <= last) {
                            var n = 0; while (n < w.size && b[at + n] == w[n]) n++
                            if (n == w.size) { out[i] = (out[i] ?: 0) or (1 shl k); break }
                            at++
                        }
                    }
                }
            }
            return out
        }

        /** Calls [hit] with (method id, class type id, mask of the texts it uses) for every method that uses at least one. */
        fun scan(texts: List<String>, exact: Boolean, hit: (Int, Int, Int) -> Unit) {
            val ids = ids(texts, exact)
            // every text has to be in this dex file, or nothing in it can match: most files are left unread here
            if (ids.values.fold(0) { a, m -> a or m } != (1 shl texts.size) - 1) return
            for (c in 0 until classes) {
                val def = classOff + 32 * c
                val data = d.getInt(def + 24)
                if (data == 0) continue
                pos = data
                val fields = uleb() + uleb(); val direct = uleb(); val virtual = uleb()
                repeat(fields) { uleb(); uleb() }
                for (n in listOf(direct, virtual)) {
                    var id = 0
                    repeat(n) {
                        id += uleb(); uleb(); val code = uleb()
                        if (code != 0) {
                            val mask = uses(code, ids)
                            if (mask != 0) { val next = pos; hit(id, d.getInt(def), mask); pos = next } // naming a method moves pos
                        }
                    }
                }
            }
        }

        /**
         * Looks for const-string (0x1a, 16-bit id) and const-string/jumbo (0x1b, 32-bit id) at every code unit. Reading an operand as an instruction could match by
         * chance, but only with exactly the wanted id behind it, and the callers ask for one single method with the right types.
         */
        private fun uses(code: Int, ids: Map<Int, Int>): Int {
            val n = d.getInt(code + 12)
            var mask = 0
            for (i in 0 until n - 1) {
                val at = code + 16 + 2 * i
                val op = b[at].toInt()
                if (op == 0x1a) mask = mask or (ids[u16(at + 2)] ?: 0)
                else if (op == 0x1b && i < n - 2) mask = mask or (ids[d.getInt(at + 2)] ?: 0)
            }
            return mask
        }
    }
}
