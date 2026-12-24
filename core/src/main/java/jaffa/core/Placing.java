package jaffa.core;

/** Decides which cell a building block goes into and which shape it gets there. The client uses it for the preview and for asking. */
public final class Placing {
    /** The order is that of the number keys and is saved with the hotbars. */
    public enum Family { BLOCK, SLAB, UPRIGHT_SLAB, STAIR, SLOPE, GENTLE_SLOPE, STRIP, POST, FENCE;
        private static final Family[] ALL = values(); public static Family of(int i) { return i >= 0 && i < ALL.length ? ALL[i] : BLOCK; }
        /** How it looks in the hand. */
        public int shape() { return switch (this) { case BLOCK -> 0; case SLAB -> 0x0F; case UPRIGHT_SLAB -> 0x33; case STAIR -> 0x3F; case SLOPE -> ramp(5, 0, 2, 0); case GENTLE_SLOPE -> ramp(5, 0, 1, 0); case STRIP -> 0x11; case POST -> Shapes.pillar(1, 8); case FENCE -> Shapes.POST | Shapes.FENCE | 48; }; } }
    /** @param shape what the cell holds afterwards  @param cost eighths of a block used up */
    public record Plan(int x, int y, int z, int shape, int cost) {}
    private Placing() {}

    /** Octants on one side of the cell, side as in {@link Funnels#SIDES}. */
    static int half(int side) { return new int[]{0x0F, 0xF0, 0xAA, 0x55, 0xCC, 0x33}[side]; }
    /** A slope that is high at one side (2 to 5). */
    public static int ramp(int side, int low, int high, int base) { int[] h = new int[4]; for (int i = 0; i < 4; i++) h[i] = (half(side) >> i & 1) != 0 ? high : low; return Shapes.slope(base, h[0], h[1], h[2], h[3]); }
    private static int side(double x, double z) { return Math.abs(x) > Math.abs(z) ? x > 0 ? 2 : 3 : z > 0 ? 4 : 5; }

    /** Null if it does not fit there. With exact set nothing joins and no corners are made. */
    public static Plan at(World w, World.Hit t, double lookX, double lookZ, Block b, Family f, boolean exact) {
        Block on = w.get(t.x(), t.y(), t.z()); int x = t.x(), y = t.y(), z = t.z(), d = side(lookX, lookZ); double e = 1e-4;
        double px = t.px() + t.nx() * e - x, py = t.py() + t.ny() * e - y, pz = t.pz() + t.nz() * e - z;
        boolean inner = px > 0 && px < 1 && py > 0 && py < 1 && pz > 0 && pz < 1 && on == b && w.shape(x, y, z) != 0 && !Shapes.ground(w.shape(x, y, z)) && !Shapes.post(w.shape(x, y, z));
        if (!inner && !on.replaceable()) { x += t.nx(); y += t.ny(); z += t.nz(); px -= t.nx(); py -= t.ny(); pz -= t.nz(); }
        px = Math.max(e, Math.min(1 - e, px)); py = Math.max(e, Math.min(1 - e, py)); pz = Math.max(e, Math.min(1 - e, pz));
        if (y < 0 || y >= Chunk.HEIGHT || w.chunkAt(x, z) == null) return null;
        int face = t.ny() > 0 ? 1 : t.ny() < 0 ? 0 : t.nx() > 0 ? 2 : t.nx() < 0 ? 3 : t.nz() > 0 ? 4 : t.nz() < 0 ? 5 : 1; // where the clicked face looks
        if ((f == Family.STAIR || f == Family.SLOPE) && !exact && on == b && !w.get(x, y, z).replaceable() == inner) {
            int s = w.shape(t.x(), t.y(), t.z());
            if (inner && family(s) == f) { // the next step of a flight
                int[] o = Funnels.SIDES[d]; x += o[0]; y++; z += o[2]; face = 1; inner = false; py = e; if (y >= Chunk.HEIGHT || w.chunkAt(x, z) == null) return null;
            } else if (face > 1 && family(s) == f && w.get(x, y, z).replaceable()) return new Plan(x, y, z, s, Shapes.volume(s)); // goes on with the row
        }
        if (face > 1 && (f == Family.STAIR || f == Family.SLOPE || f == Family.GENTLE_SLOPE)) d = face ^ 1; // rises towards the wall
        boolean top = face == 0 || face > 1 && py > .5, flat = face < 2; if (inner && f == Family.SLAB) top = py > .5;
        int s = b.shapeable() ? switch (f) {
            case BLOCK -> 0;
            case SLAB -> top ? 0xF0 : 0x0F;
            case UPRIGHT_SLAB -> { double along = d == 2 ? px : d == 3 ? 1 - px : d == 4 ? pz : 1 - pz; yield inner ? half(along > .5 ? d : d ^ 1) : flat ? half(along > .5 ? d : d ^ 1) : half(face ^ 1); }
            case STAIR -> corner(w, x, y, z, b, d, top, exact, false);
            case SLOPE -> { double across = face < 4 ? pz : px; if (!flat && !exact && (across < .25 || across > .75)) yield Shapes.SLOPE | Shapes.UPRIGHT | (face < 4 ? (face == 3 ? 1 : 0) + (across > .5 ? 2 : 0) : (across > .5 ? 1 : 0) + (face == 5 ? 2 : 0)); yield corner(w, x, y, z, b, d, top, exact, true); }
            case GENTLE_SLOPE -> { int n = neighbour(w, x, y, z, b, d ^ 1), base = top ? Shapes.CEILING : 0; yield n == ramp(d, 0, 1, base) ? ramp(d, 1, 2, base) : ramp(d, 0, 1, base); }
            case STRIP -> { int k = (px > .5 ? 1 : 0) + (pz > .5 ? 2 : 0); yield flat ? 0x11 << k : half(face ^ 1) & half(top ? 1 : 0); }
            case POST -> Shapes.pillar(flat ? 1 : face < 4 ? 0 : 2, 8);
            case FENCE -> fence(w, x, y, z);
        } : 0;
        Block there = w.get(x, y, z); int was = w.shape(x, y, z);
        if (there.replaceable()) return b.loose() && !lies(s) ? null : new Plan(x, y, z, s, Shapes.volume(s));
        if (exact && !inner || there != b || was == 0 || !Shapes.octants(was) || !Shapes.octants(s)) return null;
        int all = Shapes.mask(was) | Shapes.mask(s); return all == was || b.loose() && !lies(all) ? null : new Plan(x, y, z, Shapes.normal(all), Integer.bitCount(all) - Integer.bitCount(was));
    }
    /** Which of the nine a shape belongs to. */
    public static Family family(int s) {
        return switch (Shapes.name(s)) { case "slab" -> Family.SLAB; case "upright slab" -> Family.UPRIGHT_SLAB; case "stair", "corner stair" -> Family.STAIR; case "slope", "sloped corner", "wedge" -> Family.SLOPE; case "gentle slope" -> Family.GENTLE_SLOPE; case "strip" -> Family.STRIP; case "post" -> Family.POST; case "fence" -> Family.FENCE; default -> Family.BLOCK; };
    }
    /** A shape turned to the way the player looks, for changing a block that stands already. */
    public static int facing(World w, int x, int y, int z, Family f, double lookX, double lookZ) {
        if (f == Family.FENCE) return fence(w, x, y, z);
        int s = f.shape(); for (int i = switch (side(lookX, lookZ)) { case 5 -> 0; case 2 -> 1; case 4 -> 2; default -> 3; }; i > 0; i--) s = Shapes.turn(s, 1, true); return s;
    }
    /** Loose stuff cannot hang: every upper corner needs one below. */
    public static boolean lies(int s) { return s == 0 || (Shapes.octants(s) ? (s >> 4 & ~s & 15) == 0 : Shapes.slope(s) && Shapes.base(s) == 0); }

