package jaffa.core.creature;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.creature.Mind.*;
import jaffa.core.creature.Species.Temper;
import java.util.*;
import org.junit.jupiter.api.Test;

class MindTest {
    private static Mind at(Species s, double x, double z) { Mind m = new Mind(s, x, 10, z, 7); m.legs.facing = Math.PI / 2; return m; }
    private static Target still(double x, double z) { return new Target(x, 10, z, 0); }
    private static boolean fights(Species s) { return s.temper != Temper.SHY; }

    @Test void numbersAreFairAndFitTheDungeon() {
        for (Species s : Species.values()) {
            assertTrue(s.width <= 2 && s.height <= 3, s + " fits a door"); if (!fights(s)) continue;
            assertTrue(s.windUp >= 8, s + " gives a warning"); assertTrue(s.recover > s.windUp && s.strike <= 4, s + " leaves an opening"); assertTrue(s.run < 7, s + " can be outrun");
        }
    }
    @Test void attackRunsOnTheClock() {
        for (Species s : Species.values()) if (fights(s)) {
            World w = PathsTest.flat(Block.SAND); Mind m = at(s, 1, 1); Target t = still(1 + s.reach * .8, 1); if (s.temper == Temper.NEUTRAL) m.hurt(t.x(), t.y(), t.z(), false); if (s.sight == 0) t = new Target(t.x(), 10, 1, 6);
            int tick = 0, up = -1, hit = -1, again = -1;
            for (; tick < 400 && again < 0; tick++) switch (m.tick(w, t)) { case WIND_UP -> { if (up < 0) up = tick; else again = tick; } case HIT -> { assertEquals(-1, hit, s + " hits once"); hit = tick; } default -> { } }
            assertTrue(up >= 0 && hit > 0 && again > 0, s + " " + up + " " + hit + " " + again); int wait = hit - up; assertTrue(wait >= s.windUp && wait <= s.windUp + s.strike, s + " waited " + wait);
            assertTrue(again - up >= s.windUp + s.strike + s.recover, s + " rests");
        }
    }
    @Test void steppingAsideWorks() {
        for (Species s : Species.values()) if (fights(s)) {
            World w = PathsTest.flat(Block.SAND); Mind m = at(s, 1, 1); Target t = new Target(1 + s.reach * .8, 10, 1, 6); m.hurt(t.x(), 10, 1, false); boolean missed = false;
            for (int i = 0; i < 300 && !missed; i++) { Event e = m.tick(w, t); assertNotSame(Event.HIT, e, s.toString()); missed = e == Event.MISSED; if (m.state() == State.WIND_UP && m.left() <= s.windUp / 3) t = new Target(1, 10, 1 + s.reach + 1, 6); }
            assertTrue(missed, s.toString());
        }
    }
    @Test void heavyHitsBreakTheWindUpOfSmallOnes() {
        for (Species s : new Species[] { Species.COGBACK, Species.PLINTH }) {
            World w = PathsTest.flat(Block.STONE); Mind m = at(s, 1, 1); Target t = still(2.5, 1); while (m.state() != State.WIND_UP) m.tick(w, t);
            m.hurt(2.5, 10, 1, false); assertSame(State.WIND_UP, m.state()); m.hurt(2.5, 10, 1, true); assertSame(s.staggers ? State.RECOVER : State.WIND_UP, m.state());
        }
    }
    @Test void peacefulUntilHurtAndForgetsAgain() {
        World w = PathsTest.flat(Block.STONE); Mind m = at(Species.MOSSBACK, 1, 1); for (int i = 0; i < 400; i++) assertSame(Event.NONE, m.tick(w, still(m.body.x + 2, m.body.z)));
        m.hurt(m.body.x + 2, 10, m.body.z, false); assertSame(State.CHASE, m.state()); boolean lost = false; for (int i = 0; i < 200; i++) lost |= m.tick(w, null) == Event.LOST;
        assertTrue(lost); for (int i = 0; i < 200; i++) assertSame(Event.NONE, m.tick(w, still(m.body.x + 2, m.body.z)));
    }
    @Test void shyOnesRunAway() {
        World w = PathsTest.flat(Block.STONE); Mind m = at(Species.RATTLEPOT, 1, 1); Target t = still(5, 1); double least = 99; for (int i = 0; i < 100; i++) { m.tick(w, t); least = Math.min(least, m.body.x); }
        assertTrue(Math.hypot(m.body.x - 5, m.body.z - 1) > 8, m.body.x + " " + m.body.z);
    }
    @Test void theBlindOneHearsButDoesNotSee() {
        World w = PathsTest.flat(Block.STONE); Mind m = at(Species.HUSH, 1, 1); for (int i = 0; i < 300; i++) assertSame(Event.NONE, m.tick(w, still(m.body.x + 3, m.body.z)));
        assertSame(Event.NOTICED, m.tick(w, new Target(m.body.x + 3, 10, m.body.z, 5)));
        double x = m.body.x + 9; for (int i = 0; i < 60; i++) m.tick(w, i == 0 ? new Target(x, 10, m.body.z, 14) : still(x, m.body.z + 8)); assertEquals(x, m.body.x, 1.6, "it goes to where the noise was");
    }
    @Test void wallsHideAndGuardsGoHome() {
        World w = PathsTest.flat(Block.STONE); PathsTest.fill(w, 4, 10, -32, 4, 13, 31, Block.STONE); Mind m = at(Species.COGBACK, 1, 1); for (int i = 0; i < 20; i++) assertSame(Event.NONE, m.tick(w, still(7, 1)));
        World open = PathsTest.flat(Block.STONE); Mind g = new Mind(Species.PLINTH, -10, 10, 0, 3); g.legs.facing = Math.PI / 2; boolean lost = false;
        for (int i = 0; i < 1200; i++) { double x = Math.min(28, -4 + i * .15); lost |= g.tick(open, still(x, 0)) == Event.LOST; } assertTrue(lost); assertEquals(-10, g.body.x, 8);
    }
    /** What the path finder calls a way, the body can really go. */
    @Test void bodiesReallyFollowTheirPaths() {
        int tried = 0; Random r = new Random(11);
        for (int i = 0; i < 300; i++) {
            Species s = Species.values()[i % 10]; if (!fights(s) || s.move.only() != null) continue; World w = PathsTest.rough(i); Paths p = new Paths(w, s);
            var from = new Paths.Cell(r.nextInt(16) - 16, 10, r.nextInt(24) - 12); int tx = r.nextInt(12), tz = r.nextInt(24) - 12; if (!p.stands(from.x(), 10, from.z()) || !p.stands(tx, 10, tz)) continue;
            if (s.temper == Temper.GUARD && Math.hypot(tx - from.x(), tz - from.z()) > 8) continue; // it would turn back
            double x = tx + s.wide() / 2.0, z = tz + s.wide() / 2.0; if (!p.find(from, x, 10, z, s.reach * .7, Mind.LOOK_AT).complete()) continue; tried++;
            Mind m = new Mind(s, p.middleX(from), 10, p.middleZ(from), i); Target t = new Target(x, 10, z, 40); boolean there = false;
            for (int k = 0; k < 900 && !there; k++) { m.hurt(x, 10, z, false); there = m.tick(w, t) == Event.WIND_UP; assertFalse(m.body.collides(w), s + " in a wall"); }
            assertTrue(there, s + " in world " + i + " stuck at " + m.body.x + " " + m.body.y + " " + m.body.z + " on the way to " + x + " " + z);
        }
        assertTrue(tried > 60, "" + tried);
    }
    @Test void swimsOutOfAPool() {
        for (Species s : Species.values()) if (!s.move.flies() && s.move.only() == null) {
            World w = PathsTest.flat(Block.STONE); PathsTest.fill(w, -3, 7, -3, 3, 9, 3, Block.WATER); Mind m = new Mind(s, 0, 8, 0, 2); boolean dry = false;
            for (int i = 0; i < 600 && !dry; i++) { m.hurt(9, 10, 0, false); m.tick(w, null); dry = m.body.onGround && m.body.y >= 10; } assertTrue(dry, s + " " + m.body.x + " " + m.body.y);
        }
    }
    @Test void climbersReallyClimb() {
        World w = PathsTest.flat(Block.STONE); PathsTest.fill(w, 4, 10, -32, 31, 14, 31, Block.STONE); Mind m = at(Species.COGBACK, 0.5, .5); Target t = new Target(7.5, 15, .5, 0);
        for (int i = 0; i < 300 && m.body.y < 15; i++) { m.hurt(7.5, 15, .5, false); m.tick(w, t); } assertTrue(m.body.y >= 15 && m.body.x > 3.4, m.body.x + " " + m.body.y);
    }
    @Test void climbersGetUpALipFromBelow() {
        World w = PathsTest.flat(Block.STONE); PathsTest.fill(w, 4, 11, -32, 31, 11, 31, Block.STONE); Mind m = at(Species.COGBACK, 0.5, .5); Target t = new Target(6.5, 12, .5, 0); // one block of air under the edge
        for (int i = 0; i < 300 && m.body.y < 12; i++) { m.hurt(6.5, 12, .5, false); m.tick(w, t); assertFalse(m.body.collides(w)); } assertTrue(m.body.y >= 12, m.body.x + " " + m.body.y);
    }
    @Test void smallOnesSeeFromASlope() { // their eyes are in the cell of the ground they stand on
        World w; int seen = 0;
        for (int shape : new int[] { Shapes.normal(Shapes.slope(0, 1, 1, 1, 1)), Shapes.normal(Shapes.slope(0, 0, 2, 0, 2)) }) { w = PathsTest.flat(Block.STONE); PathsTest.fill(w, -6, 10, -6, 6, 10, 6, Block.SAND); for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) w.set(x, 10, z, Block.SAND, shape); Mind m = new Mind(Species.SHARDMITE, .5, 11, .5, 3); Target t = new Target(3.5, 10.6, .5, 0); for (int i = 0; i < 100; i++) { if (i == 0) m.hurt(3.5, 10.6, .5, false); if (m.tick(w, t) == Event.HIT) { seen++; break; } } }
        assertEquals(2, seen);
    }
    @Test void sandSwimmersNeverLeaveTheSandAndNothingIsBroken() {
        World w = PathsTest.flat(Block.SAND); PathsTest.fill(w, 4, 9, -32, 31, 9, 31, Block.PLANKS); Mind m = at(Species.SILTJAW, 0, 0); byte[] before = w.chunk(0, 0).blocks.clone();
        for (int i = 0; i < 1500; i++) { m.tick(w, still(5 + i % 3, 0)); if (m.state() == State.WANDER || m.state() == State.CHASE) assertTrue(m.body.x < 6.5, "" + m.body.x); } assertArrayEquals(before, w.chunk(0, 0).blocks);
    }
    @Test void sameSeedSameLife() {
        for (Species s : Species.values()) { World w = PathsTest.rough(3); Mind a = new Mind(s, 0, 20, 0, 5), b = new Mind(s, 0, 20, 0, 5); for (int i = 0; i < 600; i++) { Target t = new Target(Math.sin(i / 40.0) * 9, 10, Math.cos(i / 40.0) * 9, 5); assertSame(a.tick(w, t), b.tick(w, t)); } assertEquals(a.body.x, b.body.x); assertEquals(a.body.z, b.body.z); }
        Mind far = new Mind(Species.HUSH, 500, 10, 0, 1); far.tick(PathsTest.flat(Block.STONE), null); assertEquals(10, far.body.y, "waits for its land");
    }

    /** Rolling open country: every step of the land is a slope. */
    private static World rolling(int seed, Block ground) {
        World w = new World(); for (int cx = -3; cx < 3; cx++) for (int cz = -3; cz < 3; cz++) w.put(new Chunk(cx, cz)); java.util.function.IntBinaryOperator h = (x, z) -> (int) Math.round(12 + 2.2 * Math.sin((x + seed) / 5.5) + 2.2 * Math.cos((z - seed * 2) / 6.5));
        for (int x = -48; x < 48; x++) for (int z = -48; z < 48; z++) {
            int a = h.applyAsInt(x, z), b = h.applyAsInt(x + 1, z), c = h.applyAsInt(x, z + 1), d = h.applyAsInt(x + 1, z + 1), low = Math.min(Math.min(a, b), Math.min(c, d)); assertTrue(Math.max(Math.max(a, b), Math.max(c, d)) - low <= 1);
            for (int y = 0; y < low; y++) w.set(x, y, z, ground); if (a + b + c + d > 4 * low) w.set(x, low, z, ground, Shapes.normal(Shapes.slope(0, 2 * (a - low), 2 * (b - low), 2 * (c - low), 2 * (d - low))));
        }
        return w;
    }
    @Test void slopesDoNotSlowTheHunt() {
        int slopes = 0; Random r = new Random(8); List<World> lands = new ArrayList<>(); for (int i = 0; i < 25; i++) lands.add(rolling(i, Block.SAND));
        for (Species s : Species.values()) if (fights(s) && s.temper != Temper.GUARD) for (int i = 0; i < 25; i++) {
            World w = lands.get(i); Paths p = new Paths(w, s); double[] at = null, to = null;
            while (at == null || to == null) { int cx = r.nextInt(24) - 12, cz = r.nextInt(24) - 12; for (int cy = 8; cy < 18; cy++) { double f = p.feet(cx, cy, cz); if (f < 0 || s.move.flies() && !w.get(cx, cy - 1, cz).solid()) continue; double[] c = { cx + s.wide() / 2.0, f, cz + s.wide() / 2.0 }; if (at == null) at = c; else if (to == null && Math.hypot(c[0] - at[0], c[2] - at[2]) > 8) to = c; break; } }
            Mind m = new Mind(s, at[0], at[1], at[2], i); Target t = new Target(to[0], to[1], to[2], 60); double far = Math.hypot(to[0] - at[0], to[2] - at[2]), x = at[0], y = at[1], z = at[2]; int ticks = 0, still = 0; m.hurt(to[0], to[1], to[2], false);
            for (; ticks < 600 && m.state() != State.WIND_UP; ticks++) { if (ticks % 40 == 0) m.hurt(to[0], to[1], to[2], false); m.tick(w, t); if (Math.hypot(Math.hypot(m.body.x - x, m.body.z - z), m.body.y - y) < .01) still++; x = m.body.x; y = m.body.y; z = m.body.z; }
            assertSame(State.WIND_UP, m.state(), s + " " + i + " stopped at " + x + " " + m.body.y + " " + z); assertTrue(ticks < 20 + far * 1.6 / s.run * 20, s + " took " + ticks + " ticks for " + far); assertTrue(still < 8, s + " stood still for " + still); slopes++;
        }
        assertEquals(200, slopes);
    }
}
