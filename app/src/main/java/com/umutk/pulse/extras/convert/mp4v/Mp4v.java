package com.umutk.pulse.extras.convert.mp4v;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;

/**
 * MPEG-4 part 2 video (DivX, Xvid, FMP4) decoded in plain code, for phones whose own decoder is missing or knows only the simple profile.
 * It takes the chunks of an AVI as they lie in the file and hands the pictures out in the order they are shown. The macroblock work is JCodec's
 * (FreeBSD License, assets/licenses/jcodec-LICENSE.txt).
 */
public final class Mp4v {
    /** [pic] is only valid during the call; null: the picture before stays for one more turn. */
    public interface Out { void frame(Pic pic); }

    /** A tool of the format this decoder does not have (global motion, motion of single fields): another way is needed, the pictures are not merely damaged. */
    public static final class Unknown extends RuntimeException { Unknown(String what) { super(what); } }

    private final Ctx ctx = new Ctx();
    private final Pic[] refs = new Pic[2];
    private final ArrayDeque<Pic> spare = new ArrayDeque<>();
    private Macroblock[] mbs = new Macroblock[0], prev = new Macroblock[0], free;
    /** The last picture others are made from: shown only when the next one of its kind comes. */
    private Pic held;
    /** Pictures that came early, two in one chunk ("packed bitstream"): as many empty chunks follow and mean nothing. */
    private int early;
    public int broken;

    public int width() { return ctx.width; }
    public int height() { return ctx.height; }

    public void decode(byte[] data, int size, Out out) {
        int got = 0, empty = 0, at = 0;
        while (at < size) {
            int vop = find(data, at, size, 0xB6);
            if (vop < 0) { if (got == 0) ctx.readHeaders(ByteBuffer.wrap(data, at, size - at).slice()); break; }
            int end = find(data, vop + 4, size, -1);
            if (end < 0) end = size;
            try { ctx.readHeaders(ByteBuffer.wrap(data, at, vop + 4 - at).slice()); } catch (RuntimeException e) { broken++; }
            if (ctx.mbWidth > 0) { if (one(ByteBuffer.wrap(data, vop + 4, end - vop - 4).slice(), out)) got++; else empty++; }
            at = end;
        }
        if (got > 1) early += got - 1;
        else if (got == 0) { if (early > 0 && empty > 0) early--; else out.frame(null); }
    }

    /** The end of the film: the picture still held back. */
    public void flush(Out out) { if (held != null) out.frame(held); held = null; }

    /** The next start code 00 00 01 [code] (-1: any), or -1. */
    private static int find(byte[] d, int from, int to, int code) {
        for (int i = from; i + 3 < to; i++) if (d[i] == 0 && d[i + 1] == 0 && d[i + 2] == 1 && (code < 0 || (d[i + 3] & 0xFF) == code)) return i;
        return -1;
    }

    private Pic page() {
        int w = ctx.mbWidth << 4, h = ctx.mbHeight << 4;
        Pic p = spare.poll();
        if (p == null || p.w != w || p.h != h) p = new Pic(w, h);
        p.cropW = ctx.width; p.cropH = ctx.height;
        return p;
    }

    /** One picture; false when the chunk only says that there is none. */
    private boolean one(ByteBuffer bb, Out out) {
        ctx.fcodeForward = ctx.fcodeBackward = ctx.intraDCThreshold = 0;
        BitReader br = BitReader.createBitReader(bb);
        if (!ctx.readVOPHeader(br)) return false;
        boolean b = ctx.codingType == Bits.B_VOP;
        // the film starts in the middle of a group: what leans on a picture that never came is left out
        if (b ? refs[1] == null : ctx.codingType != Bits.I_VOP && refs[0] == null) { broken++; return true; }
        if (refs[0] != null && (refs[0].w != ctx.mbWidth << 4 || refs[0].h != ctx.mbHeight << 4)) { if (ctx.codingType != Bits.I_VOP) { broken++; return true; } flush(out); refs[0] = refs[1] = null; }
        int n = ctx.mbWidth * ctx.mbHeight;
        // two sets take turns: the one of the last picture others are made from has to stay
        mbs = free; free = null;
        if (mbs == null || mbs.length != n) { mbs = new Macroblock[n]; for (int i = 0; i < n; i++) mbs[i] = new Macroblock(); } else for (Macroblock m : mbs) m.clear();
        Pic p = page();
        at = 0;
        try {
            if (b) bFrame(br, p); else if (ctx.codingType == Bits.I_VOP) iFrame(br, p); else if (ctx.codingType == Bits.P_VOP) pFrame(br, p); else if (ctx.spriteEnable != 0) throw new Unknown("GMC"); else throw new IllegalStateException("kind of picture");
        } catch (Unknown e) {
            throw e;
        } catch (RuntimeException e) {
            // a damaged picture: from the damage on it keeps what was there before
            broken++;
            patch(p, refs[0]);
        }
        if (b) { out.frame(p); spare.add(p); free = mbs; return true; }
        if (held != null) out.frame(held);
        held = p;
        if (refs[1] != null) spare.add(refs[1]);
        refs[1] = refs[0]; refs[0] = p;
        free = prev; prev = mbs;
        return true;
    }

