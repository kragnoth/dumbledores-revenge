package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class SwingTest {
    private static List<Double> contacts(double fps, double seconds, Swing.Kind k, double stroke) { Swing s = new Swing(); List<Double> out = new ArrayList<>(); s.press(); for (int i = 0; i < seconds * fps; i++) if (s.update(1 / fps, true, k, stroke)) out.add(i / fps); return out; }
    @Test void blowsKeepTheirBeatAtAnyFrameRate() {
        for (double fps : new double[]{20, 30, 60, 144, 500}) for (Swing.Kind k : Swing.Kind.values()) {
            List<Double> c = contacts(fps, 6.02, k, Digging.SWING); assertEquals(20, c.size(), 1, k + " at " + fps);
            assertTrue(c.get(0) < .2 + 2 / fps, k + " lands late: " + c.get(0));
        }
    }
    @Test void heavyToolsAreSlowInTheOpenAir() {
        assertTrue(contacts(60, 8, Swing.Kind.HAMMER, 0).size() < contacts(60, 8, Swing.Kind.SWORD, 0).size()); assertTrue(contacts(60, 8, Swing.Kind.SWORD, 0).size() < contacts(60, 8, Swing.Kind.HAND, 0).size());
    }
    @Test void theHandNeverJumps() {
        for (Swing.Kind k : Swing.Kind.values()) { Swing s = new Swing(); double was = 0; for (int i = 0; i < 4000; i++) { s.update(.001, i < 3000, k, 0); double now = s.k(); assertTrue(Math.abs(now - was) < .08, k + " jumps from " + was + " to " + now); was = now; } assertEquals(0, s.k()); assertFalse(s.moving()); }
    }
    @Test void oneClickIsOneBlowAndTapsAreNone() {
        Swing s = new Swing(); int n = 0; s.press(); for (int i = 0; i < 100; i++) if (s.update(.01, false, Swing.Kind.PICKAXE, 0)) n++; assertEquals(1, n);
        s.tap(Swing.Kind.CHISEL); assertTrue(s.moving()); for (int i = 0; i < 100; i++) assertFalse(s.update(.01, false, Swing.Kind.CHISEL, 0));
        s.rest(.3); s.press(); s.update(.1, true, Swing.Kind.HAND, 0); assertFalse(s.moving(), "a rest after breaking"); s.update(.25, true, Swing.Kind.HAND, 0); assertTrue(s.moving());
    }
    @Test void blocksTakeTheirBlows() {
        int pick = Items.of(Items.Material.STONE_PICKAXE); Mining m = new Mining(); int n = 1; while (!m.blow(1, 2, 3, Block.STONE, pick, false, n * .3)) n++;
        assertEquals(Digging.swings(Block.STONE, Items.Tool.PICKAXE, 2), n); assertTrue(new Mining().blow(1, 2, 3, Block.STONE, 0, true, 0), "building for free");
        m = new Mining(); m.laid(1, 2, 3, Block.STONE, 0); assertTrue(m.blow(1, 2, 3, Block.STONE, 0, false, 20), "laid just now"); m = new Mining(); m.laid(1, 2, 3, Block.STONE, 0); assertFalse(m.blow(1, 2, 3, Block.STONE, 0, false, 40));
        assertEquals(1, m.cracks(1, 2, 3, Block.STONE, 40)); assertEquals(0, m.cracks(1, 2, 4, Block.STONE, 40)); assertEquals(0, m.cracks(1, 2, 3, Block.STONE, 50), "healed"); assertFalse(m.blow(1, 2, 3, Block.BEDROCK, pick, false, 50));
    }
    @Test void clickingFastDigsNoFasterThanHolding() {
        for (int fps : new int[]{30, 60, 144}) for (Swing.Kind k : Swing.Kind.values()) {
            int held = contacts(fps, 12, k, Digging.SWING).size(), clicked = 0; Swing s = new Swing();
            for (int i = 0; i < 12 * fps; i++) { boolean down = i % 4 < 2; if (i % 4 == 0) s.press(); if (s.update(1.0 / fps, down, k, Digging.SWING)) clicked++; }
            assertTrue(clicked <= held + 1, k + " at " + fps + ": " + clicked + " against " + held);
        }
    }
    @Test void whatFallsIntoTheHoleTakesItsOwnBlows() {
        Mining m = new Mining(); for (int k = 0; k < 3; k++) { int n = 1; while (!m.blow(1, 2, 3, Block.GRAVEL, 0, false, k + n * .1)) n++; assertEquals(Digging.swings(Block.GRAVEL, Items.Tool.NONE, 0), n); }
        for (int n = 1; !m.blow(1, 2, 3, Block.LOG, 0, false, 5 + n * .1); n++); assertTrue(m.blow(1, 2, 3, Block.LOG, 0, false, 8), "a tree that asked first is not cut through again");
    }
}
