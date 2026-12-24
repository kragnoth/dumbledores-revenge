package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class TreeTest {
    private static World land(Terrain t, int x, int z, int r) { World w = new World(); for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) w.put(t.generate((x >> 4) + cx, (z >> 4) + cz)); return w; }
    private static final Biome[] WOODED = {Biome.PLAINS, Biome.FOREST, Biome.SWAMP, Biome.SNOWY, Biome.REDWOOD, Biome.JUNGLE, Biome.MAGIC_FOREST};

    @Test void allWoodHangsTogetherAndStandsOnTheGround() {
        for (long seed : new long[]{42, 3}) for (Biome b : WOODED) {
            Terrain t = new Terrain(seed); Landmark m = t.find(b.name(), 0, 0); int x0 = m.x() >> 4 << 4, z0 = m.z() >> 4 << 4; World w = land(t, x0, z0, 4); Set<Long> held = new HashSet<>(), all = new HashSet<>(); Deque<Long> todo = new ArrayDeque<>();
            for (int x = x0 - 64; x < x0 + 80; x++) for (int z = z0 - 64; z < z0 + 80; z++) for (int y = 1; y < Chunk.HEIGHT; y++) {
                int s = w.shape(x, y, z); if (!Shapes.grown(s)) continue; long k = Gears.key(x, y, z); all.add(k);
                if ((s & 1) != 0 && w.get(x, y - 1, z).solid() && !Shapes.grown(w.shape(x, y - 1, z)) && held.add(k)) todo.add(k);
            }
            while (!todo.isEmpty()) { long k = todo.poll(); for (int d = 0; d < 6; d++) { int[] o = Funnels.SIDES[d]; int x = Tree.kx(k) + o[0], y = Tree.ky(k) + o[1], z = Tree.kz(k) + o[2]; if ((w.shape(Tree.kx(k), Tree.ky(k), Tree.kz(k)) >> d & 1) != 0 && Shapes.grown(w.shape(x, y, z)) && (w.shape(x, y, z) >> (d ^ 1) & 1) != 0 && held.add(Gears.key(x, y, z))) todo.add(Gears.key(x, y, z)); } }
            assertTrue(all.size() > 60, b + " has " + all.size());
            // Trees that reach over the edge of the piece looked at do not count.
            all.removeAll(held); all.removeIf(k -> Tree.kx(k) < x0 - 48 || Tree.kx(k) >= x0 + 64 || Tree.kz(k) < z0 - 48 || Tree.kz(k) >= z0 + 64);
            assertTrue(all.isEmpty(), seed + " " + b + ": " + all.size() + " loose, first at " + all.stream().findFirst().map(k -> Tree.kx(k) + "," + Tree.ky(k) + "," + Tree.kz(k)).orElse(""));
        }
    }
    @Test void theSameTreesWhicheverChunkComesFirst() {
        Terrain a = new Terrain(9), b = new Terrain(9); Landmark m = a.find("JUNGLE", 0, 0); int cx = m.x() >> 4, cz = m.z() >> 4; Map<Long, Chunk> first = new HashMap<>();
        for (int i = 0; i < 36; i++) { Chunk c = a.generate(cx + i % 6, cz + i / 6); first.put(Chunk.key(c.cx, c.cz), c); }
        for (int i = 35; i >= 0; i--) { Chunk c = b.generate(cx + i % 6, cz + i / 6), o = first.get(Chunk.key(c.cx, c.cz)); assertArrayEquals(o.blocks, c.blocks); int[] p = o.packed(), q = c.packed(); Arrays.sort(p); Arrays.sort(q); assertArrayEquals(p, q); }
    }
    private static int grown(int width, int arms) { return Shapes.NATURAL | Shapes.POST | width / 2 - 1 << 6 | arms; }
    /** A trunk of five with a limb at the third cell, a player's log on top and leaves around. */
    private static World small() {
        World w = new World(); w.put(new Chunk(0, 0)); w.set(5, 10, 5, Block.DIRT);
        for (int y = 11; y <= 15; y++) w.set(5, y, 5, Block.LOG, grown(12, y == 15 ? 1 : y == 13 ? 3 | 4 : 3));
        w.set(6, 13, 5, Block.LOG, grown(8, 8)); w.set(5, 16, 5, Block.LOG); w.set(7, 13, 5, Block.LEAVES); w.set(5, 15, 6, Block.LEAVES); w.set(5, 15, 7, Block.LEAVES, Shapes.PLACED); return w;
    }
    private static List<Felling.Part> dig(World w, int x, int y, int z) { int s = w.shape(x, y, z); w.set(x, y, z, Block.AIR); return Felling.cut(w, Map.of(Gears.key(x, y, z), s), w::set); }
    @Test void aCutTakesOnlyWhatItHeld() {
        World w = small(); List<Felling.Part> p = dig(w, 5, 12, 5); assertEquals(1, p.size()); assertTrue(p.get(0).trunk()); assertEquals(4, p.get(0).wood().size(), "three of trunk and the limb, not the log on top");
        assertEquals(Set.of(Gears.key(7, 13, 5), Gears.key(5, 15, 6)), new HashSet<>(p.get(0).leaves()), "a leaf that was put there stays"); assertEquals(0, w.shape(5, 11, 5) & 2, "the stump lets go");
        w = small(); p = dig(w, 6, 13, 5); assertEquals(0, p.size()); assertEquals(0, w.shape(5, 13, 5) & 4);
        w = small(); p = dig(w, 5, 14, 5); assertEquals(1, p.get(0).wood().size());
        w = small(); w.set(5, 10, 5, Block.AIR); p = dig(w, 5, 12, 5); assertEquals(1, p.size(), "without ground the bigger part stays"); assertEquals(1, p.get(0).wood().size());
        w = small(); p = dig(w, 5, 11, 5); assertEquals(5, p.get(0).wood().size(), "cut at the foot, all of it comes down");
    }
    @Test void forgottenTreesGrowBackTheSame() {
        for (String place : new String[]{"FOREST", "JUNGLE"}) {
            Terrain a = new Terrain(5), b = new Terrain(5); Landmark m = a.find(place, 0, 0); int cx = m.x() >> 4, cz = m.z() >> 4; List<Chunk> first = new ArrayList<>();
            java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean(); Thread forgets = new Thread(() -> { while (!done.get()) { b.trees.clear(); Thread.onSpinWait(); } }); forgets.start();
            try { for (int i = 0; i < 16; i++) assertArrayEquals(a.generate(cx + i % 4, cz + i / 4).blocks, b.generate(cx + i % 4, cz + i / 4).blocks, place + " " + i); } finally { done.set(true); }
        }
    }
}
