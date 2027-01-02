package com.umutk.pulse.features

import com.umutk.pulse.tr
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * What is inside a compiled file, as names: the classes, fields and methods of a DEX (Android) and of a .NET DLL, and the exported functions
 * of a native Windows DLL. It reads the tables only; no instructions are decompiled and nothing is changed.
 */
internal object CodeDump {
    private const val MAX_TYPES = 20_000

    /** One class: its package or namespace, its name, what it extends and one line per member. */
    class Type(val space: String, val name: String, val base: String, val members: List<String>)
    class Result(val what: String, val types: List<Type>, val exports: List<String>)

    fun read(f: File): Result {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        return when {
            b.limit() > 0x70 && b.get(0) == 'd'.code.toByte() && b.get(1) == 'e'.code.toByte() && b.get(2) == 'x'.code.toByte() -> dex(b)
            b.limit() > 0x40 && b.get(0) == 'M'.code.toByte() && b.get(1) == 'Z'.code.toByte() -> pe(b)
            else -> throw IllegalArgumentException(tr("Not a DEX or a DLL file", "DEX ya da DLL dosyası değil"))
        }
    }

    private fun ByteBuffer.u2(at: Int) = getShort(at).toInt() and 0xFFFF
    private fun ByteBuffer.u4(at: Int) = getInt(at)
    private fun ByteBuffer.u1(at: Int) = get(at).toInt() and 0xFF

    // ------------------------------------------------------------------ DEX
    private fun dex(b: ByteBuffer): Result {
        var p = 0
        fun uleb(): Int { var v = 0; var s = 0; while (true) { val x = b.u1(p++); v = v or ((x and 0x7F) shl s); if (x < 0x80 || s > 28) return v; s += 7 } }
        val sOff = b.u4(0x3C); val tOff = b.u4(0x44); val pOff = b.u4(0x4C); val fOff = b.u4(0x54); val mOff = b.u4(0x5C)
        val cCount = b.u4(0x60); val cOff = b.u4(0x64)
        fun str(i: Int): String {
            p = b.u4(sOff + i * 4); uleb()
            val start = p; while (b.get(p) != 0.toByte()) p++
            return String(b.array(), start, p - start, Charsets.UTF_8)
        }
        /** "[Ljava/lang/String;" as "String[]". */
        fun nice(d: String): String {
            val dims = d.takeWhile { it == '[' }.length
            val t = d.drop(dims)
            val n = when (t.firstOrNull()) {
                'V' -> "void"; 'Z' -> "boolean"; 'B' -> "byte"; 'S' -> "short"; 'C' -> "char"; 'I' -> "int"; 'J' -> "long"; 'F' -> "float"; 'D' -> "double"
                'L' -> t.substring(1, t.length - 1).replace('/', '.').substringAfterLast('.')
                else -> t
            }
            return n + "[]".repeat(dims)
        }
        fun type(i: Int) = str(b.u4(tOff + i * 4))
        val types = ArrayList<Type>()
        for (c in 0 until minOf(cCount, MAX_TYPES)) {
            val at = cOff + c * 32
            val full = type(b.u4(at)).removePrefix("L").removeSuffix(";").replace('/', '.')
            val sup = b.u4(at + 8)
            val data = b.u4(at + 24)
            val members = ArrayList<String>()
            if (data != 0) {
                p = data
                val counts = IntArray(4) { uleb() }
                // the four lists follow one another; reading a name moves the cursor, so it is put back after each
                for (list in 0..3) {
                    var idx = 0
                    repeat(counts[list]) {
                        idx += uleb(); uleb(); if (list >= 2) uleb()
                        val here = p
                        if (list < 2) {
                            val e = fOff + idx * 8
                            members += nice(type(b.u2(e + 2))) + " " + str(b.u4(e + 4))
                        } else {
                            val e = mOff + idx * 8
                            val proto = pOff + b.u2(e + 2) * 12
                            val params = b.u4(proto + 8)
                            val args = if (params == 0) "" else (0 until b.u4(params)).joinToString(", ") { nice(type(b.u2(params + 4 + it * 2))) }
                            members += nice(type(b.u4(proto + 4))) + " " + str(b.u4(e + 4)) + "(" + args + ")"
                        }
                        p = here
                    }
                }
            }
            types += Type(full.substringBeforeLast('.', ""), full.substringAfterLast('.'), if (sup < 0) "" else nice(type(sup)), members)
        }
        return Result("DEX " + String(b.array(), 4, 3, Charsets.US_ASCII), types, emptyList())
    }

