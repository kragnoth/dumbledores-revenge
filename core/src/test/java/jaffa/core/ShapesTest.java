package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.*;

class ShapesTest {
    private static List<Integer> all() { List<Integer> out = new ArrayList<>(); for (int s = 0; s < 0x4000; s++) if (Shapes.legal(s)) out.add(s); return out; }
    private final World w = new World(); { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.put(new Chunk(x, z)); }

    @Test void countsOfLegalShapes() { List<Integer> l = all(); assertEquals(255, l.stream().filter(s -> Shapes.octants(s)).count()); assertEquals(78 + 78 + 4, l.stream().filter(s -> Shapes.slope(s)).count()); assertEquals(7 * 3 + 32, l.stream().filter(s -> Shapes.post(s)).count()); }
    @Test void boxesFillExactlyTheirOctants() {
        for (int m = 1; m < 256; m++) {
            double v = 0; float[][] b = Shapes.boxes(m); assertTrue(b.length <= 4, "too many boxes for " + m); for (float[] q : b) v += (q[3] - q[0]) * (q[4] - q[1]) * (q[5] - q[2]) * 8; assertEquals(Integer.bitCount(m), v, 1e-6);
            for (int i = 0; i < 8; i++) assertEquals((m >> i & 1) != 0, Shapes.inside(m, .25 + (i & 1) * .5, .25 + (i >> 2) * .5, .25 + (i >> 1 & 1) * .5));
        }
    }
    @Test void coverMatchesWhatIsThere() {
        for (int s : all()) if (!Shapes.post(s)) for (int side = 0; side < 6; side++) for (int q = 0; q < 4; q++) {
            int axis = side < 2 ? 1 : side < 4 ? 0 : 2; double at = side == 1 || side == 2 || side == 4 ? .9999 : .0001; boolean full = true;
            for (double a = .02; a < .5; a += .115) for (double b = .02; b < .5; b += .115) { double p = (q & 1) * .5 + a, r = (q >> 1) * .5 + b; full &= axis == 0 ? Shapes.inside(s, at, r, p) : axis == 1 ? Shapes.inside(s, p, at, r) : Shapes.inside(s, p, r, at); }
            assertEquals(full, (Shapes.cover(s, side) >> q & 1) != 0, Integer.toHexString(s) + " side " + side + " quarter " + q);
        }
    }
    @Test void turningFourTimesChangesNothingAndKeepsTheVolume() {
        for (int s : all()) for (int axis = 0; axis < 3; axis++) { int t = s; for (int i = 0; i < 4; i++) { t = Shapes.turn(t, axis, true); assertTrue(Shapes.legal(t), Integer.toHexString(s)); assertEquals(Shapes.volume(s), Shapes.volume(t)); } if (!Shapes.fence(s)) assertEquals(s, t); assertEquals(Shapes.fence(s) && axis == 1 ? s & 63 : s & 63, Shapes.turn(Shapes.turn(s, axis, true), axis, false) & 63); }
        for (int s : all()) if (Shapes.slope(s) && Shapes.base(s) == 0) for (double u = .1; u < 1; u += .2) for (double v = .15; v < 1; v += .2) assertEquals(Shapes.height(s, u, v), Shapes.height(Shapes.turn(s, 1, true), 1 - v, u), 1e-9, Integer.toHexString(s));
    }
    @Test void carvingAndRestoringLosesNoPieces() {
        Random r = new Random(4); int s = 0; Map<Integer, Integer> bag = new HashMap<>(Map.of(Items.of(Block.STONE), 100)); int total = 800 + 8;
        for (int i = 0; i < 10000; i++) {
            double x = r.nextDouble(), y = r.nextDouble(), z = r.nextDouble(); int n = r.nextBoolean() ? Carving.less(s, x, y, z) : Carving.more(s, x, y, z); assertTrue(Shapes.legal(n)); int more = Shapes.volume(n) - Shapes.volume(s);
            if (more > 0) assertTrue(Items.pay(bag, Block.STONE, more)); else if (more < 0) Items.gain(bag, Items.pieces(Block.STONE), -more);
            s = n; assertEquals(total, bag.getOrDefault(Items.of(Block.STONE), 0) * 8 + bag.getOrDefault(Items.pieces(Block.STONE), 0) + Shapes.volume(s)); assertTrue(bag.getOrDefault(Items.pieces(Block.STONE), 0) < 8);
        }
        for (int i = 0; i < 40; i++) s = Carving.less(s, r.nextDouble(), r.nextDouble(), r.nextDouble()); assertTrue(Shapes.volume(s) >= 1);
    }

