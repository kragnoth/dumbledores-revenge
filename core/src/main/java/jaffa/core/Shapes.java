package jaffa.core;

import java.util.*;

/**
 * What part of its cell a block fills. A shape is a 16 bit number beside the block; 0 is the whole cell.
 * <ul><li>Octants: one bit per half-size corner, x + 2z + 4y. Slabs, stairs and anything cut by hand.
 * <li>{@link #SLOPE}: bits 9-8 say floor, ceiling or upright. Floor and ceiling have four corner heights in half blocks, two bits each, corner x + 2z; upright has the solid corner.
 * <li>{@link #POST}: bits 5-0 directions in the order of {@link Funnels#SIDES}, 8-6 thickness, 11-9 style.
 * <li>{@link #FITTING}: doors, torches and the like, see {@link Fittings}.</ul>
 * Everything here works in the cell's own coordinates, 0 to 1.
 */
public final class Shapes {
    public static final int SLOPE = 0x1000, POST = 0x2000, FITTING = 0x3000, CEILING = 0x100, UPRIGHT = 0x200, PILLAR = 3 << 9, FENCE = 4 << 9, FENCE_FIXED = 5 << 9;
    /** Made by the world, not built. Together with POST it is living wood, whose arms say what it holds on to; with SLOPE it is sloping ground, worth a whole block. */
    public static final int NATURAL = 0x4000;
    /** A whole block that a player put down: leaves never wither then, and ore gives no more than it cost. */
    public static final int PLACED = 0x3001;
    static final int LEAFY = 1 << 9, LEAFY_B = 2 << 9;
    private static final int KIND = 0x3000, WIDTH = 7 << 6, STYLE = 7 << 9;
    private static final float[][][] CUT = new float[256][][];
    private static final byte[][] COVER = new byte[0x8000][];
    private Shapes() {}

