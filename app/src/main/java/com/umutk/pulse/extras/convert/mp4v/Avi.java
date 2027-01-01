package com.umutk.pulse.extras.convert.mp4v;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/** An AVI read from front to back by its chunks; the index at its end is not needed, so a film that was cut off in the middle can be read too. */
public final class Avi implements Closeable {
    private final RandomAccessFile f;
    private final long size;
    /** Number of the first stream of each kind, -1: none. */
    public int video = -1, sound = -1;
    public String fourcc = "";
    public int width, height;
    /** One picture lasts [scale] / [rate] seconds. */
    public long scale = 1, rate = 25, pictures;
    /** The sound's WAVEFORMATEX: its tag, channels, samples in a second, bits of a sample and what follows. */
    public int tag, channels, hertz, bits;
    public byte[] extra = new byte[0];

    private final byte[] buf = new byte[1 << 16];
    private long bufAt = -1;
    private int bufLen;
    private int streams;
    private long movi = -1;

    public Avi(File file) throws IOException {
        f = new RandomAccessFile(file, "r");
        size = f.length();
        boolean ok = false;
        try {
            if (!id(0).equals("RIFF") || !id(8).startsWith("AVI")) throw new IOException("not an AVI");
            head(12, size);
            if (movi < 0) throw new IOException("empty AVI");
            ok = true;
        } finally { if (!ok) f.close(); }
    }

    @Override public void close() throws IOException { f.close(); }

    private int b(long at) throws IOException {
        if (bufAt < 0 || at < bufAt || at >= bufAt + bufLen) {
            if (at >= size) return 0;
            f.seek(at);
            bufLen = Math.max(0, f.read(buf));
            bufAt = at;
            if (bufLen == 0) return 0;
        }
        return buf[(int) (at - bufAt)] & 0xFF;
    }

    private int u16(long at) throws IOException { return b(at) | b(at + 1) << 8; }
    private long u32(long at) throws IOException { return u16(at) | (long) u16(at + 2) << 16; }
    private String id(long at) throws IOException { return new String(new byte[] { (byte) b(at), (byte) b(at + 1), (byte) b(at + 2), (byte) b(at + 3) }, StandardCharsets.ISO_8859_1); }

    private void head(long p, long end) throws IOException {
        int kind = 0;
        while (p + 8 <= end && movi < 0) {
            String id = id(p);
            long n = u32(p + 4), d = p + 8;
            if (id.equals("LIST")) {
                String t = id(d);
                if (t.equals("movi")) { movi = d + 4; return; }
                if (t.equals("hdrl") || t.equals("strl")) head(d + 4, Math.min(end, d + n));
            } else if (id.equals("strh")) {
                String t = id(d);
                kind = t.equals("vids") && video < 0 ? 1 : t.equals("auds") && sound < 0 ? 2 : 0;
                if (kind == 1) {
                    video = streams; fourcc = id(d + 4);
                    if (u32(d + 20) > 0 && u32(d + 24) > 0) { scale = u32(d + 20); rate = u32(d + 24); }
                    pictures = u32(d + 32);
                } else if (kind == 2) sound = streams;
                streams++;
            } else if (id.equals("strf")) {
                if (kind == 1) {
                    width = (int) u32(d + 4); height = Math.abs((int) u32(d + 8));
                    String c = id(d + 16);
                    if (c.trim().length() == 4) fourcc = c;
                } else if (kind == 2) {
                    tag = u16(d); channels = u16(d + 2); hertz = (int) u32(d + 4); bits = u16(d + 14);
                    int x = n >= 18 ? (int) Math.min(u16(d + 16), n - 18) : 0;
                    // WAVE_FORMAT_EXTENSIBLE keeps the real tag in its last part
                    if (tag == 0xFFFE && x >= 22) tag = u16(d + 24);
                    extra = new byte[x];
                    for (int i = 0; i < x; i++) extra[i] = (byte) b(d + 18 + i);
                }
            }
            p = d + n + (n & 1);
        }
    }

    public interface Sink { /** [data] holds [n] bytes and is used again; [done] is 0..1 of the file. */ void chunk(byte[] data, int n, float done) throws IOException; }

