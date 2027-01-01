package com.umutk.pulse.extras.convert.mp4v;

import static com.umutk.pulse.extras.convert.mp4v.Tables.ALT_CHROMA_ROUNDING;
import static com.umutk.pulse.extras.convert.mp4v.Tables.MODE_INTER;
import static com.umutk.pulse.extras.convert.mp4v.Tables.MODE_INTER4V;
import static com.umutk.pulse.extras.convert.mp4v.Tables.MODE_INTER_Q;
import static com.umutk.pulse.extras.convert.mp4v.Tables.ROUNDTAB_76;
import static com.umutk.pulse.extras.convert.mp4v.Tables.ROUNDTAB_79;
import static com.umutk.pulse.extras.convert.mp4v.Dct.idctAdd;
import static com.umutk.pulse.extras.convert.mp4v.Dct.idctPut;
import static com.umutk.pulse.extras.convert.mp4v.Interp.interpolate16x16Planar;
import static com.umutk.pulse.extras.convert.mp4v.Interp.interpolate16x16QP;
import static com.umutk.pulse.extras.convert.mp4v.Interp.interpolate8x8Planar;
import static com.umutk.pulse.extras.convert.mp4v.Interp.interpolate8x8QP;



/** From JCodec (www.jcodec.org), FreeBSD License, copyright The JCodec Project; changed for Pulse. See assets/licenses/jcodec-LICENSE.txt. */
class Render {
    private static void checkMV(Macroblock.Vector mv, int xHigh, int xLow, int yHigh, int yLow) {
        if (mv.x > xHigh) {
            mv.x = xHigh;
        } else if (mv.x < xLow) {
            mv.x = xLow;
        }

        if (mv.y > yHigh) {
            mv.y = yHigh;
        } else if (mv.y < yLow) {
            mv.y = yLow;
        }
    }

    static void validateVector(Macroblock.Vector[] mvs, Ctx ctx, int xPos, int yPos) {
        int shift = 5 + (ctx.quarterPel ? 1 : 0);
        int xHigh = (ctx.mbWidth - xPos) << shift;
        int xLow = (-xPos - 1) << shift;
        int yHigh = (ctx.mbHeight - yPos) << shift;
        int yLow = (-yPos - 1) << shift;

        checkMV(mvs[0], xHigh, xLow, yHigh, yLow);
        checkMV(mvs[1], xHigh, xLow, yHigh, yLow);
        checkMV(mvs[2], xHigh, xLow, yHigh, yLow);
        checkMV(mvs[3], xHigh, xLow, yHigh, yLow);
    }

    public static void renderIntra(Macroblock mb, Ctx ctx) {
        idctPut(mb.pred, mb.block, ctx.interlacing && mb.fieldDCT);
    }

    public static void renderInter(Ctx ctx, Pic[] refs, Macroblock mb, int fcode, int ref,
            boolean bvop) {
        if (mb.coded) {
            if (mb.mcsel) {
                throw new Mp4v.Unknown("GMC");
            } else if (mb.mode == MODE_INTER || mb.mode == MODE_INTER_Q || mb.mode == MODE_INTER4V) {
                if (!mb.fieldPred) {
                    renderMBInter(ctx, refs, mb, ref, bvop);
                } else {
                    throw new Mp4v.Unknown("interlaced");
                }
            } else {
                renderIntra(mb, ctx);
            }
        } else {
            renderMBInter(ctx, refs, mb, ref, bvop);
        }
    }

