package jaffa.core;

/** Changing the shape of a block that already stands, with the tool made for its material. All points are inside the cell, 0 to 1. */
public final class Carving {
    private Carving() {}
    private static int octant(double x, double y, double z) { return (x > .5 ? 1 : 0) + (z > .5 ? 2 : 0) + (y > .5 ? 4 : 0); }

    /** Takes the piece at this point off; the same shape if nothing can go. The last piece always stays. */
    public static int less(int s, double x, double y, double z) {
        if (Shapes.octants(s)) { int m = Shapes.mask(s) & ~(1 << octant(x, y, z)); return m == 0 ? s : Shapes.normal(m); }
        if (Shapes.slope(s)) return Shapes.base(s) == Shapes.UPRIGHT ? s : raise(s, x, z, -1);
        if (Shapes.fence(s)) { int d = arm(x, z); return d >= 0 && (s >> d & 1) != 0 ? s & ~(1 << d) | Shapes.FENCE_FIXED : s; }
        return Shapes.width(s) > 4 ? Shapes.pillar(Shapes.axis(s), Shapes.width(s) - 2) : s;
    }
    /** Puts one back. */
    public static int more(int s, double x, double y, double z) {
        if (Shapes.octants(s)) return Shapes.normal(Shapes.mask(s) | 1 << octant(x, y, z));
        if (Shapes.slope(s)) return Shapes.base(s) == Shapes.UPRIGHT ? s : raise(s, x, z, 1);
        if (Shapes.fence(s)) { int d = arm(x, z); return d < 0 ? s : s | 1 << d | Shapes.FENCE_FIXED; }
        return Shapes.width(s) < 14 ? Shapes.pillar(Shapes.axis(s), Shapes.width(s) + 2) : 0;
    }
    private static int raise(int s, double x, double z, int by) {
        int i = (x > .5 ? 1 : 0) + (z > .5 ? 2 : 0), h = Shapes.corner(s, i) + by; if (h < 0 || h > 2) return s;
        int n = Shapes.normal(s & ~(Shapes.NATURAL | 3 << 2 * i) | h << 2 * i); return n < 0 ? s : n;
    }
    private static int arm(double x, double z) { double dx = x - .5, dz = z - .5; return Math.max(Math.abs(dx), Math.abs(dz)) < .126 ? -1 : Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 2 : 3 : dz > 0 ? 4 : 5; }
}
