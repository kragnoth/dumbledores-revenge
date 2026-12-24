package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class FarmingTest {
    @Test void waterReachesFiveRowsAndNoFurther() {
        World w = new World(); w.put(new Chunk(0, 0)); w.set(1, 20, 8, Block.WATER); assertTrue(Farming.damp(w, 6, 20, 8)); assertTrue(Farming.damp(w, 6, 21, 8), "from one below"); assertFalse(Farming.damp(w, 7, 20, 8)); assertFalse(Farming.damp(w, 2, 19, 8), "not from above");
    }
    @Test void cropsNeedLightAndLikeTheirClimate() {
        World w = new World(); w.put(new Chunk(0, 0)); assertTrue(Farming.lit(w, 8, 20, 8)); w.set(8, 30, 8, Block.LEAVES); assertTrue(Farming.lit(w, 8, 20, 8)); w.set(8, 31, 8, Block.STONE); assertFalse(Farming.lit(w, 8, 20, 8)); w.set(10, 21, 8, Block.FIRE_CRYSTAL); assertTrue(Farming.lit(w, 8, 20, 8));
        assertTrue(Farming.pace(Block.WHEAT_CROP, Biome.PLAINS, true) < Farming.pace(Block.BARLEY_CROP, Biome.PLAINS, true)); assertTrue(Farming.pace(Block.WHEAT_CROP, Biome.SNOWY, true) > Farming.pace(Block.BARLEY_CROP, Biome.SNOWY, true)); assertTrue(Farming.pace(Block.WHEAT_CROP, Biome.PLAINS, false) > Farming.pace(Block.BARLEY_CROP, Biome.PLAINS, false));
    }
    @Test void grainGrowsWildButSparsely() {
        Terrain t = new Terrain(42); Map<Biome, int[]> seen = new EnumMap<>(Biome.class);
        for (int i = 0; i < 900; i++) { Chunk c = t.generate(i % 30 * 7 - 100, i / 30 * 7 - 100); int[] n = seen.computeIfAbsent(Biome.of(c.biomes[136]), k -> new int[3]); n[2]++; for (byte b : c.blocks) if (Block.of(b) == Block.WHEAT_CROP) n[0]++; else if (Block.of(b) == Block.BARLEY_CROP) n[1]++; }
        StringBuilder s = new StringBuilder(); seen.forEach((b, n) -> s.append(b + " " + Arrays.toString(n) + "  ")); System.out.println("WILD " + s);
        int[] p = seen.get(Biome.PLAINS); assertTrue(p[0] > 0 && p[1] > 0, s.toString()); assertTrue((p[0] + p[1]) / (double) p[2] < 8, "sparse: " + s); for (Biome b : new Biome[]{Biome.DESERT, Biome.OCEAN}) if (seen.containsKey(b)) assertTrue(seen.get(b)[0] + seen.get(b)[1] < seen.get(b)[2], s.toString());
    }
}
