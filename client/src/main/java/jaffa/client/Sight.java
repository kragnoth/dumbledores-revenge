package jaffa.client;

import jaffa.core.Chunk;
import java.util.*;

/**
 * Which parts of the land can be seen at all, so that caves behind solid ground are not drawn. A chunk is cut into slices.
 * <p>A line of sight is straight: from the eye it goes only one way along each axis, and it only passes cells that are not full, solid blocks. So all lines are followed
 * from slice to slice, for each of the eight ways they can lean. A slice lets them through from one side to another only if open cells join the two sides, and only
 * those directions go on that fit through the open part of each side. Everything a line can reach is drawn, also the slice it ends at. Every step errs towards
 * drawing too much, never too little: what is left out is hidden for certain. Has no OpenGL in it.
 */
final class Sight {
    static final int TALL = 8, SLICES = Chunk.HEIGHT / TALL;
    /** Sides of a slice: 0 and 1 towards -x and +x, 2 and 3 down and up, 4 and 5 towards -z and +z. */
    private static final int SIDES = 6;

    /**
     * What a chunk lets through, made together with its mesh, so that it always fits the picture.
     * @param open  a bit for each cell that is not a full solid block, by block index
     * @param joins for each slice six numbers: which sides can be reached from each side
     * @param gaps  for each slice and side the box round its open cells: first along, first up, last along, last up; -1 for a closed side
     * @param top   the highest slice with anything in it, or -1
     * @param sunk  a bit for each slice with something that reaches out of it below
     */
    record Openings(long[] open, byte[] joins, byte[] gaps, int top, int sunk) {
        boolean open(int x, int y, int z) { int i = Chunk.index(x, y, z); return (open[i >> 6] >> i & 1) != 0; }
    }

    // ---- made by the workers ----

    private static final int CELLS = 16 * 16 * TALL;
    private final int[] stack = new int[CELLS]; private final boolean[] been = new boolean[CELLS];
    private static final ThreadLocal<Sight> LOCAL = ThreadLocal.withInitial(Sight::new);

    static Openings openings(long[] open, int top, int sunk) {
        Sight s = LOCAL.get(); byte[] joins = new byte[SLICES * SIDES], gaps = new byte[SLICES * SIDES * 4]; Arrays.fill(gaps, (byte) -1);
        for (int j = 0; j < SLICES; j++) {
            Arrays.fill(s.been, false);
            for (int c = 0; c < CELLS; c++) {
                if (s.been[c] || !isOpen(open, j, c)) continue; int sides = s.flood(open, j, c, gaps, j * SIDES * 4);
                for (int a = 0; a < SIDES; a++) if ((sides >> a & 1) != 0) joins[j * SIDES + a] |= (byte) sides;
            }
        }
        return new Openings(open, joins, gaps, top, sunk);
    }
    private static boolean isOpen(long[] open, int slice, int c) { int i = slice * CELLS + c; return (open[i >> 6] >> i & 1) != 0; }
    /** All open cells joined to this one: returns the sides they touch and widens the gaps there. Cells count y, z, x like blocks. */
    private int flood(long[] open, int slice, int from, byte[] gaps, int at) {
        int n = 0, sides = 0; stack[n++] = from; been[from] = true;
        while (n > 0) {
            int c = stack[--n], x = c & 15, z = c >> 4 & 15, y = c >> 8;
            if (x == 0) { sides |= 1; widen(gaps, at, z, y); } else n = step(open, slice, c - 1, n);
            if (x == 15) { sides |= 2; widen(gaps, at + 4, z, y); } else n = step(open, slice, c + 1, n);
            if (y == 0) { sides |= 4; widen(gaps, at + 8, x, z); } else n = step(open, slice, c - 256, n);
            if (y == TALL - 1) { sides |= 8; widen(gaps, at + 12, x, z); } else n = step(open, slice, c + 256, n);
            if (z == 0) { sides |= 16; widen(gaps, at + 16, x, y); } else n = step(open, slice, c - 16, n);
            if (z == 15) { sides |= 32; widen(gaps, at + 20, x, y); } else n = step(open, slice, c + 16, n);
        }
        return sides;
    }
    private int step(long[] open, int slice, int c, int n) { if (!been[c] && isOpen(open, slice, c)) { been[c] = true; stack[n++] = c; } return n; }
    private static void widen(byte[] g, int at, int a, int b) {
        if (g[at] < 0) { g[at] = g[at + 2] = (byte) a; g[at + 1] = g[at + 3] = (byte) b; return; }
        if (a < g[at]) g[at] = (byte) a; if (b < g[at + 1]) g[at + 1] = (byte) b; if (a > g[at + 2]) g[at + 2] = (byte) a; if (b > g[at + 3]) g[at + 3] = (byte) b;
    }

