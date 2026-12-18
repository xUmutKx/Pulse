package com.umutk.pulse.features;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The text of any text-like file, whatever it was saved as: UTF-8 (with or without a BOM), UTF-16 and UTF-32 (by their BOM, or an XML file that starts with
 * "<?" in two-byte characters), the encoding an XML file names in its first line, Windows-1254 for old Turkish files; and two binary formats turned into
 * readable text: Android's binary XML (AndroidManifest.xml and the layouts inside an APK) and Apple's binary property list (bplist00).
 * Written in plain Java so it runs (and is tested) on any JVM; the Android framework names (android:label ...) are looked up only where android.R exists.
 */
public final class FileDecode {
    private FileDecode() {}

    /** A file read as text: [kind] is "text", "axml" or "bplist"; [binary] files are saved beside the original (never over it). */
    public static final class Decoded {
        public final String text, kind, charset;
        public final boolean bom, binary;
        Decoded(String text, String kind, String charset, boolean bom, boolean binary) { this.text = text; this.kind = kind; this.charset = charset; this.bom = bom; this.binary = binary; }
    }

    /** The largest file read whole (the code editor's own limit). */
    public static final long MAX = 48L * 1024 * 1024;

    /** The text of [f], or null when it cannot be read or is larger than [max]. */
    public static Decoded read(File f, long max) {
        try {
            if (!f.isFile() || f.length() > max) return null;
            byte[] b;
            try (InputStream in = new FileInputStream(f)) { b = readAll(in, max); }
            return decode(b);
        } catch (Throwable t) { return null; }
    }

    public static Decoded read(File f) { return read(f, MAX); }

    /** The text of [b] (see the class note). Never null. */
    public static Decoded decode(byte[] b) {
        if (isAxml(b)) { String x = null; try { x = axml(b); } catch (Throwable ignored) {} if (x != null) return new Decoded(x, "axml", "UTF-8", false, true); }
        if (isBplist(b)) { String x = null; try { x = bplist(b); } catch (Throwable ignored) {} if (x != null) return new Decoded(x, "bplist", "UTF-8", false, true); }
        int n = b.length;
        if (n >= 3 && (b[0] & 0xff) == 0xEF && (b[1] & 0xff) == 0xBB && (b[2] & 0xff) == 0xBF) return new Decoded(new String(b, 3, n - 3, StandardCharsets.UTF_8), "text", "UTF-8", true, false);
        if (n >= 4 && (b[0] & 0xff) == 0xFF && (b[1] & 0xff) == 0xFE && b[2] == 0 && b[3] == 0) return text(b, 4, "UTF-32LE", true);
        if (n >= 4 && b[0] == 0 && b[1] == 0 && (b[2] & 0xff) == 0xFE && (b[3] & 0xff) == 0xFF) return text(b, 4, "UTF-32BE", true);
        if (n >= 2 && (b[0] & 0xff) == 0xFF && (b[1] & 0xff) == 0xFE) return text(b, 2, "UTF-16LE", true);
        if (n >= 2 && (b[0] & 0xff) == 0xFE && (b[1] & 0xff) == 0xFF) return text(b, 2, "UTF-16BE", true);
        String wide = utf16Guess(b);
        if (wide != null) return text(b, 0, wide, false);
        // the encoding an XML (or HTML) file names in its first line
        String head = new String(b, 0, Math.min(n, 400), StandardCharsets.ISO_8859_1);
        Matcher m = Pattern.compile("^\\s*<\\?xml[^>]*encoding\\s*=\\s*[\"']([A-Za-z0-9._:-]+)[\"']").matcher(head);
        if (m.find()) {
            String cs = m.group(1);
            if (!cs.equalsIgnoreCase("utf-8") && !cs.equalsIgnoreCase("utf8")) {
                try { if (Charset.isSupported(cs)) return text(b, 0, Charset.forName(cs).name(), false); } catch (Throwable ignored) {}
            }
        }
        try {
            String s = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString();
            return new Decoded(s, "text", "UTF-8", false, false);
        } catch (CharacterCodingException e) {
            return text(b, 0, "windows-1254", false);
        }
    }

