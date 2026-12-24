package jaffa.core;

import java.util.*;

/**
 * Water and lava that run. A cell looks at its neighbours to decide what it should hold, so streams spread when a way opens and
 * drain when their spring is gone. Only cells near a change are looked at; the sea as generated costs nothing.
 */
public final class Fluids {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int WATER_TICKS = 4, LAVA_TICKS = 14, AT_ONCE = 900;

    public interface Out { void set(int x, int y, int z, Block b); }

    private final World world; private final Out out;
    private Set<Long> water = new LinkedHashSet<>(), lava = new LinkedHashSet<>();

    public Fluids(World world, Out out) { this.world = world; this.out = out; }

    /** Call after any block changed. */
    public void touched(int x, int y, int z) {
        boolean w = false, l = false;
        for (int i = 0; i < 7; i++) { Block f = at(x, y, z, i).fluid(); w |= f == Block.WATER; l |= f == Block.LAVA; }
        for (int i = 0; i < 7; i++) { long k = Gears.key(x + dx(i), y + dy(i), z + dz(i)); if (w) water.add(k); if (l) lava.add(k); }
    }
    private static int dx(int i) { return i == 1 ? 1 : i == 2 ? -1 : 0; }
    private static int dy(int i) { return i == 3 ? 1 : i == 4 ? -1 : 0; }
    private static int dz(int i) { return i == 5 ? 1 : i == 6 ? -1 : 0; }
    private Block at(int x, int y, int z, int i) { return world.get(x + dx(i), y + dy(i), z + dz(i)); }

    public void tick(int ticks) {
        if (ticks % WATER_TICKS == 0 && !water.isEmpty()) water = round(water, Block.WATER);
        if (ticks % LAVA_TICKS == 0 && !lava.isEmpty()) lava = round(lava, Block.LAVA);
    }
    /** Works off the waiting cells; what they set in motion waits for the next round. Returns the new queue. */
    private Set<Long> round(Set<Long> now, Block kind) {
        if (kind == Block.WATER) water = new LinkedHashSet<>(); else lava = new LinkedHashSet<>();
        Set<Long> next = kind == Block.WATER ? water : lava; int n = 0;
        for (long k : now) { if (n++ < AT_ONCE) update((int) (k >> 38), (int) (k << 52 >> 52), (int) (k << 26 >> 38), kind); else next.add(k); }
        return next;
    }

    private void update(int x, int y, int z, Block kind) {
        if (y < 1 || y >= Chunk.HEIGHT || world.chunkAt(x, z) == null) return;
        Block b = world.get(x, y, z), f = b.fluid();
        if (kind == Block.WATER && f == Block.LAVA) {
            for (int i = 1; i < 7; i++) if (i != 4 && at(x, y, z, i).fluid() == Block.WATER) { out.set(x, y, z, b == Block.LAVA ? Block.OBSIDIAN : Block.COBBLESTONE); return; }
            return;
        }
        if (kind == Block.LAVA && f == Block.WATER) { if (world.get(x, y + 1, z).fluid() == Block.LAVA) out.set(x, y, z, Block.STONE); return; }
        if (b.solid() || b == kind || b.liquid() && f != kind) return;
        Block want = wanted(x, y, z, kind);
        if (want == Block.AIR ? f == kind : want != b) out.set(x, y, z, want);
    }

    private Block wanted(int x, int y, int z, Block kind) {
        if (world.get(x, y + 1, z).fluid() == kind) return Block.flow(kind, 0);
        int best = 0, springs = 0; Block below = world.get(x, y - 1, z);
        for (int[] s : SIDES) {
            Block b = world.get(x + s[0], y, z + s[1]); if (b.fluid() != kind) continue;
            Block under = world.get(x + s[0], y - 1, z + s[1]);
            // What can fall does not spread, except on the level surface of a lake.
            if (!(under.solid() || b == kind && under.fluid() == kind)) continue;
            best = Math.max(best, b.level() - 1); if (b == kind) springs++;
        }
        if (kind == Block.WATER && springs >= 2 && (below.solid() || below == Block.WATER)) return Block.WATER;
        return best > 0 ? Block.flow(kind, best) : Block.AIR;
    }

    /** Which way the liquid here carries things: x and z, about length 1, or zero where it stands still. */
    public static double[] current(World w, int x, int y, int z) {
        Block b = w.get(x, y, z), f = b.fluid(); double cx = 0, cz = 0;
        if (f == Block.AIR) return new double[2];
        for (int[] s : SIDES) {
            Block n = w.get(x + s[0], y, z + s[1]); double fall = 0;
            if (n.fluid() == f) fall = b.level() - n.level(); else if (!n.solid() && w.get(x + s[0], y - 1, z + s[1]).fluid() == f) fall = b.level();
            cx += s[0] * fall; cz += s[1] * fall;
        }
        double len = Math.hypot(cx, cz);
        return len < .01 ? new double[2] : new double[]{cx / len, cz / len};
    }
}