    static {
        // Few and large boxes: try big ones first.
        List<int[]> tries = new ArrayList<>(); int[][] spans = {{0, 2}, {0, 1}, {1, 2}};
        for (int[] y : spans) for (int[] z : spans) for (int[] x : spans) tries.add(new int[]{x[0], y[0], z[0], x[1], y[1], z[1]});
        tries.sort(Comparator.comparingInt(b -> -(b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2])));
        for (int mask = 1; mask < 256; mask++) {
            int left = mask; List<float[]> out = new ArrayList<>();
            for (int[] b : tries) {
                int m = 0; for (int y = b[1]; y < b[4]; y++) for (int z = b[2]; z < b[5]; z++) for (int x = b[0]; x < b[3]; x++) m |= 1 << x + 2 * z + 4 * y;
                if ((left & m) != m) continue;
                left &= ~m; out.add(new float[]{b[0] / 2f, b[1] / 2f, b[2] / 2f, b[3] / 2f, b[4] / 2f, b[5] / 2f});
            }
            CUT[mask] = out.toArray(float[][]::new);
        }
        CUT[0] = new float[][]{{0, 0, 0, 1, 1, 1}};
    }

    public static boolean octants(int s) { return (s & KIND) == 0; }
    /** The corners filled, 255 for a whole block. Only for octants. */
    public static int mask(int s) { return s == 0 ? 255 : s & 255; }
    public static boolean slope(int s) { return (s & KIND) == SLOPE; }
    public static boolean post(int s) { return (s & KIND) == POST; }
    /** Bits 5-3 say what it is; with none there, as in {@link #PLACED}, it is a whole block. */
    public static boolean fitting(int s) { return (s & (KIND | NATURAL)) == FITTING && (s >> 3 & 7) != 0; }
    public static boolean fence(int s) { return post(s) && (s & STYLE) >= FENCE; }
    public static int slope(int base, int h0, int h1, int h2, int h3) { return SLOPE | base | h0 | h1 << 2 | h2 << 4 | h3 << 6; }
    /** Corner height of a sloped floor or ceiling, 0 to 2 halves. */
    public static int corner(int s, int i) { return s >> 2 * i & 3; }
    public static int base(int s) { return s & 0x300; }
    public static boolean grown(int s) { return (s & (NATURAL | KIND)) == (NATURAL | POST); }
    /** Land that slopes by itself. */
    public static boolean ground(int s) { return (s & (NATURAL | KIND)) == (NATURAL | SLOPE); }
    /** A branch hidden in a cube of leaves. */
    public static boolean leafy(int s) { return grown(s) && (s & STYLE) != 0; }
    /** Fills its cell just like a plain block. */
    public static boolean whole(int s) { return s == 0 || (s & KIND) == KIND && !fitting(s) || grown(s) && !leafy(s) && width(s) == 16; }
    /** The leaves around a leafy branch. */
    public static Block leaves(Block log, int s) {
        return switch (log) { case REDWOOD_LOG -> Block.REDWOOD_LEAVES; case GREATWOOD_LOG -> Block.GREATWOOD_LEAVES; case SILVERWOOD_LOG -> Block.SILVERWOOD_LEAVES; default -> (s & STYLE) == LEAFY_B ? Block.PINE_LEAVES : Block.LEAVES; };
    }
    /** Thickness of a post in sixteenths. */
    public static int width(int s) { return fence(s) ? 4 : 2 * ((s & WIDTH) >> 6) + 2; }
    public static int pillar(int axis, int width) { return POST | PILLAR | (width / 2 - 1) << 6 | (axis == 0 ? 12 : axis == 1 ? 3 : 48); }
    public static int axis(int s) { return (s & 3) != 0 ? 1 : (s & 12) != 0 ? 0 : 2; }

    /** One number for each look: a whole cell is 0, a level slope is a slab. -1 if nothing is left. */
    public static int normal(int s) {
        if (octants(s)) return s == 0xFF ? 0 : s == 0 ? -1 : s;
        if (slope(s) && base(s) != UPRIGHT) { int a = corner(s, 0); if (a == corner(s, 1) && a == corner(s, 2) && a == corner(s, 3)) return a == 0 ? -1 : a == 2 ? 0 : base(s) == 0 ? 0x0F : 0xF0; }
        return s;
    }
    /** Whether a player may ask for this shape. */
    public static boolean legal(int s) {
        if (s == 0) return true;
        if (s < 0 || s > 0x3FFF || normal(s) != s) return false;
        if (octants(s)) return s < 0xFF;
        if (slope(s)) return (s & 0xC00) == 0 && (base(s) == UPRIGHT ? (s & 255) < 4 : base(s) <= CEILING && corner(s, 0) < 3 && corner(s, 1) < 3 && corner(s, 2) < 3 && corner(s, 3) < 3);
        if (!post(s)) return false;
        if (fence(s)) return (s & STYLE) <= FENCE_FIXED && (s & 3) == 0 && (s & WIDTH) == 0;
        return (s & STYLE) == PILLAR && s == pillar(axis(s), width(s)) && width(s) < 16;
    }

    /** Boxes that block and can be pointed at. Slopes have none, see {@link #height}. */
    public static float[][] boxes(int s) {
        if (whole(s) || leafy(s)) return CUT[0];
        if (octants(s)) return CUT[s & 255];
        if (fitting(s)) return Fittings.boxes(s);
        List<float[]> out = new ArrayList<>(); float a = .5f - width(s) / 32f, b = 1 - a;
        if (fence(s)) {
            out.add(new float[]{a, 0, a, b, 1, b});
            for (int d = 2; d < 6; d++) if ((s >> d & 1) != 0) out.add(arm(d, a, b, 0, 1));
        } else if (grown(s)) {
            out.add(new float[]{a, a, a, b, b, b});
            for (int d = 0; d < 6; d++) if ((s >> d & 1) != 0) { float[] q = {a, a, a, b, b, b}; int k = d < 2 ? 1 : d < 4 ? 0 : 2; if (d == 1 || d == 2 || d == 4) { q[k] = b; q[k + 3] = 1; } else { q[k + 3] = a; q[k] = 0; } out.add(q); }
        } else if (axis(s) == 0) out.add(new float[]{0, a, a, 1, b, b}); else if (axis(s) == 1) out.add(new float[]{a, 0, a, b, 1, b}); else out.add(new float[]{a, a, 0, b, b, 1});
        return out.toArray(float[][]::new);
    }
    /** Boxes to draw: a fence has rails where it blocks with a wall. */
    public static float[][] drawn(int s) {
        if (!fence(s)) return boxes(s);
        List<float[]> out = new ArrayList<>(); out.add(new float[]{.375f, 0, .375f, .625f, 1, .625f});
        for (int d = 2; d < 6; d++) if ((s >> d & 1) != 0) { out.add(arm(d, .4375f, .5625f, .375f, .5625f, .375f)); out.add(arm(d, .4375f, .5625f, .75f, .9375f, .375f)); }
        return out.toArray(float[][]::new);
    }
    private static float[] arm(int d, float a, float b, float y0, float y1) { return arm(d, a, b, y0, y1, a); }
    private static float[] arm(int d, float a, float b, float y0, float y1, float from) {
        return switch (d) { case 2 -> new float[]{1 - from, y0, a, 1, y1, b}; case 3 -> new float[]{0, y0, a, from, y1, b}; case 4 -> new float[]{a, y0, 1 - from, b, y1, 1}; default -> new float[]{a, y0, 0, b, y1, from}; };
    }

    /** True if the surface folds along the line from corner 0 to 3, otherwise from 1 to 2. Chosen so that turning a shape never changes it. */
    public static boolean fold(int s) {
        int a = corner(s, 0), b = corner(s, 1), c = corner(s, 2), d = corner(s, 3), p = Math.abs(a - d), q = Math.abs(b - c);
        return p != q ? p > q : a + d >= b + c;
    }
    /** How thick a sloped floor (or ceiling) is at a spot. */
    public static double height(int s, double u, double v) {
        double a = corner(s, 0), b = corner(s, 1), c = corner(s, 2), d = corner(s, 3);
        return (fold(s) ? u >= v ? a + (b - a) * u + (d - b) * v : a + (c - a) * v + (d - c) * u : u + v <= 1 ? a + (b - a) * u + (c - a) * v : d + (c - d) * (1 - u) + (b - d) * (1 - v)) / 2;
    }
    /** Greatest thickness under a rectangle. */
    private static double height(int s, double x0, double z0, double x1, double z1) {
        x0 = Math.max(0, x0); z0 = Math.max(0, z0); x1 = Math.min(1, x1); z1 = Math.min(1, z1);
        double h = Math.max(Math.max(height(s, x0, z0), height(s, x1, z0)), Math.max(height(s, x0, z1), height(s, x1, z1))); boolean f = fold(s);
        for (double t : new double[]{x0, x1}) { double z = f ? t : 1 - t; if (z >= z0 && z <= z1) h = Math.max(h, height(s, t, z)); }
        for (double z : new double[]{z0, z1}) { double t = f ? z : 1 - z; if (t >= x0 && t <= x1) h = Math.max(h, height(s, t, z)); }
        return h;
    }

    /** Whether a box touches the filled part. */
    public static boolean hits(int s, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (slope(s)) {
            if (x1 <= 0 || x0 >= 1 || y1 <= 0 || y0 >= 1 || z1 <= 0 || z0 >= 1) return false;
            if (base(s) == UPRIGHT) return ((s & 1) == 0 ? Math.max(0, x0) : 1 - Math.min(1, x1)) + ((s & 2) == 0 ? Math.max(0, z0) : 1 - Math.min(1, z1)) < 1;
            double h = height(s, x0, z0, x1, z1); return base(s) == 0 ? y0 < h : y1 > 1 - h;
        }
        if (grown(s) && !leafy(s) && width(s) <= 6) return false; // twigs give way
        for (float[] b : boxes(s)) if (x1 > b[0] && x0 < b[3] && y1 > b[1] && y0 < b[4] && z1 > b[2] && z0 < b[5]) return true;
        return false;
    }
    /** Highest surface that a box touching the shape would rest on. */
    static double top(int s, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (slope(s)) return base(s) == 0 ? height(s, x0, z0, x1, z1) : 1;
        double t = 0; for (float[] b : boxes(s)) if (x1 > b[0] && x0 < b[3] && y1 > b[1] && y0 < b[4] && z1 > b[2] && z0 < b[5]) t = Math.max(t, b[4]);
        return t;
    }
    public static boolean inside(int s, double x, double y, double z) { double e = 1e-7; return hits(s, x - e, y - e, z - e, x + e, y + e, z + e); }

    /**
     * Which quarters of a side are filled, four bits. Quarter = first + 2 * second of the other two axes (x: z y, y: x z, z: x y), so two cells
     * that meet number them alike. Side as in {@link Funnels#SIDES}.
     */
    public static int cover(int s, int side) {
        byte[] c = COVER[s & 0x7FFF];
        if (c == null) { c = new byte[6]; for (int i = 0; i < 6; i++) c[i] = (byte) covers(s & 0x7FFF, i); COVER[s & 0x7FFF] = c; }
        return c[side];
    }
    private static int covers(int s, int side) {
        if (whole(s)) return 15;
        int axis = side < 2 ? 1 : side < 4 ? 0 : 2, high = side == 1 || side == 2 || side == 4 ? 1 : 0, out = 0;
        if (octants(s)) { for (int q = 0; q < 4; q++) if ((mask(s) >> octant(axis, high, q & 1, q >> 1) & 1) != 0) out |= 1 << q; return out; }
        if (fitting(s)) return Fittings.fills(s, side) ? 15 : 0;
        if (!slope(s)) return 0;
        if (base(s) == UPRIGHT) return axis == 1 ? 1 << (s & 3) : (axis == 0 ? s & 1 : s >> 1 & 1) == high ? 15 : 0;
        boolean ceiling = base(s) == CEILING;
        if (axis == 1) return high == 1 == ceiling ? 15 : 0;
        int a = axis == 0 ? high : 2 * high, b = a + (axis == 0 ? 2 : 1); double ha = corner(s, a), hb = corner(s, b);
        for (int q = 0; q < 4; q++) { double k = (q & 1) / 2.0, low = Math.min(ha + (hb - ha) * k, ha + (hb - ha) * (k + .5)); if (low >= (ceiling ? 2 - (q >> 1) : 1 + (q >> 1))) out |= 1 << q; }
        return out;
    }
    /** Bit number of an octant from its place along an axis and in the quarters across it. */
    public static int octant(int axis, int along, int first, int second) { return axis == 0 ? along + 2 * first + 4 * second : axis == 1 ? first + 2 * second + 4 * along : first + 2 * along + 4 * second; }

    /** Eighths of a block of material in it, at least 1. */
    public static int volume(int s) {
        if (whole(s)) return 8;
        if (octants(s)) return Integer.bitCount(mask(s));
        if (fitting(s)) return 8;
        if (slope(s)) {
            if (base(s) == UPRIGHT) return 4;
            int a = corner(s, 0) + corner(s, 3), b = corner(s, 1) + corner(s, 2); return (int) Math.max(1, Math.min(7, Math.round((fold(s) ? 2 * a + b : 2 * b + a) * 2 / 3.0)));
        }
        return fence(s) ? 1 : Math.max(1, Math.round(8 * width(s) * width(s) / 256f));
    }

    /** A quarter turn round an axis, clockwise seen from its positive end when forward. */
    public static int turn(int s, int axis, boolean forward) {
        if (s == 0 || fitting(s)) return s;
        if (!forward) return turn(turn(turn(s, axis, true), axis, true), axis, true);
        if (octants(s)) {
            int out = 0;
            for (int i = 0; i < 8; i++) if ((s >> i & 1) != 0) { int x = i & 1, z = i >> 1 & 1, y = i >> 2; out |= axis == 1 ? 1 << (1 - z) + 2 * x + 4 * y : axis == 0 ? 1 << x + 2 * (1 - y) + 4 * z : 1 << (1 - y) + 2 * z + 4 * x; }
            return out;
        }
        if (slope(s)) {
            if (axis != 1) return base(s) == UPRIGHT ? s : s ^ CEILING;
            if (base(s) == UPRIGHT) return SLOPE | UPRIGHT | 1 - (s >> 1 & 1) + 2 * (s & 1);
            int out = SLOPE | base(s); for (int i = 0; i < 4; i++) out |= corner(s, i) << 2 * (1 - (i >> 1) + 2 * (i & 1)); return out;
        }
        if (fence(s)) return axis != 1 ? s : s & ~63 | FENCE_FIXED | (s >> 2 & 1) << 4 | (s >> 3 & 1) << 5 | (s >> 4 & 1) << 3 | (s >> 5 & 1) << 2;
        int a = axis(s); return pillar(a == axis ? a : 3 - axis - a, width(s));
    }

    /** What people call it; empty for a whole block. */
    public static String name(int s) {
        if (whole(s) || fitting(s)) return "";
        if (grown(s)) return "branch"; if (ground(s)) return "";
        if (slope(s)) return base(s) == UPRIGHT ? "wedge" : switch (volume(s)) { case 2, 6 -> "gentle slope"; case 4 -> "slope"; default -> "sloped corner"; };
        if (post(s)) return fence(s) ? "fence" : "post";
        int m = s & 255; if (m == 0x0F || m == 0xF0) return "slab"; if (m == 0x55 || m == 0xAA || m == 0x33 || m == 0xCC) return "upright slab";
        int n = Integer.bitCount(m), low = m & 15, high = m >> 4;
        if (n == 2 && CUT[m].length == 1) return "strip";
        if ((low == 15 || high == 15) && n > 4) return n == 6 && CUT[m].length == 2 ? "stair" : n == 5 || n == 7 ? "corner stair" : "cut";
        return n == 6 && low == high ? "upright stair" : "cut, " + n + " of 8";
    }

    /** Where a ray enters the shape: distance, then the way the surface faces. Null if it passes. */
    static double[] ray(int s, double ox, double oy, double oz, double dx, double dy, double dz) {
        double[] best = null;
        if (!slope(s)) { for (float[] b : boxes(s)) { double[] h = box(b, ox, oy, oz, dx, dy, dz); if (h != null && (best == null || h[0] < best[0])) best = h; } return best; }
        double[] cell = box(new float[]{0, 0, 0, 1, 1, 1}, ox, oy, oz, dx, dy, dz); if (cell == null) return null;
        double at = cell[0];
        if (inside(s, ox + dx * (at + 1e-5), oy + dy * (at + 1e-5), oz + dz * (at + 1e-5))) return cell;
        for (double t = at; t < at + 1.8; t += .02) if (inside(s, ox + dx * t, oy + dy * t, oz + dz * t)) {
            double a = t - .02, b = t; for (int i = 0; i < 12; i++) { double m = (a + b) / 2; if (inside(s, ox + dx * m, oy + dy * m, oz + dz * m)) b = m; else a = m; }
            return base(s) == UPRIGHT ? Math.abs(dx) > Math.abs(dz) ? new double[]{a, -Math.signum(dx), 0, 0} : new double[]{a, 0, 0, -Math.signum(dz)} : new double[]{a, 0, base(s) == 0 ? 1 : -1, 0};
        }
        return null;
    }
    private static double[] box(float[] b, double ox, double oy, double oz, double dx, double dy, double dz) {
        double in = -1e9, out = 1e9; int axis = 0; double[] o = {ox, oy, oz}, d = {dx, dy, dz};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) { if (o[i] <= b[i] || o[i] >= b[i + 3]) return null; continue; }
            double p = (b[i] - o[i]) / d[i], q = (b[i + 3] - o[i]) / d[i], near = Math.min(p, q); if (near > in) { in = near; axis = i; } out = Math.min(out, Math.max(p, q));
        }
        if (in >= out || out <= 0) return null;
        double[] h = {Math.max(0, in), 0, 0, 0}; if (in > 0) h[axis + 1] = -Math.signum(d[axis]);
        return h;
    }
}
