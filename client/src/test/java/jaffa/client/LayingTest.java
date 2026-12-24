package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Block;
import org.junit.jupiter.api.Test;

class LayingTest {
    /** Holds the button on a floor, moving on by one cell for each block laid; counts blocks. */
    private static int hold(Laying l, double from, double seconds, double speed, boolean air) {
        int n = 0; for (double t = from; t < from + seconds; t += 1 / 60.0) if (l.may(t, 1, n, 10, 0, speed, air)) { l.laid(t, n, 10, 0); n++; } l.release(); return n;
    }
    @Test void aClickLaysOneAndHoldingFills() {
        Laying l = new Laying(); assertEquals(1, hold(l, 1, .3, 0, false)); assertEquals(1, hold(l, 5, .1, 4.6, false)); int n = hold(l, 9, 1.35, 0, false); assertTrue(n >= 6 && n <= 9, "" + n);
        l.mode = Laying.Mode.PRECISE; assertEquals(1, hold(l, 20, 5, 0, false)); assertEquals(1, hold(l, 30, 5, 7, true)); assertTrue(l.outline());
        l.mode = Laying.Mode.QUICK; n = hold(l, 40, 1, 0, false); assertTrue(n >= 8 && n <= 11, "" + n);
    }
    @Test void hurryMakesItQuick() {
        assertTrue(hold(new Laying(), 1, 1, 7, false) >= 8, "running"); assertTrue(hold(new Laying(), 1, 1, 0, true) >= 8, "jumping");
        Laying l = new Laying(); hold(l, 1, .05, 0, false); hold(l, 1.3, .05, 0, false); assertTrue(hold(l, 1.6, 1, 0, false) >= 8, "third fast click");
        l = new Laying(); hold(l, 1, .05, 0, false); hold(l, 2, .05, 0, false); assertTrue(hold(l, 3, .3, 0, false) == 1, "calm clicks");
    }
    @Test void fillingStaysInItsPlane() {
        Laying l = new Laying(); assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); assertFalse(l.may(2, 1, 0, 11, 0, 0, false), "not up onto the one just laid"); assertFalse(l.may(2, 0, 1, 9, 0, 0, false)); assertTrue(l.may(2, 1, 1, 10, 0, 0, false));
        l.release(); l = new Laying(); l.mode = Laying.Mode.QUICK; assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); assertTrue(l.may(2, 1, 0, 11, 0, 0, false), "quick goes anywhere");
    }
    @Test void aSlipOfTheFingerIsIgnored() {
        Laying l = new Laying(); l.mode = Laying.Mode.PRECISE; assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); l.release(); assertFalse(l.may(1.1, 1, 0, 11, 0, 0, false)); l.release(); assertTrue(l.may(1.3, 1, 0, 11, 0, 0, false));
        l.laid(1.3, 0, 11, 0); l.release(); assertTrue(l.may(1.4, 1, 4, 10, 0, 0, false), "somewhere else is meant");
    }
    @Test void aPressThatLaidSomethingOnlyLays() {
        Laying l = new Laying(); assertTrue(l.touches()); assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); assertFalse(l.touches(), "it would light the TNT it put down"); l.release(); assertTrue(l.touches());
    }
    @Test void aHopDoesNotKeepItQuick() {
        Laying l = new Laying(); assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); assertTrue(l.may(1.1, 1, 0, 11, 0, 0, true), "in the air"); l.laid(1.1, 0, 11, 0); assertFalse(l.may(3, 1, 0, 12, 0, 0, false), "back on the ground it keeps to its floor");
        l = new Laying(); assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0); l.mode = Laying.Mode.QUICK; assertTrue(l.may(1.11, 1, 0, 11, 0, 0, false), "switched with the button down");
    }
    @Test void placingADoorBedOrFurnaceDoesNotOpenItWithTheSamePress() {
        for (Block b : new Block[]{Block.DOOR, Block.BED, Block.FURNACE}) {
            Laying l = new Laying(); assertTrue(Laying.opens(b, b), b + " answers to a press"); assertTrue(l.may(1, 1, 0, 10, 0, 0, false)); l.laid(1, 0, 10, 0);
            assertFalse(l.touches(), b + " would open at once"); l.release(); assertTrue(l.touches(), "the next press does open it");
        }
        assertFalse(Laying.opens(Block.FURNACE, Block.FUNNEL_IN)); assertFalse(Laying.opens(Block.TORCH, Block.AIR));
    }
}
