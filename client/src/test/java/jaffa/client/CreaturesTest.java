package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;

class CreaturesTest {
    /** Lowest and highest corner, in blocks. */
    private static float[] bounds(float[] v) {
        float[] b = {9, 9, 9, -9, -9, -9};
        for (int i = 0; i < v.length; i += Mesher.FLOATS) for (int k = 0; k < 3; k++) { assertTrue(Float.isFinite(v[i + k])); b[k] = Math.min(b[k], v[i + k]); b[k + 3] = Math.max(b[k + 3], v[i + k]); }
        return b;
    }
    @Test void everyPoseIsWholeAndStaysNearItsPlace() {
        assertEquals(Creatures.COATS, jaffa.core.creature.Animal.COATS + 1); for (var k : Creatures.Kind.values()) for (var a : Creatures.Act.values()) for (int p = 0; p < a.poses; p++) {
            float[] v = Creatures.mesh(k, a, p, 0), b = bounds(v); String who = k + " " + a + " " + p;
            assertEquals(0, v.length % (24 * Mesher.FLOATS), who); assertTrue(v.length > 10 * 24 * Mesher.FLOATS, who); assertTrue(b[1] > -.16 && b[4] < 2.1, who + " from " + b[1] + " to " + b[4]);
        }
    }
    @Test void feetStandOnTheGroundAndSizesMakeSense() {
        Map<Creatures.Kind, Float> tall = new EnumMap<>(Creatures.Kind.class);
        for (var k : Creatures.Kind.values()) { float[] b = bounds(Creatures.mesh(k, Creatures.Act.STAND, 0, 0)); assertEquals(0, b[1], .02, k + " floats or sinks"); assertEquals(-b[0], b[3], .13, k + " is lopsided"); assertTrue(b[5] > -b[2] * .8, k + " looks along +Z"); tall.put(k, b[4]); }
        assertTrue(tall.get(Creatures.Kind.COW) > tall.get(Creatures.Kind.SHEEP) && tall.get(Creatures.Kind.SHEEP) > tall.get(Creatures.Kind.CHICKEN));
        assertTrue(bounds(Creatures.mesh(Creatures.Kind.SHORN_SHEEP, Creatures.Act.STAND, 0, 0))[4] < tall.get(Creatures.Kind.SHEEP));
    }
    @Test void posesAreHeldAndLegsKeepStepWithTheGround() {
        for (int fps : new int[]{30, 60, 144}) {
            Creatures.Look c = new Creatures.Look(Creatures.Kind.CHICKEN); c.act = Creatures.Act.WALK; int changes = 0, was = -1; Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < fps * 3; i++) { c.advance(1.0 / fps, .7 / fps); if (c.pose != was) changes++; was = c.pose; seen.add(c.pose); }
            assertTrue(changes >= 24 && changes <= 31, fps + " fps: " + changes + " poses in three seconds"); assertEquals(8, seen.size());
        }
        Creatures.Look still = new Creatures.Look(Creatures.Kind.COW); still.act = Creatures.Act.WALK; still.advance(.2, 0); int p = still.pose; for (int i = 0; i < 100; i++) still.advance(.02, 0); assertEquals(p, still.pose, "no walking on the spot");
        still.act = Creatures.Act.HURT; still.advance(.001, 0); assertEquals(0, still.pose);
    }
    @Test void hidesAreThere() throws Exception {
        for (String h : Creatures.HIDES) try (var in = getClass().getResourceAsStream("/textures/" + h + ".png")) { assertNotNull(in, h); var i = ImageIO.read(in); assertEquals(32, i.getWidth()); assertEquals(32, i.getHeight()); }
    }
    @Test void lightIsFullOutsideDarkInsideAndWarmNearLava() {
        World w = new World(); for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.put(new Chunk(cx, cz)); assertArrayEquals(new float[]{1, 0}, Creatures.light(w, .5, 10, .5));
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) w.set(x, 14, z, Block.STONE); assertArrayEquals(new float[]{0, 0}, Creatures.light(w, .5, 10, .5));
        w.set(2, 10, 0, Block.LAVA); assertEquals(13 / 15f, Creatures.light(w, .5, 10, .5)[1], 1e-6); assertTrue(Creatures.light(w, 9.5, 10, .5)[0] > .5);
    }
    /** They are drawn apart from the body, so that they reach down a slope. */
    @Test void theFirstFacesAreTheLegs() {
        for (var k : Creatures.Kind.values()) for (int pose = 0; pose < 8; pose++) {
            float[] v = Creatures.mesh(k, Creatures.Act.WALK, pose, 0); int end = Creatures.legs(k, Creatures.Act.WALK) * 4 * Mesher.FLOATS; double high = 0, low = 9;
            for (int i = 0; i < v.length; i += Mesher.FLOATS) if (i < end) high = Math.max(high, v[i + 1]); else low = Math.min(low, v[i + 1]); assertTrue(high < .75, k + " legs to " + high); assertTrue(low > .1, k + " body from " + low);
        }
    }
}
