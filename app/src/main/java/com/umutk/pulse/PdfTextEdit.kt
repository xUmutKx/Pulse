package com.umutk.pulse

import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColorN
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColorSpace
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceCMYKColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceGrayColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceRGBColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingColorN
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingColorSpace
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingDeviceCMYKColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingDeviceGrayColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetStrokingDeviceRGBColor
import com.tom_roush.pdfbox.contentstream.operator.DrawObject
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.contentstream.operator.state.SetGraphicsStateParameters
import com.tom_roush.pdfbox.contentstream.operator.state.SetMatrix
import com.tom_roush.pdfbox.contentstream.operator.text.BeginText
import com.tom_roush.pdfbox.contentstream.operator.text.EndText
import com.tom_roush.pdfbox.contentstream.operator.text.MoveText
import com.tom_roush.pdfbox.contentstream.operator.text.MoveTextSetLeading
import com.tom_roush.pdfbox.contentstream.operator.text.NextLine
import com.tom_roush.pdfbox.contentstream.operator.text.SetCharSpacing
import com.tom_roush.pdfbox.contentstream.operator.text.SetFontAndSize
import com.tom_roush.pdfbox.contentstream.operator.text.SetTextHorizontalScaling
import com.tom_roush.pdfbox.contentstream.operator.text.SetTextLeading
import com.tom_roush.pdfbox.contentstream.operator.text.SetTextRenderingMode
import com.tom_roush.pdfbox.contentstream.operator.text.SetTextRise
import com.tom_roush.pdfbox.contentstream.operator.text.SetWordSpacing
import com.tom_roush.pdfbox.contentstream.operator.text.ShowText
import com.tom_roush.pdfbox.contentstream.operator.text.ShowTextAdjusted
import com.tom_roush.pdfbox.contentstream.operator.text.ShowTextLine
import com.tom_roush.pdfbox.contentstream.operator.text.ShowTextLineAndSpace
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSFloat
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.cos.COSString
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType3Font
import com.tom_roush.pdfbox.pdmodel.font.PDVectorFont
import com.tom_roush.pdfbox.util.Matrix
import com.tom_roush.pdfbox.util.Vector
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Real editing of the text printed in a PDF: the letters inside a box are taken out of the page's own drawing (each one is replaced by the same amount of empty
 * space, so the rest of the line stays where it was) and the caller writes the new text where the first one stood, in the same size and colour. No white patch
 * is left behind, so the edit also looks right on coloured paper and the text stays selectable. Only text drawn by the page itself can be taken out; text inside
 * a reused drawing (a form), in vertical writing or in a font made of drawings (Type 3) is left to the patch the caller falls back to.
 */
object PdfTextEdit {
    /** Where the removed text stood: its text matrix at font size 1, its font, its colour and the letters' height on the page (for a fallback font). */
    class Cut(val tm: Matrix, val font: PDFont, val rgb: Int, val height: Float, val own: Boolean)

    /** A box (left, top, right, bottom as fractions of the page, from the top left) and the text that takes its place. */
    class Edit(val box: FloatArray, val text: String)

    /** True when the page's own font can write all of [s] (a font kept with only the letters used on the page often cannot). */
    fun fits(font: PDFont, s: String): Boolean = runCatching {
            if (font is PDType3Font) return@runCatching false
            var i = 0
            while (i < s.length) {
                val cp = s.codePointAt(i); i += Character.charCount(cp)
                if (cp == '\n'.code) continue
                val bytes = font.encode(String(Character.toChars(cp)))
                val code = font.readCode(ByteArrayInputStream(bytes))
                if (font is PDVectorFont && !font.hasGlyph(code)) return@runCatching false
            }
            true
        }.getOrDefault(false)

    private class Glyph(val op: Int, val ord: Int, val cx: Float, val cy: Float, val tm: Matrix, val font: PDFont, val rgb: Int, val adv: Float, val top: Boolean, val h: Float, val blank: Boolean)

