package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.*;

class PlayerSpringTest {
    private final World w = new World(); private final int item = Springs.item(Springs.EAST, 2);
    PlayerSpringTest() { for (int cx = -2; cx <= 3; cx++) for (int cz = -1; cz <= 0; cz++) { Chunk c = new Chunk(cx, cz); for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, 39, z, Block.STONE); w.put(c); } w.set(0, 40, 0, Block.SPRING_PAD); }
    private Player walker() { Player p = new Player(); p.pads = (x, y, z) -> x == 0 && y == 40 && z == 0 ? item : 0; p.body.x = -3; p.body.y = 40; p.body.z = .5; p.yaw = 90; return p; }
    /** As the game does it: frames cut into parts of at most a sixtieth. */
    private void frame(Player p, Player.Wish wish, double dt) { for (double left = dt; left > 0; left -= 1 / 60.0) p.update(w, wish, Math.min(left, 1 / 60.0)); }

    @Test void walkingOntoItEndsAtTheDottedLineAtAnyFrameRate() {
        double[] end = Springs.path(w, 0, 40, 0, item, Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT).getLast();
        for (double fps : new double[]{15, 24, 30, 60, 90, 144, 240}) for (int side = -1; side <= 1; side++) {
            Player p = walker(); Player.Wish on = new Player.Wish(1, side * .1, false, false, false); int i = 0; while (p.sprung == null && i++ < 5000) frame(p, on, 1 / fps); assertNotNull(p.sprung, "stepped up onto it at " + fps);
            double top = 0, was = p.body.y; while (p.thrown()) { was = p.body.y; p.update(w, on, Math.min(1 / fps, 1 / 60.0)); top = Math.max(top, p.body.y); }
            assertEquals(end[0], p.body.x, 0, fps + " fps"); assertEquals(end[2], p.body.z, 0); assertEquals(40, p.body.y, 1e-9); assertTrue(top > 45); assertTrue(p.body.onGround); assertEquals(0, p.body.vx);
        }
    }
    @Test void holdingDownStandsStillAndLetsGo() {
        Player p = walker(); p.body.x = .5; p.body.y = 40.5; Player.Wish down = new Player.Wish(0, 0, false, false, true), none = new Player.Wish(0, 0, false, false, false); for (int i = 0; i < 60; i++) frame(p, down, 1 / 60.0); assertEquals(40.5, p.body.y, 1e-6); assertNull(p.sprung);
        for (int i = 0; i < 10; i++) frame(p, none, 1 / 60.0); assertTrue(p.thrown()); double x = p.body.x; frame(p, down, 1 / 60.0); assertFalse(p.thrown()); assertTrue(p.body.x > x); p.fly = true; frame(p, none, 1 / 60.0); assertFalse(p.thrown());
    }
    @Test void oneMayWalkOffAPadThatPointsUp() {
        int up = Springs.item(Springs.UP, 0); Player.Wish none = new Player.Wish(0, 0, false, false, false), on = new Player.Wish(1, 0, false, false, false);
        for (double fps : new double[]{15, 60, 240}) {
            Player p = walker(); p.pads = (x, y, z) -> x == 0 && y == 40 && z == 0 ? up : 0; int throwsIt = 0;
            for (int i = 0; i < fps * 5; i++) { frame(p, none, 0); frame(p, i < fps * 1.2 ? on : none, 1 / fps); if (p.sprung != null) { throwsIt++; p.sprung = null; } } assertTrue(throwsIt >= 3, "left alone it bounces: " + throwsIt);
            for (int i = 0; i < fps * 3; i++) frame(p, on, 1 / fps); assertTrue(p.body.x > 2, "walked off at " + fps + ": " + p.body.x); p.sprung = null;
            p.yaw = -90; for (int i = 0; i < fps * 6 && p.sprung == null; i++) frame(p, on, 1 / fps); assertNotNull(p.sprung, "and it throws again when one comes back");
        }
    }
    @Test void aBlastTakesOver() { Player p = walker(); p.body.x = .5; p.body.y = 40.6; Player.Wish none = new Player.Wish(0, 0, false, false, false); for (int i = 0; i < 20; i++) frame(p, none, 1 / 60.0); assertTrue(p.thrown()); p.push(new ToClient.Explosion(1, p.body.x + 1, p.body.y, p.body.z, 4)); double vx = p.body.vx; frame(p, none, 1 / 60.0); assertFalse(p.thrown()); assertEquals(vx, p.body.vx, .5); }
}