    private static Decoded text(byte[] b, int skip, String cs, boolean bom) {
        Charset c;
        try { c = Charset.forName(cs); } catch (Throwable t) { c = StandardCharsets.UTF_8; cs = "UTF-8"; }
        return new Decoded(new String(b, skip, b.length - skip, c), "text", cs, bom, false);
    }

    /** UTF-16 without a BOM: most odd (or even) bytes of the first block are zero and the others are not. */
    private static String utf16Guess(byte[] b) {
        int n = Math.min(b.length, 1024) & ~1;
        if (n < 8) return null;
        int zEven = 0, zOdd = 0;
        for (int i = 0; i < n; i += 2) { if (b[i] == 0) zEven++; if (b[i + 1] == 0) zOdd++; }
        int half = n / 2;
        if (zOdd > half * 7 / 10 && zEven < half / 10) return "UTF-16LE";
        if (zEven > half * 7 / 10 && zOdd < half / 10) return "UTF-16BE";
        return null;
    }

    /** True when [f] starts like Android's binary XML or Apple's binary plist (read as readable text by [read]). */
    public static boolean binaryText(File f) {
        try (InputStream in = new FileInputStream(f)) {
            byte[] h = new byte[8]; int n = in.read(h);
            if (n < 8) return false;
            return isAxml(h) || isBplist(h);
        } catch (Throwable t) { return false; }
    }

    /** True when the first bytes are a BOM of UTF-16 or UTF-32, or two-byte text (plain text the "no NUL byte" test turns away). */
    public static boolean wideText(File f) {
        try (InputStream in = new FileInputStream(f)) {
            byte[] h = new byte[1024]; int n = in.read(h);
            if (n < 2) return false;
            if (((h[0] & 0xff) == 0xFF && (h[1] & 0xff) == 0xFE) || ((h[0] & 0xff) == 0xFE && (h[1] & 0xff) == 0xFF)) return true;
            byte[] c = new byte[n]; System.arraycopy(h, 0, c, 0, n);
            return utf16Guess(c) != null;
        } catch (Throwable t) { return false; }
    }

    /**
     * Saves [text] for a file read as [d]: in the file's own encoding (and BOM). A binary file (Android binary XML, binary plist) is never written over:
     * the text goes to a file beside it ("name (text).ext"), which is returned.
     */
    public static File write(File f, String text, Decoded d) throws IOException {
        File out = f;
        if (d != null && d.binary) {
            String name = f.getName(); int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name, ext = dot > 0 ? name.substring(dot) : ".xml";
            out = new File(f.getParentFile(), base + " (text)" + ext);
        }
        Charset c = StandardCharsets.UTF_8;
        if (d != null && !d.binary) { try { c = Charset.forName(d.charset); } catch (Throwable ignored) {} }
        try (OutputStream o = new FileOutputStream(out)) {
            if (d != null && d.bom && !d.binary) {
                String cs = c.name().toUpperCase(Locale.ROOT);
                if (cs.equals("UTF-8")) o.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
                else if (cs.equals("UTF-16LE")) o.write(new byte[]{(byte) 0xFF, (byte) 0xFE});
                else if (cs.equals("UTF-16BE")) o.write(new byte[]{(byte) 0xFE, (byte) 0xFF});
                else if (cs.equals("UTF-32LE")) o.write(new byte[]{(byte) 0xFF, (byte) 0xFE, 0, 0});
                else if (cs.equals("UTF-32BE")) o.write(new byte[]{0, 0, (byte) 0xFE, (byte) 0xFF});
            }
            o.write(text.getBytes(c));
        }
        return out;
    }

