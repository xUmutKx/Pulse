package com.umutk.pulse.extras.convert.mp4v;

/** One decoded picture: luma and the two chroma planes. The samples are signed, 128 less than in a video file. */
public final class Pic {
    public final byte[][] data;
    /** The size on paper, whole macroblocks; the picture itself is [cropW] x [cropH] of it. */
    public final int w, h;
    public int cropW, cropH;

    public Pic(int w, int h) {
        this.w = w; this.h = h;
        data = new byte[][] { new byte[w * h], new byte[w * h / 4], new byte[w * h / 4] };
    }

    byte[] getPlaneData(int i) { return data[i]; }
    int getPlaneWidth(int i) { return i == 0 ? w : w >> 1; }
    int getWidth() { return w; }
}
