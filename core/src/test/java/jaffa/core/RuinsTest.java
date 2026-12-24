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
    /** One of each name near the start, over some worlds. */
    private static Map<String, Map.Entry<Terrain, Ruins.Site>> each() {
        Map<String, Map.Entry<Terrain, Ruins.Site>> out = new TreeMap<>();
        for (long seed = 1; seed <= 4; seed++) { Terrain t = new Terrain(seed); for (Ruins.Site s : t.ruins.in(-1200, -1200, 1200, 1200, 0)) out.putIfAbsent(s.ruin.name(), Map.entry(t, s)); }
        return out;
    }
    @Test void everyKindOfRuinStandsSomewhere() { assertEquals(jaffa.core.ruins.RuinSet.standard().all().stream().map(r -> r.name()).collect(java.util.stream.Collectors.toCollection(TreeSet::new)), each().keySet()); }
    @Test void aChunkIsTheSameWhicheverIsMadeFirst() {
        for (var e : each().values()) {
            World w = around(new Terrain(e.getKey().seed), e.getValue(), 1); List<Chunk> back = new ArrayList<>(w.chunks.values()); Collections.shuffle(back, new Random(5)); Terrain other = new Terrain(e.getKey().seed);
            for (Chunk c : back) same(c, other.generate(c.cx, c.cz));
        }
    }
    @Test void nothingHangsInTheAirAndNoTreeGrowsThroughARoof() {
        for (long seed = 1; seed <= 3; seed++) { Terrain t = new Terrain(seed); for (Ruins.Site s : t.ruins.in(-500, -500, 500, 500, 0)) {
            World w = around(t, s, 0); String at = s.ruin.name() + " at " + s.x + ", " + s.y + ", " + s.z + ", seed " + seed; int low = s.y - 16, high = s.y + 24; Set<Long> firm = new HashSet<>(), held = new HashSet<>(); Deque<int[]> todo = new ArrayDeque<>();
            for (int x = s.x; x < s.x + s.wide; x++) for (int z = s.z; z < s.z + s.deep; z++) for (int y = low; y <= high; y++) {
                Block b = w.get(x, y, z); assertFalse(b.leafy() || b == Block.CACTUS, at); if (!b.solid()) continue;
                firm.add(Gears.key(x, y, z)); boolean edge = x == s.x || z == s.z || x == s.x + s.wide - 1 || z == s.z + s.deep - 1; if (y == low || edge && y < t.height(x, z)) { held.add(Gears.key(x, y, z)); todo.add(new int[]{x, y, z}); }
            }
            for (int[] p; (p = todo.poll()) != null; ) for (int[] d : Funnels.SIDES) { int[] n = {p[0] + d[0], p[1] + d[1], p[2] + d[2]}; long k = Gears.key(n[0], n[1], n[2]); if (firm.contains(k) && held.add(k)) todo.add(n); }
            firm.removeAll(held); assertEquals(0, firm.size(), at + ": " + firm.stream().limit(5).map(k -> Tree.kx(k) - s.x + " " + (Tree.ky(k) - s.y) + " " + (Tree.kz(k) - s.z) + " " + w.get(Tree.kx(k), Tree.ky(k), Tree.kz(k))).toList());
        } }
    }
    @Test void theSameKindNeverStandsInTwoPlotsSideBySide() {
        List<Ruins.Site> all = new Terrain(1).ruins.in(-1500, -1500, 1500, 1500, 0);
        for (Ruins.Site a : all) for (Ruins.Site b : all) if (a != b && !a.ruin.name().equals("old_bridge") && a.ruin == b.ruin) assertTrue(Math.max(Math.abs(Math.floorDiv(a.x, 80) - Math.floorDiv(b.x, 80)), Math.abs(Math.floorDiv(a.z, 80) - Math.floorDiv(b.z, 80))) > 1, a.ruin.name() + " at " + a.x + ", " + a.z);
    }
    /** Land beside a ruin that is left out is as it was before there were ruins, and a ruin is there as a whole or not at all. */
    @Test void aRuinKeepsClearOfOlderLand() {
        Ruins.Site m = new Terrain(42).ruins.mill();
        for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 2}}) { long old = Chunk.key((m.x >> 4) + d[0], (m.z >> 4) + d[1]); assertNull(new Terrain(42, k -> k == old ? 3 : Terrain.VERSION).ruins.mill()); }
        long far = Chunk.key((m.x >> 4) + 9, m.z >> 4); assertNotNull(new Terrain(42, k -> k == far ? 3 : Terrain.VERSION).ruins.mill());
        for (var e : each().values()) {
            Ruins.Site s = e.getValue(); long seam = Chunk.key(s.x + s.wide - 1 >> 4, s.z >> 4); Terrain t = new Terrain(e.getKey().seed, k -> k == seam ? 3 : Terrain.VERSION); assertEquals(List.of(), t.ruins.in(s.x, s.z, s.x + s.wide - 1, s.z + s.deep - 1, 0), s.ruin.name());
        }
    }
    private static void same(Chunk a, Chunk b) { assertArrayEquals(a.blocks, b.blocks, a.cx + ", " + a.cz); assertArrayEquals(a.biomes, b.biomes); assertArrayEquals(a.packed(), b.packed()); }
}