    // ---- looked at in every frame ----

    /** The ways of leaning that are in this picture: if all four corners of it go the same way along an axis, everything between them does. @param view from the eye, turned like the world */
    static int leans(org.joml.Matrix4f view) {
        int ways = 0; org.joml.Vector3f v = new org.joml.Vector3f();
        for (int c : new int[] { org.joml.Matrix4fc.CORNER_PXNYPZ, org.joml.Matrix4fc.CORNER_NXNYPZ, org.joml.Matrix4fc.CORNER_NXPYPZ, org.joml.Matrix4fc.CORNER_PXPYPZ }) { view.frustumCorner(c, v); float hair = v.length() * .01f; for (int a = 0; a < 3; a++) { if (!(v.get(a) < -hair)) ways |= 1 << a * 2; if (!(v.get(a) > hair)) ways |= 2 << a * 2; } }
        int out = 0; for (int i = 0; i < 8; i++) if ((ways >> (i & 1) & ways >> 2 + (i >> 1 & 1) & ways >> 4 + (i >> 2 & 1) & 1) != 0) out |= 1 << i; return out;
    }

    /** Off: everything counts as visible. */
    boolean on = true;
    /** Chunks each way from the eye that are looked at; what lies further is drawn. */
    private int far, wide, eyeX, eyeZ; private boolean all = true;
    private boolean[] seen = new boolean[0]; private Openings[] grid = new Openings[0]; private boolean[] beside = new boolean[0];
    /** One level more than the land: the open sky above it. It begins above the highest thing around, so {@code sky} is mostly less than SLICES. */
    private static final int LEVELS = SLICES + 1; private int sky;
    /**
     * The directions that reach a slice through its three near sides, for one way of leaning: least and most of up/x, z/x and up/z, or an empty range.
     * Index: level, z, x, side, six numbers.
     */
    private float[] rays = new float[0];
    private final byte[] eyeGaps = new byte[SIDES * 4]; private int eyeSides;

    /** The slices of this chunk that can be seen, as bits. */
    int visible(int cx, int cz) {
        int x = cx - eyeX + far, z = cz - eyeZ + far; if (all || x < 0 || z < 0 || x >= wide || z >= wide) return -1;
        int bits = -1 << sky, at = z * wide + x; for (int j = 0; j < sky; j++) if (seen[j * wide * wide + at]) bits |= 1 << j; return grid[at] == null ? bits : bits | bits << 1 & grid[at].sunk;
    }

    /**
     * @param chunks what each drawn chunk lets through; land that is missing counts as open
     * @param leans  a bit for each way of leaning that is in the picture, number 0 towards +x, +y, +z, plus 1 for -x, 2 for -y, 4 for -z;
     * @param picture a line that is in it stays in it, so land beside it is passed over; null to look everywhere
     *                what lies only in the others may count as hidden
     */
    void look(Map<Long, Openings> chunks, int radius, double ex, double ey, double ez, int leans, org.joml.FrustumIntersection picture) {
        int bx = (int) Math.floor(ex), by = (int) Math.floor(ey), bz = (int) Math.floor(ez); eyeX = bx >> 4; eyeZ = bz >> 4; all = true;
        if (!on || by < 0) return;
        far = radius; wide = 2 * far + 1; int area = wide * wide; if (seen.length != area * LEVELS) { seen = new boolean[area * LEVELS]; grid = new Openings[area]; beside = new boolean[area]; rays = new float[area * LEVELS * 18]; }
        sky = 0;
        for (int z = 0; z < wide; z++) for (int x = 0; x < wide; x++) { Openings o = grid[z * wide + x] = chunks.get(Chunk.key(eyeX - far + x, eyeZ - far + z)); if (o != null) sky = Math.max(sky, o.top + 1); float ax = (float) ((eyeX - far + x) * 16 - ex), az = (float) ((eyeZ - far + z) * 16 - ez); beside[z * wide + x] = picture != null && !picture.testAab(ax - .2f, -9999, az - .2f, ax + 16.2f, 9999, az + 16.2f); }
        int level = Math.min(sky, by / TALL); Openings here = grid[far * wide + far];
        if (touches(ex, ey, ez)) return;
        if (level < sky) {
            if (here == null || !here.open(bx & 15, by, bz & 15)) return; // the eye is in something solid, or not where the picture thinks: draw it all
            Arrays.fill(eyeGaps, (byte) -1); Arrays.fill(been, false); eyeSides = flood(here.open, level, Chunk.index(bx & 15, by % TALL, bz & 15), eyeGaps, 0);
        }
        all = false; Arrays.fill(seen, false); seen[level * area + far * wide + far] = true;
        for (int lean = 0; lean < 8; lean++) if ((leans >> lean & 1) != 0) follow((lean & 1) == 0 ? 1 : -1, (lean & 2) == 0 ? 1 : -1, (lean & 4) == 0 ? 1 : -1, level, ex, ey, ez);
    }