    private static int neighbour(World w, int x, int y, int z, Block b, int side) { int[] d = Funnels.SIDES[side]; return w.get(x + d[0], y + d[1], z + d[2]) == b ? w.shape(x + d[0], y + d[1], z + d[2]) : -1; }
    private static int straight(int high, boolean top, boolean slope) { return slope ? ramp(high, 0, 2, top ? Shapes.CEILING : 0) : half(top ? 1 : 0) | half(high); }
    /** A stair or slope that turns with its neighbours: outwards when one behind it runs across, inwards when one before it does. */
    static int corner(World w, int x, int y, int z, Block b, int d, boolean top, boolean exact, boolean slope) {
        int plain = straight(d, top, slope); if (exact) return plain;
        for (int e = 2; e < 6; e++) {
            if (e >> 1 == d >> 1) continue;
            int across = straight(e, top, slope), both = half(d) & half(e), any = half(d) | half(e);
            if (neighbour(w, x, y, z, b, d) == across && neighbour(w, x, y, z, b, e ^ 1) != plain) return slope ? hip(both, top) : half(top ? 1 : 0) | both;
            if (neighbour(w, x, y, z, b, d ^ 1) == across && neighbour(w, x, y, z, b, e) != plain) return slope ? hip(any, top) : half(top ? 1 : 0) | any;
        }
        return plain;
    }
    private static int hip(int high, boolean top) { return Shapes.slope(top ? Shapes.CEILING : 0, (high & 1) * 2, (high >> 1 & 1) * 2, (high >> 2 & 1) * 2, (high >> 3 & 1) * 2); }

    /** What a cell turns into because something beside it changed. Straight stairs and slopes may become corners, fences join. */
    public static int adjusted(World w, int x, int y, int z, boolean corners) {
        Block b = w.get(x, y, z); int s = w.shape(x, y, z); if (Shapes.ground(s)) return s;
        if (Shapes.post(s) && (s & 7 << 9) == Shapes.FENCE) return fence(w, x, y, z);
        if (corners && s != 0) for (int d = 2; d < 6; d++) for (int k = 0; k < 4; k++) if (s == straight(d, (k & 1) != 0, (k & 2) != 0)) return corner(w, x, y, z, b, d, (k & 1) != 0, false, (k & 2) != 0);
        return s;
    }
    private static int fence(World w, int x, int y, int z) {
        int s = Shapes.POST | Shapes.FENCE;
        for (int d = 2; d < 6; d++) {
            int[] o = Funnels.SIDES[d]; Block n = w.get(x + o[0], y, z + o[2]); int q = w.shape(x + o[0], y, z + o[2]);
            if (Shapes.post(q) && (Shapes.fence(q) || Shapes.axis(q) == 1) || n.opaque() && (q == 0 || Shapes.cover(q, d ^ 1) == 15)) s |= 1 << d;
        }
        return s;
    }
}
