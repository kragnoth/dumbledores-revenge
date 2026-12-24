package jaffa.core.creature;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.creature.Paths.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class PathsTest {
    /** Flat stone up to y 9 around the origin; feet stand on y 10. */
    static World flat(Block floor) {
        World w = new World(); for (int cx = -2; cx < 2; cx++) for (int cz = -2; cz < 2; cz++) w.put(new Chunk(cx, cz));
        fill(w, -32, 0, -32, 31, 9, 31, floor); return w;
    }
    static void fill(World w, int x, int y, int z, int x2, int y2, int z2, Block b) { for (int i = x; i <= x2; i++) for (int j = y; j <= y2; j++) for (int k = z; k <= z2; k++) w.set(i, j, k, b); }
    private static Path find(World w, Species s, int x, int z, double tx, double ty, double tz) { return new Paths(w, s).find(new Cell(x, 10, z), tx, ty, tz, .8, 6000); }

    @Test void straightAndRoundAWall() {
        World w = flat(Block.STONE); Path p = find(w, Species.CLODLING, 0, 0, 8.5, 10, .5); assertTrue(p.complete()); assertEquals(8, p.cost(), 1.01);
        fill(w, 4, 10, -5, 4, 12, 5, Block.STONE); Path round = find(w, Species.CLODLING, 0, 0, 8.5, 10, .5); assertTrue(round.complete()); assertTrue(round.cost() > 12);
        for (Cell c : round.cells()) assertFalse(w.get(c.x(), c.y(), c.z()).solid());
    }
    @Test void stepsDropsAndTooHigh() {
        World w = flat(Block.STONE); fill(w, 4, 10, -32, 31, 10, 31, Block.STONE); assertTrue(find(w, Species.CLODLING, 0, 0, 8.5, 11, .5).complete());
        fill(w, 4, 11, -32, 31, 11, 31, Block.STONE); assertFalse(find(w, Species.CLODLING, 0, 0, 8.5, 12, .5).complete(), "two high is a wall");
        Paths down = new Paths(w, Species.PLINTH), brave = new Paths(w, Species.CLODLING);
        assertFalse(down.find(new Cell(6, 12, 0), 0, 10, 0, .8, 6000).complete(), "a guard does not jump down two"); assertTrue(brave.find(new Cell(6, 12, 0), .5, 10, .5, .8, 6000).complete());
    }
    @Test void bodiesNeedRoom() {
        for (Species s : Species.values()) if (s.move.only() == null) { // a dungeon door: two wide, three high
            World w = flat(Block.STONE); fill(w, 4, 10, -32, 4, 16, 31, Block.STONE); fill(w, 4, 10, 0, 4, 12, 1, Block.AIR); fill(w, -32, 17, -32, 31, 17, 31, Block.STONE);
            assertTrue(find(w, s, 0, 0, 8.5, 10, 1).complete() || find(w, s, 0, 0, 9, 10, 1).complete(), s + " fits through a door");
            fill(w, 4, 10, 1, 4, 12, 1, Block.STONE); assertEquals(s.wide() == 1, find(w, s, 0, 0, 8.5, 10, .5).complete(), s + " and a narrow door");
            fill(w, 4, 11, 0, 4, 12, 0, Block.STONE); assertEquals(s.wide() == 1 && s.high() == 1, find(w, s, 0, 0, 8.5, 10, .5).complete(), s + " and a hole");
        }
    }
    @Test void liquidsAndMissingLandAreWalls() {
        for (Block b : List.of(Block.LAVA, Block.WATER)) { World w = flat(Block.STONE); fill(w, 4, 9, -32, 5, 9, 31, b); assertFalse(find(w, Species.CLODLING, 0, 0, 8.5, 10, .5).complete()); assertTrue(find(w, Species.WICK, 0, 0, 8.5, 10, .5).complete(), "flies over"); }
        World w = flat(Block.STONE); Path p = find(w, Species.WICK, 0, 0, 60, 10, .5); assertFalse(p.complete()); assertEquals(31, p.cells().getLast().x());
        assertTrue(new Paths(new World(), Species.WICK).find(new Cell(0, 10, 0), 5, 10, 0, 1, 100).cells().isEmpty());
    }
    @Test void climbersGoUpWallsButNotRoundALip() {
        World w = flat(Block.STONE); fill(w, 4, 10, -32, 31, 14, 31, Block.STONE); assertTrue(find(w, Species.COGBACK, 0, 0, 8.5, 15, .5).complete()); assertFalse(find(w, Species.CLODLING, 0, 0, 8.5, 15, .5).complete());
        fill(w, 3, 14, -32, 3, 14, 31, Block.STONE); assertFalse(find(w, Species.COGBACK, 0, 0, 8.5, 15, .5).complete(), "the lip keeps it out");
        World high = flat(Block.STONE); fill(high, 4, 10, -32, 31, 30, 31, Block.STONE); assertFalse(find(high, Species.COGBACK, 0, 0, 8.5, 31, .5).complete(), "too high");
    }
    @Test void sandSwimmersStayInSand() {
        World w = flat(Block.SAND); assertTrue(find(w, Species.SILTJAW, 0, 0, 9, 10, 1).complete()); fill(w, 4, 9, -32, 4, 9, 31, Block.PLANKS); assertFalse(find(w, Species.SILTJAW, 0, 0, 9, 10, 1).complete(), "one row of planks is a fence");
    }
    /** Hills, holes, pillars and pools. */
    static World rough(long seed) {
        World w = flat(Block.STONE); Random r = new Random(seed);
        for (int i = 0; i < 70; i++) { int x = r.nextInt(44) - 22, z = r.nextInt(44) - 22, h = r.nextInt(4), a = r.nextInt(5), b = r.nextInt(5); fill(w, x, 10, z, x + a, 9 + h, z + b, Block.STONE); }
        for (int i = 0; i < 12; i++) { int x = r.nextInt(44) - 22, z = r.nextInt(44) - 22; fill(w, x, 7, z, x + 2, 9, z + 2, r.nextBoolean() ? Block.AIR : Block.WATER); }
        return w;
    }
    @Test void theGuessNeverMakesTheWayLonger() {
        Random r = new Random(5); int found = 0;
        for (int i = 0; i < 60; i++) {
            World w = rough(i); Species s = Species.values()[i % 10]; if (s.move.only() != null) continue; Paths p = new Paths(w, s);
            Cell a = new Cell(r.nextInt(20) - 20, 10, r.nextInt(30) - 15); double tx = r.nextInt(20) + .5, tz = r.nextInt(30) - 14.5;
            Path quick = p.find(a, tx, 10, tz, 1, 40_000, true), sure = p.find(a, tx, 10, tz, 1, 40_000, false); assertEquals(sure.complete(), quick.complete());
            if (sure.complete()) { found++; assertEquals(sure.cost(), quick.cost(), 1e-6, s + " " + i); }
        }
        assertTrue(found > 25, "" + found);
    }
    @Test void aClosedRoomEndsTheSearch() {
        World w = flat(Block.STONE); fill(w, 6, 10, -3, 12, 13, 3, Block.STONE); fill(w, 7, 10, -2, 11, 12, 2, Block.AIR);
        Path p = new Paths(w, Species.CLODLING).find(new Cell(0, 10, 0), 9.5, 10, .5, 1, 300); assertFalse(p.complete()); assertTrue(p.cells().getLast().x() >= 4, "waits at the wall");
    }
}