    // ------------------------------------------------------------------ Windows DLL (PE), with or without .NET tables
    private fun pe(b: ByteBuffer): Result {
        val pe = b.u4(0x3C)
        require(b.u4(pe) == 0x4550) { tr("Not a DLL file", "DLL dosyası değil") }
        val sections = b.u2(pe + 6); val optSize = b.u2(pe + 20); val opt = pe + 24
        val dirs = opt + if (b.u2(opt) == 0x20B) 112 else 96
        fun at(rva: Int): Int {
            for (i in 0 until sections) {
                val s = opt + optSize + i * 40
                val va = b.u4(s + 12); val size = maxOf(b.u4(s + 8), b.u4(s + 16))
                if (rva >= va && rva < va + size) return rva - va + b.u4(s + 20)
            }
            throw IllegalArgumentException(tr("Broken file", "Bozuk dosya"))
        }
        fun cstr(o: Int): String { var e = o; while (b.get(e) != 0.toByte()) e++; return String(b.array(), o, e - o, Charsets.UTF_8) }
        val exports = ArrayList<String>()
        val exp = b.u4(dirs)
        if (exp != 0) {
            val e = at(exp); val n = minOf(b.u4(e + 24), MAX_TYPES); val names = if (n > 0) at(b.u4(e + 32)) else 0
            for (i in 0 until n) exports += cstr(at(b.u4(names + i * 4)))
        }
        val cli = b.u4(dirs + 14 * 8)
        if (cli == 0) return Result(tr("Native DLL", "Yerel DLL"), emptyList(), exports)

        val root = at(b.u4(at(cli) + 8))
        require(b.u4(root) == 0x424A5342) { tr("Broken .NET data", "Bozuk .NET verisi") }
        var p = root + 16 + b.u4(root + 12)
        val streams = b.u2(p + 2); p += 4
        var tables = 0; var strings = 0
        repeat(streams) {
            val off = b.u4(p); val name = cstr(p + 8)
            if (name == "#~" || name == "#-") tables = root + off
            if (name == "#Strings") strings = root + off
            p += 8 + (name.length / 4 + 1) * 4
        }
        val heaps = b.u1(tables + 6)
        val valid = b.getLong(tables + 8)
        val rows = IntArray(64)
        var q = tables + 24
        for (i in 0 until 64) if (valid ushr i and 1L != 0L) { rows[i] = b.u4(q); q += 4 }
        val si = if (heaps and 1 != 0) 4 else 2
        val gi = if (heaps and 2 != 0) 4 else 2
        val bi = if (heaps and 4 != 0) 4 else 2
        fun idx(t: Int) = if (rows[t] > 0xFFFF) 4 else 2
        fun coded(bits: Int, vararg t: Int) = if (t.maxOf { rows[it] } >= (1 shl (16 - bits))) 4 else 2
        fun read(o: Int, size: Int) = if (size == 4) b.u4(o) else b.u2(o)
        // the tables up to MethodDef, in their order: Module, TypeRef, TypeDef, FieldPtr, Field, MethodPtr, MethodDef
        val extends = coded(2, 0x02, 0x01, 0x1B)
        val size = intArrayOf(
            2 + si + gi * 3, coded(2, 0x00, 0x1A, 0x23, 0x01) + si * 2, 4 + si * 2 + extends + idx(0x04) + idx(0x06),
            idx(0x04), 2 + si + bi, idx(0x06), 8 + si + bi + idx(0x08),
        )
        val start = IntArray(7)
        for (i in 0..6) { start[i] = q; q += rows[i] * size[i] }
        fun text(i: Int) = cstr(strings + i)
        val count = rows[0x02]
        val types = ArrayList<Type>()
        for (t in 0 until minOf(count, MAX_TYPES)) {
            val o = start[2] + t * size[2]
            val name = text(read(o + 4, si)); val space = text(read(o + 4 + si, si))
            if (name == "<Module>") continue
            fun first(row: Int, field: Boolean) = read(start[2] + row * size[2] + 4 + si * 2 + extends + if (field) 0 else idx(0x04), if (field) idx(0x04) else idx(0x06))
            val members = ArrayList<String>()
            val f0 = first(t, true); val f1 = if (t + 1 < count) first(t + 1, true) else rows[0x04] + 1
            for (i in f0 until f1) if (i in 1..rows[0x04]) members += text(read(start[4] + (i - 1) * size[4] + 2, si))
            val m0 = first(t, false); val m1 = if (t + 1 < count) first(t + 1, false) else rows[0x06] + 1
            for (i in m0 until m1) if (i in 1..rows[0x06]) members += text(read(start[6] + (i - 1) * size[6] + 8, si)) + "()"
            types += Type(space, name, "", members)
        }
        return Result(".NET " + cstr(root + 16), types, exports)
    }
}
