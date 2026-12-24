package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

class FluidsTest {
    private final World w = new World(); private final Fluids[] f = new Fluids[1];
    private int writes;
    private void set(int x, int y, int z, Block b) { writes++; w.set(x, y, z, b); f[0].touched(x, y, z); }
    private void run(int ticks) { for (int i = 1; i <= ticks; i++) f[0].tick(i); }
    @BeforeEach void floor() {
        f[0] = new Fluids(w, this::set);
        for (int cx = -2; cx < 2; cx++) for (int cz = -2; cz < 2; cz++) { Chunk c = new Chunk(cx, cz); for (int i = 0; i < 256; i++) c.set(i & 15, 20, i >> 4, Block.STONE); w.put(c); }
    }

    @Test void waterSpreadsSevenBlocksAndThenRests() {
        set(0, 21, 0, Block.WATER); run(80);
        assertEquals(Block.WATER_1, w.get(7, 21, 0)); assertEquals(Block.WATER_1, w.get(-3, 21, 4)); assertEquals(Block.AIR, w.get(8, 21, 0));
        int before = writes; run(80); assertEquals(before, writes, "still water must not keep working");
    }
    @Test void fallsBeforeItSpreadsAndDrainsWhenTheSpringIsGone() {
        set(0, 30, 0, Block.WATER); run(100);
        assertEquals(Block.WATER_FALL, w.get(0, 25, 0)); assertEquals(Block.AIR, w.get(1, 30, 0)); assertEquals(Block.AIR, w.get(1, 25, 0)); assertEquals(Block.WATER_7, w.get(1, 21, 0));
        set(0, 30, 0, Block.AIR); run(200);
        for (int x = -9; x < 10; x++) for (int y = 21; y < 32; y++) for (int z = -9; z < 10; z++) assertEquals(Block.AIR, w.get(x, y, z));
    }
    @Test void aHoleInALakeFillsUp() {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 21; y < 24; y++) w.set(x, y, z, Block.WATER);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 21; y < 24; y++) set(x, y, z, Block.AIR);
        run(120); for (int y = 21; y < 24; y++) assertEquals(Block.WATER, w.get(0, y, 0).fluid()); assertEquals(Block.WATER, w.get(0, 23, 0));
    }
    @Test void lavaIsShortAndSlowAndHardensInWater() {
        set(0, 21, 0, Block.LAVA); run(28); assertEquals(Block.AIR, w.get(3, 21, 0)); run(150); assertEquals(Block.LAVA_1, w.get(3, 21, 0)); assertEquals(Block.AIR, w.get(4, 21, 0));
        set(6, 21, 0, Block.WATER); run(200);
        assertEquals(Block.COBBLESTONE, w.get(3, 21, 0));
        set(0, 22, 0, Block.WATER); run(60); assertEquals(Block.OBSIDIAN, w.get(0, 21, 0));
    }
    @Test void aStreamHasACurrentAndAWheelInItTurns() {
        set(0, 21, 0, Block.WATER); run(80);
        double[] c = Fluids.current(w, 3, 21, 0); assertTrue(c[0] > .9, "flows away from the spring");
        assertNotEquals(0, Gears.flow(w, 3, 22, 0, 2));
    }
}
