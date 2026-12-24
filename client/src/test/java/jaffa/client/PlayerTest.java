package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.Test;

/** How moving feels, in numbers, at every frame rate. The floor is at height 11; north is -z. */
class PlayerTest {
    private static final int[] RATES = {15, 30, 60, 144, 240};
    private static final Player.Wish STILL = new Player.Wish(0, 0, false, false, false), WALK = new Player.Wish(1, 0, false, false, false), RUN = new Player.Wish(1, 0, false, true, false),
        JUMP = new Player.Wish(0, 0, true, false, false), LEAP = new Player.Wish(1, 0, true, true, false);
    private final World w = new World();

    PlayerTest() {
        for (int cx = -2; cx <= 2; cx++) for (int cz = -6; cz <= 2; cz++) { Chunk c = new Chunk(cx, cz); for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) c.set(x, 10, z, Block.STONE); w.put(c); }
    }
    private void fill(int y0, int y1, int z0, int z1, int shape) { for (int x = -3; x < 4; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) w.set(x, y, z, Block.STONE, shape); }
    private Player at(double y, double z) { Player p = new Player(); p.body.x = .5; p.body.y = y; p.body.z = z; for (int i = 0; i < 60; i++) p.update(w, STILL, 1 / 60.0); return p; }
    private static double sunk(Player p) { return p.body.y + Rules.EYE - p.eyeY(); }

    @Test void aJumpIsAsHighAtEveryFrameRate() {
        for (int fps : RATES) {
            Player p = at(11, .5); double top = 0, time = 0;
            do { p.update(w, time == 0 ? JUMP : STILL, 1.0 / fps); time += 1.0 / fps; top = Math.max(top, p.body.y - 11); } while (!p.body.onGround);
            assertEquals(1.25, top, .02, fps + " fps"); assertEquals(.62, time, .01 + 1.0 / fps, fps + " fps");
        }
    }
    /** What a meal promises is what the legs do, and jam still does not carry onto a block and a half. */
    @Test void mealsHelpAsMuchAsTheySay() {
        for (int fps : RATES) for (Meal m : Meal.values()) {
            double[] far = new double[2], high = new double[2];
            for (int k = 0; k < 2; k++) {
                Player p = at(11, 20.5); p.meal = k == 0 ? null : m == Meal.ODD_BROTH ? Meal.BITE : m; for (int i = 0; i < fps; i++) p.update(w, RUN, 1.0 / fps); double from = p.body.z; for (int i = 0; i < 3 * fps; i++) p.update(w, RUN, 1.0 / fps); far[k] = from - p.body.z;
                p = at(11, .5); p.meal = k == 0 ? null : m; for (int i = 0; i == 0 || !p.body.onGround; i++) { p.update(w, i == 0 ? JUMP : STILL, 1.0 / fps); high[k] = Math.max(high[k], p.body.y - 11); }
            }
            assertEquals(m.walk, far[1] / far[0], .002, m + " " + fps + " fps"); assertEquals(m.jump, high[1] / high[0], .02, m + " " + fps + " fps"); assertTrue(high[1] < 1.4);
        }
    }
    @Test void oddBrothHiccups() {
        for (int fps : RATES) { Player p = at(11, .5); p.meal = Meal.ODD_BROTH; int hops = 0; double top = 0; boolean stood = true; for (int i = 0; i < 31 * fps; i++) { p.update(w, STILL, 1.0 / fps); if (stood && !p.body.onGround) hops++; stood = p.body.onGround; top = Math.max(top, p.body.y - 11); } assertEquals(10, hops, 1, fps + " fps"); assertTrue(top > .05 && top < .4, "small ones: " + top); }
    }
    /** Jumping and running at it from many distances. */
    private boolean climbs(int fps, int half) {
        for (int i = 0; i < 12; i++) { Player p = at(11, .5 + i * .13); for (int k = 0; k < 3 * fps; k++) { p.update(w, LEAP, 1.0 / fps); if (p.body.onGround && p.body.y > 11 + half / 2.0 - .01) return true; } }
        return false;
    }
    @Test void aJumpClearsOneBlockButNeverOneAndAHalf() {
        fill(11, 11, -9, -4, 0); for (int fps : RATES) assertTrue(climbs(fps, 2), fps + " fps");
        fill(12, 12, -9, -4, 0x0F); for (int fps : RATES) assertFalse(climbs(fps, 3), fps + " fps");
    }
    @Test void walksOntoASlabWithoutJumpingButNotOntoABlock() {
        fill(11, 11, -9, -4, 0x0F); for (int fps : RATES) { Player p = at(11, .5); for (int i = 0; i < 1.5 * fps; i++) p.update(w, WALK, 1.0 / fps); assertEquals(11.5, p.body.y, 1e-6); }
        fill(11, 11, -9, -4, 0); for (int fps : RATES) { Player p = at(11, .5); for (int i = 0; i < 1.5 * fps; i++) p.update(w, RUN, 1.0 / fps); assertEquals(11, p.body.y, 1e-6); assertTrue(p.body.z >= -2.71); }
    }
    @Test void theEyesFollowAStepByTimeNotByFrame() {
        fill(11, 11, -20, -2, 0x0F);
        for (int fps : new int[]{60, 144, 240}) {
            Player p = at(11, .5); p.bob = false; while (p.body.y < 11.4) p.update(w, WALK, 1.0 / fps);
            assertEquals(.5, sunk(p), 1e-6); int n = fps / 10; for (int i = 0; i < n; i++) p.update(w, WALK, 1.0 / fps);
            assertEquals(.5 * Math.exp(-n / (double) fps / .05), sunk(p), 1e-6, fps + " fps");
        }
    }
    /** Ten blocks of height: up or down to the north. */
    private void hill(boolean slope, boolean up) {
        for (int i = 0; i < 10; i++) { int z = -2 - i, top = up ? 11 + i : 20 - i; fill(11, top - 1, z, z, 0); fill(top, top, z, z, slope ? up ? Shapes.slope(0, 2, 2, 0, 0) : Shapes.slope(0, 0, 0, 2, 2) : up ? 0x3F : 0xCF); }
        if (up) fill(11, 20, -40, -12, 0); else fill(11, 20, -1, 3, 0);
    }
    private void stays(boolean slope, boolean up, double fastest, double furthest) {
        for (Player.Wish wish : new Player.Wish[]{WALK, RUN}) for (int fps : RATES) {
            String what = (slope ? "slope" : "stairs") + (up ? " up" : " down") + (wish == RUN ? " running " : " walking ") + fps + " fps";
            Player p = at(up ? 11 : 21, .5); double eye = p.eyeY(), lag = 0, fast = 0;
            for (int i = 0; i < 4 * fps && p.body.z > -13; i++) {
                p.update(w, wish, 1.0 / fps); assertTrue(p.body.onGround, what + " in the air at " + p.body.z); assertFalse(p.body.collides(w), what);
                fast = Math.max(fast, Math.abs(p.eyeY() - eye) * fps); lag = Math.max(lag, Math.abs(sunk(p))); eye = p.eyeY();
            }
            assertEquals(up ? 21 : 11, p.body.y, 1e-6, what); assertTrue(fast < fastest, what + ": the view moves at " + fast); assertTrue(lag < furthest, what + ": the view is off by " + lag);
        }
    }
    @Test void feetStayOnStairsDown() { hill(false, false); stays(false, false, 12, .85); }
    @Test void feetStayOnStairsUp() { hill(false, true); stays(false, true, 12, .85); }
    @Test void feetStayOnASlopeDown() { hill(true, false); stays(true, false, 8, .2); }
    @Test void feetStayOnASlopeUp() { hill(true, true); stays(true, true, 8, .2); }

    @Test void theEyesNeverEnterTheCeilingOnTheWayDown() {
        hill(false, false); for (int i = 0; i < 10; i++) fill(23 - i, 24 - i, -2 - i, -2 - i, 0); // two blocks of room above each stair
        for (int fps : RATES) { Player p = at(21, .5); for (int i = 0; i < 4 * fps && p.body.z > -11; i++) { p.update(w, RUN, 1.0 / fps); assertFalse(p.eyesIn(w).solid(), fps + " fps, eyes in the ceiling at " + p.body.z); } }
    }
    @Test void everyLandingShowsAndHarderOnesMore() {
        for (int fps : new int[]{60, 144, 240}) {
            double last = 0; double[][] falls = {{.7, .01}, {1.25, .025}, {3, .078}, {10, .202}, {30, .3}};
            for (double[] f : falls) {
                Player p = new Player(); p.body.x = p.body.z = .5; p.body.y = 11 + f[0]; while (!p.body.onGround) p.update(w, STILL, 1.0 / fps);
                double deep = 0, after = 0; for (int i = 0; i < fps; i++) { p.update(w, STILL, 1.0 / fps); double s = sunk(p); if (s > deep) { deep = s; after = (i + 1.0) / fps; } if (i > .25 * fps) assertEquals(0, s, 1e-9); }
                assertEquals(f[1], deep, .006, "fall of " + f[0] + " at " + fps + " fps"); assertTrue(deep > last); assertEquals(.08, after, 1.01 / fps); last = deep;
            }
        }
    }
    @Test void theBobMarksStepsFadesAndCanBeTurnedOff() {
        for (int fps : new int[]{60, 240}) {
            Player p = at(11, .5); double deep = 0, before = 0, falling = 0; int dips = 0; double from = 0;
            for (int i = 0; i < 4 * fps; i++) {
                p.update(w, WALK, 1.0 / fps); double s = sunk(p); assertTrue(s >= -1e-9, "only ever down"); deep = Math.max(deep, s);
                if (s < before && falling > 0 && i > fps) { if (dips++ == 0) from = p.body.z; else assertEquals(1.65 * (dips - 1), from - p.body.z, .1); }
                falling = s - before; before = s;
            }
            assertEquals(.035, deep, .001); assertTrue(dips > 5);
            for (int i = 0; i < .45 * fps; i++) p.update(w, STILL, 1.0 / fps); assertEquals(0, sunk(p), 1e-9, "at rest");
            p = at(11, .5); p.bob = false; for (int i = 0; i < fps; i++) { p.update(w, WALK, 1.0 / fps); assertEquals(0, sunk(p), 1e-9); }
        }
    }
    @Test void theAirKeepsMostOfTheSpeed() {
        for (int fps : RATES) {
            Player p = at(11, .5); for (int i = 0; i < fps; i++) p.update(w, WALK, 1.0 / fps);
            p.update(w, new Player.Wish(1, 0, true, false, false), 1.0 / fps); double v = 0; while (!p.body.onGround) { v = -p.body.vz; p.update(w, STILL, 1.0 / fps); }
            assertEquals(2.5, v, .25, fps + " fps");
        }
    }

    @Test void aLadderIsAsFastAtEveryFrameRateAndHoldsWhoeverWants() {
        for (int y = 11; y < 40; y++) { w.set(0, y, -1, Block.STONE); w.set(0, y, 0, Block.LADDER, Fittings.of(Block.LADDER, 5)); }
        for (int fps : RATES) {
            Player p = at(11, .5); for (int i = 0; i < 3 * fps; i++) p.update(w, WALK, 1.0 / fps); assertEquals(20, p.body.y, .25, "up, " + fps + " fps");
            double y = p.body.y; Player.Wish hold = new Player.Wish(0, 0, false, false, true); for (int i = 0; i < fps; i++) p.update(w, hold, 1.0 / fps); assertEquals(y, p.body.y, .01, "holding on, " + fps + " fps");
            for (int i = 0; i < 2 * fps; i++) p.update(w, STILL, 1.0 / fps); assertEquals(y - 6, p.body.y, .5, "down, " + fps + " fps");
            p = at(11, .5); for (int i = 0; i < 3 * fps; i++) p.update(w, JUMP, 1.0 / fps); assertEquals(20, p.body.y, .25, "jumping, " + fps + " fps");
        }
    }
}
