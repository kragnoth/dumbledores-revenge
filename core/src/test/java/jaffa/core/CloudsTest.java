package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.creature.*;
import org.junit.jupiter.api.Test;

class CloudsTest {
    /** Ground at y 5; cloud over all of it from y 60 up to the given height. */
    private static World sky(int top) { World w = new World(); for (int cx = -2; cx < 2; cx++) for (int cz = -2; cz < 2; cz++) { Chunk c = new Chunk(cx, cz); for (int i = 0; i < 256; i++) { c.set(i & 15, 5, i >> 4, Block.STONE); for (int y = 60; y <= top; y++) c.set(i & 15, y, i >> 4, Block.CLOUD); } w.put(c); } return w; }

    @Test void nothingRestsOnCloud() {
        World w = sky(60); assertFalse(Block.CLOUD.solid()); assertFalse(Block.CLOUD.opaque()); assertFalse(Block.CLOUD.replaceable(), "building into it must not eat it"); assertTrue(Block.CLOUD.breakable() && Block.CLOUD.placeable()); assertFalse(Block.CLOUD.shapeable()); assertEquals(Items.of(Block.CLOUD), Items.dugUp(Block.CLOUD));
        assertFalse(w.carries(0, 60, 0)); assertFalse(w.stands(Block.ROSE, 0, 61, 0)); assertFalse(w.stands(Block.LILY_PAD, 0, 61, 0)); assertTrue(w.stands(Block.PLANKS, 0, 61, 0));
        for (double size : new double[] { .25, .98 }) { Body b = new Body(size, size); b.y = 90; for (int i = 0; i < 200; i++) { b.vy = Math.max(-30, b.vy - 1.3); b.move(w, .05); } assertEquals(6, b.y, 1e-6, "things and falling blocks go through"); }
    }
    @Test void fromInsideOneSeesWhatIsBeyond() {
        World w = sky(60); assertEquals(60, w.raycast(.5, 63, .5, 0, -1, 0, 5).y()); w.set(2, 60, 0, Block.PLANKS); w.set(1, 60, 0, Block.AIR); assertEquals(2, w.raycast(.5, 60.5, .5, 1, 0, 0, 5).x()); w.set(1, 60, 0, Block.CLOUD); assertEquals(1, w.raycast(.5, 60.5, .5, 1, 0, 0, 5).x(), "but the next cloud can be dug");
    }
    @Test void animalsAndCreaturesSinkSoftlyAndGoOnWalking() {
        for (Animal a : Animal.values()) {
            World w = sky(62); Walker b = new Walker(a.width, a.height, Animal.MOVE); b.body.x = b.body.z = .5; b.body.y = 100; double fast = 0; int in = 0;
            for (int i = 0; i < 800; i++) { double y = b.body.y; b.move(w, b.paths(w), 0, 0); if (y < 62.9 && y > 60) { in++; fast = Math.max(fast, y - b.body.y); } } assertTrue(in > 60, a + " was held for " + in + " ticks"); assertTrue(fast * 20 <= Clouds.SOFTEST + .01, a + " " + fast * 20); assertEquals(6, b.body.y, 1e-6, "and came out below");
            World low = sky(59); for (int x = -8; x < 9; x++) for (int z = -8; z < 9; z++) low.set(x, 6, z, Block.CLOUD); b.body.x = -5.5; b.body.y = 6; assertTrue(b.go(b.paths(low), new double[] { 5.5, 6, .5 }, .5, 500), a + " finds a way through a low cloud"); for (int i = 0; i < 400; i++) b.move(low, b.paths(low), 2, 0); assertEquals(5.5, b.body.x, .6);
            assertFalse(new Paths(sky(60), a.width, a.height, Animal.MOVE).stands(0, 61, 0), "no floor to plan with");
        }
    }
    @Test void aRaftSinksThroughAndFloatsAgain() {
        for (int fps : new int[] { 15, 20, 60, 240 }) { World w = sky(61); for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++) w.set(x, 6, z, Block.WATER); Raft r = new Raft(.5, 110, .5, 0, false); double time = 0; for (int i = 0; i < 20 * fps; i++) { double y = r.body.y; r.move(w, 0, 0, 1.0 / fps); if (y < 61.95 && y > 59) time += 1.0 / fps; } assertTrue(time > 1.5, fps + " fps: held for " + time); assertEquals(6.725, r.body.y, .01, fps + " fps"); }
    }
}
