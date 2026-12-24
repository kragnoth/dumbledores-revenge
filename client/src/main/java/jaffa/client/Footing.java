package jaffa.client;

import jaffa.core.*;

/** Where the feet of an animal find the ground. The server stands it on the highest spot below it, so on a slope the other feet would hang in the air. */
final class Footing {
    /** Kerbs and slabs a leg reaches over; at anything higher the ground ends for that foot. */
    private static final double STEP = .55, DEEPEST = 1.3;
    private Footing() {}

    /** Height of the ground at a spot, looking down from the given height; NaN if there is none near or a wall. */
    static double ground(World w, double x, double from, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int by = (int) Math.floor(from); by >= Math.floor(from - 2) && by >= 0; by--) {
            Block b = w.get(bx, by, bz); if (!b.solid()) continue; double top = by + top(w.shape(bx, by, bz), x - bx, z - bz); if (top > from) return Double.NaN; if (top > by) return top;
        }
        return Double.NaN;
    }
    private static double top(int s, double u, double v) {
        if (Shapes.whole(s)) return 1;
        if (Shapes.slope(s) && Shapes.base(s) == 0) return Shapes.height(s, u, v);
        if (Shapes.slope(s)) return 1;
        double t = 0; for (float[] b : Shapes.boxes(s)) if (u >= b[0] && u <= b[3] && v >= b[2] && v <= b[5]) t = Math.max(t, b[4]);
        return t;
    }
    /** The ground at a foot, felt for from the middle outwards, so that no leg grows down a cliff. */
    private static double foot(World w, double x, double z, double dx, double dz, double middle) {
        double h = middle; for (int i = 1; i <= 4; i++) { double g = ground(w, x + dx * i / 4, h + STEP, z + dz * i / 4); if (Double.isNaN(g) || h - g > STEP) return h; h = g; }
        return h;
    }
    /** How far the ground in the middle of the feet is below y, and how much it climbs per block to the front and to the side. All 0 in the air. */
    static double[] under(World w, double x, double y, double z, double facing, double[] stance) {
        double middle = ground(w, x, y + STEP, z); if (Double.isNaN(middle) || y - middle > DEEPEST) return new double[3];
        double s = Math.sin(facing), c = Math.cos(facing), a = stance[0], b = stance[1]; double[] h = new double[4]; double top = middle;
        for (int i = 0; i < 4; i++) { double lx = i % 2 == 0 ? -a : a, lz = i < 2 ? b : -b; h[i] = foot(w, x, z, c * lx + s * lz, -s * lx + c * lz, middle); }
        for (int i = 0; i < 4; i++) { double r = Math.max(a, b), g = ground(w, x + (i % 2 == 0 ? -r : r), y + .1, z + (i < 2 ? -r : r)); if (!Double.isNaN(g)) top = Math.max(top, g); top = Math.max(top, h[i]); }
        if (y - top > .3) return new double[3]; // it jumps or falls
        return new double[]{y - (h[0] + h[1] + h[2] + h[3]) / 4, bound((h[0] + h[1] - h[2] - h[3]) / (4 * b)), bound((h[1] + h[3] - h[0] - h[2]) / (4 * a))};
    }
    private static double bound(double v) { return Math.max(-1, Math.min(1, v)); }
}