    private Body walk(double x, double y, double z, double vx, double vz, int steps) {
        Body b = new Body(.6, 1.8); b.step = .55; b.x = x; b.y = y; b.z = z; double low = 99;
        for (int i = 0; i < 20; i++) { b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); }
        for (int i = 0; i < steps; i++) { b.vx = vx; b.vz = vz; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); assertFalse(b.collides(w), "stuck at " + b.x + " " + b.y + " " + b.z); }
        return b;
    }
    private void floor() { for (int x = -16; x < 32; x++) for (int z = -16; z < 32; z++) w.set(x, 9, z, Block.STONE); }
    @Test void walksUpStairsAndSlopesButNotUpBlocks() {
        floor(); for (int i = 0; i < 3; i++) { for (int k = 0; k <= i; k++) { w.set(3 + i, 10 + k, 2, Block.STONE, k == i ? 0xAF : 0); w.set(3 + i, 10 + k, 5, Block.STONE, k == i ? Placing.ramp(2, 0, 2, 0) : 0); } } for (int x = 6; x < 10; x++) for (int k = 0; k < 3; k++) { w.set(x, 10 + k, 2, Block.STONE); w.set(x, 10 + k, 5, Block.STONE); } w.set(3, 10, 8, Block.STONE);
        for (int z : new int[]{2, 5}) { Body b = walk(1.5, 10, z + .5, 4, 0, 100); assertEquals(13, b.y, 1e-6, "lane " + z); assertTrue(b.onGround); b = walk(b.x, b.y, b.z, -4, 0, 100); assertEquals(10, b.y, 1e-6); assertTrue(b.onGround); }
        Body b = walk(1.5, 10, 8.5, 4, 0, 60); assertEquals(10, b.y, 1e-6); assertEquals(2.7, b.x, 1e-3);
    }
    @Test void slidesAlongAWedgeAndStaysOnTheGroundDownhill() {
        floor(); w.set(4, 10, 2, Block.STONE, Shapes.SLOPE | Shapes.UPRIGHT | 1); w.set(4, 11, 2, Block.STONE, Shapes.SLOPE | Shapes.UPRIGHT | 1); Body b = walk(2, 10, 2.5, 3, 0, 120); assertTrue(b.x > 4.2, "x " + b.x); assertTrue(b.z > 2.8, "z " + b.z);
    }
    @Test void slidingAlongAWedgeIsNotFasterThanRunning() {
        floor(); for (int i = 0; i < 12; i++) for (int k = 0; k < 2; k++) { w.set(4 + i, 10 + k, 2 + i, Block.STONE, Shapes.SLOPE | Shapes.UPRIGHT | 1); w.set(5 + i, 10 + k, 2 + i, Block.STONE); }
        for (double[] v : new double[][]{{7, 0}, {6, 3.6}, {5, 5}}) { Body b = new Body(.6, 1.8); b.step = .55; b.x = 2.5; b.y = 10; b.z = 2.5; for (int i = 0; i < 90; i++) { double x = b.x, z = b.z; b.vx = v[0]; b.vz = v[1]; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); assertFalse(b.collides(w)); assertTrue(Math.hypot(b.x - x, b.z - z) <= Math.hypot(v[0], v[1]) / 60 + 1e-4); } assertTrue(b.z > 4, "z " + b.z); }
    }
    @Test void aBuriedBodyIsNotLiftedThroughTheRoof() {
        floor(); for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 12; y < 30; y++) w.set(x, y, z, Block.STONE);
        Body b = new Body(.6, 1.8); b.step = .55; b.x = 2.8; b.y = 10; b.z = 2.5; for (int y = 10; y < 12; y++) w.set(3, y, 2, Block.SAND);
        for (int i = 0; i < 120; i++) { b.vx = i % 40 < 20 ? 4 : -4; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); assertTrue(b.y < 10.6, "up to " + b.y); }
        w.set(3, 10, 2, Block.AIR); w.set(3, 11, 2, Block.AIR); for (int i = 0; i < 20; i++) { b.vx = -4; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); } assertEquals(10, b.y, 1e-6); assertTrue(b.x < 2.5, "free again");
    }
    @Test void outOfSandButNotThroughTheWall() {
        for (double in : new double[]{.05, .1, .3, .6, .9}) for (int way = -1; way <= 1; way += 2) {
            floor(); for (int x = 0; x < 9; x++) for (int z = 0; z < 5; z++) { for (int y = 12; y < 20; y++) w.set(x, y, z, Block.STONE); for (int y = 10; y < 12; y++) w.set(x, y, z, z == 2 && x > 0 && x < 7 ? Block.AIR : Block.STONE); }
            for (int y = 10; y < 12; y++) w.set(4, y, 2, Block.SAND); Body b = new Body(.6, 1.8); b.step = .55; b.x = 3.7 + in; b.y = 10; b.z = 2.5;
            for (int i = 0; i < 150; i++) { b.vx = 4 * way; b.vz = 2; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); assertEquals(10, b.y, 1e-6); assertTrue(b.z < 2.71, "into the wall"); }
            assertEquals(way < 0 ? 1.3 : 6.7, b.x, .01, "in " + in); for (int i = 0; i < 150; i++) { b.vx = -4 * way; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); } assertEquals(way < 0 ? 3.7 : 5.3, b.x, .01, "solid again from outside");
        }
    }
    @Test void pinchedBetweenSlopesOneCanAlwaysLeave() {
        for (int lo : new int[]{Placing.ramp(2, 0, 1, 0), Placing.ramp(2, 0, 2, 0)}) for (int hi : new int[]{Placing.ramp(2, 0, 1, 0), Placing.ramp(2, 0, 2, 0)}) for (double z = 2.31; z < 2.7; z += .03) {
            floor(); w.set(4, 10, 2, Block.STONE, lo); w.set(4, 12, 2, Block.STONE, hi | Shapes.CEILING); Body b = new Body(.6, 1.8); b.step = .55; b.x = 2.5; b.y = 10; b.z = z;
            for (int i = 0; i < 60; i++) { b.vx = 4 + z; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); assertFalse(b.collides(w), "at " + b.x); } for (int i = 0; i < 140; i++) { b.vx = -4; b.vy -= 26 / 60.0; b.move(w, 1 / 60.0); } assertTrue(b.x < 2.5);
        }
    }
    @Test void pointingGoesOverASlab() {
        floor(); w.set(3, 10, 2, Block.STONE, 0x0F); w.set(5, 10, 2, Block.PLANKS); assertEquals(5, w.raycast(.5, 10.8, 2.5, 1, 0, 0, 9).x()); World.Hit h = w.raycast(.5, 10.3, 2.5, 1, 0, 0, 9); assertEquals(3, h.x()); assertEquals(-1, h.nx());
        h = w.raycast(3.5, 12, 2.5, 0, -1, 0, 9); assertEquals(10.5, h.py(), 1e-9); assertEquals(1, h.ny()); w.set(3, 10, 2, Block.STONE, Placing.ramp(2, 0, 2, 0)); h = w.raycast(.5, 10.75, 2.5, 1, 0, 0, 9); assertEquals(3.75, h.px(), .01); assertEquals(1, h.ny());
    }
    private Placing.Plan place(int x, int z, Placing.Family f, double lx, double lz) { Placing.Plan p = Placing.at(w, w.raycast(x + .5, 13, z + .5, 0, -1, 0, 9), lx, lz, Block.STONE, f, false); if (p != null) w.set(p.x(), p.y(), p.z(), Block.STONE, p.shape()); return p; }
    @Test void placingHalvesCornersAndFences() {
        floor(); assertEquals(new Placing.Plan(1, 10, 1, 0x0F, 4), place(1, 1, Placing.Family.SLAB, 1, 0)); assertEquals(new Placing.Plan(1, 10, 1, 0, 4), place(1, 1, Placing.Family.SLAB, 1, 0)); assertEquals(11, place(1, 1, Placing.Family.SLAB, 1, 0).y());
        assertEquals(0xAF, place(5, 5, Placing.Family.STAIR, 1, 0).shape()); assertEquals(0xAF, place(5, 6, Placing.Family.STAIR, 1, 0).shape()); assertEquals(0x3F | 0xAF, place(4, 4, Placing.Family.STAIR, 0, -1) == null ? 0 : 0x3F | 0xAF);
        w.set(5, 10, 4, Block.AIR); w.set(6, 10, 4, Block.STONE, 0xCF); assertEquals(0x8F, place(5, 4, Placing.Family.STAIR, 1, 0).shape(), "outer corner towards south-east");
        w.set(9, 10, 9, Block.STONE, 0xAF); w.set(9, 10, 8, Block.AIR); w.set(8, 10, 8, Block.STONE, 0x3F); assertEquals(0xBF, place(9, 8, Placing.Family.STAIR, 1, 0).shape(), "inner corner");
        assertEquals(Shapes.POST | Shapes.FENCE, place(12, 12, Placing.Family.FENCE, 1, 0).shape()); assertEquals(Shapes.POST | Shapes.FENCE | 1 << 3, place(13, 12, Placing.Family.FENCE, 1, 0).shape()); assertEquals(Shapes.POST | Shapes.FENCE | 1 << 2, Placing.adjusted(w, 12, 10, 12, true));
        assertNull(Placing.at(w, new World.Hit(1, 9, 12, 0, 1, 0), 1, 0, Block.SAND, Placing.Family.POST, false)); w.set(3, 10, 12, Block.STONE, 0x0F); assertNull(Placing.at(w, w.raycast(3.5, 13, 12.5, 0, -1, 0, 9), 1, 0, Block.DIRT, Placing.Family.SLAB, false) instanceof Placing.Plan p && p.y() == 10 ? p : null, "one cell, one material");
    }
    @Test void noTwoRecipesShareAPattern() { Set<String> seen = new HashSet<>(); for (Items.Recipe r : Items.recipes()) if (r.method() == Items.Method.CRAFT) assertTrue(seen.add(Arrays.deepToString(r.grid())), Items.name(r.out().item())); }
    @Test void nothingLooseHangsInNewLand() { Terrain t = new Terrain(42); for (int cx = 14; cx < 20; cx++) for (int cz = -3; cz < 3; cz++) { Chunk c = t.generate(cx, cz); for (int i = 256; i < Chunk.VOLUME; i++) if (Block.of(c.blocks[i]).loose()) assertTrue(Block.of(c.blocks[i - 256]).solid()); } }
}
