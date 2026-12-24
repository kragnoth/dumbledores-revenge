package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class RuinsTest {
    private static World around(Terrain t, Ruins.Site s, int more) {
        World w = new World(); for (int cx = (s.x >> 4) - more; cx <= (s.x + s.wide - 1 >> 4) + more; cx++) for (int cz = (s.z >> 4) - more; cz <= (s.z + s.deep - 1 >> 4) + more; cz++) w.put(t.generate(cx, cz));
        return w;
    }

    @Test void everyWorldHasAMillNearTheStart() {
        for (long seed = 0; seed < 60; seed++) {
            Terrain t = new Terrain(seed * 7919 + 3); Ruins.Site m = t.ruins.mill(); String at = "seed " + t.seed + " at " + m.x + ", " + m.z; double way = Math.hypot(m.x, m.z);
            assertTrue(way >= 100 && way <= 300, at); assertFalse(t.wet(m.x, m.z), at); assertNull(t.at(m.x + 4, m.y, m.z + 5), at);
            for (int i = 0; i <= 20; i++) assertTrue(t.height(m.x * i / 20, m.z * i / 20) >= Terrain.SEA - 3, at + " lies behind deep water");
        }
    }
    @Test void theMillTurnsOnceTheShaftIsPutIn() {
        for (long seed : new long[]{1, 42, 7920}) {
            Terrain t = new Terrain(seed); Ruins.Site m = t.ruins.mill(); World w = around(t, m, 0); Gears g = new Gears(); int parts = 0;
            for (Chunk c : w.chunks.values()) for (Gears.Part p : t.ruins.parts(c.cx, c.cz)) { parts++; assertEquals(p.kind, w.get(p.x, p.y, p.z)); if (p.kind == Block.WATER_WHEEL) assertEquals(Gears.flow(w, p.x, p.y, p.z, p.axis), p.drive); assertTrue(g.add(p)); }
            assertEquals(10, parts); assertEquals(2, g.all().stream().filter(p -> p.kind == Block.CRUSHING_WHEEL && p.speed == 0).count());
            assertEquals(Block.AIR, w.get(m.x + 3, m.y + 1, m.z + 4)); assertTrue(g.add(new Gears.Part(m.x + 3, m.y + 1, m.z + 4, Block.SHAFT, 2)));
            assertEquals(2, g.all().stream().filter(p -> p.kind == Block.CRUSHING_WHEEL && p.speed != 0).count());
            assertEquals(Block.CHEST, w.get(m.x + 1, m.y + 1, m.z + 9)); for (int y = 1; y < 3; y++) assertEquals(Block.AIR, w.get(m.x + 6, m.y + y, m.z + 10)); // the way in
        }
    }
    @Test void aChunkIsTheSameWhicheverIsMadeFirst() {
        for (long seed : new long[]{1, 42}) {
            Ruins.Site m = new Terrain(seed).ruins.mill(); World w = around(new Terrain(seed), m, 1); List<Chunk> back = new ArrayList<>(w.chunks.values()); Collections.shuffle(back, new Random(seed)); Terrain other = new Terrain(seed);
            for (Chunk c : back) same(c, other.generate(c.cx, c.cz));
        }
    }
    /** Land beside a ruin that is left out is as it was before there were ruins, and a ruin is there as a whole or not at all. */
    @Test void aRuinKeepsClearOfOlderLand() {
        Ruins.Site m = new Terrain(42).ruins.mill();
        for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 2}}) { long old = Chunk.key((m.x >> 4) + d[0], (m.z >> 4) + d[1]); assertNull(new Terrain(42, k -> k == old ? 3 : Terrain.VERSION).ruins.mill()); }
        long far = Chunk.key((m.x >> 4) + 9, m.z >> 4); assertNotNull(new Terrain(42, k -> k == far ? 3 : Terrain.VERSION).ruins.mill());
    }
    private static void same(Chunk a, Chunk b) { assertArrayEquals(a.blocks, b.blocks, a.cx + ", " + a.cz); assertArrayEquals(a.biomes, b.biomes); assertArrayEquals(a.packed(), b.packed()); }
}