    /** Every chunk of stream [no], in the order of the file. */
    public void read(int no, Sink out) throws IOException {
        long p = movi;
        byte[] d = new byte[1 << 16];
        int lost = 0;
        while (p + 8 <= size) {
            int c0 = b(p), c1 = b(p + 1), c2 = b(p + 2), c3 = b(p + 3);
            long n = u32(p + 4);
            boolean data = c0 >= '0' && c0 <= '9' && (c1 >= '0' && c1 <= '9' || c1 >= 'A' && c1 <= 'F') && (c2 == 'd' && (c3 == 'c' || c3 == 'b') || c2 == 'w' && c3 == 'b' || c2 == 'p' && c3 == 'c' || c2 == 't' && c3 == 'x');
            if (data && n < 1 << 27) {
                lost = 0;
                if (Character.digit(c0, 16) * 10 + Character.digit(c1, 10) == no && c2 != 'p') {
                    int k = (int) Math.min(n, size - p - 8);
                    if (d.length < k) d = new byte[k + k / 2];
                    f.seek(p + 8); f.readFully(d, 0, k); bufAt = -1;
                    out.chunk(d, k, (float) ((double) p / size));
                }
                p += 8 + n + (n & 1);
            } else {
                String id = id(p);
                // the second part of a large film is a RIFF of its own ("AVIX"); a list only wraps what is in it
                if (id.equals("RIFF") || id.equals("LIST") && (id(p + 8).equals("movi") || id(p + 8).equals("rec "))) { p += 12; lost = 0; }
                else if (lost == 0 && (id.equals("idx1") || id.equals("JUNK") || id.equals("LIST") || id.startsWith("ix") || id.matches("[A-Za-z0-9 ]{4}")) && p + 8 + n <= size) p += 8 + n + (n & 1);
                // damage: on by a step until a chunk shows itself again
                else { lost++; p += p % 2 == 0 ? 2 : 1; }
            }
        }
    }

    /** What decodes the pictures: "mp4v", "mjpg" or "" (something else). */
    public String family() {
        switch (fourcc.toUpperCase(java.util.Locale.ROOT)) {
            case "XVID": case "DIVX": case "DX50": case "FMP4": case "MP4V": case "XVIX": case "3IV2": case "3IVX": case "RMP4": case "SEDG": case "WV1F": case "FVFW": case "M4S2": case "MP4S": case "DM4V": case "BLZ0": case "UMP4": case "HDX4": case "SMP4": return "mp4v";
            case "MJPG": case "AVRN": case "LJPG": case "JPGL": case "JPEG": return "mjpg";
            default: return "";
        }
    }

    /** The length of the MPEG sound frame (layer 1 to 3) or AC-3 frame that starts at [i], 0 when none does. */
    public static int frame(byte[] d, int i, int end) {
        if (i + 6 > end) return 0;
        int a = d[i] & 0xFF, b = d[i + 1] & 0xFF, c = d[i + 2] & 0xFF;
        if (a == 0x0B && b == 0x77) {
            int q = d[i + 4] & 0xFF, fs = q >> 6, k = (q & 63) >> 1;
            if (fs == 3 || k > 18) return 0;
            int kbit = new int[] { 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384, 448, 512, 576, 640 }[k];
            return fs == 0 ? kbit * 4 : fs == 1 ? (kbit * 320 / 147 + (q & 1)) * 2 : kbit * 6;
        }
        if (a != 0xFF || (b & 0xE0) != 0xE0) return 0;
        int v = b >> 3 & 3, l = 4 - (b >> 1 & 3), r = c >> 4, s = c >> 2 & 3, pad = c >> 1 & 1;
        if (v == 1 || l == 4 || r == 0 || r == 15 || s == 3) return 0;
        int[] t = v == 3 ? l == 1 ? new int[] { 32, 64, 96, 128, 160, 192, 224, 256, 288, 320, 352, 384, 416, 448 } : l == 2 ? new int[] { 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384 } : new int[] { 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320 }
            : l == 1 ? new int[] { 32, 48, 56, 64, 80, 96, 112, 128, 144, 160, 176, 192, 224, 256 } : new int[] { 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160 };
        int hz = new int[] { 44100, 48000, 32000 }[s] >> (v == 3 ? 0 : v == 2 ? 1 : 2), br = t[r - 1] * 1000;
        return l == 1 ? (12 * br / hz + pad) * 4 : (l == 3 && v != 3 ? 72 : 144) * br / hz + pad;
    }
}