    /** The picture begins a little before the eye. Something solid closer than that is cut open, and one looks through it. */
    private static final double CLOSE = .1;
    private boolean touches(double ex, double ey, double ez) {
        for (int y = (int) Math.floor(ey - CLOSE); y <= (int) Math.floor(ey + CLOSE); y++) for (int z = (int) Math.floor(ez - CLOSE); z <= (int) Math.floor(ez + CLOSE); z++) for (int x = (int) Math.floor(ex - CLOSE); x <= (int) Math.floor(ex + CLOSE); x++) {
            if (y < 0 || y >= Chunk.HEIGHT) continue; Openings o = grid[((z >> 4) - eyeZ + far) * wide + (x >> 4) - eyeX + far]; if (o != null && !o.open(x & 15, y, z & 15)) return true;
        }
        return false;
    }

    private static final float NEVER = Float.POSITIVE_INFINITY;
    private final float[] r = new float[6], s = new float[6];
    /** All lines that go this way along each axis. A slice comes after all those its lines can come from. */
    private void follow(int sx, int sy, int sz, int level, double ex, double ey, double ez) {
        int area = wide * wide, ups = sy > 0 ? sky + 1 - level : level + 1;
        for (int q = 0; q < ups; q++) for (int k = 0; k <= far; k++) for (int i = 0; i <= far; i++) { int at = ((level + sy * q) * area + (far + sz * k) * wide + far + sx * i) * 18; for (int a = 0; a < 3; a++) rays[at + a * 6] = NEVER; }
        for (int q = 0; q < ups; q++) for (int k = 0; k <= far; k++) for (int i = 0; i <= far; i++) {
            int j = level + sy * q, z = far + sz * k, x = far + sx * i, cell = j * area + z * wide + x; Openings o = j == sky ? null : grid[z * wide + x]; boolean eye = q + k + i == 0;
            for (int in = 0; in < (eye ? 1 : 3); in++) {
                int at = cell * 18 + in * 6, enter = in * 2 + (sign(in, sx, sy, sz) > 0 ? 0 : 1);
                if (eye) { r[0] = r[2] = r[4] = 0; r[1] = r[3] = r[5] = NEVER; }
                else {
                    if (rays[at] == NEVER) continue; seen[cell] = true; System.arraycopy(rays, at, r, 0, 6);
                    // It can be looked at; to go on, a line must fit through what is open on the side where it comes in.
                    if (!through(r, in, enter, o, false, j, x, z, sx, sy, sz, ex, ey, ez)) continue;
                }
                for (int out = 0; out < 3; out++) {
                    int nx = x + (out == 0 ? sx : 0), nj = j + (out == 1 ? sy : 0), nz = z + (out == 2 ? sz : 0), leave = out * 2 + (sign(out, sx, sy, sz) > 0 ? 1 : 0);
                    if (nx < 0 || nz < 0 || nx >= wide || nz >= wide || nj < 0 || nj > sky || beside[nz * wide + nx]) continue;
                    boolean inside = eye && level < sky; if (inside ? (eyeSides >> leave & 1) == 0 : o != null && !eye && (o.joins[j * SIDES + enter] >> leave & 1) == 0) continue;
                    System.arraycopy(r, 0, s, 0, 6); if (!through(s, out, leave, o, inside, j, x, z, sx, sy, sz, ex, ey, ez)) continue;
                    int to = (nj * area + nz * wide + nx) * 18 + out * 6;
                    if (rays[to] == NEVER) System.arraycopy(s, 0, rays, to, 6);
                    else for (int n = 0; n < 6; n += 2) { rays[to + n] = Math.min(rays[to + n], s[n]); rays[to + n + 1] = Math.max(rays[to + n + 1], s[n + 1]); }
                }
            }
        }
    }
    private static int sign(int axis, int sx, int sy, int sz) { return axis == 0 ? sx : axis == 1 ? sy : sz; }

