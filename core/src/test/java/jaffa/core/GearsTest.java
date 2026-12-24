package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class GearsTest {
    private final Gears g = new Gears();
    private Gears.Part put(int x, int y, int z, Block b, int axis) { Gears.Part p = new Gears.Part(x, y, z, b, axis); if (b == Block.MOTOR) p.drive = 32; return g.add(p) ? p : null; }

    @Test void shaftsCarryAndCogsReverse() {
        put(0, 0, 0, Block.MOTOR, 0); var s = put(1, 0, 0, Block.SHAFT, 0); var c = put(2, 0, 0, Block.COG, 0); var d = put(2, 1, 0, Block.COG, 0); var off = put(1, 1, 0, Block.SHAFT, 1);
        assertEquals(32, s.speed); assertEquals(32, c.speed); assertEquals(-32, d.speed); assertEquals(0, off.speed);
        g.remove(1, 0, 0); assertEquals(0, c.speed); assertEquals(0, d.speed); assertEquals(0, off.speed);
    }
    @Test void largeCogsChangeSpeedAndTurnCorners() {
        put(0, 0, 0, Block.MOTOR, 1); var big = put(0, 1, 0, Block.LARGE_COG, 1); var small = put(1, 1, 1, Block.COG, 1); var turned = put(1, 2, 0, Block.LARGE_COG, 0);
        assertEquals(32, big.speed); assertEquals(-64, small.speed); assertEquals(32, Math.abs(turned.speed));
        var slow = put(2, 1, 2, Block.LARGE_COG, 1); assertEquals(32, slow.speed);
    }
    @Test void gearboxFacesTurnLikeBevelGears() {
        put(-2, 0, 0, Block.MOTOR, 0); put(-1, 0, 0, Block.SHAFT, 0); put(0, 0, 0, Block.GEARBOX, 1);
        var ahead = put(1, 0, 0, Block.SHAFT, 0); var a = put(0, 0, 1, Block.SHAFT, 2); var b = put(0, 0, -1, Block.SHAFT, 2); var up = put(0, 1, 0, Block.SHAFT, 1);
        assertEquals(-32, ahead.speed); assertEquals(32, a.speed); assertEquals(-32, b.speed); assertEquals(0, up.speed);
    }
    @Test void chainsKeepSpeedAndDirection() {
        put(0, 0, 0, Block.MOTOR, 0); put(1, 0, 0, Block.CHAIN_DRIVE, 0); var c = put(1, 1, 0, Block.CHAIN_DRIVE, 0); var other = put(1, 2, 0, Block.CHAIN_DRIVE, 1);
        assertEquals(32, c.speed); assertEquals(0, other.speed);
    }
    @Test void jamsAndOverspeedAreRefusedAndLeaveTheRestRunning() {
        put(0, 0, 0, Block.MOTOR, 1); var a = put(0, 1, 0, Block.COG, 1); put(1, 1, 0, Block.COG, 1); put(1, 1, 1, Block.COG, 1);
        assertNotNull(put(0, 1, 1, Block.COG, 1), "a ring of four is fine");
        put(5, 0, 0, Block.CHAIN_DRIVE, 1); put(6, 0, 0, Block.CHAIN_DRIVE, 1); put(5, 1, 0, Block.COG, 1); assertNotNull(put(6, 1, 0, Block.COG, 1), "nothing pushes yet");
        assertNull(put(5, -1, 0, Block.MOTOR, 1), "chain says same way, cogs say opposite"); assertNull(g.get(5, -1, 0));
        assertEquals(32, a.speed);
        var m = put(20, 0, 0, Block.MOTOR, 1); var big = put(20, 1, 0, Block.LARGE_COG, 1); var small = put(21, 1, 1, Block.COG, 1);
        assertTrue(g.drive(m, 128)); assertEquals(-256, small.speed); assertFalse(g.drive(m, 200)); assertEquals(128, big.speed); assertEquals(-256, small.speed);
    }
    @Test void fasterEngineLeadsAndOpposedEnginesJam() {
        var slow = put(0, 0, 0, Block.WATER_WHEEL, 0); assertTrue(g.drive(slow, 8)); var s = put(1, 0, 0, Block.SHAFT, 0); assertEquals(8, s.speed);
        var m = put(2, 0, 0, Block.MOTOR, 0); assertEquals(32, s.speed); assertEquals(32, slow.speed);
        assertFalse(g.drive(m, -32)); assertEquals(32, s.speed); g.remove(2, 0, 0); assertEquals(8, s.speed);
    }
    @Test void wheelTurnsInAStreamButNotUnderWater() {
        World w = new World(); w.put(new Chunk(0, 0)); w.set(5, 4, 5, Block.WATER);
        assertEquals(8, Math.abs(Gears.flow(w, 5, 5, 5, 0))); assertEquals(0, Gears.flow(w, 5, 9, 5, 0));
        for (int y = 3; y < 8; y++) for (int z = 3; z < 8; z++) w.set(5, y, z, Block.WATER);
        assertEquals(0, Gears.flow(w, 5, 5, 5, 0));
        w.set(5, 6, 6, Block.AIR); w.set(5, 5, 6, Block.AIR); assertNotEquals(0, Gears.flow(w, 5, 5, 5, 0));
    }
}
