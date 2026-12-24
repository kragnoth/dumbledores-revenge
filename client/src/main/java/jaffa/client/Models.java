package jaffa.client;

import jaffa.core.Block;
import jaffa.core.Tune;
import java.util.*;
import org.joml.*;
import org.joml.Math;

/** Machine shapes, made of a few boxes each. All are drawn round the origin with their shaft along Y; sizes are in sixteenths of a block. */
final class Models {
    enum Part { SHAFT, HALF_UP, HALF_DOWN, COG, LARGE_COG, WHEEL, CHAIN_CASE, GEARBOX_CASE, MOTOR_CASE, PRESS_CASE, PRESS_HEAD, CRUSHER, CRAFTER_CASE, CRAFTER_GEAR, BELT, FUNNEL_IN, FUNNEL_OUT, ARM, SPRING_BASE, SPRING_COIL, SPRING_PLATE, SPRING_ARROW, PEG_DRUM, CHIME, /** not a machine: underside at 0, pointing to -Z */ RAFT }

    static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
    private static final int STEEL = Textures.layer(Block.SHAFT, 1), GEAR = Textures.layer(Block.COG, 1), WOOD = Textures.layer(Block.WATER_WHEEL, 1), CASE = Textures.layer(Block.GEARBOX, 1), MOTOR = Textures.layer(Block.MOTOR, 1), CRUSHER = Textures.layer(Block.CRUSHING_WHEEL, 1), WINDOW = Textures.layer(Block.CRAFTER, 1);
    private static final int FUNNEL = Textures.layer(Block.FUNNEL_IN, 1); /** the fraction makes it slide, see world.vert */ private static final float RUNNING = Textures.layer(Block.BELT, 0) + .15f;
    private float[] v = new float[1 << 12]; private int n; private Matrix3f base = new Matrix3f();

    /** Turns the Y axis onto the given one. */
    static Matrix3f towards(int axis) { Matrix3f m = new Matrix3f(); return axis == 0 ? m.rotateZ(-Math.PI_OVER_2_f) : axis == 2 ? m.rotateX(Math.PI_OVER_2_f) : m; }

    /** Turns the Y axis onto one of the {@link jaffa.core.Funnels#SIDES}. */
    static Matrix3f onto(int side) { float q = Math.PI_OVER_2_f; Matrix3f m = new Matrix3f(); return switch (side) { case 0 -> m.rotateX(2 * q); case 2 -> m.rotateZ(-q); case 3 -> m.rotateZ(q); case 4 -> m.rotateX(q); case 5 -> m.rotateX(-q); default -> m; }; }

    static float[] build(Part p) { Models m = new Models(); m.add(p); return Arrays.copyOf(m.v, m.n); }

    /** The machine as it looks in the hand, shrunk to fit one block. */
    static float[] icon(Block b) {
        Models m = new Models(); float size = 1;
        switch (b) {
            case SHAFT -> m.add(Part.SHAFT);
            case COG -> m.add(Part.COG);
            case LARGE_COG -> { m.add(Part.LARGE_COG); size = .52f; }
            case WATER_WHEEL -> { m.base = towards(2); m.add(Part.WHEEL); size = .4f; }
            case GEARBOX -> m.add(Part.GEARBOX_CASE);
            case CHAIN_DRIVE -> { m.base = towards(2); m.add(Part.CHAIN_CASE); }
            case PRESS -> { m.base = towards(2); m.add(Part.PRESS_CASE); m.base = new Matrix3f(); m.add(Part.PRESS_HEAD); size = .85f; }
            case CRUSHING_WHEEL -> { m.base = towards(2); m.add(Part.CRUSHER); size = .55f; }
            case CRAFTER -> { m.base = towards(2); m.add(Part.CRAFTER_CASE); m.add(Part.CRAFTER_GEAR); size = .92f; }
            case BELT -> { m.add(Part.BELT); size = .95f; }
            case SPRING_PAD -> { for (Part p : new Part[]{Part.SPRING_BASE, Part.SPRING_COIL, Part.SPRING_ARROW}) { int from = m.n; m.add(p); float up = p == Part.SPRING_BASE ? -5 / 16f : p == Part.SPRING_COIL ? -1 / 16f : 4 / 16f; for (int i = from; i < m.n; i += Mesher.FLOATS) m.v[i + 1] += up; } size = .95f; }
            case FUNNEL_IN, FUNNEL_OUT -> { m.add(b == Block.FUNNEL_IN ? Part.FUNNEL_IN : Part.FUNNEL_OUT); size = .9f; }
            case PEG_DRUM -> { m.base = towards(0); m.add(Part.PEG_DRUM); for (int i = 0; i < Tune.STEPS; i++) m.peg(i, i * 7 % Tune.NOTES); }
            case CHIME -> { m.base = towards(0); m.add(Part.CHIME); for (int i = 0; i < Tune.NOTES; i++) m.tongue(i); }
            default -> { m.base = towards(2); m.add(Part.MOTOR_CASE); }
        }
        for (int i = 0; i < m.n; i += Mesher.FLOATS) for (int k = 0; k < 3; k++) m.v[i + k] *= size;
        return Arrays.copyOf(m.v, m.n);
    }

