package com.umutk.pulse.extras.convert.mp4v;

import java.nio.ByteBuffer;

/** Bits from the highest down. Past the end it reads zeros for a while and then gives up, so a damaged file ends in an exception, never in a loop. */
final class BitReader {
    private final ByteBuffer bb;
    private final byte[] d;
    private final int end;
    private int p;

    static BitReader createBitReader(ByteBuffer bb) { return new BitReader(bb); }

    private BitReader(ByteBuffer bb) {
        this.bb = bb;
        d = bb.array();
        end = bb.arrayOffset() + bb.limit();
        p = bb.arrayOffset() + bb.position() << 3;
    }

    private int at(int i) { return i < end ? d[i] & 0xFF : 0; }

    /** The next [n] bits (0..32), which stay where they are. */
    int checkNBit(int n) {
        if (n == 0) return 0;
        int o = p >> 3, s = p & 7;
        if (n + s <= 32) {
            int v = o + 4 <= end ? (d[o] & 0xFF) << 24 | (d[o + 1] & 0xFF) << 16 | (d[o + 2] & 0xFF) << 8 | d[o + 3] & 0xFF : at(o) << 24 | at(o + 1) << 16 | at(o + 2) << 8 | at(o + 3);
            return v << s >>> 32 - n;
        }
        long v = (long) at(o) << 32 | (long) at(o + 1) << 24 | at(o + 2) << 16 | at(o + 3) << 8 | at(o + 4);
        return (int) (v >>> 40 - s - n & (1L << n) - 1);
    }

    /** After [skip] bits there are [n] - 1 zeros and a one. */
    boolean markerAt(int skip, int n) { p += skip; int v = checkNBit(n); p -= skip; return v == 1; }

    int readNBit(int n) { int v = checkNBit(n); skip(n); return v; }

    void skip(int n) { p += n; if (p >> 3 > end + 64) throw new IllegalStateException("end of picture"); }

    int read1Bit() {
        int o = p >> 3, v = o < end ? d[o] >> 7 - (p & 7) & 1 : 0;
        skip(1);
        return v;
    }

    boolean readBool() { return read1Bit() == 1; }

    /** How many bits are missing to a whole byte (0..7). */
    int bitsToAlign() { return -p & 7; }

    void align() { p = p + 7 & ~7; }

    /** Hands the buffer back behind the last byte that was touched. */
    void terminate() { bb.position(Math.min(bb.limit(), (p + 7 >> 3) - bb.arrayOffset())); }

    static int clip(int v, int from, int to) { return v < from ? from : v > to ? to : v; }

    static int abs(int v) { return v < 0 ? -v : v; }

    /** The place of the highest bit that is set (0 for 0). */
    static int log2(int v) { return v == 0 ? 0 : 31 - Integer.numberOfLeadingZeros(v); }
}
