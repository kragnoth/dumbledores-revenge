package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class BodyTest {
    private static World room(int wall) {
        World w = new World(); for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) w.put(new Chunk(cx, cz));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) { w.set(x, 10, z, Block.STONE); w.set(x, 16, z, Block.STONE); }
        for (int y = 11; y < 16; y++) for (int i = -4; i <= 4; i++) for (int s = -4; s <= 4; s += 8) {
            int alongX = Shapes.fence(wall) ? wall | 1 << 2 | 1 << 3 : wall, alongZ = Shapes.fence(wall) ? wall | 1 << 4 | 1 << 5 : wall;
            w.set(i, y, s, Block.STONE, Math.abs(i) == 4 ? 0 : alongX); w.set(s, y, i, Block.STONE, Math.abs(i) == 4 ? 0 : alongZ);
        }
        return w;
    }
    /** Thrown about at up to 300 blocks a second in rooms whose walls are fences, slabs, stairs, slopes and wedges. */
    @Test void nothingGetsThroughAWallOfAnyShapeAtAnySpeed() {
        int[] walls = {0, Shapes.POST | Shapes.FENCE, 0x0F, 0xF0, 0xAF, 0xCF, Shapes.slope(0, 2, 2, 0, 0), Shapes.slope(Shapes.CEILING, 0, 2, 0, 2), Shapes.SLOPE | Shapes.UPRIGHT | 1};
        double[][] sizes = {{.6, 1.8, .55}, {.98, .98, 0}, {.3, .3, 0}}; Random r = new Random(7);
        for (int wall : walls) { World w = room(wall); for (double[] size : sizes) {
            if (size[0] < .5 && wall != 0 && !Shapes.fence(wall) && (wall & Shapes.UPRIGHT) == 0) continue; // small things fit through the open part
            Body b = new Body(size[0], size[1]); b.step = size[2]; b.x = b.z = .5; b.y = 11.5;
            for (int i = 0; i < 1500; i++) {
                double fast = Math.pow(300, r.nextDouble()), dt = 1.0 / (15 + r.nextInt(225)); b.vx = (r.nextDouble() - .5) * 2 * fast; b.vy = (r.nextDouble() - .5) * 2 * fast; b.vz = (r.nextDouble() - .5) * 2 * fast;
                b.glide(w, b.vx * r.nextDouble(), b.vy - 26 * dt, b.vz * r.nextDouble(), dt);
                String where = "wall " + Integer.toHexString(wall) + " size " + size[0] + " at " + b.x + " " + b.y + " " + b.z;
                assertTrue(Math.abs(b.x - .5) < 4.5 && Math.abs(b.z - .5) < 4.5 && b.y > 10.99 && b.y < 16, where); assertFalse(b.collides(w), where);
            }
        } }
    }
    @Test void aTightSpotBetweenSlopeAndCeilingDoesNotTrapABody() {
        World w = room(Shapes.slope(0, 2, 2, 0, 0)); Body b = new Body(.98, .98); b.x = 2.5; b.y = 15.0200001; b.z = -2.53000105; assertFalse(b.collides(w));
        for (int i = 0; i < 20; i++) { b.vy = -1; b.move(w, .05); assertFalse(b.collides(w)); }
        b.vz = 2; b.move(w, .1); assertTrue(b.z > -2.4, "stuck at " + b.z);
    }
    @Test void somethingSmallLandsOnTheThinEndOfASlope() {
        World w = room(Shapes.slope(0, 2, 2, 0, 0)); Body b = new Body(.3, .3); b.x = -.334; b.y = 11.0275; b.z = -2.8733; b.vy = -28;
        b.move(w, 1 / 15.0); assertFalse(b.collides(w)); assertTrue(b.onGround); assertEquals(11.0233, b.y, 1e-4);
    }
    @Test void glidingCoversTheSameWayHoweverTimeIsCut() {
        for (int n : new int[]{1, 3, 50}) {
            World w = new World(); Body b = new Body(.6, 1.8); b.vx = 3; b.vy = 8; for (int i = 0; i < n; i++) b.glide(w, b.vx + 2.0 / n, b.vy - 26 * .5 / n, 0, .5 / n);
            assertEquals(2, b.x, 1e-9); assertEquals(8 * .5 - 13 * .25, b.y, 1e-9); assertEquals(5, b.vx, 1e-9); assertEquals(-5, b.vy, 1e-9);
        }
    }
    @Test void aWallTakesTheSpeedIntoItOnly() {
        World w = room(0); Body b = new Body(.6, 1.8); b.x = b.z = .5; b.y = 11; b.vx = 40; b.vz = 1;
        assertTrue(b.glide(w, 40, -1, 1, .2)); assertEquals(0, b.vx); assertEquals(1, b.vz); assertEquals(0, b.vy); assertTrue(b.onGround);
        assertFalse(b.glide(w, 0, -1, 1, .2));
    }
}
