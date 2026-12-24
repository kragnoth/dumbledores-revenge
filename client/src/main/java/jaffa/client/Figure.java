package jaffa.client;

import jaffa.core.*;
import jaffa.core.Avatar.Part;
import java.util.*;
import org.joml.*;
import org.joml.Math;

/** The player as others see them: plain coloured boxes on six limbs. It stands on its origin and looks along +Z, so its right hand is on the side of -X; sizes are in sixteenths of a block. Knows no OpenGL. */
final class Figure {
    enum Limb {
        TORSO(0, 10, 0), HEAD(0, 20, 0), RIGHT_ARM(-6.6f, 18, 0), LEFT_ARM(6.6f, 18, 0), RIGHT_LEG(-2.75f, 9.5f, 0), LEFT_LEG(2.75f, 9.5f, 0), /** only seen through the player's own eyes, laid out like {@link Models.Part#ARM} */ OWN_ARM(0, 0, 0);
        /** Where it turns. */
        final float x, y, z; Limb(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    }
    enum Act { STAND, WALK, RUN, JUMP, SWIM }
    private static final int DARK = 0x17151A, WHITE = 0xF4EEDF, STEEL = 0x9DA6AD, BRASS = 0xC8963E, GLASS = 0x6FB3BF, STRAW = 0xD9B45A;
    private static final int[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};

    private final Avatar a; private final float[][] v = new float[Limb.values().length][1024]; private final int[] n = new int[Limb.values().length];
    /** Hair ends here under a hat. */
    private float top = 99;
    private Figure(Avatar a) { this.a = a; }

    /** The boxes of each {@link Limb} around its joint, in the layout of {@link Mesher}. */
    static float[][] build(Avatar a) { Figure f = new Figure(a); f.head(); f.torso(); f.legs(); f.arms(); float[][] out = new float[f.v.length][]; for (int i = 0; i < out.length; i++) out[i] = Arrays.copyOf(f.v[i], f.n[i]); return out; }

    // ---- boxes ----

