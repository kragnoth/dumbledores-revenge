package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class HeavenTest {
    private static final float[] HIGH = {.45f, .66f, .94f}, LOW = {.76f, .85f, .92f};
    private static Heaven.Look at(double hour, double clouds) { return Heaven.look(hour * Sky.HOUR, clouds, HIGH, LOW); }

    @Test void theDaySkyIsTheOneOfTheLand() { Heaven.Look n = at(12, 0); assertArrayEquals(LOW, n.bands()[0], 1e-5f); assertArrayEquals(HIGH, n.bands()[3], 1e-5f); assertArrayEquals(new float[]{1, 1, 1}, n.sun(), 1e-5f); assertEquals(0, n.stars()); assertEquals(0, n.glow()); }
    @Test void duskIsOrangeBelowAndMauveAbove() {
        Heaven.Look d = at(18, 0); float[] low = d.bands()[0], mid = d.bands()[2]; assertTrue(low[0] > low[1] && low[1] > low[2], "orange"); assertTrue(mid[1] < mid[0] && mid[1] < mid[2], "mauve"); assertEquals(1, d.glow(), .01);
        assertNotEquals(at(6, 0).bands()[0][2], low[2], .1f, "dawn has its own colours");
    }
    @Test void outdoorLightFollowsTheSky() {
        for (int t = 0; t < Sky.DAY; t += 50) { double b = Heaven.brightness(Heaven.look(t, 0, HIGH, LOW).sun()); assertEquals(Sky.light(t), b, .03, Sky.clock(t)); assertTrue(b > .5, "too dark to build at " + Sky.clock(t)); }
        assertEquals(1, at(0, 0).stars(), 1e-6); assertEquals(0, at(0, 1).stars(), 1e-6);
    }
    @Test void cloudsTakeColourAndSomeLight() {
        Heaven.Look clear = at(18, 0), grey = at(18, 1); float[] a = clear.bands()[0], b = grey.bands()[0]; assertTrue(b[0] - b[2] < (a[0] - a[2]) * .3f); double k = Heaven.brightness(grey.sun()) / Heaven.brightness(clear.sun()); assertEquals(.75, k, .01);
    }
    @Test void theSunCrossesFromEastToWest() {
        float[] r = Heaven.sunAt(6 * Sky.HOUR), n = Heaven.sunAt(12 * Sky.HOUR), s = Heaven.sunAt(18 * Sky.HOUR); assertEquals(1, r[0], 1e-5); assertEquals(0, r[1], 1e-5); assertTrue(n[1] > .9 && n[2] > 0); assertEquals(-1, s[0], 1e-5); assertTrue(Heaven.sunAt(0)[1] < -.9);
        for (int t = 0; t < Sky.DAY; t += 500) { float[] v = Heaven.sunAt(t); assertEquals(1, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]), 1e-5); assertEquals(Math.signum(Sky.sun(t)), Math.abs(v[1]) < 1e-5 ? Math.signum(Sky.sun(t)) : Math.signum(v[1])); }
    }
    /** The sun wanders over the sides of blocks; nobody may see it switch. */
    @Test void theSidesFollowTheSunWithoutAJump() {
        for (double clouds : new double[]{0, .5, 1}) {
            float[] was = Heaven.shades(Sky.DAY - 1, clouds); float cool = Heaven.cool(Sky.DAY - 1, clouds);
            for (int t = 0; t < Sky.DAY; t++) {
                float[] s = Heaven.shades(t, clouds); assertEquals(1, s[0]); assertEquals(.5f, s[1]);
                for (int f = 2; f < 6; f++) { assertTrue(s[f] > .5f && s[f] < .95f, Sky.clock(t) + " " + s[f]); assertEquals(was[f], s[f], .01, Sky.clock(t)); }
                float c = Heaven.cool(t, clouds); assertTrue(c >= 0 && c <= 1); assertEquals(cool, c, .01); was = s; cool = c;
            }
        }
        float[] m = Heaven.shades(8 * Sky.HOUR, 0), n = Heaven.shades(12 * Sky.HOUR, 0), e = Heaven.shades(16 * Sky.HOUR, 0), night = Heaven.shades(20 * Sky.HOUR, 0);
        assertTrue(m[4] > m[5] + .15, "east in the morning"); assertTrue(e[5] > e[4] + .15, "west in the evening"); assertEquals(n[4], n[5], 1e-5); assertTrue(n[2] > n[3], "south at noon");
        assertTrue(night[4] > night[5] && night[4] - night[5] < .15, "a little moonlight"); float[] grey = Heaven.shades(8 * Sky.HOUR, 1); assertEquals(grey[4], grey[5], 1e-5);
    }
    @Test void bakedShadeStaysWhereNoSideIsNoted() {
        float[] s = Heaven.shades(8 * Sky.HOUR, 0); for (int f = 0; f < 6; f++) assertEquals(s[f], Mesher.SHADE[f] * Heaven.factor(s, f), 1e-6);
        assertEquals(1, Heaven.factor(s, 15)); for (int i = 8; i < 12; i++) assertEquals(1, Heaven.factor(s, i), .2);
        for (int f = 0; f < 6; f++) { int b = Float.floatToRawIntBits(Mesher.look(Mesher.NO_TINT, f)); assertEquals(0x30 + f, b >>> 24); assertEquals(0x7F7F7F, b & 0xFFFFFF); }
    }
    /** Night falls without building a single mesh again. */
    @Test void aNewTimeLeavesTheMeshesAlone() {
        try (ClientWorld cw = new ClientWorld()) {
            Link.Pair p = Link.pair(); p.server().send(new ToClient.Sky(0, true, 1, 0, 5, 900)); cw.receive(p.client());
            assertEquals(0, cw.sky.time); assertNotNull(cw.sky.storm); assertTrue(cw.mapDirty.isEmpty()); cw.schedule(0, 0); assertTrue(cw.settled());
        }
    }
}
