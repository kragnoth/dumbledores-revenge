package jaffa.client;

import static org.junit.jupiter.api.Assertions.*;
import jaffa.core.*;
import jaffa.core.Avatar.Part;
import java.util.*;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class FigureTest {
    /** Lowest and highest x, y, z of the whole figure, in sixteenths. */
    private static float[] size(Avatar a, Figure.Pose pose) {
        float[] s = {99, 99, 99, -99, -99, -99}; float[][] limbs = Figure.build(a); Matrix3f turn = new Matrix3f();
        for (Figure.Limb l : Figure.Limb.values()) { if (l == Figure.Limb.OWN_ARM) continue; float[] v = limbs[l.ordinal()]; Vector3f at = Figure.place(pose, l, new Matrix3f(), turn); for (int i = 0; i < v.length; i += Mesher.FLOATS) { Vector3f p = turn.transform(new Vector3f(v[i], v[i + 1], v[i + 2])).add(at).mul(16); for (int k = 0; k < 3; k++) { assertTrue(Float.isFinite(p.get(k))); s[k] = Math.min(s[k], p.get(k)); s[k + 3] = Math.max(s[k + 3], p.get(k)); } } }
        return s;
    }
    private static final Figure.Pose STILL = new Figure.Pose(0, 0, 0, new double[7], new double[7], 0);

    @Test void everyChoiceStandsOnTheGroundAndFitsUnderTwoBlocks() {
        for (Part p : Part.values()) for (int i = 0; i < p.count(); i++) for (int hat = 0; hat < 2; hat++) { Avatar a = Avatar.PLAIN.with(Part.HAT, hat * 2).with(p, i); float[] s = size(a, STILL); String what = p + " " + i; assertEquals(0, s[1], 1e-3, what); assertTrue(s[4] > 27.9 && s[4] <= 32.01, what + " is " + s[4] + " high"); assertTrue(s[0] > -9.5 && s[3] < 9.5, what + " is too wide"); }
    }
    @Test void everyChoiceCanBeSeen() {
        Avatar all = Avatar.PLAIN.with(Part.HAT, 1).with(Part.HAIR, 5).with(Part.BACK, 1).with(Part.TOP, 0);
        for (Part p : Part.values()) { Set<Integer> seen = new HashSet<>(); for (int i = 0; i < p.count(); i++) { int h = 0; for (float[] v : Figure.build((p == Part.HAIR ? all.with(Part.HAT, 0) : all).with(p, i))) for (float f : v) h = h * 31 + Float.floatToRawIntBits(f); seen.add(h); } assertEquals(p.count(), seen.size(), p.name()); }
    }
    @Test void theFeetStayNearTheGroundInStride() {
        for (Figure.Act act : List.of(Figure.Act.STAND, Figure.Act.WALK, Figure.Act.RUN)) for (double r = 0; r < 1; r += .05) { float low = size(Avatar.PLAIN, Figure.pose(act, r, Double.NaN, 0, 0))[1]; assertTrue(low > -2 && low < 1.5, act + " at " + r + ": " + low); }
    }
    @Test void armsSwingForwardAndTheHeadLooksDown() {
        Matrix3f turn = new Matrix3f(); Figure.place(Figure.pose(Figure.Act.STAND, 0, 1, 0, 0), Figure.Limb.RIGHT_ARM, new Matrix3f(), turn); assertTrue(turn.transform(new Vector3f(0, -1, 0)).z > .3);
        Figure.place(Figure.pose(Figure.Act.STAND, 0, Double.NaN, 40, 0), Figure.Limb.HEAD, new Matrix3f(), turn); assertTrue(turn.transform(new Vector3f(0, 0, 1)).y < -.5);
        assertTrue(Figure.Limb.RIGHT_ARM.x < 0, "looking along +Z, the right hand is on the side of -X");
    }

    private static World room(double wall) { World w = new World(); w.put(new Chunk(0, 0)); for (int y = 0; y < 20; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) if (y < 10 || z >= wall) w.set(x, y, z, Block.STONE); return w; }
    @Test void itStandsOnTheGroundAndJumpsAboveIt() {
        World w = room(99); Body b = new Body(Rules.PLAYER_WIDTH, Rules.PLAYER_HEIGHT); b.x = b.z = 8; b.y = 10; assertTrue(Figure.stands(w, b)); b.vy = 6; assertFalse(Figure.stands(w, b), "just leaving"); b.vy = 0; b.y = 10.3; assertFalse(Figure.stands(w, b));
    }
    @Test void theCameraStopsBeforeAWall() {
        Player p = new Player(); p.body.x = 8; p.body.y = 10; p.body.z = 8; // looks along -Z, so the wall is behind
        World open = room(99), wall = room(10); double[] at = Camera.BEHIND.place(open, p); assertEquals(4, at[3], .01); assertEquals(12, at[2], .01);
        at = Camera.BEHIND.place(wall, p); assertTrue(at[2] > 9 && at[2] < 9.9, "stops at " + at[2]); assertArrayEquals(new double[]{8, p.eyeY(), 8, 0}, Camera.EYES.place(wall, p));
        p.yaw = 180; assertTrue(Camera.FRONT.place(wall, p)[2] < 9.9); p.yaw = 0; assertEquals(4, Camera.FRONT.place(open, p)[2], .01); p.pitch = 90; assertTrue(Camera.FRONT.place(open, p)[1] > 10);
    }
}