    static int shade(int rgb, double k) { int r = 0; for (int s = 16; s >= 0; s -= 8) r |= (int) Math.min(255, (rgb >> s & 255) * k) << s; return r; }
    static int blend(int a, int b, double k) { int r = 0; for (int s = 16; s >= 0; s -= 8) r |= (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s; return r; }
    /** The shader takes half of the colour. */
    private static float tint(int rgb) { return Float.intBitsToFloat(0x3F << 24 | (rgb & 255) >> 1 << 16 | (rgb >> 8 & 255) >> 1 << 8 | (rgb >> 16 & 255) >> 1); }
    private void box(Limb l, double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        int i = l.ordinal(); float[] lo = {(float) (x0 - l.x) / 16, (float) (y0 - l.y) / 16, (float) (z0 - l.z) / 16}, hi = {(float) (x1 - l.x) / 16, (float) (y1 - l.y) / 16, (float) (z1 - l.z) / 16}; float t = tint(rgb);
        if (n[i] + 24 * Mesher.FLOATS > v[i].length) v[i] = Arrays.copyOf(v[i], v[i].length * 2);
        for (int f = 0; f < 6; f++) {
            int nx = N[f][0], ny = N[f][1], nz = N[f][2], ux = 0, uy = ny == 0 ? 1 : 0, uz = -ny, rx = uy * nz - uz * ny, ry = uz * nx - ux * nz, rz = ux * ny - uy * nx;
            for (int c = 0; c < 4; c++) {
                int r = c == 1 || c == 2 ? 1 : -1, u = c >= 2 ? 1 : -1, sx = nx + r * rx + u * ux, sy = ny + r * ry + u * uy, sz = nz + r * rz + u * uz;
                float[] out = {sx > 0 ? hi[0] : lo[0], sy > 0 ? hi[1] : lo[1], sz > 0 ? hi[2] : lo[2], .5f, .5f, 0, 1, f == 0 ? 1 : f == 1 ? .5f : f < 4 ? .8f : .64f, 0, t};
                System.arraycopy(out, 0, v[i], n[i], out.length); n[i] += out.length;
            }
        }
    }
    /** One box on each side of the same limb. */
    private void both(Limb l, double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { box(l, x0, y0, z0, x1, y1, z1, rgb); box(l, -x1, y0, z0, -x0, y1, z1, rgb); }
    /** The same on the left limb and, mirrored, on the right one. */
    private void pair(Limb right, Limb left, double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { box(left, x0, y0, z0, x1, y1, z1, rgb); box(right, -x1, y0, z0, -x0, y1, z1, rgb); }
    private void leg(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { pair(Limb.RIGHT_LEG, Limb.LEFT_LEG, x0, y0, z0, x1, y1, z1, rgb); }
    private void arm(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { pair(Limb.RIGHT_ARM, Limb.LEFT_ARM, x0, y0, z0, x1, y1, z1, rgb); }
    private void head(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { box(Limb.HEAD, x0, y0, z0, x1, y1, z1, rgb); }
    private void body(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { box(Limb.TORSO, x0, y0, z0, x1, y1, z1, rgb); }
    private void hair(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { y1 = Math.min(y1, top); if (y1 > y0 + .2) head(x0, y0, z0, x1, y1, z1, rgb); }
    private void hairs(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) { hair(x0, y0, z0, x1, y1, z1, rgb); hair(-x1, y0, z0, -x0, y1, z1, rgb); }

    // ---- parts ----

    private void head() {
        int skin = a.rgb(Part.SKIN), hair = a.rgb(Part.HAIR_COLOUR), dim = shade(hair, .8); boolean dark = Avatar.bright(skin) < 75; int line = dark ? shade(skin, 1.55) : shade(skin, .72);
        head(-4, 19.8, -3.5, 4, 22.8, 3.5, skin); head(-5, 22, -4, 5, 28, 4, skin); head(-1, 22, 4, 1, 24, 5, dark ? shade(skin, 1.25) : shade(skin, .88));
        eyes(skin, line, Math.abs(Avatar.bright(hair) - Avatar.bright(skin)) < 25 ? line : hair);
        switch (a.get(Part.MOUTH)) {
            case 0 -> { head(-1.5, 20.6, 3.5, 1.5, 21.1, 3.65, line); both(Limb.HEAD, 1.5, 21.1, 3.5, 2.1, 21.6, 3.65, line); }
            case 1 -> head(-1.6, 20.8, 3.5, 1.6, 21.3, 3.65, line);
            case 2 -> { head(-2.2, 20.4, 3.5, 2.2, 21.8, 3.6, DARK); head(-1.9, 20.9, 3.6, 1.9, 21.5, 3.7, WHITE); }
            case 3 -> { head(-1, 20.7, 3.5, 1.6, 21.2, 3.65, line); head(1.6, 21.2, 3.5, 2.2, 21.7, 3.65, line); }
            default -> { head(-1.1, 20.3, 3.5, 1.1, 21.7, 3.6, DARK); head(-.7, 20.3, 3.6, .7, 20.8, 3.7, 0xC05A52); }
        }
        switch (a.get(Part.EXTRA)) {
            case 1 -> { for (double[] p : new double[][]{{2.1, 23.1}, {3.2, 22.6}, {4, 23.3}}) both(Limb.HEAD, p[0], p[1], 4, p[0] + .45, p[1] + .45, 4.1, line); }
            case 2 -> { int s = blend(skin, hair, .35); head(-4.1, 19.7, -1, 4.1, 21.9, 3.55, s); }
            case 3 -> { both(Limb.HEAD, 2.3, 19, 1, 4.4, 22.6, 4.2, hair); head(-2.3, 18.6, 2, 2.3, 20.2, 4.4, hair); head(-2.3, 21.7, 3.4, 2.3, 22.4, 4.3, hair); }
            case 4 -> { both(Limb.HEAD, .2, 21.5, 3.4, 2.6, 22.3, 4.5, hair); both(Limb.HEAD, 2.6, 21.1, 3.4, 3.2, 21.9, 4.3, hair); }
            case 5 -> { int s = blend(skin, dark ? 0x9A9A9A : DARK, .5); head(-4, 22.6, 4, -2, 23.2, 4.1, s); head(-3.4, 23.2, 4, -2.6, 23.6, 4.1, s); head(2.6, 21.2, 3.5, 3.6, 22, 3.6, s); }
            default -> { }
        }
        hat(); hair(hair, dim); goggles();
    }
    private void eyes(int skin, int line, int brow) {
        int kind = a.get(Part.EYES), iris = a.rgb(Part.EYE_COLOUR);
        for (int s = -1; s <= 1; s += 2) {
            if (kind == 5 && s > 0) { side(s, 1.4, 24.6, 3.6, 25.1, 4.15, line); side(s, 1.4, 26.6, 3.6, 27.1, 4.2, brow); continue; }
            double low = 24, high = kind == 1 ? 25.1 : kind == 3 ? 26.5 : 26, out = kind == 3 ? 3.9 : 3.5;
            side(s, 1.5, low, out, high, 4.1, WHITE); side(s, kind == 3 ? 2.1 : 1.8, low, 3, high - (kind == 3 ? .5 : 0), 4.18, iris); side(s, 2.1, low + .4, 2.7, Math.min(high, low + 1.2), 4.24, DARK);
            if (kind == 1) side(s, 1.3, 25.1, 3.7, 25.9, 4.2, shade(skin, .85));
            if (kind == 4) { side(s, 1.3, 26, 4.1, 26.45, 4.3, DARK); side(s, 3.7, 26.2, 4.5, 26.9, 4.3, DARK); }
            if (kind == 2) { side(s, 1.2, 25.7, 2.4, 26.4, 4.3, brow); side(s, 2.4, 26.2, 4, 26.9, 4.3, brow); } else side(s, 1.4, kind == 3 ? 27 : 26.7, 3.7, kind == 3 ? 27.5 : 27.2, 4.25, brow);
        }
    }
    private void side(int s, double x0, double y0, double x1, double y1, double z, int rgb) { head(s > 0 ? x0 : -x1, y0, 4, s > 0 ? x1 : -x0, y1, z, rgb); }
    private void hair(int c, int dim) {
        int k = a.get(Part.HAIR); if (k == 0) return;
        hair(-5.35, 27.3, -4.4, 5.35, 28.7, 4.35, c); hairs(4.95, 24.4, -4.4, 5.35, 27.3, 1.5, c); hair(-5.35, 23, -4.5, 5.35, 27.3, -3.9, c);
        switch (k) {
            case 2 -> { hair(-5.4, 26.3, 4, 2.4, 28.9, 4.8, c); hair(-5.8, 24.6, 1, -5, 28, 4.6, dim); hair(-4, 28.6, -3.6, 3, 29.5, 3.8, dim); }
            case 3 -> { for (int i = 0; i < 26; i++) { double t = i * 2.4, r = 4.6 - (i % 3) * 1.5, x = Math.sin(t) * r, z = Math.cos(t) * r * .8, y = 27.6 + (i % 3) * .8; hair(x - 1.3, y - (i % 3 == 0 && z < 2 ? 2.4 : 0), z - 1.3, x + 1.3, y + 1.8, z + 1.3, i % 2 == 0 ? c : dim); } }
            case 4 -> { hairs(5.2, 25.2, -2.8, 9, 29.4, 1.4, c); hairs(5.7, 24.7, -2.2, 8.5, 29.9, .8, dim); hairs(5, 26.6, -1.4, 5.8, 27.8, .2, 0xB5352E); }
            case 5 -> { hair(-5.5, 15, -5.4, 5.5, 27.5, -3.8, c); hairs(4.9, 18, -4.6, 5.7, 27.5, -.6, dim); hair(-5.4, 26.6, 4, -1, 28.8, 4.6, c); }
            case 6 -> { for (int i = 0; i < 6; i++) { double w = i % 2 == 0 ? 1.5 : 1.1; hair(-w, 24 - i * 2, -6.2, w, 26 - i * 2, -4, i % 2 == 0 ? c : dim); } hair(-.8, 11.4, -5.8, .8, 14, -4.4, 0xB5352E); hairs(1, 26.7, 4, 5.3, 28.6, 4.6, c); }
            case 7 -> { hair(-2, 28.6, -2.6, 2, 32, 1.4, c); hair(-1.3, 28.4, -3.1, 1.3, 29.3, 1.9, dim); }
            case 8 -> { for (int i = 0; i < 6; i++) hair(-5.2 + i * 1.8, 16.5 + i % 2, -5.3, -3.9 + i * 1.8, 27.6, -3.8, i % 2 == 0 ? c : dim); for (int i = 0; i < 3; i++) hairs(4.9, 17.8 + i % 2, -3.6 + i * 1.7, 6, 27.8, -2.3 + i * 1.7, i % 2 == 0 ? dim : c); hairs(1.2, 26.4, 4, 2.6, 28.5, 4.7, c); }
            case 9 -> { for (int i = 0; i < 15; i++) { double x = -4.6 + i % 5 * 2.3, z = -3.6 + i / 5 * 3.2; hair(x - 1, 28, z - 1, x + 1, 30 + (i * 7 % 4) * .55, z + 1, i % 2 == 0 ? c : dim); } hairs(5, 24, -4, 6.4, 27, -1, dim); hair(-4.6, 26.2, 4, -2.8, 28.6, 5, c); hair(.4, 26.5, 4, 2.4, 28.6, 5, dim); }
            default -> { }
        }
    }
    private void hat() {
        int c = a.rgb(Part.HAT_COLOUR), d = shade(c, .78); int k = a.get(Part.HAT); if (k > 0) top = 26.6f;
        switch (k) {
            case 1 -> { head(-5.7, 27, -4.8, 5.7, 29.2, 4.8, c); head(-4.6, 26.8, 4.6, 4.6, 27.6, 7.4, d); head(-1, 29.2, -1, 1, 29.7, 1, d); }
            case 2 -> { head(-9, 26.8, -8, 9, 27.6, 8, STRAW); head(-5, 27.6, -4.2, 5, 30.8, 4.2, shade(STRAW, 1.08)); head(-5.15, 27.6, -4.35, 5.15, 28.7, 4.35, c); }
            case 3 -> { head(-5.5, 26.7, -4.6, 5.5, 28.7, 4.5, c); head(-5.6, 26.6, -4.7, 5.6, 27.2, 4.6, d); head(4, 25, -6.4, 5, 27, -4.4, d); head(2.6, 24.4, -6, 3.6, 26.8, -4.4, c); }
            case 4 -> { head(-5.8, 26.8, -4.9, 5.8, 29.4, 4.9, c); head(-4.4, 29.4, -3.8, 4.4, 30.4, 3.8, c); head(-1.2, 29.4, -4.6, 1.2, 31, 4.4, shade(c, 1.2)); head(-6, 26.6, 4.6, 6, 27.3, 6.8, d); head(-1.3, 27.6, 4.9, 1.3, 29.2, 5.4, WHITE); }
            case 5 -> { head(-5.7, 26.6, -4.8, 5.7, 28.2, 4.8, d); head(-5.4, 28.2, -4.5, 5.4, 30.2, 4.5, c); head(-4, 30.2, -3.3, 4, 31, 3.3, c); head(-1, 30.8, -1, 1, 32, 1, WHITE); }
            case 6 -> { head(-5.6, 26.9, -4.7, 5.6, 28.8, 4.6, c); both(Limb.HEAD, 4.9, 19.4, -4.4, 5.8, 27, 2.6, c); head(-5.9, 17.6, -5.7, 5.9, 27.1, -3.9, c); head(-4.6, 18.4, -4, 4.6, 19.9, 4.2, d); }
            case 7 -> { head(-8, 26.9, -7, 8, 27.6, 7, c); head(-5.2, 27.6, -4.3, 5.2, 31.4, 4.3, c); head(-5.35, 27.6, -4.45, 5.35, 28.5, 4.45, d); }
            default -> { }
        }
    }
    private void goggles() {
        int k = a.get(Part.GOGGLES); boolean hat = a.get(Part.HAT) > 0;
        if (k == 1 || k == 2) {
            double y = k == 2 ? 23.7 : hat ? 27.3 : 26.9, out = k == 2 ? 0 : hat ? .9 : .5, z = 4.1 + out;
            head(-5.5 - out, y + .7, -4.6 - out, 5.5 + out, y + 1.8, 4.2 + out, 0x4A3325); both(Limb.HEAD, .6, y, z, 4.2, y + 2.6, z + 1, BRASS); both(Limb.HEAD, 1.1, y + .5, z + 1, 3.7, y + 2.1, z + 1.15, GLASS); head(-.6, y + .9, z, .6, y + 1.7, z + .7, BRASS);
        } else if (k == 3) { both(Limb.HEAD, 1, 26.2, 4.2, 4.2, 26.6, 4.8, STEEL); both(Limb.HEAD, 1, 23.4, 4.2, 4.2, 23.8, 4.8, STEEL); both(Limb.HEAD, .7, 23.6, 4.2, 1.2, 26.4, 4.8, STEEL); both(Limb.HEAD, 3.9, 23.6, 4.2, 4.4, 26.4, 4.8, STEEL); head(-.8, 25, 4.3, .8, 25.4, 4.9, STEEL); both(Limb.HEAD, 4.4, 25, 0, 5.4, 25.4, 4.6, STEEL); }
        else if (k == 4) { head(-4.1, 23.5, 4.1, -1.1, 26.4, 4.7, DARK); head(-5.5, 26, -4.6, 5.5, 26.6, 4.5, DARK); }
    }

    private void torso() {
        int c = a.rgb(Part.TOP_COLOUR), t = a.rgb(Part.TOP_TRIM), d = shade(c, .78), legs = a.rgb(Part.LEGS_COLOUR), k = a.get(Part.TOP);
        body(-4, 9, -2.5, 4, 12, 2.5, legs); body(-4.2, 11.4, -2.7, 4.2, 12.3, 2.7, shade(0x7A4B2A, .8)); body(-.9, 11.3, 2.7, .9, 12.4, 3, BRASS);
        body(-5, 12, -3, 5, 19, 3, k == 1 || k == 4 ? t : c); body(-4.25, 18.2, -3.8, 4.25, 20.2, 3.8, k == 0 || k == 2 ? t : k == 1 || k == 4 ? shade(t, .85) : d);
        switch (k) {
            case 0 -> { for (int i = 0; i < 3; i++) body(-.4, 13 + i * 1.9, 3, .4, 13.8 + i * 1.9, 3.2, t); body(1.6, 15, 3, 3.9, 17, 3.2, d); }
            case 1 -> { body(-3.4, 11.8, 3, 3.4, 16.8, 3.4, c); body(-5.15, 11.8, -3.2, 5.15, 14, 3.1, c); both(Limb.TORSO, 2, 16.4, 2.9, 3.4, 19.15, 3.55, c); both(Limb.TORSO, 2, 13, -3.3, 3.4, 19.2, -2.9, c); both(Limb.TORSO, 2.2, 16, 3.4, 3.2, 17, 3.7, BRASS); body(-1.7, 13, 3.4, 1.7, 15.2, 3.6, d); }
            case 2 -> { body(-5.3, 7.6, -3.2, 5.3, 19.1, 3.2, c); body(-1, 7.6, 3.2, 2.2, 19, 3.5, d); for (int i = 0; i < 3; i++) body(1.2, 10 + i * 3, 3.5, 1.9, 10.7 + i * 3, 3.75, BRASS); both(Limb.TORSO, 3.2, 18, -3.4, 5.6, 19.6, 3.4, t); }
            case 3 -> { body(-5.15, 13.4, -3.15, 5.15, 14.6, 3.15, t); body(-5.15, 16, -3.15, 5.15, 17.2, 3.15, t); body(-5.2, 11.8, -3.2, 5.2, 12.8, 3.2, d); }
            case 4 -> { both(Limb.TORSO, 1.4, 11.6, -3.3, 5.3, 19.2, 3.3, c); body(-5.3, 11.6, -3.3, 5.3, 19.2, -2.9, c); both(Limb.TORSO, 2.6, 13, 3.3, 4.6, 14.2, 3.5, d); body(1.1, 14.8, 3.3, 3, 15.2, 3.5, BRASS); }
            case 5 -> { body(-7, 15.6, -4.2, 7, 19.4, 4.2, c); body(-6.6, 11.2, -4.4, 6.6, 15.6, 4.4, c); body(-6.7, 12.6, -4.5, 6.7, 13.8, 4.5, t); body(-1.4, 10.2, -4.3, 1.4, 11.2, 4.3, t); }
            case 6 -> { body(-5.3, 10, -3.2, 5.3, 19.1, 3.2, c); body(-.5, 10, 3.2, .5, 19.2, 3.5, t); body(-3.9, 18.6, -5.7, 3.9, 22, -3.7, d); both(Limb.TORSO, 1.8, 11.4, 3.2, 4.4, 13.2, 3.45, d); }
            default -> { body(-5.2, 6.6, -3.2, 5.2, 12.4, 3.2, c); body(-5.3, 11.8, -3.35, 5.3, 12.9, 3.35, 0x5A3A22); body(-5.25, 6.6, -3.25, 5.25, 7.6, 3.25, t); body(-1.2, 15.6, 3, 1.2, 19, 3.2, t); }
        }
        int b = a.rgb(Part.BACK_COLOUR), e = shade(b, .75), strap = 0x5A3A22; double z = k == 5 ? -4.4 : -3.3;
        switch (a.get(Part.BACK)) {
            case 1 -> { body(-3.5, 10.5, z - 3, 3.5, 17, z, b); body(-3.7, 14.6, z - 3.3, 3.7, 17.3, z, e); body(-.6, 13.8, z - 3.5, .6, 15.4, z - 3, BRASS); }
            case 2 -> { body(-6, 14.5, z - 3.4, 6, 18, z, b); both(Limb.TORSO, 6, 15.2, z - 2.7, 6.3, 17.3, z - .7, e); both(Limb.TORSO, 2.4, 14.3, z - 3.6, 3.3, 18.2, z, strap); }
            case 3 -> { body(-4.4, 10.5, z - 3, 4.4, 16, z, b); body(-4.6, 14, z - 3.2, 4.6, 14.7, z, STEEL); body(-1.6, 16, z - 2, 1.6, 17.2, z - 1, STEEL); both(Limb.TORSO, 2.4, 13.4, z - 3.4, 3.4, 15, z - 3, BRASS); }
            case 4 -> { for (int i = 0; i < 4; i++) body(-3.6 - i % 2 * .3, 10 + i * 2, z - 3.8, 3.6 + i % 2 * .3, 12 + i * 2, z, i % 2 == 0 ? STRAW : shade(STRAW, .8)); body(-3.2, 18, z - 3.3, 3.2, 18.8, z - .5, b); }
            default -> { }
        }
        if (a.get(Part.BACK) > 0 && k != 5) both(Limb.TORSO, 3.3, 12.4, 3.1, 4.4, 19.3, 3.6, strap);
    }

    private void legs() {
        int c = a.rgb(Part.LEGS_COLOUR), skin = a.rgb(Part.SKIN), b = a.rgb(Part.BOOTS_COLOUR), d = shade(b, .7), k = a.get(Part.LEGS);
        leg(1.25, 4.5, -1.5, 4.25, 9.5, 1.5, k == 1 || k == 2 ? skin : c);
        switch (k) {
            case 1 -> leg(.9, 7, -1.9, 4.6, 10, 1.9, c);
            case 2 -> { body(-4.6, 6.4, -3, 4.6, 11.4, 3, c); body(-5.4, 3.2, -3.7, 5.4, 6.4, 3.7, c); body(-5.5, 3, -3.8, 5.5, 4, 3.8, shade(c, .75)); }
            case 3 -> { box(Limb.LEFT_LEG, 1.7, 6.6, 1.5, 3.7, 8.4, 1.7, shade(c, 1.4)); box(Limb.RIGHT_LEG, -3.4, 5.2, 1.5, -1.8, 6.8, 1.7, 0xB5793C); }
            case 4 -> { leg(.8, 4.6, -2, 4.7, 9.8, 2, c); body(-4.3, 9, -2.9, 4.3, 13, 3.3, c); }
            default -> { }
        }
        int kind = a.get(Part.BOOTS);
        leg(.25, .8, -3, 5.25, 5, 2.6, b); leg(.25, .8, 2.6, 5.25, 3.6, 4, kind == 3 ? STEEL : b); leg(.15, 0, -3.1, 5.35, .9, 4.2, d);
        switch (kind) {
            case 0 -> { leg(.1, 4.4, -3.15, 5.4, 5.3, 2.75, d); for (int i = 0; i < 2; i++) leg(1.6, 3.7 + i * .9 - .5, 2.6, 3.9, 4 + i * .9 - .5, 2.8, WHITE); }
            case 1 -> { for (int i = 0; i < 3; i++) leg(.1, 1.5 + i * 1.3, -3.15, 5.4, 2.1 + i * 1.3, 2.8, shade(b, 1.35)); }
            case 2 -> { leg(.6, 5, -2.4, 4.9, 7.2, 2.1, b); leg(.5, 6.6, -2.5, 5, 7.3, 2.2, shade(b, 1.3)); }
            default -> { leg(.1, 3.9, -3.15, 5.4, 4.7, 2.8, STEEL); }
        }
    }

    private void arms() {
        int k = a.get(Part.TOP), c = k == 1 || k == 4 ? a.rgb(Part.TOP_TRIM) : a.rgb(Part.TOP_COLOUR), trim = k == 3 ? a.rgb(Part.TOP_TRIM) : shade(c, .78), g = a.rgb(Part.GLOVES_COLOUR), kind = a.get(Part.GLOVES), e = kind == 1 ? shade(g, 1.35) : kind == 3 ? STEEL : shade(g, .75);
        arm(5.1, 13, -1.5, 8.1, 19, 1.5, c); if (k == 3) arm(5, 15.4, -1.6, 8.2, 16.6, 1.6, trim); if (k == 2) arm(4.9, 17.4, -1.9, 8.5, 19.4, 1.9, a.rgb(Part.TOP_TRIM));
        arm(4.6, 8.5, -2, 8.6, 13.5, 2, g); arm(4.2, 10.8, .2, 4.8, 12.6, 1.9, g); arm(4.5, kind == 2 ? 12.6 : 13, -2.1, 8.7, kind == 2 ? 15 : 14, 2.1, e);
        if (kind == 1) for (int i = 0; i < 2; i++) arm(4.5, 9.4 + i * 1.6, -2.1, 8.7, 10.1 + i * 1.6, 2.1, e); if (kind == 3) arm(4.9, 8.4, 1.9, 8.3, 10, 2.3, e);
        Limb own = Limb.OWN_ARM; box(own, -2.1, -2.1, -2, 2.1, 2.1, 3, g); box(own, -2.4, -2.4, 2.4, 2.4, 2.4, kind == 2 ? 6 : 4, e); box(own, -2.2, -2.2, 3.8, 2.2, 2.2, 15, c); if (k == 3) for (int i = 0; i < 2; i++) box(own, -2.3, -2.3, 6 + i * 3.4, 2.3, 2.3, 7.4 + i * 3.4, trim);
        if (kind == 1) box(own, -2.2, -2.2, -.6, 2.2, 2.2, .6, e); if (kind == 3) box(own, -1.8, 2, -1.8, 1.8, 2.4, .6, e);
    }

    // ---- poses ----

    /** Where each limb is. @param lean of everything above the legs @param tilt of the whole figure, both forward in degrees @param lift in sixteenths @param forward how far each limb swings to the front @param out how far it is spread; degrees, by {@link Limb} */
    record Pose(double lean, double tilt, double lift, double[] forward, double[] out, double headTurn) {}
    /** @param round how far into the movement, in whole rounds; for standing in seconds @param blow the stroke of the arm as in {@link Swing#k}, or NaN @param down how far the eyes look down, degrees */
    static Pose pose(Act act, double round, double blow, double down, double headTurn) {
        double s = java.lang.Math.sin(round * 2 * Math.PI), lean = 0, tilt = 0, lift = 0; double[] f = new double[7], o = new double[7]; int ra = Limb.RIGHT_ARM.ordinal(), la = Limb.LEFT_ARM.ordinal(), rl = Limb.RIGHT_LEG.ordinal(), ll = Limb.LEFT_LEG.ordinal(), h = Limb.HEAD.ordinal();
        o[ra] = o[la] = 4;
        switch (act) {
            case STAND -> { double b = java.lang.Math.sin(round * 2 * Math.PI / 3); f[ra] = f[la] = b * 2; o[ra] = o[la] = 5 + b; }
            case WALK -> { f[rl] = 32 * s; f[ll] = -32 * s; f[ra] = -26 * s; f[la] = 26 * s; lift = -.6 * s * s; }
            case RUN -> { f[rl] = 48 * s; f[ll] = -48 * s; f[ra] = -42 * s; f[la] = 42 * s; lift = -1.1 * s * s; lean = 10; }
            case JUMP -> { f[rl] = 25; f[ll] = -15; f[ra] = f[la] = 10; o[ra] = o[la] = 32; }
            case SWIM -> { tilt = 70; f[rl] = 18 * java.lang.Math.sin(round * 6 * Math.PI); f[ll] = -f[rl]; f[ra] = 85 + 85 * s; f[la] = 85 - 85 * s; }
        }
        if (!Double.isNaN(blow)) { f[ra] = blow < 0 ? 55 + 85 * -blow : 55 - 25 * blow; o[ra] = blow > 0 ? -12 * blow : 4; }
        f[h] = -Math.clamp(-60.0, 60.0, down) + lean + tilt * .8; return new Pose(lean, tilt, lift, f, o, headTurn);
    }
    /** Whether there is ground right under the feet. The body's own note of it changes within a frame. */
    static boolean stands(World w, Body b) { if (b.onGround) return true; Body feet = new Body(b.width - .02, .1); feet.x = b.x; feet.y = b.y - .08; feet.z = b.z; return b.vy < 1 && feet.collides(w); }
    /** Turns a limb and tells where its joint is, in blocks from the feet. @param body how the whole figure is turned */
    static Vector3f place(Pose p, Limb l, Matrix3f body, Matrix3f turn) {
        boolean leg = l == Limb.RIGHT_LEG || l == Limb.LEFT_LEG; float hip = 10; int i = l.ordinal(); Matrix3f all = new Matrix3f(body).rotateX((float) Math.toRadians(p.tilt)); if (!leg) all.rotateX((float) Math.toRadians(p.lean));
        // Forward is towards +Z, for something that hangs down.
        turn.set(all); if (l == Limb.HEAD) turn.rotateY((float) Math.toRadians(p.headTurn)); turn.rotateZ((float) Math.toRadians(l.x < 0 ? -p.out[i] : p.out[i])).rotateX((float) Math.toRadians(-p.forward[i]));
        return all.transform(new Vector3f(l.x, l.y - hip, l.z)).add(0, hip + (float) p.lift, 0).div(16);
    }
}