    private class Scan(val page: PDPage) : PDFStreamEngine() {
        init {
            listOf(BeginText(), EndText(), MoveText(), MoveTextSetLeading(), NextLine(), SetCharSpacing(), SetFontAndSize(), SetTextHorizontalScaling(), SetTextLeading(),
                SetTextRenderingMode(), SetTextRise(), SetWordSpacing(), ShowText(), ShowTextAdjusted(), ShowTextLine(), ShowTextLineAndSpace(), Concatenate(), Restore(),
                Save(), SetGraphicsStateParameters(), SetMatrix(), SetNonStrokingColor(), SetNonStrokingColorN(), SetNonStrokingColorSpace(), SetNonStrokingDeviceCMYKColor(),
                SetNonStrokingDeviceGrayColor(), SetNonStrokingDeviceRGBColor(), SetStrokingColor(), SetStrokingColorN(), SetStrokingColorSpace(),
                SetStrokingDeviceCMYKColor(), SetStrokingDeviceGrayColor(), SetStrokingDeviceRGBColor(), DrawObject()).forEach { addOperator(it) }
        }
        val box = page.cropBox ?: page.mediaBox
        val glyphs = ArrayList<Glyph>()
        val fontOfOp = HashMap<Int, PDFont>()
        private var depth = 0
        private var op = -1
        private var ord = 0

        override fun processOperator(operator: Operator, operands: List<COSBase>) {
            if (depth == 0) { op++; ord = 0 }
            depth++
            try { super.processOperator(operator, operands) } finally { depth-- }
        }

        override fun showGlyph(textRenderingMatrix: Matrix, font: PDFont, code: Int, displacement: Vector) {
            val gs = graphicsState; val ts = gs.textState
            val top = depth == 1
            val k = ord; if (top) { ord++; fontOfOp[op] = font }
            val fs = ts.fontSize
            if (fs == 0f || font is PDType3Font || font.isVertical) { glyphs += Glyph(op, k, -1f, -1f, textRenderingMatrix, font, 0, 0f, false, 0f, false); return }
            val tw = if (code == 32 && font !is PDType0Font) ts.wordSpacing else 0f
            val adv = -(displacement.x * 1000f + (ts.characterSpacing + tw) * 1000f / fs)
            val m = textRenderingMatrix
            // the middle of the letter, about a third of the way up from its base
            val u = displacement.x / 2f; val v = .32f
            val x = m.scaleX * u + m.shearX * v + m.translateX
            val y = m.shearY * u + m.scaleY * v + m.translateY
            val nx = (x - box.lowerLeftX) / box.width; val ny = 1f - (y - box.lowerLeftY) / box.height
            val rgb = runCatching { gs.nonStrokingColor.toRGB() }.getOrDefault(0)
            val h = kotlin.math.hypot(m.shearX, m.scaleY)
            // the matrix already holds the size, the horizontal scaling and the rise: the new text is written at size 1 with it
            val blank = runCatching { font.toUnicode(code) }.getOrNull()?.isBlank() ?: (code == 32)
            glyphs += Glyph(op, k, nx, ny, m.clone(), font, rgb, adv, top, h, blank)
        }
    }