    /** A material as a thin upright card, one block tall, seen from front and back. */
    static float[] card(int layer) {
        Models m = new Models(); float d = .03f;
        for (int side = 1; side >= -1; side -= 2) for (int c = 0; c < 4; c++) {
            int rx = c == 1 || c == 2 ? 1 : -1, up = c >= 2 ? 1 : -1;
            float[] out = {.5f * rx * side, .5f * up, d * side, rx > 0 ? 1 : 0, up > 0 ? 0 : 1, layer, 1, .95f, 0, Mesher.NO_TINT};
            System.arraycopy(out, 0, m.v, m.n, out.length); m.n += out.length;
        }
        return Arrays.copyOf(m.v, m.n);
    }

    /** The pegs of a tune, to be drawn on the drum. */
    static float[] pegs(Tune t) { Models m = new Models(); for (int s = 0; s < Tune.STEPS; s++) for (int i = 0; i < Tune.NOTES; i++) if (t.has(s, i)) m.peg(s, i); return Arrays.copyOf(m.v, m.n); }
    static float[] pegOf(int step, int note) { Models m = new Models(); m.peg(step, note); return Arrays.copyOf(m.v, m.n); }
    static float[] tongueOf(int note) { Models m = new Models(); m.tongue(note); return Arrays.copyOf(m.v, m.n); }
    private void peg(int step, int note) { float y = (note - 2) * Music.APART * 16, r = Music.RADIUS * 16; box(r - .5f, y - .6f, -.6f, r + 1.5f, y + .6f, .6f, -step * 360f / Tune.STEPS, Textures.PEG, Textures.PEG); }
    private void tongue(int note) { float y = (note - 2) * Music.APART * 16, l = 6.5f - note * .8f; box(-.35f, y - 1, -l, .35f, y + 1, l, 0, STEEL, STEEL); }
    /** A picture with a body: every dot at its edge gets a side, so a tool in the hand is not a sheet of paper. */
    static float[] thick(int layer) {
        boolean[] f = Textures.filled(layer); float d = .035f; List<float[]> q = new ArrayList<>();
        for (int j = 0; j < 32; j++) for (int i = 0; i < 32; i++) {
            if (!f[j * 32 + i]) continue; float x0 = i / 32f - .5f, x1 = x0 + 1 / 32f, y1 = .5f - j / 32f, y0 = y1 - 1 / 32f, u = (i + .5f) / 32, v = (j + .5f) / 32;
            if (i == 31 || !f[j * 32 + i + 1]) q.add(new float[]{u, v, x1, y0, d, x1, y0, -d, x1, y1, -d, x1, y1, d});
            if (i == 0 || !f[j * 32 + i - 1]) q.add(new float[]{u, v, x0, y0, -d, x0, y0, d, x0, y1, d, x0, y1, -d});
            if (j == 0 || !f[(j - 1) * 32 + i]) q.add(new float[]{u, v, x0, y1, d, x1, y1, d, x1, y1, -d, x0, y1, -d});
            if (j == 31 || !f[(j + 1) * 32 + i]) q.add(new float[]{u, v, x0, y0, -d, x1, y0, -d, x1, y0, d, x0, y0, d});
        }
        float[] flat = card(layer), out = Arrays.copyOf(flat, flat.length + q.size() * 4 * Mesher.FLOATS); int n = flat.length;
        for (int i = 0; i < flat.length; i += Mesher.FLOATS) out[i + 2] = Math.signum(flat[i + 2]) * d;
        for (float[] e : q) for (int c = 0; c < 4; c++) { float[] w = {e[2 + c * 3], e[3 + c * 3], e[4 + c * 3], e[0], e[1], layer, 1, .8f, 0, Mesher.NO_TINT}; System.arraycopy(w, 0, out, n, w.length); n += w.length; }
        return out;
    }

