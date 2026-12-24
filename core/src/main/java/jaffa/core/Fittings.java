package jaffa.core;

import java.util.*;

/**
 * Things that are fixed to something or face a way: torch, lantern, door, ladder, bed and furnace. How they stand is in the shape beside the block:
 * bits 2-0 a side in the order of {@link Funnels#SIDES}, 5-3 which of them it is, then {@link #OPEN}, {@link #FAR}, {@link #RIGHT} and {@link #LIT}.
 * The side is where a torch, lantern or ladder is held, where the panel of a closed door is, where the head of a bed lies and where a furnace looks.
 */
public final class Fittings {
    /** Door swung open; upper half of a door or head of a bed; hinge on the right; fire in a furnace. */
    public static final int OPEN = 1 << 6, FAR = 1 << 7, RIGHT = 1 << 8, LIT = 1 << 9;
    /** Light of a burning furnace, which leaves it at the front only. */
    public static final int FIRE = 13;
    private static final Block[] KINDS = {Block.AIR, Block.TORCH, Block.LANTERN, Block.DOOR, Block.LADDER, Block.BED, Block.FURNACE};
    private static final float THICK = 3 / 16f;
    private Fittings() {}

    public static boolean is(Block b) { return b.shape == Block.Shape.FITTING || b == Block.FURNACE; }
    public static int of(Block b, int side) { return Shapes.FITTING | Arrays.asList(KINDS).indexOf(b) << 3 | side; }
    public static int side(int s) { return s & 7; }
    private static Block kind(int s) { int k = s >> 3 & 7; return k < KINDS.length ? KINDS[k] : Block.AIR; }
    /** Whether this block can stand like that. New ones are always closed and cold. */
    public static boolean legal(Block b, int s) {
        if (!Shapes.fitting(s) || !is(b) || kind(s) != b || side(s) > 5) return false;
        int side = side(s), extra = s & ~(Shapes.FITTING | 63); boolean level = side > 1;
        return switch (b) { case TORCH -> side != 1 && extra == 0; case LANTERN -> !level && extra == 0; case LADDER -> level && extra == 0; case DOOR -> level && (extra & ~(OPEN | FAR | RIGHT)) == 0; case BED -> level && (extra & ~FAR) == 0; default -> level && (extra & ~LIT) == 0; };
    }

    // ---- things of two halves ----

    /** Way from one half of a door or bed to the other, or null. */
    public static int[] partner(int s) {
        if (!Shapes.fitting(s)) return null;
        Block b = kind(s); int[] d = b == Block.DOOR ? Funnels.SIDES[1] : b == Block.BED ? Funnels.SIDES[side(s)] : null;
        return d == null || (s & FAR) == 0 ? d : new int[]{-d[0], -d[1], -d[2]};
    }
    /** Whether the other half is where it belongs. */
    public static boolean whole(World w, int x, int y, int z) {
        int s = w.shape(x, y, z); int[] d = partner(s); if (d == null) return true;
        int o = w.shape(x + d[0], y + d[1], z + d[2]); return w.get(x + d[0], y + d[1], z + d[2]) == w.get(x, y, z) && Shapes.fitting(o) && kind(o) == kind(s) && side(o) == side(s) && ((o ^ s) & FAR) != 0;
    }

    // ---- holding on ----

    /** Whether a cell is firm on this side. Posts and fences hold what is small, on top and below. */
    private static boolean firm(World w, int x, int y, int z, int side, boolean small) {
        Block b = w.get(x, y, z); int s = w.shape(x, y, z); if (!b.solid() || b.shape != Block.Shape.CUBE) return false;
        // The fire opens a furnace to the light only.
        return s == 0 || b == Block.FURNACE || Shapes.cover(s, side) == 15 || small && side < 2 && Shapes.post(s) && !Shapes.grown(s) && (Shapes.fence(s) || Shapes.axis(s) == 1);
    }
    private static boolean firm(World w, int x, int y, int z, int s) {
        Block b = kind(s); if (b == Block.FURNACE || b == Block.DOOR && (s & FAR) != 0) return true;
        int at = b == Block.DOOR || b == Block.BED ? 0 : side(s); int[] d = Funnels.SIDES[at]; return firm(w, x + d[0], y + d[1], z + d[2], at ^ 1, b == Block.TORCH || b == Block.LANTERN);
    }
    /** Whether what stands in the cell still has what it needs. */
    public static boolean holds(World w, int x, int y, int z) { return firm(w, x, y, z, w.shape(x, y, z)) && whole(w, x, y, z); }
    /** Whether it can be put there, its other half included. */
    public static boolean fits(World w, int x, int y, int z, Block b, int s) {
        if (!legal(b, s) || (s & (OPEN | FAR | LIT)) != 0 || !free(w, x, y, z) || !firm(w, x, y, z, s)) return false;
        int[] d = partner(s); return d == null || free(w, x + d[0], y + d[1], z + d[2]) && firm(w, x + d[0], y + d[1], z + d[2], s | FAR);
    }
    private static boolean free(World w, int x, int y, int z) { return y >= 0 && y < Chunk.HEIGHT && w.chunkAt(x, z) != null && w.get(x, y, z).replaceable(); }

