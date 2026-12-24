package jaffa.core.dungeon;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** Dungeons under real land. Nothing here counts on a certain place, because the land may change. */
class LandTest {
    private static final int SEEDS = 40;

    @Test void theyFitUnderEveryLandmarkOfManyWorlds() {
        Map<Theme, int[]> found = new TreeMap<>();
        LongStream.range(0, SEEDS).parallel().forEach(seed -> {
            Terrain land = new Terrain(seed * 31 + 7);
            for (Landmark.Kind k : Landmark.Kind.values()) for (int[] from : new int[][]{{0, 0}, {2500, -1800}}) {
                Landmark m = land.find(k.name(), from[0], from[1]); if (m == null) continue;
                String at = "seed " + land.seed + " " + m; Dungeon d = assertDoesNotThrow(() -> Dungeon.under(land, m, 5, 1), at); Theme theme = Theme.under(k);
                if (theme == null || theme == Theme.UNDERCROFT || theme == Theme.ROOT_CELLAR) { assertNull(d, at); continue; }
                synchronized (found) { int[] n = found.computeIfAbsent(theme, t -> new int[3]); n[0]++; if (d != null) { n[1]++; n[2] += d.site().floors(); } }
                if (d == null) continue;
                for (Dungeon.Room r : d.rooms()) for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) {
                    int wx = m.x() - 30 + r.cx() * 12 + x, wz = m.z() - 30 + r.cz() * 12 + z, roof = d.site().ground() - 5 - 8 * (r.floor() - 1);
                    assertEquals(r, d.roomAt(wx, roof, wz), at); assertTrue(land.height(wx, wz) >= roof + 5, at + ": floor " + r.floor() + " is only " + (land.height(wx, wz) - roof) + " deep");
                }
                mouth(land, d, at);
            }
        });
        found.forEach((t, n) -> { System.out.printf(Locale.ROOT, "%s: %d places, %d dungeons, %.1f floors%n", t, n[0], n[1], n[2] / (double) Math.max(1, n[1])); assertTrue(n[1] >= n[0] * .8, t + " is refused too often: " + n[1] + " of " + n[0]); });
        assertEquals(6, found.size());
    }
    /** Open to the sky, with a way in from the land beside it. */
    private static void mouth(Terrain land, Dungeon d, String at) {
        int[] m = d.mouth(); int y = m[1]; boolean in = false;
        for (int x = m[0] - 3; x <= m[0] + 3; x++) for (int z = m[2] - 3; z <= m[2] + 3; z++) {
            boolean ours = d.at(x, y + 1, z) != null; int h = land.height(x, z);
            if (ours) for (int up = y + 1; up <= h + 1; up++) assertEquals(Block.AIR, d.at(x, up, z), at + ": something hangs over the mouth at " + up);
            else in |= h <= y + 1 && h >= y - 1 && (d.at(x + 1, y + 1, z) != null || d.at(x - 1, y + 1, z) != null || d.at(x, y + 1, z + 1) != null || d.at(x, y + 1, z - 1) != null);
        }
        assertTrue(in, at + ": no way in at height " + y);
    }

    @Test void inRealChunksOneWalksInAndNothingIsLeftHanging() {
        int tried = 0;
        for (long seed = 1; seed < 9; seed++) for (Landmark.Kind k : new Landmark.Kind[]{Landmark.Kind.OBSIDIAN_ALTAR, Landmark.Kind.CRATER_FIELD, Landmark.Kind.BLOOD_SHRINE}) {
            Terrain land = new Terrain(seed); Landmark m = land.find(k.name(), 0, 0); Dungeon d = m == null ? null : Dungeon.under(land, m, 3, 0); if (d == null) continue;
            World w = new World(); for (int cx = m.x() - 34 >> 4; cx <= m.x() + 34 >> 4; cx++) for (int cz = m.z() - 34 >> 4; cz <= m.z() + 34 >> 4; cz++) { Chunk c = land.generate(cx, cz); d.build(c); w.put(c); }
            tried++; int[] o = d.mouth(); String at = "seed " + seed + " " + m;
            // Down the stairs: every step of the winding stair can be stood on, one below the other.
            Body b = new Body(.6, 1.8); int steps = 0;
            for (int y = o[1]; y > d.site().ground() - 5; y--) { boolean step = false; for (int x = o[0] - 1; x <= o[0] + 1; x++) for (int z = o[2] - 1; z <= o[2] + 1; z++) if ((x != o[0] || z != o[2]) && w.get(x, y, z).solid()) { b.x = x + .5; b.y = y + 1; b.z = z + .5; step |= !b.collides(w); } assertTrue(step, at + ": no step at " + y); steps++; }
            assertTrue(steps >= 4, at); for (int y = o[1] + 1; y <= d.sky(); y++) for (int x = o[0] - 2; x <= o[0] + 2; x++) for (int z = o[2] - 2; z <= o[2] + 2; z++) assertEquals(Block.AIR, w.get(x, y, z), at);
        }
        assertTrue(tried > 12, "only " + tried);
    }

    /** In the land as it is really made: nothing liquid beside the open shaft, over it or in it, all the way down to the first floor. */
    @Test void noWaterOrLavaTouchesTheOpenShaft() {
        int[] tried = new int[Landmark.Kind.values().length];
        LongStream.range(0, 60).parallel().forEach(n -> {
            long seed = n * 13 + 1; Terrain land = new Terrain(seed);
            for (Landmark.Kind k : Landmark.Kind.values()) {
                Landmark m = land.find(k.name(), 0, 0); Dungeon d = m == null ? null : Dungeon.under(land, m, 5, 0); if (d == null) continue;
                int[] o = d.mouth(); World w = new World(); for (int cx = o[0] - 8 >> 4; cx <= o[0] + 8 >> 4; cx++) for (int cz = o[2] - 8 >> 4; cz <= o[2] + 8 >> 4; cz++) { Chunk c = land.generate(cx, cz); d.build(c); w.put(c); }
                synchronized (tried) { tried[k.ordinal()]++; }
                for (int x = o[0] - 6; x <= o[0] + 6; x++) for (int z = o[2] - 6; z <= o[2] + 6; z++) for (int y = d.site().ground() - 12; y <= d.sky(); y++) {
                    if (d.at(x, y, z) != Block.AIR || y <= d.site().ground() - 5 && d.roomAt(x, y, z) != d.rooms().getFirst()) continue;
                    for (int[] s : Funnels.SIDES) { Block b = w.get(x + s[0], y + s[1], z + s[2]); assertFalse(b.liquid(), "seed " + seed + " " + m + ": " + b + " beside the shaft at " + (x + s[0]) + " " + (y + s[1]) + " " + (z + s[2])); }
                }
            }
        });
        for (Landmark.Kind k : new Landmark.Kind[]{Landmark.Kind.CRATER_FIELD, Landmark.Kind.VOLCANO, Landmark.Kind.OIL_POOL, Landmark.Kind.BLOOD_SHRINE, Landmark.Kind.OBSIDIAN_ALTAR, Landmark.Kind.OIL_SEEP}) assertTrue(tried[k.ordinal()] >= 50, k + " only " + tried[k.ordinal()]);
    }

    @Test void eachIsWorkedOutOnce() {
        Terrain land = new Terrain(5); Dungeons all = new Dungeons(land, 5, m -> 2); Landmark m = land.find("VOLCANO", 0, 0); Dungeon d = all.under(m); assertNotNull(d); assertSame(d, all.under(new Landmark(m.kind(), m.x(), m.z(), m.ground(), m.seed()))); assertEquals(2, d.site().tier());
        assertNull(all.under(land.find("SEA_PAGODA", 0, 0)));
    }
}
