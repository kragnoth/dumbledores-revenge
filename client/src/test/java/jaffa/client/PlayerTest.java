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

    @Test void ridingIsTheSameAtEveryFrameRateAndJumpingGetsOff() {
        for (int x = -32; x < 48; x++) for (int z = -96; z < 48; z++) w.set(x, 11, z, Block.WATER);
        double first = 0;
        for (int fps : RATES) {
            Player p = new Player(); p.board(7, .5, 11.725, .5, 0); assertEquals(7, p.raftId);
            for (int i = 0; i < 4 * fps; i++) { p.update(w, RUN, 1.0 / fps); assertEquals(p.raft.body.y + Raft.DECK, p.body.y, 1e-9); } if (first == 0) first = p.body.z; assertEquals(first, p.body.z, .06, fps + " fps"); assertTrue(p.body.z < -10 && p.body.z > -14, "" + p.body.z);
            assertEquals(11.725 + Raft.DECK + Rules.EYE, p.eyeY(), .01, "no nodding on the water"); p.update(w, JUMP, 1.0 / fps); assertNull(p.raft); assertEquals(-1, p.raftId); assertTrue(p.body.vy > 5);
        }
        Player held = new Player(); held.board(1, .5, 11.725, .5, 0); for (int i = 0; i < 20; i++) held.update(w, JUMP, .02); assertNotNull(held.raft, "a key still down from before does not throw you off");
        Player blown = new Player(); blown.board(1, .5, 11.725, .5, 0); blown.push(new ToClient.Explosion(1, 3.5, 12, .5, 4)); for (int i = 0; i < 30; i++) blown.update(w, STILL, .05); assertNotNull(blown.raft, "a blast pushes the raft"); assertTrue(blown.body.x < -1);
    }

    // ---- clouds: from y 40 up, the ground far below ----
    private void cloud(int layers) { for (int x = -32; x < 48; x++) for (int z = -96; z < 48; z++) for (int y = 40; y < 60; y++) w.set(x, y, z, y < 40 + layers ? Block.CLOUD : Block.AIR); }
    private Player falling(double from, double speed) { Player p = new Player(); p.body.x = p.body.z = .5; p.body.y = from; p.body.vy = -speed; return p; }

    @Test void standingInACloudSinksSlowlyAndTheLastLayerLetsGoSlowly() {
        cloud(3); double[] first = null;
        for (int fps : RATES) {
            Player p = falling(43.4, 0); double t = 0, touch = -1, out = -1, free = -1, eye = p.eyeY();
            while (free < 0 && t < 20) { p.update(w, STILL, 1.0 / fps); t += 1.0 / fps; double y = p.body.y; if (touch < 0 && y < 43) touch = t; if (out < 0 && y < 40) out = t; if (free < 0 && p.body.vy < -2 && out > 0) free = t; assertTrue(p.eyeY() - p.body.y > Rules.EYE - .001, "no nod on landing"); }
            assertEquals((3 - (Clouds.SOFTEST - Clouds.SINK) / Clouds.GRIP) / Clouds.SINK, out - touch, .15, fps + " fps through three layers, after pressing in on landing"); assertTrue(free - out >= .9 && free - out < 1.4, fps + " fps: a second to hop, " + (free - out));
            if (first == null) first = new double[] { out, free }; assertEquals(first[0], out, .1, fps + " fps"); assertEquals(first[1], free, .12, fps + " fps");
        }
    }
    @Test void aFallFromAnyHeightIsSoftInOneLayer() {
        cloud(1);
        for (int fps : RATES) for (double height : new double[] { 41.2, 45, 60, 90, 120 }) for (double speed : new double[] { 0, 20, 55 }) {
            Player p = falling(height, speed); double t = 0, held = 0, fast = 0; while (p.body.y > 39 && t < 20) { boolean was = Clouds.holds(w, p.body); double y = p.body.y; p.update(w, STILL, 1.0 / fps); t += 1.0 / fps; if (was) { held += 1.0 / fps; fast = Math.max(fast, (y - p.body.y) * fps); } }
            String what = fps + " fps from " + height + " at " + speed; assertTrue(held > 1.4 && held < 2.9, what + ": held for " + held); assertTrue(fast < Clouds.SOFTEST + .05, what + ": " + fast);
        }
    }
    @Test void hoppingKeepsYouUpAndCarriesYouAcross() {
        cloud(1);
        for (int fps : RATES) {
            Player p = falling(41.5, 0); for (int i = 0; i < 10 * fps; i++) { p.update(w, JUMP, 1.0 / fps); assertTrue(p.body.y > 40, fps + " fps at " + p.body.y); assertTrue(p.body.y < 41.6); }
            p = falling(41.5, 0); double z = p.body.z; for (int i = 0; i < 8 * fps; i++) p.update(w, new Player.Wish(1, 0, true, false, false), 1.0 / fps); assertTrue(p.body.y > 40, fps + " fps"); assertTrue(z - p.body.z > 16 && z - p.body.z < 37, fps + " fps went " + (z - p.body.z));
            // at the last moment, hanging out below
            p = falling(41.1, 0); while (p.body.y > 39.3) p.update(w, STILL, 1.0 / fps); for (int i = 0; i < 2 * fps; i++) p.update(w, JUMP, 1.0 / fps); assertTrue(p.body.y > 40, fps + " fps: still in time");
        }
        cloud(6); double up = 0; for (int fps : RATES) { Player p = falling(40.2, 0); for (int i = 0; i < fps; i++) p.update(w, JUMP, 1.0 / fps); if (up == 0) up = p.body.y; assertEquals(up, p.body.y, .03, fps + " fps rising"); assertTrue(p.body.y > 42); }
    }
    @Test void flyingAndRidingDoNotCareAndLowCloudIsOnlySlow() {
        cloud(3); Player p = falling(42, 0); p.fly = true; for (int i = 0; i < 60; i++) p.update(w, STILL, .016); assertEquals(42, p.body.y, 1e-6);
        for (int x = -3; x < 4; x++) for (int z = -30; z < 3; z++) w.set(x, 11, z, Block.CLOUD); for (int fps : RATES) { p = at(11, .5); for (int i = 0; i < 2 * fps; i++) p.update(w, WALK, 1.0 / fps); assertEquals(11, p.body.y, 1e-6); assertEquals(.5 - 5.0, p.body.z, .4, fps + " fps"); }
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