    /** Where it goes and how it stands after a click, or null. A door or bed also takes the cell at {@link #partner}. */
    public static Placing.Plan plan(World w, World.Hit t, double lookX, double lookZ, Block b) {
        int x = t.x(), y = t.y(), z = t.z(); boolean onto = w.get(x, y, z).replaceable(); if (!onto) { x += t.nx(); y += t.ny(); z += t.nz(); }
        int face = t.ny() > 0 ? 1 : t.ny() < 0 ? 0 : t.nx() > 0 ? 2 : t.nx() < 0 ? 3 : t.nz() > 0 ? 4 : 5, to = onto ? 0 : face ^ 1, look = Math.abs(lookX) > Math.abs(lookZ) ? lookX > 0 ? 2 : 3 : lookZ > 0 ? 4 : 5;
        // First where it was clicked, then the most likely places.
        int[] sides = switch (b) { case TORCH -> new int[]{to, 0, look, 2, 3, 4, 5}; case LANTERN -> new int[]{to, 0, 1}; case LADDER -> new int[]{to, look, 2, 3, 4, 5}; case BED -> new int[]{look}; default -> new int[]{look ^ 1}; };
        for (int side : sides) {
            int s = of(b, side);
            if (b == Block.DOOR) { int[] l = Funnels.SIDES[left(look)]; int n = w.shape(x + l[0], y, z + l[2]); if (w.get(x + l[0], y, z + l[2]) == b && side(n) == side && (n & RIGHT) == 0) s |= RIGHT; }
            if (fits(w, x, y, z, b, s)) return new Placing.Plan(x, y, z, s, 8);
        }
        return null;
    }
    /** The side on the left of someone looking to a side. */
    private static int left(int look) { return switch (look) { case 2 -> 5; case 3 -> 4; case 4 -> 2; default -> 3; }; }
    /** The side on which the panel of a door is now. */
    public static int panel(int s) { int in = side(s) ^ 1, l = left(in); return (s & OPEN) == 0 ? side(s) : (s & RIGHT) == 0 ? l : l ^ 1; }

    // ---- form ----

    static float[][] boxes(int s) {
        int side = side(s); float a = 5 / 16f, b = 11 / 16f;
        return switch (kind(s)) {
            case TORCH -> side == 0 ? one(.4f, 0, .4f, .6f, .7f, .6f) : against(side, .3f, .35f, .65f, .2f, .85f);
            case LANTERN -> side == 0 ? one(a, 0, a, b, .7f, b) : one(a, .3f, a, b, 1, b);
            case DOOR -> against(panel(s), THICK, 0, 1, 0, 1);
            case LADDER -> against(side, 1 / 8f, 0, 1, 0, 1);
            case BED -> one(0, 0, 0, 1, 9 / 16f, 1);
            default -> one(0, 0, 0, 1, 1, 1);
        };
    }
    private static float[][] one(float... b) { return new float[][]{b}; }
    /** A box flat on a wall: how thick, from where to where along it, and from what height to what height. */
    private static float[][] against(int side, float thick, float from, float to, float low, float high) {
        return switch (side) { case 2 -> one(1 - thick, low, from, 1, high, to); case 3 -> one(0, low, from, thick, high, to); case 4 -> one(from, low, 1 - thick, to, high, 1); default -> one(from, low, 0, to, high, thick); };
    }
    /** Only a furnace fills its cell. A lit one is open at the front, so that its light gets out. */
    static boolean fills(int s, int side) { return kind(s) == Block.FURNACE && ((s & LIT) == 0 || side(s) != side); }
    /** 0 to 15 */
    public static int light(Block b, int s) { return b == Block.FURNACE && Shapes.fitting(s) && (s & LIT) != 0 ? FIRE : b.light; }
}
