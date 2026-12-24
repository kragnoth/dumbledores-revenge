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
}
