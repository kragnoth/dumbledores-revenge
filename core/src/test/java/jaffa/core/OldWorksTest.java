package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.dungeon.*;
import jaffa.core.loot.Gear.Base;
import java.util.*;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** The seep near home with the works under it, in the land as it is really made. */
class OldWorksTest {
    private static final int X0 = 272 - 48 >> 4, X1 = 272 + 48 >> 4, Z0 = -7 - 48 >> 4, Z1 = -7 + 48 >> 4;
    private static World land(Terrain t) { World w = new World(); for (int cz = Z0; cz <= Z1; cz++) for (int cx = X0; cx <= X1; cx++) w.put(t.generate(cx, cz)); return w; }

    @Test void everyWorldHasThemAndTheyLookTheSameWhicheverChunkIsMadeFirst() {
        LongStream.range(0, 24).parallel().forEach(n -> {
            long seed = n * 131 + 5; String at = "seed " + seed; Terrain t = new Terrain(seed), back = new Terrain(seed); World w = land(t); Dungeon d = t.works.dungeon(); assertNotNull(d, at); assertEquals(3, d.site().floors(), at);
            for (int cz = Z1; cz >= Z0; cz--) for (int cx = X1; cx >= X0; cx--) { Chunk a = w.chunk(cx, cz), b = back.generate(cx, cz); assertArrayEquals(a.blocks, b.blocks, at); assertEquals(a.shapes, b.shapes, at); }
            // Oil lies in the ground like in a bowl.
            int oil = 0;
            for (int x = 272 - 16; x <= 272 + 16; x++) for (int z = -7 - 16; z <= -7 + 16; z++) {
                int h = t.height(x, z); if (w.get(x, h, z) != Block.OIL) continue; oil++;
                for (int[] s : Funnels.SIDES) { Block b = w.get(x + s[0], h + s[1], z + s[2]); assertTrue(s[1] > 0 ? b == Block.AIR : b.solid() || b == Block.OIL, at + ": " + b + " beside oil at " + x + " " + z); }
            }
            assertTrue(oil >= 8 && oil < 90, at + " oil " + oil);
            for (int[] p : t.works.lid()) { assertEquals(Block.PLANKS, w.get(p[0], p[1], p[2]), at); assertEquals(Block.AIR, w.get(p[0], p[1] + 1, p[2]), at); }
            // Every machine is a part and a block; three wheels, three shafts and the hatch answer to a hand.
            int[] marks = new int[4]; Set<Long> cells = new HashSet<>(); Gears g = new Gears();
            for (int cz = Z0; cz <= Z1; cz++) for (int cx = X0; cx <= X1; cx++) for (Gears.Part p : t.works.parts(cx, cz)) { assertEquals(p.kind, w.get(p.x, p.y, p.z), at); assertTrue(cells.add(Gears.key(p.x, p.y, p.z)), at); marks[p.item]++; assertTrue(g.add(p), at); assertEquals(0, p.speed, at); }
            assertArrayEquals(new int[]{3, 3, 1}, Arrays.copyOfRange(marks, 1, 4), at);
            for (int x = 272 - 40; x <= 272 + 40; x++) for (int z = -47; z <= 33; z++) for (int y = 1; y < 100; y++) {
                if (w.get(x, y, z).machine()) assertTrue(cells.contains(Gears.key(x, y, z)), at + ": a machine that nobody knows");
                if (Shapes.fitting(w.shape(x, y, z))) assertTrue(Fittings.holds(w, x, y, z), at + ": " + w.get(x, y, z) + " holds on to nothing");
            }
        });
    }
    @Test void aToolOnEachFloorOneBehindAWallAndThreeToChooseFrom() {
        LongStream.range(0, 60).parallel().forEach(seed -> {
            Terrain t = new Terrain(seed); List<OldWorks.Store> all = t.works.all(); assertEquals(all, new Terrain(seed).works.all()); Dungeon d = t.works.dungeon(); int[] found = new int[4]; int secret = 0, heart = 0; Set<String> lines = new HashSet<>();
            for (OldWorks.Store s : all) {
                assertEquals(Block.CHEST, d.at(s.x(), s.y(), s.z())); Dungeon.Room r = d.roomAt(s.x(), s.y(), s.z()); assertTrue(s.items().size() >= 3 && s.items().size() <= 5, "" + s); s.items().forEach((i, n) -> assertTrue(Items.valid(i) && n > 0)); assertTrue(t.works.ledger(s.x(), s.y(), s.z()).length() <= 60); lines.add(t.works.ledger(s.x(), s.y(), s.z()));
                if (r.role() == Dungeon.Role.HEART) { heart += s.prizes().size(); assertEquals(3, s.prizes().stream().map(OldWorks.Prize::base).distinct().count()); } else if (r.role() == Dungeon.Role.SECRET) secret += s.prizes().size(); else found[r.floor()] += s.prizes().size();
                for (OldWorks.Prize p : s.prizes()) assertTrue(List.of(Base.IRON_PICKAXE, Base.IRON_AXE, Base.IRON_SHOVEL).contains(p.base()));
            }
            assertArrayEquals(new int[]{0, 1, 1, 1}, found, "seed " + seed); assertEquals(1, secret); assertEquals(3, heart); assertTrue(lines.size() >= Math.min(18, all.size())); assertNull(t.works.ledger(0, 60, 0)); assertFalse(t.works.song().empty());
        });
    }
    /** Where any land within reach was saved by an older version, all of it is as that version made it. */
    @Test void olderLandKeepsItsOldSeep() {
        long seed = 77; Terrain now = new Terrain(seed), old = new Terrain(seed, k -> 4); assertNull(old.works.dungeon()); assertNotNull(now.works.dungeon());
        for (long one : new long[]{Chunk.key(17, -1), Chunk.key(13, -5), Chunk.key(20, 3)}) {
            Terrain mixed = new Terrain(seed, k -> k == one ? 4 : Terrain.VERSION); assertNull(mixed.works.dungeon()); assertTrue(mixed.works.all().isEmpty());
            for (int cz = Z0; cz <= Z1; cz++) for (int cx = X0; cx <= X1; cx++) { assertArrayEquals(old.generate(cx, cz).blocks, mixed.generate(cx, cz).blocks); assertTrue(mixed.works.parts(cx, cz).isEmpty()); }
        }
        // Further off nothing depends on it.
        for (int cx = 5; cx < 11; cx++) for (int cz = -4; cz < 4; cz++) assertArrayEquals(old.generate(cx, cz).blocks, now.generate(cx, cz).blocks);
    }
}
