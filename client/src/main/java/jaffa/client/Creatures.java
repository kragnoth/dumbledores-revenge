package jaffa.client;

import jaffa.core.*;
import java.util.*;
import org.joml.*;
import org.joml.Math;

/** Animals made of boxes. Every pose is a finished mesh that is held for a moment, as in old console games; only the place and the turn move smoothly.
 *  Models stand on their origin and look along +Z; sizes are in sixteenths of a block. Knows no OpenGL, see {@link CreatureView}. */
final class Creatures {
    enum Kind { COW, SHEEP, SHORN_SHEEP, PIG, CHICKEN }
    /** What a creature is seen doing, and in how many poses. FLAP is for the air: chickens beat their wings, the others kick. */
    enum Act {
        STAND(4), WALK(8), RUN(8), EAT(6), LIE(2), HURT(1), FLAP(4), /** a pig on a lily pad */ PERCH(4);
        final int poses; Act(int poses) { this.poses = poses; }
    }
    static final int COATS = 4;
    static final List<String> HIDES = hides();
    private static List<String> hides() { List<String> h = new ArrayList<>(); for (String a : List.of("cow", "sheep", "pig", "chicken")) for (int i = 0; i < COATS; i++) h.add("hide_" + a + "_" + i); h.add("hide_shorn"); h.add("hide_parts"); return List.copyOf(h); }
    /** New poses per second. */
    static final double RATE = 10;
    private static final int COW = 0, WOOL = 4, PIG = 8, FEATHER = 12, SHORN = 16;
    /** Squares of hide_parts, given as -1 - square. */
    private static final int EYE = -1, HORN = -2, HOOF = -3, SNOUT = -4, BEAK = -5, COMB = -6, DARK = -7, LEG = -9, HOLE = -10, MOUTH = -11, EAR = -12, TUFT = -13, PETAL = -8;

    /** One creature as it is seen. Whoever knows the creature sets place, turn, act and light; {@link #advance} picks the pose. */
    static final class Look {
        Kind kind; Act act = Act.STAND; int pose, coat; /** a foot came down since the last frame */ boolean stepped;
        double x, y, z; /** The angle whose sine is x and whose cosine is z. */ double facing;
        /** How the ground under the feet runs: how far below y it is, and how much it climbs per block to the front and to the side. */
        double sunk, nose, side; private double settle; private double[] under = {0, 0, 0};
        /** Light from the sky and from blocks, 0 to 1. */
        float sky = 1, warm;
        private double phase, held; private Act was = Act.STAND;
        Look(Kind kind) { this.kind = kind; }
        /** Height of the ground a bit in front of the middle. */
        double front(double far) { return y - sunk + nose * far; }
        /** Sets the feet on the ground, softly, so that a kerb is no jolt. Once a frame. */
        void stand(World w, double dt, boolean fresh) {
            if (fresh || (settle -= dt) <= 0) { settle = 1 / RATE; under = act == Act.FLAP || act == Act.PERCH ? new double[3] : Footing.under(w, x, y, z, facing, stance(kind)); }
            double k = fresh ? 1 : 1 - Math.exp(-dt * 14); sunk += (under[0] - sunk) * k; nose += (under[1] - nose) * k; side += (under[2] - side) * k;
        }
        /** Once a frame. @param walked blocks gone since the last call: the feet keep step with the ground */
        void advance(double dt, double walked) {
            stepped = false; phase += switch (act) { case WALK, RUN -> walked / stride(kind, act); case EAT -> dt * RATE / act.poses * .8; case FLAP -> dt * RATE / act.poses; default -> dt / 2.4; };
            if (act != was) { was = act; phase = 0; held = 1 / RATE; }
            if ((held += dt) < 1 / RATE) return;
            held %= 1 / RATE; int before = pose; pose = (int) Math.floor((phase - Math.floor(phase)) * act.poses);
            stepped = (act == Act.WALK || act == Act.RUN) && before / 4 != pose / 4;
        }
    }
    /** Blocks covered by one round of the legs: walking, just as far as the feet reach (4 x leg x sine of the swing), so that they do not slide; running, further, for the leaps. */
    static double stride(Kind k, Act a) { boolean run = a == Act.RUN; return switch (k) { case COW -> run ? 2.4 : .99; case SHEEP, SHORN_SHEEP -> run ? 1.7 : .88; case PIG -> run ? 1.45 : .6; case CHICKEN -> run ? .95 : .62; }; }

