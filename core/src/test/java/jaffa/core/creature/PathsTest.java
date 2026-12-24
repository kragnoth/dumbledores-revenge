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

    // ---- slabs, stairs, slopes and fences ----
    /** Four bodies of different sizes that step up one block and drop two. */
    private enum Animal { COW(.9, 1.4), SHEEP(.8, 1.1), PIG(.8, .85), CHICKEN(.4, .65); static final Species.Move MOVE = new Species.Move(1, 2, 0, false, null); final double width, height; Animal(double w, double h) { width = w; height = h; } }
    static final int SLAB = 0b1111, STAIR = 0b10101111, RAMP = Shapes.slope(0, 0, 2, 0, 2);
    private static final Species.Move FLAT = new Species.Move(0, 0, 0, false, null);
    /** Steps of one shape going up towards +x, from x = 2, four high, with a level top. */
    static World hill(int shape) { World w = flat(Block.STONE); for (int i = 0; i < 4; i++) { fill(w, 2 + i, 10, -32, 31, 9 + i, 31, Block.STONE); for (int z = -32; z < 32; z++) w.set(2 + i, 10 + i, z, Block.STONE, shape); } fill(w, 6, 13, -32, 31, 13, 31, Block.STONE); return w; }

    @Test void walksUpStairsAndSlopesWithoutJumping() {
        for (int shape : new int[] { STAIR, RAMP }) for (Animal a : Animal.values()) {
            World w = hill(shape); Path up = new Paths(w, a.width, a.height, FLAT).find(new Cell(-3, 10, 0), 10.5, 14, .5, .8, 4000); assertTrue(up.complete(), a + " " + Shapes.name(shape));
            Path down = new Paths(w, a.width, a.height, new Species.Move(0, 1, 0, false, null)).find(new Cell(10, 14, 0), -2.5, 10, .5, .8, 4000); assertTrue(down.complete(), a + " down " + Shapes.name(shape));
        }
        assertFalse(new Paths(hill(0), .8, .8, FLAT).find(new Cell(-3, 10, 0), 10.5, 14, .5, .8, 4000).complete(), "whole blocks need a jump");
    }
    @Test void slopedGroundIsJustGround() { // a cell of grass whose surface leans, as open country has them
        World w = flat(Block.GRASS); int lean = Shapes.slope(0, 2, 2, 0, 0); for (int x = -32; x < 32; x++) { w.set(x, 9, 0, Block.GRASS, lean); for (int z = 1; z < 32; z++) w.set(x, 9, z, Block.AIR); } // down towards +z
        for (Animal a : Animal.values()) {
            Paths p = new Paths(w, a.width, a.height, new Species.Move(0, 0, 0, false, null)); double half = Shapes.height(lean, .5, .5 - a.width / 2); assertEquals(9 + half, p.feet(0, 9, 0), .01, a.toString()); assertFalse(p.stands(0, 10, 0));
            assertTrue(p.find(new Cell(0, 10, -4), .5, 9, 4.5, .5, 2000).complete(), a + " down"); assertTrue(p.find(new Cell(0, 9, 4), .5, 10, -3.5, .5, 2000).complete(), a + " up");
            Walker b = new Walker(a.width, a.height, Animal.MOVE); b.body.x = .5; b.body.y = 9; b.body.z = 4.5; assertTrue(b.go(b.paths(w), new double[] { .5, 10, -3.5 }, .5, 2000)); boolean jumped = false;
            for (int i = 0; i < 200; i++) { b.move(w, b.paths(w), 2, 0); jumped |= b.body.vy > .5; } assertFalse(jumped, a + " walks up"); assertEquals(10, b.body.y, .01); assertTrue(b.body.z < -3);
        }
    }
    @Test void slabsAreHalfAStep() {
        World w = flat(Block.STONE); for (int x = 2; x < 9; x++) for (int z = -32; z < 32; z++) w.set(x, 10, z, Block.STONE, SLAB); Paths p = new Paths(w, .8, .8, FLAT);
        assertEquals(10.5, p.feet(4, 10, 0), .001); assertEquals(10, p.feet(0, 10, 0), .001); assertFalse(p.stands(4, 11, 0)); assertTrue(p.find(new Cell(0, 10, 0), 5.5, 10.5, .5, .5, 2000).complete());
        fill(w, 9, 10, -32, 31, 11, 31, Block.STONE); assertFalse(new Paths(w, Species.CLODLING).find(new Cell(0, 10, 0), 12.5, 12, .5, .8, 4000).complete(), "one and a half is too high to jump");
        fill(w, 2, 12, -32, 8, 12, 31, Block.STONE); assertTrue(new Paths(w, .8, 1.4, FLAT).stands(4, 10, 0)); assertFalse(new Paths(w, .8, 1.6, FLAT).stands(4, 10, 0), "the slab takes head room");
    }
    static void pen(World w, int shape) { for (int i = -4; i <= 4; i++) for (int[] c : new int[][] { { i, -4 }, { i, 4 }, { -4, i }, { 4, i } }) w.set(c[0], 10, c[1], Block.PLANKS, shape); }
    @Test void aFenceKeepsThemIn() {
        for (Animal a : Animal.values()) {
            World w = flat(Block.GRASS); pen(w, Shapes.POST | Shapes.FENCE | 0b111100); assertFalse(new Paths(w, a.width, a.height, Animal.MOVE).find(new Cell(0, 10, 0), 9.5, 10, .5, 1, 4000).complete(), a.toString());
            w.set(4, 10, 0, Block.AIR); w.set(4, 10, 1, Block.AIR); assertTrue(new Paths(w, a.width, a.height, Animal.MOVE).find(new Cell(0, 10, 0), 9.5, 10, .5, 1, 4000).complete(), a + " and the gate");
        }
    }
    /** Rough land where many blocks have some other shape. */
    static World shaped(long seed) {
        World w = rough(seed); Random r = new Random(seed); int[] some = { SLAB, STAIR, 0b01011111, 0b11001111, RAMP, Shapes.slope(0, 2, 0, 2, 0), Shapes.slope(0, 1, 2, 1, 2), Shapes.slope(0, 2, 2, 0, 0), Shapes.slope(0, 0, 2, 2, 2), Shapes.slope(0, 2, 0, 0, 0), 0b11110000, Shapes.pillar(1, 8), Shapes.POST | Shapes.FENCE | 0b111100 };
        for (int i = 0; i < 900; i++) { int x = r.nextInt(44) - 22, z = r.nextInt(44) - 22, y = 13; while (w.get(x, y, z) == Block.AIR && y > 6) y--; if (w.get(x, y, z) == Block.STONE) w.set(x, r.nextInt(3) == 0 && y >= 10 ? y : y + 1, z, Block.STONE, some[r.nextInt(some.length)]); }
        return w;
    }
    @Test void bodiesFollowTheirPathsOverEveryShape() {
        Random r = new Random(3); int tried = 0, stuck = 0; StringBuilder where = new StringBuilder();
        for (int i = 0; i < 600; i++) {
            Animal a = Animal.values()[i % 4]; World w = shaped(i); Walker b = new Walker(a.width, a.height, Animal.MOVE); Paths p = b.paths(w);
            double[] from = null, to = null; for (int k = 0; k < 40 && (from == null || to == null); k++) { int x = r.nextInt(30) - 15, y = 9 + r.nextInt(4), z = r.nextInt(30) - 15; double f = p.feet(x, y, z); if (f < 0) continue; double[] c = { x + .5, f, z + .5 }; if (from == null) from = c; else to = c; }
            if (to == null) continue; b.body.x = from[0]; b.body.y = from[1]; b.body.z = from[2]; if (!b.go(p, to, .5, 1500)) continue; tried++; boolean there = false;
            for (int k = 0; k < 900 && !there; k++) { b.move(w, b.paths(w), 3, 0); assertFalse(b.body.collides(w), a + " in a wall, world " + i); there = Math.hypot(Math.hypot(b.body.x - to[0], b.body.z - to[2]), b.body.y - to[1]) < .9; }
            if (!there) { stuck++; where.append(String.format("%s world %d at %.2f %.2f %.2f to %.1f %.2f %.1f%n", a, i, b.body.x, b.body.y, b.body.z, to[0], to[1], to[2])); }
        }
        assertTrue(tried > 200, "" + tried); assertEquals(0, stuck, where.toString());
    }
}
