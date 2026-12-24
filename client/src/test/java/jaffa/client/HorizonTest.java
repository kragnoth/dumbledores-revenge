package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.Skyline;
import org.junit.jupiter.api.Test;

class HorizonTest {
    @Test void onlyWhatIsAboveTheHillIsLeft() {
        Skyline.Band b = new Skyline.Band(50, 70, 10, 0);
        assertEquals(java.util.List.of(b), Horizon.above(b, 20)); assertTrue(Horizon.above(b, 70).isEmpty()); assertTrue(Horizon.above(b, 95).isEmpty());
        for (double cut = 30; cut < 70; cut += .5) { double at = Math.max(50, cut); for (Skyline.Band p : Horizon.above(b, cut)) { assertEquals(at, p.y0(), 1e-9); assertTrue(p.y1() > p.y0()); assertEquals((70 - p.y0()) / 2, p.low(), 1e-9); assertEquals((70 - p.y1()) / 2, p.high(), 1e-9); at = p.y1(); } assertEquals(70, at, 1e-9); }
    }
    @Test void aShapeComesAndGoesWithoutAJump() {
        float was = 0; for (double d = 0; d <= Skyline.RANGE + 50; d++) { float a = Horizon.strength(d, 80, 140); assertTrue(a >= 0 && a <= .8f); assertTrue(Math.abs(a - was) < .03, "at " + d); was = a; }
        assertEquals(0, Horizon.strength(80, 80, 140)); assertEquals(0, Horizon.strength(Skyline.RANGE, 80, 140)); assertTrue(Horizon.strength(295, 80, 140) > .5, "clear at the start of the game");
    }
}
