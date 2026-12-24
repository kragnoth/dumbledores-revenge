package jaffa.core;

import static org.junit.jupiter.api.Assertions.*;
import static jaffa.core.Springs.*;
import java.util.*;
import org.junit.jupiter.api.*;

class SpringsTest {
    private final World w = new World(); private final Map<Long, Integer> set = new HashMap<>(); private final Pads pads = (x, y, z) -> set.getOrDefault(Gears.key(x, y, z), 0);
    { for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) { Chunk c = new Chunk(cx, cz); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, 39, z, Block.STONE); w.put(c); } }
    private void pad(int x, int y, int z, int item) { w.set(x, y, z, Block.SPRING_PAD); set.put(Gears.key(x, y, z), item); }
    /** Puts a body on a pad and follows it to the end of the throw. */
    private double[] fly(double width, double height, double x, double y, double z, double dt) {
        Body b = new Body(width, height); b.x = x; b.y = y; b.z = z; b.onGround = true; Flight f = touch(w, b, pads); assertNotNull(f); for (int i = 0; i < 100000; i++) { if (!f.advance(w, b, dt)) return new double[]{b.x, b.y, b.z, f.impact}; assertFalse(b.collides(w)); } throw new AssertionError("never landed");
    }
    private double[] last(int x, int y, int z, int item) { var p = path(w, x, y, z, item, .6, 1.8); return p.getLast(); }

    @Test void theLandingSpotDependsOnNothingButThePad() {
        w.set(15, 40, 1, Block.STONE); // something in the way of one of them
        for (int f = EAST; f <= NORTH; f++) for (int s = 0; s < 4; s++) {
            pad(0, 40, 0, item(f, s)); double[] first = fly(.6, 1.8, .5, 40.5, .5, 1 / 60.0);
            for (double fps : new double[]{4, 10, 15, 20, 30, 59.94, 60, 144, 240, 1000}) for (double off : new double[]{0, .3, -.45}) assertArrayEquals(first, fly(.6, 1.8, .5 + off, 40.5, .5 - off, 1 / fps), 0, name(f) + " " + s + " at " + fps);
            assertArrayEquals(Arrays.copyOf(first, 3), last(0, 40, 0, item(f, s)), 0, "the dotted line ends where one lands");
        }
    }
    @Test void uneven() {
        pad(0, 40, 0, item(EAST, 3)); double[] first = fly(.6, 1.8, .5, 40.5, .5, 1 / 60.0); Random r = new Random(3);
        for (int k = 0; k < 20; k++) { Body b = new Body(.6, 1.8); b.x = b.z = .5; b.y = 40.5; b.onGround = true; Flight f = touch(w, b, pads); while (f.advance(w, b, .002 + r.nextDouble() * .1)) { } assertEquals(first[0], b.x, 0); }
    }
    @Test void fiveInARowCrossAValleyAndThingsFlyLikePlayers() {
        for (int s = 0; s < 3; s++) {
            int far = FAR[s]; for (int i = 0; i < 6; i++) pad(-60 + i * far, 40, 0, item(EAST, s));
            for (double[] size : new double[][]{{.6, 1.8}, {.3, .3}, {.98, .98}}) { double x = -59.5; for (int i = 0; i < 5; i++) { double[] at = fly(size[0], size[1], x, 40.5, .5, 1 / 20.0); assertEquals(40.5, at[1], 1e-6); assertEquals(-59.5 + (i + 1) * far, at[0], .35); x = at[0]; } }
            for (int i = 0; i < 6; i++) w.set(-60 + i * far, 40, 0, Block.AIR);
        }
    }
    @Test void upGoesAsHighAsItSays() {
        for (int s = 0; s < 4; s++) { pad(0, 40, 0, item(UP, s)); double top = path(w, 0, 40, 0, item(UP, s), .6, 1.8).stream().mapToDouble(p -> p[1]).max().orElse(0); assertEquals(40.5 + HIGH[s], top, .15); assertArrayEquals(new double[]{.5, 40.5, .5}, last(0, 40, 0, item(UP, s)), 1e-9, "and back onto the pad"); }
    }
    @Test void onePointingDownThrowsWhateverBumpsIntoIt() {
        pad(0, 45, 0, item(DOWN, 2)); Body b = new Body(.6, 1.8); b.x = b.z = .5; b.y = 40; b.vy = 20; while (b.vy > 0) { b.vy -= Rules.GRAVITY / 60; b.move(w, 1 / 60.0); }
        Flight f = touch(w, b, pads); assertNotNull(f); assertTrue(b.vy < -20); while (f.advance(w, b, 1 / 60.0)) { } assertEquals(40, b.y, 1e-9); assertTrue(f.impact > 20);
        b.y = 40; b.onGround = true; assertNull(touch(w, b, pads));
    }
    @Test void neverIntoLandThatIsNotThereNorFurtherThanAllowed() {
        for (int cz = -4; cz <= 4; cz++) w.chunks.remove(Chunk.key(1, cz)); pad(0, 40, 0, item(EAST, 3)); double[] at = fly(.6, 1.8, .5, 40.5, .5, 1 / 60.0); assertTrue(at[0] < 16 && at[0] > 14, "" + at[0]);
        for (int cx = -4; cx < 0; cx++) for (int cz = -4; cz <= 4; cz++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.chunk(cx, cz).set(x, 39, z, Block.AIR);
        for (int x = -64; x < 0; x++) w.set(x, 1, 0, Block.STONE); pad(0, 100, 0, item(WEST, 3)); w.set(0, 99, 0, Block.STONE); at = fly(.6, 1.8, .5, 100.5, .5, 1 / 60.0); assertEquals(2, at[1], 1e-6); assertTrue(at[0] > .5 - MOST - .5 && at[0] < -35, "" + at[0]);
    }
    @Test void noRoomNoThrowAndAPushEndsIt() {
        pad(0, 40, 0, item(UP, 1)); w.set(0, 42, 0, Block.STONE); Body b = new Body(.6, 1.4); b.x = b.z = .5; b.y = 40.5; b.onGround = true; assertNotNull(touch(w, b, pads)); assertTrue(path(w, 0, 40, 0, item(UP, 1), .6, 1.8).isEmpty());
        w.set(0, 42, 0, Block.AIR); b.y = 40.5; b.onGround = true; Flight f = touch(w, b, pads); assertTrue(f.advance(w, b, .1)); b.vx += 3; double x = b.x, vy = b.vy; assertFalse(f.advance(w, b, .1)); assertEquals(x, b.x); assertEquals(vy, b.vy);
    }
    @Test void settingsGoRoundAndFitOneNumber() {
        for (int f = 0; f < 6; f++) for (int s = 0; s < 4; s++) { int i = item(f, s); assertTrue(i > 0); assertEquals(f, facing(i)); assertEquals(s, strength(i)); assertEquals(f, facing(stronger(i))); assertEquals(s, strength(turned(i))); }
        Set<Integer> seen = new HashSet<>(); int i = item(UP, 0); for (int k = 0; k < 6; k++) seen.add(facing(i = turned(i))); assertEquals(6, seen.size()); assertEquals(item(UP, 0), i);
    }
}