    /** How far the feet stand to the side and to the front, in blocks. */
    static double[] stance(Kind k) { return switch (k) { case COW -> new double[]{.29, .48}; case SHEEP, SHORN_SHEEP -> new double[]{.19, .31}; case PIG -> new double[]{.2, .3}; case CHICKEN -> new double[]{.1, .1}; }; }

    /** About the light at a place, from 0 to 1: sky, then blocks. Near enough for something that moves; blocks have the exact light in their mesh. */
    static float[] light(World w, double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y + .5), bz = (int) Math.floor(z); float sky = 0, warm = 0;
        for (int r = 0; r <= 6 && sky == 0; r += 2) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (sky == 0 && open(w, bx + d[0] * r, by, bz + d[1] * r)) sky = 1 - r / 15f;
        for (int dy = -4; dy <= 4; dy++) for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) { int l = w.get(bx + dx, by + dy, bz + dz).light; if (l > 0) warm = Math.max(warm, (l - Math.abs(dx) - Math.abs(dy) - Math.abs(dz)) / 15f); }
        return new float[]{sky, warm};
    }
    private static boolean open(World w, int x, int y, int z) { if (w.get(x, y, z).opaque()) return false; for (int up = y; up < Chunk.HEIGHT; up++) if (w.get(x, up, z).opaque()) return false; return true; }

    // ---- shapes ----

    private float[] v = new float[1 << 13]; private int n; private final Matrix4fStack at = new Matrix4fStack(8);
    /** Swings from -1 to 1 through one round of poses. */
    private float swing(float shift) { return Math.sin((t + shift) * 2 * Math.PI_f); }
    private float t; private Act act; private int coat;

    static float[] mesh(Kind kind, Act act, int pose, int coat) {
        Creatures c = new Creatures(); c.act = act; c.coat = coat; c.t = java.lang.Math.floorMod(pose, act.poses) / (float) act.poses;
        switch (kind) { case COW -> c.cow(); case SHEEP -> c.sheep(true); case SHORN_SHEEP -> c.sheep(false); case PIG -> c.pig(); case CHICKEN -> c.chicken(); }
        return Arrays.copyOf(c.v, c.n);
    }
    /** How many faces at the start of a mesh are legs. None when it lies on them. */
    static int legs(Kind k, Act a) { return a == Act.LIE ? 0 : k == Kind.CHICKEN ? 2 * 3 * 6 : 4 * 2 * 6; }
    /** Everything drawn inside turns about a point: first up and down, then left and right, then sideways, in degrees. */
    private void joint(float x, float y, float z, float nod, float turn, float tilt, Runnable inside) {
        at.pushMatrix(); at.translate(x, y, z).rotateY(Math.toRadians(turn)).rotateX(Math.toRadians(nod)).rotateZ(Math.toRadians(tilt)); inside.run(); at.popMatrix();
    }
    private boolean lies() { return act == Act.LIE; }
    /** How far the body sinks or bobs. */
    private float bob(float size) { return act == Act.WALK ? Math.abs(swing(0)) * size : act == Act.RUN ? Math.abs(swing(0)) * size * 2.4f : act == Act.STAND ? Math.max(0, swing(0)) * size * .3f : act == Act.HURT ? -size : 0; }
    /** Four legs, opposite corners together; at a run the front pair and the back pair. */
    private void legs(float hip, float x, float front, float back, float w, int hide, float hoof) {
        for (int i = 0; i < 4; i++) {
            boolean ahead = i < 2; int side = i % 2 == 0 ? -1 : 1; float shift = act == Act.RUN ? (ahead ? 0 : .5f) + side * .04f : (ahead == (side < 0)) ? 0 : .5f;
            float nod = switch (act) { case WALK -> swing(shift) * 26; case RUN -> swing(shift) * 46; case HURT -> ahead ? -24 : 22; case FLAP -> swing(shift) * 30; case EAT -> ahead ? -9 * side : 0; default -> 0; };
            if (lies()) { joint(side * x, w, ahead ? front : back, ahead ? -88 : 88, side * 8, 0, () -> leg(w, hip * .72f, hide, hoof)); continue; }
            joint(side * x, hip, ahead ? front : back, nod, 0, 0, () -> leg(w, hip, hide, hoof));
        }
    }
    private void leg(float w, float length, int hide, float hoof) { box(-w, -length + hoof, -w, w, 1.5f, w, hide); box(-w - .25f, -length, -w - .25f, w + .25f, -length + hoof, w + .45f, HOOF); }
    private void eyes(float x, float y, float z, float s) { for (int k = -1; k <= 1; k += 2) box(k * x - .35f, y, z, k * x + .35f, y + s, z + s, EYE); }

    /** Broad and low, hair to the knees, a fringe over the eyes and wide horns. */
    private void cow() {
        float down = lies() ? -7.5f : 0, up = bob(.6f) + down; float graze = act == Act.EAT ? 1 : 0; int horn = coat == 2 ? DARK : HORN; // pale horns vanish against the white coat
        legs(9, 4.6f, 7.5f, -8, 2, COW, 2);
        joint(0, up, 0, act == Act.RUN ? swing(.1f) * 4 : 0, 0, act == Act.WALK ? swing(.25f) * 1.5f : 0, () -> {
            box(-7, 9, -11, 7, 20, 9, COW); box(-6, 19, 1, 6, 22.5f, 9.5f, COW); // the hump over the shoulders
            for (int k = -1; k <= 1; k += 2) { float s = k; joint(k * 7, 11, -1, 0, 0, s * (6 + Math.abs(swing(.2f)) * (act == Act.STAND || lies() ? 0 : 5)), () -> box(-.6f, -5, -9.5f, .6f, 1, 9, COW)); }
            joint(0, 18.5f, -11, 12 + swing(.3f) * (act == Act.STAND ? 6 : 14), 0, swing(0) * 10, () -> { box(-.8f, -9, -1, .8f, 0, .6f, COW); box(-1.5f, -13, -1.7f, 1.5f, -8, 1.3f, COW); });
            joint(0, 17, 9, graze * (58 + Math.max(0, swing(0)) * 9) + (act == Act.HURT ? -20 : lies() ? 10 : swing(.1f) * (act == Act.STAND ? 2 : 4)), act == Act.STAND ? swing(.5f) * 7 : 0, 0, () -> {
                box(-4, -4, -1, 4, 4.5f, 4, COW); box(-4.2f, -3.5f, 3, 4.2f, 5, 10, COW); box(-3.3f, -4.5f, 9.5f, 3.3f, 1, 14, TUFT); box(-3.6f, -3.7f, 13, 3.6f, .2f, 14.8f, SNOUT);
                for (int k = -1; k <= 1; k += 2) {
                    int s = k; box(k * 1.9f - .6f, -2.3f, 14.7f, k * 1.9f + .6f, -1.1f, 15, HOLE); joint(k * 4, 2.6f, 5, 0, 0, s * -24, () -> box(s > 0 ? 0 : -5, -1.8f, -1, s > 0 ? 5 : 0, 1, .4f, COW));
                    joint(k * 3.6f, 4.6f, 5.2f, 0, 0, 0, () -> { box(s > 0 ? 0 : -5.5f, -1, -1, s > 0 ? 5.5f : 0, 1, 1, horn); box(s > 0 ? 4.6f : -6.3f, -.8f, -.8f, s > 0 ? 6.3f : -4.6f, 4, .8f, horn); box(s > 0 ? 5.6f : -6.7f, 3.4f, -.5f, s > 0 ? 6.7f : -5.6f, 6.4f, .5f, horn); });
                }
                eyes(4.1f, 1, 7.4f, 1.6f); joint(0, 5, 9.6f, act == Act.HURT ? -30 : swing(.4f) * 5, 0, 0, () -> { box(-4, -5.5f, 0, -.4f, .8f, 1, COW); box(-.8f, -4.3f, .1f, 3.9f, .8f, 1.2f, COW); }); box(-3.4f, 4.5f, 4, 3.4f, 6.4f, 10.4f, COW);
            });
        });
    }

    /** Woolly: a cloud with a dark face. Shorn: half as wide, with bony legs. */
    private void sheep(boolean woolly) {
        int hide = woolly ? WOOL : SHORN; float down = lies() ? -6 : 0, graze = act == Act.EAT ? 1 : 0;
        legs(8, woolly ? 3.4f : 2.6f, 5, -5, 1.1f, DARK, 1.4f);
        joint(0, bob(.6f) + down, 0, act == Act.RUN ? swing(.1f) * 6 : 0, 0, 0, () -> {
            if (woolly) { box(-5.5f, 6.5f, -8, 5.5f, 17, 7, WOOL); box(-6.8f, 8, -6.5f, 6.8f, 15.5f, 5.5f, WOOL); box(-4.5f, 8, -9.3f, 4.5f, 15.8f, 8, WOOL); box(-4.3f, 16, -6, 4.3f, 18.2f, 5, WOOL); }
            else { box(-3.6f, 7, -7, 3.6f, 14, 6.5f, SHORN); box(-3, 13.5f, -5, 3, 14.6f, 5, SHORN); }
            joint(0, woolly ? 13 : 12, woolly ? -9 : -7, 24 + swing(.2f) * 12, swing(0) * 18, 0, () -> box(-1.2f, -4, -1.2f, 1.2f, .5f, .8f, hide));
            joint(0, woolly ? 14.5f : 13, 6.5f, graze * (74 + Math.max(0, swing(0)) * 10) + (act == Act.HURT ? -24 : swing(.1f) * 3) - (graze > 0 ? 0 : 6), act == Act.STAND ? swing(.5f) * 9 : 0, 0, () -> {
                box(-2.4f, -3, -1.5f, 2.4f, 3, 3.5f, hide); box(-2.5f, -1.8f, 3, 2.5f, 3.6f, 7.4f, DARK); box(-2, -2, 7, 2, 2, 9.6f, DARK); box(-1.2f, .2f, 9.5f, 1.2f, 1.3f, 9.9f, SNOUT); eyes(2.55f, 1.5f, 5.2f, 1.2f);
                if (woolly) { box(-2.9f, 2.6f, 1.6f, 2.9f, 5.2f, 6.4f, WOOL); box(-1.8f, 4.6f, 2.4f, 1.8f, 6.2f, 5.4f, WOOL); }
                for (int k = -1; k <= 1; k += 2) { int s = k; joint(k * 2.3f, 2.6f, 4, 0, 0, s * (-22 + swing(.4f) * 6), () -> box(s > 0 ? 0 : -3.8f, -.9f, -.6f, s > 0 ? 3.8f : 0, .7f, .5f, DARK)); }
            });
        });
    }

    /** A barrel on short legs, all snout and ears. */
    private void pig() {
        float down = lies() ? -4 : 0, graze = act == Act.EAT ? 1 : 0;
        boolean perch = act == Act.PERCH; legs(5.5f, perch ? 1.6f : 3, perch ? 2.4f : 5.2f, perch ? -2 : -5, 1.5f, PIG, 1.4f);
        joint(0, bob(.5f) + down, 0, act == Act.RUN ? swing(.1f) * 6 : 0, 0, act == Act.WALK || perch ? swing(.25f) * 2.5f : 0, () -> {
            box(-5, 4, -7.5f, 5, 13, 6.5f, PIG); box(-4.2f, 3, -5.5f, 4.2f, 13.8f, 5, PIG); box(-4, 5, -8.6f, 4, 12.2f, -7, PIG);
            joint(0, 10.8f, -8.5f, swing(.2f) * 14, swing(0) * 20, 0, () -> { box(-.6f, -.6f, -1.8f, .6f, .6f, 0, PIG); box(-.6f, 0, -2.6f, 1.6f, 1.1f, -1.4f, PIG); box(.6f, .8f, -3.2f, 1.6f, 2.4f, -2.2f, PIG); });
            joint(0, 9.6f, 6, graze * (34 + swing(0) * 12) + (act == Act.HURT ? -26 : swing(.1f) * 3), act == Act.STAND ? swing(.5f) * 8 : graze * swing(.25f) * 10, 0, () -> {
                box(-3.9f, -4, -.5f, 3.9f, 3.8f, 5.5f, PIG); box(-2.9f, -4, 5, 2.9f, 1, 7.6f, PIG); box(-2.3f, -3.3f, 7, 2.3f, .5f, 9.4f, SNOUT); box(-2, -4.4f, 5.4f, 2, -3.7f, 8, MOUTH);
                for (int k = -1; k <= 1; k += 2) { int s = k; box(k * 1 - .45f, -2, 9.3f, k * 1 + .45f, -.8f, 9.55f, HOLE); joint(k * 2.9f, 3.9f, 3.4f, 112 + swing(.4f) * 9, 0, s * -16, () -> { box(-1.7f, 0, -.5f, 1.7f, 2.8f, .4f, PIG); box(-1.1f, 2.6f, -.45f, 1.1f, 4, .35f, EAR); }); }
                eyes(3.95f, .8f, 3.4f, 1.1f);
                // It wears one of the lilies.
                if (perch) joint(2.6f, 4, 2, 0, 20, -14, () -> { for (int i = 0; i < 4; i++) joint(0, .4f, 0, 0, i * 90 + 45, 0, () -> joint(0, 0, .5f, -34, 0, 0, () -> box(-.9f, 0, 0, .9f, .5f, 2.6f, PETAL))); box(-.7f, .2f, -.7f, .7f, 1.5f, .7f, LEG); });
            });
        });
    }

    /** A plump drop on thin legs. The head stays put for half a step, then jerks forward. */
    private void chicken() {
        float down = lies() ? -3.4f : 0, beat = act == Act.FLAP || act == Act.HURT ? 1 : 0;
        for (int k = -1; k <= 1; k += 2) {
            if (lies()) continue; int s = k; float nod = act == Act.WALK || act == Act.RUN ? swing(k > 0 ? 0 : .5f) * (act == Act.RUN ? 52 : 34) : beat * 40;
            joint(k * 1.5f, 4.4f, -.2f, nod, 0, 0, () -> { box(-.45f, -4, -.45f, .45f, .4f, .45f, LEG); box(-1.2f, -4.4f, -.6f, 1.2f, -3.8f, 1.9f, LEG); box(-.35f, -4.35f, -1.7f, .35f, -3.85f, -.4f, LEG); });
        }
        joint(0, bob(.5f) + down, 0, act == Act.EAT ? 26 : act == Act.FLAP ? -14 : 0, 0, act == Act.WALK ? swing(0) * 5 : 0, () -> {
            box(-2.9f, 3.8f, -3.6f, 2.9f, 9, 3, FEATHER); box(-2.4f, 4.6f, 2.4f, 2.4f, 9.4f, 4, FEATHER); box(-2.2f, 6, -4.8f, 2.2f, 9.6f, -3, FEATHER);
            joint(0, 8.6f, -4.2f, 34 + swing(.2f) * 5, 0, 0, () -> { box(-.5f, 0, -1, .5f, 5, 1.2f, FEATHER); for (int k = -1; k <= 1; k += 2) { int s = k; joint(0, 0, 0, 0, 0, s * -20, () -> box(-.45f, 0, -.9f, .45f, 4.3f, 1, FEATHER)); } });
            for (int k = -1; k <= 1; k += 2) { int s = k; joint(k * 2.9f, 8.6f, .4f, 0, 0, s * (4 + beat * (58 + swing(0) * 52)), () -> { box(s > 0 ? 0 : -.8f, -4.2f, -3.4f, s > 0 ? .8f : 0, .3f, 2.2f, FEATHER); box(s > 0 ? 0 : -.7f, -3.4f, -4.6f, s > 0 ? .7f : 0, -.6f, -3.2f, FEATHER); }); }
            float peck = act == Act.EAT ? 62 + Math.max(0, swing(0)) * 40 : act == Act.HURT ? -24 : 0, thrust = act == Act.WALK || act == Act.RUN ? (t * 2 % 1 < .5f ? .9f : -.5f) : 0;
            joint(0, 8.6f, 2.8f + thrust, peck, act == Act.STAND ? Math.signum(swing(.1f)) * 16 : 0, 0, () -> {
                box(-1.4f, -1, -1.2f, 1.4f, 4, 1.5f, FEATHER); box(-1.6f, 3, -1.3f, 1.6f, 6.4f, 2.2f, FEATHER); box(-.8f, 4, 2, .8f, 5.2f, 4, BEAK); box(-.6f, 2.4f, 1.9f, .6f, 4, 2.9f, COMB);
                box(-.4f, 6.2f, -1.2f, .4f, 7.4f, 1.9f, COMB); box(-.38f, 7.2f, -.2f, .38f, 8.2f, .8f, COMB); box(-.38f, 7.1f, 1, .38f, 7.8f, 1.7f, COMB); eyes(1.65f, 4.7f, .4f, .9f);
            });
        });
    }

    /** A hide runs on over the box, 32 dots to a block; a square of hide_parts is stretched over every face. */
    private void box(float x0, float y0, float z0, float x1, float y1, float z1, int hide) {
        float[] lo = {x0, y0, z0}, hi = {x1, y1, z1}; Vector3f p = new Vector3f(); int square = -1 - hide; float layer = Textures.HIDES[hide < 0 ? HIDES.size() - 1 : hide == SHORN ? hide : hide + coat];
        if (n + 24 * Mesher.FLOATS > v.length) v = Arrays.copyOf(v, v.length * 2);
        for (int[] d : Models.N) {
            int nx = d[0], ny = d[1], nz = d[2], ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
            for (int c = 0; c < 4; c++) {
                int r = c == 1 || c == 2 ? 1 : -1, u = c >= 2 ? 1 : -1, sx = nx + r * rx + u * ux, sy = ny + r * ry + u * uy, sz = nz + r * rz + u * uz;
                p.set(sx > 0 ? hi[0] : lo[0], sy > 0 ? hi[1] : lo[1], sz > 0 ? hi[2] : lo[2]);
                float tu = hide < 0 ? (square % 4 + (r > 0 ? .97f : .03f)) / 4 : .5f + (p.x * rx + p.y * ry + p.z * rz) / 16, tv = hide < 0 ? (square / 4 + (u > 0 ? .03f : .97f)) / 4 : .5f - (p.x * ux + p.y * uy + p.z * uz) / 16;
                at.transformPosition(p);
                float[] out = {p.x / 16, p.y / 16, p.z / 16, tu, tv, layer, 1, ny > 0 ? 1 : ny < 0 ? .5f : nz != 0 ? .8f : .64f, 0, Mesher.NO_TINT};
                System.arraycopy(out, 0, v, n, out.length); n += out.length;
            }
        }
    }
}