    private void add(Part p) {
        switch (p) {
            // A fist round the origin: palm, four fingers, thumb, cuff and sleeve. It runs along +Z to the shoulder.
            case ARM -> {
                Matrix4f m = new Matrix4f().rotateX(Math.PI_OVER_2_f).rotateY(.8f); int glove = Textures.GLOVE, sleeve = Textures.SLEEVE;
                taper(m, 2.6f, 2.1f, -.4f, 1.7f, 1.6f, 4.2f, glove);
                for (int i = 0; i < 4; i++) taper(new Matrix4f(m).translate(-2.1f + i * 1.4f, 0, 0), .665f, 2.3f, i == 0 ? -2.1f : i == 3 ? -1.9f : -2.4f, .7f, 2.6f, .6f, glove);
                taper(new Matrix4f(m).translate(-2.6f, .6f, -.2f).rotateZ(Math.toRadians(-24)), .7f, .9f, -2.9f, .9f, 1.1f, 1.8f, glove);
                taper(m, 2.4f, 2.4f, 4, 3, 3, 6.4f, sleeve); taper(m, 2.3f, 2.3f, 6.4f, 3.1f, 3.1f, 15, sleeve);
            }
            case SHAFT -> box(-2.5f, -8.2f, -2.5f, 2.5f, 8.2f, 2.5f, 0, STEEL, STEEL);
            case HALF_UP -> box(-2.5f, 0, -2.5f, 2.5f, 8.2f, 2.5f, 0, STEEL, STEEL);
            case HALF_DOWN -> box(-2.5f, -8.2f, -2.5f, 2.5f, 0, 2.5f, 0, STEEL, STEEL);
            case COG -> { add(Part.SHAFT); box(-5.5f, -2.5f, -5.5f, 5.5f, 2.5f, 5.5f, 22.5f, GEAR, GEAR); for (int i = 0; i < 4; i++) box(-9, -1.7f - i * .02f, -1.6f, 9, 1.7f + i * .02f, 1.6f, i * 45, GEAR, GEAR); }
            case LARGE_COG -> {
                add(Part.SHAFT); box(-4, -3, -4, 4, 3, 4, 0, GEAR, GEAR);
                for (int i = 0; i < 2; i++) box(-13, -1.2f - i * .02f, -2, 13, 1.2f + i * .02f, 2, i * 90, GEAR, GEAR);
                for (int i = 0; i < 8; i++) box(10.5f, -2.2f - i % 2 * .03f, -5.6f, 13.5f, 2.2f + i % 2 * .03f, 5.6f, i * 45, GEAR, GEAR);
                for (int i = 0; i < 16; i++) box(12, -1.7f, -1.5f, 16.8f, 1.7f, 1.5f, i * 22.5f, GEAR, GEAR);
            }
            case WHEEL -> {
                add(Part.SHAFT); box(-4, -7, -4, 4, 7, 4, 22.5f, WOOD, WOOD);
                for (int i = 0; i < 8; i++) {
                    box(3, -6, -1, 16, -4.5f, 1, i * 45, WOOD, WOOD); box(3, 4.5f, -1, 16, 6, 1, i * 45, WOOD, WOOD);
                    box(15, -7, -.8f, 23, 7, .8f, i * 45, WOOD, WOOD);
                    for (int s = -1; s <= 1; s += 2) box(15, s * 5.6f - .9f - i % 2 * .03f, -7.4f, 17.6f, s * 5.6f + .9f + i % 2 * .03f, 7.4f, i * 45 + 22.5f, WOOD, WOOD);
                }
            }
            case CHAIN_CASE -> box(-8, -8, -8, 8, 8, 8, 0, Textures.CHAIN, Textures.CASING_HOLE);
            case GEARBOX_CASE -> box(-8, -8, -8, 8, 8, 8, 0, Textures.CASING_HOLE, CASE);
            case PRESS_CASE -> box(-8, -8, -8, 8, 8, 8, 0, CASE, Textures.CASING_HOLE);
            // Not on the shaft: always upright.
            case PRESS_HEAD -> { box(-2, -8, -2, 2, 6, 2, 0, STEEL, STEEL); box(-6.5f, -11, -6.5f, 6.5f, -8, 6.5f, 0, CRUSHER, CRUSHER); }
            case CRUSHER -> {
                add(Part.SHAFT); box(-10, -7.8f, -10, 10, 7.8f, 10, 0, CRUSHER, CRUSHER); box(-10, -7.75f, -10, 10, 7.75f, 10, 45, CRUSHER, CRUSHER);
                for (int i = 0; i < 8; i++) box(9, -7, -2.2f, 15.8f, 7, 2.2f, i * 45 + 22.5f, STEEL, CRUSHER);
            }
            case CRAFTER_CASE -> box(-8, -8, -8, 8, 8, 8, 0, CASE, WINDOW);
            case CRAFTER_GEAR -> { for (int i = 0; i < 4; i++) box(-9.4f, -1.7f - i * .02f, -1.6f, 9.4f, 1.7f + i * .02f, 1.6f, i * 45, GEAR, GEAR); }
            // Lies flat and runs towards +Z when its shaft (along X) turns forwards.
            case BELT -> { box(-6.8f, -3, -8, 6.8f, 7.9f, 8, 0, Textures.layer(Block.BELT, 0), RUNNING); for (int s = -1; s <= 1; s += 2) box(s * 7.4f - .6f, -3.6f, -8, s * 7.4f + .6f, 8, 8, 0, GEAR, GEAR); }
            // The chest is above: things go in at the wide mouth, or come out of the narrow spout.
            case FUNNEL_IN -> { box(-5, 1, -5, 5, 8, 5, 0, STEEL, STEEL); box(-7.5f, -7.5f, -7.5f, 7.5f, 1, 7.5f, 0, FUNNEL, FUNNEL); }
            case FUNNEL_OUT -> { box(-7.5f, 0, -7.5f, 7.5f, 8, 7.5f, 0, FUNNEL, FUNNEL); box(-4, -7.5f, -4, 4, 0, 4, 0, STEEL, Textures.CASING_HOLE); }
            case RAFT -> {
                int bark = Textures.layer(Block.LOG, 1), rings = Textures.layer(Block.LOG, 0), planks = Textures.layer(Block.PLANKS, 1); Matrix3f was = base; base = towards(2);
                for (int i = 0; i < 5; i++) { float x = -12 + i * 4.8f, out = i % 2 == 0 ? 0 : 1.2f; box(x + .1f, -14 + out, -4.4f, x + 4.7f, 14 - out, 0, 0, bark, rings); }
                base = was; for (int s = -1; s <= 1; s += 2) box(-12.6f, 4.3f, s * 8 - 2, 12.6f, 5.6f, s * 8 + 2, 0, planks, planks);
                box(9.2f, 4, 11, 10.8f, 22, 12.6f, 0, bark, rings);
            }
            // Each lies with its middle at the origin; the renderer puts them where the spring is now.
            case SPRING_BASE -> box(-6.5f, -.7f, -6.5f, 6.5f, .7f, 6.5f, 0, STEEL, CRUSHER);
            case SPRING_COIL -> { for (int i = 0; i < 4; i++) box(3.4f, -.8f - i % 2 * .03f, -4.8f, 4.8f, .8f + i % 2 * .03f, 4.8f, i * 90, STEEL, STEEL); }
            case SPRING_PLATE -> box(-7.6f, -.9f, -7.6f, 7.6f, .9f, 7.6f, 0, Textures.SPRING_RIM, Textures.SPRING_TOP);
            case SPRING_ARROW -> box(-7.6f, -.9f, -7.6f, 7.6f, .9f, 7.6f, 0, Textures.SPRING_RIM, Textures.layer(Block.SPRING_PAD, 0));
            // Sixteen flat sides, one for each step, with a hole for every note.
            case PEG_DRUM -> {
                add(Part.SHAFT); float r = Music.RADIUS * 16, half = r * (float) Math.tan(Math.toRadians(180f / Tune.STEPS)); int wood = Textures.layer(Block.PEG_DRUM, 1);
                for (int i = 0; i < Tune.STEPS / 2; i++) box(-r, -7, -half, r, 7, half, i * 360f / Tune.STEPS, wood, wood);
                for (int i = 0; i < Tune.STEPS / 2; i++) for (int s = -1; s <= 1; s += 2) box(-r - .35f, s * 6.8f - .7f, -half - .1f, r + .35f, s * 6.8f + .7f, half + .1f, i * 360f / Tune.STEPS, STEEL, STEEL);
                for (int i = 0; i < Tune.STEPS / 2; i++) for (int k = -2; k <= 2; k++) box(-r - .03f, k * Music.APART * 16 - .55f, -.55f, r + .03f, k * Music.APART * 16 + .55f, .55f, i * 360f / Tune.STEPS, Textures.layer(Block.OIL, 1), wood);
            }
            // Two rails across, to hold the tongues.
            case CHIME -> { int wood = Textures.layer(Block.CHIME, 1); for (int s = -1; s <= 1; s += 2) box(-1.6f, -7.8f, s * 5 - 1, -.3f, 7.8f, s * 5 + 1, 0, wood, wood); for (int s = -1; s <= 1; s += 2) box(-2.2f, s * 7.2f - .8f, -8, .9f, s * 7.2f + .8f, 8, 0, wood, wood); }
            case MOTOR_CASE -> box(-8, -8, -8, 8, 8, 8, 0, MOTOR, Textures.MOTOR_HOLE);
        }
    }