    /** How many macroblocks of the picture are done. */
    private int at;

    private void patch(Pic p, Pic from) {
        if (from == null) return;
        int row = at / ctx.mbWidth * 16 * p.w;
        for (int i = 0; i < 3; i++) { int o = i == 0 ? row : row / 4; System.arraycopy(from.data[i], o, p.data[i], o, p.data[i].length - o); }
        for (int i = at; i < mbs.length; i++) { Macroblock m = mbs[i]; m.mode = Tables.MODE_NOT_CODED; m.x = i % ctx.mbWidth; m.y = i / ctx.mbWidth; for (Macroblock.Vector v : m.mvs) v.x = v.y = 0; }
    }

    private void iFrame(BitReader br, Pic p) {
        int w = ctx.mbWidth, n = w * ctx.mbHeight, bound = 0;
        for (int i = 0; i < n; i++) {
            while (br.checkNBit(9) == 1) br.skip(9);
            if (Bits.checkResyncMarker(br, 0)) { int s = Bits.readVideoPacketHeader(br, ctx, 0, false, false, false); if (s > i && s < n) i = s; bound = i; }
            int x = i % w, y = i / w;
            Macroblock mb = mbs[i];
            mb.reset(x, y, bound);
            Bits.readIntraMode(br, ctx, mb);
            Bits.readCoeffIntra(br, ctx, mb, i - w >= bound ? mbs[i - w] : null, x > 0 && i - 1 >= bound ? mbs[i - 1] : null, x > 0 && i - 1 - w >= bound ? mbs[i - 1 - w] : null);
            Render.renderIntra(mb, ctx);
            put(p, mb, x, y);
            at = i + 1;
        }
    }

    private void pFrame(BitReader br, Pic p) {
        int w = ctx.mbWidth, n = w * ctx.mbHeight, bound = 0, f = ctx.fcodeForward;
        for (int i = 0; i < n; i++) {
            while (br.checkNBit(10) == 1) br.skip(10);
            if (Bits.checkResyncMarker(br, f - 1)) { int s = Bits.readVideoPacketHeader(br, ctx, f - 1, true, false, true); if (s > i && s < n) i = s; bound = i; }
            int x = i % w, y = i / w;
            Macroblock mb = mbs[i];
            mb.reset(x, y, bound);
            Bits.readInterModeCoeffs(br, ctx, f, mb, i - w >= bound ? mbs[i - w] : null, x > 0 && i - 1 >= bound ? mbs[i - 1] : null,
                x > 0 && i - 1 - w >= bound ? mbs[i - 1 - w] : null, x < w - 1 && i + 1 - w >= bound ? mbs[i + 1 - w] : null);
            Render.renderInter(ctx, refs, mb, f, 0, false);
            put(p, mb, x, y);
            at = i + 1;
        }
    }

    private void bFrame(BitReader br, Pic p) {
        int w = ctx.mbWidth, n = w * ctx.mbHeight, f = ctx.fcodeForward, k = ctx.fcodeBackward, most = Math.max(2, Math.max(f, k));
        Macroblock.Vector fv = Macroblock.vec(), bv = Macroblock.vec();
        for (int i = 0; i < n; i++) {
            int x = i % w, y = i / w;
            if (x == 0) bv.x = bv.y = fv.x = fv.y = 0;
            Macroblock mb = mbs[i], last = prev[i];
            if (last.mode == Tables.MODE_NOT_CODED) {
                // not coded in the picture after: the same as in the one before. It takes no bits, so this comes before the look for a new packet
                last.x = x; last.y = y; last.cbp = 0;
                Render.renderInter(ctx, refs, last, f, 1, true);
                put(p, last, x, y);
                at = i + 1;
                continue;
            }
            if (Bits.checkResyncMarker(br, most - 1)) {
                int s = Bits.readVideoPacketHeader(br, ctx, most - 1, f != 0, k != 0, ctx.intraDCThreshold != 0);
                if (s > i && s < n) { i = s; x = i % w; y = i / w; mb = mbs[i]; last = prev[i]; }
                bv.x = bv.y = fv.x = fv.y = 0;
            }
            mb.x = x; mb.y = y; mb.quant = ctx.quant;
            Bits.readBi(br, ctx, f, k, mb, last, fv, bv);
            // a step of the quantiser counts for the blocks after it too
            ctx.quant = mb.quant;
            BiRender.renderBi(ctx, refs, f, k, mb);
            put(p, mb, x, y);
            at = i + 1;
        }
    }

    private static void put(Pic p, Macroblock mb, int x, int y) {
        for (int r = 0, o = (y << 4) * p.w + (x << 4); r < 16; r++, o += p.w) System.arraycopy(mb.pred[0], r << 4, p.data[0], o, 16);
        int w = p.w >> 1;
        for (int i = 1; i < 3; i++) for (int r = 0, o = (y << 3) * w + (x << 3); r < 8; r++, o += w) System.arraycopy(mb.pred[i], r << 3, p.data[i], o, 8);
    }
}
