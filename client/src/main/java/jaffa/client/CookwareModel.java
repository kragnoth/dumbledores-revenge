package jaffa.client;

import jaffa.core.*;
import java.util.*;

/** What a pan or pot on a furnace looks like, all from its note. No OpenGL in it; the {@link Mesher} adds light. */
final class CookwareModel {
    /** @param picture 0 iron, 1 copper, 2 food, as in {@link Block#COOKWARE}  @param colour the picture is mixed with, 0x7F7F7F for as it is */
    record Part(FittingModel.Quad quad, int picture, int colour) {}
    private static final int PLAIN = 0x7F7F7F, RIM = 0xE8E8E8;
    /** Raw, now is the time, golden, brown; apples, then greens. */
    private static final int[][] FRIED = {{0x9E2A22, 0xC98A3A, 0xE8A81E, 0x7A4A22}, {0x4E8A2C, 0xA8A23A, 0xE0B02A, 0x6A5A22}};
    private static final int[] DISH = {0x9C1F38, 0xB8401A, 0x7E4A22, 0xD9C48E, 0xB8702C, 0x6A4490}; private static final int WATER = 0x5E8FA8;
    private static final float[][] SPOTS = {{.24f, .24f}, {.53f, .5f}, {.52f, .22f}, {.23f, .53f}};
    private final List<Part> out = new ArrayList<>(); private final int way;
    private CookwareModel(int way) { this.way = way; }

    static List<Part> of(int note) { CookwareModel m = new CookwareModel(Cookware.way(note)); if (Cookware.kind(note) == Cookware.Kind.PAN) m.pan(note); else m.pot(note); return m.out; }

    private void pan(int note) {
        bowl(0, .14f, .18f, .04f, .03f);
        // The handle, out over the edge of the furnace.
        box(0, PLAIN, .45f, .1f, .86f, .55f, .15f, 1.22f, 0b111011, .1f, .5f, .9f, .6f);
        int colour = FRIED[Cookware.greens(note) ? 1 : 0][Math.min(3, Cookware.look(note))];
        for (int i = 0; i < Math.min(Cookware.count(note), SPOTS.length); i++) { float x = SPOTS[i][0], z = SPOTS[i][1]; box(2, colour, x, .03f, z, x + .23f, .11f, z + .23f, 0b111101, i % 2 * .5f, i / 2 * .5f, i % 2 * .5f + .5f, i / 2 * .5f + .5f); }
    }
    private void pot(int note) {
        bowl(1, .17f, .5f, .05f, .06f); int n = Cookware.count(note); Cooking.Dish d = Cookware.dish(note);
        for (float x : new float[]{.08f, .83f}) box(1, PLAIN, x, .3f, .4f, x + .09f, .38f, .6f, 0b111111, .1f, .4f, .4f, .6f);
        if (n > 0) { float at = .2f + .05f * n; box(2, d == null ? WATER : DISH[d.ordinal()], .22f, at, .22f, .78f, at, .78f, 1, 0, 0, 1, 1); }
        // Open while there is still room for something, shut while it cooks, pushed aside when it is done.
        if (n > 0 && !Cookware.working(note) && !Cookware.done(note)) return;
        float off = Cookware.done(note) ? -.3f : 0; box(1, PLAIN, .2f, .5f, .2f + off, .8f, .56f, .8f + off, 0b111111, .1f, .1f, .9f, .9f); box(0, PLAIN, .45f, .56f, .45f + off, .55f, .63f, .55f + off, 0b111101, .4f, .1f, .6f, .3f);
    }
    /** A round-looking vessel: walls outside and inside, a rim, and the floor. */
    private void bowl(int picture, float a, float high, float thick, float floor) {
        float b = 1 - a, c = a + thick, d = 1 - c, v = 1 - high * 1.4f;
        box(picture, PLAIN, a, 0, a, b, high, b, 0b111100, .05f, v, .95f, 1);
        box(picture, PLAIN, c, floor, c, d, floor, d, 1, .1f, .5f, .9f, .95f);
        // Seen from inside, the wall on one side is the face of a box that looks the other way.
        quad(2, picture, c, floor, c, d, high, c, .1f, v, .9f, 1); quad(3, picture, c, floor, d, d, high, d, .1f, v, .9f, 1); quad(4, picture, c, floor, c, c, high, d, .1f, v, .9f, 1); quad(5, picture, d, floor, c, d, high, d, .1f, v, .9f, 1);
// The rim is worn bright.
        for (float[] r : new float[][]{{a, a, b, c}, {a, d, b, b}, {a, c, c, d}, {d, c, b, d}}) box(picture, RIM, r[0], high, r[1], r[2], high, r[3], 1, 0, 0, 1, .06f);
    }
    private void quad(int f, int picture, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1) { box(picture, PLAIN, x0, y0, z0, x1, y1, z1, 1 << f, u0, v0, u1, v1); }
    /** @param faces one bit for each, in the order of {@link FittingModel.Quad} */
    private void box(int picture, int colour, float x0, float y0, float z0, float x1, float y1, float z1, int faces, float u0, float v0, float u1, float v1) {
        for (int f = 0; f < 6; f++) if ((faces >> f & 1) != 0) out.add(new Part(turned(FittingModel.side(f, x0, y0, z0, x1, y1, z1, u0, v0, u1, v1)), picture, colour));
    }
    /** Everything above is drawn with the handle to the south; ways are east, west, south, north. */
    private FittingModel.Quad turned(FittingModel.Quad q) {
        if (way == 2) return q;
        float[] p = q.p().clone(); int face = q.face();
        for (int i = 0; i < p.length; i += 5) { float x = p[i], z = p[i + 2]; p[i] = way == 0 ? z : way == 1 ? 1 - z : 1 - x; p[i + 2] = way == 0 ? 1 - x : way == 1 ? x : 1 - z; }
        // south 2, north 3, east 4, west 5
        int[] to = way == 0 ? new int[]{4, 5, 3, 2} : way == 1 ? new int[]{5, 4, 2, 3} : new int[]{3, 2, 5, 4}; return new FittingModel.Quad(face < 2 ? face : to[face - 2], p);
    }
}
