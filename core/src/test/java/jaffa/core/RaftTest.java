package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Water stands at y 9, its surface at 9.875, over sand at y 5. North is -z. */
class RaftTest {
    private static final int[] RATES = { 15, 20, 30, 60, 144, 240 };
    private static World sea() { World w = new World(); for (int cx = -3; cx < 3; cx++) for (int cz = -5; cz < 3; cz++) w.put(new Chunk(cx, cz)); fill(w, -48, 0, -80, 47, 5, 47, Block.SAND); fill(w, -48, 6, -80, 47, 9, 47, Block.WATER); return w; }
    private static void fill(World w, int x, int y, int z, int x2, int y2, int z2, Block b) { for (int i = x; i <= x2; i++) for (int j = y; j <= y2; j++) for (int k = z; k <= z2; k++) w.set(i, j, k, b); }
    private static Raft raft(double x, double z) { return new Raft(x, 9.725, z, 0, true); }
    /** Pushes this way for a time, at some frame rate. */
    private static void go(World w, Raft r, double x, double z, double seconds, int fps) { int n = (int) Math.round(seconds * fps); for (int i = 0; i < n; i++) { r.move(w, x, z, 1.0 / fps); assertFalse(r.body.collides(w), "inside something at " + r.body.x + " " + r.body.y + " " + r.body.z); } }

    @Test void slowToStartDriftsOnAndTheSameAtEveryFrameRate() {
        for (int fps : RATES) {
            World w = sea(); Raft r = raft(.5, .5); go(w, r, 0, -1, 1, fps); assertEquals(-1.15, r.body.z - .5, .05, fps + " fps, first second"); go(w, r, 0, -1, 5, fps); assertEquals(-4.8, r.body.vz, .06, fps + " fps"); assertEquals(-21.3, r.body.z - .5, .15, fps + " fps after six");
            double z = r.body.z; go(w, r, 0, 0, 2, fps); assertEquals(6.6, z - r.body.z, .1, fps + " fps drifting"); assertEquals(9.725, r.body.y, 1e-3); assertEquals(.5, r.body.x, 1e-9); go(w, r, 0, 0, 20, fps); assertEquals(0, r.body.vz, .01);
        }
    }
    @Test void aWindingTripIsTheSameToo() {
        double[] at = null; for (int fps : RATES) { World w = sea(); Raft r = raft(.5, 10.5); for (int i = 0; i < 12; i++) go(w, r, Math.sin(i), -Math.cos(i * .7), 1, fps); if (at == null) at = new double[] { r.body.x, r.body.z, r.yaw }; assertEquals(at[0], r.body.x, .12, fps + " fps"); assertEquals(at[1], r.body.z, .12, fps + " fps"); assertEquals(0, Math.IEEEremainder(at[2] - r.yaw, 360), 3, fps + " fps"); }
    }
    @Test void theStreamTakesIt() {
        for (int fps : RATES) {
            World w = sea(); Block[] run = { Block.WATER_7, Block.WATER_6, Block.WATER_5, Block.WATER_4, Block.WATER_3, Block.WATER_2, Block.WATER_1 }; fill(w, -48, 6, -80, 47, 9, 47, Block.SAND); fill(w, -3, 9, 0, 3, 9, 0, Block.WATER); for (int i = 0; i < 7; i++) fill(w, -3, 9, -1 - i, 3, 9, -1 - i, run[i]); fill(w, -3, 9, 1, 3, 9, 3, Block.WATER);
            Raft r = new Raft(.5, 9.725, 1.2, 0, false); go(w, r, 0, 0, 14, fps); assertTrue(r.body.z < -3, fps + " fps: " + r.body.z); assertTrue(r.body.y < 9.6, "down with the surface");
        }
    }
    @Test void slidesOverShallowsAndLowBanksButNotOverWalls() {
        for (int fps : RATES) {
            World w = sea(); fill(w, -48, 6, -10, 47, 8, -6, Block.SAND); Raft r = raft(.5, .5); go(w, r, 0, -1, 6, fps); assertEquals(-21.3, r.body.z - .5, .3, fps + " fps: one block of water is enough");
            fill(w, -48, 9, -10, 47, 9, -8, Block.SAND); r = raft(.5, .5); go(w, r, 0, -1, 30, fps); assertTrue(r.body.z < -12, fps + " fps: over a bank level with the water, at " + r.body.z);
            fill(w, -48, 10, -10, 47, 10, -8, Block.SAND); r = raft(.5, .5); go(w, r, 0, -1, 20, fps); assertTrue(r.body.z > -7, fps + " fps: a wall is a wall"); assertTrue(r.body.z < -5.5); assertEquals(9.725, r.body.y, .01, "and it still floats"); go(w, r, 0, 1, 3, fps); assertTrue(r.body.z > -3, "and gets away");
        }
    }
    @Test void landHoldsItButItGetsBackIntoTheWater() {
        World w = sea(); fill(w, -48, 9, -80, 47, 9, -8, Block.SAND); Raft r = raft(.5, .5); go(w, r, 0, -1, 8, 60); assertFalse(r.afloat); assertEquals(10, r.body.y, 1e-3); double z = r.body.z; go(w, r, 0, 0, 3, 60); assertTrue(z - r.body.z < .3, "it does not slide on sand"); go(w, r, 0, 1, 12, 60); assertTrue(r.afloat); assertEquals(9.725, r.body.y, .02);
    }
    @Test void neverInsideAnythingWhateverHappens() {
        Random r = new Random(6); int[] shapes = { 0, 0, 0x0F, 0x3F, Shapes.slope(0, 2, 2, 0, 0) };
        for (int n = 0; n < 60; n++) {
            World w = sea(); for (int i = 0; i < 120; i++) { int x = r.nextInt(40) - 20, z = r.nextInt(40) - 20; if (Math.abs(x) < 3 && Math.abs(z) < 3) continue; w.set(x, 8 + r.nextInt(4), z, Block.STONE, shapes[r.nextInt(5)]); }
            for (int i = -26; i <= 26; i++) for (int y = 5; y < 16; y++) for (int[] c : new int[][] { { i, -26 }, { i, 26 }, { -26, i }, { 26, i } }) w.set(c[0], y, c[1], Block.STONE);
            Raft b = raft(.5, .5); for (int k = 0; k < 20; k++) { go(w, b, r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, .7, RATES[r.nextInt(6)]); if (r.nextInt(6) == 0) { b.body.vy = 3; b.body.vx = 9; } assertTrue(b.body.y > 5 && b.body.y < 14, "" + b.body.y); }
        }
    }
}
