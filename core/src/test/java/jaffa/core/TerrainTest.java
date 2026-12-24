package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class TerrainTest {
    private static World around(long seed, int x, int z) {
        Terrain t = new Terrain(seed); World w = new World(); for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) w.put(t.generate((x >> 4) + cx, (z >> 4) + cz)); return w;
    }
    @Test void crystalsGrowInCavesOnly() {
        World w = around(42, -88, 202); List<String> open = new ArrayList<>();
        for (int x = -108; x < -68; x++) for (int z = 182; z < 222; z++) for (int y = 127; y > 0 && w.get(x, y, z) == Block.AIR; y--) if (w.get(x, y - 1, z).name().endsWith("CRYSTAL")) open.add(x + "," + (y - 1) + "," + z);
        assertEquals(List.of(), open);
    }
    @Test void noSandHangsOverAir() {
        World w = around(2, 358, 61); int n = 0;
        for (int x = 338; x < 378; x++) for (int z = 41; z < 81; z++) for (int y = 1; y < 128; y++) if (w.get(x, y, z) == Block.SAND && w.get(x, y - 1, z) == Block.AIR) n++;
        assertEquals(0, n);
    }
    @Test void cavesDoNotOpenIntoTheSea() {
        World w = around(6, -823, -176); int n = 0;
        for (int x = -843; x < -803; x++) for (int z = -196; z < -156; z++) for (int y = 30; y <= Terrain.SEA; y++) if (w.get(x, y, z) == Block.WATER)
            for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (w.get(x + s[0], y, z + s[1]) == Block.AIR) n++;
        assertEquals(0, n);
    }
    @Test void openLandSlopesWithoutGaps() {
        for (String place : new String[]{"PLAINS", "DESERT", "SNOWY"}) {
            int all = 0; for (long seed : new long[]{42, 3, 7}) {
            Terrain t = new Terrain(seed); Landmark m = t.find(place, 0, 0); int X = m.x() >> 4, Z = m.z() >> 4, sloped = 0; World w = new World();
            for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) w.put(t.generate(X + i, Z + j));
            for (int x = X * 16 + 1; x < X * 16 + 79; x++) for (int z = Z * 16 + 1; z < Z * 16 + 79; z++) for (int y = Terrain.SEA; y < 120; y++) {
                int s = w.shape(x, y, z); if (!Shapes.ground(s)) continue; sloped++;
                assertTrue(w.get(x, y - 1, z).solid() && w.shape(x, y - 1, z) == 0, "hollow under " + x + "," + y + "," + z); Block over = w.get(x, y + 1, z); assertTrue(over == Block.AIR || over.shape == Block.Shape.CROSS, over + " over a slope");
                for (int[] d : new int[][]{{1, 0, 1, 0, 3, 2}, {0, 1, 2, 0, 3, 1}}) { // two slopes side by side share an edge
                    int q = w.shape(x + d[0], y, z + d[1]); if (Shapes.ground(q)) { assertEquals(Shapes.corner(s, d[2]), Shapes.corner(q, d[3])); assertEquals(Shapes.corner(s, d[4]), Shapes.corner(q, d[5])); }
                }
            }
            all += sloped; }
            assertTrue(all > 300, place + " has " + all);
        }
    }
}