    /**
     * Takes out the letters whose middle lies inside each edit's box and returns where each box's text began, or null for a box whose letters could not all be taken
     * out (nothing is changed for that box). When the box is one run of letters and the new text is one line, the rest of that run moves up or along so the new text
     * neither leaves a hole nor runs into it. [otherWidth] is the width of a line, in ems, in the fonts used when the page's own font cannot write it.
     */
    fun cut(pd: PDDocument, page: PDPage, edits: List<Edit>, otherWidth: (String) -> Float): List<Cut?> {
        if (edits.isEmpty()) return emptyList()
        val scan = Scan(page); scan.processPage(page)
        val taken = HashSet<Glyph>()
        val wants = edits.map { e ->
            val b = e.box
            val padX = (b[2] - b[0]) * .02f; val padY = (b[3] - b[1]) * .12f
            val inside = scan.glyphs.filter { g -> g !in taken && g.cx >= b[0] - padX && g.cx <= b[2] + padX && g.cy >= b[1] - padY && g.cy <= b[3] + padY }
                .dropWhile { it.blank }.dropLastWhile { it.blank }
            if (inside.isEmpty() || inside.any { !it.top }) null else { taken += inside; inside }
        }
        val own = edits.indices.map { i -> wants[i]?.let { fits(it.first().font, edits[i].text) } ?: false }
        val remove = HashMap<Int, HashMap<Int, Float>>()
        wants.forEachIndexed { i, w ->
            if (w == null) return@forEachIndexed
            w.forEach { g -> remove.getOrPut(g.op) { HashMap() }[g.ord] = g.adv }
            val text = edits[i].text
            val oneRun = w.all { it.op == w[0].op } && w.zipWithNext().all { (a, b) -> b.ord == a.ord + 1 }
            if (oneRun && '\n' !in text.trim()) {
                val em = runCatching { if (own[i]) w[0].font.getStringWidth(text.trim()) / 1000f else otherWidth(text.trim()) }.getOrNull()
                if (em != null && em >= 0f) { val m = remove.getValue(w[0].op); w.forEach { m[it.ord] = 0f }; m[w.last().ord] = -em * 1000f }
            }
        }
        if (remove.isEmpty()) return wants.map { null }
        val parser = PDFStreamParser(page); parser.parse()
        val tokens = parser.tokens
        val out = ArrayList<Any>(tokens.size + 16)
        var op = -1
        for (t in tokens) {
            if (t !is Operator) { out += t; continue }
            op++
            val gone = remove[op]
            if (gone == null) { out += t; continue }
            val font = scan.fontOfOp[op] ?: return wants.map { null }
            when (t.name) {
                "Tj" -> { val s = out.removeAt(out.size - 1) as? COSString ?: return wants.map { null }; out.add(rebuild(listOf(s), font, gone)); out += Operator.getOperator("TJ") }
                "TJ" -> { val a = out.removeAt(out.size - 1) as? COSArray ?: return wants.map { null }; out.add(rebuild((0 until a.size()).map { a.getObject(it) }, font, gone)); out += Operator.getOperator("TJ") }
                "'" -> { val s = out.removeAt(out.size - 1) as? COSString ?: return wants.map { null }; out += Operator.getOperator("T*"); out.add(rebuild(listOf(s), font, gone)); out += Operator.getOperator("TJ") }
                "\"" -> {
                    val s = out.removeAt(out.size - 1) as? COSString ?: return wants.map { null }
                    val ac = out.removeAt(out.size - 1); val aw = out.removeAt(out.size - 1)
                    out += aw; out += Operator.getOperator("Tw"); out += ac; out += Operator.getOperator("Tc"); out += Operator.getOperator("T*")
                    out.add(rebuild(listOf(s), font, gone)); out += Operator.getOperator("TJ")
                }
                else -> return wants.map { null }
            }
        }
        val stream = PDStream(pd)
        stream.createOutputStream(COSName.FLATE_DECODE).use { ContentStreamWriter(it).writeTokens(out) }
        page.setContents(stream)
        return wants.mapIndexed { i, w -> w?.let { val g = it.first(); Cut(g.tm, g.font, g.rgb, g.h, own[i]) } }
    }

    /** One text-showing array where every removed letter is a gap of the same width. */
    private fun rebuild(parts: List<COSBase?>, font: PDFont, gone: Map<Int, Float>): COSArray {
        val arr = COSArray(); val run = ByteArrayOutputStream(); var gap = 0f; var k = 0
        fun flushRun() { if (run.size() > 0) { if (gap != 0f) { arr.add(COSFloat(gap)); gap = 0f }; arr.add(COSString(run.toByteArray())); run.reset() } }
        for (p in parts) {
            when (p) {
                is COSNumber -> { flushRun(); gap += p.floatValue() }
                is COSString -> {
                    val bytes = p.bytes; val inp = ByteArrayInputStream(bytes); var at = 0
                    while (inp.available() > 0) {
                        font.readCode(inp); val end = bytes.size - inp.available()
                        val w = gone[k]
                        if (w != null) { flushRun(); gap += w } else { if (gap != 0f) { arr.add(COSFloat(gap)); gap = 0f }; run.write(bytes, at, end - at) }
                        at = end; k++
                    }
                }
                else -> {}
            }
        }
        flushRun(); if (gap != 0f) arr.add(COSFloat(gap))
        return arr
    }
}