    /** A box about the Y axis that changes its width: half sizes at the foot y0 and at the top y1. */
    private void taper(Matrix4f m, float x0, float z0, float y0, float x1, float z1, float y1, float layer) {
        int from = n; Matrix3f keep = base; base = new Matrix3f(); box(-1, y0, -1, 1, y1, 1, 0, layer, layer); base = keep; Vector3f p = new Vector3f();
        for (int i = from; i < n; i += Mesher.FLOATS) {
            boolean top = v[i + 1] * 16 > (y0 + y1) / 2; p.set(v[i] * (top ? x1 : x0), v[i + 1], v[i + 2] * (top ? z1 : z0));
            v[i + 3] = .5f + (v[i + 3] - .5f) * (top ? Math.max(x1, z1) : Math.max(x0, z0)); m.transformPosition(p.mul(16)).div(16); v[i] = p.x; v[i + 1] = p.y; v[i + 2] = p.z;
            v[i + 4] = Math.max(0, Math.min(1, v[i + 4]));
        }
    }
    private void box(float x0, float y0, float z0, float x1, float y1, float z1, float turn, float side, float end) {
        Matrix3f m = new Matrix3f(base).rotateY(Math.toRadians(turn)); float[] lo = {x0 / 16, y0 / 16, z0 / 16}, hi = {x1 / 16, y1 / 16, z1 / 16}; Vector3f p = new Vector3f();
        for (int f = 0; f < 6; f++) {
            int nx = N[f][0], ny = N[f][1], nz = N[f][2], ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
            for (int c = 0; c < 4; c++) {
                int r = c == 1 || c == 2 ? 1 : -1, u = c >= 2 ? 1 : -1, sx = nx + r * rx + u * ux, sy = ny + r * ry + u * uy, sz = nz + r * rz + u * uz;
                p.set(sx > 0 ? hi[0] : lo[0], sy > 0 ? hi[1] : lo[1], sz > 0 ? hi[2] : lo[2]);
                float tu = .5f + p.x * rx + p.y * ry + p.z * rz, tv = .5f - (p.x * ux + p.y * uy + p.z * uz);
                m.transform(p);
                if (n + Mesher.FLOATS > v.length) v = Arrays.copyOf(v, v.length * 2);
                float[] out = {p.x, p.y, p.z, tu, tv, f < 2 ? end : side, 1, f == 0 ? 1 : f == 1 ? .5f : f < 4 ? .8f : .64f, 0, Mesher.NO_TINT};
                System.arraycopy(out, 0, v, n, out.length); n += out.length;
            }
        }
    }
}
