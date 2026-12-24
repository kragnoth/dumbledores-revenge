package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import org.junit.jupiter.api.Test;

class HorizonTest {
    /** The buffer holds the outline of the core, which is compared with the real blocks there. */
    @Test void theCornersAreTheOutline() {
        for (Landmark.Kind k : Landmark.Kind.values()) {
            if (!Skyline.tall(k)) continue; Skyline.Tall t = new Skyline.Tall(k, 10, -20, 60, 12 | 14 << 8); var bands = Skyline.outline(t); float[] c = Horizon.corners(t, 3), foot = Horizon.foot(t); assertEquals(bands.size() * 24, c.length);
            for (int i = 0; i < c.length; i += 4) { Skyline.Band b = bands.get(i / 24); assertTrue(c[i + 1] == (float) b.y0() && c[i + 2] == (float) b.low() || c[i + 1] == (float) b.y1() && c[i + 2] == (float) b.high(), k + " " + i); assertEquals(c[i + 2], Math.abs(c[i])); assertEquals(3, c[i + 3]); }
            double low = bands.getFirst().y0(), high = bands.getLast().y1(); if (Skyline.floats(k)) assertTrue(foot[1] < low, "an island in the air is whole"); else assertTrue(foot[0] <= low + 1e-3 && foot[1] > low + 5 && foot[1] < low + (high - low) / 2, "a soft foot, but most of it stands clear: " + k);
        }
    }
    @Test void aShapeComesAndGoesWithoutAJump() {
        float was = 0; for (double d = 0; d <= Skyline.RANGE + 50; d++) { float a = Horizon.strength(d, 80, 140); assertTrue(a >= 0 && a <= .8f); assertTrue(Math.abs(a - was) < .03, "at " + d); was = a; }
        assertEquals(0, Horizon.strength(80, 80, 140)); assertEquals(0, Horizon.strength(Skyline.RANGE, 80, 140)); assertTrue(Horizon.strength(295, 80, 140) > .5, "clear at the start of the game");
    }
}
