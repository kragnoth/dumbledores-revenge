package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Looks for seams in generated land, at places where the play test found them. */
class LandTest {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static World around(Terrain t, int x, int z, int chunks) {
        World w = new World(); for (int cx = (x >> 4) - chunks; cx <= (x >> 4) + chunks; cx++) for (int cz = (z >> 4) - chunks; cz <= (z >> 4) + chunks; cz++) w.put(t.generate(cx, cz));
        return w;
    }
    /** Still water with nothing beside it, as x,y,z. */
    private static List<String> openWater(World w, int x, int z, int reach, int low, int high) {
        List<String> out = new ArrayList<>();
        for (int bx = x - reach; bx <= x + reach; bx++) for (int bz = z - reach; bz <= z + reach; bz++) for (int y = low; y <= high; y++) if (w.get(bx, y, bz) == Block.WATER)
            for (int[] s : SIDES) if (w.get(bx + s[0], y, bz + s[1]) == Block.AIR) out.add(bx + "," + y + "," + bz);
        return out;
    }

    @Test void theSeaDoesNotStandUprightAroundACrater() {
        for (long seed : new long[]{1, 3, 5, 6, 7, 42}) {
            Terrain t = new Terrain(seed); Landmark m = t.find("CRATER_FIELD", 0, 0);
            assertEquals(List.of(), openWater(around(t, m.x(), m.z(), 6), m.x(), m.z(), 82, Terrain.SEA - 20, Terrain.SEA), "seed " + seed);
        }
    }
    @Test void aCraterOnDryLandStaysDry() {
        Terrain t = new Terrain(2); Landmark m = t.find("CRATER_FIELD", 0, 0); World w = around(t, m.x(), m.z(), 1);
        for (int y = t.height(m.x() + 8, m.z()) + 1; y < Chunk.HEIGHT; y++) assertFalse(w.get(m.x() + 8, y, m.z()).liquid());
    }
    @Test void thePondOnASlimeIslandHasABank() {
        for (int[] at : new int[][]{{4, -218, -233}, {6, -142, 368}}) {
            Terrain t = new Terrain(at[0]); Landmark m = t.at(at[1], 101, at[2]); assertEquals(Landmark.Kind.SLIME_ISLAND, m.kind());
            assertEquals(List.of(), openWater(around(t, m.x(), m.z(), 2), m.x(), m.z(), 18, 95, 105), "seed " + at[0]);
        }
    }
    @Test void swampVinesHangFromSomething() { vines(0, 130); }
    @Test void jungleVinesHangFromSomething() { vines(-502, 527); }
    private static void vines(int mx, int mz) {
        Terrain t = new Terrain(42); World w = around(t, mx, mz, 5); List<String> loose = new ArrayList<>();
        for (int x = mx - 70; x < mx + 70; x++) for (int z = mz - 70; z < mz + 70; z++) for (int y = Terrain.SEA; y < 110; y++) if (w.get(x, y, z) == Block.VINES) {
            boolean held = w.get(x, y + 1, z) == Block.VINES || w.get(x, y + 1, z).solid(); for (int[] s : SIDES) held |= w.get(x + s[0], y, z + s[1]).solid();
            if (!held) loose.add(x + "," + y + "," + z);
        }
        assertEquals(List.of(), loose);
    }
}
