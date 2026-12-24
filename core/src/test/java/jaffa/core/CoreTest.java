package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CoreTest {
    private static World flat() {
        World w = new World();
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) {
            Chunk c = new Chunk(cx, cz);
            for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) c.set(x, 10, z, Block.STONE);
            w.put(c);
        }
        return w;
    }

    @Test void sameSeedGivesTheSameChunkInAnyOrder() {
        Terrain a = new Terrain(42), b = new Terrain(42);
        b.generate(9, 9); b.generate(-3, 2);
        assertArrayEquals(a.generate(-3, 2).blocks, b.generate(-3, 2).blocks);
        assertFalse(Arrays.equals(a.generate(-3, 2).blocks, new Terrain(43).generate(-3, 2).blocks));
    }

    @Test void landHasEverythingTheFirstVersionPromises() {
        for (long seed : new long[]{1, 42, 2012}) {
            Terrain t = new Terrain(seed); Set<Block> seen = EnumSet.noneOf(Block.class); int caves = 0, low = 999, high = 0;
            for (int cx = -12; cx < 12; cx++) for (int cz = -12; cz < 12; cz++) {
                Chunk c = t.generate(cx, cz);
                for (byte id : c.blocks) seen.add(Block.of(id));
                for (int y = 5; y < 35; y++) if (c.get(8, y, 8) == Block.AIR) caves++;
                int h = t.height(cx * 16, cz * 16); low = Math.min(low, h); high = Math.max(high, h);
            }
            assertTrue(seen.containsAll(EnumSet.of(Block.GRASS, Block.DIRT, Block.STONE, Block.SAND, Block.WATER, Block.LOG, Block.LEAVES, Block.COAL_ORE, Block.IRON_ORE, Block.BEDROCK)), seed + ": " + seen);
            assertTrue(caves > 50, seed + " caves " + caves);
            assertTrue(low < Terrain.SEA && high > Terrain.SEA + 12, seed + " heights " + low + ".." + high);
        }
    }

    @Test void treesAreWholeAcrossChunkBorders() {
        Terrain t = new Terrain(42); World w = new World();
        for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) w.put(t.generate(cx, cz));
        int trunks = 0;
        for (int x = -64; x < 64; x++) for (int z = -64; z < 64; z++) for (int y = 1; y < 126; y++)
            if (w.get(x, y, z) == Block.LOG && t.biome(x, z) == Biome.PLAINS && (w.shape(x, y, z) & 63) == 1 && w.get(x, y - 1, z) == Block.LOG) { // the top of a trunk or limb
                trunks++;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) assertTrue(w.get(x + d[0], y, z + d[1]) != Block.AIR || w.get(x, y + 1, z).leafy(), "bare trunk at " + x + "," + y + "," + z);
            }
        assertTrue(trunks > 10, "only " + trunks);
    }

    @Test void bodyLandsAndDoesNotPassThroughWallsAtAnySpeed() {
        World w = flat(); Body b = new Body(.6, 1.8); b.x = b.z = .5; b.y = 100; b.vy = -500;
        b.move(w, .5);
        assertEquals(11, b.y, 1e-6); assertTrue(b.onGround);
        for (int y = 11; y < 14; y++) for (int z = -3; z < 4; z++) w.set(5, y, z, Block.STONE);
        b.vx = 400; b.vy = 0; b.move(w, .1);
        assertEquals(4.7, b.x, 1e-3); assertFalse(b.collides(w));
        b.vx = -3; b.move(w, .1); assertTrue(b.x < 4.5);
    }

    @Test void raycastReportsTheFaceThatWasHit() {
        World w = flat();
        assertEquals(new World.Hit(0, 10, 0, 0, 1, 0), w.raycast(.5, 12.6, .5, 0, -1, 0, 5));
        w.set(-4, 12, 0, Block.DIRT);
        assertEquals(new World.Hit(-4, 12, 0, 1, 0, 0, -3, 12.6, .5), w.raycast(.5, 12.6, .5, -1, 0, 0, 5));
        assertNull(w.raycast(.5, 12.6, .5, -1, 0, 0, 2)); assertNull(w.raycast(.5, 12.6, .5, 0, 1, 0, 5));
    }

    @Test void everyPlaceCanBeVisitedAndContainsWhatItShould() {
        Map<Landmark.Kind, Block> sign = new EnumMap<>(Map.of(Landmark.Kind.OIL_GEYSER, Block.OIL, Landmark.Kind.SEA_PAGODA, Block.ROOF_TILE, Landmark.Kind.GIANT_TREE_ISLAND, Block.LOG, Landmark.Kind.VOLCANO, Block.LAVA,
            Landmark.Kind.CRATER_FIELD, Block.METEOR, Landmark.Kind.OIL_SEEP, Block.OIL, Landmark.Kind.OIL_POOL, Block.OIL, Landmark.Kind.OBSIDIAN_ALTAR, Block.OBSIDIAN, Landmark.Kind.BLOOD_SHRINE, Block.BLOOD, Landmark.Kind.SLIME_ISLAND, Block.SLIMY_GRASS));
        for (long seed : new long[]{1, 42, 2012}) {
            Terrain t = new Terrain(seed);
            for (Biome b : Biome.values()) { Landmark m = t.find(b.name(), 0, 0); assertNotNull(m, seed + " has no " + b); assertEquals(b, t.biome(m.x(), m.z())); }
            for (Landmark.Kind k : Landmark.Kind.values()) {
                Landmark m = t.find(k.name(), 0, 0); assertNotNull(m, seed + " has no " + k); assertEquals(k, m.kind());
                int found = 0;
                for (int cx = m.x() - 8 >> 4; cx <= m.x() + 8 >> 4; cx++) for (int cz = m.z() - 8 >> 4; cz <= m.z() + 8 >> 4; cz++) for (byte id : t.generate(cx, cz).blocks) if (Block.of(id) == sign.get(k)) found++;
                assertTrue(found > 0, seed + ": " + k + " at " + m.x() + "," + m.z() + " is missing its " + sign.get(k));
            }
        }
    }

    /** Oil and roofs are only made by landmarks, so a cut-off one would show as a count that depends on where chunks start. */
    @Test void geyserIsWholeAndStandsInTheSea() {
        Terrain t = new Terrain(42); Landmark m = t.find("OIL_GEYSER", 77, 285); World w = new World();
        for (int cx = m.x() - 40 >> 4; cx <= m.x() + 40 >> 4; cx++) for (int cz = m.z() - 40 >> 4; cz <= m.z() + 40 >> 4; cz++) w.put(t.generate(cx, cz));
        for (int y = 20; y <= Terrain.SEA + 32; y++) assertEquals(Block.OIL, w.get(m.x(), y, m.z()), "column broken at " + y);
        assertEquals(Block.WATER, w.get(m.x() + 12, Terrain.SEA - 1, m.z() + 5));
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) assertEquals(Math.hypot(dx, dz) <= 3, w.get(m.x() + dx, Terrain.SEA + 3, m.z() + dz) == Block.OIL);
    }

    @Test void nothingFloatsThatNeedsGround() {
        Terrain t = new Terrain(42);
        for (Biome b : Biome.values()) {
            Landmark m = t.find(b.name(), 0, 0);
            for (int i = 0; i < 9; i++) {
                Chunk c = t.generate((m.x() >> 4) + i % 3, (m.z() >> 4) + i / 3);
                for (int y = 1; y < Chunk.HEIGHT; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                    assertTrue(c.get(x, y, z).standsOn(c.get(x, y - 1, z)), b + ": " + c.get(x, y, z) + " on " + c.get(x, y - 1, z) + " at " + (c.cx * 16 + x) + "," + y + "," + (c.cz * 16 + z));
            }
        }
    }
}
