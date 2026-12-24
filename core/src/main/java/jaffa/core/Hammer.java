package jaffa.core;

import java.util.*;
import java.util.function.LongPredicate;

/** A hammer breaks rock three by three. Client and server both ask here which blocks and how long. */
public final class Hammer {
    /** So many times what a pickaxe of the same make needs for the slowest of them. */
    public static final int TIMES = 3;
    private Hammer() {}

    /** Natural and built rock. Not a furnace, which has things in it, and not obsidian. */
    public static boolean crushes(Block b) { Digging.Matter m = Digging.matter(b); return b != Block.FURNACE && b.breakable() && (m == Digging.Matter.ROCK || m == Digging.Matter.HARD_ROCK); }
    public static boolean is(int item) { return Items.tool(item) == Items.Tool.HAMMER; }
    /** The struck block first, then what it takes along of the eight around it. @param axis the way of the blow: 0 x, 1 y, 2 z */
    public static List<int[]> cells(World w, int x, int y, int z, int axis) {
        List<int[]> out = new ArrayList<>(); if (!crushes(w.get(x, y, z))) return out; out.add(new int[]{x, y, z});
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (a != 0 || b != 0) { int[] c = around(x, y, z, axis, a, b); if (crushes(w.get(c[0], c[1], c[2]))) out.add(c); }
        return out;
    }
    public static int[] around(int x, int y, int z, int axis, int a, int b) { return axis == 0 ? new int[]{x, y + a, z + b} : axis == 1 ? new int[]{x + a, y, z + b} : new int[]{x + a, y + b, z}; }
    /** Blows for all of them together. @param fresh cells that were laid a moment ago and come off easily */
    public static int blows(World w, List<int[]> cells, int item, LongPredicate fresh) {
        int most = 0; for (int[] c : cells) most = Math.max(most, fresh.test(Gears.key(c[0], c[1], c[2])) ? 1 : Digging.swings(w.get(c[0], c[1], c[2]), Items.Tool.PICKAXE, Items.tier(item)));
        return most * TIMES;
    }
}
