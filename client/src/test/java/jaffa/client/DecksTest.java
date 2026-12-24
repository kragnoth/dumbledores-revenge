package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Standing on empty rafts, at every frame rate. The sea reaches up to height 11, the bottom is at 6. */
class DecksTest {
    private static final int[] RATES = { 15, 30, 60, 144, 240 };
    private static final Player.Wish STILL = new Player.Wish(0, 0, false, false, false), WALK = new Player.Wish(1, 0, false, false, false), JUMP = new Player.Wish(0, 0, true, false, false);
    private static final double LIES = 10.725, DECK = LIES + Raft.DECK;
    private final World w = new World();
    DecksTest() { for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) { Chunk c = new Chunk(cx, cz); for (int i = 0; i < 256; i++) for (int y = 5; y < 11; y++) c.set(i & 15, y, i >> 4, y == 5 ? Block.STONE : Block.WATER); w.put(c); } }

    /** A game with one raft that drifts at this speed; the server tells its place ten times a second. */
    private final class Game {
        final Rafting rafts = new Rafting(); final Player p = new Player(); final double dt; double x, y = LIES, z, vx, vy, vz, time, told;
        Game(int fps, double x, double vx, double vz) { dt = 1.0 / fps; this.x = x; z = .5; this.vx = vx; this.vz = vz; rafts.appear(new ToClient.Raft(1, x, y, z, 0, 0), 9); p.decks.all = rafts.all.values(); p.body.x = x; p.body.y = DECK; p.body.z = z; p.bob = false; }
        void frame(Player.Wish wish) {
            time += dt; while (told + .1 <= time + 1e-9) { told += .1; if (vx != 0 || vy != 0 || vz != 0) { x += vx * .1; y += vy * .1; z += vz * .1; rafts.moved(new ToClient.RaftMove(1, x, y, z, 0)); } }
            Raft rode = p.raft; if (p.raftId < 0) for (var c : rafts.all.values()) c.age += dt; p.update(w, wish, dt); if (rode != null && p.raft == null) craft().put(rode); assertFalse(p.body.collides(w), "in a block at " + p.body.x + " " + p.body.y + " " + p.body.z);
        }
        void run(double seconds, Player.Wish wish) { for (double t = 0; t < seconds - 1e-9; t += dt) frame(wish); }
        Rafting.Craft craft() { return rafts.all.get(1); }
        double off() { return Math.hypot(p.body.x - craft().x(), p.body.z - craft().z()); }
        void stands(String why) { assertTrue(p.decks.standing() && p.body.onGround, why); assertEquals(craft().y() + Raft.DECK, p.body.y, 1e-9, why); }
    }

    @Test void fallingOntoItIsTheSameAtEveryFrameRate() {
        for (double high : new double[] { .5, 3, 20, 60 }) for (int fps : RATES) {
            Game g = new Game(fps, .5, 0, 0); g.p.body.y = DECK + high; double time = 0, dip = 0; while (!g.p.body.onGround && time < 9) { g.frame(STILL); time += g.dt; } g.stands(high + " up, " + fps + " fps");
            double v = Math.min(Rules.TOP_FALL, Math.sqrt(2 * Rules.GRAVITY * high)); if (high < 30) assertEquals(v / Rules.GRAVITY, time, .01 + g.dt); for (double t = 0; t < .3; t += g.dt) { dip = Math.max(dip, g.p.body.y + Rules.EYE - g.p.eyeY()); g.frame(STILL); } assertEquals(Math.max(v > 2 ? .01 : 0, Math.min(.3, .012 * (v - 6))), dip, .03, high + " up, " + fps + " fps"); g.run(2, STILL); g.stands("and stays");
        }
    }
    @Test void itCarriesWhoeverStandsThere() {
        for (int fps : RATES) for (double[] v : new double[][] { { 0, 0 }, { 1.6, 0 }, { -1, 1.2 }, { 3, -3 } }) {
            Game g = new Game(fps, .5, v[0], v[1]); g.p.body.x += .4; g.run(4, STILL); g.stands(fps + " fps"); assertEquals(.4, g.off(), .03, fps + " fps"); assertEquals(0, g.p.body.y + Rules.EYE - g.p.eyeY(), .01, "no nodding");
            g.vy = -.5; g.run(1, STILL); g.stands("down a slope of water"); g.vy = .5; g.run(1, STILL); g.stands("and up");
        }
    }
    @Test void aJumpInPlaceEndsOnIt() {
        for (int fps : RATES) for (double[] v : new double[][] { { 0, 0 }, { 1.6, 0 }, { -1, 1.2 }, { 3, -3 } }) {
            Game g = new Game(fps, .5, v[0], v[1]); g.run(1, STILL);
            for (int i = 0; i < 6; i++) { double top = 0; g.frame(JUMP); assertFalse(g.p.decks.standing()); for (double t = 0; t < .8; t += g.dt) { g.frame(STILL); top = Math.max(top, g.p.body.y - DECK); } g.stands("jump " + i + ", " + fps + " fps, " + v[0]); assertEquals(1.25, top, .02); assertTrue(g.off() < .3, "" + g.off()); }
        }
    }
    @Test void afterSpaceOneStandsOnIt() {
        for (int fps : RATES) for (Player.Wish before : new Player.Wish[] { STILL, WALK }) {
            Game g = new Game(fps, .5, 0, 0); g.p.board(1, .5, LIES, .5, 0); g.run(3, before); g.frame(JUMP); assertNull(g.p.raft); g.vz = g.p.body.vz; g.z = g.craft().z(); g.told = g.time; g.run(1.5, STILL); g.stands(fps + " fps"); assertTrue(g.off() < .75, "" + g.off());
        }
    }
    @Test void walkingOnAndOff() {
        for (int x = -8; x < 0; x++) for (int z = -3; z < 4; z++) w.set(x, 10, z, Block.STONE);
        for (int fps : RATES) {
            Game g = new Game(fps, .8, 0, 0); g.p.body.x = -3; g.p.body.y = 11; g.run(.3, STILL); g.p.yaw = 90; double low = 99, high = 0;
            for (double t = 0; t < .85; t += g.dt) { g.frame(WALK); low = Math.min(low, g.p.body.y); high = Math.max(high, g.p.body.y); } g.stands("on, " + fps + " fps"); assertEquals(11, low, 1e-6); assertEquals(DECK, high, 1e-6, "no hop");
            g.run(.2, STILL); g.p.yaw = -90; g.run(1, WALK); assertFalse(g.p.decks.standing()); assertEquals(11, g.p.body.y, 1e-6); assertTrue(g.p.body.onGround);
        }
    }
    @Test void aWallStopsWhoeverStandsThereAndARoofToo() {
        for (int z = -3; z < 4; z++) for (int y = 12; y < 16; y++) w.set(4, y, z, Block.STONE); // the raft fits under, the player does not
        for (int fps : RATES) { Game g = new Game(fps, .5, 1.6, 0); g.run(5, STILL); assertFalse(g.p.decks.standing()); assertTrue(g.p.body.x <= 3.7 + 1e-9); }
        for (int x = -20; x < -10; x++) for (int z = -3; z < 4; z++) w.set(x, 13, z, Block.STONE);
        for (int fps : RATES) { Game g = new Game(fps, -15, 0, 0); g.vy = .4; g.run(3, STILL); } // squeezed from below; every frame looks whether it is in a block
    }
    @Test void goneIsGoneAndBelowNothingChanges() {
        Game g = new Game(60, .5, 0, 0); g.run(1, STILL); g.rafts.gone(1); g.run(1, STILL); assertTrue(g.p.body.y < 10.5, "into the water");
        g = new Game(60, .5, 0, 0); g.p.body.y = 7; g.run(3, JUMP); assertFalse(g.p.decks.standing(), "from below it is no floor"); g = new Game(60, .5, 0, 0); g.run(1, STILL); g.p.fly = true; g.run(1, JUMP); assertTrue(g.p.body.y > DECK + 5); assertFalse(g.p.decks.standing());
    }
    @Test void whateverHappensNobodyIsPushedIntoABlock() {
        Random r = new Random(4); for (int i = 0; i < 260; i++) w.set(r.nextInt(24) - 12, 11 + r.nextInt(5), r.nextInt(24) - 12, Block.STONE, r.nextInt(3) == 0 ? 0b1111 : 0); int stood = 0;
        for (int n = 0; n < 300; n++) {
            Game g = new Game(RATES[n % 5], r.nextInt(16) - 7.5, r.nextDouble() * 6 - 3, r.nextDouble() * 6 - 3); g.p.body.y = 17; g.p.body.vy = -r.nextInt(30);
            for (double t = 0; t < 4; ) { Player.Wish wish = new Player.Wish(r.nextInt(3) - 1, r.nextInt(3) - 1, r.nextInt(3) == 0, r.nextBoolean(), false); g.p.yaw = r.nextInt(360); g.vy = r.nextDouble() * 2 - 1; for (int k = 0; k < 8; k++, t += g.dt) { g.frame(wish); if (g.p.decks.standing()) stood++; } }
        }
        assertTrue(stood > 2000, "" + stood);
    }
}