    /** A little more than the gap itself, for the rounding of numbers and for plants that lean out of their cell. */
    private static final double SLACK = .05;
    /** Keeps only the directions that go through the open part of one side. False if none is left. */
    private boolean through(float[] d, int axis, int side, Openings o, boolean eye, int j, int x, int z, int sx, int sy, int sz, double ex, double ey, double ez) {
        int a0 = 0, b0 = 0, a1 = 15, b1 = axis == 1 ? 15 : TALL - 1;
        if (o != null || eye) { byte[] g = eye ? eyeGaps : o.gaps; int at = eye ? side * 4 : (j * SIDES + side) * 4; if (g[at] < 0) return false; a0 = g[at]; b0 = g[at + 1]; a1 = g[at + 2]; b1 = g[at + 3]; }
        double x0 = (eyeX - far + x) * 16 - ex, y0 = j * TALL - ey, z0 = (eyeZ - far + z) * 16 - ez, tall = j == sky ? 1e6 : TALL, up0, up1;
        if (axis == 1) {
            double dist = sy * (y0 + ((side & 1) == 1 ? tall : 0)); if (dist < 1e-3) return true;
            double xa = x0 + a0 - SLACK, xb = x0 + a1 + 1 + SLACK, za = z0 + b0 - SLACK, zb = z0 + b1 + 1 + SLACK, xl = sx > 0 ? xa : -xb, xh = sx > 0 ? xb : -xa, zl = sz > 0 ? za : -zb, zh = sz > 0 ? zb : -za;
            if (xh < 0 || zh < 0) return false; return cut(d, 0, dist / xh, over(dist, xl)) && cut(d, 4, dist / zh, over(dist, zl)) && tidy(d);
        }
        up0 = y0 + b0 - SLACK; up1 = j == sky ? 1e6 : y0 + b1 + 1 + SLACK; double yl = sy > 0 ? up0 : -up1, yh = sy > 0 ? up1 : -up0; if (yh < 0) return false;
        if (axis == 0) {
            double dist = sx * (x0 + ((side & 1) == 1 ? 16 : 0)); if (dist < 1e-3) return true; double za = z0 + a0 - SLACK, zb = z0 + a1 + 1 + SLACK, zl = sz > 0 ? za : -zb, zh = sz > 0 ? zb : -za;
            if (zh < 0) return false; return cut(d, 0, Math.max(0, yl) / dist, yh / dist) && cut(d, 2, Math.max(0, zl) / dist, zh / dist) && tidy(d);
        }
        double dist = sz * (z0 + ((side & 1) == 1 ? 16 : 0)); if (dist < 1e-3) return true; double xa = x0 + a0 - SLACK, xb = x0 + a1 + 1 + SLACK, xl = sx > 0 ? xa : -xb, xh = sx > 0 ? xb : -xa;
        if (xh < 0) return false; return cut(d, 4, Math.max(0, yl) / dist, yh / dist) && cut(d, 2, dist / xh, over(dist, xl)) && tidy(d);
    }
    private static double over(double a, double b) { return b <= 0 ? Double.POSITIVE_INFINITY : a / b; }
    /** Narrows one range, leaving a hair on both ends. */
    private static boolean cut(float[] d, int at, double lo, double hi) { d[at] = Math.max(d[at], (float) (lo * .9999)); d[at + 1] = Math.min(d[at + 1], (float) (hi * 1.0001)); return d[at] <= d[at + 1]; }
    /** Up/x is up/z times z/x, so each range narrows the others. */
    private static boolean tidy(float[] d) {
        double al = d[0], ah = d[1], bl = d[2], bh = d[3], cl = d[4], ch = d[5];
        return cut(d, 0, low(cl * bl), high(ch * bh)) && cut(d, 2, low(al / ch), high(ah / cl)) && cut(d, 4, low(al / bh), high(ah / bl));
    }
    private static double low(double v) { return Double.isNaN(v) || Double.isInfinite(v) ? 0 : v; }
    private static double high(double v) { return Double.isNaN(v) ? Double.POSITIVE_INFINITY : v; }
}