    static byte[] readAll(InputStream in, long max) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[64 * 1024]; long total = 0; int r;
        while ((r = in.read(buf)) > 0) { bo.write(buf, 0, r); total += r; if (total > max) throw new IOException("too large"); }
        return bo.toByteArray();
    }

    // ---- Android binary XML --------------------------------------------------------------------------------------------------------------------------

    public static boolean isAxml(byte[] b) { return b.length >= 8 && b[0] == 0x03 && b[1] == 0x00 && b[2] == 0x08 && b[3] == 0x00; }

    private static int u16(byte[] b, int o) { return (b[o] & 0xff) | ((b[o + 1] & 0xff) << 8); }
    private static int u32(byte[] b, int o) { return (b[o] & 0xff) | ((b[o + 1] & 0xff) << 8) | ((b[o + 2] & 0xff) << 16) | ((b[o + 3] & 0xff) << 24); }

    /** Android's binary XML as indented XML text, or null when it is not valid. */
    public static String axml(byte[] b) {
        if (!isAxml(b)) return null;
        int end = Math.min(b.length, u32(b, 4));
        if (end < 8) end = b.length;
        String[] strings = new String[0];
        int[] resIds = new int[0];
        Map<String, String> prefixOf = new HashMap<>();
        List<String[]> pendingNs = new ArrayList<>();
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        int depth = 0; boolean openTag = false; boolean any = false;
        int p = u16(b, 2);
        while (p + 8 <= end) {
            int type = u16(b, p), hsize = u16(b, p + 2), size = u32(b, p + 4);
            if (size < 8 || p + size > b.length) break;
            switch (type) {
                case 0x0001: strings = stringPool(b, p); break;
                case 0x0180: { int k = (size - hsize) / 4; resIds = new int[k]; for (int i = 0; i < k; i++) resIds[i] = u32(b, p + hsize + i * 4); break; }
                case 0x0100: {
                    int e = p + hsize; String pre = str(strings, u32(b, e)), uri = str(strings, u32(b, e + 4));
                    if (uri != null) { prefixOf.put(uri, pre == null ? "" : pre); pendingNs.add(new String[]{pre, uri}); }
                    break;
                }
                case 0x0102: {
                    if (openTag) { sb.append(">\n"); }
                    int e = p + hsize;
                    String name = str(strings, u32(b, e + 4));
                    int attrStart = u16(b, e + 8), attrSize = u16(b, e + 10), attrCount = u16(b, e + 12);
                    indent(sb, depth); sb.append('<').append(name == null ? "element" : name);
                    boolean many = attrCount + pendingNs.size() > 1;
                    for (String[] ns : pendingNs) {
                        sb.append(many ? "\n" : " "); if (many) indent(sb, depth + 1);
                        sb.append("xmlns").append(ns[0] == null || ns[0].isEmpty() ? "" : ":" + ns[0]).append("=\"").append(esc(ns[1])).append('"');
                    }
                    pendingNs.clear();
                    for (int i = 0; i < attrCount; i++) {
                        int a = e + attrStart + i * (attrSize == 0 ? 20 : attrSize);
                        if (a + 20 > b.length) break;
                        String ns = str(strings, u32(b, a)); int nameIdx = u32(b, a + 4);
                        String an = str(strings, nameIdx);
                        if ((an == null || an.isEmpty()) && nameIdx >= 0 && nameIdx < resIds.length) an = androidName("attr", resIds[nameIdx], false);
                        if (an == null || an.isEmpty()) an = nameIdx >= 0 && nameIdx < resIds.length ? String.format(Locale.ROOT, "attr_0x%08x", resIds[nameIdx]) : "attr" + i;
                        String pre = ns == null ? null : prefixOf.get(ns);
                        if (ns != null && pre == null) pre = ns.contains("android") ? "android" : "ns";
                        String raw = str(strings, u32(b, a + 8));
                        int dt = b[a + 15] & 0xff, data = u32(b, a + 16);
                        sb.append(many ? "\n" : " "); if (many) indent(sb, depth + 1);
                        sb.append(pre == null || pre.isEmpty() ? "" : pre + ":").append(an).append("=\"").append(esc(value(strings, dt, data, raw))).append('"');
                    }
                    openTag = true; depth++; any = true;
                    break;
                }
                case 0x0103: {
                    int e = p + hsize; String name = str(strings, u32(b, e + 4));
                    depth = Math.max(0, depth - 1);
                    if (openTag) { sb.append(" />\n"); openTag = false; }
                    else { indent(sb, depth); sb.append("</").append(name == null ? "element" : name).append(">\n"); }
                    break;
                }
                case 0x0104: {
                    int e = p + hsize; String t = str(strings, u32(b, e));
                    if (openTag) { sb.append(">\n"); openTag = false; }
                    if (t != null && !t.trim().isEmpty()) { indent(sb, depth); sb.append(esc(t.trim())).append('\n'); }
                    break;
                }
                default: break;
            }
            p += size;
        }
        if (openTag) sb.append(" />\n");
        return any ? sb.toString() : null;
    }

    private static void indent(StringBuilder sb, int d) { for (int i = 0; i < d; i++) sb.append("    "); }

    private static String str(String[] s, int i) { return i >= 0 && i < s.length ? s[i] : null; }

    private static String[] stringPool(byte[] b, int p) {
        int hsize = u16(b, p + 2), count = u32(b, p + 8), flags = u32(b, p + 16), start = u32(b, p + 20);
        boolean utf8 = (flags & 0x100) != 0;
        if (count < 0 || count > 2_000_000) return new String[0];
        String[] out = new String[count];
        for (int i = 0; i < count; i++) {
            try {
                int o = p + start + u32(b, p + hsize + i * 4);
                if (utf8) {
                    int len16 = b[o] & 0xff; o++; if ((len16 & 0x80) != 0) o++;
                    int len = b[o] & 0xff; o++; if ((len & 0x80) != 0) { len = ((len & 0x7f) << 8) | (b[o] & 0xff); o++; }
                    out[i] = new String(b, o, Math.min(len, b.length - o), StandardCharsets.UTF_8);
                } else {
                    int len = u16(b, o); o += 2; if ((len & 0x8000) != 0) { len = ((len & 0x7fff) << 16) | u16(b, o); o += 2; }
                    out[i] = new String(b, o, Math.min(len * 2, b.length - o), StandardCharsets.UTF_16LE);
                }
            } catch (Throwable t) { out[i] = ""; }
        }
        return out;
    }

    private static final float[] RADIX = {0.00390625f, 3.051758E-5f, 1.192093E-7f, 4.656613E-10f};
    private static final String[] DIM = {"px", "dp", "sp", "pt", "in", "mm"};

    private static String num(float v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e9) return String.valueOf((long) v);
        String s = String.format(Locale.ROOT, "%.4f", v);
        while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    private static String value(String[] strings, int dt, int data, String raw) {
        switch (dt) {
            case 0x03: { String s = str(strings, data); return s != null ? s : raw == null ? "" : raw; }
            case 0x01: { if (data == 0) return "@null"; String n = androidName(null, data, true); return n != null ? n : String.format(Locale.ROOT, "@0x%08x", data); }
            case 0x02: { String n = androidName(null, data, true); return n != null ? "?" + n.substring(1) : String.format(Locale.ROOT, "?0x%08x", data); }
            case 0x04: return num(Float.intBitsToFloat(data));
            case 0x05: { float v = (data & 0xffffff00) * RADIX[(data >> 4) & 3]; int u = data & 0xf; return num(v) + (u < DIM.length ? DIM[u] : ""); }
            case 0x06: { float v = (data & 0xffffff00) * RADIX[(data >> 4) & 3] * 100; return num(v) + ((data & 0xf) == 1 ? "%p" : "%"); }
            case 0x10: return String.valueOf(data);
            case 0x11: return String.format(Locale.ROOT, "0x%08x", data);
            case 0x12: return data != 0 ? "true" : "false";
            case 0x1c: case 0x1e: return String.format(Locale.ROOT, "#%08x", data);
            case 0x1d: case 0x1f: return String.format(Locale.ROOT, "#%06x", data & 0xffffff);
            case 0x00: return raw != null ? raw : "";
            default: return raw != null ? raw : String.format(Locale.ROOT, "0x%08x", data);
        }
    }

    private static Map<Integer, String> fw;

    /** The framework's name of an id (0x01......): "label" for an attribute, or "@android:string/ok" for a reference. Null where android.R is not there. */
    private static synchronized String androidName(String only, int id, boolean ref) {
        if ((id >>> 24) != 0x01) return null;
        if (fw == null) {
            fw = new HashMap<>();
            for (String t : new String[]{"attr", "string", "style", "drawable", "color", "dimen", "id", "layout", "anim", "animator", "integer", "bool", "array", "xml", "mipmap", "raw", "interpolator", "transition", "fraction", "plurals", "menu", "font"}) {
                try {
                    for (java.lang.reflect.Field f : Class.forName("android.R$" + t).getFields()) {
                        if (f.getType() == int.class) { int v = f.getInt(null); if (!fw.containsKey(v)) fw.put(v, t + "/" + f.getName()); }
                    }
                } catch (Throwable ignored) {}
            }
        }
        String n = fw.get(id);
        if (n == null) return null;
        if (!ref) return n.startsWith("attr/") ? n.substring(5) : null;
        return "@android:" + n;
    }

    private static String esc(String s) {
        StringBuilder o = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) { case '&': o.append("&amp;"); break; case '<': o.append("&lt;"); break; case '>': o.append("&gt;"); break; case '"': o.append("&quot;"); break; case '\n': o.append("&#10;"); break; default: o.append(c); }
        }
        return o.toString();
    }

    // ---- Apple binary property list ------------------------------------------------------------------------------------------------------------------

    public static boolean isBplist(byte[] b) { return b.length >= 8 && b[0] == 'b' && b[1] == 'p' && b[2] == 'l' && b[3] == 'i' && b[4] == 's' && b[5] == 't' && b[6] == '0'; }

    private static long be(byte[] b, int o, int n) { long v = 0; for (int i = 0; i < n; i++) v = (v << 8) | (b[o + i] & 0xff); return v; }

    /** A binary plist as the XML plist text Apple's tools write, or null when it is not valid. */
    public static String bplist(byte[] b) {
        if (!isBplist(b) || b.length < 40) return null;
        int t = b.length - 32;
        int offSize = b[t + 6] & 0xff, refSize = b[t + 7] & 0xff;
        long count = be(b, t + 8, 8), top = be(b, t + 16, 8), table = be(b, t + 24, 8);
        if (offSize < 1 || offSize > 8 || refSize < 1 || refSize > 8 || count <= 0 || count > 10_000_000 || table + count * offSize > t) return null;
        int[] offs = new int[(int) count];
        for (int i = 0; i < count; i++) offs[i] = (int) be(b, (int) (table + (long) i * offSize), offSize);
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<!DOCTYPE plist PUBLIC \"-//Apple//DTD PLIST 1.0//EN\" \"http://www.apple.com/DTDs/PropertyList-1.0.dtd\">\n<plist version=\"1.0\">\n");
        plObj(b, offs, refSize, (int) top, 0, sb);
        sb.append("</plist>\n");
        return sb.toString();
    }

    private static String b64(byte[] d) {
        final String A = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder o = new StringBuilder((d.length + 2) / 3 * 4);
        for (int i = 0; i < d.length; i += 3) {
            int n = (d[i] & 0xff) << 16 | (i + 1 < d.length ? (d[i + 1] & 0xff) << 8 : 0) | (i + 2 < d.length ? d[i + 2] & 0xff : 0);
            o.append(A.charAt(n >> 18 & 63)).append(A.charAt(n >> 12 & 63)).append(i + 1 < d.length ? A.charAt(n >> 6 & 63) : '=').append(i + 2 < d.length ? A.charAt(n & 63) : '=');
        }
        return o.toString();
    }

    private static int[] plCount(byte[] b, int o) {
        int info = b[o] & 0x0f; int at = o + 1;
        if (info == 0x0f) { int m = b[at] & 0xff; int n = 1 << (m & 0x0f); info = (int) be(b, at + 1, n); at += 1 + n; }
        return new int[]{info, at};
    }

    private static void plObj(byte[] b, int[] offs, int refSize, int idx, int depth, StringBuilder sb) {
        if (idx < 0 || idx >= offs.length || depth > 64) { indent(sb, depth); sb.append("<string/>\n"); return; }
        int o = offs[idx];
        int m = b[o] & 0xff, hi = m >> 4, info = m & 0x0f;
        indent(sb, depth);
        switch (hi) {
            case 0x0: sb.append(m == 0x09 ? "<true/>\n" : m == 0x08 ? "<false/>\n" : "<string/>\n"); break;
            case 0x1: { int n = 1 << info; long v = n >= 8 ? be(b, o + 1 + n - 8, 8) : be(b, o + 1, n); sb.append("<integer>").append(v).append("</integer>\n"); break; }
            case 0x2: { int n = 1 << info; double v = n == 4 ? Float.intBitsToFloat((int) be(b, o + 1, 4)) : Double.longBitsToDouble(be(b, o + 1, 8)); sb.append("<real>").append(v).append("</real>\n"); break; }
            case 0x3: {
                double s = Double.longBitsToDouble(be(b, o + 1, 8));
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT); f.setTimeZone(TimeZone.getTimeZone("UTC"));
                sb.append("<date>").append(f.format(new Date((long) ((s + 978307200.0) * 1000)))).append("</date>\n"); break;
            }
            case 0x4: { int[] c = plCount(b, o); byte[] d = new byte[c[0]]; System.arraycopy(b, c[1], d, 0, c[0]); sb.append("<data>").append(b64(d)).append("</data>\n"); break; }
            case 0x5: { int[] c = plCount(b, o); sb.append("<string>").append(esc(new String(b, c[1], c[0], StandardCharsets.US_ASCII))).append("</string>\n"); break; }
            case 0x6: { int[] c = plCount(b, o); sb.append("<string>").append(esc(new String(b, c[1], c[0] * 2, StandardCharsets.UTF_16BE))).append("</string>\n"); break; }
            case 0x7: { int[] c = plCount(b, o); sb.append("<string>").append(esc(new String(b, c[1], c[0], StandardCharsets.UTF_8))).append("</string>\n"); break; }
            case 0x8: sb.append("<dict><key>CF$UID</key><integer>").append(be(b, o + 1, info + 1)).append("</integer></dict>\n"); break;
            case 0xA: case 0xB: case 0xC: {
                int[] c = plCount(b, o);
                sb.append("<array>\n");
                for (int i = 0; i < c[0]; i++) plObj(b, offs, refSize, (int) be(b, c[1] + i * refSize, refSize), depth + 1, sb);
                indent(sb, depth); sb.append("</array>\n"); break;
            }
            case 0xD: {
                int[] c = plCount(b, o);
                sb.append("<dict>\n");
                for (int i = 0; i < c[0]; i++) {
                    int k = (int) be(b, c[1] + i * refSize, refSize), v = (int) be(b, c[1] + (c[0] + i) * refSize, refSize);
                    StringBuilder ks = new StringBuilder(); plObj(b, offs, refSize, k, 0, ks);
                    String key = ks.toString().trim().replaceAll("^<string>|</string>$", "").replace("<string/>", "");
                    indent(sb, depth + 1); sb.append("<key>").append(key).append("</key>\n");
                    plObj(b, offs, refSize, v, depth + 1, sb);
                }
                indent(sb, depth); sb.append("</dict>\n"); break;
            }
            default: sb.append("<string/>\n");
        }
    }
}