    static void renderMBInter(Ctx ctx, Pic[] refs, Macroblock mb, int ref, boolean bvop) {
        int uv_dx, uv_dy;
        Macroblock.Vector[] mv = new Macroblock.Vector[4];

        for (int i = 0; i < 4; i++) {
            mv[i] = new Macroblock.Vector(mb.mvs[i].x, mb.mvs[i].y);
        }

        validateVector(mv, ctx, mb.x, mb.y);

        int mbX = mb.x << 4;
        int mbY = mb.y << 4;
        int codedW = ctx.mbWidth << 4;
        int codedH = ctx.mbHeight << 4;
        int codedWcr = ctx.mbWidth << 3;
        int codedHcr = ctx.mbHeight << 3;

        if (mb.mode != MODE_INTER4V || bvop) {
            Pic backward = refs[ref];

            uv_dx = calcChromaMv(ctx, mv[0].x);
            uv_dy = calcChromaMv(ctx, mv[0].y);

            if (ctx.quarterPel) {
                interpolate16x16QP(mb.pred[0], backward.getPlaneData(0), mbX, mbY, codedW, codedH, mv[0].x, mv[0].y,
                        backward.getWidth(), ctx.rounding);
            } else {
                interpolate16x16Planar(mb.pred[0], backward.getPlaneData(0), mbX, mbY, codedW, codedH, mv[0].x, mv[0].y,
                        backward.getWidth(), ctx.rounding);
            }
        } else {
            uv_dx = calcChromaMvAvg(ctx, mv, true);
            uv_dy = calcChromaMvAvg(ctx, mv, false);

            Pic backward = refs[0];

            byte[] lumaPlane = backward.getPlaneData(0);
            int lumaStride = backward.getWidth();
            if (ctx.quarterPel) {
                interpolate8x8QP(mb.pred[0], 0, lumaPlane, mbX, mbY, codedW, codedH, mv[0].x, mv[0].y, lumaStride,
                        ctx.rounding);
                interpolate8x8QP(mb.pred[0], 8, lumaPlane, mbX + 8, mbY, codedW, codedH, mv[1].x, mv[1].y, lumaStride,
                        ctx.rounding);
                interpolate8x8QP(mb.pred[0], 128, lumaPlane, mbX, mbY + 8, codedW, codedH, mv[2].x, mv[2].y, lumaStride,
                        ctx.rounding);
                interpolate8x8QP(mb.pred[0], 136, lumaPlane, mbX + 8, mbY + 8, codedW, codedH, mv[3].x, mv[3].y,
                        lumaStride, ctx.rounding);
            } else {
                interpolate8x8Planar(mb.pred[0], 0, 16, lumaPlane, mbX, mbY, codedW, codedH, mv[0].x, mv[0].y,
                        lumaStride, ctx.rounding);
                interpolate8x8Planar(mb.pred[0], 8, 16, lumaPlane, mbX + 8, mbY, codedW, codedH, mv[1].x, mv[1].y,
                        lumaStride, ctx.rounding);
                interpolate8x8Planar(mb.pred[0], 128, 16, lumaPlane, mbX, mbY + 8, codedW, codedH, mv[2].x, mv[2].y,
                        lumaStride, ctx.rounding);
                interpolate8x8Planar(mb.pred[0], 136, 16, lumaPlane, mbX + 8, mbY + 8, codedW, codedH, mv[3].x, mv[3].y,
                        lumaStride, ctx.rounding);
            }
        }

        /* chroma */
        interpolate8x8Planar(mb.pred[1], 0, 8, refs[ref].getPlaneData(1), 8 * mb.x, 8 * mb.y, codedWcr, codedHcr, uv_dx,
                uv_dy, refs[ref].getPlaneWidth(1), ctx.rounding);
        interpolate8x8Planar(mb.pred[2], 0, 8, refs[ref].getPlaneData(2), 8 * mb.x, 8 * mb.y, codedWcr, codedHcr, uv_dx,
                uv_dy, refs[ref].getPlaneWidth(2), ctx.rounding);

        if (mb.cbp != 0) {
            for (int i = 0; i < 6; i++) {
                short[] block = mb.block[i];
                if ((mb.cbp & (1 << (5 - i))) != 0) {
                    idctAdd(mb.pred, block, i, ctx.interlacing && mb.fieldDCT);
                }
            }
        }
    }

    static int calcChromaMv(Ctx ctx, int ret) {
        if (ctx.quarterPel) {
            if (ctx.bsVersion <= ALT_CHROMA_ROUNDING) {
                ret = (ret >> 1) | (ret & 1);
            } else {
                ret /= 2;
            }
        }

        return (ret >> 1) + ROUNDTAB_79[ret & 0x3];
    }

    static int calcChromaMvAvg(Ctx ctx, Macroblock.Vector[] mv, boolean x) {
        int ret;
        if (ctx.quarterPel) {
            if (ctx.bsVersion <= ALT_CHROMA_ROUNDING) {
                ret = 0;

                for (int z = 0; z < 4; z++) {
                    if (x)
                        ret += ((mv[z].x >> 1) | (mv[z].x & 1));
                    else
                        ret += ((mv[z].y >> 1) | (mv[z].y & 1));
                }
            } else {
                if (x)
                    ret = (mv[0].x / 2) + (mv[1].x / 2) + (mv[2].x / 2) + (mv[3].x / 2);
                else
                    ret = (mv[0].y / 2) + (mv[1].y / 2) + (mv[2].y / 2) + (mv[3].y / 2);
            }
        } else {
            if (x)
                ret = mv[0].x + mv[1].x + mv[2].x + mv[3].x;
            else
                ret = mv[0].y + mv[1].y + mv[2].y + mv[3].y;
        }

        ret = (ret >> 3) + ROUNDTAB_76[ret & 0xf];
        return ret;
    }

    public final static int sanitize(int value, boolean quarterPel, int fcode) {
        int length = 1 << (fcode + 4);

        if (value < -length)
            return -length;
        else if (value >= length)
            return length - 1;
        else
            return value;
    }
}
